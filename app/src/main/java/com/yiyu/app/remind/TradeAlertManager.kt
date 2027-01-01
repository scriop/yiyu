package com.yiyu.app.remind

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.yiyu.app.HuJrsApp
import com.yiyu.app.MainActivity
import com.yiyu.app.R
import com.yiyu.app.data.AppSettings
import com.yiyu.app.data.SettingsStore
import com.yiyu.app.data.ShamsAlertLogic
import com.yiyu.app.data.ShamsPendingItem
import com.yiyu.app.data.TradeHubEntry
import com.yiyu.app.data.TradeHubLogic
import com.yiyu.app.ui.liquidglass.AccentPresets
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withTimeoutOrNull

object TradeAlertManager {
    const val ACTION_POLL = "com.yiyu.app.action.TRADE_ALERT_POLL"
    const val CHANNEL_ID = "trade_alert"
    const val SHAMS_CHANNEL_ID = "shams_alert"
    const val EXTRA_OPEN_TRADE_TAB = "open_trade_hub_tab"

    private const val REQ_CODE = 88120
    private const val MERGED_NOTIFY_ID = 0x7A17
    private const val MERGED_REQ_CODE = 0x7A18
    private const val SHAMS_NOTIFY_ID = 0x5A17
    private const val SHAMS_REQ_CODE = 0x5A18

    private val checkMutex = Mutex()

    private fun pollIntent(context: Context): Intent =
        Intent(context, MatchReminderReceiver::class.java).apply {
            action = ACTION_POLL
            data = Uri.parse("onefield://trade_alert_poll")
        }

    private fun pollPi(context: Context, createFlag: Int): PendingIntent? =
        PendingIntent.getBroadcast(context, REQ_CODE, pollIntent(context), createFlag)

