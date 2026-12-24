package com.yiyu.app

import com.yiyu.app.data.DiskCache
import com.yiyu.app.data.MatchMatcher
import com.yiyu.app.data.PregameProb
import com.yiyu.app.data.SummaryCacheCodec
import com.yiyu.app.data.TeamDirectory
import com.yiyu.app.data.parser.EspnParser
import com.yiyu.app.data.parser.HupuScheduleParser
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import kotlin.math.abs

class EspnAndMatchTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private fun fixture(name: String): String =
        javaClass.classLoader!!.getResourceAsStream("fixtures/$name")!!
            .bufferedReader(Charsets.UTF_8).readText()

    @Test
    fun `clock parser handles mmss and plain seconds`() {
        assertEquals(720.0, EspnParser.parseClockSeconds("12:00")!!, 0.0001)
        assertEquals(29.5, EspnParser.parseClockSeconds("29.5")!!, 0.0001)
        assertEquals(54.2, EspnParser.parseClockSeconds("54.2")!!, 0.0001)
        assertEquals(170.0, EspnParser.parseClockSeconds("2:50")!!, 0.0001)
        assertNull(EspnParser.parseClockSeconds(""))
        assertNull(EspnParser.parseClockSeconds("abc"))
    }

    @Test
    fun `model prediction uses ESPN predictor gameProjection only and handles null`() {
        val p = EspnParser.parseModelPrediction(
            JSONObject("""{"homeTeam":{"gameProjection":"76.8"},"awayTeam":{"gameProjection":"23.2"}}""")
        )!!
        assertEquals(76.8, p.homePct, 0.0001)
        assertEquals(23.2, p.awayPct, 0.0001)
        assertEquals(100.0, p.homePct + p.awayPct, 0.0001)

        assertNull(EspnParser.parseModelPrediction(null))
        assertNull(EspnParser.parseModelPrediction(JSONObject("""{"homeTeam":{"gameProjection":"0"},"awayTeam":{"gameProjection":"100"}}""")))

        val s = EspnParser.parseSummary(fixture("espn_summary_predictor.json"), "401910175", "basketball/nba", matchCompleted = false)!!
        assertTrue(s.points.isEmpty())
        assertNotNull(s.modelPrediction)
        assertEquals(76.8, s.modelPrediction!!.homePct, 0.0001)
        assertEquals(23.2, s.modelPrediction!!.awayPct, 0.0001)
    }

    @Test
    fun `team directory normalizes Chinese and English names without abbreviation pitfall`() {
        assertEquals("nba:GSW", TeamDirectory.keyFor("勇士"))
        assertEquals("nba:GSW", TeamDirectory.keyFor("Golden State Warriors"))
        assertEquals("nba:GSW", TeamDirectory.keyFor("Warriors"))
        assertEquals("nba:GSW", TeamDirectory.teamKeyFromEspn("basketball/nba", "Golden State Warriors", "Warriors", "Golden State", "Warriors"))
        assertEquals("nba:LAL", TeamDirectory.keyFor("湖人"))
        assertEquals("nba:PHI", TeamDirectory.keyFor("76人"))
        assertEquals("nba:PHI", TeamDirectory.teamKeyFromEspn("basketball/nba", "Philadelphia 76ers", "76ers", "Philadelphia", "76ers"))
        assertEquals("nba:LAC", TeamDirectory.teamKeyFromEspn("basketball/nba", "LA Clippers", "Clippers", "LA", "Clippers"))
        assertEquals("epl:AVL", TeamDirectory.keyFor("阿斯顿维拉"))
        assertEquals("epl:AVL", TeamDirectory.teamKeyFromEspn("soccer/eng.1", "Aston Villa", "Aston Villa", "Aston Villa", "Aston Villa"))
        assertNull(TeamDirectory.keyFor("未知球队XYZ"))
    }

    @Test
    fun `scoreboard past matches gsw home 118 vs dal away 128 within window`() {
        val events = EspnParser.parseScoreboard(fixture("espn_scoreboard_nba_past.json"), "basketball/nba")
        assertTrue(events.size >= 3)
        val ev = events.first { it.eventId == "401910171" }
        assertEquals(1797996600000L, ev.startTimeMs)
        assertEquals("nba:GSW", ev.homeKey)
        assertEquals("nba:DAL", ev.awayKey)
        assertEquals(118, ev.homeScore)
        assertEquals(128, ev.awayScore)

        val sched = HupuScheduleParser.parseScheduleDays(fixture("schedule_nba.json"))
            .flatMap { it.second }
        val hupuGsw = sched.first { it.dayTime == "2026-12-23" && it.home.name == "勇士" }
        val matched = MatchMatcher.matchOne(hupuGsw, events)
        assertNotNull(matched)
        assertEquals("401910171", matched!!.eventId)

        val farAway = hupuGsw.copy(startTimeMs = hupuGsw.startTimeMs + 16 * 60_000L)
        assertNull(MatchMatcher.matchOne(farAway, events))

        val swapped = hupuGsw.copy(home = hupuGsw.away, away = hupuGsw.home)
        assertNull(MatchMatcher.matchOne(swapped, events))
    }

    @Test
    fun `scoreboard matches pregame NBA schedule by teamKey and time window`() {
        val events = EspnParser.parseScoreboard(fixture("espn_scoreboard_nba_future.json"), "basketball/nba")
        assertTrue(events.isNotEmpty())
        val sched = HupuScheduleParser.parseScheduleDays(fixture("schedule_nba.json"))
            .first { it.first == "2026-12-24" }.second
        val matchedCount = sched.count { m -> MatchMatcher.matchOne(m, events) != null }
        assertTrue("Expected most NBA games matched to ESPN, got $matchedCount/${sched.size}", matchedCount >= 12)
    }

    @Test
    fun `epl summary has no winprobability and null predictor so no model prob fabricated`() {
        val summary = EspnParser.parseSummary(fixture("espn_summary_soccer.json"), "401878737", "soccer/eng.1", matchCompleted = false)!!
        assertTrue(summary.points.isEmpty())
        assertNull(summary.modelPrediction)
    }

    @Test
    fun `summary replay sorts dedups and appends exact final score point`() {
        val summary = EspnParser.parseSummary(fixture("espn_summary_replay.json"), "401910171", "basketball/nba", matchCompleted = true)!!
        assertTrue(summary.points.size >= 40)
        assertTrue(summary.points.zipWithNext().all { (a, b) -> a.minute < b.minute })
        val last = summary.points.last()
        assertEquals(48.0, last.minute, 0.0001)
        assertEquals(0.0, last.homePct, 0.0001)
        assertEquals(118, last.homeScore)
        assertEquals(128, last.awayScore)
        assertTrue(summary.plays.isNotEmpty())
        assertNull(summary.modelPrediction)
    }

    @Test
    fun `summary handles missing playId out of order duplicate minutes and 29s clocks`() {
        val json = """
        {
          "header": {"competitions": [{"status": {"type": {"name": "STATUS_FINAL", "completed": true}},
            "competitors": [
              {"homeAway": "away", "team": {"displayName": "Dallas Mavericks"}, "score": "100"},
              {"homeAway": "home", "team": {"displayName": "Golden State Warriors"}, "score": "90"}
            ]}]},
          "plays": [
            {"id": "p1", "period": {"number": 1}, "clock": {"displayValue": "29.5"}, "awayScore": 2, "homeScore": 0, "text": "away layup"},
            {"id": "p2", "period": {"number": 1}, "clock": {"displayValue": "12:00"}, "awayScore": 0, "homeScore": 0, "text": "jump"}
          ],
          "winprobability": [
            {"homeWinPercentage": 0.7, "playId": "p1"},
            {"homeWinPercentage": 0.5, "playId": "p2"},
            {"homeWinPercentage": 0.72, "playId": "p1"},
            {"homeWinPercentage": 0.99, "playId": "missing-play-id"}
          ]
        }
        """.trimIndent()
        val s = EspnParser.parseSummary(json, "99", "basketball/nba", matchCompleted = false)!!
        assertTrue(s.points.zipWithNext().all { (a, b) -> a.minute < b.minute })
        val p = s.points.first { abs(it.minute - 11.508) < 0.001 }
        assertEquals(72.0, p.homePct, 0.0001)
        assertEquals(2, p.awayScore)
        assertTrue(s.points.dropLast(1).none { it.minute > 12.0 })
        assertEquals(1, s.points.count { abs(it.minute - 11.508) < 0.001 })
        val last = s.points.last()
        assertEquals(48.0, last.minute, 0.0001)
        assertEquals(0.0, last.homePct, 0.0001)
        assertEquals(90, last.homeScore)
        assertEquals(100, last.awayScore)
    }

    @Test
    fun `summary codec roundtrip and disk cache ttl work offline`() {
        val s = EspnParser.parseSummary(fixture("espn_summary_replay.json"), "401910171", "basketball/nba", matchCompleted = true)!!
            .copy(modelPrediction = PregameProb(61.2, 38.8))
        val restored = SummaryCacheCodec.fromJson(SummaryCacheCodec.toJson(s))!!
        assertEquals(s.points.size, restored.points.size)
        assertEquals(PregameProb(61.2, 38.8), restored.modelPrediction)
        assertEquals(s.plays.size, restored.plays.size)

        val cache = DiskCache(tmp.newFolder("cache"))
        cache.write("k", "hello", nowMs = 1_000L)
        assertEquals("hello", cache.read("k", maxAgeMs = 500L, nowMs = 1_200L))
        assertNull(cache.read("k", maxAgeMs = 500L, nowMs = 2_000L))
        assertEquals("hello", cache.readAnyAge("k"))
    }
}
