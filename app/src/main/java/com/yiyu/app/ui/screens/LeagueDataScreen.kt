package com.yiyu.app.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.kyant.backdrop.Backdrop
import com.kyant.shapes.Capsule
import com.yiyu.app.data.EspnMatchMapping
import com.yiyu.app.data.LeagueStandingRow
import com.yiyu.app.data.NBA_STANDING_COLUMNS_EXTENDED
import com.yiyu.app.data.NbaStandingsDetailLogic
import com.yiyu.app.data.PlayerTeamExtraLogic
import com.yiyu.app.data.TeamDirectory
import com.yiyu.app.data.PlayoffBracketLogic
import com.yiyu.app.data.SkeletonMetrics
import com.yiyu.app.data.formatAthleteStatValue
import com.yiyu.app.data.nbaStandingExtendedColumnValues
import com.yiyu.app.poster.AthleteLeaderPosterRow
import com.yiyu.app.poster.buildAthleteLeaderPosterData
import com.yiyu.app.poster.renderAthleteLeaderPoster
import com.yiyu.app.ui.components.AppIcon
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.ErrorRetryCard
import com.yiyu.app.ui.components.LiquidToastBus
import com.yiyu.app.ui.components.MatchTeamBadge
import com.yiyu.app.ui.components.PlayerHeadshotImage
import com.yiyu.app.ui.components.PosterPreviewDialog
import com.yiyu.app.ui.components.liquidRowPress
import com.yiyu.app.ui.liquidglass.GlassChannelBar
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.LocalMotionReduced
import com.yiyu.app.ui.liquidglass.LargeSegmentedControl
import com.yiyu.app.ui.liquidglass.MainTabHeaderBar
import com.yiyu.app.ui.liquidglass.TopBarIconButton
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.liquidglass.solidGlassButton
import com.yiyu.app.ui.state.AllAthleteStatCategories
import com.yiyu.app.ui.state.LeagueDataViewModel
import com.yiyu.app.ui.state.LeagueTabs
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun DataTopChrome(
    selectedLeague: Int,
    onSelectLeague: (Int) -> Unit,
    onRefresh: () -> Unit,
    chromeBackdrop: Backdrop?,
    visiblePaths: List<String> = LeagueTabs.map { it.second },
) {
    val pairs = visiblePaths.mapNotNull { p ->
        val idx = LeagueTabs.indexOfFirst { it.second == p }
        if (idx >= 0) idx to LeagueTabs[idx].first else null
    }.ifEmpty { LeagueTabs.indices.map { idx -> idx to LeagueTabs[idx].first } }
    Column(modifier = Modifier.fillMaxWidth()) {
        MainTabHeaderBar(
            title = "数据",
            action = {
                TopBarIconButton(
                    iconPath = AppIcons.Refresh,
                    contentDescription = "刷新数据",
                    onClick = onRefresh,
                    backdrop = chromeBackdrop,
                )
            },
        )
        Spacer(Modifier.height(4.dp))
        GlassChannelBar(
            items = pairs.map { it.second },
            selectedIndex = pairs.indexOfFirst { it.first == selectedLeague }.coerceAtLeast(0),
            onSelected = { slot -> pairs.getOrNull(slot)?.first?.let { onSelectLeague(it) } },
            modifier = Modifier.padding(horizontal = 16.dp),
            backdrop = chromeBackdrop,
            reduceMotion = LocalMotionReduced.current,
        )
    }
}

