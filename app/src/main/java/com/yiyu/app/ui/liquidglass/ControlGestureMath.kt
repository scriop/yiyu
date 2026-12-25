package com.yiyu.app.ui.liquidglass

import kotlin.math.roundToInt

internal fun switchTargetChecked(dragged: Boolean, fraction: Float, currentChecked: Boolean): Boolean =
    if (dragged) fraction >= 0.5f else !currentChecked

internal fun clampSliderFraction(fraction: Float): Float =
    if (fraction.isNaN()) 0f else fraction.coerceIn(0f, 1f)

internal fun sliderFractionFromPosition(
    x: Float,
    trackWidthPx: Float,
    thumbWidthPx: Float,
    isLtr: Boolean = true,
): Float {
    val usable = (trackWidthPx - thumbWidthPx).coerceAtLeast(1f)
    val raw = clampSliderFraction((x - thumbWidthPx / 2f) / usable)
    return if (isLtr) raw else 1f - raw
}

internal fun sliderDragFractionFromDelta(
    startFraction: Float,
    totalDx: Float,
    usableTrackWidthPx: Float,
    isLtr: Boolean = true,
): Float {
    val usable = usableTrackWidthPx.coerceAtLeast(1f)
    val delta = totalDx / usable * (if (isLtr) 1f else -1f)
    return clampSliderFraction(startFraction + delta)
}

internal fun sliderSnapFraction(fraction: Float, intervals: Int): Float {
    val f = clampSliderFraction(fraction)
    if (intervals <= 0) return f
    return (f * intervals).roundToInt().coerceIn(0, intervals).toFloat() / intervals.toFloat()
}

internal fun sliderValueFromFraction(fraction: Float, rangeStart: Float, rangeEnd: Float): Float =
    rangeStart + clampSliderFraction(fraction) * (rangeEnd - rangeStart)

internal fun shouldAnimatePagerAdjacent(fromPage: Int, toPage: Int): Boolean =
    kotlin.math.abs(toPage - fromPage) <= 1