    private fun buildPollPi(context: Context): PendingIntent =
        pollPi(context, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            ?: throw IllegalStateException("trade poll pending intent unavailable")

    fun hasScheduled(context: Context): Boolean = runCatching {
        pollPi(context, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE) != null
    }.getOrDefault(false)

    fun scheduleNext(context: Context, atMs: Long) {
        runCatching {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                atMs.coerceAtLeast(System.currentTimeMillis() + 10_000L),
                buildPollPi(context),
            )
        }
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                    nm.createNotificationChannel(
                        NotificationChannel(CHANNEL_ID, "交易达成", NotificationManager.IMPORTANCE_HIGH),
                    )
                }
                if (nm.getNotificationChannel(SHAMS_CHANNEL_ID) == null) {
                    nm.createNotificationChannel(
                        NotificationChannel(SHAMS_CHANNEL_ID, "Shams 爆料", NotificationManager.IMPORTANCE_DEFAULT),
                    )
                }
            }
        }
    }

    private fun anyAlertEnabled(s: AppSettings): Boolean = s.tradeAlertEnabled || s.shamsAlertEnabled

    private fun syncSharedAlarm(context: Context) {
        val store = (context.applicationContext as HuJrsApp).repository.settingsStore
        if (anyAlertEnabled(store.settings.value)) {
            if (!hasScheduled(context)) {
                scheduleNext(context, System.currentTimeMillis() + TradeAlertLogic.POLL_INTERVAL_MS)
            }
        } else {
            runCatching {
                val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                am.cancel(buildPollPi(context))
                buildPollPi(context).cancel()
            }
        }
    }

    fun cancel(context: Context, store: SettingsStore) {
        store.setTradeAlertEnabled(false)
        syncSharedAlarm(context)
    }

    private fun canNotifyNow(context: Context): Boolean {
        val enabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        val perm = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return enabled && perm
    }

    suspend fun checkNow(
        context: Context,
        isBaselineIfEmpty: Boolean,
        forceEnableCheck: Boolean,
    ): Boolean {
        if (!checkMutex.tryLock()) return false
        try {
            val appContext = context.applicationContext
            val repo = (appContext as HuJrsApp).repository
            val store = repo.settingsStore
            if (!forceEnableCheck && !anyAlertEnabled(store.settings.value)) return false

            val pair = withTimeoutOrNull(22_000L) {
                coroutineScope {
                    val txDeferred = async {
                        try {
                            repo.loadNbaTransactions(forceRefresh = true).getOrNull()
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (e: Exception) {
                            null
                        }
                    }
                    val shDeferred = async {
                        try {
                            repo.loadShamsShortstops(forceRefresh = true).getOrNull()
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (e: Exception) {
                            null
                        }
                    }
                    txDeferred.await() to shDeferred.await()
                }
            } ?: return false
            val (txList, shList) = pair
            if (txList == null && shList == null) return false
            val mergedPair = TradeHubLogic.mergeTradeSources(txList ?: emptyList(), shList ?: emptyList()) { en ->
                runCatching { repo.playerCnFor(en) }.getOrNull()
            }
            val list = mergedPair.first
            val shamsList = mergedPair.second
            val now = System.currentTimeMillis()
            val seenBefore = TradeAlertLogic.decodeSeen(store.settings.value.tradeAlertSeenJson)
            val isBaseline = isBaselineIfEmpty && seenBefore.isEmpty()
            val (toNotify, nextSeen) = TradeAlertLogic.computeNewTrades(list, seenBefore, now, isBaseline)

            store.setTradeAlertSeenJson(TradeAlertLogic.encodeSeen(nextSeen))
            if (store.settings.value.tradeAlertEnabled) {
                dispatchNotifications(appContext, store, toNotify)
            }

            if (store.settings.value.shamsAlertEnabled) {
                val shSeen = TradeAlertLogic.decodeSeen(store.settings.value.shamsAlertSeenJson)
                val pendingNow = ShamsAlertLogic.decodePending(store.settings.value.shamsAlertPendingJson)
                val quietNow = ShamsAlertLogic.isQuietNow(
                    now,
                    store.settings.value.shamsQuietEnabled,
                    store.settings.value.shamsQuietStartMin,
                    store.settings.value.shamsQuietEndMin,
                )
                val res = ShamsAlertLogic.computeShamsUpdate(shamsList, shSeen, pendingNow, now, quietNow)
                store.setShamsAlertSeenJson(TradeAlertLogic.encodeSeen(res.nextSeenIds))
                store.setShamsAlertPendingJson(ShamsAlertLogic.encodePending(res.nextPending))
                if (res.toDeliver.isNotEmpty() && canNotifyNow(appContext)) {
                    dispatchShamsNotifications(appContext, store, res.toDeliver)
                }
            }

            store.setTradeAlertLastCheckMs(now)
            return true
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            return false
        } finally {
            checkMutex.unlock()
        }
    }

    private fun sumShortA(entry: TradeHubEntry): String {
        if (entry.teamAGets.isEmpty()) return ""
        return entry.teamAGets.take(2).joinToString("、") + if (entry.teamAGets.size > 2) "等" else ""
    }

    private fun buildOpenPendingIntent(context: Context, requestCode: Int): PendingIntent =
        PendingIntent.getActivity(
            context,
            requestCode,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_OPEN_TRADE_TAB, 1)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun baseBuilder(context: Context, accentColorInt: Int, contentIntent: PendingIntent): NotificationCompat.Builder =
        NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_small)
            .setColor(accentColorInt)
            .setContentIntent(contentIntent)
            .setShowWhen(false)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_HIGH)

    private suspend fun loadBadge(context: Context, entry: TradeHubEntry): android.graphics.Bitmap? = try {
        NotificationBadgeBitmap.loadCompositeBadge(context, entry.teamALogo, entry.teamBLogo)
    } catch (ce: CancellationException) {
        throw ce
    } catch (_: Exception) {
        null
    }

    private suspend fun dispatchNotifications(
        context: Context,
        store: SettingsStore,
        toNotify: List<TradeHubEntry>,
    ) {
        if (toNotify.isEmpty()) return
        if (!canNotifyNow(context)) return
        ensureChannel(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val accentColorInt = AccentPresets.getOrNull(store.settings.value.accentIndex)?.hexLong?.toInt()
            ?: 0xFFF04444.toInt()

        if (toNotify.size <= 3) {
            for (it in toNotify) {
                val notifyId = it.id.hashCode()
                val contentIntent = buildOpenPendingIntent(context, notifyId)
                val sumA = sumShortA(it)
                val contentText = if (it.teamBGets.isNotEmpty() && sumA.isNotBlank()) {
                    "${it.teamACn}得到$sumA"
                } else {
                    it.rawText.take(40)
                }
                val bigText = if (it.teamBGets.isNotEmpty()) {
                    "${it.teamACn}得到：${it.teamAGets.joinToString("、")}\n${it.teamBCn}得到：${it.teamBGets.joinToString("、")}"
                } else {
                    it.rawText
                }
                val builder = baseBuilder(context, accentColorInt, contentIntent)
                    .setContentTitle("交易达成 · ${it.teamACn} ⇄ ${it.teamBCn}")
                    .setContentText(contentText)
                    .setSubText("NBA交易")
                    .setStyle(NotificationCompat.BigTextStyle().bigText(bigText).setSummaryText("点击查看交易详情"))
                val badge = loadBadge(context, it)
                if (badge != null) builder.setLargeIcon(badge)
                runCatching { nm.notify(notifyId, builder.build()) }
            }
        } else {
            val newest = toNotify.sortedByDescending { it.timeMs }
            val lines = newest.take(3).mapIndexed { idx, e ->
                val brief = (if (e.teamAGets.isNotEmpty()) e.teamAGets.take(2).joinToString("、") else e.rawText).take(22)
                "${idx + 1}. ${e.teamACn} ⇄ ${e.teamBCn} · $brief"
            }.joinToString("\n")
            val first = newest.first()
            val firstSum = sumShortA(first)
            val contentText = if (first.teamBGets.isNotEmpty() && firstSum.isNotBlank()) {
                "${first.teamACn}得到$firstSum"
            } else {
                first.rawText.take(40)
            }
            val contentIntent = buildOpenPendingIntent(context, MERGED_REQ_CODE)
            val builder = baseBuilder(context, accentColorInt, contentIntent)
                .setContentTitle("刚刚达成 ${toNotify.size} 笔 NBA 交易")
                .setContentText(contentText)
                .setSubText("NBA交易")
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText(lines)
                        .setSummaryText("等 ${toNotify.size} 笔 · 点击查看全部交易达成"),
                )
            val badge = loadBadge(context, first)
            if (badge != null) builder.setLargeIcon(badge)
            runCatching { nm.notify(MERGED_NOTIFY_ID, builder.build()) }
        }
    }

    private fun dispatchShamsNotifications(
        context: Context,
        store: SettingsStore,
        list: List<ShamsPendingItem>,
    ) {
        if (list.isEmpty()) return
        ensureChannel(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val accentColorInt = AccentPresets.getOrNull(store.settings.value.accentIndex)?.hexLong?.toInt()
            ?: 0xFFF04444.toInt()
        val contentIntent = PendingIntent.getActivity(
            context,
            SHAMS_REQ_CODE,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_OPEN_TRADE_TAB, 2)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val first = list.first()
        val title: String
        val contentText: String
        val bigText: String
        if (list.size == 1) {
            title = "Shams 爆料"
            contentText = first.titleCn
            bigText = first.raw
        } else {
            title = "Shams 爆料摘要 · ${list.size} 条"
            contentText = list.take(2).joinToString("、") { it.titleCn }
            val lines = list.take(4).joinToString("\n") { "${it.titleCn}：${it.raw.take(90)}" }
            bigText = lines + "\n点击查看全部 Shams 爆料"
        }
        val builder = NotificationCompat.Builder(context, SHAMS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_small)
            .setColor(accentColorInt)
            .setContentIntent(contentIntent)
            .setShowWhen(false)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SOCIAL)
            .setContentTitle(title)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
        runCatching { nm.notify(SHAMS_NOTIFY_ID, builder.build()) }
    }

    suspend fun enableTradeAlert(context: Context) {
        val appContext = context.applicationContext
        val store = (appContext as HuJrsApp).repository.settingsStore
        store.setTradeAlertEnabled(true)
        ensureChannel(appContext)
        checkNow(appContext, isBaselineIfEmpty = true, forceEnableCheck = true)
        scheduleNext(appContext, System.currentTimeMillis() + TradeAlertLogic.POLL_INTERVAL_MS)
    }

    fun disableTradeAlert(context: Context) {
        val appContext = context.applicationContext
        val store = (appContext as HuJrsApp).repository.settingsStore
        cancel(appContext, store)
    }

    suspend fun enableShamsAlert(context: Context) {
        val appContext = context.applicationContext
        val store = (appContext as HuJrsApp).repository.settingsStore
        store.setShamsAlertEnabled(true)
        ensureChannel(appContext)
        checkNow(appContext, isBaselineIfEmpty = true, forceEnableCheck = true)
        scheduleNext(appContext, System.currentTimeMillis() + TradeAlertLogic.POLL_INTERVAL_MS)
    }

    fun disableShamsAlert(context: Context) {
        val appContext = context.applicationContext
        val store = (appContext as HuJrsApp).repository.settingsStore
        store.setShamsAlertEnabled(false)
        store.setShamsAlertPendingJson("")
        runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(SHAMS_NOTIFY_ID)
        }
        syncSharedAlarm(context)
    }

    fun onPollAlarm(context: Context, pendingResult: BroadcastReceiver.PendingResult) {
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            val store = (appContext as HuJrsApp).repository.settingsStore
            try {
                if (store.settings.value.tradeAlertEnabled || store.settings.value.shamsAlertEnabled) {
                    checkNow(appContext, isBaselineIfEmpty = false, forceEnableCheck = false)
                }
            } finally {
                runCatching {
                    if (store.settings.value.tradeAlertEnabled || store.settings.value.shamsAlertEnabled) {
                        scheduleNext(appContext, System.currentTimeMillis() + TradeAlertLogic.POLL_INTERVAL_MS)
                    }
                }
                pendingResult.finish()
            }
        }
    }

    fun ensureScheduledOnAppStart(context: Context, store: SettingsStore) {
        if ((store.settings.value.tradeAlertEnabled || store.settings.value.shamsAlertEnabled) && !hasScheduled(context)) {
            scheduleNext(context, System.currentTimeMillis() + TradeAlertLogic.POLL_INTERVAL_MS)
        }
    }
}
