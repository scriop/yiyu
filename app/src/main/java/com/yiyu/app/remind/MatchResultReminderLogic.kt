package com.yiyu.app.remind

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
    const val RESULT_RETRY_INTERVAL_MS: Long = 30 * 60_000L

    private val json = Json { ignoreUnknownKeys = true }

    fun resultIdOf(baseId: String): String = "res_$baseId"

    fun durationMsOf(isBasketball: Boolean): Long = if (isBasketball) 9_000_000L else 7_200_000L

    fun initialTriggerAtMs(startTimeMs: Long, nowMs: Long, isBasketball: Boolean): Long? {
        if (startTimeMs <= 0L || nowMs >= startTimeMs + RESULT_EXPIRE_WINDOW_MS) return null
        return minOf(maxOf(startTimeMs + durationMsOf(isBasketball), nowMs + 10_000L), startTimeMs + RESULT_EXPIRE_WINDOW_MS)
    }

    fun nextCheckAtMs(nowMs: Long, expireAtMs: Long): Long? {
        if (nowMs >= expireAtMs) return null
        return minOf(nowMs + RESULT_RETRY_INTERVAL_MS, expireAtMs)
    }

    fun activeResultReminders(items: List<MatchResultReminderItem>, nowMs: Long): List<MatchResultReminderItem> =
        items.filter { it.id.startsWith("res_") && it.id.isNotBlank() && it.expireAtMs > nowMs }.sortedBy { it.triggerAtMs }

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
