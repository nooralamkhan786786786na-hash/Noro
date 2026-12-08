package com.example.ui.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.model.ContentItem
import com.example.ui.StudioViewModel
import com.example.ui.components.ContentItemDetailSheet
import com.example.ui.screens.AiContentManagerScreen
import com.example.ui.screens.BrandKitScreen
import com.example.ui.screens.CarouselCreatorScreen
import com.example.ui.screens.ContentCalendarScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.InstagramAnalyticsScreen
import com.example.ui.screens.PostCreatorScreen
import com.example.ui.screens.PublishingQueueScreen
import com.example.ui.screens.ReelsStudioScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StoryCreatorScreen
import com.example.ui.screens.TrendResearchScreen
import com.example.ui.theme.DeepPlumSurface
import com.example.ui.theme.ElectricAmethyst
import com.example.ui.theme.MutedLavender
import com.example.ui.theme.NeonLavender
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SoftLilac
import com.example.ui.theme.StudioIcons
import com.example.ui.theme.VioletBorder
import kotlinx.coroutines.launch

enum class StudioRoute(
    val route: String,
    val title: String,
    val shortTitle: String,
    val icon: ImageVector,
    val group: String
) {
    DASHBOARD("dashboard", "Home Dashboard", "Home", Icons.Default.Home, "Command"),
    REELS_STUDIO("reels_studio", "AI Reels Studio", "Reels", StudioIcons.MovieCreation, "Create"),
    POST_CREATOR("post_creator", "Post Creator", "Posts", StudioIcons.PostAdd, "Create"),
    CAROUSEL_CREATOR("carousel_creator", "Carousel Creator", "Carousels", StudioIcons.ViewCarousel, "Create"),
    STORY_CREATOR("story_creator", "Story Creator", "Stories", StudioIcons.WebStories, "Create"),
    TREND_RESEARCH("trend_research", "Trend Research", "Trends", StudioIcons.TrendingUp, "Plan & Publish"),
    CONTENT_CALENDAR("content_calendar", "Content Calendar", "Calendar", StudioIcons.CalendarMonth, "Plan & Publish"),
    PUBLISHING_QUEUE("publishing_queue", "Publishing Queue", "Queue", StudioIcons.ScheduleSend, "Plan & Publish"),
    INSTAGRAM_ANALYTICS("instagram_analytics", "Instagram Analytics", "Analytics", StudioIcons.Analytics, "Plan & Publish"),
    AI_MANAGER("ai_manager", "AI Content Manager", "Manager", StudioIcons.SmartToy, "Agency Setup"),
    BRAND_KIT("brand_kit", "Brand Kit", "Brand", StudioIcons.Brush, "Agency Setup"),
    SETTINGS("settings", "Settings", "Settings", Icons.Default.Settings, "Agency Setup");

    companion object {
        fun fromRoute(route: String?): StudioRoute =
            entries.firstOrNull { it.route == route } ?: DASHBOARD
    }
}

