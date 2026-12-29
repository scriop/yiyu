package com.yiyu.app.ui.screens

import android.graphics.Bitmap
import android.graphics.Paint
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.yiyu.app.data.EspnMatchMapping
import com.yiyu.app.data.NbaPlayerCareerSeason
import com.yiyu.app.data.NbaPlayerDetail
import com.yiyu.app.data.NbaPlayerGameLogItem
import com.yiyu.app.data.NbaPlayerProfile
import com.yiyu.app.data.NbaPlayerSeasonAverages
import com.yiyu.app.data.SettingsStore
import com.yiyu.app.data.ShotChartMath
import com.yiyu.app.data.ShotPoint
import com.yiyu.app.data.TeamDirectory
import com.yiyu.app.data.decodeRecentEntries
import com.yiyu.app.data.playerGameLogToMatchRoute
import com.yiyu.app.poster.buildPlayerSeasonData
import com.yiyu.app.poster.renderPlayerSeasonPoster
import com.yiyu.app.ui.components.AppIcon
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.ErrorRetryCard
import com.yiyu.app.ui.components.ColoredScoreText
import com.yiyu.app.ui.components.LiquidToastBus
import com.yiyu.app.ui.components.MatchTeamBadge
import com.yiyu.app.ui.components.PosterPreviewDialog
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.TopBarIconButton
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.components.pressScaleFeedback
import com.yiyu.app.ui.components.liquidRowPress
import com.yiyu.app.ui.liquidglass.solidGlassButton
import com.yiyu.app.ui.navigation.MatchDetailRoute
import com.yiyu.app.ui.navigation.TeamDetailRoute
import com.yiyu.app.ui.state.PlayerDetailViewModel
import com.kyant.shapes.Capsule
import java.util.Locale

internal fun detailTextStyle(
    color: Color,
    sizeSp: Int,
    weight: FontWeight = FontWeight.Normal,
    align: TextAlign = TextAlign.Start,
    tnum: Boolean = false,
): TextStyle {
    val lh = when (sizeSp) {
        11 -> 13
        12 -> 16
        13 -> 18
        14 -> 20
        15 -> 20
        17 -> 22
        20 -> 25
        22 -> 28
        24 -> 30
        else -> sizeSp + 4
    }
    return TextStyle(
        color = color,
        fontSize = sizeSp.sp,
        fontWeight = weight,
        textAlign = align,
        fontFeatureSettings = if (tnum) "tnum" else null,
        lineHeight = lh.sp,
        letterSpacing = 0.sp,
        lineHeightStyle = LiquidLineHeightStyle,
    )
}

private fun pctDisplay(v: String?): String {
    val s = v?.trim().orEmpty()
    if (s.isEmpty() || s == "—") return "—"
    return s.removeSuffix("%") + "%"
}

private fun pStyle(
    color: Color,
    sp: Int,
    lh: Int,
    weight: FontWeight = FontWeight.Normal,
    align: TextAlign = TextAlign.Start,
    tnum: Boolean = false,
): TextStyle = detailTextStyle(color, sp, weight, align, tnum).copy(lineHeight = lh.sp)

private fun pHexColor(hex: String, fallback: Color): Color =
    runCatching { Color(hex.removePrefix("#").toLong(16) or 0xFF000000L) }.getOrDefault(fallback)

private fun draftPickLabel(p: NbaPlayerProfile): String {
    if (p.draftRound <= 0 || p.draftPick <= 0) return "—"
    val prefix = when (p.draftRound) {
        1 -> "首轮"
        2 -> "次轮"
        else -> "第${p.draftRound}轮"
    }
    return "${prefix}第${p.draftPick}顺位"
}

private fun injuryBadgeColors(statusRaw: String, isDark: Boolean, accent: Color, accentSoft: Color, gold: Color, innerFill: Color, text2: Color): Pair<Color, Color> {
    return when (statusRaw.trim().lowercase(Locale.ROOT)) {
        "out" -> Pair(accentSoft, if (isDark) Color(0xFFFF8080) else accent)
        "questionable", "doubtful", "day-to-day" -> Pair(gold.copy(alpha = if (isDark) 0.20f else 0.14f), gold)
        else -> Pair(innerFill, text2)
    }
}

@Composable
private fun PdChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    motionReduced: Boolean = false,
    visualHeight: Dp = 32.dp,
    fontSizeSp: Int = 12,
    lineHeightSp: Int = 16,
    fontWeight: FontWeight = FontWeight.SemiBold,
    fillWidth: Boolean = false,
) {
    val colors = LiquidTheme.colors
    val fg = if (selected) colors.accentText else colors.text2
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                .height(visualHeight)
                .pressScaleFeedback(0.90f, enabled = !motionReduced)
                .solidGlassButton(Capsule())
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(text, style = pStyle(fg, fontSizeSp, lineHeightSp, fontWeight), maxLines = 1, softWrap = false)
        }
    }
}

