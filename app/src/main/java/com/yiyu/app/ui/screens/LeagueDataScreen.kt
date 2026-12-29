package com.yiyu.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.remember
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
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
import com.yiyu.app.data.EspnMatchMapping
import com.yiyu.app.data.LeagueStandingRow
import com.yiyu.app.data.SkeletonMetrics
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.ErrorRetryCard
import com.yiyu.app.ui.components.MatchTeamBadge
import com.yiyu.app.ui.liquidglass.GlassChannelBar
import com.yiyu.app.ui.liquidglass.LargeSegmentedControl
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.LocalContentBackdrop
import com.yiyu.app.ui.liquidglass.LocalMotionReduced
import com.yiyu.app.ui.liquidglass.MainTabHeaderBar
import com.yiyu.app.ui.liquidglass.TopBarIconButton
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.state.AthleteStatCategories
import com.yiyu.app.ui.state.LeagueDataViewModel
import com.yiyu.app.ui.state.LeagueTabs
import java.util.Locale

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
) {
    val colors = LiquidTheme.colors
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (vm.selectedLeague == 0) {
            item(key = "ld_nba_stand_cap", contentType = "cap") {
                SectionLabel(
                    left = "球队排名",
                    right = if (vm.nbaStandings.isEmpty() && vm.nbaStandingsLoading) "加载中…" else "胜场 · 负场 · 胜率 · 胜差",
                )
            }

            val east = vm.nbaStandings.filter { it.groupLabel == "东部" }.ifEmpty { vm.nbaStandings.take(15) }
            val west = vm.nbaStandings.filter { it.groupLabel == "西部" }.ifEmpty { vm.nbaStandings.drop(15).take(15) }

            when {
                vm.nbaStandings.isEmpty() && vm.nbaStandingsLoading -> {
                    item(key = "ld_nba_east", contentType = "nba_table") {
                        NbaStandingSkeletonCard("东部联盟")
                    }
                    item(key = "ld_nba_west", contentType = "nba_table") {
                        NbaStandingSkeletonCard("西部联盟")
                    }
                }
                vm.nbaStandings.isEmpty() && vm.nbaStandingsError != null -> {
                    item(key = "ld_nba_st_err", contentType = "error") {
                        ErrorRetryCard(message = vm.nbaStandingsError!!, onRetry = { vm.refresh() })
                    }
                }
                else -> {
                    if (east.isNotEmpty()) {
                        item(key = "ld_nba_east", contentType = "nba_table") {
                            ConferenceStandingsCard(title = "东部联盟", rows = east, onOpenTeam = onOpenTeam)
                        }
                    }
                    if (west.isNotEmpty()) {
                        item(key = "ld_nba_west", contentType = "nba_table") {
                            ConferenceStandingsCard(title = "西部联盟", rows = west, onOpenTeam = onOpenTeam)
                        }
                    }
                }
            }

            item(key = "ld_nba_ath_cap", contentType = "cap") {
                SectionLabel(left = "球员单赛季场均数据", right = "前 20 名")
            }

            item(key = "ld_ath_seg", contentType = "seg") {
                LargeSegmentedControl(
                    options = AthleteStatCategories.map { it.label },
                    selectedIndex = vm.statCategoryIndex,
                    onSelected = { vm.selectStatCategory(it) },
                    backdrop = LocalContentBackdrop.current,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item(key = "ld_ath_table", contentType = "ath_table") {
                AthleteSeasonTable(vm = vm, onOpenPlayer = onOpenPlayer)
            }

            item(key = "ld_nba_note", contentType = "note") {
                NoteText("球员榜为满足出场资格球员的赛季场均前 20 名。\n东/西部第 1–6 名为季后赛直通区（主色条），第 7–10 名为附加赛区（金色条）。统计仅供参考。")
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
private fun ConferenceStandingsCard(title: String, rows: List<LeagueStandingRow>, onOpenTeam: (LeagueStandingRow) -> Unit = {}) {
    val colors = LiquidTheme.colors
    Column(
        modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        BasicText(
            title,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            style = TextStyle(color = colors.text1, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
        )

        NbaStandingHeaderRow()
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))

        rows.forEach { row ->
            if (row.rank == 7) NbaStandingGroupLabel("附加赛区（第 7–10 名）", showDivider = false)
            if (row.rank == 11) NbaStandingGroupLabel("附加赛资格线以下", showDivider = true)
            NbaStandingDataRow(row = row, onOpenTeam = onOpenTeam)
        }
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
private fun NbaStandingHeaderRow() {
    val colors = LiquidTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().height(30.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(9.dp))
        TextCell("#", 24.dp, colors.text3, header = true)
        Box(Modifier.width(30.dp))
        BasicText("球队", modifier = Modifier.width(68.dp), style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1)
        Row(modifier = Modifier.weight(1f)) {
            TextCell("胜", 0.dp, colors.text3, header = true, modifier = Modifier.weight(1f))
            TextCell("负", 0.dp, colors.text3, header = true, modifier = Modifier.weight(1f))
            TextCell("胜率", 0.dp, colors.text3, header = true, modifier = Modifier.weight(1f))
            TextCell("胜差", 0.dp, colors.text3, header = true, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun NbaStandingDataRow(row: LeagueStandingRow, onOpenTeam: (LeagueStandingRow) -> Unit = {}) {
    val colors = LiquidTheme.colors
    val wp = row.winPct?.let { String.format(Locale.CHINA, "%.1f", it) + "%" } ?: "—"
    val barColor = when (row.rank) {
        in 1..6 -> colors.accent
        in 7..10 -> colors.gold
        else -> Color.Transparent
    }
    val streakText = EspnMatchMapping.streakLabelOf(row.streak)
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
        Column(modifier = Modifier.width(68.dp)) {
            BasicText(
                row.nameCn,
                style = TextStyle(color = colors.text1, fontSize = 13.sp, fontWeight = FontWeight.Medium, lineHeight = 17.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (streakText != null) {
                BasicText(
                    streakText,
                    style = TextStyle(
                        color = if (streakText.endsWith("连败")) colors.text3 else colors.accentText,
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        letterSpacing = 0.sp,
                        lineHeightStyle = LiquidLineHeightStyle,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(modifier = Modifier.weight(1f)) {
            TextCell(row.wins.toString(), 0.dp, colors.text1, modifier = Modifier.weight(1f))
            TextCell(row.losses.toString(), 0.dp, colors.text2, modifier = Modifier.weight(1f))
            TextCell(wp, 0.dp, colors.text1, bold = true, modifier = Modifier.weight(1f))
            TextCell(row.gamesBack ?: "—", 0.dp, colors.text2, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun AthleteSeasonTable(vm: LeagueDataViewModel, onOpenPlayer: (String) -> Unit = {}) {
    val colors = LiquidTheme.colors
    val cat = AthleteStatCategories.getOrElse(vm.statCategoryIndex) { AthleteStatCategories[0] }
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
                                AsyncImage(
                                    model = p.headshotUrl,
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop,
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
                            TextCell(p.stats[cat.statKey] ?: "—", 0.dp, colors.accentText, bold = true, sizeSp = 15, modifier = Modifier.weight(1f))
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
