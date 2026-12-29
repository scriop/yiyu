package com.yiyu.app.data

data class DayChip(val dateStr: String, val dowLabel: String, val dayNum: Int, val isToday: Boolean)

data class TeamFilterOption(
    val key: String,
    val teamName: String,
    val logoUrl: String?,
    val groupLabel: String,
)

data class TeamFilterGroup(
    val label: String,
    val teams: List<TeamFilterOption>,
)

object MatchFilterLogic {

    private val CN_DOW = arrayOf("周日", "周一", "周二", "周三", "周四", "周五", "周六")

    fun formatBjDay(ms: Long): String {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.CHINA)
        sdf.timeZone = java.util.TimeZone.getTimeZone("Asia/Shanghai")
        return sdf.format(java.util.Date(ms))
    }

    fun fiveDayStrip(todayStr: String, selectedDay: String): List<DayChip> {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.CHINA)
        sdf.timeZone = java.util.TimeZone.getTimeZone("Asia/Shanghai")
        val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Shanghai"), java.util.Locale.CHINA)
        val todayMs = runCatching { sdf.parse(todayStr)!!.time }.getOrElse { return emptyList() }
        val selMs = runCatching { sdf.parse(selectedDay)!!.time }.getOrElse { todayMs }
        val twoDaysMs = 2 * 86_400_000L
        val anchorMs = if (kotlin.math.abs(selMs - todayMs) <= twoDaysMs + 3_600_000L) todayMs else selMs

        cal.timeInMillis = anchorMs
        cal.set(java.util.Calendar.HOUR_OF_DAY, 12)
        cal.set(java.util.Calendar.MINUTE, 0)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        cal.add(java.util.Calendar.DAY_OF_MONTH, -2)

        val out = ArrayList<DayChip>(5)
        repeat(5) {
            val dateStr = sdf.format(cal.time)
            val dow = cal.get(java.util.Calendar.DAY_OF_WEEK) - 1
            val dayNum = cal.get(java.util.Calendar.DAY_OF_MONTH)
            val isToday = dateStr == todayStr
            out.add(
                DayChip(
                    dateStr = dateStr,
                    dowLabel = if (isToday) "今天" else CN_DOW.getOrElse(dow) { "周" },
                    dayNum = dayNum,
                    isToday = isToday,
                )
            )
            cal.add(java.util.Calendar.DAY_OF_MONTH, 1)
        }
        return out
    }

    fun dateWindowStartAfterSwipe(
        currentStart: Int,
        daysCount: Int,
        forward: Boolean,
        step: Int = 3,
        windowSize: Int = 7,
    ): Int {
        val maxStart = (daysCount - windowSize).coerceAtLeast(0)
        val delta = if (forward) step else -step
        return (currentStart + delta).coerceIn(0, maxStart)
    }

    fun dateStripAround(
        centerDayStr: String,
        radiusDays: Int = 14,
        todayStr: String = formatBjDay(System.currentTimeMillis()),
    ): List<DayChip> {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.CHINA)
        sdf.timeZone = java.util.TimeZone.getTimeZone("Asia/Shanghai")
        sdf.isLenient = false
        val centerMs = runCatching { sdf.parse(centerDayStr)!!.time }.getOrNull()
            ?: runCatching { sdf.parse(todayStr)!!.time }.getOrNull()
            ?: return emptyList()
        val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Shanghai"), java.util.Locale.CHINA)
        cal.timeInMillis = centerMs
        cal.set(java.util.Calendar.HOUR_OF_DAY, 12)
        cal.set(java.util.Calendar.MINUTE, 0)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        cal.add(java.util.Calendar.DAY_OF_MONTH, -radiusDays)

        val out = ArrayList<DayChip>(radiusDays * 2 + 1)
        repeat(radiusDays * 2 + 1) {
            val dateStr = sdf.format(cal.time)
            val dow = cal.get(java.util.Calendar.DAY_OF_WEEK) - 1
            val dayNum = cal.get(java.util.Calendar.DAY_OF_MONTH)
            val isToday = dateStr == todayStr
            out.add(
                DayChip(
                    dateStr = dateStr,
                    dowLabel = if (isToday) "今天" else CN_DOW.getOrElse(dow) { "周" },
                    dayNum = dayNum,
                    isToday = isToday,
                )
            )
            cal.add(java.util.Calendar.DAY_OF_MONTH, 1)
        }
        return out
    }

    fun isNbaMatch(m: MatchItem): Boolean =
        m.sport == SportKind.BASKETBALL &&
            (m.leagueIntro.contains("NBA", ignoreCase = true) || m.leagueName.contains("NBA", ignoreCase = true))

    fun formatMatchDayLabel(startMs: Long, nowMs: Long): String {
        if (startMs <= 0L) return ""
        val tz = java.util.TimeZone.getTimeZone("Asia/Shanghai")
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.CHINA).apply { timeZone = tz }
        val dayOf = { ms: Long -> sdf.format(java.util.Date(ms)) }
        val startDay = dayOf(startMs)
        return when (startDay) {
            dayOf(nowMs) -> "今天"
            dayOf(nowMs + 86_400_000L) -> "明天"
            else -> {
                val fmt = java.text.SimpleDateFormat("M月d日", java.util.Locale.CHINA).apply { timeZone = tz }
                fmt.format(java.util.Date(startMs))
            }
        }
    }

    fun buildPlayByPlayList(plays: List<HupuLivePlay>, descending: Boolean): List<PlayByPlayListItem> {
        val ordered = if (descending) plays.asReversed() else plays
        val out = ArrayList<PlayByPlayListItem>(ordered.size + 8)
        var lastQuarter = -1
        for (p in ordered) {
            if (p.quarter != lastQuarter) {
                out.add(PlayByPlayListItem(headerQuarter = p.quarter))
                lastQuarter = p.quarter
            }
            out.add(PlayByPlayListItem(play = p))
        }
        return out
    }

    fun playByPlayQuarters(plays: List<HupuLivePlay>, liveStageText: String?, isLive: Boolean): List<Int> {
        val quarters = sortedSetOf<Int>()
        for (p in plays) {
            if (p.quarter >= 1) quarters.add(p.quarter)
        }
        if (isLive && !liveStageText.isNullOrBlank()) {
            val n = Regex("第(\\d{1,2})节").find(liveStageText)?.groupValues?.get(1)?.toIntOrNull()
            if (n != null && n in 1..20) quarters.add(n)
        }
        return quarters.toList()
    }

    fun filterPlaysByQuarter(plays: List<HupuLivePlay>, quarter: Int?): List<HupuLivePlay> {
        if (quarter == null) return plays
        return plays.filter { it.quarter == quarter }
    }

    fun teamFilterGroupOf(m: MatchItem): String {
        val text = "${m.leagueIntro} ${m.leagueName}"
        return when {
            isNbaMatch(m) -> "NBA"
            text.contains("CBA", ignoreCase = true) -> "CBA"
            text.contains("英超") || text.contains("Premier League", ignoreCase = true) -> "英超"
            else -> m.leagueIntro.ifBlank { m.leagueName }.ifBlank { "其他赛事" }
        }
    }

    fun teamFilterKey(groupLabel: String, teamName: String): String = "$groupLabel|$teamName"

    fun buildTeamFilterGroups(all: List<MatchItem>): List<TeamFilterGroup> {
        val grouped = LinkedHashMap<String, LinkedHashMap<String, String?>>()
        for (m in all) {
            val g = teamFilterGroupOf(m)
            val map = grouped.getOrPut(g) { LinkedHashMap() }
            if (!map.containsKey(m.home.name) || map[m.home.name].isNullOrBlank()) map[m.home.name] = m.home.logoUrl
            if (!map.containsKey(m.away.name) || map[m.away.name].isNullOrBlank()) map[m.away.name] = m.away.logoUrl
        }
        val order = mapOf("NBA" to 0, "CBA" to 1, "英超" to 2)
        return grouped.entries
            .sortedWith(compareBy({ order[it.key] ?: 10 }, { it.key }))
            .map { (g, teamsMap) ->
                TeamFilterGroup(
                    label = g,
                    teams = teamsMap.entries.sortedBy { it.key }.map { (name, logo) ->
                        TeamFilterOption(
                            key = teamFilterKey(g, name),
                            teamName = name,
                            logoUrl = logo,
                            groupLabel = g,
                        )
                    },
                )
            }
    }

    fun matchesTeamFilter(m: MatchItem, selectedKeys: Set<String>): Boolean {
        if (selectedKeys.isEmpty()) return true
        val g = teamFilterGroupOf(m)
        return selectedKeys.contains(teamFilterKey(g, m.home.name)) ||
            selectedKeys.contains(teamFilterKey(g, m.away.name))
    }

    fun filterMatches(all: List<MatchItem>, dayTime: String, filter: MatchSportFilter): List<MatchItem> {
        return all.filter { m ->
            if (m.dayTime != dayTime) return@filter false
            when (filter) {
                MatchSportFilter.ALL -> true
                MatchSportFilter.BASKET -> m.sport == SportKind.BASKETBALL
                MatchSportFilter.FOOTBALL -> m.sport == SportKind.FOOTBALL
                MatchSportFilter.ESPORT -> m.sport == SportKind.ESPORTS
            }
        }
    }

    fun filterFinishedMatches(list: List<MatchItem>, hideFinished: Boolean): List<MatchItem> =
        if (hideFinished) list.filter { it.status != MatchStatus.FINISHED } else list

    const val PRE_GAME_CARD_KEEP_MS = 24L * 3600_000L

    fun shouldShowPreGameProbOnCard(match: MatchItem, nowMs: Long = System.currentTimeMillis()): Boolean =
        when (match.status) {
            MatchStatus.NOT_STARTED, MatchStatus.LIVE -> true
            MatchStatus.CANCELED -> false
            MatchStatus.FINISHED -> match.startTimeMs > 0L && nowMs < match.startTimeMs + PRE_GAME_CARD_KEEP_MS
        }

    fun availableDayTimes(all: List<MatchItem>, filter: MatchSportFilter): List<String> {
        return all.asSequence()
            .filter { m ->
                when (filter) {
                    MatchSportFilter.ALL -> true
                    MatchSportFilter.BASKET -> m.sport == SportKind.BASKETBALL
                    MatchSportFilter.FOOTBALL -> m.sport == SportKind.FOOTBALL
                    MatchSportFilter.ESPORT -> m.sport == SportKind.ESPORTS
                }
            }
            .map { it.dayTime }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
            .toList()
    }

    fun nearestDayWithMatches(all: List<MatchItem>, filter: MatchSportFilter, targetDay: String): String? {
        val days = availableDayTimes(all, filter)
        if (days.isEmpty()) return null
        return days.minByOrNull { kotlin.math.abs(dayNumber(it) - dayNumber(targetDay)) } ?: days.first()
    }

    private fun dayNumber(day: String): Long {
        val parts = day.split("-")
        if (parts.size < 3) return 0L
        val y = parts[0].toLongOrNull() ?: 0L
        val m = parts[1].toLongOrNull() ?: 0L
        val d = parts[2].toLongOrNull() ?: 0L
        return (y * 372 + m * 31 + d)
    }
}
