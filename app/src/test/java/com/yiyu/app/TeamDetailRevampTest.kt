package com.yiyu.app

import com.yiyu.app.data.EspnEvent
import com.yiyu.app.data.EspnMatchMapping
import com.yiyu.app.data.LeagueStandingRow
import com.yiyu.app.data.NbaDetailCacheCodec
import com.yiyu.app.data.NbaPlayerSeasonAverages
import com.yiyu.app.data.PlayerNameDictionary
import com.yiyu.app.data.TeamBrandColors
import com.yiyu.app.data.TeamDetailLogic
import com.yiyu.app.data.TeamDirectory
import com.yiyu.app.data.parser.EspnParser
import com.yiyu.app.data.update.UpdateNotesFade
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TeamDetailRevampTest {

    private val nbaKeys = listOf(
        "nba:ATL", "nba:BOS", "nba:BKN", "nba:CHA", "nba:CHI", "nba:CLE", "nba:DAL", "nba:DEN",
        "nba:DET", "nba:GSW", "nba:HOU", "nba:IND", "nba:MIA", "nba:LAC", "nba:LAL", "nba:MEM", "nba:MIL",
        "nba:MIN", "nba:NOP", "nba:NYK", "nba:OKC", "nba:ORL", "nba:PHI", "nba:PHX", "nba:POR",
        "nba:SAC", "nba:SAS", "nba:TOR", "nba:UTA", "nba:WAS",
    )

    @Test
    fun thirtyHupuSlugsUniqueAndColorPairLookup() {
        assertEquals(30, nbaKeys.size)
        val slugs = nbaKeys.map { TeamDirectory.hupuSlugForNbaKey(it) }
        assertTrue(slugs.all { !it.isNullOrBlank() })
        assertEquals(30, slugs.toSet().size)
        assertNull(TeamDirectory.hupuSlugForNbaKey("epl:TOT"))

        assertEquals("#552583", TeamDirectory.colorHexPairForKey("nba:LAL")?.first)
        assertEquals("#552583", TeamDirectory.colorHexPairForName("湖人")?.first)
        assertEquals(TeamDirectory.colorHexPairForKey("nba:SAS"), TeamDirectory.colorHexPairForName("San Antonio Spurs"))
    }

    @Test
    fun rosterAgeInjuryMetaAndBundleCodecRoundTrip() {
        fun athlete(id: String, name: String, jersey: String, age: Int?, inj: String?): JSONObject {
            val o = JSONObject()
                .put("id", id)
                .put("displayName", name)
                .put("jersey", jersey)
                .put("position", JSONObject().put("abbreviation", "PG").put("displayName", "Point Guard"))
                .put("displayHeight", "6'3\"")
                .put("displayWeight", "200 lbs")
                .put("headshot", JSONObject().put("href", "https://a.espncdn.com/i/headshots/nba/players/full/$id.png"))
            if (age != null) o.put("age", age)
            if (inj != null) o.put("injuries", JSONArray().put(JSONObject().put("status", inj)))
            return o
        }
        val root = JSONObject()
            .put("coach", JSONArray().put(JSONObject().put("firstName", "JJ").put("lastName", "Redick")))
            .put("team", JSONObject().put("abbreviation", "LAL").put("standingSummary", "1st in Pacific Division"))
            .put("athletes", JSONArray()
                .put(athlete("1", "Luka Doncic", "77", 27, "Out"))
                .put(athlete("2", "Austin Reaves", "15", null, null)))
            .toString()

        val list = EspnParser.parseNbaTeamRoster(root)
        assertEquals(2, list.size)
        assertEquals(27, list[0].age)
        assertEquals("Out", list[0].injuryStatus)
        assertEquals("191cm", list[0].heightText)
        assertEquals("91kg", list[0].weightText)
        assertEquals(0, list[1].age)
        assertEquals("", list[1].injuryStatus)

        assertEquals(Triple("JJ Redick", "太平洋赛区", "LAL"), EspnParser.parseTeamRosterMeta(root))
        assertEquals(Triple("", "", ""), EspnParser.parseTeamRosterMeta("{}"))
        assertEquals(
            Triple("Coach X", "", "BOS"),
            EspnParser.parseTeamRosterMeta("""{"coach":[{"displayName":"Coach X"}],"team":{"abbreviation":"BOS","standingSummary":"2nd in Weird Division"}}"""),
        )

        val bundle = EspnParser.parseNbaTeamRosterBundle(root)
        assertEquals(bundle, NbaDetailCacheCodec.rosterBundleFromJson(NbaDetailCacheCodec.rosterBundleToJson(bundle)))
        assertNull(NbaDetailCacheCodec.rosterBundleFromJson("""{"coachName":"","players":[]}"""))
        assertEquals("JJ", NbaDetailCacheCodec.rosterBundleFromJson("""{"coachName":"JJ","players":[]}""")?.coachName)

        val oldPlayerOnly = NbaDetailCacheCodec.rosterBundleFromJson(
            """{"coachName":"C","divisionLabel":"d","abbr":"LAL","players":[{"athleteId":"9","nameEn":"X","jersey":"4","positionAbbr":"G","positionName":"Guard","heightText":"190cm","weightText":"85kg"}]}""",
        )
        assertEquals(0, oldPlayerOnly!!.players[0].age)
        assertEquals("", oldPlayerOnly.players[0].injuryStatus)

        val avg = NbaPlayerSeasonAverages(seasonLabel = "2026-27", stats = mapOf("avgPoints" to "36.0", "fieldGoalPct" to "45.7"))
        val avgJson = NbaDetailCacheCodec.averagesToJson(avg)
        assertEquals(avg, NbaDetailCacheCodec.averagesFromJson(avgJson))
        assertFalse(avgJson.contains("categories"))
        assertEquals(NbaPlayerSeasonAverages(), NbaDetailCacheCodec.averagesFromJson("not json"))
    }

    @Test
    fun hupuRosterPageSkipsImageAnchorAndNormalizesAccent() {
        val html = """
            <html><body><table>
            <tr class="title"><td>姓名</td></tr>
            <tr>
              <td class="td_padding"><a href="https://nba.hupu.com/players/luka-doncic-154000.html"><img src="a.png"/></a></td>
              <td class="left"><b><a href="https://nba.hupu.com/players/luka-doncic-154000.html">卢卡-东契奇</a></b><p>(<b>Luka Dončić</b>)</p></td>
            </tr>
            <tr>
              <td class="td_padding"><a href="https://nba.hupu.com/players/chrismanon-153349.html"><img src="b.png"/></a></td>
              <td class="left"><b><a href="https://nba.hupu.com/players/chrismanon-153349.html">克里斯-马尼翁</a></b><p></p></td>
            </tr>
            </table></body></html>
        """.trimIndent()
        val map = PlayerNameDictionary.parseTeamRosterPageNames(html)
        assertEquals(2, map.size)
        assertEquals("卢卡·东契奇", map["lukadoncic"])
        assertEquals("克里斯·马尼翁", map["chrismanon"])

        val dict = PlayerNameDictionary(diskCache = null)
        dict.mergeFromEntries(map)
        assertEquals("卢卡·东契奇", dict.cnNameFor("Luka Doncic"))
        assertEquals("克里斯·马尼翁", dict.cnNameFor("Chris Mañon"))
    }

    @Test
    fun teamBrandColorsReadabilityAndClashFallback() {
        assertEquals("#552583" to "#006BB6", TeamBrandColors.comparisonColors("湖人", "76人", false))

        val sasLight = TeamBrandColors.readableColor("#C4CED4", false)
        assertTrue(TeamBrandColors.lumaOf(sasLight) < 150.0)
        assertTrue(TeamBrandColors.lumaOf(sasLight) < TeamBrandColors.lumaOf("#C4CED4"))

        val lalDark = TeamBrandColors.readableColor("#552583", true)
        assertTrue(TeamBrandColors.lumaOf(lalDark) > TeamBrandColors.lumaOf("#552583") + 30.0)

        val bknDark = TeamBrandColors.readableColor("#111111", true)
        assertTrue(TeamBrandColors.lumaOf(bknDark) > 160.0)

        val (rocketsL, pistonsR) = TeamBrandColors.comparisonColors("火箭", "活塞", false)
        assertTrue(TeamBrandColors.rgbDistance(rocketsL, pistonsR) >= 45.0)
        assertTrue(rocketsL != pistonsR)

        val (l1, r1) = TeamBrandColors.comparisonColors("湖人", "活塞", true)
        assertTrue(TeamBrandColors.rgbDistance(l1, r1) >= 45.0)

        assertTrue(TeamBrandColors.readableColor("not-a-color", false).startsWith("#"))
    }

    private fun sampleEvent(id: String, statusName: String, iso: String, homeId: String = "13", awayId: String = "24"): EspnEvent {
        val ms = EspnParser.parseScoreboard(
            JSONObject().put("events", JSONArray().put(
                JSONObject().put("id", id).put("date", iso)
                    .put("status", JSONObject().put("type", JSONObject().put("name", statusName)))
                    .put("competitions", JSONArray().put(
                        JSONObject().put("competitors", JSONArray()
                            .put(JSONObject().put("homeAway", "home").put("score", "110").put("team", JSONObject().put("id", homeId).put("shortDisplayName", "Lakers").put("abbreviation", "LAL")))
                            .put(JSONObject().put("homeAway", "away").put("score", "104").put("team", JSONObject().put("id", awayId).put("shortDisplayName", "Spurs").put("abbreviation", "SA"))))
                    )),
            )).toString(), "basketball/nba",
        ).first()
        return ms.copy(homeLinescores = listOf(30, 30, 25, 25), awayLinescores = listOf(25, 26, 26, 27))
    }

    @Test
    fun espnEventRouteMappingAndPlayerStatsHelpers() {
        val fin = TeamDetailLogic.espnEventToMatchRoute(sampleEvent("111", "STATUS_FINAL", "2026-12-27T23:00:00Z"))
        assertEquals("espn_111", fin.matchId)
        assertEquals("FINISHED", fin.status)
        assertEquals("已结束", fin.statusDesc)
        assertEquals("湖人", fin.homeName)
        assertEquals("马刺", fin.awayName)
        assertNotNull(TeamDirectory.keyFor(fin.homeName))
        assertNotNull(TeamDirectory.keyFor(fin.awayName))
        assertEquals("111", fin.eventId)
        assertEquals("basketball/nba", fin.leaguePath)
        assertTrue(fin.isNba)
        assertEquals("BASKETBALL", fin.sportKind)
        assertEquals(listOf(30, 30, 25, 25), fin.homeLinescores)

        val pre = TeamDetailLogic.espnEventToMatchRoute(sampleEvent("112", "STATUS_SCHEDULED", "2026-12-28T00:00:00Z").copy(homeScore = null, awayScore = null))
        assertEquals("NOT_STARTED", pre.status)
        assertEquals("未开始", pre.statusDesc)

        val live = TeamDetailLogic.espnEventToMatchRoute(sampleEvent("113", "STATUS_IN_PROGRESS", "2026-12-28T00:00:00Z").copy(statusDetail = "5:32 - 3rd"))
        assertEquals("LIVE", live.status)

        assertEquals("东契奇", TeamDetailLogic.shortLabel("卢卡·东契奇"))
        assertEquals("Doncic", TeamDetailLogic.shortLabel("Luka Doncic"))
        assertEquals("东契奇", TeamDetailLogic.shortLabel("东契奇"))
        assertEquals("", TeamDetailLogic.shortLabel(""))

        assertEquals("45.7%", TeamDetailLogic.formatAvgPct("45.7"))
        assertEquals("45.7%", TeamDetailLogic.formatAvgPct("45.7%"))
        assertEquals("—", TeamDetailLogic.formatAvgPct(""))
        assertEquals("—", TeamDetailLogic.formatAvgPct(null))
        assertEquals("36.0", TeamDetailLogic.playerStatCell(mapOf("avgPoints" to "36.0"), "avgPoints"))
        assertEquals("—", TeamDetailLogic.playerStatCell(null, "avgPoints"))
        assertTrue(TeamDetailLogic.avgPointsSortValue(mapOf("avgPoints" to "abc")) == Double.NEGATIVE_INFINITY)

        fun row(id: String, pf: String, pa: String) = LeagueStandingRow(
            teamKey = "nba:$id", espnTeamId = id, nameCn = id, nameEn = id, abbr = id, logoUrl = null,
            groupLabel = "西部", rank = 1, wins = 10, losses = 5, draws = 0, played = 15, winPct = null,
            gamesBack = null, points = null, goalDiff = null, streak = null,
            avgPointsForText = pf, avgPointsAgainstText = pa,
        )
        val standings = listOf(row("A", "120.0", "115.0"), row("B", "117.1", "112.4"), row("C", "110.0", "110.0"))
        assertEquals(2 to 2, TeamDetailLogic.leaguePointRanks(standings, "B"))
        assertEquals(1 to 3, TeamDetailLogic.leaguePointRanks(standings, "A"))
        assertEquals(3 to 1, TeamDetailLogic.leaguePointRanks(standings, "C"))

        assertEquals("缺阵", EspnMatchMapping.injuryStatusCn("Out"))
        assertEquals("出战成疑", EspnMatchMapping.injuryStatusCn("Questionable"))
        assertEquals("大概率缺阵", EspnMatchMapping.injuryStatusCn("Doubtful"))
        assertEquals("大概率出战", EspnMatchMapping.injuryStatusCn("Probable"))
        assertEquals("每日观察", EspnMatchMapping.injuryStatusCn("Day-To-Day"))
        assertEquals("Custom", EspnMatchMapping.injuryStatusCn("Custom"))
    }

    @Test
    fun scheduleMonthGroupingUsesBeijingMonthAndVenueFilter() {
        val octEt = sampleEvent("201", "STATUS_FINAL", "2026-10-31T15:00:00Z", homeId = "13", awayId = "24")
        val novBj = sampleEvent("202", "STATUS_FINAL", "2026-10-31T20:00:00Z", homeId = "24", awayId = "13")
        val groups = TeamDetailLogic.groupScheduleByMonth(listOf(novBj, octEt))
        assertEquals(2, groups.size)
        assertEquals("2026-10", groups[0].monthKey)
        assertEquals("2026-11", groups[1].monthKey)
        assertEquals("2026年11月", groups[1].title)
        assertEquals("11月", groups[1].shortLabel)
        assertEquals(listOf("201"), groups[0].games.map { it.eventId })
        assertEquals(listOf("202"), groups[1].games.map { it.eventId })

        val onlyHome = TeamDetailLogic.filterScheduleByVenue(listOf(octEt, novBj), 1, "13")
        assertEquals(listOf("201"), onlyHome.map { it.eventId })
        val onlyAway = TeamDetailLogic.filterScheduleByVenue(listOf(octEt, novBj), 2, "13")
        assertEquals(listOf("202"), onlyAway.map { it.eventId })
    }

    @Test
    fun updateNotesFadeStopsMatchScrollBoundaries() {
        assertEquals(listOf(0f to 1f, 1f to 1f), UpdateNotesFade.stops(false, false, 1000f, 320f, 560f))

        val bottomOnly = UpdateNotesFade.stops(false, true, 1000f, 320f, 560f)
        assertEquals(1f, bottomOnly.first().second)
        assertEquals(0f, bottomOnly.last().second)
        assertEquals(1f, bottomOnly.last().first)
        assertEquals(bottomOnly.first().first, 0f)

        val topOnly = UpdateNotesFade.stops(true, false, 1000f, 320f, 560f)
        assertEquals(0f, topOnly.first().second)
        assertEquals(1f, topOnly.last().second)

        val both = UpdateNotesFade.stops(true, true, 600f, 320f, 560f)
        assertEquals(0f, both.first().second)
        assertEquals(0f, both.last().second)
        for (i in 0 until both.size - 1) {
            assertTrue(both[i].first < both[i + 1].first)
        }
        assertTrue(both.all { it.first in 0f..1f && it.second in 0f..1f })
    }
}
