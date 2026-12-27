package com.yiyu.app

import com.yiyu.app.data.EspnMatchMapping
import com.yiyu.app.data.NbaDetailCacheCodec
import com.yiyu.app.data.NbaPlayerDetail
import com.yiyu.app.data.parser.EspnParser
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NbaPlayerTeamDetailTest {

    private fun fixture(name: String): String =
        javaClass.classLoader!!.getResourceAsStream("fixtures/$name")!!
            .bufferedReader(Charsets.UTF_8).readText()

    @Test
    fun `nba player profile parses jersey chinese team and measurements`() {
        val p = EspnParser.parseNbaPlayerProfile(fixture("espn_nba_player_base_snippet.json"))
        assertNotNull(p)
        p!!
        assertEquals("3945274", p.athleteId)
        assertEquals("Luka Doncic", p.nameEn)
        assertEquals("77", p.jersey)
        assertEquals("203cm", p.heightText)
        assertEquals("104kg", p.weightText)
        assertEquals("Guard", p.position)
        assertEquals("后卫", EspnMatchMapping.playerPositionCn(p.position))
        assertEquals("13", p.teamEspnId)
        assertEquals("湖人", p.teamNameCn)
        assertNotNull(p.headshotUrl)
        assertTrue(p.headshotUrl!!.startsWith("https://"))
    }

    @Test
    fun `season averages picks latest season from averages statistics and ignores totals`() {
        val av = EspnParser.parseNbaPlayerSeasonAverages(fixture("espn_nba_player_stats_snippet.json"))
        assertEquals("2026-27", av.seasonLabel)

        val cat = JSONObject(fixture("espn_nba_player_stats_snippet.json")).getJSONArray("categories").getJSONObject(0)
        val names = cat.getJSONArray("names")
        val statsArr = cat.getJSONArray("statistics").getJSONObject(0).getJSONArray("stats")
        fun idx(name: String): Int {
            for (i in 0 until names.length()) if (names.getString(i) == name) return i
            return -1
        }

        val expectedGames = statsArr.getString(idx("gamesPlayed"))
        assertEquals(expectedGames, av.stats["gamesPlayed"])
        assertFalse(av.stats["gamesPlayed"] == "1645")
        assertEquals(statsArr.getString(idx("avgPoints")), av.stats["avgPoints"])
        assertEquals(statsArr.getString(idx("avgRebounds")), av.stats["avgRebounds"])
        assertFalse(av.stats["avgRebounds"] == statsArr.getString(idx("avgOffensiveRebounds")))

        val expectedKeys = setOf(
            "gamesPlayed", "avgPoints", "avgRebounds", "avgAssists", "avgSteals",
            "avgBlocks", "fieldGoalPct", "threePointFieldGoalPct", "freeThrowPct", "avgMinutes",
            "avgTurnovers",
        )
        assertEquals(expectedKeys, av.stats.keys.toSet())
        assertEquals("4.8", av.stats["avgTurnovers"])

        val p = EspnParser.parseNbaPlayerProfile(fixture("espn_nba_player_base_snippet.json"))
        val games = EspnParser.parseNbaPlayerGameLog(fixture("espn_nba_player_gamelog_snippet.json"))
        val model = NbaPlayerDetail(profile = p, averages = av, recentGames = games)
        val restored = NbaDetailCacheCodec.playerDetailFromJson(NbaDetailCacheCodec.playerDetailToJson(model))
        assertEquals(model, restored)
    }

    @Test
    fun `gamelog filters preseason merges months sorts desc and derives own score from result`() {
        val games = EspnParser.parseNbaPlayerGameLog(fixture("espn_nba_player_gamelog_snippet.json"))
        assertEquals(6, games.size)
        assertTrue(games.none { it.eventId == "888888" })
        assertEquals(6, games.map { it.eventId }.toSet().size)
        assertTrue(games.map { it.gameDateMs }.zipWithNext().all { (a, b) -> a >= b })
        assertEquals("900006", games.first().eventId)
        assertTrue(games.all { it.dateLabel.matches(Regex("\\d{2}-\\d{2}")) })
        assertTrue(games.all { g -> g.opponentNameCn.any { ch -> ch.code in 0x4E00..0x9FFF } })

        val lRow = games.first { it.eventId == "900005" }
        assertEquals("负", lRow.resultTag)
        assertEquals(Integer.valueOf(93), lRow.ownScore)
        assertEquals(Integer.valueOf(110), lRow.oppScore)
        assertEquals("93-110", lRow.scoreText)
        assertTrue(lRow.isHome)
        assertEquals(28, lRow.pts)
        assertEquals(9, lRow.reb)
        assertEquals(7, lRow.ast)
        assertEquals("10-20", lRow.fgText)

        val wAway = games.first { it.eventId == "900001" }
        assertEquals(Integer.valueOf(118), wAway.ownScore)
        assertEquals(Integer.valueOf(109), wAway.oppScore)
        assertEquals("118-109", wAway.scoreText)
        assertFalse(wAway.isHome)
        assertEquals(31, wAway.pts)
        assertEquals(8, wAway.reb)
        assertEquals(11, wAway.ast)

        val wReversedScore = games.first { it.eventId == "900006" }
        assertEquals(Integer.valueOf(119), wReversedScore.ownScore)
        assertEquals(Integer.valueOf(112), wReversedScore.oppScore)
        assertEquals("119-112", wReversedScore.scoreText)
        assertFalse(wReversedScore.isHome)
    }

    private fun p_profileImperial() = com.yiyu.app.data.NbaPlayerProfile(
        athleteId = "1", nameEn = "Test", heightText = "6' 8\"", weightText = "230 lbs"
    )

    @Test
    fun `roster parses whitelist fields and scoreboard carries team ids and headers chinese`() {
        val roster = EspnParser.parseNbaTeamRoster(fixture("espn_nba_roster_snippet.json"))
        assertEquals(3, roster.size)
        assertTrue(roster.all { it.athleteId.isNotBlank() && it.nameEn.isNotBlank() })
        assertEquals(roster, NbaDetailCacheCodec.rosterFromJson(NbaDetailCacheCodec.rosterToJson(roster)))
        assertTrue(roster.all { it.heightText.matches(Regex("\\d+cm")) && it.weightText.matches(Regex("\\d+kg")) })
        assertEquals("206cm", EspnMatchMapping.heightToMetricCm("6' 9\""))
        assertEquals("203cm", EspnMatchMapping.heightToMetricCm("203cm"))
        assertEquals("104kg", EspnMatchMapping.weightToMetricKg("230 lbs"))
        assertEquals("94kg", EspnMatchMapping.weightToMetricKg("208 lbs"))
        assertEquals("104kg", EspnMatchMapping.weightToMetricKg("104kg"))
        assertEquals("", EspnMatchMapping.heightToMetricCm(null))
        assertEquals("未知", EspnMatchMapping.weightToMetricKg("未知"))

        val cachedImperial = NbaDetailCacheCodec.playerDetailToJson(
            com.yiyu.app.data.NbaPlayerDetail(profile = p_profileImperial(), averages = com.yiyu.app.data.NbaPlayerSeasonAverages())
        )
        val restoredImperial = NbaDetailCacheCodec.playerDetailFromJson(cachedImperial)!!
        assertEquals("203cm", restoredImperial.profile?.heightText)
        assertEquals("104kg", restoredImperial.profile?.weightText)

        val sbRaw = fixture("espn_scoreboard_nba_past.json")
        val events = EspnParser.parseScoreboard(sbRaw, "basketball/nba")
        assertTrue(events.isNotEmpty())
        val firstEv = JSONObject(sbRaw).getJSONArray("events").getJSONObject(0)
        val comps = firstEv.getJSONArray("competitions").getJSONObject(0).getJSONArray("competitors")
        var expHomeId = ""
        var expAwayId = ""
        for (i in 0 until comps.length()) {
            val c = comps.getJSONObject(i)
            when (c.getString("homeAway")) {
                "home" -> expHomeId = c.getJSONObject("team").getString("id")
                "away" -> expAwayId = c.getJSONObject("team").getString("id")
            }
        }
        val firstParsed = events.first { it.eventId == firstEv.getString("id") }
        assertEquals(expHomeId, firstParsed.homeTeamId)
        assertEquals(expAwayId, firstParsed.awayTeamId)
        assertTrue(firstParsed.homeTeamId.isNotBlank() && firstParsed.awayTeamId.isNotBlank())

        assertEquals("分钟", EspnMatchMapping.boxColumnLabelCn("MIN"))
        assertEquals("罚球", EspnMatchMapping.boxColumnLabelCn("FT"))
        assertEquals("得分", EspnMatchMapping.boxColumnLabelCn("PTS"))
        assertEquals("投篮", EspnMatchMapping.boxColumnLabelCn("FG"))
        assertEquals("三分", EspnMatchMapping.boxColumnLabelCn("3PT"))
        assertEquals("盖帽", EspnMatchMapping.boxColumnLabelCn("BLK"))
        assertEquals("正负", EspnMatchMapping.boxColumnLabelCn("+/-"))
    }
}
