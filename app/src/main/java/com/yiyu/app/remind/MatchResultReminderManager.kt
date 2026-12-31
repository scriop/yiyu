package com.yiyu.app.remind

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.yiyu.app.data.SettingsStore

object MatchResultReminderManager {
    const val ACTION_MATCH_RESULT_REMIND = "com.yiyu.app.action.MATCH_RESULT_REMIND"
    const val CHANNEL_ID = "match_result"

    fun storedItems(store: SettingsStore): List<MatchResultReminderItem> =
        MatchResultReminderLogic.decodeItems(store.settings.value.matchResultRemindersJson)

    fun activeItems(store: SettingsStore, nowMs: Long = System.currentTimeMillis()): List<MatchResultReminderItem> {
        val all = storedItems(store)
        val active = MatchResultReminderLogic.activeResultReminders(all, nowMs)
        if (active.size != all.size) {
            runCatching { store.setMatchResultRemindersJson(if (active.isEmpty()) "" else MatchResultReminderLogic.encodeItems(active)) }
        }
        return active
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                    nm.createNotificationChannel(
                        NotificationChannel(CHANNEL_ID, "完赛比分", NotificationManager.IMPORTANCE_HIGH),
                    )
                }
            }
        }
    }

    private fun buildBroadcastIntent(context: Context, id: String): Intent =
        Intent(context, MatchReminderReceiver::class.java).apply {
            action = ACTION_MATCH_RESULT_REMIND
            data = Uri.parse("onefield://remind_result/" + Uri.encode(id))
        }

    private fun buildPendingIntent(context: Context, item: MatchResultReminderItem): PendingIntent {
        val intent = buildBroadcastIntent(context, item.id).apply {
            putExtra(MatchReminderManager.EXTRA_REMINDER_ID, item.id)
            putExtra(MatchReminderManager.EXTRA_ROUTE_JSON, item.routeJson)
        }
        return PendingIntent.getBroadcast(
            context,
            item.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return runCatching {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.canScheduleExactAlarms()
        }.getOrDefault(false)
    }

    fun schedule(context: Context, store: SettingsStore, item: MatchResultReminderItem): Boolean {
        if (item.id.isBlank() || item.triggerAtMs <= 0L) return false
        ensureChannel(context)
        val ok = runCatching {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pi = buildPendingIntent(context, item)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, item.triggerAtMs, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, item.triggerAtMs, pi)
            }
            true
        }.getOrDefault(false)
        if (ok) {
            val merged = storedItems(store).filterNot { it.id == item.id } + item
            store.setMatchResultRemindersJson(MatchResultReminderLogic.encodeItems(merged.sortedBy { it.triggerAtMs }))
        }
        return ok
    }

    fun cancel(context: Context, store: SettingsStore, id: String) {
        if (id.isBlank()) return
        runCatching {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pi = PendingIntent.getBroadcast(
                context,
                id.hashCode(),
                buildBroadcastIntent(context, id),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            am.cancel(pi)
            pi.cancel()
        }
        removeStored(store, id)
        dismissDisplayed(context, id)
    }

    fun removeStored(store: SettingsStore, id: String) {
        if (id.isBlank()) return
        val rest = storedItems(store).filterNot { it.id == id }
        store.setMatchResultRemindersJson(if (rest.isEmpty()) "" else MatchResultReminderLogic.encodeItems(rest))
    }

    fun dismissDisplayed(context: Context, id: String) {
        if (id.isBlank()) return
        runCatching {
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(id.hashCode())
        }
    }

    fun rescheduleAllOnAppStart(context: Context, store: SettingsStore) {
        val now = System.currentTimeMillis()
        val active = MatchResultReminderLogic.activeResultReminders(storedItems(store), now)
        store.setMatchResultRemindersJson(if (active.isEmpty()) "" else MatchResultReminderLogic.encodeItems(active))
        active.forEachIndexed { index, item ->
            val trig = MatchResultReminderLogic.startupTriggerAtMs(item, now, index)
            if (trig != null) {
                schedule(context, store, item.copy(triggerAtMs = trig))
            } else {
                removeStored(store, item.id)
            }
        }
    }
}
