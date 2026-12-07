package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ContentItem
import com.example.data.model.ContentStatus
import com.example.data.model.ContentType
import com.example.data.model.StudioLanguage
import com.example.data.model.VoiceGender
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonLoss
import com.example.ui.theme.DeepRoyalViolet
import com.example.ui.theme.ElectricAmethyst
import com.example.ui.theme.EmeraldProfit
import com.example.ui.theme.GlassVioletSurface
import com.example.ui.theme.MutedLavender
import com.example.ui.theme.NeonLavender
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SoftLilac
import com.example.ui.theme.StudioIcons
import com.example.ui.theme.VioletBorder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val StudioVioletGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF6D28D9), Color(0xFF9333EA), Color(0xFFC084FC))
)

val StudioCardBrush = Brush.verticalGradient(
    colors = listOf(Color(0xFF211240), Color(0xFF150A2B))
)

private val StudioCardShape = RoundedCornerShape(20.dp)
private val StudioPillShape = RoundedCornerShape(50)

@Composable
fun GlowingCard(
    modifier: Modifier = Modifier,
    highlightBorder: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val borderColor = if (highlightBorder) NeonLavender.copy(alpha = 0.65f) else VioletBorder
    val baseModifier = modifier
        .fillMaxWidth()
        .clip(StudioCardShape)
        .background(StudioCardBrush)
        .border(1.dp, borderColor, StudioCardShape)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }
        .padding(16.dp)

    Column(modifier = baseModifier, content = content)
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String,
    badgeText: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MutedLavender
            )
        }
        if (!badgeText.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                color = DeepRoyalViolet.copy(alpha = 0.45f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, NeonLavender.copy(alpha = 0.5f))
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = SoftLilac,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
fun ConnectInstagramBanner(
    visible: Boolean,
    onConnectClick: () -> Unit
) {
    AnimatedVisibility(visible = visible) {
        Surface(
            color = ElectricAmethyst.copy(alpha = 0.14f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, NeonLavender.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("connect_instagram_banner")
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Instagram connection status",
                    tint = NeonLavender,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CONNECT INSTAGRAM FOR LIVE ACCOUNT SYNC",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonLavender
                    )
                    Text(
                        text = "Authorize @tradewithnoor111 via Meta OAuth in Settings to show live followers, real insights, and auto-publish Reels.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftLilac
                    )
                }
                TextButton(
                    onClick = onConnectClick,
                    modifier = Modifier.testTag("banner_connect_ig_button")
                ) {
                    Text("Connect", color = ChampagneGold)
                }
            }
        }
    }
}

