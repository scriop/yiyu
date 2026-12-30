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
import com.yiyu.app.data.AppRepository
import com.yiyu.app.data.MatchStatus
import com.yiyu.app.data.SettingsStore
import com.yiyu.app.ui.components.LiquidToastBus
import com.yiyu.app.ui.liquidglass.AccentPresets
import com.yiyu.app.ui.navigation.MatchDetailRoute
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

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
        var storeRef: SettingsStore? = null
        var idRef: String = ""
        var terminalHandled = false
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val appContext = context.applicationContext
                val repo = (appContext as com.yiyu.app.HuJrsApp).repository
                val store = repo.settingsStore
                storeRef = store
                val id = intent.getStringExtra(MatchReminderManager.EXTRA_REMINDER_ID).orEmpty()
                    .ifBlank { intent.data?.lastPathSegment.orEmpty() }
                idRef = id
                if (id.isBlank()) {
                    terminalHandled = true
                    return@launch
                }
                val stored = MatchResultReminderManager.storedItems(store).firstOrNull { it.id == id }
                if (stored == null) {
                    terminalHandled = true
                    return@launch
                }
                val nowMs = System.currentTimeMillis()
                val route = MatchReminderManager.decodeRoute(stored.routeJson)
                if (nowMs >= stored.expireAtMs || route == null) {
                    MatchResultReminderManager.removeStored(store, stored.id)
                    terminalHandled = true
                    return@launch
                }

                val snap = try {
                    withTimeoutOrNull(14_000L) {
                        queryResultReminderScore(repo, route)
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (e: Exception) {
                    null
                }

                if (snap != null) {
                    if (MatchResultReminderManager.storedItems(store).none { it.id == stored.id }) {
                        terminalHandled = true
                        return@launch
                    }
                    MatchResultReminderManager.removeStored(store, stored.id)
                    val content = MatchResultReminderLogic.buildContent(
                        homeName = stored.homeName.ifBlank { route.homeName },
                        awayName = stored.awayName.ifBlank { route.awayName },
                        leagueLabel = route.leagueName.ifBlank { route.leagueIntro },
                        homeScore = snap.home,
                        awayScore = snap.away,
                        homeLines = snap.homeLines,
                        awayLines = snap.awayLines,
                    )
                    val enabled = androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()
                    val granted = Build.VERSION.SDK_INT < 33 ||
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                    if (enabled && granted) {
                        MatchResultReminderManager.ensureChannel(context)
                        val updatedRoute = route.copy(
                            status = MatchStatus.FINISHED.name,
                            statusDesc = "已结束",
                            homeScore = snap.home,
                            awayScore = snap.away,
                            liveStageText = null,
                            homeLinescores = snap.homeLines,
                            awayLinescores = snap.awayLines,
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
                    }
                    terminalHandled = true
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                // fall through to finally fallback reschedule
            } finally {
                if (!terminalHandled) {
                    val s = storeRef
                    if (s != null && idRef.isNotBlank()) {
                        runCatching { rescheduleResultNextIfStillStored(context.applicationContext, s, idRef) }
                    }
                }
                runCatching { pendingResult.finish() }
            }
        }
    }

    private suspend fun queryResultReminderScore(repo: AppRepository, route: MatchDetailRoute): MatchResultReminderLogic.ResultScoreSnapshot? {
        if (route.isNba || route.leaguePath == "basketball/nba") {
            val merged = coroutineScope {
                val deferred = listOf(0, -1, 1).map { off ->
                    async {
                        try {
                            repo.loadNbaScoreboardEventsForResultCheck(MatchResultReminderLogic.etDateKeyOf(route.startTimeMs, off))
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (e: Exception) {
                            emptyList()
                        }
                    }
                }
                deferred.map { it.await() }.flatten().distinctBy { it.eventId }
            }
            return MatchResultReminderLogic.findFinishedNbaScore(
                merged,
                route.eventId,
                route.startTimeMs,
                route.homeName,
                route.awayName,
            )
        }
        val m = try {
            repo.findScheduledMatchForReminder(route.matchId, route.leaguePath)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            null
        }
        if (m == null || m.status != MatchStatus.FINISHED) return null
        val hs = m.home.score
        val ascore = m.away.score
        if (hs != null && ascore != null) {
            return MatchResultReminderLogic.ResultScoreSnapshot(hs, ascore, m.homeLinescores, m.awayLinescores)
        }
        return null
    }

    private fun rescheduleResultNextIfStillStored(context: Context, store: SettingsStore, id: String) {
        val cur = MatchResultReminderManager.storedItems(store).firstOrNull { it.id == id } ?: return
        val next = MatchResultReminderLogic.nextCheckAtMs(System.currentTimeMillis(), cur.expireAtMs)
        if (next != null) {
            MatchResultReminderManager.schedule(context, store, cur.copy(triggerAtMs = next))
        } else {
            MatchResultReminderManager.removeStored(store, id)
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
