package com.yiyu.app.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.shapes.Capsule
import com.yiyu.app.data.AppRepository
import com.yiyu.app.data.SettingsStore
import com.yiyu.app.data.parseVisibleHomeChannelIds
import com.yiyu.app.data.decodeBlockedThreadKeywords
import com.yiyu.app.remind.MatchReminderManager
import com.yiyu.app.remind.MatchResultReminderLogic
import com.yiyu.app.remind.MatchResultReminderManager
import com.yiyu.app.remind.ResultReminderCheckRunner
import com.yiyu.app.ui.components.AppIcon
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.LiquidToastBus
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.components.liquidButtonPress
import com.yiyu.app.ui.components.liquidRowPress
import com.yiyu.app.ui.liquidglass.AppHapticLogic
import com.yiyu.app.ui.liquidglass.GlassSwitch
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.LocalHapticsEnabled
import com.yiyu.app.ui.liquidglass.LocalMotionReduced
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.liquidglass.solidGlassButton
import kotlinx.coroutines.launch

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

@Composable
fun UsagePrefsScreen(
    settingsStore: SettingsStore,
    onBack: () -> Unit,
    onOpenStartupPicker: () -> Unit,
    onOpenSportPicker: () -> Unit,
    motionReduced: Boolean = false,
    onOpenBlockedKeywords: () -> Unit = {},
    onOpenHomeChannels: () -> Unit = {},
) {
    val settings by settingsStore.settings.collectAsStateWithLifecycle()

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

            item(key = "up_group_filter", contentType = "group") {
                Column {
                    GroupCaption("筛选与首页赛程")
                    Column(Modifier.fillMaxWidth().glassCard(26.dp)) {
                        USwitchRow("启动时自动应用球队筛选", settings.autoApplyTeamFilter) {
                            settingsStore.setAutoApplyTeamFilter(it)
                        }
                        URowHairline()
                        USwitchRow("当天无赛程跳到最近比赛日", settings.autoNearestMatchDay) {
                            settingsStore.setAutoNearestMatchDay(it)
                        }
                        URowHairline()
                        USwitchRow(
                            "首页显示关注球队赛程",
                            settings.homeFavSchedule,
                            subtitle = "在首页顶部展示已关注球队的相关赛程（与比赛页筛选互不影响）",
                        ) {
                            settingsStore.setHomeFavSchedule(it)
                        }
                        URowHairline()
                        val homeChannelCount = parseVisibleHomeChannelIds(
                            settings.homeVisibleChannelIds,
                            AppRepository.HOME_CHANNELS.map { it.id },
                        ).size
                        UNavRow("首页顶栏展示", "${homeChannelCount} 个频道", onOpenHomeChannels)
                    }
                    SectionFooter("关闭自动应用后，已选球队仍保留，可在比赛页随时恢复筛选。首页显示关注球队赛程与比赛页筛选互不影响。")
                }
            }

            item(key = "up_group_content", contentType = "group") {
                Column {
                    GroupCaption("内容与阅读")
                    Column(Modifier.fillMaxWidth().glassCard(26.dp)) {
                        val kwCount = decodeBlockedThreadKeywords(settings.blockedThreadKeywordsJson).size
                        UNavRow("标题屏蔽词", if (kwCount > 0) "已设 $kwCount 个" else "未设置", onOpenBlockedKeywords)
                        URowHairline()
                        USwitchRow("记录帖子阅读位置", settings.recordThreadReadPosition) {
                            settingsStore.setRecordThreadReadPosition(it)
                        }
                    }
                    SectionFooter("屏蔽词与阅读位置仅保存在本机；关闭记录将清空已记页码。屏蔽在首页、专区与搜索结果的标题中生效。")
                }
            }
        }
    }
}

private data class UsageOptionSpec(
    val title: String,
    val options: List<Pair<String, String>>,
    val currentValue: String,
    val footer: String,
)

