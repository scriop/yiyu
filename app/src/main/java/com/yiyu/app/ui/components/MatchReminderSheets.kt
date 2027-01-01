package com.yiyu.app.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yiyu.app.data.MatchStatus
import com.yiyu.app.data.SettingsStore
import com.yiyu.app.remind.MatchReminderManager
import com.yiyu.app.remind.MatchReminderItem
import com.yiyu.app.remind.MatchResultReminderLogic
import com.yiyu.app.remind.MatchResultReminderManager
import com.yiyu.app.ui.liquidglass.AppHapticLogic
import com.yiyu.app.ui.liquidglass.GlassSwitch
import com.yiyu.app.ui.liquidglass.LargeSegmentedControl
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.LocalHapticsEnabled
import com.yiyu.app.ui.liquidglass.LocalMotionReduced
import com.yiyu.app.ui.navigation.MatchDetailRoute
import kotlin.math.abs
import kotlinx.coroutines.launch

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
    matchStatus: MatchStatus = MatchStatus.NOT_STARTED,
    liveStageText: String? = null,
    homeScore: Int? = null,
    awayScore: Int? = null,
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
    var permPurpose by rememberSaveable { mutableStateOf("pre") }

    val routeWithEvent = remember(route) {
        route.copy(homeName = homeName, awayName = awayName, startTimeMs = startTimeMs)
    }

    val resultId = MatchResultReminderLogic.resultIdOf(reminderId)
    val existingResultItem = remember(settings.matchResultRemindersJson) {
        MatchResultReminderManager.activeItems(settingsStore).firstOrNull { it.id == resultId }
    }
    val resultEnabled = existingResultItem != null
    val resultSupported = route.matchId.isNotBlank() && (route.sportKind == "BASKETBALL" || route.leaguePath == "soccer/eng.1")

    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current

    fun canNotifyNow(): Boolean {
        val enabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        val perm = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return enabled && perm
    }

    fun doSchedule(lead: Int) {
        permPurpose = "pre"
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

    fun enableResult() {
        val now = System.currentTimeMillis()
        val trig = MatchResultReminderLogic.initialTriggerAtMs(
            startTimeMs,
            now,
            route.sportKind == "BASKETBALL",
        )
        if (trig == null) {
            LiquidToastBus.show("提醒设置失败，请稍后重试")
            return
        }
        val item = com.yiyu.app.remind.MatchResultReminderItem(
            id = resultId,
            homeName = homeName,
            awayName = awayName,
            startTimeMs = startTimeMs,
            triggerAtMs = trig,
            expireAtMs = startTimeMs + MatchResultReminderLogic.RESULT_EXPIRE_WINDOW_MS,
            routeJson = MatchReminderManager.encodeRoute(routeWithEvent),
        )
        val ok = MatchResultReminderManager.schedule(context, settingsStore, item)
        if (ok) {
            stage = "main"
            LiquidToastBus.show("已开启完赛比分提醒")
        } else {
            LiquidToastBus.show("提醒设置失败，请稍后重试")
        }
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        stage = "main"
        if (granted) {
            if (permPurpose == "result") enableResult() else doSchedule(selectedLead)
        } else {
            permanentlyDenied = true
            LiquidToastBus.show("未获得通知权限，可在系统设置中开启")
        }
    }

    val onResultToggle: (Boolean) -> Unit = { enable ->
        if (!enable) {
            MatchResultReminderManager.cancel(context, settingsStore, resultId)
            LiquidToastBus.show("已关闭完赛比分提醒")
        } else if (canNotifyNow()) {
            enableResult()
        } else {
            permPurpose = "result"
            if (!settings.remindPermGuideShown) {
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

    val reduceMotion = LocalMotionReduced.current
    val density = LocalDensity.current
    val dragY = remember { Animatable(0f, Float.VectorConverter) }
    var panelHeightPx by remember { mutableIntStateOf(600) }
    val fadeRangePx = with(density) { 320.dp.toPx() }
    val thresholdPx = with(density) { 96.dp.toPx() }
    val minFlingOffsetPx = with(density) { 24.dp.toPx() }
    val minFlingVelPx = with(density) { 1100.dp.toPx() }
    val slideExtraPx = with(density) { 120.dp.toPx() }
    var closing by remember { mutableStateOf(false) }
    val closeScope = rememberCoroutineScope()
    val requestClose: () -> Unit = {
        if (stage != "main") {
            onDismiss()
        } else if (!closing) {
            closing = true
            closeScope.launch {
                if (reduceMotion) dragY.snapTo(panelHeightPx + slideExtraPx)
                else dragY.animateTo(panelHeightPx + slideExtraPx, tween(200, easing = LinearEasing))
                onDismiss()
            }
        }
    }
    LaunchedEffect(stage) { if (stage != "main") dragY.snapTo(0f) }
    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            dragY.snapTo(panelHeightPx + slideExtraPx)
            dragY.animateTo(0f, tween(260, easing = FastOutSlowInEasing))
        }
    }

    Dialog(
        onDismissRequest = { requestClose() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = (1f - (dragY.value / fadeRangePx).coerceIn(0f, 1f) * 0.85f).coerceIn(0f, 1f) }
                    .background(LiquidDialogOverlayColor(colors.isDark))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { requestClose() },
            )
            if (stage == "main") {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, bottom = 20.dp)
                        .fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { translationY = dragY.value }
                            .onSizeChanged { panelHeightPx = it.height }
                            .pointerInput(stage, reduceMotion) {
                                val touchSlop = viewConfiguration.touchSlop
                                while (true) {
                                    val down = awaitPointerEventScope { awaitFirstDown(requireUnconsumed = false) }
                                    val velocityTracker = VelocityTracker()
                                    velocityTracker.addPosition(down.uptimeMillis, down.position)
                                    var accDx = 0f
                                    var accDy = 0f
                                    var dragging = false
                                    var aboveThreshold = false
                                    var aborted = false
                                    try {
                                        while (true) {
                                            val event = awaitPointerEventScope { awaitPointerEvent() }
                                            val primary = event.changes.firstOrNull { it.pressed }
                                            if (primary != null) {
                                                velocityTracker.addPosition(primary.uptimeMillis, primary.position)
                                            }
                                            if (primary == null) break
                                            if (!dragging) {
                                                val d = primary.positionChange()
                                                accDx += d.x
                                                accDy += d.y
                                                if (abs(accDx) > touchSlop && abs(accDx) >= abs(accDy)) {
                                                    aborted = true
                                                    break
                                                }
                                                if (accDy > touchSlop && accDy > abs(accDx) * 1.2f) {
                                                    dragging = true
                                                    dragY.snapTo((dragY.value + accDy).coerceAtLeast(0f))
                                                    for (c in event.changes) {
                                                        if (c.pressed) c.consume()
                                                    }
                                                    if (nextHapticThresholdFlag(dragY.value, thresholdPx, aboveThreshold)) {
                                                        aboveThreshold = true
                                                        if (AppHapticLogic.shouldPlay(hapticsEnabled, true)) {
                                                            view.performHapticFeedback(AppHapticLogic.constantForSelection())
                                                        }
                                                    }
                                                }
                                            } else {
                                                var sumDy = 0f
                                                for (c in event.changes) {
                                                    if (!c.pressed) continue
                                                    val d = c.positionChange()
                                                    sumDy += d.y
                                                    if (d.x != 0f || d.y != 0f) c.consume()
                                                }
                                                if (sumDy != 0f) {
                                                    dragY.snapTo((dragY.value + sumDy).coerceAtLeast(0f))
                                                }
                                                val aboveNow = nextHapticThresholdFlag(dragY.value, thresholdPx, aboveThreshold)
                                                if (aboveNow && !aboveThreshold) {
                                                    if (AppHapticLogic.shouldPlay(hapticsEnabled, true)) {
                                                        view.performHapticFeedback(AppHapticLogic.constantForSelection())
                                                    }
                                                }
                                                aboveThreshold = aboveNow
                                            }
                                        }
                                        if (!aborted && dragging) {
                                            val velY = velocityTracker.calculateVelocity().y
                                            val shouldClose = shouldDismissSheetByDrag(
                                                dragY.value,
                                                velY,
                                                thresholdPx,
                                                minFlingOffsetPx,
                                                minFlingVelPx,
                                            )
                                            if (shouldClose) {
                                                if (reduceMotion) {
                                                    dragY.snapTo(0f)
                                                    onDismiss()
                                                } else {
                                                    dragY.animateTo(
                                                        targetValue = panelHeightPx.toFloat() + slideExtraPx,
                                                        animationSpec = tween(durationMillis = 200, easing = LinearEasing),
                                                    )
                                                    onDismiss()
                                                }
                                            } else {
                                                if (reduceMotion) {
                                                    dragY.snapTo(0f)
                                                } else {
                                                    dragY.animateTo(
                                                        0f,
                                                        spring(dampingRatio = 1f, stiffness = 520f, visibilityThreshold = 0.5f),
                                                    )
                                                }
                                            }
                                        }
                                    } finally {
                                        velocityTracker.resetTracking()
                                    }
                                }
                            },
                    ) {
                        LiquidDialogPanel(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp)
                                    .padding(bottom = 14.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(28.dp)
                                        .padding(top = 8.dp),
                                    contentAlignment = Alignment.TopCenter,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(36.dp)
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(percent = 50))
                                            .background(if (colors.isDark) Color(0xFF636366) else Color(0xFFC7C7CC)),
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Column(modifier = Modifier.padding(start = 8.dp, end = 8.dp)) {
                                    BasicText("比赛提醒", style = sText(colors.text1, 17, 22, FontWeight.SemiBold), maxLines = 1)
                                    Spacer(Modifier.height(10.dp))
                                    if (matchStatus == MatchStatus.NOT_STARTED) {
                                        BasicText(
                                            "${homeName} vs ${awayName} · ${formatFullDateTime(startTimeMs)}",
                                            style = sText(colors.text2, 15, 22, FontWeight.Normal),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    } else {
                                        val stLabel = liveStageText?.takeIf { it.isNotBlank() } ?: "进行中"
                                        BasicText(
                                            text = if (homeScore != null && awayScore != null) "$homeName $homeScore - $awayScore $awayName · $stLabel" else "$homeName vs $awayName · 进行中",
                                            style = sText(colors.text2, 15, 22, FontWeight.Normal),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (existing != null && matchStatus == MatchStatus.NOT_STARTED) {
                                        Spacer(Modifier.height(4.dp))
                                        BasicText(
                                            "已开启本机提醒 · ${formatClockHm(existing.triggerAtMs)} 通知",
                                            style = sText(colors.text2, 13, 18, FontWeight.Normal),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                if (matchStatus == MatchStatus.NOT_STARTED) {
                                    BasicText(
                                        text = "开赛提醒",
                                        style = sText(colors.text2, 13, 18, FontWeight.SemiBold),
                                        modifier = Modifier.padding(start = 4.dp, top = 18.dp, bottom = 8.dp),
                                        maxLines = 1,
                                    )
                                    LargeSegmentedControl(
                                        options = listOf("15 分钟", "30 分钟", "1 小时"),
                                        selectedIndex = listOf(15, 30, 60).indexOf(selectedLead).coerceAtLeast(0),
                                        onSelected = onSegmentChange,
                                        modifier = Modifier.fillMaxWidth(),
                                        backdrop = null,
                                    )
                                    Spacer(Modifier.height(14.dp))
                                    if (isEnabled) {
                                        LiquidDialogButton(
                                            text = "关闭开赛提醒",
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
                                            text = "开启开赛提醒",
                                            primary = true,
                                            modifier = Modifier.fillMaxWidth(),
                                            onClick = {
                                                if (MatchReminderManager.triggerAtMs(startTimeMs, selectedLead, System.currentTimeMillis()) == null) {
                                                    LiquidToastBus.show("比赛已开始，无需设置提醒")
                                                } else if (canNotifyNow()) {
                                                    doSchedule(selectedLead)
                                                } else {
                                                    permPurpose = "pre"
                                                    if (!settings.remindPermGuideShown) {
                                                        settingsStore.setRemindPermGuideShown(true)
                                                        stage = "perm"
                                                    } else if (permanentlyDenied || !NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                                                        openSystemNotificationSettings(context)
                                                        LiquidToastBus.show("请在系统设置中开启通知权限")
                                                    } else {
                                                        permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                    }
                                                }
                                            },
                                        )
                                    }
                                }

                                Spacer(Modifier.height(16.dp))
                                val resultSubText = when {
                                    !resultSupported -> "本赛事暂不支持完赛比分提醒"
                                    existingResultItem != null -> "已开启 · 约 ${formatClockHm(existingResultItem.triggerAtMs)} 起自动检查比分"
                                    else -> {
                                        val now = System.currentTimeMillis()
                                        val trig = MatchResultReminderLogic.initialTriggerAtMs(
                                            startTimeMs,
                                            now,
                                            route.sportKind == "BASKETBALL",
                                        )
                                        when {
                                            trig == null -> "本赛事暂不支持完赛比分提醒"
                                            trig - now < 60_000L -> "完赛自动推送比分 · 开启后 10 秒首次检查"
                                            else -> "完赛自动推送比分 · 预计约 ${formatClockHm(trig)}"
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(colors.innerFill)
                                        .heightIn(min = 64.dp)
                                        .toggleable(
                                            value = resultEnabled,
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            enabled = resultSupported,
                                            role = Role.Switch,
                                            onValueChange = { v ->
                                                if (hapticsEnabled) view.performHapticFeedback(AppHapticLogic.constantForToggle())
                                                onResultToggle(v)
                                            },
                                        )
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        BasicText("完赛比分提醒", style = sText(colors.text1, 15, 20, FontWeight.Medium), maxLines = 1, softWrap = false)
                                        Spacer(Modifier.height(3.dp))
                                        BasicText(
                                            text = resultSubText,
                                            style = sText(colors.text3, 12, 16),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    GlassSwitch(
                                        checked = resultEnabled,
                                        onCheckedChange = onResultToggle,
                                        enabled = resultSupported,
                                        reduceMotion = LocalMotionReduced.current,
                                    )
                                }

                                if (matchStatus == MatchStatus.NOT_STARTED) {
                                    Spacer(Modifier.height(14.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                } else {
                                    BasicText(
                                        text = "本机定时检查比分，预计开赛后约 2 小时起检查；若届时未结束（如加时）将每 5 分钟自动复查，完赛后立即推送最终比分通知。",
                                        style = sText(colors.text3, 12, 16),
                                        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp),
                                    )
                                    Spacer(Modifier.height(14.dp))
                                    LiquidDialogButton(
                                        text = "完成",
                                        primary = false,
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = onDismiss,
                                    )
                                }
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
                                    BasicText(
                                        if (permPurpose == "result") "开启完赛比分通知" else "开启开赛提醒通知",
                                        style = sText(colors.text1, 17, 22, FontWeight.SemiBold),
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    BasicText(
                                        if (permPurpose == "result") {
                                            "需要发送系统通知，才能在比赛结束后推送最终比分与单节比分。通知仅由本机定时检查触发，不收集任何信息。"
                                        } else {
                                            "需要发送系统通知，才能在你设定的开赛前时间提醒。通知仅由本机定时触发，不收集任何信息。"
                                        },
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
                                        onClick = { if (permPurpose == "result") stage = "main" else onDismiss() },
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
