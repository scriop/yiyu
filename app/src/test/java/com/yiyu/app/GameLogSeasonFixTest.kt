package com.yiyu.app

import com.yiyu.app.data.NbaPlayerGameLogItem
import com.yiyu.app.data.NbaPlayerProfile
import com.yiyu.app.data.TeamDirectory
import com.yiyu.app.data.distinctGameLogTeamIds
import com.yiyu.app.data.gameLogRowOwnTeamLabel
import com.yiyu.app.data.parser.EspnParser
import com.yiyu.app.data.playerGameLogToMatchRoute
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class GameLogSeasonFixTest {

    @Test
    fun playerGameRouteUsesActualGameTeamNotCurrentProfileTeam() {
        val profileNow = NbaPlayerProfile(
            teamEspnId = "20",
            teamNameCn = "76人",
            teamLogoUrl = "https://phi.png",
        )
        val lalHome = NbaPlayerGameLogItem(
            eventId = "e_lal", isHome = true, opponentNameCn = "爵士", opponentAbbr = "UTAH",
            ownScore = 131, oppScore = 107,
            homeTeamId = "13", awayTeamId = "26",
            homeScoreInt = 131, awayScoreInt = 107, teamEspnId = "13",
        )
        val rHome = playerGameLogToMatchRoute(lalHome, profileNow)
        assertEquals("湖人", rHome.homeName)
        assertEquals("爵士", rHome.awayName)
        assertEquals(131, rHome.homeScore)
        assertEquals(107, rHome.awayScore)
        assertTrue(rHome.homeLogo.orEmpty().contains("lal.png"))
        assertFalse(rHome.homeLogo.orEmpty().contains("phi"))
        assertNull(rHome.awayLogo)

        val lalAway = NbaPlayerGameLogItem(
            eventId = "e_lal_away", isHome = false, opponentNameCn = "雷霆", opponentAbbr = "OKC",
            ownScore = 120, oppScore = 115,
            homeTeamId = "25", awayTeamId = "13",
            homeScoreInt = 115, awayScoreInt = 120, teamEspnId = "13",
        )
        val rAway = playerGameLogToMatchRoute(lalAway, profileNow)
        assertEquals("雷霆", rAway.homeName)
        assertEquals("湖人", rAway.awayName)
        assertEquals(120, rAway.awayScore)
        assertEquals(115, rAway.homeScore)
        assertTrue(rAway.awayLogo.orEmpty().contains("lal.png"))
        assertFalse(rAway.awayLogo.orEmpty().contains("phi"))
        assertNull(rAway.homeLogo)

        // Fallback: teamEspnId blank -> current profile team + g.isHome
        val noTeamId = lalHome.copy(teamEspnId = "", homeTeamId = "", awayTeamId = "", isHome = true)
        val rFb = playerGameLogToMatchRoute(noTeamId, profileNow)
        assertEquals("76人", rFb.homeName)
        assertEquals("https://phi.png", rFb.homeLogo)
    }

    @Test
    fun multiTradeGamesResolveEachOwnTeamAndLabels() {
        val games = listOf(
            NbaPlayerGameLogItem(eventId = "g1", teamEspnId = "6", isHome = true, opponentNameCn = "掘金"),
            NbaPlayerGameLogItem(eventId = "g2", teamEspnId = "11", isHome = true, opponentNameCn = "凯尔特人"),
            NbaPlayerGameLogItem(eventId = "g3", teamEspnId = "13", isHome = true, opponentNameCn = "太阳"),
        )
        val p = NbaPlayerProfile(teamEspnId = "13", teamNameCn = "湖人", teamLogoUrl = "https://lal.png")
        val names = games.map { playerGameLogToMatchRoute(it, p).let { r -> if (it.isHome) r.homeName else r.awayName } }
        assertEquals(listOf("独行侠", "步行者", "湖人"), names)
        assertEquals(3, distinctGameLogTeamIds(games).size)
        assertEquals(1, distinctGameLogTeamIds(games.map { it.copy(teamEspnId = "13") }).size)
        assertEquals(listOf("独行侠", "步行者", "湖人"), games.map { gameLogRowOwnTeamLabel(it) })
        assertNull(gameLogRowOwnTeamLabel(NbaPlayerGameLogItem(teamEspnId = "999999")))
    }

    @Test
    fun allThirtyEspnTeamIdsMapToCnKeysAndLogoUrls() {
        val expectedNames = mapOf(
            "13" to "湖人", "20" to "76人", "18" to "尼克斯", "9" to "勇士", "24" to "马刺",
            "3" to "鹈鹕", "26" to "爵士", "27" to "奇才", "17" to "篮网",
        )
        for (id in 1..30) {
            val key = TeamDirectory.keyForNbaEspnTeamId(id.toString())
            assertNotNull("missing key for $id", key)
            assertNotNull("missing cn for $id key=$key", TeamDirectory.cnNameForKey(key))
            val abbr = TeamDirectory.nbaEspnAbbrForTeamId(id.toString())
            assertNotNull(abbr)
            assertTrue(TeamDirectory.espnLogoUrlForNbaAbbr(abbr).orEmpty().endsWith(".png"))
        }
        expectedNames.forEach { (id, cn) ->
            assertEquals(cn, TeamDirectory.cnNameForKey(TeamDirectory.keyForNbaEspnTeamId(id)))
        }
        assertNull(TeamDirectory.keyForNbaEspnTeamId("132375"))
        assertNull(TeamDirectory.nbaEspnAbbrForTeamId("132375"))
        assertNull(TeamDirectory.espnLogoUrlForNbaAbbr(""))
    }

    private fun gamelogEvent(eid: String, pts: Int) =
        JSONObject().put("eventId", eid).put("stats", JSONArray(listOf("35", "10-20", pts.toString(), "5", "6", "1")))

    @Test
    fun parserFiltersAllStarGamesAndUsesOpponentIdForCn() {
        val root = JSONObject().put(
            "labels", JSONArray(listOf("MIN", "FG", "PTS", "REB", "AST", "STL")),
        ).put(
            "seasonTypes",
            JSONArray().put(
                JSONObject().put("displayName", "2025-26 Regular Season").put(
                    "categories",
                    JSONArray().put(
                        JSONObject().put(
                            "events",
                            JSONArray()
                                .put(gamelogEvent("e_norm", 30))
                                .put(gamelogEvent("e_as_flag", 50))
                                .put(gamelogEvent("e_as_abbr", 40))
                                .put(gamelogEvent("e_as_note", 35)),
                        ),
                    ),
                ),
            ),
        ).put(
            "events",
            JSONObject()
                .put(
                    "e_norm",
                    JSONObject()
                        .put("gameDate", "2026-01-10T02:00:00Z").put("atVs", "vs").put("gameResult", "W")
                        .put("score", "120-110").put("homeTeamScore", 120).put("awayTeamScore", 110)
                        .put("homeTeamId", "13").put("awayTeamId", "18")
                        .put("team", JSONObject().put("id", "13").put("abbreviation", "LAL").put("isAllStar", false))
                        .put("opponent", JSONObject().put("id", "18").put("abbreviation", "NY").put("isAllStar", false)),
                )
                .put(
                    "e_as_flag",
                    JSONObject()
                        .put("gameDate", "2026-02-15T02:00:00Z").put("atVs", "vs").put("gameResult", "W")
                        .put("score", "40-35").put("homeTeamScore", 40).put("awayTeamScore", 35)
                        .put("team", JSONObject().put("id", "888001").put("abbreviation", "STRIPES").put("isAllStar", true))
                        .put("opponent", JSONObject().put("id", "888002").put("abbreviation", "STARS").put("isAllStar", true))
                        .put("eventNote", "NBA All-Star"),
                )
                .put(
                    "e_as_abbr",
                    JSONObject()
                        .put("gameDate", "2026-02-14T02:00:00Z").put("atVs", "vs").put("gameResult", "W")
                        .put("score", "40-35").put("homeTeamScore", 40).put("awayTeamScore", 35)
                        .put("team", JSONObject().put("id", "888003").put("abbreviation", "WORLD"))
                        .put("opponent", JSONObject().put("id", "888004").put("abbreviation", "USA")),
                )
                .put(
                    "e_as_note",
                    JSONObject()
                        .put("gameDate", "2026-02-13T02:00:00Z").put("atVs", "vs").put("gameResult", "W")
                        .put("score", "40-35").put("homeTeamScore", 40).put("awayTeamScore", 35)
                        .put("team", JSONObject().put("id", "13").put("abbreviation", "LAL"))
                        .put("opponent", JSONObject().put("id", "2").put("abbreviation", "BOS"))
                        .put("eventNote", "2026 NBA All-Star Saturday Night"),
                ),
        )

        val games = EspnParser.parseNbaPlayerGameLog(root.toString(), limit = 100, seasonBlockKeyword = "Regular Season")
        assertEquals(1, games.size)
        assertEquals("e_norm", games[0].eventId)
        assertEquals("尼克斯", games[0].opponentNameCn)
        assertEquals("13", games[0].teamEspnId)
        assertEquals(30, games[0].pts)

        // Existing fixture still parses 6 games without All-Star false positives
        val fixtureRaw = javaClass.classLoader!!.getResourceAsStream("fixtures/espn_nba_player_gamelog_snippet.json")!!
            .bufferedReader(Charsets.UTF_8).use { it.readText() }
        val fixtureGames = EspnParser.parseNbaPlayerGameLog(fixtureRaw, limit = 20)
        assertEquals(6, fixtureGames.size)
        assertTrue(fixtureGames.none { it.eventId == "888888" })
    }

    @Test
    fun expectedSeasonValidationAndPureJvmAndAppRootGuards() {
        val f2026 = JSONObject().put(
            "filters",
            JSONArray().put(JSONObject().put("name", "season").put("value", "2026")),
        ).toString()
        assertTrue(EspnParser.isExpectedGameLogSeason(f2026, 2026))
        assertFalse(EspnParser.isExpectedGameLogSeason(f2026, 2027))
        assertTrue(EspnParser.isExpectedGameLogSeason("""{"labels":[]}""", 2026))
        assertFalse(EspnParser.isExpectedGameLogSeason("not json", 2026))
        assertTrue(EspnParser.isExpectedGameLogSeason(f2026, null))
        assertTrue(EspnParser.isExpectedGameLogSeason("not json", null))
        val emptyVal = JSONObject().put("filters", JSONArray().put(JSONObject().put("name", "season").put("value", ""))).toString()
        assertTrue(EspnParser.isExpectedGameLogSeason(emptyVal, 2026))

        for (rel in listOf(
            "app/src/main/java/com/yiyu/app/data/TeamDirectory.kt",
            "app/src/main/java/com/yiyu/app/data/PlayerGameRoute.kt",
            "app/src/main/java/com/yiyu/app/data/parser/EspnParser.kt",
        )) {
            val f = listOf(File(rel), File(rel.removePrefix("app/"))).first { it.isFile }
            val s = f.readText(Charsets.UTF_8)
            assertFalse(s.contains("import android."))
            assertFalse(s.contains("import androidx."))
            assertFalse(s.contains("java.time"))
        }

        val rootF = listOf(File("app/src/main/java/com/yiyu/app/AppRoot.kt"), File("src/main/java/com/yiyu/app/AppRoot.kt")).first { it.isFile }
        val rootSrc = rootF.readText(Charsets.UTF_8)
        val entryStart = rootSrc.indexOf("entry<PlayerSeasonGamesRoute> { key ->")
        assertTrue(entryStart >= 0)
        val entryEnd = rootSrc.indexOf("\n                                }\n", entryStart)
        val entryBlock = rootSrc.substring(entryStart, if (entryEnd > entryStart) entryEnd + 35 else entryStart + 900)
        assertTrue(entryBlock.contains("player_games_\${key.athleteId}_\${key.seasonYear}_\${key.regularSeason}"))
        assertTrue(entryBlock.contains("LaunchedEffect(key.seasonYear, key.regularSeason)"))
        assertFalse(entryBlock.contains("detailExpansion"))
        assertEquals(16, rootSrc.split("transition = if (reduceMotion) NavTransitions.None else detailExpansion").size - 1)
    }
}