@Composable
fun UsageOptionScreen(
    kind: String,
    settingsStore: SettingsStore,
    onBack: () -> Unit,
) {
    val colors = LiquidTheme.colors
    val settings by settingsStore.settings.collectAsStateWithLifecycle()
    val cfg = when (kind) {
        "matchSport" -> UsageOptionSpec(
            title = "比赛页默认赛事",
            options = listOf("全部赛事" to "all", "记住上次选择" to "remember", "篮球" to "basket", "足球" to "football", "电竞" to "esport"),
            currentValue = settings.matchDefaultSport,
            footer = "「全部赛事」为每次默认全部；「记住上次选择」会沿用你在比赛页手动切换的运动筛选。",
        )
        "remindLead" -> UsageOptionSpec(
            title = "默认提前提醒",
            options = listOf("15 分钟" to "15", "30 分钟" to "30", "1 小时" to "60"),
            currentValue = settings.remindLeadMinutes.toString(),
            footer = "新建开赛提醒时默认按此提前时间通知；已设置的提醒保持原时间不变。",
        )
        else -> UsageOptionSpec(
            title = "启动时打开",
            options = listOf("首页" to "home", "比赛" to "match", "数据" to "data", "专区" to "zone", "我的" to "me", "上次离开的页面" to "last"),
            currentValue = settings.startupTab,
            footer = "选择「上次离开的页面」时，冷启动会恢复上次退出应用时所在的底栏页面；其余选项固定从所选页面启动。",
        )
    }
    val title = cfg.title
    val options = cfg.options
    val currentValue = cfg.currentValue
    val footer = cfg.footer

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
                                    when (kind) {
                                        "matchSport" -> settingsStore.setMatchDefaultSport(value)
                                        "remindLead" -> settingsStore.setRemindLeadMinutes(value.toIntOrNull() ?: 15)
                                        else -> settingsStore.setStartupTab(value)
                                    }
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

@Composable
fun MatchResultRemindersScreen(
    settingsStore: SettingsStore,
    onBack: () -> Unit,
    onOpenMatch: (com.yiyu.app.ui.navigation.MatchDetailRoute) -> Unit,
) {
    val colors = LiquidTheme.colors
    val context = LocalContext.current
    val settings by settingsStore.settings.collectAsStateWithLifecycle()
    val items = remember(settings.matchResultRemindersJson) {
        MatchResultReminderManager.activeItems(settingsStore)
    }
    var resumeTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME, lifecycleOwner) {
        resumeTick++
    }
    val canExact = remember(resumeTick) { MatchResultReminderManager.canScheduleExact(context) }
    var checkingNow by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun triggerCheck(manual: Boolean, showToast: Boolean) {
        if (checkingNow) return
        scope.launch {
            checkingNow = true
            try {
                val r = ResultReminderCheckRunner.runForegroundCheck(context.applicationContext, manual = manual)
                if (showToast) {
                    LiquidToastBus.show(
                        when {
                            r.finished > 0 -> "已推送 ${r.finished} 场完赛比分"
                            r.checked == 0 -> "暂无需要检查的提醒"
                            else -> "已检查 ${r.checked} 场，暂未全部完赛"
                        },
                    )
                }
            } finally {
                checkingNow = false
            }
        }
    }

    LaunchedEffect(Unit) {
        val now = System.currentTimeMillis()
        val hasDue = MatchResultReminderManager.storedItems(settingsStore).any {
            it.expireAtMs > now &&
                (it.triggerAtMs <= now || now >= it.startTimeMs + MatchResultReminderLogic.durationMsOf(true))
        }
        if (hasDue) triggerCheck(false, false)
    }

    SubPageScaffold(title = "已设完赛提醒", onBack = onBack) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!canExact) {
                item(key = "mrr_exact_tip", contentType = "tip") {
                    Row(
                        modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            BasicText(
                                "开启系统闹钟权限可更准时",
                                style = uStyle(colors.text1, 14, 20, FontWeight.Medium),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            BasicText(
                                "未开启时系统省电可能延后完赛检查",
                                style = uStyle(colors.text3, 12, 16),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .liquidRowPress(shape = Capsule(), role = Role.Button, onClick = {
                                    runCatching {
                                        context.startActivity(
                                            android.content.Intent(
                                                android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                                android.net.Uri.parse("package:${context.packageName}"),
                                            ),
                                        )
                                    }.onFailure {
                                        LiquidToastBus.show("请在系统设置中开启闹钟和提醒权限")
                                    }
                                })
                                .padding(vertical = 5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .height(32.dp)
                                    .solidGlassButton(Capsule())
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText("去开启", style = uStyle(colors.accentText, 12, 16, FontWeight.Medium), maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
            item(key = "mrr_check_now", contentType = "action") {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .liquidRowPress(shape = Capsule(), enabled = !checkingNow, role = Role.Button, onClick = {
                                triggerCheck(true, true)
                            }),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .solidGlassButton(Capsule()),
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText(
                                if (checkingNow) "正在检查…" else "立即检查比分",
                                style = uStyle(colors.accentText, 14, 20, FontWeight.Medium),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                    SectionFooter("打开 App、回到前台或点「立即检查比分」会立即检查已到预计时间的提醒。")
                }
            }
            if (items.isEmpty()) {
                item(key = "mrr_empty", contentType = "empty") {
                    Column {
                        Box(Modifier.fillMaxWidth().glassCard(26.dp).padding(24.dp), contentAlignment = Alignment.Center) {
                            BasicText("暂无已设的完赛提醒", style = uStyle(colors.text2, 15, 20))
                        }
                        SectionFooter("在未开始或进行中的比赛详情右上角点铃铛即可开启完赛比分提醒。")
                    }
                }
            } else {
                item(key = "mrr_list", contentType = "list") {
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
                                            "${com.yiyu.app.ui.components.formatFullDateTime(item.startTimeMs)} 开赛 · 预计 ${com.yiyu.app.ui.components.formatClockHm(item.startTimeMs + com.yiyu.app.remind.MatchResultReminderLogic.durationMsOf(true))} 起检查",
                                            style = uStyle(colors.text3, 12, 16),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .widthIn(min = 56.dp)
                                            .liquidButtonPress {
                                                MatchResultReminderManager.cancel(context, settingsStore, item.id)
                                                com.yiyu.app.ui.components.LiquidToastBus.show("已关闭完赛比分提醒")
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
                        SectionFooter("预计开赛后约 2 小时起定时检查比分，若届时未结束（如加时）每 5 分钟复查一次，完赛后自动推送最终比分通知；超过最长等待时间自动清理。")
                    }
                }
            }
        }
    }
}

