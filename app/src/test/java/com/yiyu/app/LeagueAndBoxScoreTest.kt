package com.yiyu.app

import com.yiyu.app.data.MatchFilterLogic
import com.yiyu.app.data.SummaryCacheCodec
import com.yiyu.app.data.parser.EspnParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LeagueAndBoxScoreTest {

    private fun fixture(name: String): String =
        javaClass.classLoader!!.getResourceAsStream("fixtures/$name")!!
            .bufferedReader(Charsets.UTF_8).readText()

    @Test
    fun `nba boxscore players parse home first with aligned columns and totals`() {
        val s = EspnParser.parseSummary(
            fixture("espn_summary_boxscore_nba.json"),
            "401910171",
            "basketball/nba",
            matchCompleted = true,
        )!!
        assertEquals(2, s.playerBoxes.size)
        val home = s.playerBoxes[0]
        val away = s.playerBoxes[1]
        assertEquals("home", home.homeAway)
        assertEquals("away", away.homeAway)
        assertEquals("勇士", home.teamName)
        assertEquals("独行侠", away.teamName)
        assertTrue(home.columns.containsAll(listOf("MIN", "PTS", "REB", "AST", "FG", "3PT", "TO", "STL", "BLK")))

        val ptsIdx = home.columns.indexOf("PTS")
        assertEquals("118", home.totals[ptsIdx])
        assertEquals("128", away.totals[ptsIdx])
        assertTrue(home.players.take(5).all { it.starter && !it.didNotPlay })
        assertTrue(home.players.dropWhile { !it.didNotPlay }.all { it.didNotPlay })
        for (box in s.playerBoxes) {
            for (p in box.players) {
                assertEquals(box.columns.size, p.stats.size)
                assertTrue(p.name.isNotBlank())
                if (!p.didNotPlay) {
                    assertTrue(p.stats[box.columns.indexOf("PTS")].toIntOrNull() != null)
                }
            }
            val activeSum = box.players.filter { !it.didNotPlay }
                .sumOf { it.stats[ptsIdx].toIntOrNull() ?: 0 }
            assertEquals(box.totals[ptsIdx].toInt(), activeSum)
        }

        val restored = SummaryCacheCodec.fromJson(SummaryCacheCodec.toJson(s))!!
        assertEquals(s.playerBoxes, restored.playerBoxes)
        assertEquals(s.points.size, restored.points.size)
        val defIdx = com.yiyu.app.data.WinProbMath.defaultReplayIndex(s.points)
        assertEquals(s.points.lastIndex, defIdx)
        assertEquals(118, s.points[defIdx].homeScore)
        assertEquals(128, s.points[defIdx].awayScore)
    }

    @Test
    fun `nba full standings parse 30 teams ordered by conference rank with win pct and games back`() {
        val rows = EspnParser.parseLeagueStandings(fixture("espn_standings_nba_full.json"), "basketball/nba")
        assertEquals(30, rows.size)
        val east = rows.filter { it.groupLabel == "东部" }
        val west = rows.filter { it.groupLabel == "西部" }
        assertEquals(15, east.size)
        assertEquals(15, west.size)
        assertEquals((1..15).toList(), east.map { it.rank })
        assertEquals((1..15).toList(), west.map { it.rank })
        assertEquals("-", east.first().gamesBack)
        assertEquals("-", west.first().gamesBack)
        assertEquals(80.6, west.first().winPct!!, 0.05)
        assertTrue(east.all { it.wins + it.losses > 0 })
        assertTrue(rows.all { it.logoUrl != null && it.logoUrl.startsWith("https://") })
        assertTrue(rows.all { r -> r.nameCn.any { ch -> ch.code in 0x4E00..0x9FFF } })

        val map = EspnParser.parseStandings(fixture("espn_standings_nba_full.json"))
        assertEquals(30, map.size)
        val westLeader = west.first()
        assertEquals(80.6, map[westLeader.teamKey]!!.winPct!!, 0.05)
    }

    @Test
    fun `nba old standings fixture without winPercent still parses wins losses and rank`() {
        val map = EspnParser.parseStandings(fixture("espn_standings_nba.json"))
        assertEquals(30, map.size)
        assertTrue(map.values.all { it.wins != null && it.losses != null && it.rank != null })
    }

    @Test
    fun `epl standings parse all 20 teams with points goal diff and chinese fallback names`() {
        val rows = EspnParser.parseLeagueStandings(fixture("espn_standings_epl.json"), "soccer/eng.1")
        assertEquals(20, rows.size)
        assertEquals((1..20).toList(), rows.map { it.rank })
        val leader = rows.first()
        assertEquals("阿森纳", leader.nameCn)
        assertEquals(11, leader.wins)
        assertEquals(4, leader.draws)
        assertEquals(1, leader.losses)
        assertEquals(16, leader.played)
        assertEquals(37, leader.points)
        assertEquals(14, leader.goalDiff)
        assertTrue(rows.any { it.nameCn == "赫尔城" })
        assertTrue(rows.any { it.nameCn == "考文垂" })
        assertTrue(rows.all { it.logoUrl != null && it.logoUrl.startsWith("https://a.espncdn.com/") })
        assertTrue(rows.all { it.nameCn.any { ch -> ch.code in 0x4E00..0x9FFF } })
    }

    @Test
    fun `athlete season stats map names totals and chinese team with sorted pts and reb`() {
        val pts = EspnParser.parseAthleteSeasonStats(fixture("espn_athlete_stats_pts.json"))
        assertEquals(20, pts.size)
        val first = pts.first()
        assertEquals("Luka Doncic", first.name)
        assertEquals("36.5", first.stats["avgPoints"])
        assertEquals("湖人", first.teamNameCn)
        assertNotNull(first.headshotUrl)
        assertTrue(first.teamLogoUrl!!.startsWith("https://"))
        assertTrue(first.stats.containsKey("avgRebounds"))
        assertTrue(first.stats.containsKey("avgAssists"))
        assertTrue(pts.all { it.teamKey != null && it.teamKey.startsWith("nba:") })

        val reb = EspnParser.parseAthleteSeasonStats(fixture("espn_athlete_stats_reb.json"))
        assertEquals(25, reb.size)
        val vals = reb.map { it.stats["avgRebounds"]!!.toDouble() }
        assertEquals(13.4, vals.first(), 0.001)
        assertTrue(vals.zipWithNext().all { (a, b) -> a >= b })
    }

    @Test
    fun `teamStats parse by homeAway whitelist order and survive codec roundtrip with nameCn`() {
        val s = EspnParser.parseSummary(
            fixture("espn_summary_boxscore_nba.json"),
            "401910171",
            "basketball/nba",
            matchCompleted = true,
        )!!
        assertEquals(9, s.teamStats.size)
        assertEquals(
            listOf("投篮命中率", "三分命中率", "罚球命中率", "内线得分", "快攻得分", "总篮板", "助攻", "抢断", "盖帽"),
            s.teamStats.map { it.label },
        )

        val rawTeams = org.json.JSONObject(fixture("espn_summary_boxscore_nba.json"))
            .getJSONObject("boxscore").getJSONArray("teams")
        val maps = HashMap<String, Pair<String, Map<String, String>>>()
        for (i in 0 until rawTeams.length()) {
            val t = rawTeams.getJSONObject(i)
            val side = t.getString("homeAway")
            val teamId = t.getJSONObject("team").getString("id")
            val arr = t.getJSONArray("statistics")
            val m = HashMap<String, String>()
            for (j in 0 until arr.length()) {
                val o = arr.getJSONObject(j)
                m[o.getString("name")] = o.getString("displayValue")
            }
            maps[side] = teamId to m
        }
        assertEquals("away", rawTeams.getJSONObject(0).getString("homeAway"))
        assertEquals(maps["home"]!!.first, s.playerBoxes.first { it.homeAway == "home" }.teamEspnId)
        assertEquals(maps["away"]!!.first, s.playerBoxes.first { it.homeAway == "away" }.teamEspnId)

        val pctKeys = setOf("fieldGoalPct", "threePointFieldGoalPct", "freeThrowPct")
        for (item in s.teamStats) {
            val hv = maps["home"]!!.second[item.key]!!
            val av = maps["away"]!!.second[item.key]!!
            assertEquals(hv.removeSuffix("%").toDouble(), item.homeVal, 0.0001)
            assertEquals(av.removeSuffix("%").toDouble(), item.awayVal, 0.0001)
            if (item.key in pctKeys) {
                assertEquals("${hv.removeSuffix("%")}%", item.homeText)
                assertEquals("${av.removeSuffix("%")}%", item.awayText)
            } else {
                assertEquals(hv, item.homeText)
                assertEquals(av, item.awayText)
            }
        }
        val fg = s.teamStats.first { it.key == "fieldGoalPct" }
        assertEquals("45%", fg.homeText)
        assertEquals("54%", fg.awayText)
        assertEquals(45.0, fg.homeVal, 0.001)
        assertEquals(54.0, fg.awayVal, 0.001)

        val withCn = s.copy(
            playerBoxes = s.playerBoxes.mapIndexed { bi, b ->
                b.copy(players = b.players.mapIndexed { pi, p -> if (bi == 0 && pi == 0) p.copy(nameCn = "卢卡·东契奇") else p })
            }
        )
        val restored = SummaryCacheCodec.fromJson(SummaryCacheCodec.toJson(withCn))!!
        assertEquals(withCn.teamStats, restored.teamStats)
        assertEquals("卢卡·东契奇", restored.playerBoxes[0].players[0].nameCn)
        assertNull(restored.playerBoxes[0].players.getOrNull(1)?.nameCn)
        assertEquals(withCn.playerBoxes, restored.playerBoxes)
    }

    @Test
    fun `athlete blocks fixture and sort whitelist and streak labels`() {
        assertTrue(com.yiyu.app.data.AppRepository.ALLOWED_ATHLETE_SORTS.contains("defensive.avgBlocks"))
        assertTrue(
            com.yiyu.app.data.AppRepository.ALLOWED_ATHLETE_SORTS.all {
                it.startsWith("offensive.") || it.startsWith("general.") || it.startsWith("defensive.")
            },
        )

        val blk = EspnParser.parseAthleteSeasonStats(fixture("espn_athlete_stats_blk.json"))
        assertEquals(20, blk.size)
        val vals = blk.map { it.stats["avgBlocks"]!!.toDouble() }
        assertEquals("Victor Wembanyama", blk.first().name)
        assertEquals(3.8, vals.first(), 0.001)
        assertTrue(vals.zipWithNext().all { (a, b) -> a >= b })

        assertEquals("2连胜", com.yiyu.app.data.EspnMatchMapping.streakLabelOf("W2"))
        assertEquals("8连败", com.yiyu.app.data.EspnMatchMapping.streakLabelOf("L8"))
        assertEquals("5连胜", com.yiyu.app.data.EspnMatchMapping.streakLabelOf(" w5 "))
        assertEquals("1连败", com.yiyu.app.data.EspnMatchMapping.streakLabelOf("l1"))
        assertEquals("3连胜", com.yiyu.app.data.EspnMatchMapping.streakLabelOf("3"))
        assertEquals("4连败", com.yiyu.app.data.EspnMatchMapping.streakLabelOf("-4"))
        assertNull(com.yiyu.app.data.EspnMatchMapping.streakLabelOf("0"))
        assertNull(com.yiyu.app.data.EspnMatchMapping.streakLabelOf("W0"))
        assertNull(com.yiyu.app.data.EspnMatchMapping.streakLabelOf(""))
        assertNull(com.yiyu.app.data.EspnMatchMapping.streakLabelOf(null))
    }

    @Test
    fun `dateStripAround spans wide range across month boundary and marks real today`() {
        val strip = MatchFilterLogic.dateStripAround("2026-12-24", radiusDays = 14, todayStr = "2026-12-24")
        assertEquals(29, strip.size)
        assertEquals("2026-12-10", strip.first().dateStr)
        assertEquals("2027-01-07", strip.last().dateStr)
        assertEquals(14, strip.indexOfFirst { it.isToday })
        assertEquals("今天", strip.first { it.isToday }.dowLabel)
        val dates = strip.map { it.dateStr }
        assertEquals(29, dates.distinct().size)
        assertFalse(dates.zipWithNext().any { (a, b) -> a >= b })
        val dec31 = strip.first { it.dateStr == "2026-12-31" }
        assertTrue(dec31.dayNum == 31)
        assertEquals(1, strip[strip.indexOf(dec31) + 1].dayNum)
        assertEquals("2027-01-01", strip[strip.indexOf(dec31) + 1].dateStr)
    }
}
