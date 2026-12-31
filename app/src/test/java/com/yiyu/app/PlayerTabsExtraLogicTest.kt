package com.yiyu.app

import com.yiyu.app.data.PlayerTeamExtraLogic
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerTabsExtraLogicTest {

    private fun quotaObj(name: String, cn: String, quota: String, rank: Int? = null): JSONObject =
        JSONObject()
            .put("name", name)
            .put("cnName", cn)
            .put("quota", quota)
            .put("rank", rank ?: JSONObject.NULL)

    private fun quotaArray(items: List<JSONObject>): JSONArray {
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        return arr
    }

    private fun buildSeasonStatsJson(): String {
        val preBasic = listOf(quotaObj("ptsAvg", "得分", "99.9", 1))
        val regBasic = listOf(
            quotaObj("ptsAvg", "得分", "32.4", 2),
            quotaObj("minAvg", "上场时间", "36.2", 8),
            quotaObj("fgp", "投篮%", "49.8", 60),
            quotaObj("tpp", "三分%", "38.5", 70),
            quotaObj("ftp", "罚球%", "78.6", 90),
        )
        val postBasic = listOf(
            quotaObj("ptsAvg", "得分", "28.4", 5),
            quotaObj("fgp", "投篮%", "47.1", null),
        )
        val emptyPostBasic = (0 until 4).map { quotaObj("k$it", "项$it", "-", null) }

        val preAdv = listOf(quotaObj("tsp", "真实命中率", "88.0%", 1))
        val regAdv = listOf(
            quotaObj("ortg", "进攻效率", "118.1", 28),
            quotaObj("tsp", "真实命中率", "61.5%", 12),
            quotaObj("efgp", "有效命中率", "55.2%", null),
        )
        val postAdv = listOf(quotaObj("tsp", "真实命中率", "59.1%", null))
        val emptyPostAdv = (0 until 14).map { quotaObj("a$it", "进阶$it", "-", null) }

        fun basicPack(reg: List<JSONObject>, post: List<JSONObject>) = JSONObject()
            .put("PRESEASON", quotaArray(preBasic))
            .put("REGULAR", quotaArray(reg))
            .put("PLAYOFF", quotaArray(post))
        fun advPack(reg: List<JSONObject>, post: List<JSONObject>) = JSONObject()
            .put("PRESEASON", quotaArray(preAdv))
            .put("REGULAR", quotaArray(reg))
            .put("PLAYOFF", quotaArray(post))

        val nonPlayoffBasic = JSONObject()
            .put("PRESEASON", quotaArray(preBasic))
            .put("REGULAR", quotaArray(regBasic))
            .put("PLAYOFF", quotaArray(emptyPostBasic))
        val nonPlayoffAdv = JSONObject()
            .put("PRESEASON", quotaArray(preAdv))
            .put("REGULAR", quotaArray(regAdv))
            .put("PLAYOFF", quotaArray(emptyPostAdv))

        val root = JSONObject().put(
            "result",
            JSONObject().put(
                "dataDimensionMap",
                JSONObject()
                    .put("basic", JSONObject().put("competitionStagePackListMap", basicPack(regBasic, postBasic)))
                    .put("advanced", JSONObject().put("competitionStagePackListMap", advPack(regAdv, postAdv))),
            ),
        )
        val nonPlayoffRoot = JSONObject().put(
            "result",
            JSONObject().put(
                "dataDimensionMap",
                JSONObject()
                    .put("basic", JSONObject().put("competitionStagePackListMap", nonPlayoffBasic))
                    .put("advanced", JSONObject().put("competitionStagePackListMap", nonPlayoffAdv)),
            ),
        )
        return root.toString() + "\n---SPLIT---\n" + nonPlayoffRoot.toString()
    }

    @Test
    fun seasonStatsStageSelectionIgnoresPreseasonAndHandlesDashPlayoff() {
        val parts = buildSeasonStatsJson().split("\n---SPLIT---\n")
        val json = parts[0]
        val regBasic = PlayerTeamExtraLogic.parseHupuSeasonStageQuotas(json, regular = true, advanced = false)
        assertEquals(5, regBasic.size)
        assertEquals("32.4", regBasic.first { it.name == "ptsAvg" }.quota)
        assertEquals(2, regBasic.first { it.name == "ptsAvg" }.rank)
        assertTrue(PlayerTeamExtraLogic.hasValidHupuQuota(regBasic))

        val postBasic = PlayerTeamExtraLogic.parseHupuSeasonStageQuotas(json, regular = false, advanced = false)
        assertEquals("28.4", postBasic.first { it.name == "ptsAvg" }.quota)
        assertNull(postBasic.first { it.name == "fgp" }.rank)

        val regAdv = PlayerTeamExtraLogic.parseHupuSeasonStageQuotas(json, regular = true, advanced = true)
        assertEquals(3, regAdv.size)
        assertEquals("ortg", regAdv[0].name)
        assertEquals(28, regAdv[0].rank)
        assertNull(regAdv[2].rank)
        assertFalse(regAdv.any { it.quota == "88.0%" })

        val postAdv = PlayerTeamExtraLogic.parseHupuSeasonStageQuotas(json, regular = false, advanced = true)
        assertEquals("59.1%", postAdv.first { it.name == "tsp" }.quota)
        assertNull(postAdv[0].rank)

        val nonPlayoff = parts[1]
        val npPostBasic = PlayerTeamExtraLogic.parseHupuSeasonStageQuotas(nonPlayoff, regular = false, advanced = false)
        val npPostAdv = PlayerTeamExtraLogic.parseHupuSeasonStageQuotas(nonPlayoff, regular = false, advanced = true)
        assertTrue(npPostBasic.isNotEmpty() && npPostAdv.isNotEmpty())
        assertFalse(PlayerTeamExtraLogic.hasValidHupuQuota(npPostBasic))
        assertFalse(PlayerTeamExtraLogic.hasValidHupuQuota(npPostAdv))
        assertEquals(emptyList<PlayerTeamExtraLogic.HupuStatQuota>(), PlayerTeamExtraLogic.parseHupuSeasonStageQuotas("not json", true, false))
    }

    private fun buildCareerStatsJson(): String {
        val maxRegNames = listOf("maxPts", "maxReb", "maxOreb", "maxDreb", "maxAsts", "maxStl", "maxFga", "maxFgm", "maxTpa", "maxTpm", "maxFta", "maxFtm", "maxBlk", "maxPf", "maxTo")
        val maxReg = maxRegNames.mapIndexed { i, n -> quotaObj(n, "中文$i", (60 + i).toString()) }
        val maxPost = maxRegNames.mapIndexed { i, n -> quotaObj(n, "中文$i", (30 + i).toString()) }

        val basicNames = listOf(
            "games", "min", "pts", "reb", "oreb", "dreb", "ast", "to", "stl", "blk", "pf", "fga",
            "noFgm", "fgm", "tpa", "tpm", "noTpa", "fta", "ftm", "noFtm", "dd", "td", "fiftyPlus",
        )
        assertEquals(23, basicNames.size)
        val basicReg = basicNames.mapIndexed { i, n ->
            val q = when (n) {
                "pts" -> "27068"
                "fgm" -> "1088"
                "noFgm" -> "777"
                else -> (1000 + i).toString()
            }
            quotaObj(n, "标签$n", q)
        }
        val basicPost = basicNames.mapIndexed { i, n -> quotaObj(n, "标签$n", (2000 + i).toString()) }

        return JSONObject().put(
            "result",
            JSONObject().put(
                "dataDimensionMap",
                JSONObject()
                    .put("max", JSONObject().put("competitionStageTypePackListMap", JSONObject().put("REGULAR", quotaArray(maxReg)).put("PLAYOFF", quotaArray(maxPost))))
                    .put("basic", JSONObject().put("competitionStageTypePackListMap", JSONObject().put("REGULAR", quotaArray(basicReg)).put("PLAYOFF", quotaArray(basicPost)))),
            ),
        ).toString()
    }

    @Test
    fun careerStatsTypedPathsFifteenAndTwentyThreeExactNameMatch() {
        val json = buildCareerStatsJson()
        val maxReg = PlayerTeamExtraLogic.parseHupuCareerMax(json, regular = true)
        assertEquals(15, maxReg.size)
        assertEquals("maxPts", maxReg[0].name)
        assertEquals("60", maxReg[0].quota)

        val maxPost = PlayerTeamExtraLogic.parseHupuCareerMax(json, regular = false)
        assertEquals("30", maxPost[0].quota)

        val totalReg = PlayerTeamExtraLogic.parseHupuCareerTotal(json, regular = true)
        assertEquals(23, totalReg.size)
        assertEquals("27068", totalReg.first { it.name == "pts" }.quota)
        assertEquals("1088", totalReg.first { it.name == "fgm" }.quota)
        assertEquals("777", totalReg.first { it.name == "noFgm" }.quota)
        val byName = totalReg.associateBy { it.name }
        assertEquals("1088", byName["fgm"]?.quota)
        assertEquals("777", byName["noFgm"]?.quota)
        assertEquals("1088", totalReg[totalReg.indexOfFirst { it.name == "fgm" }].quota)
        assertFalse(totalReg.first { it.name == "fgm" }.quota == totalReg.first { it.name == "noFgm" }.quota)

        val totalPost = PlayerTeamExtraLogic.parseHupuCareerTotal(json, regular = false)
        assertEquals("2002", totalPost.first { it.name == "pts" }.quota)
    }

    private fun headerObj(cn: String) = JSONObject().put("fieldCnName", cn)

    private fun rowObj(values: List<String>) = JSONObject().put("quotaList", JSONArray(values))

    private fun avgObj(headers: List<String>, rows: List<List<String>>): JSONObject {
        val hArr = JSONArray()
        headers.forEach { hArr.put(headerObj(it)) }
        val rArr = JSONArray()
        rows.forEach { rArr.put(rowObj(it)) }
        return JSONObject().put("tableHeaderFieldList", hArr).put("statsRowList", rArr)
    }

    private fun buildAllSeasonJson(): String {
        val headers = listOf("得分", "赛季", "首发/出场", "投篮", "球队", "助攻", "篮板", "投篮%", "三分%", "罚球%")
        fun row(season: String, team: String, gp: String, fgp: String, pts: String, reb: String, ast: String, tpp: String, ftp: String) =
            listOf(pts, season, gp, "9.9/21.2", team, ast, reb, fgp, tpp, ftp)

        val regAvg = avgObj(
            headers,
            listOf(
                row("25-26", "湖人", "64/64", "50.1%", "30.0", "8.0", "8.5", "37.0%", "80.0%"),
                row("26-27", "湖人", "25/25", "48.2%", "36.0", "7.5", "8.0", "36.1%", "81.2%"),
                row("生涯", "-", "539/539", "46.8%", "29.5", "8.4", "8.2", "35.3%", "76.0%"),
                row("99-00", "猛龙", "19/19", "41.0%", "12.1", "4.2", "3.3", "28.0%", "70.0%"),
                row("98-99", "黄蜂", "19/50", "44.0%", "18.3", "5.1", "6.4", "33.0%", "72.0%"),
            ),
        )
        val postAvg = avgObj(
            headers,
            listOf(
                row("23-24", "独行侠", "22/22", "46.7%", "28.9", "9.5", "8.1", "35.8%", "76.5%"),
                row("22-23", "独行侠", "0/0", "0.0%", "0.0", "0.0", "0.0", "0.0%", "0.0%"),
            ),
        )
        val allStarAvg = avgObj(
            headers,
            listOf(row("26-27", "全明星队", "1/1", "60.0%", "99.9", "9.9", "9.9", "50.0%", "100.0%")),
        )

        return JSONObject().put(
            "result",
            JSONObject().put(
                "competitionStageMap",
                JSONObject()
                    .put("REGULAR", JSONObject().put("statsClassifyMap", JSONObject().put("AVG", regAvg)))
                    .put("PLAYOFF", JSONObject().put("statsClassifyMap", JSONObject().put("AVG", postAvg)))
                    .put("ALLSTAR", JSONObject().put("statsClassifyMap", JSONObject().put("AVG", allStarAvg))),
            ),
        ).toString()
    }

    @Test
    fun parseHupuCareerRowsSummaryOrderKeysAndShortYear() {
        val json = buildAllSeasonJson()
        val reg = PlayerTeamExtraLogic.parseHupuCareerRows(json, regular = true)
        assertEquals(5, reg.size)
        val summary = reg.first()
        assertTrue(summary.isCareer && summary.isTotal)
        assertEquals("生涯", summary.seasonLabel)
        assertEquals("29.5", summary.stats["avgPoints"])
        assertEquals("539", summary.stats["gamesPlayed"])
        assertEquals("46.8%", summary.stats["fieldGoalPct"])

        val seasons = reg.filterNot { it.isCareer }
        assertEquals(listOf(2027, 2026, 2000, 1999), seasons.map { it.seasonYear })
        assertTrue(reg.none { it.stats["avgPoints"] == "99.9" })

        val s99 = seasons.first { it.seasonYear == 2000 }
        assertEquals("99-00", s99.seasonLabel)
        assertEquals("猛龙", s99.teamNameCn)
        assertEquals("19", s99.stats["gamesPlayed"])
        assertFalse(s99.isCareer && s99.isTotal)

        val s98 = seasons.first { it.seasonYear == 1999 }
        assertEquals("98-99", s98.seasonLabel)
        assertEquals("18.3", s98.stats["avgPoints"])
        assertEquals("5.1", s98.stats["avgRebounds"])
        assertEquals("6.4", s98.stats["avgAssists"])
        assertEquals("44.0%", s98.stats["fieldGoalPct"])
        assertEquals("33.0%", s98.stats["threePointFieldGoalPct"])
        assertEquals("72.0%", s98.stats["freeThrowPct"])
        assertEquals(7, s98.stats.size)

        val post = PlayerTeamExtraLogic.parseHupuCareerRows(json, regular = false)
        assertTrue(post.none { it.isCareer })
        assertEquals(listOf(2024, 2023), post.map { it.seasonYear })
        assertEquals("28.9", post[0].stats["avgPoints"])
        assertEquals("22", post[0].stats["gamesPlayed"])

        val noAvg = JSONObject().put(
            "result",
            JSONObject().put("competitionStageMap", JSONObject().put("REGULAR", JSONObject().put("statsClassifyMap", JSONObject()))),
        ).toString()
        assertEquals(emptyList<Any>(), PlayerTeamExtraLogic.parseHupuCareerRows(noAvg, regular = true))
        assertNotNull(PlayerTeamExtraLogic.parseHupuCareerRows(json, regular = true))
    }

    @Test
    fun regularSeasonGamelogSkipsPlayInBlockBeforeRegularSeason() {
        val json = """
            {
              "labels":["MIN","FG","PTS","REB","AST","STL"],
              "seasonTypes":[
                {"displayName":"2023-24 Postseason","categories":[{"events":[{"eventId":"e_post","stats":["35","5-10","22","4","6","1"]}]}]},
                {"displayName":"2023-24 Play In Regular Season","categories":[{"events":[{"eventId":"e_pi","stats":["35","8-20","22","4","2","1"]}]}]},
                {"displayName":"2023-24 Regular Season","categories":[{"events":[
                  {"eventId":"e_r1","stats":["35","10-20","30","5","7","2"]},
                  {"eventId":"e_r2","stats":["35","11-21","28","6","8","3"]}
                ]}]},
                {"displayName":"2023-24 Preseason","categories":[]}
              ],
              "events":{
                "e_post":{"gameDate":"2024-04-28T02:00:00Z","atVs":"vs","gameResult":"W","score":"110-100"},
                "e_pi":{"gameDate":"2024-04-17T02:00:00Z","atVs":"@","gameResult":"L","score":"94-118"},
                "e_r1":{"gameDate":"2024-04-14T02:00:00Z","atVs":"vs","gameResult":"W","score":"120-110"},
                "e_r2":{"gameDate":"2024-04-10T02:00:00Z","atVs":"@","gameResult":"W","score":"115-109"}
              }
            }
        """.trimIndent()
        val reg = com.yiyu.app.data.parser.EspnParser.parseNbaPlayerGameLog(json, limit = 100, seasonBlockKeyword = "Regular Season")
        assertEquals(listOf("e_r1", "e_r2"), reg.map { it.eventId })
        assertEquals(30, reg[0].pts)
        val post = com.yiyu.app.data.parser.EspnParser.parseNbaPlayerGameLog(json, limit = 100, seasonBlockKeyword = "Postseason")
        assertEquals(listOf("e_post"), post.map { it.eventId })
    }

    @Test
    fun formatThousandsAndPathsWiringGuards() {
        assertEquals("27,068", PlayerTeamExtraLogic.formatThousands("27068"))
        assertEquals("1,088", PlayerTeamExtraLogic.formatThousands("1088"))
        assertEquals("1,234,567", PlayerTeamExtraLogic.formatThousands("1234567"))
        assertEquals("0", PlayerTeamExtraLogic.formatThousands("0"))
        assertEquals("73.5", PlayerTeamExtraLogic.formatThousands("73.5"))
        assertEquals("-", PlayerTeamExtraLogic.formatThousands("-"))
        assertEquals("", PlayerTeamExtraLogic.formatThousands(""))

        val logicSrc = java.io.File("src/main/java/com/yiyu/app/data/PlayerTeamExtraLogic.kt")
            .let { if (it.isFile) it else java.io.File("app/src/main/java/com/yiyu/app/data/PlayerTeamExtraLogic.kt") }
            .readText(Charsets.UTF_8)
        assertFalse(logicSrc.contains("import android."))
        assertFalse(logicSrc.contains("import androidx."))
        assertFalse(logicSrc.contains("java.time"))

        val routesSrc = java.io.File("src/main/java/com/yiyu/app/ui/navigation/Routes.kt")
            .let { if (it.isFile) it else java.io.File("app/src/main/java/com/yiyu/app/ui/navigation/Routes.kt") }
            .readText(Charsets.UTF_8)
        assertTrue(routesSrc.contains("data class PlayerSeasonGamesRoute(val athleteId: String, val seasonYear: Int = 0, val regularSeason: Boolean = true)"))

        val rootSrc = java.io.File("src/main/java/com/yiyu/app/AppRoot.kt")
            .let { if (it.isFile) it else java.io.File("app/src/main/java/com/yiyu/app/AppRoot.kt") }
            .readText(Charsets.UTF_8)
        assertTrue(rootSrc.contains("entry<PlayerSeasonGamesRoute> { key ->"))
        assertTrue(rootSrc.contains("onOpenPlayerSeasonGames = { year, type ->"))

        val repoSrc = java.io.File("src/main/java/com/yiyu/app/data/AppRepository.kt")
            .let { if (it.isFile) it else java.io.File("app/src/main/java/com/yiyu/app/data/AppRepository.kt") }
            .readText(Charsets.UTF_8)
        assertTrue(repoSrc.contains("\"hupu_pstats_v1_\${pid}_\$year\""))
        assertTrue(repoSrc.contains("\"hupu_pcareer_stats_v1_\$pid\""))
        assertTrue(repoSrc.contains("\"hupu_pall_season_stats_v1_\$pid\""))

        val vmSrc = java.io.File("src/main/java/com/yiyu/app/ui/state/PlayerTeamDetailViewModels.kt")
            .let { if (it.isFile) it else java.io.File("app/src/main/java/com/yiyu/app/ui/state/PlayerTeamDetailViewModels.kt") }
            .readText(Charsets.UTF_8)
        assertTrue(vmSrc.contains("i.coerceIn(0, 6)"))
        assertTrue(vmSrc.contains("i.coerceIn(0, 4)"))
    }
}
