package com.yiyu.app

import com.yiyu.app.ui.liquidglass.AppHapticLogic
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HapticFeedbackLogicTest {

    private fun readMainSource(rel: String): String {
        val candidates = listOf(
            File("src/main/java/$rel"),
            File("app/src/main/java/$rel"),
            File("../app/src/main/java/$rel"),
        )
        val f = candidates.firstOrNull { it.isFile } ?: error("Source not found: $rel")
        return f.readText(Charsets.UTF_8)
    }

    @Test
    fun hapticConstantsStayOnLowApiValues() {
        assertEquals(4, AppHapticLogic.SELECTION_TICK)
        assertEquals(3, AppHapticLogic.TOGGLE_TICK)
        assertEquals(6, AppHapticLogic.EMPHASIS_TICK)
        assertEquals(AppHapticLogic.SELECTION_TICK, AppHapticLogic.constantForSelection())
        assertEquals(AppHapticLogic.TOGGLE_TICK, AppHapticLogic.constantForToggle())
        assertEquals(AppHapticLogic.EMPHASIS_TICK, AppHapticLogic.constantForEmphasis())
    }

    @Test
    fun shouldPlayRequiresBothEnabledAndChanged() {
        assertTrue(AppHapticLogic.shouldPlay(true, true))
        assertFalse(AppHapticLogic.shouldPlay(true, false))
        assertFalse(AppHapticLogic.shouldPlay(false, true))
        assertFalse(AppHapticLogic.shouldPlay(false, false))
    }

    @Test
    fun sourceWiringLocksHapticsPersistenceAndSingleFirePaths() {
        val logicSrc = readMainSource("com/yiyu/app/ui/liquidglass/AppHapticLogic.kt")
        assertFalse(logicSrc.lineSequence().any { it.trim().startsWith("import ") })

        val themeSrc = readMainSource("com/yiyu/app/ui/liquidglass/LiquidGlassTheme.kt")
        assertTrue(themeSrc.contains("LocalHapticsEnabled"))
        assertTrue(themeSrc.contains("hapticsEnabled: Boolean = true"))
        assertTrue(themeSrc.contains("LocalHapticsEnabled provides hapticsEnabled"))

        val storeSrc = readMainSource("com/yiyu/app/data/SettingsStore.kt")
        assertTrue(storeSrc.contains(".putBoolean(\"hapticsEnabled\""))
        assertTrue(storeSrc.contains("prefs.getBoolean(\"hapticsEnabled\", true)"))
        assertTrue(storeSrc.contains("fun setHapticsEnabled(enabled: Boolean)"))

        val switchSrc = readMainSource("com/yiyu/app/ui/liquidglass/GlassSwitch.kt")
        assertTrue(switchSrc.contains("AppHapticLogic"))
        val sLines = switchSrc.lines()
        val hIdx = sLines.indexOfFirst { it.trim() == "if (currentHapticsEnabled) view.performHapticFeedback(AppHapticLogic.constantForToggle())" }
        assertTrue(hIdx >= 0)
        assertEquals("currentOnChange(targetBool)", sLines[hIdx + 1].trim())

        val segSrc = readMainSource("com/yiyu/app/ui/liquidglass/LargeSegmentedControl.kt")
        assertTrue(segSrc.contains("AppHapticLogic"))

        val topBarSrc = readMainSource("com/yiyu/app/ui/liquidglass/TopBarComponents.kt")
        assertTrue(topBarSrc.contains("AppHapticLogic"))
        assertTrue(topBarSrc.contains("AppHapticLogic.shouldPlay(hapticsEnabled, i != targetIdx)"))

        val usageSrc = readMainSource("com/yiyu/app/ui/screens/UsagePrefsScreens.kt")
        val start = usageSrc.indexOf("private fun USwitchRow")
        assertTrue(start >= 0)
        val end = usageSrc.indexOf("\n}\n", start).let { if (it > start) it else usageSrc.length }
        val block = usageSrc.substring(start, end)
        val toggleLines = block.lines().filter { it.contains("onValueChange = ") }
        val switchLines = block.lines().filter { it.contains("onCheckedChange = ") }
        assertEquals(1, toggleLines.size)
        assertEquals(1, switchLines.size)
        assertTrue(toggleLines[0].trim().startsWith("onValueChange = { v ->"))
        assertEquals("onCheckedChange = onChecked,", switchLines[0].trim())
        assertFalse(toggleLines[0] == switchLines[0])

        val appearanceSrc = readMainSource("com/yiyu/app/ui/screens/SettingsAndAboutScreens.kt")
        assertTrue(appearanceSrc.contains("\"轻触反馈\""))
        assertTrue(appearanceSrc.contains("轻触反馈在开关与选项切换时提供轻微震动，也可在系统设置中关闭触摸振动。"))
    }
}
