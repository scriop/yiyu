package com.yiyu.app

import com.yiyu.app.data.AthleteSeasonStat
import com.yiyu.app.data.PlayerSearchCandidate
import com.yiyu.app.data.SearchDirectLogic
import com.yiyu.app.data.parser.EspnParser
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchDirectLogicTest {

    private fun nbaStandings() = run {
        val json = javaClass.classLoader!!.getResourceAsStream("fixtures/espn_standings_nba.json")!!
            .bufferedReader(Charsets.UTF_8).readText()
        EspnParser.parseLeagueStandings(json, "basketball/nba")
    }

    private fun cand(id: String, cn: String, en: String, team: String = "") =
        PlayerSearchCandidate(id, en, cn, team, "25.4", null)

    @Test
    fun searchTeamsSupportsCnAbbrAndAliasAndLimits() {
        val st = nbaStandings()
        assertTrue(st.size >= 30)
        val lal1 = SearchDirectLogic.searchTeams("湖人", st, 3)
        assertTrue(lal1.isNotEmpty())
        assertTrue(lal1.all { it.espnTeamId.isNotBlank() })
        assertEquals(lal1.size, lal1.map { it.espnTeamId }.toSet().size)

        val lal2 = SearchDirectLogic.searchTeams("LAL", st, 3)
        assertTrue(lal2.any { it.nameCn.contains("湖人") })

        val celtics = SearchDirectLogic.searchTeams("绿军", st, 3)
        assertTrue(celtics.isNotEmpty())
        assertTrue(celtics.first().nameCn.contains("凯尔特人"))

        assertTrue(SearchDirectLogic.searchTeams("", st, 3).isEmpty())
        assertTrue(SearchDirectLogic.searchTeams("   ", st, 3).isEmpty())
        assertTrue(SearchDirectLogic.searchTeams("湖人", st, 0).isEmpty())
        assertEquals(1, SearchDirectLogic.searchTeams("湖人", st, 1).size)
    }

    @Test
    fun searchPlayersMatchesCnNormalizedEnAndAccentsWithoutTeamMixing() {
        val pool = listOf(
            cand("1", "勒布朗·詹姆斯", "LeBron James", "湖人"),
            cand("2", "卢卡·东契奇", "Luka Dončić", "湖人"),
            cand("3", "斯蒂芬·库里", "Stephen Curry", "勇士"),
        )
        assertTrue(SearchDirectLogic.searchPlayers("詹姆斯", pool, 5).any { it.athleteId == "1" })
        assertTrue(SearchDirectLogic.searchPlayers("勒布朗詹姆斯", pool, 5).any { it.athleteId == "1" })
        assertTrue(SearchDirectLogic.searchPlayers("lebron", pool, 5).any { it.athleteId == "1" })
        assertTrue(SearchDirectLogic.searchPlayers("LEBRON", pool, 5).any { it.athleteId == "1" })
        assertTrue(SearchDirectLogic.searchPlayers("doncic", pool, 5).any { it.athleteId == "2" })
        assertTrue(SearchDirectLogic.searchPlayers("jokic", listOf(cand("9", "尼古拉·约基奇", "Nikola Jokić")), 5).any { it.athleteId == "9" })

        // Searching team name must not pull players in via their teamName
        assertTrue(SearchDirectLogic.searchPlayers("湖人", pool, 5).isEmpty())

        // distinctBy athleteId and maxCount cap
        val dupSameId = listOf(cand("1", "甲", "A"), cand("1", "甲", "A"), cand("1", "甲", "A"))
        assertEquals(1, SearchDirectLogic.searchPlayers("甲", dupSameId, 10).size)
        assertEquals(2, SearchDirectLogic.searchPlayers("甲", dupSameId + cand("2", "甲", "B"), 10).size)
        assertEquals(2, SearchDirectLogic.searchPlayers("james", listOf(cand("1", "詹姆斯A", "James A"), cand("2", "詹姆斯B", "James B")), 10).size)
        assertEquals(2, SearchDirectLogic.searchPlayers("詹姆斯", pool + cand("4", "詹姆斯替补", "Other James"), 2).size)
        assertTrue(SearchDirectLogic.searchPlayers("", pool, 5).isEmpty())
        assertTrue(SearchDirectLogic.searchPlayers("  ", pool, 5).isEmpty())
    }

    @Test
    fun buildPlayerSearchPoolFiltersDeduplicatesAndResolvesNames() {
        val stats = listOf(
            AthleteSeasonStat(athleteId = "", name = "Empty", teamKey = null, teamAbbr = "", teamNameCn = "湖人", teamLogoUrl = null, headshotUrl = null, stats = mapOf("avgPoints" to "20")),
            AthleteSeasonStat(athleteId = "10", name = "LeBron James", teamKey = null, teamAbbr = "", teamNameCn = "湖人", teamLogoUrl = null, headshotUrl = null, stats = mapOf("avgPoints" to "25.4"), nameCn = "勒布朗·詹姆斯"),
            AthleteSeasonStat(athleteId = "10", name = "LeBron James Dup", teamKey = null, teamAbbr = "", teamNameCn = "湖人", teamLogoUrl = null, headshotUrl = null, stats = mapOf("avgPoints" to "1.0")),
            AthleteSeasonStat(athleteId = "11", name = "Stephen Curry", teamKey = null, teamAbbr = "", teamNameCn = " 勇士 ", teamLogoUrl = null, headshotUrl = null, stats = mapOf("avgPoints" to " 29.0 "), nameCn = "  "),
        )
        val pool = SearchDirectLogic.buildPlayerSearchPool(stats) { name -> if (name == "Stephen Curry") "斯蒂芬·库里" else null }
        assertEquals(listOf("10", "11"), pool.map { it.athleteId })
        assertEquals("勒布朗·詹姆斯", pool[0].nameCn)
        assertEquals("25.4", pool[0].ptsText)
        assertEquals("斯蒂芬·库里", pool[1].nameCn)
        assertEquals("29.0", pool[1].ptsText)
        assertEquals("勇士", pool[1].teamName)
    }

    @Test
    fun sourceGuardsForPureJvmAndRouteGuards() {
        val baseDir = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }
        val logic = File(baseDir, "com/yiyu/app/data/SearchDirectLogic.kt").readText(Charsets.UTF_8)
        assertFalse(logic.contains("import android."))
        assertFalse(logic.contains("import androidx."))

        val board = File(baseDir, "com/yiyu/app/ui/screens/BoardAndSearchScreens.kt").readText(Charsets.UTF_8)
        assertTrue(board.contains("expansionRoute = ThreadRoute(item.tid, boardName)"))
        val searchFn = board.substring(board.indexOf("fun SearchScreen("))
        assertFalse(searchFn.contains("虎扑"))
        assertFalse(searchFn.contains("ESPN"))
        assertFalse(searchFn.contains("expansionRoute"))
        assertFalse(searchFn.contains("androidx.navigation3"))
        assertTrue(searchFn.contains("search_mode_seg"))

        val appRoot = File(baseDir, "com/yiyu/app/AppRoot.kt").readText(Charsets.UTF_8)
        assertEquals(15, appRoot.split("transition = if (reduceMotion) NavTransitions.None else detailExpansion").size - 1)
        assertFalse(appRoot.contains("androidx.navigation3"))
    }
}
