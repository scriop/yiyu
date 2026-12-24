package com.yiyu.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yiyu.app.data.EspnMatchMapping
import com.yiyu.app.data.HupuLivePlay
import com.yiyu.app.data.MatchItem
import com.yiyu.app.data.TeamBoxScore
import com.yiyu.app.data.TeamStatItem
import com.yiyu.app.data.MatchStatus
import com.yiyu.app.data.PregameProb
import com.yiyu.app.data.WinProbMath
import com.yiyu.app.data.WinProbPoint
import com.yiyu.app.data.WinProbSummary
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.ErrorRetryCard
import com.yiyu.app.ui.components.MatchTeamBadge
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.components.formatFullDateTime
import com.yiyu.app.ui.components.formatProbPct
import com.yiyu.app.ui.components.pressScaleFeedback
import com.yiyu.app.ui.liquidglass.LargeSegmentedControl
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidSlider
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.LocalContentBackdrop
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.liquidglass.solidGlassButton
import com.yiyu.app.ui.liquidglass.tintedGlassButton
import com.yiyu.app.ui.navigation.MatchDetailRoute
import com.yiyu.app.ui.state.MatchDetailViewModel
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private fun f1(v: Double): String = String.format(Locale.CHINA, "%.1f", v)

private data class LiveListEntry(
    val key: String,
    val header: String? = null,
    val play: HupuLivePlay? = null,
)

