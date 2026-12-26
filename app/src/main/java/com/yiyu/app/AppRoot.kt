package com.yiyu.app

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.foundation.layout.widthIn
import com.yiyu.app.remind.MatchReminderManager
import com.yiyu.app.ui.components.LiquidDialogButton
import com.yiyu.app.ui.components.LiquidDialogOverlayColor
import com.yiyu.app.ui.components.LiquidDialogPanel
import com.yiyu.app.ui.components.LiquidToastBus
import com.yiyu.app.ui.components.LiquidToastHost
import com.yiyu.app.ui.navigation.FollowHubRoute
import com.yiyu.app.ui.navigation.HomeChannelsRoute
import com.yiyu.app.ui.navigation.MatchRemindersRoute
import com.yiyu.app.ui.navigation.RecentHistoryRoute
import com.yiyu.app.ui.navigation.UsageOptionRoute
import com.yiyu.app.ui.navigation.UsagePrefsRoute
import com.yiyu.app.ui.screens.FollowHubScreen
import com.yiyu.app.ui.screens.HomeChannelPrefsScreen
import com.yiyu.app.ui.screens.MatchRemindersScreen
import com.yiyu.app.ui.screens.RecentHistoryScreen
import com.yiyu.app.ui.screens.UsageOptionScreen
import com.yiyu.app.ui.screens.UsagePrefsScreen
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.yiyu.app.data.AppRepository
import com.yiyu.app.ui.MainShell
import com.yiyu.app.ui.components.UpdateController
import com.yiyu.app.ui.components.UpdateDialogHost
import com.yiyu.app.ui.legal.LegalCopy
import com.yiyu.app.ui.liquidglass.LiquidGlassTheme
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.LocalContentBackdrop
import com.yiyu.app.ui.navigation.AboutRoute
import com.yiyu.app.ui.navigation.AppearanceRoute
import com.yiyu.app.ui.navigation.BoardFeedRoute
import com.yiyu.app.ui.navigation.DataSourcesRoute
import com.yiyu.app.ui.navigation.LegalDetailRoute
import com.yiyu.app.ui.navigation.LoginRoute
import com.yiyu.app.ui.navigation.MainShellRoute
import com.yiyu.app.ui.navigation.MatchDetailRoute
import com.yiyu.app.ui.navigation.PlayerDetailRoute
import com.yiyu.app.ui.navigation.TeamDetailRoute
import com.yiyu.app.ui.navigation.SearchRoute
import com.yiyu.app.ui.navigation.TeamFilterRoute
import com.yiyu.app.ui.navigation.ThreadRoute
import com.yiyu.app.ui.screens.AboutScreen
import com.yiyu.app.ui.screens.AppearanceScreen
import com.yiyu.app.ui.screens.BoardFeedScreen
import com.yiyu.app.ui.screens.DataSourcesScreen
import com.yiyu.app.ui.screens.LegalDetailScreen
import com.yiyu.app.ui.screens.LoginPlaceholderScreen
import com.yiyu.app.ui.screens.MatchDetailScreen
import com.yiyu.app.ui.screens.PlayerDetailScreen
import com.yiyu.app.ui.screens.TeamDetailScreen
import com.yiyu.app.ui.screens.SearchScreen
import com.yiyu.app.ui.screens.ThreadDetailScreen
import com.yiyu.app.ui.screens.TeamFilterScreen
import com.yiyu.app.ui.state.BoardFeedViewModel
import com.yiyu.app.ui.state.MatchDetailViewModel
import com.yiyu.app.ui.state.PlayerDetailViewModel
import com.yiyu.app.ui.state.TeamDetailViewModel
import com.yiyu.app.ui.state.SearchViewModel
import com.yiyu.app.ui.state.SimpleVmFactory
import com.yiyu.app.ui.state.ThreadDetailViewModel
import com.yiyu.app.ui.state.TeamFilterViewModel

