package com.yiyu.app.data

val LEAGUE_MAIN_PATHS = listOf(
    "basketball/nba",
    "soccer/eng.1",
    "soccer/esp.1",
    "soccer/ger.1",
    "soccer/ita.1",
    "soccer/uefa.champions",
)

object LeagueDisplayLogic {
    fun parseLeagueOrderAndVisible(raw: String, allPaths: List<String> = LEAGUE_MAIN_PATHS): List<String> {
        if (raw.isBlank()) return allPaths
        val seen = LinkedHashSet<String>()
        for (part in raw.split(',')) {
            val t = part.trim()
            if (t.isNotEmpty() && t in allPaths) seen.add(t)
        }
        return if (seen.isEmpty()) allPaths else seen.toList()
    }

    fun toggleVisibleLeaguePath(raw: String, path: String, allPaths: List<String> = LEAGUE_MAIN_PATHS): Pair<String, Boolean> {
        if (path !in allPaths) return raw to false
        val cur = parseLeagueOrderAndVisible(raw, allPaths)
        if (path in cur) {
            if (cur.size <= 1) return raw to false
            return cur.filterNot { it == path }.joinToString(",") to true
        }
        val next = (cur + path).sortedBy { allPaths.indexOf(it) }
        return next.joinToString(",") to true
    }

    fun moveVisibleLeaguePath(raw: String, path: String, delta: Int, allPaths: List<String> = LEAGUE_MAIN_PATHS): String {
        if (delta != -1 && delta != 1) return raw
        val cur = parseLeagueOrderAndVisible(raw, allPaths).toMutableList()
        val idx = cur.indexOf(path)
        if (idx < 0) return cur.joinToString(",")
        val target = idx + delta
        if (target !in cur.indices) return cur.joinToString(",")
        val tmp = cur[idx]
        cur[idx] = cur[target]
        cur[target] = tmp
        return cur.joinToString(",")
    }

    fun resolveLeagueDefaultPath(defaultPath: String, visiblePaths: List<String>): String =
        if (defaultPath in visiblePaths) defaultPath else (visiblePaths.firstOrNull() ?: "basketball/nba")

    fun matchLeagueBucket(m: MatchItem): String {
        if (MatchFilterLogic.isNbaMatch(m)) return "basketball/nba"
        val text = "${m.leagueIntro} ${m.leagueName}"
        return when {
            text.contains("英超") || text.contains("Premier League", ignoreCase = true) -> "soccer/eng.1"
            text.contains("西甲") || text.contains("LaLiga", ignoreCase = true) || text.contains("La Liga", ignoreCase = true) -> "soccer/esp.1"
            text.contains("德甲") || text.contains("Bundesliga", ignoreCase = true) -> "soccer/ger.1"
            text.contains("意甲") || text.contains("Serie A", ignoreCase = true) -> "soccer/ita.1"
            (text.contains("欧冠") || text.contains("Champions League", ignoreCase = true)) && !text.contains("欧联") -> "soccer/uefa.champions"
            text.contains("CBA", ignoreCase = true) -> "CBA"
            else -> "OTHER"
        }
    }

    fun matchesLeagueDisplay(m: MatchItem, visiblePaths: List<String>, showCba: Boolean, showOther: Boolean): Boolean =
        when (val bucket = matchLeagueBucket(m)) {
            "CBA" -> showCba
            "OTHER" -> showOther
            else -> bucket in visiblePaths
        }
}

fun parseLeagueOrderAndVisible(raw: String, allPaths: List<String> = LEAGUE_MAIN_PATHS): List<String> =
    LeagueDisplayLogic.parseLeagueOrderAndVisible(raw, allPaths)

fun toggleVisibleLeaguePath(raw: String, path: String, allPaths: List<String> = LEAGUE_MAIN_PATHS): Pair<String, Boolean> =
    LeagueDisplayLogic.toggleVisibleLeaguePath(raw, path, allPaths)

fun moveVisibleLeaguePath(raw: String, path: String, delta: Int, allPaths: List<String> = LEAGUE_MAIN_PATHS): String =
    LeagueDisplayLogic.moveVisibleLeaguePath(raw, path, delta, allPaths)

fun resolveLeagueDefaultPath(defaultPath: String, visiblePaths: List<String>): String =
    LeagueDisplayLogic.resolveLeagueDefaultPath(defaultPath, visiblePaths)
