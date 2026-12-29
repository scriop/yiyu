package com.yiyu.app.remind

import android.Manifest
import android.annotation.SuppressLint
import android.annotation.TargetApi
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.yiyu.app.AppForegroundTracker
import com.yiyu.app.MainActivity
import com.yiyu.app.R
import com.yiyu.app.data.SettingsStore
import com.yiyu.app.ui.components.LiquidToastBus
import com.yiyu.app.ui.liquidglass.AccentPresets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MatchReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == TradeAlertManager.ACTION_POLL) {
            handleTradePollAlarm(context)
            return
        }
        if (intent?.action == MatchResultReminderManager.ACTION_MATCH_RESULT_REMIND) {
            handleResultAlarm(context, intent)
            return
        }

        if (intent?.action == "com.yiyu.app.action.UPDATE_LIVE_REMIND") {
            context.getSharedPreferences("onefield_live_island", Context.MODE_PRIVATE).edit().clear().apply()
            return
        }

        if (intent?.action == MatchReminderManager.ACTION_DISMISS_LIVE_REMIND) {
            val id = intent.getIntExtra(MatchReminderManager.EXTRA_NOTIFY_ID, 0)
            runCatching { (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(id) }
            return
        }

        val store = SettingsStore(context.applicationContext)
        val reminderId = intent?.getStringExtra(MatchReminderManager.EXTRA_REMINDER_ID).orEmpty()
            .ifBlank { intent?.data?.lastPathSegment.orEmpty() }

        val stored = MatchReminderManager.storedItems(store).firstOrNull { it.id == reminderId }
        var routeJson = intent?.getStringExtra(MatchReminderManager.EXTRA_ROUTE_JSON).orEmpty()
        if (routeJson.isBlank()) routeJson = stored?.routeJson.orEmpty()
        val route = MatchReminderManager.decodeRoute(routeJson)

        val title = when {
            route != null -> "${route.homeName} vs ${route.awayName}"
            stored != null -> "${stored.homeName} vs ${stored.awayName}"
            else -> intent?.getStringExtra(MatchReminderManager.EXTRA_TITLE)?.takeIf { it.isNotBlank() } ?: "比赛开赛提醒"
        }
        val homeName = when {
            route != null -> route.homeName
            stored != null -> stored.homeName
            else -> title.substringBefore(" vs ").trim()
        }
        val awayName = when {
            route != null -> route.awayName
            stored != null -> stored.awayName
            else -> title.substringAfter(" vs ", "").trim()
        }
        val startTimeMs = route?.startTimeMs ?: stored?.startTimeMs ?: 0L
        val leagueLabel = route?.leagueName?.takeIf { it.isNotBlank() } ?: route?.leagueIntro.orEmpty()

        MatchReminderManager.ensureChannel(context)

        val notifyId = if (reminderId.isNotBlank()) MatchReminderManager.liveNotifyId(reminderId) else System.currentTimeMillis().toInt()
        val contentIntent = PendingIntent.getActivity(
            context,
            notifyId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                if (routeJson.isNotBlank()) {
                    putExtra(MatchReminderManager.EXTRA_ROUTE_JSON, routeJson)
                } else if (stored != null) {
                    val fallback = MatchReminderManager.encodeRoute(
                        com.yiyu.app.ui.navigation.MatchDetailRoute(
                            matchId = stored.id,
                            homeName = stored.homeName,
                            awayName = stored.awayName,
                            homeLogo = null,
                            awayLogo = null,
                            homeScore = null,
                            awayScore = null,
                            memberHomeId = "",
                            memberAwayId = "",
                            winnerMemberId = null,
                            status = "NOT_STARTED",
                            statusDesc = "未开始",
                            startTimeMs = stored.startTimeMs,
                            leagueIntro = "",
                            leagueName = "",
                            sportKind = "BASKETBALL",
                            liveStageText = null,
                            eventId = stored.id.takeIf { it.all(Char::isDigit) },
                            leaguePath = "basketball/nba",
                            preModelHomePct = null,
                            preModelAwayPct = null,
                        )
                    )
                    if (fallback.isNotBlank()) putExtra(MatchReminderManager.EXTRA_ROUTE_JSON, fallback)
                }
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val dismissPi = buildDismissPendingIntent(context, notifyId)

        val granted = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        val accentColorInt = AccentPresets.getOrNull(store.settings.value.accentIndex)?.hexLong?.toInt()
            ?: 0xFFF04444.toInt()

        if (granted) {
            if (AppForegroundTracker.isForeground) {
                val nowMs = System.currentTimeMillis()
                val content = LiveIslandLogic.buildReminderCardContent(homeName, awayName, leagueLabel, startTimeMs, nowMs)
                LiquidToastBus.show("${content.title} · ${content.contentText}")
                if (reminderId.isNotBlank()) {
                    runCatching { MatchReminderManager.removeStored(store, reminderId) }
                }
            } else {
                val appContext = context.applicationContext
                val homeLogoUrl = route?.homeLogo
                val awayLogoUrl = route?.awayLogo
                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        val largeIcon = runCatching {
                            NotificationBadgeBitmap.loadCompositeBadge(appContext, homeLogoUrl, awayLogoUrl)
                        }.getOrNull()
                        val nowMs = System.currentTimeMillis()
                        val timeoutMs = (startTimeMs + 15L * 60_000L - nowMs).coerceAtLeast(20L * 60_000L)
                        val content = LiveIslandLogic.buildReminderCardContent(homeName, awayName, leagueLabel, startTimeMs, nowMs)
                        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                        val notif = if (Build.VERSION.SDK_INT >= 36) {
                            buildPreIslandNotification(appContext, content, largeIcon, accentColorInt, timeoutMs, contentIntent, dismissPi)
                        } else {
                            buildLegacyNotification(appContext, content, largeIcon, accentColorInt, timeoutMs, contentIntent, dismissPi)
                        }
                        runCatching { nm.notify(notifyId, notif) }
                        if (reminderId.isNotBlank()) {
                            runCatching { MatchReminderManager.removeStored(store, reminderId) }
                        }
                    } finally {
                        runCatching { pendingResult.finish() }
                    }
                }
            }
        } else {
            runCatching {
                (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(notifyId)
            }
            if (reminderId.isNotBlank()) {
                runCatching { MatchReminderManager.removeStored(store, reminderId) }
            }
        }
    }

    private fun handleResultAlarm(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val appContext = context.applicationContext
                val repo = (appContext as com.yiyu.app.HuJrsApp).repository
                val store = repo.settingsStore
                val id = intent.getStringExtra(MatchReminderManager.EXTRA_REMINDER_ID).orEmpty()
                    .ifBlank { intent.data?.lastPathSegment.orEmpty() }
                if (id.isBlank()) return@launch
                val stored = MatchResultReminderManager.storedItems(store).firstOrNull { it.id == id } ?: return@launch
                val nowMs = System.currentTimeMillis()
                if (nowMs >= stored.expireAtMs) {
                    MatchResultReminderManager.removeStored(store, stored.id)
                    return@launch
                }
                val route = MatchReminderManager.decodeRoute(stored.routeJson)
                if (route == null) {
                    MatchResultReminderManager.removeStored(store, stored.id)
                    return@launch
                }

                var summaryHomeLines: List<Int>? = null
                var summaryAwayLines: List<Int>? = null
                var foundHome: Int? = null
                var foundAway: Int? = null
                var hLines: List<Int> = emptyList()
                var aLines: List<Int> = emptyList()

                val eid = route.eventId
                val lp = route.leaguePath
                if (eid != null && eid.isNotBlank() && eid.all { it.isDigit() } && lp != null && lp.isNotBlank()) {
                    val summary = runCatching {
                        repo.loadMatchSummary(eid, lp, matchCompleted = false, forceRefresh = true)
                    }.getOrNull()
                    if (summary != null) {
                        summaryHomeLines = summary.homeLinescores
                        summaryAwayLines = summary.awayLinescores
                        if (summary.isCompleted && summary.finalHomeScore != null && summary.finalAwayScore != null) {
                            foundHome = summary.finalHomeScore
                            foundAway = summary.finalAwayScore
                            hLines = summary.homeLinescores
                            aLines = summary.awayLinescores
                        }
                    }
                }

                if (foundHome == null || foundAway == null) {
                    val fallback = runCatching {
                        repo.findScheduledMatchForReminder(route.matchId, route.leaguePath)
                    }.getOrNull()
                    if (fallback != null && fallback.status == com.yiyu.app.data.MatchStatus.FINISHED) {
                        val fh = fallback.home.score
                        val fa = fallback.away.score
                        if (fh != null && fa != null) {
                            foundHome = fh
                            foundAway = fa
                            hLines = if (!summaryHomeLines.isNullOrEmpty()) summaryHomeLines else emptyList()
                            aLines = if (!summaryAwayLines.isNullOrEmpty()) summaryAwayLines else emptyList()
                        }
                    }
                }

                val h = foundHome
                val a = foundAway
                if (h == null || a == null) {
                    val next = MatchResultReminderLogic.nextCheckAtMs(System.currentTimeMillis(), stored.expireAtMs)
                    if (next != null) {
                        MatchResultReminderManager.schedule(context, store, stored.copy(triggerAtMs = next))
                    } else {
                        MatchResultReminderManager.removeStored(store, stored.id)
                    }
                    return@launch
                }

                MatchResultReminderManager.removeStored(store, stored.id)
                val content = MatchResultReminderLogic.buildContent(
                    homeName = stored.homeName.ifBlank { route.homeName },
                    awayName = stored.awayName.ifBlank { route.awayName },
                    leagueLabel = route.leagueName.ifBlank { route.leagueIntro },
                    homeScore = h,
                    awayScore = a,
                    homeLines = hLines,
                    awayLines = aLines,
                )

                if (AppForegroundTracker.isForeground) {
                    LiquidToastBus.show("${content.title} · 已完赛")
                    return@launch
                }

                val enabled = androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()
                val granted = Build.VERSION.SDK_INT < 33 ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                if (!enabled || !granted) return@launch

                MatchResultReminderManager.ensureChannel(context)
                val updatedRoute = route.copy(
                    status = com.yiyu.app.data.MatchStatus.FINISHED.name,
                    statusDesc = "已结束",
                    homeScore = h,
                    awayScore = a,
                    liveStageText = null,
                    homeLinescores = hLines,
                    awayLinescores = aLines,
                )
                val notifyId = stored.id.hashCode()
                val tapIntent = PendingIntent.getActivity(
                    context,
                    notifyId,
                    Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        putExtra(MatchReminderManager.EXTRA_ROUTE_JSON, MatchReminderManager.encodeRoute(updatedRoute))
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                val largeIcon = runCatching {
                    NotificationBadgeBitmap.loadCompositeBadge(appContext, route.homeLogo, route.awayLogo)
                }.getOrNull()
                val accentColorInt = AccentPresets.getOrNull(store.settings.value.accentIndex)?.hexLong?.toInt()
                    ?: 0xFFF04444.toInt()

                val builder = NotificationCompat.Builder(context, MatchResultReminderManager.CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_notification_small)
                    .setColor(accentColorInt)
                    .setContentTitle(content.title)
                    .setContentText(content.contentText)
                    .setSubText(content.subText)
                    .setShowWhen(false)
                    .setAutoCancel(true)
                    .setOnlyAlertOnce(true)
                    .setCategory(NotificationCompat.CATEGORY_REMINDER)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(content.bigText).setSummaryText(content.summaryText))
                    .setContentIntent(tapIntent)
                if (largeIcon != null) builder.setLargeIcon(largeIcon)
                runCatching {
                    (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(notifyId, builder.build())
                }
            } finally {
                runCatching { pendingResult.finish() }
            }
        }
    }

    private fun buildDismissPendingIntent(context: Context, notifyId: Int): PendingIntent {
        return PendingIntent.getBroadcast(
            context,
            notifyId xor 0x51F7,
            Intent(context, MatchReminderReceiver::class.java).apply {
                action = MatchReminderManager.ACTION_DISMISS_LIVE_REMIND
                putExtra(MatchReminderManager.EXTRA_NOTIFY_ID, notifyId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    @TargetApi(36)
    @SuppressLint("NewApi")
    private fun buildPreIslandNotification(
        context: Context,
        content: ReminderCardContent,
        largeIcon: Bitmap?,
        accentColorInt: Int,
        timeoutMs: Long,
        contentIntent: PendingIntent,
        dismissPi: PendingIntent,
    ): Notification {
        val builder = Notification.Builder(context, MatchReminderManager.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_small)
            .setColor(accentColorInt)
            .setContentTitle(content.title)
            .setContentText(content.contentText)
            .setSubText(content.subText)
            .setContentIntent(contentIntent)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setShowWhen(false)
            .setOnlyAlertOnce(true)
            .setOngoing(false)
            .setAutoCancel(true)
            .setRequestPromotedOngoing(true)
            .setShortCriticalText(content.chipText)
            .setStyle(Notification.BigTextStyle().bigText(content.bigText).setSummaryText(content.summaryText))
            .setTimeoutAfter(timeoutMs)
            .addAction(0, "关闭提醒", dismissPi)
        if (largeIcon != null) builder.setLargeIcon(largeIcon)
        return builder.build()
    }

    private fun buildLegacyNotification(
        context: Context,
        content: ReminderCardContent,
        largeIcon: Bitmap?,
        accentColorInt: Int,
        timeoutMs: Long,
        contentIntent: PendingIntent,
        dismissPi: PendingIntent,
    ): Notification {
        val builder = NotificationCompat.Builder(context, MatchReminderManager.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_small)
            .setColor(accentColorInt)
            .setContentTitle(content.title)
            .setContentText(content.contentText)
            .setSubText(content.subText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content.bigText).setSummaryText(content.summaryText))
            .setShowWhen(false)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setTimeoutAfter(timeoutMs)
            .setContentIntent(contentIntent)
            .addAction(0, "关闭提醒", dismissPi)
        if (largeIcon != null) builder.setLargeIcon(largeIcon)
        return builder.build()
    }

    private fun handleTradePollAlarm(context: Context) {
        val pendingResult = goAsync()
        TradeAlertManager.onPollAlarm(context, pendingResult)
    }
}
