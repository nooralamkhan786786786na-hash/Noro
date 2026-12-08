package com.example.data.local

import android.content.Context
import com.example.data.model.BrandKit
import com.example.data.model.ContentItem
import com.example.data.model.ContentStatus
import com.example.data.model.PublishLog
import com.example.data.model.StudioLanguage
import com.example.data.model.TrendItem
import com.example.data.model.UserProfile
import com.example.data.model.VoiceGender
import com.example.data.model.WatermarkPosition
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

class StudioRepository(
    private val dao: StudioDao
) {
    constructor(context: Context) : this(StudioDatabase.getInstance(context).studioDao())

    suspend fun ensureWorkspaceInitialized(): Result<Unit> = withContext(Dispatchers.IO) {
        return@withContext try {
            val now = System.currentTimeMillis()
            if (dao.getUserProfileOnce() == null) {
                val defaultProfile = UserProfileEntity(
                    id = "owner",
                    userId = "owner",
                    email = "owner@noorsocial.ai",
                    displayName = "Noor",
                    instagramHandle = "@tradewithnoor111",
                    niche = "Trading & Financial Markets",
                    dailyPostTarget = 2L,
                    automationPaused = false,
                    autopilotEnabled = true,
                    autoRenderReels = true,
                    lastAutopilotRunMs = 0L,
                    preferredLanguage = StudioLanguage.ROMAN_HINDI.name,
                    preferredVoiceGender = VoiceGender.MALE.name,
                    createdAtMs = now,
                    updatedAtMs = now
                )
                dao.upsertUserProfile(defaultProfile)
            }
            if (dao.getBrandKitOnce() == null) {
                val defaultKit = BrandKit()
                dao.upsertBrandKit(
                    BrandKitEntity(
                        id = "default",
                        userId = "owner",
                        brandName = defaultKit.brandName,
                        username = defaultKit.username,
                        tagline = defaultKit.tagline,
                        primaryColorHex = defaultKit.primaryColorHex,
                        accentColorHex = defaultKit.accentColorHex,
                        backgroundColorHex = defaultKit.backgroundColorHex,
                        watermarkPosition = defaultKit.watermarkPosition,
                        watermarkOpacity = defaultKit.watermarkOpacity,
                        defaultDisclaimer = defaultKit.defaultDisclaimer,
                        createdAtMs = now,
                        updatedAtMs = now
                    )
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeUserProfile(): Flow<UserProfile?> =
        dao.observeUserProfile().map { it?.toDomain() }.flowOn(Dispatchers.IO)

    suspend fun getUserProfileOnce(): UserProfile = withContext(Dispatchers.IO) {
        ensureWorkspaceInitialized()
        dao.getUserProfileOnce()?.toDomain() ?: UserProfile()
    }

    fun observeContentItems(): Flow<List<ContentItem>> =
        dao.observeContentItems().map { list -> list.map { it.toDomain() } }.flowOn(Dispatchers.IO)

    suspend fun getContentItemsOnce(): List<ContentItem> = withContext(Dispatchers.IO) {
        dao.getContentItemsOnce().map { it.toDomain() }
    }

    fun observeBrandKit(): Flow<BrandKit?> =
        dao.observeBrandKit().map { it?.toDomain() }.flowOn(Dispatchers.IO)

    suspend fun getBrandKitOnce(): BrandKit = withContext(Dispatchers.IO) {
        ensureWorkspaceInitialized()
        dao.getBrandKitOnce()?.toDomain() ?: BrandKit()
    }

    fun observeTrends(): Flow<List<TrendItem>> =
        dao.observeTrends().map { list -> list.map { it.toDomain() } }.flowOn(Dispatchers.IO)

    fun observePublishLogs(): Flow<List<PublishLog>> =
        dao.observePublishLogs().map { list -> list.map { it.toDomain() } }.flowOn(Dispatchers.IO)

    suspend fun createContentItem(item: ContentItem): Result<String> = withContext(Dispatchers.IO) {
        return@withContext try {
            val id = item.id.ifBlank { UUID.randomUUID().toString() }
            val now = System.currentTimeMillis()
            val entity = ContentItemEntity(
                id = id,
                userId = "owner",
                contentType = item.parsedType.name,
                category = item.category.ifBlank { "Trading" }.take(80),
                title = item.title.ifBlank { "Untitled Trading Asset" }.take(160),
                hook = item.hook.take(300),
                scriptOrBody = item.scriptOrBody.take(8000),
                visualDirection = item.visualDirection.take(4000),
                slides = item.slides.take(15).map { it.take(1000) },
                caption = item.caption.take(2500),
                hashtags = item.hashtags.take(35).map { it.take(64) },
                language = item.parsedLanguage.name,
                voiceGender = item.parsedVoiceGender.name,
                musicSuggestion = item.musicSuggestion.take(200),
                transitionStyle = item.transitionStyle.take(200),
                coverTitle = item.coverTitle.take(160),
                ctaText = item.ctaText.take(240),
                riskDisclaimer = item.riskDisclaimer.take(400),
                status = item.parsedStatus.name,
                scheduledEpochMs = item.scheduledEpochMs.coerceAtLeast(0L),
                bestTimeLabel = item.bestTimeLabel.ifBlank { "08:30 PM IST" }.take(64),
                renderedMediaPath = item.renderedMediaPath?.take(500),
                igContainerId = item.igContainerId?.take(128),
                igMediaId = item.igMediaId?.take(128),
                publishError = item.publishError?.take(500),
                retryCount = item.retryCount.coerceIn(0L, 10L),
                createdAtMs = item.createdAtMs.takeIf { it > 0L } ?: now,
                updatedAtMs = now
            )
            dao.upsertContentItem(entity)
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateContentCreativeFields(
        itemId: String,
        title: String,
        hook: String,
        scriptOrBody: String,
        visualDirection: String,
        slides: List<String>,
        caption: String,
        hashtags: List<String>,
        coverTitle: String,
        ctaText: String,
        renderedMediaPath: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        return@withContext try {
            val existing = dao.getContentItemById(itemId)
                ?: return@withContext Result.failure(IllegalStateException("Content item not found."))
            dao.upsertContentItem(
                existing.copy(
                    title = title.ifBlank { "Untitled Trading Asset" }.take(160),
                    hook = hook.take(300),
                    scriptOrBody = scriptOrBody.take(8000),
                    visualDirection = visualDirection.take(4000),
                    slides = slides.take(15).map { it.take(1000) },
                    caption = caption.take(2500),
                    hashtags = hashtags.take(35).map { it.take(64) },
                    coverTitle = coverTitle.take(160),
                    ctaText = ctaText.take(240),
                    renderedMediaPath = renderedMediaPath?.take(500) ?: existing.renderedMediaPath,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateContentQueueState(
        itemId: String,
        status: ContentStatus,
        scheduledEpochMs: Long? = null,
        bestTimeLabel: String? = null,
        igContainerId: String? = null,
        igMediaId: String? = null,
        publishError: String? = null,
        retryCount: Long? = null,
        renderedMediaPath: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        return@withContext try {
            val existing = dao.getContentItemById(itemId)
                ?: return@withContext Result.failure(IllegalStateException("Content item not found."))
            dao.upsertContentItem(
                existing.copy(
                    status = status.name,
                    scheduledEpochMs = scheduledEpochMs?.coerceAtLeast(0L) ?: existing.scheduledEpochMs,
                    bestTimeLabel = bestTimeLabel?.take(64) ?: existing.bestTimeLabel,
                    igContainerId = igContainerId?.take(128) ?: existing.igContainerId,
                    igMediaId = igMediaId?.take(128) ?: existing.igMediaId,
                    publishError = publishError?.take(500) ?: existing.publishError,
                    retryCount = retryCount?.coerceIn(0L, 10L) ?: existing.retryCount,
                    renderedMediaPath = renderedMediaPath?.take(500) ?: existing.renderedMediaPath,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteContentItem(itemId: String): Result<Unit> = withContext(Dispatchers.IO) {
        return@withContext try {
            dao.deleteContentItemById(itemId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateUserSettings(
        displayName: String,
        instagramHandle: String,
        dailyPostTarget: Long,
        automationPaused: Boolean,
        autopilotEnabled: Boolean,
        autoRenderReels: Boolean,
        preferredLanguage: StudioLanguage,
        preferredVoiceGender: VoiceGender
    ): Result<Unit> = withContext(Dispatchers.IO) {
        return@withContext try {
            ensureWorkspaceInitialized()
            val existing = dao.getUserProfileOnce() ?: UserProfileEntity()
            dao.upsertUserProfile(
                existing.copy(
                    displayName = displayName.ifBlank { "Noor" }.take(100),
                    instagramHandle = instagramHandle.ifBlank { "@tradewithnoor111" }.take(64),
                    dailyPostTarget = dailyPostTarget.coerceIn(1L, 10L),
                    automationPaused = automationPaused,
                    autopilotEnabled = autopilotEnabled,
                    autoRenderReels = autoRenderReels,
                    preferredLanguage = preferredLanguage.name,
                    preferredVoiceGender = preferredVoiceGender.name,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markAutopilotRun(timestampMs: Long = System.currentTimeMillis()) = withContext(Dispatchers.IO) {
        ensureWorkspaceInitialized()
        val existing = dao.getUserProfileOnce() ?: UserProfileEntity()
        dao.upsertUserProfile(
            existing.copy(
                lastAutopilotRunMs = timestampMs,
                updatedAtMs = timestampMs
            )
        )
    }

    suspend fun updateBrandKit(
        brandName: String,
        username: String,
        tagline: String,
        primaryColorHex: String,
        accentColorHex: String,
        backgroundColorHex: String,
        watermarkPosition: WatermarkPosition,
        watermarkOpacity: Double,
        defaultDisclaimer: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        return@withContext try {
            ensureWorkspaceInitialized()
            val existing = dao.getBrandKitOnce()
            val now = System.currentTimeMillis()
            dao.upsertBrandKit(
                BrandKitEntity(
                    id = "default",
                    userId = "owner",
                    brandName = brandName.ifBlank { "Noor Social AI" }.take(64),
                    username = username.ifBlank { "@tradewithnoor111" }.take(64),
                    tagline = tagline.take(160),
                    primaryColorHex = primaryColorHex.ifBlank { "#7C3AED" }.take(16),
                    accentColorHex = accentColorHex.ifBlank { "#C084FC" }.take(16),
                    backgroundColorHex = backgroundColorHex.ifBlank { "#0D061A" }.take(16),
                    watermarkPosition = watermarkPosition.name,
                    watermarkOpacity = watermarkOpacity.coerceIn(0.1, 1.0),
                    defaultDisclaimer = defaultDisclaimer.take(400),
                    createdAtMs = existing?.createdAtMs ?: now,
                    updatedAtMs = now
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveTrendItems(trends: List<TrendItem>): Result<Unit> = withContext(Dispatchers.IO) {
        return@withContext try {
            val now = System.currentTimeMillis()
            val entities = trends.take(10).map { t ->
                TrendItemEntity(
                    id = t.id.ifBlank { UUID.randomUUID().toString() },
                    userId = "owner",
                    topic = t.topic.ifBlank { "Trading Mindset Angle" }.take(160),
                    formatType = t.formatType,
                    hookIdea = t.hookIdea.take(300),
                    angleDescription = t.angleDescription.take(2000),
                    retentionScore = t.retentionScore.coerceIn(0L, 100L),
                    savePotential = t.savePotential,
                    duplicateWarning = t.duplicateWarning,
                    sourceNote = t.sourceNote.take(300),
                    createdAtMs = now,
                    updatedAtMs = now
                )
            }
            dao.insertTrends(entities)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteTrendItem(trendId: String): Result<Unit> = withContext(Dispatchers.IO) {
        return@withContext try {
            dao.deleteTrendById(trendId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun appendPublishLog(
        contentItemId: String,
        contentTitle: String,
        contentType: String,
        action: String,
        status: String,
        message: String,
        httpCode: Long = 200L
    ): Result<Unit> = withContext(Dispatchers.IO) {
        return@withContext try {
            val safeStatus = if (status in listOf("SUCCESS", "WARNING", "ERROR", "INFO")) status else "INFO"
            dao.insertPublishLog(
                PublishLogEntity(
                    id = UUID.randomUUID().toString(),
                    userId = "owner",
                    contentItemId = contentItemId.take(128),
                    contentTitle = contentTitle.take(160),
                    contentType = contentType.take(32),
                    action = action.ifBlank { "INFO" }.take(64),
                    status = safeStatus,
                    message = message.take(1000),
                    httpCode = httpCode.coerceIn(0L, 999L),
                    createdAtMs = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
