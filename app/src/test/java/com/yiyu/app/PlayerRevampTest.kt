package com.yiyu.app

import com.yiyu.app.data.NbaDetailCacheCodec
import com.yiyu.app.data.NbaPlayerCareerSeason
import com.yiyu.app.data.NbaPlayerDetail
import com.yiyu.app.data.NbaPlayerGameLogItem
import com.yiyu.app.data.NbaPlayerProfile
import com.yiyu.app.data.NbaPlayerSeasonAverages
import com.yiyu.app.data.LocalTeamLogos
import com.yiyu.app.data.ShotChartMath
import com.yiyu.app.data.ShotPoint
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
import kotlin.math.abs
import kotlin.math.hypot

class PlayerRevampTest {

    private fun baseAthleteJson(dob: String?, place: String?, draft: String?, exp: String? = null): String {
        val a = JSONObject().put("id", "77").put("displayName", "Test Player")
        if (dob != null) a.put("displayDOB", dob)
        if (place != null) a.put("displayBirthPlace", place)
        if (draft != null) a.put("displayDraft", draft)
        if (exp != null) a.put("displayExperience", exp)
        a.put("age", 27)
        a.put("injuries", JSONArray().put(JSONObject().put("status", "Out")))
        a.put("team", JSONObject().put("id", "13").put("logos", JSONArray()
            .put(JSONObject().put("href", "https://a.espncdn.com/dark.png").put("rel", JSONArray().put("dark")))
            .put(JSONObject().put("href", "https://a.espncdn.com/i/teamlogos/nba/500/lal.png").put("rel", JSONArray().put("full").put("default")))))
        return JSONObject().put("athlete", a).toString()
    }

    @Test
    fun birthDateCountryDraftExperienceParsing() {
        val p1 = EspnParser.parseNbaPlayerProfile(baseAthleteJson("28/2/1999", "Ljubljana, Slovenia", "2018: Rd 1, Pk 3 (ATL)", "9th Season"))!!
        assertEquals("1999-02-28", p1.birthDate)
        assertEquals("斯洛文尼亚", p1.countryLabel)
        assertEquals(2018, p1.draftYear)
        assertEquals(1, p1.draftRound)
        assertEquals(3, p1.draftPick)
        assertEquals(9, p1.experienceYears)
        assertEquals(27, p1.age)
        assertEquals("https://a.espncdn.com/i/teamlogos/nba/500/lal.png", p1.teamLogoUrl)
        assertEquals("Out", p1.injuryStatus)

        val p2 = EspnParser.parseNbaPlayerProfile(baseAthleteJson("29/5/1998", "Newark, AR", null))!!
        assertEquals("1998-05-29", p2.birthDate)
        assertEquals("美国", p2.countryLabel)
        assertEquals(0, p2.draftYear)

        val p3 = EspnParser.parseNbaPlayerProfile(baseAthleteJson("26/7/2001", "Newnan, GA", null))!!
        assertEquals("2001-07-26", p3.birthDate)
        assertEquals("美国", p3.countryLabel)

        assertEquals("", EspnParser.parseNbaPlayerProfile(baseAthleteJson("31/2/2000", null, null))!!.birthDate)
        assertEquals("", EspnParser.parseNbaPlayerProfile(baseAthleteJson("30/2/1999", null, null))!!.birthDate)
        assertEquals("", EspnParser.parseNbaPlayerProfile(baseAthleteJson("12/13/1999", null, null))!!.birthDate)

        assertEquals("FooLand", EspnParser.parseNbaPlayerProfile(baseAthleteJson("1/1/2000", "FooLand", null))!!.countryLabel)
        assertEquals("格鲁吉亚", EspnParser.parseNbaPlayerProfile(baseAthleteJson("1/1/2000", "Tbilisi, Georgia", null))!!.countryLabel)
        assertEquals("美国", EspnParser.parseNbaPlayerProfile(baseAthleteJson("1/1/2000", "Atlanta, DC", null))!!.countryLabel)
    }

