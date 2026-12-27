package com.yiyu.app.ui.screens

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.shapes.Capsule
import com.yiyu.app.data.AppRepository
import com.yiyu.app.data.SettingsStore
import com.yiyu.app.data.parseVisibleHomeChannelIds
import com.yiyu.app.data.decodeRecentEntries
import com.yiyu.app.remind.MatchReminderManager
import com.yiyu.app.ui.components.AppIcon
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.components.liquidButtonPress
import com.yiyu.app.ui.components.liquidRowPress
import com.yiyu.app.ui.liquidglass.AppHapticLogic
import com.yiyu.app.ui.liquidglass.GlassSwitch
import com.yiyu.app.ui.liquidglass.LargeSegmentedControl
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.LocalContentBackdrop
import com.yiyu.app.ui.liquidglass.LocalHapticsEnabled
import com.yiyu.app.ui.liquidglass.LocalMotionReduced
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.liquidglass.solidGlassButton

private fun uStyle(
    color: androidx.compose.ui.graphics.Color,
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
private fun URowHairline() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp)
            .height(0.5.dp)
            .background(LiquidTheme.colors.hairline),
    )
}

@Composable
private fun UNavRow(title: String, value: String, onClick: () -> Unit) {
    val colors = LiquidTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .liquidRowPress(shape = RoundedCornerShape(0.dp), role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(title, style = uStyle(colors.text1, 17, 22), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.width(8.dp))
        BasicText(value, style = uStyle(colors.text2, 17, 22), maxLines = 1, softWrap = false)
        Spacer(Modifier.width(6.dp))
        AppIcon(pathData = AppIcons.Chevron, tint = colors.text3, size = 16.dp, strokeWidth = 2f)
    }
}

@Composable
private fun USwitchRow(title: String, checked: Boolean, subtitle: String? = null, onChecked: (Boolean) -> Unit) {
    val colors = LiquidTheme.colors
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .toggleable(
                value = checked,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
                onValueChange = { v -> if (hapticsEnabled) view.performHapticFeedback(AppHapticLogic.constantForToggle()); onChecked(v) },
            )
            .padding(horizontal = 16.dp, vertical = if (subtitle != null) 8.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            BasicText(title, style = uStyle(colors.text1, 17, 22), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                BasicText(subtitle, style = uStyle(colors.text3, 12, 16), maxLines = 2)
            }
        }
        Spacer(Modifier.width(12.dp))
        GlassSwitch(
            checked = checked,
            onCheckedChange = onChecked,
            reduceMotion = LocalMotionReduced.current,
        )
    }
}

private fun openAppNotificationSettings(context: android.content.Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        )
    }
}