@Composable
fun LeagueDataContent(
    vm: LeagueDataViewModel,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    onOpenPlayer: (String) -> Unit = {},
    onOpenTeam: (LeagueStandingRow) -> Unit = {},
    onOpenPlayoffSim: () -> Unit = {},
) {
    val colors = LiquidTheme.colors
    val context = LocalContext.current
    var showLeaderPoster by remember { mutableStateOf(false) }
    var leaderPosterTick by remember { mutableIntStateOf(0) }
    var leaderBmp by remember { mutableStateOf<Bitmap?>(null) }
    var leaderLoading by remember { mutableStateOf(false) }
    var leaderErr by remember { mutableStateOf(false) }

    LaunchedEffect(vm.selectedLeague, vm.teamBoardMode) {
        if (vm.selectedLeague == 0 && vm.teamBoardMode == 1) vm.ensureTeamBoardLoaded(false)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
        if (vm.selectedLeague == 0) {
            item(key = "ld_nba_stand_cap", contentType = "cap") {
                Row(
                    modifier = Modifier.fillMaxWidth().height(44.dp).padding(start = 4.dp, end = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        "球队排名",
                        style = TextStyle(color = colors.text1, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 21.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                    )
                    ExtSeasonDropdown(
                        selectedYear = vm.standingsSeason,
                        onSelect = { vm.selectStandingsSeason(it) },
                    )
                }
            }

            item(key = "ld_nba_playoff_sim_entry", contentType = "playoff_sim_entry") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .glassCard(20.dp)
                        .liquidRowPress(RoundedCornerShape(20.dp), role = Role.Button, onClick = onOpenPlayoffSim)
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(Color.White),
                        contentAlignment = Alignment.Center,
                    ) {
                        SolidTrophyGlyph()
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BasicText(
                                text = "季后赛模拟对阵",
                                modifier = Modifier.weight(1f, fill = false),
                                style = TextStyle(color = colors.text1, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.width(6.dp))
                            BasicText(
                                text = "附加赛 · 首轮推演",
                                style = TextStyle(color = colors.accentText, fontSize = 11.sp, fontWeight = FontWeight.Medium, lineHeight = 15.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        BasicText(
                            text = PlayoffBracketLogic.topOneSummary(vm.nbaStandings),
                            style = TextStyle(color = colors.text3, fontSize = 11.5.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    AppIcon(pathData = AppIcons.Chevron, tint = colors.text3, size = 16.dp, strokeWidth = 2f)
                }
            }

            item(key = "ld_nba_stand_view_seg", contentType = "seg") {
                val scopes = listOf("总榜", "东西部", "赛区")
                Row(
                    modifier = Modifier.fillMaxWidth().height(38.dp).clip(Capsule()).background(colors.innerFill).padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    scopes.forEachIndexed { idx, label ->
                        val sel = vm.standingsScope == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(Capsule())
                                .then(if (sel) Modifier.solidGlassButton(Capsule()) else Modifier)
                                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) { vm.setStandingsScope(idx) },
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText(
                                label,
                                style = TextStyle(color = if (sel) colors.accentText else colors.text1, fontSize = 13.sp, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            val detailRows = vm.standingsDetailRows
            when {
                detailRows.isEmpty() && (vm.standingsDetailLoading || vm.standingsDetailError == null) -> {
                    item(key = "ld_nba_east", contentType = "nba_table") {
                        NbaStandingSkeletonCard("东部联盟")
                    }
                    item(key = "ld_nba_west", contentType = "nba_table") {
                        NbaStandingSkeletonCard("西部联盟")
                    }
                }
                detailRows.isEmpty() && vm.standingsDetailError != null -> {
                    item(key = "ld_nba_st_err", contentType = "error") {
                        ErrorRetryCard(message = vm.standingsDetailError ?: "排名加载失败，请重试", onRetry = { vm.retryStandingsDetail() })
                    }
                }
                vm.standingsScope == 0 -> {
                    item(key = "ld_nba_league_table", contentType = "nba_table") {
                        ConferenceStandingsCard(
                            title = "全联盟 30 队",
                            rows = NbaStandingsDetailLogic.leagueStandingsView(detailRows),
                            onOpenTeam = onOpenTeam,
                            showConferenceBars = false,
                            showPlayInLabels = false,
                            tagText = "不分东西部",
                        )
                    }
                }
                vm.standingsScope == 1 -> {
                    val ew = NbaStandingsDetailLogic.conferenceStandingsView(detailRows)
                    val east = ew.first
                    val west = ew.second
                    item(key = "ld_nba_east", contentType = "nba_table") {
                        ConferenceStandingsCard("东部联盟", east, onOpenTeam, showConferenceBars = true, showPlayInLabels = vm.standingsSeason >= 2021)
                    }
                    item(key = "ld_nba_west", contentType = "nba_table") {
                        ConferenceStandingsCard("西部联盟", west, onOpenTeam, showConferenceBars = true, showPlayInLabels = vm.standingsSeason >= 2021)
                    }
                }
                else -> {
                    val divisions = listOf("大西洋赛区", "中部赛区", "东南赛区", "西北赛区", "太平洋赛区", "西南赛区")
                    divisions.forEach { dName ->
                        val divRows = detailRows.filter { it.divisionGroup == dName }
                        if (divRows.isNotEmpty()) {
                            item(key = "ld_nba_div_$dName", contentType = "nba_table") {
                                ConferenceStandingsCard(
                                    title = dName,
                                    rows = divRows,
                                    onOpenTeam = onOpenTeam,
                                    showConferenceBars = false,
                                    showPlayInLabels = false,
                                    tagText = divRows.first().groupLabel,
                                )
                            }
                        }
                    }
                    item(key = "ld_nba_div_note", contentType = "note") {
                        BasicText(
                            "各赛区名次与胜差按本赛区内战绩计算 · 左右滑看全部 13 列",
                            style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 4.dp),
                        )
                    }
                }
            }

            item(key = "ld_board_type_seg", contentType = "seg") {
                LargeSegmentedControl(
                    options = listOf("球员榜", "球队榜"),
                    selectedIndex = vm.teamBoardMode,
                    onSelected = { vm.setTeamBoardMode(it) },
                    modifier = Modifier.fillMaxWidth(),
                    backdrop = null,
                )
            }
            if (vm.teamBoardMode == 0) {
            item(key = "ld_nba_ath_cap", contentType = "cap") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        "球员单赛季场均数据",
                        modifier = Modifier.weight(1f),
                        style = TextStyle(color = colors.text1, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 21.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                        softWrap = false,
                    )
                    BasicText(
                        "前 20 名",
                        style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                        softWrap = false,
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier.size(44.dp).liquidRowPress(CircleShape, role = Role.Button) {
                            if (vm.athleteStats.isNotEmpty()) {
                                showLeaderPoster = true
                                leaderPosterTick++
                            } else {
                                LiquidToastBus.show("榜单数据加载中，请稍后再试")
                            }
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier.size(34.dp).solidGlassButton(CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            AppIcon(pathData = AppIcons.Share, tint = colors.text2, size = 17.dp, strokeWidth = 1.8f)
                        }
                    }
                }
            }

            item(key = "ld_ath_seg", contentType = "seg") {
                val chipListState = rememberLazyListState()
                Box(modifier = Modifier.fillMaxWidth()) {
                    LazyRow(
                        state = chipListState,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                    ) {
                        itemsIndexed(
                            AllAthleteStatCategories,
                            key = { _, c -> c.sortKey },
                            contentType = { _, _ -> "ath_stat_cap" },
                        ) { _, c ->
                            val selected = vm.activeStatSortKey == c.sortKey
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .widthIn(min = 56.dp)
                                    .liquidRowPress(Capsule(), role = Role.Button, onClick = { vm.selectAthleteStatBySortKey(c.sortKey) }),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .height(32.dp)
                                        .then(if (selected) Modifier.solidGlassButton(Capsule()) else Modifier.background(colors.innerFill, Capsule()))
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText(
                                        text = c.label,
                                        style = TextStyle(
                                            color = if (selected) colors.accentText else colors.text1,
                                            fontSize = 12.5.sp,
                                            lineHeight = 16.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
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
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(24.dp)
                            .height(44.dp)
                            .background(Brush.horizontalGradient(listOf(colors.bgBase.copy(alpha = 0f), colors.bgBase))),
                    )
                }
            }

            item(key = "ld_ath_table", contentType = "ath_table") {
                AthleteSeasonTable(vm = vm, onOpenPlayer = onOpenPlayer)
            }

            item(key = "ld_nba_note", contentType = "note") {
                NoteText("球员榜为满足出场资格球员的赛季场均前 20 名。\n东/西部第 1–6 名为季后赛直通区（主色条），第 7–10 名为附加赛区（金色条）。统计仅供参考。")
            }
            } else {
                item(key = "ld_team_board_filter", contentType = "seg") {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(44.dp).padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ExtSeasonDropdown(
                            selectedYear = vm.teamBoardYear,
                            onSelect = { vm.selectTeamBoardYear(it) },
                        )
                        ExtRegPostSegment(
                            selectedType = vm.teamBoardType,
                            onSelect = { vm.selectTeamBoardType(it) },
                            modifier = Modifier.width(176.dp),
                            visualHeight = 32.dp,
                        )
                    }
                }
                item(key = "ld_team_board_table", contentType = "nba_table") {
                    TeamByteamBoardCard(vm = vm, onOpenTeam = onOpenTeam)
                }
                item(key = "ld_team_board_note", contentType = "note") {
                    NoteText("球队场均数据按联盟出赛场次统计；净胜为场均得失分差值，失误按越低越优排序。数据仅供参考。")
                }
            }
        } else {
            val cur = LeagueTabs.getOrElse(vm.selectedLeague) { LeagueTabs[1] }
            val leagueLabel = cur.first
            val keySuffix = "_${cur.second}"
            item(key = "ld_epl_cap$keySuffix", contentType = "cap") {
                SectionLabel(
                    left = "${leagueLabel}积分榜",
                    right = if (vm.soccerStandings.isEmpty() && vm.soccerLoading) "加载中…" else "场次 · 胜平负 · 净胜球 · 积分",
                )
            }

            when {
                vm.soccerStandings.isEmpty() && vm.soccerLoading -> {
                    item(key = "ld_epl_table$keySuffix", contentType = "epl_table") {
                        LeagueStandingSkeletonCard(SkeletonMetrics.expectedLeagueRows(cur.second))
                    }
                }
                vm.soccerStandings.isEmpty() && vm.soccerError != null -> {
                    item(key = "ld_epl_err$keySuffix", contentType = "error") {
                        ErrorRetryCard(message = vm.soccerError!!, onRetry = { vm.refresh() })
                    }
                }
                vm.soccerStandings.isNotEmpty() -> {
                    item(key = "ld_epl_table$keySuffix", contentType = "epl_table") {
                        EplStandingsCard(rows = vm.soccerStandings, showZoneBars = vm.selectedLeague == 1)
                    }
                    if (vm.selectedLeague == 1) {
                        item(key = "ld_epl_note$keySuffix", contentType = "note") {
                            NoteText("积分相同时排名口径以官方规则为准；蓝色条为欧战区参考（具体名额以当赛季官方规则为准），红色条为降级区（后 3 名）。")
                        }
                    }
                }
            }
        }
        }

        if (showLeaderPoster) {
            LaunchedEffect(showLeaderPoster, leaderPosterTick, vm.activeStatSortKey, vm.athleteStats) {
                if (vm.athleteStats.isEmpty()) {
                    leaderErr = true
                    leaderLoading = false
                    return@LaunchedEffect
                }
                leaderLoading = true
                leaderErr = false
                try {
                    val cat = vm.activeAthleteCategory
                    val rows = vm.athleteStats.take(10).mapIndexed { i, p ->
                        AthleteLeaderPosterRow(
                            rank = i + 1,
                            nameText = EspnMatchMapping.playerDisplayName(p.nameCn ?: p.name),
                            teamText = p.teamNameCn,
                            valueText = formatAthleteStatValue(cat.statKey, p.stats[cat.statKey]),
                            headshotUrl = p.headshotUrl,
                        )
                    }
                    val data = buildAthleteLeaderPosterData(rows = rows, label = cat.label, unitLabel = cat.unitLabel, isPercent = cat.statKey.endsWith("Pct"))
                    val rendered = withContext(Dispatchers.IO) {
                        renderAthleteLeaderPoster(context, data, dark = colors.isDark)
                    }
                    leaderBmp = rendered
                    leaderLoading = false
                } catch (ce: CancellationException) {
                    throw ce
                } catch (e: Exception) {
                    leaderErr = true
                    leaderLoading = false
                }
            }
            val posterCat = vm.activeAthleteCategory
            PosterPreviewDialog(
                title = "榜单分享海报",
                bitmap = leaderBmp,
                loading = leaderLoading,
                error = leaderErr,
                fileNameHint = "${posterCat.label}榜Top10",
                onRetry = { leaderPosterTick++ },
                onDismiss = { showLeaderPoster = false },
            )
        }
    }
}

@Composable
private fun SectionLabel(left: String, right: String) {
    val colors = LiquidTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            left,
            style = TextStyle(color = colors.text1, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 21.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            maxLines = 1,
        )
        BasicText(
            right,
            style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            maxLines = 1,
        )
    }
}

@Composable
private fun NoteText(text: String) {
    val colors = LiquidTheme.colors
    BasicText(
        text = text,
        style = TextStyle(color = colors.text3, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 8.dp),
    )
}

@Composable
private fun ConferenceStandingsCard(
    title: String,
    rows: List<LeagueStandingRow>,
    onOpenTeam: (LeagueStandingRow) -> Unit = {},
    showConferenceBars: Boolean = true,
    showPlayInLabels: Boolean = true,
    tagText: String? = null,
) {
    val colors = LiquidTheme.colors
    val hScroll = rememberScrollState()
    Column(
        modifier = Modifier.fillMaxWidth().glassCard(20.dp).standingsHorizontalDragGuard(hScroll).padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                title,
                style = TextStyle(color = colors.text1, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                maxLines = 1,
            )
            if (tagText != null) {
                Box(
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(colors.innerFill).padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    BasicText(
                        tagText,
                        style = TextStyle(color = colors.text3, fontSize = 11.sp, fontWeight = FontWeight.Medium, lineHeight = 14.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                    )
                }
            }
        }
        NbaStandingHeaderRow(hScroll = hScroll)
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))

        rows.forEach { row ->
            if (showPlayInLabels && row.rank == 7) NbaStandingGroupLabel("附加赛区（第 7–10 名）", showDivider = false)
            if (showPlayInLabels && row.rank == 11) NbaStandingGroupLabel("附加赛资格线以下", showDivider = true)
            NbaStandingDataRow(row = row, hScroll = hScroll, onOpenTeam = onOpenTeam, showConferenceBars = showConferenceBars)
        }
        BasicText(
            "走势 W=连胜、L=连败 · 赛区内/联盟内为对应战绩范围 · 左右滑动查看全部 13 列",
            style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            modifier = Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp),
        )
    }
}

@Composable
private fun NbaStandingGroupLabel(text: String, showDivider: Boolean) {
    val colors = LiquidTheme.colors
    Box(modifier = Modifier.fillMaxWidth().height(24.dp)) {
        if (showDivider) {
            Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline).align(Alignment.TopCenter))
        }
        BasicText(
            text,
            modifier = Modifier.padding(start = 9.dp).align(Alignment.CenterStart),
            style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            maxLines = 1,
        )
    }
}

@Composable
private fun NbaStandingHeaderRow(hScroll: ScrollState = rememberScrollState()) {
    val colors = LiquidTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().height(30.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(9.dp))
        TextCell("#", 24.dp, colors.text3, header = true)
        Box(Modifier.width(30.dp))
        BasicText("球队", modifier = Modifier.width(68.dp), style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1)
        Row(modifier = Modifier.weight(1f).horizontalScroll(hScroll), verticalAlignment = Alignment.CenterVertically) {
            NBA_STANDING_COLUMNS_EXTENDED.forEach { col ->
                TextCell(col.header, width = 42.dp, color = colors.text3, header = true)
            }
        }
    }
}