    private fun avgItem(year: Int, label: String, teamId: String?, slug: String?, pts: String, names: List<String>): JSONObject {
        val stats = JSONArray()
        val vals = mapOf(
            "gamesPlayed" to "20", "avgPoints" to pts, "avgRebounds" to "8.0", "avgAssists" to "7.0",
            "avgSteals" to "1.2", "avgBlocks" to "0.5", "fieldGoalPct" to "45.7", "threePointFieldGoalPct" to "36.1",
            "freeThrowPct" to "85.3", "avgMinutes" to "34.0",
        )
        for (n in names) stats.put(vals[n] ?: "0")
        val o = JSONObject()
            .put("season", JSONObject().put("year", year).put("displayName", label))
            .put("stats", stats)
        if (teamId != null) o.put("teamId", teamId)
        if (slug != null) o.put("teamSlug", slug)
        return o
    }

    @Test
    fun careerTotalsPreferenceAndSort() {
        val names = listOf(
            "gamesPlayed", "avgPoints", "avgRebounds", "avgAssists", "avgSteals",
            "avgBlocks", "fieldGoalPct", "threePointFieldGoalPct", "freeThrowPct", "avgMinutes",
        )
        val stats = JSONArray()
            .put(avgItem(2024, "2023-24", "6", "dallas-mavericks", "33.9", names))
            .put(avgItem(2025, "2024-25", "6", "dallas-mavericks", "28.1", names))
            .put(avgItem(2025, "2024-25", "13", "los-angeles-lakers", "29.0", names))
            .put(avgItem(2025, "2024-25", null, "2024-25 Totals", "28.2", names))
        val json = JSONObject().put("categories", JSONArray().put(
            JSONObject().put("name", "averages").put("names", JSONArray(names)).put("statistics", stats)
        )).toString()

        val av = EspnParser.parseNbaPlayerSeasonAverages(json)
        assertEquals("2024-25", av.seasonLabel)
        assertEquals("28.2", av.stats["avgPoints"])

        val career = EspnParser.parseNbaPlayerCareerSeasons(json)
        assertEquals(2, career.size)
        assertEquals(2025, career[0].seasonYear)
        assertTrue(career[0].isTotal)
        assertEquals("", career[0].teamEspnId)
        assertEquals("28.2", career[0].stats["avgPoints"])
        assertEquals(10, career[0].stats.size)
        assertEquals(2024, career[1].seasonYear)
        assertFalse(career[1].isTotal)
        assertEquals("6", career[1].teamEspnId)
        assertEquals("独行侠", career[1].teamNameCn)

        val noTotals = JSONObject().put("categories", JSONArray().put(
            JSONObject().put("name", "averages").put("names", JSONArray(names)).put("statistics",
                JSONArray()
                    .put(avgItem(2025, "2024-25", "6", "dallas-mavericks", "28.1", names))
                    .put(avgItem(2025, "2024-25", "13", "los-angeles-lakers", "29.0", names)))
        )).toString()
        assertEquals("28.1", EspnParser.parseNbaPlayerSeasonAverages(noTotals).stats["avgPoints"])
        val c2 = EspnParser.parseNbaPlayerCareerSeasons(noTotals)
        assertEquals(1, c2.size)
        assertFalse(c2[0].isTotal)
        assertEquals("独行侠", c2[0].teamNameCn)
    }

