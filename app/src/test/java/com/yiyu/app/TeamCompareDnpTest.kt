package com.yiyu.app

import com.yiyu.app.data.EspnMatchMapping
import com.yiyu.app.data.SummaryCacheCodec
import com.yiyu.app.data.parser.EspnParser
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

class TeamCompareDnpTest {

    private fun fixture(name: String): String =
        javaClass.classLoader!!.getResourceAsStream("fixtures/$name")!!
            .bufferedReader(Charsets.UTF_8).readText()

    private fun parseFixtureBoxScore() = EspnParser.parseSummary(
        fixture("espn_summary_boxscore_nba.json"),
        "401910171",
        "basketball/nba",
        matchCompleted = true,
    )!!

    @Test
    fun dnpPlayersIncludedInPlayerListWithDnpMinuteAndCacheRoundtrip() {
        val s = parseFixtureBoxScore()
        var totalDnp = 0
        for (box in s.playerBoxes) {
            val minIdx = box.columns.indexOf("MIN")
            assertTrue(minIdx >= 0)
            assertTrue(box.players.size > box.players.count { it.didNotPlay })
            // DNP players are present inside box.players and placed after players who played
            assertTrue(box.players.dropWhile { !it.didNotPlay }.all { it.didNotPlay })
            for (p in box.players) {
                assertEquals(box.columns.size, p.stats.size)
                if (p.didNotPlay) {
                    totalDnp++
                    assertEquals("DNP", p.stats[minIdx])
                } else {
                    assertTrue(p.stats[box.columns.indexOf("PTS")].toIntOrNull() != null)
                }
            }
        }
        assertTrue("fixture should contain DNP athletes", totalDnp >= 3)

        val restored = SummaryCacheCodec.fromJson(SummaryCacheCodec.toJson(s))!!
        assertEquals(s.playerBoxes, restored.playerBoxes)
    }

    @Test
    fun teamPctDetailParsingAndCodecRoundtripAndLegacyCompatibility() {
        val raw = JSONObject(fixture("espn_summary_boxscore_nba.json"))
        val teamsArr = raw.getJSONObject("boxscore").getJSONArray("teams")
        val maps = HashMap<String, Map<String, String>>()
        for (i in 0 until teamsArr.length()) {
            val t = teamsArr.getJSONObject(i)
            val statsArr = t.getJSONArray("statistics")
            val m = HashMap<String, String>()
            for (j in 0 until statsArr.length()) {
                val o = statsArr.getJSONObject(j)
                m[o.getString("name")] = o.getString("displayValue")
            }
            maps[t.getString("homeAway")] = m
        }

        val s = parseFixtureBoxScore()
        assertEquals(9, s.teamStats.size)
        for (item in s.teamStats) {
            if (EspnMatchMapping.isTeamPctStatKey(item.key)) {
                val dk = EspnMatchMapping.teamPctDetailKey(item.key)
                assertNotNull(dk)
                assertEquals(maps["home"]!![dk], item.homeDetail)
                assertEquals(maps["away"]!![dk], item.awayDetail)
                assertTrue(item.homeDetail!!.matches(Regex("^\\d+-\\d+$")))
            } else {
                assertFalse(EspnMatchMapping.isTeamPctStatKey(item.key))
                assertNull(item.homeDetail)
                assertNull(item.awayDetail)
            }
        }

        val restored = SummaryCacheCodec.fromJson(SummaryCacheCodec.toJson(s))!!
        assertEquals(s.teamStats, restored.teamStats)

        val legacyJson = """{"modelPred":{"hp":60.0,"ap":40.0},"teamStats":[["fieldGoalPct","投篮命中率","45%","54%",45.0,54.0]]}"""
        val legacy = SummaryCacheCodec.fromJson(legacyJson)
        assertNotNull(legacy)
        assertEquals(1, legacy!!.teamStats.size)
        assertNull(legacy.teamStats[0].homeDetail)
        assertNull(legacy.teamStats[0].awayDetail)
        assertEquals("45%", legacy.teamStats[0].homeText)
    }

