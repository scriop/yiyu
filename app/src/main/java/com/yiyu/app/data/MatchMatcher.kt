package com.yiyu.app.data

import kotlin.math.abs

object MatchMatcher {
    const val TIME_WINDOW_MS = 15 * 60 * 1000L

    fun matchOne(match: MatchItem, events: List<EspnEvent>): EspnEvent? {
        val leaguePath = when (match.sport) {
            SportKind.BASKETBALL -> "basketball/nba"
            SportKind.FOOTBALL -> "soccer/eng.1"
            SportKind.ESPORTS -> return null
        }
        val homeKey = TeamDirectory.keyFor(match.home.name) ?: return null
        val awayKey = TeamDirectory.keyFor(match.away.name) ?: return null
        if (!homeKey.startsWith(leaguePrefix(leaguePath)) || !awayKey.startsWith(leaguePrefix(leaguePath))) return null

        return events.asSequence()
            .filter { it.leaguePath == leaguePath }
            .filter { it.homeKey == homeKey && it.awayKey == awayKey }
            .filter { abs(it.startTimeMs - match.startTimeMs) <= TIME_WINDOW_MS }
            .minByOrNull { abs(it.startTimeMs - match.startTimeMs) }
    }

    private fun leaguePrefix(leaguePath: String): String = when (leaguePath) {
        "basketball/nba" -> "nba:"
        "soccer/eng.1" -> "epl:"
        else -> ""
    }
}