private val bottomNavRoutes = listOf(
    StudioRoute.DASHBOARD,
    StudioRoute.REELS_STUDIO,
    StudioRoute.CONTENT_CALENDAR,
    StudioRoute.PUBLISHING_QUEUE,
    StudioRoute.AI_MANAGER
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoorStudioApp(
    viewModel: StudioViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val igConnection by viewModel.igConnectionState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    var selectedItemForSheet by remember { mutableStateOf<ContentItem?>(null) }

    val shareFile: (String, String?) -> Unit = remember(viewModel, context) {
        { path, mime ->
            val intent = viewModel.buildShareMediaIntent(path, mime)
            if (intent != null) {
                runCatching { context.startActivity(intent) }
            }
        }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = StudioRoute.fromRoute(backStackEntry?.destination?.route)
    val rootBgBrush = remember {
        Brush.verticalGradient(listOf(Color(0xFF14082C), ObsidianVoid))
    }

    val navigateTo: (StudioRoute) -> Unit = remember(navController, drawerState, scope) {
        { target ->
            navController.navigate(target.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
            if (drawerState.isOpen) {
                scope.launch { drawerState.close() }
            }
        }
    }
    val groupedRoutes = remember { StudioRoute.entries.groupBy { it.group } }

    if (currentRoute != StudioRoute.DASHBOARD) {
        BackHandler {
            if (!navController.popBackStack()) {
                navigateTo(StudioRoute.DASHBOARD)
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = DeepPlumSurface,
                drawerContentColor = Color.White,
                modifier = Modifier.width(290.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_brand_n_logo),
                            contentDescription = "Noor Social AI Logo",
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Noor Social AI", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(igConnection.username, style = MaterialTheme.typography.labelSmall, color = NeonLavender)
                        }
                    }
                    HorizontalDivider(color = VioletBorder, modifier = Modifier.padding(vertical = 8.dp))

                    groupedRoutes.forEach { (groupName, routes) ->
                        Text(
                            text = groupName.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedLavender,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                        routes.forEach { dest ->
                            NavigationDrawerItem(
                                label = { Text(dest.title) },
                                selected = currentRoute == dest,
                                onClick = { navigateTo(dest) },
                                icon = { Icon(dest.icon, contentDescription = dest.title) },
                                modifier = Modifier.testTag("drawer_nav_${dest.route}"),
                                colors = NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = ElectricAmethyst.copy(alpha = 0.25f),
                                    selectedIconColor = NeonLavender,
                                    selectedTextColor = Color.White,
                                    unselectedIconColor = MutedLavender,
                                    unselectedTextColor = SoftLilac
                                )
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(rootBgBrush)
        ) {
            val isExpandedScreen = maxWidth >= 840.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (isExpandedScreen) {
                    NavigationRail(
                        containerColor = DeepPlumSurface,
                        contentColor = Color.White
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        StudioRoute.entries.take(8).forEach { dest ->
                            NavigationRailItem(
                                selected = currentRoute == dest,
                                onClick = { navigateTo(dest) },
                                icon = { Icon(dest.icon, contentDescription = dest.title) },
                                label = { Text(dest.shortTitle, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                Scaffold(
                    containerColor = Color.Transparent,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            title = {
                                Column {
                                    Text(currentRoute.title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                                    Text(igConnection.username, style = MaterialTheme.typography.labelSmall, color = NeonLavender)
                                }
                            },
                            navigationIcon = {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("open_drawer_button")
                                ) {
                                    Icon(Icons.Default.Menu, contentDescription = "Open 12-screen navigation menu", tint = Color.White)
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { navigateTo(StudioRoute.SETTINGS) },
                                    modifier = Modifier.testTag("topbar_settings_button")
                                ) {
                                    Icon(Icons.Default.Settings, contentDescription = "Settings & Meta OAuth", tint = NeonLavender)
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = DeepPlumSurface.copy(alpha = 0.88f)
                            )
                        )
                    },
                    bottomBar = {
                        if (!isExpandedScreen) {
                            NavigationBar(
                                containerColor = DeepPlumSurface,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                bottomNavRoutes.forEach { dest ->
                                    NavigationBarItem(
                                        selected = currentRoute == dest,
                                        onClick = { navigateTo(dest) },
                                        icon = { Icon(dest.icon, contentDescription = dest.title) },
                                        label = { Text(dest.shortTitle, maxLines = 1) },
                                        modifier = Modifier.testTag("bottom_nav_${dest.route}"),
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = Color.White,
                                            selectedTextColor = NeonLavender,
                                            indicatorColor = ElectricAmethyst.copy(alpha = 0.35f),
                                            unselectedIconColor = MutedLavender,
                                            unselectedTextColor = MutedLavender
                                        )
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = StudioRoute.DASHBOARD.route,
                            enterTransition = { fadeIn(animationSpec = tween(140)) },
                            exitTransition = { fadeOut(animationSpec = tween(110)) },
                            popEnterTransition = { fadeIn(animationSpec = tween(140)) },
                            popExitTransition = { fadeOut(animationSpec = tween(110)) }
                        ) {
                            composable(StudioRoute.DASHBOARD.route) {
                                val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
                                val contentItemsState by viewModel.contentItemsState.collectAsStateWithLifecycle()
                                val publishLogsState by viewModel.publishLogsState.collectAsStateWithLifecycle()
                                val metrics by viewModel.metricsState.collectAsStateWithLifecycle()
                                val topMedia by viewModel.topMediaState.collectAsStateWithLifecycle()
                                val autopilotState by viewModel.autopilotState.collectAsStateWithLifecycle()
                                HomeDashboardScreen(
                                    userProfileState = userProfileState,
                                    contentItemsState = contentItemsState,
                                    publishLogsState = publishLogsState,
                                    igConnection = igConnection,
                                    metrics = metrics,
                                    topMedia = topMedia,
                                    autopilotState = autopilotState,
                                    onToggleAutopilot = viewModel::toggleAutopilotEnabled,
                                    onRunAutopilotNow = { viewModel.runAutopilotNow(true) },
                                    onNavigate = navigateTo,
                                    onOpenItem = { selectedItemForSheet = it },
                                    onApproveItem = { viewModel.approveAndSchedule(it) }
                                )
                            }
                            composable(StudioRoute.REELS_STUDIO.route) {
                                val contentItemsState by viewModel.contentItemsState.collectAsStateWithLifecycle()
                                val aiGenState by viewModel.aiGenState.collectAsStateWithLifecycle()
                                val artworkState by viewModel.artworkState.collectAsStateWithLifecycle()
                                val exportState by viewModel.exportState.collectAsStateWithLifecycle()
                                val ttsStatus by viewModel.ttsStatus.collectAsStateWithLifecycle()
                                ReelsStudioScreen(
                                    contentItemsState = contentItemsState,
                                    aiGenState = aiGenState,
                                    artworkState = artworkState,
                                    exportState = exportState,
                                    ttsStatus = ttsStatus,
                                    onGenerateReel = viewModel::generateReel,
                                    onGenerateArtwork = viewModel::generateAiArtwork,
                                    onExportReelMp4 = viewModel::exportReelMp4,
                                    onExportCoverPng = { viewModel.exportBrandedPng(it, 0) },
                                    onShareExported = shareFile,
                                    onPlayVoiceover = viewModel::playVoiceoverPreview,
                                    onStopVoiceover = viewModel::stopVoiceoverPreview,
                                    onOpenItem = { selectedItemForSheet = it },
                                    onApproveItem = { viewModel.approveAndSchedule(it) }
                                )
                            }
                            composable(StudioRoute.POST_CREATOR.route) {
                                val contentItemsState by viewModel.contentItemsState.collectAsStateWithLifecycle()
                                val aiGenState by viewModel.aiGenState.collectAsStateWithLifecycle()
                                val artworkState by viewModel.artworkState.collectAsStateWithLifecycle()
                                val exportState by viewModel.exportState.collectAsStateWithLifecycle()
                                PostCreatorScreen(
                                    contentItemsState = contentItemsState,
                                    aiGenState = aiGenState,
                                    artworkState = artworkState,
                                    exportState = exportState,
                                    onGeneratePost = viewModel::generatePost,
                                    onGenerateArtwork = viewModel::generateAiArtwork,
                                    onExportPng = { viewModel.exportBrandedPng(it, 0) },
                                    onShareExported = shareFile,
                                    onOpenItem = { selectedItemForSheet = it },
                                    onApproveItem = { viewModel.approveAndSchedule(it) }
                                )
                            }
                            composable(StudioRoute.CAROUSEL_CREATOR.route) {
                                val contentItemsState by viewModel.contentItemsState.collectAsStateWithLifecycle()
                                val aiGenState by viewModel.aiGenState.collectAsStateWithLifecycle()
                                val exportState by viewModel.exportState.collectAsStateWithLifecycle()
                                CarouselCreatorScreen(
                                    contentItemsState = contentItemsState,
                                    aiGenState = aiGenState,
                                    exportState = exportState,
                                    onGenerateCarousel = viewModel::generateCarousel,
                                    onExportSlidePng = viewModel::exportBrandedPng,
                                    onShareExported = shareFile,
                                    onOpenItem = { selectedItemForSheet = it },
                                    onApproveItem = { viewModel.approveAndSchedule(it) }
                                )
                            }
                            composable(StudioRoute.STORY_CREATOR.route) {
                                val contentItemsState by viewModel.contentItemsState.collectAsStateWithLifecycle()
                                val aiGenState by viewModel.aiGenState.collectAsStateWithLifecycle()
                                val exportState by viewModel.exportState.collectAsStateWithLifecycle()
                                StoryCreatorScreen(
                                    contentItemsState = contentItemsState,
                                    aiGenState = aiGenState,
                                    exportState = exportState,
                                    onGenerateStory = viewModel::generateStory,
                                    onExportStoryPng = { viewModel.exportBrandedPng(it, 0) },
                                    onShareExported = shareFile,
                                    onOpenItem = { selectedItemForSheet = it },
                                    onApproveItem = { viewModel.approveAndSchedule(it) }
                                )
                            }
                            composable(StudioRoute.TREND_RESEARCH.route) {
                                val trendsState by viewModel.trendsState.collectAsStateWithLifecycle()
                                val trendGenState by viewModel.trendGenState.collectAsStateWithLifecycle()
                                TrendResearchScreen(
                                    trendsState = trendsState,
                                    trendGenState = trendGenState,
                                    onResearchTrends = viewModel::researchTrends,
                                    onConvertToDraft = {
                                        viewModel.convertTrendToDraft(it)
                                        navigateTo(StudioRoute.AI_MANAGER)
                                    },
                                    onDeleteTrend = viewModel::deleteTrend
                                )
                            }
                            composable(StudioRoute.CONTENT_CALENDAR.route) {
                                val contentItemsState by viewModel.contentItemsState.collectAsStateWithLifecycle()
                                ContentCalendarScreen(
                                    contentItemsState = contentItemsState,
                                    onOpenItem = { selectedItemForSheet = it },
                                    onRescheduleItem = viewModel::rescheduleItem
                                )
                            }
                            composable(StudioRoute.PUBLISHING_QUEUE.route) {
                                val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
                                val contentItemsState by viewModel.contentItemsState.collectAsStateWithLifecycle()
                                val publishLogsState by viewModel.publishLogsState.collectAsStateWithLifecycle()
                                val publishBannerState by viewModel.publishBannerState.collectAsStateWithLifecycle()
                                val autopilotState by viewModel.autopilotState.collectAsStateWithLifecycle()
                                PublishingQueueScreen(
                                    userProfileState = userProfileState,
                                    contentItemsState = contentItemsState,
                                    publishLogsState = publishLogsState,
                                    igConnection = igConnection,
                                    publishBannerState = publishBannerState,
                                    autopilotState = autopilotState,
                                    onToggleAutomationPaused = viewModel::toggleAutomationPaused,
                                    onRunAutopilotNow = { viewModel.runAutopilotNow(true) },
                                    onPublishItem = viewModel::publishItemToInstagram,
                                    onShareFile = { path -> shareFile(path, null) },
                                    onTogglePauseItem = viewModel::togglePauseItem,
                                    onOpenItem = { selectedItemForSheet = it },
                                    onGoToSettings = { navigateTo(StudioRoute.SETTINGS) }
                                )
                            }
                            composable(StudioRoute.INSTAGRAM_ANALYTICS.route) {
                                val metrics by viewModel.metricsState.collectAsStateWithLifecycle()
                                val topMedia by viewModel.topMediaState.collectAsStateWithLifecycle()
                                val permissions = remember(igConnection.grantedPermissions) {
                                    viewModel.evaluateMetaPermissions(igConnection)
                                }
                                InstagramAnalyticsScreen(
                                    igConnection = igConnection,
                                    metrics = metrics,
                                    topMedia = topMedia,
                                    permissions = permissions,
                                    onSyncMetrics = viewModel::syncInstagramMetrics,
                                    onGoToSettings = { navigateTo(StudioRoute.SETTINGS) }
                                )
                            }
                            composable(StudioRoute.AI_MANAGER.route) {
                                val contentItemsState by viewModel.contentItemsState.collectAsStateWithLifecycle()
                                val managerPlanState by viewModel.managerPlanState.collectAsStateWithLifecycle()
                                val autopilotState by viewModel.autopilotState.collectAsStateWithLifecycle()
                                AiContentManagerScreen(
                                    contentItemsState = contentItemsState,
                                    managerPlanState = managerPlanState,
                                    autopilotState = autopilotState,
                                    onGenerateDailyPlan = viewModel::generateDailyManagerPlan,
                                    onRunAutopilotNow = { viewModel.runAutopilotNow(true) },
                                    onApprovePlan = viewModel::approveDailyManagerPlan,
                                    onOpenItem = { selectedItemForSheet = it },
                                    onApproveItem = { viewModel.approveAndSchedule(it) }
                                )
                            }
                            composable(StudioRoute.BRAND_KIT.route) {
                                val brandKitState by viewModel.brandKitState.collectAsStateWithLifecycle()
                                BrandKitScreen(
                                    brandKitState = brandKitState,
                                    onSaveBrandKit = viewModel::updateBrandKit
                                )
                            }
                            composable(StudioRoute.SETTINGS.route) {
                                val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
                                val permissions = remember(igConnection.grantedPermissions) {
                                    viewModel.evaluateMetaPermissions(igConnection)
                                }
                                SettingsScreen(
                                    userProfileState = userProfileState,
                                    igConnection = igConnection,
                                    permissions = permissions,
                                    onSaveWorkspacePrefs = viewModel::updateSettings,
                                    onSavePublicMediaBaseUrl = viewModel::savePublicMediaBaseUrl,
                                    onRunAutopilotNow = { viewModel.runAutopilotNow(true) },
                                    onLaunchOAuth = { appId ->
                                        scope.launch {
                                            viewModel.buildOAuthIntent(appId).fold(
                                                onSuccess = { intent ->
                                                    runCatching { context.startActivity(intent) }
                                                        .onFailure {
                                                            snackbarHostState.showSnackbar("No browser found for Meta OAuth.")
                                                        }
                                                },
                                                onFailure = { err ->
                                                    snackbarHostState.showSnackbar(err.localizedMessage ?: "Enter Meta App ID.")
                                                }
                                            )
                                        }
                                    },
                                    onConnectToken = viewModel::connectWithManualToken,
                                    onRefreshToken = viewModel::refreshInstagramToken,
                                    onDisconnectInstagram = viewModel::disconnectInstagram
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val activeSheetItem = selectedItemForSheet
    if (activeSheetItem != null) {
        ContentItemDetailSheet(
            item = activeSheetItem,
            onDismiss = { selectedItemForSheet = null },
            onSaveEdits = { title, hook, script, caption, cover ->
                viewModel.saveCreativeEdits(activeSheetItem, title, hook, script, caption, cover)
                selectedItemForSheet = null
            },
            onApproveAndSchedule = {
                viewModel.approveAndSchedule(activeSheetItem)
                selectedItemForSheet = null
            },
            onTogglePause = {
                viewModel.togglePauseItem(activeSheetItem)
                selectedItemForSheet = null
            },
            onPublishNow = {
                selectedItemForSheet = null
                navigateTo(StudioRoute.PUBLISHING_QUEUE)
            },
            onExportGraphic = { viewModel.exportBrandedPng(activeSheetItem, 0) },
            onExportReelMp4 = { viewModel.exportReelMp4(activeSheetItem) },
            onShareRendered = { path -> shareFile(path, null) },
            onPlayVoiceover = {
                viewModel.playVoiceoverPreview(
                    activeSheetItem.scriptOrBody.ifBlank { activeSheetItem.hook },
                    activeSheetItem.parsedLanguage,
                    activeSheetItem.parsedVoiceGender
                )
            },
            onDelete = {
                viewModel.deleteContentItem(activeSheetItem.id)
                selectedItemForSheet = null
            }
        )
    }
}
