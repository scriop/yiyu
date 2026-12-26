package com.yiyu.app.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yiyu.app.data.SettingsStore
import com.yiyu.app.remind.MatchReminderManager
import com.yiyu.app.remind.MatchReminderItem
import com.yiyu.app.ui.liquidglass.LargeSegmentedControl
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.navigation.MatchDetailRoute

private fun sText(color: androidx.compose.ui.graphics.Color, sp: Int, lh: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
    color = color,
    fontSize = sp.sp,
    fontWeight = weight,
    lineHeight = lh.sp,
    letterSpacing = 0.sp,
    lineHeightStyle = LiquidLineHeightStyle,
)

@Composable
fun MatchReminderSheetDialog(
    route: MatchDetailRoute,
    homeName: String,
    awayName: String,
    startTimeMs: Long,
    settingsStore: SettingsStore,
    onOpenCalendar: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LiquidTheme.colors
    val context = LocalContext.current
    val settings by settingsStore.settings.collectAsStateWithLifecycle()
    val reminderId = remember(route) { MatchReminderManager.reminderIdOf(route) }

    val existing: MatchReminderItem? = remember(settings.matchRemindersJson) {
        MatchReminderManager.activeItems(settingsStore).firstOrNull { it.id == reminderId }
    }
    val isEnabled = existing != null

    var selectedLead by rememberSaveable(existing?.leadMinutes, settings.remindLeadMinutes) {
        mutableIntStateOf(existing?.leadMinutes ?: settings.remindLeadMinutes)
    }
    var stage by remember { mutableStateOf("main") }
    var permanentlyDenied by rememberSaveable { mutableStateOf(false) }

    val routeWithEvent = remember(route) {
        route.copy(homeName = homeName, awayName = awayName, startTimeMs = startTimeMs)
    }

    fun doSchedule(lead: Int) {
        val now = System.currentTimeMillis()
        val trig = MatchReminderManager.triggerAtMs(startTimeMs, lead, now)
        if (trig == null) {
            LiquidToastBus.show("比赛已开始，无需设置提醒")
            return
        }
        val item = MatchReminderItem(
            id = reminderId,
            homeName = homeName,
            awayName = awayName,
            startTimeMs = startTimeMs,
            leadMinutes = lead,
            triggerAtMs = trig,
            routeJson = MatchReminderManager.encodeRoute(routeWithEvent),
        )
        val ok = MatchReminderManager.schedule(context, settingsStore, item)
        settingsStore.setRemindLeadMinutes(lead)
        if (ok) {
            stage = "main"
            onDismiss()
            if (MatchReminderManager.isImmediateTrigger(startTimeMs, lead, now)) {
                LiquidToastBus.show("已开启提醒 · 距开赛不足 ${lead} 分钟，将尽快提醒")
            } else {
                LiquidToastBus.show("已开启赛前 ${lead} 分钟提醒")
            }
        } else {
            LiquidToastBus.show("提醒设置失败，请稍后重试")
        }
    }

    fun canNotifyNow(): Boolean {
        val enabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        val perm = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return enabled && perm
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        stage = "main"
        if (granted) {
            doSchedule(selectedLead)
        } else {
            permanentlyDenied = true
            LiquidToastBus.show("未获得通知权限，可在系统设置中开启")
        }
    }

    val onSegmentChange: (Int) -> Unit = { idx ->
        val lead = listOf(15, 30, 60)[idx.coerceIn(0, 2)]
        selectedLead = lead
        settingsStore.setRemindLeadMinutes(lead)
        if (existing != null) {
            doScheduleInPlace(context, settingsStore, reminderId, homeName, awayName, startTimeMs, lead, routeWithEvent)
            LiquidToastBus.show("已更新为赛前 ${lead} 分钟提醒")
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LiquidDialogOverlayColor(colors.isDark))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onDismiss() },
            )
            if (stage == "main") {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, bottom = 20.dp)
                        .fillMaxWidth(),
                ) {
                    LiquidDialogPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Column(modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp)) {
                                BasicText("比赛开赛提醒", style = sText(colors.text1, 17, 22, FontWeight.SemiBold), maxLines = 1)
                                Spacer(Modifier.height(10.dp))
                                BasicText(
                                    "${homeName} vs ${awayName} · ${formatFullDateTime(startTimeMs)}",
                                    style = sText(colors.text2, 15, 22, FontWeight.Normal),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (existing != null) {
                                    Spacer(Modifier.height(4.dp))
                                    BasicText(
                                        "已开启本机提醒 · ${formatClockHm(existing.triggerAtMs)} 通知",
                                        style = sText(colors.text2, 13, 18, FontWeight.Normal),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Spacer(Modifier.height(24.dp))
                            LargeSegmentedControl(
                                options = listOf("15 分钟", "30 分钟", "1 小时"),
                                selectedIndex = listOf(15, 30, 60).indexOf(selectedLead).coerceAtLeast(0),
                                onSelected = onSegmentChange,
                                modifier = Modifier.fillMaxWidth(),
                                backdrop = null,
                            )
                            Spacer(Modifier.height(14.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (isEnabled) {
                                    LiquidDialogButton(
                                        text = "关闭本机提醒",
                                        primary = false,
                                        destructive = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = {
                                            MatchReminderManager.cancel(context, settingsStore, reminderId)
                                            onDismiss()
                                            LiquidToastBus.show("已关闭本机提醒")
                                        },
                                    )
                                } else {
                                    LiquidDialogButton(
                                        text = "开启本机提醒",
                                        primary = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = {
                                            if (MatchReminderManager.triggerAtMs(startTimeMs, selectedLead, System.currentTimeMillis()) == null) {
                                                LiquidToastBus.show("比赛已开始，无需设置提醒")
                                            } else if (canNotifyNow()) {
                                                doSchedule(selectedLead)
                                            } else if (!settings.remindPermGuideShown) {
                                                settingsStore.setRemindPermGuideShown(true)
                                                stage = "perm"
                                            } else {
                                                if (permanentlyDenied || !NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                                                    openSystemNotificationSettings(context)
                                                    LiquidToastBus.show("请在系统设置中开启通知权限")
                                                } else {
                                                    permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                }
                                            }
                                        },
                                    )
                                }
                                LiquidDialogButton(
                                    text = "写入系统日历",
                                    primary = false,
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = {
                                        onDismiss()
                                        onOpenCalendar()
                                    },
                                )
                                LiquidDialogButton(
                                    text = "取消",
                                    primary = false,
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = onDismiss,
                                )
                            }
                        }
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .offset(y = 27.dp)
                            .padding(horizontal = 24.dp)
                            .widthIn(max = 300.dp)
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { },
                    ) {
                        LiquidDialogPanel(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Column(modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp)) {
                                    BasicText("开启开赛提醒通知", style = sText(colors.text1, 17, 22, FontWeight.SemiBold))
                                    Spacer(Modifier.height(10.dp))
                                    BasicText(
                                        "需要发送系统通知，才能在你设定的开赛前时间提醒。通知仅由本机定时触发，不收集任何信息。",
                                        style = sText(colors.text2, 15, 22, FontWeight.Normal),
                                    )
                                }
                                Spacer(Modifier.height(24.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    LiquidDialogButton(
                                        text = "暂不开启",
                                        primary = false,
                                        modifier = Modifier.weight(1f),
                                        onClick = onDismiss,
                                    )
                                    LiquidDialogButton(
                                        text = if (permanentlyDenied) "去系统设置" else "开启通知",
                                        primary = true,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            when {
                                                Build.VERSION.SDK_INT < 33 -> {
                                                    openSystemNotificationSettings(context)
                                                }
                                                permanentlyDenied -> {
                                                    openSystemNotificationSettings(context)
                                                    stage = "main"
                                                }
                                                else -> {
                                                    permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                }
                                            }
                                        },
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

private fun doScheduleInPlace(
    context: android.content.Context,
    settingsStore: SettingsStore,
    reminderId: String,
    homeName: String,
    awayName: String,
    startTimeMs: Long,
    lead: Int,
    route: MatchDetailRoute,
) {
    val now = System.currentTimeMillis()
    val trig = MatchReminderManager.triggerAtMs(startTimeMs, lead, now) ?: return
    MatchReminderManager.schedule(
        context,
        settingsStore,
        MatchReminderItem(
            id = reminderId,
            homeName = homeName,
            awayName = awayName,
            startTimeMs = startTimeMs,
            leadMinutes = lead,
            triggerAtMs = trig,
            routeJson = MatchReminderManager.encodeRoute(route),
        ),
    )
}

private fun openSystemNotificationSettings(context: android.content.Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        )
    }
}
