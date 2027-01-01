package com.yiyu.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yiyu.app.data.AppRepository
import com.yiyu.app.data.MatchStatus
import com.yiyu.app.data.filterBlockedFeedItems
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.CompactFeedCard
import com.yiyu.app.ui.components.formatClockHm
import com.yiyu.app.ui.components.ErrorRetryCard
import com.yiyu.app.ui.components.FeedSkeletonCard
import com.yiyu.app.ui.components.MatchTeamBadge
import com.yiyu.app.ui.components.PlayerHeadshotImage
import com.yiyu.app.ui.components.liquidRowPress
import com.yiyu.app.ui.components.pressScaleFeedback
import com.yiyu.app.ui.components.pullToRefresh
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.liquidglass.solidGlassButton
import com.yiyu.app.ui.liquidglass.GlassChannelBar
import com.yiyu.app.ui.liquidglass.MainTabHeaderBar
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.TopBarIconButton
import com.yiyu.app.ui.navigation.MatchDetailRoute
import com.yiyu.app.ui.navigation.PlayerDetailRoute
import com.yiyu.app.ui.navigation.ThreadRoute
import com.yiyu.app.ui.state.HomeViewModel
import top.yukonga.miuix.kmp.nav.transition.navTransitionSource
import kotlinx.coroutines.launch
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle

@Composable
fun rememberHomeListStates(): MutableMap<String, LazyListState> =
    remember { HashMap<String, LazyListState>() }

