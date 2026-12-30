package com.yiyu.app.ui.screens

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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yiyu.app.data.AppRepository
import com.yiyu.app.data.filterBlockedFeedItems
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.CompactFeedCard
import com.yiyu.app.ui.components.ErrorRetryCard
import com.yiyu.app.ui.components.FeedSkeletonCard
import com.yiyu.app.ui.components.pullToRefresh
import com.yiyu.app.ui.liquidglass.GlassChannelBar
import com.yiyu.app.ui.liquidglass.MainTabHeaderBar
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.TopBarIconButton
import com.yiyu.app.ui.state.HomeViewModel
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
            if (favHeader != null) {
                item(key = "home_fav_strip", contentType = "fav_strip") {
                    favHeader()
                }
            }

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