@Composable
private fun NbaStandingDataRow(
    row: LeagueStandingRow,
    hScroll: ScrollState = rememberScrollState(),
    onOpenTeam: (LeagueStandingRow) -> Unit = {},
    showConferenceBars: Boolean = true,
) {
    val colors = LiquidTheme.colors
    val barColor = if (showConferenceBars) {
        when (row.rank) {
            in 1..6 -> colors.accent
            in 7..10 -> colors.gold
            else -> Color.Transparent
        }
    } else {
        Color.Transparent
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,enabled = row.espnTeamId.isNotBlank(), role = Role.Button) { onOpenTeam(row) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.width(3.dp).height(16.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(barColor),
        )
        Spacer(Modifier.width(6.dp))
        TextCell(row.rank.toString(), 24.dp, if (row.rank <= 6) colors.text1 else colors.text2, bold = row.rank <= 6)
        MatchTeamBadge(logoUrl = row.logoUrl, teamName = row.nameCn, size = 24.dp, textOverride = row.abbr.ifBlank { null })
        Spacer(Modifier.width(6.dp))
        BasicText(
            row.nameCn,
            modifier = Modifier.width(68.dp),
            style = TextStyle(color = colors.text1, fontSize = 13.sp, fontWeight = FontWeight.Medium, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        val vals = nbaStandingExtendedColumnValues(row)
        Row(modifier = Modifier.weight(1f).horizontalScroll(hScroll), verticalAlignment = Alignment.CenterVertically) {
            NBA_STANDING_COLUMNS_EXTENDED.forEachIndexed { i, _ ->
                val color = when (i) {
                    1, 3 -> colors.text2
                    else -> colors.text1
                }
                TextCell(vals[i], width = 42.dp, color = color, bold = i == 2, sizeSp = 12)
            }
        }
    }
}

private val TEAM_BOARD_COLUMNS: List<Pair<String, String>> = listOf(
    "avgPoints" to "得分",
    "pointsAgainst" to "失分",
    "avgPointsDifferential" to "净胜",
    "fieldGoalPct" to "投篮",
    "threePointFieldGoalPct" to "三分",
    "freeThrowPct" to "罚球",
    "avgRebounds" to "篮板",
    "avgAssists" to "助攻",
    "avgSteals" to "抢断",
    "avgBlocks" to "盖帽",
    "avgTurnovers" to "失误",
    "gamesPlayed" to "场次",
)

private fun tbBoardText(color: Color, sp: Int, lh: Int, weight: FontWeight, tnum: Boolean = false): TextStyle =
    TextStyle(
        color = color,
        fontSize = sp.sp,
        lineHeight = lh.sp,
        fontWeight = weight,
        letterSpacing = 0.sp,
        lineHeightStyle = LiquidLineHeightStyle,
        fontFeatureSettings = if (tnum) "tnum" else null,
    )

private fun standingRowOf(teamId: String, map: Map<String, Double>, rank: Int): LeagueStandingRow {
    val teamKey = TeamDirectory.keyForNbaEspnTeamId(teamId)
    val cnName = TeamDirectory.cnNameForKey(teamKey).orEmpty().ifBlank { teamId }
    val abbr = TeamDirectory.nbaEspnAbbrForTeamId(teamId).orEmpty()
    val logoUrl = if (abbr.isNotBlank()) TeamDirectory.espnLogoUrlForNbaAbbr(abbr) else null
    return LeagueStandingRow(
        teamKey = teamKey,
        espnTeamId = teamId,
        nameCn = cnName,
        nameEn = "",
        abbr = abbr,
        logoUrl = logoUrl,
        groupLabel = "",
        rank = rank,
        wins = 0,
        losses = 0,
        draws = 0,
        played = map["gamesPlayed"]?.toInt() ?: 0,
        winPct = null,
        gamesBack = null,
        points = null,
        goalDiff = null,
        streak = null,
    )
}

@Composable
private fun TeamByteamBoardCard(vm: LeagueDataViewModel, onOpenTeam: (LeagueStandingRow) -> Unit) {
    val colors = LiquidTheme.colors
    val curKey = "${vm.teamBoardYear}_${vm.teamBoardType}"
    val hasData = vm.teamBoardLoadedKey == curKey && vm.teamBoardMaps.isNotEmpty()
    val hScroll = rememberScrollState()

    if (!hasData) {
        if (vm.teamBoardLoading || !vm.teamBoardError) {
            Column(
                modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(horizontal = 10.dp, vertical = 10.dp),
            ) {
                repeat(8) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .height(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.innerFill),
                    )
                }
            }
        } else {
            ErrorRetryCard(
                message = "所选赛季阶段暂无球队数据",
                onRetry = { vm.retryTeamBoard() },
            )
        }
        return
    }

    val sortedIds = PlayerTeamExtraLogic.sortByteamTeamIds(vm.teamBoardMaps, vm.teamBoardSortKey, vm.teamBoardSortAsc)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(20.dp)
            .standingsHorizontalDragGuard(hScroll)
            .padding(horizontal = 10.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(28.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText("球队场均数据 · 共 ${sortedIds.size} 队", style = tbBoardText(colors.text1, 14, 20, FontWeight.SemiBold), maxLines = 1, softWrap = false)
            BasicText("点表头切换排序", style = tbBoardText(colors.text3, 11, 13, FontWeight.Normal), maxLines = 1, softWrap = false)
        }
        Row(modifier = Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(modifier = Modifier.width(128.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.width(20.dp), contentAlignment = Alignment.Center) {
                    BasicText("#", style = tbBoardText(colors.text3, 11, 13, FontWeight.Medium), maxLines = 1, softWrap = false)
                }
                Spacer(Modifier.width(38.dp))
                BasicText("球队", style = tbBoardText(colors.text3, 11, 13, FontWeight.Medium), maxLines = 1, softWrap = false)
            }
            Row(modifier = Modifier.weight(1f).horizontalScroll(hScroll), verticalAlignment = Alignment.CenterVertically) {
                TEAM_BOARD_COLUMNS.forEach { (key, label) ->
                    val active = vm.teamBoardSortKey == key
                    Box(
                        modifier = Modifier
                            .width(51.dp)
                            .height(44.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                            ) { vm.setTeamBoardSort(key) },
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = if (active) label + (if (vm.teamBoardSortAsc) " ↑" else " ↓") else label,
                            style = tbBoardText(if (active) colors.accentText else colors.text3, 11, 13, if (active) FontWeight.SemiBold else FontWeight.Medium),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))

        sortedIds.forEachIndexed { idx, teamId ->
            val map = vm.teamBoardMaps[teamId].orEmpty()
            val espnId = teamId
            val logoUrl = TeamDirectory.espnLogoUrlForNbaAbbr(TeamDirectory.nbaEspnAbbrForTeamId(teamId)).takeIf { !it.isNullOrBlank() }
            val cnName = TeamDirectory.cnNameForKey(TeamDirectory.keyForNbaEspnTeamId(teamId)).orEmpty().ifBlank { teamId }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .then(if (idx % 2 == 1) Modifier.background(colors.innerFill) else Modifier)
                    .then(
                        if (espnId.isNotBlank()) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                            ) { onOpenTeam(standingRowOf(teamId, map, idx + 1)) }
                        } else {
                            Modifier
                        },
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(modifier = Modifier.width(128.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.width(20.dp), contentAlignment = Alignment.Center) {
                        BasicText(
                            "${idx + 1}",
                            style = tbBoardText(if (idx < 3) colors.text1 else colors.text3, 12, 16, if (idx < 3) FontWeight.SemiBold else FontWeight.Normal, tnum = true),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    MatchTeamBadge(logoUrl = logoUrl, teamName = cnName, size = 24.dp)
                    Spacer(Modifier.width(8.dp))
                    BasicText(
                        cnName,
                        modifier = Modifier.width(70.dp),
                        style = tbBoardText(colors.text1, 12, 16, FontWeight.Medium),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }
                Row(modifier = Modifier.weight(1f).horizontalScroll(hScroll), verticalAlignment = Alignment.CenterVertically) {
                    TEAM_BOARD_COLUMNS.forEach { (key, _) ->
                        val active = vm.teamBoardSortKey == key
                        Box(modifier = Modifier.width(51.dp), contentAlignment = Alignment.Center) {
                            BasicText(
                                text = PlayerTeamExtraLogic.formatByteamBoardValue(map, key),
                                style = tbBoardText(colors.text1, 12, 16, if (active) FontWeight.Bold else FontWeight.Medium, tnum = true),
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
private fun AthleteSeasonTable(vm: LeagueDataViewModel, onOpenPlayer: (String) -> Unit = {}) {
    val colors = LiquidTheme.colors
    val cat = vm.activeAthleteCategory
    val list = vm.athleteStats.take(20)

    Column(
        modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(30.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextCell("#", 24.dp, colors.text3, header = true)
            Box(Modifier.width(44.dp))
            BasicText("球员 / 球队", modifier = Modifier.width(112.dp), style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1)
            Row(modifier = Modifier.weight(1f)) {
                TextCell("出场", 0.dp, colors.text3, header = true, modifier = Modifier.weight(1f))
                TextCell(cat.label, 0.dp, colors.text3, header = true, modifier = Modifier.weight(1f))
            }
        }
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))

        when {
            vm.athleteLoading && list.isEmpty() -> {
                Box(Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
                    BasicText("正在加载${cat.label}榜…", style = TextStyle(color = colors.text2, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                }
            }
            list.isEmpty() -> {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    BasicText(vm.athleteError ?: "暂无球员赛季数据", style = TextStyle(color = colors.text2, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                    Spacer(Modifier.height(8.dp))
                    BasicText(
                        "点击重试",
                        style = TextStyle(color = colors.accentText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,role = Role.Button) { vm.refresh() }.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
            else -> {
                if (vm.athleteLoading) {
                    BasicText(
                        "正在刷新${cat.label}榜…",
                        style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                list.forEachIndexed { idx, p ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,enabled = p.athleteId.isNotBlank(), role = Role.Button) { onOpenPlayer(p.athleteId) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextCell((idx + 1).toString(), 24.dp, if (idx < 3) colors.accentText else colors.text2, bold = idx < 3)
                        Box(modifier = Modifier.width(44.dp)) {
                            Box(
                                modifier = Modifier
                                    .padding(start = 4.dp, end = 8.dp)
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(colors.innerFill),
                                contentAlignment = Alignment.Center,
                            ) {
                                PlayerHeadshotImage(
                                    athleteId = p.athleteId,
                                    url = p.headshotUrl,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                        Column(modifier = Modifier.width(112.dp)) {
                            BasicText(
                                EspnMatchMapping.playerDisplayName(p.nameCn ?: p.name),
                                style = TextStyle(color = colors.text1, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            BasicText(
                                p.teamNameCn,
                                style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(modifier = Modifier.weight(1f)) {
                            TextCell(p.stats["gamesPlayed"] ?: "—", 0.dp, colors.text2, modifier = Modifier.weight(1f))
                            TextCell(formatAthleteStatValue(cat.statKey, p.stats[cat.statKey]), 0.dp, colors.accentText, bold = true, sizeSp = 15, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EplStandingsCard(rows: List<LeagueStandingRow>, showZoneBars: Boolean = false) {
    val colors = LiquidTheme.colors
    Column(
        modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        LeagueStandingHeaderRow()
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))

        rows.forEach { row ->
            val barColor = when {
                !showZoneBars -> Color.Transparent
                row.rank in 1..4 -> colors.awayBlue
                row.rank >= 18 -> colors.accent
                else -> Color.Transparent
            }
            Row(
                modifier = Modifier.fillMaxWidth().height(40.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.width(3.dp).height(16.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(barColor),
                )
                Spacer(Modifier.width(6.dp))
                TextCell(row.rank.toString(), 20.dp, if (showZoneBars && row.rank <= 4) colors.accentText else colors.text2, bold = row.rank <= 4)
                MatchTeamBadge(logoUrl = row.logoUrl, teamName = row.nameCn, size = 24.dp, textOverride = row.abbr.take(3).ifBlank { null })
                BasicText(
                    row.nameCn,
                    modifier = Modifier.weight(1f).padding(start = 6.dp),
                    style = TextStyle(color = colors.text1, fontSize = 13.sp, fontWeight = FontWeight.Medium, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                TextCell(row.played.toString(), 26.dp, colors.text2)
                TextCell(row.wins.toString(), 26.dp, colors.text2)
                TextCell(row.draws.toString(), 26.dp, colors.text2)
                TextCell(row.losses.toString(), 26.dp, colors.text2)
                val gd = row.goalDiff?.let { if (it > 0) "+$it" else it.toString() } ?: "—"
                TextCell(gd, 34.dp, colors.text2)
                TextCell((row.points ?: 0).toString(), 38.dp, colors.text1, bold = true)
            }
        }
    }
}

@Composable
private fun LeagueStandingHeaderRow() {
    val colors = LiquidTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().height(30.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(9.dp))
        TextCell("#", 20.dp, colors.text3, header = true)
        Box(Modifier.width(30.dp))
        BasicText("球队", modifier = Modifier.weight(1f), style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
        TextCell("赛", 26.dp, colors.text3, header = true)
        TextCell("胜", 26.dp, colors.text3, header = true)
        TextCell("平", 26.dp, colors.text3, header = true)
        TextCell("负", 26.dp, colors.text3, header = true)
        TextCell("净胜", 34.dp, colors.text3, header = true)
        TextCell("积分", 38.dp, colors.text3, header = true)
    }
}

@Composable
private fun SkSmallBar(widthDp: Dp, heightDp: Dp, modifier: Modifier = Modifier) {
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
private fun NbaStandingSkeletonCard(title: String) {
    val colors = LiquidTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(SkeletonMetrics.nbaStandingHeightDp().dp)
            .glassCard(20.dp)
            .padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(28.dp)) {
            BasicText(
                title,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                style = TextStyle(color = colors.text1, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                maxLines = 1,
            )
        }
        NbaStandingHeaderRow()
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
        repeat(6) { NbaStandingSkRow() }
        NbaStandingGroupLabel("附加赛区（第 7–10 名）", showDivider = false)
        repeat(4) { NbaStandingSkRow() }
        NbaStandingGroupLabel("附加赛资格线以下", showDivider = true)
        repeat(5) { NbaStandingSkRow() }
    }
}

@Composable
private fun NbaStandingSkRow() {
    val colors = LiquidTheme.colors
    Row(modifier = Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(3.dp).height(16.dp))
        Spacer(Modifier.width(6.dp))
        Box(Modifier.width(24.dp), contentAlignment = Alignment.Center) { SkSmallBar(12.dp, 11.dp) }
        Box(Modifier.size(24.dp).clip(CircleShape).background(colors.text3.copy(alpha = 0.12f)))
        Spacer(Modifier.width(6.dp))
        Box(Modifier.width(68.dp), contentAlignment = Alignment.CenterStart) { SkSmallBar(38.dp, 12.dp) }
        Row(modifier = Modifier.weight(1f)) {
            repeat(4) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) { SkSmallBar(20.dp, 12.dp) }
            }
        }
    }
}

@Composable
private fun LeagueStandingSkeletonCard(expectedRows: Int) {
    val colors = LiquidTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(SkeletonMetrics.leagueStandingHeightDp(expectedRows).dp)
            .glassCard(20.dp)
            .padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        LeagueStandingHeaderRow()
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
        repeat(expectedRows) {
            Row(modifier = Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(3.dp).height(16.dp))
                Spacer(Modifier.width(6.dp))
                Box(Modifier.width(20.dp), contentAlignment = Alignment.Center) { SkSmallBar(10.dp, 11.dp) }
                Box(Modifier.size(24.dp).clip(CircleShape).background(colors.text3.copy(alpha = 0.12f)))
                Box(Modifier.weight(1f).padding(start = 6.dp), contentAlignment = Alignment.CenterStart) { SkSmallBar(48.dp, 12.dp) }
                repeat(4) { w -> Box(Modifier.width(26.dp), contentAlignment = Alignment.Center) { SkSmallBar(12.dp, 12.dp) } }
                Box(Modifier.width(34.dp), contentAlignment = Alignment.Center) { SkSmallBar(16.dp, 12.dp) }
                Box(Modifier.width(38.dp), contentAlignment = Alignment.Center) { SkSmallBar(16.dp, 12.dp) }
            }
        }
    }
}

private fun Modifier.standingsHorizontalDragGuard(scrollState: ScrollState): Modifier =
    pointerInput(scrollState) {
        val touchSlop = viewConfiguration.touchSlop
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val pointerId = down.id
            var accDx = 0f
            var accDy = 0f
            var horizontalDrag = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                if (!change.pressed) break
                val dx = change.positionChange().x
                val dy = change.positionChange().y
                if (dx == 0f && dy == 0f) continue
                if (!horizontalDrag) {
                    accDx += dx
                    accDy += dy
                    val ax = kotlin.math.abs(accDx)
                    val ay = kotlin.math.abs(accDy)
                    if (ay > touchSlop && ay > ax) break
                    if (ax > touchSlop && ax > ay) {
                        horizontalDrag = true
                        val excess = accDx - (if (accDx > 0f) touchSlop else -touchSlop)
                        change.consume()
                        if (excess != 0f) scrollState.dispatchRawDelta(-excess)
                    }
                } else {
                    change.consume()
                    if (dx != 0f) scrollState.dispatchRawDelta(-dx)
                }
            }
        }
    }

@Composable
private fun TextCell(
    text: String,
    width: Dp,
    color: Color,
    header: Boolean = false,
    bold: Boolean = false,
    sizeSp: Int = 12,
    modifier: Modifier? = null,
) {
    BasicText(
        text = text,
        modifier = modifier ?: Modifier.width(width),
        style = TextStyle(
            color = color,
            fontSize = if (header) 11.sp else sizeSp.sp,
            lineHeight = 16.sp,
            fontWeight = if (header) FontWeight.Medium else if (bold) FontWeight.Bold else FontWeight.Normal,
            textAlign = TextAlign.Center,
            fontFeatureSettings = "tnum",
            letterSpacing = 0.sp,
            lineHeightStyle = LiquidLineHeightStyle,
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun SolidTrophyGlyph() {
    Canvas(modifier = Modifier.size(20.dp)) {
        val u = size.width / 20f
        val red = Color(0xFFD93025)
        fun poly(vararg pts: Float) {
            val p = Path()
            var i = 0
            while (i < pts.size) {
                if (i == 0) p.moveTo(pts[i] * u, pts[i + 1] * u) else p.lineTo(pts[i] * u, pts[i + 1] * u)
                i += 2
            }
            p.close()
            drawPath(path = p, color = red)
        }
        poly(4f, 1f, 16f, 1f, 14.8f, 10f, 5.2f, 10f)
        poly(2.5f, 2.5f, 4f, 2.5f, 4.4f, 8f, 2.5f, 6.5f)
        poly(17.5f, 2.5f, 16f, 2.5f, 15.6f, 8f, 17.5f, 6.5f)
        poly(7f, 15f, 13f, 15f, 15.5f, 18.5f, 4.5f, 18.5f)
        drawRect(color = red, topLeft = Offset(9f * u, 10f * u), size = Size(2f * u, 5f * u))
    }
}
