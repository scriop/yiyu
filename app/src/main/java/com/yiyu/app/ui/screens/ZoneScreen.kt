package com.yiyu.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yiyu.app.data.BoardTopic
import com.yiyu.app.data.TeamDirectory
import com.yiyu.app.data.sortZoneCategoriesNbaFirst
import com.yiyu.app.ui.components.AppIcon
import com.yiyu.app.ui.components.liquidRowPress
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.ErrorRetryCard
import com.yiyu.app.ui.liquidglass.MainTabHeaderBar
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.liquidglass.glassCapsule
import com.yiyu.app.ui.liquidglass.solidGlassButton
import com.yiyu.app.ui.state.ZoneViewModel
import com.yiyu.app.ui.state.favShortLabel
import com.yiyu.app.ui.state.pickFavTopics
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle

@Composable
fun ZoneContent(
    vm: ZoneViewModel,
    onOpenBoard: (url: String, name: String) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    onOpenTradeHub: () -> Unit = {},
    tradePreviewText: String? = null,
    onOpenInjuriesHub: () -> Unit = {},
) {
    val state by vm.ui.collectAsStateWithLifecycle()
    val colors = LiquidTheme.colors
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val filteredGroups = remember(state.categories, state.query) {
        val q = state.query.trim()
        val base = if (q.isEmpty()) state.categories
        else state.categories.map { cat ->
            cat.copy(topics = cat.topics.filter { it.name.contains(q, ignoreCase = true) })
        }.filter { it.topics.isNotEmpty() }
        sortZoneCategoriesNbaFirst(base)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = statusTop + 76.dp,
            bottom = navBottom + 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "zone_search", contentType = "search_bar") {
            ZoneSearchPill(
                query = state.query,
                onQueryChange = { vm.setQuery(it) },
            )
        }

        when {
            state.loading && state.categories.isEmpty() -> {
                item(key = "zone_loading", contentType = "loading") {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .glassCard(26.dp)
                            .padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText("正在加载专区…", style = TextStyle(color = colors.text2, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                    }
                }
            }
            state.error != null && state.categories.isEmpty() -> {
                item(key = "zone_error", contentType = "error") {
                    ErrorRetryCard(message = state.error!!, onRetry = { vm.load(true) })
                }
            }
            else -> {
                if (state.query.isBlank()) {
                    item(key = "fav_caption", contentType = "caption") {
                        GroupCaption("我的常用专区")
                    }
                    item(key = "fav_grid", contentType = "fav_grid") {
                        val favs = remember(state.categories) { pickFavTopics(state.categories) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassCard(26.dp)
                                .padding(horizontal = 12.dp, vertical = 16.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                        ) {
                            for (t in favs) {
                                val shortLabel = favShortLabel(t)
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onOpenBoard(t.url, t.name) }
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    ZoneIcon(logoUrl = t.logo, fallbackText = shortLabel, size = 50.dp, corner = 16.dp, fontSize = 17.sp)
                                    Spacer(Modifier.height(7.dp))
                                    BasicText(
                                        text = shortLabel,
                                        style = TextStyle(color = colors.text1, fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    item(key = "search_result_caption", contentType = "caption") {
                        GroupCaption("搜索结果 · ${filteredGroups.sumOf { it.topics.size }} 个专区")
                    }
                }

                for (cat in filteredGroups) {
                    item(key = "cat_cap_${cat.name}", contentType = "caption") {
                        GroupCaption(cat.name)
                    }
                    item(key = "cat_card_${cat.name}", contentType = "inset_card") {
                        val expanded = cat.name in state.expandedGroups || state.query.isNotBlank()
                        val shownTopics = if (expanded) cat.topics else cat.topics.take(6)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassCard(26.dp),
                        ) {
                            if (cat.name == "NBA" && state.query.isBlank()) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 64.dp)
                                            .liquidRowPress(shape = RoundedCornerShape(0.dp), role = Role.Button, onClick = onOpenTradeHub)
                                            .padding(horizontal = 16.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color.White),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            SolidSwapGlyph()
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                BasicText(
                                                    text = "交易与流言",
                                                    style = TextStyle(color = colors.text1, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                BasicText(
                                                    text = "已达成 · Shams 爆料",
                                                    style = TextStyle(color = colors.accentText, fontSize = 11.sp, fontWeight = FontWeight.Normal, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                                    maxLines = 1,
                                                    softWrap = false,
                                                )
                                            }
                                            Spacer(Modifier.height(2.dp))
                                            BasicText(
                                                text = tradePreviewText?.takeIf { it.isNotBlank() } ?: "官方交易达成 · Shams 一手爆料聚合",
                                                style = TextStyle(color = colors.text3, fontSize = 12.sp, fontWeight = FontWeight.Normal, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                            )
                                        }
                                        AppIcon(pathData = AppIcons.Chevron, tint = colors.text3, size = 16.dp, strokeWidth = 2f)
                                    }
                                    HairlineSeparator(startInset = 68.dp)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 64.dp)
                                            .liquidRowPress(shape = RoundedCornerShape(0.dp), role = Role.Button, onClick = onOpenInjuriesHub)
                                            .padding(horizontal = 16.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color.White),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Box(modifier = Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                                                Box(Modifier.width(6.dp).height(20.dp).background(Color(0xFFD93025), RoundedCornerShape(2.dp)))
                                                Box(Modifier.width(20.dp).height(6.dp).background(Color(0xFFD93025), RoundedCornerShape(2.dp)))
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                BasicText(
                                                    text = "伤病速览",
                                                    style = TextStyle(color = colors.text1, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                BasicText(
                                                    text = "全联盟 · 缺阵与观察",
                                                    style = TextStyle(color = colors.accentText, fontSize = 11.sp, fontWeight = FontWeight.Normal, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                                    maxLines = 1,
                                                    softWrap = false,
                                                )
                                            }
                                            Spacer(Modifier.height(2.dp))
                                            BasicText(
                                                text = "全联盟伤病名单 · 缺阵与观察速查",
                                                style = TextStyle(color = colors.text3, fontSize = 12.sp, fontWeight = FontWeight.Normal, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                            )
                                        }
                                        AppIcon(pathData = AppIcons.Chevron, tint = colors.text3, size = 16.dp, strokeWidth = 2f)
                                    }
                                }
                                HairlineSeparator(startInset = 16.dp)
                            }
                            shownTopics.forEachIndexed { idx, topic ->
                                TopicRow(topic = topic, onClick = { onOpenBoard(topic.url, topic.name) })
                                if (idx < shownTopics.lastIndex) {
                                    HairlineSeparator(startInset = 68.dp)
                                }
                            }
                            if (cat.topics.size > 6) {
                                if (!expanded) HairlineSeparator(startInset = 16.dp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .liquidRowPress(shape = RoundedCornerShape(0.dp), onClick = { vm.toggleGroup(cat.name) })
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    BasicText(
                                        text = if (expanded) "收起" else "查看全部 ${cat.topics.size} 个板块",
                                        style = TextStyle(color = colors.accentText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                    )
                                    AppIcon(
                                        pathData = AppIcons.Chevron,
                                        tint = colors.accent,
                                        size = 14.dp,
                                        modifier = Modifier.graphicsLayer { rotationZ = if (expanded) -90f else 90f },
                                    )
                                }
                            }
                        }
                    }
                }

                if (filteredGroups.isEmpty() && state.query.isNotBlank()) {
                    item(key = "no_zone", contentType = "empty") {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .glassCard(26.dp)
                                .padding(26.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText("没有找到「${state.query}」相关专区", style = TextStyle(color = colors.text3, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ZoneTopChrome() {
    MainTabHeaderBar(title = "专区")
}


@Composable
fun GroupCaption(text: String) {
    val colors = LiquidTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, top = 6.dp)
            .height(26.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicText(
            text = text,
            style = TextStyle(
                color = colors.text2,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 18.sp,
                letterSpacing = 0.sp,
                lineHeightStyle = LiquidLineHeightStyle,
            ),
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SectionFooter(text: String) {
    val colors = LiquidTheme.colors
    BasicText(
        text = text,
        style = TextStyle(
            color = colors.text3,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.sp,
            lineHeightStyle = LiquidLineHeightStyle,
        ),
        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 4.dp),
    )
}

@Composable
private fun HairlineSeparator(startInset: androidx.compose.ui.unit.Dp) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = startInset)
            .height(0.5.dp)
            .background(LiquidTheme.colors.hairline),
    )
}

@Composable
private fun ZoneIcon(logoUrl: String?, fallbackText: String, size: androidx.compose.ui.unit.Dp, corner: androidx.compose.ui.unit.Dp, fontSize: androidx.compose.ui.unit.TextUnit) {
    val colors = LiquidTheme.colors
    val cleanUrl = logoUrl?.takeIf { it.isNotBlank() }
    var loadedUrl by androidx.compose.runtime.remember(cleanUrl) { androidx.compose.runtime.mutableStateOf<String?>(null) }
    val loaded = cleanUrl != null && loadedUrl == cleanUrl
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(colors.innerFill),
        contentAlignment = Alignment.Center,
    ) {
        if (!loaded) {
            BasicText(
                text = fallbackText.take(1),
                style = TextStyle(color = colors.text2, fontSize = fontSize, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            )
        } else {
            Box(Modifier.matchParentSize().background(Color.White))
        }
        if (cleanUrl != null) {
            coil3.compose.AsyncImage(
                model = cleanUrl,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (size >= 44.dp) 4.dp else 2.dp),
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                onSuccess = { loadedUrl = cleanUrl },
                onError = { loadedUrl = null },
            )
        }
    }
}

@Composable
private fun TopicRow(topic: BoardTopic, onClick: () -> Unit) {
    val colors = LiquidTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .liquidRowPress(shape = RoundedCornerShape(0.dp), role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ZoneIcon(logoUrl = topic.logo, fallbackText = topic.name, size = 36.dp, corner = 10.dp, fontSize = 14.sp)
        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                text = topic.name,
                style = TextStyle(color = colors.text1, fontSize = 15.sp, fontWeight = FontWeight.Medium, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            BasicText(
                text = if (topic.countText.isNotBlank()) "今日热度 ${topic.countText}" else "虎扑社区板块",
                style = TextStyle(color = colors.text3, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                maxLines = 1,
            )
        }
        AppIcon(pathData = AppIcons.Chevron, tint = colors.text3, size = 16.dp, strokeWidth = 2f)
    }
}

@Composable
private fun ZoneSearchPill(query: String, onQueryChange: (String) -> Unit) {
    val colors = LiquidTheme.colors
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
            onValueChange = onQueryChange,
            modifier = Modifier.weight(1f),
            singleLine = true,
            textStyle = TextStyle(color = colors.text1, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            keyboardOptions = KeyboardOptions.Default,
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        BasicText("搜索专区名称，如：湖人 / LPL", style = TextStyle(color = colors.text3, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                    }
                    inner()
                }
            },
        )
    }
}

@Composable
private fun SolidSwapGlyph() {
    Canvas(modifier = Modifier.size(20.dp)) {
        val s = size.width / 24f
        val p = Path()
        p.moveTo(2.5f * s, 5.8f * s)
        p.lineTo(14f * s, 5.8f * s)
        p.lineTo(14f * s, 2f * s)
        p.lineTo(21.5f * s, 7.5f * s)
        p.lineTo(14f * s, 13f * s)
        p.lineTo(14f * s, 9.2f * s)
        p.lineTo(2.5f * s, 9.2f * s)
        p.close()
        p.moveTo(21.5f * s, 14.8f * s)
        p.lineTo(10f * s, 14.8f * s)
        p.lineTo(10f * s, 11.2f * s)
        p.lineTo(2.5f * s, 16.5f * s)
        p.lineTo(10f * s, 21.8f * s)
        p.lineTo(10f * s, 18.2f * s)
        p.lineTo(21.5f * s, 18.2f * s)
        p.close()
        drawPath(path = p, color = Color(0xFFD93025))
    }
}