@Composable
fun UsagePrefsScreen(
    settingsStore: SettingsStore,
    onBack: () -> Unit,
    onOpenStartupPicker: () -> Unit,
    onOpenSportPicker: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenFollowHub: () -> Unit = {},
    motionReduced: Boolean = false,
    onOpenHomeChannels: () -> Unit = {},
) {
    val colors = LiquidTheme.colors
    val context = LocalContext.current
    val settings by settingsStore.settings.collectAsStateWithLifecycle()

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
        if (!notifEnabled) openAppNotificationSettings(context)
    }

    val activeReminderCount = remember(settings.matchRemindersJson, resumeTick) {
        MatchReminderManager.activeItems(settingsStore).size
    }

    SubPageScaffold(title = "使用偏好", onBack = onBack) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item(key = "up_group_start", contentType = "group") {
                Column {
                    GroupCaption("启动与比赛")
                    Column(Modifier.fillMaxWidth().glassCard(26.dp)) {
                        val startupLabel = when (settings.startupTab) {
                            "match" -> "比赛"
                            "data" -> "数据"
                            "zone" -> "专区"
                            "me" -> "我的"
                            "last" -> "上次离开的页面"
                            else -> "首页"
                        }
                        UNavRow("启动时打开", startupLabel, onOpenStartupPicker)
                        URowHairline()
                        val sportLabel = when (settings.matchDefaultSport) {
                            "remember" -> "记住上次选择"
                            "basket" -> "篮球"
                            "football" -> "足球"
                            "esport" -> "电竞"
                            else -> "全部赛事"
                        }
                        UNavRow("比赛页默认赛事", sportLabel, onOpenSportPicker)
                    }
                }
            }

            item(key = "up_group_home_channels", contentType = "group") {
                Column {
                    GroupCaption("首页内容")
                    Column(Modifier.fillMaxWidth().glassCard(26.dp)) {
                        val visibleCount = parseVisibleHomeChannelIds(
                            settings.homeVisibleChannelIds,
                            AppRepository.HOME_CHANNELS.map { it.id },
                        ).size
                        UNavRow("首页顶栏频道", "$visibleCount 项", onOpenHomeChannels)
                    }
                }
            }

            item(key = "up_group_filter", contentType = "group") {
                Column {
                    GroupCaption("比赛筛选")
                    Column(Modifier.fillMaxWidth().glassCard(26.dp)) {
                        USwitchRow("启动时自动应用球队筛选", settings.autoApplyTeamFilter) {
                            settingsStore.setAutoApplyTeamFilter(it)
                        }
                        URowHairline()
                        USwitchRow("当天无赛程跳到最近比赛日", settings.autoNearestMatchDay) {
                            settingsStore.setAutoNearestMatchDay(it)
                        }
                    }
                    SectionFooter("关闭自动应用后，已选球队仍保留，可在比赛页随时恢复筛选。")
                }
            }

            item(key = "up_group_lead", contentType = "group") {
                Column {
                    GroupCaption("默认提前提醒时间")
                    Box(Modifier.fillMaxWidth().glassCard(26.dp).padding(horizontal = 12.dp, vertical = 10.dp)) {
                        LargeSegmentedControl(
                            options = listOf("15 分钟", "30 分钟", "1 小时"),
                            selectedIndex = listOf(15, 30, 60).indexOf(settings.remindLeadMinutes).coerceAtLeast(0),
                            onSelected = { i -> settingsStore.setRemindLeadMinutes(listOf(15, 30, 60)[i]) },
                            modifier = Modifier.fillMaxWidth(),
                            backdrop = LocalContentBackdrop.current,
                            reduceMotion = motionReduced,
                        )
                    }
                }
            }

            item(key = "up_group_notify", contentType = "group") {
                Column {
                    GroupCaption("通知与提醒")
                    Column(Modifier.fillMaxWidth().glassCard(26.dp)) {
                        UNavRow("本地通知权限", if (notifEnabled) "已开启" else "未开启") {
                            if (notifEnabled) {
                                openAppNotificationSettings(context)
                            } else if (Build.VERSION.SDK_INT >= 33) {
                                permLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                openAppNotificationSettings(context)
                            }
                        }
                        URowHairline()
                        UNavRow("已设开赛提醒", "${activeReminderCount} 场", onOpenReminders)
                        URowHairline()
                        USwitchRow(
                            "首页显示关注球队赛程",
                            settings.homeFavSchedule,
                            subtitle = "在首页顶部展示已关注球队的相关赛程（与比赛页筛选互不影响）",
                        ) {
                            settingsStore.setHomeFavSchedule(it)
                        }
                        URowHairline()
                        val followTotal = remember(settings.followedTeamsJson, settings.followedPlayersJson) {
                            decodeRecentEntries(settings.followedTeamsJson).size + decodeRecentEntries(settings.followedPlayersJson).size
                        }
                        UNavRow(
                            title = "管理我的关注",
                            value = if (followTotal == 0) "未添加" else "$followTotal 项",
                            onClick = onOpenFollowHub,
                        )
                    }
                    SectionFooter("本机定时通知不使用推送服务器；若系统限制后台运行可能影响准时送达。设备重启后闹钟将在下次打开应用时恢复调度。")
                }
            }
        }
    }
}