@Composable
fun PlayerDetailScreen(
    vm: PlayerDetailViewModel,
    onBack: () -> Unit,
    motionReduced: Boolean = false,
    onOpenTeam: (TeamDetailRoute) -> Unit = {},
    onOpenMatch: (MatchDetailRoute) -> Unit = {},
    settingsStore: SettingsStore? = null,
) {
    val colors = LiquidTheme.colors
    val d = vm.detail
    val s = settingsStore
    val appSettings = if (s != null) s.settings.collectAsStateWithLifecycle().value else null
    val followedPlayers = remember(appSettings?.followedPlayersJson) { decodeRecentEntries(appSettings?.followedPlayersJson) }
    val listState = rememberLazyListState()
    val context = LocalContext.current
    var showSeasonPoster by remember { mutableStateOf(false) }
    var sBmp by remember { mutableStateOf<Bitmap?>(null) }
    var sLoading by remember { mutableStateOf(false) }
    var sErr by remember { mutableStateOf(false) }
    var sTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(showSeasonPoster, sTick) {
        val cur = vm.detail
        if (showSeasonPoster && cur != null && sBmp == null) {
            sLoading = true
            sErr = false
            try {
                val spec = buildPlayerSeasonData(
                    profile = cur.profile,
                    averages = cur.averages,
                    displayName = cur.profile?.let { vm.displayName(it.nameEn) }.orEmpty(),
                )
                sBmp = renderPlayerSeasonPoster(context, spec, dark = colors.isDark)
                sLoading = false
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                android.util.Log.w("PosterRender", "renderPlayerSeasonPoster failed", e)
                sErr = true
                sLoading = false
            }
        }
    }

    if (showSeasonPoster) {
        val cur = d
        val plName = cur?.profile?.let { p -> vm.displayName(p.nameEn).ifBlank { p.nameEn } } ?: "球员"
        PosterPreviewDialog(
            title = "球员赛季名片",
            bitmap = sBmp,
            loading = sLoading,
            error = sErr,
            fileNameHint = "${plName}_赛季名片",
            onRetry = {
                sBmp = null
                sLoading = true
                sTick++
            },
            onDismiss = { showSeasonPoster = false },
        )
    }

    SubPageScaffold(
        title = d?.profile?.let { vm.displayName(it.nameEn) }?.ifBlank { "球员" } ?: "球员",
        onBack = onBack,
        rightAction = { bd ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TopBarIconButton(
                    iconPath = AppIcons.Share,
                    contentDescription = "分享球员数据",
                    onClick = {
                        val cur = vm.detail
                        if (cur == null || cur.averages.stats.isEmpty()) {
                            LiquidToastBus.show("球员数据加载中，请稍后再试")
                        } else {
                            sBmp = null
                            sErr = false
                            sLoading = true
                            sTick++
                            showSeasonPoster = true
                        }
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
        Box(modifier = Modifier.fillMaxSize().background(colors.bgBase)) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = pad,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "pd_header", contentType = "header") {
                    val p = d?.profile
                    when {
                        p != null -> PlayerHeaderCard(
                            p = p,
                            nameCn = vm.displayName(p.nameEn),
                            onOpenTeam = onOpenTeam,
                            followed = followedPlayers.any { it.id == vm.athleteId },
                            onToggleFollow = {
                                if (s != null) {
                                    val name = vm.displayName(p.nameEn).ifBlank { p.nameEn }
                                    val logo = p.headshotUrl.orEmpty().ifBlank { "https://a.espncdn.com/i/headshots/nba/players/full/${vm.athleteId}.png" }
                                    val st = s.toggleFollowPlayer(vm.athleteId, name, logo)
                                    val msg = when (st) {
                                        "added" -> "已加入我的关注"
                                        "removed" -> "已取消关注"
                                        "limit" -> "最多关注 100 名球员"
                                        else -> null
                                    }
                                    if (msg != null) LiquidToastBus.show(msg)
                                }
                            },
                            showFollow = s != null,
                        )
                        vm.loading -> {
                            PlayerHeaderSkeletonCard()
                        }
                        else -> ErrorRetryCard(message = vm.error ?: "球员资料加载失败", onRetry = { vm.refresh() })
                    }
                }

                item(key = "pd_season_type_seg", contentType = "season_type_seg") {
                    Box(modifier = Modifier.fillMaxWidth().height(44.dp)) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .fillMaxWidth()
                                .height(32.dp)
                                .clip(Capsule())
                                .background(colors.innerFill),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().height(44.dp).padding(horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            listOf(
                                Pair(PlayerDetailViewModel.REG_TYPE, "常规赛"),
                                Pair(PlayerDetailViewModel.POST_TYPE, "季后赛"),
                            ).forEach { (type, label) ->
                                val selected = vm.statSeasonType == type
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clickable(interactionSource = null, indication = null, role = Role.Tab) { vm.setSeasonType(type) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(28.dp)
                                            .then(if (selected) Modifier.solidGlassButton(Capsule()) else Modifier),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        BasicText(
                                            text = label,
                                            style = TextStyle(
                                                color = if (selected) colors.accentText else colors.text2,
                                                fontSize = 13.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                lineHeight = 18.sp,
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
                }

                if (d != null) {
                    item(key = "pd_avg", contentType = "averages") {
                        SeasonAveragesCard(
                            vm = vm,
                            d = d,
                            onRetry = { vm.retrySeason() },
                            motionReduced = motionReduced,
                        )
                    }
                    item(key = "pd_shot", contentType = "shot") {
                        ShotHeatmapCard(vm = vm, motionReduced = motionReduced)
                    }
                    if (d.careerSeasons.isNotEmpty()) {
                        item(key = "pd_career", contentType = "career") {
                            CareerTableCard(career = d.careerSeasons, motionReduced = motionReduced)
                        }
                    }
                    item(key = "pd_trend", contentType = "trend") {
                        TrendCard(games = vm.displayGames, motionReduced = motionReduced)
                    }
                    item(key = "pd_recent", contentType = "recent") {
                        RecentGamesCard(
                            detail = d,
                            onOpenMatch = onOpenMatch,
                            motionReduced = motionReduced,
                            overrideGames = vm.displayGames,
                            isPlayoff = vm.statSeasonType == PlayerDetailViewModel.POST_TYPE,
                        )
                    }
                } else if (vm.loading) {
                    item(key = "pd_sk_avg", contentType = "averages") {
                        SeasonAveragesSkeletonCard()
                    }
                    item(key = "pd_sk_shot", contentType = "shot") {
                        ShotHeatmapSkeletonCard()
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerHeaderCard(
    p: NbaPlayerProfile,
    nameCn: String,
    onOpenTeam: (TeamDetailRoute) -> Unit,
    followed: Boolean = false,
    onToggleFollow: () -> Unit = {},
    showFollow: Boolean = false,
) {
    val colors = LiquidTheme.colors
    val teamHex = TeamDirectory.colorHexPairForName(p.teamNameCn)?.first
    val teamColor = hexColorOrNull(teamHex) ?: colors.accent
    val glowColor = teamColor.copy(alpha = if (colors.isDark) 0.20f else 0.07f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(26.dp)
            .clip(RoundedCornerShape(26.dp))
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(glowColor, Color.Transparent),
                        center = Offset(size.width * 0.08f, 0f),
                        radius = size.width * 0.95f,
                    ),
                )
            }
            .padding(16.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(72.dp).clip(RoundedCornerShape(18.dp)).background(colors.innerFill)) {
                AsyncImage(
                    model = p.headshotUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    nameCn,
                    style = pStyle(colors.text1, 22, 28, FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                BasicText(p.nameEn, style = pStyle(colors.text2, 13, 18), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (p.jersey.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .background(colors.innerFill, RoundedCornerShape(999.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText("#${p.jersey}", style = pStyle(colors.text1, 13, 16, FontWeight.Bold, TextAlign.Center, tnum = true), maxLines = 1)
                        }
                        Spacer(Modifier.width(6.dp))
                    }
                    BasicText("NBA", style = pStyle(colors.text3, 12, 16), maxLines = 1)
                    if (p.injuryStatus.isNotBlank()) {
                        Spacer(Modifier.width(6.dp))
                        val (bg, fg) = injuryBadgeColors(p.injuryStatus, colors.isDark, colors.accentText, colors.accentSoft, colors.gold, colors.innerFill, colors.text2)
                        Box(
                            modifier = Modifier
                                .height(22.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(bg)
                                .padding(horizontal = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText(
                                EspnMatchMapping.injuryStatusCn(p.injuryStatus),
                                style = pStyle(fg, 11, 14, FontWeight.SemiBold),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
            if (showFollow) {
                Spacer(Modifier.width(8.dp))
                FollowTogglePill(followed = followed, onClick = onToggleFollow)
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.innerFill)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,enabled = p.teamEspnId.isNotBlank(), role = Role.Button) {
                    if (p.teamEspnId.isNotBlank()) onOpenTeam(TeamDetailRoute(p.teamEspnId, p.teamNameCn, p.teamLogoUrl))
                }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MatchTeamBadge(logoUrl = p.teamLogoUrl, teamName = p.teamNameCn, size = 26.dp)
            Spacer(Modifier.width(8.dp))
            BasicText(
                p.teamNameCn.ifBlank { "球队" },
                modifier = Modifier.weight(1f),
                style = pStyle(colors.text1, 14, 20, FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            BasicText("查看球队详情", style = pStyle(colors.text3, 12, 16), maxLines = 1, softWrap = false)
            Spacer(Modifier.width(4.dp))
            AppIcon(pathData = AppIcons.Chevron, tint = colors.text3, size = 14.dp)
        }

        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
        Spacer(Modifier.height(10.dp))
        val grid = listOf(
            listOf(
                "位置" to EspnMatchMapping.playerPositionCn(p.position).ifBlank { "—" },
                "身高" to p.heightText.ifBlank { "—" },
                "体重" to p.weightText.ifBlank { "—" },
            ),
            listOf(
                "年龄" to if (p.age > 0) "${p.age} 岁" else "—",
                "出生日期" to p.birthDate.ifBlank { "—" },
                "国家" to p.countryLabel.ifBlank { "—" },
            ),
            listOf(
                "选秀年份" to if (p.draftYear > 0) "${p.draftYear} 年" else "—",
                "选秀顺位" to draftPickLabel(p),
                "球龄" to if (p.experienceYears > 0) "${p.experienceYears} 个赛季" else "—",
            ),
        )
        grid.forEachIndexed { rIdx, rowCells ->
            if (rIdx > 0) Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                rowCells.forEach { (label, value) ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        BasicText(label, style = pStyle(colors.text3, 11, 13, align = TextAlign.Center), maxLines = 1, softWrap = false)
                        Spacer(Modifier.height(2.dp))
                        BasicText(value, style = pStyle(colors.text1, 13, 18, FontWeight.SemiBold, align = TextAlign.Center), maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

private fun hexColorOrNull(hex: String?): Color? =
    hex?.let { runCatching { Color(it.removePrefix("#").toLong(16) or 0xFF000000L) }.getOrNull() }

@Composable
private fun SeasonAveragesCard(vm: PlayerDetailViewModel, d: NbaPlayerDetail, onRetry: () -> Unit, motionReduced: Boolean) {
    val colors = LiquidTheme.colors
    val density = LocalDensity.current
    val isPost = vm.statSeasonType == PlayerDetailViewModel.POST_TYPE
    val isCareer = vm.selectedSeasonYear == PlayerDetailViewModel.CAREER_YEAR
    val av = vm.displayedAverages ?: NbaPlayerSeasonAverages()
    var menuOpen by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            BasicText(if (isCareer) "生涯场均" else if (isPost) "季后赛场均" else "赛季场均", style = pStyle(colors.text1, 17, 22, FontWeight.SemiBold), maxLines = 1)
            Box(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) { menuOpen = !menuOpen },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .height(32.dp)
                        .solidGlassButton(Capsule())
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BasicText(
                            text = vm.selectedSeasonLabel.ifBlank { "—" },
                            style = TextStyle(color = colors.text1, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                            maxLines = 1,
                            softWrap = false,
                        )
                        Spacer(Modifier.width(4.dp))
                        BasicText(
                            text = "▾",
                            style = TextStyle(color = colors.text2, fontSize = 11.sp, fontWeight = FontWeight.Normal, lineHeight = 14.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
                if (menuOpen) {
                    val years = vm.currentAvgMap.keys.sortedDescending()
                    Popup(
                        alignment = Alignment.TopEnd,
                        offset = IntOffset(0, with(density) { 38.dp.roundToPx() }),
                        onDismissRequest = { menuOpen = false },
                        properties = PopupProperties(focusable = true),
                    ) {
                        Column(
                            modifier = Modifier
                                .width(216.dp)
                                .shadow(10.dp, RoundedCornerShape(32.dp))
                                .clip(RoundedCornerShape(32.dp))
                                .background(colors.l1Bg.copy(alpha = 1f))
                                .border(0.5.dp, colors.edgeRing, RoundedCornerShape(32.dp))
                                .heightIn(max = 360.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(8.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (isCareer) colors.innerFill else Color.Transparent)
                                    .liquidRowPress(RoundedCornerShape(20.dp), role = Role.Button) { menuOpen = false; vm.setSeasonYear(PlayerDetailViewModel.CAREER_YEAR) }
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(modifier = Modifier.width(22.dp), contentAlignment = Alignment.Center) {
                                    if (isCareer) {
                                        AppIcon(pathData = AppIcons.Check, tint = colors.accentText, size = 16.dp, strokeWidth = 2.4f)
                                    }
                                }
                                BasicText(
                                    text = "生涯",
                                    style = TextStyle(
                                        color = if (isCareer) colors.accentText else colors.text1,
                                        fontSize = 15.sp,
                                        fontWeight = if (isCareer) FontWeight.SemiBold else FontWeight.Normal,
                                        lineHeight = 20.sp,
                                        letterSpacing = 0.sp,
                                        lineHeightStyle = LiquidLineHeightStyle,
                                    ),
                                    maxLines = 1,
                                )
                            }
                            if (years.isNotEmpty()) {
                                Spacer(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
                            }
                            if (years.isEmpty()) {
                                Box(modifier = Modifier.fillMaxWidth().height(42.dp).padding(horizontal = 10.dp), contentAlignment = Alignment.CenterStart) {
                                    BasicText(
                                        text = "暂无赛季列表",
                                        style = TextStyle(color = colors.text3, fontSize = 15.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                        maxLines = 1,
                                    )
                                }
                            } else {
                                years.forEach { y ->
                                    val selected = vm.selectedSeasonYear == y
                                    val label = vm.currentAvgMap[y]?.seasonLabel?.takeIf { it.isNotBlank() } ?: "${y - 1}-${(y % 100).toString().padStart(2, '0')}"
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(if (selected) colors.innerFill else Color.Transparent)
                                            .liquidRowPress(RoundedCornerShape(20.dp), role = Role.Button) { menuOpen = false; vm.setSeasonYear(y) }
                                            .padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(modifier = Modifier.width(22.dp), contentAlignment = Alignment.Center) {
                                            if (selected) {
                                                AppIcon(pathData = AppIcons.Check, tint = colors.accentText, size = 16.dp, strokeWidth = 2.4f)
                                            }
                                        }
                                        BasicText(
                                            text = label,
                                            style = TextStyle(
                                                color = if (selected) colors.accentText else colors.text1,
                                                fontSize = 15.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                lineHeight = 20.sp,
                                                letterSpacing = 0.sp,
                                                lineHeightStyle = LiquidLineHeightStyle,
                                            ),
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        BasicText(
            text = if (isCareer) "生涯累计出场 ${av.stats["gamesPlayed"] ?: "—"} 场" else "${if (vm.selectedSeasonLabel.isNotBlank()) vm.selectedSeasonLabel + " · " else ""}出场 ${av.stats["gamesPlayed"] ?: "—"} 场",
            modifier = Modifier.padding(top = 2.dp),
            style = pStyle(colors.text3, 11, 16),
            maxLines = 1,
        )

        when {
            vm.seasonLoading && av.stats.isEmpty() -> {
                Box(modifier = Modifier.fillMaxWidth().height(221.dp), contentAlignment = Alignment.Center) {
                    BasicText(
                        text = "正在加载场均数据…",
                        style = TextStyle(color = colors.text2, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                    )
                }
            }
            av.stats.isEmpty() -> {
                Box(modifier = Modifier.fillMaxWidth().height(221.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        BasicText(if (isCareer) "暂无生涯场均数据" else if (isPost) "暂无季后赛场均数据" else "暂无常规赛场均数据", style = pStyle(colors.text2, 13, 18), maxLines = 1)
                        Spacer(Modifier.height(8.dp))
                        PdChip(text = "重试", selected = true, onClick = onRetry, motionReduced = motionReduced, visualHeight = 32.dp)
                    }
                }
            }
            else -> {
                Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                    listOf(
                        Triple("avgPoints", "得分", true),
                        Triple("avgRebounds", "篮板", false),
                        Triple("avgAssists", "助攻", false),
                    ).forEach { (key, label, primary) ->
                        val rank = if (isPost || isCareer) null else d.averagesRanks[key]
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            BasicText(
                                av.stats[key] ?: "—",
                                style = pStyle(if (primary) colors.accentText else colors.text1, 24, 30, FontWeight.ExtraBold, TextAlign.Center, tnum = true),
                                maxLines = 1,
                                softWrap = false,
                            )
                            Spacer(Modifier.height(2.dp))
                            BasicText(label, style = pStyle(colors.text2, 12, 16), maxLines = 1)
                            Spacer(Modifier.height(2.dp))
                            Box(modifier = Modifier.height(16.dp), contentAlignment = Alignment.Center) {
                                if (rank != null && rank > 0) {
                                    BasicText(
                                        "联盟第 $rank",
                                        style = pStyle(
                                            if (primary && rank == 1) colors.accentText else colors.text3,
                                            11,
                                            15,
                                            if (primary && rank == 1) FontWeight.Medium else FontWeight.Normal,
                                            TextAlign.Center,
                                        ),
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        Triple("avgSteals", "抢断", false),
                        Triple("avgBlocks", "盖帽", false),
                        Triple("avgMinutes", "时间", false),
                    ).forEach { (key, label, _) ->
                        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            BasicText(av.stats[key] ?: "—", style = pStyle(colors.text1, 15, 20, FontWeight.Bold, tnum = true), maxLines = 1)
                            Spacer(Modifier.width(4.dp))
                            BasicText(label, style = pStyle(colors.text3, 11, 16), maxLines = 1)
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
                Spacer(Modifier.height(8.dp))
                listOf(
                    Triple("fieldGoalPct", "投篮", if (isPost || isCareer) null else d.averagesRanks["fieldGoalPct"]),
                    Triple("threePointFieldGoalPct", "三分", if (isPost || isCareer) null else d.averagesRanks["threePointFieldGoalPct"]),
                    Triple("freeThrowPct", "罚球", if (isPost || isCareer) null else d.averagesRanks["freeThrowPct"]),
                ).forEach { (key, label, rank) ->
            val rawNum = av.stats[key]?.removeSuffix("%")?.trim()?.toFloatOrNull()
            val targetFrac = ((rawNum ?: 0f) / 100f).coerceIn(0f, 1f)
            val animFrac by animateFloatAsState(
                targetValue = targetFrac,
                animationSpec = if (motionReduced) tween(0) else tween(500, easing = FastOutSlowInEasing),
                label = "pdPctBar",
            )
            Row(modifier = Modifier.fillMaxWidth().height(28.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicText(label, modifier = Modifier.width(32.dp), style = pStyle(colors.text2, 12, 16), maxLines = 1)
                BasicText(pctDisplay(av.stats[key]), modifier = Modifier.width(48.dp), style = pStyle(colors.text1, 12, 18, FontWeight.SemiBold, tnum = true), maxLines = 1, softWrap = false)
                Spacer(Modifier.width(8.dp))
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                ) {
                    drawRect(colors.innerFill)
                    val fw = size.width * animFrac.coerceIn(0f, 1f)
                    if (fw > 0f) drawRect(colors.accent, size = Size(fw, size.height))
                }
                Spacer(Modifier.width(8.dp))
                Box(modifier = Modifier.width(56.dp), contentAlignment = Alignment.CenterEnd) {
                    if (rank != null && rank > 0) {
                        BasicText("第 ${rank} 名", style = pStyle(colors.text3, 11, 15), maxLines = 1, softWrap = false)
                    }
                }
            }
        }
        }
        }
    }
}

private fun zoneFillColor(zoneId: Int, made: Int, n: Int, isDark: Boolean): Color {
    val pct = if (n > 0) made * 100.0 / n else 0.0
    val hex = ShotChartMath.zoneColorHex(zoneId, pct, n)
    if (hex != null) return pHexColor(hex, Color(0xFF46B6F5))
    return Color(if (isDark) 0xFF2A2F38 else 0xFFEDF0F5)
}

private fun buildPolyPath(path: Path, pts: List<Pair<Float, Float>>, sx: (Float) -> Float, sy: (Float) -> Float, close: Boolean) {
    path.reset()
    if (pts.isEmpty()) return
    path.moveTo(sx(pts[0].first), sy(pts[0].second))
    for (i in 1 until pts.size) {
        path.lineTo(sx(pts[i].first), sy(pts[i].second))
    }
    if (close) path.close()
}

@Composable
private fun ShotHeatmapCard(vm: PlayerDetailViewModel, motionReduced: Boolean) {
    val colors = LiquidTheme.colors
    var shotRange by rememberSaveable { mutableIntStateOf(10) }
    var mode by rememberSaveable { mutableIntStateOf(0) }

    androidx.compose.runtime.LaunchedEffect(shotRange) {
        vm.ensureShotsLoaded(shotRange)
    }

    val shots = remember(vm.shotPointsByGame, vm.shotGames) {
        vm.shotGames.flatMap { vm.shotPointsByGame[it].orEmpty() }
    }
    val total = shots.size
    val made = shots.count { it.made }
    val tpa = shots.count { it.threePoint }
    val tpm = shots.count { it.threePoint && it.made }
    val fgPctStr = String.format(Locale.US, "%.1f%%", if (total > 0) made * 100.0 / total else 0.0)
    val tpPctStr = if (tpa > 0) String.format(Locale.US, "%.1f%%", tpm * 100.0 / tpa) else "0.0%"

    Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                BasicText("投篮热图", style = pStyle(colors.text1, 17, 22, FontWeight.SemiBold), maxLines = 1, softWrap = false)
                if (vm.shotLoading && vm.shotTotalTarget > 0) {
                    Spacer(Modifier.width(8.dp))
                    BasicText("加载 ${vm.shotLoadedGames}/${vm.shotTotalTarget}", style = pStyle(colors.text3, 11, 15), maxLines = 1, softWrap = false)
                }
            }
            Spacer(Modifier.width(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                PdChip(
                    text = "本赛季",
                    selected = shotRange == PlayerDetailViewModel.SEASON_SHOT_RANGE,
                    onClick = { shotRange = PlayerDetailViewModel.SEASON_SHOT_RANGE },
                    motionReduced = motionReduced,
                    visualHeight = 30.dp,
                    fontSizeSp = 12,
                    lineHeightSp = 16,
                )
                PdChip(
                    text = "近 10 场",
                    selected = shotRange == 10,
                    onClick = { shotRange = 10 },
                    motionReduced = motionReduced,
                    visualHeight = 30.dp,
                    fontSizeSp = 12,
                    lineHeightSp = 16,
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PdChip(
                text = "投篮热区",
                selected = mode == 0,
                onClick = { mode = 0 },
                modifier = Modifier.weight(1f),
                motionReduced = motionReduced,
                visualHeight = 38.dp,
                fontSizeSp = 13,
                lineHeightSp = 18,
                fillWidth = true,
            )
            PdChip(
                text = "投篮散点",
                selected = mode == 1,
                onClick = { mode = 1 },
                modifier = Modifier.weight(1f),
                motionReduced = motionReduced,
                visualHeight = 38.dp,
                fontSizeSp = 13,
                lineHeightSp = 18,
                fillWidth = true,
            )
        }

        Spacer(Modifier.height(10.dp))
        if (shots.isEmpty() && !vm.shotLoading) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(262.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.innerFill)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                BasicText("暂无投篮坐标数据", style = pStyle(colors.text2, 13, 18), maxLines = 1)
                Spacer(Modifier.height(12.dp))
                PdChip(text = "重试", selected = false, onClick = { vm.refreshShots() }, motionReduced = motionReduced, visualHeight = 32.dp)
            }
        } else {
            ShotCourtCanvas(shots = shots, mode = mode, modifier = Modifier.fillMaxWidth().height(262.dp))
        }

        if (mode == 0) {
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                listOf(
                    Triple("#FF782D", "命中率较高", 0),
                    Triple("#FFD600", "中等", 1),
                    Triple("#46B6F5", "命中率较低", 2),
                ).forEach { (hex, label, _) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(pHexColor(hex, Color.Red)))
                        Spacer(Modifier.width(5.dp))
                        BasicText(label, style = pStyle(colors.text1, 12, 16, FontWeight.Medium), maxLines = 1, softWrap = false)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            BasicText(
                "上方为命中率、下方为命中数/出手数；两分按 52%/40%、三分按 36%/29% 分档，不含罚球。",
                modifier = Modifier.padding(horizontal = 4.dp),
                style = pStyle(colors.text3, 11, 15),
            )
        } else {
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).background(colors.accent, CircleShape))
                        Spacer(Modifier.width(5.dp))
                        BasicText("命中", style = pStyle(colors.text2, 12, 16))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).border(1.2.dp, colors.text2, CircleShape))
                        Spacer(Modifier.width(5.dp))
                        BasicText("未命中", style = pStyle(colors.text2, 12, 16))
                    }
                }
                BasicText("不含罚球", style = pStyle(colors.text3, 11, 16))
            }
        }

        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            BasicText("投篮 $made/$total · $fgPctStr", style = pStyle(colors.text1, 13, 18, FontWeight.SemiBold, tnum = true), maxLines = 1, softWrap = false)
            BasicText("三分 $tpm/$tpa · $tpPctStr", style = pStyle(colors.text2, 13, 18, tnum = true), maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun ShotCourtCanvas(shots: List<ShotPoint>, mode: Int, modifier: Modifier = Modifier) {
    val colors = LiquidTheme.colors
    val isDark = colors.isDark
    val zoneShapes = remember { ShotChartMath.ZONE_SHAPES }
    val zoneStats = remember(shots) { ShotChartMath.zoneCounts(shots) }
    val threeLine = remember { ShotChartMath.threePointLinePath() }
    val ftOuter = remember { ShotChartMath.arcPoints(25.0, 14.0, 6.0, 0.0, 180.0) }
    val restrictedArc = remember { ShotChartMath.arcPoints(25.0, 0.0, 3.8, 0.0, 180.0) }
    val rimCircle = remember { ShotChartMath.circlePoints(25.0, 0.0, 0.85) }
    val midArc = remember { ShotChartMath.arcPoints(25.0, 36.5, 6.0, 180.0, 360.0) }
    val paintRect = remember { listOf(17f to -4.5f, 17f to 14f, 33f to 14f, 33f to -4.5f) }
    val boardLine = remember { listOf(22f to -1.6f, 28f to -1.6f) }
    val baseLine = remember { listOf(0f to -4.5f, 50f to -4.5f) }
    val zonePaths = remember { Array(13) { Path() } }
    val linePath = remember { Path() }
    val bandPath = remember { Path() }
    val pctPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER } }
    val ratioPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER } }
    val cardSepColor = colors.l1Bg.copy(alpha = 1f)
    val whiteLine = Color.White

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.innerFill),
    ) {
        val pxPerFt = minOf(size.width / 52.64f, size.height / 42f)
        val offsetX = (size.width - 50f * pxPerFt) / 2f
        val topOffset = (size.height - 42f * pxPerFt) / 2f
        fun sx(x: Float): Float = offsetX + x * pxPerFt
        fun sy(y: Float): Float = topOffset + (y + 5.5f) * pxPerFt

        fun drawPoly(pts: List<Pair<Float, Float>>, color: Color, widthPx: Float, close: Boolean) {
            buildPolyPath(linePath, pts, ::sx, ::sy, close)
            drawPath(linePath, color = color, style = Stroke(width = widthPx, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        if (mode == 0) {
            clipRect(left = sx(0f), top = sy(-4.5f), right = sx(50f), bottom = sy(36.5f)) {
                zoneShapes.forEach { (zid, poly) ->
                    val (m, n) = zoneStats[zid] ?: (0 to 0)
                    val path = zonePaths[zid.coerceIn(0, 12)]
                    buildPolyPath(path, poly, ::sx, ::sy, true)
                    drawPath(path, color = zoneFillColor(zid, m, n, isDark))
                    drawPath(path, color = cardSepColor, style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round))
                }
                bandPath.reset()
                threeLine.forEachIndexed { i, p ->
                    if (i == 0) bandPath.moveTo(sx(p.first), sy(p.second)) else bandPath.lineTo(sx(p.first), sy(p.second))
                }
                drawPath(bandPath, color = cardSepColor, style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            drawPoly(paintRect, whiteLine, 1.8.dp.toPx(), close = true)
            drawPoly(ftOuter, whiteLine, 1.5.dp.toPx(), close = false)
            drawPoly(restrictedArc, whiteLine, 1.3.dp.toPx(), close = false)
            drawPoly(boardLine, whiteLine, 2.8.dp.toPx(), close = false)
            drawPoly(rimCircle, whiteLine, 1.5.dp.toPx(), close = true)
            drawPoly(midArc, whiteLine, 1.6.dp.toPx(), close = false)

            pctPaint.textSize = 11.sp.toPx()
            pctPaint.isFakeBoldText = true
            ratioPaint.textSize = 11.sp.toPx()
            ratioPaint.isFakeBoldText = false

            val nc = drawContext.canvas.nativeCanvas
            for (z in ShotChartMath.ZONE_IDS) {
                val (m, n) = zoneStats[z] ?: (0 to 0)
                val lp = ShotChartMath.labelPointForZone(z)
                val cx = sx(lp.first)
                val cy = sy(lp.second)
                val pctStr = if (n > 0) String.format(Locale.US, "%.1f%%", m * 100.0 / n) else "0%"
                val ratioStr = "$m/$n"
                val fg = if (n == 0) (if (isDark) Color(0xFFB6C0CE) else Color(0xFF7D8796)) else Color(0xFF1F2530)

                pctPaint.color = fg.toArgb()
                ratioPaint.color = fg.toArgb()
                if (z in ShotChartMath.CORNER_THREE_ZONE_IDS) {
                    val save = nc.save()
                    nc.translate(cx, cy)
                    nc.rotate(-90f)
                    nc.drawText(pctStr, -21.dp.toPx(), 4.dp.toPx(), pctPaint)
                    nc.drawText(ratioStr, 20.dp.toPx(), 4.dp.toPx(), ratioPaint)
                    nc.restoreToCount(save)
                } else {
                    nc.drawText(pctStr, cx, cy, pctPaint)
                    nc.drawText(ratioStr, cx, cy + 14.dp.toPx(), ratioPaint)
                }
            }
        } else {
            val greyLine = colors.text3.copy(alpha = 0.6f)
            drawPoly(paintRect, greyLine, 1.4.dp.toPx(), close = true)
            drawPoly(threeLine, greyLine, 1.8.dp.toPx(), close = false)
            drawPoly(ftOuter, greyLine, 1.2.dp.toPx(), close = false)
            drawPoly(baseLine, greyLine, 1.4.dp.toPx(), close = false)
            drawPoly(midArc, greyLine, 1.4.dp.toPx(), close = false)

            val rDot = 3.2.dp.toPx()
            shots.forEach { p ->
                if (!p.made) {
                    drawCircle(color = colors.text3.copy(alpha = 0.65f), radius = rDot, center = Offset(sx(p.x), sy(p.y)), style = Stroke(width = 1.2.dp.toPx()))
                }
            }
            shots.forEach { p ->
                if (p.made) {
                    drawCircle(color = colors.accent.copy(alpha = 0.85f), radius = rDot, center = Offset(sx(p.x), sy(p.y)))
                }
            }
        }
    }
}

@Composable
private fun CareerTableCard(career: List<NbaPlayerCareerSeason>, motionReduced: Boolean) {
    val colors = LiquidTheme.colors
    var expanded by rememberSaveable { mutableStateOf(false) }
    val hScroll = rememberScrollState()
    val careerSummary = career.firstOrNull { it.isCareer }
    val seasonRows = career.filterNot { it.isCareer }
    val shownSeasons = if (expanded) seasonRows else seasonRows.take(5)
    val shown = listOfNotNull(careerSummary) + shownSeasons

    val cols = listOf(
        arrayOf("球队", "70"),
        arrayOf("得分", "46"),
        arrayOf("篮板", "46"),
        arrayOf("助攻", "46"),
        arrayOf("投篮", "52"),
        arrayOf("出场", "44"),
        arrayOf("三分", "48"),
        arrayOf("罚球", "48"),
    )
    val rightTotalW = 400.dp

    Column(modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(vertical = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText("生涯数据", style = pStyle(colors.text1, 17, 22, FontWeight.SemiBold), maxLines = 1, softWrap = false)
            BasicText("共 ${seasonRows.size} 个赛季 · 常规赛场均", style = pStyle(colors.text3, 11, 16), maxLines = 1, softWrap = false)
        }

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.width(68.dp)) {
                Box(
                    modifier = Modifier.width(68.dp).height(34.dp).background(colors.innerFill).padding(start = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    BasicText("赛季", style = pStyle(colors.text3, 11, 16), maxLines = 1, softWrap = false)
                }
                Box(Modifier.width(68.dp).height(0.5.dp).background(colors.hairline))
                shown.forEach { c ->
                    Row(
                        modifier = Modifier
                            .width(68.dp)
                            .height(42.dp)
                            .padding(start = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicText(
                            c.seasonLabel.ifBlank { "—" },
                            style = pStyle(colors.text1, if (c.isCareer) 12 else 11, 16, if (c.isCareer) FontWeight.Bold else FontWeight.SemiBold, tnum = true),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f).horizontalScroll(hScroll)) {
                Row(modifier = Modifier.width(rightTotalW).height(34.dp).background(colors.innerFill), verticalAlignment = Alignment.CenterVertically) {
                    cols.forEach { col ->
                        BasicText(
                            col[0],
                            modifier = Modifier.width(col[1].toInt().dp),
                            style = pStyle(colors.text3, 11, 16, align = TextAlign.Center),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
                Box(Modifier.width(rightTotalW).height(0.5.dp).background(colors.hairline))
                shown.forEach { c ->
                    Row(
                        modifier = Modifier
                            .width(rightTotalW)
                            .height(42.dp)
                            .drawBehind {
                                drawLine(colors.hairline, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 0.5.dp.toPx())
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.width(70.dp), contentAlignment = Alignment.Center) {
                            if (c.isTotal) {
                                Box(
                                    modifier = Modifier
                                        .height(20.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(colors.innerFill)
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText(if (c.isCareer) "全部" else "合计", style = pStyle(colors.text2, 11, 14, FontWeight.Medium), maxLines = 1, softWrap = false)
                                }
                            } else {
                                BasicText(
                                    c.teamNameCn.ifBlank { "—" },
                                    style = pStyle(colors.text2, 12, 16, align = TextAlign.Center),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        val vals = listOf(
                            c.stats["avgPoints"] ?: "—",
                            c.stats["avgRebounds"] ?: "—",
                            c.stats["avgAssists"] ?: "—",
                            pctDisplay(c.stats["fieldGoalPct"]),
                            c.stats["gamesPlayed"] ?: "—",
                            pctDisplay(c.stats["threePointFieldGoalPct"]),
                            pctDisplay(c.stats["freeThrowPct"]),
                        )
                        vals.forEachIndexed { i, v ->
                            val isPts = i == 0
                            BasicText(
                                v,
                                modifier = Modifier.width(cols[i + 1][1].toInt().dp),
                                style = pStyle(
                                    if (isPts) colors.accentText else colors.text1,
                                    12,
                                    16,
                                    if (isPts) FontWeight.Bold else if (c.isCareer) FontWeight.SemiBold else FontWeight.Medium,
                                    TextAlign.Center,
                                    tnum = true,
                                ),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }

        if (seasonRows.size > 5) {
            Spacer(Modifier.height(10.dp))
            Box(modifier = Modifier.fillMaxWidth().height(44.dp), contentAlignment = Alignment.Center) {
                PdChip(
                    text = if (expanded) "收起生涯数据" else "展开全部 ${seasonRows.size} 个赛季",
                    selected = !expanded,
                    onClick = { expanded = !expanded },
                    motionReduced = motionReduced,
                    visualHeight = 32.dp,
                    fontSizeSp = 12,
                    lineHeightSp = 16,
                )
            }
        }
    }
}

@Composable
private fun TrendCard(games: List<NbaPlayerGameLogItem>, motionReduced: Boolean) {
    val colors = LiquidTheme.colors
    var metric by rememberSaveable { mutableIntStateOf(0) }
    val labels = listOf("得分", "篮板", "助攻", "抢断")
    val series = remember(games) { games.take(10).reversed() }
    val values = series.map { g ->
        when (metric) {
            0 -> g.pts
            1 -> g.reb
            2 -> g.ast
            else -> g.stl
        }.toFloat()
    }
    val avg = if (values.isNotEmpty()) values.average() else 0.0
    val avgStr = String.format(Locale.US, "%.1f", avg)

    Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            BasicText("近期走势", style = pStyle(colors.text1, 17, 22, FontWeight.SemiBold), maxLines = 1, softWrap = false)
            BasicText("近 ${series.size} 场 · ${labels[metric]}均值 $avgStr", style = pStyle(colors.text3, 11, 16), maxLines = 1, softWrap = false)
        }

        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            labels.forEachIndexed { idx, label ->
                PdChip(
                    text = label,
                    selected = metric == idx,
                    onClick = { metric = idx },
                    modifier = Modifier.weight(1f),
                    motionReduced = motionReduced,
                    visualHeight = 34.dp,
                    fontSizeSp = 13,
                    lineHeightSp = 18,
                    fillWidth = true,
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        if (values.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(14.dp)).background(colors.innerFill), contentAlignment = Alignment.Center) {
                BasicText("暂无逐场数据", style = pStyle(colors.text3, 12, 16))
            }
            return@Column
        }

        val curvePath = remember { Path() }
        val fillPath = remember { Path() }
        val meanPath = remember { Path() }
        val maxPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; isFakeBoldText = true } }
        val meanPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
        val datePaintLeft = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.LEFT } }
        val datePaintCenter = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER } }
        val datePaintRight = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.RIGHT } }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.innerFill),
        ) {
            val leftPad = 16.dp.toPx()
            val rightPad = 16.dp.toPx()
            val curveTop = 28.dp.toPx()
            val curveBottom = size.height - 26.dp.toPx()
            val usableH = (curveBottom - curveTop).coerceAtLeast(1f)
            val usableW = (size.width - leftPad - rightPad).coerceAtLeast(1f)

            val minV = values.minOrNull() ?: 0f
            val maxV = values.maxOrNull() ?: 0f
            val rawSpan = maxV - minV
            val lo: Float
            val hi: Float
            if (rawSpan < 2f) {
                lo = maxOf(0f, minV - 5f)
                hi = maxOf(lo + 10f, maxV * 1.2f + 2f)
            } else {
                lo = maxOf(0f, minV - rawSpan * 0.35f)
                hi = maxV + rawSpan * 0.25f
            }
            val ySpan = (hi - lo).coerceAtLeast(0.001f)
            fun xAt(i: Int): Float = if (values.size <= 1) size.width / 2f else leftPad + usableW * i / (values.size - 1)
            fun yAt(v: Float): Float = curveTop + (1f - ((v - lo) / ySpan).coerceIn(0f, 1f)) * usableH

            val pts = values.mapIndexed { i, v -> Offset(xAt(i), yAt(v)) }
            curvePath.reset()
            fillPath.reset()
            if (pts.isNotEmpty()) {
                curvePath.moveTo(pts[0].x, pts[0].y)
                fillPath.moveTo(pts[0].x, pts[0].y)
                for (i in 0 until pts.size - 1) {
                    val p0 = if (i == 0) pts[i] else pts[i - 1]
                    val p1 = pts[i]
                    val p2 = pts[i + 1]
                    val p3 = if (i + 2 < pts.size) pts[i + 2] else pts[i + 1]
                    val c1x = p1.x + (p2.x - p0.x) / 6f
                    val c1y = p1.y + (p2.y - p0.y) / 6f
                    val c2x = p2.x - (p3.x - p1.x) / 6f
                    val c2y = p2.y - (p3.y - p1.y) / 6f
                    curvePath.cubicTo(c1x, c1y, c2x, c2y, p2.x, p2.y)
                    fillPath.cubicTo(c1x, c1y, c2x, c2y, p2.x, p2.y)
                }
                fillPath.lineTo(pts.last().x, curveBottom)
                fillPath.lineTo(pts.first().x, curveBottom)
                fillPath.close()
                drawPath(
                    fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(colors.accent.copy(alpha = 0.08f), Color.Transparent),
                        startY = curveTop,
                        endY = curveBottom,
                    ),
                )
            }

            for (gy in listOf(curveTop, curveTop + usableH / 2f, curveBottom)) {
                drawLine(colors.hairline, Offset(leftPad, gy), Offset(size.width - rightPad, gy), strokeWidth = 1.dp.toPx())
            }

            if (values.isNotEmpty()) {
                val meanY = yAt(avg.toFloat().coerceIn(lo, hi))
                meanPath.reset()
                meanPath.moveTo(leftPad, meanY)
                meanPath.lineTo(size.width - rightPad, meanY)
                drawPath(
                    meanPath,
                    color = colors.text3,
                    style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()), 0f)),
                )
                meanPaint.apply {
                    textSize = 11.sp.toPx()
                    color = colors.text3.toArgb()
                    textAlign = Paint.Align.LEFT
                }
                val label = "均值 $avgStr"
                val tw = meanPaint.measureText(label)
                val lhBox = 15.dp.toPx()
                val topBox = meanY - lhBox / 2f
                val drawInsideRight = leftPad + tw + 8.dp.toPx() < size.width - rightPad
                val lx = if (drawInsideRight) leftPad + 2.dp.toPx() else size.width - rightPad - tw - 4.dp.toPx()
                drawRoundRect(
                    color = colors.innerFill,
                    topLeft = Offset(lx - 3.dp.toPx(), topBox),
                    size = Size(tw + 6.dp.toPx(), lhBox),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                )
                drawContext.canvas.nativeCanvas.drawText(label, lx, topBox + lhBox * 0.78f, meanPaint)

                if (values.size >= 2) {
                    drawPath(curvePath, color = colors.accent, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                pts.forEach { p -> drawCircle(colors.accent, radius = 3.2.dp.toPx(), center = p) }

                val maxIdx = values.indices.maxByOrNull { values[it] } ?: 0
                maxPaint.textSize = 11.sp.toPx()
                maxPaint.color = colors.accentText.toArgb()
                val mpx = xAt(maxIdx).coerceIn(18.dp.toPx(), (size.width - 18.dp.toPx()).coerceAtLeast(18.dp.toPx()))
                val mpy = (yAt(values[maxIdx]) - 9.dp.toPx()).coerceAtLeast(maxPaint.textSize)
                drawContext.canvas.nativeCanvas.drawText("${values[maxIdx].toInt()}", mpx, mpy, maxPaint)
            }

            datePaintLeft.textSize = 11.sp.toPx()
            datePaintCenter.textSize = 11.sp.toPx()
            datePaintRight.textSize = 11.sp.toPx()
            datePaintLeft.color = colors.text3.toArgb()
            datePaintCenter.color = colors.text3.toArgb()
            datePaintRight.color = colors.text3.toArgb()
            val dateY = size.height - 7.dp.toPx()
            val canvas = drawContext.canvas.nativeCanvas
            if (series.isNotEmpty()) {
                canvas.drawText(series.first().dateLabel.ifBlank { "—" }, leftPad, dateY, datePaintLeft)
                if (series.size >= 3) {
                    canvas.drawText(series[series.size / 2].dateLabel.ifBlank { "—" }, size.width / 2f, dateY, datePaintCenter)
                }
                canvas.drawText(series.last().dateLabel.ifBlank { "—" }, size.width - rightPad, dateY, datePaintRight)
            }
        }
    }
}

@Composable
private fun RecentGamesCard(
    detail: NbaPlayerDetail,
    onOpenMatch: (MatchDetailRoute) -> Unit,
    motionReduced: Boolean,
    overrideGames: List<NbaPlayerGameLogItem>? = null,
    isPlayoff: Boolean = false,
) {
    val colors = LiquidTheme.colors
    var recentCount by rememberSaveable { mutableIntStateOf(10) }
    val games = (overrideGames ?: detail.recentGames).take(recentCount)
    val winGreen = Color(0xFF2E9E5B)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(20.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            BasicText(if (isPlayoff) "季后赛比赛" else "近期比赛", style = pStyle(colors.text1, 17, 22, FontWeight.SemiBold), maxLines = 1, softWrap = false)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                PdChip(
                    text = "近 10 场",
                    selected = recentCount == 10,
                    onClick = { recentCount = 10 },
                    motionReduced = motionReduced,
                    visualHeight = 28.dp,
                    fontSizeSp = 12,
                    lineHeightSp = 16,
                )
                PdChip(
                    text = "近 20 场",
                    selected = recentCount == 20,
                    onClick = { recentCount = 20 },
                    motionReduced = motionReduced,
                    visualHeight = 28.dp,
                    fontSizeSp = 12,
                    lineHeightSp = 16,
                )
            }
        }

        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth().height(32.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText("日期", modifier = Modifier.width(42.dp), style = pStyle(colors.text3, 11, 16), maxLines = 1, softWrap = false)
            BasicText("对手", modifier = Modifier.weight(1f).padding(start = 2.dp, end = 6.dp), style = pStyle(colors.text3, 11, 16), maxLines = 1, softWrap = false)
            BasicText("比分", modifier = Modifier.width(56.dp), style = pStyle(colors.text3, 11, 16, align = TextAlign.Center), maxLines = 1, softWrap = false)
            BasicText("结果", modifier = Modifier.width(30.dp), style = pStyle(colors.text3, 11, 16, align = TextAlign.Center), maxLines = 1, softWrap = false)
            BasicText("得分", modifier = Modifier.width(38.dp), style = pStyle(colors.text3, 11, 16, align = TextAlign.Center), maxLines = 1, softWrap = false)
            BasicText("篮板", modifier = Modifier.width(34.dp), style = pStyle(colors.text3, 11, 16, align = TextAlign.Center), maxLines = 1, softWrap = false)
            BasicText("助攻", modifier = Modifier.width(34.dp), style = pStyle(colors.text3, 11, 16, align = TextAlign.Center), maxLines = 1, softWrap = false)
            Spacer(Modifier.width(6.dp))
        }
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))

        if (games.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().height(64.dp), contentAlignment = Alignment.Center) {
                BasicText("暂无该赛季逐场记录", style = pStyle(colors.text3, 12, 16), maxLines = 1)
            }
        } else {
            games.forEachIndexed { idx, g ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .then(
                            if (g.eventId.isNotBlank()) Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,role = Role.Button) {
                                onOpenMatch(playerGameLogToMatchRoute(g, detail.profile))
                            } else Modifier,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(g.dateLabel.ifBlank { "—" }, modifier = Modifier.width(42.dp), style = pStyle(colors.text3, 11, 16, tnum = true), maxLines = 1, softWrap = false)
                    BasicText(
                        "${if (g.isHome) "vs" else "@"} ${g.opponentNameCn}",
                        modifier = Modifier.weight(1f).padding(start = 2.dp, end = 6.dp),
                        style = pStyle(colors.text1, 13, 18, FontWeight.Medium),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    ColoredScoreText(
                        text = if (g.ownScore != null && g.oppScore != null) "${g.ownScore}:${g.oppScore}" else "—",
                        color = colors.text1,
                        mutedColor = colors.text2,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.width(56.dp),
                        textAlign = TextAlign.Center,
                        enabled = g.ownScore != null && g.oppScore != null,
                    )
                    Box(modifier = Modifier.width(30.dp), contentAlignment = Alignment.Center) {
                        if (g.resultTag == "胜" || g.resultTag == "负") {
                            val isWin = g.resultTag == "胜"
                            val fg = when {
                                isWin -> winGreen
                                colors.isDark -> Color(0xFFFF8080)
                                else -> colors.accentText
                            }
                            val bg = if (isWin) winGreen.copy(alpha = 0.12f) else colors.accentSoft
                            Box(
                                modifier = Modifier.size(20.dp).clip(RoundedCornerShape(6.dp)).background(bg),
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText(if (isWin) "W" else "L", style = pStyle(fg, 11, 13, FontWeight.Bold, TextAlign.Center), maxLines = 1, softWrap = false)
                            }
                        } else {
                            BasicText("—", style = pStyle(colors.text3, 11, 13, align = TextAlign.Center), maxLines = 1)
                        }
                    }
                    BasicText(g.pts.toString(), modifier = Modifier.width(38.dp), style = pStyle(colors.accentText, 13, 18, FontWeight.Bold, TextAlign.Center, tnum = true), maxLines = 1, softWrap = false)
                    BasicText(g.reb.toString(), modifier = Modifier.width(34.dp), style = pStyle(colors.text2, 12, 16, align = TextAlign.Center, tnum = true), maxLines = 1, softWrap = false)
                    BasicText(g.ast.toString(), modifier = Modifier.width(34.dp), style = pStyle(colors.text2, 12, 16, align = TextAlign.Center, tnum = true), maxLines = 1, softWrap = false)
                    Spacer(Modifier.width(6.dp))
                }
                if (idx < games.lastIndex) {
                    Box(Modifier.fillMaxWidth().padding(start = 44.dp).height(0.5.dp).background(colors.hairline))
                }
            }
        }
    }
}

@Composable
private fun PdSkBar(widthDp: Dp, heightDp: Dp, modifier: Modifier = Modifier) {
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
private fun PdMetricSlot(widthDp: Dp, barHeightDp: Dp, style: TextStyle, align: Alignment = Alignment.Center, metricText: String = "国") {
    val colors = LiquidTheme.colors
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = align) {
        BasicText(
            text = metricText,
            style = style.copy(color = Color.Transparent),
            modifier = Modifier.clearAndSetSemantics {},
            maxLines = 1,
            softWrap = false,
        )
        Box(
            Modifier
                .width(widthDp)
                .height(barHeightDp)
                .clip(RoundedCornerShape(percent = 50))
                .background(colors.text3.copy(alpha = 0.12f)),
        )
    }
}

@Composable
private fun PlayerHeaderSkeletonCard() {
    val colors = LiquidTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(26.dp)
            .clip(RoundedCornerShape(26.dp))
            .padding(16.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(72.dp).clip(RoundedCornerShape(18.dp)).background(colors.text3.copy(alpha = 0.12f)))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                PdMetricSlot(116.dp, 20.dp, pStyle(colors.text1, 22, 28, FontWeight.Bold), Alignment.CenterStart)
                Spacer(Modifier.height(2.dp))
                PdMetricSlot(88.dp, 12.dp, pStyle(colors.text2, 13, 18), Alignment.CenterStart, metricText = "J")
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .width(48.dp)
                            .height(24.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(colors.text3.copy(alpha = 0.12f)),
                    )
                    Spacer(Modifier.width(6.dp))
                    BasicText("NBA", style = pStyle(colors.text3, 12, 16), maxLines = 1)
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.innerFill)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(26.dp).clip(CircleShape).background(colors.text3.copy(alpha = 0.12f)))
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) { PdMetricSlot(72.dp, 13.dp, pStyle(colors.text1, 14, 20, FontWeight.SemiBold), Alignment.CenterStart) }
            BasicText("查看球队详情", style = pStyle(colors.text3, 12, 16), maxLines = 1, softWrap = false)
            Spacer(Modifier.width(4.dp))
            AppIcon(pathData = AppIcons.Chevron, tint = colors.text3, size = 14.dp)
        }

        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
        Spacer(Modifier.height(10.dp))
        val gridLabels = listOf(
            listOf("位置", "身高", "体重"),
            listOf("年龄", "出生日期", "国家"),
            listOf("选秀年份", "选秀顺位", "球龄"),
        )
        gridLabels.forEachIndexed { rIdx, rowLabels ->
            if (rIdx > 0) Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                rowLabels.forEach { label ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        BasicText(label, style = pStyle(colors.text3, 11, 13, align = TextAlign.Center), maxLines = 1, softWrap = false)
                        Spacer(Modifier.height(2.dp))
                        PdMetricSlot(36.dp, 11.dp, pStyle(colors.text1, 13, 18, FontWeight.SemiBold, align = TextAlign.Center), Alignment.Center)
                    }
                }
            }
        }
    }
}

@Composable
private fun SeasonAveragesSkeletonCard() {
    val colors = LiquidTheme.colors
    Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            BasicText("赛季场均", style = pStyle(colors.text1, 17, 22, FontWeight.SemiBold), maxLines = 1)
            BasicText("加载中…", style = pStyle(colors.text3, 11, 16), maxLines = 1, softWrap = false)
        }

        Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
            listOf(Triple("avgPoints", "得分", true), Triple("avgRebounds", "篮板", false), Triple("avgAssists", "助攻", false)).forEach { (_, label, _) ->
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    PdMetricSlot(40.dp, 22.dp, pStyle(colors.text1, 24, 30, FontWeight.ExtraBold, TextAlign.Center, tnum = true), Alignment.Center, metricText = "0")
                    Spacer(Modifier.height(2.dp))
                    BasicText(label, style = pStyle(colors.text2, 12, 16), maxLines = 1)
                    Spacer(Modifier.height(2.dp))
                    Box(modifier = Modifier.height(16.dp), contentAlignment = Alignment.Center) { PdSkBar(36.dp, 10.dp) }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("抢断", "盖帽", "时间").forEach { label ->
                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.width(26.dp), contentAlignment = Alignment.Center) {
                        BasicText(
                            "0",
                            style = pStyle(colors.text1, 15, 20, FontWeight.Bold, tnum = true).copy(color = Color.Transparent),
                            modifier = Modifier.clearAndSetSemantics {},
                            maxLines = 1,
                            softWrap = false,
                        )
                        Box(Modifier.width(22.dp).height(14.dp).clip(RoundedCornerShape(percent = 50)).background(colors.text3.copy(alpha = 0.12f)))
                    }
                    Spacer(Modifier.width(4.dp))
                    BasicText(label, style = pStyle(colors.text3, 11, 16), maxLines = 1)
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
        Spacer(Modifier.height(8.dp))
        listOf("投篮", "三分", "罚球").forEach { label ->
            Row(modifier = Modifier.fillMaxWidth().height(28.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicText(label, modifier = Modifier.width(32.dp), style = pStyle(colors.text2, 12, 16), maxLines = 1)
                Box(modifier = Modifier.width(48.dp), contentAlignment = Alignment.CenterStart) {
                    BasicText(
                        "0",
                        style = pStyle(colors.text1, 12, 18, FontWeight.SemiBold).copy(color = Color.Transparent),
                        modifier = Modifier.clearAndSetSemantics {},
                        maxLines = 1,
                        softWrap = false,
                    )
                    Box(Modifier.width(34.dp).height(13.dp).clip(RoundedCornerShape(percent = 50)).background(colors.text3.copy(alpha = 0.12f)))
                }
                Spacer(Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(colors.text3.copy(alpha = 0.12f)))
                Spacer(Modifier.width(8.dp))
                Box(modifier = Modifier.width(56.dp))
            }
        }
    }
}

@Composable
private fun ShotHeatmapSkeletonCard() {
    val colors = LiquidTheme.colors
    Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth().height(44.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            BasicText("投篮热图", style = pStyle(colors.text1, 17, 22, FontWeight.SemiBold), maxLines = 1, softWrap = false)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf("本赛季", "近 10 场").forEach { text ->
                    Box(modifier = Modifier.height(44.dp), contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .height(30.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(colors.innerFill)
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText(text, style = pStyle(colors.text2, 12, 16, FontWeight.SemiBold), maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth().height(44.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("投篮热区", "投篮散点").forEach { text ->
                Box(modifier = Modifier.weight(1f).height(44.dp), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(colors.innerFill)
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(text, style = pStyle(colors.text2, 13, 18, FontWeight.SemiBold), maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(262.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.innerFill),
            contentAlignment = Alignment.Center,
        ) {
            PdSkBar(120.dp, 14.dp)
        }

        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            listOf("命中率较高", "中等", "命中率较低").forEach { label ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(colors.text3.copy(alpha = 0.12f)))
                    Spacer(Modifier.width(5.dp))
                    BasicText(label, style = pStyle(colors.text1, 12, 16, FontWeight.Medium), maxLines = 1, softWrap = false)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        BasicText(
            "上方为命中率、下方为命中数/出手数；两分按 52%/40%、三分按 36%/29% 分档，不含罚球。",
            modifier = Modifier.padding(horizontal = 4.dp),
            style = pStyle(colors.text3, 11, 15),
        )

        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth().height(18.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            PdSkBar(104.dp, 12.dp)
            PdSkBar(104.dp, 12.dp)
        }
    }
}
