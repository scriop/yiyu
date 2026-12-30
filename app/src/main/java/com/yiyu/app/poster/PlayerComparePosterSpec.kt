package com.yiyu.app.poster

import com.yiyu.app.data.CompareMetricRow

data class PlayerComparePosterData(
    val filterLabel: String,
    val stageLabel: String,
    val salaryLabel: String,
    val leftName: String,
    val leftTeamName: String,
    val leftLogoUrl: String?,
    val leftHeadshotUrl: String?,
    val rightName: String,
    val rightTeamName: String,
    val rightLogoUrl: String?,
    val rightHeadshotUrl: String?,
    val metrics: List<CompareMetricRow>,
    val brandAHex: String,
    val brandBHex: String,
    val salaryA: String,
    val salaryB: String,
    val salarySubA: String,
    val salarySubB: String,
)

const val COMPARE_POSTER_ROW_STEP: Int = 114

fun comparePosterMetricCardHeight(metricCount: Int): Int =
    160 + metricCount.coerceAtLeast(0) * COMPARE_POSTER_ROW_STEP + 64

const val COMPARE_POSTER_SALARY_CARD_H: Int = 236

fun comparePosterHexLong(hex: String, fallback: Long): Long =
    runCatching { (hex.trim().removePrefix("#").toLong(16)) or 0xFF000000L }.getOrDefault(fallback)

data class PlayerComparePosterLayout(
    val stack: PosterStackResult,
    val metricBox: PosterBox,
    val salaryBox: PosterBox,
    val card: PosterBox,
    val canvasWidth: Int,
    val canvasHeight: Int,
)

fun computePlayerComparePosterLayout(metricCount: Int = 8): PlayerComparePosterLayout {
    val heights = listOf(comparePosterMetricCardHeight(metricCount), COMPARE_POSTER_SALARY_CARD_H)
    val stack = computePosterStack(
        left = 80,
        width = 920,
        startY = 498,
        sectionHeights = heights,
        gapPx = 32,
        footerGapPx = 36,
        footerH = 76,
        cardBottomPadPx = 28,
        outerBottomPx = 36,
    )
    val card = PosterBox(36, 36, 1008, stack.cardBottom - 36)
    return PlayerComparePosterLayout(
        stack = stack,
        metricBox = stack.boxes[0],
        salaryBox = stack.boxes[1],
        card = card,
        canvasWidth = 1080,
        canvasHeight = stack.canvasHeight,
    )
}