@Composable
fun UsageOptionScreen(
    kind: String,
    settingsStore: SettingsStore,
    onBack: () -> Unit,
) {
    val colors = LiquidTheme.colors
    val settings by settingsStore.settings.collectAsStateWithLifecycle()
    val isStartup = kind != "matchSport"
    val title = if (isStartup) "启动时打开" else "比赛页默认赛事"
    val options = if (isStartup) {
        listOf("首页" to "home", "比赛" to "match", "数据" to "data", "专区" to "zone", "我的" to "me", "上次离开的页面" to "last")
    } else {
        listOf("全部赛事" to "all", "记住上次选择" to "remember", "篮球" to "basket", "足球" to "football", "电竞" to "esport")
    }
    val currentValue = if (isStartup) settings.startupTab else settings.matchDefaultSport
    val footer = if (isStartup) {
        "选择「上次离开的页面」时，冷启动会恢复上次退出应用时所在的底栏页面；其余选项固定从所选页面启动。"
    } else {
        "「全部赛事」为每次默认全部；「记住上次选择」会沿用你在比赛页手动切换的运动筛选。"
    }

    SubPageScaffold(title = title, onBack = onBack) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "uo_list", contentType = "radio_list") {
                Column(Modifier.fillMaxWidth().glassCard(26.dp)) {
                    options.forEachIndexed { idx, (label, value) ->
                        val selected = currentValue == value
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .liquidRowPress(shape = RoundedCornerShape(0.dp), role = Role.RadioButton) {
                                    if (isStartup) settingsStore.setStartupTab(value) else settingsStore.setMatchDefaultSport(value)
                                    onBack()
                                }
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicText(label, style = uStyle(colors.text1, 17, 22), modifier = Modifier.weight(1f), maxLines = 1)
                            Box(modifier = Modifier.width(24.dp), contentAlignment = Alignment.Center) {
                                if (selected) {
                                    AppIcon(pathData = AppIcons.Check, tint = colors.accent, size = 18.dp, strokeWidth = 2.4f)
                                }
                            }
                        }
                        if (idx < options.lastIndex) URowHairline()
                    }
                }
            }
            item(key = "uo_footer", contentType = "footer") {
                SectionFooter(footer)
            }
        }
    }
}

@Composable
fun MatchRemindersScreen(
    settingsStore: SettingsStore,
    onBack: () -> Unit,
    onOpenMatch: (com.yiyu.app.ui.navigation.MatchDetailRoute) -> Unit,
) {
    val colors = LiquidTheme.colors
    val context = LocalContext.current
    val settings by settingsStore.settings.collectAsStateWithLifecycle()
    val items = remember(settings.matchRemindersJson) {
        MatchReminderManager.activeItems(settingsStore)
    }

    SubPageScaffold(title = "已设开赛提醒", onBack = onBack) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (items.isEmpty()) {
                item(key = "mr_empty", contentType = "empty") {
                    Column {
                        Box(Modifier.fillMaxWidth().glassCard(26.dp).padding(24.dp), contentAlignment = Alignment.Center) {
                            BasicText("暂无已设的开赛提醒", style = uStyle(colors.text2, 15, 20))
                        }
                        SectionFooter("在未开赛的比赛详情右上角点铃铛即可设置本机定时通知。")
                    }
                }
            } else {
                item(key = "mr_list", contentType = "list") {
                    Column {
                        Column(Modifier.fillMaxWidth().glassCard(26.dp)) {
                            items.forEachIndexed { idx, item ->
                                val targetRoute = MatchReminderManager.decodeRoute(item.routeJson)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 60.dp)
                                        .padding(start = 16.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .liquidRowPress(shape = RoundedCornerShape(8.dp), enabled = targetRoute != null, role = Role.Button) {
                                                targetRoute?.let(onOpenMatch)
                                            },
                                    ) {
                                        BasicText(
                                            "${item.homeName} vs ${item.awayName}",
                                            style = uStyle(colors.text1, 15, 20, FontWeight.Medium),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        BasicText(
                                            "${com.yiyu.app.ui.components.formatFullDateTime(item.startTimeMs)} 开赛 · 提前 ${item.leadMinutes} 分钟",
                                            style = uStyle(colors.text3, 12, 16),
                                            maxLines = 1,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .widthIn(min = 56.dp)
                                            .liquidButtonPress {
                                                MatchReminderManager.cancel(context, settingsStore, item.id)
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .height(30.dp)
                                                .solidGlassButton(Capsule())
                                                .padding(horizontal = 12.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            BasicText("取消", style = uStyle(colors.accentText, 12, 16, FontWeight.Medium), maxLines = 1, softWrap = false)
                                        }
                                    }
                                }
                                if (idx < items.lastIndex) URowHairline()
                            }
                        }
                        SectionFooter("本机闹钟定时触发；切换页面或重启应用后会自动恢复未过期的提醒。")
                    }
                }
            }
        }
    }
}

