package com.yiyu.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yiyu.app.BuildConfig
import com.yiyu.app.R
import com.yiyu.app.data.SettingsStore
import com.yiyu.app.data.decodeRecentEntries
import com.yiyu.app.data.decodeRecentThreads
import com.yiyu.app.ui.components.AppIcon
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.liquidRowPress
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.MainTabHeaderBar
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.navigation.AboutRoute
import com.yiyu.app.ui.navigation.AppearanceRoute
import com.yiyu.app.ui.navigation.FollowHubRoute
import com.yiyu.app.ui.navigation.RecentHistoryRoute
import com.yiyu.app.ui.navigation.TeamDetailRoute
import com.yiyu.app.ui.navigation.UsagePrefsRoute
import top.yukonga.miuix.kmp.nav.transition.navTransitionSource

private fun meText(color: Color, sp: Int, lh: Int, weight: FontWeight = FontWeight.Normal, align: TextAlign = TextAlign.Start): TextStyle =
    TextStyle(
        color = color,
        fontSize = sp.sp,
        lineHeight = lh.sp,
        fontWeight = weight,
        textAlign = align,
        letterSpacing = 0.sp,
        lineHeightStyle = LiquidLineHeightStyle,
    )

@Composable
fun MeContent(
    onOpenAppearance: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    onOpenUsagePrefs: () -> Unit = {},
    onOpenTeamRoute: (TeamDetailRoute) -> Unit = {},
    onOpenPlayerId: (String) -> Unit = {},
    settingsStore: SettingsStore? = null,
    onOpenMatchFilter: () -> Unit = {},
    onOpenFollowHub: () -> Unit = {},
    onOpenRecentHistory: () -> Unit = {},
) {
    val colors = LiquidTheme.colors
    val meSourceColor = run {
        val l1 = colors.l1Bg
        val bg = colors.bgBase
        val a = l1.alpha.coerceIn(0f, 1f)
        androidx.compose.ui.graphics.Color(
            red = l1.red * a + bg.red * (1f - a),
            green = l1.green * a + bg.green * (1f - a),
            blue = l1.blue * a + bg.blue * (1f - a),
            alpha = 1f,
        )
    }
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val settings = if (settingsStore != null) settingsStore.settings.collectAsStateWithLifecycle().value else null

    val followedTeams = remember(settings?.followedTeamsJson) { decodeRecentEntries(settings?.followedTeamsJson) }
    val followedPlayers = remember(settings?.followedPlayersJson) { decodeRecentEntries(settings?.followedPlayersJson) }
    val recentTeams = remember(settings?.recentTeamsJson) { decodeRecentEntries(settings?.recentTeamsJson) }
    val recentPlayers = remember(settings?.recentPlayersJson) { decodeRecentEntries(settings?.recentPlayersJson) }
    val recentThreads = remember(settings?.recentThreadsJson) { decodeRecentThreads(settings?.recentThreadsJson) }

    val totalRecentCount = recentTeams.size + recentPlayers.size + recentThreads.size
    val t = followedTeams.size
    val p = followedPlayers.size
    val followSummary = when {
        t > 0 && p > 0 -> "$t 队 · $p 人"
        t > 0 -> "$t 队"
        p > 0 -> "$p 人"
        else -> "未添加"
    }
    val themeLabel = when (settings?.themeMode) {
        "light" -> "浅色玻璃"
        "dark" -> "深色玻璃"
        else -> "跟随系统"
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = statusTop + 76.dp,
            bottom = navBottom + 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item(key = "brand_header", contentType = "brand_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassCard(26.dp)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_brand_logo),
                    contentDescription = null,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(11.dp)),
                )
                Spacer(Modifier.width(12.dp))
                BasicText(
                    text = "一域",
                    style = meText(colors.text1, 17, 22, FontWeight.SemiBold),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                BasicText(
                    text = "v${BuildConfig.VERSION_NAME}",
                    style = meText(colors.text2, 15, 20),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }

        if (totalRecentCount > 0) {
            item(key = "recent_entry", contentType = "nav") {
                Box(
                    modifier = Modifier.fillMaxWidth()
                        .navTransitionSource(route = RecentHistoryRoute, cornerRadius = 26.dp, containerColor = meSourceColor, sourceKey = "me_recent")
                        .glassCard(26.dp),
                ) {
                    MeNavRow(title = "最近浏览", detail = "$totalRecentCount 项", showDivider = false, onClick = onOpenRecentHistory)
                }
            }
        }

        item(key = "group_match", contentType = "group") {
            Column(modifier = Modifier.fillMaxWidth()) {
                GroupCaption("比赛与赛程")
                Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp)) {
                    MeNavRow(
                        "我的关注", followSummary, true, onOpenFollowHub,
                        modifier = Modifier.navTransitionSource(route = FollowHubRoute, cornerRadius = 16.dp, containerColor = meSourceColor, sourceKey = "me_follow"),
                    )
                    MeNavRow(
                        "使用偏好", null, false, onOpenUsagePrefs,
                        modifier = Modifier.navTransitionSource(route = UsagePrefsRoute, cornerRadius = 16.dp, containerColor = meSourceColor, sourceKey = "me_prefs"),
                    )
                }
            }
        }

        item(key = "group_appearance", contentType = "group") {
            Column(modifier = Modifier.fillMaxWidth()) {
                GroupCaption("外观")
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .navTransitionSource(route = AppearanceRoute, cornerRadius = 26.dp, containerColor = meSourceColor, sourceKey = "me_appearance")
                        .glassCard(26.dp),
                ) {
                    MeNavRow("外观与液态玻璃", themeLabel, false, onOpenAppearance)
                }
            }
        }

        item(key = "group_about", contentType = "group") {
            Column(modifier = Modifier.fillMaxWidth()) {
                GroupCaption("关于")
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .navTransitionSource(route = AboutRoute, cornerRadius = 26.dp, containerColor = meSourceColor, sourceKey = "me_about")
                        .glassCard(26.dp),
                ) {
                    MeNavRow("关于", null, false, onOpenAbout)
                }
                Box(
                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = "一域 · 不止于比赛",
                        style = meText(colors.text3, 13, 18, FontWeight.Normal, TextAlign.Center),
                    )
                }
            }
        }
    }
}

@Composable
fun MeTopChrome() {
    MainTabHeaderBar(title = "我的")
}

@Composable
private fun MeNavRow(
    title: String,
    detail: String? = null,
    showDivider: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LiquidTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .liquidRowPress(shape = RoundedCornerShape(0.dp), role = Role.Button, onClick = onClick)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = title,
                style = meText(colors.text1, 17, 22),
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!detail.isNullOrBlank()) {
                Spacer(Modifier.width(8.dp))
                BasicText(
                    text = detail,
                    style = meText(colors.text2, 17, 22),
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Spacer(Modifier.width(6.dp))
            AppIcon(pathData = AppIcons.Chevron, tint = colors.text3, size = 16.dp, strokeWidth = 2f)
        }
        if (showDivider) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp)
                    .height(0.5.dp)
                    .background(colors.hairline),
            )
        }
    }
}
