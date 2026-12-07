package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.data.model.BrandKit
import com.example.data.model.ContentItem
import com.example.data.model.PublishLog
import com.example.data.model.TrendItem
import com.example.data.model.UserProfile
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray

class StringListConverters {
    @TypeConverter
    fun fromList(list: List<String>): String = JSONArray(list).toString()

    @TypeConverter
    fun toList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val id: String = "owner",
    val userId: String = "owner",
    val email: String = "owner@noorsocial.ai",
    val displayName: String = "Noor",
    val instagramHandle: String = "@tradewithnoor111",
    val niche: String = "Trading & Financial Markets",
    val dailyPostTarget: Long = 2L,
    val automationPaused: Boolean = false,
    val autopilotEnabled: Boolean = true,
    val autoRenderReels: Boolean = true,
    val lastAutopilotRunMs: Long = 0L,
    val preferredLanguage: String = "ROMAN_HINDI",
    val preferredVoiceGender: String = "MALE",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    fun toDomain() = UserProfile(
        id = id,
        userId = userId,
        email = email,
        displayName = displayName,
        instagramHandle = instagramHandle,
        niche = niche,
        dailyPostTarget = dailyPostTarget,
        automationPaused = automationPaused,
        autopilotEnabled = autopilotEnabled,
        autoRenderReels = autoRenderReels,
        lastAutopilotRunMs = lastAutopilotRunMs,
        preferredLanguage = preferredLanguage,
        preferredVoiceGender = preferredVoiceGender,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs
    )
}

@Entity(tableName = "content_items")
data class ContentItemEntity(
    @PrimaryKey val id: String,
    val userId: String = "owner",
    val contentType: String,
    val category: String,
    val title: String,
    val hook: String,
    val scriptOrBody: String,
    val visualDirection: String,
    val slides: List<String>,
    val caption: String,
    val hashtags: List<String>,
    val language: String,
    val voiceGender: String,
    val musicSuggestion: String,
    val transitionStyle: String,
    val coverTitle: String,
    val ctaText: String,
    val riskDisclaimer: String,
    val status: String,
    val scheduledEpochMs: Long,
    val bestTimeLabel: String,
    val renderedMediaPath: String?,
    val igContainerId: String?,
    val igMediaId: String?,
    val publishError: String?,
    val retryCount: Long,
    val createdAtMs: Long,
    val updatedAtMs: Long
) {
    fun toDomain() = ContentItem(
        id = id,
        userId = userId,
        contentType = contentType,
        category = category,
        title = title,
        hook = hook,
        scriptOrBody = scriptOrBody,
        visualDirection = visualDirection,
        slides = slides,
        caption = caption,
        hashtags = hashtags,
        language = language,
        voiceGender = voiceGender,
        musicSuggestion = musicSuggestion,
        transitionStyle = transitionStyle,
        coverTitle = coverTitle,
        ctaText = ctaText,
        riskDisclaimer = riskDisclaimer,
        status = status,
        scheduledEpochMs = scheduledEpochMs,
        bestTimeLabel = bestTimeLabel,
        renderedMediaPath = renderedMediaPath,
        igContainerId = igContainerId,
        igMediaId = igMediaId,
        publishError = publishError,
        retryCount = retryCount,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs
    )
}

@Entity(tableName = "brand_kits")
data class BrandKitEntity(
    @PrimaryKey val id: String = "default",
    val userId: String = "owner",
    val brandName: String,
    val username: String,
    val tagline: String,
    val primaryColorHex: String,
    val accentColorHex: String,
    val backgroundColorHex: String,
    val watermarkPosition: String,
    val watermarkOpacity: Double,
    val defaultDisclaimer: String,
    val createdAtMs: Long,
    val updatedAtMs: Long
) {
    fun toDomain() = BrandKit(
        id = id,
        userId = userId,
        brandName = brandName,
        username = username,
        tagline = tagline,
        primaryColorHex = primaryColorHex,
        accentColorHex = accentColorHex,
        backgroundColorHex = backgroundColorHex,
        watermarkPosition = watermarkPosition,
        watermarkOpacity = watermarkOpacity,
        defaultDisclaimer = defaultDisclaimer,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs
    )
}

