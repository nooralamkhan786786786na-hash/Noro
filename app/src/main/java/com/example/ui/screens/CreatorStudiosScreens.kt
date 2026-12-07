package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ai.ExportedMediaResult
import com.example.data.model.ContentItem
import com.example.data.model.ContentType
import com.example.data.model.StudioCatalog
import com.example.data.model.StudioLanguage
import com.example.data.model.VoiceGender
import com.example.ui.ActionState
import com.example.ui.UiState
import com.example.ui.components.AiPrimaryButton
import com.example.ui.components.BrandHandleChip
import com.example.ui.components.ContentItemRowCard
import com.example.ui.components.GlowingCard
import com.example.ui.components.LanguageAndVoiceSelector
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonLoss
import com.example.ui.theme.DeepRoyalViolet
import com.example.ui.theme.ElectricAmethyst
import com.example.ui.theme.EmeraldProfit
import com.example.ui.theme.MutedLavender
import com.example.ui.theme.NeonLavender
import com.example.ui.theme.SoftLilac
import com.example.ui.theme.StudioIcons
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReelsStudioScreen(
    contentItemsState: UiState<List<ContentItem>>,
    aiGenState: ActionState<ContentItem>,
    artworkState: ActionState<Bitmap>,
    exportState: ActionState<ExportedMediaResult>,
    ttsStatus: String?,
    onGenerateReel: (category: String, topic: String, lang: StudioLanguage, voice: VoiceGender) -> Unit,
    onGenerateArtwork: (prompt: String, portrait9x16: Boolean) -> Unit,
    onExportReelMp4: (ContentItem) -> Unit,
    onExportCoverPng: (ContentItem) -> Unit,
    onShareExported: (filePath: String, mimeType: String?) -> Unit,
    onPlayVoiceover: (String, StudioLanguage, VoiceGender) -> Unit,
    onStopVoiceover: () -> Unit,
    onOpenItem: (ContentItem) -> Unit,
    onApproveItem: (ContentItem) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(StudioCatalog.reelCategories.first()) }
    var topicPrompt by remember { mutableStateOf("") }
    var selectedLanguage by remember { mutableStateOf(StudioLanguage.ROMAN_HINDI) }
    var selectedVoice by remember { mutableStateOf(VoiceGender.MALE) }

    val reels = remember(contentItemsState) {
        ((contentItemsState as? UiState.Success)?.data.orEmpty())
            .filter { it.parsedType == ContentType.REEL }
    }
    val latestReel = (aiGenState as? ActionState.Success)?.data ?: reels.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "AI Reels Studio",
                subtitle = "16 trading categories • 9:16 MP4 export • Hindi / Roman Hindi / English",
                badgeText = "9:16 REELS"
            )
        }

        item {
            GlowingCard {
                Text("SELECT REEL CATEGORY (16)", style = MaterialTheme.typography.labelMedium, color = MutedLavender)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(StudioCatalog.reelCategories, key = { it }) { cat ->
                        FilterChip(
                            selected = cat == selectedCategory,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricAmethyst,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = topicPrompt,
                    onValueChange = { topicPrompt = it },
                    label = { Text("Trading angle or emotion (optional)") },
                    placeholder = { Text("e.g., Late night chart review after a red day...") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reel_topic_input")
                )
                Spacer(modifier = Modifier.height(12.dp))
                LanguageAndVoiceSelector(
                    selectedLanguage = selectedLanguage,
                    onLanguageSelected = { selectedLanguage = it },
                    selectedVoice = selectedVoice,
                    onVoiceSelected = { selectedVoice = it }
                )
                Spacer(modifier = Modifier.height(14.dp))
                AiPrimaryButton(
                    text = "Generate Complete Reel Package",
                    icon = StudioIcons.MovieCreation,
                    isLoading = aiGenState is ActionState.Loading,
                    testTag = "generate_reel_button"
                ) {
                    onGenerateReel(selectedCategory, topicPrompt, selectedLanguage, selectedVoice)
                }

                if (aiGenState is ActionState.Loading) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(aiGenState.progressLabel, style = MaterialTheme.typography.labelSmall, color = NeonLavender)
                }
                if (aiGenState is ActionState.Error) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(aiGenState.message, style = MaterialTheme.typography.bodySmall, color = CrimsonLoss)
                }
            }
        }

        if (latestReel != null) {
            item {
                GlowingCard(highlightBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ACTIVE REEL PRODUCTION", style = MaterialTheme.typography.labelMedium, color = ChampagneGold)
                        BrandHandleChip()
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(latestReel.title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("1–3s Hook: ${latestReel.hook}", style = MaterialTheme.typography.bodyMedium, color = NeonLavender)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(latestReel.scriptOrBody, style = MaterialTheme.typography.bodySmall, color = SoftLilac)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Cover Title: ${latestReel.coverTitle}", style = MaterialTheme.typography.labelMedium, color = ChampagneGold)
                    Text("Music Mood: ${latestReel.musicSuggestion}", style = MaterialTheme.typography.labelSmall, color = MutedLavender)
                    Text("Transitions: ${latestReel.transitionStyle}", style = MaterialTheme.typography.labelSmall, color = MutedLavender)

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onPlayVoiceover(latestReel.scriptOrBody, latestReel.parsedLanguage, latestReel.parsedVoiceGender) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Voiceover")
                        }
                        OutlinedButton(
                            onClick = onStopVoiceover,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(StudioIcons.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Stop Audio")
                        }
                    }
                    if (!ttsStatus.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(ttsStatus, style = MaterialTheme.typography.labelSmall, color = NeonLavender)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onGenerateArtwork("${latestReel.title} ${latestReel.visualDirection}", true) },
                            enabled = artworkState !is ActionState.Loading,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("generate_reel_art_button")
                        ) {
                            Icon(StudioIcons.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("AI Visual")
                        }
                        Button(
                            onClick = { onExportReelMp4(latestReel) },
                            enabled = exportState !is ActionState.Loading,
                            colors = ButtonDefaults.buttonColors(containerColor = DeepRoyalViolet),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_reel_mp4_button")
                        ) {
                            Icon(StudioIcons.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Export 9:16")
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { onExportCoverPng(latestReel) }, modifier = Modifier.weight(1f)) {
                            Text("Export Cover PNG")
                        }
                        Button(onClick = { onApproveItem(latestReel) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Queue Reel")
                        }
                    }

                    ArtworkAndExportFeedback(artworkState, exportState, onShareExported)
                }
            }
        }

        item {
            SectionHeader(title = "Saved Reels (${reels.size})", subtitle = "Tap any Reel to edit, preview, or publish")
        }
        items(reels, key = { it.id }) { reel ->
            ContentItemRowCard(
                item = reel,
                onOpenDetail = { onOpenItem(reel) },
                onQuickApprove = { onApproveItem(reel) }
            )
        }
    }
}

