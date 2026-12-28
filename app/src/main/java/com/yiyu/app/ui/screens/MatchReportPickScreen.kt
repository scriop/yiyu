package com.yiyu.app.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yiyu.app.data.AppRepository
import com.yiyu.app.data.MatchFilterLogic
import com.yiyu.app.data.MatchItem
import com.yiyu.app.data.MatchStatus
import com.yiyu.app.poster.buildLeagueChips
import com.yiyu.app.poster.buildReportRows
import com.yiyu.app.poster.filterReportByLeague
import com.yiyu.app.poster.renderReportPoster
import com.yiyu.app.poster.toggleMatchInSelection
import com.yiyu.app.poster.toggleSelectAllVisible
import com.yiyu.app.ui.components.AppIcon
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.LiquidDialogButton
import com.yiyu.app.ui.components.LiquidToastBus
import com.yiyu.app.ui.components.MatchTeamBadge
import com.yiyu.app.ui.components.ColoredScoreText
import com.yiyu.app.ui.components.PosterPreviewDialog
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.components.formatClockHm
import com.yiyu.app.ui.components.liquidRowPress
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.glassCapsule
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.liquidglass.solidGlassButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.CancellationException

private fun rpStyle(color: Color, sp: Int, lh: Int, weight: FontWeight = FontWeight.Normal): TextStyle = TextStyle(
    color = color,
    fontSize = sp.sp,
    fontWeight = weight,
    lineHeight = lh.sp,
    letterSpacing = 0.sp,
    lineHeightStyle = LiquidLineHeightStyle,
)

private fun reportDateLabel(day: String, candidates: List<MatchItem>): String {
    val tz = TimeZone.getTimeZone("Asia/Shanghai")
    val sdfIn = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).apply { timeZone = tz; isLenient = false }
    val parsedMs: Long? = runCatching { sdfIn.parse(day)?.time }.getOrNull()
        ?: candidates.firstOrNull()?.startTimeMs?.takeIf { it > 0 }
    if (parsedMs == null) return day.ifBlank { "赛程战报" }
    return SimpleDateFormat("M月d日 EEEE", Locale.CHINA).apply { timeZone = tz }.format(Date(parsedMs))
}

