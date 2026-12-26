package com.yiyu.app.ui.components

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yiyu.app.ui.liquidglass.LiquidTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object PullRefreshMath {
    fun shouldTrigger(pullPx: Float, thresholdPx: Float): Boolean = pullPx >= thresholdPx
    fun nextPull(current: Float, delta: Float, maxPx: Float): Float = (current + delta).coerceIn(0f, maxPx)
    fun pullStep(accumY: Float, deltaY: Float, currentPull: Float, maxPx: Float, minIntentPx: Float): Pair<Float, Float> {
        if (deltaY <= 0f) return 0f to currentPull
        val nextAccum = accumY + deltaY
        if (nextAccum < minIntentPx && currentPull <= 0f) return nextAccum to 0f
        val effectiveDelta = if (currentPull <= 0f) nextAccum * 0.5f else deltaY * 0.5f
        return nextAccum to nextPull(currentPull, effectiveDelta, maxPx)
    }
}

private class PullHolder {
    val pull = mutableFloatStateOf(0f)
    var accumY = 0f
    var job: Job? = null
}

@Composable
fun Modifier.pullToRefresh(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    indicatorTopPadding: Dp,
    enabled: Boolean = true,
): Modifier {
    val scope = rememberCoroutineScope()
    val holder = remember { PullHolder() }
    val density = LocalDensity.current
    val thresholdPx = with(density) { 74.dp.toPx() }
    val maxPullPx = with(density) { 118.dp.toPx() }
    val holdPx = with(density) { 54.dp.toPx() }
    val minIntentPx = with(density) { 8.dp.toPx() }
    val topBasePx = with(density) { indicatorTopPadding.toPx() }

    val colors = LiquidTheme.colors
    val textColor = colors.accentText
    val bgSolid = if (colors.isDark) Color(0xFF24272D) else Color(0xFFFFFFFF)
    val ringColor = if (colors.isDark) Color(0xFF3E4550) else Color(0xFFD0DAE8)

    fun animatePullTo(target: Float, stiffness: Float = 380f) {
        holder.job?.cancel()
        holder.job = scope.launch {
            val start = holder.pull.floatValue
            animate(
                initialValue = start,
                targetValue = target,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = stiffness),
            ) { value, _ -> holder.pull.floatValue = value }
        }
    }

    LaunchedEffect(isRefreshing) {
        if (!isRefreshing) {
            animatePullTo(0f)
        } else if (holder.pull.floatValue < holdPx) {
            animatePullTo(holdPx)
        }
    }

    val connection = remember(enabled, isRefreshing, thresholdPx, maxPullPx, minIntentPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val cur = holder.pull.floatValue
                if (cur > 0f && available.y < 0f) {
                    holder.job?.cancel()
                    val consumeY = max(available.y, -cur)
                    holder.pull.floatValue = cur + consumeY
                    if (holder.pull.floatValue <= 0f) holder.accumY = 0f
                    return Offset(0f, consumeY)
                }
                if (available.y < 0f) holder.accumY = 0f
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (!enabled || isRefreshing || source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
                holder.job?.cancel()
                val (nextAccum, nextPullVal) = PullRefreshMath.pullStep(holder.accumY, available.y, holder.pull.floatValue, maxPullPx, minIntentPx)
                holder.accumY = nextAccum
                if (nextPullVal > 0f) {
                    holder.pull.floatValue = nextPullVal
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                holder.accumY = 0f
                val cur = holder.pull.floatValue
                if (cur > 0f) {
                    val trigger = PullRefreshMath.shouldTrigger(cur, thresholdPx) && !isRefreshing
                    if (trigger) onRefresh()
                    animatePullTo(if (trigger || isRefreshing) holdPx else 0f)
                    return Velocity.Zero
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                holder.accumY = 0f
                return Velocity.Zero
            }
        }
    }

    val paint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = android.graphics.Paint.Align.CENTER
        }
    }
    val strokeWidthPx = with(density) { 1.dp.toPx() }
    val stroke = remember(strokeWidthPx) { Stroke(width = strokeWidthPx) }
    val minPullDrawPx = with(density) { 10.dp.toPx() }
    val fullAlphaPullPx = with(density) { 40.dp.toPx() }

    return this
        .nestedScroll(connection)
        .drawWithContent {
            drawContent()
            val p = holder.pull.floatValue
            if (p > minPullDrawPx || isRefreshing) {
                val alpha = if (isRefreshing) 1f else ((p - minPullDrawPx) / (fullAlphaPullPx - minPullDrawPx)).coerceIn(0f, 1f)
                val w = 124.dp.toPx()
                val h = 34.dp.toPx()
                val gapAboveFirstItem = with(density) { 10.dp.toPx() } + p
                val y0 = topBasePx + ((gapAboveFirstItem - h) / 2f).coerceAtLeast(2.dp.toPx())
                val x0 = (size.width - w) / 2f
                drawRoundRect(
                    color = bgSolid,
                    topLeft = Offset(x0, y0),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(h / 2f, h / 2f),
                    alpha = alpha,
                )
                drawRoundRect(
                    color = ringColor,
                    topLeft = Offset(x0, y0),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(h / 2f, h / 2f),
                    style = stroke,
                    alpha = alpha,
                )
                val label = when {
                    isRefreshing -> "刷新中…"
                    PullRefreshMath.shouldTrigger(p, thresholdPx) -> "松开刷新"
                    else -> "下拉刷新"
                }
                paint.color = android.graphics.Color.rgb(
                    (textColor.red * 255).toInt(),
                    (textColor.green * 255).toInt(),
                    (textColor.blue * 255).toInt(),
                )
                paint.alpha = (alpha * 255).toInt().coerceIn(0, 255)
                paint.textSize = 12.sp.toPx()
                drawContext.canvas.nativeCanvas.drawText(
                    label,
                    size.width / 2f,
                    y0 + h / 2f - (paint.ascent() + paint.descent()) / 2f,
                    paint,
                )
            }
        }
        .offset {
            IntOffset(0, min(holder.pull.floatValue, maxPullPx).roundToInt())
        }
}