@Composable
fun PostCreatorScreen(
    contentItemsState: UiState<List<ContentItem>>,
    aiGenState: ActionState<ContentItem>,
    artworkState: ActionState<Bitmap>,
    exportState: ActionState<ExportedMediaResult>,
    onGeneratePost: (category: String, format: String, topic: String, lang: StudioLanguage) -> Unit,
    onGenerateArtwork: (prompt: String, portrait9x16: Boolean) -> Unit,
    onExportPng: (ContentItem) -> Unit,
    onShareExported: (filePath: String, mimeType: String?) -> Unit,
    onOpenItem: (ContentItem) -> Unit,
    onApproveItem: (ContentItem) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(StudioCatalog.postCategories.first()) }
    var selectedFormat by remember { mutableStateOf(StudioCatalog.postFormats.first()) }
    var topicPrompt by remember { mutableStateOf("") }
    var selectedLanguage by remember { mutableStateOf(StudioLanguage.ENGLISH) }

    val posts = remember(contentItemsState) {
        ((contentItemsState as? UiState.Success)?.data.orEmpty())
            .filter { it.parsedType == ContentType.POST }
    }
    val latestPost = (aiGenState as? ActionState.Success)?.data?.takeIf { it.parsedType == ContentType.POST } ?: posts.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "AI Post Designer",
                subtitle = "14 trading categories • Quote cards, infographics & @tradewithnoor111 branding",
                badgeText = "FEED POSTS"
            )
        }
        item {
            GlowingCard {
                Text("POST CATEGORY", style = MaterialTheme.typography.labelMedium, color = MutedLavender)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(StudioCatalog.postCategories, key = { it }) { cat ->
                        FilterChip(
                            selected = cat == selectedCategory,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ElectricAmethyst, selectedLabelColor = Color.White)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("FORMAT", style = MaterialTheme.typography.labelMedium, color = MutedLavender)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioCatalog.postFormats.forEach { fmt ->
                        FilterChip(
                            selected = fmt == selectedFormat,
                            onClick = { selectedFormat = fmt },
                            label = { Text(fmt) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = topicPrompt,
                    onValueChange = { topicPrompt = it },
                    label = { Text("Concept or chart lesson (optional)") },
                    placeholder = { Text("e.g., Why liquidity sweeps happen above equal highs...") },
                    modifier = Modifier.fillMaxWidth().testTag("post_topic_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                LanguageAndVoiceSelector(selectedLanguage = selectedLanguage, onLanguageSelected = { selectedLanguage = it })
                Spacer(modifier = Modifier.height(12.dp))
                AiPrimaryButton(
                    text = "Design Trading Post",
                    icon = StudioIcons.PostAdd,
                    isLoading = aiGenState is ActionState.Loading,
                    testTag = "generate_post_button"
                ) {
                    onGeneratePost(selectedCategory, selectedFormat, topicPrompt, selectedLanguage)
                }
            }
        }

        if (latestPost != null) {
            item {
                GlowingCard(highlightBorder = true) {
                    Text(latestPost.coverTitle, style = MaterialTheme.typography.headlineSmall, color = ChampagneGold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(latestPost.hook, style = MaterialTheme.typography.bodyLarge, color = Color.White)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(latestPost.caption, style = MaterialTheme.typography.bodySmall, color = SoftLilac)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onGenerateArtwork("${latestPost.title} ${latestPost.visualDirection}", false) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("AI Visual")
                        }
                        Button(onClick = { onExportPng(latestPost) }, modifier = Modifier.weight(1f)) {
                            Text("Export Brand PNG")
                        }
                    }
                    ArtworkAndExportFeedback(artworkState, exportState, onShareExported)
                }
            }
        }

        items(posts, key = { it.id }) { post ->
            ContentItemRowCard(item = post, onOpenDetail = { onOpenItem(post) }, onQuickApprove = { onApproveItem(post) })
        }
    }
}

@Composable
fun CarouselCreatorScreen(
    contentItemsState: UiState<List<ContentItem>>,
    aiGenState: ActionState<ContentItem>,
    exportState: ActionState<ExportedMediaResult>,
    onGenerateCarousel: (topic: String, slideCount: Int, lang: StudioLanguage) -> Unit,
    onExportSlidePng: (ContentItem, Int) -> Unit,
    onShareExported: (filePath: String, mimeType: String?) -> Unit,
    onOpenItem: (ContentItem) -> Unit,
    onApproveItem: (ContentItem) -> Unit
) {
    var selectedTopic by remember { mutableStateOf(StudioCatalog.carouselTopics.first()) }
    var customTopic by remember { mutableStateOf("") }
    var slideCount by remember { mutableFloatStateOf(7f) }
    var selectedLanguage by remember { mutableStateOf(StudioLanguage.ENGLISH) }

    val carousels = remember(contentItemsState) {
        ((contentItemsState as? UiState.Success)?.data.orEmpty())
            .filter { it.parsedType == ContentType.CAROUSEL }
    }
    val latest = (aiGenState as? ActionState.Success)?.data?.takeIf { it.parsedType == ContentType.CAROUSEL } ?: carousels.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "AI Carousel Creator",
                subtitle = "5–10 slide structured trading lessons with final CTA",
                badgeText = "${slideCount.roundToInt()} SLIDES"
            )
        }
        item {
            GlowingCard {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(StudioCatalog.carouselTopics, key = { it }) { topic ->
                        FilterChip(
                            selected = topic == selectedTopic && customTopic.isBlank(),
                            onClick = {
                                selectedTopic = topic
                                customTopic = ""
                            },
                            label = { Text(topic) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = customTopic,
                    onValueChange = { customTopic = it },
                    label = { Text("Or enter custom carousel topic") },
                    modifier = Modifier.fillMaxWidth().testTag("carousel_topic_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text("Slide Count: ${slideCount.roundToInt()} slides (5–10)", style = MaterialTheme.typography.labelMedium, color = SoftLilac)
                Slider(
                    value = slideCount,
                    onValueChange = { slideCount = it },
                    valueRange = 5f..10f,
                    steps = 4
                )
                LanguageAndVoiceSelector(selectedLanguage = selectedLanguage, onLanguageSelected = { selectedLanguage = it })
                Spacer(modifier = Modifier.height(12.dp))
                AiPrimaryButton(
                    text = "Generate ${slideCount.roundToInt()}-Slide Carousel",
                    icon = StudioIcons.ViewCarousel,
                    isLoading = aiGenState is ActionState.Loading,
                    testTag = "generate_carousel_button"
                ) {
                    onGenerateCarousel(customTopic.ifBlank { selectedTopic }, slideCount.roundToInt(), selectedLanguage)
                }
            }
        }

        if (latest != null) {
            item {
                GlowingCard(highlightBorder = true) {
                    Text(latest.title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(latest.slides.indices.toList(), key = { it }) { idx ->
                            Surface(
                                color = Color(0xFF170B2D),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .width(230.dp)
                                    .border(1.dp, NeonLavender.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("SLIDE ${idx + 1}/${latest.slides.size}", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(latest.slides[idx], style = MaterialTheme.typography.bodySmall, color = SoftLilac)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    OutlinedButton(onClick = { onExportSlidePng(latest, idx) }) {
                                        Text("Export Slide PNG", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                    if (exportState is ActionState.Success) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(exportState.data.summaryLabel, style = MaterialTheme.typography.labelSmall, color = EmeraldProfit)
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedButton(onClick = { onShareExported(exportState.data.filePath, exportState.data.mimeType) }) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share Slide PNG")
                        }
                    }
                }
            }
        }

        items(carousels, key = { it.id }) { carousel ->
            ContentItemRowCard(item = carousel, onOpenDetail = { onOpenItem(carousel) }, onQuickApprove = { onApproveItem(carousel) })
        }
    }
}

@Composable
fun StoryCreatorScreen(
    contentItemsState: UiState<List<ContentItem>>,
    aiGenState: ActionState<ContentItem>,
    exportState: ActionState<ExportedMediaResult>,
    onGenerateStory: (storyType: String, topic: String, lang: StudioLanguage) -> Unit,
    onExportStoryPng: (ContentItem) -> Unit,
    onShareExported: (filePath: String, mimeType: String?) -> Unit,
    onOpenItem: (ContentItem) -> Unit,
    onApproveItem: (ContentItem) -> Unit
) {
    var selectedType by remember { mutableStateOf(StudioCatalog.storyTypes.first()) }
    var topicPrompt by remember { mutableStateOf("") }
    var selectedLanguage by remember { mutableStateOf(StudioLanguage.ROMAN_HINDI) }

    val stories = remember(contentItemsState) {
        ((contentItemsState as? UiState.Success)?.data.orEmpty())
            .filter { it.parsedType == ContentType.STORY }
    }
    val latest = (aiGenState as? ActionState.Success)?.data?.takeIf { it.parsedType == ContentType.STORY } ?: stories.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Instagram Stories Creator",
                subtitle = "Polls, quizzes, market direction games & daily trader challenges",
                badgeText = "9:16 STORIES"
            )
        }
        item {
            GlowingCard {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(StudioCatalog.storyTypes, key = { it }) { st ->
                        FilterChip(
                            selected = st == selectedType,
                            onClick = { selectedType = st },
                            label = { Text(st) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = topicPrompt,
                    onValueChange = { topicPrompt = it },
                    label = { Text("Story focus (optional)") },
                    placeholder = { Text("e.g., Will Nifty / Gold sweep Monday highs before reversal?") },
                    modifier = Modifier.fillMaxWidth().testTag("story_topic_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                LanguageAndVoiceSelector(selectedLanguage = selectedLanguage, onLanguageSelected = { selectedLanguage = it })
                Spacer(modifier = Modifier.height(12.dp))
                AiPrimaryButton(
                    text = "Generate Interactive Story",
                    icon = StudioIcons.WebStories,
                    isLoading = aiGenState is ActionState.Loading,
                    testTag = "generate_story_button"
                ) {
                    onGenerateStory(selectedType, topicPrompt, selectedLanguage)
                }
            }
        }

        if (latest != null) {
            item {
                GlowingCard(highlightBorder = true) {
                    Text(latest.category, style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(latest.hook, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(latest.scriptOrBody, style = MaterialTheme.typography.bodySmall, color = SoftLilac)
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(onClick = { onExportStoryPng(latest) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Export 9:16 Story Card PNG")
                    }
                    if (exportState is ActionState.Success) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(exportState.data.summaryLabel, style = MaterialTheme.typography.labelSmall, color = EmeraldProfit)
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedButton(onClick = { onShareExported(exportState.data.filePath, exportState.data.mimeType) }) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share Story to Instagram")
                        }
                    }
                }
            }
        }

        items(stories, key = { it.id }) { story ->
            ContentItemRowCard(item = story, onOpenDetail = { onOpenItem(story) }, onQuickApprove = { onApproveItem(story) })
        }
    }
}

@Composable
private fun ArtworkAndExportFeedback(
    artworkState: ActionState<Bitmap>,
    exportState: ActionState<ExportedMediaResult>,
    onShareExported: (filePath: String, mimeType: String?) -> Unit
) {
    when (artworkState) {
        is ActionState.Loading -> {
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(artworkState.progressLabel, style = MaterialTheme.typography.labelSmall, color = NeonLavender)
            }
        }
        is ActionState.Success -> {
            Spacer(modifier = Modifier.height(10.dp))
            Image(
                bitmap = artworkState.data.asImageBitmap(),
                contentDescription = "AI generated visual artwork",
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(14.dp)),
                contentScale = ContentScale.Crop
            )
        }
        is ActionState.Error -> {
            Spacer(modifier = Modifier.height(8.dp))
            Text("AI Visual Error: ${artworkState.message}", style = MaterialTheme.typography.labelSmall, color = CrimsonLoss)
        }
        is ActionState.Idle -> Unit
    }

    when (exportState) {
        is ActionState.Loading -> {
            Spacer(modifier = Modifier.height(8.dp))
            Text(exportState.progressLabel, style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
        }
        is ActionState.Success -> {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(color = EmeraldProfit.copy(alpha = 0.16f), shape = RoundedCornerShape(10.dp)) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "${exportState.data.summaryLabel}\nPath: ${exportState.data.filePath}",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldProfit
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(onClick = { onShareExported(exportState.data.filePath, exportState.data.mimeType) }) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share / Open in Instagram")
                    }
                }
            }
        }
        is ActionState.Error -> {
            Spacer(modifier = Modifier.height(8.dp))
            Text("Export Error: ${exportState.message}", style = MaterialTheme.typography.labelSmall, color = CrimsonLoss)
        }
        is ActionState.Idle -> Unit
    }
}
