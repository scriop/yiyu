package com.yiyu.app

import com.yiyu.app.data.EspnMatchMapping
import com.yiyu.app.data.MatchFilterLogic
import com.yiyu.app.data.MatchMatcher
import com.yiyu.app.data.MatchStatus
import com.yiyu.app.data.TeamDirectory
import com.yiyu.app.data.parser.EspnParser
import com.yiyu.app.data.parser.HupuLiveParser
import com.yiyu.app.data.parser.HupuScheduleParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HupuLiveAndMappingTest {

    private fun fixture(name: String): String =
        javaClass.classLoader!!.getResourceAsStream("fixtures/$name")!!
            .bufferedReader(Charsets.UTF_8).readText()

    @Test
    fun `hupu nba date page resolves numeric gameId by team keys`() {
        val games = HupuLiveParser.parseNbaDateGames(fixture("hupu_nba_date.html"))
        assertTrue(games.isNotEmpty())
        val raptorsWizards = games.first { g ->
            setOf(TeamDirectory.keyFor(g.teamAName), TeamDirectory.keyFor(g.teamBName)) ==
                setOf(TeamDirectory.keyFor("猛龙"), TeamDirectory.keyFor("奇才"))
        }
        assertEquals("169300", raptorsWizards.gameId)
        assertEquals(102, raptorsWizards.teamAScore)
        assertEquals(109, raptorsWizards.teamBScore)
        assertTrue(HupuLiveParser.parseNbaDateGames("<html>broken</html>").isEmpty())
    }

    @Test
    fun `hupu playbyplay parses quarter table chinese text and sorts timestamps ascending`() {
        val pbp = HupuLiveParser.parsePlayByPlay(fixture("hupu_playbyplay.html"))!!
        assertEquals("猛龙", pbp.awayName)
        assertEquals("奇才", pbp.homeName)
        assertEquals(listOf(21, 35, 27, 19), pbp.awayQuarters)
        assertEquals(listOf(29, 25, 24, 31), pbp.homeQuarters)
        assertEquals(102, pbp.awayTotal)
        assertEquals(109, pbp.homeTotal)
        assertTrue(pbp.plays.size >= 40)
        assertTrue(pbp.plays.zipWithNext().all { (a, b) -> a.id < b.id })
        assertTrue(pbp.plays.any { it.text.contains("投中") && it.important })
        assertTrue(pbp.plays.any { it.score.isNotBlank() })

        val html = fixture("hupu_playbyplay.html")
        val rowRegex = Regex("<tr id=\"\\d+\">[\\s\\S]*?</tr>")
        val allRows = rowRegex.findAll(html).map { it.value }.toList()
        val reversedRows = allRows.reversed()
        var i = 0
        val reversedHtml = rowRegex.replace(html) { _ -> reversedRows[i++] }
        val pbpReversed = HupuLiveParser.parsePlayByPlay(reversedHtml)!!
        assertEquals(pbp.plays.map { it.id }, pbpReversed.plays.map { it.id })
    }

    @Test
    fun `espn scoreboard live priority enriches NBA item and ignores odds keys`() {
        val raw = fixture("espn_scoreboard_live_nba.json")
        assertFalse(raw.contains("\"pickcenter\""))
        assertFalse(raw.contains("\"moneyline\""))
        val events = EspnParser.parseScoreboard(raw, "basketball/nba")
        assertEquals(15, events.size)

        val hupuNba = HupuScheduleParser.parseScheduleDays(fixture("schedule_nba_live.json"))
            .flatMap { it.second }
            .filter { MatchFilterLogic.isNbaMatch(it) }
        val matchedCount = hupuNba.count { MatchMatcher.matchOne(it, events) != null }
        assertTrue("NBA matches matched to ESPN: $matchedCount/${hupuNba.size}", matchedCount >= 14)

        val hawks = hupuNba.first { it.home.name == "老鹰" || it.away.name == "老鹰" }
        val ev = MatchMatcher.matchOne(hawks, events)!!
        val enriched = EspnMatchMapping.applyEspnToMatch(hawks, ev)
        assertEquals("老鹰", enriched.home.name)
        assertEquals("活塞", enriched.away.name)
        assertTrue(ev.eventId.length > 5)
        assertTrue(enriched.status == MatchStatus.LIVE || enriched.status == MatchStatus.FINISHED)
        assertTrue((enriched.home.score ?: 0) > 0 && (enriched.away.score ?: 0) > 0)
        assertTrue(enriched.homeLinescores.isNotEmpty())
        assertTrue(enriched.liveStageText.isNullOrBlank() || enriched.liveStageText!!.contains("节") || enriched.liveStageText!!.contains("中场"))
    }

    @Test
    fun `espn mapping status and live stage format rules`() {
        assertEquals(MatchStatus.FINISHED, EspnMatchMapping.toStatus("STATUS_FINAL"))
        assertEquals(MatchStatus.LIVE, EspnMatchMapping.toStatus("STATUS_IN_PROGRESS"))
        assertEquals(MatchStatus.NOT_STARTED, EspnMatchMapping.toStatus("STATUS_SCHEDULED"))
        assertEquals("第3节 · 10:12", EspnMatchMapping.liveStageOf(MatchStatus.LIVE, "Q3 10:12"))
        assertEquals("第3节 · 7:34", EspnMatchMapping.liveStageOf(MatchStatus.LIVE, "7:34 - 3rd"))
        assertEquals("第3节 · 30.7秒", EspnMatchMapping.liveStageOf(MatchStatus.LIVE, "30.7 - 3rd"))
        assertEquals("中场休息", EspnMatchMapping.liveStageOf(MatchStatus.LIVE, "Halftime"))
        assertNull(EspnMatchMapping.liveStageOf(MatchStatus.FINISHED, "Final"))

        val hupuSched = HupuScheduleParser.parseScheduleDays(fixture("schedule_nba.json"))
            .flatMap { it.second }
        val gswHome = hupuSched.first { it.home.name == "勇士" }
        val fakePregameEv = com.yiyu.app.data.EspnEvent(
            eventId = "1", startTimeMs = gswHome.startTimeMs, leaguePath = "basketball/nba",
            homeName = "Warriors", awayName = "Mavericks", homeKey = "nba:GSW", awayKey = "nba:DAL",
            homeScore = 0, awayScore = 0, homeLinescores = emptyList(), awayLinescores = emptyList(),
            statusName = "STATUS_SCHEDULED", statusDetail = "8:00 PM",
        )
        val preMatch = EspnMatchMapping.applyEspnToMatch(gswHome, fakePregameEv)
        assertNull(preMatch.home.score)
        assertEquals(MatchStatus.NOT_STARTED, preMatch.status)
        assertNull(preMatch.winnerMemberId)
    }

    @Test
    fun `standings and records build chinese rank record and playoff series label`() {
        val standings = EspnParser.parseStandings(fixture("espn_standings_nba.json"))
        assertEquals(30, standings.size)
        val mil = standings["nba:MIL"]
        assertNotNull(mil)
        assertEquals("东部", mil!!.conferenceLabel)
        assertNotNull(mil.rank)
        assertTrue(EspnMatchMapping.recordLabel(mil, null)!!.startsWith("东部第") && EspnMatchMapping.recordLabel(mil, null)!!.contains("胜"))

        assertEquals("17胜11负", EspnMatchMapping.formatRecordSummary("17-11"))

        val events = EspnParser.parseScoreboard(fixture("espn_scoreboard_live_nba.json"), "basketball/nba")
        assertTrue(events.none { it.seriesHomeWins != null })
        assertNull(EspnMatchMapping.seriesScoreTextOf(events.first()))

        val playoffEv = com.yiyu.app.data.EspnEvent(
            eventId = "99", startTimeMs = 1L, leaguePath = "basketball/nba",
            homeName = "Lakers", awayName = "Warriors", homeKey = "nba:LAL", awayKey = "nba:GSW",
            homeScore = 100, awayScore = 98, homeLinescores = listOf(25, 25, 25, 25), awayLinescores = listOf(24, 25, 25, 24),
            statusName = "STATUS_FINAL", statusDetail = "Final",
            seriesHomeWins = 2, seriesAwayWins = 1,
        )
        assertEquals("大比分 2 : 1", EspnMatchMapping.seriesScoreTextOf(playoffEv))
    }
}
