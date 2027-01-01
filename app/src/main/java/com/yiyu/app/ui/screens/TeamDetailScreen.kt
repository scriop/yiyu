package com.yiyu.app.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.yiyu.app.data.EspnEvent
import com.yiyu.app.data.EspnMatchMapping
import com.yiyu.app.data.NbaTeamHistoryFacts
import com.yiyu.app.data.SettingsStore
import com.yiyu.app.data.SkeletonMetrics
import com.yiyu.app.data.TeamDetailLogic
import com.yiyu.app.data.TeamNewsLogic
import com.yiyu.app.data.decodeRecentEntries
import com.yiyu.app.poster.TeamSeasonPosterDrawSpec
import com.yiyu.app.poster.buildTeamLastFiveDetail
import com.yiyu.app.poster.buildTeamPosterLeaders
import com.yiyu.app.poster.buildTeamRecordCapsule
import com.yiyu.app.poster.buildTeamSeasonCells
import com.yiyu.app.poster.renderTeamHeritagePoster
import com.yiyu.app.poster.renderTeamSeasonPoster
import com.yiyu.app.ui.components.AppIcon
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.ErrorRetryCard
import com.yiyu.app.ui.components.ColoredScoreText
import com.yiyu.app.ui.components.LiquidToastBus
import com.yiyu.app.ui.components.MatchTeamBadge
import com.yiyu.app.ui.components.PlayerHeadshotImage
import com.yiyu.app.ui.components.PosterPreviewDialog
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.components.pressScaleFeedback
import com.yiyu.app.ui.liquidglass.LargeSegmentedControl
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.LocalContentBackdrop
import com.yiyu.app.ui.liquidglass.TopBarIconButton
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.liquidglass.solidGlassButton
import com.yiyu.app.ui.navigation.MatchDetailRoute
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private val WinGreen = Color(0xFF2E9E5B)

private fun isEspnFinal(statusName: String): Boolean =
    statusName.startsWith("STATUS_FINAL") || statusName == "STATUS_FULL_TIME"

private fun isEspnLive(statusName: String): Boolean =
    statusName.contains("IN_PROGRESS") || statusName == "STATUS_LIVE"

private fun tdStyle(
    color: Color,
    sp: Int,
    lh: Int,
    weight: FontWeight = FontWeight.Normal,
    align: TextAlign = TextAlign.Start,
    tnum: Boolean = false,
): TextStyle = detailTextStyle(color, sp, weight, align, tnum).copy(lineHeight = lh.sp)

private fun teamDisplayCn(name: String, key: String?): String =
    TeamDetailLogic.teamShortCn(name, key).ifBlank { "—" }

private fun positionCn(abbr: String, name: String): String =
    EspnMatchMapping.playerPositionCn(abbr).ifBlank { EspnMatchMapping.playerPositionCn(name) }.ifBlank { "位置" }

private fun oneDecimal(v: Double?): String = v?.let { String.format(Locale.US, "%.1f", it) } ?: "—"

private fun teamGroupPosRank(abbr: String): Int = when (abbr.uppercase(Locale.ROOT)) {
    "G", "PG", "SG" -> 0
    "F", "PF", "SF" -> 1
    else -> 2
}

private fun hexColor(hex: String, fallback: Color): Color =
    runCatching { Color(hex.removePrefix("#").toLong(16) or 0xFF000000L) }.getOrDefault(fallback)