    @Test
    fun playerSeasonRanksAndGameLogStlFields() {
        val names = listOf("MIN", "FG", "REB", "AST", "STL", "PTS")
        val ev = JSONObject()
            .put("eventId", "501")
            .put("stats", JSONArray().put("30").put("10-20").put("5").put("8").put("3").put("25"))
        val meta = JSONObject()
            .put("gameDate", "2026-12-24T03:00:00.000+00:00")
            .put("atVs", "vs")
            .put("gameResult", "L")
            .put("score", "132-110")
            .put("homeTeamId", "13").put("awayTeamId", "7")
            .put("homeTeamScore", "110").put("awayTeamScore", "132")
            .put("opponent", JSONObject().put("displayName", "Denver Nuggets").put("abbreviation", "DEN"))
            .put("team", JSONObject().put("id", "13"))
        val root = JSONObject()
            .put("labels", JSONArray(names))
            .put("seasonTypes", JSONArray().put(JSONObject().put("displayName", "Regular Season").put("categories", JSONArray().put(
                JSONObject().put("type", "event").put("events", JSONArray().put(ev))
            ))))
            .put("events", JSONObject().put("501", meta))
            .toString()
        val games = EspnParser.parseNbaPlayerGameLog(root)
        assertEquals(1, games.size)
        val g = games[0]
        assertEquals(3, g.stl)
        assertEquals("13", g.homeTeamId)
        assertEquals("7", g.awayTeamId)
        assertEquals(110, g.homeScoreInt)
        assertEquals(132, g.awayScoreInt)
        assertEquals("13", g.teamEspnId)
        assertEquals("掘金", g.opponentNameCn)

        val rArr = JSONArray()
            .put(JSONObject().put("name", "avgPoints").put("rank", 1))
            .put(JSONObject().put("name", "avgRebounds").put("rank", 50))
            .put(JSONObject().put("name", "avgAssists").put("rank", 6))
            .put(JSONObject().put("name", "fieldGoalPct").put("rank", 73))
            .put(JSONObject().put("name", "avgSteals").put("rank", 12))
        val rankJson = JSONObject().put("athlete", JSONObject().put("statsSummary", JSONObject().put("statistics", rArr))).toString()
        val ranks = EspnParser.parseNbaPlayerAveragesRanks(rankJson)
        assertEquals(mapOf("avgPoints" to 1, "avgRebounds" to 50, "avgAssists" to 6, "fieldGoalPct" to 73), ranks)
    }

    private fun shotPlay(id: String, shooter: String, pa: Int, made: Boolean, x: String, y: String, shooting: Boolean = true, assist: String? = null): JSONObject {
        val parts = JSONArray().put(JSONObject().put("athlete", JSONObject().put("id", shooter)))
        if (assist != null) parts.put(JSONObject().put("athlete", JSONObject().put("id", assist)))
        return JSONObject()
            .put("id", id)
            .put("shootingPlay", shooting)
            .put("scoringPlay", made)
            .put("pointsAttempted", pa)
            .put("participants", parts)
            .put("coordinate", JSONObject().put("x", x).put("y", y))
    }

    @Test
    fun shotSummaryFilterReconcileAndDedup() {
        val plays = JSONArray()
            .put(shotPlay("s1", "77", 2, true, "25", "2", assist = "99")) // ① self shooter idx0 with assist idx1 -> included
            .put(shotPlay("s2", "99", 2, true, "24", "3", assist = "77")) // ② self only idx1 assist -> excluded
            .put(shotPlay("s3", "77", 1, false, "-214748340", "-214748365")) // ③ free throw sentinel -> excluded
            .put(shotPlay("s4", "77", 0, false, "25", "5", shooting = false)) // ④ rebound non-shot -> excluded
            .put(shotPlay("s5", "77", 3, false, "25", "55")) // ⑤ heave y>47 -> excluded
            .put(shotPlay("s6", "77", 2, true, "30", "-2")) // ⑥ baseline fadeaway -> included
            .put(shotPlay("s1", "77", 2, true, "25", "2")) // duplicate id s1 -> dedup
            .put(shotPlay("s7", "77", 3, false, "NaN", "12")) // non-finite -> excluded
        val root = JSONObject().put("header", JSONObject().put("id", "401")).put("plays", plays).toString()
        val shots = EspnParser.parsePlayerShotsFromSummary(root, "77")
        assertEquals(2, shots.size)
        assertEquals(2, shots.count { it.made })
        assertFalse(shots.any { it.threePoint })

        val rec = JSONArray()
        // 8 3PA with 4 made
        for (i in 0 until 8) rec.put(shotPlay("t$i", "77", 3, i < 4, "25", "26"))
        // 7 2PA with 3 made -> total 15 attempts, 7 made
        for (i in 0 until 7) rec.put(shotPlay("u$i", "77", 2, i < 3, "25", "8"))
        val recShots = EspnParser.parsePlayerShotsFromSummary(JSONObject().put("id", "402").put("plays", rec).toString(), "77")
        assertEquals(15, recShots.size)
        assertEquals(7, recShots.count { it.made })
        assertEquals(8, recShots.count { it.threePoint })
        assertEquals(4, recShots.count { it.threePoint && it.made })
        assertTrue(EspnParser.parsePlayerShotsFromSummary("""{"plays":[]}""", "77").isEmpty())
    }