@Composable
fun HomeContent(
    vm: HomeViewModel,
    listStates: MutableMap<String, LazyListState>,
    onOpenThread: (String) -> Unit,
    modifier: Modifier = Modifier,
    motionReduced: Boolean = false,
    favHeader: (@Composable () -> Unit)? = null,
    blockedKeywords: List<String> = emptyList(),
    onOpenPlayer: (String) -> Unit = {},
    onOpenFollowHub: () -> Unit = {},
    onOpenMatchDetail: (com.yiyu.app.data.MatchItem) -> Unit = {},
    matchRouteFor: (com.yiyu.app.data.MatchItem) -> MatchDetailRoute = { MatchDetailRoute.from(it, null) },
) {
    val state by vm.ui.collectAsStateWithLifecycle()
    val channels = state.visibleChannels.ifEmpty { AppRepository.HOME_CHANNELS }
    val channel = channels.getOrElse(state.selectedIndex) { channels[0] }
    val page = state.pages[channel.id]
    val items = page?.items.orEmpty()
    var showBlockedTemp by remember { mutableStateOf(false) }
    val homeFilterPair = remember(items, blockedKeywords, showBlockedTemp) {
        if (showBlockedTemp) items to 0 else filterBlockedFeedItems(items, blockedKeywords)
    }
    val visibleItems = homeFilterPair.first
    val hiddenBlockedCount = homeFilterPair.second
    val followSched = vm.followTeamsSchedule
    val followPlayers = vm.followPlayerStatuses
    val followNewsRows = vm.followNews
    val listState = listStates.getOrPut(channel.id) { LazyListState() }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LaunchedEffect(channel.id) {
        vm.ensureLoaded(state.selectedIndex)
    }

    LaunchedEffect(vm, channel.id) {
        vm.scrollTopEvents.collect { targetChannelId ->
            if (targetChannelId == channel.id) {
                listState.animateScrollToItem(0)
            }
        }
    }

    LaunchedEffect(listState, channel.id, vm) {
        if (channel.id != AppRepository.HOME_FOLLOW_CHANNEL_ID) return@LaunchedEffect
        snapshotFlow {
            val lastIdx = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastIdx to listState.layoutInfo.totalItemsCount
        }.collect { (last, total) ->
            if (total > 0 && last >= total - 3) vm.loadMoreFollowNews()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .pullToRefresh(
                    isRefreshing = page?.refreshing == true,
                    onRefresh = { vm.pullRefresh(state.selectedIndex) },
                    indicatorTopPadding = statusTop + 110.dp,
                ),
            overscrollEffect = null,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = statusTop + 120.dp,
                bottom = navBottom + 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (favHeader != null && channel.id != AppRepository.HOME_FOLLOW_CHANNEL_ID) {
                item(key = "home_fav_strip", contentType = "fav_strip") {
                    favHeader()
                }
            }

            if (channel.id == AppRepository.HOME_FOLLOW_CHANNEL_ID) {
                if (vm.followTeamCount > 0 || followPlayers.isNotEmpty()) {
                    item(key = "follow_schedule_block", contentType = "follow_schedule") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BasicText("关注球队赛程", style = TextStyle(color = LiquidTheme.colors.text1, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                                Box(
                                    modifier = Modifier.heightIn(min = 44.dp).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onOpenFollowHub),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText("编辑关注", style = TextStyle(color = LiquidTheme.colors.accentText, fontSize = 13.sp, fontWeight = FontWeight.Medium, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            if (followSched.isNotEmpty()) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                                ) {
                                    items(items = followSched, key = { it.matchId }, contentType = { "follow_match_card" }) { m ->
                                        val mRoute = matchRouteFor(m)
                                        val cardSourceColor = run {
                                            val l1 = LiquidTheme.colors.l1Bg
                                            val bg = LiquidTheme.colors.bgBase
                                            val a = l1.alpha.coerceIn(0f, 1f)
                                            Color(
                                                red = l1.red * a + bg.red * (1f - a),
                                                green = l1.green * a + bg.green * (1f - a),
                                                blue = l1.blue * a + bg.blue * (1f - a),
                                                alpha = 1f,
                                            )
                                        }
                                        Column(
                                            modifier = Modifier
                                                .width(170.dp)
                                                .pressScaleFeedback(targetScale = 0.98f, enabled = !motionReduced)
                                                .navTransitionSource(
                                                    route = mRoute,
                                                    cornerRadius = 20.dp,
                                                    containerColor = cardSourceColor,
                                                    sourceKey = "follow_match_${m.matchId}",
                                                )
                                                .glassCard(20.dp)
                                                .clip(RoundedCornerShape(20.dp))
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null,
                                                    role = Role.Button,
                                                    onClick = { onOpenMatchDetail(m) },
                                                )
                                                .padding(12.dp),
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                MatchTeamBadge(logoUrl = m.home.logoUrl, teamName = m.home.name, size = 22.dp)
                                                Spacer(Modifier.width(6.dp))
                                                BasicText(m.home.name, style = TextStyle(color = LiquidTheme.colors.text1, fontSize = 14.sp, fontWeight = FontWeight.Medium, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                            }
                                            Spacer(Modifier.height(8.dp))
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                MatchTeamBadge(logoUrl = m.away.logoUrl, teamName = m.away.name, size = 22.dp)
                                                Spacer(Modifier.width(6.dp))
                                                BasicText(m.away.name, style = TextStyle(color = LiquidTheme.colors.text1, fontSize = 14.sp, fontWeight = FontWeight.Medium, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                            }
                                            Spacer(Modifier.height(10.dp))
                                            val centerText = if (m.status == MatchStatus.NOT_STARTED) formatClockHm(m.startTimeMs) else "${m.home.score ?: 0} : ${m.away.score ?: 0}"
                                            val subText = m.statusDesc.ifBlank { m.leagueName }
                                            BasicText(centerText, style = TextStyle(color = LiquidTheme.colors.text1, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1, softWrap = false)
                                            Spacer(Modifier.height(2.dp))
                                            BasicText(subText, style = TextStyle(color = LiquidTheme.colors.text3, fontSize = 11.sp, fontWeight = FontWeight.Normal, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            } else {
                                Column(modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    BasicText("近期暂无关注球队赛程", style = TextStyle(color = LiquidTheme.colors.text2, fontSize = 13.sp, fontWeight = FontWeight.Normal, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                                }
                            }
                        }
                    }
                }

                if (followPlayers.isNotEmpty()) {
                    item(key = "follow_players_card", contentType = "follow_players") {
                        val playerSourceColor = run {
                            val l1 = LiquidTheme.colors.l1Bg
                            val bg = LiquidTheme.colors.bgBase
                            val a = l1.alpha.coerceIn(0f, 1f)
                            Color(
                                red = l1.red * a + bg.red * (1f - a),
                                green = l1.green * a + bg.green * (1f - a),
                                blue = l1.blue * a + bg.blue * (1f - a),
                                alpha = 1f,
                            )
                        }
                        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            followPlayers.forEach { st ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (st.athleteId.isNotBlank()) {
                                                Modifier.navTransitionSource(
                                                    route = PlayerDetailRoute(st.athleteId),
                                                    cornerRadius = 20.dp,
                                                    containerColor = playerSourceColor,
                                                    sourceKey = "follow_player_${st.athleteId}",
                                                )
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .glassCard(20.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .then(
                                            if (st.athleteId.isNotBlank()) {
                                                Modifier.liquidRowPress(RoundedCornerShape(20.dp), role = Role.Button) { onOpenPlayer(st.athleteId) }
                                            } else {
                                                Modifier
                                            },
                                        ),
                                ) {
                                    val tagColor = when (st.tagType) {
                                        0 -> Color(0xFF2E9E5B)
                                        1 -> LiquidTheme.colors.gold
                                        else -> LiquidTheme.colors.accentText
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 60.dp)
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        PlayerHeadshotImage(
                                            athleteId = st.athleteId,
                                            url = st.headshotUrl,
                                            modifier = Modifier.size(40.dp).clip(CircleShape),
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            BasicText(st.name, style = TextStyle(color = LiquidTheme.colors.text1, fontSize = 15.sp, fontWeight = FontWeight.Medium, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Spacer(Modifier.height(2.dp))
                                            BasicText(st.detail, style = TextStyle(color = LiquidTheme.colors.text2, fontSize = 11.sp, fontWeight = FontWeight.Normal, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(tagColor.copy(alpha = 0.14f)).padding(horizontal = 8.dp, vertical = 4.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            BasicText(st.tag, style = TextStyle(color = tagColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, lineHeight = 14.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1, softWrap = false)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (vm.followTeamCount > 0) {
                    item(key = "follow_news_header", contentType = "follow_news_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicText("关注球队资讯", style = TextStyle(color = LiquidTheme.colors.text1, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                            BasicText("篮球资讯官方帖 · 下拉分页加载", style = TextStyle(color = LiquidTheme.colors.text3, fontSize = 12.sp, fontWeight = FontWeight.Normal, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                        }
                    }
                    items(items = followNewsRows, key = { "follow_news_${it.item.tid}" }, contentType = { "follow_news_card" }) { row ->
                        TeamNewsCard(
                            item = row.item,
                            teamShort = row.teamShort,
                            logoUrl = null,
                            motionReduced = motionReduced,
                            expansionRoute = ThreadRoute(row.item.tid),
                            onClick = { onOpenThread(row.item.tid) },
                        )
                    }
                    item(key = "follow_news_footer", contentType = "follow_news_footer") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .then(if (vm.followNewsHasNext && !vm.followNewsLoadingMore) Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) { vm.loadMoreFollowNews() } else Modifier),
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText(
                                when {
                                    vm.followNewsLoadingMore -> "正在加载更多资讯…"
                                    followNewsRows.isEmpty() -> "暂无资讯或加载失败 · 点击重试"
                                    vm.followNewsHasNext -> "加载更多资讯"
                                    else -> "已加载全部关注球队资讯"
                                },
                                style = TextStyle(
                                    color = if (!vm.followNewsLoadingMore && (vm.followNewsHasNext || followNewsRows.isEmpty())) LiquidTheme.colors.accentText else LiquidTheme.colors.text3,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    letterSpacing = 0.sp,
                                    lineHeightStyle = LiquidLineHeightStyle,
                                ),
                            )
                        }
                    }
                }

                if (vm.followTeamCount == 0 && followPlayers.isEmpty() && followNewsRows.isEmpty() && page?.initialLoading != true) {
                    item(key = "follow_empty_guide", contentType = "follow_empty") {
                        Column(
                            modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            BasicText("还没有关注球队或球员", style = TextStyle(color = LiquidTheme.colors.text2, fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                            Spacer(Modifier.height(12.dp))
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .solidGlassButton(RoundedCornerShape(22.dp))
                                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onOpenFollowHub)
                                    .padding(horizontal = 20.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText("去关注", style = TextStyle(color = LiquidTheme.colors.text1, fontSize = 14.sp, fontWeight = FontWeight.Medium, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                            }
                        }
                    }
                }
            } else {
            if (page?.notice != null) {
                item(key = "section_notice_${channel.id}", contentType = "notice") {
                    BasicText(
                        text = page.notice.orEmpty(),
                        style = TextStyle(color = LiquidTheme.colors.accentText, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = 4.dp),
                    )
                }
            }

            when {
                items.isEmpty() && page?.initialLoading != false && page?.error == null -> {
                    items(count = 6, key = { "skel_$it" }, contentType = { "skeleton" }) {
                        FeedSkeletonCard()
                    }
                }
                items.isEmpty() && page?.error != null -> {
                    item(key = "error_card", contentType = "error") {
                        ErrorRetryCard(
                            message = page.error ?: "加载失败",
                            onRetry = { vm.pullRefresh(state.selectedIndex) },
                        )
                    }
                }
                else -> {
                    items(items = visibleItems, key = { it.tid }, contentType = { "feed" }) { item ->
                        CompactFeedCard(
                            item = item,
                            onClick = { onOpenThread(item.tid) },
                            motionReduced = motionReduced,
                        )
                    }
                    if (hiddenBlockedCount > 0) {
                        item(key = "blocked_hint_row", contentType = "blocked_hint") {
                            BlockedFeedHintRow(hiddenCount = hiddenBlockedCount, onShowTemp = { showBlockedTemp = true })
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
fun HomeTopChrome(
    selectedIndex: Int,
    onChannelSelected: (Int) -> Unit,
    onOpenSearch: () -> Unit,
    chromeBackdrop: com.kyant.backdrop.Backdrop?,
    reduceMotion: Boolean,
    channelLabels: List<String> = AppRepository.HOME_CHANNELS.map { it.label },
    onOpenTradeHub: () -> Unit = {},
) {
    val labels = channelLabels.ifEmpty { AppRepository.HOME_CHANNELS.map { it.label } }
    Column(modifier = Modifier.fillMaxWidth()) {
        MainTabHeaderBar(
            title = "首页",
            action = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TopBarIconButton(
                        iconPath = AppIcons.Swap,
                        contentDescription = "交易与流言",
                        onClick = onOpenTradeHub,
                        backdrop = chromeBackdrop,
                    )
                    TopBarIconButton(
                        iconPath = AppIcons.Search,
                        contentDescription = "搜索",
                        onClick = onOpenSearch,
                        backdrop = chromeBackdrop,
                    )
                }
            },
        )
        Spacer(Modifier.height(4.dp))
        GlassChannelBar(
            items = labels,
            selectedIndex = selectedIndex.coerceIn(0, labels.lastIndex),
            onSelected = onChannelSelected,
            modifier = Modifier.padding(horizontal = 16.dp),
            backdrop = chromeBackdrop,
            reduceMotion = reduceMotion,
        )
    }
}
