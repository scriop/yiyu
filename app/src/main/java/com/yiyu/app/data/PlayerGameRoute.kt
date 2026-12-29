package com.yiyu.app.data

import com.yiyu.app.ui.navigation.MatchDetailRoute

fun playerGameLogToMatchRoute(g: NbaPlayerGameLogItem, p: NbaPlayerProfile?): MatchDetailRoute {
    val ownTeamId = g.teamEspnId.ifBlank { if (g.isHome) g.homeTeamId else g.awayTeamId }.ifBlank { p?.teamEspnId.orEmpty() }
    val ownKey = TeamDirectory.keyForNbaEspnTeamId(g.teamEspnId)
    val ownName = (ownKey?.let { TeamDirectory.cnNameForKey(it) }?.takeIf { it.isNotBlank() })
        ?: p?.teamNameCn?.takeIf { it.isNotBlank() }
        ?: g.opponentNameCn.ifBlank { g.opponentAbbr }
    val oppName = g.opponentNameCn.ifBlank { g.opponentAbbr }.ifBlank { ownName }
    val ownHome = if (g.homeTeamId.isNotBlank() && ownTeamId.isNotBlank()) g.homeTeamId == ownTeamId else g.isHome
    val homeName = if (ownHome) ownName else oppName
    val awayName = if (ownHome) oppName else ownName
    val ownLogo = if (g.teamEspnId.isNotBlank()) {
        TeamDirectory.espnLogoUrlForNbaAbbr(TeamDirectory.nbaEspnAbbrForTeamId(g.teamEspnId)) ?: p?.teamLogoUrl
    } else {
        p?.teamLogoUrl
    }
    val homeScore = (g.homeScoreInt ?: (if (ownHome) g.ownScore else g.oppScore))?.takeIf { it >= 0 }
    val awayScore = (g.awayScoreInt ?: (if (ownHome) g.oppScore else g.ownScore))?.takeIf { it >= 0 }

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

fun distinctGameLogTeamIds(games: List<NbaPlayerGameLogItem>): Set<String> =
    games.map { it.teamEspnId }.filter { it.isNotBlank() }.toSet()

fun gameLogRowOwnTeamLabel(g: NbaPlayerGameLogItem): String? =
    TeamDirectory.cnNameForKey(TeamDirectory.keyForNbaEspnTeamId(g.teamEspnId))
