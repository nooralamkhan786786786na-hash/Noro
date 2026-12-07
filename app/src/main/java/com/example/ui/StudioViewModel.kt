package com.example.ui

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ai.AiContentService
import com.example.data.ai.AiMediaService
import com.example.data.ai.DailyPlanBundle
import com.example.data.ai.ExportedMediaResult
import com.example.data.autopilot.AutopilotEngine
import com.example.data.autopilot.AutopilotReport
import com.example.data.autopilot.AutopilotScheduler
import com.example.data.instagram.InstagramOAuthManager
import com.example.data.instagram.InstagramPublisherService
import com.example.data.instagram.PublishOutcome
import com.example.data.local.StudioRepository
import com.example.data.model.BrandKit
import com.example.data.model.ContentItem
import com.example.data.model.ContentStatus
import com.example.data.model.ContentType
import com.example.data.model.InstagramConnectionState
import com.example.data.model.InstagramInsightMetric
import com.example.data.model.PublishLog
import com.example.data.model.StudioLanguage
import com.example.data.model.TopMediaInsight
import com.example.data.model.TrendItem
import com.example.data.model.UserProfile
import com.example.data.model.VoiceGender
import com.example.data.model.WatermarkPosition
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val TAG = "StudioViewModel"
private const val STOP_TIMEOUT_MS = 5000L

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface ActionState<out T> {
    data object Idle : ActionState<Nothing>
    data class Loading(val progressLabel: String = "Working...") : ActionState<Nothing>
    data class Success<T>(val data: T) : ActionState<T>
    data class Error(val message: String) : ActionState<Nothing>
}

