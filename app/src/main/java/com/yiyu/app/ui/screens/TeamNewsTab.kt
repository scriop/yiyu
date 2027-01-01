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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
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
import com.yiyu.app.data.FeedItem
import com.yiyu.app.data.SettingsStore
import com.yiyu.app.data.TeamNewsLogic
import com.yiyu.app.data.decodeBlockedThreadKeywords
import com.yiyu.app.ui.components.AppIcon
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.ErrorRetryCard
import com.yiyu.app.ui.components.MatchTeamBadge
import com.yiyu.app.ui.components.formatCompactCount
import com.yiyu.app.ui.components.liquidButtonPress
import com.yiyu.app.ui.components.liquidRowPress
import com.yiyu.app.ui.components.pressScaleFeedback
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.liquidglass.solidGlassButton
import com.yiyu.app.ui.navigation.ThreadRoute
import com.yiyu.app.ui.state.TeamDetailViewModel
import kotlinx.coroutines.flow.collect
import top.yukonga.miuix.kmp.nav.transition.navTransitionSource

private fun tnStyle(
    color: Color,
    sp: Int,
    lh: Int,
    weight: FontWeight = FontWeight.Normal,
): TextStyle = TextStyle(
    color = color,
    fontSize = sp.sp,
    lineHeight = lh.sp,
    fontWeight = weight,
    letterSpacing = 0.sp,
    lineHeightStyle = LiquidLineHeightStyle,
)

