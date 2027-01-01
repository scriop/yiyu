package com.yiyu.app.ui.screens
import com.yiyu.app.ui.navigation.ThreadRoute

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import coil3.compose.AsyncImage
import com.yiyu.app.data.SearchDirectLogic
import com.yiyu.app.data.filterBlockedFeedItems
import com.yiyu.app.ui.components.MatchTeamBadge
import com.yiyu.app.ui.components.liquidRowPress
import com.yiyu.app.ui.liquidglass.LargeSegmentedControl
import com.yiyu.app.ui.liquidglass.LocalContentBackdrop
import com.yiyu.app.ui.navigation.TeamDetailRoute
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yiyu.app.ui.components.AppIcon
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.CompactFeedCard
import com.yiyu.app.ui.components.ErrorRetryCard
import com.yiyu.app.ui.components.FeedSkeletonCard
import com.yiyu.app.ui.components.PlayerHeadshotImage
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.components.pressScaleFeedback
import com.yiyu.app.ui.components.pullToRefresh
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.LocalTopBarBackdrop
import com.yiyu.app.ui.liquidglass.glassCapsule
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.liquidglass.solidGlassButton
import com.yiyu.app.ui.state.BoardFeedViewModel
import com.yiyu.app.ui.state.SearchViewModel

@Composable
fun BoardFeedScreen(
    boardName: String,
    vm: BoardFeedViewModel,
    onOpenThread: (tid: String, boardName: String) -> Unit,
    onBack: () -> Unit,
    blockedKeywords: List<String> = emptyList(),
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val colors = LiquidTheme.colors
    var showBlockedTemp by remember { mutableStateOf(false) }
    val boardPair = remember(ui.items, blockedKeywords, showBlockedTemp) {
        if (showBlockedTemp) ui.items to 0 else filterBlockedFeedItems(ui.items, blockedKeywords)
    }
    val visibleBoardItems = boardPair.first
    val hiddenBoardCount = boardPair.second

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    SubPageScaffold(title = boardName, onBack = onBack) { pad ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .pullToRefresh(isRefreshing = ui.refreshing, onRefresh = { vm.load(true) }, indicatorTopPadding = statusTop + 56.dp),
            overscrollEffect = null,
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when {
                ui.items.isEmpty() && ui.initialLoading -> {
                    items(count = 6, key = { "bskel_$it" }, contentType = { "skeleton" }) { FeedSkeletonCard() }
                }
                ui.items.isEmpty() && ui.error != null -> {
                    item(key = "berr", contentType = "error") {
                        ErrorRetryCard(message = ui.error ?: "加载失败", onRetry = { vm.load(true) })
                    }
                }
                else -> {
                    if (ui.notice != null) {
                        item(key = "bnotice", contentType = "notice") {
                            BasicText(ui.notice!!, style = TextStyle(color = colors.accentText, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                    items(items = visibleBoardItems, key = { it.tid }, contentType = { "feed" }) { item ->
                        CompactFeedCard(item = item, onClick = { onOpenThread(item.tid, boardName) }, expansionRoute = ThreadRoute(item.tid, boardName))
                    }
                    if (hiddenBoardCount > 0) {
                        item(key = "blocked_hint_row", contentType = "blocked_hint") {
                            BlockedFeedHintRow(hiddenCount = hiddenBoardCount, onShowTemp = { showBlockedTemp = true })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BlockedFeedHintRow(hiddenCount: Int, onShowTemp: () -> Unit) {
    if (hiddenCount <= 0) return
    val colors = LiquidTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.innerFill)
            .liquidRowPress(RoundedCornerShape(12.dp), role = Role.Button, onClick = onShowTemp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = "已按屏蔽词隐藏 ${hiddenCount} 条帖子",
            style = TextStyle(color = colors.text3, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            modifier = Modifier.weight(1f),
            maxLines = 1,
            softWrap = false,
        )
        Spacer(Modifier.width(8.dp))
        BasicText(
            text = "临时显示",
            style = TextStyle(color = colors.accentText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            maxLines = 1,
            softWrap = false,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    vm: SearchViewModel,
    onOpenThread: (tid: String) -> Unit,
    onBack: () -> Unit,
    onOpenTeam: (TeamDetailRoute) -> Unit = {},
    onOpenPlayer: (String) -> Unit = {},
    blockedKeywords: List<String> = emptyList(),
) {
    val colors = LiquidTheme.colors
    var showBlockedTemp by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val mode = vm.searchMode
    val teamHits = remember(vm.query, vm.teamStandings, mode) {
        SearchDirectLogic.searchTeams(vm.query, vm.teamStandings, if (mode == 1) 10 else 3)
    }
    val playerHits = remember(vm.query, vm.playerCandidates, mode) {
        SearchDirectLogic.searchPlayers(vm.query, vm.playerCandidates, if (mode == 1) 20 else 5)
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    SubPageScaffold(
        title = "",
        onBack = { keyboard?.hide(); onBack() },
        centerContent = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .glassCapsule(backdrop = LocalTopBarBackdrop.current)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIcon(AppIcons.Search, colors.text3, size = 18.dp, strokeWidth = 2f)
                Spacer(Modifier.width(8.dp))
                BasicTextField(
                    value = vm.query,
                    onValueChange = { vm.onQueryChange(it) },
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester),
                    singleLine = true,
                    textStyle = TextStyle(color = colors.text1, fontSize = 17.sp, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { keyboard?.hide(); vm.submitSearch() }),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (vm.query.isEmpty()) {
                                BasicText(
                                    "搜索球队 / 球员 / 帖子",
                                    style = TextStyle(color = colors.text3, fontSize = 15.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                            inner()
                        }
                    },
                )
                if (vm.query.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) {
                                vm.onQueryChange("")
                                keyboard?.show()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(colors.innerFill),
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText(
                                "×",
                                style = TextStyle(color = colors.text2, fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                            )
                        }
                    }
                }
            }
        },
        rightAction = {
            Box(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = { keyboard?.hide(); vm.submitSearch() })
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    "搜索",
                    style = TextStyle(color = colors.accentText, fontSize = 16.sp, fontWeight = FontWeight.Medium, lineHeight = 21.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    maxLines = 1,
                )
            }
        },
    ) { pad ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val results = vm.results
            val localEmpty = if (mode != 2) teamHits.isEmpty() && playerHits.isEmpty() else true

            item(key = "search_mode_seg", contentType = "seg") {
                LargeSegmentedControl(
                    options = listOf("全部", "球队·球员", "帖子"),
                    selectedIndex = mode,
                    onSelected = { vm.setSearchMode(it) },
                    modifier = Modifier.fillMaxWidth(),
                    backdrop = LocalContentBackdrop.current,
                )
            }

            if (vm.query.isBlank()) {
                if (vm.searchHistory.isNotEmpty()) {
                    item(key = "search_history_cap", contentType = "caption") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicText(
                                "搜索历史",
                                style = TextStyle(color = colors.text2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                softWrap = false,
                            )
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) { vm.clearSearchHistory() }
                                    .padding(horizontal = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText(
                                    "清空",
                                    style = TextStyle(color = colors.accentText, fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    item(key = "search_history_words", contentType = "history_words") {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            for (w in vm.searchHistory) {
                                Row(
                                    modifier = Modifier
                                        .solidGlassButton(RoundedCornerShape(16.dp), fillColor = colors.innerFillStrong)
                                        .heightIn(min = 40.dp)
                                        .padding(start = 12.dp, end = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    BasicText(
                                        w,
                                        style = TextStyle(color = colors.text1, fontSize = 13.sp, fontWeight = FontWeight.Medium, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        softWrap = false,
                                        modifier = Modifier
                                            .widthIn(max = 230.dp)
                                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) { keyboard?.hide(); vm.onQueryChange(w, immediate = true) }
                                            .padding(vertical = 8.dp),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(width = 32.dp, height = 40.dp)
                                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) { vm.removeSearchHistory(w) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        BasicText(
                                            "×",
                                            style = TextStyle(color = colors.text3, fontSize = 14.sp, fontWeight = FontWeight.Medium, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                item(key = "hot_cap", contentType = "caption") {
                    BasicText(
                        "热门搜索",
                        style = TextStyle(color = colors.text2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
                    )
                }
                if (vm.hotWords.isNotEmpty()) {
                    item(key = "hot_words", contentType = "hot_words") {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            for (w in vm.hotWords) {
                                Box(
                                    modifier = Modifier
                                        .pressScaleFeedback(targetScale = 0.90f)
                                        .solidGlassButton(RoundedCornerShape(16.dp), fillColor = colors.innerFillStrong)
                                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) { vm.onQueryChange(w, immediate = true) }
                                        .padding(horizontal = 13.dp, vertical = 10.dp),
                                ) {
                                    BasicText(w, style = TextStyle(color = colors.text2, fontSize = 13.sp, fontWeight = FontWeight.Medium, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                                }
                            }
                        }
                    }
                }
                item(key = "search_hint", contentType = "hint") {
                    BasicText(
                        "支持搜索 NBA 球队、球员与社区帖子",
                        style = TextStyle(color = colors.text3, fontSize = 13.sp, fontWeight = FontWeight.Normal, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        modifier = Modifier.padding(start = 4.dp, top = if (vm.hotWords.isEmpty()) 8.dp else 0.dp),
                    )
                }
            } else {
                if (mode != 2 && teamHits.isNotEmpty()) {
                    item(key = "search_team_group", contentType = "team_group") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            BasicText(
                                "球队",
                                style = TextStyle(color = colors.text2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
                                maxLines = 1,
                                softWrap = false,
                            )
                            Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp)) {
                                for ((idx, st) in teamHits.withIndex()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 64.dp)
                                            .liquidRowPress(shape = RoundedCornerShape(0.dp), role = Role.Button, onClick = {
                                                onOpenTeam(TeamDetailRoute(st.espnTeamId, st.nameCn, st.logoUrl))
                                            })
                                            .padding(horizontal = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        MatchTeamBadge(logoUrl = st.logoUrl, teamName = st.nameCn, size = 40.dp)
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            BasicText(
                                                st.nameCn,
                                                style = TextStyle(color = colors.text1, fontSize = 16.sp, fontWeight = FontWeight.Medium, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (st.nameEn.isNotBlank()) {
                                                BasicText(
                                                    st.nameEn,
                                                    style = TextStyle(color = colors.text2, fontSize = 12.sp, fontWeight = FontWeight.Normal, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        AppIcon(pathData = AppIcons.Chevron, tint = colors.text3, size = 16.dp, strokeWidth = 2f)
                                    }
                                    if (idx < teamHits.lastIndex) {
                                        Box(Modifier.fillMaxWidth().padding(start = 68.dp).height(0.5.dp).background(colors.hairline))
                                    }
                                }
                            }
                        }
                    }
                }

                if (mode != 2 && playerHits.isNotEmpty()) {
                    item(key = "search_player_group", contentType = "player_group") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            BasicText(
                                "球员",
                                style = TextStyle(color = colors.text2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
                                maxLines = 1,
                                softWrap = false,
                            )
                            Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp)) {
                                for ((idx, cand) in playerHits.withIndex()) {
                                    val mainName = cand.nameCn.ifBlank { cand.nameEn }
                                    val subLine = listOf(
                                        cand.teamName.takeIf { it.isNotBlank() },
                                        cand.ptsText.takeIf { it.isNotEmpty() }?.let { "场均 $it 分" },
                                    ).filterNotNull().joinToString(" · ")
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 68.dp)
                                            .liquidRowPress(shape = RoundedCornerShape(0.dp), role = Role.Button, onClick = {
                                                onOpenPlayer(cand.athleteId)
                                            })
                                            .padding(horizontal = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        SearchPlayerAvatar(url = cand.headshotUrl, nameCn = mainName, athleteId = cand.athleteId)
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            BasicText(
                                                mainName,
                                                style = TextStyle(color = colors.text1, fontSize = 16.sp, fontWeight = FontWeight.Medium, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (cand.matchedNickname.isNotBlank()) {
                                                Row(modifier = Modifier.fillMaxWidth()) {
                                                    BasicText(
                                                        "外号「${cand.matchedNickname}」",
                                                        modifier = if (subLine.isEmpty()) Modifier.weight(1f) else Modifier,
                                                        style = TextStyle(color = colors.accentText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                                        maxLines = 1,
                                                        softWrap = false,
                                                    )
                                                    if (subLine.isNotEmpty()) {
                                                        BasicText(
                                                            " · $subLine",
                                                            modifier = Modifier.weight(1f),
                                                            style = TextStyle(color = colors.text2, fontSize = 12.sp, fontWeight = FontWeight.Normal, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                }
                                            } else if (subLine.isNotEmpty()) {
                                                BasicText(
                                                    subLine,
                                                    style = TextStyle(color = colors.text2, fontSize = 12.sp, fontWeight = FontWeight.Normal, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        AppIcon(pathData = AppIcons.Chevron, tint = colors.text3, size = 16.dp, strokeWidth = 2f)
                                    }
                                    if (idx < playerHits.lastIndex) {
                                        Box(Modifier.fillMaxWidth().padding(start = 72.dp).height(0.5.dp).background(colors.hairline))
                                    }
                                }
                            }
                        }
                    }
                }

                if (mode == 2 || mode == 0) {
                    val showPostHeader = !(mode == 0 && !localEmpty && results != null && results.isEmpty() && !vm.loading && vm.error == null)
                    if (showPostHeader) {
                        item(key = "search_posts_header", contentType = "caption") {
                            if (mode == 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    BasicText(
                                        "相关帖子",
                                        style = TextStyle(color = colors.text2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                    when {
                                        results != null && results.size > 5 -> {
                                            Box(
                                                modifier = Modifier
                                                    .heightIn(min = 44.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) {
                                                        keyboard?.hide()
                                                        vm.setSearchMode(2)
                                                    },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    BasicText(
                                                        "查看全部 ${results.size} 条",
                                                        style = TextStyle(color = colors.text2, fontSize = 13.sp, fontWeight = FontWeight.Medium, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                                        maxLines = 1,
                                                        softWrap = false,
                                                    )
                                                    AppIcon(pathData = AppIcons.Chevron, tint = colors.text3, size = 16.dp, strokeWidth = 2f)
                                                }
                                            }
                                        }
                                        vm.loading -> {
                                            BasicText(
                                                "更新中…",
                                                style = TextStyle(color = colors.text3, fontSize = 12.sp, fontWeight = FontWeight.Normal, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                    }
                                }
                            } else {
                                val headerText = if (results != null && results.isNotEmpty()) "帖子 · ${results.size} 条" else "帖子"
                                BasicText(
                                    headerText,
                                    style = TextStyle(color = colors.text2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                    modifier = Modifier.padding(start = 4.dp),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }

                    when {
                        results == null && vm.loading -> {
                            items(count = 2, key = { "sskel_local_$it" }, contentType = { "skeleton" }) { FeedSkeletonCard() }
                        }
                        vm.error != null && results.isNullOrEmpty() -> {
                            if (mode == 0) {
                                item(key = "search_post_error_compact", contentType = "error") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .glassCard(20.dp)
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 44.dp)
                                                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) { vm.submitSearch() },
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            BasicText(
                                                "帖子加载失败",
                                                style = TextStyle(color = colors.text2, fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                            )
                                            BasicText(
                                                "重试",
                                                style = TextStyle(color = colors.accentText, fontSize = 14.sp, fontWeight = FontWeight.Medium, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            } else {
                                item(key = "serr", contentType = "error") {
                                    ErrorRetryCard(message = vm.error ?: "帖子加载失败", onRetry = { vm.submitSearch() })
                                }
                            }
                        }
                        results != null && results.isNotEmpty() -> {
                            val rawShown = if (mode == 0) results.take(5) else results
                            val searchPair = if (showBlockedTemp) rawShown to 0 else filterBlockedFeedItems(rawShown, blockedKeywords)
                            val shown = searchPair.first
                            val hiddenSearchCount = searchPair.second
                            items(items = shown, key = { "sfeed_${it.tid}" }, contentType = { "feed" }) { item ->
                                CompactFeedCard(item = item, onClick = { onOpenThread(item.tid) })
                            }
                            if (hiddenSearchCount > 0) {
                                item(key = "blocked_hint_row", contentType = "blocked_hint") {
                                    BlockedFeedHintRow(hiddenCount = hiddenSearchCount, onShowTemp = { showBlockedTemp = true })
                                }
                            }
                        }
                        localEmpty && results != null && results.isEmpty() && !vm.loading && vm.error == null -> {
                            item(key = "sempty", contentType = "empty") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .glassCard(26.dp)
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText(
                                        if (mode == 0) "没有找到相关球队、球员或帖子" else "没有找到相关帖子",
                                        style = TextStyle(color = colors.text3, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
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

@Composable
private fun SearchPlayerAvatar(url: String?, nameCn: String, athleteId: String? = null) {
    val colors = LiquidTheme.colors
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(colors.innerFill),
        contentAlignment = Alignment.Center,
    ) {
        PlayerHeadshotImage(
            athleteId = athleteId,
            url = url,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
