package com.yiyu.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yiyu.app.data.LeagueDisplayLogic
import com.yiyu.app.data.LEAGUE_MAIN_PATHS
import com.yiyu.app.data.MatchFilterLogic
import com.yiyu.app.data.TeamDirectory
import com.yiyu.app.data.TeamBrandColors
import com.yiyu.app.data.TeamLogoCache
import com.yiyu.app.ui.components.LocalTeamLogoRes
import com.yiyu.app.data.LocalTeamLogos
import com.yiyu.app.data.TeamFilterOption
import com.yiyu.app.ui.components.AppIcon
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.MatchTeamBadge
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.components.pressScaleFeedback
import com.yiyu.app.ui.components.liquidButtonPress
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.solidGlassButton
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.glassCapsule
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.state.TeamFilterViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeamFilterScreen(
    vm: TeamFilterViewModel,
    onBack: () -> Unit,
) {
    val colors = LiquidTheme.colors
    val settings by vm.settings.collectAsStateWithLifecycle()
    val matches by vm.matches.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var transitionSettled by remember { mutableStateOf(settings.motionReduced) }

    LaunchedEffect(settings.motionReduced) {
        if (settings.motionReduced) {
            transitionSettled = true
        } else {
            delay(380L)
            transitionSettled = true
        }
    }

    val context = LocalContext.current
    val groups = remember(matches, settings.leagueVisiblePaths, settings.showCbaMatches, settings.showOtherLeagueMatches) {
        val visPaths = LeagueDisplayLogic.parseLeagueOrderAndVisible(settings.leagueVisiblePaths, LEAGUE_MAIN_PATHS)
        val visibleMatches = matches.filter {
            LeagueDisplayLogic.matchesLeagueDisplay(it, visPaths, settings.showCbaMatches, settings.showOtherLeagueMatches)
        }
        MatchFilterLogic.buildTeamFilterGroups(visibleMatches)
    }
    val logoEntries = remember(groups) {
        groups.flatMap { g -> g.teams.map { opt -> opt.logoUrl.orEmpty() to opt.teamName } }.filter { it.first.isNotBlank() }
    }

    LaunchedEffect(transitionSettled, logoEntries) {
        if (transitionSettled && logoEntries.isNotEmpty()) {
            TeamLogoCache.warm(context, logoEntries, refreshExisting = true)
        }
    }
    val selected = settings.matchTeamFilter
    val filteredGroups = remember(groups, query) {
        val q = query.trim()
        if (q.isEmpty()) groups
        else groups.map { g -> g.copy(teams = g.teams.filter { it.teamName.contains(q, ignoreCase = true) }) }
            .filter { it.teams.isNotEmpty() }
    }

    SubPageScaffold(
        title = "筛选球队",
        onBack = onBack,
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "tf_search", contentType = "search") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .glassCapsule(backdrop = null)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIcon(pathData = AppIcons.Search, tint = colors.text3, size = 18.dp, strokeWidth = 2f)
                    Spacer(Modifier.size(8.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        textStyle = TextStyle(
                            color = colors.text1,
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            letterSpacing = 0.sp,
                            lineHeightStyle = LiquidLineHeightStyle,
                        ),
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (query.isEmpty()) {
                                    BasicText(
                                        "搜索球队名称，如：勇士 / 湖人",
                                        style = TextStyle(color = colors.text3, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                    )
                                }
                                inner()
                            }
                        },
                    )
                    if (query.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .widthIn(min = 44.dp)
                                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) { query = "" }
                                .padding(start = 8.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            BasicText(
                                "清除",
                                style = TextStyle(color = colors.accentText, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                            )
                        }
                    }
                }
            }

            item(key = "tf_summary", contentType = "summary") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        text = if (selected.isEmpty()) "未选择球队时显示全部赛程" else "已选 ${selected.size} 支球队，仅显示相关场次",
                        style = TextStyle(color = colors.text2, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                    )
                    if (selected.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .widthIn(min = 44.dp)
                                .liquidButtonPress { vm.setSelected(emptySet()) }
                                .padding(start = 8.dp),
                            contentAlignment = Alignment.CenterEnd,
                        ) {
                            BasicText(
                                "重置",
                                style = TextStyle(color = colors.accentText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }

            when {
                !transitionSettled || (loading && groups.isEmpty()) -> {
                    item(key = "tf_loading", contentType = "loading") {
                        Column(Modifier.fillMaxWidth().glassCard(20.dp).padding(12.dp)) {
                            Box(Modifier.fillMaxWidth(0.32f).height(16.dp).clip(RoundedCornerShape(8.dp)).background(colors.innerFill))
                            Spacer(Modifier.height(14.dp))
                            Box(Modifier.fillMaxWidth(0.96f).height(34.dp).clip(RoundedCornerShape(10.dp)).background(colors.innerFill))
                            Spacer(Modifier.height(8.dp))
                            Box(Modifier.fillMaxWidth(0.84f).height(34.dp).clip(RoundedCornerShape(10.dp)).background(colors.innerFill))
                            Spacer(Modifier.height(8.dp))
                            Box(Modifier.fillMaxWidth(0.62f).height(34.dp).clip(RoundedCornerShape(10.dp)).background(colors.innerFill))
                        }
                    }
                }
                filteredGroups.isEmpty() -> {
                    item(key = "tf_empty", contentType = "empty") {
                        Box(Modifier.fillMaxWidth().glassCard(20.dp).padding(26.dp), contentAlignment = Alignment.Center) {
                            BasicText(
                                if (groups.isEmpty()) "暂未获取到可筛选的球队，请稍后重试" else "没有找到「${query.trim()}」相关球队",
                                style = TextStyle(color = colors.text3, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                            )
                        }
                    }
                }
                else -> {
                    for (g in filteredGroups) {
                        item(key = "tf_cap_${g.label}", contentType = "cap") {
                            GroupCaption("${g.label}（${g.teams.size}）")
                        }
                        item(key = "tf_card_${g.label}", contentType = "team_group") {
                            val chosenInGroup = g.teams.count { it.key in selected }
                            Column(
                                modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, bottom = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    BasicText(
                                        text = if (chosenInGroup > 0) "已选 $chosenInGroup / ${g.teams.size}" else "共 ${g.teams.size} 支球队",
                                        style = TextStyle(color = colors.text3, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .widthIn(min = 44.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                role = Role.Button,
                                            ) { vm.setSelected(selected + g.teams.map { it.key }.toSet()) }
                                            .padding(horizontal = 6.dp),
                                        contentAlignment = Alignment.CenterEnd,
                                    ) {
                                        BasicText(
                                            text = "全选本组",
                                            style = TextStyle(color = colors.accentText, fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    for (opt in g.teams) {
                                        TeamFilterChip(
                                            opt = opt,
                                            selected = opt.key in selected,
                                            onClick = { vm.toggle(opt.key) },
                                            motionReduced = settings.motionReduced,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterTeamLogo(opt: TeamFilterOption, colorsInnerFill: Color, textFallback: Color, isDark: Boolean) {
    val localRes = remember(opt.logoUrl, opt.teamName) {
        LocalTeamLogoRes.resForKey(LocalTeamLogos.localKeyFor(opt.logoUrl, opt.teamName))
    }
    if (localRes != null) {
        MatchTeamBadge(logoUrl = opt.logoUrl, teamName = opt.teamName, size = 20.dp)
        return
    }

    val ver by TeamLogoCache.version.collectAsState()
    val bmp = remember(opt.logoUrl, ver) { TeamLogoCache.getBitmap(opt.logoUrl) }
    val context = LocalContext.current
    val url = opt.logoUrl

    LaunchedEffect(url, opt.teamName) {
        if (url != null && bmp == null) {
            TeamLogoCache.warm(context, listOf(url to opt.teamName), refreshExisting = false)
        }
    }

    Box(
        modifier = Modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(colorsInnerFill),
        contentAlignment = Alignment.Center,
    ) {
        if (bmp != null) {
            val imageBitmap = remember(bmp) { bmp.asImageBitmap() }
            Image(
                bitmap = imageBitmap,
                contentDescription = opt.teamName,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
            )
        } else {
            val abbr = remember(opt.teamName) { TeamDirectory.abbrFor(opt.teamName) }
            val fg = remember(opt.teamName, isDark) {
                val fgHex = TeamBrandColors.readableColor(TeamDirectory.colorsFor(opt.teamName).first, isDark)
                runCatching { Color(android.graphics.Color.parseColor(fgHex)) }.getOrDefault(textFallback)
            }
            BasicText(
                text = abbr,
                style = TextStyle(
                    color = fg,
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.sp,
                    lineHeightStyle = LiquidLineHeightStyle,
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TeamFilterChip(opt: TeamFilterOption, selected: Boolean, onClick: () -> Unit, motionReduced: Boolean = false) {
    val colors = LiquidTheme.colors
    Row(
        modifier = Modifier
            .pressScaleFeedback(targetScale = 0.90f, enabled = !motionReduced)
            .then(
                if (selected) Modifier.solidGlassButton(RoundedCornerShape(17.dp))
                else Modifier.solidGlassButton(RoundedCornerShape(17.dp), fillColor = colors.innerFill),
            )
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,role = Role.Checkbox, onClick = onClick)
            .height(34.dp)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FilterTeamLogo(opt = opt, colorsInnerFill = colors.innerFill, textFallback = colors.text2, isDark = colors.isDark)
        BasicText(
            text = opt.teamName,
            style = TextStyle(
                color = if (selected) colors.accentText else colors.text1,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                lineHeight = 18.sp,
                letterSpacing = 0.sp,
                lineHeightStyle = LiquidLineHeightStyle,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (selected) {
            AppIcon(pathData = AppIcons.Check, tint = colors.accent, size = 13.dp, strokeWidth = 2.2f)
        }
    }
}