    private fun insidePoly(x: Double, y: Double, poly: List<Pair<Float, Float>>): Boolean {
        var inside = false
        var j = poly.size - 1
        for (i in poly.indices) {
            val xi = poly[i].first.toDouble()
            val yi = poly[i].second.toDouble()
            val xj = poly[j].first.toDouble()
            val yj = poly[j].second.toDouble()
            if (((yi > y) != (yj > y)) && (x < (xj - xi) * (y - yi) / (yj - yi) + xi)) {
                inside = !inside
            }
            j = i
        }
        return inside
    }

    @Test
    fun shotChartPolygonsMatchZoneOfOnCourtGrid() {
        val shapes = ShotChartMath.ZONE_SHAPES
        assertEquals(13, shapes.size)
        assertEquals((0..12).toSet(), shapes.map { it.first }.toSet())

        var checked = 0
        var x = 0.375
        while (x <= 49.625) {
            var y = -4.125
            while (y <= 36.125) {
                val r = hypot(x - 25.0, y)
                val d = ShotChartMath.degOf(x, y)
                val nearR1 = abs(r - ShotChartMath.R1) < 0.35
                val nearR3 = abs(r - ShotChartMath.rThree(d)) < 0.35
                val nearAngle = ShotChartMath.A7.any { a -> abs(((d - a + 540.0) % 360.0) - 180.0) > 180.0 - 0.8 } ||
                    listOf(68.0, 112.0, ShotChartMath.THREE_C_LEFT, ShotChartMath.THREE_C_RIGHT).any { b -> abs(((d - b + 540.0) % 360.0) - 180.0) > 180.0 - 0.8 }
                if (!nearR1 && !nearR3 && !nearAngle && x > 0.3 && x < 49.7 && y > -4.2 && y < 36.2) {
                    checked++
                    val hits = shapes.filter { (_, poly) -> insidePoly(x, y, poly) }.map { it.first }
                    assertEquals("mismatch at ($x,$y) zoneOf=${ShotChartMath.zoneOf(x, y)} hits=$hits", 1, hits.size)
                    assertEquals(ShotChartMath.zoneOf(x, y), hits[0])
                }
                y += 0.75
            }
            x += 0.75
        }
        assertTrue("checked grid points >=2000 expected, got $checked", checked >= 2000)
        println("ShotChart grid checked non-boundary points = $checked")

        val polyByZone = shapes.associate { it.first to it.second }
        for (z in ShotChartMath.ZONE_IDS) {
            val lp = ShotChartMath.labelPointForZone(z)
            assertTrue("label $z inside own polygon", insidePoly(lp.first.toDouble(), lp.second.toDouble(), polyByZone[z]!!))
        }

        val tp = ShotChartMath.threePointLinePath()
        assertTrue(tp.size > 50)
        assertEquals(3f, tp.first().first, 0.01f)
        assertEquals(-4.5f, tp.first().second, 0.01f)
        assertEquals(47f, tp.last().first, 0.01f)
        assertTrue(tp.maxOf { it.second } > 23.6f)
        assertTrue(tp.map { it.second }.toSet().size > 40)

        val dec = ShotChartMath.arcTr(90.0, -20.0, { ShotChartMath.R3 })
        assertEquals(90.0, dec.first().first, 1e-6)
        assertEquals(-20.0, dec.last().first, 1e-6)
        assertTrue(dec.zipWithNext().all { (a, b) -> a.first > b.first })

        assertEquals("#FF782D", ShotChartMath.zoneColorHex(1, 52.0, 3))
        assertEquals("#FFD600", ShotChartMath.zoneColorHex(1, 51.99, 3))
        assertEquals("#FFD600", ShotChartMath.zoneColorHex(1, 40.0, 3))
        assertEquals("#46B6F5", ShotChartMath.zoneColorHex(1, 39.99, 3))
        assertEquals("#FF782D", ShotChartMath.zoneColorHex(9, 36.0, 5))
        assertEquals("#FFD600", ShotChartMath.zoneColorHex(9, 35.99, 5))
        assertEquals("#FFD600", ShotChartMath.zoneColorHex(9, 29.0, 5))
        assertEquals("#46B6F5", ShotChartMath.zoneColorHex(9, 28.99, 5))
        assertNull(ShotChartMath.zoneColorHex(0, 0.0, 0))
    }

