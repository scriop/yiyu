package com.yiyu.app

import com.yiyu.app.data.NbaTeamHistoryFacts
import com.yiyu.app.data.PlayerTeamExtraLogic
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PlayerTeamExtraLogicTest {

    private fun fixture(name: String): String =
        javaClass.classLoader!!.getResourceAsStream("fixtures/$name")!!.bufferedReader(Charsets.UTF_8).use { it.readText() }

    private fun readMainSource(relPath: String): String {
        val candidates = listOf(
            File("src/main/java/$relPath"),
            File("app/src/main/java/$relPath"),
            File("../app/src/main/java/$relPath"),
        )
        val f = candidates.firstOrNull { it.isFile }
        assertNotNull("source file not found: $relPath", f)
        return f!!.readText(Charsets.UTF_8)
    }

    @Test
    fun heatPathCommandsFourteenAndCircleFirst() {
        assertEquals(14, PlayerTeamExtraLogic.HEAT_PATH_COMMANDS.size)
        assertEquals(14, PlayerTeamExtraLogic.HEAT_LABELS.size)
        val all = PlayerTeamExtraLogic.parseAllHeatPaths()
        assertEquals(14, all.size)
        all.forEach { cmds ->
            assertTrue(cmds.isNotEmpty())
            cmds.forEach { c ->
                assertTrue(c.op in charArrayOf('m', 'l', 'q', 'c'))
                val expectedArgs = when (c.op) {
                    'q' -> 4
                    'c' -> 3
                    else -> 2
                }
                assertEquals(expectedArgs, c.args.size)
            }
        }
        assertEquals(1, all[0].size)
        assertEquals('c', all[0][0].op)
        assertEquals(listOf(375f, 80f, 129f), all[0][0].args)
    }

    @Test
    fun arcPointsMidpointsAndShortArcDirection() {
        val ft = PlayerTeamExtraLogic.arcPoints(375f, 278f, 93.5f, 0f, 180f)
        assertEquals(65, ft.size)
        assertTrue(kotlin.math.abs(ft[32].second - 371.5f) < 0.2f)

        val three = PlayerTeamExtraLogic.arcPoints(374.5f, 103.35f, 309.0f, 181.79f, -1.79f)
        assertTrue(kotlin.math.abs(three[32].second - 412.35f) < 0.2f)
        assertTrue(kotlin.math.abs(three[32].first - 374.5f) < 0.2f)

        val mid = PlayerTeamExtraLogic.arcPoints(375f, 613f, 95.43f, 180f, 360f)
        assertTrue(kotlin.math.abs(mid[32].second - 517.6f) < 0.2f)
        assertTrue(kotlin.math.abs(mid.first().first - 279.57f) < 0.2f)
        assertTrue(kotlin.math.abs(mid.last().first - 470.43f) < 0.2f)
        assertTrue(mid[32].second < mid.first().second)
    }

    @Test
    fun shootHotMapShuffledIdsLevelsAndRealFixtures() {
        val json = """
            {"result":{"last_update":"2026年12月24日14:12","shootAreaDTOList":[
              {"areaId":"13","fgs":"50","fgm":"20","fgp":"40.0%","level":"3","color":"#111111"},
              {"areaId":"1","fgs":"120","fgm":"77","fgp":"65.3%","level":"1","color":"#222222"},
              {"areaId":"99","fgs":"10","fgm":"5","fgp":"50%","level":"2","color":"#333333"},
              {"areaId":"0","fgs":"10","fgm":"5","fgp":"50%","level":"2","color":"#333333"},
              {"areaId":"14","fgs":"30","fgm":"12","fgp":"40.0%","level":"2","color":"#444444"},
              {"areaId":"abc","fgs":"10","fgm":"5","fgp":"50%","level":"2","color":"#333333"},
              {"areaId":"3","fgs":"40","fgm":"22","fgp":"55.0%","level":"1","color":"#555555"}
            ]}}
        """.trimIndent()
        val data = PlayerTeamExtraLogic.parseShootHotMap(json)
        assertNotNull(data)
        assertEquals(14, data!!.areas.size)
        assertEquals(1, data.zoneAt(0)!!.areaId)
        assertEquals("65.3%", data.zoneAt(0)!!.fgp)
        assertNull(data.zoneAt(1))
        assertEquals(3, data.zoneAt(2)!!.areaId)
        assertEquals(13, data.zoneAt(12)!!.areaId)
        assertEquals(14, data.zoneAt(13)!!.areaId)
        assertEquals("2026年12月24日 14:12", PlayerTeamExtraLogic.formatHeatLastUpdate(data.lastUpdate))

        assertEquals(0xFFFF782DL, PlayerTeamExtraLogic.heatLevelColorArgb("1", false))
        assertEquals(0xFFEB6D26L, PlayerTeamExtraLogic.heatLevelColorArgb("1", true))
        assertEquals(0xFFFFD600L, PlayerTeamExtraLogic.heatLevelColorArgb("2", false))
        assertEquals(0xFFFFD600L, PlayerTeamExtraLogic.heatLevelColorArgb("2", true))
        assertEquals(0xFF46B6F5L, PlayerTeamExtraLogic.heatLevelColorArgb("3", false))
        assertEquals(0xFF36A5E3L, PlayerTeamExtraLogic.heatLevelColorArgb("3", true))
        assertEquals(0xFF112233L, PlayerTeamExtraLogic.heatLevelColorArgb("0", false, "#112233"))
        assertEquals(0xFFFFD600L, PlayerTeamExtraLogic.heatLevelColorArgb("unknown", false, ""))

        // 全 0 占位视为无数据
        val zeros = (1..14).joinToString(",") { "{\"areaId\":\"$it\",\"fgs\":\"0\",\"fgm\":\"0\",\"fgp\":\"0%\",\"level\":\"0\",\"color\":\"#eeebeb\"}" }
        assertNull(PlayerTeamExtraLogic.parseShootHotMap("""{"result":{"shootAreaDTOList":[$zeros]}}"""))
        assertNull(PlayerTeamExtraLogic.parseShootHotMap("""{"result":{"shootAreaDTOList":[]}}"""))

        // 真实虎扑响应样本（14 区全量）
        val real = PlayerTeamExtraLogic.parseShootHotMap(fixture("hupu_shoot_hotmap_regular.json"))
        assertNotNull(real)
        assertEquals(14, real!!.areas.filterNotNull().size)
        assertEquals("66.9%", real.zoneAt(0)!!.fgp)
        assertTrue(real.lastUpdate.contains("2026年"))
    }

    @Test
    fun hupuTwoStepMappingRejectsMismatchedGdc() {
        assertEquals("150648", PlayerTeamExtraLogic.extractNbaGdcIdFromHref("https://nba.hupu.com/players/lukadoncic-150648.html"))
        assertNull(PlayerTeamExtraLogic.extractNbaGdcIdFromHref("https://nba.hupu.com/players/lukadoncic.html"))

        val html = """
            <html><body><table>
              <tr><td><a href="/players/bronnyjames-153152.html"><img src="a.png"/></a></td></tr>
              <tr><td><a href="/players/lukadoncic-150648.html"><img src="b.png"/></a><a href="https://nba.hupu.com/players/lukadoncic-150648.html">卢卡-东契奇</a><p>(Luka Dončić)</p></td></tr>
              <tr><td><a href="/players/austinreaves-152614.html">奥斯汀-里夫斯</a><p>Austin Reaves</p></td></tr>
            </table></body></html>
        """.trimIndent()
        val links = PlayerTeamExtraLogic.parseHupuPlayerLinksFromHtml(html)
        assertEquals(2, links.size)
        assertEquals("卢卡·东契奇", links[0].cn)
        assertEquals("lukadoncic", links[0].enKey)
        assertEquals("150648", links[0].nbaGdcId)
        assertNotNull(PlayerTeamExtraLogic.matchHupuLinkForPlayer(links, "Luka Doncic", ""))
        assertNotNull(PlayerTeamExtraLogic.matchHupuLinkForPlayer(links, "Unknown Name", "奥斯汀·里夫斯"))
        assertNull(PlayerTeamExtraLogic.matchHupuLinkForPlayer(links, "LeBron James", "勒布朗·詹姆斯"))

        val page = """
            <html><head></head><body>
            <script id="__NEXT_DATA__" type="application/json">{"props":{"pageProps":{"headerInfo":{"player":{"playerId":"1901000000472223","nbaGdcId":150648,"name":"东契奇"}}}}}</script>
            </body></html>
        """.trimIndent()
        assertEquals("1901000000472223", PlayerTeamExtraLogic.parseHupuInternalPlayerId(page, "150648"))
        assertNull(PlayerTeamExtraLogic.parseHupuInternalPlayerId(page, "153152"))
        assertNull(PlayerTeamExtraLogic.parseHupuInternalPlayerId("<html>no next</html>", "150648"))

        val numericPid = page.replace("\"1901000000472223\"", "1901000000472223")
        assertEquals("1901000000472223", PlayerTeamExtraLogic.parseHupuInternalPlayerId(numericPid, "150648"))
    }

    @Test
    fun contractsParsingCoverageAndCapTax() {
        assertEquals(2027, PlayerTeamExtraLogic.extractContractYearFromUrl("https://sports.core.api.espn.com/v2/sports/basketball/leagues/nba/athletes/1966/contracts/2027?lang=en&region=us"))
        val c1 = PlayerTeamExtraLogic.parsePlayerContract(
            "https://sports.core.api.espn.com/v2/sports/basketball/leagues/nba/athletes/1/contracts/2027?lang=en",
            """{"salary":"186350000","yearsRemaining":null,"optionType":"1"}""",
        )
        assertEquals(PlayerTeamExtraLogic.PlayerContractItem(2027, 186_350_000L, null, 1), c1)

        val ok2 = listOf(
            PlayerTeamExtraLogic.PlayerContractItem(2027, 50_000_000L, 2, 0),
            PlayerTeamExtraLogic.PlayerContractItem(2028, 55_000_000L, null, 0),
        )
        assertEquals(Pair(105_000_000L, 0), PlayerTeamExtraLogic.remainingTotalIfCovered(ok2, 2027))

        // 覆盖不足 3 年不求和
        val gap3 = listOf(
            PlayerTeamExtraLogic.PlayerContractItem(2027, 50_000_000L, 3, 0),
            PlayerTeamExtraLogic.PlayerContractItem(2028, 55_000_000L, null, 0),
        )
        assertNull(PlayerTeamExtraLogic.remainingTotalIfCovered(gap3, 2027))

        val years = listOf(2028, 2027, 2026, 2025, 2024, 2023).map {
            PlayerTeamExtraLogic.PlayerContractItem(it, 10_000_000L * (it - 2020), null, 0)
        }
        assertEquals(listOf(2023, 2024, 2025, 2026, 2027), PlayerTeamExtraLogic.recentSalaryItems(years, 2027).map { it.year })
        assertEquals("2026-27", PlayerTeamExtraLogic.contractSeasonLabel(2027))

        assertEquals(Pair(164_961_000L, 200_428_000L), PlayerTeamExtraLogic.salaryCapLinesForSeason(2027))
        assertEquals(Pair(164_961_000L, 200_428_000L), PlayerTeamExtraLogic.salaryCapLinesForSeason(2026))
        assertTrue(PlayerTeamExtraLogic.isOverCapLine(186_350_000L, 2027))
        assertFalse(PlayerTeamExtraLogic.isOverTax(186_350_000L, 2027))
        val summary = PlayerTeamExtraLogic.salaryCapStatusSummary(186_350_000L, 2027)
        assertTrue(summary.contains("超工资帽"))
        assertTrue(summary.contains("未超奢侈税线"))
        assertTrue(PlayerTeamExtraLogic.isOverTax(205_000_000L, 2027))
        assertFalse(PlayerTeamExtraLogic.isOverCapLine(150_000_000L, 2027))

        val rosterJson = """
            {"athletes":[
              {"id":"3945274","displayName":"Luka Doncic","jersey":77,"position":{"abbreviation":"G"},"contracts":[
                {"salary":43000000,"season":{"year":2026}},{"salary":49500000,"season":{"year":2027}}
              ]},
              {"id":"999","displayName":"No Deal","jersey":9,"position":{"abbreviation":"F"},"contracts":[
                {"salary":0,"season":{"year":2027}}
              ]},
              {"id":"3945274","displayName":"Duplicate","jersey":77,"contracts":[]}
            ]}
        """.trimIndent()
        val entries = PlayerTeamExtraLogic.parseRosterSalaryEntries(rosterJson, 2027)
        assertEquals(2, entries.size)
        assertEquals(49_500_000L, entries[0].salary)
        assertEquals("77", entries[0].jersey)
        assertNull(entries[1].salary)

        val round = PlayerTeamExtraLogic.contractsFromJson(PlayerTeamExtraLogic.contractsToJson(ok2))
        assertEquals(ok2, round)
    }

    @Test
    fun awardsGroupingMappingAndSorting() {
        val refs = listOf(
            "http://sports.core.api.espn.com/v2/sports/basketball/leagues/nba/seasons/2013/awards/44?lang=en",
            "https://sports.core.api.espn.com/v2/sports/basketball/leagues/nba/seasons/2020/awards/44?lang=en",
            "https://sports.core.api.espn.com/v2/sports/basketball/leagues/nba/seasons/2013/awards/44?lang=en",
            "https://sports.core.api.espn.com/v2/sports/basketball/leagues/nba/seasons/2009/awards/33?lang=en",
            "https://sports.core.api.espn.com/v2/sports/basketball/leagues/nba/seasons/2025/awards/35?lang=en",
        )
        val grouped = PlayerTeamExtraLogic.groupAwardYearsFromRefs(refs)
        assertEquals(listOf(2020, 2013), grouped["44"])
        assertEquals(listOf(2009), grouped["33"])
        assertEquals(listOf(2025), grouped["35"])

        val rep = PlayerTeamExtraLogic.awardRepresentativeRefs(refs)
        assertEquals(3, rep.size)
        assertTrue(rep["44"]!!.startsWith("https://"))

        assertEquals("常规赛 MVP", PlayerTeamExtraLogic.awardChineseNameOrNull("33"))
        assertEquals("最佳阵容一阵", PlayerTeamExtraLogic.awardChineseNameOrNull("44"))
        assertEquals("年度最佳新秀", PlayerTeamExtraLogic.awardChineseNameOrNull("35", "Rookie of the Year"))
        assertEquals("东决 MVP", PlayerTeamExtraLogic.awardChineseNameOrNull("999", "NBA Eastern Conference Finals MVP"))
        assertEquals("最佳防守二阵", PlayerTeamExtraLogic.awardChineseNameOrNull("50", "All-Defensive 2nd Team"))
        assertEquals("年度最佳关键球员", PlayerTeamExtraLogic.awardChineseNameOrNull("297"))
        assertEquals("年度最佳队友奖", PlayerTeamExtraLogic.awardChineseNameOrNull("77"))
        assertEquals("NBA Cup MVP", PlayerTeamExtraLogic.resolveAwardDisplayName("377", "NBA Cup MVP"))

        val sorted = PlayerTeamExtraLogic.sortAwardSummaries(
            listOf(
                PlayerTeamExtraLogic.PlayerAwardSummary("999", "Other", listOf(2020, 2019)),
                PlayerTeamExtraLogic.PlayerAwardSummary("33", "常规赛 MVP", listOf(2013, 2012, 2011)),
                PlayerTeamExtraLogic.PlayerAwardSummary("44", "最佳阵容一阵", listOf(2020, 2019, 2018)),
            ),
        )
        assertEquals("33", sorted[0].awardId)
        assertEquals("44", sorted[1].awardId)
        assertEquals("999", sorted[2].awardId)

        assertEquals("2020、2018、2015、2013 等", PlayerTeamExtraLogic.formatAwardYearsLine(listOf(2012, 2015, 2020, 2018, 2013)))
        val round = PlayerTeamExtraLogic.awardsFromJson(PlayerTeamExtraLogic.awardsToJson(sorted))
        assertEquals(sorted, round)
    }

    @Test
    fun byteamParsingOwnSplitRankRulesAndRealSample() {
        fun teamJson(id: String, pts: Double, tov: Double, gp: Double = 30.0) = """
          {"team":{"id":"$id"},"categories":[
            {"name":"general","splitId":"0","values":[1000.0,40.0,40.0,$gp]},
            {"name":"general","splitId":"900","values":[900.0,30.0,30.0,$gp]},
            {"name":"offensive","splitId":"0","values":[$pts,$tov]},
            {"name":"offensive","splitId":"900","values":[80.0,20.0]}
          ]}
        """.trimIndent()

        val maps = PlayerTeamExtraLogic.parseByteamStatsMaps(
            """
            {"categories":[
              {"name":"general","names":["totalRebounds","avgRebounds","avgRebounds","gamesPlayed"]},
              {"name":"general","names":[]},
              {"name":"offensive","names":["avgPoints","avgTurnovers"]},
              {"name":"offensive","names":[]}
            ],"teams":[
              ${teamJson("A", 120.0, 13.0)},
              ${teamJson("B", 110.0, 12.0)},
              ${teamJson("C", 115.0, 13.0)},
              ${teamJson("D", 112.0, 14.0)},
              ${teamJson("E", 105.0, 15.0)},
              ${teamJson("Z", 130.0, 9.0, gp = 0.0)}
            ]}
            """.trimIndent(),
        )
        assertEquals(6, maps.size)
        // general 重复 avgRebounds 下标 1 与 2 不串列：同值 put，且 gamesPlayed 不被错位覆盖
        assertEquals(40.0, maps["A"]!!["avgRebounds"]!!, 0.0001)
        assertEquals(40.0, maps["A"]!!["avgRebounds"]!!, 0.0001)
        assertEquals(30.0, maps["A"]!!["gamesPlayed"]!!, 0.0001)
        assertEquals(120.0, maps["A"]!!["avgPoints"]!!, 0.0001)

        // 失误升序 + 同值并列 + 有效队伍 <5（Z 的 gamesPlayed=0 不计）名次规则
        assertEquals(1, PlayerTeamExtraLogic.byteamStatRank(maps, "B", "avgTurnovers"))
        assertEquals(2, PlayerTeamExtraLogic.byteamStatRank(maps, "A", "avgTurnovers"))
        assertEquals(2, PlayerTeamExtraLogic.byteamStatRank(maps, "C", "avgTurnovers"))
        assertEquals(4, PlayerTeamExtraLogic.byteamStatRank(maps, "D", "avgTurnovers"))
        assertEquals(5, PlayerTeamExtraLogic.byteamStatRank(maps, "E", "avgTurnovers"))
        // 得分降序：A(120) 在排除 gp=0 的 Z 后排第一
        assertEquals(1, PlayerTeamExtraLogic.byteamStatRank(maps, "A", "avgPoints"))
        assertNull(PlayerTeamExtraLogic.byteamStatRank(maps, "Z", "avgPoints"))

        // 仅 4 支有效队伍 -> null
        val small = maps.filterKeys { it in setOf("A", "B", "C", "D") }
        assertNull(PlayerTeamExtraLogic.byteamStatRank(small, "A", "avgTurnovers"))

        // 真实全联盟 byteam 响应样本
        val real = PlayerTeamExtraLogic.parseByteamStatsMaps(fixture("byteam_lakers_sample.json"))
        assertEquals(30, real.size)
        val lal = real["13"]!!
        assertTrue(kotlin.math.abs(lal["avgPoints"]!! - 116.5) < 0.05)
        assertTrue(lal["gamesPlayed"]!! >= 25.0)
        assertTrue(lal["avgRebounds"]!! > 20.0)
        val lalRank = PlayerTeamExtraLogic.byteamStatRank(real, "13", "avgPoints")
        assertNotNull(lalRank)
        assertTrue(lalRank!! in 1..5)
        // 失误排名合法
        val tovRank = PlayerTeamExtraLogic.byteamStatRank(real, "13", "avgTurnovers")
        assertNotNull(tovRank)
        assertTrue(tovRank!! in 1..30)
        assertNotNull(lal["avgPointsDifferential"])
        assertTrue(PlayerTeamExtraLogic.byteamPointsAgainst(lal)!! > 90.0)
        val toyMap = mapOf("avgPoints" to 118.0, "avgPointsDifferential" to 4.5)
        assertEquals(113.5, PlayerTeamExtraLogic.byteamPointsAgainst(toyMap)!!, 0.001)
        assertEquals("+5.2", PlayerTeamExtraLogic.formatSigned1(5.2))
        assertEquals("-3.1", PlayerTeamExtraLogic.formatSigned1(-3.1))
        assertEquals("101.2", PlayerTeamExtraLogic.formatByteamAvg(101.23))
    }

    @Test
    fun recordOverallShortLabelAndHistoryRows() {
        val recordJson = """
            {"items":[
              {"name":"Home","summary":"15-3","stats":[{"name":"wins","value":15},{"name":"losses","value":3}]},
              {"name":"Road","summary":"9-5","stats":[{"name":"wins","value":9},{"name":"losses","value":5}]},
              {"name":"overall","summary":"24-8","stats":[
                {"name":"losses","value":8.0},{"name":"avgPointsFor","value":116.5},{"name":"gamesPlayed","value":32.0},{"name":"wins","value":24.0}
              ]}
            ]}
        """.trimIndent()
        val rec = PlayerTeamExtraLogic.parseOverallRecord(recordJson)
        assertNotNull(rec)
        assertEquals(24, rec!!.wins)
        assertEquals(8, rec.losses)
        assertEquals(32, rec.gamesPlayed)
        assertEquals(116.5, rec.avgPointsFor!!, 0.001)

        val summaryFallback = """{"items":[{"name":"overall","summary":"50-32","stats":[{"name":"gamesPlayed","value":82}]}]}"""
        val rec2 = PlayerTeamExtraLogic.parseOverallRecord(summaryFallback)
        assertEquals(50, rec2!!.wins)
        assertEquals(32, rec2.losses)

        val zero = """{"items":[{"name":"overall","summary":"0-0","stats":[{"name":"wins","value":0},{"name":"losses","value":0},{"name":"gamesPlayed","value":0}]}]}"""
        assertNull(PlayerTeamExtraLogic.parseOverallRecord(zero))

        val statsJson = """
            {"splits":{"categories":[{"name":"offensive","stats":[
              {"name":"avgRebounds","value":44.2},{"name":"rebounds","value":1414},{"name":"points","value":3728}
            ]}]}}
        """.trimIndent()
        val row = PlayerTeamExtraLogic.buildHistorySeasonRow(2026, recordJson, statsJson)!!
        assertEquals(2026, row.year)
        assertEquals("26-27", PlayerTeamExtraLogic.shortSeasonLabel(2027))
        assertEquals("26-27".length, PlayerTeamExtraLogic.shortSeasonLabel(2026).length)
        assertEquals("25-26", PlayerTeamExtraLogic.shortSeasonLabel(2026))
        assertEquals("24胜8负", PlayerTeamExtraLogic.winLossText(24, 8))
        assertEquals("75.0%", PlayerTeamExtraLogic.winPctText(24, 8))

        assertEquals(Pair("3728", false), PlayerTeamExtraLogic.historyPointsCell(row, false))
        assertEquals(Pair("1414", false), PlayerTeamExtraLogic.historyReboundsCell(row, false))
        assertEquals(Pair("116.5", false), PlayerTeamExtraLogic.historyPointsCell(row, true))
        assertEquals(Pair("44.2", false), PlayerTeamExtraLogic.historyReboundsCell(row, true))

        val noStatsRow = PlayerTeamExtraLogic.buildHistorySeasonRow(2026, recordJson, null)!!
        val (estPts, usedEst) = PlayerTeamExtraLogic.historyPointsCell(noStatsRow, false)
        assertTrue(usedEst)
        assertEquals(Math.round(116.5 * 32).toString(), estPts)
        assertEquals("—", PlayerTeamExtraLogic.historyReboundsCell(noStatsRow, false).first)

        // 真实 record + statistics fixture（湖人 2026 常规赛 82 场）
        val realRec = PlayerTeamExtraLogic.parseOverallRecord(fixture("espn_record_2026_reg.json"))
        assertNotNull(realRec)
        assertEquals(82, realRec!!.gamesPlayed)
        assertEquals(82, realRec.wins + realRec.losses)
        val realRow = PlayerTeamExtraLogic.buildHistorySeasonRow(2026, fixture("espn_record_2026_reg.json"), fixture("espn_stats_2026_reg.json"))
        assertNotNull(realRow)
        assertNotNull(realRow!!.avgRebounds)
    }

    @Test
    fun lakersHistoryFactsAndThirtyTeams() {
        val f = NbaTeamHistoryFacts.factFor("13")
        assertEquals(17, f.championships.size)
        assertEquals(2020, f.championships.first())
        assertEquals(1949, f.championships.last())
        assertEquals(listOf(2023), f.cupYears)
        assertEquals("69胜13负", f.bestSeason)
        assertTrue(f.longestStreak.contains("33"))

        val sortedJerseys = f.sortedRetiredJerseys()
        val sortedNums = sortedJerseys.map { it.number }
        val sortedYears = sortedJerseys.map { it.year }
        assertEquals(listOf(21, 16, 99, 8, 24, 34, 52, 42, 25, 32, 33, 13, 22, 44), sortedNums)
        assertEquals(sortedYears.sortedDescending(), sortedYears)
        assertEquals(14, sortedJerseys.size)
        val chunks = sortedJerseys.chunked(3)
        assertEquals(listOf(3, 3, 3, 3, 2), chunks.map { it.size })
        assertEquals(2, chunks.last().size)
        assertEquals(22, chunks.last()[0].number)

        assertEquals(6, NbaTeamHistoryFacts.regularSeasonMetrics(f).size)
        assertTrue(NbaTeamHistoryFacts.regularSeasonMetrics(f).none { it.second == "—" })
        assertEquals(30, NbaTeamHistoryFacts.FACTS_BY_ESPN_ID.size)
        assertEquals(18, NbaTeamHistoryFacts.factFor("2").championships.size)
        assertEquals(7, NbaTeamHistoryFacts.factFor("9").championships.size)
        assertEquals(6, NbaTeamHistoryFacts.factFor("4").championships.size)
        assertEquals(listOf(2024), NbaTeamHistoryFacts.factFor("15").cupYears)
        val ids = (1..30).map { it.toString() }
        val perTeam = ids.associateWith { NbaTeamHistoryFacts.factFor(it).retiredJerseys }
        assertTrue(ids.all { perTeam[it]!!.isNotEmpty() || it == "12" })
        assertTrue(perTeam["12"]!!.isEmpty())
        assertEquals(195, perTeam.values.sumOf { it.size })
        assertEquals(181, perTeam.filterKeys { it != "13" }.values.sumOf { it.size })
        for ((id, list) in perTeam.filterKeys { it != "13" }) {
            for (rj in list) {
                assertTrue("empty player in $id", rj.playerCn.isNotBlank())
                assertTrue("non-CJK player in $id: ${rj.playerCn}", rj.playerCn.any { it in '一'..'鿿' })
                assertTrue("number out of range in $id: ${rj.number}", rj.number in 0..99)
                assertEquals(0, rj.year)
            }
        }
        assertEquals(13, NbaTeamHistoryFacts.LAKERS_FACT.retiredJerseys.size)
        assertTrue(NbaTeamHistoryFacts.factFor("2").retiredJerseys.contains(NbaTeamHistoryFacts.RetiredJersey(0, "罗伯特·帕里什")))
        assertTrue(NbaTeamHistoryFacts.factFor("2").retiredJerseys.contains(NbaTeamHistoryFacts.RetiredJersey(6, "比尔·拉塞尔")))
        assertEquals(21, NbaTeamHistoryFacts.factFor("2").retiredJerseys.size)
        assertTrue(NbaTeamHistoryFacts.factFor("9").retiredJerseys.any { it.number == 16 && it.playerCn == "阿尔·阿特尔斯" })
        assertTrue(NbaTeamHistoryFacts.factFor("9").retiredJerseys.any { it.number == 9 && it.playerCn == "安德烈·伊格达拉" })
        assertTrue(NbaTeamHistoryFacts.factFor("4").retiredJerseys.any { it.number == 1 && it.playerCn == "德里克·罗斯" })
        assertTrue(NbaTeamHistoryFacts.factFor("14").retiredJerseys.any { it.number == 40 && it.playerCn == "乌杜尼斯·哈斯勒姆" })
        assertTrue(NbaTeamHistoryFacts.factFor("19").retiredJerseys.any { it.number == 32 && it.playerCn == "沙奎尔·奥尼尔" })
        assertTrue(NbaTeamHistoryFacts.factFor("28").retiredJerseys.any { it.number == 15 && it.playerCn == "文斯·卡特" })
        assertTrue(listOf("1", "3", "4", "17", "20").all { id -> NbaTeamHistoryFacts.factFor(id).retiredJerseys.none { it.number == 6 && it.playerCn == "比尔·拉塞尔" } })
        assertTrue(ids.filter { it != "2" }.all { id -> NbaTeamHistoryFacts.factFor(id).retiredJerseys.none { it.number == 6 && it.playerCn == "比尔·拉塞尔" } })
        assertEquals(18, NbaTeamHistoryFacts.factFor("2").championships.size)
        assertEquals(listOf(2024), NbaTeamHistoryFacts.factFor("15").cupYears)

        // 空值兜底：其它队未核实队史极值字段留空并映射为 —，退役球衣排序函数稳定
        assertEquals("—", NbaTeamHistoryFacts.regularSeasonMetrics(NbaTeamHistoryFacts.factFor("21"))[0].second)
        assertEquals("—", NbaTeamHistoryFacts.playoffMetrics(NbaTeamHistoryFacts.factFor("13"))[5].second)
        assertEquals(0, NbaTeamHistoryFacts.factFor("21").championships.size)
        assertEquals(1, NbaTeamHistoryFacts.factFor("1").championships.size)
    }

    @Test
    fun seasonTypeFilterFallbackRejected() {
        val playoffReal = """{"filters":[{"name":"league","value":"nba"},{"name":"seasontype","value":"3"}]}"""
        val fallbackReg = """{"filters":[{"name":"league","value":"nba"},{"name":"seasontype","value":"2"}]}"""
        assertTrue(PlayerTeamExtraLogic.isSeasonTypePayload(playoffReal, 3))
        assertFalse(PlayerTeamExtraLogic.isSeasonTypePayload(fallbackReg, 3))
        assertTrue(PlayerTeamExtraLogic.isSeasonTypePayload(fallbackReg, 2))
        assertTrue(PlayerTeamExtraLogic.isSeasonTypePayload("""{"filters":[]}""", 3))

        val byteamPost2026 = """{"requestedSeason":{"year":2026,"type":{"id":"3","type":3,"name":"Postseason"}}}"""
        val byteamReg2027 = """{"requestedSeason":{"year":2027,"type":{"id":"2","type":2,"name":"Regular Season"}}}"""
        assertTrue(PlayerTeamExtraLogic.isByteamRequestedType(byteamPost2026, 3, 2026))
        assertFalse(PlayerTeamExtraLogic.isByteamRequestedType(byteamReg2027, 3, 2027))
        assertFalse(PlayerTeamExtraLogic.isByteamRequestedType(byteamPost2026, 3, 2027))
    }

    private fun distPointToSegment(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        val l2 = dx * dx + dy * dy
        if (l2 < 1e-6f) return kotlin.math.hypot(px - x1, py - y1)
        val t = (((px - x1) * dx + (py - y1) * dy) / l2).coerceIn(0f, 1f)
        return kotlin.math.hypot(px - (x1 + t * dx), py - (y1 + t * dy))
    }

    @Test
    fun hupuRealRosterDomMatchesReavesAndKessler() {
        val realSnippet = """
            <table><tr>
              <td class="td_padding"><a href="https://nba.hupu.com/players/austinreaves-152614.html" target="_blank"><img src="8413.jpg"/></a></td>
              <td class="left"><b><a target="_blank" href="https://nba.hupu.com/players/austinreaves-152614.html">奥斯汀-里夫斯</a></b><p>(<b>Austin Reaves</b>)</p></td>
              <td>15</td><td>G</td><td class="left"><br><b>本年薪金：万美元</b></td>
            </tr><tr>
              <td class="td_padding"><a href="https://nba.hupu.com/players/walkerkessler-152848.html" target="_blank"><img src="84.jpg"/></a></td>
              <td class="left"><b><a target="_blank" href="https://nba.hupu.com/players/walkerkessler-152848.html">沃克-凯斯勒</a></b><p>(<b>Walker Kessler</b>)</p></td>
              <td>14</td><td>C</td><td class="left"><br><b>本年薪金：万美元</b></td>
            </tr></table>
        """.trimIndent()
        val links = PlayerTeamExtraLogic.parseHupuPlayerLinksFromHtml(realSnippet)
        assertEquals(2, links.size)
        assertEquals("152614", PlayerTeamExtraLogic.matchHupuLinkForPlayer(links, "Austin Reaves", "奥斯汀·里夫斯")?.nbaGdcId)
        assertEquals("152848", PlayerTeamExtraLogic.matchHupuLinkForPlayer(links, "Walker Kessler", "沃克·凯斯勒")?.nbaGdcId)
    }

    @Test
    fun heatVisibleDividersCoverLeftPaintSeam() {
        val dividers = PlayerTeamExtraLogic.HEAT_ZONE_DIVIDERS
        assertTrue(dividers.size >= 20)
        dividers.forEach { poly ->
            assertTrue(poly.size >= 2)
            poly.forEach { (x, y) ->
                assertTrue(x in -2f..752f && y in -55f..616f)
            }
        }
        // 罚球线左外侧旧版缺线位置（Zone8/Zone9 相邻边界）必须落在白分割线折线上（距离 < 1.5 逻辑像素）
        val minDist = dividers.minOf { poly ->
            (0 until poly.size - 1).minOf { i ->
                distPointToSegment(140f, 228.3f, poly[i].first, poly[i].second, poly[i + 1].first, poly[i + 1].second)
            }
        }
        assertTrue("left paint seam should be covered by white dividers, dist=$minDist", minDist < 1.5f)
    }

    @Test
    fun hupuContractDetailsFallbackParsing() {
        val reavesDetails = "4年1.85亿美元，2026年签约\n#2026-27赛季  4124万美元\n#2027-28赛季  4295万美元\n#2028-29赛季  4625万美元\n#2029-30赛季  4955万美元"
        val items = PlayerTeamExtraLogic.parseHupuContractDetailsText(reavesDetails, 41_240_000L, 2027)
        assertEquals(listOf(2027, 2028, 2029, 2030), items.map { it.year })
        assertEquals(41_240_000L, items[0].salary)
        assertEquals(4, items[0].yearsRemaining)
        assertEquals(Pair(179_990_000L, 0), PlayerTeamExtraLogic.remainingTotalIfCovered(items, 2027))

        val lukaItems = PlayerTeamExtraLogic.parseHupuContractDetailsText(
            "3年1.6亿美元，2025年签约\n#2026-27赛季  4949万美元\n#2027-28赛季  5345万美元\n#2028-29赛季  5741万美元",
            49_490_000L,
            2027,
        )
        assertEquals(49_490_000L, lukaItems[0].salary)
        assertEquals(Pair(160_350_000L, 0), PlayerTeamExtraLogic.remainingTotalIfCovered(lukaItems, 2027))

        // 无逐年明细但有单季 salary 时只给当前季且 yearsRemaining=null，绝不求和冒充总额
        val single = PlayerTeamExtraLogic.parseHupuContractDetailsText("", 52_627_153L, 2027)
        assertEquals(1, single.size)
        assertEquals(52_627_153L, single[0].salary)
        assertNull(single[0].yearsRemaining)
        assertNull(PlayerTeamExtraLogic.remainingTotalIfCovered(single, 2027))

        val html = """<script id="__NEXT_DATA__" type="application/json">{"props":{"pageProps":{"headerInfo":{"player":{"salary":41240000,"contractDetails":"4年1.85亿美元，2026年签约\n#2026-27赛季  4124万美元\n#2027-28赛季  4295万美元\n#2028-29赛季  4625万美元\n#2029-30赛季  4955万美元"}}}}}</script>"""
        val fromHtml = PlayerTeamExtraLogic.parseHupuPlayerContractsFromHtml(html, 2027)
        assertEquals(4, fromHtml.size)
        assertEquals(41_240_000L, fromHtml[0].salary)
    }

    private fun msAtBj(text: String): Long =
        java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.CHINA).apply {
            timeZone = java.util.TimeZone.getTimeZone("Asia/Shanghai")
        }.parse(text)!!.time

    @Test
    fun todaySchedulePositionFindsTodayGameNotMonthStart() {
        fun ev(id: String, timeText: String) = com.yiyu.app.data.EspnEvent(
            eventId = id,
            startTimeMs = msAtBj(timeText),
            leaguePath = "basketball/nba",
            homeName = "湖人",
            awayName = "掘金",
            homeKey = "nba:LAL",
            awayKey = "nba:DEN",
            homeScore = null,
            awayScore = null,
            homeLinescores = emptyList(),
            awayLinescores = emptyList(),
            statusName = "STATUS_SCHEDULED",
        )
        val months = listOf(
            com.yiyu.app.data.TeamDetailLogic.MonthGroup("2026-10", "2026年10月", "10月", listOf(ev("o1", "2026-10-20 10:00"), ev("o2", "2026-10-28 10:00"))),
            com.yiyu.app.data.TeamDetailLogic.MonthGroup("2026-12", "2026年12月", "12月", listOf(ev("d1", "2026-12-01 10:00"), ev("d5", "2026-12-05 10:00"), ev("d29", "2026-12-29 19:30"), ev("d30", "2026-12-30 19:30"))),
        )
        // 今天有比赛 -> 精确到当月第 3 场（下标 2），不是月首也不是 10 月组
        val posToday = com.yiyu.app.data.TeamDetailLogic.findTodaySchedulePosition(months, msAtBj("2026-12-29 12:00"))
        assertEquals(Pair(1, 2), posToday)
        assertTrue(com.yiyu.app.data.TeamDetailLogic.scheduleItemRowOffsetDp(2) > 100f)

        // 今天无比赛 -> 跳到之后最近的 12-30 那场（月内下标 2），不是月初下标 0
        val noTodayMonths = listOf(months[0], months[1].copy(games = months[1].games.filter { it.eventId != "d29" }))
        val posNoToday = com.yiyu.app.data.TeamDetailLogic.findTodaySchedulePosition(noTodayMonths, msAtBj("2026-12-29 12:00"))
        assertEquals(Pair(1, 2), posNoToday)
        assertEquals("d30", noTodayMonths[posNoToday!!.first].games[posNoToday.second].eventId)
    }

    @Test
    fun sourceWiringGuardsSixTabsOrderAndGeometry() {
        val teamSrc = readMainSource("com/yiyu/app/ui/screens/TeamDetailScreen.kt")
        assertTrue(teamSrc.contains("listOf(\"概览\", \"赛程\", \"数据\", \"阵容\", \"薪资\", \"队史\")"))
        val whenIdx = teamSrc.indexOf("when (vm.selectedTab)")
        assertTrue(whenIdx >= 0)
        val whenEnd = teamSrc.indexOf("\n                }\n", whenIdx)
        val whenBlock = teamSrc.substring(whenIdx, if (whenEnd > whenIdx) whenEnd else teamSrc.length)
        assertFalse(whenBlock.contains("else ->"))
        assertTrue(whenBlock.contains("0 -> TeamOverviewTab("))
        assertTrue(whenBlock.contains("1 -> TeamScheduleTab("))
        assertTrue(whenBlock.contains("2 -> TeamDataTab("))
        assertTrue(whenBlock.contains("3 -> TeamRosterTab("))
        assertTrue(whenBlock.contains("4 -> TeamSalaryTab("))
        assertTrue(whenBlock.contains("5 -> TeamHeritageTab("))

        val playerSrc = readMainSource("com/yiyu/app/ui/screens/PlayerDetailScreen.kt")
        assertFalse(playerSrc.contains("ShotChartMath.zoneCounts"))
        assertFalse(playerSrc.contains("item(key = \"pd_season_type_seg\""))
        assertFalse(playerSrc.contains("Stroke(width = 2.2f * s"))
        assertTrue(playerSrc.contains("PlayerTeamExtraLogic.HEAT_ZONE_DIVIDERS"))
        assertTrue(playerSrc.contains("isPlayoff = false,"))
        val saCardStart = playerSrc.indexOf("private fun SeasonAveragesCard(")
        val saCardEnd = playerSrc.indexOf("private fun ", saCardStart + 30)
        val saCardBody = playerSrc.substring(saCardStart, if (saCardEnd > saCardStart) saCardEnd else playerSrc.length)
        assertTrue(saCardBody.contains("vm.setSeasonType(type)"))

        val teamExtraSrc = readMainSource("com/yiyu/app/ui/screens/TeamExtraTabs.kt")
        val paStart = teamExtraSrc.indexOf("private fun TeamPlayerAvgCard(")
        val paEnd = teamExtraSrc.indexOf("private fun TeamByteamCard(")
        val paBody = teamExtraSrc.substring(paStart, paEnd)
        assertFalse(paBody.contains("ExtSeasonDropdown"))
        assertFalse(paBody.contains("selectPaYear"))
        assertTrue(paBody.contains("当前赛季季后赛暂无场均数据"))

        val teamDetailSrc = readMainSource("com/yiyu/app/ui/screens/TeamDetailScreen.kt")
        assertTrue(teamDetailSrc.contains("TeamDetailLogic.findTodaySchedulePosition(scheduleMonths)"))
        assertTrue(playerSrc.contains("listOf(\"概览\", \"数据\", \"热图\", \"生涯\", \"薪资\")"))
        val pWhenStart = playerSrc.indexOf("when (vm.selectedTab)")
        assertTrue(pWhenStart >= 0)
        val pWhenEnd = playerSrc.indexOf("else -> Unit", pWhenStart)
        assertTrue(pWhenEnd > pWhenStart)
        val pWhenBlock = playerSrc.substring(pWhenStart, pWhenEnd)
        fun segOf(tag: String): String {
            val marker = "\n                    $tag"
            val mPos = pWhenBlock.indexOf(marker)
            assertTrue("branch missing: $tag", mPos >= 0)
            val sIdx = mPos + 1
            val nextMarkers = listOf("\n                    0 ->", "\n                    1 ->", "\n                    2 ->", "\n                    3 ->", "\n                    4 ->")
                .map { m -> pWhenBlock.indexOf(m, sIdx + tag.length) }
                .filter { it > sIdx }
            val endIdx = nextMarkers.minOrNull() ?: pWhenBlock.length
            return pWhenBlock.substring(sIdx, endIdx)
        }
        val seg0 = segOf("0 ->")
        assertTrue(seg0.indexOf("item(key = \"pd_header\"") < seg0.indexOf("item(key = \"pd_avg\""))
        assertTrue(seg0.indexOf("item(key = \"pd_avg\"") < seg0.indexOf("item(key = \"pd_trend\""))
        assertTrue(seg0.indexOf("item(key = \"pd_trend\"") < seg0.indexOf("item(key = \"pd_recent\""))
        val seg1 = segOf("1 ->")
        assertTrue(seg1.contains("item(key = \"pd_data_filter\""))
        assertTrue(seg1.contains("item(key = \"pd_data_basic\""))
        assertTrue(seg1.contains("item(key = \"pd_data_adv\""))
        assertTrue(seg1.contains("item(key = \"pd_season_games_preview\""))
        val seg2 = segOf("2 ->")
        assertTrue(seg2.contains("item(key = \"pd_shot\""))
        assertFalse(seg2.contains("item(key = \"pd_salary\""))
        assertFalse(seg2.contains("item(key = \"pd_career\""))
        val seg3 = segOf("3 ->")
        val cIdxInCareer = seg3.indexOf("item(key = \"pd_career\"")
        val maxIdxInCareer = seg3.indexOf("item(key = \"pd_career_max\"")
        val totalIdxInCareer = seg3.indexOf("item(key = \"pd_career_total\"")
        val honIdxInCareer = seg3.indexOf("item(key = \"pd_honors\"")
        assertTrue(cIdxInCareer >= 0 && maxIdxInCareer > cIdxInCareer && totalIdxInCareer > maxIdxInCareer && honIdxInCareer > totalIdxInCareer)
        val seg4 = segOf("4 ->")
        assertTrue(seg4.contains("item(key = \"pd_salary\""))
        val ctStart = playerSrc.indexOf("private fun CareerTableCard(")
        assertTrue(ctStart >= 0)
        val ctEnd = playerSrc.indexOf("@Composable", ctStart + 30)
        val ctBody = playerSrc.substring(ctStart, if (ctEnd > ctStart) ctEnd else playerSrc.length)
        assertTrue(ctBody.contains("stageLabel: String"))
        assertTrue(ctBody.contains("\$stageLabel"))
        assertTrue(playerSrc.contains("clipRect(left = 0f, top = 0f, right = 750f * s, bottom = 616f * s)"))

        val vmSrc = readMainSource("com/yiyu/app/ui/state/PlayerTeamDetailViewModels.kt")
        assertTrue(vmSrc.contains("i.coerceIn(0, 6)"))

        val repoSrc = readMainSource("com/yiyu/app/data/AppRepository.kt")
        assertTrue(repoSrc.contains("\"player_team_ext_cache\""))

        val logicSrc = readMainSource("com/yiyu/app/data/PlayerTeamExtraLogic.kt")
        assertFalse(logicSrc.contains("import android."))
        assertFalse(logicSrc.contains("import androidx."))
        assertFalse(logicSrc.contains("java.time"))
        val factsSrc = readMainSource("com/yiyu/app/data/NbaTeamHistoryFacts.kt")
        assertFalse(factsSrc.contains("import android."))
        assertFalse(factsSrc.contains("java.time"))
    }
}
