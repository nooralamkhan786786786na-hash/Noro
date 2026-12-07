package com.example.data.model

enum class ContentType(val label: String) {
    REEL("Reel"),
    POST("Post"),
    CAROUSEL("Carousel"),
    STORY("Story");

    companion object {
        fun fromRaw(raw: String?): ContentType =
            entries.firstOrNull { it.name == raw } ?: REEL
    }
}

enum class ContentStatus(val label: String) {
    DRAFT("Draft"),
    APPROVED("Approved"),
    SCHEDULED("Scheduled"),
    PUBLISHING("Publishing"),
    PUBLISHED("Published"),
    FAILED("Failed"),
    PAUSED("Paused");

    companion object {
        fun fromRaw(raw: String?): ContentStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

enum class StudioLanguage(val label: String, val localeTag: String) {
    ENGLISH("English", "en-IN"),
    HINDI("Hindi", "hi-IN"),
    ROMAN_HINDI("Roman Hindi", "en-IN");

    companion object {
        fun fromRaw(raw: String?): StudioLanguage =
            entries.firstOrNull { it.name == raw } ?: ROMAN_HINDI
    }
}

enum class VoiceGender(val label: String) {
    FEMALE("Female AI Voice"),
    MALE("Male AI Voice");

    companion object {
        fun fromRaw(raw: String?): VoiceGender =
            entries.firstOrNull { it.name == raw } ?: MALE
    }
}

enum class WatermarkPosition(val label: String) {
    BOTTOM_RIGHT("Bottom Right"),
    BOTTOM_CENTER("Bottom Center"),
    TOP_RIGHT("Top Right");

    companion object {
        fun fromRaw(raw: String?): WatermarkPosition =
            entries.firstOrNull { it.name == raw } ?: BOTTOM_RIGHT
    }
}

enum class SavePotential(val label: String) {
    HIGH("High Save Potential"),
    MEDIUM("Medium Save Potential"),
    STEADY("Steady Engagement");

    companion object {
        fun fromRaw(raw: String?): SavePotential =
            entries.firstOrNull { it.name == raw } ?: HIGH
    }
}

data class UserProfile(
    val id: String = "owner",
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
    val preferredLanguage: String = StudioLanguage.ROMAN_HINDI.name,
    val preferredVoiceGender: String = VoiceGender.MALE.name,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class ContentItem(
    val id: String = "",
    val userId: String = "owner",
    val contentType: String = ContentType.REEL.name,
    val category: String = "",
    val title: String = "",
    val hook: String = "",
    val scriptOrBody: String = "",
    val visualDirection: String = "",
    val slides: List<String> = emptyList(),
    val caption: String = "",
    val hashtags: List<String> = emptyList(),
    val language: String = StudioLanguage.ROMAN_HINDI.name,
    val voiceGender: String = VoiceGender.MALE.name,
    val musicSuggestion: String = "",
    val transitionStyle: String = "",
    val coverTitle: String = "",
    val ctaText: String = "",
    val riskDisclaimer: String = "Educational content only. Trading involves market risk; not financial advice.",
    val status: String = ContentStatus.DRAFT.name,
    val scheduledEpochMs: Long = 0L,
    val bestTimeLabel: String = "08:30 PM IST",
    val renderedMediaPath: String? = null,
    val igContainerId: String? = null,
    val igMediaId: String? = null,
    val publishError: String? = null,
    val retryCount: Long = 0L,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val parsedType: ContentType get() = ContentType.fromRaw(contentType)
    val parsedStatus: ContentStatus get() = ContentStatus.fromRaw(status)
    val parsedLanguage: StudioLanguage get() = StudioLanguage.fromRaw(language)
    val parsedVoiceGender: VoiceGender get() = VoiceGender.fromRaw(voiceGender)
}

data class BrandKit(
    val id: String = "default",
    val userId: String = "owner",
    val brandName: String = "Noor Social AI",
    val username: String = "@tradewithnoor111",
    val tagline: String = "Discipline. Liquidity. Patience.",
    val primaryColorHex: String = "#7C3AED",
    val accentColorHex: String = "#C084FC",
    val backgroundColorHex: String = "#0D061A",
    val watermarkPosition: String = WatermarkPosition.BOTTOM_RIGHT.name,
    val watermarkOpacity: Double = 0.88,
    val defaultDisclaimer: String = "Educational trading content only. Not SEBI/financial advice.",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class TrendItem(
    val id: String = "",
    val userId: String = "owner",
    val topic: String = "",
    val formatType: String = ContentType.REEL.name,
    val hookIdea: String = "",
    val angleDescription: String = "",
    val retentionScore: Long = 80L,
    val savePotential: String = SavePotential.HIGH.name,
    val duplicateWarning: Boolean = false,
    val sourceNote: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class PublishLog(
    val id: String = "",
    val userId: String = "owner",
    val contentItemId: String = "",
    val contentTitle: String = "",
    val contentType: String = ContentType.REEL.name,
    val action: String = "INFO",
    val status: String = "INFO",
    val message: String = "",
    val httpCode: Long = 200L,
    val createdAtMs: Long = System.currentTimeMillis()
)

data class InstagramConnectionState(
    val connected: Boolean = false,
    val metaAppId: String = "",
    val accessToken: String = "",
    val igUserId: String = "",
    val username: String = "@tradewithnoor111",
    val accountType: String = "CREATOR",
    val followersCount: Int = 0,
    val followsCount: Int = 0,
    val mediaCount: Int = 0,
    val profilePictureUrl: String = "",
    val tokenExpiresAtMs: Long = 0L,
    val grantedPermissions: List<String> = emptyList(),
    val quotaUsageCount: Int = 0,
    val quotaTotalLimit: Int = 25,
    val lastSyncEpochMs: Long = 0L,
    val publicMediaBaseUrl: String = "",
    val lastError: String? = null
)

data class InstagramInsightMetric(
    val title: String,
    val value: String,
    val deltaLabel: String
)

data class TopMediaInsight(
    val id: String,
    val caption: String,
    val mediaType: String,
    val mediaUrl: String = "",
    val viewsOrReach: Int,
    val likes: Int,
    val comments: Int,
    val shares: Int,
    val saves: Int
)

data class MetaPermissionRequirement(
    val permission: String,
    val purpose: String,
    val granted: Boolean,
    val appReviewStatus: String
)

object StudioCatalog {
    val reelCategories = listOf(
        "Motivational Trading Reels",
        "Sad and Emotional Trader Reels",
        "Trading Struggle and Reality Reels",
        "Cinematic Trading Reels",
        "Attitude and Mindset Reels",
        "Funny Trading Memes",
        "Educational Trading Reels",
        "SMC and ICT Reels",
        "Price Action Reels",
        "Trading Psychology Reels",
        "Trader Lifestyle Reels",
        "Beginner Trader Reels",
        "Trading Mistakes Reels",
        "Discipline and Patience Reels",
        "Storytelling Reels",
        "Trending Trading Reels"
    )

    val postCategories = listOf(
        "Trading quotes",
        "Motivational posts",
        "Emotional trading posts",
        "SMC educational posts",
        "ICT concepts",
        "Liquidity Sweep",
        "Order Blocks",
        "Supply and Demand",
        "Price Action",
        "Risk Management",
        "Trading Psychology",
        "Beginner Trading Lessons",
        "Market Learning",
        "Trading Mistakes"
    )

    val postFormats = listOf(
        "Single-Image Post",
        "Educational Infographic",
        "Quote Card"
    )

    val storyTypes = listOf(
        "Trading Poll",
        "Quiz Question",
        "Guess the Market Direction",
        "Trading Tip",
        "Motivational Quote",
        "Daily Learning Challenge",
        "Audience Engagement Question",
        "New Post / Reel Announcement"
    )

    val carouselTopics = listOf(
        "SMC Liquidity Sweep Step-by-Step",
        "Order Block Entry Checklist",
        "ICT Fair Value Gap Explained",
        "5 Risk Management Rules Every Trader Breaks",
        "Trading Psychology: Surviving Red Days",
        "Supply & Demand Zones vs Retail S/R",
        "Beginner Blueprint: From Demo to Discipline",
        "Top 7 Trading Mistakes That Blow Accounts"
    )

    val requiredMetaPermissions = listOf(
        MetaPermissionRequirement(
            permission = "instagram_basic",
            purpose = "Read @tradewithnoor111 profile, account type, and media catalog",
            granted = false,
            appReviewStatus = "Standard / App Review Ready"
        ),
        MetaPermissionRequirement(
            permission = "instagram_content_publish",
            purpose = "Create containers & publish Reels, Single Posts, and Carousels",
            granted = false,
            appReviewStatus = "Requires Meta App Review"
        ),
        MetaPermissionRequirement(
            permission = "instagram_manage_insights",
            purpose = "Fetch follower growth, reach, likes, comments, shares & saves",
            granted = false,
            appReviewStatus = "Requires Meta App Review"
        ),
        MetaPermissionRequirement(
            permission = "pages_show_list",
            purpose = "Resolve linked Facebook Page for Instagram Creator/Business API",
            granted = false,
            appReviewStatus = "Standard for Connected Accounts"
        ),
        MetaPermissionRequirement(
            permission = "pages_read_engagement",
            purpose = "Read Creator engagement metrics & audience active hours",
            granted = false,
            appReviewStatus = "Requires Meta App Review"
        )
    )
}
