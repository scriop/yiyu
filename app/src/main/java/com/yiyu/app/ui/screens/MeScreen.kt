package com.yiyu.app.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yiyu.app.BuildConfig
import com.yiyu.app.R
import com.yiyu.app.data.AppRepository
import com.yiyu.app.data.LEAGUE_MAIN_PATHS
import com.yiyu.app.data.SavedThreadsStore
import com.yiyu.app.data.SettingsStore
import com.yiyu.app.data.decodeRecentEntries
import com.yiyu.app.data.decodeRecentThreads
import com.yiyu.app.data.parseLeagueOrderAndVisible
import com.yiyu.app.data.parseVisibleHomeChannelIds
import com.yiyu.app.remind.MatchReminderManager
import com.yiyu.app.remind.MatchResultReminderManager
import com.yiyu.app.ui.components.AppIcon
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.liquidRowPress
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.MainTabHeaderBar
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.navigation.AboutRoute
import com.yiyu.app.ui.navigation.BackupRestoreRoute
import com.yiyu.app.ui.navigation.DataCleanupRoute
import com.yiyu.app.ui.navigation.AppearanceRoute
import com.yiyu.app.ui.navigation.FollowHubRoute
import com.yiyu.app.ui.navigation.HomeChannelsRoute
import com.yiyu.app.ui.navigation.LeagueDisplayPrefsRoute
import com.yiyu.app.ui.navigation.RecentHistoryRoute
import com.yiyu.app.ui.navigation.ReminderHubRoute
import com.yiyu.app.ui.navigation.SavedThreadsRoute
import com.yiyu.app.ui.navigation.TeamDetailRoute
import com.yiyu.app.ui.navigation.UsagePrefsRoute
import top.yukonga.miuix.kmp.nav.transition.navTransitionSource

