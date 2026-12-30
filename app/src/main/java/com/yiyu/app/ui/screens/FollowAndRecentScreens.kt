package com.yiyu.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kyant.shapes.Capsule
import com.yiyu.app.data.RecentEntry
import com.yiyu.app.data.SettingsStore
import com.yiyu.app.data.decodeRecentEntries
import com.yiyu.app.data.decodeRecentThreads
import com.yiyu.app.data.decodeThreadReadProgress
import com.yiyu.app.data.pageForThread
import com.yiyu.app.ui.components.AppIcon
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.LiquidToastBus
import com.yiyu.app.ui.components.MatchTeamBadge
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.components.formatFullDateTime
import com.yiyu.app.ui.components.liquidButtonPress
import com.yiyu.app.ui.components.liquidRowPress
import com.yiyu.app.ui.components.pressScaleFeedback
import com.yiyu.app.ui.liquidglass.LargeSegmentedControl
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.LocalContentBackdrop
import com.yiyu.app.ui.liquidglass.LocalMotionReduced
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.liquidglass.solidGlassButton
import com.yiyu.app.ui.navigation.TeamDetailRoute
import com.yiyu.app.ui.navigation.ThreadRoute

private fun fsText(
    color: Color,
    sp: Int,
    lh: Int,
    weight: FontWeight = FontWeight.Normal,
    align: TextAlign = TextAlign.Start,
): TextStyle = TextStyle(
    color = color,
    fontSize = sp.sp,
    lineHeight = lh.sp,
    fontWeight = weight,
    textAlign = align,
    letterSpacing = 0.sp,
    lineHeightStyle = LiquidLineHeightStyle,
)

@Composable
private fun FollowHairline(start: Dp = 16.dp) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = start)
            .height(0.5.dp)
            .background(LiquidTheme.colors.hairline),
    )
}

@Composable
private fun FollowPlayerAvatar(entry: RecentEntry, size: Dp) {
    val colors = LiquidTheme.colors
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(colors.accentSoft),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = entry.name.trim().take(1).ifBlank { "球" },
            style = fsText(colors.accentText, 13, 18, FontWeight.SemiBold),
            maxLines = 1,
            softWrap = false,
        )
        val url = entry.logoUrl?.takeIf { it.isNotBlank() }
            ?: if (entry.id.isNotBlank() && entry.id.all { it.isDigit() }) {
                "https://a.espncdn.com/i/headshots/nba/players/full/${entry.id}.png"
            } else {
                null
            }
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
    }
}

