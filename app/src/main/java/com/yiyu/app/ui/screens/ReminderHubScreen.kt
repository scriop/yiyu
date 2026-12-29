package com.yiyu.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && canNotifyNow()) {
            LiquidToastBus.show("已开启交易达成通知")
            scope.launch { TradeAlertManager.enableTradeAlert(context.applicationContext) }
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
                    GroupCaption("交易提醒")
                    Column(modifier = Modifier.fillMaxWidth().glassCard(20.dp)) {
                        TradeSwitchRowRh(
                            enabled = settings.tradeAlertEnabled,
                            onToggle = onTradeToggle,
                        )
                    }
                    SectionFooter("本机约每 20 分钟检查一次新达成的交易，首次开启不会推送历史交易；通知到达可能因系统省电策略延后，请勿在系统设置中强行停止应用。可在系统通知渠道「交易达成」中单独设置铃声。")
                }
            }
        }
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
