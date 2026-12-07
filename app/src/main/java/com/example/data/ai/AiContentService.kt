package com.example.data.ai

import android.util.Log
import com.example.data.model.ContentItem
import com.example.data.model.ContentStatus
import com.example.data.model.ContentType
import com.example.data.model.SavePotential
import com.example.data.model.StudioLanguage
import com.example.data.model.TrendItem
import com.example.data.model.VoiceGender
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "AiContentService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class DailyPlanBundle(
    val strategySummary: String,
    val bestTimeRecommendation: String,
    val plannedItems: List<ContentItem>
)

class AiContentService {

    private val brandSystemInstruction = content {
        text(
            """
            You are Noor Social AI, the dedicated Instagram Creator Agency for @tradewithnoor111.
            Account Niche: Trading, financial markets, SMC/ICT, price action, trading psychology, trader lifestyle, and trading reality/emotion.
            STRICT SAFETY & QUALITY RULES:
            1. Every output MUST stay strictly inside trading, traders, financial markets, trading psychology, or trader lifestyle.
            2. NEVER invent live market prices, fake P&L figures, fake profit screenshots, or fabricated backtest returns.
            3. NEVER guarantee profits, promise "guaranteed viral" reach, or give personalized financial/investment advice.
            4. Clearly separate educational market concepts from live market claims, and always include a concise risk disclaimer.
            5. NEVER copy or paraphrase another creator's script verbatim; generate 100% original @tradewithnoor111 content optimized for retention, saves, and shares.
            6. Match the requested language naturally:
               - ENGLISH: Crisp, modern, punchy creator English.
               - HINDI: Natural conversational Devanagari Hindi suitable for Indian retail traders.
               - ROMAN_HINDI: Natural conversational Hinglish written in Latin script (e.g. "Jab market liquidity sweep karta hai tabhi smart money enter karti hai...").
            """.trimIndent()
        )
    }