    @Test
    fun pctHalfFillUses100ScaleNotCombinedTotalShare() {
        val h = 51.0
        val a = 41.0
        val leftHalfFill = EspnMatchMapping.seasonPctHalfFill(h)
        val rightHalfFill = EspnMatchMapping.seasonPctHalfFill(a)
        assertEquals(0.51f, leftHalfFill, 0.0001f)
        assertEquals(0.41f, rightHalfFill, 0.0001f)

        val combinedTotalShare = EspnMatchMapping.seasonCompareShare(h, a)
        assertEquals(51.0 / 92.0, combinedTotalShare.toDouble(), 0.001)
        assertTrue(abs(leftHalfFill - combinedTotalShare) > 0.03f)
        assertTrue(abs(rightHalfFill - (1f - combinedTotalShare)) > 0.03f)

        assertEquals("fieldGoalsMade-fieldGoalsAttempted", EspnMatchMapping.teamPctDetailKey("fieldGoalPct"))
        assertEquals("threePointFieldGoalsMade-threePointFieldGoalsAttempted", EspnMatchMapping.teamPctDetailKey("threePointFieldGoalPct"))
        assertEquals("freeThrowsMade-freeThrowsAttempted", EspnMatchMapping.teamPctDetailKey("freeThrowPct"))
        assertNull(EspnMatchMapping.teamPctDetailKey("totalRebounds"))
    }

    @Test
    fun splitBarSegmentsKeepsUniformGapWithPctStyleDivider() {
        val w = 1000f
        val gap = 32f
        for (f in listOf(0.15f, 0.3f, 0.5f, 0.73f, 0.9f)) {
            val (leftEnd, rightStart) = EspnMatchMapping.splitBarSegments(w, gap, f)
            assertTrue(leftEnd >= 0f && rightStart <= w && leftEnd < rightStart)
            assertEquals(gap, rightStart - leftEnd, 0.0005f)
            val mid = (leftEnd + rightStart) / 2f
            assertEquals(w * f, mid, 0.001f)
        }
        assertEquals(0f to 0f, EspnMatchMapping.splitBarSegments(w, gap, 0f))
        assertEquals(w to w, EspnMatchMapping.splitBarSegments(w, gap, 1f))
        assertEquals(0f to 0f, EspnMatchMapping.splitBarSegments(w, gap, -0.5f))
        assertEquals(w to w, EspnMatchMapping.splitBarSegments(w, gap, 1.5f))
        assertEquals(0f to 0f, EspnMatchMapping.splitBarSegments(0f, gap, 0.5f))
        val bigGap = EspnMatchMapping.splitBarSegments(w, 5000f, 0.5f)
        assertTrue(bigGap.first >= 0f && bigGap.second <= w && bigGap.second >= bigGap.first)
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
    fun uiSourceWiringMatchesDnpTableAndPctBarLayout() {
        val src = readMainSource("com/yiyu/app/ui/screens/MatchDetailScreen.kt")

        val boxStart = src.indexOf("private fun TeamBoxScoreCard(")
        val boxEnd = src.indexOf("private fun BoxScorePlayerCell(", boxStart)
        assertTrue(boxStart in 0 until boxEnd)
        val boxSlice = src.substring(boxStart, boxEnd)
        assertFalse("未上场球员不再单独放在底部文本行", boxSlice.contains("未上场："))
        assertFalse(boxSlice.contains("dnpPlayers"))
        assertEquals(2, boxSlice.split("box.players.forEach { p ->").size - 1)
        assertTrue(boxSlice.contains("if (col == \"MIN\" && p.didNotPlay) \"DNP\""))

        val cardStart = src.indexOf("private fun TeamStatsCompareCard(")
        val cardEnd = src.indexOf("private fun boxColWidth(", cardStart)
        assertTrue(cardStart in 0 until cardEnd)
        val cardSlice = src.substring(cardStart, cardEnd)
        assertTrue(cardSlice.contains("EspnMatchMapping.isTeamPctStatKey(item.key)"))
        assertTrue(cardSlice.contains("EspnMatchMapping.seasonPctHalfFill"))
        assertTrue(cardSlice.contains("EspnMatchMapping.seasonCompareShare"))
        assertTrue(cardSlice.contains("TeamStatValueRow("))
        assertFalse("命中率不再使用双方总量占比计算比例条", cardSlice.contains("val total = item.homeVal + item.awayVal"))
        assertFalse("总篮板不再渲染丑的四段前后板色块与专属行", cardSlice.contains("isReboundBreakdown") || cardSlice.contains("orebColor"))
        assertTrue("非命中率交界也使用与命中率同款的分割中缝", cardSlice.contains("EspnMatchMapping.splitBarSegments(w, gapPx, f)"))
        assertTrue(cardSlice.contains("val gapPx = 8.dp.toPx()"))
        assertTrue(cardSlice.contains("命中率按 100% 刻度显示，其余指标按两者数值比例绘制"))
    }
}