@Composable
fun TeamDetailScreen(
    vm: com.yiyu.app.ui.state.TeamDetailViewModel,
    onBack: () -> Unit,
    onOpenPlayer: (String) -> Unit = {},
    onOpenMatch: (MatchDetailRoute) -> Unit = {},
    motionReduced: Boolean = false,
    settingsStore: SettingsStore? = null,
    onOpenThread: (tid: String, boardName: String) -> Unit = { _, _ -> },
) {
    val colors = LiquidTheme.colors
    val context = LocalContext.current
    var showTeamShareSheet by remember { mutableStateOf(false) }
    var showTeamSharePoster by remember { mutableStateOf(false) }
    var posterMode by remember { mutableIntStateOf(0) }
    var shareBmp by remember { mutableStateOf<Bitmap?>(null) }
    var shareLoading by remember { mutableStateOf(false) }
    var shareErr by remember { mutableStateOf(false) }
    var shareTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(showTeamSharePoster, posterMode, shareTick) {
        if (showTeamSharePoster && shareBmp == null) {
            shareLoading = true
            shareErr = false
            try {
                if (posterMode == 1) {
                    val cells = buildTeamSeasonCells(vm.teamProfile)
                    val wlDetail = buildTeamLastFiveDetail(vm.schedule, vm.espnTeamId, vm.nameCn)
                    val recordText = buildTeamRecordCapsule(vm.standing)
                    val (scoreRank, paRank) = TeamDetailLogic.leaguePointRanks(vm.leagueStandings, vm.espnTeamId)
                    val seasonTag = "NBA 常规赛"
                    val spec = TeamSeasonPosterDrawSpec(
                        teamName = vm.nameCn.ifBlank { vm.standing?.nameCn ?: "球队" },
                        leagueTag = seasonTag,
                        logoUrl = vm.logoUrl ?: vm.standing?.logoUrl,
                        recordText = recordText,
                        cells = cells,
                        lastFive = wlDetail.map { it.result },
                        seasonTag = seasonTag,
                        scoreRank = scoreRank,
                        paRank = paRank,
                        divisionLabel = vm.divisionLabel,
                        leaders = buildTeamPosterLeaders(vm.seasonLeaders),
                        lastFiveDetail = wlDetail,
                    )
                    shareBmp = renderTeamSeasonPoster(context, spec, dark = colors.isDark)
                } else {
                    val fact = NbaTeamHistoryFacts.factFor(vm.espnTeamId)
                    if (fact.championships.isEmpty() && fact.cupYears.isEmpty() && fact.retiredJerseys.isEmpty() && fact.finalsCount < 0) {
                        shareLoading = false
                        showTeamSharePoster = false
                        LiquidToastBus.show("该球队暂无荣誉资料")
                    } else {
                        shareBmp = renderTeamHeritagePoster(
                            context = context,
                            fact = fact,
                            teamName = vm.nameCn.ifBlank { vm.standing?.nameCn ?: "球队" },
                            divisionLabel = vm.divisionLabel,
                            teamLogoUrl = vm.logoUrl ?: vm.standing?.logoUrl,
                            dark = colors.isDark,
                        )
                    }
                }
                shareLoading = false
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                android.util.Log.w("PosterRender", "renderTeamPoster failed", e)
                shareErr = true
                shareLoading = false
            }
        }
    }

    if (showTeamShareSheet) {
        TeamShareActionSheet(
            teamName = vm.nameCn,
            onGenerateHeritage = {
                posterMode = 0
                shareBmp = null
                shareErr = false
                shareLoading = true
                shareTick++
                showTeamSharePoster = true
            },
            onGenerateSeason = {
                posterMode = 1
                shareBmp = null
                shareErr = false
                shareLoading = true
                shareTick++
                showTeamSharePoster = true
            },
            onDismiss = { showTeamShareSheet = false },
        )
    }

    if (showTeamSharePoster) {
        PosterPreviewDialog(
            title = if (posterMode == 0) "球队荣誉名片" else "球队赛季名片",
            bitmap = shareBmp,
            loading = shareLoading,
            error = shareErr,
            fileNameHint = if (posterMode == 0) "${vm.nameCn}_荣誉名片" else "${vm.nameCn}_赛季名片",
            onRetry = {
                shareBmp = null
                shareLoading = true
                shareErr = false
                shareTick++
            },
            onDismiss = { showTeamSharePoster = false },
        )
    }

    SubPageScaffold(
        title = vm.nameCn.ifBlank { "球队" },
        onBack = onBack,
        rightAction = { bd ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TopBarIconButton(
                    iconPath = AppIcons.Share,
                    contentDescription = "分享球队名片",
                    onClick = {
                        showTeamShareSheet = true
                    },
                    backdrop = bd,
                )
                TopBarIconButton(
                    iconPath = AppIcons.Refresh,
                    contentDescription = "刷新数据",
                    onClick = { vm.refresh() },
                    backdrop = bd,
                )
            }
        },
    ) { pad ->
        val ovListState = rememberLazyListState()
        val nwListState = rememberLazyListState()
        val scListState = rememberLazyListState()
        val stListState = rememberLazyListState()
        val roListState = rememberLazyListState()
        val saListState = rememberLazyListState()
        val heListState = rememberLazyListState()
        var selectedVenue by remember { mutableIntStateOf(0) }
        val scope = rememberCoroutineScope()

        val filteredSchedule = remember(vm.schedule, selectedVenue, vm.espnTeamId) {
            TeamDetailLogic.filterScheduleByVenue(vm.schedule, selectedVenue, vm.espnTeamId)
        }
        val scheduleMonths = remember(filteredSchedule) {
            TeamDetailLogic.groupScheduleByMonth(filteredSchedule)
        }
        val futureStrength = remember(vm.schedule, vm.espnTeamId, vm.leagueStandings) {
            TeamDetailLogic.futureScheduleStrength(vm.schedule, vm.espnTeamId, vm.leagueStandings)
        }
        val strengthOffset = if (futureStrength.count > 0) 1 else 0

        LaunchedEffect(selectedVenue, scheduleMonths.isNotEmpty(), strengthOffset) {
            if (scheduleMonths.isNotEmpty()) {
                val idx = scheduleMonths.indexOfFirst { it.monthKey == TeamDetailLogic.currentBjMonthKey() }.coerceAtLeast(0)
                scListState.scrollToItem(idx + strengthOffset)
            }
        }

        val listBottom = maxOf(28.dp, pad.calculateBottomPadding())
        val commonListPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = listBottom)

        Column(modifier = Modifier.fillMaxSize().background(colors.bgBase)) {
            Spacer(Modifier.height(pad.calculateTopPadding()))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.bgBase)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 10.dp),
            ) {
                LargeSegmentedControl(
                    options = if (vm.isNbaTeam) listOf("概览", "资讯", "赛程", "数据", "阵容", "薪资", "队史") else listOf("概览", "赛程", "数据", "阵容", "薪资", "队史"),
                    selectedIndex = TeamNewsLogic.teamTabSlotOf(vm.selectedTab, vm.isNbaTeam),
                    onSelected = { slot -> vm.selectTab(TeamNewsLogic.teamTabIdAtSlot(slot, vm.isNbaTeam)) },
                    backdrop = LocalContentBackdrop.current,
                    reduceMotion = motionReduced,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (vm.selectedTab == 1) {
                val density = LocalDensity.current
                val currentMonthIdx = (scListState.firstVisibleItemIndex - strengthOffset).coerceIn(0, (scheduleMonths.size - 1).coerceAtLeast(0))
                ScheduleToolsBar(
                    selectedVenue = selectedVenue,
                    onVenueChange = { selectedVenue = it },
                    months = scheduleMonths,
                    currentMonthIndex = currentMonthIdx,
                    motionReduced = motionReduced,
                    onMonthClick = { idx ->
                        scope.launch {
                            if (motionReduced) scListState.scrollToItem(idx + strengthOffset) else scListState.animateScrollToItem(idx + strengthOffset)
                        }
                    },
                    onBackToToday = {
                        val pos = TeamDetailLogic.findTodaySchedulePosition(scheduleMonths)
                        if (pos != null) {
                            val (monthIdx, gameIdx) = pos
                            val offsetPx = with(density) { (TeamDetailLogic.scheduleItemRowOffsetDp(gameIdx) - 10f).dp.roundToPx().coerceAtLeast(0) }
                            scope.launch {
                                if (motionReduced) scListState.scrollToItem(monthIdx + strengthOffset, scrollOffset = offsetPx) else scListState.animateScrollToItem(monthIdx + strengthOffset, scrollOffset = offsetPx)
                            }
                        }
                    },
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                when (vm.selectedTab) {
                    0 -> TeamOverviewTab(
                        vm = vm,
                        listState = ovListState,
                        contentPadding = commonListPadding,
                        motionReduced = motionReduced,
                        onOpenPlayer = onOpenPlayer,
                        onOpenMatch = onOpenMatch,
                        settingsStore = settingsStore,
                    )
                    1 -> TeamScheduleTab(
                        vm = vm,
                        months = scheduleMonths,
                        futureStrength = futureStrength,
                        listState = scListState,
                        contentPadding = commonListPadding,
                        onOpenMatch = onOpenMatch,
                    )
                    2 -> TeamDataTab(
                        vm = vm,
                        listState = stListState,
                        contentPadding = commonListPadding,
                        motionReduced = motionReduced,
                        onOpenPlayer = onOpenPlayer,
                    )
                    3 -> TeamRosterTab(
                        vm = vm,
                        listState = roListState,
                        contentPadding = commonListPadding,
                        onOpenPlayer = onOpenPlayer,
                    )
                    4 -> TeamSalaryTab(
                        vm = vm,
                        listState = saListState,
                        contentPadding = commonListPadding,
                        motionReduced = motionReduced,
                        onOpenPlayer = onOpenPlayer,
                    )
                    5 -> TeamHeritageTab(
                        vm = vm,
                        listState = heListState,
                        contentPadding = commonListPadding,
                        motionReduced = motionReduced,
                    )
                    6 -> TeamNewsTab(
                        vm = vm,
                        listState = nwListState,
                        contentPadding = commonListPadding,
                        motionReduced = motionReduced,
                        settingsStore = requireNotNull(settingsStore),
                        onOpenThread = onOpenThread,
                    )
                }
            }
        }
    }
}

