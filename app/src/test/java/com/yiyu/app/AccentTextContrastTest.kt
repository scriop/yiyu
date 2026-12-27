package com.yiyu.app

import com.yiyu.app.ui.liquidglass.AccentTextColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AccentTextContrastTest {

    private val originalAccentHex = listOf(
        0xFFF04444L, 0xFF0A84FFL, 0xFF7D4DFFL, 0xFF00A67DL, 0xFFE68A00L,
    )

    private fun surfaces(dark: Boolean): List<Pair<String, Long>> {
        val out = LinkedHashMap<String, Long>()
        if (!dark) {
            val bgBase = 0xFFF2F2F7L
            val white = 0xFFFFFFFFL
            out["bgBase"] = bgBase
            out["pureWhite"] = white
            out["scheme1Thumb/solidGlassButton_F9FAFD"] = 0xFFF9FAFDL
            out["innerFill"] = 0xFFF4F6F9L
            out["innerFillStrong"] = 0xFFEFF2F7L
            val l1Alpha = listOf(0.80f, 0.88f, 0.96f, 0.98f, 1.0f)
            val l2Alpha = listOf(0.62f, 0.70f, 0.78f, 0.88f, 0.95f)
            val l1Bgs = l1Alpha.mapIndexed { i, a -> AccentTextColors.blendOver(white, a, bgBase).also { out["l1Bg_level_$i"] = it } }
            l2Alpha.forEachIndexed { i, a -> out["l2Bg_level_$i"] = AccentTextColors.blendOver(white, a, bgBase) }
            l1Bgs.forEachIndexed { i, l1 ->
                out["scheme1Track_on_l1_$i"] = AccentTextColors.blendOver(0xFF767680L, 0x24 / 255f, l1)
                out["segTrack_on_l1_$i"] = AccentTextColors.blendOver(0xFF767680L, 0.10f, l1)
            }
            out["scheme1Track_on_bgBase"] = AccentTextColors.blendOver(0xFF767680L, 0x24 / 255f, bgBase)
            for (behind in listOf(white, bgBase, 0xFF000000L)) {
                val panel = AccentTextColors.blendOver(white, 0xF5 / 255f, AccentTextColors.blendOver(0xFF29293AL, 0.23f, behind))
                out["dialogPanel_behind_$behind"] = panel
                out["dialogDestructiveBtnBg_behind_$behind"] = AccentTextColors.blendOver(0xFF767680L, 0.12f, panel)
            }
        } else {
            val bgBase = 0xFF111418L
            val cardSolid = 0xFF1A1D22L
            out["bgBase"] = bgBase
            out["cardSolid_1A1D22"] = cardSolid
            out["scheme1Thumb_3C3C42"] = 0xFF3C3C42L
            out["innerFill"] = 0xFF24272DL
            out["innerFillStrong"] = 0xFF2C3037L
            val l1Alpha = listOf(0.52f, 0.66f, 0.80f, 0.90f, 0.97f)
            val l2Alpha = listOf(0.45f, 0.52f, 0.60f, 0.70f, 0.80f)
            val l1Bgs = l1Alpha.mapIndexed { i, a -> AccentTextColors.blendOver(cardSolid, a, bgBase).also { out["l1Bg_level_$i"] = it } }
            l2Alpha.forEachIndexed { i, a -> out["l2Bg_level_$i"] = AccentTextColors.blendOver(cardSolid, a, bgBase) }
            l1Bgs.forEachIndexed { i, l1 ->
                out["scheme1Track_on_l1_$i"] = AccentTextColors.blendOver(0xFF767680L, 0x38 / 255f, l1)
                out["segTrack_on_l1_$i"] = AccentTextColors.blendOver(0xFF767680L, 0.22f, l1)
            }
            out["scheme1Track_on_bgBase"] = AccentTextColors.blendOver(0xFF767680L, 0x38 / 255f, bgBase)
            for (behind in listOf(bgBase, 0xFF000000L, 0xFFFFFFFFL)) {
                val panel = AccentTextColors.blendOver(cardSolid, 0xF2 / 255f, AccentTextColors.blendOver(0xFF121212L, 0.56f, behind))
                out["dialogPanel_behind_$behind"] = panel
                out["dialogDestructiveBtnBg_behind_$behind"] = AccentTextColors.blendOver(0xFF767680L, 0.24f, panel)
            }
        }
        return out.entries.map { it.key to it.value }
    }

    private fun softSurfaces(dark: Boolean, accentIndex: Int): List<Pair<String, Long>> {
        val bgBase = if (dark) 0xFF111418L else 0xFFF2F2F7L
        val cardBase = if (dark) 0xFF1A1D22L else 0xFFFFFFFFL
        val l1Alpha = if (dark) listOf(0.52f, 0.66f, 0.80f, 0.90f, 0.97f) else listOf(0.80f, 0.88f, 0.96f, 0.98f, 1.0f)
        val softAlpha = if (dark) 0.16f else 0.13f
        val orig = originalAccentHex[accentIndex]
        val out = mutableListOf<Pair<String, Long>>()
        out.add("accentSoft_on_bgBase[$accentIndex]" to AccentTextColors.blendOver(orig, softAlpha, bgBase))
        out.add("accentSoft_on_innerFill[$accentIndex]" to AccentTextColors.blendOver(orig, softAlpha, if (dark) 0xFF24272DL else 0xFFF4F6F9L))
        l1Alpha.forEachIndexed { lv, a ->
            val l1 = AccentTextColors.blendOver(cardBase, a, bgBase)
            out.add("accentSoft_on_l1_${lv}_[$accentIndex]" to AccentTextColors.blendOver(orig, softAlpha, l1))
        }
        return out
    }

    @Test
    fun paletteHexValuesAndIndexClamping() {
        assertEquals(listOf(0xFFC11010L, 0xFF005FBFL, 0xFF642AFFL, 0xFF007055L, 0xFF905700L), AccentTextColors.lightHex)
        assertEquals(listOf(0xFFF58989L, 0xFF64ADF5L, 0xFFB399F8L, 0xFF0CC093L, 0xFFED940FL), AccentTextColors.darkHex)
        assertEquals(5, AccentTextColors.lightHex.size)
        assertEquals(5, AccentTextColors.darkHex.size)

        for (dark in listOf(false, true)) {
            assertEquals(AccentTextColors.forAccent(dark, 0), AccentTextColors.forAccent(dark, -1))
            assertEquals(AccentTextColors.forAccent(dark, 0), AccentTextColors.forAccent(dark, Int.MIN_VALUE))
            assertEquals(AccentTextColors.forAccent(dark, 4), AccentTextColors.forAccent(dark, 5))
            assertEquals(AccentTextColors.forAccent(dark, 4), AccentTextColors.forAccent(dark, Int.MAX_VALUE))
            for (i in 0..4) {
                assertEquals(expectedSameIndex(dark, i), AccentTextColors.forAccent(dark, i))
            }
        }
    }

    private fun expectedSameIndex(dark: Boolean, i: Int): Long =
        if (dark) AccentTextColors.darkHex[i] else AccentTextColors.lightHex[i]

    @Test
    fun lightAccentTextContrastMeets45Everywhere() {
        val bgs = surfaces(false)
        for (i in 0..4) {
            val fg = AccentTextColors.forAccent(false, i)
            val allBgs = bgs + softSurfaces(false, i)
            for ((name, bg) in allBgs) {
                val ratio = AccentTextColors.contrastRatio(fg, bg)
                assertTrue(
                    "light accentText[$i] on $name (#${bg.toString(16)}) ratio=${"%.3f".format(ratio)} < 4.5",
                    ratio >= 4.5,
                )
            }
        }
    }

    @Test
    fun darkAccentTextContrastMeets45Everywhere() {
        val bgs = surfaces(true)
        for (i in 0..4) {
            val fg = AccentTextColors.forAccent(true, i)
            val allBgs = bgs + softSurfaces(true, i)
            for ((name, bg) in allBgs) {
                val ratio = AccentTextColors.contrastRatio(fg, bg)
                assertTrue(
                    "dark accentText[$i] on $name (#${bg.toString(16)}) ratio=${"%.3f".format(ratio)} < 4.5",
                    ratio >= 4.5,
                )
            }
        }
    }

    @Test
    fun originalAccentHexStillFailThumbBaselineLockingWcagMath() {
        val expectedLightThumb = listOf(3.58, 3.49, 4.60, 2.98, 2.52)
        val expectedDarkThumb = listOf(2.93, 3.00, 2.28, 3.52, 4.17)
        for (i in 0..4) {
            val rLight = AccentTextColors.contrastRatio(originalAccentHex[i], 0xFFF9FAFDL)
            val rDark = AccentTextColors.contrastRatio(originalAccentHex[i], 0xFF3C3C42L)
            assertEquals(expectedLightThumb[i], Math.round(rLight * 100.0) / 100.0, 0.0001)
            assertEquals(expectedDarkThumb[i], Math.round(rDark * 100.0) / 100.0, 0.0001)
            assertTrue(rLight < 4.5 || rDark < 4.5)
            assertTrue(AccentTextColors.contrastRatio(AccentTextColors.lightHex[i], 0xFFF9FAFDL) >= 4.5)
            assertTrue(AccentTextColors.contrastRatio(AccentTextColors.darkHex[i], 0xFF3C3C42L) >= 4.5)
        }
    }

    @Test
    fun luminanceAndBlendPrimitivesAreCorrect() {
        assertEquals(1.0, AccentTextColors.relativeLuminance(0xFFFFFFFFL), 1e-9)
        assertEquals(0.0, AccentTextColors.relativeLuminance(0xFF000000L), 1e-9)
        assertEquals(21.0, AccentTextColors.contrastRatio(0xFF000000L, 0xFFFFFFFFL), 1e-9)
        assertEquals(0xFF808080L, AccentTextColors.blendOver(0xFF000000L, 0.5f, 0xFFFFFFFFL))
        assertEquals(0xFF123456L, AccentTextColors.blendOver(0xFF123456L, 5f, 0xFFFFFFFFL))
        assertEquals(0xFFFFFFFFL, AccentTextColors.blendOver(0xFF123456L, -1f, 0xFFFFFFFFL))
    }

    private fun readMainSource(relPath: String): String {
        val candidates = listOf(
            File("src/main/java/$relPath"),
            File("app/src/main/java/$relPath"),
            File("../app/src/main/java/$relPath"),
        )
        val f = candidates.firstOrNull { it.isFile }
        assertNotNull("source file not found: $relPath", f)
        return f!!.readText(Charsets.UTF_8)
    }

    @Test
    fun sourceWiringLocksAccentTextForTextAndKeepsAccentForSolidUi() {
        val accentTextSrc = readMainSource("com/yiyu/app/ui/liquidglass/AccentTextColors.kt")
        assertFalse("AccentTextColors.kt must have zero imports", accentTextSrc.lines().any { it.trimStart().startsWith("import ") })

        val themeSrc = readMainSource("com/yiyu/app/ui/liquidglass/LiquidGlassTheme.kt")
        assertTrue(themeSrc.contains("val accentText: Color,"))
        assertTrue(themeSrc.contains("val accentText = Color(AccentTextColors.forAccent(dark, accentIndex))"))
        for (preset in listOf(
            "AccentPreset(\"珊瑚红\", Color(0xFFF04444), 0xFFF04444L)",
            "AccentPreset(\"苹果蓝\", Color(0xFF0A84FF), 0xFF0A84FFL)",
            "AccentPreset(\"极光紫\", Color(0xFF7D4DFF), 0xFF7D4DFFL)",
            "AccentPreset(\"翡翠绿\", Color(0xFF00A67D), 0xFF00A67DL)",
            "AccentPreset(\"琥珀橙\", Color(0xFFE68A00), 0xFFE68A00L)",
        )) {
            assertTrue("original AccentPresets entry must stay unchanged: $preset", themeSrc.contains(preset))
        }

        val bottomBarLines = readMainSource("com/yiyu/app/ui/liquidglass/GlassBottomBar.kt").lines().map { it.trim() }
        assertTrue(bottomBarLines.any { it == "targetValue = if (index == lensState.localIndex) colors.accentText else colors.tabLabel," })

        val segSrc = readMainSource("com/yiyu/app/ui/liquidglass/LargeSegmentedControl.kt")
        assertTrue(segSrc.contains("if (active) colors.accentText else colors.text1"))
        val topBarSrc = readMainSource("com/yiyu/app/ui/liquidglass/TopBarComponents.kt")
        assertTrue(topBarSrc.contains("if (active) colors.accentText else colors.text2"))

        val playerSrc = readMainSource("com/yiyu/app/ui/screens/PlayerDetailScreen.kt")
        assertTrue(playerSrc.contains("maxPaint.color = colors.accentText.toArgb()"))
        assertTrue(playerSrc.contains("drawPath(curvePath, color = colors.accent"))
        assertTrue(playerSrc.contains("drawCircle(colors.accent, radius = 3.2.dp.toPx()"))

        val dialogShellLines = readMainSource("com/yiyu/app/ui/components/LiquidDialogShell.kt").lines().map { it.trim() }
        assertTrue(dialogShellLines.contains("primary -> colors.accentFill"))
        assertTrue(dialogShellLines.contains("destructive -> colors.accentText"))

        val stateCardsSrc = readMainSource("com/yiyu/app/ui/components/StateCards.kt")
        assertTrue(stateCardsSrc.contains(".background(colors.accentFill"))

        val updateSrc = readMainSource("com/yiyu/app/ui/components/UpdateDialog.kt")
        assertTrue(updateSrc.contains("backgroundColor = colors.accentFill"))
        assertTrue(updateSrc.contains("backgroundColor == LiquidTheme.colors.accentFill"))
        assertFalse(updateSrc.contains("backgroundColor = colors.accent,"))
        assertTrue(updateSrc.lines().map { it.trim() }.any { it == "color = colors.accentText," })

        val threadSrc = readMainSource("com/yiyu/app/ui/screens/ThreadDetailScreen.kt")
        assertTrue(threadSrc.contains("tStyle(colors.accentText"))
        assertFalse(threadSrc.contains("tStyle(colors.accent,"))

        val matchDetailSrc = readMainSource("com/yiyu/app/ui/screens/MatchDetailScreen.kt")
        assertTrue(matchDetailSrc.contains("val homeTextColor = homeColor ?: colors.text1"))
        assertTrue(matchDetailSrc.contains("homeValueColor = homeTextColor"))
        assertTrue(matchDetailSrc.contains("awayValueColor = awayTextColor"))
        assertFalse(matchDetailSrc.contains("style = TextStyle(color = colors.accent,"))
    }
}