class StudioViewModel(
    private val appContext: Application,
    private val repository: StudioRepository,
    private val aiContentService: AiContentService,
    private val aiMediaService: AiMediaService,
    private val oAuthManager: InstagramOAuthManager,
    private val publisherService: InstagramPublisherService,
    private val autopilotEngine: AutopilotEngine
) : ViewModel() {

    private fun <T> Flow<T>.toUiState(errorPrefix: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, errorPrefix, error)
                emit(UiState.Error(error.message ?: errorPrefix))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile().toUiState("Failed to load studio profile")

    val contentItemsState: StateFlow<UiState<List<ContentItem>>> =
        repository.observeContentItems().toUiState("Failed to load content library")

    val brandKitState: StateFlow<UiState<BrandKit?>> =
        repository.observeBrandKit().toUiState("Failed to load Brand Kit")

    val trendsState: StateFlow<UiState<List<TrendItem>>> =
        repository.observeTrends().toUiState("Failed to load trend research")

    val publishLogsState: StateFlow<UiState<List<PublishLog>>> =
        repository.observePublishLogs().toUiState("Failed to load publishing logs")

    val igConnectionState: StateFlow<InstagramConnectionState> =
        oAuthManager.connectionState.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = InstagramConnectionState()
        )

    private val _metricsState = MutableStateFlow<List<InstagramInsightMetric>>(emptyList())
    val metricsState: StateFlow<List<InstagramInsightMetric>> = _metricsState.asStateFlow()

    private val _topMediaState = MutableStateFlow<List<TopMediaInsight>>(emptyList())
    val topMediaState: StateFlow<List<TopMediaInsight>> = _topMediaState.asStateFlow()

    private val _aiGenState = MutableStateFlow<ActionState<ContentItem>>(ActionState.Idle)
    val aiGenState: StateFlow<ActionState<ContentItem>> = _aiGenState.asStateFlow()

    private val _artworkState = MutableStateFlow<ActionState<Bitmap>>(ActionState.Idle)
    val artworkState: StateFlow<ActionState<Bitmap>> = _artworkState.asStateFlow()

    private val _exportState = MutableStateFlow<ActionState<ExportedMediaResult>>(ActionState.Idle)
    val exportState: StateFlow<ActionState<ExportedMediaResult>> = _exportState.asStateFlow()

    private val _trendGenState = MutableStateFlow<ActionState<List<TrendItem>>>(ActionState.Idle)
    val trendGenState: StateFlow<ActionState<List<TrendItem>>> = _trendGenState.asStateFlow()

    private val _managerPlanState = MutableStateFlow<ActionState<DailyPlanBundle>>(ActionState.Idle)
    val managerPlanState: StateFlow<ActionState<DailyPlanBundle>> = _managerPlanState.asStateFlow()

    private val _publishBannerState = MutableStateFlow<ActionState<String>>(ActionState.Idle)
    val publishBannerState: StateFlow<ActionState<String>> = _publishBannerState.asStateFlow()

    private val _autopilotState = MutableStateFlow<ActionState<AutopilotReport>>(ActionState.Idle)
    val autopilotState: StateFlow<ActionState<AutopilotReport>> = _autopilotState.asStateFlow()

    private val _ttsStatus = MutableStateFlow<String?>(null)
    val ttsStatus: StateFlow<String?> = _ttsStatus.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureWorkspaceInitialized()
            val profile = repository.getUserProfileOnce()
            AutopilotScheduler.syncSchedule(
                appContext,
                profile.autopilotEnabled && !profile.automationPaused,
                forceUpdate = false
            )
            syncInstagramMetrics()
        }
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun runAutopilotNow(publishNowIfConnected: Boolean = true) {
        viewModelScope.launch {
            _autopilotState.value = ActionState.Loading("Autopilot initializing AI Reels & publishing cycle...")
            try {
                val report = autopilotEngine.runAutopilotCycle(
                    publishNowIfConnected = publishNowIfConnected,
                    onProgress = { msg ->
                        _autopilotState.value = ActionState.Loading(msg)
                    }
                )
                _autopilotState.value = ActionState.Success(report)
                _snackbarMessage.value = report.summary
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Autopilot cycle failed", e)
                val msg = e.localizedMessage ?: "Autopilot cycle failed."
                _autopilotState.value = ActionState.Error(msg)
                _snackbarMessage.value = msg
            }
        }
    }

    fun toggleAutopilotEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val profile = repository.getUserProfileOnce()
            repository.updateUserSettings(
                displayName = profile.displayName,
                instagramHandle = profile.instagramHandle,
                dailyPostTarget = profile.dailyPostTarget,
                automationPaused = !enabled,
                autopilotEnabled = enabled,
                autoRenderReels = profile.autoRenderReels,
                preferredLanguage = StudioLanguage.fromRaw(profile.preferredLanguage),
                preferredVoiceGender = VoiceGender.fromRaw(profile.preferredVoiceGender)
            ).fold(
                onSuccess = {
                    AutopilotScheduler.syncSchedule(appContext, enabled, forceUpdate = true)
                    repository.appendPublishLog(
                        contentItemId = "autopilot",
                        contentTitle = "Autopilot Scheduler",
                        contentType = "SYSTEM",
                        action = if (enabled) "AUTOPILOT_ON" else "AUTOPILOT_OFF",
                        status = "INFO",
                        message = if (enabled) {
                            "Background Autopilot enabled (2h cycle + auto-render)."
                        } else {
                            "Background Autopilot paused by owner."
                        }
                    )
                    _snackbarMessage.value = if (enabled) "Autopilot enabled!" else "Autopilot paused."
                },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Update failed." }
            )
        }
    }

    fun generateReel(
        category: String,
        topicPrompt: String,
        language: StudioLanguage,
        voiceGender: VoiceGender
    ) {
        viewModelScope.launch {
            _aiGenState.value = ActionState.Loading("Drafting $category script & scenes...")
            try {
                val draft = aiContentService.generateReelPackage(
                    userId = "owner",
                    category = category,
                    topicPrompt = topicPrompt,
                    language = language,
                    voiceGender = voiceGender,
                    onStreamChars = { chars ->
                        _aiGenState.value = ActionState.Loading("Streaming Reel package ($chars chars)...")
                    }
                )
                repository.createContentItem(draft).fold(
                    onSuccess = { newId ->
                        _aiGenState.value = ActionState.Success(draft.copy(id = newId))
                        _snackbarMessage.value = "Reel saved to library as Draft."
                    },
                    onFailure = { err ->
                        _aiGenState.value = ActionState.Error(err.localizedMessage ?: "Failed saving Reel.")
                    }
                )
            } catch (e: TimeoutCancellationException) {
                _aiGenState.value = ActionState.Error("Reel generation timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Reel generation failed", e)
                _aiGenState.value = ActionState.Error(e.localizedMessage ?: "AI Reel generation failed.")
            }
        }
    }

    fun generatePost(
        category: String,
        postFormat: String,
        topicPrompt: String,
        language: StudioLanguage
    ) {
        viewModelScope.launch {
            _aiGenState.value = ActionState.Loading("Designing $postFormat...")
            try {
                val draft = aiContentService.generatePostPackage(
                    userId = "owner",
                    category = category,
                    postFormat = postFormat,
                    topicPrompt = topicPrompt,
                    language = language,
                    onStreamChars = { chars ->
                        _aiGenState.value = ActionState.Loading("Streaming Post design ($chars chars)...")
                    }
                )
                repository.createContentItem(draft).fold(
                    onSuccess = { newId ->
                        _aiGenState.value = ActionState.Success(draft.copy(id = newId))
                        _snackbarMessage.value = "Post saved to library."
                    },
                    onFailure = { err ->
                        _aiGenState.value = ActionState.Error(err.localizedMessage ?: "Failed saving Post.")
                    }
                )
            } catch (e: TimeoutCancellationException) {
                _aiGenState.value = ActionState.Error("Post generation timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Post generation failed", e)
                _aiGenState.value = ActionState.Error(e.localizedMessage ?: "Post generation failed.")
            }
        }
    }

    fun generateCarousel(
        topic: String,
        slideCount: Int,
        language: StudioLanguage
    ) {
        viewModelScope.launch {
            _aiGenState.value = ActionState.Loading("Structuring $slideCount-slide carousel...")
            try {
                val draft = aiContentService.generateCarouselPackage(
                    userId = "owner",
                    topic = topic,
                    slideCount = slideCount,
                    language = language,
                    onStreamChars = { chars ->
                        _aiGenState.value = ActionState.Loading("Building slides ($chars chars)...")
                    }
                )
                repository.createContentItem(draft).fold(
                    onSuccess = { newId ->
                        _aiGenState.value = ActionState.Success(draft.copy(id = newId))
                        _snackbarMessage.value = "Carousel saved (${draft.slides.size} slides)."
                    },
                    onFailure = { err ->
                        _aiGenState.value = ActionState.Error(err.localizedMessage ?: "Failed saving Carousel.")
                    }
                )
            } catch (e: TimeoutCancellationException) {
                _aiGenState.value = ActionState.Error("Carousel generation timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Carousel generation failed", e)
                _aiGenState.value = ActionState.Error(e.localizedMessage ?: "Carousel generation failed.")
            }
        }
    }

    fun generateStory(
        storyType: String,
        topicPrompt: String,
        language: StudioLanguage
    ) {
        viewModelScope.launch {
            _aiGenState.value = ActionState.Loading("Creating interactive $storyType...")
            try {
                val draft = aiContentService.generateStoryPackage(
                    userId = "owner",
                    storyType = storyType,
                    topicPrompt = topicPrompt,
                    language = language,
                    onStreamChars = { chars ->
                        _aiGenState.value = ActionState.Loading("Streaming Story frames ($chars chars)...")
                    }
                )
                repository.createContentItem(draft).fold(
                    onSuccess = { newId ->
                        _aiGenState.value = ActionState.Success(draft.copy(id = newId))
                        _snackbarMessage.value = "Story sequence saved."
                    },
                    onFailure = { err ->
                        _aiGenState.value = ActionState.Error(err.localizedMessage ?: "Failed saving Story.")
                    }
                )
            } catch (e: TimeoutCancellationException) {
                _aiGenState.value = ActionState.Error("Story generation timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Story generation failed", e)
                _aiGenState.value = ActionState.Error(e.localizedMessage ?: "Story generation failed.")
            }
        }
    }

    fun generateAiArtwork(prompt: String, portrait9x16: Boolean) {
        viewModelScope.launch {
            _artworkState.value = ActionState.Loading("Synthesizing visual via Nano Banana 2.1 (30–60s)...")
            aiMediaService.generateAiArtwork(prompt, portrait9x16).fold(
                onSuccess = { bmp -> _artworkState.value = ActionState.Success(bmp) },
                onFailure = { err ->
                    _artworkState.value = ActionState.Error(err.localizedMessage ?: "AI image generation failed.")
                }
            )
        }
    }

    fun exportBrandedPng(item: ContentItem, slideIndex: Int = 0) {
        viewModelScope.launch {
            _exportState.value = ActionState.Loading("Rendering @tradewithnoor111 PNG...")
            val kit = (brandKitState.value as? UiState.Success)?.data ?: BrandKit()
            val bgBmp = (_artworkState.value as? ActionState.Success)?.data
            aiMediaService.renderBrandedGraphicPng(item, kit, bgBmp, slideIndex).fold(
                onSuccess = { res ->
                    _exportState.value = ActionState.Success(res)
                    _snackbarMessage.value = res.summaryLabel
                    if (item.id.isNotBlank()) {
                        repository.updateContentQueueState(
                            itemId = item.id,
                            status = item.parsedStatus,
                            renderedMediaPath = res.filePath
                        )
                    }
                },
                onFailure = { err ->
                    _exportState.value = ActionState.Error(err.localizedMessage ?: "PNG export failed.")
                }
            )
        }
    }

    fun exportReelMp4(item: ContentItem) {
        viewModelScope.launch {
            _exportState.value = ActionState.Loading("Encoding 9:16 H.264 MP4 Reel with subtitles...")
            val kit = (brandKitState.value as? UiState.Success)?.data ?: BrandKit()
            val bgBmp = (_artworkState.value as? ActionState.Success)?.data
            aiMediaService.exportReelMp4(item, kit, bgBmp).fold(
                onSuccess = { res ->
                    _exportState.value = ActionState.Success(res)
                    _snackbarMessage.value = res.summaryLabel
                    if (item.id.isNotBlank()) {
                        repository.updateContentQueueState(
                            itemId = item.id,
                            status = item.parsedStatus,
                            renderedMediaPath = res.filePath
                        )
                    }
                },
                onFailure = { err ->
                    _exportState.value = ActionState.Error(err.localizedMessage ?: "9:16 video export failed.")
                }
            )
        }
    }

    fun buildShareMediaIntent(filePath: String, mimeTypeHint: String? = null): Intent? {
        val file = File(filePath)
        if (!file.exists()) {
            _snackbarMessage.value = "Exported file not found. Render PNG/MP4 first."
            return null
        }
        val uri = FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            file
        )
        val mime = mimeTypeHint ?: if (file.extension.equals("mp4", true)) "video/mp4" else "image/png"
        return Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            },
            "Share @tradewithnoor111 asset to Instagram"
        )
    }

    fun playVoiceoverPreview(text: String, language: StudioLanguage, voiceGender: VoiceGender) {
        aiMediaService.speakVoiceoverPreview(text, language, voiceGender) { status ->
            _ttsStatus.value = status
        }
    }

    fun stopVoiceoverPreview() {
        aiMediaService.stopVoiceoverPreview()
        _ttsStatus.value = "Voiceover stopped."
    }

    fun approveAndSchedule(item: ContentItem, offsetHours: Long = 4L) {
        viewModelScope.launch {
            val nextTime = System.currentTimeMillis() + offsetHours * 3600_000L
            repository.updateContentQueueState(
                itemId = item.id,
                status = ContentStatus.SCHEDULED,
                scheduledEpochMs = nextTime
            ).fold(
                onSuccess = {
                    repository.appendPublishLog(
                        contentItemId = item.id,
                        contentTitle = item.title,
                        contentType = item.contentType,
                        action = "ENQUEUED",
                        status = "INFO",
                        message = "Approved & scheduled for ${item.bestTimeLabel}."
                    )
                    _snackbarMessage.value = "Approved & added to Publishing Queue."
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Schedule failed."
                }
            )
        }
    }

    fun rescheduleItem(item: ContentItem, newEpochMs: Long, newTimeLabel: String) {
        viewModelScope.launch {
            repository.updateContentQueueState(
                itemId = item.id,
                status = if (item.parsedStatus == ContentStatus.DRAFT) ContentStatus.SCHEDULED else item.parsedStatus,
                scheduledEpochMs = newEpochMs,
                bestTimeLabel = newTimeLabel
            ).fold(
                onSuccess = { _snackbarMessage.value = "Rescheduled to $newTimeLabel." },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Reschedule failed." }
            )
        }
    }

    fun togglePauseItem(item: ContentItem) {
        viewModelScope.launch {
            val nextStatus = if (item.parsedStatus == ContentStatus.PAUSED) {
                ContentStatus.SCHEDULED
            } else {
                ContentStatus.PAUSED
            }
            repository.updateContentQueueState(itemId = item.id, status = nextStatus).fold(
                onSuccess = {
                    repository.appendPublishLog(
                        contentItemId = item.id,
                        contentTitle = item.title,
                        contentType = item.contentType,
                        action = if (nextStatus == ContentStatus.PAUSED) "PAUSED" else "RESUMED",
                        status = "INFO",
                        message = "${item.title} marked ${nextStatus.label}."
                    )
                    _snackbarMessage.value = "Item ${nextStatus.label.lowercase()}."
                },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Status update failed." }
            )
        }
    }

    fun saveCreativeEdits(
        item: ContentItem,
        title: String,
        hook: String,
        script: String,
        caption: String,
        coverTitle: String
    ) {
        viewModelScope.launch {
            repository.updateContentCreativeFields(
                itemId = item.id,
                title = title,
                hook = hook,
                scriptOrBody = script,
                visualDirection = item.visualDirection,
                slides = item.slides,
                caption = caption,
                hashtags = item.hashtags,
                coverTitle = coverTitle,
                ctaText = item.ctaText
            ).fold(
                onSuccess = { _snackbarMessage.value = "Saved edits on device." },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Save failed." }
            )
        }
    }

    fun deleteContentItem(itemId: String) {
        viewModelScope.launch {
            repository.deleteContentItem(itemId).fold(
                onSuccess = { _snackbarMessage.value = "Deleted from library." },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Delete failed." }
            )
        }
    }

    fun researchTrends(focusArea: String) {
        viewModelScope.launch {
            _trendGenState.value = ActionState.Loading("Analyzing trading engagement patterns...")
            try {
                val existingItems = (contentItemsState.value as? UiState.Success)?.data.orEmpty()
                val conn = igConnectionState.value
                val summary = if (conn.connected) {
                    "Connected ${conn.username}, ${conn.followersCount} followers, recent reach: ${_metricsState.value.getOrNull(2)?.value ?: "N/A"}"
                } else {
                    "Account @tradewithnoor111 in Trading & Financial Markets niche (Instagram not connected yet)"
                }
                val trends = aiContentService.researchTradingTrends(
                    userId = "owner",
                    existingTitles = existingItems.map { it.title },
                    focusArea = focusArea,
                    accountSummary = summary
                )
                repository.saveTrendItems(trends)
                _trendGenState.value = ActionState.Success(trends)
                _snackbarMessage.value = "Generated ${trends.size} original trend ideas."
            } catch (e: TimeoutCancellationException) {
                _trendGenState.value = ActionState.Error("Trend research timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Trend research failed", e)
                _trendGenState.value = ActionState.Error(e.localizedMessage ?: "Trend research failed.")
            }
        }
    }

    fun convertTrendToDraft(trend: TrendItem) {
        val profile = (userProfileState.value as? UiState.Success)?.data
        val lang = StudioLanguage.fromRaw(profile?.preferredLanguage)
        val voice = VoiceGender.fromRaw(profile?.preferredVoiceGender)
        when (ContentType.fromRaw(trend.formatType)) {
            ContentType.REEL -> generateReel("Trending Trading Reels", "${trend.topic}: ${trend.hookIdea}", lang, voice)
            ContentType.CAROUSEL -> generateCarousel(trend.topic, 6, lang)
            ContentType.POST -> generatePost("Trading Psychology", "Educational Infographic", trend.topic, lang)
            ContentType.STORY -> generateStory("Trading Poll", trend.topic, lang)
        }
    }

    fun deleteTrend(trendId: String) {
        viewModelScope.launch {
            repository.deleteTrendItem(trendId)
        }
    }

    fun generateDailyManagerPlan() {
        viewModelScope.launch {
            _managerPlanState.value = ActionState.Loading("AI Manager planning today's 2-post slate...")
            try {
                val profile = (userProfileState.value as? UiState.Success)?.data
                val existing = (contentItemsState.value as? UiState.Success)?.data.orEmpty()
                val lang = StudioLanguage.fromRaw(profile?.preferredLanguage)
                val voice = VoiceGender.fromRaw(profile?.preferredVoiceGender)
                val target = (profile?.dailyPostTarget ?: 2L).toInt()
                val conn = igConnectionState.value
                val metricsSummary = if (conn.connected) {
                    "Live Instagram connected (${conn.username}, ${conn.followersCount} followers)"
                } else {
                    "Instagram not connected yet — optimizing for saves, shares & 3s hook retention."
                }
                val bundle = aiContentService.generateDailyManagerPlan(
                    userId = "owner",
                    existingTitles = existing.map { it.title },
                    language = lang,
                    voiceGender = voice,
                    accountMetricsSummary = metricsSummary,
                    dailyTarget = target
                )
                _managerPlanState.value = ActionState.Success(bundle)
            } catch (e: TimeoutCancellationException) {
                _managerPlanState.value = ActionState.Error("AI Content Manager timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Manager failed", e)
                _managerPlanState.value = ActionState.Error(e.localizedMessage ?: "AI Manager planning failed.")
            }
        }
    }

    fun approveDailyManagerPlan(bundle: DailyPlanBundle) {
        viewModelScope.launch {
            bundle.plannedItems.forEach { item ->
                repository.createContentItem(item.copy(status = ContentStatus.SCHEDULED.name))
            }
            _snackbarMessage.value = "Scheduled ${bundle.plannedItems.size} daily items into Calendar & Queue."
            _managerPlanState.value = ActionState.Idle
        }
    }

    fun publishItemToInstagram(item: ContentItem, publicHttpsUrl: String) {
        viewModelScope.launch {
            _publishBannerState.value = ActionState.Loading("Uploading & publishing via Meta Instagram Graph API...")
            val paused = (userProfileState.value as? UiState.Success)?.data?.automationPaused ?: false
            val urls = publicHttpsUrl.split(",").map { it.trim() }.filter { it.isNotBlank() }
            when (val outcome = publisherService.publishItem(item, igConnectionState.value, paused, urls)) {
                is PublishOutcome.Published -> {
                    _publishBannerState.value = ActionState.Success(outcome.message)
                    _snackbarMessage.value = outcome.message
                }
                is PublishOutcome.BlockedOrUnsupported -> {
                    _publishBannerState.value = ActionState.Error("${outcome.reason} ${outcome.actionHint}")
                }
                is PublishOutcome.Failed -> {
                    _publishBannerState.value = ActionState.Error(outcome.errorMessage)
                }
            }
        }
    }

    fun toggleAutomationPaused() {
        viewModelScope.launch {
            val profile = repository.getUserProfileOnce()
            val nextPaused = !profile.automationPaused
            repository.updateUserSettings(
                displayName = profile.displayName,
                instagramHandle = profile.instagramHandle,
                dailyPostTarget = profile.dailyPostTarget,
                automationPaused = nextPaused,
                autopilotEnabled = !nextPaused,
                autoRenderReels = profile.autoRenderReels,
                preferredLanguage = StudioLanguage.fromRaw(profile.preferredLanguage),
                preferredVoiceGender = VoiceGender.fromRaw(profile.preferredVoiceGender)
            ).fold(
                onSuccess = {
                    AutopilotScheduler.syncSchedule(appContext, !nextPaused, forceUpdate = true)
                    repository.appendPublishLog(
                        contentItemId = "workspace",
                        contentTitle = "Automation Engine",
                        contentType = "SYSTEM",
                        action = if (nextPaused) "PAUSED" else "RESUMED",
                        status = "INFO",
                        message = if (nextPaused) "Auto-publishing paused by owner." else "Auto-publishing & Autopilot resumed."
                    )
                    _snackbarMessage.value = if (nextPaused) "Automation paused." else "Automation resumed."
                },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Failed updating automation." }
            )
        }
    }

    fun updateSettings(
        displayName: String,
        instagramHandle: String,
        dailyTarget: Long,
        autopilotEnabled: Boolean,
        autoRenderReels: Boolean,
        language: StudioLanguage,
        voiceGender: VoiceGender
    ) {
        viewModelScope.launch {
            repository.updateUserSettings(
                displayName = displayName,
                instagramHandle = instagramHandle,
                dailyPostTarget = dailyTarget,
                automationPaused = !autopilotEnabled,
                autopilotEnabled = autopilotEnabled,
                autoRenderReels = autoRenderReels,
                preferredLanguage = language,
                preferredVoiceGender = voiceGender
            ).fold(
                onSuccess = {
                    AutopilotScheduler.syncSchedule(appContext, autopilotEnabled, forceUpdate = true)
                    _snackbarMessage.value = "Studio & Autopilot settings saved."
                },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Failed saving settings." }
            )
        }
    }

    fun savePublicMediaBaseUrl(url: String) {
        viewModelScope.launch {
            oAuthManager.savePublicMediaBaseUrl(url)
            _snackbarMessage.value = "Media CDN Base URL saved."
        }
    }

    fun updateBrandKit(
        brandName: String,
        username: String,
        tagline: String,
        primaryHex: String,
        accentHex: String,
        bgHex: String,
        watermarkPos: WatermarkPosition,
        opacity: Double,
        disclaimer: String
    ) {
        viewModelScope.launch {
            repository.updateBrandKit(
                brandName = brandName,
                username = username,
                tagline = tagline,
                primaryColorHex = primaryHex,
                accentColorHex = accentHex,
                backgroundColorHex = bgHex,
                watermarkPosition = watermarkPos,
                watermarkOpacity = opacity,
                defaultDisclaimer = disclaimer
            ).fold(
                onSuccess = { _snackbarMessage.value = "Brand Kit updated." },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Brand Kit update failed." }
            )
        }
    }

    suspend fun buildOAuthIntent(metaAppId: String): Result<Intent> =
        oAuthManager.buildOAuthAuthorizationIntent(metaAppId)

    fun handleOAuthCallback(uri: Uri) {
        viewModelScope.launch {
            oAuthManager.handleOAuthRedirectUri(uri).fold(
                onSuccess = { state ->
                    repository.appendPublishLog(
                        contentItemId = "oauth",
                        contentTitle = state.username,
                        contentType = "OAUTH",
                        action = "OAUTH_CONNECTED",
                        status = "SUCCESS",
                        message = "Connected ${state.username} via official Meta OAuth."
                    )
                    syncInstagramMetrics()
                    _snackbarMessage.value = "Connected ${state.username} via Meta OAuth!"
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Meta OAuth failed."
                }
            )
        }
    }

    fun connectWithManualToken(token: String) {
        viewModelScope.launch {
            _publishBannerState.value = ActionState.Loading("Verifying Meta Graph API token...")
            oAuthManager.connectWithAccessToken(token).fold(
                onSuccess = { state ->
                    _publishBannerState.value = ActionState.Success("Connected ${state.username}")
                    repository.appendPublishLog(
                        contentItemId = "oauth",
                        contentTitle = state.username,
                        contentType = "OAUTH",
                        action = "OAUTH_CONNECTED",
                        status = "SUCCESS",
                        message = "Authorized ${state.username} (${state.accountType})."
                    )
                    syncInstagramMetrics()
                },
                onFailure = { err ->
                    _publishBannerState.value = ActionState.Error(err.localizedMessage ?: "Token rejected by Meta API.")
                }
            )
        }
    }

    fun refreshInstagramToken() {
        viewModelScope.launch {
            oAuthManager.refreshLongLivedToken().fold(
                onSuccess = {
                    repository.appendPublishLog(
                        contentItemId = "oauth",
                        contentTitle = igConnectionState.value.username,
                        contentType = "OAUTH",
                        action = "OAUTH_REFRESHED",
                        status = "SUCCESS",
                        message = "Extended long-lived Meta OAuth token expiry."
                    )
                    _snackbarMessage.value = "Meta OAuth token refreshed."
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Token refresh failed."
                }
            )
        }
    }

    fun syncInstagramMetrics() {
        viewModelScope.launch {
            oAuthManager.syncLiveMetricsAndMedia().fold(
                onSuccess = { (metrics, top) ->
                    _metricsState.value = metrics
                    _topMediaState.value = top
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Instagram insights sync failed."
                }
            )
        }
    }

    fun disconnectInstagram() {
        viewModelScope.launch {
            oAuthManager.disconnect()
            _metricsState.value = emptyList()
            _topMediaState.value = emptyList()
            _snackbarMessage.value = "Instagram account disconnected."
        }
    }

    fun evaluateMetaPermissions(state: InstagramConnectionState) =
        oAuthManager.evaluatePermissionReadiness(state)

    override fun onCleared() {
        super.onCleared()
        aiMediaService.shutdown()
    }

    companion object {
        fun provideFactory(): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val repository = StudioRepository(app)
                val aiContent = AiContentService()
                val aiMedia = AiMediaService(app)
                val oAuthManager = InstagramOAuthManager(app)
                val publisherService = InstagramPublisherService(repository = repository)
                val autopilotEngine = AutopilotEngine(
                    context = app,
                    repository = repository,
                    aiContentService = aiContent,
                    aiMediaService = aiMedia,
                    oAuthManager = oAuthManager,
                    publisherService = publisherService
                )
                StudioViewModel(
                    appContext = app,
                    repository = repository,
                    aiContentService = aiContent,
                    aiMediaService = aiMedia,
                    oAuthManager = oAuthManager,
                    publisherService = publisherService,
                    autopilotEngine = autopilotEngine
                )
            }
        }
    }
}
