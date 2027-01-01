package com.yiyu.app.poster

data class TradeSimPosterPlayer(
    val name: String = "",
    val salaryText: String = "",
    val headshotUrl: String? = null,
    val kind: String = "player",
    val badge: String = "",
)

data class TradeSimPosterData(
    val leftTeamName: String,
    val leftLogoUrl: String?,
    val rightTeamName: String,
    val rightLogoUrl: String?,
    val leftGets: List<TradeSimPosterPlayer> = emptyList(),
    val rightGets: List<TradeSimPosterPlayer> = emptyList(),
    val leftSentText: String = "",
    val leftGetText: String = "",
    val leftNetText: String = "",
    val leftNetPositive: Boolean = false,
    val rightSentText: String = "",
    val rightGetText: String = "",
    val rightNetText: String = "",
    val rightNetPositive: Boolean = false,
    val draftText: String = "",
    val taxLineText: String = "",
    val noteText: String = "",
    val verdictText: String = "规则校验通过",
    val verdictPassed: Boolean = true,
    val verdictWarn: Boolean = false,
    val failReasons: List<String> = emptyList(),
)

data class TradeSimPosterLayout(
    val canvasWidth: Int,
    val canvasHeight: Int,
    val card: PosterBox,
    val headBox: PosterBox,
    val chipsBox: PosterBox,
    val netBox: PosterBox,
    val footerY: Int,
    val cardBottom: Int,
)

fun computeTradeSimPosterLayout(leftCount: Int, rightCount: Int, reasonCount: Int = 0): TradeSimPosterLayout {
    val maxRows = maxOf(leftCount, rightCount).coerceAtLeast(1)
    val chipsH = 220 + maxRows * 104
    val netH = if (reasonCount > 0) 390 + reasonCount * 64 else 380
    val stack = computePosterStack(
        left = 80,
        width = 920,
        startY = 80,
        sectionHeights = listOf(208, chipsH, netH),
    )
    val card = PosterBox(36, 36, 1008, stack.cardBottom - 36)
    return TradeSimPosterLayout(
        canvasWidth = 1080,
        canvasHeight = stack.canvasHeight,
        card = card,
        headBox = stack.boxes[0],
        chipsBox = stack.boxes[1],
        netBox = stack.boxes[2],
        footerY = stack.footerY,
        cardBottom = stack.cardBottom,
    )
}