@Composable
fun FollowTogglePill(followed: Boolean, onClick: () -> Unit) {
    val colors = LiquidTheme.colors
    Box(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .widthIn(min = 44.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .height(34.dp)
                .pressScaleFeedback(0.94f, enabled = !LocalMotionReduced.current)
                .solidGlassButton(Capsule())
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (followed) {
                AppIcon(pathData = AppIcons.Check, tint = colors.accent, size = 13.dp, strokeWidth = 2.2f)
                Spacer(Modifier.width(4.dp))
                BasicText("已关注", style = fsText(colors.accentText, 13, 18, FontWeight.SemiBold), maxLines = 1, softWrap = false)
            } else {
                BasicText("+ 关注", style = fsText(colors.accentText, 13, 18, FontWeight.SemiBold), maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun FollowRemoveButton(onClick: () -> Unit) {
    val colors = LiquidTheme.colors
    Box(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .widthIn(min = 64.dp)
            .liquidButtonPress(onClick = onClick)
            .padding(end = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .height(30.dp)
                .solidGlassButton(Capsule())
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            BasicText("取消关注", style = fsText(colors.text2, 12, 16, FontWeight.Medium), maxLines = 1, softWrap = false)
        }
    }
}

@Composable
fun FollowHubScreen(
    settingsStore: SettingsStore,
    onBack: () -> Unit,
    onOpenTeam: (TeamDetailRoute) -> Unit = {},
    onOpenPlayer: (String) -> Unit = {},
) {
    val colors = LiquidTheme.colors
    val settings by settingsStore.settings.collectAsStateWithLifecycle()
    val teams = remember(settings.followedTeamsJson) { decodeRecentEntries(settings.followedTeamsJson) }
    val players = remember(settings.followedPlayersJson) { decodeRecentEntries(settings.followedPlayersJson) }

    SubPageScaffold(title = "我的关注", onBack = onBack) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            if (teams.isNotEmpty()) {
                item(key = "fh_teams", contentType = "group") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        GroupCaption("球队关注（${teams.size}/50）")
                        Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp)) {
                            teams.forEachIndexed { idx, e ->
                                Row(modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 56.dp)
                                            .liquidRowPress(shape = RoundedCornerShape(0.dp), role = Role.Button, onClick = { onOpenTeam(TeamDetailRoute(e.id, e.name, e.logoUrl)) })
                                            .padding(start = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        MatchTeamBadge(logoUrl = e.logoUrl, teamName = e.name, size = 32.dp)
                                        Spacer(Modifier.width(12.dp))
                                        BasicText(e.name, style = fsText(colors.text1, 17, 22), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    FollowRemoveButton {
                                        settingsStore.removeFollowTeam(e.id)
                                        LiquidToastBus.show("已取消关注")
                                    }
                                }
                                if (idx < teams.lastIndex) FollowHairline(16.dp)
                            }
                        }
                    }
                }
            }

            if (players.isNotEmpty()) {
                item(key = "fh_players", contentType = "group") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        GroupCaption("球员关注（${players.size}/100）")
                        Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp)) {
                            players.forEachIndexed { idx, e ->
                                Row(modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 56.dp)
                                            .liquidRowPress(shape = RoundedCornerShape(0.dp), role = Role.Button, onClick = { onOpenPlayer(e.id) })
                                            .padding(start = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        FollowPlayerAvatar(entry = e, size = 32.dp)
                                        Spacer(Modifier.width(12.dp))
                                        BasicText(e.name, style = fsText(colors.text1, 17, 22), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    FollowRemoveButton {
                                        settingsStore.removeFollowPlayer(e.id)
                                        LiquidToastBus.show("已取消关注")
                                    }
                                }
                                if (idx < players.lastIndex) FollowHairline(16.dp)
                            }
                        }
                    }
                }
            }

            if (teams.isEmpty() && players.isEmpty()) {
                item(key = "fh_empty_all", contentType = "empty") {
                    Box(
                        modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText("还没有关注的球队或球员，可在详情页右上角点「+ 关注」添加", style = fsText(colors.text2, 15, 20))
                    }
                }
            }

            item(key = "fh_footer") {
                SectionFooter("点击左侧条目进入详情；取消关注不影响比赛页的球队筛选。添加新关注请前往球队或球员详情右上角点「+ 关注」。")
            }
        }
    }
}

@Composable
private fun RecentEntryRow(
    entry: RecentEntry,
    isTeam: Boolean,
    onClick: () -> Unit,
) {
    val colors = LiquidTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .liquidRowPress(shape = RoundedCornerShape(0.dp), role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isTeam) {
            MatchTeamBadge(logoUrl = entry.logoUrl, teamName = entry.name, size = 28.dp)
        } else {
            FollowPlayerAvatar(entry = entry, size = 28.dp)
        }
        Spacer(Modifier.width(12.dp))
        BasicText(entry.name, style = fsText(colors.text1, 16, 21), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.width(6.dp))
        AppIcon(pathData = AppIcons.Chevron, tint = colors.text3, size = 16.dp, strokeWidth = 2f)
    }
}

