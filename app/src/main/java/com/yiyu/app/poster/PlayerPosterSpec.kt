package com.yiyu.app.poster

import com.yiyu.app.data.EspnMatchMapping
import com.yiyu.app.data.MatchStatus
import com.yiyu.app.data.NbaPlayerProfile
import com.yiyu.app.data.NbaPlayerSeasonAverages
import com.yiyu.app.data.PlayerTeamExtraLogic
import com.yiyu.app.data.TeamBoxPlayer
import com.yiyu.app.data.TeamBoxScore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

fun boxStat(box: TeamBoxScore, player: TeamBoxPlayer, key: String): String {
    val idx = box.columns.indexOf(key)
    if (idx < 0 || idx >= player.stats.size) return "—"
    val v = player.stats[idx].trim()
    return if (v.isEmpty() || v == "DNP" || v.startsWith("—")) "—" else v
}

data class PlayerSinglePosterData(
    val name: String,
    val subLine: String,
    val teamName: String,
    val logoUrl: String?,
    val avatarUrl: String?,
    val isWin: Boolean?,
    val pts: String,
    val reb: String,
    val ast: String,
    val stl: String,
    val blk: String,
    val tov: String,
    val fg: String,
    val tp: String,
    val ft: String,
    val bottomText: String,
    val hasDefRow: Boolean,
    val homeName: String = "",
    val awayName: String = "",
    val homeLogoUrl: String? = null,
    val awayLogoUrl: String? = null,
    val centerText: String = "",
    val statusText: String = "",
    val isPre: Boolean = false,
    val isLive: Boolean = false,
    val playerIsHome: Boolean = true,
    val playerResultText: String? = null,
)

fun buildPlayerSingleData(
    box: TeamBoxScore,
    p: TeamBoxPlayer,
    homeName: String,
    awayName: String,
    homeScore: Int?,
    awayScore: Int?,
    homeNameCnMapHint: String = "",
    status: MatchStatus = MatchStatus.FINISHED,
    homeLogoUrl: String? = null,
    awayLogoUrl: String? = null,
    startTimeMs: Long = 0L,
    liveStageText: String? = null,
    statusDesc: String = "",
): PlayerSinglePosterData {
    val fallbackTeam = if (box.homeAway == "home") homeName else awayName
    val teamName = box.teamName.trim().ifBlank { fallbackTeam }
    val jerseyPart = if (p.jersey.isNotBlank()) "#${p.jersey.trim()}" else ""
    val subLine = listOf(teamName, jerseyPart).filter { it.isNotBlank() }.joinToString(" ").ifBlank { teamName }
    val name = p.nameCn?.takeIf { it.isNotBlank() } ?: p.name.ifBlank { "球员" }
    val isPre = status == MatchStatus.NOT_STARTED
    val isLive = status == MatchStatus.LIVE
    val playerIsHome = box.homeAway == "home"
    val isWin: Boolean? = if (status == MatchStatus.FINISHED && homeScore != null && awayScore != null) {
        val own = if (playerIsHome) homeScore else awayScore
        val opp = if (playerIsHome) awayScore else homeScore
        when {
            own > opp -> true
            own < opp -> false
            else -> null
        }
    } else {
        null
    }
    val playerResultText: String? = when (isWin) {
        true -> "胜"
        false -> "负"
        null -> null
    }
    val hmFormat = SimpleDateFormat("HH:mm", Locale.CHINA).apply {
        timeZone = TimeZone.getTimeZone("Asia/Shanghai")
    }
    val centerText = when {
        isPre -> if (startTimeMs > 0L) hmFormat.format(Date(startTimeMs)) else "--:--"
        homeScore != null && awayScore != null -> "$homeScore:$awayScore"
        else -> "VS"
    }
    val statusText = when (status) {
        MatchStatus.NOT_STARTED -> "未开始"
        MatchStatus.FINISHED -> "完赛"
        MatchStatus.LIVE -> liveStageText?.takeIf { it.isNotBlank() } ?: statusDesc.ifBlank { "直播中" }
        else -> statusDesc.ifBlank { "待定" }
    }
    val pts = boxStat(box, p, "PTS")
    val reb = boxStat(box, p, "REB")
    val ast = boxStat(box, p, "AST")
    val stl = boxStat(box, p, "STL")
    val blk = boxStat(box, p, "BLK")
    val tov = boxStat(box, p, "TO")
    val hasDefRow = listOf(stl, blk, tov).any { it != "—" }
    val minText = boxStat(box, p, "MIN")
    val pm = boxStat(box, p, "+/-")
    val bottomText = "出场时间 $minText" + if (pm != "—") " · 正负值 $pm" else ""
    return PlayerSinglePosterData(
        name = name,
        subLine = subLine,
        teamName = teamName,
        logoUrl = box.teamLogoUrl,
        avatarUrl = p.headshotUrl,
        isWin = isWin,
        pts = pts,
        reb = reb,
        ast = ast,
        stl = stl,
        blk = blk,
        tov = tov,
        fg = boxStat(box, p, "FG"),
        tp = boxStat(box, p, "3PT"),
        ft = boxStat(box, p, "FT"),
        bottomText = bottomText,
        hasDefRow = hasDefRow,
        homeName = homeName.trim(),
        awayName = awayName.trim(),
        homeLogoUrl = homeLogoUrl,
        awayLogoUrl = awayLogoUrl,
        centerText = centerText,
        statusText = statusText,
        isPre = isPre,
        isLive = isLive,
        playerIsHome = playerIsHome,
        playerResultText = playerResultText,
    )
}