    @Test
    fun playerGameRouteAndCodecsRoundTrip() {
        val p = NbaPlayerProfile(teamEspnId = "13", teamNameCn = "湖人", teamLogoUrl = "https://logo/lal.png")
        val homeG = NbaPlayerGameLogItem(
            eventId = "e1", gameDateMs = 12345L, isHome = true, opponentNameCn = "掘金", opponentAbbr = "DEN",
            ownScore = 110, oppScore = 99, homeTeamId = "13", awayTeamId = "7", homeScoreInt = 110, awayScoreInt = 99,
        )
        val r1 = playerGameLogToMatchRoute(homeG, p)
        assertEquals("湖人", r1.homeName)
        assertEquals("掘金", r1.awayName)
        assertEquals(110, r1.homeScore)
        assertEquals(99, r1.awayScore)
        assertEquals("https://logo/lal.png", r1.homeLogo)
        assertNull(r1.awayLogo)
        assertEquals("e1", r1.eventId)
        assertEquals("FINISHED", r1.status)
        assertEquals("espn_e1", r1.matchId)
        assertTrue(r1.isNba)

        val awayG = homeG.copy(eventId = "e2", isHome = false, homeTeamId = "7", awayTeamId = "13", homeScoreInt = 99, awayScoreInt = 110)
        val r2 = playerGameLogToMatchRoute(awayG, p)
        assertEquals("掘金", r2.homeName)
        assertEquals("湖人", r2.awayName)
        assertEquals(99, r2.homeScore)
        assertEquals(110, r2.awayScore)
        assertNull(r2.homeLogo)
        assertEquals("https://logo/lal.png", r2.awayLogo)

        val fallbackG = homeG.copy(homeTeamId = "", awayTeamId = "", isHome = false)
        val r3 = playerGameLogToMatchRoute(fallbackG, p)
        assertEquals("掘金", r3.homeName)
        assertEquals("湖人", r3.awayName)

        val fullProfile = NbaPlayerProfile(
            athleteId = "77", nameEn = "Luka Doncic", jersey = "77", position = "Guard", heightText = "203cm", weightText = "104kg",
            teamEspnId = "13", teamNameCn = "湖人", headshotUrl = "https://head", age = 27, experienceYears = 9,
            birthDate = "1999-02-28", countryLabel = "斯洛文尼亚", draftYear = 2018, draftRound = 1, draftPick = 3,
            teamLogoUrl = "https://logo/lal.png", injuryStatus = "Out",
        )
        val detail = NbaPlayerDetail(
            profile = fullProfile,
            averages = NbaPlayerSeasonAverages("2026-27", mapOf("avgPoints" to "36.0")),
            recentGames = listOf(homeG, awayG.copy(homeScoreInt = null, awayScoreInt = null)),
            averagesRanks = mapOf("avgPoints" to 1, "fieldGoalPct" to 73),
            careerSeasons = listOf(
                NbaPlayerCareerSeason("2024-25", 2025, "", "", true, mapOf("avgPoints" to "28.2")),
                NbaPlayerCareerSeason("2023-24", 2024, "6", "独行侠", false, mapOf("avgPoints" to "33.9")),
            ),
        )
        val encoded = NbaDetailCacheCodec.playerDetailToJson(detail)
        val restored = NbaDetailCacheCodec.playerDetailFromJson(encoded)
        assertEquals(detail, restored)
        val low = encoded.lowercase()
        assertFalse(("od" + "ds") in low || ("pick" + "center") in low || ("money" + "line") in low)

        val oldJson = """{"profile":{"athleteId":"9","nameEn":"Old"},"recentGames":[{"eventId":"e0"}]}"""
        val oldRestored = NbaDetailCacheCodec.playerDetailFromJson(oldJson)!!
        assertEquals(0, oldRestored.profile!!.age)
        assertEquals("", oldRestored.profile.birthDate)
        assertEquals(emptyMap<String, Int>(), oldRestored.averagesRanks)
        assertEquals(emptyList<NbaPlayerCareerSeason>(), oldRestored.careerSeasons)
        assertNull(oldRestored.recentGames[0].homeScoreInt)

        assertEquals(emptyList<ShotPoint>(), NbaDetailCacheCodec.shotPointsFromJson(NbaDetailCacheCodec.shotPointsToJson(emptyList())))
        val pts = listOf(ShotPoint(25.5f, 3.25f, true, false), ShotPoint(10.1f, 22.2f, false, true))
        assertEquals(pts, NbaDetailCacheCodec.shotPointsFromJson(NbaDetailCacheCodec.shotPointsToJson(pts)))
    }