@Composable
fun MatchDetailScreen(
    route: MatchDetailRoute,
    vm: MatchDetailViewModel,
    onBack: () -> Unit,
    onOpenPlayer: (String) -> Unit = {},
    onOpenTeam: (TeamBoxScore) -> Unit = {},
    motionReduced: Boolean = false,
) {
    val colors = LiquidTheme.colors
    val match = remember(route) { route.toMatchItem() }
    val summary = vm.summary
    val points = summary?.points.orEmpty()
    val hasCurve = points.isNotEmpty()
    val pregame = summary?.modelPrediction ?: vm.pregameFromRoute

    val isNbaGame = route.isNba
    val tabs = when {
        !isNbaGame -> listOf("比赛数据", "场次信息")
        hasCurve || (route.eventId != null && route.status != "NOT_STARTED") || (summary == null && vm.summaryLoading) -> listOf("胜率走势", "球员数据", "文字直播")
        else -> listOf("赛前模型", "球员数据", "文字直播")
    }
    var selectedTab by rememberSaveable(route.matchId) { mutableIntStateOf(0) }
    val tabIndex = selectedTab.coerceIn(0, tabs.lastIndex)

    val liveEntries = remember(vm.playByPlay, tabIndex, isNbaGame) {
        val pbp = vm.playByPlay
        if (isNbaGame && tabIndex == 2 && pbp != null) {
            val out = ArrayList<LiveListEntry>()
            var lastQuarter = -1
            for ((idx, p) in pbp.plays.withIndex()) {
                if (p.quarter != lastQuarter) {
                    out.add(LiveListEntry(key = "pbp_q_${p.quarter}_$idx", header = periodTitle(p.quarter)))
                    lastQuarter = p.quarter
                }
                out.add(LiveListEntry(key = "pbp_p_${p.id}", play = p))
            }
            out
        } else emptyList()
    }

    val listState = rememberLazyListState()

    SubPageScaffold(
        title = "${match.home.name} vs ${match.away.name}",
        onBack = onBack,
    ) { pad ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "scoreboard", contentType = "scoreboard") {
                ScoreboardCard(
                    match = match,
                    summary = summary,
                    point = if (hasCurve) points[vm.selectedIndex.coerceIn(0, points.lastIndex)] else null,
                    pregame = pregame,
                )
            }

            item(key = "seg_control", contentType = "seg") {
                LargeSegmentedControl(
                    options = tabs,
                    selectedIndex = tabIndex,
                    onSelected = { idx ->
                        if (idx != selectedTab) {
                            selectedTab = idx
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    backdrop = LocalContentBackdrop.current,
                )
            }

            when {
                !isNbaGame -> {
                    if (tabIndex == 0) {
                        item(key = "cba_score_data", contentType = "score_data") {
                            MatchScoreDataCard(match = match, sourceTag = "虎扑公开赛程")
                        }
                    } else {
                        item(key = "info_tab", contentType = "info") {
                            MatchInfoCard(match = match, sourceLabel = "虎扑公开赛程")
                        }
                    }
                }
                tabIndex == 0 -> {
                    when {
                        hasCurve -> {
                            item(key = "wp_curve_card", contentType = "wp_curve") {
                                WinProbReplayCard(
                                    route = route,
                                    points = points,
                                    index = vm.selectedIndex.coerceIn(0, points.lastIndex),
                                    match = match,
                                    onSelectIndex = { vm.selectPoint(it) },
                                    onSeekMinute = { vm.jumpToMinute(it) },
                                    onJumpEnd = { vm.jumpToEnd() },
                                    motionReduced = motionReduced,
                                )
                            }
                        }
                        pregame != null -> {
                            item(key = "pregame_card", contentType = "pregame") {
                                PregameProbCard(match = match, pregame = pregame)
                            }
                        }
                        vm.summaryLoading -> {
                            item(key = "wp_loading", contentType = "wp_loading") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .glassCard(26.dp)
                                        .padding(32.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText(
                                        "正在加载 ESPN 胜率与赛前数据…",
                                        style = TextStyle(color = colors.text2, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                    )
                                }
                            }
                        }
                        else -> {
                            item(key = "score_fallback_data", contentType = "score_data") {
                                MatchScoreDataCard(
                                    match = match,
                                    sourceTag = if (route.eventId != null) "ESPN 公开赛况" else "虎扑公开赛程",
                                )
                            }
                        }
                    }
                }
                tabIndex == 1 -> {
                    item(key = "ps_caption", contentType = "caption") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicText(
                                "ESPN 球员技术统计",
                                style = TextStyle(color = colors.text1, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 21.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                EspnBadge()
                                BasicText(
                                    if (vm.summaryLoading) "更新中…" else "刷新",
                                    style = TextStyle(color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Medium, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(role = Role.Button) { vm.retrySummary() }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                    val boxes = summary?.playerBoxes.orEmpty()
                    when {
                        boxes.isEmpty() && vm.summaryLoading -> {
                            item(key = "ps_loading", contentType = "loading") {
                                Box(
                                    modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(28.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText("正在加载球员技术统计…", style = TextStyle(color = colors.text2, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                                }
                            }
                        }
                        boxes.isEmpty() -> {
                            item(key = "ps_empty", contentType = "empty") {
                                Column(
                                    modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    BasicText(
                                        if (match.status == MatchStatus.NOT_STARTED) "比赛尚未开始，球员技术统计将在开赛后由 ESPN 提供。" else "ESPN 暂未提供本场比赛的球员技术统计。",
                                        style = TextStyle(color = colors.text2, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    BasicText(
                                        "重新加载",
                                        style = TextStyle(color = colors.accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable(role = Role.Button) { vm.retrySummary() }
                                            .padding(horizontal = 14.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                        else -> {
                            val teamStats = summary?.teamStats.orEmpty()
                            for (box in boxes) {
                                item(key = "ps_team_${box.teamEspnId}", contentType = "player_box") {
                                    TeamBoxScoreCard(
                                        box = box,
                                        onOpenPlayer = onOpenPlayer,
                                        onOpenTeam = if (route.isNba && box.teamEspnId.isNotBlank()) ({ onOpenTeam(box) }) else null,
                                    )
                                }
                            }
                            item(key = "ps_note", contentType = "note") {
                                BasicText(
                                    "球员数据来自 ESPN 公开比赛统计（boxscore），左列球员固定、右侧数据列可左右滑动；加粗行为首发球员。",
                                    style = TextStyle(color = colors.text3, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                    modifier = Modifier.padding(start = 4.dp, end = 4.dp),
                                )
                            }
                            if (teamStats.isNotEmpty()) {
                                item(key = "ps_team_compare", contentType = "team_compare") {
                                    TeamStatsCompareCard(
                                        items = teamStats,
                                        homeName = match.home.name,
                                        awayName = match.away.name,
                                        motionReduced = motionReduced,
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {
                    item(key = "live_source_header", contentType = "caption") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicText(
                                "虎扑中文文字直播",
                                style = TextStyle(color = colors.text2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                            )
                            BasicText(
                                if (vm.playByPlayLoading) "更新中…" else "刷新",
                                style = TextStyle(color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Medium, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(role = Role.Button) { vm.loadPlayByPlay(forceRefresh = true) }
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                    when {
                        vm.playByPlayLoading && vm.playByPlay == null -> {
                            item(key = "pbp_loading", contentType = "loading") {
                                Box(
                                    modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(28.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText("正在加载虎扑文字直播…", style = TextStyle(color = colors.text2, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                                }
                            }
                        }
                        vm.playByPlayError != null && vm.playByPlay == null -> {
                            item(key = "pbp_error", contentType = "error") {
                                ErrorRetryCard(message = vm.playByPlayError ?: "文字直播加载失败", onRetry = { vm.loadPlayByPlay(forceRefresh = true) })
                            }
                        }
                        liveEntries.isEmpty() -> {
                            item(key = "pbp_empty", contentType = "empty") {
                                Box(
                                    modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(28.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText("暂无文字直播记录（比赛开始后更新）", style = TextStyle(color = colors.text2, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                                }
                            }
                        }
                        else -> {
                            items(items = liveEntries, key = { it.key }, contentType = { if (it.header != null) "play_header" else "play_row" }) { entry ->
                                if (entry.header != null) {
                                    BasicText(
                                        entry.header,
                                        style = TextStyle(color = colors.text2, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                        modifier = Modifier.padding(start = 6.dp, top = 8.dp, bottom = 2.dp),
                                    )
                                } else {
                                    entry.play?.let { p -> HupuLivePlayRow(p) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun periodTitle(period: Int): String = when {
    period in 1..4 -> "第 $period 节"
    else -> "加时第 ${period - 4} 节"
}

@Composable
private fun ScoreboardCard(
    match: MatchItem,
    summary: WinProbSummary?,
    point: WinProbPoint?,
    pregame: PregameProb?,
) {
    val colors = LiquidTheme.colors
    val scoreText = when {
        point != null -> "${point.homeScore} : ${point.awayScore}"
        match.status == MatchStatus.NOT_STARTED -> "VS"
        match.home.score != null && match.away.score != null -> "${match.home.score} : ${match.away.score}"
        summary?.finalHomeScore != null && summary.finalAwayScore != null -> "${summary.finalHomeScore} : ${summary.finalAwayScore}"
        else -> "VS"
    }
    val badgeText = when {
        point != null && point.minute >= 47.99 -> "比赛结束 · 全场"
        point != null -> WinProbMath.periodLabel(point)
        match.status == MatchStatus.NOT_STARTED -> "${formatFullDateTime(match.startTimeMs)} 开赛"
        match.status == MatchStatus.LIVE -> match.liveStageText ?: match.statusDesc.ifBlank { "直播中" }
        else -> match.statusDesc.ifBlank { "已结束" }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(26.dp)
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        val leagueLine = buildString {
            append(match.leagueIntro.ifBlank { match.leagueName })
            if (match.status == MatchStatus.NOT_STARTED) append(" · 赛前")
        }
        BasicText(
            text = leagueLine,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            style = TextStyle(color = colors.text2, fontSize = 12.sp, textAlign = TextAlign.Center, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                MatchTeamBadge(logoUrl = match.home.logoUrl, teamName = match.home.name, size = 62.dp, cornerRadius = 21.dp)
                Spacer(Modifier.height(8.dp))
                BasicText(match.home.name, style = TextStyle(color = colors.text1, fontSize = 14.sp, fontWeight = FontWeight.Bold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1)
            }

            Column(
                modifier = Modifier.padding(horizontal = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BasicText(
                    text = scoreText,
                    style = TextStyle(
                        color = colors.text1,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum",
                        lineHeight = 41.sp,
                        letterSpacing = 0.sp,
                        lineHeightStyle = LiquidLineHeightStyle,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .background(colors.accentSoft, RoundedCornerShape(10.dp))
                        .padding(horizontal = 9.dp, vertical = 3.dp),
                ) {
                    BasicText(
                        text = badgeText,
                        style = TextStyle(color = colors.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                MatchTeamBadge(logoUrl = match.away.logoUrl, teamName = match.away.name, size = 62.dp, cornerRadius = 21.dp)
                Spacer(Modifier.height(8.dp))
                BasicText(match.away.name, style = TextStyle(color = colors.text1, fontSize = 14.sp, fontWeight = FontWeight.Bold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1)
            }
        }

        val hLines = summary?.homeLinescores.orEmpty().ifEmpty { match.homeLinescores }
        val aLines = summary?.awayLinescores.orEmpty().ifEmpty { match.awayLinescores }
        if (point != null) {
            val hCells = hLines.take(4).map { it.toString() } + List((4 - hLines.size).coerceAtLeast(0)) { "—" }
            val aCells = aLines.take(4).map { it.toString() } + List((4 - aLines.size).coerceAtLeast(0)) { "—" }
            val running = if (point.minute >= 47.99) hCells.zip(aCells) else WinProbMath.runningQuarterCells(hLines, aLines, point)
            val rHome = running.map { it.first }
            val rAway = running.map { it.second }
            QuarterTable(
                homeName = match.home.name,
                awayName = match.away.name,
                homeCells = rHome.ifEmpty { hCells },
                awayCells = rAway.ifEmpty { aCells },
                homeTotal = point.homeScore.toString(),
                awayTotal = point.awayScore.toString(),
            )
        } else if (hLines.isNotEmpty() || aLines.isNotEmpty()) {
            QuarterTable(
                homeName = match.home.name,
                awayName = match.away.name,
                homeCells = hLines.map { it.toString() },
                awayCells = aLines.map { it.toString() },
                homeTotal = (match.home.score ?: summary?.finalHomeScore ?: hLines.sum()).toString(),
                awayTotal = (match.away.score ?: summary?.finalAwayScore ?: aLines.sum()).toString(),
            )
        }

        if (pregame != null) {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) {
                Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        "赛前胜率",
                        style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        BasicText("ESPN", style = TextStyle(color = colors.text3, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                        BasicText("· 仅供参考", style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                    }
                }
                WinSummaryLine(
                    left = "${match.home.name} ${formatProbPct(pregame.homePct)}%",
                    right = "${match.away.name} ${formatProbPct(pregame.awayPct)}%",
                    leftColor = colors.accent,
                    rightColor = colors.awayBlue,
                )
                Spacer(Modifier.height(6.dp))
                TwoWayWinBar(pregame.homePct.toFloat(), heightDp = 8.dp)
            }
        }
    }
}

@Composable
private fun WinSummaryLine(left: String, right: String, leftColor: Color, rightColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        BasicText(left, style = TextStyle(color = leftColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum", lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1)
        BasicText(right, style = TextStyle(color = rightColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum", lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1)
    }
}

@Composable
private fun TwoWayWinBar(homePct: Float, heightDp: androidx.compose.ui.unit.Dp) {
    val colors = LiquidTheme.colors
    val frac = (homePct / 100f).coerceIn(0f, 1f)
    Box(
        Modifier
            .fillMaxWidth()
            .height(heightDp)
            .clip(RoundedCornerShape(heightDp / 2))
            .background(colors.awayBlue.copy(alpha = 0.42f)),
    ) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(frac).background(colors.accent))
        Box(
            Modifier
                .align(Alignment.Center)
                .width(1.5.dp)
                .height(heightDp)
                .background(Color.White.copy(alpha = 0.85f)),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WinProbReplayCard(
    route: MatchDetailRoute,
    points: List<WinProbPoint>,
    index: Int,
    match: MatchItem,
    onSelectIndex: (Int) -> Unit,
    onSeekMinute: (Double) -> Unit,
    onJumpEnd: () -> Unit,
    motionReduced: Boolean = false,
) {
    val colors = LiquidTheme.colors
    val pt = points[index.coerceIn(0, points.lastIndex)]
    val homePct = pt.homePct
    val awayPct = 100.0 - homePct
    val moments = remember(points, match.home.name, match.away.name) {
        WinProbMath.keyMoments(points, match.home.name, match.away.name)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(26.dp)
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            BasicText("实时胜率走势", style = TextStyle(color = colors.text1, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    if (match.status == MatchStatus.FINISHED) "历史全场回放" else "实时赛况",
                    style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                )
                EspnBadge()
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column {
                BasicText(f1(homePct) + "%", style = TextStyle(color = colors.accent, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum", lineHeight = 36.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                Spacer(Modifier.height(3.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Dot(colors.accent)
                    BasicText("${match.home.name}（主）", style = TextStyle(color = colors.text2, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                BasicText(f1(awayPct) + "%", style = TextStyle(color = colors.awayBlue, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum", lineHeight = 36.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                Spacer(Modifier.height(3.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicText("${match.away.name}（客）", style = TextStyle(color = colors.text2, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                    Dot(colors.awayBlue)
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        TwoWayWinBar(homePct.toFloat(), heightDp = 8.dp)

        Spacer(Modifier.height(14.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.innerFill, RoundedCornerShape(18.dp))
                .padding(6.dp),
        ) {
            WinProbCurveCanvas(
                points = points,
                index = index,
                accent = colors.accent,
                awayBlue = colors.awayBlue,
                textColor = colors.text1,
                labelColor = colors.text3,
                onSeekFraction = { frac -> onSeekMinute(frac * 48.0) },
            )
        }

        Spacer(Modifier.height(8.dp))
        LiquidSlider(
            value = { if (points.size > 1) index.toFloat() / (points.size - 1) else 0f },
            onValueChange = { frac -> onSelectIndex((frac * (points.size - 1)).roundToInt()) },
            valueRange = 0f..1f,
            visibilityThreshold = 0.0005f,
            backdrop = LocalContentBackdrop.current,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText("首节 12:00", style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1)
            BasicText(WinProbMath.periodLabel(pt), style = TextStyle(color = colors.text1, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1)
            BasicText(
                "跳至终场 ›",
                style = TextStyle(color = colors.accent, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                maxLines = 1,
                modifier = Modifier.clickable(role = Role.Button, onClick = onJumpEnd).padding(vertical = 4.dp).padding(start = 8.dp),
            )
        }

        if (moments.isNotEmpty()) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (m in moments) {
                    val active = abs(m.pointIndex - index) < 6
                    Box(
                        modifier = Modifier
                            .pressScaleFeedback(targetScale = 0.90f, enabled = !motionReduced)
                            .then(
                                if (active) Modifier.tintedGlassButton(RoundedCornerShape(14.dp))
                                else Modifier.solidGlassButton(RoundedCornerShape(14.dp), fillColor = colors.innerFill),
                            )
                            .clickable(role = Role.Button, onClick = { onSelectIndex(m.pointIndex) })
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        BasicText(
                            text = "${m.sub} · ${m.label}",
                            style = TextStyle(
                                color = if (active) colors.accent else colors.text2,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 16.sp,
                                letterSpacing = 0.sp,
                                lineHeightStyle = LiquidLineHeightStyle,
                            ),
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .background(colors.innerFill, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            BasicText(
                "${match.away.name} ${pt.awayScore} - ${pt.homeScore} ${match.home.name} · 主胜 ${f1(pt.homePct)}%",
                style = TextStyle(color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum", lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            )
            Spacer(Modifier.height(3.dp))
            BasicText(
                pt.text,
                style = TextStyle(color = colors.text1, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            )
            Spacer(Modifier.height(3.dp))
            BasicText(
                "ESPN play-by-play 原始记录 · 对应比赛时钟 ${if (pt.minute >= 47.99) "0:00" else WinProbMath.formatClockDisplay(pt.clock)}",
                style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                maxLines = 1,
            )
        }

        BasicText(
            text = "数据来自 ESPN 公开赛况接口（event ${route.eventId.orEmpty()}，共 ${points.size} 个有效回合采样点）。拖动滑块或在曲线上左右滑动，可同步回看当时的比分、节次与胜率变化。胜率模型仅供参考。",
            style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}

@Composable
private fun WinProbCurveCanvas(
    points: List<WinProbPoint>,
    index: Int,
    accent: Color,
    awayBlue: Color,
    textColor: Color,
    labelColor: Color,
    onSeekFraction: (Float) -> Unit,
) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val labelPaint = remember(labelColor.toArgb()) {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = labelColor.toArgb()
            textSize = with(density) { 9.sp.toPx() }
        }
    }
    labelPaint.color = labelColor.toArgb()

    val seekCb by rememberUpdatedState(onSeekFraction)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .pointerInput(points) {
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downPos = down.position
                    var mode = 0
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        val isUp = change.changedToUpIgnoreConsumed() || (event.type == PointerEventType.Release && !change.pressed)
                        if (!change.pressed && !isUp) break
                        val dx = change.position.x - downPos.x
                        val dy = change.position.y - downPos.y
                        if (isUp) {
                            if (mode == 0 && !change.isConsumed && size.width > 0) {
                                seekCb((change.position.x / size.width).coerceIn(0f, 1f))
                            }
                            break
                        }
                        if (mode == 0 && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                            mode = if (abs(dx) > abs(dy)) 1 else -1
                        }
                        if (mode == -1) break
                        if (mode == 1) {
                            change.consume()
                            if (size.width > 0) seekCb((change.position.x / size.width).coerceIn(0f, 1f))
                        }
                    }
                }
            },
    ) {
        val padL = 30.dp.toPx()
        val padR = 12.dp.toPx()
        val padT = 12.dp.toPx()
        val padB = 24.dp.toPx()
        val pw = (size.width - padL - padR).coerceAtLeast(1f)
        val ph = (size.height - padT - padB).coerceAtLeast(1f)

        fun xOf(m: Double) = (padL + (m.coerceIn(0.0, 48.0) / 48.0) * pw).toFloat()
        fun yOf(hp: Double) = (padT + (1f - (hp.coerceIn(0.0, 100.0) / 100.0)) * ph).toFloat()

        val gridColor = Color(110, 120, 145, 255).copy(alpha = 0.14f)
        for (v in listOf(0, 25, 50, 75, 100)) {
            val y = yOf(v.toDouble())
            if (v == 50) {
                val seg = pw / 28f
                for (s in 0 until 28 step 2) {
                    drawLine(
                        color = Color(110, 120, 145).copy(alpha = 0.45f),
                        start = Offset(padL + seg * s, y),
                        end = Offset(padL + seg * (s + 1), y),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
            } else {
                drawLine(color = gridColor, start = Offset(padL, y), end = Offset(padL + pw, y), strokeWidth = 1.dp.toPx())
            }
        }

        for (m in listOf(12.0, 24.0, 36.0)) {
            val x = xOf(m)
            val seg = ph / 24f
            for (s in 0 until 24 step 2) {
                drawLine(
                    color = Color(110, 120, 145).copy(alpha = 0.18f),
                    start = Offset(x, padT + seg * s),
                    end = Offset(x, padT + seg * (s + 1)),
                    strokeWidth = 1.dp.toPx(),
                )
            }
        }

        val linePath = Path()
        val areaPath = Path()
        points.forEachIndexed { i, p ->
            val x = xOf(p.minute)
            val y = yOf(p.homePct)
            if (i == 0) {
                linePath.moveTo(x, y)
                areaPath.moveTo(x, padT + ph)
                areaPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                areaPath.lineTo(x, y)
            }
        }
        if (points.isNotEmpty()) {
            val last = points.last()
            areaPath.lineTo(xOf(last.minute), padT + ph)
            areaPath.close()
            drawPath(
                path = areaPath,
                brush = Brush.verticalGradient(
                    colors = listOf(accent.copy(alpha = 0.24f), accent.copy(alpha = 0.01f)),
                    startY = padT,
                    endY = padT + ph,
                ),
            )
            drawPath(
                path = linePath,
                color = accent,
                style = Stroke(width = 2.4.dp.toPx()),
            )
        }

        val cur = points.getOrNull(index.coerceIn(0, (points.size - 1).coerceAtLeast(0)))
        if (cur != null) {
            val cx = xOf(cur.minute)
            drawLine(
                color = textColor.copy(alpha = 0.5f),
                start = Offset(cx, padT),
                end = Offset(cx, padT + ph),
                strokeWidth = 1.2.dp.toPx(),
            )
            drawCircle(color = accent, radius = 4.5.dp.toPx(), center = Offset(cx, yOf(cur.homePct)))
            drawCircle(color = Color.White, radius = 4.5.dp.toPx(), center = Offset(cx, yOf(cur.homePct)), style = Stroke(1.8.dp.toPx()))
            drawCircle(color = awayBlue, radius = 4.dp.toPx(), center = Offset(cx, yOf(100.0 - cur.homePct)))
        }

        val nc = drawContext.canvas.nativeCanvas
        labelPaint.textAlign = android.graphics.Paint.Align.RIGHT
        nc.drawText("100", padL - 4.dp.toPx(), yOf(100.0) + 3.dp.toPx(), labelPaint)
        nc.drawText("50", padL - 4.dp.toPx(), yOf(50.0) + 3.dp.toPx(), labelPaint)
        nc.drawText("0", padL - 4.dp.toPx(), yOf(0.0) + 3.dp.toPx(), labelPaint)


        for (m in listOf(0, 12, 24, 36, 48)) {
            val alignX = when (m) {
                0 -> padL + 4.dp.toPx()
                48 -> padL + pw - 4.dp.toPx()
                else -> xOf(m.toDouble())
            }
            labelPaint.textAlign = when (m) {
                0 -> android.graphics.Paint.Align.LEFT
                48 -> android.graphics.Paint.Align.RIGHT
                else -> android.graphics.Paint.Align.CENTER
            }
            nc.drawText("${m}分", alignX, size.height - 4.dp.toPx(), labelPaint)
        }
    }
}

@Composable
private fun PregameProbCard(match: MatchItem, pregame: PregameProb?) {
    val colors = LiquidTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(26.dp)
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            BasicText("赛前模型预测胜率", style = TextStyle(color = colors.text1, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicText(if (match.status == MatchStatus.NOT_STARTED) "未开赛" else "赛前模型", style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                EspnBadge()
            }
        }
        if (pregame == null) {
            BasicText(
                "正在加载 ESPN 赛前模型预测…",
                style = TextStyle(color = colors.text2, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                modifier = Modifier.padding(vertical = 12.dp),
            )
            return@Column
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                BasicText(formatProbPct(pregame.homePct) + "%", style = TextStyle(color = colors.accent, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum", lineHeight = 36.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                Spacer(Modifier.height(3.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Dot(colors.accent)
                    BasicText("${match.home.name}（主）", style = TextStyle(color = colors.text2, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                BasicText(formatProbPct(pregame.awayPct) + "%", style = TextStyle(color = colors.awayBlue, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum", lineHeight = 36.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                Spacer(Modifier.height(3.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicText("${match.away.name}（客）", style = TextStyle(color = colors.text2, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                    Dot(colors.awayBlue)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        TwoWayWinBar(pregame.homePct.toFloat(), heightDp = 8.dp)
        Spacer(Modifier.height(16.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.innerFill, RoundedCornerShape(14.dp))
                .padding(12.dp),
        ) {
            BasicText("ESPN 赛前模型口径说明", style = TextStyle(color = colors.text1, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
            Spacer(Modifier.height(6.dp))
            BasicText(
                "上方概率来自 ESPN 赛前比赛预测模型（Matchup Predictor）给出的主客队获胜概率预测，仅展示 ESPN 公开模型数值。",
                style = TextStyle(color = colors.text2, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            )
        }
        BasicText(
            "说明：部分场次 ESPN 不提供赛前模型预测值，此时不展示概率。开赛时间（北京时间）：${formatFullDateTime(match.startTimeMs)} · 模型预测仅供观赛参考。",
            style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}

@Composable
private fun QuarterTable(
    homeName: String,
    awayName: String,
    homeCells: List<String>,
    awayCells: List<String>,
    homeTotal: String,
    awayTotal: String,
) {
    val colors = LiquidTheme.colors
    val count = maxOf(homeCells.size, awayCells.size).coerceAtLeast(4)
    val hVals = homeCells.take(count) + List((count - homeCells.size).coerceAtLeast(0)) { "—" }
    val aVals = awayCells.take(count) + List((count - awayCells.size).coerceAtLeast(0)) { "—" }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp)
            .background(colors.innerFill, RoundedCornerShape(14.dp))
            .padding(horizontal = 4.dp, vertical = 8.dp),
    ) {
        QuarterTableRow("球队", (1..count).map { "${it}节" }, "总分", header = true)
        Spacer(Modifier.height(4.dp))
        QuarterTableRow(homeName, hVals, homeTotal, header = false)
        Spacer(Modifier.height(4.dp))
        QuarterTableRow(awayName, aVals, awayTotal, header = false)
    }
}

@Composable
private fun QuarterTableRow(label: String, values: List<String>, total: String, header: Boolean) {
    val colors = LiquidTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            label,
            modifier = Modifier.weight(1.5f),
            style = TextStyle(
                color = if (header) colors.text3 else colors.text1,
                fontSize = if (header) 11.sp else 12.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
                fontWeight = if (header) FontWeight.Normal else FontWeight.SemiBold,
                letterSpacing = 0.sp,
                lineHeightStyle = LiquidLineHeightStyle,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        values.forEach { v ->
            BasicText(
                v,
                modifier = Modifier.weight(1f),
                style = TextStyle(
                    color = if (header) colors.text3 else colors.text2,
                    fontSize = if (header) 11.sp else 12.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center,
                    fontFeatureSettings = "tnum",
                    letterSpacing = 0.sp,
                    lineHeightStyle = LiquidLineHeightStyle,
                ),
                maxLines = 1,
            )
        }
        BasicText(
            total,
            modifier = Modifier.weight(1.15f),
            style = TextStyle(
                color = if (header) colors.text3 else colors.text1,
                fontSize = if (header) 11.sp else 12.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
                letterSpacing = 0.sp,
                lineHeightStyle = LiquidLineHeightStyle,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun HupuLivePlayRow(p: HupuLivePlay) {
    val colors = LiquidTheme.colors
    if (p.note) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.innerFill, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                p.text,
                style = TextStyle(color = colors.text2, fontSize = 13.sp, fontWeight = if (p.important) FontWeight.SemiBold else FontWeight.Normal, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        return
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(18.dp)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            modifier = Modifier.width(46.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BasicText(
                p.clock.ifBlank { "—" },
                style = TextStyle(color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum", lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                maxLines = 1,
            )
            if (p.team.isNotBlank()) {
                BasicText(
                    p.team,
                    style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                p.text,
                style = TextStyle(
                    color = colors.text1,
                    fontSize = 14.sp,
                    fontWeight = if (p.important) FontWeight.SemiBold else FontWeight.Normal,
                    lineHeight = 20.sp,
                    letterSpacing = 0.sp,
                    lineHeightStyle = LiquidLineHeightStyle,
                ),
            )
            if (p.score.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                BasicText(
                    "比分 ${p.score}",
                    style = TextStyle(color = colors.text3, fontSize = 12.sp, fontFeatureSettings = "tnum", lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                )
            }
        }
    }
}

@Composable
private fun MatchScoreDataCard(match: MatchItem, sourceTag: String) {
    val colors = LiquidTheme.colors
    val hs = match.home.score
    val as_ = match.away.score
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(26.dp)
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText("比分与赛果数据", style = TextStyle(color = colors.text1, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
            Box(
                modifier = Modifier.background(colors.innerFill, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                BasicText(sourceTag, style = TextStyle(color = colors.text2, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
            }
        }

        if (hs != null && as_ != null) {
            val total = (hs + as_).coerceAtLeast(1)
            val homeShare = hs * 100.0 / total
            val awayShare = 100.0 - homeShare
            val resultText = when {
                match.status == MatchStatus.FINISHED -> when {
                    hs > as_ -> "${match.home.name} 获胜，净胜 ${hs - as_} 分"
                    as_ > hs -> "${match.away.name} 获胜，净胜 ${as_ - hs} 分"
                    else -> "双方战平"
                }
                match.status == MatchStatus.LIVE -> "比赛进行中 · ${match.liveStageText ?: match.statusDesc.ifBlank { "直播中" }}"
                else -> "当前比分 ${hs} : ${as_}"
            }
            BasicText(
                resultText,
                style = TextStyle(color = colors.text1, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            )
            TwoWayWinBar(homeShare.toFloat(), heightDp = 8.dp)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                BasicText(
                    "${match.home.name} 得分占比 ${formatProbPct(homeShare)}%",
                    style = TextStyle(color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                BasicText(
                    "${match.away.name} ${formatProbPct(awayShare)}%",
                    style = TextStyle(color = colors.awayBlue, fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(6.dp))
            BasicText(
                "注：条形表示两队全场得分占总得分的比例，仅反映比分构成。",
                style = TextStyle(color = colors.text3, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            )
            Spacer(Modifier.height(10.dp))
        } else {
            BasicText(
                "开赛时间（北京时间）：${formatFullDateTime(match.startTimeMs)}，当前${match.statusDesc.ifBlank { "未开始" }}。",
                style = TextStyle(color = colors.text2, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            )
        }

        val rows = listOf(
            "全场比分" to (if (hs != null && as_ != null) "$hs : $as_" else "—"),
            "分差" to (if (hs != null && as_ != null) "${abs(hs - as_)} 分" else "—"),
            "赛事名称" to match.leagueIntro.ifBlank { match.leagueName },
            "当前状态" to (match.liveStageText ?: match.statusDesc.ifBlank { "未开始" }),
            "开赛时间" to formatFullDateTime(match.startTimeMs),
        )
        rows.forEachIndexed { idx, (k, v) ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(k, style = TextStyle(color = colors.text3, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), modifier = Modifier.weight(1f))
                Spacer(Modifier.width(12.dp))
                BasicText(v, style = TextStyle(color = colors.text1, fontSize = 14.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.End, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), modifier = Modifier.weight(1.4f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (idx < rows.lastIndex) Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
        }
    }
}

@Composable
private fun MatchInfoCard(match: MatchItem, sourceLabel: String) {
    val colors = LiquidTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(26.dp)
            .padding(16.dp),
    ) {
        BasicText("场次信息", style = TextStyle(color = colors.text1, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
        Spacer(Modifier.height(8.dp))
        val rows = listOf(
            "赛事阶段" to match.leagueIntro.ifBlank { match.leagueName },
            "开赛时间（北京时间）" to formatFullDateTime(match.startTimeMs),
            "当前状态" to (match.liveStageText ?: match.statusDesc),
            "比分数据" to (if (match.home.score != null && match.away.score != null) "${match.home.score} : ${match.away.score}" else "—"),
            "主队 / 客队" to "${match.home.name} / ${match.away.name}",
            "数据来源" to sourceLabel,
        )
        rows.forEachIndexed { idx, (k, v) ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                BasicText(k, style = TextStyle(color = colors.text3, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.width(12.dp))
                BasicText(v, style = TextStyle(color = colors.text1, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), modifier = Modifier.weight(1.4f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (idx < rows.lastIndex) Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
        }
    }
}

@Composable
private fun EspnBadge() {
    val colors = LiquidTheme.colors
    Box(
        modifier = Modifier
            .background(colors.innerFill, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        BasicText("ESPN", style = TextStyle(color = colors.text1, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
    }
}

@Composable
private fun Dot(color: Color) {
    Box(Modifier.size(7.dp).background(color, RoundedCornerShape(percent = 50)))
}

@Composable
private fun TeamBoxScoreCard(
    box: TeamBoxScore,
    onOpenPlayer: (String) -> Unit = {},
    onOpenTeam: (() -> Unit)? = null,
) {
    val colors = LiquidTheme.colors
    val hScroll = rememberScrollState()
    val activePlayers = box.players.filter { !it.didNotPlay }
    val dnpPlayers = box.players.filter { it.didNotPlay }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(20.dp)
            .padding(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (onOpenTeam != null) Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, onClick = onOpenTeam)
                    else Modifier
                )
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                MatchTeamBadge(logoUrl = box.teamLogoUrl, teamName = box.teamName, size = 24.dp)
                Spacer(Modifier.width(8.dp))
                BasicText(
                    box.teamName,
                    style = TextStyle(color = colors.text1, fontSize = 15.sp, fontWeight = FontWeight.Bold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            if (onOpenTeam != null) {
                Column(horizontalAlignment = Alignment.End) {
                    BasicText(
                        "上场 ${activePlayers.size} 人",
                        style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(2.dp))
                    BasicText(
                        "赛程阵容 ›",
                        style = TextStyle(color = colors.accent, fontSize = 11.sp, fontWeight = FontWeight.Medium, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                    )
                }
            } else {
                BasicText(
                    "上场 ${activePlayers.size} 人",
                    style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.innerFill, RoundedCornerShape(14.dp))
                .padding(horizontal = 8.dp, vertical = 8.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BoxScorePlayerCell(jersey = "", name = "球员", color = colors.text3, bold = true)
                Row(
                    modifier = Modifier.weight(1f).horizontalScroll(hScroll),
                ) {
                    box.columns.forEach { col ->
                        BasicText(
                            text = EspnMatchMapping.boxColumnLabelCn(col),
                            modifier = Modifier.width(boxColWidth(col)),
                            style = TextStyle(color = colors.text3, fontSize = 11.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
            Spacer(Modifier.height(4.dp))

            activePlayers.forEach { p ->
                Row(modifier = Modifier.fillMaxWidth().height(34.dp), verticalAlignment = Alignment.CenterVertically) {
                    BoxScorePlayerCell(
                        jersey = p.jersey,
                        name = p.nameCn ?: p.name,
                        color = if (p.starter) colors.text1 else colors.text2,
                        bold = p.starter,
                        onClick = if (p.athleteId.isNotBlank()) ({ onOpenPlayer(p.athleteId) }) else null,
                    )
                    Row(
                        modifier = Modifier.weight(1f).horizontalScroll(hScroll),
                    ) {
                        box.columns.forEachIndexed { idx, col ->
                            BasicText(
                                text = p.stats.getOrElse(idx) { "—" },
                                modifier = Modifier.width(boxColWidth(col)),
                                style = TextStyle(
                                    color = if (col == "PTS") colors.accent else if (p.starter) colors.text1 else colors.text2,
                                    fontSize = 12.sp,
                                    fontWeight = if (col == "PTS" || p.starter) FontWeight.SemiBold else FontWeight.Normal,
                                    textAlign = TextAlign.Center,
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

            Spacer(Modifier.height(2.dp))
            Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth().height(32.dp), verticalAlignment = Alignment.CenterVertically) {
                BoxScorePlayerCell(jersey = "", name = "总计", color = colors.text1, bold = true)
                Row(modifier = Modifier.weight(1f).horizontalScroll(hScroll)) {
                    box.columns.forEachIndexed { idx, col ->
                        BasicText(
                            text = box.totals.getOrElse(idx) { "—" },
                            modifier = Modifier.width(boxColWidth(col)),
                            style = TextStyle(color = colors.text1, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, fontFeatureSettings = "tnum", lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        if (dnpPlayers.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            BasicText(
                "未上场：" + dnpPlayers.joinToString("、") { p -> val dn = p.nameCn ?: p.name; if (p.jersey.isNotBlank()) "$dn (#${p.jersey})" else dn },
                style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            )
        }
    }
}

@Composable
private fun BoxScorePlayerCell(jersey: String, name: String, color: Color, bold: Boolean, onClick: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .width(140.dp)
            .then(
                if (onClick != null) Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClick = onClick)
                else Modifier
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = jersey.ifBlank { " " },
            modifier = Modifier.width(18.dp),
            style = TextStyle(color = color.copy(alpha = 0.8f), fontSize = 11.sp, fontFeatureSettings = "tnum", lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            maxLines = 1,
        )
        BasicText(
            text = name,
            modifier = Modifier.weight(1f),
            style = TextStyle(color = color, fontSize = 12.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TeamStatsCompareCard(items: List<TeamStatItem>, homeName: String, awayName: String, motionReduced: Boolean = false) {
    val colors = LiquidTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(horizontal = 12.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    "两队数据对比",
                    style = TextStyle(color = colors.text1, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    maxLines = 1,
                )
                BasicText(
                    "ESPN",
                    style = TextStyle(color = colors.text3, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    maxLines = 1,
                )
            }

            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    homeName,
                    modifier = Modifier.weight(1f),
                    style = TextStyle(color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                BasicText(
                    "指标",
                    style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    maxLines = 1,
                )
                BasicText(
                    awayName,
                    modifier = Modifier.weight(1f),
                    style = TextStyle(color = colors.awayBlue, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp, textAlign = TextAlign.End, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.height(6.dp))
            items.forEachIndexed { idx, item ->
                val total = item.homeVal + item.awayVal
                val targetFrac = if (total > 0.0) (item.homeVal / total).toFloat().coerceIn(0f, 1f) else 0.5f
                val animFrac = animateFloatAsState(
                    targetValue = targetFrac,
                    animationSpec = tween(500, easing = FastOutSlowInEasing),
                    label = "teamStatBarFrac",
                )
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth().height(22.dp), verticalAlignment = Alignment.CenterVertically) {
                        BasicText(
                            item.homeText,
                            modifier = Modifier.width(44.dp),
                            style = TextStyle(color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum", lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                            maxLines = 1,
                        )
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            BasicText(
                                item.label,
                                style = TextStyle(color = colors.text2, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                maxLines = 1,
                            )
                        }
                        BasicText(
                            item.awayText,
                            modifier = Modifier.width(44.dp),
                            style = TextStyle(color = colors.awayBlue, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum", lineHeight = 18.sp, textAlign = TextAlign.End, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                    ) {
                        val f = if (motionReduced) targetFrac else animFrac.value
                        val hw = (size.width * f).coerceIn(0f, size.width)
                        drawRect(color = colors.awayBlue, topLeft = Offset.Zero, size = Size(size.width, size.height))
                        if (hw > 0f) drawRect(color = colors.accent, topLeft = Offset.Zero, size = Size(hw, size.height))
                    }
                    if (idx < items.lastIndex) Spacer(Modifier.height(6.dp))
                }
            }
        }
        BasicText(
            "统计来自 ESPN boxscore，左右分别对应主队与客队",
            style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 2.dp),
        )
    }
}

private fun boxColWidth(col: String): androidx.compose.ui.unit.Dp =
    if (col == "FG" || col == "3PT" || col == "FT") 48.dp else 38.dp
