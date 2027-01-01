package com.yiyu.app.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kyant.shapes.Capsule
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.yiyu.app.data.AppRepository
import com.yiyu.app.data.LeagueStandingRow
import com.yiyu.app.data.MatchItem
import com.yiyu.app.data.LeagueDisplayLogic
import com.yiyu.app.data.LEAGUE_MAIN_PATHS
import com.yiyu.app.data.MatchFilterLogic
import com.yiyu.app.data.MatchStatus
import com.yiyu.app.data.OfflineBannerLogic
import com.yiyu.app.data.SettingsStore
import com.yiyu.app.data.decodeRecentEntries
import com.yiyu.app.data.decodeBlockedThreadKeywords
import com.yiyu.app.data.resolveStartupPageIndex
import com.yiyu.app.data.selectFavStripMatchesByNames
import com.yiyu.app.ui.components.MatchTeamBadge
import com.yiyu.app.ui.components.ColoredScoreText
import com.yiyu.app.ui.components.LiquidToastBus
import com.yiyu.app.ui.components.liquidButtonPress
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.formatClockHm
import com.yiyu.app.ui.components.pressScaleFeedback
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.navigation.TeamDetailRoute
import kotlinx.coroutines.flow.distinctUntilChanged
import com.yiyu.app.ui.liquidglass.BottomSoftScrim
import com.yiyu.app.ui.liquidglass.BottomTabSpec
import com.yiyu.app.ui.liquidglass.GlassBottomBar
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.UnifiedTopChrome
import com.yiyu.app.ui.liquidglass.currentVisualPos
import com.yiyu.app.ui.liquidglass.liquidBottomBarBottomPadding
import com.yiyu.app.ui.liquidglass.rememberLiquidLensBarState
import com.yiyu.app.ui.liquidglass.shouldAnimatePagerAdjacent
import com.yiyu.app.ui.liquidglass.solidGlassButton
import com.yiyu.app.ui.navigation.MatchDetailRoute
import com.yiyu.app.ui.screens.DataTopChrome
import com.yiyu.app.ui.screens.HomeContent
import com.yiyu.app.ui.screens.HomeTopChrome
import com.yiyu.app.ui.screens.LeagueDataContent
import com.yiyu.app.ui.screens.MatchContent
import com.yiyu.app.ui.screens.MatchTopChrome
import com.yiyu.app.ui.screens.MeContent
import com.yiyu.app.ui.screens.MeTopChrome
import com.yiyu.app.ui.screens.ZoneContent
import com.yiyu.app.ui.screens.ZoneTopChrome
import com.yiyu.app.ui.state.HomeViewModel
import com.yiyu.app.ui.state.LeagueDataViewModel
import com.yiyu.app.ui.state.LeagueTabs
import com.yiyu.app.ui.state.MatchViewModel
import com.yiyu.app.ui.state.SimpleVmFactory
import com.yiyu.app.ui.state.TradeHubViewModel
import com.yiyu.app.ui.state.ZoneViewModel
import com.yiyu.app.data.TradeHubLogic
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.nav.transition.navTransitionSource
import kotlin.math.roundToInt