@Entity(tableName = "trend_items")
data class TrendItemEntity(
    @PrimaryKey val id: String,
    val userId: String = "owner",
    val topic: String,
    val formatType: String,
    val hookIdea: String,
    val angleDescription: String,
    val retentionScore: Long,
    val savePotential: String,
    val duplicateWarning: Boolean,
    val sourceNote: String,
    val createdAtMs: Long,
    val updatedAtMs: Long
) {
    fun toDomain() = TrendItem(
        id = id,
        userId = userId,
        topic = topic,
        formatType = formatType,
        hookIdea = hookIdea,
        angleDescription = angleDescription,
        retentionScore = retentionScore,
        savePotential = savePotential,
        duplicateWarning = duplicateWarning,
        sourceNote = sourceNote,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs
    )
}

@Entity(tableName = "publish_logs")
data class PublishLogEntity(
    @PrimaryKey val id: String,
    val userId: String = "owner",
    val contentItemId: String,
    val contentTitle: String,
    val contentType: String,
    val action: String,
    val status: String,
    val message: String,
    val httpCode: Long,
    val createdAtMs: Long
) {
    fun toDomain() = PublishLog(
        id = id,
        userId = userId,
        contentItemId = contentItemId,
        contentTitle = contentTitle,
        contentType = contentType,
        action = action,
        status = status,
        message = message,
        httpCode = httpCode,
        createdAtMs = createdAtMs
    )
}

@Dao
interface StudioDao {
    @Query("SELECT * FROM user_profiles WHERE id = 'owner' LIMIT 1")
    fun observeUserProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles WHERE id = 'owner' LIMIT 1")
    suspend fun getUserProfileOnce(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserProfile(profile: UserProfileEntity)

    @Query("SELECT * FROM content_items ORDER BY createdAtMs DESC")
    fun observeContentItems(): Flow<List<ContentItemEntity>>

    @Query("SELECT * FROM content_items ORDER BY createdAtMs DESC")
    suspend fun getContentItemsOnce(): List<ContentItemEntity>

    @Query("SELECT * FROM content_items WHERE id = :id LIMIT 1")
    suspend fun getContentItemById(id: String): ContentItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContentItem(item: ContentItemEntity)

    @Query("DELETE FROM content_items WHERE id = :id")
    suspend fun deleteContentItemById(id: String)

    @Query("SELECT * FROM brand_kits WHERE id = 'default' LIMIT 1")
    fun observeBrandKit(): Flow<BrandKitEntity?>

    @Query("SELECT * FROM brand_kits WHERE id = 'default' LIMIT 1")
    suspend fun getBrandKitOnce(): BrandKitEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBrandKit(kit: BrandKitEntity)

    @Query("SELECT * FROM trend_items ORDER BY createdAtMs DESC")
    fun observeTrends(): Flow<List<TrendItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrends(trends: List<TrendItemEntity>)

    @Query("DELETE FROM trend_items WHERE id = :id")
    suspend fun deleteTrendById(id: String)

    @Query("SELECT * FROM publish_logs ORDER BY createdAtMs DESC LIMIT 60")
    fun observePublishLogs(): Flow<List<PublishLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPublishLog(log: PublishLogEntity)
}

@Database(
    entities = [
        UserProfileEntity::class,
        ContentItemEntity::class,
        BrandKitEntity::class,
        TrendItemEntity::class,
        PublishLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(StringListConverters::class)
abstract class StudioDatabase : RoomDatabase() {
    abstract fun studioDao(): StudioDao

    companion object {
        @Volatile
        private var INSTANCE: StudioDatabase? = null

        fun getInstance(context: Context): StudioDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StudioDatabase::class.java,
                    "noor_social_ai.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
