package com.example.data.ai

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.speech.tts.TextToSpeech
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Log
import com.example.R
import com.example.data.model.BrandKit
import com.example.data.model.ContentItem
import com.example.data.model.ContentType
import com.example.data.model.StudioLanguage
import com.example.data.model.VoiceGender
import com.example.data.model.WatermarkPosition
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

private const val TAG = "AiMediaService"

data class ExportedMediaResult(
    val filePath: String,
    val mimeType: String,
    val summaryLabel: String,
    val savedToGallery: Boolean
)

class AiMediaService(private val context: Context) {

    private val imageModel9x16 by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(AspectRatio.PORTRAIT_9x16)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
        )
    }

    private val imageModel3x4 by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(AspectRatio.PORTRAIT_3x4)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
        )
    }

    private var tts: TextToSpeech? = null
    private var ttsReady = false

    suspend fun generateAiArtwork(
        prompt: String,
        portrait9x16: Boolean
    ): Result<Bitmap> {
        return try {
            val fullPrompt = """
                Dark luxury purple and obsidian violet financial trading editorial visual,
                no watermark text, clean composition with negative space for typography: $prompt
            """.trimIndent()
            val model = if (portrait9x16) imageModel9x16 else imageModel3x4
            val bitmap = withTimeout(60_000L) {
                val response = model.generateContent(fullPrompt)
                val imagePart = response.candidates.firstOrNull()
                    ?.content?.parts?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()
                imagePart?.image
            }
            if (bitmap != null) {
                Result.success(bitmap)
            } else {
                Result.failure(IllegalStateException("Image model returned no image bytes."))
            }
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("AI image generation timed out after 60 seconds."))
        } catch (e: QuotaExceededException) {
            Result.failure(IllegalStateException("AI image generation quota exceeded. Upgrade to Blaze or retry later."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI image generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun renderBrandedGraphicPng(
        item: ContentItem,
        brandKit: BrandKit,
        backgroundBitmap: Bitmap?,
        slideIndex: Int = 0
    ): Result<ExportedMediaResult> = withContext(Dispatchers.Default) {
        try {
            val isTall = item.parsedType == ContentType.REEL || item.parsedType == ContentType.STORY
            val width = 1080
            val height = if (isTall) 1920 else 1350
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)

            val slideText = item.slides.getOrNull(slideIndex).orEmpty()
            val headline = if (slideIndex == 0) {
                item.coverTitle.ifBlank { item.hook.ifBlank { item.title } }
            } else {
                "Slide ${slideIndex + 1}"
            }
            val body = if (slideIndex == 0 && item.parsedType != ContentType.CAROUSEL) {
                item.hook.ifBlank { item.scriptOrBody.take(220) }
            } else {
                slideText.ifBlank { item.scriptOrBody.take(260) }
            }

            drawBrandedFrame(
                canvas = canvas,
                width = width,
                height = height,
                brandKit = brandKit,
                backgroundBitmap = backgroundBitmap,
                categoryBadge = item.category.uppercase(Locale.US),
                headline = headline,
                body = body,
                subtitle = if (item.parsedType == ContentType.CAROUSEL) {
                    "Slide ${slideIndex + 1}/${item.slides.size.coerceAtLeast(1)} • ${item.ctaText}"
                } else {
                    item.ctaText
                },
                disclaimer = item.riskDisclaimer
            )

            val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
            val safeName = "noor_${item.parsedType.name.lowercase()}_${System.currentTimeMillis()}.png"
            val outFile = File(exportsDir, safeName)
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 96, fos)
            }
            val savedGallery = saveImageToMediaStore(bmp, safeName)
            bmp.recycle()

            Result.success(
                ExportedMediaResult(
                    filePath = outFile.absolutePath,
                    mimeType = "image/png",
                    summaryLabel = if (savedGallery) "Exported PNG to app & Pictures/NoorSocialAI" else "Exported PNG to app exports",
                    savedToGallery = savedGallery
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "PNG render failed", e)
            Result.failure(e)
        }
    }

    suspend fun exportReelMp4(
        item: ContentItem,
        brandKit: BrandKit,
        backgroundBitmap: Bitmap?
    ): Result<ExportedMediaResult> = withContext(Dispatchers.Default) {
        val width = 720
        val height = 1280
        val fps = 12
        val sceneLines = item.slides.ifEmpty {
            listOf(
                item.hook.ifBlank { item.title },
                item.scriptOrBody.take(180),
                item.ctaText.ifBlank { "Follow @tradewithnoor111" }
            )
        }
        val secondsPerScene = 2
        val totalFrames = sceneLines.size.coerceIn(2, 6) * secondsPerScene * fps

        val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
        val fileName = "noor_reel_9x16_${System.currentTimeMillis()}.mp4"
        val outFile = File(exportsDir, fileName)

        var codec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false

        try {
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, 2_400_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = codec.createInputSurface()
            codec.start()

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var trackIndex = -1
            val bufferInfo = MediaCodec.BufferInfo()
            val cachedLogo = BitmapFactory.decodeResource(context.resources, R.drawable.ic_brand_n_logo)

            try {
                for (frameIdx in 0 until totalFrames) {
                    val sceneIdx = (frameIdx / (secondsPerScene * fps)).coerceAtMost(sceneLines.lastIndex)
                    val progress = (frameIdx % (secondsPerScene * fps)).toFloat() / (secondsPerScene * fps).toFloat()

                    val canvas = inputSurface.lockCanvas(null)
                    try {
                        drawBrandedFrame(
                            canvas = canvas,
                            width = width,
                            height = height,
                            brandKit = brandKit,
                            backgroundBitmap = backgroundBitmap,
                            logoBitmap = cachedLogo,
                            categoryBadge = "${item.category.uppercase(Locale.US)} • SCENE ${sceneIdx + 1}/${sceneLines.size}",
                            headline = if (sceneIdx == 0) item.coverTitle.ifBlank { item.title } else item.title,
                            body = sceneLines[sceneIdx],
                            subtitle = "♪ ${item.musicSuggestion} • ${item.transitionStyle}",
                            disclaimer = item.riskDisclaimer,
                            sceneProgress = progress
                        )
                    } finally {
                        inputSurface.unlockCanvasAndPost(canvas)
                    }

                    drainEncoder(codec, muxer, bufferInfo, endOfStream = false, onTrackAdded = { idx ->
                        trackIndex = idx
                        muxer.start()
                        muxerStarted = true
                    }, trackIndexProvider = { trackIndex }, muxerStartedProvider = { muxerStarted })
                }
            } finally {
                cachedLogo?.recycle()
            }

            codec.signalEndOfInputStream()
            drainEncoder(codec, muxer, bufferInfo, endOfStream = true, onTrackAdded = { idx ->
                trackIndex = idx
                muxer.start()
                muxerStarted = true
            }, trackIndexProvider = { trackIndex }, muxerStartedProvider = { muxerStarted })

            val savedGallery = saveVideoToMediaStore(outFile, fileName)
            Result.success(
                ExportedMediaResult(
                    filePath = outFile.absolutePath,
                    mimeType = "video/mp4",
                    summaryLabel = if (savedGallery) "9:16 MP4 Reel saved to Movies/NoorSocialAI" else "9:16 MP4 Reel exported locally",
                    savedToGallery = savedGallery
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "9:16 MP4 export failed", e)
            Result.failure(IllegalStateException("9:16 MP4 render failed: ${e.localizedMessage}"))
        } finally {
            try { codec?.stop() } catch (_: Exception) {}
            try { codec?.release() } catch (_: Exception) {}
            try { if (muxerStarted) muxer?.stop() } catch (_: Exception) {}
            try { muxer?.release() } catch (_: Exception) {}
        }
    }

    private fun drainEncoder(
        codec: MediaCodec,
        muxer: MediaMuxer,
        bufferInfo: MediaCodec.BufferInfo,
        endOfStream: Boolean,
        onTrackAdded: (Int) -> Unit,
        trackIndexProvider: () -> Int,
        muxerStartedProvider: () -> Boolean
    ) {
        var eosRetries = 0
        while (true) {
            val outputIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
            when {
                outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!endOfStream) break
                    eosRetries++
                    if (eosRetries > 150) break
                }
                outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    if (!muxerStartedProvider()) {
                        val idx = muxer.addTrack(codec.outputFormat)
                        onTrackAdded(idx)
                    }
                }
                outputIndex >= 0 -> {
                    val encodedData = codec.getOutputBuffer(outputIndex)
                    if (encodedData != null && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bufferInfo.size > 0 && muxerStartedProvider()) {
                        encodedData.position(bufferInfo.offset)
                        encodedData.limit(bufferInfo.offset + bufferInfo.size)
                        muxer.writeSampleData(trackIndexProvider(), encodedData, bufferInfo)
                    }
                    codec.releaseOutputBuffer(outputIndex, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                }
            }
        }
    }

    private fun drawBrandedFrame(
        canvas: Canvas,
        width: Int,
        height: Int,
        brandKit: BrandKit,
        backgroundBitmap: Bitmap?,
        logoBitmap: Bitmap? = null,
        categoryBadge: String,
        headline: String,
        body: String,
        subtitle: String,
        disclaimer: String,
        sceneProgress: Float? = null
    ) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    safeColor(brandKit.backgroundColorHex, 0xFF0D061A.toInt()),
                    0xFF1F0F3D.toInt(),
                    0xFF0A0415.toInt()
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        if (backgroundBitmap != null) {
            val dst = RectF(0f, 0f, width.toFloat(), height.toFloat())
            val alphaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { alpha = 155 }
            canvas.drawBitmap(backgroundBitmap, null, dst, alphaPaint)
            val scrimPaint = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, 0f, height.toFloat(),
                    intArrayOf(0xAA0D061A.toInt(), 0x77190B33.toInt(), 0xEE090412.toInt()),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), scrimPaint)
        }

        // Glow accent orb
        val primaryCol = safeColor(brandKit.primaryColorHex, 0xFF7C3AED.toInt())
        val accentCol = safeColor(brandKit.accentColorHex, 0xFFC084FC.toInt())
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = (primaryCol and 0x00FFFFFF) or 0x44000000
        }
        canvas.drawCircle(width * 0.85f, height * 0.14f, width * 0.38f, glowPaint)

        // Brand Logo Badge (N)
        val shouldRecycleLogo = logoBitmap == null
        val logo = logoBitmap ?: BitmapFactory.decodeResource(context.resources, R.drawable.ic_brand_n_logo)
        val badgeSize = (width * 0.085f)
        val pad = width * 0.07f
        if (logo != null) {
            val badgeRect = RectF(pad, pad, pad + badgeSize, pad + badgeSize)
            canvas.drawRoundRect(badgeRect, 18f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF160B2B.toInt() })
            canvas.drawBitmap(logo, null, badgeRect, Paint(Paint.ANTI_ALIAS_FLAG))
            if (shouldRecycleLogo) logo.recycle()
        }

        // Handle top label
        val handlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentCol
            textSize = width * 0.032f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(brandKit.username, pad + badgeSize + 20f, pad + badgeSize * 0.63f, handlePaint)

        // Category pill
        val pillTop = pad + badgeSize + 44f
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x557C3AED
            style = Paint.Style.FILL
        }
        val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentCol
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val pillRect = RectF(pad, pillTop, width - pad, pillTop + 54f)
        canvas.drawRoundRect(pillRect, 27f, 27f, pillPaint)
        canvas.drawRoundRect(pillRect, 27f, 27f, pillBorder)
        val pillTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = width * 0.025f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(categoryBadge.take(42), pad + 26f, pillTop + 36f, pillTextPaint)

        // Headline
        val headlinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = width * 0.062f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val headlineLayout = StaticLayout.Builder
            .obtain(headline, 0, headline.length, headlinePaint, (width - pad * 2).toInt())
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setMaxLines(4)
            .build()
        canvas.save()
        canvas.translate(pad, pillTop + 96f)
        headlineLayout.draw(canvas)
        canvas.restore()

        // Main Subtitle / Body Card
        val cardTop = pillTop + 120f + headlineLayout.height + 36f
        val cardBottom = height - pad - 150f
        val cardRect = RectF(pad, cardTop, width - pad, cardBottom.coerceAtLeast(cardTop + 260f))
        canvas.drawRoundRect(
            cardRect,
            32f,
            32f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xAA170B2E.toInt() }
        )
        canvas.drawRoundRect(
            cardRect,
            32f,
            32f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentCol
                alpha = 110
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }
        )

        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF3E8FF.toInt()
            textSize = width * 0.042f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val bodyLayout = StaticLayout.Builder
            .obtain(body, 0, body.length, bodyPaint, (cardRect.width() - 64f).toInt())
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(8f, 1.15f)
            .setMaxLines(10)
            .build()
        canvas.save()
        canvas.translate(cardRect.left + 32f, cardRect.top + 38f)
        bodyLayout.draw(canvas)
        canvas.restore()

        // Subtitle / CTA line inside card bottom
        val ctaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentCol
            textSize = width * 0.028f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(subtitle.take(58), cardRect.left + 32f, cardRect.bottom - 36f, ctaPaint)

        // Optional scene progress bar for 9:16 MP4 export
        if (sceneProgress != null) {
            val barY = height - pad - 92f
            canvas.drawRoundRect(
                RectF(pad, barY, width - pad, barY + 10f),
                5f, 5f,
                Paint().apply { color = 0x44FFFFFF }
            )
            canvas.drawRoundRect(
                RectF(pad, barY, pad + (width - pad * 2) * sceneProgress.coerceIn(0.05f, 1f), barY + 10f),
                5f, 5f,
                Paint().apply { color = accentCol }
            )
        }

        // Watermark + Disclaimer footer
        val watermarkAlpha = (brandKit.watermarkOpacity.coerceIn(0.1, 1.0) * 255).toInt()
        val wmPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentCol
            alpha = watermarkAlpha
            textSize = width * 0.028f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val wmY = when (WatermarkPosition.fromRaw(brandKit.watermarkPosition)) {
            WatermarkPosition.TOP_RIGHT -> pad + badgeSize * 0.63f
            else -> height - pad - 42f
        }
        val wmX = when (WatermarkPosition.fromRaw(brandKit.watermarkPosition)) {
            WatermarkPosition.BOTTOM_CENTER -> (width - wmPaint.measureText(brandKit.username)) / 2f
            else -> width - pad - wmPaint.measureText(brandKit.username)
        }
        canvas.drawText(brandKit.username, wmX, wmY, wmPaint)

        val discPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFB8A9D6.toInt()
            textSize = width * 0.020f
        }
        canvas.drawText(disclaimer.take(78), pad, height - pad, discPaint)
    }

    private fun safeColor(hex: String, fallback: Int): Int =
        try {
            Color.parseColor(hex)
        } catch (_: Exception) {
            fallback
        }

    private fun saveImageToMediaStore(bitmap: Bitmap, fileName: String): Boolean =
        try {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/NoorSocialAI")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 96, out)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            true
        } catch (e: Exception) {
            Log.w(TAG, "MediaStore image export skipped/failed", e)
            false
        }

    private fun saveVideoToMediaStore(file: File, fileName: String): Boolean =
        try {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/NoorSocialAI")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                file.inputStream().use { input -> input.copyTo(out) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            true
        } catch (e: Exception) {
            Log.w(TAG, "MediaStore video export skipped/failed", e)
            false
        }

    fun speakVoiceoverPreview(
        text: String,
        language: StudioLanguage,
        voiceGender: VoiceGender,
        onStatus: (String) -> Unit
    ) {
        if (text.isBlank()) {
            onStatus("Script is empty.")
            return
        }
        val currentTts = tts
        if (currentTts != null && ttsReady) {
            dispatchTts(currentTts, text, language, voiceGender, onStatus)
        } else {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    ttsReady = true
                    tts?.let { dispatchTts(it, text, language, voiceGender, onStatus) }
                } else {
                    onStatus("Device TTS engine unavailable for audio preview.")
                }
            }
        }
    }

    private fun dispatchTts(
        engine: TextToSpeech,
        text: String,
        language: StudioLanguage,
        voiceGender: VoiceGender,
        onStatus: (String) -> Unit
    ) {
        val locale = when (language) {
            StudioLanguage.HINDI -> Locale("hi", "IN")
            StudioLanguage.ROMAN_HINDI -> Locale("en", "IN")
            StudioLanguage.ENGLISH -> Locale("en", "US")
        }
        engine.language = locale
        // Adjust pitch cleanly and select matching gender voice if the device TTS exposes one
        val matchingVoice = engine.voices?.firstOrNull { voice ->
            val langMatches = voice.locale.language == locale.language
            val nameLower = voice.name.lowercase(Locale.US)
            val genderMatches = if (voiceGender == VoiceGender.FEMALE) {
                "female" in nameLower || "f00" in nameLower || "sfg" in nameLower
            } else {
                "male" in nameLower || "m00" in nameLower || "smg" in nameLower
            }
            langMatches && genderMatches
        }
        if (matchingVoice != null) {
            engine.voice = matchingVoice
        }
        engine.setPitch(if (voiceGender == VoiceGender.FEMALE) 1.08f else 0.90f)
        engine.setSpeechRate(0.98f)
        engine.speak(text.take(1800), TextToSpeech.QUEUE_FLUSH, null, "noor_preview")
        onStatus("Playing ${language.label} (${voiceGender.label}) preview...")
    }

    fun stopVoiceoverPreview() {
        tts?.stop()
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ttsReady = false
    }
}
