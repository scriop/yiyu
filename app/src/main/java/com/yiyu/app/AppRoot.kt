package com.yiyu.app

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.State
import androidx.compose.runtime.MutableState
import androidx.compose.foundation.layout.widthIn
import com.yiyu.app.remind.MatchReminderManager
import com.yiyu.app.remind.MatchResultReminderManager
import com.yiyu.app.remind.ResultReminderCheckRunner
import com.yiyu.app.remind.TradeAlertLogic
import com.yiyu.app.remind.TradeAlertManager
import com.yiyu.app.ui.components.LiquidDialogButton
import com.yiyu.app.ui.components.LiquidDialogOverlayColor
import com.yiyu.app.ui.components.LiquidDialogPanel
import com.yiyu.app.ui.components.LiquidToastBus
import com.yiyu.app.ui.components.LiquidToastHost
import com.yiyu.app.ui.navigation.FollowHubRoute
import com.yiyu.app.ui.navigation.HomeChannelsRoute
import com.yiyu.app.ui.navigation.LeagueDisplayPrefsRoute
import com.yiyu.app.ui.navigation.MatchRemindersRoute
import com.yiyu.app.ui.navigation.MatchResultRemindersRoute
import com.yiyu.app.ui.navigation.TradeHubRoute
import com.yiyu.app.ui.navigation.TradeSimRoute
import com.yiyu.app.ui.screens.TradeSimScreen
import com.yiyu.app.ui.navigation.ReminderHubRoute
import com.yiyu.app.ui.navigation.MatchReportRoute
import com.yiyu.app.ui.navigation.RecentHistoryRoute
import com.yiyu.app.ui.navigation.SavedThreadsRoute
import com.yiyu.app.ui.navigation.UsageOptionRoute
import com.yiyu.app.ui.navigation.UsagePrefsRoute
import com.yiyu.app.ui.screens.FollowHubScreen
import com.yiyu.app.ui.screens.HomeChannelPrefsScreen
import com.yiyu.app.ui.screens.LeagueDisplayPrefsScreen
import com.yiyu.app.ui.screens.MatchRemindersScreen
import com.yiyu.app.ui.screens.MatchResultRemindersScreen
import com.yiyu.app.ui.screens.TradeHubScreen
import com.yiyu.app.ui.screens.ReminderHubScreen
import com.yiyu.app.ui.state.TradeHubViewModel
import kotlinx.coroutines.launch
import com.yiyu.app.ui.screens.RecentHistoryScreen
import com.yiyu.app.ui.screens.SavedThreadsScreen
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.yiyu.app.data.AppRepository
import com.yiyu.app.data.decodeBlockedThreadKeywords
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
import com.yiyu.app.ui.navigation.BackupRestoreRoute
import com.yiyu.app.ui.navigation.DataCleanupRoute
import com.yiyu.app.ui.navigation.DataSourcesRoute
import com.yiyu.app.ui.navigation.VersionLogRoute
import com.yiyu.app.ui.navigation.LegalDetailRoute
import com.yiyu.app.ui.navigation.LoginRoute
import com.yiyu.app.ui.navigation.MainShellRoute
import com.yiyu.app.ui.navigation.MatchDetailRoute
import com.yiyu.app.ui.navigation.PlayerDetailRoute
import com.yiyu.app.ui.navigation.PlayerSeasonGamesRoute
import com.yiyu.app.ui.navigation.InjuriesHubRoute
import com.yiyu.app.ui.screens.InjuriesHubScreen
import com.yiyu.app.ui.state.InjuriesHubViewModel
import com.yiyu.app.ui.navigation.PlayerCompareRoute
import com.yiyu.app.ui.screens.PlayerCompareScreen
import com.yiyu.app.ui.state.PlayerCompareViewModel
import com.yiyu.app.ui.navigation.PlayoffSimRoute
import com.yiyu.app.ui.screens.PlayoffSimScreen
import com.yiyu.app.ui.state.PlayoffSimViewModel
import com.yiyu.app.ui.navigation.BlockedKeywordsRoute
import com.yiyu.app.ui.screens.BlockedKeywordsScreen
import com.yiyu.app.ui.navigation.TeamDetailRoute
import com.yiyu.app.ui.navigation.SearchRoute
import com.yiyu.app.ui.navigation.TeamFilterRoute
import com.yiyu.app.ui.navigation.shortcutMainPageIndex
import com.yiyu.app.ui.navigation.shortcutSeedStack
import com.yiyu.app.ui.navigation.ThreadRoute
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.rememberNavBackStack
import top.yukonga.miuix.kmp.nav.transition.NavMotion
import top.yukonga.miuix.kmp.nav.transition.NavSettleSpec
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import top.yukonga.miuix.kmp.nav.transition.navGraphicsTransition
import com.yiyu.app.ui.navigation.YiyuNavRoute
import com.yiyu.app.ui.screens.AboutScreen
import com.yiyu.app.ui.screens.AppearanceScreen
import com.yiyu.app.ui.screens.BoardFeedScreen
import com.yiyu.app.ui.screens.BackupRestoreScreen
import com.yiyu.app.ui.screens.DataCleanupScreen
import com.yiyu.app.ui.screens.DataSourcesScreen
import com.yiyu.app.ui.screens.VersionLogScreen
import com.yiyu.app.ui.screens.LegalDetailScreen
import com.yiyu.app.ui.screens.LoginPlaceholderScreen
import com.yiyu.app.ui.screens.MatchDetailScreen
import com.yiyu.app.ui.screens.MatchReportPickScreen
import com.yiyu.app.ui.screens.PlayerDetailScreen
import com.yiyu.app.ui.screens.PlayerSeasonGamesScreen
import com.yiyu.app.ui.screens.TeamDetailScreen
import com.yiyu.app.ui.screens.SearchScreen
import com.yiyu.app.ui.screens.ThreadDetailScreen
import com.yiyu.app.ui.screens.TeamFilterScreen
import com.yiyu.app.ui.state.BoardFeedViewModel
import com.yiyu.app.ui.state.MatchDetailViewModel
import com.yiyu.app.ui.state.PlayerDetailViewModel
import com.yiyu.app.ui.state.PlayerSeasonGamesViewModel
import com.yiyu.app.ui.state.TeamDetailViewModel
import com.yiyu.app.ui.state.SearchViewModel
import com.yiyu.app.ui.state.SimpleVmFactory
import com.yiyu.app.ui.state.ThreadDetailViewModel
import com.yiyu.app.ui.state.TeamFilterViewModel

