package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.autopilot.AutopilotReport
import com.example.data.model.ContentItem
import com.example.data.model.ContentStatus
import com.example.data.model.ContentType
import com.example.data.model.InstagramConnectionState
import com.example.data.model.InstagramInsightMetric
import com.example.data.model.MetaPermissionRequirement
import com.example.data.model.PublishLog
import com.example.data.model.TopMediaInsight
import com.example.data.model.UserProfile
import com.example.ui.ActionState
import com.example.ui.UiState
import com.example.ui.components.BrandHandleChip
import com.example.ui.components.ConnectInstagramBanner
import com.example.ui.components.ContentItemRowCard
import com.example.ui.components.EmptyStudioState
import com.example.ui.components.GlowingCard
import com.example.ui.components.SectionHeader
import com.example.ui.navigation.StudioRoute
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonLoss
import com.example.ui.theme.DeepRoyalViolet
import com.example.ui.theme.ElectricAmethyst
import com.example.ui.theme.EmeraldProfit
import com.example.ui.theme.MutedLavender
import com.example.ui.theme.NeonLavender
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SoftLilac
import com.example.ui.theme.StudioIcons

@Composable
fun HomeDashboardScreen(
    userProfileState: UiState<UserProfile?>,
    contentItemsState: UiState<List<ContentItem>>,
    publishLogsState: UiState<List<PublishLog>>,
    igConnection: InstagramConnectionState,
    metrics: List<InstagramInsightMetric>,
    topMedia: List<TopMediaInsight>,
    autopilotState: ActionState<AutopilotReport>,
    onToggleAutopilot: (Boolean) -> Unit,
    onRunAutopilotNow: () -> Unit,
    onNavigate: (StudioRoute) -> Unit,
    onOpenItem: (ContentItem) -> Unit,
    onApproveItem: (ContentItem) -> Unit
) {
    val profile = (userProfileState as? UiState.Success)?.data
    val items = (contentItemsState as? UiState.Success)?.data.orEmpty()
    val logs = (publishLogsState as? UiState.Success)?.data.orEmpty()

    val postsPublished = remember(items) {
        items.count { it.parsedStatus == ContentStatus.PUBLISHED && it.parsedType != ContentType.REEL }
    }
    val reelsPublished = remember(items) {
        items.count { it.parsedStatus == ContentStatus.PUBLISHED && it.parsedType == ContentType.REEL }
    }
    val awaitingApproval = remember(items) { items.count { it.parsedStatus == ContentStatus.DRAFT } }
    val scheduledCount = remember(items) {
        items.count { it.parsedStatus == ContentStatus.SCHEDULED || it.parsedStatus == ContentStatus.APPROVED }
    }
    val publishErrors = remember(items) { items.filter { it.parsedStatus == ContentStatus.FAILED } }
    val hasErrorLogs = remember(logs) { logs.any { it.status == "ERROR" } }
    val heroScrimBrush = remember {
        Brush.verticalGradient(
            listOf(ObsidianVoid.copy(alpha = 0.45f), ObsidianVoid.copy(alpha = 0.94f))
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Agency Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, NeonLavender.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_studio_hero),
                    contentDescription = "Noor Social AI Hero",
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(heroScrimBrush)
                )
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (igConnection.connected && igConnection.profilePictureUrl.isNotBlank()) {
                                AsyncImage(
                                    model = igConnection.profilePictureUrl,
                                    contentDescription = "Live Instagram Profile Picture",
                                    placeholder = painterResource(id = R.drawable.img_creator_avatar),
                                    error = painterResource(id = R.drawable.img_creator_avatar),
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, EmeraldProfit, CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.img_creator_avatar),
                                    contentDescription = "Creator Avatar",
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, ChampagneGold, CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Noor Social AI", style = MaterialTheme.typography.titleLarge, color = Color.White)
                                BrandHandleChip(igConnection.username)
                            }
                        }
                        Surface(
                            color = if (igConnection.connected) EmeraldProfit.copy(alpha = 0.2f) else AmberWarning.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.clickable { onNavigate(StudioRoute.SETTINGS) }
                        ) {
                            Text(
                                text = if (igConnection.connected) "LIVE CONNECTED" else "NOT CONNECTED",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (igConnection.connected) EmeraldProfit else AmberWarning,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    if (igConnection.connected) {
                        Text(
                            text = "Live Account: ${igConnection.followersCount} Followers • ${igConnection.followsCount} Following • ${igConnection.mediaCount} Posts",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldProfit
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    Text(
                        text = "Goal: ${profile?.dailyPostTarget ?: 2} Trading Posts / Day • ${if (profile?.automationPaused == true) "Autopilot Paused" else "Autopilot Armed"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftLilac
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onNavigate(StudioRoute.REELS_STUDIO) },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricAmethyst),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dash_create_reel_btn")
                        ) {
                            Icon(StudioIcons.MovieCreation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Create Reel")
                        }
                        Button(
                            onClick = { onNavigate(StudioRoute.AI_MANAGER) },
                            colors = ButtonDefaults.buttonColors(containerColor = DeepRoyalViolet),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dash_ai_manager_btn")
                        ) {
                            Icon(StudioIcons.SmartToy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("AI Plan Today")
                        }
                    }
                }
            }
        }

        // Connect Instagram Banner
        item {
            ConnectInstagramBanner(
                visible = !igConnection.connected,
                onConnectClick = { onNavigate(StudioRoute.SETTINGS) }
            )
        }

        // Autonomous Autopilot Control Card
        item {
            val autopilotActive = (profile?.autopilotEnabled ?: true) && (profile?.automationPaused != true)
            GlowingCard(highlightBorder = autopilotActive) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (autopilotActive) "24/7 AI Autopilot Active" else "AI Autopilot Paused",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (autopilotActive) EmeraldProfit else AmberWarning
                        )
                        Text(
                            text = "Auto-creates ${profile?.dailyPostTarget ?: 2} trading Reels/Posts daily, renders 9:16 MP4, & auto-publishes when IG is connected.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SoftLilac
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = autopilotActive,
                        onCheckedChange = onToggleAutopilot,
                        modifier = Modifier.testTag("dashboard_autopilot_switch")
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onRunAutopilotNow,
                    enabled = autopilotState !is ActionState.Loading,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricAmethyst),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("run_autopilot_now_button")
                ) {
                    if (autopilotState is ActionState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(autopilotState.progressLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    } else {
                        Icon(StudioIcons.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Auto-Create Reels & Publish Now")
                    }
                }
                if (autopilotState is ActionState.Success) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(autopilotState.data.summary, style = MaterialTheme.typography.labelSmall, color = EmeraldProfit)
                } else if (autopilotState is ActionState.Error) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(autopilotState.message, style = MaterialTheme.typography.labelSmall, color = CrimsonLoss)
                }
            }
        }

        // Quick Studio Launchers (access all 12 screens in 1 tap)
        item {
            SectionHeader(
                title = "Agency Studios",
                subtitle = "12 specialized modules for @tradewithnoor111"
            )
            Spacer(modifier = Modifier.height(10.dp))
            val quickLinks = remember {
                listOf(
                    Triple("Reels Studio", StudioIcons.MovieCreation, StudioRoute.REELS_STUDIO),
                    Triple("Post Designer", StudioIcons.PostAdd, StudioRoute.POST_CREATOR),
                    Triple("Carousel", StudioIcons.ViewCarousel, StudioRoute.CAROUSEL_CREATOR),
                    Triple("Stories", StudioIcons.WebStories, StudioRoute.STORY_CREATOR),
                    Triple("Trends", StudioIcons.TrendingUp, StudioRoute.TREND_RESEARCH),
                    Triple("Calendar", StudioIcons.CalendarMonth, StudioRoute.CONTENT_CALENDAR),
                    Triple("Queue", StudioIcons.ScheduleSend, StudioRoute.PUBLISHING_QUEUE),
                    Triple("Analytics", StudioIcons.Analytics, StudioRoute.INSTAGRAM_ANALYTICS),
                    Triple("Brand Kit", StudioIcons.Brush, StudioRoute.BRAND_KIT),
                    Triple("Settings", Icons.Default.Settings, StudioRoute.SETTINGS)
                )
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(quickLinks, key = { it.third.route }) { (label, icon, route) ->
                    StudioShortcutPill(label = label, icon = icon) { onNavigate(route) }
                }
            }
        }

        // Workspace Pipeline Counters
        item {
            SectionHeader(
                title = "Production Pipeline",
                subtitle = "On-device studio & background queue counts"
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricTile("Awaiting Approval", "$awaitingApproval", "Drafts ready", Modifier.weight(1f))
                MetricTile("Scheduled", "$scheduledCount", "In queue", Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricTile("Reels Published", "$reelsPublished", "9:16 video", Modifier.weight(1f))
                MetricTile("Posts Published", "$postsPublished", "Feed & Carousel", Modifier.weight(1f))
            }
        }

        // Instagram Account Insights Summary
        item {
            SectionHeader(
                title = "Live Instagram Insights",
                subtitle = if (igConnection.connected) {
                    "Live Graph API metrics for ${igConnection.username}"
                } else {
                    "Connect Instagram in Settings to view live account stats"
                },
                badgeText = if (igConnection.connected) "LIVE" else "OFFLINE"
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (!igConnection.connected || metrics.isEmpty()) {
                EmptyStudioState(
                    icon = StudioIcons.Analytics,
                    title = if (igConnection.connected) "Syncing Live Metrics..." else "Instagram Not Connected",
                    description = if (igConnection.connected) {
                        "Open Analytics and tap refresh to pull latest reach and engagement."
                    } else {
                        "Connect your Instagram account in Settings to view real followers, post counts, reach, likes, and saves."
                    }
                )
            } else {
                metrics.chunked(2).forEach { pair ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                    ) {
                        pair.forEach { metric ->
                            MetricTile(metric.title, metric.value, metric.deltaLabel, Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // AI Recommendations
        item {
            GlowingCard(highlightBorder = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(StudioIcons.AutoAwesome, contentDescription = null, tint = ChampagneGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("AI Agency Recommendations", style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (awaitingApproval > 0) {
                        "You have $awaitingApproval draft(s) ready. Approve & schedule 1 emotional/mindset Reel (08:30 PM IST) and 1 educational SMC Carousel (12:30 PM IST) to meet your ${profile?.dailyPostTarget ?: 2}/day target."
                    } else {
                        "Your draft queue is clear. Launch AI Content Manager to generate today's 2-post trading slate in Roman Hindi, Hindi, or English."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftLilac
                )
            }
        }

        // Publishing Errors (if any)
        if (publishErrors.isNotEmpty() || hasErrorLogs) {
            item {
                GlowingCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(StudioIcons.ErrorOutline, contentDescription = null, tint = CrimsonLoss)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Publishing Errors (${publishErrors.size})", style = MaterialTheme.typography.titleMedium, color = CrimsonLoss)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    publishErrors.take(3).forEach { errItem ->
                        Text(
                            "• ${errItem.title}: ${errItem.publishError ?: "Failed"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SoftLilac
                        )
                    }
                }
            }
        }

        // Top Performing Content
        if (igConnection.connected) {
            item {
                SectionHeader(
                    title = "Live Account Posts",
                    subtitle = "Recent posts synced from ${igConnection.username}",
                    badgeText = "LIVE"
                )
            }
            if (topMedia.isEmpty()) {
                item {
                    EmptyStudioState(
                        icon = StudioIcons.MovieCreation,
                        title = "No Recent Instagram Posts Synced",
                        description = "Tap refresh in Instagram Analytics to pull your latest Reels and posts."
                    )
                }
            } else {
                items(topMedia.take(3), key = { it.id }) { media ->
                    TopMediaRow(media)
                }
            }
        }

        // Recent Studio Drafts
        item {
            SectionHeader(
                title = "Recent Studio Assets",
                subtitle = "Tap any item to preview, export 9:16, or schedule"
            )
        }
        if (items.isEmpty()) {
            item {
                EmptyStudioState(
                    icon = StudioIcons.MovieCreation,
                    title = "No Trading Content Created Yet",
                    description = "Generate your first Reel, Carousel, Post, or Daily Plan using Gemini AI."
                )
            }
        } else {
            items(items.take(5), key = { it.id }) { item ->
                ContentItemRowCard(
                    item = item,
                    onOpenDetail = { onOpenItem(item) },
                    onQuickApprove = { onApproveItem(item) }
                )
            }
        }
    }
}

@Composable
fun InstagramAnalyticsScreen(
    igConnection: InstagramConnectionState,
    metrics: List<InstagramInsightMetric>,
    topMedia: List<TopMediaInsight>,
    permissions: List<MetaPermissionRequirement>,
    onSyncMetrics: () -> Unit,
    onGoToSettings: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Instagram Analytics", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text(
                        "${igConnection.username} • ${igConnection.accountType}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedLavender
                    )
                }
                IconButton(
                    onClick = onSyncMetrics,
                    modifier = Modifier.testTag("sync_analytics_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Sync Instagram metrics", tint = NeonLavender)
                }
            }
        }

        item {
            ConnectInstagramBanner(visible = !igConnection.connected, onConnectClick = onGoToSettings)
        }

        if (igConnection.connected) {
            item {
                GlowingCard(highlightBorder = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (igConnection.profilePictureUrl.isNotBlank()) {
                            AsyncImage(
                                model = igConnection.profilePictureUrl,
                                contentDescription = "Live Instagram Avatar",
                                placeholder = painterResource(id = R.drawable.img_creator_avatar),
                                error = painterResource(id = R.drawable.img_creator_avatar),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, EmeraldProfit, CircleShape),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                        }
                        Column {
                            Text(igConnection.username, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(
                                "${igConnection.followersCount} Followers • ${igConnection.followsCount} Following • ${igConnection.mediaCount} Posts",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldProfit
                            )
                        }
                    }
                }
            }
        }

        item {
            if (!igConnection.connected || metrics.isEmpty()) {
                EmptyStudioState(
                    icon = StudioIcons.Analytics,
                    title = if (igConnection.connected) "Tap Refresh to Load Live Metrics" else "Connect Instagram for Live Analytics",
                    description = "Real follower counts, reach, likes, comments, shares, and saves appear here once connected."
                )
            } else {
                metrics.chunked(2).forEach { pair ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                    ) {
                        pair.forEach { m ->
                            MetricTile(m.title, m.value, m.deltaLabel, Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Live Instagram Posts Breakdown",
                subtitle = if (igConnection.connected) "Reach, likes, comments, shares & saves" else "Available after connecting Instagram"
            )
        }
        if (topMedia.isEmpty()) {
            item {
                EmptyStudioState(
                    icon = StudioIcons.MovieCreation,
                    title = if (igConnection.connected) "No Synced Posts Yet" else "No Live Posts Loaded",
                    description = if (igConnection.connected) {
                        "Tap the refresh button at the top right to fetch your recent Instagram posts."
                    } else {
                        "Connect your Instagram account in Settings to inspect live post performance."
                    }
                )
            }
        } else {
            items(topMedia, key = { it.id }) { media ->
                TopMediaRow(media)
            }
        }

        item {
            SectionHeader(
                title = "Meta API & App Review Readiness",
                subtitle = "Transparent status of official permissions & operational capabilities"
            )
            Spacer(modifier = Modifier.height(8.dp))
            GlowingCard {
                permissions.forEach { perm ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(perm.permission, style = MaterialTheme.typography.labelMedium, color = Color.White)
                            Text(perm.purpose, style = MaterialTheme.typography.bodySmall, color = MutedLavender)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = if (perm.granted) EmeraldProfit.copy(alpha = 0.2f) else AmberWarning.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = perm.appReviewStatus,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (perm.granted) EmeraldProfit else AmberWarning,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            GlowingCard {
                Text("OPERATIONAL CAPABILITY STATUS", style = MaterialTheme.typography.labelMedium, color = ChampagneGold)
                Spacer(modifier = Modifier.height(8.dp))
                CapabilityRow("Gemini AI Content & Strategy", "Operational (Firebase AI Logic)", true)
                CapabilityRow("Nano Banana 2.1 AI Artwork", "Operational (Blaze quota required)", true)
                CapabilityRow("On-Device 9:16 MP4 & PNG Export", "Operational (MediaCodec + Canvas)", true)
                CapabilityRow("Local Room DB & 24/7 Autopilot", "Operational (No Login Required)", true)
                CapabilityRow(
                    "Live Meta IG Insights & Auto-Publish",
                    if (igConnection.connected) "Connected (${igConnection.username})" else "Connect Instagram via Meta OAuth in Settings",
                    igConnection.connected
                )
            }
        }
    }
}

@Composable
private fun CapabilityRow(name: String, status: String, active: Boolean) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(name, style = MaterialTheme.typography.bodySmall, color = Color.White, modifier = Modifier.weight(1f))
            Text(
                status,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) EmeraldProfit else AmberWarning
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { if (active) 1f else 0.35f },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = if (active) EmeraldProfit else AmberWarning
        )
    }
}

@Composable
private fun MetricTile(
    title: String,
    value: String,
    delta: String,
    modifier: Modifier = Modifier
) {
    GlowingCard(modifier = modifier) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = MutedLavender, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(modifier = Modifier.height(6.dp))
        Text(value, style = MaterialTheme.typography.headlineMedium, color = Color.White)
        Spacer(modifier = Modifier.height(2.dp))
        Text(delta, style = MaterialTheme.typography.labelSmall, color = NeonLavender, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun StudioShortcutPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        color = Color(0xFF1F113B),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .border(1.dp, NeonLavender.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
            .testTag("shortcut_${label.lowercase().replace(" ", "_")}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = NeonLavender, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = Color.White)
        }
    }
}

@Composable
private fun TopMediaRow(media: TopMediaInsight) {
    GlowingCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (media.mediaUrl.isNotBlank()) {
                AsyncImage(
                    model = media.mediaUrl,
                    contentDescription = "Instagram post thumbnail",
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(media.mediaType, style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                Spacer(modifier = Modifier.height(3.dp))
                Text(media.caption, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Reach ${media.viewsOrReach}", style = MaterialTheme.typography.labelSmall, color = SoftLilac)
            Text("Likes ${media.likes}", style = MaterialTheme.typography.labelSmall, color = SoftLilac)
            Text("Shares ${media.shares}", style = MaterialTheme.typography.labelSmall, color = NeonLavender)
            Text("Saves ${media.saves}", style = MaterialTheme.typography.labelSmall, color = EmeraldProfit)
        }
    }
}