@Composable
fun TeamNewsTab(
    vm: TeamDetailViewModel,
    listState: LazyListState,
    contentPadding: PaddingValues,
    motionReduced: Boolean,
    settingsStore: SettingsStore,
    onOpenThread: (tid: String, boardName: String) -> Unit,
) {
    val colors = LiquidTheme.colors
    val settings by settingsStore.settings.collectAsStateWithLifecycle()
    var showBlockedTemp by remember { mutableStateOf(false) }

    LaunchedEffect(vm.isNbaTeam) {
        if (vm.isNbaTeam) vm.ensureTeamNewsLoaded()
    }

    val visiblePair = remember(vm.newsItems, settings.blockedThreadKeywordsJson, showBlockedTemp) {
        if (showBlockedTemp) {
            vm.newsItems to 0
        } else {
            TeamNewsLogic.filterBlockedNews(vm.newsItems, decodeBlockedThreadKeywords(settings.blockedThreadKeywordsJson))
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "tn_sort_head", contentType = "head") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    BasicText(
                        text = "来源：虎扑「篮球资讯」官方新闻（仅限官方账号发布）",
                        style = TextStyle(
                            color = colors.text3,
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            letterSpacing = 0.sp,
                            lineHeightStyle = LiquidLineHeightStyle,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        listOf("最新发布" to "createtime", "热门" to "general").forEach { (label, key) ->
                            val selected = vm.newsSort == key
                            Box(
                                modifier = Modifier
                                    .height(44.dp)
                                    .liquidRowPress(shape = Capsule(), role = Role.Button, onClick = { vm.selectNewsSort(key) })
                                    .pressScaleFeedback(targetScale = 0.90f, enabled = !motionReduced),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .height(32.dp)
                                        .then(if (selected) Modifier.solidGlassButton(Capsule()) else Modifier.background(colors.innerFill, Capsule()))
                                        .padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText(
                                        text = label,
                                        style = TextStyle(
                                            color = if (selected) colors.accentText else colors.text1,
                                            fontSize = 13.sp,
                                            lineHeight = 18.sp,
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
                }
            }

            when {
                visiblePair.first.isEmpty() && vm.newsItems.isEmpty() && vm.newsLoading -> {
                    items(4, key = { "tn_skel_$it" }) {
                        Column(modifier = Modifier.fillMaxWidth().glassCard(16.dp).padding(12.dp)) {
                            Box(Modifier.width(120.dp).height(13.dp).background(colors.text3.copy(alpha = 0.12f), RoundedCornerShape(4.dp)))
                            Box(Modifier.fillMaxWidth().padding(top = 10.dp).height(15.dp).background(colors.text3.copy(alpha = 0.12f), RoundedCornerShape(4.dp)))
                            Box(Modifier.fillMaxWidth(0.78f).padding(top = 8.dp).height(15.dp).background(colors.text3.copy(alpha = 0.12f), RoundedCornerShape(4.dp)))
                            Box(Modifier.padding(top = 12.dp).width(90.dp).height(12.dp).background(colors.text3.copy(alpha = 0.12f), RoundedCornerShape(4.dp)))
                        }
                    }
                }
                vm.newsItems.isEmpty() && vm.newsError != null -> {
                    item(key = "tn_err") {
                        ErrorRetryCard(
                            message = vm.newsError ?: "加载失败",
                            onRetry = { vm.ensureTeamNewsLoaded(force = true) },
                        )
                    }
                }
                vm.newsItems.isEmpty() && !vm.newsLoading && vm.newsError == null -> {
                    item(key = "tn_empty") {
                        Box(
                            modifier = Modifier.fillMaxWidth().glassCard(16.dp).padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText(
                                text = "暂无相关球队资讯",
                                style = tnStyle(colors.text2, 13, 18),
                            )
                        }
                    }
                }
                else -> {
                    items(
                        items = visiblePair.first,
                        key = { "tn_${it.tid}" },
                        contentType = { "team_news_card" },
                    ) { item ->
                        TeamNewsCard(
                            item = item,
                            teamShort = TeamNewsLogic.teamNewsKeyword(vm.espnTeamId) ?: vm.nameCn,
                            logoUrl = vm.logoUrl,
                            motionReduced = motionReduced,
                            onClick = { onOpenThread(item.tid, "篮球资讯") },
                        )
                    }
                }
            }

            item(key = "tn_footer") {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    when {
                        visiblePair.second > 0 -> {
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .liquidButtonPress(onClick = { showBlockedTemp = true })
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText(
                                    text = "已隐藏 ${visiblePair.second} 条命中屏蔽词 · 临时显示",
                                    style = tnStyle(colors.accentText, 12, 16, FontWeight.Medium),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                        vm.newsLoadingMore -> {
                            BasicText(
                                text = "加载中…",
                                style = tnStyle(colors.text3, 12, 16),
                                modifier = Modifier.padding(vertical = 10.dp),
                            )
                        }
                        !vm.newsHasNext && vm.newsItems.isNotEmpty() -> {
                            BasicText(
                                text = "已加载全部球队资讯",
                                style = tnStyle(colors.text3, 11, 13),
                                modifier = Modifier.padding(vertical = 10.dp),
                            )
                        }
                    }
                }
            }
        }

        LaunchedEffect(listState) {
            snapshotFlow {
                val li = listState.layoutInfo
                val last = li.visibleItemsInfo.lastOrNull()?.index ?: 0
                li.totalItemsCount > 0 && last >= li.totalItemsCount - 3
            }.collect { nearEnd ->
                if (nearEnd) vm.loadMoreTeamNews()
            }
        }
    }
}

@Composable
internal fun TeamNewsCard(
    item: FeedItem,
    teamShort: String,
    logoUrl: String?,
    motionReduced: Boolean,
    onClick: () -> Unit,
    expansionRoute: ThreadRoute? = null,
) {
    val colors = LiquidTheme.colors
    val threadSourceColor = run {
        val l1 = colors.l1Bg
        val bg = colors.bgBase
        val a = l1.alpha.coerceIn(0f, 1f)
        Color(
            red = l1.red * a + bg.red * (1f - a),
            green = l1.green * a + bg.green * (1f - a),
            blue = l1.blue * a + bg.blue * (1f - a),
            alpha = 1f,
        )
    }

    Row(
        modifier = Modifier
            .pressScaleFeedback(targetScale = 0.98f, enabled = !motionReduced)
            .navTransitionSource(
                route = expansionRoute ?: ThreadRoute(item.tid, "篮球资讯"),
                cornerRadius = 16.dp,
                containerColor = threadSourceColor,
                sourceKey = "thread_${item.tid}",
            )
            .fillMaxWidth()
            .glassCard(cornerRadius = 16.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MatchTeamBadge(logoUrl = logoUrl, teamName = teamShort, size = 14.dp)
                Spacer(Modifier.width(4.dp))
                BasicText(
                    text = teamShort,
                    style = tnStyle(colors.accentText, 11, 13, FontWeight.SemiBold),
                    maxLines = 1,
                    softWrap = false,
                )
                BasicText(
                    text = " · 虎扑篮球资讯",
                    style = tnStyle(colors.text3, 11, 13),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicText(
                text = item.title,
                style = TextStyle(
                    color = colors.text1,
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.sp,
                    lineHeightStyle = LiquidLineHeightStyle,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            )
            if (!item.excerpt.isNullOrBlank()) {
                BasicText(
                    text = item.excerpt,
                    style = tnStyle(colors.text2, 13, 18),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            Row(
                modifier = Modifier.padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIcon(pathData = AppIcons.Light, tint = colors.gold, size = 14.dp)
                Spacer(Modifier.width(4.dp))
                BasicText(text = formatCompactCount(item.lights), style = tnStyle(colors.text2, 12, 16))
                Spacer(Modifier.width(10.dp))
                AppIcon(pathData = AppIcons.Chat, tint = colors.text2, size = 14.dp)
                Spacer(Modifier.width(4.dp))
                BasicText(text = formatCompactCount(item.replies), style = tnStyle(colors.text2, 12, 16))
                Spacer(Modifier.weight(1f))
                if (!item.timeText.isNullOrBlank()) {
                    BasicText(
                        text = item.timeText,
                        style = tnStyle(colors.text3, 12, 16),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
        if (!item.coverUrl.isNullOrBlank()) {
            AsyncImage(
                model = item.coverUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 100.dp, height = 76.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.innerFill),
            )
        }
    }
}