@Composable
fun AppRoot(repo: AppRepository, externalMatchRoute: State<MatchDetailRoute?>? = null, externalTradeTab: MutableState<Int?>? = null, externalShortcutAction: MutableState<String?>? = null) {
    val settings by repo.settingsStore.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LiquidGlassTheme(
        themeMode = settings.themeMode,
        accentIndex = settings.accentIndex,
        glassLevel = settings.glassLevel,
        motionReduced = settings.motionReduced,
        hapticsEnabled = settings.hapticsEnabled,
    ) {
        val colors = LiquidTheme.colors
        val bgBackdrop = rememberLayerBackdrop()
        val backStack = rememberNavBackStack<YiyuNavRoute>(MainShellRoute)
        val coldStartShortcut = remember {
            val a = externalShortcutAction?.value
            if (a != null && settings.disclaimerAccepted) {
                externalShortcutAction.value = null
                val desired = shortcutSeedStack(a, true)
                if (backStack.toList() != desired) {
                    Snapshot.withMutableSnapshot {
                        backStack.clear()
                        backStack.addAll(desired)
                    }
                }
                a
            } else null
        }
        val coldStartMainPage = remember { shortcutMainPageIndex(coldStartShortcut, settings.disclaimerAccepted) }
        val instantShortcutNav = remember { mutableStateOf(false) }
        val instantShortcutTransition = remember {
            navGraphicsTransition(
                opaqueDepth = 1f,
                dismissDirection = NavSwipeDirection.None,
                motion = NavMotion(
                    programmatic = NavSettleSpec.Tween(durationMillis = 0, easing = LinearEasing),
                ),
            ) { }
        }
        val externalPageRequest = remember { mutableStateOf<Int?>(null) }
        val pop: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }
        val reduceMotion = settings.motionReduced
        val detailExpansion = remember(colors.bgBase) { NavTransitions.expansion(containerColor = colors.bgBase) }
        val slideTransition = remember {
            navGraphicsTransition(
                dismissDirection = NavSwipeDirection.None,
                motion = NavMotion(
                    programmatic = NavSettleSpec.Tween(
                        durationMillis = 350,
                        easing = CubicBezierEasing(0.32f, 0.72f, 0.0f, 1f),
                    ),
                ),
            ) { scope ->
                val width = scope.layoutSize.width.toFloat()
                val d = scope.relativeDepth
                if (d <= 0f) {
                    translationX = (-d).coerceIn(0f, 1f) * width
                } else {
                    translationX = -d.coerceIn(0f, 1f) * width * 0.25f
                }
            }
        }
        val defaultNavTransition = if (reduceMotion) NavTransitions.None else slideTransition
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
                    MatchResultReminderManager.rescheduleAllOnAppStart(context.applicationContext, repo.settingsStore)
                    launch { ResultReminderCheckRunner.runForegroundCheck(context.applicationContext, manual = false) }
                    TradeAlertManager.ensureScheduledOnAppStart(context.applicationContext, repo.settingsStore)
                }
            }
        }
        LaunchedEffect(externalMatchRoute?.value, settings.disclaimerAccepted) {
            val r = externalMatchRoute?.value
            if (settings.disclaimerAccepted && r != null && backStack.lastOrNull() != r) {
                backStack.add(r)
            }
        }
        LaunchedEffect(externalTradeTab?.value, settings.disclaimerAccepted) {
            val tab = externalTradeTab?.value
            if (settings.disclaimerAccepted && tab != null) {
                if (backStack.lastOrNull() !is TradeHubRoute) {
                    backStack.add(TradeHubRoute(initialTab = tab))
                }
                externalTradeTab?.value = null
            }
        }
        LaunchedEffect(instantShortcutNav.value) {
            if (instantShortcutNav.value) {
                withFrameNanos { }
                withFrameNanos { }
                withFrameNanos { }
                instantShortcutNav.value = false
            }
        }
        LaunchedEffect(externalShortcutAction?.value, settings.disclaimerAccepted) {
            val action = externalShortcutAction?.value
            if (settings.disclaimerAccepted && action != null) {
                externalShortcutAction.value = null
                val oldTopIndex = backStack.lastIndex
                when (action) {
                    "match" -> {
                        if (oldTopIndex > 0) {
                            Snapshot.withMutableSnapshot {
                                val desired = shortcutSeedStack("match", true)
                                if (backStack.toList() != desired) {
                                    backStack.clear()
                                    backStack.addAll(desired)
                                }
                            }
                        }
                        externalPageRequest.value = 1
                    }
                    "search", "trade", "injuries" -> {
                        val desired = shortcutSeedStack(action, true)
                        if (backStack.toList() != desired) {
                            if (oldTopIndex <= 1) instantShortcutNav.value = true
                            Snapshot.withMutableSnapshot {
                                backStack.clear()
                                backStack.addAll(desired)
                            }
                        }
                    }
                }
            }
        }
        LaunchedEffect(settings.disclaimerAccepted) {
            if (!settings.disclaimerAccepted) return@LaunchedEffect
            AppForegroundTracker.foregroundFlow
                .collect { fg ->
                    if (fg) {
                        launch { ResultReminderCheckRunner.runForegroundCheck(context.applicationContext, manual = false) }
                        val st = repo.settingsStore.settings.value
                        val now = System.currentTimeMillis()
                        if ((st.tradeAlertEnabled || st.shamsAlertEnabled) && now - st.tradeAlertLastCheckMs >= 5 * 60_000L) {
                            launch {
                                TradeAlertManager.checkNow(context.applicationContext, isBaselineIfEmpty = false, forceEnableCheck = false)
                                if (repo.settingsStore.settings.value.tradeAlertEnabled || repo.settingsStore.settings.value.shamsAlertEnabled) {
                                    TradeAlertManager.scheduleNext(context.applicationContext, System.currentTimeMillis() + TradeAlertLogic.POLL_INTERVAL_MS)
                                }
                            }
                        }
                    }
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
                            modifier = Modifier.fillMaxSize(),
                            onBack = pop,
                            transition = if (instantShortcutNav.value && !reduceMotion) instantShortcutTransition else defaultNavTransition,
                            effects = remember(colors.bgBase) {
                                NavDisplayEffects(
                                    enableCornerClip = false,
                                    dimAmount = 0f,
                                    blockInputDuringTransition = true,
                                    backdropColor = colors.bgBase,
                                )
                            },
                            content = {
                                entry<MainShellRoute> {
                                    MainShell(
                                        repo = repo,
                                        settingsStore = repo.settingsStore,
                                        onOpenThread = { tid -> if (backStack.lastOrNull() !is ThreadRoute) backStack.add(ThreadRoute(tid)) },
                                        onOpenMatch = { route -> if (backStack.lastOrNull() !is MatchDetailRoute) backStack.add(route) },
                                        onOpenSearch = { backStack.add(SearchRoute) },
                                        onOpenBoard = { url, name -> backStack.add(BoardFeedRoute(url, name)) },
                                        onOpenAppearance = { if (backStack.lastOrNull() !is AppearanceRoute) backStack.add(AppearanceRoute) },
                                        onOpenAbout = { if (backStack.lastOrNull() !is AboutRoute) backStack.add(AboutRoute) },
                                        onOpenLogin = { backStack.add(LoginRoute) },
                                        onOpenMatchFilter = { if (backStack.lastOrNull() !is TeamFilterRoute) backStack.add(TeamFilterRoute) },
                                        onOpenPlayer = { pid -> if (pid.isNotBlank() && backStack.lastOrNull() !is PlayerDetailRoute) backStack.add(PlayerDetailRoute(pid)) },
                                        onOpenTeam = { r -> backStack.add(TeamDetailRoute(r.espnTeamId, r.nameCn, r.logoUrl)) },
                                        onOpenUsagePrefs = { if (backStack.lastOrNull() !is UsagePrefsRoute) backStack.add(UsagePrefsRoute) },
                                        onOpenTeamRoute = { r -> backStack.add(r) },
                                        onOpenFollowHub = { if (backStack.lastOrNull() !is FollowHubRoute) backStack.add(FollowHubRoute) },
                                        onOpenRecentHistory = { if (backStack.lastOrNull() !is RecentHistoryRoute) backStack.add(RecentHistoryRoute) },
                                        onOpenSavedThreads = { if (backStack.lastOrNull() !is SavedThreadsRoute) backStack.add(SavedThreadsRoute) },
                                        onOpenLeagueDisplay = { if (backStack.lastOrNull() !is LeagueDisplayPrefsRoute) backStack.add(LeagueDisplayPrefsRoute) },
                                        onOpenReminders = { if (backStack.lastOrNull() !is MatchRemindersRoute) backStack.add(MatchRemindersRoute) },
                                        onOpenRemindLead = { if (backStack.lastOrNull() != UsageOptionRoute("remindLead")) backStack.add(UsageOptionRoute("remindLead")) },
                                        onOpenHomeChannels = { if (backStack.lastOrNull() !is HomeChannelsRoute) backStack.add(HomeChannelsRoute) },
                                        onOpenDataCleanup = { if (backStack.lastOrNull() !is DataCleanupRoute) backStack.add(DataCleanupRoute) },
                                        onOpenResultReminders = { if (backStack.lastOrNull() !is MatchResultRemindersRoute) backStack.add(MatchResultRemindersRoute) },
                                        onOpenTradeHub = { if (backStack.lastOrNull() !is TradeHubRoute) backStack.add(TradeHubRoute()) },
                                        onOpenInjuriesHub = { if (backStack.lastOrNull() !is InjuriesHubRoute) backStack.add(InjuriesHubRoute) },
                                        onOpenPlayoffSim = { if (backStack.lastOrNull() !is PlayoffSimRoute) backStack.add(PlayoffSimRoute) },
                                        onOpenReminderHub = { if (backStack.lastOrNull() !is ReminderHubRoute) backStack.add(ReminderHubRoute) },
                                        onShareReport = { day, csv -> backStack.add(MatchReportRoute(day, csv)) },
                                        onOpenBackupRestore = { if (backStack.lastOrNull() !is BackupRestoreRoute) backStack.add(BackupRestoreRoute) },
                                        externalPageRequest = externalPageRequest,
                                        initialPageOverride = coldStartMainPage,
                                    )
                                }

                                entry<MatchReportRoute> { key ->
                                    MatchReportPickScreen(
                                        day = key.day,
                                        matchIdsCsv = key.matchIdsCsv,
                                        repo = repo,
                                        onBack = pop,
                                    )
                                }

                                entry<ThreadRoute>(transition = if (reduceMotion) NavTransitions.None else detailExpansion) { key ->
                                    val vm: ThreadDetailViewModel = viewModel(
                                        key = "thread_${key.tid}",
                                        factory = SimpleVmFactory { ThreadDetailViewModel(repo, key.tid) },
                                    )
                                    ThreadDetailScreen(
                                        vm = vm,
                                        initialBoardName = key.boardName,
                                        onBack = pop,
                                        onOpenBoard = { url, name -> backStack.add(BoardFeedRoute(url, name)) },
                                        settingsStore = repo.settingsStore,
                                    )
                                }

                                entry<TeamFilterRoute> {
                                    val vm: TeamFilterViewModel = viewModel(
                                        key = "team_filter_main",
                                        factory = SimpleVmFactory { TeamFilterViewModel(repo) },
                                    )
                                    TeamFilterScreen(vm = vm, onBack = pop)
                                }

                                entry<MatchDetailRoute>(transition = if (reduceMotion) NavTransitions.None else detailExpansion) { key ->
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

                                entry<PlayerDetailRoute>(transition = if (reduceMotion) NavTransitions.None else detailExpansion) { key ->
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
                                        onOpenPlayerSeasonGames = { year, type -> if (backStack.lastOrNull() !is PlayerSeasonGamesRoute) backStack.add(PlayerSeasonGamesRoute(vm.athleteId, year, type == 2)) },
                                        onOpenPlayerCompare = { pid -> if (pid.isNotBlank() && backStack.lastOrNull() !is PlayerCompareRoute) backStack.add(PlayerCompareRoute(leftId = pid, rightId = "")) },
                                    )
                                }

                                entry<PlayerCompareRoute> { key ->
                                    val vm: PlayerCompareViewModel = viewModel(
                                        key = "player_compare_${key.leftId}",
                                        factory = SimpleVmFactory { PlayerCompareViewModel(repo, key.leftId, key.rightId) },
                                    )
                                    PlayerCompareScreen(
                                        routeLeftId = key.leftId,
                                        routeRightId = key.rightId,
                                        vm = vm,
                                        onBack = pop,
                                        onOpenPlayer = { pid -> if (pid.isNotBlank()) backStack.add(PlayerDetailRoute(pid)) },
                                        settingsStore = repo.settingsStore,
                                    )
                                }

                                entry<PlayoffSimRoute> {
                                    val vm: PlayoffSimViewModel = viewModel(
                                        key = "playoff_sim_main",
                                        factory = SimpleVmFactory { PlayoffSimViewModel(repo) },
                                    )
                                    PlayoffSimScreen(
                                        vm = vm,
                                        settingsStore = repo.settingsStore,
                                        onBack = pop,
                                        onOpenTeam = { r -> if (r.espnTeamId.isNotBlank()) backStack.add(r) },
                                    )
                                }

                                entry<PlayerSeasonGamesRoute> { key ->
                                    val vm: PlayerSeasonGamesViewModel = viewModel(
                                        key = "player_games_${key.athleteId}_${key.seasonYear}_${key.regularSeason}",
                                        factory = SimpleVmFactory { PlayerSeasonGamesViewModel(repo, key.athleteId, key.seasonYear, key.regularSeason) },
                                    )
                                    LaunchedEffect(key.seasonYear, key.regularSeason) {
                                        if (key.seasonYear > 0) {
                                            vm.selectFilter(key.seasonYear, if (key.regularSeason) 2 else 3)
                                        }
                                    }
                                    PlayerSeasonGamesScreen(
                                        vm = vm,
                                        onBack = pop,
                                        motionReduced = reduceMotion,
                                        onOpenMatch = { r -> backStack.add(r) },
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
                                        onOpenThread = { tid, bName -> backStack.add(ThreadRoute(tid, bName)) },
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
                                        blockedKeywords = decodeBlockedThreadKeywords(settings.blockedThreadKeywordsJson),
                                    )
                                }

                                entry<SearchRoute> {
                                    val vm: SearchViewModel = viewModel(
                                        key = "global_search",
                                        factory = SimpleVmFactory { SearchViewModel(repo, repo.settingsStore) },
                                    )
                                    SearchScreen(
                                        vm = vm,
                                        onOpenThread = { tid -> backStack.add(ThreadRoute(tid)) },
                                        onBack = pop,
                                        onOpenTeam = { r -> backStack.add(TeamDetailRoute(r.espnTeamId, r.nameCn, r.logoUrl)) },
                                        onOpenPlayer = { pid -> backStack.add(PlayerDetailRoute(pid)) },
                                        blockedKeywords = decodeBlockedThreadKeywords(settings.blockedThreadKeywordsJson),
                                    )
                                }

                                entry<UsagePrefsRoute>(transition = if (reduceMotion) NavTransitions.None else detailExpansion) {
                                    UsagePrefsScreen(
                                        settingsStore = repo.settingsStore,
                                        onBack = pop,
                                        onOpenStartupPicker = { backStack.add(UsageOptionRoute("startupTab")) },
                                        onOpenSportPicker = { backStack.add(UsageOptionRoute("matchSport")) },
                                        motionReduced = reduceMotion,
                                        onOpenBlockedKeywords = { if (backStack.lastOrNull() !is BlockedKeywordsRoute) backStack.add(BlockedKeywordsRoute) },
                                        onOpenHomeChannels = { if (backStack.lastOrNull() !is HomeChannelsRoute) backStack.add(HomeChannelsRoute) },
                                    )
                                }

                                entry<BlockedKeywordsRoute> {
                                    BlockedKeywordsScreen(settingsStore = repo.settingsStore, onBack = pop)
                                }

                                entry<UsageOptionRoute>(transition = if (reduceMotion) NavTransitions.None else detailExpansion) { key ->
                                    UsageOptionScreen(
                                        kind = key.kind,
                                        settingsStore = repo.settingsStore,
                                        onBack = pop,
                                    )
                                }

                                entry<HomeChannelsRoute>(transition = if (reduceMotion) NavTransitions.None else detailExpansion) {
                                    HomeChannelPrefsScreen(
                                        settingsStore = repo.settingsStore,
                                        onBack = pop,
                                    )
                                }

                                entry<LeagueDisplayPrefsRoute>(transition = if (reduceMotion) NavTransitions.None else detailExpansion) {
                                    LeagueDisplayPrefsScreen(
                                        settingsStore = repo.settingsStore,
                                        onBack = pop,
                                    )
                                }

                                entry<MatchRemindersRoute>(transition = if (reduceMotion) NavTransitions.None else detailExpansion) {
                                    MatchRemindersScreen(
                                        settingsStore = repo.settingsStore,
                                        onBack = pop,
                                        onOpenMatch = { r -> backStack.add(r) },
                                    )
                                }

                                entry<MatchResultRemindersRoute>(transition = if (reduceMotion) NavTransitions.None else detailExpansion) {
                                    MatchResultRemindersScreen(
                                        settingsStore = repo.settingsStore,
                                        onBack = pop,
                                        onOpenMatch = { r -> backStack.add(r) },
                                    )
                                }

                                entry<InjuriesHubRoute> {
                                    val vm: InjuriesHubViewModel = viewModel(
                                        key = "injuries_hub_main",
                                        factory = SimpleVmFactory { InjuriesHubViewModel(repo) },
                                    )
                                    InjuriesHubScreen(
                                        vm = vm,
                                        onBack = pop,
                                        onOpenPlayer = { id -> backStack.add(PlayerDetailRoute(id)) },
                                        settingsStore = repo.settingsStore,
                                    )
                                }

                                entry<TradeHubRoute> { key ->
                                    TradeHubScreen(
                                        vm = viewModel(key = "trade_hub_${key.initialTab}", factory = SimpleVmFactory { TradeHubViewModel(repo, key.initialTab) }),
                                        settingsStore = repo.settingsStore,
                                        onBack = pop,
                                        onOpenTeam = { r -> backStack.add(r) },
                                        onOpenTradeSim = { if (backStack.lastOrNull() !is TradeSimRoute) backStack.add(TradeSimRoute) },
                                    )
                                }

                                entry<TradeSimRoute> { TradeSimScreen(repo = repo, onBack = pop) }

                                entry<ReminderHubRoute>(transition = if (reduceMotion) NavTransitions.None else detailExpansion) {
                                    ReminderHubScreen(
                                        settingsStore = repo.settingsStore,
                                        onBack = pop,
                                        onOpenPreList = { backStack.add(MatchRemindersRoute) },
                                        onOpenResList = { backStack.add(MatchResultRemindersRoute) },
                                        onOpenLead = { backStack.add(UsageOptionRoute("remindLead")) },
                                    )
                                }

                                entry<FollowHubRoute>(transition = if (reduceMotion) NavTransitions.None else detailExpansion) {
                                    FollowHubScreen(
                                        settingsStore = repo.settingsStore,
                                        onBack = pop,
                                        onOpenTeam = { r -> backStack.add(r) },
                                        onOpenPlayer = { pid -> backStack.add(PlayerDetailRoute(pid)) },
                                    )
                                }

                                entry<RecentHistoryRoute>(transition = if (reduceMotion) NavTransitions.None else detailExpansion) {
                                    RecentHistoryScreen(
                                        settingsStore = repo.settingsStore,
                                        onBack = pop,
                                        onOpenTeam = { r -> backStack.add(r) },
                                        onOpenPlayer = { pid -> backStack.add(PlayerDetailRoute(pid)) },
                                        onOpenThread = { r -> backStack.add(r) },
                                    )
                                }

                                entry<SavedThreadsRoute>(transition = if (reduceMotion) NavTransitions.None else detailExpansion) {
                                    SavedThreadsScreen(
                                        savedStore = repo.savedThreadsStore,
                                        onBack = pop,
                                        onOpenThread = { r -> backStack.add(r) },
                                        settingsStore = repo.settingsStore,
                                    )
                                }

                                entry<AppearanceRoute>(transition = if (reduceMotion) NavTransitions.None else detailExpansion) {
                                    AppearanceScreen(settingsStore = repo.settingsStore, onBack = pop)
                                }

                                entry<AboutRoute>(transition = if (reduceMotion) NavTransitions.None else detailExpansion) {
                                    AboutScreen(
                                        onOpenLegal = { title -> backStack.add(LegalDetailRoute(title)) },
                                        onBack = pop,
                                        checkingUpdate = updateController.checking,
                                        autoCheckUpdate = settings.autoCheckUpdate,
                                        onCheckUpdate = { updateController.manualCheck() },
                                        onToggleAutoCheck = { repo.settingsStore.setAutoCheckUpdate(it) },
                                        motionReduced = reduceMotion,
                                        onOpenDataSources = { backStack.add(DataSourcesRoute) },
                                        onOpenVersionLog = { if (backStack.lastOrNull() !is VersionLogRoute) backStack.add(VersionLogRoute) },
                                    )
                                }

                                entry<DataSourcesRoute> {
                                    DataSourcesScreen(onBack = pop)
                                }

                                entry<VersionLogRoute> {
                                    VersionLogScreen(onBack = pop)
                                }

                                entry<DataCleanupRoute>(transition = if (reduceMotion) NavTransitions.None else detailExpansion) {
                                    DataCleanupScreen(onBack = pop)
                                }

                                entry<BackupRestoreRoute>(transition = if (reduceMotion) NavTransitions.None else detailExpansion) {
                                    BackupRestoreScreen(repo = repo, onBack = pop)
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
