package com.yiyu.app

import com.yiyu.app.ui.components.nextHapticThresholdFlag
import com.yiyu.app.ui.components.shouldDismissSheetByDrag
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SheetDragLogicTest {
    private val threshold = 96f
    private val minFlingOffset = 24f
    private val minFlingVel = 1100f

    private fun decide(offset: Float, vel: Float) =
        shouldDismissSheetByDrag(offset, vel, threshold, minFlingOffset, minFlingVel)

    @Test
    fun offsetBeyondThresholdDismissesEvenWithZeroVelocity() {
        assertTrue(decide(100f, 0f))
        assertTrue(decide(96f, 0f))
        assertFalse(decide(95.9f, 0f))
    }

    @Test
    fun shortFastDownwardFlingDismissesOnlyWithEnoughOffset() {
        assertTrue(decide(30f, 1200f))
        assertTrue(decide(24f, 1100f))
        assertFalse(decide(30f, 500f))
        assertFalse(decide(10f, 2000f))
    }

    @Test
    fun upwardFlingNeverDismissesWhenBelowDisplacementThreshold() {
        assertFalse(decide(50f, -1500f))
        assertFalse(decide(95.9f, -200f))
        assertFalse(decide(24f, -1100f))
    }

    @Test
    fun hapticThresholdFlagTracksCrossingAndFallBack() {
        var above = false
        assertFalse(nextHapticThresholdFlag(40f, threshold, above).also { above = it })
        assertTrue(nextHapticThresholdFlag(96f, threshold, above).also { above = it })
        assertTrue(nextHapticThresholdFlag(120f, threshold, above).also { above = it })
        assertFalse(nextHapticThresholdFlag(80f, threshold, above).also { above = it })
        assertTrue(nextHapticThresholdFlag(110f, threshold, above).also { above = it })
    }

    @Test
    fun sheetSourceKeepsGrabberOnlyOnMainStageAndWiresGesture() {
        val f = listOf(
            File("src/main/java/com/yiyu/app/ui/components/MatchReminderSheets.kt"),
            File("app/src/main/java/com/yiyu/app/ui/components/MatchReminderSheets.kt"),
        ).first { it.isFile }
        val src = f.readText(Charsets.UTF_8)
        val mainStart = src.indexOf("if (stage == \"main\")")
        val elseIdx = src.indexOf("\n            } else {", mainStart)
        assertTrue(mainStart >= 0 && elseIdx > mainStart)
        val mainBranch = src.substring(mainStart, elseIdx)
        val permBranch = src.substring(elseIdx)
        assertTrue(mainBranch.contains(".width(36.dp)"))
        assertTrue(mainBranch.contains("pointerInput(stage, reduceMotion)"))
        assertTrue(mainBranch.contains("shouldDismissSheetByDrag("))
        assertTrue(mainBranch.contains("AppHapticLogic.shouldPlay(hapticsEnabled, true)"))
        assertTrue(mainBranch.contains("LinearEasing"))
        assertTrue(mainBranch.contains("spring(dampingRatio = 1f, stiffness = 520f, visibilityThreshold = 0.5f)"))
        assertFalse(permBranch.contains("pointerInput"))
        assertFalse(permBranch.contains("36.dp"))
        assertTrue(src.contains("if (stage != \"main\") dragY.snapTo(0f)"))
        val scrimBgIdx = src.indexOf(".background(LiquidDialogOverlayColor(colors.isDark))")
        val scrimLayerIdx = src.lastIndexOf(".graphicsLayer", scrimBgIdx)
        assertTrue(scrimBgIdx >= 0 && scrimLayerIdx >= 0 && scrimLayerIdx < scrimBgIdx)
        assertFalse(src.contains("MaterialTheme"))
    }
}
