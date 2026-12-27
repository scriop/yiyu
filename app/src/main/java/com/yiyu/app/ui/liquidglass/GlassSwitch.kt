package com.yiyu.app.ui.liquidglass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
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
import kotlinx.coroutines.launch
import kotlin.math.abs

internal fun Modifier.consumeToggleTouches(): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        down.consume()
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) {
                change.consume()
                break
            }
        }
    }
}

@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    reduceMotion: Boolean = LocalMotionReduced.current,
) {
    val colors = LiquidTheme.colors
    val accentColor = colors.accent
    val trackOffColor = if (colors.isDark) Color(0xFF787880).copy(alpha = 0.36f) else Color(0xFF787878).copy(alpha = 0.20f)
    val surfaceColor = if (colors.isDark) Color(0xFF1A1D22) else Color(0xFFFFFFFF)

    val density = LocalDensity.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val travelPx = with(density) { 20.dp.toPx() }
    val padPx = with(density) { 2.dp.toPx() }
    val trackWpx = with(density) { 52.dp.toPx() }
    val trackHPx = with(density) { 30.dp.toPx() }
    val thumbWpx = with(density) { 28.dp.toPx() }

    val fractionAnim = remember { Animatable(if (checked) 1f else 0f, 0.001f) }
    val pressAnim = remember { Animatable(0f, 0.001f) }
    val scope = rememberCoroutineScope()
    var dragFrac by remember { mutableStateOf<Float?>(null) }
    val dragFracNow = rememberUpdatedState(dragFrac)
    val pressJobHolder = remember { arrayOfNulls<Job>(1) }

    val currentChecked by rememberUpdatedState(checked)
    val currentOnChange by rememberUpdatedState(onCheckedChange)
    val currentReduceMotion by rememberUpdatedState(reduceMotion)
    val currentHapticsEnabled by rememberUpdatedState(LocalHapticsEnabled.current)
    val view = LocalView.current

    fun startPressAnim(toPressed: Boolean) {
        pressJobHolder[0]?.cancel()
        pressJobHolder[0] = scope.launch {
            if (currentReduceMotion) {
                pressAnim.snapTo(0f)
            } else {
                pressAnim.animateTo(
                    targetValue = if (toPressed) 1f else 0f,
                    animationSpec = spring(dampingRatio = 0.8f, stiffness = 420f, visibilityThreshold = 0.01f),
                )
            }
        }
    }

    LaunchedEffect(checked, reduceMotion) {
        if (dragFracNow.value == null) {
            val target = if (checked) 1f else 0f
            if (reduceMotion) fractionAnim.snapTo(target)
            else fractionAnim.animateTo(target, spring(dampingRatio = 0.75f, stiffness = 420f, visibilityThreshold = 0.001f))
        }
    }

    val surfaceBackdrop = rememberCanvasBackdrop { drawRect(surfaceColor) }
    val trackBackdrop = rememberLayerBackdrop()
    val trackReflection = rememberBackdrop(trackBackdrop) { drawTrack ->
        val p = if (currentReduceMotion) 0f else pressAnim.value
        val sx = androidx.compose.ui.util.lerp(2f / 3f, 0.75f, p)
        val sy = androidx.compose.ui.util.lerp(0f, 0.75f, p)
        scale(sx, sy) {
            drawTrack()
        }
    }
    val thumbBackdrop = rememberCombinedBackdrop(surfaceBackdrop, trackReflection)
    val trackShape = remember { Capsule() }
    val currentFracValue: () -> Float = { dragFrac ?: fractionAnim.value }

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .width(64.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .then(if (enabled) Modifier.consumeToggleTouches() else Modifier)
            .then(
                if (enabled) {
                    Modifier.pointerInput(enabled, travelPx, isLtr) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            dragFrac = fractionAnim.value
                            startPressAnim(true)

                            val startX = down.position.x
                            val startY = down.position.y
                            val startFrac = fractionAnim.value
                            var currentFrac = startFrac
                            var dragged = false
                            var cancelled = false
                            val slop = viewConfiguration.touchSlop

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: run {
                                        cancelled = true
                                        break
                                    }
                                    if (!change.pressed) break
                                    val dx = change.position.x - startX
                                    val dy = change.position.y - startY
                                    if (!dragged) {
                                        if (abs(dy) > slop && abs(dy) >= abs(dx)) {
                                            cancelled = true
                                            break
                                        }
                                        if (abs(dx) > slop) dragged = true
                                    }
                                    if (dragged) {
                                        change.consume()
                                        currentFrac = (startFrac + (dx / travelPx) * (if (isLtr) 1f else -1f)).coerceIn(0f, 1f)
                                        dragFrac = currentFrac
                                    }
                                }
                            } catch (ce: CancellationException) {
                                cancelled = true
                                throw ce
                            } finally {
                                startPressAnim(false)
                                val fromFrac = currentFrac
                                if (!cancelled) {
                                    val targetBool = switchTargetChecked(dragged, currentFrac, currentChecked)
                                    if (targetBool != currentChecked) {
                                        if (currentHapticsEnabled) view.performHapticFeedback(AppHapticLogic.constantForToggle())
                                        currentOnChange(targetBool)
                                    }
                                    val targetFrac = if (targetBool) 1f else 0f
                                    scope.launch {
                                        fractionAnim.snapTo(fromFrac)
                                        dragFrac = null
                                        if (currentReduceMotion) fractionAnim.snapTo(targetFrac)
                                        else fractionAnim.animateTo(
                                            targetFrac,
                                            spring(dampingRatio = 0.75f, stiffness = 420f, visibilityThreshold = 0.001f),
                                        )
                                    }
                                } else {
                                    val restoreFrac = if (currentChecked) 1f else 0f
                                    scope.launch {
                                        fractionAnim.snapTo(fromFrac)
                                        dragFrac = null
                                        if (currentReduceMotion) fractionAnim.snapTo(restoreFrac)
                                        else fractionAnim.animateTo(
                                            restoreFrac,
                                            spring(dampingRatio = 0.75f, stiffness = 420f, visibilityThreshold = 0.001f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Modifier
                },
            )
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Box(modifier = Modifier.size(52.dp, 30.dp)) {
            Box(
                modifier = Modifier
                    .layerBackdrop(trackBackdrop)
                    .clip(trackShape)
                    .drawBehind {
                        drawRect(lerp(trackOffColor, accentColor, currentFracValue()))
                    }
                    .size(52.dp, 30.dp),
            )

            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .graphicsLayer {
                        val f = currentFracValue()
                        translationX = if (isLtr) {
                            padPx + f * travelPx
                        } else {
                            (trackWpx - padPx - thumbWpx) - f * travelPx
                        }
                        translationY = (trackHPx - size.height) / 2f
                    }
                    .drawBackdrop(
                        backdrop = thumbBackdrop,
                        shape = { trackShape },
                        effects = {
                            val p = if (reduceMotion) 0f else pressAnim.value
                            if (p < 0.999f) blur(8.dp.toPx() * (1f - p))
                            lens(5.dp.toPx() * p, 10.dp.toPx() * p, chromaticAberration = false)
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
                            Shadow(radius = 1.5.dp, alpha = 0.06f)
                        },
                        innerShadow = {
                            val p = if (reduceMotion) 0f else pressAnim.value
                            InnerShadow(radius = 4.dp * p, alpha = p)
                        },
                        layerBlock = {
                            if (!reduceMotion) {
                                val p = pressAnim.value
                                scaleY = 1f + 0.25f * p
                                scaleX = 1f + 0.32f * p
                                val vx = (fractionAnim.velocity * 0.05f).coerceIn(-0.15f, 0.15f)
                                scaleX /= 1f - vx
                                scaleY *= 1f - vx * 0.5f
                            }
                        },
                        onDrawSurface = {
                            val p = if (reduceMotion) 0f else pressAnim.value
                            drawRect(Color.White.copy(alpha = 1f - p))
                        },
                    )
                    .size(28.dp, 26.dp),
            )
        }
    }
}
