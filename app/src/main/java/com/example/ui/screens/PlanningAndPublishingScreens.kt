package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ai.DailyPlanBundle
import com.example.data.autopilot.AutopilotReport
import com.example.data.model.ContentItem
import com.example.data.model.ContentStatus
import com.example.data.model.InstagramConnectionState
import com.example.data.model.PublishLog
import com.example.data.model.TrendItem
import com.example.data.model.UserProfile
import com.example.ui.ActionState
import com.example.ui.UiState
import com.example.ui.components.AiPrimaryButton
import com.example.ui.components.ContentItemRowCard
import com.example.ui.components.EmptyStudioState
import com.example.ui.components.GlowingCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonLoss
import com.example.ui.theme.DeepRoyalViolet
import com.example.ui.theme.ElectricAmethyst
import com.example.ui.theme.EmeraldProfit
import com.example.ui.theme.MutedLavender
import com.example.ui.theme.NeonLavender
import com.example.ui.theme.SoftLilac
import com.example.ui.theme.StudioIcons
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TrendResearchScreen(
    trendsState: UiState<List<TrendItem>>,
    trendGenState: ActionState<List<TrendItem>>,
    onResearchTrends: (focusArea: String) -> Unit,
    onConvertToDraft: (TrendItem) -> Unit,
    onDeleteTrend: (String) -> Unit
) {
    var focusArea by remember { mutableStateOf("") }
    val trends = (trendsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "AI Trend Research",
                subtitle = "Original retention angles • Duplicate idea detection • Zero copying",
                badgeText = "STRATEGIST"
            )
        }
        item {
            GlowingCard {
                OutlinedTextField(
                    value = focusArea,
                    onValueChange = { focusArea = it },
                    label = { Text("Niche focus (optional)") },
                    placeholder = { Text("e.g., SMC liquidity sweeps, beginner trader psychology, funny memes") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trend_focus_input")
                )
                Spacer(modifier = Modifier.height(12.dp))
                AiPrimaryButton(
                    text = "Analyze Trading Trends & Hooks",
                    icon = StudioIcons.TrendingUp,
                    isLoading = trendGenState is ActionState.Loading,
                    testTag = "run_trend_research_button"
                ) {
                    onResearchTrends(focusArea)
                }
                if (trendGenState is ActionState.Error) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(trendGenState.message, style = MaterialTheme.typography.bodySmall, color = CrimsonLoss)
                }
            }
        }

        if (trends.isEmpty()) {
            item {
                EmptyStudioState(
                    icon = StudioIcons.TrendingUp,
                    title = "No Trend Reports Saved Yet",
                    description = "Run AI Trend Research to discover high-save, high-retention original trading hooks."
                )
            }
        } else {
            items(trends, key = { it.id }) { trend ->
                GlowingCard(highlightBorder = !trend.duplicateWarning) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${trend.formatType} • Retention ${trend.retentionScore}/100",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold
                        )
                        IconButton(onClick = { onDeleteTrend(trend.id) }) {
                            Icon(StudioIcons.DeleteOutline, contentDescription = "Delete trend", tint = MutedLavender)
                        }
                    }
                    Text(trend.topic, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Hook: ${trend.hookIdea}", style = MaterialTheme.typography.bodyMedium, color = NeonLavender)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(trend.angleDescription, style = MaterialTheme.typography.bodySmall, color = SoftLilac)
                    if (trend.duplicateWarning) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Similar topic detected in your recent library", style = MaterialTheme.typography.labelSmall, color = AmberWarning)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(trend.savePotential, style = MaterialTheme.typography.labelSmall, color = EmeraldProfit)
                        Button(
                            onClick = { onConvertToDraft(trend) },
                            colors = ButtonDefaults.buttonColors(containerColor = DeepRoyalViolet)
                        ) {
                            Text("Turn Into Draft")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ContentCalendarScreen(
    contentItemsState: UiState<List<ContentItem>>,
    onOpenItem: (ContentItem) -> Unit,
    onRescheduleItem: (ContentItem, Long, String) -> Unit
) {
    var weeklyView by remember { mutableStateOf(true) }
    val filtered = remember(contentItemsState, weeklyView) {
        val sorted = ((contentItemsState as? UiState.Success)?.data.orEmpty())
            .sortedBy { it.scheduledEpochMs }
        if (weeklyView) {
            sorted
        } else {
            val cutoff = System.currentTimeMillis() + 24L * 3600_000L
            sorted.filter { it.scheduledEpochMs == 0L || it.scheduledEpochMs <= cutoff }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Content Calendar",
                subtitle = "Target: 2 trading posts daily • Daily & Weekly schedule",
                badgeText = "${filtered.size} ITEMS"
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !weeklyView,
                    onClick = { weeklyView = false },
                    label = { Text("Daily View (24h)") },
                    modifier = Modifier.testTag("calendar_daily_chip"),
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ElectricAmethyst, selectedLabelColor = Color.White)
                )
                FilterChip(
                    selected = weeklyView,
                    onClick = { weeklyView = true },
                    label = { Text("Weekly View") },
                    modifier = Modifier.testTag("calendar_weekly_chip"),
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ElectricAmethyst, selectedLabelColor = Color.White)
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStudioState(
                    icon = StudioIcons.CalendarMonth,
                    title = "Calendar Is Empty",
                    description = "Use AI Content Manager or any Creator Studio to generate and schedule posts."
                )
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                val dateLabel = remember(item.scheduledEpochMs) {
                    if (item.scheduledEpochMs <= 0L) "Unscheduled"
                    else SimpleDateFormat("EEE dd MMM • hh:mm a", Locale.US).format(Date(item.scheduledEpochMs))
                }
                GlowingCard(onClick = { onOpenItem(item) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "$dateLabel (${item.bestTimeLabel})",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold
                        )
                        StatusPill(item.parsedStatus)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("${item.parsedType.label}: ${item.title}", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(item.category, style = MaterialTheme.typography.bodySmall, color = MutedLavender)
                    if (item.parsedStatus != ContentStatus.PUBLISHED) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    onRescheduleItem(item, System.currentTimeMillis() + 3L * 3600_000L, "12:30 PM IST")
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Slot 12:30 PM", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = {
                                    onRescheduleItem(item, System.currentTimeMillis() + 10L * 3600_000L, "08:30 PM IST")
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Slot 08:30 PM", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PublishingQueueScreen(
    userProfileState: UiState<UserProfile?>,
    contentItemsState: UiState<List<ContentItem>>,
    publishLogsState: UiState<List<PublishLog>>,
    igConnection: InstagramConnectionState,
    publishBannerState: ActionState<String>,
    autopilotState: ActionState<AutopilotReport>,
    onToggleAutomationPaused: () -> Unit,
    onRunAutopilotNow: () -> Unit,
    onPublishItem: (ContentItem, String) -> Unit,
    onShareFile: (String) -> Unit,
    onTogglePauseItem: (ContentItem) -> Unit,
    onOpenItem: (ContentItem) -> Unit,
    onGoToSettings: () -> Unit
) {
    val profile = (userProfileState as? UiState.Success)?.data
    val paused = profile?.automationPaused ?: false
    val items = remember(contentItemsState) {
        ((contentItemsState as? UiState.Success)?.data.orEmpty())
            .filter { it.parsedStatus != ContentStatus.DRAFT }
    }
    val logs = (publishLogsState as? UiState.Success)?.data.orEmpty()
    var publicHttpsMediaUrl by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Publishing Queue",
                subtitle = "Official Meta Instagram Graph API • Rate limits, retries & logs",
                badgeText = if (paused) "PAUSED" else "ARMED"
            )
        }

        item {
            GlowingCard(highlightBorder = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (paused) "Automation Paused" else "Automation Active (${profile?.dailyPostTarget ?: 2}/day)",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (paused) AmberWarning else EmeraldProfit
                        )
                        Text(
                            "24h API Quota: ${igConnection.quotaUsageCount}/${igConnection.quotaTotalLimit} • Account: ${if (igConnection.connected) igConnection.username else "Not Connected"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedLavender
                        )
                    }
                    Button(
                        onClick = onToggleAutomationPaused,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (paused) EmeraldProfit else AmberWarning
                        ),
                        modifier = Modifier.testTag("toggle_automation_button")
                    ) {
                        Icon(
                            if (paused) Icons.Default.PlayArrow else StudioIcons.PauseCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (paused) "Resume" else "Pause", color = Color.Black)
                    }
                }

                if (!igConnection.connected) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(onClick = onGoToSettings, modifier = Modifier.fillMaxWidth()) {
                        Text("Authorize Meta OAuth in Settings to Enable Live Publishing")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                AiPrimaryButton(
                    text = "Run Full Autopilot (Generate, Render & Publish)",
                    icon = StudioIcons.AutoAwesome,
                    isLoading = autopilotState is ActionState.Loading,
                    testTag = "queue_run_autopilot_button",
                    onClick = onRunAutopilotNow
                )

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = publicHttpsMediaUrl,
                    onValueChange = { publicHttpsMediaUrl = it },
                    label = { Text("Optional HTTPS Media URL (for Feed Posts / Carousels)") },
                    placeholder = { Text("https://cdn.example.com/post.png (Reels upload directly!)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("public_media_url_input")
                )
                Text(
                    text = "9:16 Reels upload directly from your phone via Meta Resumable Upload! Static Feed Posts/Carousels require a public HTTPS image URL or 1-tap Share.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedLavender,
                    modifier = Modifier.padding(top = 4.dp)
                )

                when (publishBannerState) {
                    is ActionState.Loading -> {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(publishBannerState.progressLabel, style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                    }
                    is ActionState.Success -> {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(publishBannerState.data, style = MaterialTheme.typography.bodySmall, color = EmeraldProfit)
                    }
                    is ActionState.Error -> {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = CrimsonLoss.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CrimsonLoss.copy(alpha = 0.45f))
                        ) {
                            Text(
                                publishBannerState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    is ActionState.Idle -> Unit
                }
            }
        }

        item {
            SectionHeader(title = "Queued & Processed Items (${items.size})", subtitle = "Approve drafts in Studios or Calendar to queue")
        }

        if (items.isEmpty()) {
            item {
                EmptyStudioState(
                    icon = StudioIcons.Schedule,
                    title = "Queue Is Clear",
                    description = "Approve or schedule items from Reels Studio, Carousel Creator, or AI Manager."
                )
            }
        } else {
            items(items, key = { it.id }) { item ->
                GlowingCard(onClick = { onOpenItem(item) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${item.parsedType.label} • Retries: ${item.retryCount}/3", style = MaterialTheme.typography.labelSmall, color = MutedLavender)
                        StatusPill(item.parsedStatus)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(item.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    if (!item.publishError.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Last Error: ${item.publishError}", style = MaterialTheme.typography.bodySmall, color = CrimsonLoss)
                    }
                    if (item.parsedStatus != ContentStatus.PUBLISHED) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onPublishItem(item, publicHttpsMediaUrl) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (item.parsedStatus == ContentStatus.FAILED) "Retry API" else "Publish Now")
                            }
                            OutlinedButton(onClick = { onTogglePauseItem(item) }, modifier = Modifier.weight(1f)) {
                                Text(if (item.parsedStatus == ContentStatus.PAUSED) "Resume" else "Pause")
                            }
                        }
                    }
                    if (!item.renderedMediaPath.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = { onShareFile(item.renderedMediaPath) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share Rendered File to Instagram")
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Publishing & OAuth Logs (${logs.size})", subtitle = "Immutable audit trail")
        }
        items(logs.take(15), key = { it.id }) { log ->
            Surface(
                color = Color(0xFF170B2D),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${log.action} • HTTP ${log.httpCode}", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        Text(log.status, style = MaterialTheme.typography.labelSmall, color = when (log.status) {
                            "SUCCESS" -> EmeraldProfit
                            "ERROR" -> CrimsonLoss
                            "WARNING" -> AmberWarning
                            else -> NeonLavender
                        })
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(log.contentTitle, style = MaterialTheme.typography.labelMedium, color = Color.White)
                    Text(log.message, style = MaterialTheme.typography.bodySmall, color = SoftLilac)
                }
            }
        }
    }
}

