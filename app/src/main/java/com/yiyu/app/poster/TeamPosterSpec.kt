package com.yiyu.app.poster

import com.yiyu.app.data.EspnEvent
import com.yiyu.app.data.LeagueStandingRow
import com.yiyu.app.data.TeamDetailLogic
import com.yiyu.app.data.TeamSeasonLeaders
import com.yiyu.app.data.TeamSeasonProfileStats
import java.util.Locale
import kotlin.math.roundToInt

const val TEAM_W_BG: Long = 0xFFE8F5ECL
const val TEAM_W_FG: Long = 0xFF1F7A45L
const val TEAM_L_BG: Long = 0xFFECEFF4L

data class TeamSeasonCell(val label: String, val valueText: String)

data class TeamPosterGame(val result: String, val scoreText: String, val isHome: Boolean, val oppName: String, val oppLogoUrl: String?)

data class TeamPosterLeader(val label: String, val valueText: String, val name: String, val headshotUrl: String?)

fun formatTeamMetric(v: Double?, pct: Boolean): String? {
    if (v == null) return null
    return if (pct) "${v.coerceIn(0.0, 100.0).roundToInt()}%" else String.format(Locale.US, "%.1f", v)
}

fun buildTeamSeasonCells(profile: TeamSeasonProfileStats?): List<TeamSeasonCell> {
    if (profile == null) return emptyList()
    val candidates = listOf(
        Triple("场均得分", profile.avgPoints, false),
        Triple("场均失分", profile.avgPointsAgainst, false),
        Triple("投篮命中率", profile.fieldGoalPct, true),
        Triple("场均篮板", profile.avgRebounds, false),
        Triple("场均助攻", profile.avgAssists, false),
        Triple("场均抢断", profile.avgSteals, false),
        Triple("场均盖帽", profile.avgBlocks, false),
    )
    return candidates.mapNotNull { (label, value, isPct) ->
        formatTeamMetric(value, isPct)?.let { TeamSeasonCell(label, it) }
    }.take(6)
}

fun buildTeamLastFiveDetail(schedule: List<EspnEvent>, espnTeamId: String, teamNameHint: String = ""): List<TeamPosterGame> {
    data class WlEntry(val startMs: Long, val game: TeamPosterGame)

    val finished = schedule.filter { e ->
        val isFinal = e.statusState.equals("post", ignoreCase = true) ||
            e.statusName.startsWith("STATUS_FINAL") ||
            e.statusName == "STATUS_FULL_TIME"
        isFinal && e.homeScore != null && e.awayScore != null
    }

    val entries = ArrayList<WlEntry>()
    for (e in finished) {
        val hasIds = e.homeTeamId.isNotBlank() || e.awayTeamId.isNotBlank()
        var isHome = false
        var isAway = false
        if (hasIds && espnTeamId.isNotBlank()) {
            isHome = e.homeTeamId == espnTeamId
            isAway = e.awayTeamId == espnTeamId
        }
        if (!isHome && !isAway) {
            val hint = teamNameHint.replace(" ", "").trim()
            if (hint.isNotEmpty()) {
                val hNorm = e.homeName.replace(" ", "")
                val aNorm = e.awayName.replace(" ", "")
                isHome = hNorm.contains(hint)
                isAway = aNorm.contains(hint)
            }
        }
        if (!isHome && !isAway) continue
        val hs = e.homeScore ?: continue
        val as_ = e.awayScore ?: continue
        val own = if (isHome) hs else as_
        val opp = if (isHome) as_ else hs
        val tag = when {
            own > opp -> "W"
            own < opp -> "L"
            else -> "D"
        }
        val rawOpp = if (isHome) e.awayName else e.homeName
        val oppKey = if (isHome) e.awayKey else e.homeKey
        val game = TeamPosterGame(
            result = tag,
            scoreText = "$own:$opp",
            isHome = isHome,
            oppName = shortPosterText(TeamDetailLogic.teamShortCn(rawOpp, oppKey).ifBlank { "对手" }, 4),
            oppLogoUrl = if (isHome) e.awayLogo else e.homeLogo,
        )
        entries.add(WlEntry(e.startTimeMs, game))
    }
    return entries.sortedBy { it.startMs }.takeLast(5).map { it.game }
}

