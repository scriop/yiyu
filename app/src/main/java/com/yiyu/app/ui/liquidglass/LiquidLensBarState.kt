package com.yiyu.app.ui.liquidglass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private val lensSpring = spring<Float>(dampingRatio = 0.84f, stiffness = 420f, visibilityThreshold = 0.001f)
private val lensPressSpring = spring<Float>(dampingRatio = 0.80f, stiffness = 420f, visibilityThreshold = 0.001f)
private val lensBridgeSpring = spring<Float>(dampingRatio = 0.85f, stiffness = 420f, visibilityThreshold = 0.001f)

internal data class LensSettle(val from: Float, val to: Float, val seq: Int)
internal data class LensBridge(val from: Float, val to: Float, val seq: Int)

@Stable
class LiquidLensBarState internal constructor(initial: Float) {
    internal val settleAnim = Animatable(initial)
    internal val idleAnim = Animatable(initial)
    internal val pressAnim = Animatable(0f)
    internal val bridgeAnim = Animatable(initial)
    internal var reduceMotion: Boolean = false
    internal var readySettleSeq by mutableIntStateOf(-1)
    internal var readyBridgeSeq by mutableIntStateOf(-1)
    private var bridgeSeqCounter = 0
    var dragPos by mutableStateOf<Float?>(null)
        internal set
    internal var settleSpec by mutableStateOf<LensSettle?>(null)
    internal var bridgeSpec by mutableStateOf<LensBridge?>(null)
    var barPressed by mutableStateOf(false)
        internal set
    var dragVelocity by mutableFloatStateOf(0f)
        internal set
    var localIndex by mutableIntStateOf(initial.roundToInt())
        internal set

    val pressProgress: Float get() = if (reduceMotion) 0f else pressAnim.value

    fun requestBridge(from: Float, to: Float) {
        bridgeSeqCounter++
        Snapshot.withMutableSnapshot {
            settleSpec = null
            bridgeSpec = LensBridge(from = from, to = to, seq = bridgeSeqCounter)
        }
    }

    fun cancelBridge() {
        if (bridgeSpec != null) bridgeSpec = null
    }
}

@Composable
fun rememberLiquidLensBarState(
    selectedIndex: Int,
    count: Int,
    reduceMotion: Boolean,
    position: (() -> Float)? = null,
): LiquidLensBarState {
    val state = remember { LiquidLensBarState(selectedIndex.toFloat()) }
    state.reduceMotion = reduceMotion
    val hasPosition = position != null
    val maxIdx = (count - 1).coerceAtLeast(0)
    val settle = state.settleSpec
    val bridge = state.bridgeSpec
    val isDragging = state.dragPos != null

    LaunchedEffect(state, state.barPressed, reduceMotion) {
        if (reduceMotion) {
            state.pressAnim.snapTo(0f)
        } else {
            state.pressAnim.animateTo(if (state.barPressed) 1f else 0f, lensPressSpring)
        }
    }

    LaunchedEffect(state, selectedIndex, count, reduceMotion, isDragging, hasPosition) {
        if (!isDragging) {
            val targetIdx = selectedIndex.coerceIn(0, maxIdx)
            state.localIndex = targetIdx
            val b = state.bridgeSpec
            if (b != null && b.to.roundToInt().coerceIn(0, maxIdx) != targetIdx) {
                state.bridgeSpec = null
            }
            if (!hasPosition) {
                val target = targetIdx.toFloat()
                if (reduceMotion) state.idleAnim.snapTo(target)
                else state.idleAnim.animateTo(target, lensSpring)
            }
        }
    }

    LaunchedEffect(state, settle, reduceMotion) {
        val spec = settle ?: return@LaunchedEffect
        state.localIndex = spec.to.roundToInt().coerceIn(0, maxIdx)
        state.settleAnim.snapTo(spec.from)
        state.readySettleSeq = spec.seq
        if (reduceMotion) state.settleAnim.snapTo(spec.to)
        else state.settleAnim.animateTo(spec.to, lensSpring)
        if (state.settleSpec == spec) state.settleSpec = null
    }

    LaunchedEffect(state, bridge, reduceMotion) {
        val b = bridge ?: return@LaunchedEffect
        if (reduceMotion) {
            if (state.bridgeSpec == b) state.bridgeSpec = null
            return@LaunchedEffect
        }
        state.bridgeAnim.snapTo(b.from)
        state.readyBridgeSeq = b.seq
        state.bridgeAnim.animateTo(b.to, lensBridgeSpring)
        if (state.bridgeSpec == b) state.bridgeSpec = null
    }
    return state
}

fun LiquidLensBarState.currentVisualPos(position: (() -> Float)?): Float {
    val d = dragPos
    if (d != null) return d
    val b = bridgeSpec
    if (b != null) return if (readyBridgeSeq == b.seq) bridgeAnim.value else b.from
    val s = settleSpec
    if (s != null) return if (readySettleSeq == s.seq) settleAnim.value else s.from
    return position?.invoke() ?: idleAnim.value
}