@Composable
fun AiContentManagerScreen(
    contentItemsState: UiState<List<ContentItem>>,
    managerPlanState: ActionState<DailyPlanBundle>,
    autopilotState: ActionState<AutopilotReport>,
    onGenerateDailyPlan: () -> Unit,
    onRunAutopilotNow: () -> Unit,
    onApprovePlan: (DailyPlanBundle) -> Unit,
    onOpenItem: (ContentItem) -> Unit,
    onApproveItem: (ContentItem) -> Unit
) {
    val drafts = remember(contentItemsState) {
        ((contentItemsState as? UiState.Success)?.data.orEmpty())
            .filter { it.parsedStatus == ContentStatus.DRAFT }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "AI Content Manager",
                subtitle = "Autonomous 2-post daily planner & auto-publisher for @tradewithnoor111",
                badgeText = "AUTOPILOT"
            )
        }
        item {
            GlowingCard(highlightBorder = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(StudioIcons.SmartToy, contentDescription = null, tint = NeonLavender)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Daily Strategy & Auto-Slate", style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Analyzes your past topics to avoid duplicates, drafts today's Reels & Posts, renders 9:16 MP4 files, and auto-publishes when Instagram is connected.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftLilac
                )
                Spacer(modifier = Modifier.height(12.dp))
                AiPrimaryButton(
                    text = "Plan & Draft Today's 2 Posts",
                    icon = StudioIcons.AutoAwesome,
                    isLoading = managerPlanState is ActionState.Loading,
                    testTag = "ai_manager_plan_button"
                ) {
                    onGenerateDailyPlan()
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onRunAutopilotNow,
                    enabled = autopilotState !is ActionState.Loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manager_run_autopilot_button")
                ) {
                    Icon(StudioIcons.SmartToy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (autopilotState is ActionState.Loading) autopilotState.progressLabel
                        else "Auto-Generate, Render & Publish Now"
                    )
                }

                if (managerPlanState is ActionState.Error) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(managerPlanState.message, style = MaterialTheme.typography.bodySmall, color = CrimsonLoss)
                }
            }
        }

        if (managerPlanState is ActionState.Success) {
            val bundle = managerPlanState.data
            item {
                GlowingCard(highlightBorder = true) {
                    Text("AI STRATEGY SUMMARY", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(bundle.strategySummary, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Recommended Windows: ${bundle.bestTimeRecommendation}", style = MaterialTheme.typography.labelSmall, color = NeonLavender)
                    Spacer(modifier = Modifier.height(10.dp))
                    bundle.plannedItems.forEachIndexed { idx, planned ->
                        Surface(
                            color = Color(0xFF170B2D),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Slot ${idx + 1}: ${planned.parsedType.label} • ${planned.bestTimeLabel}", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                Text(planned.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text("Hook: ${planned.hook}", style = MaterialTheme.typography.bodySmall, color = SoftLilac)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onGenerateDailyPlan, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Regenerate")
                        }
                        Button(
                            onClick = { onApprovePlan(bundle) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("approve_daily_plan_button")
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Approve & Queue")
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Drafts Awaiting Approval (${drafts.size})", subtitle = "Review, edit, approve, or delete")
        }
        items(drafts, key = { it.id }) { draft ->
            ContentItemRowCard(item = draft, onOpenDetail = { onOpenItem(draft) }, onQuickApprove = { onApproveItem(draft) })
        }
    }
}
