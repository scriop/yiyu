package com.yiyu.app.ui.navigation

import androidx.navigation3.runtime.NavKey
import com.yiyu.app.data.MatchEspnOverlay
import com.yiyu.app.data.MatchItem
import com.yiyu.app.data.MatchStatus
import com.yiyu.app.data.MatchTeam
import com.yiyu.app.data.SportKind
import kotlinx.serialization.Serializable

@Serializable
data object MainShellRoute : NavKey

@Serializable
data class ThreadRoute(val tid: String, val boardName: String = "") : NavKey

@Serializable
data class BoardFeedRoute(val url: String, val name: String) : NavKey

@Serializable
data object SearchRoute : NavKey

@Serializable
data object AppearanceRoute : NavKey

@Serializable
data object UsagePrefsRoute : NavKey

@Serializable
data object HomeChannelsRoute : NavKey

@Serializable
data class UsageOptionRoute(val kind: String) : NavKey

@Serializable
data object MatchRemindersRoute : NavKey

@Serializable
data object FollowHubRoute : NavKey

@Serializable
data object RecentHistoryRoute : NavKey

@Serializable
data object AboutRoute : NavKey

@Serializable
data object DataSourcesRoute : NavKey

@Serializable
data class LegalDetailRoute(val title: String) : NavKey

@Serializable
data object LoginRoute : NavKey

@Serializable
data object TeamFilterRoute : NavKey

@Serializable
data class PlayerDetailRoute(val athleteId: String) : NavKey

@Serializable
data class TeamDetailRoute(val espnTeamId: String, val nameCn: String, val logoUrl: String? = null) : NavKey

@Serializable
data class MatchDetailRoute(
    val matchId: String,
    val homeName: String,
    val awayName: String,
    val homeLogo: String?,
    val awayLogo: String?,
    val homeScore: Int?,
    val awayScore: Int?,
    val memberHomeId: String,
    val memberAwayId: String,
    val winnerMemberId: String?,
    val status: String,
    val statusDesc: String,
    val startTimeMs: Long,
    val leagueIntro: String,
    val leagueName: String,
    val sportKind: String,
    val liveStageText: String?,
    val eventId: String?,
    val leaguePath: String?,
    val preModelHomePct: Double?,
    val preModelAwayPct: Double?,
    val isNba: Boolean = false,
    val homeLinescores: List<Int> = emptyList(),
    val awayLinescores: List<Int> = emptyList(),
) : NavKey {
    fun toMatchItem(): MatchItem {
        val st = runCatching { MatchStatus.valueOf(status) }.getOrDefault(MatchStatus.NOT_STARTED)
        val sport = runCatching { SportKind.valueOf(sportKind) }.getOrDefault(SportKind.BASKETBALL)
        return MatchItem(
            matchId = matchId,
            businessType = "",
            sport = sport,
            status = st,
            statusDesc = statusDesc,
            startTimeMs = startTimeMs,
            dayTime = "",
            leagueIntro = leagueIntro,
            leagueName = leagueName,
            home = MatchTeam(homeName, homeLogo, homeScore, memberHomeId),
            away = MatchTeam(awayName, awayLogo, awayScore, memberAwayId),
            winnerMemberId = winnerMemberId,
            liveStageText = liveStageText,
            homeLinescores = homeLinescores,
            awayLinescores = awayLinescores,
        )
    }

    companion object {
        fun from(match: MatchItem, espn: MatchEspnOverlay?): MatchDetailRoute {
            val pre = espn?.preGameProb
            return MatchDetailRoute(
                matchId = match.matchId,
                homeName = match.home.name,
                awayName = match.away.name,
                homeLogo = match.home.logoUrl ?: espn?.homeLogo,
                awayLogo = match.away.logoUrl ?: espn?.awayLogo,
                homeScore = match.home.score,
                awayScore = match.away.score,
                memberHomeId = match.home.memberId,
                memberAwayId = match.away.memberId,
                winnerMemberId = match.winnerMemberId,
                status = match.status.name,
                statusDesc = match.statusDesc,
                startTimeMs = match.startTimeMs,
                leagueIntro = match.leagueIntro,
                leagueName = match.leagueName,
                sportKind = match.sport.name,
                liveStageText = match.liveStageText,
                eventId = espn?.eventId,
                leaguePath = espn?.leaguePath,
                preModelHomePct = pre?.homePct,
                preModelAwayPct = pre?.awayPct,
                isNba = com.yiyu.app.data.MatchFilterLogic.isNbaMatch(match),
                homeLinescores = match.homeLinescores,
                awayLinescores = match.awayLinescores,
            )
        }
    }
}
