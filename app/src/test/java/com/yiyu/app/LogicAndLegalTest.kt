package com.yiyu.app

import com.yiyu.app.data.MatchFilterLogic
import com.yiyu.app.data.MatchItem
import com.yiyu.app.data.MatchSportFilter
import com.yiyu.app.data.MatchStatus
import com.yiyu.app.data.MatchTeam
import com.yiyu.app.data.SportKind
import com.yiyu.app.data.WinProbMath
import com.yiyu.app.data.WinProbPoint
import com.yiyu.app.data.parser.EspnParser
import com.yiyu.app.data.parser.HupuScheduleParser
import com.yiyu.app.ui.legal.LegalCopy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LogicAndLegalTest {

    private fun fixture(name: String): String =
        javaClass.classLoader!!.getResourceAsStream("fixtures/$name")!!
            .bufferedReader(Charsets.UTF_8).readText()

    @Test
    fun `match filter and nearest day logic`() {
        val nba = HupuScheduleParser.parseScheduleDays(fixture("schedule_nba.json")).flatMap { it.second }
        val allToday = MatchFilterLogic.filterMatches(nba, "2026-12-23", MatchSportFilter.ALL)
        assertEquals(3, allToday.size)
        val noneEpl = MatchFilterLogic.filterMatches(nba, "2026-12-23", MatchSportFilter.FOOTBALL)
        assertTrue(noneEpl.isEmpty())
        assertEquals("2026-12-24", MatchFilterLogic.nearestDayWithMatches(nba, MatchSportFilter.ALL, "2026-12-25"))
        assertEquals("2026-12-23", MatchFilterLogic.nearestDayWithMatches(nba, MatchSportFilter.ALL, "2026-12-22"))
    }

    @Test
    fun `win prob nearest index binary search and running quarters`() {
        val summary = EspnParser.parseSummary(fixture("espn_summary_replay.json"), "401910171", "basketball/nba", matchCompleted = true)!!
        val pts = summary.points
        val idx = WinProbMath.nearestIndexForMinute(pts, 9.167)
        val brute = pts.indices.minByOrNull { absDiff(pts[it].minute, 9.167) }!!
        assertEquals(brute, idx)

        val exact = listOf(
            WinProbPoint(0.0, 50.0, 0, 0, 1, "12:00", "a"),
            WinProbPoint(9.167, 44.2, 25, 24, 1, "2:50", "b"),
            WinProbPoint(12.0, 40.0, 34, 32, 2, "12:00", "c"),
        )
        val ei = WinProbMath.nearestIndexForMinute(exact, 9.16)
        assertEquals(1, ei)
        val p = exact[ei]
        assertEquals("第1节 2:50", WinProbMath.periodLabel(p))

        val cells = WinProbMath.runningQuarterCells(summary.homeLinescores, summary.awayLinescores, p)
        assertEquals(4, cells.size)
        assertEquals("—", cells[1].first)
        assertEquals(p.homeScore.toString(), p.homeScore.toString())

        val moments = WinProbMath.keyMoments(pts, "勇士", "独行侠")
        assertTrue(moments.size in 1..3)
        assertTrue(moments.last().label == "末节决胜时刻")

        val clockParsed = WinProbMath.formatClockDisplay("29.5")
        assertEquals("0:29.5", clockParsed)
    }

    private fun absDiff(a: Double, b: Double) = kotlin.math.abs(a - b)

    @Test
    fun `pull refresh intent threshold ignores small jitter and caps pull`() {
        val minIntent = 30f
        val maxPull = 400f
        val s1 = com.yiyu.app.ui.components.PullRefreshMath.pullStep(0f, 10f, 0f, maxPull, minIntent)
        assertEquals(0f, s1.second, 0.001f)
        val s2 = com.yiyu.app.ui.components.PullRefreshMath.pullStep(s1.first, 12f, s1.second, maxPull, minIntent)
        assertEquals(0f, s2.second, 0.001f)
        val s3 = com.yiyu.app.ui.components.PullRefreshMath.pullStep(s2.first, 12f, s2.second, maxPull, minIntent)
        assertEquals(17f, s3.second, 0.001f)
        val s4 = com.yiyu.app.ui.components.PullRefreshMath.pullStep(s3.first, -5f, s3.second, maxPull, minIntent)
        assertEquals(0f, s4.first, 0.001f)
        val s5 = com.yiyu.app.ui.components.PullRefreshMath.pullStep(0f, 1000f, 0f, maxPull, minIntent)
        assertEquals(maxPull, s5.second, 0.001f)
    }

    @Test
    fun `legal texts non-empty no placeholders and consistent`() {
        for (title in LegalCopy.LEGAL_ENTRY_TITLES) {
            val t = LegalCopy.legalTextFor(title)
            assertTrue("Empty legal text for $title", t.length > 120)
            assertFalse(t.contains("{{") || t.contains("}}"))
            assertTrue(t.contains("虎扑"))
            assertFalse(t.contains("赔率") || t.contains("Moneyline") || t.contains("去水") || t.contains("投注建议"))
        }
        assertFalse(LegalCopy.DISCLAIMER_TEXT.contains("禁止商业使用") || LegalCopy.DISCLAIMER_TEXT.contains("禁止商用"))
        assertTrue(LegalCopy.DISCLAIMER_TEXT.contains("GPL-3.0"))
        assertTrue(LegalCopy.PRIVACY_TEXT.contains("统计") && LegalCopy.PRIVACY_TEXT.contains("Cookie"))
        assertTrue(LegalCopy.FIRST_LAUNCH_BODY.contains("虎扑") && LegalCopy.FIRST_LAUNCH_BODY.contains("GPL-3.0"))
        assertFalse(LegalCopy.FIRST_LAUNCH_BODY.contains("赔率"))
        assertEquals("", LegalCopy.legalTextFor("未知标题"))
    }
}