@Composable
fun Modifier.liquidLensDrag(
    state: LiquidLensBarState,
    itemWidthPx: Float,
    padInsetPx: Float,
    count: Int,
    selectedIndex: Int,
    positionProvider: (() -> Float)? = null,
    onCommit: (Int) -> Unit,
): Modifier {
    val commitCb by rememberUpdatedState(onCommit)
    val selIdxCb by rememberUpdatedState(selectedIndex)
    val posProvider by rememberUpdatedState(positionProvider)
    val decayScope = rememberCoroutineScope()
    val seqHolder = remember { IntArray(1) }
    val settleJobHolder = remember { arrayOfNulls<Job>(1) }

    return pointerInput(itemWidthPx, padInsetPx, count, state) {
        if (count <= 0 || itemWidthPx <= 0f) return@pointerInput
        val maxIdx = (count - 1).toFloat()
        var decayJob: Job? = null

        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            decayJob?.cancel()
            settleJobHolder[0]?.cancel()
            state.dragVelocity = 0f
            state.barPressed = true

            fun posFromX(x: Float): Float = ((x - padInsetPx) / itemWidthPx - 0.5f).coerceIn(0f, maxIdx)

            val downX = down.position.x
            val downY = down.position.y
            val tapIdx = ((downX - padInsetPx) / itemWidthPx).toInt().coerceIn(0, count - 1)

            var lastX = downX
            var lastY = downY
            var moved = false
            var cancelled = false
            try {
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: run {
                        cancelled = true
                        state.barPressed = false
                        break
                    }
                    lastX = change.position.x
                    lastY = change.position.y
                    val isUp = change.changedToUpIgnoreConsumed() || (event.type == PointerEventType.Release && !change.pressed)
                    if (!change.pressed && !isUp) {
                        cancelled = true
                        state.barPressed = false
                        break
                    }
                    if (isUp) break
                    if (!moved) {
                        val dx = lastX - downX
                        val dy = lastY - downY
                        if (abs(dx) > viewConfiguration.touchSlop || abs(dy) > viewConfiguration.touchSlop) {
                            if (abs(dy) >= abs(dx)) {
                                cancelled = true
                                state.barPressed = false
                                break
                            }
                            moved = true
                            val curVis = state.currentVisualPos(posProvider).coerceIn(0f, maxIdx)
                            Snapshot.withMutableSnapshot {
                                state.settleSpec = null
                                state.bridgeSpec = null
                                state.barPressed = true
                                state.dragPos = curVis
                            }
                        }
                    }
                    if (moved) {
                        change.consume()
                        val nextPos = posFromX(lastX)
                        val prevPos = state.dragPos ?: nextPos
                        Snapshot.withMutableSnapshot {
                            state.dragVelocity = (state.dragVelocity * 0.45f + (nextPos - prevPos) * 1.2f).coerceIn(-0.8f, 0.8f)
                            state.dragPos = nextPos
                            state.localIndex = nextPos.roundToInt().coerceIn(0, count - 1)
                        }
                        decayJob?.cancel()
                        decayJob = decayScope.launch {
                            delay(50)
                            state.dragVelocity = 0f
                        }
                    }
                }
            } catch (ce: CancellationException) {
                decayJob?.cancel()
                Snapshot.withMutableSnapshot {
                    state.barPressed = false
                    state.dragVelocity = 0f
                    state.dragPos = null
                    state.settleSpec = null
                }
                throw ce
            } finally {
                decayJob?.cancel()
            }

            decayJob?.cancel()
            state.barPressed = false
            val curVis = (state.dragPos ?: state.currentVisualPos(posProvider)).coerceIn(0f, maxIdx)
            val liftPos = if (moved) posFromX(lastX).coerceIn(0f, maxIdx) else curVis
            val target = when {
                cancelled -> selIdxCb.coerceIn(0, count - 1)
                moved -> liftPos.roundToInt().coerceIn(0, count - 1)
                else -> tapIdx
            }
            val targetF = target.toFloat()
            seqHolder[0]++
            val mySeq = seqHolder[0]

            if (posProvider != null) {
                Snapshot.withMutableSnapshot {
                    state.dragVelocity = 0f
                    state.barPressed = false
                    state.dragPos = null
                    if (moved && !cancelled) {
                        state.bridgeSpec = null
                        state.settleSpec = LensSettle(from = curVis, to = targetF, seq = mySeq)
                    } else {
                        state.settleSpec = null
                    }
                }
                if (!cancelled) commitCb(target)
            } else {
                val endTargetF = if (cancelled) selIdxCb.coerceIn(0, count - 1).toFloat() else targetF
                settleJobHolder[0] = decayScope.launch {
                    try {
                        state.idleAnim.snapTo(curVis)
                    } finally {
                        if (seqHolder[0] == mySeq) {
                            Snapshot.withMutableSnapshot {
                                state.dragPos = null
                                state.barPressed = false
                                state.dragVelocity = 0f
                                state.localIndex = if (cancelled) selIdxCb.coerceIn(0, count - 1) else target
                            }
                        }
                    }
                    if (seqHolder[0] != mySeq) return@launch
                    if (state.reduceMotion) state.idleAnim.snapTo(endTargetF)
                    else state.idleAnim.animateTo(endTargetF, lensSpring)
                }
                if (!cancelled) commitCb(target)
            }
        }
    }
}
