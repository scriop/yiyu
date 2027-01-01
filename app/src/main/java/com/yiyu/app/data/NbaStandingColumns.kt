package com.yiyu.app.data

import java.util.Locale

data class NbaStandingColumn(val key: String, val header: String)

val NBA_STANDING_COLUMNS: List<NbaStandingColumn> = listOf(
    NbaStandingColumn("win", "胜"),
    NbaStandingColumn("loss", "负"),
    NbaStandingColumn("pct", "胜率"),
    NbaStandingColumn("gb", "胜差"),
    NbaStandingColumn("l10", "近10场"),
    NbaStandingColumn("home", "主场"),
    NbaStandingColumn("road", "客场"),
    NbaStandingColumn("pts", "得分"),
    NbaStandingColumn("opp", "失分"),
    NbaStandingColumn("diff", "净胜"),
)

fun avgPointDiffText(goalDiff: Int?, played: Int): String {
    if (goalDiff == null || played <= 0) return "—"
    val r = kotlin.math.round(goalDiff.toDouble() / played * 10.0) / 10.0
    if (kotlin.math.abs(r) < 0.05) return "0.0"
    return if (r > 0) String.format(Locale.US, "+%.1f", r) else String.format(Locale.US, "%.1f", r)
}

private fun orDash(s: String?): String = if (s.isNullOrBlank()) "—" else s

fun nbaStandingColumnValues(row: LeagueStandingRow): List<String> = listOf(
    row.wins.toString(),
    row.losses.toString(),
    row.winPct?.let { String.format(Locale.US, "%.1f", it) + "%" } ?: "—",
    orDash(row.gamesBack),
    orDash(row.lastTenRecord),
    orDash(row.homeRecord),
    orDash(row.awayRecord),
    orDash(row.avgPointsForText),
    orDash(row.avgPointsAgainstText),
    avgPointDiffText(row.goalDiff, row.played),
)

val NBA_STANDING_COLUMNS_EXTENDED: List<NbaStandingColumn> = listOf(
    NbaStandingColumn("win", "胜"),
    NbaStandingColumn("loss", "负"),
    NbaStandingColumn("pct", "胜率"),
    NbaStandingColumn("gb", "胜差"),
    NbaStandingColumn("home", "主场"),
    NbaStandingColumn("road", "客场"),
    NbaStandingColumn("div", "赛区内"),
    NbaStandingColumn("conf", "联盟内"),
    NbaStandingColumn("pts", "得分"),
    NbaStandingColumn("opp", "失分"),
    NbaStandingColumn("diff", "净胜"),
    NbaStandingColumn("strk", "走势"),
    NbaStandingColumn("l10", "近10场"),
)

fun nbaStandingExtendedColumnValues(row: LeagueStandingRow): List<String> = listOf(
    row.wins.toString(),
    row.losses.toString(),
    row.winPct?.let { String.format(Locale.US, "%.1f", it) + "%" } ?: "—",
    orDash(row.gamesBack),
    orDash(row.homeRecord),
    orDash(row.awayRecord),
    orDash(row.divisionRecord),
    orDash(row.conferenceRecord),
    orDash(row.avgPointsForText),
    orDash(row.avgPointsAgainstText),
    avgPointDiffText(row.goalDiff, row.played),
    orDash(row.streak),
    orDash(row.lastTenRecord),
)
