package com.yiyu.app

import com.yiyu.app.ui.liquidglass.clampSliderFraction
import com.yiyu.app.ui.liquidglass.shouldAnimatePagerAdjacent
import com.yiyu.app.ui.liquidglass.sliderDragFractionFromDelta
import com.yiyu.app.ui.liquidglass.sliderFractionFromPosition
import com.yiyu.app.ui.liquidglass.sliderSnapFraction
import com.yiyu.app.ui.liquidglass.sliderValueFromFraction
import com.yiyu.app.ui.liquidglass.switchTargetChecked
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ControlGestureTest {

    @Test
    fun switchTapFlipsOnceAndDragSettlesAtHalfway() {
        assertTrue(switchTargetChecked(dragged = false, fraction = 0f, currentChecked = false))
        assertFalse(switchTargetChecked(dragged = false, fraction = 1f, currentChecked = true))

        assertFalse(switchTargetChecked(dragged = true, fraction = 0.49f, currentChecked = true))
        assertTrue(switchTargetChecked(dragged = true, fraction = 0.5f, currentChecked = false))
        assertTrue(switchTargetChecked(dragged = true, fraction = 0.99f, currentChecked = false))
        assertFalse(switchTargetChecked(dragged = true, fraction = 0.1f, currentChecked = false))

        val target = switchTargetChecked(dragged = true, fraction = 0.8f, currentChecked = true)
        assertEquals(true, target)
        assertFalse("Drag to same side must not fire duplicate callback", target != true)
    }

    @Test
    fun sliderFractionClampsAndMapsPositions() {
        assertEquals(0f, clampSliderFraction(Float.NaN), 0.0001f)
        assertEquals(0f, clampSliderFraction(-0.5f), 0.0001f)
        assertEquals(1f, clampSliderFraction(1.5f), 0.0001f)
        assertEquals(0.25f, clampSliderFraction(0.25f), 0.0001f)

        assertEquals(0f, sliderFractionFromPosition(20f, 400f, 40f), 0.0001f)
        assertEquals(1f, sliderFractionFromPosition(380f, 400f, 40f), 0.0001f)
        assertEquals(0.5f, sliderFractionFromPosition(200f, 400f, 40f), 0.0001f)
        assertEquals(0f, sliderFractionFromPosition(-100f, 400f, 40f), 0.0001f)
        assertEquals(1f, sliderFractionFromPosition(900f, 400f, 40f), 0.0001f)
        assertEquals(1f, sliderFractionFromPosition(20f, 400f, 40f, isLtr = false), 0.0001f)
        assertEquals(0.5f, sliderFractionFromPosition(200f, 400f, 40f, isLtr = false), 0.0001f)
    }

    @Test
    fun sliderDeltaDragAndSnapIntervals() {
        assertEquals(0.75f, sliderDragFractionFromDelta(0.5f, 90f, 360f), 0.0001f)
        assertEquals(0f, sliderDragFractionFromDelta(0.5f, -900f, 360f), 0.0001f)
        assertEquals(1f, sliderDragFractionFromDelta(0.8f, 900f, 360f), 0.0001f)
        assertEquals(0.75f, sliderDragFractionFromDelta(0.5f, -90f, 360f, isLtr = false), 0.0001f)

        assertEquals(0.37f, sliderSnapFraction(0.37f, 0), 0.0001f)
        assertEquals(0f, sliderSnapFraction(0.12f, 4), 0.0001f)
        assertEquals(0.25f, sliderSnapFraction(0.2f, 4), 0.0001f)
        assertEquals(0.5f, sliderSnapFraction(0.62f, 4), 0.0001f)
        assertEquals(0.75f, sliderSnapFraction(0.8f, 4), 0.0001f)
        assertEquals(1f, sliderSnapFraction(0.99f, 4), 0.0001f)
        assertEquals(0f, sliderSnapFraction(-0.3f, 4), 0.0001f)
        assertEquals(1f, sliderSnapFraction(1.4f, 4), 0.0001f)

        assertEquals(1.0f, sliderValueFromFraction(0.25f, 0f, 4f), 0.0001f)
        assertEquals(3.0f, sliderValueFromFraction(0.75f, 0f, 4f), 0.0001f)
        assertEquals(0.5f, sliderValueFromFraction(0.5f, 0f, 1f), 0.0001f)
    }

    @Test
    fun pagerClickAdjacentThreshold() {
        assertTrue(shouldAnimatePagerAdjacent(0, 1))
        assertTrue(shouldAnimatePagerAdjacent(1, 0))
        assertTrue(shouldAnimatePagerAdjacent(2, 2))
        assertFalse(shouldAnimatePagerAdjacent(0, 2))
        assertFalse(shouldAnimatePagerAdjacent(0, 4))
        assertFalse(shouldAnimatePagerAdjacent(4, 1))
    }
}