@Composable
fun BrandHandleChip(handle: String = "@tradewithnoor111") {
    Surface(
        color = GlassVioletSurface,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, NeonLavender.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_brand_n_logo),
                contentDescription = "Noor Social AI N Logo",
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = handle,
                style = MaterialTheme.typography.labelMedium,
                color = SoftLilac
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = StudioIcons.Verified,
                contentDescription = "Brand locked",
                tint = NeonLavender,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LanguageAndVoiceSelector(
    selectedLanguage: StudioLanguage,
    onLanguageSelected: (StudioLanguage) -> Unit,
    selectedVoice: VoiceGender? = null,
    onVoiceSelected: ((VoiceGender) -> Unit)? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "LANGUAGE & VOICE",
            style = MaterialTheme.typography.labelMedium,
            color = MutedLavender
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StudioLanguage.entries.forEach { lang ->
                val selected = lang == selectedLanguage
                FilterChip(
                    selected = selected,
                    onClick = { onLanguageSelected(lang) },
                    label = { Text(lang.label) },
                    modifier = Modifier.testTag("lang_chip_${lang.name.lowercase()}"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricAmethyst,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }
        if (selectedVoice != null && onVoiceSelected != null) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VoiceGender.entries.forEach { gender ->
                    val selected = gender == selectedVoice
                    FilterChip(
                        selected = selected,
                        onClick = { onVoiceSelected(gender) },
                        label = { Text(gender.label) },
                        modifier = Modifier.testTag("voice_chip_${gender.name.lowercase()}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DeepRoyalViolet,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun StatusPill(status: ContentStatus) {
    val (bg, fg) = when (status) {
        ContentStatus.PUBLISHED -> EmeraldProfit.copy(alpha = 0.2f) to EmeraldProfit
        ContentStatus.APPROVED, ContentStatus.SCHEDULED -> ElectricAmethyst.copy(alpha = 0.25f) to SoftLilac
        ContentStatus.PUBLISHING -> ChampagneGold.copy(alpha = 0.2f) to ChampagneGold
        ContentStatus.FAILED -> CrimsonLoss.copy(alpha = 0.22f) to CrimsonLoss
        ContentStatus.PAUSED -> AmberWarning.copy(alpha = 0.2f) to AmberWarning
        ContentStatus.DRAFT -> GlassVioletSurface to MutedLavender
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.45f))
    ) {
        Text(
            text = status.label.uppercase(Locale.US),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun AiPrimaryButton(
    text: String,
    icon: ImageVector = StudioIcons.AutoAwesome,
    isLoading: Boolean = false,
    testTag: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = !isLoading,
        colors = ButtonDefaults.buttonColors(
            containerColor = ElectricAmethyst,
            contentColor = Color.White,
            disabledContainerColor = DeepRoyalViolet.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag(testTag)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = Color.White,
                strokeWidth = 2.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text("Generating with Gemini AI...")
        } else {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun EmptyStudioState(
    icon: ImageVector,
    title: String,
    description: String
) {
    GlowingCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(DeepRoyalViolet.copy(alpha = 0.4f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = NeonLavender,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MutedLavender
            )
        }
    }
}

@Composable
fun ContentItemRowCard(
    item: ContentItem,
    onOpenDetail: () -> Unit,
    onQuickApprove: (() -> Unit)? = null
) {
    GlowingCard(
        highlightBorder = item.parsedStatus == ContentStatus.APPROVED || item.parsedStatus == ContentStatus.SCHEDULED,
        onClick = onOpenDetail,
        modifier = Modifier.testTag("content_card_${item.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = ElectricAmethyst.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = item.parsedType.label.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonLavender,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = item.parsedLanguage.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedLavender
                )
            }
            StatusPill(item.parsedStatus)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (item.hook.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Hook: ${item.hook}",
                style = MaterialTheme.typography.bodySmall,
                color = SoftLilac,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${item.category} • ${item.bestTimeLabel}",
                style = MaterialTheme.typography.labelSmall,
                color = MutedLavender,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (onQuickApprove != null && item.parsedStatus == ContentStatus.DRAFT) {
                TextButton(
                    onClick = onQuickApprove,
                    modifier = Modifier.testTag("quick_approve_${item.id}")
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Approve")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContentItemDetailSheet(
    item: ContentItem,
    onDismiss: () -> Unit,
    onSaveEdits: (title: String, hook: String, script: String, caption: String, coverTitle: String) -> Unit,
    onApproveAndSchedule: () -> Unit,
    onTogglePause: () -> Unit,
    onPublishNow: () -> Unit,
    onExportGraphic: () -> Unit,
    onExportReelMp4: () -> Unit,
    onShareRendered: (String) -> Unit,
    onPlayVoiceover: () -> Unit,
    onDelete: () -> Unit
) {
    var editing by remember { mutableStateOf(false) }
    var editTitle by remember(item.id) { mutableStateOf(item.title) }
    var editHook by remember(item.id) { mutableStateOf(item.hook) }
    var editScript by remember(item.id) { mutableStateOf(item.scriptOrBody) }
    var editCaption by remember(item.id) { mutableStateOf(item.caption) }
    var editCover by remember(item.id) { mutableStateOf(item.coverTitle) }

    val formattedTime = remember(item.scheduledEpochMs) {
        if (item.scheduledEpochMs <= 0L) item.bestTimeLabel
        else SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(Date(item.scheduledEpochMs))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ObsidianVoid,
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(item.parsedStatus)
                    Text(item.parsedType.label, style = MaterialTheme.typography.labelMedium, color = NeonLavender)
                }
                Row {
                    if (item.parsedStatus != ContentStatus.PUBLISHED) {
                        IconButton(onClick = { editing = !editing }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit content", tint = NeonLavender)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = MutedLavender)
                    }
                }
            }

            if (editing) {
                OutlinedTextField(
                    value = editTitle,
                    onValueChange = { editTitle = it },
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = editCover,
                    onValueChange = { editCover = it },
                    label = { Text("Cover Headline") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = editHook,
                    onValueChange = { editHook = it },
                    label = { Text("Opening Hook (1-3s)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = editScript,
                    onValueChange = { editScript = it },
                    label = { Text("Script / Body") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = editCaption,
                    onValueChange = { editCaption = it },
                    label = { Text("Instagram Caption") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onSaveEdits(editTitle, editHook, editScript, editCaption, editCover)
                        editing = false
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Changes")
                }
            } else {
                Text(item.title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                Text(
                    "Schedule: $formattedTime • ${item.parsedLanguage.label} • ${item.category}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedLavender
                )

                if (item.hook.isNotBlank()) {
                    GlowingCard(highlightBorder = true) {
                        Text("OPENING HOOK (1–3s)", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(item.hook, style = MaterialTheme.typography.bodyLarge, color = Color.White)
                    }
                }

                if (item.scriptOrBody.isNotBlank()) {
                    GlowingCard {
                        Text("SCRIPT / CONTENT BODY", style = MaterialTheme.typography.labelSmall, color = NeonLavender)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(item.scriptOrBody, style = MaterialTheme.typography.bodyMedium, color = SoftLilac)
                    }
                }

                if (item.slides.isNotEmpty()) {
                    GlowingCard {
                        Text(
                            if (item.parsedType == ContentType.CAROUSEL) "CAROUSEL SLIDES (${item.slides.size})" else "SCENES / SUBTITLES",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonLavender
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        item.slides.forEachIndexed { idx, slide ->
                            Text(
                                "${idx + 1}. $slide",
                                style = MaterialTheme.typography.bodySmall,
                                color = SoftLilac,
                                modifier = Modifier.padding(vertical = 3.dp)
                            )
                        }
                    }
                }

                if (item.visualDirection.isNotBlank()) {
                    GlowingCard {
                        Text("VISUAL DIRECTION & AUDIO", style = MaterialTheme.typography.labelSmall, color = NeonLavender)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(item.visualDirection, style = MaterialTheme.typography.bodySmall, color = SoftLilac)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Music: ${item.musicSuggestion}", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        Text("Transitions: ${item.transitionStyle}", style = MaterialTheme.typography.labelSmall, color = MutedLavender)
                    }
                }

                GlowingCard {
                    Text("CAPTION & HASHTAGS", style = MaterialTheme.typography.labelSmall, color = NeonLavender)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(item.caption, style = MaterialTheme.typography.bodySmall, color = Color.White)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(item.hashtags.joinToString(" "), style = MaterialTheme.typography.labelSmall, color = ElectricAmethyst)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(item.riskDisclaimer, style = MaterialTheme.typography.labelSmall, color = MutedLavender)
                }

                if (!item.publishError.isNullOrBlank()) {
                    Surface(
                        color = CrimsonLoss.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CrimsonLoss.copy(alpha = 0.5f))
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = CrimsonLoss)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(item.publishError, style = MaterialTheme.typography.bodySmall, color = Color.White)
                        }
                    }
                }
            }

            HorizontalDivider(color = VioletBorder)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onPlayVoiceover,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Voice Preview", maxLines = 1)
                }
                OutlinedButton(
                    onClick = if (item.parsedType == ContentType.REEL) onExportReelMp4 else onExportGraphic,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        if (item.parsedType == ContentType.REEL) "Export 9:16 MP4" else "Export Brand PNG",
                        maxLines = 1
                    )
                }
            }
            if (!item.renderedMediaPath.isNullOrBlank()) {
                OutlinedButton(
                    onClick = { onShareRendered(item.renderedMediaPath) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share Rendered Media to Instagram")
                }
            }

            if (item.parsedStatus != ContentStatus.PUBLISHED) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onApproveAndSchedule,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(StudioIcons.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Schedule")
                    }
                    Button(
                        onClick = onPublishNow,
                        colors = ButtonDefaults.buttonColors(containerColor = DeepRoyalViolet),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Publish API")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onTogglePause, modifier = Modifier.weight(1f)) {
                        Icon(StudioIcons.PauseCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (item.parsedStatus == ContentStatus.PAUSED) "Resume" else "Pause")
                    }
                    OutlinedButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonLoss),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(StudioIcons.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete")
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
