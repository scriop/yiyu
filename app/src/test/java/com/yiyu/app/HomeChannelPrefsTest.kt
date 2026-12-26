package com.yiyu.app

import com.yiyu.app.data.moveHomeVisibleChannel
import com.yiyu.app.data.parseVisibleHomeChannelIds
import com.yiyu.app.data.resolveHomeDefaultChannelId
import com.yiyu.app.data.toggleHomeChannelVisible
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeChannelPrefsTest {
    private val allIds = listOf("recommend", "hot", "gambia", "basketball", "esport", "digital")

    @Test
    fun parseVisibleHandlesBlankDirtyDuplicatesAndWhitespace() {
        assertEquals(allIds, parseVisibleHomeChannelIds("", allIds))
        assertEquals(allIds, parseVisibleHomeChannelIds("   ", allIds))
        assertEquals(allIds, parseVisibleHomeChannelIds("unknown1,foo,bar2", allIds))
        assertEquals(listOf("digital", "recommend", "hot"), parseVisibleHomeChannelIds(" digital, ,recommend,digital,unknown,hot,recommend ", allIds))
    }

    @Test
    fun toggleCannotRemoveLastVisibleItem() {
        val raw = "gambia"
        val (out, ok) = toggleHomeChannelVisible(raw, "gambia", allIds)
        assertFalse(ok)
        assertEquals(raw, out)

        // Also unknown channel id is rejected without touching string
        val (out2, ok2) = toggleHomeChannelVisible(raw, "not_exist", allIds)
        assertFalse(ok2)
        assertEquals(raw, out2)
    }

    @Test
    fun toggleDefaultFallbackAndNonDefaultKeepsDefaultAndReinsertsInPoolOrder() {
        val raw = "recommend,hot,gambia,basketball"
        val defRaw = "gambia"
        // Remove non-default item 'hot' -> default stays recommend
        val (afterNonDef, ok1) = toggleHomeChannelVisible(raw, "hot", allIds)
        assertTrue(ok1)
        assertEquals(listOf("recommend", "gambia", "basketball"), parseVisibleHomeChannelIds(afterNonDef, allIds))
        assertEquals("recommend", resolveHomeDefaultChannelId("recommend", parseVisibleHomeChannelIds(afterNonDef, allIds)))

        // Remove current default item 'gambia' -> default falls back to first visible ('recommend')
        val (afterDefRemoved, ok2) = toggleHomeChannelVisible(raw, "gambia", allIds)
        assertTrue(ok2)
        val visAfterDef = parseVisibleHomeChannelIds(afterDefRemoved, allIds)
        assertEquals("recommend", resolveHomeDefaultChannelId(defRaw, visAfterDef))

        // Remove first visible 'recommend' when default='hot' -> 'hot' remains valid
        val (afterFirstRemoved, ok3) = toggleHomeChannelVisible(raw, "recommend", allIds)
        assertTrue(ok3)
        val vis3 = parseVisibleHomeChannelIds(afterFirstRemoved, allIds)
        assertEquals("hot", resolveHomeDefaultChannelId("hot", vis3))

        // Re-enable hidden 'esport' -> inserted according to allIds relative order after smaller-index visible items
        val partial = "basketball,digital"
        val (reAdded, ok4) = toggleHomeChannelVisible(partial, "esport", allIds)
        assertTrue(ok4)
        assertEquals("basketball,esport,digital", reAdded)
    }

    @Test
    fun moveOnlySwapsVisibleNeighborsAndBoundaryNoOps() {
        val raw = "gambia,recommend,digital"
        assertEquals("recommend,gambia,digital", moveHomeVisibleChannel(raw, "gambia", 1, allIds))
        assertEquals("recommend,digital,gambia", moveHomeVisibleChannel("recommend,gambia,digital", "digital", -1, allIds))

        // Boundary no-ops still return visible-only CSV
        assertEquals(raw, moveHomeVisibleChannel(raw, "gambia", -1, allIds))
        assertEquals(raw, moveHomeVisibleChannel(raw, "digital", 1, allIds))
        assertEquals("gambia,recommend,digital", moveHomeVisibleChannel(raw, "hot", -1, allIds))
        assertEquals("gambia,recommend,digital", moveHomeVisibleChannel(raw, "hot", 1, allIds))
        assertEquals(raw, moveHomeVisibleChannel(raw, "gambia", 2, allIds))

        // Dirty raw input normalizes to visible-only ids on boundary no-op
        val dirtyOut = moveHomeVisibleChannel("gambia,unknown,gambia", "gambia", -1, allIds)
        assertEquals("gambia", dirtyOut)
    }

    @Test
    fun defaultResolutionFallbackAndResetEmptySemantics() {
        val vis = listOf("basketball", "digital")
        assertEquals("digital", resolveHomeDefaultChannelId("digital", vis))
        assertEquals("basketball", resolveHomeDefaultChannelId("recommend", vis))
        assertEquals("basketball", resolveHomeDefaultChannelId("", vis))
        assertEquals("fallback_keep", resolveHomeDefaultChannelId("fallback_keep", emptyList()))

        assertEquals(allIds, parseVisibleHomeChannelIds("", allIds))
        assertEquals("recommend", resolveHomeDefaultChannelId("recommend", parseVisibleHomeChannelIds("", allIds)))
    }
}
