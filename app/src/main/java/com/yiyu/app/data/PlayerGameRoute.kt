package com.yiyu.app.data

import com.yiyu.app.ui.navigation.MatchDetailRoute

fun playerGameLogToMatchRoute(g: NbaPlayerGameLogItem, p: NbaPlayerProfile?): MatchDetailRoute {
    val ownHome: Boolean = when {
        p != null && g.homeTeamId.isNotBlank() && g.homeTeamId == p.teamEspnId -> true
        p != null && g.awayTeamId.isNotBlank() && g.awayTeamId == p.teamEspnId -> false
        else -> g.isHome
    }
    val ownName = p?.teamNameCn?.takeIf { it.isNotBlank() } ?: g.opponentNameCn.ifBlank { g.opponentAbbr }
    val oppName = g.opponentNameCn.ifBlank { g.opponentAbbr }.ifBlank { ownName }
    val homeName = if (ownHome) ownName else oppName
    val awayName = if (ownHome) oppName else ownName
    val ownLogo = p?.teamLogoUrl
    val homeScore = (g.homeScoreInt ?: (if (g.isHome) g.ownScore else g.oppScore))?.takeIf { it >= 0 }
    val awayScore = (g.awayScoreInt ?: (if (g.isHome) g.oppScore else g.ownScore))?.takeIf { it >= 0 }

    return MatchDetailRoute(
        matchId = "espn_${g.eventId}",
        homeName = homeName,
        awayName = awayName,
        homeLogo = if (ownHome) ownLogo else null,
        awayLogo = if (ownHome) null else ownLogo,
        homeScore = homeScore,
        awayScore = awayScore,
        memberHomeId = "",
        memberAwayId = "",
        winnerMemberId = null,
        status = MatchStatus.FINISHED.name,
        statusDesc = "已结束",
        startTimeMs = g.gameDateMs,
        leagueIntro = "NBA常规赛",
        leagueName = "NBA",
        sportKind = SportKind.BASKETBALL.name,
        liveStageText = null,
        eventId = g.eventId.ifBlank { null },
        leaguePath = "basketball/nba",
        preModelHomePct = null,
        preModelAwayPct = null,
        isNba = true,
        homeLinescores = emptyList(),
        awayLinescores = emptyList(),
    )
}
