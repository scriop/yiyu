package com.yiyu.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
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
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.yiyu.app.ui.components.AppIcon
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.CompactFeedCard
import com.yiyu.app.ui.components.ErrorRetryCard
import com.yiyu.app.ui.components.FeedSkeletonCard
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.components.pressScaleFeedback
import com.yiyu.app.ui.components.pullToRefresh
import com.yiyu.app.ui.liquidglass.BottomSoftScrim
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.TopBarIconButton
import com.yiyu.app.ui.liquidglass.TopSoftScrim
import com.yiyu.app.ui.liquidglass.glassCapsule
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.liquidglass.solidGlassButton
import com.yiyu.app.ui.state.BoardFeedViewModel
import com.yiyu.app.ui.state.SearchViewModel
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle

@Composable
fun BoardFeedScreen(
    boardName: String,
    vm: BoardFeedViewModel,
    onOpenThread: (tid: String, boardName: String) -> Unit,
    onBack: () -> Unit,
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val colors = LiquidTheme.colors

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
                            BasicText(ui.notice!!, style = TextStyle(color = colors.accent, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                    items(items = ui.items, key = { it.tid }, contentType = { "feed" }) { item ->
                        CompactFeedCard(item = item, onClick = { onOpenThread(item.tid, boardName) })
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    vm: SearchViewModel,
    onOpenThread: (tid: String) -> Unit,
    onBack: () -> Unit,
) {
    val colors = LiquidTheme.colors
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val searchBackdrop = rememberLayerBackdrop()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgBase),
    ) {
        Box(Modifier.fillMaxSize().layerBackdrop(searchBackdrop)) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = statusTop + 66.dp,
                    bottom = navBottom + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val results = vm.results
                when {
                    vm.query.isBlank() && results == null -> {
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
                                                .clickable(role = Role.Button) { vm.onQueryChange(w, immediate = true) }
                                                .padding(horizontal = 13.dp, vertical = 8.dp),
                                        ) {
                                            BasicText(w, style = TextStyle(color = colors.text2, fontSize = 13.sp, fontWeight = FontWeight.Medium, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                                        }
                                    }
                                }
                            }
                        } else {
                            item(key = "search_hint", contentType = "hint") {
                                BasicText(
                                    "输入关键词搜索虎扑社区帖子",
                                    style = TextStyle(color = colors.text3, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                    modifier = Modifier.padding(start = 4.dp, top = 8.dp),
                                )
                            }
                        }
                    }
                    vm.loading && results.isNullOrEmpty() -> {
                        items(count = 4, key = { "sskel_$it" }, contentType = { "skeleton" }) { FeedSkeletonCard() }
                    }
                    vm.error != null -> {
                        item(key = "serr", contentType = "error") {
                            ErrorRetryCard(message = vm.error!!, onRetry = { vm.submitSearch() })
                        }
                    }
                    results != null && results.isEmpty() && !vm.loading -> {
                        item(key = "sempty", contentType = "empty") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .glassCard(26.dp)
                                    .padding(28.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText("没有找到相关帖子", style = TextStyle(color = colors.text3, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                            }
                        }
                    }
                    results != null -> {
                        item(key = "count_cap", contentType = "caption") {
                            BasicText(
                                text = "搜索结果 · ${results.size} 条${if (vm.loading) "（更新中…）" else ""}",
                                style = TextStyle(color = colors.text3, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                modifier = Modifier.padding(start = 4.dp),
                            )
                        }
                        items(items = results, key = { it.tid }, contentType = { "feed" }) { item ->
                            CompactFeedCard(item = item, onClick = { onOpenThread(item.tid) })
                        }
                    }
                }
            }
        }

        BottomSoftScrim(
            solidAboveNavBar = 0.dp,
            fadeHeight = 36.dp,
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        TopSoftScrim(
            solidBelowStatusBar = 56.dp,
            fadeBelowStatusBar = 70.dp,
            modifier = Modifier.align(Alignment.TopCenter),
            backdrop = searchBackdrop,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = 16.dp, end = 16.dp)
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TopBarIconButton(
                iconPath = AppIcons.Back,
                contentDescription = "返回",
                onClick = { keyboard?.hide(); onBack() },
                backdrop = searchBackdrop,
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .glassCapsule(backdrop = searchBackdrop)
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
                                BasicText("搜索帖子 / 话题", style = TextStyle(color = colors.text3, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                            }
                            inner()
                        }
                    },
                )
            }
            Box(
                modifier = Modifier
                    .widthIn(min = 48.dp)
                    .height(44.dp)
                    .clickable(role = Role.Button, onClick = { keyboard?.hide(); onBack() }),
                contentAlignment = Alignment.Center,
            ) {
                BasicText("取消", style = TextStyle(color = colors.accent, fontSize = 17.sp, fontWeight = FontWeight.Medium, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
            }
        }
    }
}
