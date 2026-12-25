package com.yiyu.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import com.yiyu.app.ui.liquidglass.LocalMotionReduced

@Composable
fun Modifier.pressScaleFeedback(targetScale: Float = 0.90f, enabled: Boolean = true): Modifier {
    val active = enabled && !LocalMotionReduced.current
    var pressed by remember { mutableStateOf(false) }
    val scaleState = animateFloatAsState(
        targetValue = if (pressed && active) targetScale else 1f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 520f, visibilityThreshold = 0.001f),
        label = "pressScale",
    )
    LaunchedEffect(active) {
        if (!active) pressed = false
    }
    return this.then(
        if (!active) {
            Modifier
        } else {
            Modifier
                .pointerInput(active) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        pressed = true
                        try {
                            waitForUpOrCancellation(pass = PointerEventPass.Initial)
                        } finally {
                            pressed = false
                        }
                    }
                }
                .graphicsLayer {
                    val s = scaleState.value
                    scaleX = s
                    scaleY = s
                }
        },
    )
}
