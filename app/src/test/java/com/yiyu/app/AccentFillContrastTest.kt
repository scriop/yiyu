package com.yiyu.app

import com.yiyu.app.ui.liquidglass.AccentFillColors
import com.yiyu.app.ui.liquidglass.AccentTextColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AccentFillContrastTest {

    @Test
    fun fillHexListExactAndIndexClamping() {
        assertEquals(listOf(0xFFE81313L, 0xFF0072E6L, 0xFF7D4DFFL, 0xFF008565L, 0xFFA96500L), AccentFillColors.hexList)
        assertEquals(5, AccentFillColors.hexList.size)
        assertEquals(AccentFillColors.hexList[0], AccentFillColors.forAccent(-1))
        assertEquals(AccentFillColors.hexList[4], AccentFillColors.forAccent(5))
        assertEquals(AccentFillColors.hexList[0], AccentFillColors.forAccent(Int.MIN_VALUE))
        assertEquals(AccentFillColors.hexList[4], AccentFillColors.forAccent(Int.MAX_VALUE))
        for (i in 0..4) {
            assertEquals(AccentFillColors.hexList[i], AccentFillColors.forAccent(i))
        }
    }

    @Test
    fun whiteTextContrastAndSurfaceSeparationPassThresholds() {
        for (i in AccentFillColors.hexList.indices) {
            val fill = AccentFillColors.hexList[i]
            val whiteRatio = AccentTextColors.contrastRatio(fill, 0xFFFFFFFFL)
            val darkSep = AccentTextColors.contrastRatio(fill, 0xFF1A1D22L)
            val lightSep = AccentTextColors.contrastRatio(fill, 0xFFF9FAFDL)
            assertTrue("fill[$i] white text ratio=$whiteRatio < 4.5", whiteRatio >= 4.5)
            assertTrue("fill[$i] dark card separation=$darkSep < 3.4", darkSep >= 3.4)
            assertTrue("fill[$i] light bg separation=$lightSep < 4.3", lightSep >= 4.3)
        }
    }

    private fun readMainSource(relPath: String): String {
        val candidates = listOf(
            File("src/main/java/$relPath"),
            File("app/src/main/java/$relPath"),
            File("../app/src/main/java/$relPath"),
        )
        val f = candidates.firstOrNull { it.isFile }
        assertNotNull("source not found: $relPath", f)
        return f!!.readText(Charsets.UTF_8)
    }

    @Test
    fun sourceWiringAndOriginalPresetsAndNonButtonColorsStayUnchanged() {
        val fillSrc = readMainSource("com/yiyu/app/ui/liquidglass/AccentFillColors.kt")
        assertFalse("AccentFillColors.kt must have zero imports", fillSrc.lines().any { it.trimStart().startsWith("import ") })

        val themeSrc = readMainSource("com/yiyu/app/ui/liquidglass/LiquidGlassTheme.kt")
        assertTrue(themeSrc.contains("val accentFill: Color = accent,"))
        assertTrue(themeSrc.contains("val accentFill = Color(AccentFillColors.forAccent(accentIndex))"))
        assertEquals(2, themeSrc.split("accentFill = accentFill,").size - 1)
        assertTrue(themeSrc.contains("val accentText: Color,"))
        assertTrue(themeSrc.contains("val accentSoft: Color,"))
        assertTrue(themeSrc.contains("val accentBorder: Color,"))
        for (preset in listOf(
            "AccentPreset(\"珊瑚红\", Color(0xFFF04444), 0xFFF04444L)",
            "AccentPreset(\"苹果蓝\", Color(0xFF0A84FF), 0xFF0A84FFL)",
            "AccentPreset(\"极光紫\", Color(0xFF7D4DFF), 0xFF7D4DFFL)",
            "AccentPreset(\"翡翠绿\", Color(0xFF00A67D), 0xFF00A67DL)",
            "AccentPreset(\"琥珀橙\", Color(0xFFE68A00), 0xFFE68A00L)",
        )) {
            assertTrue("AccentPreset must keep original color: $preset", themeSrc.contains(preset))
        }

        val dialogSrc = readMainSource("com/yiyu/app/ui/components/LiquidDialogShell.kt")
        assertTrue(dialogSrc.contains("primary -> colors.accentFill"))
        assertTrue(dialogSrc.contains("primary -> Color.White"))
        assertTrue(dialogSrc.contains("destructive -> colors.accentText"))
        assertTrue(dialogSrc.contains(".height(48.dp)"))

        val stateCardsSrc = readMainSource("com/yiyu/app/ui/components/StateCards.kt")
        assertTrue(stateCardsSrc.contains(".background(colors.accentFill, RoundedCornerShape(percent = 50))"))
        assertTrue(stateCardsSrc.contains("Color.White"))

        val updateSrc = readMainSource("com/yiyu/app/ui/components/UpdateDialog.kt")
        assertEquals(4, updateSrc.split("backgroundColor = colors.accentFill,").size - 1)
        assertFalse(updateSrc.contains("backgroundColor = colors.accent,"))
        assertTrue(updateSrc.contains("val primary = backgroundColor == LiquidTheme.colors.accentFill && textColor == Color.White"))
        assertEquals(4, updateSrc.split("textColor = colors.text1,").size - 1)

        // Non-button accent usages remain original colors.accent
        val switchSrc = readMainSource("com/yiyu/app/ui/liquidglass/GlassSwitch.kt")
        assertTrue(switchSrc.contains("val accentColor = colors.accent"))
        assertFalse(switchSrc.contains("accentFill"))
        val sliderSrc = readMainSource("com/yiyu/app/ui/liquidglass/LiquidSlider.kt")
        assertTrue(sliderSrc.contains("val accentColor = colors.accent"))
        assertFalse(sliderSrc.contains("accentFill"))
    }
}