    @Test
    fun coreRanksIncludeThreeAndFreeThrowPct() {
        val coreJson = JSONObject()
            .put("splits", JSONObject().put("categories", JSONArray().put(
                JSONObject().put("stats", JSONArray()
                    .put(JSONObject().put("name", "avgPoints").put("rank", 4))
                    .put(JSONObject().put("name", "threePointFieldGoalPct").put("rank", 107))
                    .put(JSONObject().put("name", "freeThrowPct").put("rank", 83))
                    .put(JSONObject().put("name", "fieldGoalPct").put("rank", 0))
                    .put(JSONObject().put("name", "fouls").put("rank", 189)))
            ))).toString()
        val ranks = EspnParser.parseNbaPlayerCoreRanks(coreJson)
        assertEquals(3, ranks.size)
        assertEquals(107, ranks["threePointFieldGoalPct"])
        assertEquals(83, ranks["freeThrowPct"])
        assertEquals(4, ranks["avgPoints"])
        assertNull(ranks["fieldGoalPct"])
        assertNull(ranks["fouls"])

        val rt = NbaDetailCacheCodec.ranksFromJson(NbaDetailCacheCodec.ranksToJson(ranks + ("fouls" to 10)))
        assertEquals(ranks, rt)
        assertTrue(EspnParser.parseNbaPlayerCoreRanks("{}").isEmpty())

        val statsJson = JSONObject().put("categories", JSONArray().put(
            JSONObject().put("name", "averages").put("statistics", JSONArray()
                .put(JSONObject().put("season", JSONObject().put("year", 2026)))
                .put(JSONObject().put("season", JSONObject().put("year", 2027))))
        )).toString()
        assertEquals(2027, EspnParser.nbaSeasonYearForStats(statsJson))
    }

