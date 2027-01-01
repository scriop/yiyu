package com.yiyu.app.ui.navigation

import top.yukonga.miuix.kmp.nav.core.NavKey
import com.yiyu.app.data.MatchEspnOverlay
import com.yiyu.app.data.MatchItem
import com.yiyu.app.data.MatchStatus
import com.yiyu.app.data.MatchTeam
import com.yiyu.app.data.SportKind
import kotlinx.serialization.Serializable

@Serializable
sealed interface YiyuNavRoute : NavKey

@Serializable
data object MainShellRoute : YiyuNavRoute

@Serializable
data class ThreadRoute(val tid: String, val boardName: String = "") : YiyuNavRoute

@Serializable
data class BoardFeedRoute(val url: String, val name: String) : YiyuNavRoute

@Serializable
data object SearchRoute : YiyuNavRoute

@Serializable
data object AppearanceRoute : YiyuNavRoute

@Serializable
data object UsagePrefsRoute : YiyuNavRoute

@Serializable
data object HomeChannelsRoute : YiyuNavRoute

@Serializable
data object LeagueDisplayPrefsRoute : YiyuNavRoute

@Serializable
data class UsageOptionRoute(val kind: String) : YiyuNavRoute

@Serializable
data object MatchRemindersRoute : YiyuNavRoute

@Serializable
data object MatchResultRemindersRoute : YiyuNavRoute

@Serializable
data class TradeHubRoute(val initialTab: Int = 0) : YiyuNavRoute

@Serializable
data object TradeSimRoute : YiyuNavRoute

@Serializable
data object ReminderHubRoute : YiyuNavRoute

@Serializable
data class MatchReportRoute(val day: String, val matchIdsCsv: String = "") : YiyuNavRoute

@Serializable
data object FollowHubRoute : YiyuNavRoute

@Serializable
data object RecentHistoryRoute : YiyuNavRoute

@Serializable
data object SavedThreadsRoute : YiyuNavRoute

@Serializable
data object AboutRoute : YiyuNavRoute

@Serializable
data object DataSourcesRoute : YiyuNavRoute

@Serializable
data object VersionLogRoute : YiyuNavRoute

@Serializable
data object DataCleanupRoute : YiyuNavRoute

@Serializable
data object BackupRestoreRoute : YiyuNavRoute

@Serializable
data class LegalDetailRoute(val title: String) : YiyuNavRoute

@Serializable
data object LoginRoute : YiyuNavRoute

@Serializable
data object TeamFilterRoute : YiyuNavRoute

@Serializable
data class PlayerDetailRoute(val athleteId: String) : YiyuNavRoute

@Serializable
data class PlayerSeasonGamesRoute(val athleteId: String, val seasonYear: Int = 0, val regularSeason: Boolean = true) : YiyuNavRoute

@Serializable
data object InjuriesHubRoute : YiyuNavRoute

@Serializable
data object PlayoffSimRoute : YiyuNavRoute

@Serializable
data class PlayerCompareRoute(val leftId: String, val rightId: String = "") : YiyuNavRoute

@Serializable
data object BlockedKeywordsRoute : YiyuNavRoute

@Serializable
data class TeamDetailRoute(val espnTeamId: String, val nameCn: String, val logoUrl: String? = null) : YiyuNavRoute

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
) : YiyuNavRoute {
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
