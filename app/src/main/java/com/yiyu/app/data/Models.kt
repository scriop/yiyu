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
    val timeText: String? = null,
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
    data class Video(val url: String, val coverUrl: String? = null) : ContentBlock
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
    val quotePid: String = "",
)

data class FloorSubReply(
    val pid: String = "",
    val authorName: String = "JRs",
    val avatarUrl: String? = null,
    val isStarter: Boolean = false,
    val lights: Int = 0,
    val content: List<ContentBlock> = emptyList(),
    val quoteAuthor: String? = null,
    val createdAtText: String = "",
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
    val statusState: String = "",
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
    val lastTenRecord: String? = null,
    val homeRecord: String? = null,
    val awayRecord: String? = null,
    val avgPointsForText: String? = null,
    val avgPointsAgainstText: String? = null,
    val divisionRecord: String? = null,
    val conferenceRecord: String? = null,
    val divisionGroup: String? = null,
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
    val teamEspnId: String = "",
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

data class PlayByPlayListItem(
    val headerQuarter: Int? = null,
    val play: HupuLivePlay? = null,
)

data class TeamStatItem(
    val key: String,
    val label: String,
    val homeText: String,
    val awayText: String,
    val homeVal: Double,
    val awayVal: Double,
    val homeOreb: Double? = null,
    val awayOreb: Double? = null,
    val homeDreb: Double? = null,
    val awayDreb: Double? = null,
    val homeDetail: String? = null,
    val awayDetail: String? = null,
)

data class InjuryItem(
    val athleteName: String = "",
    val statusCn: String = "",
    val detailText: String = "",
    val returnDateLabel: String = "",
    val athleteId: String = "",
    val positionAbbr: String = "",
    val headshotUrl: String? = null,
)

data class TeamInjuries(
    val teamEspnId: String = "",
    val isHome: Boolean = false,
    val items: List<InjuryItem> = emptyList(),
)

data class GameInfoExtra(
    val venueName: String = "",
    val cityText: String = "",
    val attendance: Long? = null,
    val officialsText: String = "",
)

data class GameLeaderItem(
    val athleteId: String = "",
    val nameEn: String = "",
    val nameCn: String = "",
    val jersey: String = "",
    val headshotUrl: String? = null,
    val valueText: String = "",
    val subStatsText: String = "",
)

data class TeamLeaders(
    val teamEspnId: String = "",
    val isHome: Boolean = false,
    val points: GameLeaderItem? = null,
    val rebounds: GameLeaderItem? = null,
    val assists: GameLeaderItem? = null,
) {
    val isEmpty: Boolean get() = points == null && rebounds == null && assists == null
}

data class SeasonLeaderItem(
    val athleteId: String = "",
    val nameEn: String = "",
    val nameCn: String = "",
    val jersey: String = "",
    val headshotUrl: String? = null,
    val valueText: String = "",
    val subStatsText: String = "",
)

data class TeamSeasonLeaders(
    val teamEspnId: String = "",
    val points: SeasonLeaderItem? = null,
    val rebounds: SeasonLeaderItem? = null,
    val assists: SeasonLeaderItem? = null,
) {
    val isEmpty: Boolean get() = points == null && rebounds == null && assists == null
}

data class SeasonSeriesGame(
    val dateMs: Long = 0L,
    val dateLabel: String = "",
    val homeTeamId: String = "",
    val awayTeamId: String = "",
    val homeScore: Int = 0,
    val awayScore: Int = 0,
    val homeAbbr: String = "",
    val awayAbbr: String = "",
)

data class TeamSeasonProfileStats(
    val teamEspnId: String = "",
    val avgPoints: Double? = null,
    val avgPointsAgainst: Double? = null,
    val fieldGoalPct: Double? = null,
    val avgRebounds: Double? = null,
    val avgAssists: Double? = null,
    val avgBlocks: Double? = null,
    val avgSteals: Double? = null,
) {
    val hasAny: Boolean
        get() = avgPoints != null || avgPointsAgainst != null || fieldGoalPct != null ||
            avgRebounds != null || avgAssists != null || avgBlocks != null || avgSteals != null
}

data class TeamRecentGame(
    val eventId: String = "",
    val dateMs: Long = 0L,
    val dateLabel: String = "",
    val isHome: Boolean = false,
    val oppEspnId: String = "",
    val oppNameCn: String = "",
    val oppAbbr: String = "",
    val oppLogoUrl: String? = null,
    val ownScore: Int = 0,
    val oppScore: Int = 0,
    val isWin: Boolean = false,
) {
    val resultPrefix: String get() = if (isWin) "W" else "L"
    val resultScoreText: String get() = if (isWin) "$ownScore-$oppScore" else "$oppScore-$ownScore"
}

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
    val injuries: List<TeamInjuries> = emptyList(),
    val seasonSeriesSummary: String = "",
    val seasonSeriesItems: List<SeasonSeriesGame> = emptyList(),
    val gameInfo: GameInfoExtra? = null,
    val homeLeaders: TeamLeaders? = null,
    val awayLeaders: TeamLeaders? = null,
    val homeTeamEspnId: String = "",
    val awayTeamEspnId: String = "",
    val isCompleted: Boolean = false,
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
    val age: Int = 0,
    val experienceYears: Int = 0,
    val birthDate: String = "",
    val countryLabel: String = "",
    val draftYear: Int = 0,
    val draftRound: Int = 0,
    val draftPick: Int = 0,
    val teamLogoUrl: String? = null,
    val injuryStatus: String = "",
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
    val stl: Int = 0,
    val homeTeamId: String = "",
    val awayTeamId: String = "",
    val homeScoreInt: Int? = null,
    val awayScoreInt: Int? = null,
    val teamEspnId: String = "",
)

data class NbaPlayerCareerSeason(
    val seasonLabel: String = "",
    val seasonYear: Int = 0,
    val teamEspnId: String = "",
    val teamNameCn: String = "",
    val isTotal: Boolean = false,
    val stats: Map<String, String> = emptyMap(),
    val isCareer: Boolean = false,
)

data class NbaPlayerDetail(
    val profile: NbaPlayerProfile? = null,
    val averages: NbaPlayerSeasonAverages = NbaPlayerSeasonAverages(),
    val recentGames: List<NbaPlayerGameLogItem> = emptyList(),
    val averagesRanks: Map<String, Int> = emptyMap(),
    val careerSeasons: List<NbaPlayerCareerSeason> = emptyList(),
)

data class ShotPoint(
    val x: Float = 0f,
    val y: Float = 0f,
    val made: Boolean = false,
    val threePoint: Boolean = false,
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
    val age: Int = 0,
    val injuryStatus: String = "",
)

data class TeamRosterBundle(
    val coachName: String = "",
    val divisionLabel: String = "",
    val abbr: String = "",
    val players: List<NbaRosterPlayer> = emptyList(),
)
