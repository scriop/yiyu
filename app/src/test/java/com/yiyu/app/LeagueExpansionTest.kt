package com.yiyu.app

import com.yiyu.app.data.EspnMatchMapping
import com.yiyu.app.data.TeamDirectory
import com.yiyu.app.data.parser.EspnParser
import com.yiyu.app.ui.state.LeagueTabs
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LeagueExpansionTest {

    @Test
    fun formatBasketballRecordFormatsWinLossAndHandlesNullBlankAndOther() {
        assertEquals("4胜12负", EspnMatchMapping.formatBasketballRecord("4-12"))
        assertEquals("2胜8负", EspnMatchMapping.formatBasketballRecord("2-8"))
        assertEquals("7胜3负", EspnMatchMapping.formatBasketballRecord("7-3"))
        assertNull(EspnMatchMapping.formatBasketballRecord(null))
        assertNull(EspnMatchMapping.formatBasketballRecord(""))
        assertNull(EspnMatchMapping.formatBasketballRecord("   "))
        assertEquals("—", EspnMatchMapping.formatBasketballRecord("—"))
        assertEquals("4-12-1", EspnMatchMapping.formatBasketballRecord("4-12-1"))
    }

    private fun stat(name: String, value: Any?, display: String): JSONObject =
        JSONObject().put("name", name).put("value", value ?: JSONObject.NULL).put("displayValue", display)

    @Test
    fun uclSingleChildStandingsSortByRankAndParsePointsAndNegativeGoalDiff() {
        val json = JSONObject()
            .put(
                "children",
                JSONArray().put(
                    JSONObject()
                        .put("name", "UEFA Champions League")
                        .put("abbreviation", "UCL")
                        .put(
                            "standings",
                            JSONObject().put(
                                "entries",
                                JSONArray()
                                    .put(
                                        JSONObject()
                                            .put("team", JSONObject().put("id", "103").put("displayName", "Bayern Munich").put("shortDisplayName", "Bayern").put("abbreviation", "BAY"))
                                            .put("stats", JSONArray().put(stat("rank", 3, "3")).put(stat("gamesPlayed", 8, "8")).put(stat("wins", 4, "4")).put(stat("ties", 1, "1")).put(stat("losses", 3, "3")).put(stat("points", 13, "13")).put(stat("pointDifferential", -2, "-2")))
                                    )
                                    .put(
                                        JSONObject()
                                            .put("team", JSONObject().put("id", "120").put("displayName", "Paris Saint-Germain").put("shortDisplayName", "PSG").put("abbreviation", "PSG"))
                                            .put("stats", JSONArray().put(stat("rank", 1, "1")).put(stat("gamesPlayed", 8, "8")).put(stat("wins", 6, "6")).put(stat("ties", 2, "2")).put(stat("losses", 0, "0")).put(stat("points", 20, "20")).put(stat("pointDifferential", 14, "+14")))
                                    )
                                    .put(
                                        JSONObject()
                                            .put("team", JSONObject().put("id", "86").put("displayName", "Real Madrid").put("shortDisplayName", "Real Madrid").put("abbreviation", "RMA"))
                                            .put("stats", JSONArray().put(stat("rank", 2, "2")).put(stat("gamesPlayed", 8, "8")).put(stat("wins", 5, "5")).put(stat("ties", 2, "2")).put(stat("losses", 1, "1")).put(stat("points", 17, "17")).put(stat("pointDifferential", 6, "+6")))
                                    )
                            )
                        )
                )
            )
            .toString()

        val rows = EspnParser.parseLeagueStandings(json, "soccer/uefa.champions")
        assertEquals(3, rows.size)
        assertEquals(listOf(1, 2, 3), rows.map { it.rank })
        assertEquals(listOf(20, 17, 13), rows.map { it.points })
        assertEquals(listOf(14, 6, -2), rows.map { it.goalDiff })
        assertEquals(8, rows[0].played)
        assertEquals(listOf("巴黎圣日耳曼", "皇家马德里", "拜仁慕尼黑"), rows.map { it.nameCn })
        assertEquals("", rows[0].groupLabel)
        assertTrue(rows.all { it.lastTenRecord == null && it.homeRecord == null })
    }

    @Test
    fun soccerClubCnMappingHandlesDiacriticsAndDoesNotPolluteGeneralLookup() {
        assertEquals("马拉加", TeamDirectory.soccerClubCnName("Málaga"))
        assertEquals("桑坦德竞技", TeamDirectory.soccerClubCnName("Racing Santander"))
        assertEquals("拜仁慕尼黑", TeamDirectory.soccerClubCnName("Bayern Munich"))
        assertEquals("巴黎圣日耳曼", TeamDirectory.soccerClubCnName("Paris Saint-Germain"))
        assertNull(TeamDirectory.soccerClubCnName(null))
        assertEquals("利物浦", TeamDirectory.cnNameForEnglish("Liverpool"))
        assertNull(TeamDirectory.cnNameForEnglish("Bayern Munich"))
    }

    @Test
    fun nbaStandingsNewFormFieldsReadDisplayValueWhenValueIsNull() {
        val json = JSONObject()
            .put(
                "children",
                JSONArray().put(
                    JSONObject()
                        .put("name", "Eastern Conference")
                        .put("abbreviation", "East")
                        .put(
                            "standings",
                            JSONObject().put(
                                "entries",
                                JSONArray().put(
                                    JSONObject()
                                        .put("team", JSONObject().put("id", "13").put("displayName", "Los Angeles Lakers").put("abbreviation", "LAL"))
                                        .put(
                                            "stats",
                                            JSONArray()
                                                .put(stat("rank", 5, "5"))
                                                .put(stat("wins", 22, "22"))
                                                .put(stat("losses", 18, "18"))
                                                .put(stat("Last Ten Games", null, "7-3"))
                                                .put(stat("Home", null, "14-6"))
                                                .put(stat("Road", null, "8-12"))
                                                .put(stat("avgPointsFor", 114.6, "114.6"))
                                                .put(stat("avgPointsAgainst", null, "110.2"))
                                                .put(stat("points", null, "null"))
                                        )
                                )
                            )
                        )
                )
            )
            .toString()
        val row = EspnParser.parseLeagueStandings(json, "basketball/nba").single()
        assertEquals("7-3", row.lastTenRecord)
        assertEquals("14-6", row.homeRecord)
        assertEquals("8-12", row.awayRecord)
        assertEquals("114.6", row.avgPointsForText)
        assertEquals("110.2", row.avgPointsAgainstText)
        assertNull(row.points)
        assertEquals("7胜3负", EspnMatchMapping.formatBasketballRecord(row.lastTenRecord))
    }

    @Test
    fun leagueTabsCoverSixLeaguesAndEspnLeaguesWhitelistUntouched() {
        assertEquals(6, LeagueTabs.size)
        assertEquals(listOf("NBA", "英超", "西甲", "德甲", "意甲", "欧冠"), LeagueTabs.map { it.first })
        assertEquals(
            listOf("basketball/nba", "soccer/eng.1", "soccer/esp.1", "soccer/ger.1", "soccer/ita.1", "soccer/uefa.champions"),
            LeagueTabs.map { it.second },
        )

        val candidates = listOf(
            File("src/main/java/com/yiyu/app/data/AppRepository.kt"),
            File("app/src/main/java/com/yiyu/app/data/AppRepository.kt"),
            File("../app/src/main/java/com/yiyu/app/data/AppRepository.kt"),
        )
        val srcFile = candidates.firstOrNull { it.isFile }
        assertNotNull(srcFile)
        val src = srcFile!!.readText(Charsets.UTF_8)
        assertTrue(src.contains("private val ESPN_LEAGUES = setOf(\"basketball/nba\", \"soccer/eng.1\")"))
        assertFalse(src.contains("private val ESPN_LEAGUES = setOf(\"basketball/nba\", \"soccer/eng.1\", \"soccer/esp.1\""))
    }
}
