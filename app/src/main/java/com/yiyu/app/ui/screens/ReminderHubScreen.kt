package com.yiyu.app.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yiyu.app.data.SettingsStore
import com.yiyu.app.remind.MatchReminderManager
import com.yiyu.app.remind.MatchResultReminderManager
import com.yiyu.app.remind.TradeAlertManager
import com.yiyu.app.ui.components.AppIcon
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.LiquidDialogButton
import com.yiyu.app.ui.components.LiquidDialogOverlayColor
import com.yiyu.app.ui.components.LiquidDialogPanel
import com.yiyu.app.ui.components.LiquidToastBus
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.components.liquidRowPress
import com.yiyu.app.ui.liquidglass.AppHapticLogic
import com.yiyu.app.ui.liquidglass.GlassSwitch
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.LocalHapticsEnabled
import com.yiyu.app.ui.liquidglass.LocalMotionReduced
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.navigation.MatchRemindersRoute
import com.yiyu.app.ui.navigation.MatchResultRemindersRoute
import com.yiyu.app.ui.navigation.UsageOptionRoute
import java.util.Locale
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.nav.transition.navTransitionSource

private fun rhText(color: androidx.compose.ui.graphics.Color, sp: Int, lh: Int, weight: FontWeight = FontWeight.Normal): TextStyle =
    TextStyle(
        color = color,
        fontSize = sp.sp,
        lineHeight = lh.sp,
        fontWeight = weight,
        letterSpacing = 0.sp,
        lineHeightStyle = LiquidLineHeightStyle,
    )

