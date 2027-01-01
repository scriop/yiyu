package com.yiyu.app

import com.yiyu.app.ui.navigation.InjuriesHubRoute
import com.yiyu.app.ui.navigation.MainShellRoute
import com.yiyu.app.ui.navigation.SearchRoute
import com.yiyu.app.ui.navigation.TradeHubRoute
import com.yiyu.app.ui.navigation.shortcutMainPageIndex
import com.yiyu.app.ui.navigation.shortcutSecondaryRoute
import com.yiyu.app.ui.navigation.shortcutSeedStack
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortcutLaunchDirectTest {

    private fun readProjectFile(rel: String): String {
        val path = rel.removePrefix("app/")
        val f = listOf(File(rel), File(path), File("app/$path")).firstOrNull { it.isFile }
        assertTrue("file not found: $rel", f != null)
        return f!!.readText(Charsets.UTF_8)
    }

    @Test
    fun secondaryShortcutsSeedTwoItemStackForColdStart() {
        assertEquals(listOf(MainShellRoute, SearchRoute), shortcutSeedStack("search", true))
        val trade = shortcutSeedStack("trade", true)
        assertEquals(2, trade.size)
        assertEquals(MainShellRoute, trade.first())
        assertEquals(TradeHubRoute(), trade.lastOrNull())
        assertEquals(listOf(MainShellRoute, InjuriesHubRoute), shortcutSeedStack("injuries", true))

        assertEquals(SearchRoute, shortcutSecondaryRoute("search", true))
        assertEquals(InjuriesHubRoute, shortcutSecondaryRoute("injuries", true))
        assertEquals(TradeHubRoute(), shortcutSecondaryRoute("trade", true))
    }

    @Test
    fun matchAndUnknownColdShortcutsUseSingleMainShellSeed() {
        for (action in listOf("match", null, "unknown")) {
            val seed = shortcutSeedStack(action, true)
            assertEquals(listOf(MainShellRoute), seed)
            assertEquals(1, seed.size)
            assertEquals(1, seed.count { it is MainShellRoute })
        }
        assertEquals(1, shortcutMainPageIndex("match", true))
        assertNull(shortcutMainPageIndex("search", true))
        assertNull(shortcutMainPageIndex(null, true))
        assertNull(shortcutMainPageIndex("trade", true))
    }

    @Test
    fun disclaimerNotAcceptedNeverSeedsShortcutOrMainPage() {
        for (action in listOf("search", "trade", "injuries", "match", null, "unknown")) {
            assertEquals(listOf(MainShellRoute), shortcutSeedStack(action, false))
            assertNull(shortcutMainPageIndex(action, false))
            assertNull(shortcutSecondaryRoute(action, false))
        }
    }

    @Test
    fun sourceGuardsForDirectColdShortcutLaunch() {
        val logic = readProjectFile("app/src/main/java/com/yiyu/app/ui/navigation/ShortcutLaunchLogic.kt")
        val badImports = listOf("import and" + "roid.", "import and" + "roidx.", "import java." + "time")
        for (b in badImports) assertFalse("unexpected import $b", logic.contains(b))

        val root = readProjectFile("app/src/main/java/com/yiyu/app/AppRoot.kt")
        assertTrue(root.contains("shortcutSeedStack("))
        assertTrue(root.contains("coldStartShortcut"))
        assertTrue(root.contains("initialPageOverride = coldStartMainPage"))
        assertTrue(root.contains("Snapshot.withMutableSnapshot"))
        assertTrue(root.contains("instantShortcutTransition"))
        val hotSeg = root.substringAfter("LaunchedEffect(externalShortcutAction?.value, settings.disclaimerAccepted)")
            .substringBefore("LaunchedEffect(settings.disclaimerAccepted)")
        assertFalse(hotSeg.contains("backStack.add("))
        assertFalse(hotSeg.contains("while (backStack.size > 1)"))
        assertEquals(17, root.split("transition = if (reduceMotion) NavTransitions.None else detailExpansion").size - 1)

        val shell = readProjectFile("app/src/main/java/com/yiyu/app/ui/MainShell.kt")
        assertTrue(shell.contains("initialPageOverride ?: resolveStartupPageIndex("))
        assertTrue(shell.contains("selectedIndex = pagerState.currentPage"))
        assertTrue(shell.contains("pagerState.requestScrollToPage("))
    }
}
