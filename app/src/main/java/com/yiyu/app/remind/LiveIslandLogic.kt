package com.yiyu.app.remind

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class ReminderCardContent(
    val title: String,
    val subText: String,
    val contentText: String,
    val bigText: String,
    val summaryText: String,
    val chipText: String,
)

object LiveIslandLogic {
    private val shanghaiTz = TimeZone.getTimeZone("Asia/Shanghai")

    private fun calendarAt(ms: Long): Calendar =
        Calendar.getInstance(shanghaiTz, Locale.CHINA).apply { timeInMillis = ms }

    private fun sameDay(a: Calendar, b: Calendar): Boolean =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

    fun buildReminderCardContent(
        homeName: String,
        awayName: String,
        leagueLabel: String,
        startMs: Long,
        nowMs: Long,
    ): ReminderCardContent {
        val hhmm = if (startMs > 0L) {
            SimpleDateFormat("HH:mm", Locale.CHINA).apply { timeZone = shanghaiTz }.format(Date(startMs))
        } else {
            ""
        }
        val dayLabel = if (startMs <= 0L) {
            ""
        } else {
            val cStart = calendarAt(startMs)
            when {
                sameDay(cStart, calendarAt(nowMs)) -> "今天"
                sameDay(cStart, calendarAt(nowMs + 86_400_000L)) -> "明天"
                else -> SimpleDateFormat("M月d日", Locale.CHINA).apply { timeZone = shanghaiTz }.format(Date(startMs))
            }
        }
        val h = homeName.trim()
        val a = awayName.trim()
        val title = when {
            h.isNotEmpty() && a.isNotEmpty() -> "$h vs $a"
            h.isNotEmpty() -> h
            a.isNotEmpty() -> a
            else -> "比赛开赛提醒"
        }
        val subText = leagueLabel.trim().ifBlank { "开赛提醒" }
        val contentText = if (hhmm.isNotEmpty()) {
            "$dayLabel $hhmm 开赛"
        } else {
            "开赛时间待定"
        }
        val line1 = if (hhmm.isNotEmpty()) "开赛时间：$dayLabel $hhmm（北京时间）" else "比赛时间待定"
        val bigText = "$line1\n开赛后 15 分钟自动收起"
        return ReminderCardContent(
            title = title,
            subText = subText,
            contentText = contentText,
            bigText = bigText,
            summaryText = "本机定时提醒 · 到点自动触发",
            chipText = hhmm.ifEmpty { "开赛" },
        )
    }
}