@Composable
fun MatchReportPickScreen(
    day: String,
    matchIdsCsv: String,
    repo: AppRepository,
    onBack: () -> Unit,
) {
    val colors = LiquidTheme.colors
    val context = LocalContext.current

    var allMatches by remember { mutableStateOf<List<MatchItem>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        var list = repo.loadAllMatches(false).getOrDefault(emptyList())
        if (list.isEmpty()) list = repo.loadAllMatches(true).getOrDefault(emptyList())
        allMatches = list
        loaded = true
    }

    val candidates = remember(day, matchIdsCsv, allMatches) {
        val ids = matchIdsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (ids.isNotEmpty()) {
            val byId = allMatches.associateBy { it.matchId }
            val mapped = ids.mapNotNull { byId[it] }
            if (mapped.isNotEmpty()) mapped else allMatches.filter { it.matchId in ids.toSet() }
        } else {
            allMatches.filter { MatchFilterLogic.formatBjDay(it.startTimeMs) == day }.distinctBy { it.matchId }
        }
    }

    var selectedIds by remember(day, matchIdsCsv) { mutableStateOf<List<String>>(emptyList()) }
    var initialized by remember(day, matchIdsCsv) { mutableStateOf(false) }
    LaunchedEffect(candidates) {
        if (!initialized && candidates.isNotEmpty()) {
            selectedIds = candidates.take(8).map { it.matchId }
            initialized = true
        }
    }

    var leagueChip by remember(day) { mutableStateOf("全部") }
    val chips = remember(candidates) { buildLeagueChips(candidates) }
    LaunchedEffect(chips) {
        if (leagueChip !in chips) leagueChip = "全部"
    }
    val visibleMatches = remember(candidates, leagueChip) { filterReportByLeague(candidates, leagueChip) }
    val selectedSet = selectedIds.toSet()
    val allVisibleSelected = visibleMatches.isNotEmpty() && visibleMatches.all { it.matchId in selectedSet }

    var showPreview by remember { mutableStateOf(false) }
    var bmp by remember { mutableStateOf<Bitmap?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }

    LaunchedEffect(showPreview, tick) {
        if (showPreview && bmp == null) {
            loading = true
            error = false
            try {
                val rows = buildReportRows(candidates, selectedIds.toSet())
                val dateLabel = reportDateLabel(day, candidates)
                val rendered = renderReportPoster(context, rows, dateLabel, candidates.size, dark = colors.isDark)
                bmp = rendered
                loading = false
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                error = true
                loading = false
            }
        }
    }

    if (showPreview) {
        PosterPreviewDialog(
            title = "分享战报图",
            bitmap = bmp,
            loading = loading,
            error = error,
            fileNameHint = "战报_${day}",
            onRetry = {
                bmp = null
                tick++
            },
            onDismiss = { showPreview = false },
        )
    }

    SubPageScaffold(
        title = "选择战报比赛",
        onBack = onBack,
        rightAction = { _ ->
            Box(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .widthIn(min = 84.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .let { m ->
                        if (candidates.isNotEmpty()) {
                            m.liquidRowPress(RoundedCornerShape(10.dp), role = Role.Button) {
                                val (next, tip) = toggleSelectAllVisible(
                                    selectedIds,
                                    visibleMatches.map { it.matchId },
                                )
                                selectedIds = next
                                if (tip != null) LiquidToastBus.show(tip)
                            }
                        } else m
                    },
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = if (allVisibleSelected) "取消本页" else "全选本页",
                    style = rpStyle(colors.accentText, 14, 20, FontWeight.Medium),
                    maxLines = 1,
                )
            }
        },
        bottomBar = { _ ->
            LiquidDialogButton(
                text = "生成选中 ${selectedIds.size} 场战报",
                primary = true,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (selectedIds.isEmpty()) {
                        LiquidToastBus.show("请至少选择 1 场比赛")
                    } else {
                        bmp = null
                        error = false
                        showPreview = true
                    }
                },
            )
        },
    ) { pad ->
        Column(modifier = Modifier.fillMaxSize().padding(top = pad.calculateTopPadding())) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .glassCard(20.dp)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    BasicText(
                        text = "${day.ifBlank { "当日" }} · 候选 ${candidates.size} 场",
                        modifier = Modifier.weight(1f),
                        style = rpStyle(colors.text1, 15, 20, FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(8.dp))
                    BasicText(
                        text = "已选 ${selectedIds.size} 场",
                        style = rpStyle(colors.accentText, 15, 20, FontWeight.SemiBold),
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(6.dp))
                BasicText(
                    text = "切联赛筛选不会清空已勾选的场次，战报最多可选 12 场。",
                    style = rpStyle(colors.text3, 12, 16, FontWeight.Normal),
                    maxLines = 1,
                )
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                chips.forEach { label ->
                    val active = label == leagueChip
                    Box(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(percent = 50))
                            .liquidRowPress(CapsuleShape, role = Role.Tab) { leagueChip = label },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .height(34.dp)
                                .then(if (active) Modifier.solidGlassButton() else Modifier.glassCapsule(backdrop = null))
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText(
                                text = label,
                                style = rpStyle(if (active) colors.accentText else colors.text1, 13, 18, FontWeight.SemiBold),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = pad.calculateBottomPadding()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!loaded) {
                    item(key = "report_loading") {
                        BasicText(
                            text = "正在加载赛程…",
                            modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                            style = rpStyle(colors.text2, 15, 22, FontWeight.Normal),
                        )
                    }
                } else if (visibleMatches.isEmpty()) {
                    item(key = "report_empty") {
                        BasicText(
                            text = if (candidates.isEmpty()) "当日暂无候选比赛" else "该联赛当前无候选比赛",
                            modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                            style = rpStyle(colors.text2, 15, 22, FontWeight.Normal),
                        )
                    }
                } else {
                    items(visibleMatches, key = { it.matchId }) { m ->
                        val isSel = m.matchId in selectedSet
                        val centerTxt = if (m.status == MatchStatus.NOT_STARTED) formatClockHm(m.startTimeMs)
                            else "${m.home.score ?: 0}:${m.away.score ?: 0}"
                        val stTxt = when (m.status) {
                            MatchStatus.NOT_STARTED -> "未开始"
                            MatchStatus.FINISHED -> "完赛"
                            MatchStatus.LIVE -> m.liveStageText?.takeIf { s -> s.isNotBlank() } ?: m.statusDesc.ifBlank { "直播中" }
                            else -> m.statusDesc
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 68.dp)
                                .glassCard(20.dp)
                                .liquidRowPress(RoundedCornerShape(20.dp), role = Role.Checkbox) {
                                    val (next, tip) = toggleMatchInSelection(selectedIds, m.matchId)
                                    selectedIds = next
                                    if (tip != null) LiquidToastBus.show(tip)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(if (isSel) colors.accentFill else Color.Transparent)
                                    .border(if (isSel) 0.dp else 1.5.dp, if (isSel) colors.accentFill else colors.text3, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSel) {
                                    AppIcon(pathData = AppIcons.Check, tint = Color.White, size = 14.dp, strokeWidth = 2.4f)
                                }
                            }
                            Spacer(Modifier.width(10.dp))

                            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                MatchTeamBadge(logoUrl = m.home.logoUrl, teamName = m.home.name, size = 28.dp)
                                Spacer(Modifier.width(6.dp))
                                BasicText(
                                    text = m.home.name,
                                    style = rpStyle(colors.text1, 14, 20, FontWeight.Medium),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Box(modifier = Modifier.width(96.dp), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    ColoredScoreText(
                                        text = centerTxt,
                                        color = colors.text1,
                                        mutedColor = colors.text2,
                                        fontSize = 20.sp,
                                        lineHeight = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        enabled = m.status != MatchStatus.NOT_STARTED && m.home.score != null && m.away.score != null,
                                    )
                                    BasicText(
                                        text = stTxt,
                                        style = rpStyle(if (m.status == MatchStatus.LIVE) colors.accentText else colors.text3, 11, 13, FontWeight.Normal),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BasicText(
                                    text = m.away.name,
                                    style = rpStyle(colors.text1, 14, 20, FontWeight.Medium),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.width(6.dp))
                                MatchTeamBadge(logoUrl = m.away.logoUrl, teamName = m.away.name, size = 28.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}

private val CapsuleShape = RoundedCornerShape(percent = 50)
