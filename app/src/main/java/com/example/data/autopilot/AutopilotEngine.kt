package com.example.data.autopilot

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.ai.AiContentService
import com.example.data.ai.AiMediaService
import com.example.data.instagram.InstagramOAuthManager
import com.example.data.instagram.InstagramPublisherService
import com.example.data.instagram.PublishOutcome
import com.example.data.local.StudioRepository
import com.example.data.model.ContentStatus
import com.example.data.model.ContentType
import com.example.data.model.StudioLanguage
import com.example.data.model.VoiceGender
import kotlinx.coroutines.CancellationException
import java.io.File
import java.util.Calendar

private const val TAG = "AutopilotEngine"
private const val CHANNEL_ID = "noor_autopilot_channel"

data class AutopilotReport(
    val createdCount: Int,
    val renderedCount: Int,
    val publishedCount: Int,
    val summary: String
)

class AutopilotEngine(
    private val context: Context,
    private val repository: StudioRepository,
    private val aiContentService: AiContentService,
    private val aiMediaService: AiMediaService,
    private val oAuthManager: InstagramOAuthManager,
    private val publisherService: InstagramPublisherService
) {
    suspend fun runAutopilotCycle(
        publishNowIfConnected: Boolean = false,
        onProgress: (String) -> Unit = {}
    ): AutopilotReport {
        repository.ensureWorkspaceInitialized()
        val profile = repository.getUserProfileOnce()
        val brandKit = repository.getBrandKitOnce()

        if (!profile.autopilotEnabled || profile.automationPaused) {
            return AutopilotReport(
                createdCount = 0,
                renderedCount = 0,
                publishedCount = 0,
                summary = "Autopilot is currently paused."
            )
        }

        val now = System.currentTimeMillis()
        val startOfDay = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val existingItems = repository.getContentItemsOnce()
        val todayCount = existingItems.count {
            it.createdAtMs >= startOfDay || it.scheduledEpochMs >= startOfDay
        }
        val target = profile.dailyPostTarget.toInt().coerceIn(1, 5)
        var createdCount = 0
        var renderedCount = 0
        var publishedCount = 0

        val igConnection = oAuthManager.getCurrentConnection()

        // 1. Auto-plan & generate today's missing posts/Reels if quota not met
        if (todayCount < target) {
            onProgress("Autopilot planning today's trading Reels & Posts with Gemini AI...")
            val lang = StudioLanguage.fromRaw(profile.preferredLanguage)
            val voice = VoiceGender.fromRaw(profile.preferredVoiceGender)
            val needed = (target - todayCount).coerceAtLeast(1)
            val metricsSummary = if (igConnection.connected) {
                "Connected ${igConnection.username}, ${igConnection.followersCount} followers"
            } else {
                "Account @tradewithnoor111 trading niche, focus on high-retention Reels & save-worthy Carousels"
            }

            try {
                val bundle = aiContentService.generateDailyManagerPlan(
                    userId = "owner",
                    existingTitles = existingItems.map { it.title },
                    language = lang,
                    voiceGender = voice,
                    accountMetricsSummary = metricsSummary,
                    dailyTarget = target
                )
                bundle.plannedItems.take(needed).forEachIndexed { idx, planned ->
                    val slotEpoch = if (publishNowIfConnected && idx == 0) {
                        now
                    } else {
                        now + (idx * 6L * 3600_000L)
                    }
                    val scheduled = planned.copy(
                        status = ContentStatus.SCHEDULED.name,
                        scheduledEpochMs = slotEpoch
                    )
                    val newId = repository.createContentItem(scheduled).getOrNull()
                    if (!newId.isNullOrBlank()) {
                        createdCount++
                        repository.appendPublishLog(
                            contentItemId = newId,
                            contentTitle = scheduled.title,
                            contentType = scheduled.contentType,
                            action = "AUTOPILOT_DRAFTED",
                            status = "INFO",
                            message = "Autopilot generated & scheduled ${scheduled.parsedType.label} for ${scheduled.bestTimeLabel}."
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Autopilot AI planning failed", e)
                repository.appendPublishLog(
                    contentItemId = "autopilot",
                    contentTitle = "Autopilot AI Planner",
                    contentType = "SYSTEM",
                    action = "AUTOPILOT_WARN",
                    status = "WARNING",
                    message = e.localizedMessage ?: "Gemini planner skipped this cycle."
                )
            }
        }

        // 2. Auto-render 9:16 MP4 Reels & branded PNGs for scheduled items missing rendered media
        val updatedItems = repository.getContentItemsOnce()
        val toRender = updatedItems.filter { item ->
            (item.parsedStatus == ContentStatus.SCHEDULED || item.parsedStatus == ContentStatus.APPROVED) &&
                (item.renderedMediaPath.isNullOrBlank() || !File(item.renderedMediaPath).exists())
        }

        if (profile.autoRenderReels) {
            for (item in toRender) {
                onProgress("Rendering ${item.parsedType.label}: ${item.title.take(28)}...")
                val bgBmp = try {
                    // Best-effort AI artwork; falls back cleanly to branded purple canvas if quota unavailable
                    aiMediaService.generateAiArtwork(
                        prompt = "${item.title} ${item.visualDirection}",
                        portrait9x16 = item.parsedType == ContentType.REEL || item.parsedType == ContentType.STORY
                    ).getOrNull()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }

                val renderRes = if (item.parsedType == ContentType.REEL) {
                    aiMediaService.exportReelMp4(item, brandKit, bgBmp)
                } else {
                    aiMediaService.renderBrandedGraphicPng(item, brandKit, bgBmp, 0)
                }
                bgBmp?.recycle()

                renderRes.onSuccess { exported ->
                    renderedCount++
                    repository.updateContentQueueState(
                        itemId = item.id,
                        status = ContentStatus.SCHEDULED,
                        renderedMediaPath = exported.filePath
                    )
                    repository.appendPublishLog(
                        contentItemId = item.id,
                        contentTitle = item.title,
                        contentType = item.contentType,
                        action = "AUTOPILOT_RENDERED",
                        status = "SUCCESS",
                        message = exported.summaryLabel
                    )
                }.onFailure { err ->
                    Log.w(TAG, "Autopilot render failed for ${item.title}", err)
                }
            }
        }

        // 3. Auto-publish due items when Instagram is connected via Meta OAuth
        val readyToPublish = repository.getContentItemsOnce().filter { item ->
            item.parsedStatus == ContentStatus.SCHEDULED &&
                (item.scheduledEpochMs <= System.currentTimeMillis() ||
                    (publishNowIfConnected && item.parsedType == ContentType.REEL))
        }

        if (igConnection.connected && readyToPublish.isNotEmpty()) {
            for (item in readyToPublish) {
                onProgress("Auto-publishing ${item.parsedType.label} to ${igConnection.username}...")
                val outcome = publisherService.publishItem(
                    item = item,
                    connection = igConnection,
                    automationPaused = profile.automationPaused
                )
                if (outcome is PublishOutcome.Published) {
                    publishedCount++
                }
            }
        }

        repository.markAutopilotRun()

        val summary = buildString {
            append("Autopilot complete: ")
            append("$createdCount generated, $renderedCount rendered")
            if (igConnection.connected) {
                append(", $publishedCount published to ${igConnection.username}.")
            } else {
                append(". Connect Instagram in Settings for auto-publishing.")
            }
        }
        postStatusNotification(summary)
        return AutopilotReport(createdCount, renderedCount, publishedCount, summary)
    }

    private fun postStatusNotification(message: String) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Noor Autopilot",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Autonomous Reel creation & Instagram publishing updates"
                }
                nm.createNotificationChannel(channel)
            }
            val notif = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Noor Social AI Autopilot")
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(1110, notif)
        } catch (e: Exception) {
            Log.w(TAG, "Notification skipped", e)
        }
    }
}