@Composable
private fun ScheduleToolsBar(
    selectedVenue: Int,
    onVenueChange: (Int) -> Unit,
    months: List<TeamDetailLogic.MonthGroup>,
    currentMonthIndex: Int,
    motionReduced: Boolean,
    onMonthClick: (Int) -> Unit,
    onBackToToday: () -> Unit,
) {
    val colors = LiquidTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.bgBase)
            .padding(horizontal = 16.dp)
            .padding(bottom = 8.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("全部", "主场", "客场").forEachIndexed { idx, label ->
                    val sel = selectedVenue == idx
                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,role = Role.Tab, onClick = { onVenueChange(idx) }),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .pressScaleFeedback(0.90f, enabled = !motionReduced)
                                .then(
                                    Modifier.solidGlassButton(RoundedCornerShape(999.dp)),
                                )
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText(
                                label,
                                style = tdStyle(if (sel) colors.accentText else colors.text2, 12, 16, FontWeight.Medium),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .height(44.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,role = Role.Button, onClick = onBackToToday),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .height(32.dp)
                        .pressScaleFeedback(0.90f, enabled = !motionReduced)
                        .solidGlassButton(RoundedCornerShape(999.dp))
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText("回到今天", style = tdStyle(colors.accentText, 12, 16, FontWeight.Medium), maxLines = 1)
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            months.forEachIndexed { idx, m ->
                val sel = idx == currentMonthIndex
                Box(
                    modifier = Modifier
                        .width(46.dp)
                        .height(44.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,role = Role.Tab, onClick = { onMonthClick(idx) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(46.dp)
                            .height(28.dp)
                            .pressScaleFeedback(0.90f, enabled = !motionReduced)
                            .then(
                                Modifier.solidGlassButton(RoundedCornerShape(999.dp)),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            m.shortLabel,
                            style = tdStyle(if (sel) colors.accentText else colors.text2, 12, 16, if (sel) FontWeight.SemiBold else FontWeight.Medium),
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
private fun TeamOverviewTab(
    vm: com.yiyu.app.ui.state.TeamDetailViewModel,
    listState: LazyListState,
    contentPadding: PaddingValues,
    motionReduced: Boolean,
    onOpenPlayer: (String) -> Unit,
    onOpenMatch: (MatchDetailRoute) -> Unit,
    settingsStore: SettingsStore? = null,
) {
    val colors = LiquidTheme.colors
    val s = settingsStore
    val appSettings = if (s != null) s.settings.collectAsStateWithLifecycle().value else null
    val followedTeams = remember(appSettings?.followedTeamsJson) { decodeRecentEntries(appSettings?.followedTeamsJson) }
    val onToggleTeamFollow = {
        if (s != null) {
            val st = s.toggleFollowTeam(vm.espnTeamId, vm.nameCn, vm.logoUrl)
            val msg = when (st) {
                "added" -> "已加入我的关注"
                "removed" -> "已取消关注"
                "limit" -> "最多关注 50 支球队"
                else -> null
            }
            if (msg != null) LiquidToastBus.show(msg)
        }
    }
    val now = System.currentTimeMillis()
    val nextOrLive = remember(vm.schedule, now) {
        val live = vm.schedule.filter { isEspnLive(it.statusName) }.minByOrNull { it.startTimeMs }
        live ?: vm.schedule.filter { !isEspnFinal(it.statusName) && it.startTimeMs > now }.minByOrNull { it.startTimeMs }
    }
    val last5 = remember(vm.schedule) {
        vm.schedule.filter { isEspnFinal(it.statusName) && it.homeScore != null && it.awayScore != null }
            .sortedByDescending { it.startTimeMs }
            .take(5)
    }
    val leaders = vm.seasonLeaders

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "ov_header", contentType = "card") {
            val st = vm.standing
            val teamTint = hexColor(vm.teamColorHex, colors.accent)
            val gradColor = teamTint.copy(alpha = if (colors.isDark) 0.20f else 0.07f)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassCard(26.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .drawBehind {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(gradColor, Color.Transparent),
                                center = Offset(size.width * 0.08f, 0f),
                                radius = size.width * 0.95f,
                            ),
                        )
                    }
                    .padding(16.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    MatchTeamBadge(logoUrl = vm.logoUrl, teamName = vm.nameCn, size = 64.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        BasicText(
                            text = vm.nameCn.ifBlank { "NBA 球队" },
                            style = tdStyle(colors.text1, 20, 25, FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(3.dp))
                        val sub = if (st != null) "${st.groupLabel}第 ${st.rank} · ${st.wins}胜${st.losses}负" else "NBA 球队"
                        BasicText(text = sub, style = tdStyle(colors.text2, 13, 18), maxLines = 1, softWrap = false)
                        Spacer(Modifier.height(5.dp))
                        Box(modifier = Modifier.height(23.dp), contentAlignment = Alignment.CenterStart) {
                            when {
                                vm.divisionLabel.isNotBlank() -> Box(
                                    modifier = Modifier
                                        .background(colors.innerFill, RoundedCornerShape(999.dp))
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    BasicText(vm.divisionLabel, style = tdStyle(colors.text2, 11, 15), maxLines = 1, softWrap = false)
                                }
                                vm.loading -> Box(
                                    Modifier
                                        .width(64.dp)
                                        .height(23.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(colors.text3.copy(alpha = 0.12f)),
                                )
                            }
                        }
                    }
                    if (settingsStore != null) {
                        Spacer(Modifier.width(10.dp))
                        FollowTogglePill(
                            followed = followedTeams.any { it.id == vm.espnTeamId },
                            onClick = onToggleTeamFollow,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        "主场战绩" to EspnMatchMapping.formatBasketballRecord(st?.homeRecord).orEmpty(),
                        "客场战绩" to EspnMatchMapping.formatBasketballRecord(st?.awayRecord).orEmpty(),
                        "近 10 场" to EspnMatchMapping.formatBasketballRecord(st?.lastTenRecord).orEmpty(),
                    ).forEach { (label, value) ->
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            BasicText(value.ifBlank { "—" }, style = tdStyle(colors.text1, 16, 21, FontWeight.Bold, TextAlign.Center, tnum = true), maxLines = 1)
                            Spacer(Modifier.height(2.dp))
                            BasicText(label, style = tdStyle(colors.text3, 12, 16), maxLines = 1)
                        }
                    }
                }
            }
        }

        if (nextOrLive != null) {
            item(key = "ov_next", contentType = "card") {
                NextGameCard(
                    e = nextOrLive,
                    vm = vm,
                    onOpenMatch = onOpenMatch,
                )
            }
        }

        if (leaders != null && !leaders.isEmpty) {
            item(key = "ov_leaders", contentType = "card") {
                SeasonLeadersTripleCard(
                    leaders = leaders,
                    onOpenPlayer = onOpenPlayer,
                    modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(16.dp),
                )
            }
        } else if (vm.loading) {
            item(key = "ov_leaders", contentType = "card") {
                TeamTripleLeadersSkeletonCard()
            }
        }

        if (last5.isNotEmpty()) {
            item(key = "ov_last5", contentType = "card") {
                RecentFiveCard(
                    games = last5,
                    teamEspnId = vm.espnTeamId,
                    onOpenMatch = onOpenMatch,
                )
            }
        } else if (vm.loading) {
            item(key = "ov_last5", contentType = "card") {
                TeamLast5SkeletonCard()
            }
        }
    }
}

@Composable
private fun NextGameCard(
    e: EspnEvent,
    vm: com.yiyu.app.ui.state.TeamDetailViewModel,
    onOpenMatch: (MatchDetailRoute) -> Unit,
) {
    val colors = LiquidTheme.colors
    val isLive = isEspnLive(e.statusName)
    val isHome = e.homeTeamId == vm.espnTeamId
    val ownName = teamDisplayCn(if (isHome) e.homeName else e.awayName, if (isHome) e.homeKey else e.awayKey)
    val ownLogo = if (isHome) e.homeLogo else e.awayLogo
    val oppName = teamDisplayCn(if (isHome) e.awayName else e.homeName, if (isHome) e.awayKey else e.homeKey)
    val oppLogo = if (isHome) e.awayLogo else e.homeLogo

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(26.dp)
            .clip(RoundedCornerShape(26.dp))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,role = Role.Button, onClick = { onOpenMatch(TeamDetailLogic.espnEventToMatchRoute(e)) })
            .padding(16.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            BasicText("下一场比赛", style = tdStyle(colors.text2, 13, 18, FontWeight.SemiBold))
            BasicText(
                if (isLive) "正在直播" else "NBA常规赛",
                style = tdStyle(if (isLive) colors.accentText else colors.text3, 11, 16),
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                MatchTeamBadge(logoUrl = ownLogo, teamName = ownName, size = 38.dp)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicText(ownName, style = tdStyle(colors.text1, 13, 18, FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.width(4.dp))
                    BasicText(if (isHome) "主" else "客", style = tdStyle(colors.text3, 12, 16), maxLines = 1)
                }
            }
            Column(modifier = Modifier.width(138.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                BasicText(
                    TeamDetailLogic.formatBjHm(e.startTimeMs),
                    style = tdStyle(colors.text1, 24, 30, FontWeight.Bold, TextAlign.Center, tnum = true),
                    maxLines = 1,
                    softWrap = false,
                )
                Spacer(Modifier.height(4.dp))
                BasicText(
                    TeamDetailLogic.formatBjDateWithDow(e.startTimeMs),
                    style = tdStyle(colors.text2, 12, 16),
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                MatchTeamBadge(logoUrl = oppLogo, teamName = oppName, size = 38.dp)
                Spacer(Modifier.height(6.dp))
                BasicText(oppName, style = tdStyle(colors.text1, 13, 18, FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            BasicText(if (isHome) "本队主场作战" else "本队客场作战", style = tdStyle(colors.text3, 12, 16))
            BasicText("比赛前瞻", style = tdStyle(colors.accentText, 13, 18, FontWeight.Medium), maxLines = 1)
        }
    }
}

@Composable
private fun SeasonLeadersTripleCard(
    leaders: com.yiyu.app.data.TeamSeasonLeaders,
    onOpenPlayer: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LiquidTheme.colors
    Column(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            BasicText("赛季数据王", style = tdStyle(colors.text1, 17, 22, FontWeight.SemiBold))
            BasicText("常规赛场均", style = tdStyle(colors.text3, 11, 16))
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf(
                Triple("得分", leaders.points, 0),
                Triple("篮板", leaders.rebounds, 1),
                Triple("助攻", leaders.assists, 2),
            ).forEach { (label, item, _) ->
                val id = item?.athleteId.orEmpty()
                val colMod = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .then(
                        if (id.isNotBlank()) Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,role = Role.Button, onClick = { onOpenPlayer(id) }) else Modifier,
                    )
                    .padding(horizontal = 2.dp, vertical = 6.dp)
                Column(modifier = colMod, horizontalAlignment = Alignment.CenterHorizontally) {
                    BasicText(label, style = tdStyle(colors.text3, 12, 16), maxLines = 1)
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier.size(48.dp).clip(CircleShape).background(colors.innerFill),
                        contentAlignment = Alignment.Center,
                    ) {
                        PlayerHeadshotImage(
                            athleteId = item?.athleteId,
                            url = item?.headshotUrl,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    BasicText(
                        item?.valueText?.takeIf { it.isNotBlank() } ?: "—",
                        style = tdStyle(colors.text1, 24, 30, FontWeight.ExtraBold, TextAlign.Center, tnum = true),
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(4.dp))
                    val rawName = item?.nameCn?.takeIf { it.isNotBlank() } ?: item?.nameEn.orEmpty()
                    BasicText(
                        if (rawName.isBlank()) "—" else TeamDetailLogic.shortLabel(rawName),
                        style = tdStyle(colors.text1, 13, 18, FontWeight.Medium, TextAlign.Center),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentFiveCard(
    games: List<EspnEvent>,
    teamEspnId: String,
    onOpenMatch: (MatchDetailRoute) -> Unit,
) {
    val colors = LiquidTheme.colors
    val pairs = games.map { e ->
        val isHome = e.homeTeamId == teamEspnId
        val hs = e.homeScore ?: 0
        val as_ = e.awayScore ?: 0
        val own = if (isHome) hs else as_
        val opp = if (isHome) as_ else hs
        Triple(e, own to opp, own > opp)
    }
    val wins = pairs.count { it.third }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(20.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            BasicText("最近 5 场", style = tdStyle(colors.text1, 17, 22, FontWeight.SemiBold))
            BasicText("${wins}胜${pairs.size - wins}负", style = tdStyle(colors.text2, 12, 16))
        }
        Spacer(Modifier.height(6.dp))
        pairs.forEachIndexed { idx, (e, scores, win) ->
            val isHome = e.homeTeamId == teamEspnId
            val oppName = teamDisplayCn(if (isHome) e.awayName else e.homeName, if (isHome) e.awayKey else e.homeKey)
            val oppLogo = if (isHome) e.awayLogo else e.homeLogo
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,role = Role.Button, onClick = { onOpenMatch(TeamDetailLogic.espnEventToMatchRoute(e)) }),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    TeamDetailLogic.formatBjMd(e.startTimeMs),
                    modifier = Modifier.width(44.dp),
                    style = tdStyle(colors.text3, 12, 16, tnum = true),
                    maxLines = 1,
                    softWrap = false,
                )
                BasicText(if (isHome) "主" else "客", modifier = Modifier.width(18.dp), style = tdStyle(colors.text3, 12, 16))
                MatchTeamBadge(logoUrl = oppLogo, teamName = oppName, size = 20.dp)
                Spacer(Modifier.width(6.dp))
                BasicText(
                    oppName,
                    modifier = Modifier.weight(1f),
                    style = tdStyle(colors.text1, 13, 18, FontWeight.Medium),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(6.dp))
                BasicText(
                    if (win) "W" else "L",
                    modifier = Modifier.width(26.dp),
                    style = tdStyle(if (win) WinGreen else colors.accentText, 12, 16, FontWeight.Bold, TextAlign.Center),
                    maxLines = 1,
                    softWrap = false,
                )
                Spacer(Modifier.width(8.dp))
                ColoredScoreText(
                    text = "${scores.first}:${scores.second}",
                    color = colors.text1,
                    mutedColor = colors.text2,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.width(76.dp),
                    textAlign = TextAlign.End,
                    enabled = true,
                )
            }
            if (idx < pairs.lastIndex) {
                Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
            }
        }
    }
}

@Composable
private fun TeamScheduleTab(
    vm: com.yiyu.app.ui.state.TeamDetailViewModel,
    months: List<TeamDetailLogic.MonthGroup>,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onOpenMatch: (MatchDetailRoute) -> Unit,
    futureStrength: TeamDetailLogic.FutureScheduleStrength = TeamDetailLogic.FutureScheduleStrength(0, null, 0, 0, 0, emptyList()),
) {
    val colors = LiquidTheme.colors
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (months.isEmpty()) {
            item(key = "sc_empty", contentType = "empty") {
                if (vm.loading) SimpleMessageCard("正在加载球队赛程…")
                else ErrorRetryCard(message = "暂无赛程数据", onRetry = { vm.refresh() })
            }
        }
        if (months.isNotEmpty() && futureStrength.count > 0) {
            item(key = "sc_future_strength", contentType = "strength") {
                Column(modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        BasicText("未来赛程强度", style = tdStyle(colors.text1, 15, 20, FontWeight.SemiBold))
                        BasicText("未来 ${futureStrength.count} 场", style = tdStyle(colors.text2, 12, 16))
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            val pctText = futureStrength.avgOppWinPct?.let { String.format(java.util.Locale.US, "%.1f%%", it) } ?: "—"
                            BasicText(pctText, style = tdStyle(colors.text1, 18, 24, FontWeight.Bold), maxLines = 1, softWrap = false)
                            Spacer(Modifier.height(2.dp))
                            BasicText("对手平均胜率", style = tdStyle(colors.text3, 11, 16), maxLines = 1, softWrap = false)
                        }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            BasicText("${futureStrength.homeCount}主 · ${futureStrength.awayCount}客", style = tdStyle(colors.text1, 16, 22, FontWeight.SemiBold), maxLines = 1, softWrap = false)
                            Spacer(Modifier.height(2.dp))
                            BasicText("主客分布", style = tdStyle(colors.text3, 11, 16), maxLines = 1, softWrap = false)
                        }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            BasicText("${futureStrength.b2bCount} 组", style = tdStyle(colors.accentText, 18, 24, FontWeight.Bold), maxLines = 1, softWrap = false)
                            Spacer(Modifier.height(2.dp))
                            BasicText("背靠背", style = tdStyle(colors.text3, 11, 16), maxLines = 1, softWrap = false)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
                    if (futureStrength.b2bLines.isEmpty()) {
                        Box(modifier = Modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.CenterStart) {
                            BasicText("未来 ${futureStrength.count} 场暂无背靠背", style = tdStyle(colors.text2, 12, 16))
                        }
                    } else {
                        futureStrength.b2bLines.forEach { line ->
                            Row(modifier = Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.Top) {
                                Box(
                                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(colors.innerFill).padding(horizontal = 7.dp, vertical = 3.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText("背靠背", style = tdStyle(colors.text2, 11, 14, FontWeight.Medium), maxLines = 1, softWrap = false)
                                }
                                Spacer(Modifier.width(8.dp))
                                BasicText(line, style = tdStyle(colors.text1, 12, 18), modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    BasicText("按当前赛程与对手胜率计算，背靠背按北京时间日期判定", style = tdStyle(colors.text3, 11, 16))
                }
            }
        }
        months.forEach { m ->
            item(key = "sc_month_${m.monthKey}", contentType = "month_group") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = 4.dp, bottom = 4.dp)
                            .height(26.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicText(m.title, style = tdStyle(colors.text2, 13, 18, FontWeight.SemiBold))
                        BasicText("${m.games.size} 场", style = tdStyle(colors.text3, 11, 16))
                    }
                    Column(modifier = Modifier.fillMaxWidth().glassCard(20.dp)) {
                        m.games.forEachIndexed { idx, e ->
                            ScheduleMatchRow(
                                e = e,
                                teamEspnId = vm.espnTeamId,
                                onClick = { onOpenMatch(TeamDetailLogic.espnEventToMatchRoute(e)) },
                            )
                            if (idx < m.games.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 70.dp)
                                        .height(0.5.dp)
                                        .background(colors.hairline),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleMatchRow(
    e: EspnEvent,
    teamEspnId: String,
    onClick: () -> Unit,
) {
    val colors = LiquidTheme.colors
    val isFinal = isEspnFinal(e.statusName)
    val isLive = isEspnLive(e.statusName)
    val isHome = e.homeTeamId == teamEspnId
    val oppName = teamDisplayCn(if (isHome) e.awayName else e.homeName, if (isHome) e.awayKey else e.homeKey)
    val oppLogo = if (isHome) e.awayLogo else e.homeLogo
    val ownScore = if (isHome) e.homeScore else e.awayScore
    val oppScore = if (isHome) e.awayScore else e.homeScore
    val hasScore = (isFinal || isLive) && ownScore != null && oppScore != null
    val win = ownScore != null && oppScore != null && ownScore > oppScore

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .padding(horizontal = 14.dp)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            TeamDetailLogic.formatBjMd(e.startTimeMs),
            modifier = Modifier.width(46.dp),
            style = tdStyle(colors.text1, 14, 20, FontWeight.SemiBold, tnum = true),
            maxLines = 1,
            softWrap = false,
        )
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            MatchTeamBadge(logoUrl = oppLogo, teamName = oppName, size = 24.dp)
            Spacer(Modifier.width(8.dp))
            BasicText(
                oppName,
                modifier = Modifier.weight(1f),
                style = tdStyle(colors.text1, 14, 20, FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(modifier = Modifier.width(40.dp), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .height(21.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isHome) colors.accent else colors.awayBlue),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(if (isHome) "主" else "客", style = tdStyle(Color.White, 11, 14, FontWeight.Bold, TextAlign.Center), maxLines = 1)
            }
        }
        Box(modifier = Modifier.width(26.dp), contentAlignment = Alignment.Center) {
            if (hasScore) {
                BasicText(
                    if (win) "W" else "L",
                    style = tdStyle(if (win) WinGreen else colors.accentText, 12, 16, FontWeight.Bold, TextAlign.Center),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        Box(modifier = Modifier.width(62.dp), contentAlignment = Alignment.Center) {
            if (hasScore) {
                ColoredScoreText(
                    text = "${ownScore}:${oppScore}",
                    color = colors.text1,
                    mutedColor = colors.text2,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = if (win) FontWeight.Bold else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    enabled = hasScore,
                )
            } else {
                BasicText(
                    TeamDetailLogic.formatBjHm(e.startTimeMs),
                    style = tdStyle(colors.text1, 14, 20, FontWeight.SemiBold, TextAlign.Center, tnum = true),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun TeamStatsTab(
    vm: com.yiyu.app.ui.state.TeamDetailViewModel,
    listState: LazyListState,
    contentPadding: PaddingValues,
) {
    val colors = LiquidTheme.colors
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val profile = vm.teamProfile
        if (profile != null && profile.avgPoints != null) {
            item(key = "st_team_card", contentType = "card") {
                val ranks = remember(vm.leagueStandings, vm.espnTeamId) {
                    TeamDetailLogic.leaguePointRanks(vm.leagueStandings, vm.espnTeamId)
                }
                Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        BasicText("球队赛季数据", style = tdStyle(colors.text1, 17, 22, FontWeight.SemiBold))
                        BasicText("场均失分越低越好", style = tdStyle(colors.text3, 11, 16))
                    }
                    Spacer(Modifier.height(12.dp))
                    val cells = listOf(
                        TeamMetricCell("场均得分", oneDecimal(profile.avgPoints), ranks.first?.let { "联盟第 $it" }.orEmpty(), if (ranks.first != null) colors.accentText else Color.Transparent),
                        TeamMetricCell("场均失分", oneDecimal(profile.avgPointsAgainst), ranks.second?.let { "联盟第 $it" }.orEmpty(), colors.text2),
                        TeamMetricCell("投篮命中率", profile.fieldGoalPct?.let { "${it.roundToInt()}%" } ?: "—", "", Color.Transparent),
                        TeamMetricCell("场均篮板", oneDecimal(profile.avgRebounds), "", Color.Transparent),
                        TeamMetricCell("场均助攻", oneDecimal(profile.avgAssists), "", Color.Transparent),
                        TeamMetricCell("场均抢断", oneDecimal(profile.avgSteals), "", Color.Transparent),
                    )
                    cells.chunked(3).forEachIndexed { rowIdx, rowCells ->
                        if (rowIdx > 0) Spacer(Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            rowCells.forEach { cell ->
                                Column(modifier = Modifier.weight(1f)) {
                                    BasicText(cell.label, style = tdStyle(colors.text3, 12, 16), maxLines = 1)
                                    Spacer(Modifier.height(3.dp))
                                    BasicText(cell.value, style = tdStyle(colors.text1, 20, 25, FontWeight.Bold, tnum = true), maxLines = 1, softWrap = false)
                                    Spacer(Modifier.height(2.dp))
                                    if (cell.sub.isNotBlank()) {
                                        BasicText(cell.sub, style = tdStyle(cell.subColor, 11, 16, FontWeight.Medium), maxLines = 1, softWrap = false)
                                    } else {
                                        Spacer(Modifier.height(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else if (vm.loading) {
            item(key = "st_team_card", contentType = "card") {
                TeamSixGridSkeletonCard()
            }
        } else {
            item(key = "st_team_state", contentType = "state") {
                ErrorRetryCard(message = "暂未获取球队赛季数据", onRetry = { vm.refresh() })
            }
        }

        if (vm.roster.isNotEmpty()) {
            item(key = "st_cap", contentType = "caption") {
                GroupCaption("球员赛季场均")
            }
            item(key = "st_table", contentType = "card") {
                PlayerAveragesTableCard(vm = vm)
            }
            item(key = "st_note", contentType = "note") {
                BasicText(
                    "左列球员固定，右侧数据列可左右滑动查看罚球、出场与分钟。",
                    style = tdStyle(colors.text3, 12, 16),
                    modifier = Modifier.padding(start = 4.dp, end = 4.dp),
                )
            }
        } else if (vm.loading) {
            item(key = "st_table", contentType = "card") {
                TeamRosterTableSkeletonCard(rowCount = 15)
            }
            item(key = "st_sk_note") {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                        .padding(start = 4.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(
                        Modifier
                            .width(196.dp)
                            .height(10.dp)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(colors.text3.copy(alpha = 0.12f)),
                    )
                }
            }
        }
    }
}

private data class TeamMetricCell(
    val label: String,
    val value: String,
    val sub: String,
    val subColor: Color,
)

@Composable
private fun PlayerAveragesTableCard(
    vm: com.yiyu.app.ui.state.TeamDetailViewModel,
) {
    val colors = LiquidTheme.colors
    val hScroll = rememberScrollState()
    val columns = listOf(
        arrayOf("得分", "avgPoints", "0"),
        arrayOf("篮板", "avgRebounds", "0"),
        arrayOf("助攻", "avgAssists", "0"),
        arrayOf("投篮", "fieldGoalPct", "1"),
        arrayOf("三分", "threePointFieldGoalPct", "1"),
        arrayOf("罚球", "freeThrowPct", "1"),
        arrayOf("出场", "gamesPlayed", "0"),
        arrayOf("分钟", "avgMinutes", "0"),
    )
    val rows = remember(vm.roster, vm.playerAverages) {
        vm.roster.sortedWith(
            compareByDescending<com.yiyu.app.data.NbaRosterPlayer> {
                TeamDetailLogic.avgPointsSortValue(vm.playerAverages[it.athleteId]?.stats)
            }.thenBy { it.jersey.toIntOrNull() ?: 999 }.thenBy { it.nameEn },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(20.dp)
            .padding(vertical = 6.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.width(100.dp)) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(34.dp).padding(start = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    BasicText("球员", style = tdStyle(colors.text3, 12, 16, FontWeight.Medium), maxLines = 1)
                }
                Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
                rows.forEach { p ->
                    Row(
                        modifier = Modifier.fillMaxWidth().height(44.dp).padding(start = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.size(28.dp).clip(CircleShape).background(colors.innerFill)) {
                            PlayerHeadshotImage(
                                athleteId = p.athleteId,
                                url = p.headshotUrl,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Spacer(Modifier.width(7.dp))
                        BasicText(
                            TeamDetailLogic.shortLabel(vm.playerDisplayName(p.nameEn)).ifBlank { "—" },
                            modifier = Modifier.weight(1f),
                            style = tdStyle(colors.text1, 13, 18, FontWeight.Medium),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f).horizontalScroll(hScroll)) {
                Row(modifier = Modifier.width(360.dp).height(34.dp), verticalAlignment = Alignment.CenterVertically) {
                    columns.forEach { col ->
                        BasicText(
                            col[0],
                            modifier = Modifier.width(45.dp).padding(end = 6.dp),
                            style = tdStyle(if (col[1] == "avgPoints") colors.accentText else colors.text3, 12, 16, FontWeight.Medium, TextAlign.End),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
                Box(Modifier.width(360.dp).height(0.5.dp).background(colors.hairline))
                rows.forEach { p ->
                    val av = vm.playerAverages[p.athleteId]
                    Row(modifier = Modifier.width(360.dp).height(44.dp), verticalAlignment = Alignment.CenterVertically) {
                        columns.forEach { col ->
                            val isPts = col[1] == "avgPoints"
                            BasicText(
                                TeamDetailLogic.playerStatCell(av?.stats, col[1], col[2] == "1"),
                                modifier = Modifier.width(45.dp).padding(end = 6.dp),
                                style = tdStyle(if (isPts) colors.accentText else colors.text1, 12, 16, if (isPts) FontWeight.Bold else FontWeight.Medium, TextAlign.End, tnum = true),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamRosterTab(
    vm: com.yiyu.app.ui.state.TeamDetailViewModel,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onOpenPlayer: (String) -> Unit,
) {
    val colors = LiquidTheme.colors
    val groups = remember(vm.roster) {
        val names = listOf("后卫", "前锋", "中锋")
        vm.roster.groupBy { teamGroupPosRank(it.positionAbbr) }
            .toSortedMap()
            .mapNotNull { (rank, list) ->
                if (list.isEmpty()) null
                else {
                    val sorted = list.sortedWith(compareBy({ it.jersey.toIntOrNull() ?: 999 }, { it.nameEn }))
                    Pair(names[rank], sorted)
                }
            }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "ro_info", contentType = "info") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp).height(32.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    if (vm.coachName.isNotBlank()) "主教练  ${vm.coachName}" else "球队名单",
                    style = tdStyle(colors.text2, 13, 18),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                BasicText("共 ${vm.roster.size} 人", style = tdStyle(colors.text3, 12, 16), maxLines = 1)
            }
        }
        if (groups.isEmpty()) {
            item(key = "ro_empty", contentType = "empty") {
                if (vm.loading) SimpleMessageCard("正在加载阵容名单…")
                else ErrorRetryCard(message = "暂无阵容数据", onRetry = { vm.refresh() })
            }
        }
        groups.forEach { (groupName, players) ->
            item(key = "ro_group_$groupName", contentType = "group") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    GroupCaption("$groupName · ${players.size}人")
                    Spacer(Modifier.height(4.dp))
                    Column(modifier = Modifier.fillMaxWidth().glassCard(20.dp)) {
                        players.forEachIndexed { idx, p ->
                            RosterPlayerRow(
                                p = p,
                                nameText = vm.playerDisplayName(p.nameEn),
                                isDark = colors.isDark,
                                onClick = { onOpenPlayer(p.athleteId) },
                            )
                            if (idx < players.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 66.dp)
                                        .height(0.5.dp)
                                        .background(colors.hairline),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RosterPlayerRow(
    p: com.yiyu.app.data.NbaRosterPlayer,
    nameText: String,
    isDark: Boolean,
    onClick: () -> Unit,
) {
    val colors = LiquidTheme.colors
    val sub = listOfNotNull(
        p.jersey.takeIf { it.isNotBlank() }?.let { "#$it" },
        positionCn(p.positionAbbr, p.positionName).takeIf { it.isNotBlank() },
        p.heightText.takeIf { it.isNotBlank() },
        p.weightText.takeIf { it.isNotBlank() },
    ).joinToString(" · ")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,enabled = p.athleteId.isNotBlank(), role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(colors.innerFill)) {
            PlayerHeadshotImage(
                athleteId = p.athleteId,
                url = p.headshotUrl,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                nameText,
                style = tdStyle(colors.text1, 15, 20, FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (sub.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                BasicText(sub, style = tdStyle(colors.text3, 11, 16), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (p.injuryStatus.isNotBlank()) {
            Spacer(Modifier.width(6.dp))
            val statusNorm = p.injuryStatus.trim().lowercase(Locale.US)
            val label = EspnMatchMapping.injuryStatusCn(p.injuryStatus)
            val bg = when (statusNorm) {
                "out" -> colors.accentSoft
                "questionable", "doubtful", "day-to-day" -> colors.gold.copy(alpha = if (isDark) 0.20f else 0.14f)
                else -> colors.innerFill
            }
            val fg = when (statusNorm) {
                "out" -> if (isDark) Color(0xFFFF8080) else colors.accentText
                "questionable", "doubtful", "day-to-day" -> colors.gold
                else -> colors.text2
            }
            Box(
                modifier = Modifier
                    .height(20.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(bg)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(label, style = tdStyle(fg, 11, 13, FontWeight.SemiBold), maxLines = 1, softWrap = false)
            }
        }
        Spacer(Modifier.width(8.dp))
        AppIcon(pathData = AppIcons.Chevron, tint = colors.text3.copy(alpha = 0.6f), size = 14.dp)
    }
}

@Composable
private fun TdSkBar(widthDp: androidx.compose.ui.unit.Dp, heightDp: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier) {
    val colors = LiquidTheme.colors
    Box(
        modifier
            .width(widthDp)
            .height(heightDp)
            .clip(RoundedCornerShape(percent = 50))
            .background(colors.text3.copy(alpha = 0.12f)),
    )
}

@Composable
private fun TeamTripleLeadersSkeletonCard() {
    val colors = LiquidTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(SkeletonMetrics.teamTripleHeightDp().dp)
            .glassCard(26.dp)
            .padding(16.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(22.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            BasicText("赛季数据王", style = tdStyle(colors.text1, 17, 22, FontWeight.SemiBold))
            BasicText("常规赛场均", style = tdStyle(colors.text3, 11, 16))
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("得分", "篮板", "助攻").forEach { label ->
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth().height(16.dp), contentAlignment = Alignment.Center) {
                        BasicText(label, style = tdStyle(colors.text3, 12, 16), maxLines = 1)
                    }
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.size(48.dp).clip(CircleShape).background(colors.text3.copy(alpha = 0.12f)))
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.fillMaxWidth().height(30.dp), contentAlignment = Alignment.Center) { TdSkBar(40.dp, 18.dp) }
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.fillMaxWidth().height(18.dp), contentAlignment = Alignment.Center) { TdSkBar(56.dp, 11.dp) }
                }
            }
        }
    }
}

@Composable
private fun TeamLast5SkeletonCard() {
    val colors = LiquidTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(SkeletonMetrics.teamLast5HeightDp().dp)
            .glassCard(20.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(22.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            BasicText("最近 5 场", style = tdStyle(colors.text1, 17, 22, FontWeight.SemiBold))
            TdSkBar(40.dp, 12.dp)
        }
        Spacer(Modifier.height(6.dp))
        repeat(5) { idx ->
            Row(modifier = Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(44.dp)) { TdSkBar(32.dp, 12.dp) }
                Box(Modifier.width(18.dp)) { TdSkBar(12.dp, 12.dp) }
                Box(Modifier.size(20.dp).clip(CircleShape).background(colors.text3.copy(alpha = 0.12f)))
                Spacer(Modifier.width(6.dp))
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { TdSkBar(56.dp, 12.dp) }
                TdSkBar(48.dp, 13.dp)
            }
            if (idx < 4) Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
        }
    }
}

@Composable
private fun TeamSixGridSkeletonCard() {
    val colors = LiquidTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(SkeletonMetrics.teamSixGridHeightDp().dp)
            .glassCard(26.dp)
            .padding(16.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(22.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            BasicText("球队赛季数据", style = tdStyle(colors.text1, 17, 22, FontWeight.SemiBold))
            BasicText("加载中…", style = tdStyle(colors.text3, 11, 16))
        }
        Spacer(Modifier.height(12.dp))
        val labels = listOf("场均得分", "场均失分", "投篮命中率", "场均篮板", "场均助攻", "场均抢断")
        labels.chunked(3).forEachIndexed { rowIdx, rowLabels ->
            if (rowIdx > 0) Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                rowLabels.forEach { label ->
                    Column(modifier = Modifier.weight(1f)) {
                        Box(Modifier.fillMaxWidth().height(16.dp), contentAlignment = Alignment.CenterStart) {
                            BasicText(label, style = tdStyle(colors.text3, 12, 16), maxLines = 1)
                        }
                        Spacer(Modifier.height(3.dp))
                        Box(Modifier.fillMaxWidth().height(25.dp), contentAlignment = Alignment.CenterStart) { TdSkBar(44.dp, 18.dp) }
                        Spacer(Modifier.height(2.dp))
                        Spacer(Modifier.fillMaxWidth().height(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamRosterTableSkeletonCard(rowCount: Int = 15) {
    val colors = LiquidTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(SkeletonMetrics.teamRosterHeightDp(rowCount).dp)
            .glassCard(20.dp)
            .padding(vertical = 6.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(34.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.width(100.dp).height(34.dp).padding(start = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                BasicText("球员", style = tdStyle(colors.text3, 12, 16, FontWeight.Medium), maxLines = 1)
            }
            Row(modifier = Modifier.weight(1f).clipToBounds()) {
                repeat(8) {
                    Box(Modifier.width(45.dp).height(34.dp), contentAlignment = Alignment.Center) { TdSkBar(20.dp, 12.dp) }
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
        repeat(rowCount) {
            Row(modifier = Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(modifier = Modifier.width(100.dp).padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(28.dp).clip(CircleShape).background(colors.text3.copy(alpha = 0.12f)))
                    Spacer(Modifier.width(7.dp))
                    TdSkBar(42.dp, 12.dp)
                }
                Row(modifier = Modifier.weight(1f).clipToBounds()) {
                    repeat(8) {
                        Box(Modifier.width(45.dp), contentAlignment = Alignment.Center) { TdSkBar(20.dp, 12.dp) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SimpleMessageCard(text: String) {
    val colors = LiquidTheme.colors
    Box(
        modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, style = tdStyle(colors.text2, 13, 18), maxLines = 1)
    }
}
