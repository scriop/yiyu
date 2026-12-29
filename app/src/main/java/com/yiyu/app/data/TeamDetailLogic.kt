package com.yiyu.app.data

import com.yiyu.app.ui.navigation.MatchDetailRoute
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object TeamDetailLogic {

    private val BJ_ZONE: TimeZone get() = TimeZone.getTimeZone("Asia/Shanghai")
    private val DOW_CN = arrayOf("周日", "周一", "周二", "周三", "周四", "周五", "周六")

    private fun bjFormat(pattern: String, ms: Long): String =
        SimpleDateFormat(pattern, Locale.CHINA).apply { timeZone = BJ_ZONE }.format(Date(ms))

    fun teamShortCn(name: String, key: String?): String =
        TeamDirectory.cnNameForKey(key)
            ?: TeamDirectory.cnNameForEnglish(name, "basketball/nba")
            ?: name

    fun espnEventToMatchRoute(e: EspnEvent): MatchDetailRoute {
        val isFinal = e.statusName.startsWith("STATUS_FINAL") || e.statusName == "STATUS_FULL_TIME"
        val isLive = e.statusName.contains("IN_PROGRESS") || e.statusName == "STATUS_LIVE"
        val st = when {
            isFinal -> MatchStatus.FINISHED
            isLive -> MatchStatus.LIVE
            else -> MatchStatus.NOT_STARTED
        }
        val desc = when {
            isFinal -> "已结束"
            isLive -> e.statusDetail.ifBlank { "直播中" }
            else -> "未开始"
        }
        val liveStage = if (isLive) {
            EspnMatchMapping.liveStageOf(MatchStatus.LIVE, e.statusDetail)
                ?: e.statusDetail.ifBlank { null }
        } else null
        return MatchDetailRoute(
            matchId = "espn_${e.eventId}",
            homeName = teamShortCn(e.homeName, e.homeKey),
            awayName = teamShortCn(e.awayName, e.awayKey),
            homeLogo = e.homeLogo,
            awayLogo = e.awayLogo,
            homeScore = e.homeScore,
            awayScore = e.awayScore,
            memberHomeId = "",
            memberAwayId = "",
            winnerMemberId = null,
            status = st.name,
            statusDesc = desc,
            startTimeMs = e.startTimeMs,
            leagueIntro = "NBA常规赛",
            leagueName = "NBA",
            sportKind = "BASKETBALL",
            liveStageText = liveStage,
            eventId = e.eventId,
            leaguePath = "basketball/nba",
            preModelHomePct = null,
            preModelAwayPct = null,
            isNba = true,
            homeLinescores = e.homeLinescores,
            awayLinescores = e.awayLinescores,
        )
    }

    fun shortLabel(name: String): String {
        val s = name.trim()
        if (s.isEmpty()) return s
        if (s.contains('·')) return s.substringAfterLast('·').ifBlank { s }
        if (s.contains(' ')) return s.substringAfterLast(' ').ifBlank { s }
        return s
    }

    fun formatAvgPct(raw: String?): String {
        val s = raw?.trim().orEmpty()
        if (s.isEmpty() || s == "—" || s == "-") return "—"
        return if (s.endsWith("%")) s else "$s%"
    }

    fun playerStatCell(stats: Map<String, String>?, key: String, isPct: Boolean = false): String {
        val raw = stats?.get(key)?.trim().orEmpty()
        if (raw.isEmpty()) return "—"
        return if (isPct) formatAvgPct(raw) else raw
    }

    fun avgPointsSortValue(stats: Map<String, String>?): Double =
        stats?.get("avgPoints")?.trim()?.toDoubleOrNull() ?: Double.NEGATIVE_INFINITY

    fun leaguePointRanks(standings: List<LeagueStandingRow>, espnTeamId: String): Pair<Int?, Int?> {
        val scored = standings.mapNotNull { r ->
            val pf = r.avgPointsForText?.trim()?.toDoubleOrNull() ?: return@mapNotNull null
            Triple(r.espnTeamId, pf, r.avgPointsAgainstText?.trim()?.toDoubleOrNull())
        }
        if (scored.isEmpty()) return Pair(null, null)
        val forSorted = scored.sortedByDescending { it.second }
        val pfRank = forSorted.indexOfFirst { it.first == espnTeamId }.takeIf { it >= 0 }?.plus(1)
        val againstSorted = scored.filter { it.third != null }.sortedBy { it.third }
        val paRank = againstSorted.indexOfFirst { it.first == espnTeamId }.takeIf { it >= 0 }?.plus(1)
        return Pair(pfRank, paRank)
    }

    data class MonthGroup(
        val monthKey: String,
        val title: String,
        val shortLabel: String,
        val games: List<EspnEvent>,
    )

    fun currentBjMonthKey(nowMs: Long = System.currentTimeMillis()): String = bjFormat("yyyy-MM", nowMs)

    fun groupScheduleByMonth(events: List<EspnEvent>): List<MonthGroup> {
        if (events.isEmpty()) return emptyList()
        val sorted = events.sortedBy { it.startTimeMs }
        return sorted.groupBy { bjFormat("yyyy-MM", it.startTimeMs) }
            .toSortedMap()
            .map { (key, list) ->
                val parts = key.split('-')
                val y = parts.getOrElse(0) { "" }
                val m = parts.getOrElse(1) { "0" }.toIntOrNull() ?: 0
                MonthGroup(
                    monthKey = key,
                    title = "${y}年${m}月",
                    shortLabel = "${m}月",
                    games = list,
                )
            }
    }

    fun filterScheduleByVenue(events: List<EspnEvent>, venueFilter: Int, teamEspnId: String): List<EspnEvent> =
        when (venueFilter) {
            1 -> events.filter { it.homeTeamId == teamEspnId }
            2 -> events.filter { it.awayTeamId == teamEspnId }
            else -> events
        }

    fun bjDayKey(ms: Long): String = bjFormat("yyyy-MM-dd", ms)

    /** 返回 (月份下标, 月内比赛下标)：优先今天第一场；今天无比赛取今天之后最近一场，无未来比赛再取最接近的一场。 */
    fun findTodaySchedulePosition(
        months: List<MonthGroup>,
        nowMs: Long = System.currentTimeMillis(),
    ): Pair<Int, Int>? {
        if (months.isEmpty()) return null
        val todayKey = bjDayKey(nowMs)
        for ((mi, m) in months.withIndex()) {
            val gi = m.games.indexOfFirst { bjDayKey(it.startTimeMs) == todayKey }
            if (gi >= 0) return Pair(mi, gi)
        }
        val flat = ArrayList<Triple<Int, Int, Long>>()
        months.forEachIndexed { mi, m ->
            m.games.forEachIndexed { gi, e -> flat.add(Triple(mi, gi, e.startTimeMs)) }
        }
        val future = flat.filter { it.third >= nowMs }.minByOrNull { it.third - nowMs }
        val chosen = future ?: flat.minByOrNull { kotlin.math.abs(nowMs - it.third) } ?: return null
        return Pair(chosen.first, chosen.second)
    }

    /** TeamScheduleTab 月分组 item 内 header 30dp + 行高 52dp + hairline 0.5dp 计算指定场次的像素偏移前 dp 值。 */
    fun scheduleItemRowOffsetDp(gameIndexInMonth: Int): Float = 30f + gameIndexInMonth.coerceAtLeast(0) * 52.5f

    fun formatBjHm(ms: Long): String = bjFormat("HH:mm", ms)
    fun formatBjMd(ms: Long): String = bjFormat("MM-dd", ms)

    fun formatBjDateWithDow(ms: Long): String {
        val dowIdx = Calendar.getInstance(BJ_ZONE, Locale.CHINA).run {
            timeInMillis = ms
            get(Calendar.DAY_OF_WEEK) - 1
        }.coerceIn(0, 6)
        return bjFormat("M月d日 ", ms) + DOW_CN[dowIdx]
    }
}
