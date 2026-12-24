package com.yiyu.app.data

data class FeedItem(
    val tid: String,
    val title: String,
    val excerpt: String?,
    val coverUrl: String?,
    val lights: Int,
    val replies: Int,
    val boardName: String,
    val topicUrl: String? = null,
    val authorName: String? = null,
    val avatarUrl: String? = null,
    val tag: String? = null,
)

data class WalkingStreetPage(
    val items: List<FeedItem>,
    val cursor: String,
    val nextPage: Boolean,
)

data class BoardTopic(
    val topicId: String,
    val name: String,
    val url: String,
    val countText: String,
    val logo: String? = null,
)

data class BoardCategory(
    val name: String,
    val topics: List<BoardTopic>,
)

sealed interface ContentBlock {
    data class Text(val text: String, val emojis: List<String> = emptyList()) : ContentBlock
    data class Image(val url: String) : ContentBlock
}

data class ReplyItem(
    val pid: String,
    val authorName: String,
    val avatarUrl: String?,
    val content: List<ContentBlock>,
    val lights: Int,
    val createdAtText: String,
    val location: String,
    val isStarter: Boolean,
    val replyNum: Int,
    val quoteAuthor: String?,
    val quoteText: String?,
)

data class ThreadDetail(
    val tid: String,
    val title: String,
    val topicName: String,
    val topicUrl: String?,
    val authorName: String,
    val avatarUrl: String?,
    val createdAtText: String,
    val location: String,
    val lights: Int,
    val replyCount: Int,
    val content: List<ContentBlock>,
    val replies: List<ReplyItem>,
    val replyPage: Int,
    val replyTotalPages: Int,
)

enum class MatchStatus { NOT_STARTED, LIVE, FINISHED, CANCELED }

enum class SportKind { BASKETBALL, FOOTBALL, ESPORTS }

data class MatchTeam(
    val name: String,
    val logoUrl: String?,
    val score: Int?,
    val memberId: String,
)

data class MatchItem(
    val matchId: String,
    val businessType: String,
    val sport: SportKind,
    val status: MatchStatus,
    val statusDesc: String,
    val startTimeMs: Long,
    val dayTime: String,
    val leagueIntro: String,
    val leagueName: String,
    val home: MatchTeam,
    val away: MatchTeam,
    val winnerMemberId: String?,
    val liveStageText: String? = null,
    val homeLinescores: List<Int> = emptyList(),
    val awayLinescores: List<Int> = emptyList(),
    val homeRecordText: String? = null,
    val awayRecordText: String? = null,
    val seriesScoreText: String? = null,
)

data class WinProbPoint(
    val minute: Double,
    val homePct: Double,
    val awayScore: Int,
    val homeScore: Int,
    val period: Int,
    val clock: String,
    val text: String,
)

data class PlayEvent(
    val period: Int,
    val clock: String,
    val text: String,
    val awayScore: Int,
    val homeScore: Int,
)

data class PregameProb(
    val homePct: Double,
    val awayPct: Double,
)

data class EspnEvent(
    val eventId: String,
    val startTimeMs: Long,
    val leaguePath: String,
    val homeName: String,
    val awayName: String,
    val homeKey: String?,
    val awayKey: String?,
    val homeScore: Int?,
    val awayScore: Int?,
    val homeLinescores: List<Int>,
    val awayLinescores: List<Int>,
    val statusName: String,
    val homeLogo: String? = null,
    val awayLogo: String? = null,
    val statusDetail: String = "",
    val homeRecordSummary: String? = null,
    val awayRecordSummary: String? = null,
    val seriesHomeWins: Int? = null,
    val seriesAwayWins: Int? = null,
    val homeTeamId: String = "",
    val awayTeamId: String = "",
)

data class EspnTeamStanding(
    val teamKey: String,
    val conferenceLabel: String,
    val rank: Int?,
    val wins: Int?,
    val losses: Int?,
    val winPct: Double? = null,
    val gamesBack: String? = null,
    val logoUrl: String? = null,
    val abbr: String = "",
)