@Composable
fun RecentHistoryScreen(
    settingsStore: SettingsStore,
    onBack: () -> Unit,
    onOpenTeam: (TeamDetailRoute) -> Unit = {},
    onOpenPlayer: (String) -> Unit = {},
    onOpenThread: (ThreadRoute) -> Unit = {},
) {
    val colors = LiquidTheme.colors
    val settings by settingsStore.settings.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }

    val threads = remember(settings.recentThreadsJson) { decodeRecentThreads(settings.recentThreadsJson) }
    val teams = remember(settings.recentTeamsJson) { decodeRecentEntries(settings.recentTeamsJson) }
    val players = remember(settings.recentPlayersJson) { decodeRecentEntries(settings.recentPlayersJson) }

    val canClear = when (tab) {
        1 -> threads.isNotEmpty()
        2 -> teams.isNotEmpty()
        3 -> players.isNotEmpty()
        else -> !(threads.isEmpty() && teams.isEmpty() && players.isEmpty())
    }
    val clearAction: () -> Unit = {
        when (tab) {
            1 -> settingsStore.clearRecentThreads()
            2 -> settingsStore.clearRecentTeams()
            3 -> settingsStore.clearRecentPlayers()
            else -> settingsStore.clearAllRecent()
        }
        LiquidToastBus.show("已清空最近浏览")
    }

    val showThreads = (tab == 0 || tab == 1) && threads.isNotEmpty()
    val showTeams = (tab == 0 || tab == 2) && teams.isNotEmpty()
    val showPlayers = (tab == 0 || tab == 3) && players.isNotEmpty()
    val pageEmpty = when (tab) {
        1 -> threads.isEmpty()
        2 -> teams.isEmpty()
        3 -> players.isEmpty()
        else -> !showThreads && !showTeams && !showPlayers
    }

    SubPageScaffold(
        title = "最近浏览",
        onBack = onBack,
        rightAction = if (!canClear) null else {
            { _ ->
                Box(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .widthIn(min = 56.dp)
                        .liquidButtonPress(onClick = clearAction)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    BasicText("清空", style = fsText(colors.accentText, 13, 18, FontWeight.Medium), maxLines = 1, softWrap = false)
                }
            }
        },
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item(key = "rh_tabs", contentType = "tabs") {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    LargeSegmentedControl(
                        options = listOf("全部", "帖子", "球队", "球员"),
                        selectedIndex = tab,
                        onSelected = { tab = it },
                        modifier = Modifier.fillMaxWidth(),
                        backdrop = LocalContentBackdrop.current,
                        reduceMotion = settings.motionReduced,
                    )
                }
            }

            if (showThreads) {
                item(key = "rh_threads", contentType = "group") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        GroupCaption(if (tab == 1) "帖子浏览记录" else "帖子")
                        Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp)) {
                            threads.forEachIndexed { idx, e ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .liquidRowPress(
                                            shape = RoundedCornerShape(0.dp),
                                            role = Role.Button,
                                            onClick = { onOpenThread(ThreadRoute(tid = e.tid, boardName = e.boardName)) },
                                        )
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        BasicText(e.title, style = fsText(colors.text1, 15, 20, FontWeight.Medium), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Spacer(Modifier.height(4.dp))
                                        val sub = if (e.boardName.isNotBlank()) "${e.boardName} · ${formatFullDateTime(e.viewedAtMs)}" else formatFullDateTime(e.viewedAtMs)
                                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                            BasicText(sub, modifier = Modifier.weight(1f), style = fsText(colors.text3, 12, 16), maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                            val progressMap = remember(settings.threadReadProgressJson) { decodeThreadReadProgress(settings.threadReadProgressJson) }
                                            val readPg = pageForThread(progressMap, e.tid)
                                            if (settings.recordThreadReadPosition && readPg >= 2) {
                                                Spacer(Modifier.width(6.dp))
                                                Box(
                                                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(colors.innerFill).padding(horizontal = 6.dp, vertical = 1.dp),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    BasicText("读至 P$readPg", style = fsText(colors.accentText, 10, 14, FontWeight.SemiBold), maxLines = 1, softWrap = false)
                                                }
                                            }
                                        }
                                    }
                                    if (!e.coverUrl.isNullOrBlank()) {
                                        Spacer(Modifier.width(10.dp))
                                        AsyncImage(
                                            model = e.coverUrl,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(width = 64.dp, height = 46.dp)
                                                .clip(RoundedCornerShape(8.dp)),
                                        )
                                    }
                                }
                                if (idx < threads.lastIndex) FollowHairline(16.dp)
                            }
                        }
                    }
                }
            }

            if (showTeams) {
                item(key = "rh_teams", contentType = "group") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        GroupCaption("球队")
                        Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp)) {
                            teams.forEachIndexed { idx, e ->
                                RecentEntryRow(entry = e, isTeam = true, onClick = { onOpenTeam(TeamDetailRoute(e.id, e.name, e.logoUrl)) })
                                if (idx < teams.lastIndex) FollowHairline(56.dp)
                            }
                        }
                    }
                }
            }

            if (showPlayers) {
                item(key = "rh_players", contentType = "group") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        GroupCaption("球员")
                        Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp)) {
                            players.forEachIndexed { idx, e ->
                                RecentEntryRow(entry = e, isTeam = false, onClick = { onOpenPlayer(e.id) })
                                if (idx < players.lastIndex) FollowHairline(56.dp)
                            }
                        }
                    }
                }
            }

            if (pageEmpty) {
                item(key = "rh_empty", contentType = "empty") {
                    Box(
                        modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText("暂无最近浏览记录", style = fsText(colors.text2, 15, 20))
                    }
                }
            }
        }
    }
}
