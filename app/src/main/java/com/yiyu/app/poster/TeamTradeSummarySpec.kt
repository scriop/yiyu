package com.yiyu.app.poster

import com.yiyu.app.data.TradeHubEntry
import com.yiyu.app.data.TradeHubLogic
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class TeamTradeSummaryTrade(
    val aKey: String = "",
    val aCn: String = "",
    val aLogo: String? = null,
    val aGets: List<String> = emptyList(),
    val bKey: String = "",
    val bCn: String = "",
    val bLogo: String? = null,
    val bGets: List<String> = emptyList(),
    val dateLabel: String = "",
)

data class TeamTradeSummaryRumor(
    val timeLabel: String = "",
    val text: String = "",
    val isTranslated: Boolean = true,
)

data class TeamTradeSummaryPosterData(
    val teamKey: String,
    val teamCn: String,
    val teamLogoUrl: String?,
    val daysLeft: Int?,
    val tradeCount: Int,
    val shamsCount: Int,
    val officialCount: Int,
    val trades: List<TeamTradeSummaryTrade>,
    val rumors: List<TeamTradeSummaryRumor>,
    val anyTranslated: Boolean,
)

private fun summaryDateText(ms: Long, pattern: String): String {
    if (ms <= 0L) return ""
    return SimpleDateFormat(pattern, Locale.CHINA).apply {
        timeZone = TimeZone.getTimeZone("Asia/Shanghai")
    }.format(Date(ms))
}

fun buildTeamTradeSummaryData(
    teamKey: String,
    teamCn: String,
    teamLogoUrl: String?,
    trades: List<TradeHubEntry>,
    shams: List<TradeHubEntry>,
    translations: Map<String, String>,
    daysLeft: Int?,
    maxTrades: Int = 4,
    maxShams: Int = 3,
): TeamTradeSummaryPosterData? {
    val relatedTrades = trades
        .filter { it.entryType == "trade" && (it.teamAKey == teamKey || it.teamBKey == teamKey) }
        .sortedByDescending { it.timeMs }
    val tradeCount = relatedTrades.size
    val officialCount = trades.count { it.entryType == "official_other" && (it.teamAKey == teamKey || it.teamBKey == teamKey) }
    val relatedShams = shams
        .filter { it.entryType == "shams" && teamKey in it.relatedTeamKeys }
        .sortedByDescending { it.timeMs }
    val shamsCount = relatedShams.size

    val tradeItems = relatedTrades.take(maxTrades.coerceAtLeast(0)).map { t ->
        TeamTradeSummaryTrade(
            aKey = t.teamAKey,
            aCn = t.teamACn.ifBlank { t.teamAKey },
            aLogo = t.teamALogo ?: t.teamAKey.takeIf { it.isNotBlank() }?.let { TradeHubLogic.nbaLogoUrlForKey(it) },
            aGets = t.teamAGets,
            bKey = t.teamBKey,
            bCn = t.teamBCn.ifBlank { t.teamBKey },
            bLogo = t.teamBLogo ?: t.teamBKey.takeIf { it.isNotBlank() }?.let { TradeHubLogic.nbaLogoUrlForKey(it) },
            bGets = t.teamBGets,
            dateLabel = summaryDateText(t.timeMs, "yyyy年M月d日"),
        )
    }
    val rumorItems = relatedShams.take(maxShams.coerceAtLeast(0)).mapNotNull { e ->
        val zh = translations[e.id]?.takeIf { s -> s.isNotBlank() }
        val text = (zh ?: e.rawText.trim()).trim()
        if (text.isEmpty()) {
            null
        } else {
            TeamTradeSummaryRumor(
                timeLabel = summaryDateText(e.timeMs, "M月d日 HH:mm"),
                text = text,
                isTranslated = zh != null,
            )
        }
    }
    if (tradeItems.isEmpty() && rumorItems.isEmpty()) return null
    return TeamTradeSummaryPosterData(
        teamKey = teamKey,
        teamCn = teamCn,
        teamLogoUrl = teamLogoUrl ?: TradeHubLogic.nbaLogoUrlForKey(teamKey),
        daysLeft = daysLeft,
        tradeCount = tradeCount,
        shamsCount = shamsCount,
        officialCount = officialCount,
        trades = tradeItems,
        rumors = rumorItems,
        anyTranslated = rumorItems.any { it.isTranslated },
    )
}

fun teamTradeAssetLines(raw: List<String>): List<String> {
    val cleaned = raw.map { it.trim() }.filter { it.isNotEmpty() }
    return if (cleaned.size <= 3) cleaned else cleaned.take(3) + "等 ${cleaned.size - 3} 项"
}

fun teamTradeItemHeight(lineCount: Int): Int = 126 + maxOf(lineCount, 1) * 50

data class TeamTradeSummaryLayout(
    val headBox: PosterBox,
    val statsBox: PosterBox,
    val tradesBox: PosterBox?,
    val rumorsBox: PosterBox?,
    val footerY: Int,
    val cardBottom: Int,
    val canvasHeight: Int,
)

fun computeTeamTradeSummaryLayout(
    tradeItemHeights: List<Int>,
    tradesHasOverflowNote: Boolean,
    rumorLineCounts: List<Int>,
): TeamTradeSummaryLayout {
    val headH = 196
    val statsH = 156
    val hasTrades = tradeItemHeights.isNotEmpty()
    val hasRumors = rumorLineCounts.isNotEmpty()
    val tradesH = if (hasTrades) {
        84 + tradeItemHeights.sum() + maxOf(0, tradeItemHeights.size - 1) * 20 +
            (if (tradesHasOverflowNote) 36 else 0) + 20
    } else {
        0
    }
    val rumorsH = if (hasRumors) {
        76 + rumorLineCounts.sumOf { it * 46 } + maxOf(0, rumorLineCounts.size - 1) * 24 + 24
    } else {
        0
    }
    val heights = ArrayList<Int>()
    heights.add(headH)
    heights.add(statsH)
    if (hasTrades) heights.add(tradesH)
    if (hasRumors) heights.add(rumorsH)
    val stack = computePosterStack(left = 80, width = 920, startY = 84, sectionHeights = heights, footerGapPx = 78)
    var bi = 0
    val headBox = stack.boxes[bi++]
    val statsBox = stack.boxes[bi++]
    val tradesBox = if (hasTrades) stack.boxes[bi++] else null
    val rumorsBox = if (hasRumors) stack.boxes[bi] else null
    return TeamTradeSummaryLayout(
        headBox = headBox,
        statsBox = statsBox,
        tradesBox = tradesBox,
        rumorsBox = rumorsBox,
        footerY = stack.footerY,
        cardBottom = stack.cardBottom,
        canvasHeight = stack.canvasHeight,
    )
}