    private val contentItemSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Concise internal title for this Instagram content piece"),
            "hook" to Schema.string(description = "Powerful 1-3 second opening hook or Slide 1 headline"),
            "scriptOrBody" to Schema.string(description = "Full spoken script with emotion/pacing cues, or complete post/story body copy"),
            "visualDirection" to Schema.string(description = "Scene-by-scene visual direction, framing, or graphic layout specification"),
            "slides" to Schema.array(
                items = Schema.string(),
                description = "Scene subtitles for Reels, slide-by-slide breakdown for Carousels (5-10 slides), or Story frames"
            ),
            "caption" to Schema.string(description = "High-engagement Instagram caption tailored for @tradewithnoor111"),
            "hashtags" to Schema.array(
                items = Schema.string(),
                description = "8 to 15 relevant trading hashtags including #tradewithnoor111"
            ),
            "musicSuggestion" to Schema.string(description = "Background music mood/track style matching the emotion"),
            "transitionStyle" to Schema.string(description = "Editing transitions and motion effects"),
            "coverTitle" to Schema.string(description = "Bold 3-6 word Instagram Reel cover or post cover title"),
            "ctaText" to Schema.string(description = "Final slide or end-of-script call to action encouraging saves/shares"),
            "riskDisclaimer" to Schema.string(description = "Short educational & market risk disclaimer"),
            "bestTimeLabel" to Schema.string(description = "Suggested IST publishing window e.g. 08:30 PM IST")
        )
    )

    private val trendListSchema = Schema.obj(
        properties = mapOf(
            "trends" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "topic" to Schema.string(description = "Original trading topic or content angle"),
                        "formatType" to Schema.enumeration(listOf("REEL", "POST", "CAROUSEL", "STORY")),
                        "hookIdea" to Schema.string(description = "Scroll-stopping opening hook"),
                        "angleDescription" to Schema.string(description = "Why this resonates for retention, shares, and saves"),
                        "retentionScore" to Schema.integer(description = "Estimated retention/save fit score 60-96"),
                        "savePotential" to Schema.enumeration(listOf("HIGH", "MEDIUM", "STEADY")),
                        "duplicateWarning" to Schema.boolean(description = "True if too close to existing content topics"),
                        "sourceNote" to Schema.string(description = "Trend pattern insight without copying any creator")
                    )
                ),
                description = "4 to 6 original trading trend recommendations"
            )
        )
    )

    private val managerPlanSchema = Schema.obj(
        properties = mapOf(
            "strategySummary" to Schema.string(description = "AI Content Manager diagnosis and improvement recommendation based on account history"),
            "bestTimeRecommendation" to Schema.string(description = "Recommended daily 2-post schedule in IST"),
            "items" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "contentType" to Schema.enumeration(listOf("REEL", "POST", "CAROUSEL", "STORY")),
                        "category" to Schema.string(),
                        "title" to Schema.string(),
                        "hook" to Schema.string(),
                        "scriptOrBody" to Schema.string(),
                        "visualDirection" to Schema.string(),
                        "slides" to Schema.array(items = Schema.string()),
                        "caption" to Schema.string(),
                        "hashtags" to Schema.array(items = Schema.string()),
                        "musicSuggestion" to Schema.string(),
                        "transitionStyle" to Schema.string(),
                        "coverTitle" to Schema.string(),
                        "ctaText" to Schema.string(),
                        "riskDisclaimer" to Schema.string(),
                        "bestTimeLabel" to Schema.string()
                    )
                ),
                description = "Exactly 2 daily posts (e.g., 1 Reel + 1 Carousel/Post) ready for approval"
            )
        )
    )

    private fun buildStructuredConfig(
        schema: Schema,
        level: ThinkingLevel,
        maxTokens: Int = 4096
    ) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = maxTokens
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val contentPrimaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildStructuredConfig(contentItemSchema, ThinkingLevel.MINIMAL, 4096),
            systemInstruction = brandSystemInstruction
        )
    }

    private val contentFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildStructuredConfig(contentItemSchema, ThinkingLevel.MINIMAL, 4096),
            systemInstruction = brandSystemInstruction
        )
    }

    private val trendPrimaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildStructuredConfig(trendListSchema, ThinkingLevel.MINIMAL, 6144),
            systemInstruction = brandSystemInstruction
        )
    }

    private val trendFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildStructuredConfig(trendListSchema, ThinkingLevel.MINIMAL, 6144),
            systemInstruction = brandSystemInstruction
        )
    }

    private val managerPrimaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildStructuredConfig(managerPlanSchema, ThinkingLevel.LOW, 8192),
            systemInstruction = brandSystemInstruction
        )
    }

    private val managerFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildStructuredConfig(managerPlanSchema, ThinkingLevel.MINIMAL, 8192),
            systemInstruction = brandSystemInstruction
        )
    }

    private fun createStructuredPair(
        schema: Schema,
        @Suppress("UNUSED_PARAMETER") maxTokens: Int = 4096
    ): Pair<GenerativeModel, GenerativeModel> = when (schema) {
        trendListSchema -> trendPrimaryModel to trendFallbackModel
        managerPlanSchema -> managerPrimaryModel to managerFallbackModel
        else -> contentPrimaryModel to contentFallbackModel
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamStructuredJson(
        schema: Schema,
        promptText: String,
        maxTokens: Int = 4096,
        onPartialProgress: (Int) -> Unit = {}
    ): String {
        val (primary, fallback) = createStructuredPair(schema, maxTokens)
        return runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            var lastEmitMs = 0L
            model.generateContentStream(promptText).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    val now = System.currentTimeMillis()
                    if (now - lastEmitMs >= 160L) {
                        lastEmitMs = now
                        onPartialProgress(buffer.length)
                    }
                }
            }
            buffer.toString()
        }
    }

    suspend fun generateReelPackage(
        userId: String,
        category: String,
        topicPrompt: String,
        language: StudioLanguage,
        voiceGender: VoiceGender,
        onStreamChars: (Int) -> Unit = {}
    ): ContentItem {
        val prompt = """
            Create a complete Instagram 9:16 Reel package for @tradewithnoor111.
            Category: $category
            User Focus / Idea: ${topicPrompt.ifBlank { "Create a powerful, relatable trading angle in this category." }}
            Language: ${language.label} (${language.name})
            Voiceover Persona: ${voiceGender.label}

            Requirements:
            - Powerful 1-3 second opening hook that stops traders from scrolling.
            - Complete spoken voiceover script (30-50 seconds) in ${language.label}.
            - Scene-by-scene visual direction (Scene 1..5) for 9:16 vertical video.
            - Populate `slides` with 5 to 6 concise timed subtitle lines for automatic subtitles.
            - Emotion-matched background music suggestion & smooth transition style.
            - Bold Reel cover title (3-6 words).
            - High-retention Instagram caption + hashtags including #tradewithnoor111 + risk disclaimer.
        """.trimIndent()

        val jsonStr = streamStructuredJson(contentItemSchema, prompt, 4096, onStreamChars)
        if (jsonStr.isBlank()) throw IllegalStateException("AI returned empty Reel response.")
        return parseContentItem(
            json = JSONObject(jsonStr),
            userId = userId,
            contentType = ContentType.REEL,
            category = category,
            language = language,
            voiceGender = voiceGender
        )
    }

    suspend fun generatePostPackage(
        userId: String,
        category: String,
        postFormat: String,
        topicPrompt: String,
        language: StudioLanguage,
        onStreamChars: (Int) -> Unit = {}
    ): ContentItem {
        val prompt = """
            Create a complete Instagram Post package for @tradewithnoor111.
            Category: $category
            Format: $postFormat
            Topic Focus: ${topicPrompt.ifBlank { "Create an insightful, save-worthy post for active traders." }}
            Language: ${language.label} (${language.name})

            Requirements:
            - Punchy headline hook for the graphic.
            - Clear visual layout direction with dark purple/violet aesthetic & @tradewithnoor111 watermark.
            - Populate `slides` with 2-4 crisp bullet takeaways or quote lines to render onto the graphic.
            - Engaging Instagram caption, hashtags (#tradewithnoor111), CTA, and trading risk disclaimer.
        """.trimIndent()

        val jsonStr = streamStructuredJson(contentItemSchema, prompt, 4096, onStreamChars)
        if (jsonStr.isBlank()) throw IllegalStateException("AI returned empty Post response.")
        return parseContentItem(
            json = JSONObject(jsonStr),
            userId = userId,
            contentType = ContentType.POST,
            category = "$category ($postFormat)",
            language = language,
            voiceGender = VoiceGender.MALE
        )
    }

    suspend fun generateCarouselPackage(
        userId: String,
        topic: String,
        slideCount: Int,
        language: StudioLanguage,
        onStreamChars: (Int) -> Unit = {}
    ): ContentItem {
        val clampedSlides = slideCount.coerceIn(5, 10)
        val prompt = """
            Create a $clampedSlides-slide educational Instagram Carousel for @tradewithnoor111.
            Topic: $topic
            Language: ${language.label} (${language.name})

            Requirements:
            - Slide 1 (`hook`): Scroll-stopping headline.
            - `slides`: Exactly $clampedSlides strings formatted as "Slide N: [Headline] — [Clear educational takeaway + chart/diagram note]".
            - Final slide MUST end with a clear CTA to save, share, and follow @tradewithnoor111.
            - Consistent educational trading breakdown with zero fabricated prices or guaranteed profits.
            - Full caption, hashtags, coverTitle, and risk disclaimer.
        """.trimIndent()

        val jsonStr = streamStructuredJson(contentItemSchema, prompt, 6144, onStreamChars)
        if (jsonStr.isBlank()) throw IllegalStateException("AI returned empty Carousel response.")
        return parseContentItem(
            json = JSONObject(jsonStr),
            userId = userId,
            contentType = ContentType.CAROUSEL,
            category = topic.take(78),
            language = language,
            voiceGender = VoiceGender.MALE
        )
    }

    suspend fun generateStoryPackage(
        userId: String,
        storyType: String,
        topicPrompt: String,
        language: StudioLanguage,
        onStreamChars: (Int) -> Unit = {}
    ): ContentItem {
        val prompt = """
            Create an interactive Instagram Story sequence for @tradewithnoor111.
            Story Type: $storyType
            Topic Focus: ${topicPrompt.ifBlank { "Daily trader engagement & learning check-in." }}
            Language: ${language.label} (${language.name})

            Requirements:
            - `hook`: Bold 9:16 Story headline or question.
            - `scriptOrBody`: Complete interactive sticker details (Poll options A/B, Quiz options with correct answer explanation, or Challenge instructions).
            - `slides`: 3 Story frames (Frame 1: Hook/Prompt, Frame 2: Interactive Poll/Quiz/Tip, Frame 3: Breakdown + CTA to @tradewithnoor111).
            - Include educational risk disclaimer where market direction or setups are discussed.
        """.trimIndent()

        val jsonStr = streamStructuredJson(contentItemSchema, prompt, 4096, onStreamChars)
        if (jsonStr.isBlank()) throw IllegalStateException("AI returned empty Story response.")
        return parseContentItem(
            json = JSONObject(jsonStr),
            userId = userId,
            contentType = ContentType.STORY,
            category = storyType,
            language = language,
            voiceGender = VoiceGender.FEMALE
        )
    }

    suspend fun researchTradingTrends(
        userId: String,
        existingTitles: List<String>,
        focusArea: String,
        accountSummary: String
    ): List<TrendItem> {
        val recentTopics = existingTitles.take(15).joinToString("; ").ifBlank { "None yet" }
        val prompt = """
            Act as an Instagram Trading Trend Strategist for @tradewithnoor111.
            Focus Area: ${focusArea.ifBlank { "All trading content formats (mindset, SMC, price action, emotional reality, funny memes)" }}
            Connected Account Context: $accountSummary
            Recent Existing Content Titles (avoid repeating these!): $recentTopics

            Generate 5 original, high-retention Instagram content ideas inspired by current trading creator audience patterns.
            Do NOT promise viral outcomes. Focus on saves, shares, and watch retention.
            Mark `duplicateWarning = true` only if an idea overlaps heavily with Existing Content Titles, otherwise `false`.
        """.trimIndent()

        val jsonStr = streamStructuredJson(trendListSchema, prompt, 6144)
        if (jsonStr.isBlank()) throw IllegalStateException("AI returned empty Trend Research response.")
        val root = JSONObject(jsonStr)
        val arr = root.optJSONArray("trends") ?: JSONArray()
        return (0 until arr.length()).map { idx ->
            val obj = arr.getJSONObject(idx)
            TrendItem(
                userId = userId,
                topic = obj.optString("topic", "Trading Psychology Angle"),
                formatType = ContentType.fromRaw(obj.optString("formatType")).name,
                hookIdea = obj.optString("hookIdea", "Stop rushing into candles."),
                angleDescription = obj.optString("angleDescription", ""),
                retentionScore = obj.optLong("retentionScore", 84L).coerceIn(0L, 100L),
                savePotential = SavePotential.fromRaw(obj.optString("savePotential")).name,
                duplicateWarning = obj.optBoolean("duplicateWarning", false),
                sourceNote = obj.optString("sourceNote", "Original trading audience retention pattern")
            )
        }
    }

    suspend fun generateDailyManagerPlan(
        userId: String,
        existingTitles: List<String>,
        language: StudioLanguage,
        voiceGender: VoiceGender,
        accountMetricsSummary: String,
        dailyTarget: Int
    ): DailyPlanBundle {
        val recentList = existingTitles.take(20).joinToString(" | ").ifBlank { "No prior posts yet." }
        val prompt = """
            You are the Autonomous AI Content Manager for @tradewithnoor111 (Daily Target: $dailyTarget posts/day).
            Account Insights Context: $accountMetricsSummary
            Already Planned/Published Titles (DO NOT DUPLICATE): $recentList
            Preferred Language: ${language.label} (${language.name})
            Voiceover Persona: ${voiceGender.label}

            Tasks:
            1. Write `strategySummary` analyzing what mix of emotional, motivational, educational (SMC/Price Action), and relatable trading content will maximize saves, shares, and retention today.
            2. Suggest `bestTimeRecommendation` in IST for Indian & global market traders.
            3. Create exactly 2 fresh, non-duplicate daily items in `items` (e.g., 1 high-retention Reel and 1 save-worthy Carousel or Post) with complete hooks, scripts, slides, captions, hashtags, and disclaimers.
        """.trimIndent()

        val jsonStr = streamStructuredJson(managerPlanSchema, prompt, 8192)
        if (jsonStr.isBlank()) throw IllegalStateException("AI returned empty Content Manager plan.")
        val root = JSONObject(jsonStr)
        val itemsArr = root.optJSONArray("items") ?: JSONArray()
        val now = System.currentTimeMillis()
        val parsed = (0 until itemsArr.length()).mapIndexed { index, _ ->
            val obj = itemsArr.getJSONObject(index)
            val cType = ContentType.fromRaw(obj.optString("contentType"))
            val cat = obj.optString("category", "Trading Strategy")
            parseContentItem(
                json = obj,
                userId = userId,
                contentType = cType,
                category = cat,
                language = language,
                voiceGender = voiceGender
            ).copy(
                status = ContentStatus.DRAFT.name,
                scheduledEpochMs = now + (index + 1) * 4L * 3600_000L
            )
        }
        return DailyPlanBundle(
            strategySummary = root.optString("strategySummary", "Balanced daily trading mix ready."),
            bestTimeRecommendation = root.optString("bestTimeRecommendation", "12:30 PM IST & 08:30 PM IST"),
            plannedItems = parsed
        )
    }

    private fun parseContentItem(
        json: JSONObject,
        userId: String,
        contentType: ContentType,
        category: String,
        language: StudioLanguage,
        voiceGender: VoiceGender
    ): ContentItem {
        val slidesArr = json.optJSONArray("slides") ?: JSONArray()
        val slides = (0 until slidesArr.length()).mapNotNull {
            slidesArr.optString(it).takeIf { s -> s.isNotBlank() }
        }
        val tagsArr = json.optJSONArray("hashtags") ?: JSONArray()
        val hashtags = (0 until tagsArr.length()).mapNotNull {
            val raw = tagsArr.optString(it).trim()
            if (raw.isBlank()) null else if (raw.startsWith("#")) raw else "#$raw"
        }.ifEmpty { listOf("#tradewithnoor111", "#tradingpsychology", "#smc", "#priceaction") }

        return ContentItem(
            userId = userId,
            contentType = contentType.name,
            category = category.take(80),
            title = json.optString("title", "Trading Studio Draft").take(160),
            hook = json.optString("hook", "").take(300),
            scriptOrBody = json.optString("scriptOrBody", "").take(8000),
            visualDirection = json.optString("visualDirection", "").take(4000),
            slides = slides,
            caption = json.optString("caption", "").take(2500),
            hashtags = hashtags,
            language = language.name,
            voiceGender = voiceGender.name,
            musicSuggestion = json.optString("musicSuggestion", "Cinematic dark ambient beat").take(200),
            transitionStyle = json.optString("transitionStyle", "Smooth zoom cut").take(200),
            coverTitle = json.optString("coverTitle", "TRADE WITH DISCIPLINE").take(160),
            ctaText = json.optString("ctaText", "Save & follow @tradewithnoor111").take(240),
            riskDisclaimer = json.optString(
                "riskDisclaimer",
                "Educational trading content only. Not financial advice."
            ).take(400),
            status = ContentStatus.DRAFT.name,
            scheduledEpochMs = System.currentTimeMillis() + 6L * 3600_000L,
            bestTimeLabel = json.optString("bestTimeLabel", "08:30 PM IST").take(64)
        )
    }
}