@Composable
fun MainShell(
    repo: AppRepository,
    settingsStore: SettingsStore,
    onOpenThread: (tid: String) -> Unit,
    onOpenMatch: (MatchDetailRoute) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenBoard: (url: String, name: String) -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenMatchFilter: () -> Unit,
    onOpenPlayer: (String) -> Unit = {},
    onOpenTeam: (LeagueStandingRow) -> Unit = {},
    onOpenUsagePrefs: () -> Unit = {},
    onOpenTeamRoute: (TeamDetailRoute) -> Unit = {},
    onOpenFollowHub: () -> Unit = {},
    onOpenRecentHistory: () -> Unit = {},
    onShareReport: (String, String) -> Unit = { _, _ -> },
    onOpenSavedThreads: () -> Unit = {},
    onOpenLeagueDisplay: () -> Unit = {},
    onOpenReminders: () -> Unit = {},
    onOpenRemindLead: () -> Unit = {},
    onOpenHomeChannels: () -> Unit = {},
    onOpenDataCleanup: () -> Unit = {},
    onOpenResultReminders: () -> Unit = {},
    onOpenTradeHub: () -> Unit = {},
    onOpenInjuriesHub: () -> Unit = {},
    onOpenPlayoffSim: () -> Unit = {},
    onOpenReminderHub: () -> Unit = {},
    onOpenBackupRestore: () -> Unit = {},
    externalPageRequest: androidx.compose.runtime.MutableState<Int?>? = null,
    initialPageOverride: Int? = null,
) {
    val settings by settingsStore.settings.collectAsStateWithLifecycle()
    val colors = LiquidTheme.colors
    val pagerState = rememberPagerState(
        initialPage = remember {
            initialPageOverride ?: resolveStartupPageIndex(settingsStore.settings.value.startupTab, settingsStore.settings.value.lastMainTab)
        },
        pageCount = { 5 },
    )
    remember {
        val target = initialPageOverride
        if (target != null && target in 0..4 && pagerState.currentPage != target) {
            pagerState.requestScrollToPage(target)
        }
        true
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage to pagerState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { (page, scrolling) ->
                if (!scrolling && page in 0..4) {
                    val key = listOf("home", "match", "data", "zone", "me")[page]
                    if (settingsStore.settings.value.lastMainTab != key) settingsStore.setLastMainTab(key)
                }
            }
    }
    val scope = rememberCoroutineScope()
    val chromeBackdrop = rememberLayerBackdrop()
    val homeListStates = remember { mutableStateMapOf<String, LazyListState>() }
    val zoneListState = rememberLazyListState()
    val matchListState = rememberLazyListState()
    val dataListState = rememberLazyListState()
    val meListState = rememberLazyListState()

    val homeVm: HomeViewModel = viewModel(factory = SimpleVmFactory { HomeViewModel(repo) })
    val zoneVm: ZoneViewModel = viewModel(factory = SimpleVmFactory { ZoneViewModel(repo) })
    val matchVm: MatchViewModel = viewModel(factory = SimpleVmFactory { MatchViewModel(repo) })
    val dataVm: LeagueDataViewModel = viewModel(key = "league_data_main", factory = SimpleVmFactory { LeagueDataViewModel(repo) })
    val tradeHubVm: TradeHubViewModel = viewModel(key = "trade_hub_shared", factory = SimpleVmFactory { TradeHubViewModel(repo) })
    val tradeHubUi by tradeHubVm.ui.collectAsStateWithLifecycle()
    val tradePreviewText: String? = remember(tradeHubUi.trades, tradeHubUi.shams, tradeHubUi.translations) {
        val top = TradeHubLogic.mergeSorted(tradeHubUi.trades + tradeHubUi.shams).firstOrNull()
        when {
            top == null -> null
            top.entryType == "shams" -> "Shams：" + (tradeHubUi.translations[top.id] ?: top.rawText).trim().take(40)
            else -> "交易达成：${top.teamACn}⇄${top.teamBCn}"
        }
    }
    val homeUi by homeVm.ui.collectAsStateWithLifecycle()
    val matchUi by matchVm.ui.collectAsStateWithLifecycle()
    val zoneUi by zoneVm.ui.collectAsStateWithLifecycle()
    val reportBase = remember(matchUi.allMatches, matchUi.selectedDay, matchUi.sportFilter, matchUi.filterTeamKeys, matchUi.leagueVisiblePaths, matchUi.showCbaMatches, matchUi.showOtherLeagueMatches) {
        MatchFilterLogic.filterMatches(matchUi.allMatches, matchUi.selectedDay, matchUi.sportFilter)
            .filter { MatchFilterLogic.matchesTeamFilter(it, matchUi.filterTeamKeys) }
            .filter { LeagueDisplayLogic.matchesLeagueDisplay(it, LeagueDisplayLogic.parseLeagueOrderAndVisible(matchUi.leagueVisiblePaths, LEAGUE_MAIN_PATHS), matchUi.showCbaMatches, matchUi.showOtherLeagueMatches) }
    }

    LaunchedEffect(settings.leagueVisiblePaths, dataVm.selectedLeague) {
        val visPaths = LeagueDisplayLogic.parseLeagueOrderAndVisible(settings.leagueVisiblePaths, LEAGUE_MAIN_PATHS)
        val curPath = LeagueTabs.getOrNull(dataVm.selectedLeague)?.second
        if (curPath != null && curPath !in visPaths && visPaths.isNotEmpty()) {
            val target = LeagueTabs.indexOfFirst { it.second == visPaths.first() }
            if (target >= 0) dataVm.selectLeague(target)
        }
    }

    val tabs = remember {
        listOf(
            BottomTabSpec("首页", AppIcons.Home),
            BottomTabSpec("比赛", AppIcons.Match),
            BottomTabSpec("数据", AppIcons.Data),
            BottomTabSpec("专区", AppIcons.Zone),
            BottomTabSpec("我的", AppIcons.Person),
        )
    }
    val pagerPosition: () -> Float = remember(pagerState) { { pagerState.currentPage + pagerState.currentPageOffsetFraction } }
    val bottomLensState = rememberLiquidLensBarState(
        selectedIndex = pagerState.currentPage,
        count = tabs.size,
        reduceMotion = settings.motionReduced,
        position = pagerPosition,
    )
    val externalPageTarget = externalPageRequest?.value
    SideEffect {
        if (externalPageTarget != null) {
            if (externalPageTarget in 0..4) {
                bottomLensState.cancelBridge()
                pagerState.requestScrollToPage(externalPageTarget)
            }
            externalPageRequest.value = null
        }
    }

    fun handleTabClick(index: Int) {
        if (index == pagerState.settledPage && !pagerState.isScrollInProgress) {
            if (index == 0) homeVm.selectChannel(homeUi.selectedIndex)
            return
        }
        when {
            settings.motionReduced -> {
                bottomLensState.cancelBridge()
                scope.launch { pagerState.scrollToPage(index) }
            }
            bottomLensState.bridgeSpec != null -> {
                bottomLensState.requestBridge(
                    from = bottomLensState.currentVisualPos(pagerPosition),
                    to = index.toFloat(),
                )
                scope.launch {
                    if (shouldAnimatePagerAdjacent(pagerState.currentPage, index)) {
                        pagerState.animateScrollToPage(index, animationSpec = tween<Float>(260, easing = FastOutSlowInEasing))
                    } else {
                        pagerState.scrollToPage(index)
                    }
                }
            }
            shouldAnimatePagerAdjacent(pagerState.currentPage, index) -> {
                scope.launch {
                    pagerState.animateScrollToPage(index, animationSpec = tween<Float>(260, easing = FastOutSlowInEasing))
                }
            }
            else -> {
                bottomLensState.requestBridge(
                    from = bottomLensState.currentVisualPos(pagerPosition),
                    to = index.toFloat(),
                )
                scope.launch { pagerState.scrollToPage(index) }
            }
        }
    }

    val context = LocalContext.current
    val cm = remember { context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager }
    var netOnline by remember { mutableStateOf(isNetValidated(cm)) }
    DisposableEffect(cm) {
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: android.net.Network) {
                netOnline = isNetValidated(cm)
            }

            override fun onLost(network: android.net.Network) {
                netOnline = isNetValidated(cm)
            }

            override fun onCapabilitiesChanged(network: android.net.Network, networkCapabilities: NetworkCapabilities) {
                netOnline = isNetValidated(cm)
            }
        }
        runCatching { cm.registerDefaultNetworkCallback(cb) }
        onDispose {
            runCatching { cm.unregisterNetworkCallback(cb) }
        }
    }
    val refreshCurrentMainTab: () -> Unit = {
        when (pagerState.currentPage) {
            0 -> homeVm.pullRefresh(homeUi.selectedIndex)
            1 -> matchVm.load(force = true)
            2 -> dataVm.refresh()
            3 -> zoneVm.load(true)
            else -> Unit
        }
    }
    var firstNetEffect by remember { mutableStateOf(true) }
    LaunchedEffect(netOnline) {
        if (firstNetEffect) {
            firstNetEffect = false
        } else if (netOnline) {
            refreshCurrentMainTab()
        }
    }
    val hasOfflineCache: Boolean = when (pagerState.currentPage) {
        0 -> {
            val chs = homeUi.visibleChannels.ifEmpty { AppRepository.HOME_CHANNELS }
            val curCh = chs.getOrElse(homeUi.selectedIndex) { chs.first() }
            val page = homeUi.pages[curCh.id]
            if (curCh.id == AppRepository.HOME_FOLLOW_CHANNEL_ID) page != null else (page?.items?.isNotEmpty() == true)
        }
        1 -> matchUi.allMatches.isNotEmpty()
        2 -> if (dataVm.selectedLeague == 0) {
            dataVm.nbaStandings.isNotEmpty() || dataVm.standingsDetailRows.isNotEmpty() || dataVm.athleteStats.isNotEmpty()
        } else {
            dataVm.soccerStandings.isNotEmpty()
        }
        3 -> zoneUi.categories.isNotEmpty()
        else -> false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgBase),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .layerBackdrop(chromeBackdrop)
                .background(colors.bgBase),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                when (page) {
                    0 -> {
                        val followedTeamNames = remember(settings.followedTeamsJson) {
                            decodeRecentEntries(settings.followedTeamsJson).map { it.name }.toSet()
                        }
                        val stripMatches = if (settings.homeFavSchedule && followedTeamNames.isNotEmpty()) {
                            selectFavStripMatchesByNames(matchUi.allMatches, followedTeamNames, System.currentTimeMillis(), 6)
                        } else emptyList()
                        HomeContent(
                            vm = homeVm,
                            listStates = homeListStates,
                            onOpenThread = onOpenThread,
                            motionReduced = settings.motionReduced,
                            favHeader = if (settings.homeFavSchedule && stripMatches.isNotEmpty()) {
                                {
                                    FavScheduleStrip(
                                        matches = stripMatches,
                                        espnMap = matchUi.espnMap,
                                        motionReduced = settings.motionReduced,
                                        onOpenMatch = onOpenMatch,
                                        onManageFilter = onOpenFollowHub,
                                    )
                                }
                            } else null,
                            blockedKeywords = decodeBlockedThreadKeywords(settings.blockedThreadKeywordsJson),
                            onOpenPlayer = onOpenPlayer,
                            onOpenFollowHub = onOpenFollowHub,
                            onOpenMatchDetail = { m -> onOpenMatch(MatchDetailRoute.from(m, matchUi.espnMap[m.matchId])) },
                            matchRouteFor = { m -> MatchDetailRoute.from(m, matchUi.espnMap[m.matchId]) },
                        )
                    }
                    1 -> MatchContent(
                        vm = matchVm,
                        onOpenMatch = onOpenMatch,
                        listState = matchListState,
                        onOpenData = { handleTabClick(2) },
                        motionReduced = settings.motionReduced,
                        onOpenFilter = onOpenMatchFilter,
                        onShareReport = onShareReport,
                    )
                    2 -> {
                        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                        Box(Modifier.fillMaxSize().background(colors.bgBase)) {
                            LeagueDataContent(
                                vm = dataVm,
                                listState = dataListState,
                                onOpenPlayer = onOpenPlayer,
                                onOpenTeam = onOpenTeam,
                                onOpenPlayoffSim = onOpenPlayoffSim,
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = statusTop + 120.dp,
                                    bottom = navBottom + 96.dp,
                                ),
                            )
                        }
                    }
                    3 -> ZoneContent(
                        vm = zoneVm,
                        onOpenBoard = onOpenBoard,
                        listState = zoneListState,
                        onOpenTradeHub = onOpenTradeHub,
                        tradePreviewText = tradePreviewText,
                        onOpenInjuriesHub = onOpenInjuriesHub,
                    )
                    4 -> MeContent(
                        onOpenAppearance = onOpenAppearance,
                        onOpenAbout = onOpenAbout,
                        listState = meListState,
                        onOpenUsagePrefs = onOpenUsagePrefs,
                        onOpenTeamRoute = onOpenTeamRoute,
                        onOpenPlayerId = onOpenPlayer,
                        settingsStore = settingsStore,
                        onOpenMatchFilter = onOpenMatchFilter,
                        onOpenFollowHub = onOpenFollowHub,
                        onOpenRecentHistory = onOpenRecentHistory,
                        onOpenSavedThreads = onOpenSavedThreads,
                        savedThreadsStore = repo.savedThreadsStore,
                        onOpenLeagueDisplay = onOpenLeagueDisplay,
                        onOpenReminders = onOpenReminders,
                        onOpenRemindLead = onOpenRemindLead,
                        onOpenHomeChannels = onOpenHomeChannels,
                        onOpenDataCleanup = onOpenDataCleanup,
                        onOpenResultReminders = onOpenResultReminders,
                        onOpenReminderHub = onOpenReminderHub,
                        onOpenBackupRestore = onOpenBackupRestore,
                    )
                }
            }
        }

        BottomSoftScrim(
            solidAboveNavBar = 14.dp,
            fadeHeight = 44.dp,
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        MainHeadersPagerOverlay(
            pagerState = pagerState,
            modifier = Modifier.align(Alignment.TopCenter),
        ) { page ->
            when (page) {
                0 -> UnifiedTopChrome(
                    backdrop = chromeBackdrop,
                    solidBelowStatusBar = 104.dp,
                    fadeBelowStatusBar = 120.dp,
                ) { topBarBackdrop ->
                    HomeTopChrome(
                        selectedIndex = homeUi.selectedIndex,
                        onChannelSelected = { homeVm.selectChannel(it) },
                        onOpenSearch = onOpenSearch,
                        chromeBackdrop = topBarBackdrop,
                        reduceMotion = settings.motionReduced,
                        channelLabels = homeUi.visibleChannels.ifEmpty { AppRepository.HOME_CHANNELS }.map { it.label },
                        onOpenTradeHub = onOpenTradeHub,
                    )
                }
                1 -> UnifiedTopChrome(
                    backdrop = chromeBackdrop,
                    solidBelowStatusBar = 104.dp,
                    fadeBelowStatusBar = 120.dp,
                ) { topBarBackdrop ->
                    MatchTopChrome(
                        onOpenFilter = onOpenMatchFilter,
                        chromeBackdrop = topBarBackdrop,
                        filterActive = matchUi.filterTeamKeys.isNotEmpty(),
                        selectedDay = matchUi.selectedDay,
                        onSelectDay = { matchVm.selectDay(it) },
                        motionReduced = settings.motionReduced,
                        onShareReport = {
                            if (reportBase.isEmpty()) LiquidToastBus.show("当日暂无比赛可生成战报")
                            else onShareReport(matchUi.selectedDay, reportBase.joinToString(",") { it.matchId })
                        },
                    )
                }
                2 -> UnifiedTopChrome(
                    backdrop = chromeBackdrop,
                    solidBelowStatusBar = 104.dp,
                    fadeBelowStatusBar = 120.dp,
                ) { topBarBackdrop ->
                    DataTopChrome(
                        selectedLeague = dataVm.selectedLeague,
                        onSelectLeague = { dataVm.selectLeague(it) },
                        onRefresh = { dataVm.refresh() },
                        chromeBackdrop = topBarBackdrop,
                        visiblePaths = LeagueDisplayLogic.parseLeagueOrderAndVisible(settings.leagueVisiblePaths, LEAGUE_MAIN_PATHS),
                    )
                }
                3 -> UnifiedTopChrome(
                    backdrop = chromeBackdrop,
                    solidBelowStatusBar = 56.dp,
                    fadeBelowStatusBar = 76.dp,
                ) {
                    ZoneTopChrome()
                }
                4 -> UnifiedTopChrome(
                    backdrop = chromeBackdrop,
                    solidBelowStatusBar = 56.dp,
                    fadeBelowStatusBar = 76.dp,
                ) {
                    MeTopChrome()
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = liquidBottomBarBottomPadding()),
        ) {
            GlassBottomBar(
                selectedIndex = pagerState.currentPage,
                onSelected = { handleTabClick(it) },
                tabs = tabs,
                backdrop = chromeBackdrop,
                reduceMotion = settings.motionReduced,
                position = pagerPosition,
                lensState = bottomLensState,
            )
        }

        val msg = OfflineBannerLogic.offlineBannerMessage(netOnline, hasOfflineCache, repo.lastNetSuccessAtMs)
        var displayMsg by remember { mutableStateOf("") }
        SideEffect { if (msg.isNotEmpty()) displayMsg = msg }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = liquidBottomBarBottomPadding() + 62.dp + 10.dp),
        ) {
            AnimatedVisibility(
                visible = msg.isNotEmpty(),
                enter = if (settings.motionReduced) EnterTransition.None else fadeIn(tween(180)),
                exit = if (settings.motionReduced) ExitTransition.None else fadeOut(tween(150)),
            ) {
                Box(modifier = Modifier.heightIn(min = 44.dp), contentAlignment = Alignment.Center) {
                    Row(
                        modifier = Modifier
                            .height(34.dp)
                            .solidGlassButton(Capsule())
                            .padding(start = 12.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.size(8.dp).background(colors.accentText, CircleShape))
                        Spacer(Modifier.width(6.dp))
                        BasicText(
                            displayMsg,
                            style = TextStyle(
                                color = colors.text1,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.sp,
                                lineHeightStyle = LiquidLineHeightStyle,
                            ),
                            maxLines = 1,
                            softWrap = false,
                        )
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .width(0.5.dp)
                                .height(16.dp)
                                .background(colors.hairline),
                        )
                        Box(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .liquidButtonPress {
                                    if (!isNetValidated(cm)) LiquidToastBus.show("仍处于离线状态，请检查网络连接")
                                    refreshCurrentMainTab()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText(
                                "重试",
                                style = TextStyle(
                                    color = colors.accentText,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.sp,
                                    lineHeightStyle = LiquidLineHeightStyle,
                                ),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun isNetValidated(cm: ConnectivityManager): Boolean =
    cm.getNetworkCapabilities(cm.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true

@Composable
private fun FavScheduleStrip(
    matches: List<MatchItem>,
    espnMap: Map<String, com.yiyu.app.data.MatchEspnOverlay>,
    motionReduced: Boolean,
    onOpenMatch: (MatchDetailRoute) -> Unit,
    onManageFilter: () -> Unit,
) {
    val colors = LiquidTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().height(36.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = "关注球队赛程",
                style = TextStyle(color = colors.text2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                maxLines = 1,
            )
            Box(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .widthIn(min = 44.dp)
                    .liquidButtonPress(onClick = onManageFilter)
                    .padding(start = 10.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                BasicText(
                    text = "编辑关注",
                    style = TextStyle(color = colors.accentText, fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            matches.forEach { m ->
                val mRoute = MatchDetailRoute.from(m, espnMap[m.matchId])
                val cardSourceColor = run {
                    val l1 = colors.l1Bg
                    val bg = colors.bgBase
                    val a = l1.alpha.coerceIn(0f, 1f)
                    Color(
                        red = l1.red * a + bg.red * (1f - a),
                        green = l1.green * a + bg.green * (1f - a),
                        blue = l1.blue * a + bg.blue * (1f - a),
                        alpha = 1f,
                    )
                }
                Column(
                    modifier = Modifier
                        .width(174.dp)
                        .pressScaleFeedback(targetScale = 0.98f, enabled = !motionReduced)
                        .navTransitionSource(
                            route = mRoute,
                            cornerRadius = 20.dp,
                            containerColor = cardSourceColor,
                            sourceKey = "home_fav_match_${m.matchId}",
                        )
                        .glassCard(20.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = { onOpenMatch(mRoute) },
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            MatchTeamBadge(logoUrl = m.home.logoUrl, teamName = m.home.name, size = 20.dp)
                            Spacer(Modifier.width(4.dp))
                            BasicText(
                                text = m.home.name,
                                style = TextStyle(color = colors.text1, fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                            BasicText(
                                text = m.away.name,
                                style = TextStyle(color = colors.text1, fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.width(4.dp))
                            MatchTeamBadge(logoUrl = m.away.logoUrl, teamName = m.away.name, size = 20.dp)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val nowMs = System.currentTimeMillis()
                        val dayLabel = com.yiyu.app.data.MatchFilterLogic.formatMatchDayLabel(m.startTimeMs, nowMs)
                        val hm = formatClockHm(m.startTimeMs)
                        val started = (m.status == MatchStatus.LIVE || m.status == MatchStatus.FINISHED) &&
                            m.home.score != null && m.away.score != null
                        val scoreOrTime = if (started) "${m.home.score}:${m.away.score}" else hm
                        Column {
                            ColoredScoreText(
                                text = scoreOrTime,
                                color = colors.text1,
                                mutedColor = colors.text2,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.Bold,
                                enabled = started,
                            )
                            Spacer(Modifier.height(2.dp))
                            if (dayLabel.isNotBlank()) {
                                BasicText(
                                    text = dayLabel,
                                    style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                        val statusLabel = com.yiyu.app.data.EspnMatchMapping.unifiedStatusLabel(m.status, m.statusDesc, m.liveStageText)
                        BasicText(
                            text = statusLabel,
                            style = TextStyle(color = if (m.status == MatchStatus.LIVE) colors.accentText else colors.text3, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MainHeadersPagerOverlay(
    pagerState: PagerState,
    modifier: Modifier = Modifier,
    pageContent: @Composable (Int) -> Unit,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds(),
    ) {
        val wPx = constraints.maxWidth.toFloat()
        for (index in 0 until pagerState.pageCount) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset {
                        val pos = pagerState.currentPage + pagerState.currentPageOffsetFraction
                        IntOffset(x = ((index - pos) * wPx).roundToInt(), y = 0)
                    },
            ) {
                Box(Modifier.fillMaxWidth()) {
                    pageContent(index)
                }
            }
        }
    }
}
