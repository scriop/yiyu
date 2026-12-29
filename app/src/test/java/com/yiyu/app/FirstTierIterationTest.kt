package com.yiyu.app

import com.yiyu.app.data.MatchFilterLogic
import com.yiyu.app.data.MatchItem
import com.yiyu.app.data.MatchStatus
import com.yiyu.app.data.MatchTeam
import com.yiyu.app.data.ShotChartMath
import com.yiyu.app.data.ShotPoint
import com.yiyu.app.data.SportKind
import com.yiyu.app.data.parser.EspnParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FirstTierIterationTest {

    @Test
    fun seasonAveragesMapGroupsYearsAndPrefersTotalsRow() {
        val names = """["gamesPlayed","avgPoints","avgRebounds","avgAssists","avgSteals","avgBlocks","fieldGoalPct","threePointFieldGoalPct","freeThrowPct","avgMinutes","avgTurnovers"]"""
        val json = """
            {
              "categories": [
                {
                  "name": "averages",
                  "names": $names,
                  "statistics": [
                    {"season":{"year":2026,"displayName":"2025-26"},"teamId":"13","teamSlug":"lal","stats":["70","20.1","5.0","5.0","1.1","0.4","48.0","35.0","80.0","32.0","3.0"]},
                    {"season":{"year":2026,"displayName":"2025-26"},"teamSlug":"Totals","stats":["72","26.5","7.5","8.1","1.3","0.6","50.2","38.4","81.1","35.2","3.4"]},
                    {"season":{"year":2025,"displayName":"2024-25"},"teamSlug":"Totals","stats":["65","28.1","8.2","7.3","1.4","0.7","49.0","39.1","82.0","36.0","3.9"]},
                    {"season":{"year":2024,"displayName":"2023-24"},"teamSlug":"Totals","stats":[]},
                    {"teamSlug":"Totals","stats":["10","10","1","1","1","1","1","1","1","1","1"]}
                  ]
                }
              ]
            }
        """.trimIndent()

        val map = EspnParser.parseNbaPlayerSeasonAveragesMap(json)
        assertEquals(setOf(2026, 2025), map.keys)
        assertEquals("2025-26", map[2026]!!.seasonLabel)
        assertEquals("26.5", map[2026]!!.stats["avgPoints"])
        assertEquals("3.4", map[2026]!!.stats["avgTurnovers"])
        assertEquals("28.1", map[2025]!!.stats["avgPoints"])
        assertTrue(EspnParser.parseNbaPlayerSeasonAveragesMap("not json").isEmpty())
    }

    private fun gameLogJson(regEvents: String, postEvents: String?, includeRegular: Boolean = true): String {
        val list = ArrayList<String>()
        if (includeRegular) list.add("""{"displayName":"Regular Season","categories":[{"events":[$regEvents]}]}""")
        if (postEvents != null) list.add("""{"displayName":"Postseason","categories":[{"events":[$postEvents]}]}""")
        return """
            {
              "labels":["MIN","FG","PTS","REB","AST","STL"],
              "seasonTypes":[${list.joinToString(",")}],
              "events":{
                "e_r1":{"gameDate":"2026-01-10T02:00:00Z","atVs":"vs","gameResult":"W","score":"110-105"},
                "e_p1":{"gameDate":"2026-05-10T02:00:00Z","atVs":"@","gameResult":"L","score":"102-118"},
                "e_old":{"gameDate":"2025-06-01T02:00:00Z","atVs":"vs","gameResult":"W","score":"120-100"}
              }
            }
        """.trimIndent()
    }

    @Test
    fun gameLogSeasonBlockKeywordDoesNotFakePostseasonFromRegular() {
        val reg = """{"eventId":"e_r1","stats":["35","8-16","25","5","7","2"]}"""
        val post = """{"eventId":"e_p1","stats":["40","11-22","30","9","6","1"]}"""

        val both = gameLogJson(reg, post)
        val def = EspnParser.parseNbaPlayerGameLog(both, 20)
        assertEquals(listOf("e_r1"), def.map { it.eventId })
        assertEquals(25, def[0].pts)
        assertEquals(7, def[0].ast)

        val postOnly = EspnParser.parseNbaPlayerGameLog(both, 20, seasonBlockKeyword = "Postseason")
        assertEquals(listOf("e_p1"), postOnly.map { it.eventId })
        assertEquals(30, postOnly[0].pts)
        assertEquals(9, postOnly[0].reb)

        val noPost = gameLogJson(reg, null, includeRegular = true)
        assertTrue(EspnParser.parseNbaPlayerGameLog(noPost, 20, seasonBlockKeyword = "Postseason").isEmpty())

        val onlyPost = gameLogJson(reg, post, includeRegular = false)
        val fallbackReg = EspnParser.parseNbaPlayerGameLog(onlyPost, 20)
        assertEquals(listOf("e_p1"), fallbackReg.map { it.eventId })
    }

    @Test
    fun parseMatchTeamShotsFiltersAndKeepsCoordinateOrientation() {
        val json = """
            {
              "header": {
                "competitions": [{
                  "competitors": [
                    {"homeAway":"away","team":{"id":"22"}},
                    {"homeAway":"home","team":{"id":"11"}}
                  ]
                }]
              },
              "plays": [
                {"id":"h1","shootingPlay":true,"pointsAttempted":2,"scoringPlay":true,"team":{"id":"11"},"coordinate":{"x":25,"y":3.5}},
                {"id":"a1","shootingPlay":true,"pointsAttempted":3,"scoringPlay":false,"team":{"id":"22"},"coordinate":{"x":22,"y":26}},
                {"id":"h1","shootingPlay":true,"pointsAttempted":2,"scoringPlay":false,"team":{"id":"11"},"coordinate":{"x":40,"y":30}},
                {"id":"f1","shootingPlay":true,"pointsAttempted":1,"scoringPlay":true,"team":{"id":"11"},"coordinate":{"x":25,"y":14}},
                {"id":"n1","shootingPlay":false,"pointsAttempted":2,"scoringPlay":true,"team":{"id":"11"},"coordinate":{"x":25,"y":14}},
                {"id":"o1","shootingPlay":true,"pointsAttempted":2,"scoringPlay":true,"team":{"id":"11"},"coordinate":{"x":60,"y":10}},
                {"id":"o2","shootingPlay":true,"pointsAttempted":2,"scoringPlay":true,"team":{"id":"22"},"coordinate":{"x":25,"y":-10}},
                {"id":"u1","shootingPlay":true,"pointsAttempted":2,"scoringPlay":true,"team":{"id":"99"},"coordinate":{"x":25,"y":10}}
              ]
            }
        """.trimIndent()

        val (home, away) = EspnParser.parseMatchTeamShots(json)
        assertEquals(1, home.size)
        assertEquals(1, away.size)
        assertEquals(25f, home[0].x, 0.001f)
        assertEquals(3.5f, home[0].y, 0.001f)
        assertTrue(home[0].made)
        assertFalse(home[0].threePoint)
        assertEquals(26f, away[0].y, 0.001f)
        assertFalse(away[0].made)
        assertTrue(away[0].threePoint)

        val badTeamJson = """{"header":{"competitions":[{"competitors":[{"homeAway":"home","team":{"id":"11"}}]}]},"plays":[]}"""
        val (bh, ba) = EspnParser.parseMatchTeamShots(badTeamJson)
        assertTrue(bh.isEmpty() && ba.isEmpty())
    }

    @Test
    fun shotSlicesRimBoundaryAndThreeGuardAndFormatting() {
        val pts = listOf(
            ShotPoint(x = 25f, y = 5f, made = true, threePoint = false),
            ShotPoint(x = 25f, y = 5.01f, made = true, threePoint = false),
            ShotPoint(x = 25f, y = 5f, made = false, threePoint = true),
            ShotPoint(x = 30f, y = 0f, made = true, threePoint = false),
        )
        val (all, three, rim) = ShotChartMath.matchShotSlices(pts)
        assertEquals(Pair(3, 4), all)
        assertEquals(Pair(0, 1), three)
        assertEquals(Pair(2, 2), rim)
        assertEquals("3/4 · 75.0%", ShotChartMath.formatShotSlice(all))
        assertEquals("0/1 · 0.0%", ShotChartMath.formatShotSlice(three))
        assertEquals("2/2 · 100.0%", ShotChartMath.formatShotSlice(rim))
        assertEquals("0/0 · —", ShotChartMath.formatShotSlice(Pair(0, 0)))

        val scSrc = File("app/src/main/java/com/yiyu/app/data/ShotChartMath.kt").let { f ->
            if (f.isFile) f.readText(Charsets.UTF_8) else File("src/main/java/com/yiyu/app/data/ShotChartMath.kt").readText(Charsets.UTF_8)
        }
        assertFalse(scSrc.contains("import android."))
        assertFalse(scSrc.contains("import androidx."))
    }

    private fun matchOf(id: String, status: MatchStatus): MatchItem = MatchItem(
        matchId = id,
        businessType = "",
        sport = SportKind.BASKETBALL,
        status = status,
        statusDesc = "",
        startTimeMs = 1000L,
        dayTime = "2026-12-28",
        leagueIntro = "NBA常规赛",
        leagueName = "NBA",
        home = MatchTeam("湖人", null, null, "h1"),
        away = MatchTeam("勇士", null, null, "a1"),
        winnerMemberId = null,
    )

    @Test
    fun filterFinishedMatchesKeepsNonFinishedAndSettingsStoreWired() {
        val list = listOf(
            matchOf("1", MatchStatus.FINISHED),
            matchOf("2", MatchStatus.LIVE),
            matchOf("3", MatchStatus.NOT_STARTED),
            matchOf("4", MatchStatus.CANCELED),
        )
        val hidden = MatchFilterLogic.filterFinishedMatches(list, true)
        assertEquals(listOf("2", "3", "4"), hidden.map { it.matchId })
        val all = MatchFilterLogic.filterFinishedMatches(list, false)
        assertEquals(list.map { it.matchId }, all.map { it.matchId })

        val storeFile = listOf(
            File("src/main/java/com/yiyu/app/data/SettingsStore.kt"),
            File("app/src/main/java/com/yiyu/app/data/SettingsStore.kt"),
        ).first { it.isFile }
        val src = storeFile.readText(Charsets.UTF_8)
        assertTrue(src.contains("val hideFinishedMatches: Boolean = false"))
        assertTrue(src.contains("hideFinishedMatches = prefs.getBoolean(\"hideFinishedMatches\", false)"))
        assertTrue(src.contains(".putBoolean(\"hideFinishedMatches\", next.hideFinishedMatches)"))
        assertTrue(src.contains("fun setHideFinishedMatches(enabled: Boolean)"))
        assertNotNull(hidden)
    }
}
