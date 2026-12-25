/*
 * Copyright (c) 2026
 *
 * This file is derived from AndroidLiquidGlass (Backdrop):
 * https://github.com/Kyant0/AndroidLiquidGlass
 * Copyright (c) Kyant0 and contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.yiyu.app.ui.liquidglass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberBackdrop
import com.kyant.backdrop.backdrops.rememberCanvasBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs

@Suppress("UNUSED_PARAMETER")
@Composable
fun LiquidSlider(
    value: () -> Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    visibilityThreshold: Float,
    backdrop: Backdrop? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    reduceMotion: Boolean = LocalMotionReduced.current,
    snapIntervals: Int = 0,
) {
    val colors = LiquidTheme.colors
    val accentColor = colors.accent
    val trackColor = if (!colors.isDark) Color(0xFF787878).copy(alpha = 0.2f) else Color(0xFF787880).copy(alpha = 0.36f)
    val surfaceColor = if (colors.isDark) Color(0xFF1A1D22) else Color(0xFFFFFFFF)

    val trackBackdrop = rememberLayerBackdrop()
    val surfaceBackdrop = rememberCanvasBackdrop { drawRect(surfaceColor) }

    val density = LocalDensity.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val thumbW = 40.dp
    val thumbWpx = with(density) { thumbW.toPx() }
    val rangeStart = valueRange.start
    val rangeEnd = valueRange.endInclusive
    val span = (rangeEnd - rangeStart).coerceAtLeast(0.0001f)

    val valueAnimation = remember(rangeStart, rangeEnd, visibilityThreshold) {
        Animatable(value().coerceIn(rangeStart, rangeEnd), visibilityThreshold)
    }
    var dragTarget by remember { mutableStateOf<Float?>(null) }
    val pressAnim = remember { Animatable(0f, 0.001f) }
    val scope = rememberCoroutineScope()
    val pressJobHolder = remember { arrayOfNulls<Job>(1) }

    val valueState by rememberUpdatedState(value)
    val onValueChangeState by rememberUpdatedState(onValueChange)
    val reduceMotionState = rememberUpdatedState(reduceMotion)
    val snapIntervalsState by rememberUpdatedState(snapIntervals)
    val dragTargetNow by rememberUpdatedState(dragTarget)

    fun fractionToValue(frac: Float): Float = sliderValueFromFraction(frac, rangeStart, rangeEnd)
    fun valueToFraction(v: Float): Float = clampSliderFraction((v - rangeStart) / span)
    fun displayFrac(): Float = dragTarget ?: valueToFraction(valueAnimation.value)
    val settleSpring = remember(visibilityThreshold) { spring<Float>(1f, 1000f, visibilityThreshold) }

    fun startPressAnim(toPressed: Boolean) {
        pressJobHolder[0]?.cancel()
        pressJobHolder[0] = scope.launch {
            if (reduceMotionState.value) {
                pressAnim.snapTo(0f)
            } else {
                pressAnim.animateTo(
                    targetValue = if (toPressed) 1f else 0f,
                    animationSpec = spring(dampingRatio = 0.8f, stiffness = 420f, visibilityThreshold = 0.01f),
                )
            }
        }
    }

    LaunchedEffect(valueRange, visibilityThreshold, reduceMotion) {
        snapshotFlow { valueState() }
            .collectLatest { v ->
                if (dragTargetNow == null) {
                    val targetV = v.coerceIn(rangeStart, rangeEnd)
                    if (reduceMotion) valueAnimation.snapTo(targetV)
                    else valueAnimation.animateTo(targetV, spring(1f, 1000f, visibilityThreshold))
                }
            }
    }

    val trackReflection = rememberBackdrop(trackBackdrop) { drawTrack ->
        val p = pressAnim.value
        val sx = androidx.compose.ui.util.lerp(2f / 3f, 1f, p)
        val sy = androidx.compose.ui.util.lerp(0f, 1f, p)
        scale(sx, sy) {
            drawTrack()
        }
    }
    val thumbBackdrop = rememberCombinedBackdrop(surfaceBackdrop, trackReflection)
    val thumbShape = remember { Capsule() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) {
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = value().coerceIn(rangeStart, rangeEnd),
                    range = valueRange,
                    steps = if (snapIntervals > 1) snapIntervals - 1 else 0,
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val trackWidthPx = constraints.maxWidth.toFloat()
        val usableTrackPx = (trackWidthPx - thumbWpx).coerceAtLeast(1f)

        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (enabled) {
                        Modifier.pointerInput(enabled, trackWidthPx, thumbWpx, isLtr, rangeStart, rangeEnd) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val downFrac = valueToFraction(valueAnimation.value)
                                dragTarget = downFrac
                                startPressAnim(true)

                                val startX = down.position.x
                                val startY = down.position.y
                                val startFrac = downFrac
                                val thumbCenterX = if (isLtr) {
                                    (thumbWpx / 2f) + startFrac * usableTrackPx
                                } else {
                                    trackWidthPx - (thumbWpx / 2f) - startFrac * usableTrackPx
                                }
                                val onThumb = abs(startX - thumbCenterX) <= thumbWpx
                                var movedHorizontally = false
                                var cancelled = false
                                var currentFrac = startFrac
                                var lastPosX = startX
                                val slop = viewConfiguration.touchSlop

                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: run {
                                            cancelled = true
                                            break
                                        }
                                        if (!change.pressed) {
                                            lastPosX = change.position.x
                                            break
                                        }
                                        lastPosX = change.position.x
                                        val dx = change.position.x - startX
                                        val dy = change.position.y - startY
                                        if (!movedHorizontally) {
                                            if (abs(dy) > slop && abs(dy) >= abs(dx)) {
                                                cancelled = true
                                                break
                                            }
                                            if (abs(dx) > slop && abs(dx) > abs(dy)) {
                                                movedHorizontally = true
                                                if (dragTarget == null) dragTarget = currentFrac
                                            }
                                        }
                                        if (movedHorizontally) {
                                            change.consume()
                                            val nextFrac = if (onThumb) {
                                                sliderDragFractionFromDelta(startFrac, dx, usableTrackPx, isLtr)
                                            } else {
                                                sliderFractionFromPosition(change.position.x, trackWidthPx, thumbWpx, isLtr)
                                            }
                                            currentFrac = nextFrac
                                            if (dragTarget != nextFrac) {
                                                dragTarget = nextFrac
                                                onValueChangeState(fractionToValue(nextFrac))
                                            }
                                        }
                                    }
                                } catch (ce: CancellationException) {
                                    cancelled = true
                                    throw ce
                                } finally {
                                    startPressAnim(false)
                                    if (cancelled) {
                                        val restoreVal = valueState().coerceIn(rangeStart, rangeEnd)
                                        scope.launch {
                                            dragTarget = null
                                            if (reduceMotionState.value) valueAnimation.snapTo(restoreVal)
                                            else valueAnimation.animateTo(restoreVal, settleSpring)
                                        }
                                    } else if (movedHorizontally) {
                                        val snappedFrac = sliderSnapFraction(currentFrac, snapIntervalsState)
                                        if (snapIntervalsState > 0) {
                                            onValueChangeState(fractionToValue(snappedFrac))
                                        }
                                        val endValue = fractionToValue(snappedFrac)
                                        scope.launch {
                                            valueAnimation.snapTo(fractionToValue(currentFrac))
                                            dragTarget = null
                                            if (reduceMotionState.value) valueAnimation.snapTo(endValue)
                                            else valueAnimation.animateTo(endValue, settleSpring)
                                        }
                                    } else if (!onThumb) {
                                        val tapFracRaw = sliderFractionFromPosition(
                                            lastPosX,
                                            trackWidthPx,
                                            thumbWpx,
                                            isLtr,
                                        )
                                        val tapFrac = sliderSnapFraction(tapFracRaw, snapIntervalsState)
                                        val targetVal = fractionToValue(tapFrac)
                                        onValueChangeState(targetVal)
                                        scope.launch {
                                            valueAnimation.snapTo(fractionToValue(currentFrac))
                                            dragTarget = null
                                            if (reduceMotionState.value) valueAnimation.snapTo(targetVal)
                                            else valueAnimation.animateTo(targetVal, settleSpring)
                                        }
                                    } else {
                                        dragTarget = null
                                    }
                                }
                            }
                        }
                    } else {
                        Modifier
                    },
                ),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .height(6.dp)
                    .layerBackdrop(trackBackdrop)
                    .clip(thumbShape)
                    .drawBehind {
                        drawRect(trackColor)
                        drawRect(
                            color = accentColor,
                            size = androidx.compose.ui.geometry.Size(size.width * displayFrac(), size.height),
                        )
                    },
            )

            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .graphicsLayer {
                        val f = displayFrac()
                        translationX = if (isLtr) f * (trackWidthPx - size.width) else (1f - f) * (trackWidthPx - size.width)
                    }
                    .drawBackdrop(
                        backdrop = thumbBackdrop,
                        shape = { thumbShape },
                        effects = {
                            val p = if (reduceMotion) 0f else pressAnim.value
                            if (p < 0.999f) blur(8.dp.toPx() * (1f - p))
                            lens(10.dp.toPx() * p, 14.dp.toPx() * p, chromaticAberration = false)
                        },
                        highlight = {
                            val p = if (reduceMotion) 0f else pressAnim.value
                            Highlight.Ambient.copy(
                                width = Highlight.Ambient.width / 1.5f,
                                blurRadius = Highlight.Ambient.blurRadius / 1.5f,
                                alpha = p,
                            )
                        },
                        shadow = {
                            Shadow(radius = 4.dp, color = Color.Black.copy(alpha = 0.12f))
                        },
                        innerShadow = {
                            val p = if (reduceMotion) 0f else pressAnim.value
                            InnerShadow(radius = 4.dp * p, alpha = p)
                        },
                        layerBlock = {
                            if (!reduceMotion) {
                                val p = pressAnim.value
                                scaleX = 1f + 0.30f * p
                                scaleY = 1f + 0.35f * p
                            }
                        },
                        onDrawSurface = {
                            val p = if (reduceMotion) 0f else pressAnim.value
                            drawRect(Color.White.copy(alpha = 1f - p))
                        },
                    )
                    .size(thumbW, 24.dp),
            )
        }
    }
}
