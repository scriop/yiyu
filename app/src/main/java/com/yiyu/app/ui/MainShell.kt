package com.yiyu.app.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.yiyu.app.data.AppRepository
import com.yiyu.app.data.LeagueStandingRow
import com.yiyu.app.data.SettingsStore
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.liquidglass.BottomSoftScrim
import com.yiyu.app.ui.liquidglass.BottomTabSpec
import com.yiyu.app.ui.liquidglass.GlassBottomBar
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.MainTabHeaderBar
import com.yiyu.app.ui.liquidglass.TopBarIconButton
import com.yiyu.app.ui.liquidglass.UnifiedTopChrome
import com.yiyu.app.ui.liquidglass.currentVisualPos
import com.yiyu.app.ui.liquidglass.liquidBottomBarBottomPadding
import com.yiyu.app.ui.liquidglass.rememberLiquidLensBarState
import com.yiyu.app.ui.liquidglass.shouldAnimatePagerAdjacent
import com.yiyu.app.ui.navigation.MatchDetailRoute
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
import com.yiyu.app.ui.state.MatchViewModel
import com.yiyu.app.ui.state.SimpleVmFactory
import com.yiyu.app.ui.state.ZoneViewModel
import kotlinx.coroutines.launch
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
) {
    val settings by settingsStore.settings.collectAsStateWithLifecycle()
    val colors = LiquidTheme.colors
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 5 })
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
    val homeUi by homeVm.ui.collectAsStateWithLifecycle()
    val matchUi by matchVm.ui.collectAsStateWithLifecycle()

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
                    0 -> HomeContent(
                        vm = homeVm,
                        listStates = homeListStates,
                        onOpenThread = onOpenThread,
                        motionReduced = settings.motionReduced,
                    )
                    1 -> MatchContent(
                        vm = matchVm,
                        onOpenMatch = onOpenMatch,
                        listState = matchListState,
                        onOpenData = { handleTabClick(2) },
                        festivalEnabled = settings.festivalCards,
                        motionReduced = settings.motionReduced,
                        onOpenFilter = onOpenMatchFilter,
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
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = statusTop + 76.dp,
                                    bottom = navBottom + 96.dp,
                                ),
                            )
                        }
                    }
                    3 -> ZoneContent(
                        vm = zoneVm,
                        onOpenBoard = onOpenBoard,
                        listState = zoneListState,
                    )
                    4 -> MeContent(
                        onOpenAppearance = onOpenAppearance,
                        onOpenAbout = onOpenAbout,
                        listState = meListState,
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
                    )
                }
                1 -> UnifiedTopChrome(
                    backdrop = chromeBackdrop,
                    solidBelowStatusBar = 104.dp,
                    fadeBelowStatusBar = 120.dp,
                ) { topBarBackdrop ->
                    MatchTopChrome(
                        onOpenFilter = onOpenMatchFilter,
                        onOpenData = { handleTabClick(2) },
                        chromeBackdrop = topBarBackdrop,
                        filterActive = matchUi.filterTeamKeys.isNotEmpty(),
                        selectedDay = matchUi.selectedDay,
                        onSelectDay = { matchVm.selectDay(it) },
                        motionReduced = settings.motionReduced,
                    )
                }
                2 -> UnifiedTopChrome(
                    backdrop = chromeBackdrop,
                    solidBelowStatusBar = 56.dp,
                    fadeBelowStatusBar = 76.dp,
                ) { topBarBackdrop ->
                    MainTabHeaderBar(
                        title = "数据",
                        modifier = Modifier.padding(bottom = 10.dp),
                        action = {
                            TopBarIconButton(
                                iconPath = AppIcons.Refresh,
                                contentDescription = "刷新数据",
                                onClick = { dataVm.refresh() },
                                backdrop = topBarBackdrop,
                            )
                        },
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
