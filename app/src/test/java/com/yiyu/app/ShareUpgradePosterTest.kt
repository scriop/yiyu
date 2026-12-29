package com.yiyu.app

import com.yiyu.app.data.NbaTeamHistoryFacts
import com.yiyu.app.data.PlayerTeamExtraLogic
import com.yiyu.app.poster.CareerHonorLine
import com.yiyu.app.poster.buildHeritageSumCells
import com.yiyu.app.poster.buildPlayerSeasonHeights
import com.yiyu.app.poster.careerHighlightHeights
import com.yiyu.app.poster.computePlayerDetailBoxHeight
import com.yiyu.app.poster.computePosterStack
import com.yiyu.app.poster.computeTradePosterStack
import com.yiyu.app.poster.formatCommaInt
import com.yiyu.app.poster.hasValidShareHeat
import com.yiyu.app.poster.heritageHeights
import com.yiyu.app.poster.isTradePickAsset
import com.yiyu.app.poster.resolveSeasonShareFilter
import com.yiyu.app.poster.toTradeAssetLines
import com.yiyu.app.poster.wrapPosterByWords
import com.yiyu.app.poster.wrapShamsMixedText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ShareUpgradePosterTest {

    private fun readSource(rel: String): String {
        val f = listOf(File("src/main/$rel"), File("app/src/main/$rel")).firstOrNull { it.isFile }
        assertNotNull("missing source $rel", f)
        return f!!.readText(Charsets.UTF_8)
    }

    @Test
    fun commaFormatAndCareerHeights() {
        assertEquals("27,068", formatCommaInt("27068"))
        assertEquals("1,088", formatCommaInt("1088"))
        assertEquals("—", formatCommaInt("-"))
        assertEquals("—", formatCommaInt("  "))
        assertEquals("73.5", formatCommaInt("73.5"))

        val h4 = careerHighlightHeights(4)
        assertEquals(listOf(196, 332, 360), h4)
        val s4 = computePosterStack(left = 80, width = 920, startY = 392, sectionHeights = h4)
        assertEquals(1520, s4.canvasHeight)

        val h0 = careerHighlightHeights(0)
        assertEquals(listOf(196, 332), h0)
        val s0 = computePosterStack(left = 80, width = 920, startY = 392, sectionHeights = h0)
        // 荣誉卡高 360 + 模块间距 32 = 减少 392，1520 - 392 = 1128
        assertEquals(1128, s0.canvasHeight)
        assertEquals(h4[2] + 32, s4.canvasHeight - s0.canvasHeight)

        val lines = listOf(CareerHonorLine("常规赛 MVP", "2016、2015", "×2"))
        assertEquals(1, lines.size)
    }

    @Test
    fun heatValidityAndSeasonPosterHeights() {
        assertFalse(hasValidShareHeat(null))
        val allZero = PlayerTeamExtraLogic.ShootHeatmapData(
            areas = List(14) { PlayerTeamExtraLogic.ShootAreaZone(areaId = it + 1, fgs = "0", level = "0") },
        )
        assertFalse(hasValidShareHeat(allZero))
        val oneValid = PlayerTeamExtraLogic.ShootHeatmapData(
            areas = List(14) { i ->
                if (i == 5) PlayerTeamExtraLogic.ShootAreaZone(areaId = 6, fgs = "12", fgm = "5", fgp = "41.7%", level = "2")
                else PlayerTeamExtraLogic.ShootAreaZone(areaId = i + 1, fgs = "0", level = "0")
            },
        )
        assertTrue(hasValidShareHeat(oneValid))

        val noHeat = computePosterStack(left = 80, width = 920, startY = 392, sectionHeights = buildPlayerSeasonHeights(true, false))
        assertEquals(1102, noHeat.canvasHeight)
        val withHeat = computePosterStack(left = 80, width = 920, startY = 392, sectionHeights = buildPlayerSeasonHeights(true, true))
        assertEquals(2052, withHeat.canvasHeight)
        assertEquals(918 + 32, withHeat.canvasHeight - noHeat.canvasHeight)
    }

    @Test
    fun seasonShareFilterBranches() {
        val d = resolveSeasonShareFilter(
            selectedTab = 1, selectedYear = 2020, statType = 2, careerYearConst = -1, curYear = 2027,
            heatYear = 2026, heatType = 2, dataYear = 2023, dataStageType = 3,
        )
        assertEquals(2023, d.avgYear)
        assertFalse(d.regular)
        assertFalse(d.isCareerAvg)
        assertEquals("2022-23 · 季后赛", d.label)

        val h = resolveSeasonShareFilter(
            selectedTab = 2, selectedYear = 2020, statType = 2, careerYearConst = -1, curYear = 2027,
            heatYear = 2022, heatType = 2, dataYear = 2023, dataStageType = 3,
        )
        assertEquals(2022, h.avgYear)
        assertTrue(h.regular)
        assertEquals("2021-22 · 常规赛", h.label)

        val o = resolveSeasonShareFilter(
            selectedTab = 0, selectedYear = 2024, statType = 3, careerYearConst = -1, curYear = 2027,
            heatYear = 2022, heatType = 2, dataYear = 2023, dataStageType = 2,
        )
        assertEquals(2024, o.avgYear)
        assertFalse(o.regular)
        assertFalse(o.isCareerAvg)
        assertEquals("2023-24 · 季后赛", o.label)

        val c = resolveSeasonShareFilter(
            selectedTab = 0, selectedYear = -1, statType = 2, careerYearConst = -1, curYear = 2027,
            heatYear = 2025, heatType = 2, dataYear = 2023, dataStageType = 2,
        )
        assertTrue(c.isCareerAvg)
        assertEquals("生涯场均（不附单季热图）", c.label)
        assertEquals("生涯场均（不附单季热图）", resolveSeasonShareFilter(0, -1, 2, -1, 2027, 2025, 2, 2023, 2).label)
    }

    @Test
    fun tradeAssetsWrappingAndStackGeometry() {
        assertTrue(isTradePickAsset("次轮互换 ×1"))
        assertTrue(isTradePickAsset("现金"))
        assertFalse(isTradePickAsset("勒布朗·詹姆斯"))

        val five = listOf("勒布朗", "2028 首轮", "现金", "未来次轮", "里夫斯")
        val lines = toTradeAssetLines(five)
        assertEquals(5, lines.size)
        assertEquals(4, lines.take(4).size)
        assertEquals("等 5 项", lines.last().text)
        assertTrue(lines.last().isPick)
        assertTrue(lines[1].isPick)
        assertTrue(lines[2].isPick)
        assertFalse(lines[0].isPick)

        assertEquals(emptyList<String>(), wrapPosterByWords("   ", 100f, 3) { it.length.toFloat() })
        assertEquals(emptyList<String>(), wrapPosterByWords("abc def", 100f, 0) { it.length.toFloat() })
        val wrapped = wrapPosterByWords("alpha beta gamma delta epsilon zeta eta theta", 14f, 3) { it.length.toFloat() }
        assertEquals(3, wrapped.size)
        assertTrue(wrapped.all { it.length <= 14 })
        assertTrue(wrapped.last().endsWith("…"))
        val mixed = wrapShamsMixedText("库明加的场均数据为14.3分、5.5个篮板和2.6次助攻，Kuminga出战", 70f, 12) { it.length.toFloat() * 10f }
        assertTrue(mixed.isNotEmpty())
        assertTrue(mixed.none { it.endsWith("14.") })
        assertTrue(mixed.any { it.contains("14.3") })
        assertTrue(mixed.any { it.contains("Kuminga") })

        val hardCut = wrapPosterByWords("Supercalifragilisticexpialidocious", 10f, 6) { it.length.toFloat() }
        assertTrue(hardCut.isNotEmpty())
        assertTrue(hardCut.all { it.length <= 10 })

        val s31 = computeTradePosterStack(3, 1, 3)
        assertEquals(581, s31.boxes[0].height)
        assertEquals(841, s31.canvasHeight)
        assertEquals(s31.canvasHeight, computeTradePosterStack(1, 3, 3).canvasHeight)
        val s1en = computeTradePosterStack(2, 2, 1)
        val s4en = computeTradePosterStack(2, 2, 4)
        assertEquals(3 * 46, s4en.canvasHeight - s1en.canvasHeight)
        val s0en = computeTradePosterStack(2, 2, 0)
        assertTrue(s1en.canvasHeight > s0en.canvasHeight)
    }

    @Test
    fun heritageSpecLakersNumbersAndEmptyModules() {
        val fact = NbaTeamHistoryFacts.LAKERS_FACT
        assertEquals(17, fact.championships.size)
        val cells = buildHeritageSumCells(fact)
        assertEquals("总冠军次数", cells.first().first)
        assertEquals("17", cells.first().second)

        val h = heritageHeights(3, 17, 13)
        assertEquals(listOf(196, 376, 538), h)
        val stack = computePosterStack(left = 80, width = 920, startY = 376, sectionHeights = h)
        assertEquals(1726, stack.canvasHeight)

        val hNoRet = heritageHeights(3, 17, 0)
        val sNoRet = computePosterStack(left = 80, width = 920, startY = 376, sectionHeights = hNoRet)
        assertEquals(570, stack.canvasHeight - sNoRet.canvasHeight)

        assertTrue(heritageHeights(0, 0, 0).isEmpty())
        val onlyRet = heritageHeights(0, 0, 5)
        assertEquals(listOf(2 * 112 + 90), onlyRet)
        assertTrue(buildHeritageSumCells(NbaTeamHistoryFacts.TeamHistoryFact()).isEmpty())
    }

    @Test
    fun shareUpgradeSourceWiringAndComplianceGuards() {
        val pureSpecs = listOf(
            "java/com/yiyu/app/poster/TradePosterSpec.kt",
            "java/com/yiyu/app/poster/CareerPosterSpec.kt",
            "java/com/yiyu/app/poster/TeamHeritagePosterSpec.kt",
            "java/com/yiyu/app/poster/PlayerPosterSpec.kt",
        )
        for (rel in pureSpecs) {
            val s = readSource(rel)
            assertFalse(s.contains("import android."))
            assertFalse(s.contains("import androidx."))
            assertFalse(s.contains("java.time"))
        }

        val allTouched = listOf(
            "java/com/yiyu/app/poster/TradePosterSpec.kt",
            "java/com/yiyu/app/poster/TradePosterRenderer.kt",
            "java/com/yiyu/app/poster/CareerPosterSpec.kt",
            "java/com/yiyu/app/poster/CareerPosterRenderer.kt",
            "java/com/yiyu/app/poster/TeamHeritagePosterSpec.kt",
            "java/com/yiyu/app/poster/TeamHeritagePosterRenderer.kt",
            "java/com/yiyu/app/poster/PlayerPosterSpec.kt",
            "java/com/yiyu/app/poster/PlayerPosterRenderer.kt",
            "java/com/yiyu/app/ui/screens/PlayerTeamShareSheets.kt",
            "java/com/yiyu/app/ui/screens/TradeHubScreen.kt",
            "java/com/yiyu/app/ui/screens/PlayerDetailScreen.kt",
            "java/com/yiyu/app/ui/screens/TeamDetailScreen.kt",
        )
        val banned = listOf(
            "评" + "分", "打" + "分", "赔" + "率", "盘" + "口", "Money" + "line",
            "material" + "3", "Material" + "Theme", "recycle" + "(",
        )
        for (rel in allTouched) {
            val s = readSource(rel)
            for (b in banned) assertFalse("$b found in $rel", s.contains(b))
        }
        val selfSrc = File("src/test/java/com/yiyu/app/ShareUpgradePosterTest.kt").let { f ->
            if (f.isFile) f else File("app/src/test/java/com/yiyu/app/ShareUpgradePosterTest.kt")
        }.readText(Charsets.UTF_8)
        for (b in banned) assertFalse(selfSrc.contains(b))

        val pd = readSource("java/com/yiyu/app/ui/screens/PlayerDetailScreen.kt")
        assertTrue(pd.contains("PlayerShareActionSheet"))
        assertTrue(pd.contains("loadPlayerSeasonAveragesMap") || pd.contains("displayedAverages"))
        assertTrue(pd.contains("resolveSeasonShareFilter"))
        assertTrue(pd.contains("renderCareerHighlightPoster"))

        val sheets = readSource("java/com/yiyu/app/ui/screens/PlayerTeamShareSheets.kt")
        assertTrue(sheets.contains("\"生成赛季数据海报\""))
        assertTrue(sheets.contains("\"生成生涯高光名片\""))
        assertTrue(sheets.contains("\"生成荣誉殿堂名片\""))
        assertTrue(sheets.contains("\"生成球队赛季名片\""))

        val th = readSource("java/com/yiyu/app/ui/screens/TradeHubScreen.kt")
        val teStart = th.indexOf("private fun TradeEntryCard(")
        val teEnd = th.indexOf("@Composable", teStart + 30)
        assertTrue(teStart >= 0 && teEnd > teStart)
        val teBody = th.substring(teStart, teEnd)
        val colStart = teBody.indexOf("Column(")
        val colEnd = teBody.indexOf(") {", colStart)
        val outerColHeader = teBody.substring(colStart, colEnd)
        assertFalse(outerColHeader.contains("onClick = onToggleExpand"))
        val afterCol = teBody.substring(colEnd)
        assertEquals(1, afterCol.split("onToggleExpand").size - 1)
        assertTrue(teBody.contains("\"英文原文\""))
        assertTrue(teBody.contains("onSharePoster"))

        val shStart = th.indexOf("private fun ShamsCard(")
        val shEnd = th.indexOf("@Composable", shStart + 30)
        val shBody = th.substring(shStart, shEnd)
        assertTrue(shBody.contains("onSharePoster"))
        assertTrue(shBody.contains("heightIn(min = 44.dp)"))
        assertTrue(th.contains("onSharePoster = onShareTrade"))
    }
}
