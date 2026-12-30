package com.yiyu.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.drop
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.shapes.Capsule
import com.yiyu.app.data.FestivalCalendar
import com.yiyu.app.data.FestivalTheme
import com.yiyu.app.data.LeagueDisplayLogic
import com.yiyu.app.data.LEAGUE_MAIN_PATHS
import com.yiyu.app.data.MatchFilterLogic
import com.yiyu.app.data.MatchSportFilter
import com.yiyu.app.data.MatchStatus
import com.yiyu.app.ui.components.AccentTextButton
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.ErrorRetryCard
import com.yiyu.app.ui.components.LiquidToastBus
import com.yiyu.app.ui.components.MatchHorizontalCard
import com.yiyu.app.ui.components.MatchSkeletonCard
import com.yiyu.app.ui.components.formatClockHm
import com.yiyu.app.ui.components.liquidButtonPress
import com.yiyu.app.ui.components.liquidRowPress
import com.yiyu.app.ui.liquidglass.scheme1Thumb
import com.yiyu.app.ui.liquidglass.scheme1TrackCapsule
import com.yiyu.app.ui.liquidglass.solidGlassButton
import com.yiyu.app.ui.components.pressScaleFeedback
import com.yiyu.app.ui.components.pullToRefresh
import com.yiyu.app.ui.liquidglass.MainTabHeaderBar
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.TopBarIconButton
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.liquidglass.glassCapsule
import com.yiyu.app.ui.navigation.MatchDetailRoute
import com.yiyu.app.ui.state.MatchViewModel
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun MatchContent(
    vm: MatchViewModel,
    onOpenMatch: (MatchDetailRoute) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    onOpenData: () -> Unit = {},
    festivalEnabled: Boolean = true,
    motionReduced: Boolean = false,
    onOpenFilter: () -> Unit = {},
    onShareReport: (String, String) -> Unit = { _, _ -> },
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val colors = LiquidTheme.colors
    val todayStr = remember { MatchFilterLogic.formatBjDay(System.currentTimeMillis()) }

    val preLeagueVisible = remember(ui.allMatches, ui.selectedDay, ui.sportFilter, ui.filterTeamKeys) {
        MatchFilterLogic.filterMatches(ui.allMatches, ui.selectedDay, ui.sportFilter)
            .filter { MatchFilterLogic.matchesTeamFilter(it, ui.filterTeamKeys) }
    }
    val baseVisible = remember(preLeagueVisible, ui.leagueVisiblePaths, ui.showCbaMatches, ui.showOtherLeagueMatches) {
        preLeagueVisible.filter {
            LeagueDisplayLogic.matchesLeagueDisplay(
                it,
                LeagueDisplayLogic.parseLeagueOrderAndVisible(ui.leagueVisiblePaths, LEAGUE_MAIN_PATHS),
                ui.showCbaMatches,
                ui.showOtherLeagueMatches,
            )
        }
    }
    val visible = remember(baseVisible, ui.hideFinishedMatches) {
        MatchFilterLogic.filterFinishedMatches(baseVisible, ui.hideFinishedMatches)
    }
    val groups = remember(visible) {
        visible.groupBy { it.leagueIntro.ifBlank { it.leagueName.ifBlank { "其他赛事" } } }
    }
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    LaunchedEffect(listState) {
        snapshotFlow { ui.selectedDay to ui.sportFilter }.drop(1).collect {
            listState.scrollToItem(0)
        }
    }
    var beijingTodayKey by remember { mutableStateOf(FestivalCalendar.beijingDateKey(System.currentTimeMillis())) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME || event == Lifecycle.Event.ON_START) {
                beijingTodayKey = FestivalCalendar.beijingDateKey(System.currentTimeMillis())
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            val k = FestivalCalendar.beijingDateKey(System.currentTimeMillis())
            if (k != beijingTodayKey) beijingTodayKey = k
        }
    }
    LaunchedEffect(ui.selectedDay) {
        beijingTodayKey = FestivalCalendar.beijingDateKey(System.currentTimeMillis())
    }
    val activeFestivalTheme: FestivalTheme? = remember(festivalEnabled, beijingTodayKey) {
        if (festivalEnabled) FestivalCalendar.themeForDay(beijingTodayKey) else null
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .pullToRefresh(
                isRefreshing = ui.refreshing,
                onRefresh = {
                    beijingTodayKey = FestivalCalendar.beijingDateKey(System.currentTimeMillis())
                    vm.load(force = true)
                },
                indicatorTopPadding = statusTop + 110.dp,
            ),
        overscrollEffect = null,
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = statusTop + 120.dp,
            bottom = navBottom + 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "match_sport_chips", contentType = "sport_chips") {
            MatchSportChips(
                sportFilter = ui.sportFilter,
                onSelectSport = { vm.setSportFilter(it) },
                motionReduced = motionReduced,
                hideFinished = ui.hideFinishedMatches,
                onToggleHideFinished = {
                    val next = !ui.hideFinishedMatches
                    vm.setHideFinishedMatches(next)
                    if (next) {
                        val hid = baseVisible.count { it.status == MatchStatus.FINISHED }
                        if (hid > 0) LiquidToastBus.show("已隐藏 $hid 场完赛")
                    }
                },
            )
        }
        if (ui.filterTeamKeys.isNotEmpty() || (ui.teamFilterPaused && ui.savedTeamFilterCount > 0)) {
            item(key = "match_team_filter_banner", contentType = "filter_banner") {
                val paused = ui.teamFilterPaused && ui.savedTeamFilterCount > 0
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassCard(20.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .liquidRowPress(shape = RoundedCornerShape(10.dp), role = Role.Button, onClick = onOpenFilter)
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(Modifier.size(6.dp).background(if (paused) colors.text3 else colors.accent, RoundedCornerShape(percent = 50)))
                            Column(modifier = Modifier.weight(1f)) {
                                BasicText(
                                    text = if (paused) "球队筛选已暂停（保留 ${ui.savedTeamFilterCount} 支）" else "已筛选 ${ui.filterTeamKeys.size} 支球队 · 点此调整",
                                    style = TextStyle(color = colors.text2, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    softWrap = false,
                                )
                                if (paused) {
                                    Spacer(Modifier.height(2.dp))
                                    BasicText(
                                        text = "显示全部赛程",
                                        style = TextStyle(color = colors.text3, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .widthIn(min = 44.dp)
                                .liquidButtonPress {
                                    if (paused) vm.resumeTeamFilter() else vm.pauseTeamFilter()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .height(30.dp)
                                    .solidGlassButton(Capsule())
                                    .padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText(
                                    text = if (paused) "恢复筛选" else "暂停",
                                    style = TextStyle(color = colors.accentText, fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .widthIn(min = 44.dp)
                                .liquidButtonPress(onClick = { vm.clearTeamFilter() }),
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText(
                                text = "清除",
                                style = TextStyle(color = colors.text2, fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }

        when {
            ui.loading && ui.allMatches.isEmpty() -> {
                item(key = "m_sec_loading", contentType = "label") {
                    BasicText(
                        "正在加载赛程…",
                        style = TextStyle(color = colors.text2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
                items(count = 3, key = { "m_skel_$it" }, contentType = { "skeleton" }) {
                    MatchSkeletonCard()
                }
            }
            ui.error != null && ui.allMatches.isEmpty() -> {
                item(key = "m_err", contentType = "error") {
                    ErrorRetryCard(message = ui.error!!, onRetry = { vm.load(force = true) })
                }
            }
            visible.isEmpty() -> {
                item(key = "m_empty", contentType = "empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassCard(20.dp)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (ui.hideFinishedMatches && baseVisible.isNotEmpty()) {
                            BasicText(
                                text = "当日比赛均已完赛",
                                style = TextStyle(color = colors.text2, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                            )
                            Spacer(Modifier.height(6.dp))
                            BasicText(
                                text = "已开启「隐藏已完赛」过滤",
                                style = TextStyle(color = colors.text3, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                            )
                            Spacer(Modifier.height(14.dp))
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .pressScaleFeedback(targetScale = 0.90f, enabled = !motionReduced)
                                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) { vm.setHideFinishedMatches(false) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .height(34.dp)
                                        .solidGlassButton(RoundedCornerShape(percent = 50))
                                        .padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText(
                                        text = "显示已完赛",
                                        style = TextStyle(color = colors.accentText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        } else if (preLeagueVisible.isNotEmpty() && baseVisible.isEmpty()) {
                            BasicText(
                                text = "当前联赛显示设置下暂无比赛",
                                style = TextStyle(color = colors.text2, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                            )
                            Spacer(Modifier.height(14.dp))
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .pressScaleFeedback(targetScale = 0.90f, enabled = !motionReduced)
                                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) { vm.resetLeagueDisplay() },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .height(34.dp)
                                        .solidGlassButton(RoundedCornerShape(percent = 50))
                                        .padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText(
                                        text = "恢复全部联赛",
                                        style = TextStyle(color = colors.accentText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        } else {
                            val nearest = MatchFilterLogic.nearestDayWithMatches(ui.allMatches, ui.sportFilter, ui.selectedDay)
                            BasicText(
                                text = if (ui.filterTeamKeys.isNotEmpty()) "所选日期没有符合已选球队筛选的比赛" else "所选日期暂无${ui.sportFilter.label}赛程",
                                style = TextStyle(color = colors.text2, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                            )
                            if (ui.filterTeamKeys.isNotEmpty()) {
                                Spacer(Modifier.height(12.dp))
                                AccentTextButton(text = "清除球队筛选", onClick = { vm.clearTeamFilter() })
                                Spacer(Modifier.height(6.dp))
                                BasicText(
                                    text = "调整筛选球队",
                                    style = TextStyle(color = colors.text2, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                    modifier = Modifier.heightIn(min = 44.dp).widthIn(min = 44.dp).liquidButtonPress(onClick = onOpenFilter).padding(horizontal = 8.dp),
                                )
                            } else if (nearest != null && nearest != ui.selectedDay) {
                                Spacer(Modifier.height(14.dp))
                                AccentTextButton(text = "查看 $nearest 的赛程", onClick = { vm.selectDay(nearest) })
                            }
                        }
                    }
                }
            }
            else -> {
                for ((league, list) in groups) {
                    item(key = "grp_${league}", contentType = "group_cap") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 4.dp, end = 4.dp, top = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                BasicText(
                                    text = league,
                                    modifier = Modifier.weight(1f, fill = false),
                                    style = TextStyle(color = colors.text2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                )
                                if (activeFestivalTheme != null) {
                                    com.yiyu.app.ui.festival.FestivalGroupChip(theme = activeFestivalTheme)
                                }
                            }
                            BasicText(
                                text = "${list.size} 场",
                                style = TextStyle(color = colors.text3, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                maxLines = 1,
                            )
                        }
                    }
                    items(items = list, key = { it.matchId }, contentType = { "match_card" }) { m ->
                        MatchHorizontalCard(
                            match = m,
                            espn = ui.espnMap[m.matchId],
                            timeText = formatClockHm(m.startTimeMs),
                            onClick = { onOpenMatch(MatchDetailRoute.from(m, ui.espnMap[m.matchId])) },
                            festivalEnabled = festivalEnabled,
                            festivalTheme = activeFestivalTheme,
                            motionReduced = motionReduced,
                            probDone = m.matchId in ui.probDoneIds,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MatchTopChrome(
    onOpenFilter: () -> Unit,
    chromeBackdrop: com.kyant.backdrop.Backdrop?,
    filterActive: Boolean = false,
    selectedDay: String = "",
    onSelectDay: (String) -> Unit = {},
    motionReduced: Boolean = false,
    onShareReport: () -> Unit = {},
) {
    val colors = LiquidTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        MainTabHeaderBar(
            title = "比赛",
            action = {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TopBarIconButton(
                        iconPath = AppIcons.Share,
                        contentDescription = "分享战报",
                        onClick = onShareReport,
                        backdrop = chromeBackdrop,
                    )
                    Box {
                        TopBarIconButton(
                            iconPath = AppIcons.Filter,
                            contentDescription = "筛选球队",
                            onClick = onOpenFilter,
                            backdrop = chromeBackdrop,
                        )
                        if (filterActive) {
                            Box(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 3.dp, end = 3.dp)
                                    .size(10.dp)
                                    .background(colors.bgBase, androidx.compose.foundation.shape.CircleShape)
                                    .padding(2.dp)
                                    .background(colors.accent, androidx.compose.foundation.shape.CircleShape),
                            )
                        }
                    }
                }
            },
        )
        Spacer(Modifier.height(4.dp))
        MatchDateStrip(
            selectedDay = selectedDay,
            onSelectDay = onSelectDay,
            modifier = Modifier.padding(horizontal = 16.dp),
            motionReduced = motionReduced,
            backdrop = chromeBackdrop,
        )
    }
}

@Composable
private fun MatchDateStrip(
    selectedDay: String,
    onSelectDay: (String) -> Unit,
    modifier: Modifier = Modifier,
    motionReduced: Boolean = false,
    backdrop: com.kyant.backdrop.Backdrop? = null,
) {
    val colors = LiquidTheme.colors
    var todayStr by remember { mutableStateOf(MatchFilterLogic.formatBjDay(System.currentTimeMillis())) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            val k = MatchFilterLogic.formatBjDay(System.currentTimeMillis())
            if (k != todayStr) todayStr = k
        }
    }
    val days = remember(todayStr) { MatchFilterLogic.dateStripAround(todayStr, radiusDays = 14) }
    val visibleCount = 7
    val maxStart = (days.size - visibleCount).coerceAtLeast(0)
    var windowStart by remember(todayStr, days) {
        val idx = days.indexOfFirst { it.dateStr == selectedDay }.takeIf { it >= 0 }
            ?: days.indexOfFirst { it.dateStr == todayStr }.coerceAtLeast(0)
        mutableIntStateOf((idx - 3).coerceIn(0, maxStart))
    }

    LaunchedEffect(selectedDay, days) {
        val idx = days.indexOfFirst { d -> d.dateStr == selectedDay }
        if (idx >= 0 && idx !in windowStart until (windowStart + visibleCount)) {
            windowStart = (idx - 3).coerceIn(0, maxStart)
        }
    }

    val chipSpacing = 4.dp
    val todayIdx = days.indexOfFirst { it.dateStr == todayStr }
    val todayInWindow = todayIdx in windowStart until (windowStart + visibleCount)
    val showBackToToday = selectedDay != todayStr || !todayInWindow
    val visibleDays = days.subList(windowStart, (windowStart + visibleCount).coerceAtMost(days.size))

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.foundation.layout.BoxWithConstraints(
            modifier = Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(22.dp)),
        ) {
            val density = LocalDensity.current
            val contentW = maxWidth - 6.dp
            // 常态切换区间内的宽度落在 22..48dp 线性段内，不触发 cap 拐点跳变
            val chipWidth = ((contentW - chipSpacing * (visibleCount - 1)) / visibleCount).coerceIn(22.dp, 48.dp)
            val thresholdPx = 36.dp
            val rowInnerContentW = chipWidth * visibleCount + chipSpacing * (visibleCount - 1)
            val centerGap = ((contentW - rowInnerContentW) / 2).coerceAtLeast(0.dp)
            val baseXPx = with(density) { (3.dp + centerGap).toPx() }
            val stridePx = with(density) { (chipWidth + chipSpacing).toPx() }
            var dragPx by remember { mutableFloatStateOf(0f) }
            val scope = rememberCoroutineScope()
            var settleJob by remember { mutableStateOf<Job?>(null) }
            val curWindowStart by rememberUpdatedState(windowStart)
            val curMaxStart by rememberUpdatedState(maxStart)
            val curStridePx by rememberUpdatedState(stridePx)
            val curMotionReduced by rememberUpdatedState(motionReduced)
            val slotIdx = visibleDays.indexOfFirst { it.dateStr == selectedDay }
            val posAnim = remember { Animatable(slotIdx.coerceAtLeast(0).toFloat(), Float.VectorConverter) }
            LaunchedEffect(slotIdx, windowStart, motionReduced) {
                if (slotIdx < 0) return@LaunchedEffect
                if (motionReduced) posAnim.snapTo(slotIdx.toFloat())
                else posAnim.animateTo(slotIdx.toFloat(), tween(260, easing = FastOutSlowInEasing))
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .scheme1TrackCapsule(colors.isDark),
            )
            if (slotIdx >= 0) {
                Box(
                    Modifier
                        .align(Alignment.CenterStart)
                        .offset {
                            IntOffset((baseXPx + posAnim.value * stridePx).roundToInt() + dragPx.roundToInt(), 0)
                        }
                        .width(chipWidth)
                        .height(38.dp)
                        .scheme1Thumb(RoundedCornerShape(17.dp), colors.isDark, shadowDp = 2.dp),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .offset { IntOffset(dragPx.roundToInt(), 0) }
                    .padding(horizontal = 3.dp)
                    .pointerInput(days.size) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                settleJob?.cancel()
                                dragPx = 0f
                            },
                            onDragCancel = {
                                settleJob?.cancel()
                                settleJob = scope.launch {
                                    animate(initialValue = dragPx, targetValue = 0f, animationSpec = tween(durationMillis = if (curMotionReduced) 0 else 160, easing = FastOutSlowInEasing)) { value, _ -> dragPx = value }
                                    dragPx = 0f
                                }
                            },
                            onDragEnd = {
                                val shouldTurn = abs(dragPx) >= thresholdPx.toPx()
                                val cur = curWindowStart
                                val next = if (shouldTurn) {
                                    MatchFilterLogic.dateWindowStartAfterSwipe(cur, days.size, forward = dragPx < 0f, step = 3, windowSize = visibleCount)
                                } else cur
                                if (next != cur) {
                                    val deltaSlots = next - cur
                                    windowStart = next
                                    dragPx = dragPx + deltaSlots * curStridePx
                                    settleJob = scope.launch {
                                        animate(initialValue = dragPx, targetValue = 0f, animationSpec = tween(durationMillis = if (curMotionReduced) 0 else 220, easing = FastOutSlowInEasing)) { value, _ -> dragPx = value }
                                        dragPx = 0f
                                    }
                                } else {
                                    settleJob = scope.launch {
                                        animate(initialValue = dragPx, targetValue = 0f, animationSpec = tween(durationMillis = if (curMotionReduced) 0 else 180, easing = FastOutSlowInEasing)) { value, _ -> dragPx = value }
                                        dragPx = 0f
                                    }
                                }
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                val edge = (curWindowStart <= 0 && dragPx + dragAmount > 0f) || (curWindowStart >= curMaxStart && dragPx + dragAmount < 0f)
                                val eff = if (edge) dragAmount * 0.25f else dragAmount
                                dragPx = (dragPx + eff).coerceIn(-curStridePx * 3f, curStridePx * 3f)
                            },
                        )
                    },
                horizontalArrangement = Arrangement.spacedBy(chipSpacing, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (d in visibleDays) {
                    val active = d.dateStr == selectedDay
                    Column(
                        modifier = Modifier
                            .width(chipWidth)
                            .height(38.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .background(Color.Transparent)
                            .clickable(
                                interactionSource = null,
                                indication = null,
                                role = Role.Tab,
                                onClick = { onSelectDay(d.dateStr) },
                            ),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        BasicText(
                            text = d.dowLabel,
                            style = TextStyle(
                                color = if (active) colors.accentText else colors.text2,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                lineHeight = 12.sp,
                                letterSpacing = 0.sp,
                                lineHeightStyle = LiquidLineHeightStyle,
                            ),
                            maxLines = 1,
                        )
                        BasicText(
                            text = d.dayNum.toString(),
                            style = TextStyle(
                                color = if (active) colors.accentText else colors.text1,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                                lineHeight = 16.sp,
                                letterSpacing = 0.sp,
                                lineHeightStyle = LiquidLineHeightStyle,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = showBackToToday,
            enter = fadeIn(animationSpec = tween(180, easing = FastOutSlowInEasing)),
            exit = fadeOut(animationSpec = tween(150, easing = LinearEasing)),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // 间距放在内容内部，随按钮一起淡入淡出
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .height(44.dp)
                        .pressScaleFeedback(targetScale = 0.94f, enabled = !motionReduced)
                        .solidGlassButton(RoundedCornerShape(20.dp))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = {
                            onSelectDay(todayStr)
                            val idx = days.indexOfFirst { d -> d.dateStr == todayStr }
                            if (idx >= 0) windowStart = (idx - 3).coerceIn(0, maxStart)
                        })
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = "回到今日",
                        style = TextStyle(
                            color = colors.accentText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 16.sp,
                            letterSpacing = 0.sp,
                            lineHeightStyle = LiquidLineHeightStyle,
                        ),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun MatchSportChips(
    sportFilter: MatchSportFilter,
    onSelectSport: (MatchSportFilter) -> Unit,
    motionReduced: Boolean = false,
    hideFinished: Boolean = false,
    onToggleHideFinished: () -> Unit = {},
) {
    val colors = LiquidTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (f in MatchSportFilter.entries) {
            val active = f == sportFilter
            Box(
                modifier = Modifier
                    .pressScaleFeedback(targetScale = 0.90f, enabled = !motionReduced)
                    .then(
                        if (active) Modifier.solidGlassButton(RoundedCornerShape(percent = 50))
                        else Modifier.glassCapsule(backdrop = null, surfaceAlphaBoost = 0.18f)
                    )
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = { onSelectSport(f) })
                    .height(34.dp)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = f.label,
                    style = TextStyle(
                        color = if (active) colors.accentText else colors.text1,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 18.sp,
                        letterSpacing = 0.sp,
                        lineHeightStyle = LiquidLineHeightStyle,
                    ),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .heightIn(min = 44.dp)
                .pressScaleFeedback(targetScale = 0.90f, enabled = !motionReduced)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onToggleHideFinished),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .height(30.dp)
                    .then(
                        if (hideFinished) Modifier.solidGlassButton(RoundedCornerShape(15.dp))
                        else Modifier.glassCapsule(backdrop = null),
                    )
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = "隐藏已完赛",
                    style = TextStyle(
                        color = if (hideFinished) colors.accentText else colors.text1,
                        fontSize = 12.sp,
                        fontWeight = if (hideFinished) FontWeight.SemiBold else FontWeight.Medium,
                        lineHeight = 16.sp,
                        letterSpacing = 0.sp,
                        lineHeightStyle = LiquidLineHeightStyle,
                    ),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}
