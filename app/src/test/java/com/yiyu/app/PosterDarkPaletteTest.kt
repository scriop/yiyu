package com.yiyu.app

import com.yiyu.app.poster.PosterPalette
import com.yiyu.app.poster.posterColorsFor
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PosterDarkPaletteTest {

    private fun relLum(argb: Long): Double {
        val r = ((argb shr 16) and 0xFF) / 255.0
        val g = ((argb shr 8) and 0xFF) / 255.0
        val b = (argb and 0xFF) / 255.0
        fun lin(c: Double) = if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
        return 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b)
    }

    private fun contrast(a: Long, b: Long): Double {
        val l1 = maxOf(relLum(a), relLum(b))
        val l2 = minOf(relLum(a), relLum(b))
        return (l1 + 0.05) / (l2 + 0.05)
    }

    @Test
    fun lightPaletteMatchesLegacyConstantsExactly() {
        val l = posterColorsFor(false)
        assertEquals(PosterPalette.BG, l.BG)
        assertEquals(PosterPalette.CARD, l.CARD)
        assertEquals(PosterPalette.RING, l.RING)
        assertEquals(PosterPalette.INK, l.INK)
        assertEquals(PosterPalette.SUB, l.SUB)
        assertEquals(PosterPalette.TEXT2, l.TEXT2)
        assertEquals(PosterPalette.RED, l.RED)
        assertEquals(PosterPalette.RED_DOT, l.RED_DOT)
        assertEquals(PosterPalette.AMBER, l.AMBER)
        assertEquals(PosterPalette.INNER, l.INNER)
        assertEquals(PosterPalette.TRACK, l.TRACK)
        assertEquals(PosterPalette.HAIR, l.HAIR)
        assertEquals(PosterPalette.PILL, l.PILL)
        assertEquals(PosterPalette.PILL_INK, l.PILL_INK)
        assertEquals(PosterPalette.BRAND_INK, l.BRAND_INK)
        assertEquals(PosterPalette.ROW_LINE, l.ROW_LINE)
        assertEquals(PosterPalette.GOLD_DOT, l.GOLD_DOT)
        assertEquals(PosterPalette.GREEN_DOT, l.GREEN_DOT)
        for (s in listOf("缺阵", "出战成疑", "大概率缺阵", "每日观察", "大概率出战", "")) {
            assertEquals(PosterPalette.injuryDotColor(s), l.injuryDotColor(s))
        }
    }

    @Test
    fun darkPaletteUsesDarkSurfacesAndAccessibleTextContrast() {
        val d = posterColorsFor(true)
        val l = posterColorsFor(false)
        assertEquals(0xFF111418L, d.BG)
        assertEquals(0xFF1A1D22L, d.CARD)
        assertTrue(relLum(d.BG) < 0.02)
        assertTrue(relLum(d.CARD) < 0.02)
        assertTrue(relLum(d.INNER) > relLum(d.CARD))
        assertTrue(d.CARD != l.CARD && d.BG != l.BG && d.INK != l.INK)

        for (bg in listOf(d.CARD, d.INNER, d.PILL)) {
            for (fg in listOf(d.INK, d.SUB, d.TEXT2, d.PILL_INK, d.BRAND_INK)) {
                assertTrue("fg=${fg.toString(16)} on bg=${bg.toString(16)} contrast=${contrast(fg, bg)}", contrast(fg, bg) >= 4.5)
            }
        }
        for (bg in listOf(d.CARD, d.INNER)) {
            assertTrue("RED on bg contrast=${contrast(d.RED, bg)}", contrast(d.RED, bg) >= 4.5)
        }
        assertEquals(d.RED_DOT, d.injuryDotColor("缺阵"))
        assertEquals(d.GOLD_DOT, d.injuryDotColor("出战成疑"))
        assertEquals(d.GREEN_DOT, d.injuryDotColor("大概率出战"))
    }

    @Test
    fun singlePosterRedReservedForCoreScoreValue() {
        val baseDir = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }
        val src = File(baseDir, "com/yiyu/app/poster/PlayerPosterRenderer.kt").readText(Charsets.UTF_8)
        assertFalse(src.contains("val scoreP = paint(pc.RED"))
        assertTrue(src.contains("if (i == 0) pc.RED else pc.INK"))
        assertTrue(src.contains("val scoreP = paint(if (d.isPre) pc.SUB else pc.INK, scoreSize, TF_BOLD)"))
        assertFalse(src.contains("scoreLine"))
    }

    @Test
    fun allPosterRenderersAndUiCallSitesUseThemeDarkFlag() {
        val baseDir = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }
        val layoutSrc = File(baseDir, "com/yiyu/app/poster/PosterLayout.kt").readText(Charsets.UTF_8)
        assertFalse(layoutSrc.contains("import android."))
        assertFalse(layoutSrc.contains("import androidx."))

        val renderers = listOf(
            "com/yiyu/app/poster/PosterBitmapRenderer.kt",
            "com/yiyu/app/poster/ReportPosterRenderer.kt",
            "com/yiyu/app/poster/PlayerPosterRenderer.kt",
            "com/yiyu/app/poster/ThreadPosterRenderer.kt",
        )
        for (rel in renderers) {
            val src = File(baseDir, rel).readText(Charsets.UTF_8)
            assertFalse("hardcoded PosterPalette token left in $rel", src.contains("PosterPalette."))
            assertTrue("missing dark param in $rel", src.contains("dark: Boolean = false"))
        }

        val uiChecks = mapOf(
            "com/yiyu/app/ui/screens/MatchDetailScreen.kt" to listOf("renderMatchPoster(context, spec, dark = colors.isDark)", "renderPlayerSinglePoster("),
            "com/yiyu/app/ui/screens/PlayerDetailScreen.kt" to listOf("renderPlayerSeasonPoster(context, spec, dark = colors.isDark)"),
            "com/yiyu/app/ui/screens/MatchReportPickScreen.kt" to listOf("renderReportPoster(context, rows, dateLabel, candidates.size, dark = colors.isDark)"),
            "com/yiyu/app/ui/screens/ThreadDetailScreen.kt" to listOf("renderThreadPoster(context, spec, dark = colors.isDark)"),
        )
        for ((rel, snippets) in uiChecks) {
            val src = File(baseDir, rel).readText(Charsets.UTF_8)
            for (sn in snippets) {
                assertTrue("$sn missing in $rel", src.contains(sn))
            }
        }
        val mdSrc = File(baseDir, "com/yiyu/app/ui/screens/MatchDetailScreen.kt").readText(Charsets.UTF_8)
        assertTrue(mdSrc.contains("dark = colors.isDark,"))

        // protected files unchanged guard not touched here; no rating/odds terms added
        for (rel in renderers) {
            val src = File(baseDir, rel).readText(Charsets.UTF_8)
            for (bad in listOf("评分", "打分", "赔率", "盘口")) {
                assertFalse(bad in src)
            }
        }
    }
}
