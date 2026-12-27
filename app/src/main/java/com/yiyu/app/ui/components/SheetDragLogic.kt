package com.yiyu.app.ui.components

internal fun shouldDismissSheetByDrag(
    offsetPx: Float,
    velocityY: Float,
    thresholdPx: Float,
    minFlingOffsetPx: Float,
    minFlingVelocityPxPerSec: Float,
): Boolean = (offsetPx >= thresholdPx) || (offsetPx >= minFlingOffsetPx && velocityY >= minFlingVelocityPxPerSec)

internal fun nextHapticThresholdFlag(currentOffsetPx: Float, thresholdPx: Float, wasAbove: Boolean): Boolean =
    currentOffsetPx >= thresholdPx
