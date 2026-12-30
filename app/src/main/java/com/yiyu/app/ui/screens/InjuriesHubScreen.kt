package com.yiyu.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kyant.shapes.Capsule
import com.yiyu.app.data.NbaInjuryPlayerItem
import com.yiyu.app.data.SettingsStore
import com.yiyu.app.data.TeamDirectory
import com.yiyu.app.data.decodeRecentEntries
import com.yiyu.app.data.filterAndSortInjuryGroups
import com.yiyu.app.data.summarizeInjuryCounts
import com.yiyu.app.ui.components.AppIcon
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.ErrorRetryCard
import com.yiyu.app.ui.components.MatchTeamBadge
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.components.liquidRowPress
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.TopBarIconButton
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.liquidglass.solidGlassButton
import com.yiyu.app.ui.state.InjuriesHubViewModel

private fun injText(
    color: Color,
    sp: Int,
    lh: Int,
    weight: FontWeight = FontWeight.Normal,
): TextStyle = TextStyle(
    color = color,
    fontSize = sp.sp,
    fontWeight = weight,
    lineHeight = lh.sp,
    letterSpacing = 0.sp,
    lineHeightStyle = LiquidLineHeightStyle,
)

@Composable
fun InjuriesHubScreen(
    vm: InjuriesHubViewModel,
    onBack: () -> Unit,
    onOpenPlayer: (String) -> Unit = {},
    settingsStore: SettingsStore,
) {
    val colors = LiquidTheme.colors
    val ui by vm.ui.collectAsStateWithLifecycle()
    val settings by settingsStore.settings.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { vm.ensureLoaded() }

    val followedTeamKeys = remember(settings.followedTeamsJson) {
        decodeRecentEntries(settings.followedTeamsJson)
            .mapNotNull { TeamDirectory.keyForInLeague("basketball/nba", it.name) }
            .toSet()
    }

    val baseGroups = remember(ui.groups, ui.followOnly, followedTeamKeys) {
        if (ui.followOnly) ui.groups.filter { it.teamKey.isNotBlank() && it.teamKey in followedTeamKeys } else ui.groups
    }
    val (outAll, outOnly, watchOnly) = summarizeInjuryCounts(baseGroups)
    val filteredGroups = remember(baseGroups, ui.statusFilter, followedTeamKeys) {
        filterAndSortInjuryGroups(baseGroups, ui.statusFilter, false, followedTeamKeys).first
    }

    SubPageScaffold(
        title = "伤病速览",
        onBack = onBack,
        rightAction = { bd ->
            TopBarIconButton(
                iconPath = AppIcons.Refresh,
                contentDescription = "刷新伤病数据",
                onClick = { vm.refresh() },
                backdrop = bd,
            )
        },
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = pad.calculateTopPadding(),
                bottom = pad.calculateBottomPadding() + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "inj_top", contentType = "top_bar") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val scopeLabel = if (ui.followOnly) "关注球队" else "全联盟"
                        BasicText(
                            text = "$scopeLabel $outAll 人 · ${baseGroups.size} 队有伤停记录",
                            style = injText(colors.text1, 13, 18, FontWeight.Medium),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        BasicText(
                            text = "点击球员行查看详情",
                            style = injText(colors.text3, 11, 16),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        InjuryFilterChip("全部 $outAll", ui.statusFilter == 0) { vm.selectStatusFilter(0) }
                        InjuryFilterChip("缺阵 $outOnly", ui.statusFilter == 1) { vm.selectStatusFilter(1) }
                        InjuryFilterChip("观察/成疑 $watchOnly", ui.statusFilter == 2) { vm.selectStatusFilter(2) }
                        InjuryFilterChip("只看关注", ui.followOnly) { vm.setFollowOnly(!ui.followOnly) }
                    }
                }
            }

            when {
                ui.loading && ui.groups.isEmpty() -> {
                    item(key = "inj_skeleton", contentType = "skeleton") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            repeat(3) { InjSkeletonCard() }
                        }
                    }
                }
                !ui.loading && ui.groups.isEmpty() && ui.error != null -> {
                    item(key = "inj_error", contentType = "error") {
                        ErrorRetryCard(
                            message = ui.error ?: "伤病数据加载失败",
                            onRetry = { vm.refresh() },
                        )
                    }
                }
                filteredGroups.isEmpty() -> {
                    item(key = "inj_empty", contentType = "empty") {
                        Column(
                            modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            BasicText(
                                "当前筛选下暂无伤病记录",
                                style = injText(colors.text2, 14, 20, FontWeight.Medium),
                                maxLines = 1,
                            )
                            if (ui.followOnly) {
                                Spacer(Modifier.height(6.dp))
                                BasicText(
                                    if (followedTeamKeys.isEmpty()) "可在球队详情设置关注" else "你关注的球队暂无对应状态记录",
                                    style = injText(colors.text3, 12, 16),
                                    maxLines = 1,
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .liquidRowPress(Capsule(), role = Role.Button) {
                                        vm.selectStatusFilter(0)
                                        vm.setFollowOnly(false)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .height(32.dp)
                                        .solidGlassButton(Capsule())
                                        .padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText(
                                        "查看全部",
                                        style = injText(colors.accentText, 13, 18, FontWeight.Medium),
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {
                    items(
                        items = filteredGroups,
                        key = { "inj_team_${it.teamKey}_${it.espnTeamId}" },
                        contentType = { "inj_team_card" },
                    ) { group ->
                        Column(
                            modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(vertical = 4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                MatchTeamBadge(group.logoUrl.ifBlank { null }, group.teamNameCn, size = 24.dp)
                                Spacer(Modifier.width(8.dp))
                                BasicText(
                                    group.teamNameCn,
                                    style = injText(colors.text1, 15, 20, FontWeight.SemiBold),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (group.teamKey.isNotBlank() && group.teamKey in followedTeamKeys) {
                                    Spacer(Modifier.width(6.dp))
                                    BasicText(
                                        "关注",
                                        style = injText(colors.accentText, 10, 14, FontWeight.Medium),
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                BasicText(
                                    "${group.players.size} 人",
                                    style = injText(colors.text3, 12, 16),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 12.dp)
                                    .height(0.5.dp)
                                    .background(colors.hairline),
                            )
                            group.players.forEachIndexed { idx, p ->
                                InjuryPlayerRow(p, onOpenPlayer)
                                if (idx < group.players.lastIndex) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 62.dp)
                                            .height(0.5.dp)
                                            .background(colors.hairline),
                                    )
                                }
                            }
                        }
                    }
                    item(key = "inj_footer", contentType = "footer") {
                        SectionFooter("数据来自 ESPN 伤病报告，临场状态以球队赛前公告为准\n「非伤病原因」含交易待定、个人事务等情况")
                    }
                }
            }
        }
    }
}

@Composable
private fun InjuryFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = LiquidTheme.colors
    Box(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .liquidRowPress(Capsule(), role = Role.Button, onClick = onClick)
            .padding(horizontal = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .height(30.dp)
                .then(
                    if (selected) {
                        Modifier.solidGlassButton(Capsule())
                    } else {
                        Modifier.clip(Capsule()).background(colors.innerFill)
                    },
                )
                .padding(horizontal = 9.dp),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                text = label,
                style = injText(
                    if (selected) colors.accentText else colors.text2,
                    11,
                    16,
                    if (selected) FontWeight.SemiBold else FontWeight.Normal,
                ),
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun InjSkeletonCard() {
    val colors = LiquidTheme.colors
    Column(
        modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(24.dp).clip(CircleShape).background(colors.innerFill))
            Spacer(Modifier.width(10.dp))
            Box(Modifier.width(96.dp).height(16.dp).clip(RoundedCornerShape(6.dp)).background(colors.innerFill))
        }
        repeat(3) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(colors.innerFill))
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.fillMaxWidth(0.5f).height(14.dp).clip(RoundedCornerShape(6.dp)).background(colors.innerFill))
                    Box(Modifier.fillMaxWidth(0.75f).height(12.dp).clip(RoundedCornerShape(6.dp)).background(colors.innerFill))
                }
            }
        }
    }
}

