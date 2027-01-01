package com.yiyu.app.data

import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TeamNewsLogic {
    private val NBA_TEAM_SEARCH_KW: Map<String, String> = mapOf(
        "1" to "老鹰", "2" to "凯尔特人", "3" to "鹈鹕", "4" to "公牛", "5" to "骑士",
        "6" to "独行侠", "7" to "掘金", "8" to "活塞", "9" to "勇士", "10" to "火箭",
        "11" to "步行者", "12" to "快船", "13" to "湖人", "14" to "热火", "15" to "雄鹿",
        "16" to "森林狼", "17" to "篮网", "18" to "尼克斯", "19" to "魔术", "20" to "76人",
        "21" to "太阳", "22" to "开拓者", "23" to "国王", "24" to "马刺", "25" to "雷霆",
        "26" to "爵士", "27" to "奇才", "28" to "猛龙", "29" to "灰熊", "30" to "黄蜂",
    )

    fun teamNewsKeyword(espnTeamId: String): String? = NBA_TEAM_SEARCH_KW[espnTeamId.trim()]

    fun buildTeamNewsUrl(keyword: String, sort: String, page: Int): String {
        val safeSort = if (sort == "general") "general" else "createtime"
        val p = page.coerceAtLeast(1)
        return "https://bbs.hupu.com/search?sortby=$safeSort&page=$p&q=${URLEncoder.encode(keyword.trim(), "UTF-8")}&topicId=502"
    }

    fun teamTabSlotOf(tabId: Int, isNba: Boolean): Int {
        if (!isNba) return tabId.coerceIn(0, 5)
        return when {
            tabId == 6 -> 1
            tabId in 1..5 -> tabId + 1
            else -> 0
        }
    }

    fun teamTabIdAtSlot(slot: Int, isNba: Boolean): Int {
        if (!isNba) return slot.coerceIn(0, 5)
        return when {
            slot == 1 -> 6
            slot in 2..6 -> slot - 1
            else -> 0
        }
    }

    fun relativeTimeText(addTimeSec: Long, nowMs: Long): String {
        if (addTimeSec <= 0L) return ""
        val diffSec = ((nowMs / 1000L) - addTimeSec).coerceAtLeast(0L)
        return when {
            diffSec < 60L -> "刚刚"
            diffSec < 3600L -> "${diffSec / 60L}分钟前"
            diffSec < 86400L -> "${diffSec / 3600L}小时前"
            diffSec < 7L * 86400L -> "${diffSec / 86400L}天前"
            else -> SimpleDateFormat("M月d日", Locale.CHINA).format(Date(addTimeSec * 1000L))
        }
    }

    fun relativeTimeToMs(timeText: String?, nowMs: Long): Long {
        val t = timeText?.trim().orEmpty()
        if (t.isEmpty()) return 0L
        if (t == "刚刚") return nowMs
        Regex("""^(\d+)分钟前$""").matchEntire(t)?.let { m ->
            return nowMs - (m.groupValues[1].toLongOrNull() ?: 0L) * 60_000L
        }
        Regex("""^(\d+)小时前$""").matchEntire(t)?.let { m ->
            return nowMs - (m.groupValues[1].toLongOrNull() ?: 0L) * 3_600_000L
        }
        Regex("""^(\d+)天前$""").matchEntire(t)?.let { m ->
            return nowMs - (m.groupValues[1].toLongOrNull() ?: 0L) * 86_400_000L
        }
        val md = Regex("""^(\d{1,2})月(\d{1,2})日""").matchEntire(t) ?: return 0L
        val mo = md.groupValues[1].toIntOrNull() ?: return 0L
        val dy = md.groupValues[2].toIntOrNull() ?: return 0L
        val cal = java.util.Calendar.getInstance()
        cal.timeInMillis = nowMs
        var yr = cal.get(java.util.Calendar.YEAR)
        val sdf = SimpleDateFormat("yyyy-M-d", Locale.CHINA).apply { isLenient = false }
        val thisYear = runCatching { sdf.parse("$yr-$mo-$dy")?.time }.getOrNull() ?: return 0L
        if (thisYear > nowMs + 86_400_000L) yr -= 1
        return runCatching { sdf.parse("$yr-$mo-$dy")?.time }.getOrNull() ?: thisYear
    }

    fun filterBlockedNews(items: List<FeedItem>, keywords: List<String>): Pair<List<FeedItem>, Int> {
        val validKws = keywords.map { it.trim() }.filter { it.isNotEmpty() }
        if (validKws.isEmpty()) return items to 0
        val visible = items.filterNot { titleMatchesBlockedKeyword(it.title, validKws) }
        return visible to (items.size - visible.size)
    }
}
