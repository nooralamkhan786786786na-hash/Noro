package com.example.data.instagram

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.InstagramConnectionState
import com.example.data.model.InstagramInsightMetric
import com.example.data.model.MetaPermissionRequirement
import com.example.data.model.StudioCatalog
import com.example.data.model.TopMediaInsight
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.UUID

private const val TAG = "InstagramOAuth"
private val Context.instagramDataStore by preferencesDataStore(name = "instagram_oauth_prefs")

class InstagramOAuthManager(
    private val context: Context,
    apiOverride: InstagramGraphApi? = null
) {
    private val api: InstagramGraphApi by lazy { apiOverride ?: InstagramGraphApi.create() }
    private object Keys {
        val CONNECTED = booleanPreferencesKey("connected")
        val META_APP_ID = stringPreferencesKey("meta_app_id")
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val IG_USER_ID = stringPreferencesKey("ig_user_id")
        val USERNAME = stringPreferencesKey("username")
        val ACCOUNT_TYPE = stringPreferencesKey("account_type")
        val FOLLOWERS = intPreferencesKey("followers_count")
        val FOLLOWS = intPreferencesKey("follows_count")
        val MEDIA_COUNT = intPreferencesKey("media_count")
        val PROFILE_PIC = stringPreferencesKey("profile_pic")
        val EXPIRES_AT = longPreferencesKey("expires_at_ms")
        val PERMISSIONS = stringPreferencesKey("granted_permissions")
        val QUOTA_USAGE = intPreferencesKey("quota_usage")
        val QUOTA_LIMIT = intPreferencesKey("quota_limit")
        val LAST_SYNC = longPreferencesKey("last_sync_ms")
        val OAUTH_STATE = stringPreferencesKey("oauth_state")
        val PUBLIC_MEDIA_BASE_URL = stringPreferencesKey("public_media_base_url")
    }

    val connectionState: Flow<InstagramConnectionState> =
        context.instagramDataStore.data.map { prefs ->
            val connected = prefs[Keys.CONNECTED] ?: false
            val token = prefs[Keys.ACCESS_TOKEN].orEmpty()
            val perms = prefs[Keys.PERMISSIONS].orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
            InstagramConnectionState(
                connected = connected && token.isNotBlank(),
                metaAppId = prefs[Keys.META_APP_ID].orEmpty(),
                accessToken = token,
                igUserId = prefs[Keys.IG_USER_ID].orEmpty(),
                username = prefs[Keys.USERNAME] ?: "@tradewithnoor111",
                accountType = prefs[Keys.ACCOUNT_TYPE] ?: "CREATOR",
                followersCount = prefs[Keys.FOLLOWERS] ?: 0,
                followsCount = prefs[Keys.FOLLOWS] ?: 0,
                mediaCount = prefs[Keys.MEDIA_COUNT] ?: 0,
                profilePictureUrl = prefs[Keys.PROFILE_PIC].orEmpty(),
                tokenExpiresAtMs = prefs[Keys.EXPIRES_AT] ?: 0L,
                grantedPermissions = perms,
                quotaUsageCount = prefs[Keys.QUOTA_USAGE] ?: 0,
                quotaTotalLimit = prefs[Keys.QUOTA_LIMIT] ?: 25,
                lastSyncEpochMs = prefs[Keys.LAST_SYNC] ?: 0L,
                publicMediaBaseUrl = prefs[Keys.PUBLIC_MEDIA_BASE_URL].orEmpty()
            )
        }

    suspend fun getCurrentConnection(): InstagramConnectionState = connectionState.first()

    suspend fun savePublicMediaBaseUrl(url: String) {
        context.instagramDataStore.edit { prefs ->
            prefs[Keys.PUBLIC_MEDIA_BASE_URL] = url.trim().trimEnd('/')
        }
    }

    suspend fun saveMetaAppId(appId: String) {
        context.instagramDataStore.edit { prefs ->
            prefs[Keys.META_APP_ID] = appId.trim()
        }
    }

    suspend fun buildOAuthAuthorizationIntent(metaAppId: String): Result<Intent> {
        val cleanId = metaAppId.trim()
        if (cleanId.isBlank()) {
            return Result.failure(
                IllegalStateException("Enter your Meta App ID (Client ID) to launch official Instagram OAuth.")
            )
        }
        saveMetaAppId(cleanId)
        val state = UUID.randomUUID().toString()
        context.instagramDataStore.edit { it[Keys.OAUTH_STATE] = state }

        val authUri = Uri.Builder()
            .scheme("https")
            .authority("www.instagram.com")
            .appendPath("oauth")
            .appendPath("authorize")
            .appendQueryParameter("enable_fb_login", "0")
            .appendQueryParameter("force_authentication", "1")
            .appendQueryParameter("client_id", cleanId)
            .appendQueryParameter("redirect_uri", REDIRECT_URI)
            .appendQueryParameter("response_type", "token")
            .appendQueryParameter(
                "scope",
                "instagram_business_basic,instagram_business_content_publish,instagram_business_manage_insights"
            )
            .appendQueryParameter("state", state)
            .build()

        return Result.success(Intent(Intent.ACTION_VIEW, authUri))
    }

    suspend fun handleOAuthRedirectUri(uri: Uri): Result<InstagramConnectionState> {
        return try {
            val fragment = uri.fragment.orEmpty()
            val fragmentParams = if (fragment.isNotBlank()) {
                fragment.split("&").mapNotNull { pair ->
                    val idx = pair.indexOf('=')
                    if (idx > 0) {
                        Uri.decode(pair.substring(0, idx)) to Uri.decode(pair.substring(idx + 1))
                    } else null
                }.toMap()
            } else emptyMap()

            val errorDesc = uri.getQueryParameter("error_description")
                ?: uri.getQueryParameter("error_reason")
                ?: fragmentParams["error_description"]
            if (!errorDesc.isNullOrBlank()) {
                return Result.failure(IllegalStateException("Meta OAuth error: $errorDesc"))
            }

            val returnedState = uri.getQueryParameter("state") ?: fragmentParams["state"]
            val expectedState = context.instagramDataStore.data.first()[Keys.OAUTH_STATE]
            if (!expectedState.isNullOrBlank() && !returnedState.isNullOrBlank() && returnedState != expectedState) {
                return Result.failure(SecurityException("OAuth state mismatch. Please retry login."))
            }

            val token = fragmentParams["access_token"] ?: uri.getQueryParameter("access_token")
            val expiresIn = (fragmentParams["expires_in"] ?: uri.getQueryParameter("expires_in"))?.toLongOrNull() ?: 3600L

            if (!token.isNullOrBlank()) {
                return connectWithAccessToken(token, expiresIn)
            }

            val authCode = uri.getQueryParameter("code")
            if (!authCode.isNullOrBlank()) {
                return Result.failure(
                    IllegalStateException(
                        "Received OAuth authorization code. Exchange this code for a token on your secure backend (client_secret must never be stored in an Android APK), then authorize or paste the resulting token."
                    )
                )
            }

            Result.failure(IllegalStateException("No OAuth access token found in Meta redirect URI."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed handling OAuth redirect", e)
            Result.failure(e)
        }
    }

    suspend fun connectWithAccessToken(
        rawToken: String,
        expiresInSeconds: Long = 5184000L
    ): Result<InstagramConnectionState> {
        val token = rawToken.trim()
        if (token.length < 16) {
            return Result.failure(IllegalArgumentException("Provide a valid Meta Instagram User Access Token."))
        }

        return try {
            val profileResp = api.getMyProfile(accessToken = token)
            if (!profileResp.isSuccessful || profileResp.body() == null) {
                val errBody = profileResp.errorBody()?.string().orEmpty()
                return Result.failure(
                    IllegalStateException("Meta Graph API (${profileResp.code()}): ${parseMetaError(errBody)}")
                )
            }
            val profile = profileResp.body()!!
            val handle = if (profile.username.startsWith("@")) profile.username else "@${profile.username}"

            val permResp = runCatching { api.getPermissions(accessToken = token) }.getOrNull()
            val grantedPerms = permResp?.body()?.data
                ?.filter { it.status.equals("granted", ignoreCase = true) }
                ?.map { it.permission }
                ?: emptyList()

            val limitResp = runCatching {
                api.getContentPublishingLimit(igUserId = profile.id, accessToken = token)
            }.getOrNull()
            val limitEntry = limitResp?.body()?.data?.firstOrNull()
            val quotaUsed = limitEntry?.quotaUsage ?: 0
            val quotaTotal = limitEntry?.config?.quotaTotal ?: 25
            val expiresAt = System.currentTimeMillis() + expiresInSeconds * 1000L

            context.instagramDataStore.edit { prefs ->
                prefs[Keys.CONNECTED] = true
                prefs[Keys.ACCESS_TOKEN] = token
                prefs[Keys.IG_USER_ID] = profile.id
                prefs[Keys.USERNAME] = handle
                prefs[Keys.ACCOUNT_TYPE] = profile.accountType ?: "CREATOR"
                prefs[Keys.FOLLOWERS] = profile.followersCount ?: 0
                prefs[Keys.FOLLOWS] = profile.followsCount ?: 0
                prefs[Keys.MEDIA_COUNT] = profile.mediaCount ?: 0
                prefs[Keys.PROFILE_PIC] = profile.profilePictureUrl.orEmpty()
                prefs[Keys.EXPIRES_AT] = expiresAt
                prefs[Keys.PERMISSIONS] = grantedPerms.joinToString(",")
                prefs[Keys.QUOTA_USAGE] = quotaUsed
                prefs[Keys.QUOTA_LIMIT] = quotaTotal
                prefs[Keys.LAST_SYNC] = System.currentTimeMillis()
            }

            Result.success(connectionState.first())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Instagram token verification failed", e)
            Result.failure(e)
        }
    }

    suspend fun refreshLongLivedToken(): Result<Long> {
        val current = connectionState.first()
        if (!current.connected || current.accessToken.isBlank()) {
            return Result.failure(IllegalStateException("Connect Instagram via OAuth first."))
        }
        return try {
            val resp = api.refreshLongLivedToken(accessToken = current.accessToken)
            if (!resp.isSuccessful || resp.body() == null) {
                val err = parseMetaError(resp.errorBody()?.string().orEmpty())
                return Result.failure(IllegalStateException("Token refresh failed (${resp.code()}): $err"))
            }
            val body = resp.body()!!
            val newExpiry = System.currentTimeMillis() + (body.expiresIn ?: 5184000L) * 1000L
            context.instagramDataStore.edit { prefs ->
                prefs[Keys.ACCESS_TOKEN] = body.accessToken
                prefs[Keys.EXPIRES_AT] = newExpiry
            }
            Result.success(newExpiry)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun syncLiveMetricsAndMedia(): Result<Pair<List<InstagramInsightMetric>, List<TopMediaInsight>>> {
        val state = connectionState.first()
        if (!state.connected) {
            return Result.success(emptyList<InstagramInsightMetric>() to emptyList())
        }

        return try {
            val profileResp = api.getMyProfile(accessToken = state.accessToken)
            if (!profileResp.isSuccessful || profileResp.body() == null) {
                val err = parseMetaError(profileResp.errorBody()?.string().orEmpty())
                return Result.failure(IllegalStateException("Instagram sync error (${profileResp.code()}): $err"))
            }
            val profile = profileResp.body()!!
            val handle = if (profile.username.startsWith("@")) profile.username else "@${profile.username}"
            val mediaResp = api.getRecentMedia(igUserId = profile.id, accessToken = state.accessToken)
            val mediaItems = mediaResp.body()?.data.orEmpty()

            val topMedia = coroutineScope {
                mediaItems.take(8).map { item ->
                    async(Dispatchers.IO) {
                        val insightsResp = runCatching {
                            api.getMediaInsights(igMediaId = item.id, accessToken = state.accessToken)
                        }.getOrNull()
                        val insightMap = insightsResp?.body()?.data.orEmpty()
                            .associate { it.name to (it.values.firstOrNull()?.value ?: 0) }
                        val reach = insightMap["reach"] ?: 0
                        val shares = insightMap["shares"] ?: 0
                        val saved = insightMap["saved"] ?: 0

                        TopMediaInsight(
                            id = item.id,
                            caption = item.caption?.take(100) ?: "$handle post",
                            mediaType = item.mediaType ?: "REEL",
                            mediaUrl = item.thumbnailUrl ?: item.mediaUrl.orEmpty(),
                            viewsOrReach = reach,
                            likes = item.likeCount ?: (insightMap["likes"] ?: 0),
                            comments = item.commentsCount ?: (insightMap["comments"] ?: 0),
                            shares = shares,
                            saves = saved
                        )
                    }
                }.awaitAll()
            }
            val totalReach = topMedia.sumOf { it.viewsOrReach }
            val totalShares = topMedia.sumOf { it.shares }
            val totalSaves = topMedia.sumOf { it.saves }

            val totalLikes = topMedia.sumOf { it.likes }
            val totalComments = topMedia.sumOf { it.comments }
            val limitResp = runCatching {
                api.getContentPublishingLimit(igUserId = profile.id, accessToken = state.accessToken)
            }.getOrNull()
            val quotaUsed = limitResp?.body()?.data?.firstOrNull()?.quotaUsage ?: state.quotaUsageCount

            context.instagramDataStore.edit { prefs ->
                prefs[Keys.USERNAME] = handle
                prefs[Keys.ACCOUNT_TYPE] = profile.accountType ?: state.accountType
                prefs[Keys.FOLLOWERS] = profile.followersCount ?: 0
                prefs[Keys.FOLLOWS] = profile.followsCount ?: 0
                prefs[Keys.MEDIA_COUNT] = profile.mediaCount ?: 0
                prefs[Keys.PROFILE_PIC] = profile.profilePictureUrl.orEmpty()
                prefs[Keys.QUOTA_USAGE] = quotaUsed
                prefs[Keys.LAST_SYNC] = System.currentTimeMillis()
            }

            val liveMetrics = listOf(
                InstagramInsightMetric(
                    "Followers",
                    "${profile.followersCount ?: 0}",
                    "${profile.followsCount ?: 0} following"
                ),
                InstagramInsightMetric(
                    "Total Posts",
                    "${profile.mediaCount ?: topMedia.size}",
                    "${profile.accountType ?: "CREATOR"} live"
                ),
                InstagramInsightMetric(
                    "Recent Reach",
                    "$totalReach",
                    "${topMedia.size} synced posts"
                ),
                InstagramInsightMetric(
                    "Engagement",
                    "${totalLikes + totalComments}",
                    "$totalLikes likes • $totalShares shares • $totalSaves saves"
                )
            )
            Result.success(liveMetrics to topMedia)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed syncing live Instagram insights", e)
            Result.failure(e)
        }
    }

    suspend fun disconnect() {
        context.instagramDataStore.edit { prefs ->
            prefs[Keys.CONNECTED] = false
            prefs.remove(Keys.ACCESS_TOKEN)
            prefs.remove(Keys.IG_USER_ID)
            prefs.remove(Keys.PERMISSIONS)
            prefs[Keys.EXPIRES_AT] = 0L
        }
    }

    fun evaluatePermissionReadiness(state: InstagramConnectionState): List<MetaPermissionRequirement> =
        StudioCatalog.requiredMetaPermissions.map { req ->
            val matched = state.grantedPermissions.any { granted ->
                granted == req.permission ||
                    (req.permission == "instagram_basic" && granted == "instagram_business_basic") ||
                    (req.permission == "instagram_content_publish" && granted == "instagram_business_content_publish") ||
                    (req.permission == "instagram_manage_insights" && granted == "instagram_business_manage_insights")
            }
            req.copy(
                granted = matched,
                appReviewStatus = if (matched) "Granted on Token" else req.appReviewStatus
            )
        }

    companion object {
        const val REDIRECT_URI = "noorsocial://instagram-oauth"

        fun parseMetaError(rawJson: String): String {
            if (rawJson.isBlank()) return "Unknown Meta Graph API error."
            return try {
                val err = JSONObject(rawJson).optJSONObject("error") ?: return rawJson.take(240)
                val code = err.optInt("code", 0)
                val msg = err.optString("message", rawJson)
                if (code != 0) "Code $code: $msg" else msg
            } catch (_: Exception) {
                rawJson.take(240)
            }
        }
    }
}
