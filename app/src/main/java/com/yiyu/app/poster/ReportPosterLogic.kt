package com.yiyu.app.poster

import com.yiyu.app.data.MatchItem
import com.yiyu.app.data.MatchStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private fun reportClockHm(ms: Long): String {
    val sdf = SimpleDateFormat("HH:mm", Locale.CHINA)
    sdf.timeZone = TimeZone.getTimeZone("Asia/Shanghai")
    return sdf.format(Date(ms))
}

fun shortLeagueLabelOf(leagueName: String, leagueIntro: String = ""): String {
    val base = leagueIntro.ifBlank { leagueName }.trim().ifBlank { "赛事" }
    val stripped = when {
        base.endsWith("常规赛") && base.length > 3 -> base.removeSuffix("常规赛")
        base.endsWith("联赛") && base.length > 2 -> base.removeSuffix("联赛")
        else -> base
    }.ifBlank { base }
    return if (stripped.length > 6) stripped.take(6) else stripped
}

fun buildLeagueChips(matches: List<MatchItem>): List<String> =
    listOf("全部") + matches.map { shortLeagueLabelOf(it.leagueName, it.leagueIntro) }.distinct()

fun filterReportByLeague(matches: List<MatchItem>, leagueChip: String): List<MatchItem> =
    if (leagueChip == "全部") matches else matches.filter { shortLeagueLabelOf(it.leagueName, it.leagueIntro) == leagueChip }

fun toggleMatchInSelection(currentIds: List<String>, matchId: String, maxTotal: Int = 12): Pair<List<String>, String?> {
    if (matchId in currentIds) return Pair(currentIds.filter { it != matchId }, null)
    if (currentIds.size >= maxTotal) return Pair(currentIds, "战报最多选 12 场，请先取消部分场次")
    return Pair((currentIds + matchId).distinct(), null)
}

fun toggleSelectAllVisible(currentIds: List<String>, visibleIds: List<String>, maxTotal: Int = 12): Pair<List<String>, String?> {
    val curSet = currentIds.toSet()
    if (visibleIds.isNotEmpty() && visibleIds.all { it in curSet }) {
        val visSet = visibleIds.toSet()
        return Pair(currentIds.filter { it !in visSet }, null)
    }
    val out = ArrayList(currentIds.distinct())
    var hitLimit = false
    for (id in visibleIds) {
        if (id in out) continue
        if (out.size >= maxTotal) {
            hitLimit = true
            break
        }
        out.add(id)
    }
    return Pair(out, if (hitLimit) "已达 12 场战报上限" else null)
}

data class ReportRowItem(
    val matchId: String,
    val leagueShort: String,
    val homeName: String,
    val awayName: String,
    val homeLogoUrl: String?,
    val awayLogoUrl: String?,
    val centerText: String,
    val statusText: String,
    val isLive: Boolean,
    val isScore: Boolean = false,
)

fun buildReportRows(matchesInCandidateOrder: List<MatchItem>, selectedIds: Set<String>): List<ReportRowItem> {
    return matchesInCandidateOrder
        .distinctBy { it.matchId }
        .filter { it.matchId in selectedIds }
        .take(12)
        .map { m ->
            val isPre = m.status == MatchStatus.NOT_STARTED
            val center = if (isPre) reportClockHm(m.startTimeMs) else "${m.home.score ?: 0}:${m.away.score ?: 0}"
            val statusText = when (m.status) {
                MatchStatus.NOT_STARTED -> "未开始"
                MatchStatus.FINISHED -> "完赛"
                MatchStatus.LIVE -> m.liveStageText?.takeIf { s -> s.isNotBlank() } ?: m.statusDesc.ifBlank { "直播中" }
                else -> m.statusDesc
            }
            ReportRowItem(
                matchId = m.matchId,
                leagueShort = shortLeagueLabelOf(m.leagueName, m.leagueIntro),
                homeName = m.home.name,
                awayName = m.away.name,
                homeLogoUrl = m.home.logoUrl,
                awayLogoUrl = m.away.logoUrl,
                centerText = center,
                statusText = statusText,
                isLive = m.status == MatchStatus.LIVE,
                isScore = !isPre && m.home.score != null && m.away.score != null,
            )
        }
}

fun computeReportPosterHeight(rowCount: Int): Int {
    val listH = 32 + rowCount.coerceAtLeast(0) * 116
    val stack = computePosterStack(left = 80, width = 920, startY = 220, sectionHeights = listOf(listH))
    return stack.canvasHeight
}
