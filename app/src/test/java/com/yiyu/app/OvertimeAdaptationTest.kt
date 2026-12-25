package com.yiyu.app

import com.yiyu.app.data.WinProbMath
import com.yiyu.app.data.WinProbPoint
import com.yiyu.app.data.parser.EspnParser
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OvertimeAdaptationTest {

    private fun gamelogJson(atVs: String, gr: String, score: String, hts: String?, ats: String?): String {
        val meta = JSONObject()
            .put("gameDate", "2026-12-24T00:30:00.000+00:00")
            .put("atVs", atVs)
            .put("gameResult", gr)
            .put("score", score)
            .put("homeTeamId", "2").put("awayTeamId", "22")
            .apply {
                if (hts != null) put("homeTeamScore", hts)
                if (ats != null) put("awayTeamScore", ats)
            }
            .put("opponent", JSONObject().put("displayName", "Portland Trail Blazers").put("abbreviation", "POR"))
            .put("team", JSONObject().put("id", "2"))
        val ev = JSONObject().put("eventId", "901").put("stats", JSONArray().put("42").put("10-20").put("8").put("6").put("1").put("30"))
        return JSONObject()
            .put("labels", JSONArray(listOf("MIN", "FG", "REB", "AST", "STL", "PTS")))
            .put("events", JSONObject().put("901", meta))
            .put("seasonTypes", JSONArray().put(JSONObject().put("displayName", "Regular Season").put("categories", JSONArray().put(
                JSONObject().put("type", "event").put("events", JSONArray().put(ev))
            )))).toString()
    }

    @Test
    fun gameLogHandlesOtAndMultiOtSuffixes() {
        val g1 = EspnParser.parseNbaPlayerGameLog(gamelogJson("vs", "W", "107-104 OT", "107", "104")).single()
        assertEquals(107, g1.ownScore)
        assertEquals(104, g1.oppScore)
        assertEquals("107-104", g1.scoreText)

        val g2 = EspnParser.parseNbaPlayerGameLog(gamelogJson("@", "L", "121-125 2OT", "125", "121")).single()
        assertEquals(121, g2.ownScore)
        assertEquals(125, g2.oppScore)
        assertEquals("负", g2.resultTag)

        val suffixMeta = EspnParser.parseNbaPlayerGameLog(gamelogJson("vs", "W", "107-104 OT", "107 OT", "104 OT")).single()
        assertEquals(107, suffixMeta.ownScore)
        assertEquals(104, suffixMeta.oppScore)

        val fallback = EspnParser.parseNbaPlayerGameLog(gamelogJson("vs", "W", "107-104 OT", null, null)).single()
        assertEquals(107, fallback.ownScore)
        assertEquals(104, fallback.oppScore)
    }

    private fun summaryJson(homeLs: List<Int>, awayLs: List<Int>, hScore: Int, aScore: Int, plays: List<Triple<Int, String, Pair<Int, Int>>>): String {
        val comp = JSONObject()
            .put("status", JSONObject().put("type", JSONObject().put("name", "STATUS_FINAL").put("completed", true)))
            .put("competitors", JSONArray()
                .put(JSONObject().put("homeAway", "home").put("score", hScore.toString())
                    .put("team", JSONObject().put("id", "2").put("displayName", "Boston Celtics"))
                    .put("linescores", JSONArray(homeLs)))
                .put(JSONObject().put("homeAway", "away").put("score", aScore.toString())
                    .put("team", JSONObject().put("id", "22").put("displayName", "Portland Trail Blazers"))
                    .put("linescores", JSONArray(awayLs))))
        val playsArr = JSONArray()
        val wpArr = JSONArray()
        plays.forEachIndexed { idx, (per, clk, sc) ->
            val pid = "p$idx"
            playsArr.put(JSONObject().put("id", pid).put("period", JSONObject().put("number", per))
                .put("clock", JSONObject().put("displayValue", clk))
                .put("awayScore", sc.first).put("homeScore", sc.second).put("text", "play $idx"))
            wpArr.put(JSONObject().put("playId", pid).put("homeWinPercentage", 0.5))
        }
        return JSONObject()
            .put("header", JSONObject().put("id", "901").put("competitions", JSONArray().put(comp)))
            .put("plays", playsArr)
            .put("winprobability", wpArr)
            .toString()
    }

    @Test
    fun summaryAppendsExactOvertimeEndPointAndPreservesFiveLinescores() {
        val json = summaryJson(
            homeLs = listOf(25, 26, 24, 23, 9),
            awayLs = listOf(27, 25, 22, 24, 6),
            hScore = 107,
            aScore = 104,
            plays = listOf(
                Triple(1, "12:00", 0 to 0),
                Triple(4, "0:00", 98 to 98),
            ),
        )
        val s = EspnParser.parseSummary(json, "901", "basketball/nba", matchCompleted = true)
        assertNotNull(s)
        s!!
        assertEquals(listOf(25, 26, 24, 23, 9), s.homeLinescores)
        assertEquals(5, s.awayLinescores.size)
        assertTrue(s.points.zipWithNext().all { (a, b) -> a.minute < b.minute })
        val last = s.points.last()
        assertEquals(53.0, last.minute, 0.0001)
        assertEquals(5, last.period)
        assertEquals("0.0", last.clock)
        assertEquals(107, last.homeScore)
        assertEquals(104, last.awayScore)
        assertEquals(100.0, last.homePct, 0.0001)
        assertEquals("比赛结束", WinProbMath.periodLabel(last))

        val cellsEnd = WinProbMath.runningQuarterCells(s.homeLinescores, s.awayLinescores, last, isEnd = true)
        assertEquals(5, cellsEnd.size)
        assertEquals("9", cellsEnd[4].first)
        assertEquals("6", cellsEnd[4].second)

        val midOt = last.copy(minute = 50.5, period = 5, clock = "2:30", homeScore = 104, awayScore = 101, text = "shot")
        val runningOt = WinProbMath.runningQuarterCells(s.homeLinescores, s.awayLinescores, midOt, isEnd = false)
        assertEquals(5, runningOt.size)
        assertEquals("6", runningOt[4].first)
        assertEquals("3", runningOt[4].second)
        assertEquals("加时 2:30", WinProbMath.periodLabel(midOt))
        assertFalse(WinProbMath.isGameEndPoint(midOt, isLastPoint = true, matchFinished = false))
        assertFalse(WinProbMath.isGameEndPoint(last.copy(clock = "0:00", text = ""), isLastPoint = false, matchFinished = true))
        assertTrue(WinProbMath.isGameEndPoint(last, isLastPoint = true, matchFinished = true))
    }

    @Test
    fun summaryDoubleOvertimeEndMinuteAndClockFormat() {
        val json = summaryJson(
            homeLs = listOf(24, 24, 25, 25, 8, 7),
            awayLs = listOf(25, 25, 24, 24, 8, 5),
            hScore = 113,
            aScore = 111,
            plays = listOf(Triple(6, "0:00", 111 to 113)),
        )
        val s = EspnParser.parseSummary(json, "901", "basketball/nba", matchCompleted = true)!!
        assertEquals(58.0, s.points.last().minute, 0.0001)
        assertEquals(6, s.points.last().period)
        assertEquals("加时2 1:05", WinProbMath.periodLabel(WinProbPoint(minute = 56.917, homePct = 60.0, awayScore = 109, homeScore = 108, period = 6, clock = "1:05", text = "")))
        assertEquals("0:00", WinProbMath.formatClockDisplay("0.0"))
        assertEquals("0:05", WinProbMath.formatClockDisplay("5"))
    }

    @Test
    fun cachedLegacyNullOwnScoreIsRepairedFromHomeAwayScores() {
        val legacyGame = JSONObject()
            .put("eventId", "401910175")
            .put("gameDateMs", 1798067400000L)
            .put("dateLabel", "12-24")
            .put("isHome", true)
            .put("opponentNameCn", "开拓者")
            .put("resultTag", "胜")
            .put("ownScore", JSONObject.NULL)
            .put("oppScore", JSONObject.NULL)
            .put("scoreText", "")
            .put("pts", 26).put("reb", 8).put("ast", 4)
            .put("homeScoreInt", 107).put("awayScoreInt", 104)
        val root = JSONObject().put("recentGames", JSONArray().put(legacyGame))
        val detail = com.yiyu.app.data.NbaDetailCacheCodec.playerDetailFromJson(root.toString())
        assertNotNull(detail)
        val g = detail!!.recentGames.single()
        assertEquals(107, g.ownScore)
        assertEquals(104, g.oppScore)
        assertEquals(107, g.homeScoreInt)
        assertEquals(104, g.awayScoreInt)

        val awayGame = JSONObject(legacyGame.toString()).put("isHome", false)
        val d2 = com.yiyu.app.data.NbaDetailCacheCodec.playerDetailFromJson(
            JSONObject().put("recentGames", JSONArray().put(awayGame)).toString()
        )!!
        assertEquals(104, d2.recentGames.single().ownScore)
        assertEquals(107, d2.recentGames.single().oppScore)
    }
}