data class PlayerSeasonPosterData(
    val name: String,
    val subLine: String,
    val logoUrl: String?,
    val avatarUrl: String?,
    val seasonLabel: String,
    val ppg: String,
    val rpg: String,
    val apg: String,
    val stl: String,
    val blk: String,
    val tov: String,
    val fg: String,
    val tp: String,
    val ft: String,
    val infoLine: String,
    val hasDefRow: Boolean,
)

private fun pctPosterText(raw: String?): String {
    val s = raw?.trim().orEmpty()
    if (s.isEmpty() || s == "—") return "—"
    return if (s.endsWith("%")) s else "$s%"
}

fun buildPlayerSeasonData(
    profile: NbaPlayerProfile?,
    averages: NbaPlayerSeasonAverages,
    displayName: String,
    seasonLabelOverride: String = "",
): PlayerSeasonPosterData {
    val stats = averages.stats
    val name = displayName.trim().ifBlank { profile?.nameEn?.takeIf { it.isNotBlank() } ?: "球员" }
    val subLine = listOf(
        profile?.teamNameCn.orEmpty(),
        profile?.jersey?.takeIf { it.isNotBlank() }?.let { "#${it.trim()}" }.orEmpty(),
        EspnMatchMapping.playerPositionCn(profile?.position).orEmpty(),
    ).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "NBA 球员" }
    fun nonBlankOrDash(v: String?): String = v?.trim()?.takeIf { it.isNotBlank() } ?: "—"
    val ppg = nonBlankOrDash(stats["avgPoints"])
    val rpg = nonBlankOrDash(stats["avgRebounds"])
    val apg = nonBlankOrDash(stats["avgAssists"])
    val stl = nonBlankOrDash(stats["avgSteals"])
    val blk = nonBlankOrDash(stats["avgBlocks"])
    val tov = stats["avgTurnovers"]?.takeIf { it.isNotBlank() } ?: stats["turnovers"]?.takeIf { it.isNotBlank() } ?: "—"
    val hasDefRow = listOf(stl, blk, tov).any { it != "—" }
    val infoParts = ArrayList<String>()
    profile?.heightText?.trim()?.takeIf { it.isNotEmpty() && it != "—" }?.let { infoParts.add(it) }
    profile?.weightText?.trim()?.takeIf { it.isNotEmpty() && it != "—" }?.let { infoParts.add(it) }
    if ((profile?.experienceYears ?: 0) > 0) infoParts.add("球龄 ${profile!!.experienceYears} 年")
    val infoLine = if (infoParts.isNotEmpty()) infoParts.joinToString(" · ") else "出场 ${nonBlankOrDash(stats["gamesPlayed"])} 场"
    return PlayerSeasonPosterData(
        name = name,
        subLine = subLine,
        logoUrl = profile?.teamLogoUrl,
        avatarUrl = profile?.headshotUrl,
        seasonLabel = seasonLabelOverride.ifBlank { averages.seasonLabel },
        ppg = ppg,
        rpg = rpg,
        apg = apg,
        stl = stl,
        blk = blk,
        tov = tov,
        fg = pctPosterText(stats["fieldGoalPct"]),
        tp = pctPosterText(stats["threePointFieldGoalPct"]),
        ft = pctPosterText(stats["freeThrowPct"]),
        infoLine = infoLine,
        hasDefRow = hasDefRow,
    )
}

fun computePlayerDetailBoxHeight(hasDefRow: Boolean): Int {
    val rowsH = if (hasDefRow) 96 + 24 + 96 else 96
    return 20 + rowsH + 10 + 44 + 16
}

const val PLAYER_SEASON_HEAT_BOX_H: Int = 918

fun hasValidShareHeat(data: PlayerTeamExtraLogic.ShootHeatmapData?): Boolean {
    if (data == null) return false
    for (i in 0 until 14) {
        val z = data.zoneAt(i) ?: continue
        if ((z.fgs.toIntOrNull() ?: 0) > 0) return true
    }
    return false
}

fun buildPlayerSeasonHeights(hasDefRow: Boolean, hasHeat: Boolean): List<Int> =
    listOf(196, computePlayerDetailBoxHeight(hasDefRow)) + if (hasHeat) listOf(PLAYER_SEASON_HEAT_BOX_H) else emptyList()

data class SeasonShareFilter(
    val avgYear: Int,
    val regular: Boolean,
    val isCareerAvg: Boolean,
    val label: String,
)

fun resolveSeasonShareFilter(
    selectedTab: Int,
    selectedYear: Int?,
    statType: Int,
    careerYearConst: Int,
    curYear: Int,
    heatYear: Int,
    heatType: Int,
    dataYear: Int,
    dataStageType: Int,
): SeasonShareFilter {
    fun labelOf(y: Int, reg: Boolean): String =
        "${y - 1}-${(y % 100).toString().padStart(2, '0')} · " + (if (reg) "常规赛" else "季后赛")

    if (selectedTab == 1) {
        val reg = dataStageType == 2
        return SeasonShareFilter(avgYear = dataYear, regular = reg, isCareerAvg = false, label = labelOf(dataYear, reg))
    }
    if (selectedTab == 2) {
        val reg = heatType == 2
        return SeasonShareFilter(avgYear = heatYear, regular = reg, isCareerAvg = false, label = labelOf(heatYear, reg))
    }
    val reg = statType == 2
    if (selectedYear != null && selectedYear != careerYearConst) {
        return SeasonShareFilter(avgYear = selectedYear, regular = reg, isCareerAvg = false, label = labelOf(selectedYear, reg))
    }
    if (selectedYear == careerYearConst) {
        return SeasonShareFilter(avgYear = heatYear, regular = reg, isCareerAvg = true, label = "生涯场均（不附单季热图）")
    }
    return SeasonShareFilter(avgYear = curYear, regular = reg, isCareerAvg = false, label = labelOf(curYear, reg))
}