data class LeagueStandingRow(
    val teamKey: String?,
    val espnTeamId: String,
    val nameCn: String,
    val nameEn: String,
    val abbr: String,
    val logoUrl: String?,
    val groupLabel: String,
    val rank: Int,
    val wins: Int,
    val losses: Int,
    val draws: Int,
    val played: Int,
    val winPct: Double?,
    val gamesBack: String?,
    val points: Int?,
    val goalDiff: Int?,
    val streak: String?,
)

data class TeamBoxPlayer(
    val athleteId: String,
    val name: String,
    val jersey: String,
    val headshotUrl: String?,
    val starter: Boolean,
    val didNotPlay: Boolean,
    val stats: List<String>,
    val nameCn: String? = null,
)

data class TeamBoxScore(
    val teamEspnId: String,
    val teamName: String,
    val teamLogoUrl: String?,
    val homeAway: String,
    val columns: List<String>,
    val players: List<TeamBoxPlayer>,
    val totals: List<String>,
)

data class AthleteSeasonStat(
    val athleteId: String,
    val name: String,
    val teamKey: String?,
    val teamAbbr: String,
    val teamNameCn: String,
    val teamLogoUrl: String?,
    val headshotUrl: String?,
    val stats: Map<String, String>,
    val nameCn: String? = null,
)

data class HupuNbaDateGame(
    val gameId: String,
    val teamAName: String,
    val teamBName: String,
    val teamAScore: Int?,
    val teamBScore: Int?,
    val statusText: String,
)

data class HupuLivePlay(
    val id: Long,
    val quarter: Int,
    val clock: String,
    val team: String,
    val text: String,
    val score: String,
    val important: Boolean,
    val note: Boolean,
)

data class HupuPlayByPlay(
    val awayName: String,
    val homeName: String,
    val awayQuarters: List<Int>,
    val homeQuarters: List<Int>,
    val awayTotal: Int?,
    val homeTotal: Int?,
    val plays: List<HupuLivePlay>,
)

data class TeamStatItem(
    val key: String,
    val label: String,
    val homeText: String,
    val awayText: String,
    val homeVal: Double,
    val awayVal: Double,
)

data class WinProbSummary(
    val eventId: String,
    val points: List<WinProbPoint>,
    val plays: List<PlayEvent>,
    val modelPrediction: PregameProb?,
    val finalHomeScore: Int?,
    val finalAwayScore: Int?,
    val homeLinescores: List<Int>,
    val awayLinescores: List<Int>,
    val playerBoxes: List<TeamBoxScore> = emptyList(),
    val teamStats: List<TeamStatItem> = emptyList(),
)

data class NbaPlayerProfile(
    val athleteId: String = "",
    val nameEn: String = "",
    val jersey: String = "",
    val position: String = "",
    val heightText: String = "",
    val weightText: String = "",
    val teamEspnId: String = "",
    val teamNameCn: String = "",
    val headshotUrl: String? = null,
)

data class NbaPlayerSeasonAverages(
    val seasonLabel: String = "",
    val stats: Map<String, String> = emptyMap(),
)

data class NbaPlayerGameLogItem(
    val eventId: String = "",
    val gameDateMs: Long = 0L,
    val dateLabel: String = "",
    val isHome: Boolean = false,
    val opponentNameCn: String = "",
    val opponentAbbr: String = "",
    val resultTag: String = "",
    val ownScore: Int? = null,
    val oppScore: Int? = null,
    val scoreText: String = "",
    val pts: Int = 0,
    val reb: Int = 0,
    val ast: Int = 0,
    val fgText: String = "—",
    val minText: String = "—",
)

data class NbaPlayerDetail(
    val profile: NbaPlayerProfile? = null,
    val averages: NbaPlayerSeasonAverages = NbaPlayerSeasonAverages(),
    val recentGames: List<NbaPlayerGameLogItem> = emptyList(),
)

data class NbaRosterPlayer(
    val athleteId: String = "",
    val nameEn: String = "",
    val jersey: String = "",
    val positionAbbr: String = "",
    val positionName: String = "",
    val heightText: String = "",
    val weightText: String = "",
    val headshotUrl: String? = null,
)
