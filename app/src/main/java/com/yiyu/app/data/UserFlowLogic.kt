package com.yiyu.app.data

fun resolveStartupPageIndex(startupTab: String, lastMainTab: String): Int {
    val target = if (startupTab == "last") normalizeLastMainTab(lastMainTab) else startupTab
    return when (target) {
        "home" -> 0
        "match" -> 1
        "data" -> 2
        "zone" -> 3
        "me" -> 4
        else -> 0
    }
}

fun sportFilterForKey(key: String): MatchSportFilter = when (key) {
    "basket" -> MatchSportFilter.BASKET
    "football" -> MatchSportFilter.FOOTBALL
    "esport" -> MatchSportFilter.ESPORT
    else -> MatchSportFilter.ALL
}

fun resolveDefaultSport(defaultKey: String, lastKey: String): MatchSportFilter =
    if (defaultKey == "remember") sportFilterForKey(lastKey) else sportFilterForKey(defaultKey)

fun sportFilterToKey(filter: MatchSportFilter): String = when (filter) {
    MatchSportFilter.ALL -> "all"
    MatchSportFilter.BASKET -> "basket"
    MatchSportFilter.FOOTBALL -> "football"
    MatchSportFilter.ESPORT -> "esport"
}

fun autoNearestDayTarget(
    autoEnabled: Boolean,
    isInitialAutoCheck: Boolean,
    currentDay: String,
    nearestDay: String?,
): String? =
    if (autoEnabled && isInitialAutoCheck && nearestDay != null && nearestDay != currentDay) nearestDay else null

fun selectFavStripMatches(
    all: List<MatchItem>,
    keys: Set<String>,
    nowMs: Long,
    limit: Int = 6,
): List<MatchItem> {
    if (keys.isEmpty() || limit <= 0) return emptyList()
    val matched = all.filter { MatchFilterLogic.matchesTeamFilter(it, keys) }
    val upcoming = matched
        .filter { it.status != MatchStatus.FINISHED && it.startTimeMs >= nowMs - 3 * 3600_000L }
        .sortedBy { it.startTimeMs }
        .take(limit)
    if (upcoming.isNotEmpty()) return upcoming
    return matched
        .sortedByDescending { it.startTimeMs }
        .take(minOf(3, limit))
        .sortedBy { it.startTimeMs }
}

fun selectFavStripMatchesByNames(
    all: List<MatchItem>,
    teamNames: Set<String>,
    nowMs: Long,
    limit: Int = 6,
): List<MatchItem> {
    if (teamNames.isEmpty() || limit <= 0) return emptyList()
    val matched = all.filter { it.home.name in teamNames || it.away.name in teamNames }
    val upcoming = matched
        .filter { it.status != MatchStatus.FINISHED && it.startTimeMs >= nowMs - 3 * 3600_000L }
        .sortedBy { it.startTimeMs }
        .take(limit)
    if (upcoming.isNotEmpty()) return upcoming
    return matched
        .sortedByDescending { it.startTimeMs }
        .take(minOf(3, limit))
        .sortedBy { it.startTimeMs }
}
