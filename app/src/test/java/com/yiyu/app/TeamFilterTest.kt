package com.yiyu.app

import com.yiyu.app.data.MatchFilterLogic
import com.yiyu.app.data.MatchItem
import com.yiyu.app.data.MatchStatus
import com.yiyu.app.data.MatchTeam
import com.yiyu.app.data.SportKind
import com.yiyu.app.data.parser.HupuScheduleParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TeamFilterTest {

    private fun fixture(name: String): String =
        javaClass.classLoader!!.getResourceAsStream("fixtures/$name")!!
            .bufferedReader(Charsets.UTF_8).readText()

    @Test
    fun `team filter groups NBA stages together and filters without cross-league leakage`() {
        val nba = HupuScheduleParser.parseScheduleDays(fixture("schedule_nba.json")).flatMap { it.second }
        val cba = HupuScheduleParser.parseScheduleDays(fixture("schedule_cba.json")).flatMap { it.second }
        assertTrue(nba.isNotEmpty() && cba.isNotEmpty())

        val groups = MatchFilterLogic.buildTeamFilterGroups(nba + cba)
        assertEquals("NBA", groups.first().label)
        assertTrue(groups.any { it.label == "CBA" })
        assertEquals(groups.flatMap { it.teams }.size, groups.flatMap { it.teams }.map { it.key }.distinct().size)

        // 空集合 = 显示全部
        assertTrue(nba.all { MatchFilterLogic.matchesTeamFilter(it, emptySet()) })

        val sample = nba.first()
        val homeKey = MatchFilterLogic.teamFilterKey(MatchFilterLogic.teamFilterGroupOf(sample), sample.home.name)
        val filtered = (nba + cba).filter { MatchFilterLogic.matchesTeamFilter(it, setOf(homeKey)) }
        assertTrue(filtered.isNotEmpty())
        assertTrue(filtered.all { it.home.name == sample.home.name || it.away.name == sample.home.name })

        // NBA 跨阶段同队合并：用季前赛 leagueIntro 模拟同一支球队不同赛事阶段
        val preSeasonWarriors = sample.copy(
            leagueIntro = "NBA季前赛",
            home = MatchTeam("勇士", null, null, "w1"),
            away = MatchTeam("湖人", null, null, "l1"),
        )
        assertEquals("NBA", MatchFilterLogic.teamFilterGroupOf(preSeasonWarriors))
        assertTrue(MatchFilterLogic.matchesTeamFilter(preSeasonWarriors, setOf(MatchFilterLogic.teamFilterKey("NBA", "湖人"))))
        assertFalse(MatchFilterLogic.matchesTeamFilter(preSeasonWarriors, setOf(MatchFilterLogic.teamFilterKey("NBA", "凯尔特人"))))

        // 别的联赛同名队名 key 不应误伤或被误伤
        val cbaSameName = sample.copy(businessType = "basketball", leagueIntro = "CBA常规赛", leagueName = "篮球常规赛")
        assertEquals("CBA", MatchFilterLogic.teamFilterGroupOf(cbaSameName))
        assertFalse(MatchFilterLogic.matchesTeamFilter(cbaSameName, setOf(MatchFilterLogic.teamFilterKey("NBA", sample.home.name))))
        assertTrue(MatchFilterLogic.matchesTeamFilter(cbaSameName, setOf(MatchFilterLogic.teamFilterKey("CBA", sample.home.name))))
    }

    @Test
    fun `filter selection set is deduplicated and logo preserved`() {
        val m = MatchItem(
            matchId = "x",
            businessType = "nba",
            sport = SportKind.BASKETBALL,
            status = MatchStatus.NOT_STARTED,
            statusDesc = "未开始",
            startTimeMs = 1_000L,
            dayTime = "2026-12-25",
            leagueIntro = "NBA常规赛",
            leagueName = "篮球常规赛",
            home = MatchTeam("勇士", "https://logo/w.png", null, "h"),
            away = MatchTeam("湖人", "https://logo/l.png", null, "a"),
            winnerMemberId = null,
        )
        val g = MatchFilterLogic.buildTeamFilterGroups(listOf(m, m.copy(matchId = "y", leagueIntro = "NBA季后赛")))
        assertEquals(1, g.size)
        assertEquals(2, g[0].teams.size)
        assertTrue(g[0].teams.first { it.teamName == "勇士" }.logoUrl == "https://logo/w.png")
    }
}