@Composable
private fun InjuryPlayerRow(p: NbaInjuryPlayerItem, onOpenPlayer: (String) -> Unit) {
    val colors = LiquidTheme.colors
    val canOpen = p.athleteId.isNotBlank() && p.athleteId.all { it.isDigit() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .liquidRowPress(
                RoundedCornerShape(12.dp),
                enabled = canOpen,
                role = Role.Button,
            ) { if (canOpen) onOpenPlayer(p.athleteId) }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.innerFill),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                text = p.nameCn.trim().take(1).ifBlank { "球" },
                style = injText(colors.text2, 14, 20, FontWeight.SemiBold),
                maxLines = 1,
                softWrap = false,
            )
            if (p.headshotUrl.isNotBlank()) {
                AsyncImage(
                    model = p.headshotUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    text = p.nameCn,
                    style = injText(colors.text1, 14, 20, FontWeight.SemiBold),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (p.posAbbr.isNotBlank()) {
                    Spacer(Modifier.width(6.dp))
                    BasicText(
                        text = p.posAbbr,
                        style = injText(colors.text3, 11, 16),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            BasicText(
                text = p.detailLine,
                style = injText(colors.text3, 12, 16),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.width(8.dp))
        val dark = colors.isDark
        val (fg, bg) = if (p.groupKey == "out") {
            (if (dark) Color(0xFFF28B82) else Color(0xFFC5221F)) to Color(0xFFD93025).copy(alpha = if (dark) 0.20f else 0.10f)
        } else {
            (if (dark) Color(0xFFFDD663) else Color(0xFF9A6700)) to Color(0xFFF9AB00).copy(alpha = if (dark) 0.20f else 0.14f)
        }
        Row(
            modifier = Modifier
                .height(24.dp)
                .clip(Capsule())
                .background(bg)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(fg))
            Spacer(Modifier.width(5.dp))
            BasicText(
                text = p.statusLabel,
                style = injText(fg, 11, 14, FontWeight.Medium),
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}