@Composable
fun AppRoot(repo: AppRepository, externalMatchRoute: State<MatchDetailRoute?>? = null) {
    val settings by repo.settingsStore.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LiquidGlassTheme(
        themeMode = settings.themeMode,
        accentIndex = settings.accentIndex,
        glassLevel = settings.glassLevel,
        motionReduced = settings.motionReduced,
    ) {
        val colors = LiquidTheme.colors
        val bgBackdrop = rememberLayerBackdrop()
        val backStack = rememberNavBackStack(MainShellRoute)
        val pop: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }
        val reduceMotion = settings.motionReduced
        val updateScope = rememberCoroutineScope()
        val updateController = remember { UpdateController(context.applicationContext, repo.settingsStore, updateScope) }
        SideEffect {
            updateController.attachActivity(context as? Activity)
        }
        var autoUpdateTriggered by remember { mutableStateOf(false) }

        var reminderRestored by remember { mutableStateOf(false) }
        LaunchedEffect(settings.disclaimerAccepted) {
            if (settings.disclaimerAccepted) {
                if (settings.autoCheckUpdate && !autoUpdateTriggered) {
                    autoUpdateTriggered = true
                    updateController.autoCheckColdStart()
                }
                if (!reminderRestored) {
                    reminderRestored = true
                    MatchReminderManager.rescheduleAllOnAppStart(context.applicationContext, repo.settingsStore)
                }
            }
        }
        LaunchedEffect(externalMatchRoute?.value, settings.disclaimerAccepted) {
            val r = externalMatchRoute?.value
            if (settings.disclaimerAccepted && r != null && backStack.lastOrNull() != r) {
                backStack.add(r)
            }
        }
        LaunchedEffect(updateController.notice) {
            val msg = updateController.notice ?: return@LaunchedEffect
            LiquidToastBus.show(msg)
            updateController.consumeNotice()
        }


        Box(modifier = Modifier.fillMaxSize()) {
            AuroraLayer(
                backdrop = bgBackdrop,
                accent = colors.accent,
                isDark = colors.isDark,
                bgBase = colors.bgBase,
                motionReduced = settings.motionReduced,
            )

            CompositionLocalProvider(LocalContentBackdrop provides bgBackdrop) {
                if (settings.disclaimerAccepted) {
                    Box(Modifier.fillMaxSize()) {
                        NavDisplay(
                            backStack = backStack,
                            onBack = pop,
                            sizeTransform = null,
                            transitionSpec = {
                                if (reduceMotion) {
                                    EnterTransition.None togetherWith ExitTransition.None
                                } else {
                                    val spec = tween<androidx.compose.ui.unit.IntOffset>(
                                        durationMillis = 350,
                                        easing = CubicBezierEasing(0.32f, 0.72f, 0.0f, 1f),
                                    )
                                    slideInHorizontally(
                                        initialOffsetX = { it },
                                        animationSpec = spec,
                                    ) togetherWith slideOutHorizontally(
                                        targetOffsetX = { (-it * 0.25f).toInt() },
                                        animationSpec = spec,
                                    )
                                }
                            },
                            popTransitionSpec = {
                                if (reduceMotion) {
                                    EnterTransition.None togetherWith ExitTransition.None
                                } else {
                                    val spec = tween<androidx.compose.ui.unit.IntOffset>(
                                        durationMillis = 350,
                                        easing = CubicBezierEasing(0.32f, 0.72f, 0.0f, 1f),
                                    )
                                    slideInHorizontally(
                                        initialOffsetX = { (-it * 0.25f).toInt() },
                                        animationSpec = spec,
                                    ) togetherWith slideOutHorizontally(
                                        targetOffsetX = { it },
                                        animationSpec = spec,
                                    )
                                }
                            },
                            predictivePopTransitionSpec = { _ ->
                                if (reduceMotion) {
                                    EnterTransition.None togetherWith ExitTransition.None
                                } else {
                                    val spec = tween<androidx.compose.ui.unit.IntOffset>(
                                        durationMillis = 220,
                                        easing = FastOutSlowInEasing,
                                    )
                                    slideInHorizontally(
                                        initialOffsetX = { (-it * 0.25f).toInt() },
                                        animationSpec = spec,
                                    ) togetherWith slideOutHorizontally(
                                        targetOffsetX = { it },
                                        animationSpec = spec,
                                    )
                                }
                            },
                            entryProvider = entryProvider<NavKey> {
                                entry<MainShellRoute> {
                                    MainShell(
                                        repo = repo,
                                        settingsStore = repo.settingsStore,
                                        onOpenThread = { tid -> backStack.add(ThreadRoute(tid)) },
                                        onOpenMatch = { route -> backStack.add(route) },
                                        onOpenSearch = { backStack.add(SearchRoute) },
                                        onOpenBoard = { url, name -> backStack.add(BoardFeedRoute(url, name)) },
                                        onOpenAppearance = { backStack.add(AppearanceRoute) },
                                        onOpenAbout = { backStack.add(AboutRoute) },
                                        onOpenLogin = { backStack.add(LoginRoute) },
                                        onOpenMatchFilter = { backStack.add(TeamFilterRoute) },
                                        onOpenPlayer = { pid -> backStack.add(PlayerDetailRoute(pid)) },
                                        onOpenTeam = { r -> backStack.add(TeamDetailRoute(r.espnTeamId, r.nameCn, r.logoUrl)) },
                                        onOpenUsagePrefs = { backStack.add(UsagePrefsRoute) },
                                        onOpenTeamRoute = { r -> backStack.add(r) },
                                        onOpenFollowHub = { backStack.add(FollowHubRoute) },
                                        onOpenRecentHistory = { backStack.add(RecentHistoryRoute) },
                                    )
                                }

                                entry<ThreadRoute> { key ->
                                    val vm: ThreadDetailViewModel = viewModel(
                                        key = "thread_${key.tid}",
                                        factory = SimpleVmFactory { ThreadDetailViewModel(repo, key.tid) },
                                    )
                                    ThreadDetailScreen(
                                        vm = vm,
                                        initialBoardName = key.boardName,
                                        onBack = pop,
                                        onOpenBoard = { url, name -> backStack.add(BoardFeedRoute(url, name)) },
                                    )
                                }

                                entry<TeamFilterRoute> {
                                    val vm: TeamFilterViewModel = viewModel(
                                        key = "team_filter_main",
                                        factory = SimpleVmFactory { TeamFilterViewModel(repo) },
                                    )
                                    TeamFilterScreen(vm = vm, onBack = pop)
                                }

                                entry<MatchDetailRoute> { key ->
                                    val vm: MatchDetailViewModel = viewModel(
                                        key = "md_${key.matchId}_${key.eventId}",
                                        factory = SimpleVmFactory { MatchDetailViewModel(repo, key) },
                                    )
                                    MatchDetailScreen(
                                        route = key,
                                        vm = vm,
                                        onBack = pop,
                                        onOpenPlayer = { pid -> backStack.add(PlayerDetailRoute(pid)) },
                                        onOpenTeam = { box -> backStack.add(TeamDetailRoute(box.teamEspnId, box.teamName, box.teamLogoUrl)) },
                                        onOpenTeamDetail = { r -> backStack.add(r) },
                                        motionReduced = reduceMotion,
                                        settingsStore = repo.settingsStore,
                                    )
                                }

                                entry<PlayerDetailRoute> { key ->
                                    val vm: PlayerDetailViewModel = viewModel(
                                        key = "player_${key.athleteId}",
                                        factory = SimpleVmFactory { PlayerDetailViewModel(repo, key.athleteId) },
                                    )
                                    PlayerDetailScreen(
                                        vm = vm,
                                        onBack = pop,
                                        motionReduced = reduceMotion,
                                        onOpenTeam = { r -> backStack.add(r) },
                                        onOpenMatch = { r -> backStack.add(r) },
                                        settingsStore = repo.settingsStore,
                                    )
                                }

                                entry<TeamDetailRoute> { key ->
                                    val vm: TeamDetailViewModel = viewModel(
                                        key = "team_${key.espnTeamId}",
                                        factory = SimpleVmFactory { TeamDetailViewModel(repo, key.espnTeamId, key.nameCn, key.logoUrl) },
                                    )
                                    TeamDetailScreen(
                                        vm = vm,
                                        onBack = pop,
                                        onOpenPlayer = { pid -> backStack.add(PlayerDetailRoute(pid)) },
                                        onOpenMatch = { r -> backStack.add(r) },
                                        motionReduced = reduceMotion,
                                        settingsStore = repo.settingsStore,
                                    )
                                }

                                entry<BoardFeedRoute> { key ->
                                    val vm: BoardFeedViewModel = viewModel(
                                        key = "board_${key.url}",
                                        factory = SimpleVmFactory { BoardFeedViewModel(repo, key.url) },
                                    )
                                    BoardFeedScreen(
                                        boardName = key.name,
                                        vm = vm,
                                        onOpenThread = { tid, b -> backStack.add(ThreadRoute(tid, b)) },
                                        onBack = pop,
                                    )
                                }

                                entry<SearchRoute> {
                                    val vm: SearchViewModel = viewModel(
                                        key = "global_search",
                                        factory = SimpleVmFactory { SearchViewModel(repo) },
                                    )
                                    SearchScreen(
                                        vm = vm,
                                        onOpenThread = { tid -> backStack.add(ThreadRoute(tid)) },
                                        onBack = pop,
                                    )
                                }

                                entry<UsagePrefsRoute> {
                                    UsagePrefsScreen(
                                        settingsStore = repo.settingsStore,
                                        onBack = pop,
                                        onOpenStartupPicker = { backStack.add(UsageOptionRoute("startupTab")) },
                                        onOpenSportPicker = { backStack.add(UsageOptionRoute("matchSport")) },
                                        onOpenReminders = { backStack.add(MatchRemindersRoute) },
                                        onOpenFollowHub = { backStack.add(FollowHubRoute) },
                                        motionReduced = reduceMotion,
                                        onOpenHomeChannels = { backStack.add(HomeChannelsRoute) },
                                    )
                                }

                                entry<UsageOptionRoute> { key ->
                                    UsageOptionScreen(
                                        kind = key.kind,
                                        settingsStore = repo.settingsStore,
                                        onBack = pop,
                                    )
                                }

                                entry<HomeChannelsRoute> {
                                    HomeChannelPrefsScreen(
                                        settingsStore = repo.settingsStore,
                                        onBack = pop,
                                    )
                                }

                                entry<MatchRemindersRoute> {
                                    MatchRemindersScreen(
                                        settingsStore = repo.settingsStore,
                                        onBack = pop,
                                        onOpenMatch = { r -> backStack.add(r) },
                                    )
                                }

                                entry<FollowHubRoute> {
                                    FollowHubScreen(
                                        settingsStore = repo.settingsStore,
                                        onBack = pop,
                                        onOpenTeam = { r -> backStack.add(r) },
                                        onOpenPlayer = { pid -> backStack.add(PlayerDetailRoute(pid)) },
                                    )
                                }

                                entry<RecentHistoryRoute> {
                                    RecentHistoryScreen(
                                        settingsStore = repo.settingsStore,
                                        onBack = pop,
                                        onOpenTeam = { r -> backStack.add(r) },
                                        onOpenPlayer = { pid -> backStack.add(PlayerDetailRoute(pid)) },
                                        onOpenThread = { r -> backStack.add(r) },
                                    )
                                }

                                entry<AppearanceRoute> {
                                    AppearanceScreen(settingsStore = repo.settingsStore, onBack = pop)
                                }

                                entry<AboutRoute> {
                                    AboutScreen(
                                        onOpenLegal = { title -> backStack.add(LegalDetailRoute(title)) },
                                        onBack = pop,
                                        checkingUpdate = updateController.checking,
                                        autoCheckUpdate = settings.autoCheckUpdate,
                                        onCheckUpdate = { updateController.manualCheck() },
                                        onToggleAutoCheck = { repo.settingsStore.setAutoCheckUpdate(it) },
                                        motionReduced = reduceMotion,
                                        onOpenDataSources = { backStack.add(DataSourcesRoute) },
                                    )
                                }

                                entry<DataSourcesRoute> {
                                    DataSourcesScreen(onBack = pop)
                                }

                                entry<LegalDetailRoute> { key ->
                                    LegalDetailScreen(title = key.title, onBack = pop)
                                }

                                entry<LoginRoute> {
                                    LoginPlaceholderScreen(onBack = pop)
                                }
                            },
                        )
                        LiquidToastHost(modifier = Modifier.fillMaxSize())
                    }
                }

                if (!settings.disclaimerAccepted) {
                    BackHandler(enabled = true) {
                        (context as? Activity)?.finish()
                    }
                    DisclaimerOverlay(
                        onAccept = { repo.settingsStore.acceptDisclaimer() },
                        onExit = { (context as? Activity)?.finish() },
                    )
                }
            }

            UpdateDialogHost(controller = updateController, motionReduced = settings.motionReduced)
        }
    }
}

