package com.yiyu.app

import com.yiyu.app.data.NbaPlayerSeasonAverages
import com.yiyu.app.data.PlayerTeamExtraLogic
import com.yiyu.app.data.buildPlayerCompareMetrics
import com.yiyu.app.data.compareBrandHexPair
import com.yiyu.app.data.comparePosterMetricStyle
import com.yiyu.app.data.compareSalaryText
import com.yiyu.app.data.pickerHeadshotUrl
import com.yiyu.app.data.remainingYearsText
import com.yiyu.app.poster.computePlayerComparePosterLayout
import java.io.File
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerCompareLogicTest {

    private fun avgA() = NbaPlayerSeasonAverages(
        seasonLabel = "2025-26",
        stats = mapOf(
            "avgPoints" to "33.4",
            "avgRebounds" to "4.4",
            "avgAssists" to "8.6",
            "avgSteals" to "1.3",
            "avgBlocks" to "0.4",
            "fieldGoalPct" to "48.2",
            "threePointFieldGoalPct" to "39.5",
            "freeThrowPct" to "91.1",
        ),
    )

    private fun avgB() = NbaPlayerSeasonAverages(
        seasonLabel = "2025-26",
        stats = mapOf(
            "avgPoints" to "29.8",
            "avgRebounds" to "8.6",
            "avgAssists" to "7.1",
            "avgSteals" to "1.3",
            "avgBlocks" to "0.7",
            "fieldGoalPct" to "46.5",
            "threePointFieldGoalPct" to "41.0",
            "freeThrowPct" to "88.0",
        ),
    )

    @Test
    fun metricsEightRowsWinnersAndFillsAndMissingValues() {
        val rows = buildPlayerCompareMetrics(avgA(), avgB())
        assertEquals(8, rows.size)
        assertEquals(
            listOf("得分", "篮板", "助攻", "抢断", "盖帽", "投篮命中率", "三分命中率", "罚球命中率"),
            rows.map { it.label },
        )
        assertEquals(1, rows[0].winner)
        assertEquals("33.4", rows[0].leftText)
        assertEquals("29.8", rows[0].rightText)
        assertEquals(100f, rows[0].leftFillPct, 0.01f)
        assertEquals((29.8 / 33.4 * 100.0).toFloat(), rows[0].rightFillPct, 0.05f)

        assertEquals(2, rows[1].winner)
        assertTrue(abs(rows[1].leftFillPct - 51.16279f) < 0.1f)
        assertEquals(100f, rows[1].rightFillPct, 0.01f)

        assertEquals(0, rows[3].winner)
        assertEquals(rows[3].leftFillPct, rows[3].rightFillPct, 0.01f)

        assertEquals("48.2%", rows[5].leftText)
        assertEquals("46.5%", rows[5].rightText)
        assertEquals(48.2f, rows[5].leftFillPct, 0.01f)
        assertEquals(46.5f, rows[5].rightFillPct, 0.01f)
        assertEquals(1, rows[5].winner)

        val withPctSign = buildPlayerCompareMetrics(
            avgA().copy(stats = avgA().stats + ("fieldGoalPct" to "48.2%")),
            avgB(),
        )
        assertEquals("48.2%", withPctSign[5].leftText)

        val bMissing = avgB().copy(stats = avgB().stats - "avgPoints")
        val mMiss = buildPlayerCompareMetrics(avgA(), bMissing)
        assertEquals(0, mMiss[0].winner)
        assertEquals(0f, mMiss[0].leftFillPct, 0.001f)
        assertEquals(0f, mMiss[0].rightFillPct, 0.001f)
        assertEquals("33.4", mMiss[0].leftText)
        assertEquals("—", mMiss[0].rightText)

        val bDash = avgB().copy(stats = avgB().stats + ("fieldGoalPct" to "—"))
        val mDash = buildPlayerCompareMetrics(avgA(), bDash)
        assertEquals(0, mDash[5].winner)
        assertEquals(0f, mDash[5].leftFillPct, 0.001f)
        assertEquals(0f, mDash[5].rightFillPct, 0.001f)
        assertEquals("—", mDash[5].rightText)

        val nullA = buildPlayerCompareMetrics(null, avgB())
        assertTrue(nullA.all { it.winner == 0 && it.leftFillPct == 0f && it.rightFillPct == 0f && it.leftText == "—" })
    }

    @Test
    fun salaryRemainingAndPickerHeadshotRules() {
        val contracts = listOf(
            PlayerTeamExtraLogic.PlayerContractItem(year = 2027, salary = 46_000_000L, yearsRemaining = 3),
            PlayerTeamExtraLogic.PlayerContractItem(year = 2028, salary = 0L, yearsRemaining = 0),
            PlayerTeamExtraLogic.PlayerContractItem(year = 2029, salary = 51_200_000L, yearsRemaining = null),
        )
        val expected2027 = "$${PlayerTeamExtraLogic.formatM(46_000_000L)}M"
        assertEquals(expected2027, compareSalaryText(contracts, 2027))
        assertTrue(compareSalaryText(contracts, 2027).startsWith("$"))
        assertTrue(compareSalaryText(contracts, 2027).endsWith("M"))
        assertEquals("—", compareSalaryText(contracts, 2028))
        assertEquals("—", compareSalaryText(contracts, 2030))
        assertEquals("—", compareSalaryText(emptyList(), 2027))

        assertEquals("剩余 3 年", remainingYearsText(contracts, 2027))
        assertEquals("—", remainingYearsText(contracts, 2028))
        assertEquals("—", remainingYearsText(contracts, 2029))
        assertEquals("—", remainingYearsText(contracts, 2030))

        assertEquals(
            "https://a.espncdn.com/i/headshots/nba/players/full/123.png",
            pickerHeadshotUrl("https://a.espncdn.com/i/headshots/nba/players/full/123.png", "123"),
        )
        assertEquals(
            "https://a.espncdn.com/i/headshots/nba/players/full/2544.png",
            pickerHeadshotUrl("https://a.espncdn.com/i/teamlogos/nba/500/lal.png", "2544"),
        )
        assertEquals("", pickerHeadshotUrl(null, ""))
    }

    @Test
    fun posterStyleBrandPairAndStackGeometry() {
        assertEquals(
            Pair(0xFF112233L, 0xFFA1B2C3L),
            comparePosterMetricStyle(1, "#112233", "#445566", "#778899", "#A1B2C3"),
        )
        assertEquals(
            Pair(0xFFA1B2C3L, 0xFF445566L),
            comparePosterMetricStyle(2, "#112233", "#445566", "#778899", "#A1B2C3"),
        )
        assertEquals(
            Pair(0xFF778899L, 0xFF778899L),
            comparePosterMetricStyle(0, "#112233", "#445566", "#778899", "#A1B2C3"),
        )

        val (h1, h2) = compareBrandHexPair("湖人", "勇士", false)
        assertTrue(h1.matches(Regex("#[0-9A-Fa-f]{6}")))
        assertTrue(h2.matches(Regex("#[0-9A-Fa-f]{6}")))
        assertTrue(h1 != h2)
        val (d1, d2) = compareBrandHexPair("湖人", "勇士", true)
        assertTrue(d1.matches(Regex("#[0-9A-Fa-f]{6}")) && d2.matches(Regex("#[0-9A-Fa-f]{6}")))
        val (s1, s2) = compareBrandHexPair("湖人", "湖人", false)
        assertTrue(s1.matches(Regex("#[0-9A-Fa-f]{6}")) && s2.matches(Regex("#[0-9A-Fa-f]{6}")))

        val L = computePlayerComparePosterLayout(8)
        assertEquals(2, L.stack.boxes.size)
        assertEquals(L.stack.cardBottom, L.card.bottom)
        assertEquals(L.stack.canvasHeight, L.canvasHeight)
        assertEquals(1080, L.canvasWidth)
        assertTrue(L.canvasHeight < 2400)
    }

    @Test
    fun sourceGuardsForRoutePlayerDetailAndPoster() {
        val base = listOf(File("app/src/main/java"), File("src/main/java")).first { it.isDirectory }
        fun read(rel: String): String = File(base, rel).readText(Charsets.UTF_8)

        val root = read("com/yiyu/app/AppRoot.kt")
        assertTrue(root.contains("entry<PlayerCompareRoute> { key ->"))
        val start = root.indexOf("entry<PlayerCompareRoute> {")
        val next = root.indexOf("entry<", start + 10)
        val block = root.substring(start, if (next > start) next else root.length)
        assertFalse(block.contains("detailExpansion"))
        assertFalse(block.contains("transition"))
        assertEquals(15, root.split("transition = if (reduceMotion) NavTransitions.None else detailExpansion").size - 1)

        val pd = read("com/yiyu/app/ui/screens/PlayerDetailScreen.kt")
        assertFalse(pd.contains("private fun OfficialHeatmapCanvas"))
        assertTrue(pd.contains("internal fun OfficialHeatmapCanvas"))
        assertTrue(pd.contains("pd_player_compare_entry"))
        assertTrue(pd.contains("pd_data_filter"))
        assertTrue(pd.contains("pd_data_basic"))
        assertTrue(pd.indexOf("item(key = \"pd_data_filter\"") < pd.indexOf("item(key = \"pd_player_compare_entry\""))
        assertTrue(pd.indexOf("item(key = \"pd_player_compare_entry\"") < pd.indexOf("item(key = \"pd_data_basic\""))
        assertTrue(pd.contains("PlayerTeamExtraLogic.HEAT_ZONE_DIVIDERS"))
        assertTrue(pd.contains("clipRect(left = 0f, top = 0f, right = 750f * s, bottom = 616f * s)"))
        assertTrue(pd.contains("renderPlayerSeasonPoster(context, spec, dark = colors.isDark)"))

        val sheets = read("com/yiyu/app/ui/screens/PlayerTeamShareSheets.kt")
        assertTrue(sheets.contains("internal fun ShareSheetShell"))
        assertTrue(sheets.contains("fun PlayerShareActionSheet"))
        assertTrue(sheets.contains("\"生成赛季数据海报\""))

        for (rel in listOf(
            "com/yiyu/app/data/PlayerCompareLogic.kt",
            "com/yiyu/app/poster/PlayerComparePosterSpec.kt",
        )) {
            val s = read(rel)
            assertFalse(s.contains("java.time"))
            assertFalse(s.lineSequence().any { it.trim().startsWith("import android") || it.trim().startsWith("import androidx") })
        }

        val renderer = read("com/yiyu/app/poster/PlayerComparePosterRenderer.kt")
        assertFalse(renderer.contains(".recycle("))
        assertTrue(renderer.contains("dark: Boolean = false"))

        val screen = read("com/yiyu/app/ui/screens/PlayerCompareScreen.kt")
        assertTrue(screen.contains("OfficialHeatmapCanvas"))
        assertTrue(screen.contains("aspectRatio(750f / 616f)"))
        assertTrue(screen.contains("renderPlayerComparePoster(context, spec, dark = isDark)"))

        val heatCardStart = screen.indexOf("private fun CompareHeatCard(")
        val heatCardEnd = screen.indexOf("@Composable", heatCardStart + 30)
        assertTrue(heatCardStart >= 0 && heatCardEnd > heatCardStart)
        val heatCardBody = screen.substring(heatCardStart, heatCardEnd)
        assertTrue(heatCardBody.contains("HeatLegendRow("))
        assertTrue(heatCardBody.indexOf("HeatLegendRow(") < heatCardBody.indexOf("OfficialHeatmapCanvas("))
        val fixedTopEnd = screen.indexOf("Box(modifier = Modifier.weight(1f).fillMaxWidth())")
        assertTrue(fixedTopEnd > 0)
        assertFalse(screen.substring(0, fixedTopEnd).contains("高于平均水平"))

        val banned = listOf("评" + "分", "打" + "分", "赔" + "率", "盘" + "口", "Money" + "line", "material" + "3", "Material" + "Theme", "recycle" + "(")
        for (rel in listOf(
            "com/yiyu/app/data/PlayerCompareLogic.kt",
            "com/yiyu/app/poster/PlayerComparePosterSpec.kt",
            "com/yiyu/app/poster/PlayerComparePosterRenderer.kt",
            "com/yiyu/app/ui/state/PlayerCompareViewModel.kt",
            "com/yiyu/app/ui/screens/PlayerCompareScreen.kt",
            "com/yiyu/app/ui/screens/PlayerDetailScreen.kt",
        )) {
            val s = read(rel)
            for (b in banned) assertFalse("$b found in $rel", s.contains(b))
        }
    }
}
