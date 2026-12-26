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
import com.yiyu.app.ui.navigation.MatchDetailRoute
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class MatchReminderItem(
    val id: String = "",
    val homeName: String = "",
    val awayName: String = "",
    val startTimeMs: Long = 0L,
    val leadMinutes: Int = 15,
    val triggerAtMs: Long = 0L,
    val routeJson: String = "",
)

object MatchReminderManager {
    const val ACTION_MATCH_REMIND = "com.yiyu.app.action.MATCH_REMIND"
    const val CHANNEL_ID = "match_reminder"
    const val EXTRA_REMINDER_ID = "reminder_id"
    const val EXTRA_ROUTE_JSON = "open_match_route_json"
    const val EXTRA_TITLE = "remind_title"
    const val EXTRA_LEAD_MINUTES = "remind_lead_minutes"
    const val ACTION_DISMISS_LIVE_REMIND = "com.yiyu.app.action.DISMISS_LIVE_REMIND"
    const val EXTRA_NOTIFY_ID = "notify_id"

    private val reminderJson = Json { ignoreUnknownKeys = true }
    val routeJsonFormat: Json = Json { ignoreUnknownKeys = true }

    fun triggerAtMs(startTimeMs: Long, leadMinutes: Int, nowMs: Long): Long? {
        if (startTimeMs <= nowMs) return null
        val ideal = startTimeMs - leadMinutes * 60_000L
        return if (ideal <= nowMs) nowMs else ideal
    }

    fun isImmediateTrigger(startTimeMs: Long, leadMinutes: Int, nowMs: Long): Boolean {
        if (startTimeMs <= nowMs) return false
        return startTimeMs - leadMinutes * 60_000L <= nowMs
    }

    fun activeReminders(items: List<MatchReminderItem>, nowMs: Long): List<MatchReminderItem> =
        items.filter { it.id.isNotBlank() && it.startTimeMs > nowMs }.sortedBy { it.startTimeMs }

    fun reminderIdOf(route: MatchDetailRoute): String =
        route.eventId?.takeIf { it.isNotBlank() } ?: "${route.startTimeMs}_${route.homeName}"

    fun liveNotifyId(reminderId: String): Int = reminderId.hashCode()

    fun dismissDisplayed(context: Context, reminderId: String) {
        if (reminderId.isBlank()) return
        runCatching {
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(liveNotifyId(reminderId))
        }
    }

    fun encodeReminders(items: List<MatchReminderItem>): String =
        runCatching { reminderJson.encodeToString(items) }.getOrDefault("[]")

    fun decodeReminders(raw: String?): List<MatchReminderItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { reminderJson.decodeFromString<List<MatchReminderItem>>(raw) }.getOrDefault(emptyList())
    }

    fun encodeRoute(route: MatchDetailRoute): String =
        runCatching { routeJsonFormat.encodeToString(MatchDetailRoute.serializer(), route) }.getOrDefault("")

    fun decodeRoute(raw: String?): MatchDetailRoute? {
        if (raw.isNullOrBlank()) return null
        return runCatching { routeJsonFormat.decodeFromString(MatchDetailRoute.serializer(), raw) }.getOrNull()
    }

    fun storedItems(store: SettingsStore): List<MatchReminderItem> =
        decodeReminders(store.settings.value.matchRemindersJson)

    fun activeItems(store: SettingsStore, nowMs: Long = System.currentTimeMillis()): List<MatchReminderItem> {
        val all = storedItems(store)
        val active = activeReminders(all, nowMs)
        if (active.size != all.size) {
            runCatching { store.setMatchRemindersJson(encodeReminders(active)) }
        }
        return active
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                    nm.createNotificationChannel(
                        NotificationChannel(CHANNEL_ID, "开赛提醒", NotificationManager.IMPORTANCE_HIGH)
                    )
                }
            }
        }
    }

    private fun buildBroadcastIntent(context: Context, id: String): Intent =
        Intent(context, MatchReminderReceiver::class.java).apply {
            action = ACTION_MATCH_REMIND
            data = Uri.parse("onefield://remind/$id")
        }

    private fun buildPendingIntent(context: Context, item: MatchReminderItem): PendingIntent {
        val intent = buildBroadcastIntent(context, item.id).apply {
            putExtra(EXTRA_REMINDER_ID, item.id)
            putExtra(EXTRA_TITLE, "${item.homeName} vs ${item.awayName}")
            putExtra(EXTRA_ROUTE_JSON, item.routeJson)
            putExtra(EXTRA_LEAD_MINUTES, item.leadMinutes)
        }
        return PendingIntent.getBroadcast(
            context,
            item.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun schedule(context: Context, store: SettingsStore, item: MatchReminderItem): Boolean {
        if (item.id.isBlank()) return false
        val now = System.currentTimeMillis()
        val trigger = triggerAtMs(item.startTimeMs, item.leadMinutes, now) ?: return false
        val resolved = item.copy(triggerAtMs = trigger)
        ensureChannel(context)
        val ok = runCatching {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.setWindow(AlarmManager.RTC_WAKEUP, resolved.triggerAtMs, 60_000L, buildPendingIntent(context, resolved))
            true
        }.getOrDefault(false)
        if (ok) {
            val merged = storedItems(store).filterNot { it.id == resolved.id } + resolved
            store.setMatchRemindersJson(encodeReminders(merged.sortedBy { it.startTimeMs }))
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
    }

    fun removeStored(store: SettingsStore, id: String) {
        if (id.isBlank()) return
        val rest = storedItems(store).filterNot { it.id == id }
        store.setMatchRemindersJson(if (rest.isEmpty()) "" else encodeReminders(rest))
    }

    fun rescheduleAllOnAppStart(context: Context, store: SettingsStore) {
        val now = System.currentTimeMillis()
        val active = activeReminders(storedItems(store), now)
        store.setMatchRemindersJson(if (active.isEmpty()) "" else encodeReminders(active))
        active.forEach { item -> schedule(context, store, item) }
    }
}