fun buildTeamLastFive(schedule: List<EspnEvent>, espnTeamId: String, teamNameHint: String = ""): List<String> =
    buildTeamLastFiveDetail(schedule, espnTeamId, teamNameHint).map { it.result }

fun teamLastFiveSummary(games: List<TeamPosterGame>): String {
    val w = games.count { it.result == "W" }
    val l = games.count { it.result == "L" }
    val d = games.count { it.result == "D" }
    return if (d > 0) "${w}胜${d}平${l}负" else "${w}胜${l}负"
}

fun buildTeamPosterLeaders(leaders: TeamSeasonLeaders?): List<TeamPosterLeader> {
    if (leaders == null || leaders.isEmpty) return emptyList()
    val candidates = listOf(
        "得分" to leaders.points,
        "篮板" to leaders.rebounds,
        "助攻" to leaders.assists,
    )
    return candidates.mapNotNull { (label, item) ->
        if (item == null || item.valueText.isBlank()) return@mapNotNull null
        val rawName = item.nameCn.trim().ifBlank { item.nameEn.trim() }
        TeamPosterLeader(
            label = label,
            valueText = item.valueText.trim(),
            name = shortPosterText(TeamDetailLogic.shortLabel(rawName).ifBlank { "球员" }, 8),
            headshotUrl = item.headshotUrl,
        )
    }
}

fun buildTeamRecordCapsule(st: LeagueStandingRow?): String {
    if (st != null && (st.rank > 0 || st.wins > 0 || st.losses > 0)) {
        val g = st.groupLabel.trim()
        val rankPart = if (st.rank > 0) {
            if (g.isNotEmpty()) "${g}第 ${st.rank}" else "第 ${st.rank}"
        } else {
            ""
        }
        val recordPart = if (st.draws > 0) "${st.wins}胜${st.draws}平${st.losses}负" else "${st.wins}胜${st.losses}负"
        return if (rankPart.isNotEmpty()) "$rankPart · $recordPart" else recordPart
    }
    return "赛季球队档案"
}

data class TeamSeasonPosterLayout(
    val canvasWidth: Int,
    val canvasHeight: Int,
    val card: PosterBox,
    val innerLeft: Int,
    val innerWidth: Int,
    val topBox: PosterBox,
    val headBox: PosterBox,
    val gridBox: PosterBox?,
    val wlBox: PosterBox?,
    val footerY: Int,
    val cardBottom: Int,
    val leadersBox: PosterBox? = null,
)

fun computeTeamSeasonPosterLayout(cellCount: Int, wlCount: Int, leaderCount: Int = 0): TeamSeasonPosterLayout {
    val innerLeft = 80
    val innerW = 920
    val topBox = PosterBox(80, 80, 920, 52)
    val headBox = PosterBox(80, topBox.bottom + 36, 920, 180)
    val startY = headBox.bottom + 32

    val kinds = mutableListOf<String>()
    val heights = mutableListOf<Int>()
    if (cellCount > 0) {
        val rows = (cellCount + 2) / 3
        kinds.add("grid")
        heights.add(rows * 164 + 8)
    }
    if (leaderCount > 0) {
        kinds.add("leaders")
        heights.add(292)
    }
    if (wlCount > 0) {
        kinds.add("wl")
        heights.add(216)
    }

    val stack = computePosterStack(left = innerLeft, width = innerW, startY = startY, sectionHeights = heights)
    var gridBox: PosterBox? = null
    var leadersBox: PosterBox? = null
    var wlBox: PosterBox? = null
    kinds.forEachIndexed { idx, kind ->
        when (kind) {
            "grid" -> gridBox = stack.boxes[idx]
            "leaders" -> leadersBox = stack.boxes[idx]
            "wl" -> wlBox = stack.boxes[idx]
        }
    }

    return TeamSeasonPosterLayout(
        canvasWidth = 1080,
        canvasHeight = stack.canvasHeight,
        card = PosterBox(36, 36, 1008, stack.cardBottom - 36),
        innerLeft = innerLeft,
        innerWidth = innerW,
        topBox = topBox,
        headBox = headBox,
        gridBox = gridBox,
        wlBox = wlBox,
        footerY = stack.footerY,
        cardBottom = stack.cardBottom,
        leadersBox = leadersBox,
    )
}
