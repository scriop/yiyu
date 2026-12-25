package com.yiyu.app

import com.yiyu.app.data.GameInfoExtra
import com.yiyu.app.data.SummaryCacheCodec
import com.yiyu.app.data.WinProbSummary
import com.yiyu.app.data.parser.EspnParser
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchInsightsTest {

    private fun fixture(): String =
        javaClass.classLoader!!.getResourceAsStream("fixtures/espn_summary_insights_snippet.json")!!
            .bufferedReader(Charsets.UTF_8).readText()

    private fun parseFixture(): WinProbSummary =
        EspnParser.parseSummary(fixture(), "test_eid", "basketball/nba", matchCompleted = false)!!

    @Test
    fun injuriesParseByTeamIdNotArrayIndexWithStatusDetailsAndReturnDate() {
        val s = parseFixture()
        assertEquals(2, s.injuries.size)
        val homeGroup = s.injuries[0]
        val awayGroup = s.injuries[1]
        assertTrue(homeGroup.isHome)
        assertEquals("1", homeGroup.teamEspnId)
        assertFalse(awayGroup.isHome)
        assertEquals("2", awayGroup.teamEspnId)

        assertEquals(3, homeGroup.items.size)
        assertEquals(2, awayGroup.items.size)

        val a0 = awayGroup.items[0]
        assertEquals("Jayson Tatum", a0.athleteName)
        assertEquals("出战成疑", a0.statusCn)
        assertEquals("Right Ankle Sprain", a0.detailText)
        assertEquals("2099-03-15", a0.returnDateLabel)

        val a1 = awayGroup.items[1]
        assertEquals("缺阵", a1.statusCn)
        assertEquals("Hamstring", a1.detailText)
        assertEquals("", a1.returnDateLabel)

        val h0 = homeGroup.items[0]
        assertEquals("大概率出战", h0.statusCn)
        assertEquals("Left Shoulder", h0.detailText)
        assertEquals("2099-12-31", h0.returnDateLabel)

        val h1 = homeGroup.items[1]
        assertEquals("每日观察", h1.statusCn)
        assertEquals("Knee", h1.detailText)
        assertEquals("", h1.returnDateLabel)

        val h2 = homeGroup.items[2]
        assertEquals("大概率缺阵", h2.statusCn)
        assertEquals("", h2.detailText)
    }

    @Test
    fun seasonSeriesSummaryAndItemsChronologicalWithScores() {
        val s = parseFixture()
        assertEquals("BOS leads series 2-1", s.seasonSeriesSummary)
        assertEquals(3, s.seasonSeriesItems.size)
        assertEquals(listOf("11-10", "11-23", "12-01"), s.seasonSeriesItems.map { it.dateLabel })
        assertEquals(
            listOf(98 to 102, 107 to 115, 121 to 119),
            s.seasonSeriesItems.map { it.homeScore to it.awayScore },
        )
    }

    @Test
    fun gameInfoAndLeadersParseByWhitelistAndTeamId() {
        val s = parseFixture()
        val g = s.gameInfo!!
        assertEquals("State Farm Arena", g.venueName)
        assertEquals("Atlanta, GA", g.cityText)
        assertEquals(16018L, g.attendance)
        assertEquals("Ref One、Ref Two、Ref Three", g.officialsText)

        val hl = s.homeLeaders!!
        assertTrue(hl.isHome)
        assertEquals("1", hl.teamEspnId)
        assertEquals("Trae Young", hl.points!!.nameEn)
        assertEquals("28", hl.points!!.valueText)
        assertEquals("Clint Capela", hl.rebounds!!.nameEn)
        assertEquals("9", hl.rebounds!!.valueText)
        assertEquals("Trae Young", hl.assists!!.nameEn)
        assertEquals("14", hl.assists!!.valueText)

        val al = s.awayLeaders!!
        assertFalse(al.isHome)
        assertEquals("2", al.teamEspnId)
        assertEquals("Jayson Tatum", al.points!!.nameEn)
        assertEquals("32", al.points!!.valueText)
        assertEquals("Jaylen Brown", al.rebounds!!.nameEn)
        assertEquals("11", al.rebounds!!.valueText)
        assertEquals("Derrick White", al.assists!!.nameEn)
        assertEquals("6.5", al.assists!!.valueText)

        assertTrue(s.points.isEmpty())
        assertNull(s.modelPrediction)
        assertTrue(s.playerBoxes.isEmpty())
        assertEquals("1", s.homeTeamEspnId)
        assertEquals("2", s.awayTeamEspnId)
    }

    @Test
    fun cacheCodecRoundTripKeepsAllNewFieldsAndSurvivesMissingKeys() {
        val s = parseFixture()
        val restored = SummaryCacheCodec.fromJson(SummaryCacheCodec.toJson(s))
        assertNotNull(restored)
        assertEquals(s, restored)

        val oldStyleJson = JSONObject()
            .put("eventId", "old")
            .put("fhs", JSONObject.NULL)
            .put("fas", JSONObject.NULL)
            .put("points", org.json.JSONArray().put(org.json.JSONArray().put(0.0).put(50.0).put(0).put(0).put(1).put("12:00").put("start")))
            .put("plays", org.json.JSONArray())
            .put("hls", org.json.JSONArray())
            .put("als", org.json.JSONArray())
            .toString()
        val oldRestored = SummaryCacheCodec.fromJson(oldStyleJson)!!
        assertTrue(oldRestored.injuries.isEmpty())
        assertEquals("", oldRestored.seasonSeriesSummary)
        assertTrue(oldRestored.seasonSeriesItems.isEmpty())
        assertNull(oldRestored.gameInfo)
        assertNull(oldRestored.homeLeaders)
        assertNull(oldRestored.awayLeaders)
        assertEquals("", oldRestored.homeTeamEspnId)
        assertEquals("", oldRestored.awayTeamEspnId)
    }

    @Test
    fun discardGuardKeepsInjuryOrVenueOnlySummaryAndDropsAllEmpty() {
        val s = parseFixture()
        val injOnly = s.copy(
            seasonSeriesSummary = "",
            seasonSeriesItems = emptyList(),
            gameInfo = null,
            homeLeaders = null,
            awayLeaders = null,
        )
        assertNotNull(SummaryCacheCodec.fromJson(SummaryCacheCodec.toJson(injOnly)))

        val venueOnly = s.copy(
            injuries = emptyList(),
            seasonSeriesSummary = "",
            seasonSeriesItems = emptyList(),
            homeLeaders = null,
            awayLeaders = null,
        )
        assertNotNull(SummaryCacheCodec.fromJson(SummaryCacheCodec.toJson(venueOnly)))

        val allEmpty = injOnly.copy(injuries = emptyList())
        assertNull(SummaryCacheCodec.fromJson(SummaryCacheCodec.toJson(allEmpty)))
    }

    @Test
    fun soccerSkipsNbaOnlyInsightsAndBlankGameInfoReturnsNull() {
        val soccer = EspnParser.parseSummary(fixture(), "test_soccer", "soccer/eng.1", matchCompleted = false)!!
        assertTrue(soccer.injuries.isEmpty())
        assertEquals("", soccer.seasonSeriesSummary)
        assertTrue(soccer.seasonSeriesItems.isEmpty())
        assertNull(soccer.homeLeaders)
        assertNull(soccer.awayLeaders)
        assertNotNull(soccer.gameInfo)

        val emptyGi = JSONObject()
            .put("gameInfo", JSONObject().put("attendance", 0).put("officials", org.json.JSONArray()).put("venue", JSONObject()))
            .toString()
        val parsedEmpty = EspnParser.parseSummary(emptyGi, "e2", "basketball/nba")!!
        assertNull(parsedEmpty.gameInfo)

        val zeroAttGi = JSONObject()
            .put("gameInfo", JSONObject().put("venue", JSONObject().put("fullName", "Test Dome")).put("attendance", 0))
            .toString()
        val parsedZeroAtt = EspnParser.parseSummary(zeroAttGi, "e3", "basketball/nba")!!
        assertEquals(GameInfoExtra(venueName = "Test Dome"), parsedZeroAtt.gameInfo)
    }

    @Test
    fun venueCapacityCoversAll30EspnArenaNamesAndLegacyAliases() {
        val espnFullNames = mapOf(
            "State Farm Arena" to 17044L,
            "TD Garden" to 19156L,
            "Barclays Center" to 17732L,
            "Spectrum Center" to 19077L,
            "United Center" to 20917L,
            "Rocket Arena" to 19432L,
            "American Airlines Center" to 19200L,
            "Ball Arena" to 19520L,
            "Little Caesars Arena" to 20332L,
            "Chase Center" to 18064L,
            "Toyota Center (Houston)" to 18055L,
            "Gainbridge Fieldhouse" to 17274L,
            "Intuit Dome" to 18000L,
            "crypto.com Arena" to 19079L,
            "FedExForum" to 17794L,
            "Kaseya Center" to 19600L,
            "Fiserv Forum" to 17341L,
            "Target Center" to 18798L,
            "Smoothie King Center" to 16867L,
            "Madison Square Garden" to 19812L,
            "Paycom Center" to 18203L,
            "Kia Center" to 18846L,
            "Xfinity Mobile Arena" to 20007L,
            "Mortgage Matchup Center" to 17071L,
            "Moda Center" to 19393L,
            "Golden 1 Center" to 17608L,
            "Frost Bank Center" to 18418L,
            "Scotiabank Arena" to 19800L,
            "Delta Center" to 18306L,
            "Capital One Arena" to 20333L,
        )
        assertEquals(30, espnFullNames.size)
        espnFullNames.forEach { (name, expected) ->
            assertEquals(name, expected, com.yiyu.app.data.EspnMatchMapping.venueCapacityOf(name))
        }
        assertEquals(19156L, com.yiyu.app.data.EspnMatchMapping.venueCapacityOf("  TD Garden  "))
        assertEquals(19079L, com.yiyu.app.data.EspnMatchMapping.venueCapacityOf("Crypto.com Arena"))
        assertEquals(19432L, com.yiyu.app.data.EspnMatchMapping.venueCapacityOf("Rocket Mortgage Fieldhouse"))
        assertEquals(17071L, com.yiyu.app.data.EspnMatchMapping.venueCapacityOf("Footprint Center"))
        assertEquals(17071L, com.yiyu.app.data.EspnMatchMapping.venueCapacityOf("PHX Arena"))
        assertEquals(18055L, com.yiyu.app.data.EspnMatchMapping.venueCapacityOf("Toyota Center"))
        assertEquals(20007L, com.yiyu.app.data.EspnMatchMapping.venueCapacityOf("Wells Fargo Center"))
        assertNull(com.yiyu.app.data.EspnMatchMapping.venueCapacityOf(null))
        assertNull(com.yiyu.app.data.EspnMatchMapping.venueCapacityOf(""))
        assertNull(com.yiyu.app.data.EspnMatchMapping.venueCapacityOf("   "))
        assertNull(com.yiyu.app.data.EspnMatchMapping.venueCapacityOf("Unknown Arena"))
    }

    @Test
    fun fixtureContainsNoForbiddenFields() {
        val raw = fixture()
        assertFalse(raw.contains("od" + "ds", ignoreCase = true))
        assertFalse(raw.contains("pick" + "center", ignoreCase = true))
        assertFalse(raw.contains("againstThe" + "Spread", ignoreCase = true))
    }
}
