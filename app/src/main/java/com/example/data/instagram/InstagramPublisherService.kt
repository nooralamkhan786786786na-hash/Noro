package com.example.data.instagram

import android.util.Log
import com.example.data.local.StudioRepository
import com.example.data.model.ContentItem
import com.example.data.model.ContentStatus
import com.example.data.model.ContentType
import com.example.data.model.InstagramConnectionState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import java.io.File

private const val TAG = "InstagramPublisher"

sealed interface PublishOutcome {
    data class Published(val igMediaId: String, val message: String) : PublishOutcome
    data class BlockedOrUnsupported(val reason: String, val actionHint: String) : PublishOutcome
    data class Failed(val errorMessage: String, val retryScheduled: Boolean, val rateLimited: Boolean) : PublishOutcome
}

class InstagramPublisherService(
    apiOverride: InstagramGraphApi? = null,
    private val repository: StudioRepository
) {
    private val api: InstagramGraphApi by lazy { apiOverride ?: InstagramGraphApi.create() }
    /**
     * Publishes an approved/scheduled ContentItem using the official Meta Instagram Graph API v21.0.
     * - For REELS: Supports direct binary Resumable Upload (`upload_type=resumable` -> `rupload.facebook.com`)
     *   for locally rendered 9:16 MP4 files, OR an explicit public HTTPS `video_url`.
     * - For POST / CAROUSEL / STORY: Uses public HTTPS `image_url` (or configured `publicMediaBaseUrl` + filename).
     * - Enforces pause state, OAuth token presence/expiry, permissions, rate-limit, and Creator Story limits.
     */
    suspend fun publishItem(
        item: ContentItem,
        connection: InstagramConnectionState,
        automationPaused: Boolean,
        publicMediaUrls: List<String> = emptyList()
    ): PublishOutcome {
        if (automationPaused) {
            repository.appendPublishLog(
                contentItemId = item.id,
                contentTitle = item.title,
                contentType = item.contentType,
                action = "PAUSED",
                status = "WARNING",
                message = "Publishing skipped because automation is currently paused."
            )
            return PublishOutcome.BlockedOrUnsupported(
                reason = "Automation is paused.",
                actionHint = "Resume automation in Dashboard, Queue, or Settings to publish."
            )
        }

        if (!connection.connected || connection.accessToken.isBlank() || connection.igUserId.isBlank()) {
            val msg = "Instagram account @tradewithnoor111 is not authorized via official Meta OAuth."
            repository.appendPublishLog(
                contentItemId = item.id,
                contentTitle = item.title,
                contentType = item.contentType,
                action = "FAILED",
                status = "ERROR",
                message = msg,
                httpCode = 401
            )
            return PublishOutcome.BlockedOrUnsupported(
                reason = msg,
                actionHint = "Connect your Instagram account via Meta OAuth in Settings."
            )
        }

        if (connection.tokenExpiresAtMs in 1..System.currentTimeMillis()) {
            val msg = "Meta OAuth access token expired. Refresh or re-authorize OAuth."
            repository.updateContentQueueState(
                itemId = item.id,
                status = ContentStatus.FAILED,
                publishError = msg,
                retryCount = item.retryCount
            )
            repository.appendPublishLog(
                contentItemId = item.id,
                contentTitle = item.title,
                contentType = item.contentType,
                action = "FAILED",
                status = "ERROR",
                message = msg,
                httpCode = 401
            )
            return PublishOutcome.BlockedOrUnsupported(
                reason = msg,
                actionHint = "Tap Refresh Token or Reconnect OAuth in Settings."
            )
        }

        if (item.parsedType == ContentType.STORY && connection.accountType.equals("CREATOR", ignoreCase = true)) {
            val msg = "Meta Graph API Stories publishing requires an Instagram Business account (Creator accounts do not support automated Story publishing via API)."
            repository.appendPublishLog(
                contentItemId = item.id,
                contentTitle = item.title,
                contentType = item.contentType,
                action = "FAILED",
                status = "WARNING",
                message = msg,
                httpCode = 400
            )
            return PublishOutcome.BlockedOrUnsupported(
                reason = msg,
                actionHint = "Use the 1-tap Share to Instagram button on the exported 9:16 Story PNG, or switch account type to Business."
            )
        }

        val hasPublishPermission = connection.grantedPermissions.isEmpty() ||
            connection.grantedPermissions.any {
                it == "instagram_content_publish" || it == "instagram_business_content_publish"
            }
        if (!hasPublishPermission) {
            val msg = "Missing Meta permission `instagram_content_publish`. Awaiting Meta App Review approval."
            repository.appendPublishLog(
                contentItemId = item.id,
                contentTitle = item.title,
                contentType = item.contentType,
                action = "FAILED",
                status = "WARNING",
                message = msg,
                httpCode = 403
            )
            return PublishOutcome.BlockedOrUnsupported(
                reason = msg,
                actionHint = "Submit `instagram_content_publish` for Meta App Review in your Meta App Dashboard."
            )
        }

        if (connection.quotaUsageCount >= connection.quotaTotalLimit) {
            val msg = "Meta 24h Content Publishing Limit reached (${connection.quotaUsageCount}/${connection.quotaTotalLimit})."
            repository.appendPublishLog(
                contentItemId = item.id,
                contentTitle = item.title,
                contentType = item.contentType,
                action = "API_RATE_LIMIT",
                status = "WARNING",
                message = msg,
                httpCode = 429
            )
            return PublishOutcome.Failed(msg, retryScheduled = true, rateLimited = true)
        }

        val explicitUrls = publicMediaUrls.filter { it.startsWith("https://", ignoreCase = true) }
        val localFile = item.renderedMediaPath
            ?.takeIf { it.isNotBlank() }
            ?.let { File(it) }
            ?.takeIf { it.exists() && it.length() > 0L }

        val derivedBaseUrls = if (explicitUrls.isEmpty() && localFile != null && connection.publicMediaBaseUrl.startsWith("https://", ignoreCase = true)) {
            listOf("${connection.publicMediaBaseUrl.trimEnd('/')}/${localFile.name}")
        } else {
            emptyList()
        }
        val validUrls = (explicitUrls + derivedBaseUrls).distinct()

        val useResumableReelUpload = item.parsedType == ContentType.REEL && validUrls.isEmpty() && localFile != null
        if (!useResumableReelUpload && validUrls.isEmpty()) {
            val msg = if (item.parsedType == ContentType.REEL) {
                "Render the 9:16 MP4 Reel first (or provide a public HTTPS video URL) so Meta Graph API can upload it."
            } else {
                "Meta Graph API requires a public HTTPS `image_url` for Feed Posts & Carousels. Provide an HTTPS URL (or Base CDN URL in Settings), or use 1-tap Share to Instagram."
            }
            repository.appendPublishLog(
                contentItemId = item.id,
                contentTitle = item.title,
                contentType = item.contentType,
                action = "FAILED",
                status = "WARNING",
                message = msg,
                httpCode = 400
            )
            return PublishOutcome.BlockedOrUnsupported(
                reason = msg,
                actionHint = if (item.parsedType == ContentType.REEL) {
                    "Tap Export 9:16 MP4 or Run Autopilot so the Reel file is rendered on device."
                } else {
                    "Enter a public HTTPS image URL in Queue, configure Media CDN Base URL in Settings, or tap Share PNG to Instagram."
                }
            )
        }

        val fullCaption = buildString {
            append(item.caption)
            if (item.riskDisclaimer.isNotBlank()) {
                append("\n\n")
                append(item.riskDisclaimer)
            }
            if (item.hashtags.isNotEmpty()) {
                append("\n\n")
                append(item.hashtags.joinToString(" "))
            }
        }.take(2200)

        return try {
            repository.updateContentQueueState(
                itemId = item.id,
                status = ContentStatus.PUBLISHING,
                publishError = ""
            )

            val containerId = when (item.parsedType) {
                ContentType.REEL -> {
                    if (useResumableReelUpload && localFile != null) {
                        val initResp = api.createMediaContainer(
                            igUserId = connection.igUserId,
                            mediaType = "REELS",
                            uploadType = "resumable",
                            caption = fullCaption,
                            shareToFeed = true,
                            accessToken = connection.accessToken
                        )
                        if (!initResp.isSuccessful || initResp.body() == null) {
                            return handleApiFailure(item, initResp.code(), initResp.errorBody()?.string().orEmpty())
                        }
                        val body = initResp.body()!!
                        val uploadUri = body.uri?.takeIf { it.startsWith("https://") }
                            ?: "https://rupload.facebook.com/ig-api-upload/v21.0/${body.id}"

                        repository.appendPublishLog(
                            contentItemId = item.id,
                            contentTitle = item.title,
                            contentType = item.contentType,
                            action = "RUPLOAD_STARTED",
                            status = "INFO",
                            message = "Uploading local 9:16 MP4 (${localFile.length() / 1024} KB) to Meta resumable endpoint..."
                        )

                        val uploadResult = InstagramGraphApi.uploadVideoToRupload(
                            uploadUri = uploadUri,
                            accessToken = connection.accessToken,
                            file = localFile
                        )
                        if (uploadResult.isFailure) {
                            val err = uploadResult.exceptionOrNull()?.localizedMessage ?: "Binary Reel upload failed."
                            return handleApiFailure(item, 400, err)
                        }
                        body.id
                    } else {
                        val resp = api.createMediaContainer(
                            igUserId = connection.igUserId,
                            mediaType = "REELS",
                            videoUrl = validUrls.first(),
                            caption = fullCaption,
                            shareToFeed = true,
                            accessToken = connection.accessToken
                        )
                        if (!resp.isSuccessful || resp.body() == null) {
                            return handleApiFailure(item, resp.code(), resp.errorBody()?.string().orEmpty())
                        }
                        resp.body()!!.id
                    }
                }
                ContentType.POST -> {
                    val resp = api.createMediaContainer(
                        igUserId = connection.igUserId,
                        imageUrl = validUrls.first(),
                        caption = fullCaption,
                        accessToken = connection.accessToken
                    )
                    if (!resp.isSuccessful || resp.body() == null) {
                        return handleApiFailure(item, resp.code(), resp.errorBody()?.string().orEmpty())
                    }
                    resp.body()!!.id
                }
                ContentType.STORY -> {
                    val resp = api.createMediaContainer(
                        igUserId = connection.igUserId,
                        mediaType = "STORIES",
                        imageUrl = validUrls.first(),
                        accessToken = connection.accessToken
                    )
                    if (!resp.isSuccessful || resp.body() == null) {
                        return handleApiFailure(item, resp.code(), resp.errorBody()?.string().orEmpty())
                    }
                    resp.body()!!.id
                }
                ContentType.CAROUSEL -> {
                    val childIds = mutableListOf<String>()
                    for (slideUrl in validUrls.take(10)) {
                        val childResp = api.createMediaContainer(
                            igUserId = connection.igUserId,
                            imageUrl = slideUrl,
                            isCarouselItem = true,
                            accessToken = connection.accessToken
                        )
                        if (!childResp.isSuccessful || childResp.body() == null) {
                            return handleApiFailure(item, childResp.code(), childResp.errorBody()?.string().orEmpty())
                        }
                        childIds.add(childResp.body()!!.id)
                    }
                    val parentResp = api.createMediaContainer(
                        igUserId = connection.igUserId,
                        mediaType = "CAROUSEL",
                        children = childIds.joinToString(","),
                        caption = fullCaption,
                        accessToken = connection.accessToken
                    )
                    if (!parentResp.isSuccessful || parentResp.body() == null) {
                        return handleApiFailure(item, parentResp.code(), parentResp.errorBody()?.string().orEmpty())
                    }
                    parentResp.body()!!.id
                }
            }

            repository.updateContentQueueState(
                itemId = item.id,
                status = ContentStatus.PUBLISHING,
                igContainerId = containerId
            )
            repository.appendPublishLog(
                contentItemId = item.id,
                contentTitle = item.title,
                contentType = item.contentType,
                action = "CONTAINER_CREATED",
                status = "INFO",
                message = "Meta media container $containerId created. Polling processing status...",
                httpCode = 200
            )

            var ready = false
            for (attempt in 1..8) {
                val statusResp = api.getContainerStatus(containerId, accessToken = connection.accessToken)
                val statusCode = statusResp.body()?.statusCode
                if (statusCode == "FINISHED" || statusCode == "PUBLISHED") {
                    ready = true
                    break
                }
                if (statusCode == "ERROR" || statusCode == "EXPIRED") {
                    val err = "Container $containerId failed processing: ${statusResp.body()?.status ?: statusCode}"
                    return handleApiFailure(item, 400, err)
                }
                delay(2500L)
            }

            if (!ready) {
                val err = "Container $containerId still processing on Meta servers. Retry publish shortly."
                return handleApiFailure(item, 202, err)
            }

            val publishResp = api.publishContainer(
                igUserId = connection.igUserId,
                creationId = containerId,
                accessToken = connection.accessToken
            )
            if (!publishResp.isSuccessful || publishResp.body() == null) {
                return handleApiFailure(item, publishResp.code(), publishResp.errorBody()?.string().orEmpty())
            }

            val publishedId = publishResp.body()!!.id
            repository.updateContentQueueState(
                itemId = item.id,
                status = ContentStatus.PUBLISHED,
                igContainerId = containerId,
                igMediaId = publishedId,
                publishError = ""
            )
            repository.appendPublishLog(
                contentItemId = item.id,
                contentTitle = item.title,
                contentType = item.contentType,
                action = "PUBLISHED",
                status = "SUCCESS",
                message = "Published to ${connection.username}! Instagram Media ID: $publishedId",
                httpCode = 200
            )
            PublishOutcome.Published(publishedId, "Published to ${connection.username} (Media ID: $publishedId)")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Graph API publish exception", e)
            handleApiFailure(item, 500, e.localizedMessage ?: "Network failure")
        }
    }

    private suspend fun handleApiFailure(
        item: ContentItem,
        httpCode: Int,
        rawError: String
    ): PublishOutcome {
        val parsed = InstagramOAuthManager.parseMetaError(rawError)
        val isRateLimited = httpCode == 429 ||
            parsed.contains("Code 4:") ||
            parsed.contains("Code 32:") ||
            parsed.contains("Code 613:")
        val nextRetry = (item.retryCount + 1L).coerceAtMost(10L)
        val canRetry = item.retryCount < 3L

        repository.updateContentQueueState(
            itemId = item.id,
            status = ContentStatus.FAILED,
            publishError = parsed.take(480),
            retryCount = nextRetry
        )
        repository.appendPublishLog(
            contentItemId = item.id,
            contentTitle = item.title,
            contentType = item.contentType,
            action = if (isRateLimited) "API_RATE_LIMIT" else if (canRetry) "RETRY_SCHEDULED" else "FAILED",
            status = "ERROR",
            message = "HTTP $httpCode: $parsed",
            httpCode = httpCode.toLong()
        )
        return PublishOutcome.Failed(
            errorMessage = parsed,
            retryScheduled = canRetry,
            rateLimited = isRateLimited
        )
    }
}
