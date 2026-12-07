package com.example.data.instagram

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.io.File
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class IgProfileResponse(
    val id: String = "",
    val username: String = "",
    @Json(name = "account_type") val accountType: String? = null,
    @Json(name = "followers_count") val followersCount: Int? = null,
    @Json(name = "follows_count") val followsCount: Int? = null,
    @Json(name = "media_count") val mediaCount: Int? = null,
    @Json(name = "profile_picture_url") val profilePictureUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class IgMediaListResponse(
    val data: List<IgMediaItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class IgMediaItem(
    val id: String = "",
    val caption: String? = null,
    @Json(name = "media_type") val mediaType: String? = null,
    @Json(name = "media_url") val mediaUrl: String? = null,
    @Json(name = "thumbnail_url") val thumbnailUrl: String? = null,
    val timestamp: String? = null,
    @Json(name = "like_count") val likeCount: Int? = null,
    @Json(name = "comments_count") val commentsCount: Int? = null
)

@JsonClass(generateAdapter = true)
data class IgInsightsResponse(
    val data: List<IgInsightEntry> = emptyList()
)

@JsonClass(generateAdapter = true)
data class IgInsightEntry(
    val name: String = "",
    val period: String? = null,
    val values: List<IgInsightValue> = emptyList()
)

@JsonClass(generateAdapter = true)
data class IgInsightValue(
    val value: Int? = null,
    @Json(name = "end_time") val endTime: String? = null
)

@JsonClass(generateAdapter = true)
data class IgPublishingLimitResponse(
    val data: List<IgPublishingLimitEntry> = emptyList()
)

@JsonClass(generateAdapter = true)
data class IgPublishingLimitEntry(
    @Json(name = "quota_usage") val quotaUsage: Int? = null,
    val config: IgQuotaConfig? = null
)

@JsonClass(generateAdapter = true)
data class IgQuotaConfig(
    @Json(name = "quota_total") val quotaTotal: Int? = null,
    @Json(name = "quota_duration") val quotaDuration: Int? = null
)

@JsonClass(generateAdapter = true)
data class IgContainerResponse(
    val id: String = "",
    val uri: String? = null
)

@JsonClass(generateAdapter = true)
data class IgContainerStatusResponse(
    val id: String = "",
    @Json(name = "status_code") val statusCode: String? = null,
    val status: String? = null
)

@JsonClass(generateAdapter = true)
data class IgPublishResponse(
    val id: String = ""
)

@JsonClass(generateAdapter = true)
data class IgTokenRefreshResponse(
    @Json(name = "access_token") val accessToken: String = "",
    @Json(name = "token_type") val tokenType: String? = null,
    @Json(name = "expires_in") val expiresIn: Long? = null
)

@JsonClass(generateAdapter = true)
data class IgPermissionsResponse(
    val data: List<IgPermissionEntry> = emptyList()
)

@JsonClass(generateAdapter = true)
data class IgPermissionEntry(
    val permission: String = "",
    val status: String = ""
)

interface InstagramGraphApi {

    @GET("me")
    suspend fun getMyProfile(
        @Query("fields") fields: String = "id,username,account_type,followers_count,follows_count,media_count,profile_picture_url",
        @Query("access_token") accessToken: String
    ): Response<IgProfileResponse>

    @GET("me/permissions")
    suspend fun getPermissions(
        @Query("access_token") accessToken: String
    ): Response<IgPermissionsResponse>

    @GET("{igUserId}/media")
    suspend fun getRecentMedia(
        @Path("igUserId") igUserId: String,
        @Query("fields") fields: String = "id,caption,media_type,media_url,thumbnail_url,timestamp,like_count,comments_count",
        @Query("limit") limit: Int = 10,
        @Query("access_token") accessToken: String
    ): Response<IgMediaListResponse>

    @GET("{igMediaId}/insights")
    suspend fun getMediaInsights(
        @Path("igMediaId") igMediaId: String,
        @Query("metric") metric: String = "reach,likes,comments,shares,saved",
        @Query("access_token") accessToken: String
    ): Response<IgInsightsResponse>

    @GET("{igUserId}/insights")
    suspend fun getAccountInsights(
        @Path("igUserId") igUserId: String,
        @Query("metric") metric: String = "reach,follower_count",
        @Query("period") period: String = "day",
        @Query("access_token") accessToken: String
    ): Response<IgInsightsResponse>

    @GET("{igUserId}/content_publishing_limit")
    suspend fun getContentPublishingLimit(
        @Path("igUserId") igUserId: String,
        @Query("fields") fields: String = "quota_usage,config",
        @Query("access_token") accessToken: String
    ): Response<IgPublishingLimitResponse>

    @POST("{igUserId}/media")
    suspend fun createMediaContainer(
        @Path("igUserId") igUserId: String,
        @Query("media_type") mediaType: String? = null,
        @Query("upload_type") uploadType: String? = null,
        @Query("image_url") imageUrl: String? = null,
        @Query("video_url") videoUrl: String? = null,
        @Query("caption") caption: String? = null,
        @Query("is_carousel_item") isCarouselItem: Boolean? = null,
        @Query("children") children: String? = null,
        @Query("share_to_feed") shareToFeed: Boolean? = null,
        @Query("access_token") accessToken: String
    ): Response<IgContainerResponse>

    @GET("{containerId}")
    suspend fun getContainerStatus(
        @Path("containerId") containerId: String,
        @Query("fields") fields: String = "id,status_code,status",
        @Query("access_token") accessToken: String
    ): Response<IgContainerStatusResponse>

    @POST("{igUserId}/media_publish")
    suspend fun publishContainer(
        @Path("igUserId") igUserId: String,
        @Query("creation_id") creationId: String,
        @Query("access_token") accessToken: String
    ): Response<IgPublishResponse>

    @GET("refresh_access_token")
    suspend fun refreshLongLivedToken(
        @Query("grant_type") grantType: String = "ig_refresh_token",
        @Query("access_token") accessToken: String
    ): Response<IgTokenRefreshResponse>

    companion object {
        private const val BASE_URL = "https://graph.instagram.com/v21.0/"

        private val sharedClient: OkHttpClient by lazy {
            val logging = HttpLoggingInterceptor().apply {
                level = if (com.example.BuildConfig.DEBUG) {
                    HttpLoggingInterceptor.Level.BASIC
                } else {
                    HttpLoggingInterceptor.Level.NONE
                }
            }
            OkHttpClient.Builder()
                .connectTimeout(25, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(120, TimeUnit.SECONDS)
                .addInterceptor(logging)
                .build()
        }

        fun create(): InstagramGraphApi = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(sharedClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(InstagramGraphApi::class.java)

        suspend fun uploadVideoToRupload(
            uploadUri: String,
            accessToken: String,
            file: File
        ): Result<Unit> = withContext(Dispatchers.IO) {
            try {
                val requestBody = file.asRequestBody("application/octet-stream".toMediaType())
                val request = Request.Builder()
                    .url(uploadUri)
                    .post(requestBody)
                    .addHeader("Authorization", "OAuth $accessToken")
                    .addHeader("offset", "0")
                    .addHeader("file_size", file.length().toString())
                    .addHeader("Content-Type", "application/octet-stream")
                    .build()

                sharedClient.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        Result.success(Unit)
                    } else {
                        val errBody = response.body?.string().orEmpty()
                        Result.failure(
                            IllegalStateException("Meta rupload failed (${response.code}): ${InstagramOAuthManager.parseMetaError(errBody)}")
                        )
                    }
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
}