@Composable
private fun AuroraLayer(
    backdrop: com.kyant.backdrop.backdrops.LayerBackdrop,
    accent: Color,
    isDark: Boolean,
    bgBase: Color,
    motionReduced: Boolean,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .layerBackdrop(backdrop)
            .background(color = bgBase),
    )
}

@Composable
private fun DisclaimerOverlay(onAccept: () -> Unit, onExit: () -> Unit) {
    val colors = LiquidTheme.colors

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(LiquidDialogOverlayColor(colors.isDark)),
        )
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = 27.dp)
                .padding(horizontal = 24.dp)
                .widthIn(max = 300.dp)
                .fillMaxWidth(),
        ) {
            LiquidDialogPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Column(modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp)) {
                        BasicText(
                            LegalCopy.FIRST_LAUNCH_TITLE,
                            style = TextStyle(color = colors.text1, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        )
                        Spacer(Modifier.height(10.dp))
                        BasicText(
                            LegalCopy.FIRST_LAUNCH_BODY,
                            style = TextStyle(color = colors.text2, fontSize = 15.sp, fontWeight = FontWeight.Normal, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        )
                    }
                    Spacer(Modifier.height(24.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LiquidDialogButton(
                            text = "退出",
                            primary = false,
                            modifier = Modifier.weight(1f),
                            onClick = onExit,
                        )
                        LiquidDialogButton(
                            text = "同意并继续",
                            primary = true,
                            modifier = Modifier.weight(1f),
                            onClick = onAccept,
                        )
                    }
                }
            }
        }
    }
}