    @Test
    fun careerSummaryRowUsesTotalsOncePerSeasonAndExactRatios() {
        val avgNames = listOf(
            "gamesPlayed", "avgPoints", "avgRebounds", "avgAssists", "avgSteals",
            "avgBlocks", "fieldGoalPct", "threePointFieldGoalPct", "freeThrowPct", "avgMinutes",
        )
        val tNames = listOf(
            "points", "totalRebounds", "assists", "steals", "blocks",
            "fieldGoalsMade-fieldGoalsAttempted",
            "threePointFieldGoalsMade-threePointFieldGoalsAttempted",
            "freeThrowsMade-freeThrowsAttempted",
        )
        fun avgRow(year: Int, label: String, tid: String?, slug: String, gp: Int, pts: String, min: String) =
            JSONObject()
                .put("season", JSONObject().put("year", year).put("displayName", label))
                .apply { if (tid != null) put("teamId", tid) }
                .put("teamSlug", slug)
                .put("stats", JSONArray().put(gp.toString()).put(pts).put("5.0").put("4.0").put("1.0").put("0.5").put("50.0").put("38.0").put("85.0").put(min))

        fun totRow(year: Int, slug: String, tid: String?, pts: Int, fgm: Int, fga: Int, tpm: Int, tpa: Int) =
            JSONObject()
                .put("season", JSONObject().put("year", year))
                .apply { if (tid != null) put("teamId", tid) }
                .put("teamSlug", slug)
                .put("stats", JSONArray().put(pts.toString()).put("400").put("200").put("40").put("20")
                    .put("$fgm-$fga").put("$tpm-$tpa").put("100-120"))

        val avgArr = JSONArray()
            .put(avgRow(2024, "2023-24", "6", "dallas-mavericks", 70, "33.9", "36.0"))
            .put(avgRow(2025, "2024-25", "6", "dallas-mavericks", 22, "28.1", "35.0"))
            .put(avgRow(2025, "2024-25", "13", "los-angeles-lakers", 28, "28.2", "34.0"))
            .put(avgRow(2025, "2024-25", null, "2024-25 Totals", 50, "28.2", "34.4"))
        val totArr = JSONArray()
            .put(totRow(2024, "dallas-mavericks", "6", 2370, 800, 1700, 200, 600))
            .put(totRow(2025, "dallas-mavericks", "6", 618, 220, 500, 60, 180))
            .put(totRow(2025, "los-angeles-lakers", "13", 790, 280, 600, 70, 200))
            .put(totRow(2025, "2024-25 Totals", null, 1408, 500, 1100, 130, 380))

        val json = JSONObject().put("categories", JSONArray()
            .put(JSONObject().put("name", "averages").put("names", JSONArray(avgNames)).put("statistics", avgArr))
            .put(JSONObject().put("name", "totals").put("names", JSONArray(tNames)).put("statistics", totArr))
        ).toString()

        val career = EspnParser.parseNbaPlayerCareerSeasons(json)
        assertEquals(3, career.size)
        val summary = career[0]
        assertTrue(summary.isCareer)
        assertTrue(summary.isTotal)
        assertEquals("生涯", summary.seasonLabel)
        assertEquals("120", summary.stats["gamesPlayed"])
        assertEquals(String.format(java.util.Locale.US, "%.1f", (2370.0 + 1408.0) / 120.0), summary.stats["avgPoints"])
        assertEquals(String.format(java.util.Locale.US, "%.1f", 1300.0 * 100.0 / 2800.0), summary.stats["fieldGoalPct"])
        assertEquals(String.format(java.util.Locale.US, "%.1f", 330.0 * 100.0 / 980.0), summary.stats["threePointFieldGoalPct"])
        assertEquals("35.3", summary.stats["avgMinutes"])

        assertFalse(career[1].isCareer)
        assertEquals(2025, career[1].seasonYear)
        assertTrue(career[1].isTotal)
        assertEquals("28.2", career[1].stats["avgPoints"])
        assertEquals(2024, career[2].seasonYear)
        assertFalse(career[2].isTotal)

        val encoded = NbaDetailCacheCodec.playerDetailToJson(NbaPlayerDetail(careerSeasons = career))
        val restored = NbaDetailCacheCodec.playerDetailFromJson(encoded)
        assertNotNull(restored)
        assertEquals(career, restored!!.careerSeasons)
        assertTrue(restored.careerSeasons[0].isCareer)
    }