private fun meOpenAppNotificationSettings(context: android.content.Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
        )
    }
}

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
    onOpenSavedThreads: () -> Unit = {},
    savedThreadsStore: SavedThreadsStore? = null,
    onOpenLeagueDisplay: () -> Unit = {},
    onOpenReminders: () -> Unit = {},
    onOpenRemindLead: () -> Unit = {},
    onOpenHomeChannels: () -> Unit = {},
    onOpenResultReminders: () -> Unit = {},
    onOpenReminderHub: () -> Unit = {},
    onOpenDataCleanup: () -> Unit = {},
    onOpenBackupRestore: () -> Unit = {},
) {
    LaunchedEffect(savedThreadsStore) { savedThreadsStore?.ensureLoaded() }
    val savedItems = savedThreadsStore?.items?.collectAsStateWithLifecycle()?.value.orEmpty()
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

    val context = LocalContext.current
    var notifEnabled by remember { mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled()) }
    var resumeTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notifEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
                resumeTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notifEnabled = granted && NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (!notifEnabled) meOpenAppNotificationSettings(context)
    }
    val activeReminderCount = remember(settings?.matchRemindersJson, resumeTick) {
        val st = settingsStore
        if (st != null) MatchReminderManager.activeItems(st).size else 0
    }
    val resultReminderCount = remember(settings?.matchResultRemindersJson, resumeTick) {
        val st = settingsStore
        if (st != null) MatchResultReminderManager.activeItems(st).size else 0
    }

    val visLeagues = parseLeagueOrderAndVisible(settings?.leagueVisiblePaths ?: "", LEAGUE_MAIN_PATHS)
    val leagueDetail = if (visLeagues.size == 6 && (settings?.showCbaMatches ?: true) && (settings?.showOtherLeagueMatches ?: true)) {
        "全部联赛"
    } else {
        "${visLeagues.size} 个联赛"
    }
    val homeVisibleCount = parseVisibleHomeChannelIds(
        settings?.homeVisibleChannelIds ?: "",
        AppRepository.HOME_CHANNELS.map { it.id },
    ).size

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

        item(key = "browse_saved_group", contentType = "group") {
            Column(modifier = Modifier.fillMaxWidth()) {
                GroupCaption("浏览与收藏")
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .navTransitionSource(route = SavedThreadsRoute, cornerRadius = 20.dp, containerColor = meSourceColor, sourceKey = "me_saved")
                            .glassCard(20.dp),
                    ) {
                        MeNavRow(
                            title = "我的收藏",
                            detail = if (savedItems.isEmpty()) "未收藏" else "${savedItems.size} 条",
                            showDivider = false,
                            onClick = onOpenSavedThreads,
                        )
                    }
                    if (totalRecentCount > 0) {
                        Column(
                            modifier = Modifier.fillMaxWidth()
                                .navTransitionSource(route = RecentHistoryRoute, cornerRadius = 20.dp, containerColor = meSourceColor, sourceKey = "me_recent")
                                .glassCard(20.dp),
                        ) {
                            MeNavRow(
                                title = "最近浏览",
                                detail = "$totalRecentCount 项",
                                showDivider = false,
                                onClick = onOpenRecentHistory,
                            )
                        }
                    }
                }
            }
        }

        item(key = "group_match", contentType = "group") {
            Column(modifier = Modifier.fillMaxWidth()) {
                GroupCaption("比赛与赛程")
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .navTransitionSource(route = FollowHubRoute, cornerRadius = 20.dp, containerColor = meSourceColor, sourceKey = "me_follow")
                            .glassCard(20.dp),
                    ) {
                        MeNavRow("我的关注", followSummary, false, onOpenFollowHub)
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .navTransitionSource(route = LeagueDisplayPrefsRoute, cornerRadius = 20.dp, containerColor = meSourceColor, sourceKey = "me_league_disp")
                            .glassCard(20.dp),
                    ) {
                        MeNavRow("联赛显示", leagueDetail, false, onOpenLeagueDisplay)
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .navTransitionSource(route = UsagePrefsRoute, cornerRadius = 20.dp, containerColor = meSourceColor, sourceKey = "me_prefs")
                            .glassCard(20.dp),
                    ) {
                        MeNavRow("使用偏好", null, false, onOpenUsagePrefs)
                    }
                }
            }
        }

        item(key = "group_notify", contentType = "group") {
            Column(modifier = Modifier.fillMaxWidth()) {
                GroupCaption("通知与提醒")
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().glassCard(20.dp)) {
                        MeNavRow(
                            title = "本地通知权限",
                            detail = if (notifEnabled) "已开启" else "未开启",
                            showDivider = false,
                            onClick = {
                                if (notifEnabled) {
                                    meOpenAppNotificationSettings(context)
                                } else if (Build.VERSION.SDK_INT >= 33) {
                                    permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    meOpenAppNotificationSettings(context)
                                }
                            },
                        )
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .navTransitionSource(route = ReminderHubRoute, cornerRadius = 20.dp, containerColor = meSourceColor, sourceKey = "me_reminder_hub")
                            .glassCard(20.dp),
                    ) {
                        val reminderDetail = if (activeReminderCount > 0 || resultReminderCount > 0 || settings?.tradeAlertEnabled == true) "已开启" else "未开启"
                        MeNavRow("提醒", reminderDetail, false, onOpenReminderHub)
                    }
                }
            }
        }

        item(key = "group_appearance", contentType = "group") {
            Column(modifier = Modifier.fillMaxWidth()) {
                GroupCaption("外观与展示")
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .navTransitionSource(route = AppearanceRoute, cornerRadius = 20.dp, containerColor = meSourceColor, sourceKey = "me_appearance")
                            .glassCard(20.dp),
                    ) {
                        MeNavRow("外观与液态玻璃", themeLabel, false, onOpenAppearance)
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .navTransitionSource(route = HomeChannelsRoute, cornerRadius = 20.dp, containerColor = meSourceColor, sourceKey = "me_home_channels")
                            .glassCard(20.dp),
                    ) {
                        MeNavRow("首页顶栏展示", "${homeVisibleCount} 个频道", false, onOpenHomeChannels)
                    }
                }
            }
        }

        item(key = "group_storage", contentType = "group") {
            Column(modifier = Modifier.fillMaxWidth()) {
                GroupCaption("数据与存储")
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .navTransitionSource(route = BackupRestoreRoute, cornerRadius = 20.dp, containerColor = meSourceColor, sourceKey = "me_backup_restore")
                            .glassCard(20.dp),
                    ) {
                        MeNavRow("本地备份与恢复", null, false, onOpenBackupRestore)
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .navTransitionSource(route = DataCleanupRoute, cornerRadius = 20.dp, containerColor = meSourceColor, sourceKey = "me_data_cleanup")
                            .glassCard(20.dp),
                    ) {
                        MeNavRow("数据清理中心", "管理本地缓存", false, onOpenDataCleanup)
                    }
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
