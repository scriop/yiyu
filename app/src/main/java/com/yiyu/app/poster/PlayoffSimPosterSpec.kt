package com.yiyu.app.poster

data class PlayoffSimPosterSlot(
    val seedLabel: String,
    val name: String,
    val logoUrl: String?,
    val isTbd: Boolean,
)

data class PlayoffSimPosterPair(
    val label: String,
    val left: PlayoffSimPosterSlot,
    val right: PlayoffSimPosterSlot,
)

data class PlayoffSimPosterConf(
    val title: String,
    val playInRows: List<PlayoffSimPosterPair>,
    val roundRows: List<PlayoffSimPosterPair>,
)

data class PlayoffSimPosterData(
    val dateText: String,
    val includePlayIn: Boolean,
    val east: PlayoffSimPosterConf,
    val west: PlayoffSimPosterConf,
)

const val PLAYOFF_SIM_POSTER_WIDTH: Int = 1080
const val PLAYOFF_SIM_POSTER_INNER_LEFT: Int = 80
const val PLAYOFF_SIM_POSTER_INNER_W: Int = 920
const val PLAYOFF_SIM_POSTER_HEADER_H: Int = 276
const val PLAYOFF_SIM_POSTER_ROW_H: Int = 92
const val PLAYOFF_SIM_POSTER_GAP: Int = 32

const val PLAYOFF_CONF_HEAD_H: Int = 108
const val PLAYOFF_PLAYIN_HEADER_H: Int = 96
const val PLAYOFF_ROUND_HEADER_H: Int = 76
const val PLAYOFF_CONF_BOTTOM_PAD: Int = 32

const val PLAYOFF_PLAYIN_BLOCK_H: Int = PLAYOFF_PLAYIN_HEADER_H + 2 * PLAYOFF_SIM_POSTER_ROW_H

fun playoffConfPosterHeight(includePlayIn: Boolean): Int {
    val playInH = if (includePlayIn) PLAYOFF_PLAYIN_BLOCK_H else 0
    return PLAYOFF_CONF_HEAD_H + playInH + PLAYOFF_ROUND_HEADER_H + 4 * PLAYOFF_SIM_POSTER_ROW_H + PLAYOFF_CONF_BOTTOM_PAD
}

fun playoffConfRoundSectionTop(boxTop: Int, includePlayIn: Boolean): Int =
    boxTop + PLAYOFF_CONF_HEAD_H + (if (includePlayIn) PLAYOFF_PLAYIN_BLOCK_H else 0)

fun playoffConfPlayInRowTop(boxTop: Int, index: Int): Int =
    boxTop + PLAYOFF_CONF_HEAD_H + PLAYOFF_PLAYIN_HEADER_H + index * PLAYOFF_SIM_POSTER_ROW_H

fun playoffConfRoundRowTop(boxTop: Int, includePlayIn: Boolean, index: Int): Int =
    playoffConfRoundSectionTop(boxTop, includePlayIn) + PLAYOFF_ROUND_HEADER_H + index * PLAYOFF_SIM_POSTER_ROW_H

data class PlayoffSimPosterLayout(
    val stack: PosterStackResult,
    val eastBox: PosterBox,
    val westBox: PosterBox,
    val card: PosterBox,
    val canvasWidth: Int,
    val canvasHeight: Int,
)

fun computePlayoffSimPosterLayout(includePlayIn: Boolean): PlayoffSimPosterLayout {
    val h = playoffConfPosterHeight(includePlayIn)
    val stack = computePosterStack(
        left = PLAYOFF_SIM_POSTER_INNER_LEFT,
        width = PLAYOFF_SIM_POSTER_INNER_W,
        startY = PLAYOFF_SIM_POSTER_HEADER_H,
        sectionHeights = listOf(h, h),
        gapPx = PLAYOFF_SIM_POSTER_GAP,
        footerGapPx = 36,
        footerH = 76,
        cardBottomPadPx = 28,
        outerBottomPx = 36,
    )
    val card = PosterBox(36, 36, 1008, stack.cardBottom - 36)
    return PlayoffSimPosterLayout(
        stack = stack,
        eastBox = stack.boxes[0],
        westBox = stack.boxes[1],
        card = card,
        canvasWidth = PLAYOFF_SIM_POSTER_WIDTH,
        canvasHeight = stack.canvasHeight,
    )
}