@Composable
fun ReminderHubScreen(
    settingsStore: SettingsStore,
    onBack: () -> Unit,
    onOpenPreList: () -> Unit,
    onOpenResList: () -> Unit,
    onOpenLead: () -> Unit,
) {
    val colors = LiquidTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by settingsStore.settings.collectAsStateWithLifecycle()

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

    var resumeTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME, lifecycleOwner) {
        resumeTick++
    }

    val preCount = remember(settings.matchRemindersJson, resumeTick) {
        MatchReminderManager.activeItems(settingsStore).size
    }
    val resCount = remember(settings.matchResultRemindersJson, resumeTick) {
        MatchResultReminderManager.activeItems(settingsStore).size
    }
    val leadLabel = when (settings.remindLeadMinutes) {
        30 -> "30 分钟"
        60 -> "1 小时"
        else -> "15 分钟"
    }

    fun canNotifyNow(): Boolean {
        val enabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        val perm = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return enabled && perm
    }

    var permTarget by remember { mutableStateOf("trade") }
    var showQuietDialog by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && canNotifyNow()) {
            if (permTarget == "shams") {
                LiquidToastBus.show("已开启 Shams 爆料提醒")
                scope.launch { TradeAlertManager.enableShamsAlert(context.applicationContext) }
            } else {
                LiquidToastBus.show("已开启交易达成通知")
                scope.launch { TradeAlertManager.enableTradeAlert(context.applicationContext) }
            }
        } else {
            LiquidToastBus.show("未获得通知权限，可在系统设置中开启")
        }
    }

    val onTradeToggle: (Boolean) -> Unit = { enable ->
        if (!enable) {
            TradeAlertManager.disableTradeAlert(context.applicationContext)
            LiquidToastBus.show("已关闭交易达成通知")
        } else if (canNotifyNow()) {
            LiquidToastBus.show("已开启交易达成通知")
            scope.launch { TradeAlertManager.enableTradeAlert(context.applicationContext) }
        } else if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            permTarget = "trade"
            permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            LiquidToastBus.show("未获得通知权限，可在系统设置中开启")
        }
    }

    val onShamsToggle: (Boolean) -> Unit = { enable ->
        if (!enable) {
            TradeAlertManager.disableShamsAlert(context.applicationContext)
            LiquidToastBus.show("已关闭 Shams 爆料提醒")
        } else if (canNotifyNow()) {
            LiquidToastBus.show("已开启 Shams 爆料提醒")
            scope.launch { TradeAlertManager.enableShamsAlert(context.applicationContext) }
        } else if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            permTarget = "shams"
            permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            LiquidToastBus.show("未获得通知权限，可在系统设置中开启")
        }
    }

    SubPageScaffold(title = "提醒", onBack = onBack) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item(key = "rh_group_pre", contentType = "group") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    GroupCaption("开赛提醒")
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth()
                                .navTransitionSource(route = MatchRemindersRoute, cornerRadius = 20.dp, containerColor = meSourceColor, sourceKey = "me_reminders")
                                .glassCard(20.dp),
                        ) {
                            RhNavRow("已设开赛提醒", "$preCount 场", onOpenPreList)
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth()
                                .navTransitionSource(route = UsageOptionRoute("remindLead"), cornerRadius = 20.dp, containerColor = meSourceColor, sourceKey = "me_remind_lead")
                                .glassCard(20.dp),
                        ) {
                            RhNavRow("默认提前提醒", leadLabel, onOpenLead)
                        }
                    }
                }
            }

            item(key = "rh_group_res", contentType = "group") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    GroupCaption("完赛提醒")
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth()
                                .navTransitionSource(route = MatchResultRemindersRoute, cornerRadius = 20.dp, containerColor = meSourceColor, sourceKey = "me_result_reminders")
                                .glassCard(20.dp),
                        ) {
                            RhNavRow("已设完赛提醒", "$resCount 场", onOpenResList)
                        }
                    }
                }
            }

            item(key = "rh_group_trade", contentType = "group") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    GroupCaption("交易与流言提醒")
                    Column(modifier = Modifier.fillMaxWidth().glassCard(20.dp)) {
                        TradeSwitchRowRh(
                            enabled = settings.tradeAlertEnabled,
                            onToggle = onTradeToggle,
                        )
                        Box(modifier = Modifier.fillMaxWidth().padding(start = 16.dp).height(0.5.dp).background(colors.hairline))
                        ShamsSwitchRowRh(
                            enabled = settings.shamsAlertEnabled,
                            onToggle = onShamsToggle,
                        )
                        Box(modifier = Modifier.fillMaxWidth().padding(start = 16.dp).height(0.5.dp).background(colors.hairline))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .liquidRowPress(shape = RoundedCornerShape(0.dp), role = Role.Button, onClick = { showQuietDialog = true })
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicText("免打扰时段", style = rhText(colors.text1, 17, 22), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.width(8.dp))
                            val quietDetail = if (settings.shamsQuietEnabled) {
                                "${fmtRhMinute(settings.shamsQuietStartMin)} – ${fmtRhMinute(settings.shamsQuietEndMin)}"
                            } else "未开启"
                            BasicText(quietDetail, style = rhText(colors.text2, 15, 20), maxLines = 1, softWrap = false)
                            Spacer(Modifier.width(6.dp))
                            AppIcon(pathData = AppIcons.Chevron, tint = colors.text3, size = 16.dp, strokeWidth = 2f)
                        }
                    }
                    SectionFooter("交易达成通知默认关闭、Shams 爆料提醒默认关闭。两者共用同一次约 20 分钟的后台检查，不增加唤醒。免打扰仅静默 Shams 爆料（结束后合并补发摘要），不影响交易达成、开赛与完赛通知；首次开启任一开关只建基线不推历史。")
                }
            }
        }
    }

    if (showQuietDialog) {
        var draftOn by remember(settings.shamsQuietEnabled) { mutableStateOf(settings.shamsQuietEnabled) }
        var draftStart by remember(settings.shamsQuietStartMin) { mutableStateOf(settings.shamsQuietStartMin) }
        var draftEnd by remember(settings.shamsQuietEndMin) { mutableStateOf(settings.shamsQuietEndMin) }
        val view = LocalView.current
        val hapticsEnabled = LocalHapticsEnabled.current

        Dialog(
            onDismissRequest = { showQuietDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LiquidDialogOverlayColor(colors.isDark))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { showQuietDialog = false },
            ) {
                LiquidDialogPanel(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp)
                        .widthIn(max = 300.dp)
                        .fillMaxWidth()
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Box(modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp)) {
                            Column {
                                BasicText("Shams 免打扰时段", style = rhText(colors.text1, 17, 22, FontWeight.SemiBold))
                                Spacer(Modifier.height(10.dp))
                                BasicText("时段内爆料照常进列表但不弹通知，结束后合并补发摘要。", style = rhText(colors.text2, 13, 18))
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(colors.innerFill).padding(horizontal = 12.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .liquidRowPress(RoundedCornerShape(0.dp), role = Role.Button) {
                                        TimePickerDialog(context, { _, h, m -> draftStart = (h * 60 + m).coerceIn(0, 1439) }, draftStart / 60, draftStart % 60, true).show()
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BasicText("开始时间", style = rhText(colors.text1, 15, 20), modifier = Modifier.weight(1f))
                                BasicText(fmtRhMinute(draftStart), style = rhText(colors.accentText, 15, 20, FontWeight.Medium), softWrap = false)
                            }
                            Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .liquidRowPress(RoundedCornerShape(0.dp), role = Role.Button) {
                                        TimePickerDialog(context, { _, h, m -> draftEnd = (h * 60 + m).coerceIn(0, 1439) }, draftEnd / 60, draftEnd % 60, true).show()
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BasicText("结束时间", style = rhText(colors.text1, 15, 20), modifier = Modifier.weight(1f))
                                val endLabel = (if (draftEnd <= draftStart && draftEnd != draftStart) "次日 " else "") + fmtRhMinute(draftEnd)
                                BasicText(endLabel, style = rhText(colors.accentText, 15, 20, FontWeight.Medium), softWrap = false)
                            }
                            Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .toggleable(
                                        value = draftOn,
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Switch,
                                        onValueChange = { v -> if (hapticsEnabled) view.performHapticFeedback(AppHapticLogic.constantForToggle()); draftOn = v },
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BasicText("开启免打扰", style = rhText(colors.text1, 15, 20), modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(10.dp))
                                GlassSwitch(
                                    checked = draftOn,
                                    onCheckedChange = { v -> draftOn = v },
                                    reduceMotion = LocalMotionReduced.current,
                                )
                            }
                        }
                        Spacer(Modifier.height(24.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            LiquidDialogButton(
                                text = "取消",
                                primary = false,
                                onClick = { showQuietDialog = false },
                                modifier = Modifier.weight(1f),
                            )
                            LiquidDialogButton(
                                text = "保存",
                                primary = true,
                                onClick = {
                                    settingsStore.setShamsQuiet(draftOn, draftStart, draftEnd)
                                    showQuietDialog = false
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun fmtRhMinute(min: Int): String {
    val m = min.coerceIn(0, 1439)
    return String.format(Locale.US, "%02d:%02d", m / 60, m % 60)
}

@Composable
private fun ShamsSwitchRowRh(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    val colors = LiquidTheme.colors
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 62.dp)
            .toggleable(
                value = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
                onValueChange = { v -> if (hapticsEnabled) view.performHapticFeedback(AppHapticLogic.constantForToggle()); onToggle(v) },
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            BasicText("Shams 爆料提醒", style = rhText(colors.text1, 17, 22), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            BasicText("流言爆料源独立通知渠道", style = rhText(colors.text3, 11, 15), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(12.dp))
        GlassSwitch(
            checked = enabled,
            onCheckedChange = onToggle,
            reduceMotion = LocalMotionReduced.current,
        )
    }
}

@Composable
private fun RhNavRow(title: String, detail: String, onClick: () -> Unit) {
    val colors = LiquidTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .liquidRowPress(shape = RoundedCornerShape(0.dp), role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(title, style = rhText(colors.text1, 17, 22), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.width(8.dp))
        BasicText(detail, style = rhText(colors.text2, 17, 22), maxLines = 1, softWrap = false)
        Spacer(Modifier.width(6.dp))
        AppIcon(pathData = AppIcons.Chevron, tint = colors.text3, size = 16.dp, strokeWidth = 2f)
    }
}

@Composable
private fun TradeSwitchRowRh(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    val colors = LiquidTheme.colors
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .toggleable(
                value = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
                onValueChange = { v -> if (hapticsEnabled) view.performHapticFeedback(AppHapticLogic.constantForToggle()); onToggle(v) },
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        BasicText(
            "交易达成通知",
            style = rhText(colors.text1, 17, 22),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        GlassSwitch(
            checked = enabled,
            onCheckedChange = onToggle,
            reduceMotion = LocalMotionReduced.current,
        )
    }
}