    @Test
    fun localTeamLogoLookupCoversUrlAndName() {
        assertEquals("nba:LAL", LocalTeamLogos.localKeyFor("https://a.espncdn.com/i/teamlogos/nba/500/lal.png", "湖人"))
        assertEquals("nba:GSW", LocalTeamLogos.localKeyFor("https://a.espncdn.com/i/teamlogos/nba/500/gs.png", "勇士"))
        assertEquals("nba:GSW", LocalTeamLogos.localKeyFor("https://a.espncdn.com/i/teamlogos/nba/500/gs.png", null))
        assertEquals("nba:NYK", LocalTeamLogos.localKeyFor("https://a.espncdn.com/combiner/i?img=/i/teamlogos/nba/500/ny.png&w=500&h=500", "尼克斯"))
        assertEquals("nba:UTA", LocalTeamLogos.localKeyFor("https://a.espncdn.com/i/teamlogos/nba/500/utah.png", "爵士"))
        assertEquals("epl:MCI", LocalTeamLogos.localKeyFor("https://a.espncdn.com/i/teamlogos/soccer/500/382.png", "曼城"))
        assertEquals("epl:MUN", LocalTeamLogos.localKeyFor(null, "曼联"))
        assertEquals("nba:BOS", LocalTeamLogos.localKeyFor(null, "凯尔特人"))
        assertNull(LocalTeamLogos.localKeyFor("https://a.espncdn.com/i/teamlogos/nba/500/xyz.png", null))
        assertNull(LocalTeamLogos.localKeyFor(null, "未知球队"))
    }

    @Test
    fun thirteenZonesSeparateCornersFromWings() {
        assertEquals(8, ShotChartMath.zoneOf(1.5, 0.0))
        assertEquals(9, ShotChartMath.zoneOf(7.2, 22.5))
        assertEquals(10, ShotChartMath.zoneOf(25.0, 28.0))
        assertEquals(11, ShotChartMath.zoneOf(42.8, 22.5))
        assertEquals(12, ShotChartMath.zoneOf(48.5, 0.0))
        assertEquals(0, ShotChartMath.zoneOf(25.0, 5.0))
        for (z in ShotChartMath.ZONE_IDS) {
            val lp = ShotChartMath.labelPointForZone(z)
            assertEquals("label zoneOf mismatch for $z", z, ShotChartMath.zoneOf(lp.first, lp.second))
        }
        assertEquals("#FF782D", ShotChartMath.zoneColorHex(8, 36.0, 10))
        assertEquals("#FFD600", ShotChartMath.zoneColorHex(12, 29.0, 10))
        assertEquals("#46B6F5", ShotChartMath.zoneColorHex(11, 28.99, 10))
        assertEquals("#FFD600", ShotChartMath.zoneColorHex(1, 45.0, 10))
    }

    @Test
    fun gameLogOvertimeScoreFallbackWorks() {
        val labels = listOf("MIN", "FG", "REB", "AST", "STL", "PTS")
        fun build(atVs: String, gr: String, score: String, hts: String?, ats: String?): String {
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
            val ev = JSONObject().put("eventId", "901").put("stats", JSONArray().put("40").put("10-20").put("8").put("6").put("1").put("30"))
            return JSONObject()
                .put("labels", JSONArray(labels))
                .put("events", JSONObject().put("901", meta))
                .put("seasonTypes", JSONArray().put(JSONObject().put("displayName", "Regular Season").put("categories", JSONArray().put(
                    JSONObject().put("type", "event").put("events", JSONArray().put(ev))
                )))).toString()
        }
        val homeOt = EspnParser.parseNbaPlayerGameLog(build("vs", "W", "107-104 OT", "107", "104")).first()
        assertEquals(107, homeOt.ownScore)
        assertEquals(104, homeOt.oppScore)
        assertEquals("107-104", homeOt.scoreText)
        assertEquals("胜", homeOt.resultTag)
        assertEquals(107, homeOt.homeScoreInt)
        assertEquals(104, homeOt.awayScoreInt)

        val awayOt = EspnParser.parseNbaPlayerGameLog(build("@", "L", "119-121 OT", "121", "119")).first()
        assertEquals(119, awayOt.ownScore)
        assertEquals(121, awayOt.oppScore)
        assertEquals("负", awayOt.resultTag)

        val regexFallback = EspnParser.parseNbaPlayerGameLog(build("vs", "W", "107-104 OT", null, null)).first()
        assertEquals(107, regexFallback.ownScore)
        assertEquals(104, regexFallback.oppScore)
        assertNull(regexFallback.homeScoreInt)
    }
}
