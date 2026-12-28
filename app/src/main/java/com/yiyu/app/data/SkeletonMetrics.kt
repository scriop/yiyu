package com.yiyu.app.data

object SkeletonMetrics {
    fun leadersShellHeightDp(): Float = 472f
    fun seasonProfHeightDp(): Float = 501.5f
    fun lastFiveCompareHeightDp(): Float = 396f
    fun nbaStandingHeightDp(): Float = 850.5f

    fun expectedLeagueRows(leaguePath: String): Int = when (leaguePath) {
        "soccer/eng.1" -> 20
        "soccer/esp.1" -> 20
        "soccer/ger.1" -> 18
        "soccer/ita.1" -> 20
        "soccer/uefa.champions" -> 36
        else -> 20
    }

    fun leagueStandingHeightDp(n: Int): Float = 54.5f + 40f * n
    fun teamTripleHeightDp(): Float = 190f
    fun teamSixGridHeightDp(): Float = 202f
    fun teamLast5HeightDp(): Float = 274f
    fun teamRosterHeightDp(n: Int): Float = 46.5f + 44f * n
    fun matchBoxHeightDp(n: Int): Float = 155f + 34f * n
}
