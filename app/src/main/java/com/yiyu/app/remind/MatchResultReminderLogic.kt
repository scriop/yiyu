package com.yiyu.app.remind

import com.yiyu.app.data.EspnEvent
import com.yiyu.app.data.EspnMatchMapping
import com.yiyu.app.data.MatchStatus
import com.yiyu.app.data.TeamDirectory
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class MatchResultReminderItem(
    val id: String = "",
    val homeName: String = "",
    val awayName: String = "",
    val startTimeMs: Long = 0L,
    val triggerAtMs: Long = 0L,
    val expireAtMs: Long = 0L,
    val routeJson: String = "",
)

data class ResultNotifyContent(
    val title: String,
    val subText: String,
    val contentText: String,
    val bigText: String,
    val summaryText: String,
)

object MatchResultReminderLogic {
    const val RESULT_EXPIRE_WINDOW_MS: Long = 8 * 3_600_000L
    const val RESULT_RETRY_INTERVAL_MS: Long = 5 * 60_000L

    data class ResultScoreSnapshot(
        val home: Int,
        val away: Int,
        val homeLines: List<Int>,
        val awayLines: List<Int>,
    )

    private val json = Json { ignoreUnknownKeys = true }

    fun resultIdOf(baseId: String): String = "res_$baseId"

    fun durationMsOf(isBasketball: Boolean): Long = if (isBasketball) 7_200_000L else 7_200_000L

    fun initialTriggerAtMs(startTimeMs: Long, nowMs: Long, isBasketball: Boolean): Long? {
        if (startTimeMs <= 0L || nowMs >= startTimeMs + RESULT_EXPIRE_WINDOW_MS) return null
        return minOf(maxOf(startTimeMs + durationMsOf(isBasketball), nowMs + 10_000L), startTimeMs + RESULT_EXPIRE_WINDOW_MS)
    }

    fun nextCheckAtMs(nowMs: Long, expireAtMs: Long): Long? {
        if (nowMs >= expireAtMs) return null
        return minOf(nowMs + RESULT_RETRY_INTERVAL_MS, expireAtMs)
    }

    fun startupTriggerAtMs(item: MatchResultReminderItem, nowMs: Long, staggerIndex: Int = 0): Long? {
        if (nowMs >= item.expireAtMs) return null
        val expectedEnd = item.startTimeMs + durationMsOf(true)
        val overdue = nowMs >= expectedEnd + 10 * 60_000L
        if (item.triggerAtMs <= nowMs || overdue) {
            return minOf(nowMs + 20_000L + staggerIndex.coerceAtLeast(0) * 10_000L, item.expireAtMs)
        }
        return item.triggerAtMs
    }

    fun etDateKeyOf(startTimeMs: Long, offsetDays: Int = 0): String {
        val tz = TimeZone.getTimeZone("America/New_York")
        val cal = Calendar.getInstance(tz, Locale.US)
        cal.timeInMillis = startTimeMs
        cal.add(Calendar.DAY_OF_MONTH, offsetDays)
        return SimpleDateFormat("yyyyMMdd", Locale.US).apply { timeZone = tz }.format(cal.time)
    }

    fun findFinishedNbaScore(
        events: List<EspnEvent>,
        routeEventId: String?,
        startTimeMs: Long,
        homeName: String,
        awayName: String,
    ): ResultScoreSnapshot? {
        val done = events.filter {
            EspnMatchMapping.toStatus(it.statusName, it.statusState) == MatchStatus.FINISHED &&
                it.homeScore != null && it.awayScore != null
        }
        val hk = TeamDirectory.keyForInLeague("basketball/nba", homeName)
        val ak = TeamDirectory.keyForInLeague("basketball/nba", awayName)
        val byId = if (!routeEventId.isNullOrBlank() && routeEventId.all { it.isDigit() }) {
            done.firstOrNull { it.eventId == routeEventId }
        } else null
        val byMatch = if (byId != null) null else if (hk != null && ak != null) {
            done.filter {
                kotlin.math.abs(it.startTimeMs - startTimeMs) <= 3 * 3600_000L &&
                    ((it.homeKey == hk && it.awayKey == ak) || (it.homeKey == ak && it.awayKey == hk))
            }.minByOrNull { kotlin.math.abs(it.startTimeMs - startTimeMs) }
        } else {
            done.filter { kotlin.math.abs(it.startTimeMs - startTimeMs) <= 30 * 60_000L }
                .minByOrNull { kotlin.math.abs(it.startTimeMs - startTimeMs) }
        }
        val hit = byId ?: byMatch ?: return null
        val sameOrientation = if (hk != null) hit.homeKey == hk else true
        val home = if (sameOrientation) hit.homeScore!! else hit.awayScore!!
        val away = if (sameOrientation) hit.awayScore!! else hit.homeScore!!
        val homeLines = if (sameOrientation) hit.homeLinescores else hit.awayLinescores
        val awayLines = if (sameOrientation) hit.awayLinescores else hit.homeLinescores
        return ResultScoreSnapshot(home = home, away = away, homeLines = homeLines, awayLines = awayLines)
    }

    fun activeResultReminders(items: List<MatchResultReminderItem>, nowMs: Long): List<MatchResultReminderItem> =
        items.filter { it.id.startsWith("res_") && it.id.isNotBlank() && it.expireAtMs > nowMs }.sortedBy { it.triggerAtMs }

    fun selectForegroundCheckItems(
        items: List<MatchResultReminderItem>,
        nowMs: Long,
        manual: Boolean,
        maxCount: Int = 5,
    ): List<MatchResultReminderItem> {
        return items
            .filter { it.id.startsWith("res_") && it.id.isNotBlank() && it.expireAtMs > nowMs }
            .filter { manual || it.triggerAtMs <= nowMs + 5_000L || nowMs >= it.startTimeMs + durationMsOf(true) }
            .sortedBy { it.startTimeMs }
            .take(maxCount.coerceAtLeast(1))
    }

    fun buildContent(
        homeName: String,
        awayName: String,
        leagueLabel: String,
        homeScore: Int,
        awayScore: Int,
        homeLines: List<Int>,
        awayLines: List<Int>,
    ): ResultNotifyContent {
        val hn = homeName.trim()
        val an = awayName.trim()
        val title = if (hn.isBlank() && an.isBlank()) "比赛已结束" else "$hn $homeScore - $awayScore $an"
        val subText = leagueLabel.trim().ifBlank { "完赛比分" }
        val bigText = if (homeLines.isNotEmpty() && homeLines.size == awayLines.size) {
            "$hn（主）：${homeLines.joinToString(" / ")}\n$an（客）：${awayLines.joinToString(" / ")}"
        } else {
            "比赛已结束，点击查看全场技术统计与文字直播"
        }
        return ResultNotifyContent(
            title = title,
            subText = subText,
            contentText = "已完赛 · 点击查看技术统计",
            bigText = bigText,
            summaryText = "点击查看技术统计与文字直播",
        )
    }

    fun encodeItems(items: List<MatchResultReminderItem>): String =
        runCatching { json.encodeToString(items) }.getOrDefault("[]")

    fun decodeItems(raw: String?): List<MatchResultReminderItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<MatchResultReminderItem>>(raw) }.getOrDefault(emptyList())
    }
}
