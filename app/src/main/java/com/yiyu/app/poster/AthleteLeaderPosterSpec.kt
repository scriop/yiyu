package com.yiyu.app.poster

data class AthleteLeaderPosterRow(
    val rank: Int,
    val nameText: String,
    val teamText: String,
    val valueText: String,
    val headshotUrl: String?,
)

data class AthleteLeaderPosterData(
    val pillLabel: String,
    val subtitle: String,
    val noteText: String,
    val rows: List<AthleteLeaderPosterRow>,
    val isPercent: Boolean = false,
)

fun athleteLeaderBarFraction(valueText: String, maxValue: Double, isPercent: Boolean): Float {
    val v = valueText.removeSuffix("%").trim().toDoubleOrNull() ?: return 0f
    if (v <= 0.0) return 0f
    if (isPercent) return (v / 100.0).toFloat().coerceIn(0f, 1f)
    if (maxValue <= 0.0) return 0f
    return (v / maxValue).toFloat().coerceIn(0f, 1f)
}

const val LEADER_POSTER_ROW_H: Int = 92
const val LEADER_POSTER_CARD_TOP_PAD: Int = 32
const val LEADER_POSTER_CARD_BOTTOM_PAD: Int = 32
const val LEADER_POSTER_NOTE_BOX_H: Int = 56

fun athleteLeaderCardHeight(rowCount: Int): Int =
    LEADER_POSTER_CARD_TOP_PAD + rowCount.coerceAtLeast(0) * LEADER_POSTER_ROW_H + LEADER_POSTER_CARD_BOTTOM_PAD

fun athleteLeaderRowTop(listBoxTop: Int, index: Int): Int =
    listBoxTop + LEADER_POSTER_CARD_TOP_PAD + index * LEADER_POSTER_ROW_H

data class AthleteLeaderPosterLayout(
    val stack: PosterStackResult,
    val listBox: PosterBox,
    val noteBox: PosterBox,
    val card: PosterBox,
    val canvasWidth: Int,
    val canvasHeight: Int,
)

fun buildAthleteLeaderPosterData(
    rows: List<AthleteLeaderPosterRow>,
    label: String,
    unitLabel: String,
    isPercent: Boolean = false,
): AthleteLeaderPosterData {
    val trimmed = rows.take(10)
    val cleanLabel = label.trim()
    val pill = if (cleanLabel.endsWith("榜")) cleanLabel else cleanLabel + "榜"
    return AthleteLeaderPosterData(
        pillLabel = pill,
        subtitle = "赛季场均 · Top ${trimmed.size}",
        noteText = "仅统计满足联盟出场资格线的球员 · ${unitLabel}仅供参考",
        rows = trimmed,
        isPercent = isPercent,
    )
}

fun computeAthleteLeaderPosterLayout(rowCount: Int): AthleteLeaderPosterLayout {
    val listH = athleteLeaderCardHeight(rowCount)
    val stack = computePosterStack(
        left = 80,
        width = 920,
        startY = 236,
        sectionHeights = listOf(listH, LEADER_POSTER_NOTE_BOX_H),
        gapPx = 20,
        footerGapPx = 28,
        footerH = 76,
        cardBottomPadPx = 28,
        outerBottomPx = 36,
    )
    val card = PosterBox(36, 36, 1008, stack.cardBottom - 36)
    return AthleteLeaderPosterLayout(
        stack = stack,
        listBox = stack.boxes[0],
        noteBox = stack.boxes[1],
        card = card,
        canvasWidth = 1080,
        canvasHeight = stack.canvasHeight,
    )
}
