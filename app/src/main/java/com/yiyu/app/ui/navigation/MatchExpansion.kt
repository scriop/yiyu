package com.yiyu.app.ui.navigation

import com.yiyu.app.data.MatchEspnOverlay
import com.yiyu.app.data.MatchItem

fun matchExpansionSourceKey(matchId: String): String = "match_${matchId}"

fun matchExpansionRoute(match: MatchItem, espn: MatchEspnOverlay?): MatchDetailRoute =
    MatchDetailRoute.from(match, espn)
