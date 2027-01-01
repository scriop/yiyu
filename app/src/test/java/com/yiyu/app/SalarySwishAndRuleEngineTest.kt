package com.yiyu.app

import com.yiyu.app.data.SwPlayer
import com.yiyu.app.data.SwTeamAsset
import com.yiyu.app.data.SalarySwishParser
import com.yiyu.app.data.TradeRuleEngine
import com.yiyu.app.data.normalizeTradeAssetRefreshHours
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SalarySwishAndRuleEngineTest {
    private fun readMain(rel: String): String {
        val candidates = listOf(
            File("app/src/main/java/$rel"),
            File("src/main/java/$rel"),
            File("../app/src/main/java/$rel"),
        )
        return candidates.first { it.exists() }.readText(Charsets.UTF_8)
    }

    private fun moneyCells(amount: String): String {
        val pad = "<td>Roster</td><td>Draft</td><td>28</td><td>SF</td><td>Max</td>"
        return pad + "<td>$amount</td>" + "<td>$0</td><td>-</td><td>-</td><td>-</td>"
    }

    private fun sampleHtml(): String {
        val head = "<table><thead><tr><th>Standard Roster (2 - $30,000,000)</th><th>Status</th><th>Acquired</th><th>Age</th><th>Pos</th><th>Terms</th><th>2026-27</th><th>2027-28</th></tr></thead><tbody>"
        val r1 = "<tr><td>Tatum, Jayson</td>${moneyCells("$20,000,000$20,000,000")}</tr>"
        val r2 = "<tr><td>Looney, Kevon</td>${moneyCells("$10,000,000")}</tr>"
        val rTotal = "<tr><td>TOTAL</td>${moneyCells("$30,000,000")}</tr>"
        return head + r1 + r2 + rTotal + "</tbody></table>" + summaryHtml() + draftHtml()
    }

    private fun summaryHtml(): String {
        return """
            <div>HARD CAPPED : 1st Apron ROSTER SIZE: 14/15 TWO-WAY CONTRACTS: 3/3</div>
            <table><tbody>
            <tr><td>Dead</td><td>APRON ROOM</td><td>$1,000</td></tr>
            <tr><td></td><td>ROSTER CAP HIT</td><td>$30,000,000</td><td>$30,000,000</td></tr>
            <tr><td>DEAD CAP HIT</td><td>$2,000,000</td></tr>
            <tr><td>HOLDS</td><td>$1,500,000</td></tr>
            <tr><td>CAP ROOM</td><td>-${'$'}0</td></tr>
            <tr><td>CAP</td><td>$164,961,000</td></tr>
            <tr><td>LUXURY TAX</td><td>$200,428,000</td></tr>
            <tr><td>APRON</td><td>$209,015,000</td></tr>
            <tr><td>2ND APRON</td><td>$221,686,000</td></tr>
            </tbody></table>
            <table><thead><tr><th>Player</th><th>Remaining</th><th>End Date</th></tr></thead><tbody>
            <tr><td>TPE A</td><td>5,000,000</td><td>Feb 5, 2099</td></tr>
            <tr><td>TPE B</td><td>9,000,000</td><td>Jan 2, 2020</td></tr>
            </tbody></table>
        """.trimIndent()
    }

    private fun draftHtml(): String {
        return """
            <table id="sw_teamProfile__draftTable"><thead><tr><th>Draft</th><th>2027</th><th>2028</th></tr></thead><tbody>
            <tr><td>Round 1</td>
              <td><div class="rel d_pick"><img src="https://cdn.salaryswish.com/images/logos/celtics.svg" alt="Logo of the Boston Celtics"/></div></td>
              <td>
                <div class="q" title="Conditional pick. A conditional pick protected 1-16 to convey."><a href="/draft/2028?pick=11"><div class="rel d_pick"><img src="https://cdn.salaryswish.com/images/logos/lakers.svg" alt="Logo of the Los Angeles Lakers"/></div></a></div>
                <div class="q" title="Pick traded away on Jul 6, 2024."><a href="/draft/2028?pick=12"><div class="rel d_pick d_pick_traded"><img src="https://cdn.salaryswish.com/images/logos/nets.svg" alt="Logo of the Brooklyn Nets"/></div></a></div>
              </td>
            </tr>
            </tbody></table>
        """.trimIndent()
    }

    private fun nowFixed(): Long = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse("2027-01-01")!!.time

    private fun baseAsset(teamId: String, capHit: Long, hard: Int): SwTeamAsset = SwTeamAsset(
        espnTeamId = teamId, slug = "t$teamId", fetchedAtMs = 0L,
        rosterCapHit = capHit, deadCapHit = 0L, holds = 0L,
        capLine = 164_961_000L, taxLine = 200_428_000L,
        firstApron = 209_015_000L, secondApron = 221_686_000L,
        hardCapLevel = hard,
        players = listOf(SwPlayer(id = "p$teamId", firstLastEn = "Player $teamId", salary = 0L)),
    )

    @Test
    fun parserRosterCapsPicksAndInvalidGuards() {
        val now = nowFixed()
        val a = SalarySwishParser.parse(sampleHtml(), "2", "celtics", now)
        assertNotNull(a)
        a!!
        assertEquals(2, a.players.size)
        val names = a.players.map { it.firstLastEn }.toSet()
        assertTrue(names.contains("Jayson Tatum") && names.contains("Kevon Looney"))
        assertTrue(a.players.all { it.salary > 0L })
        assertEquals(30_000_000L, a.players.sumOf { it.salary })
        assertEquals(30_000_000L, a.rosterCapHit)
        assertEquals(2_000_000L, a.deadCapHit)
        assertEquals(32_000_000L, a.basePayroll)
        assertEquals(1, a.hardCapLevel)
        assertEquals(3, a.twoWayCount)
        assertEquals(209_015_000L, a.firstApron)
        assertEquals(221_686_000L, a.secondApron)
        assertEquals(1, a.tpeLines.size)

        assertEquals(3, a.picks.size)
        assertEquals(1, a.picks.count { it.tradedAway })
        val condPick = a.picks.first { it.conditionTag.contains("前16保护") }
        assertEquals("湖人", condPick.originShortCn)
        assertFalse(condPick.tradedAway)
        assertEquals(3, a.picks.map { it.key }.toSet().size)

        val declared14 = sampleHtmlReplaceDecl14()
        assertNull(SalarySwishParser.parse(declared14, "2", "celtics", now))
        assertNull(SalarySwishParser.parse("<html><body>empty</body></html>", "2", "celtics", now))
        assertEquals("sixers", SalarySwishParser.slugFor("nba:PHI", "20"))
        assertEquals("trailblazers", SalarySwishParser.slugFor("nba:POR", "22"))
        assertEquals("wizards", SalarySwishParser.slugFor(null, "27"))
        assertEquals("lakers", SalarySwishParser.slugFor(null, "13"))
    }

    private fun sampleHtmlReplaceDecl14(): String = sampleHtml().replace("Standard Roster (2", "Standard Roster (14")

    @Test
    fun shouldFetchNetworkByHours() {
        val now = nowFixed()
        assertFalse(SalarySwishParser.shouldFetchNetwork(now, now - 2 * 3_600_000L, 12, false))
        assertTrue(SalarySwishParser.shouldFetchNetwork(now, now - 13 * 3_600_000L, 12, false))
        assertTrue(SalarySwishParser.shouldFetchNetwork(now, now - 1_000L, 0, false))
        assertTrue(SalarySwishParser.shouldFetchNetwork(now, now - 1_000L, 12, true))
        assertTrue(SalarySwishParser.shouldFetchNetwork(now, 0L, 12, false))
    }

    @Test
    fun matchTiersAndAggregationRules() {
        val a = TradeRuleEngine.evaluateMatch(190_000_000L, 9_100_000L, 18_450_000L, 0, 164_961_000L, 209_015_000L, 221_686_000L)
        assertEquals(18_450_000L, a.maxIncoming)
        assertTrue(a.passed)
        val b = TradeRuleEngine.evaluateMatch(190_000_000L, 9_100_001L, 18_200_001L, 0, 164_961_000L, 209_015_000L, 221_686_000L)
        assertEquals(9_100_001L + 9_100_000L, b.maxIncoming)
        val c = TradeRuleEngine.evaluateMatch(190_000_000L, 35_200_001L, 35_200_001L + 35_200_001L / 4 + 250_000L, 0, 164_961_000L, 209_015_000L, 221_686_000L)
        assertEquals(35_200_001L + 35_200_001L / 4 + 250_000L, c.maxIncoming)
        assertTrue(c.passed)
        val roomOnly = TradeRuleEngine.evaluateMatch(154_961_000L, 4_000_000L, 9_100_000L, 0, 164_961_000L, 209_015_000L, 221_686_000L)
        assertEquals(10_100_000L, roomOnly.maxIncoming)
        assertEquals("帽下空间吸纳", roomOnly.tierLabel)
        val apr1 = TradeRuleEngine.evaluateMatch(200_000_000L, 10_000_000L, 21_000_000L, 1, 164_961_000L, 209_015_000L, 221_686_000L)
        assertEquals(10_000_000L, apr1.maxIncoming)
        assertFalse(apr1.passed)
        val apr2 = TradeRuleEngine.evaluateMatch(222_000_000L, 12_000_000L, 14_000_000L, 2, 164_961_000L, 209_015_000L, 221_686_000L)
        assertEquals(12_000_000L, apr2.maxIncoming)
        assertFalse(apr2.passed)

        assertFalse(TradeRuleEngine.canMatchWithoutAggregation(listOf(15_000_000L, 15_000_000L), listOf(28_000_000L)))
        assertTrue(TradeRuleEngine.canMatchWithoutAggregation(listOf(20_000_000L, 13_000_000L), listOf(14_000_000L, 10_000_000L)))
        assertFalse(TradeRuleEngine.canMatchWithoutAggregation(listOf(20_000_000L, 5_000_000L), listOf(14_000_000L, 10_000_000L)))
        assertTrue(TradeRuleEngine.canMatchWithoutAggregation(emptyList(), listOf(10_000_000L)).not())
        assertTrue(TradeRuleEngine.canMatchWithoutAggregation(listOf(5_000_000L), emptyList()))
    }

    @Test
    fun doubleRedDesignExampleMath() {
        val la = baseAsset("2", 198_722_406L, 1)
        val ra = baseAsset("13", 202_442_622L, 1)
        val lp = listOf(SwPlayer(id = "a1", firstLastEn = "A One", salary = 18_616_072L))
        val rp = listOf(SwPlayer(id = "b1", firstLastEn = "B Two", salary = 8_449_421L))
        val ev = TradeRuleEngine.evaluateTrade(
            la, ra, lp, setOf("a1"), rp, setOf("b1"), emptyList(), emptyList(), null, null, nowFixed(),
        )
        assertEquals(188_555_755L, ev.postA)
        assertEquals(212_609_273L, ev.postB)
        assertTrue(ev.badCount >= 2)
        val ma = ev.items.first { it.key == "match_a" }
        assertEquals(0, ma.level)
        val mRes = TradeRuleEngine.evaluateMatch(198_722_406L, 18_616_072L, 8_449_421L, 1)
        assertEquals(27_716_072L, mRes.maxIncoming)
        assertEquals(8, ev.items.size)
        assertEquals(listOf("match_a", "hard_a", "match_b", "hard_b", "agg_2nd", "window_stepien", "roster_size", "pick_cond"), ev.items.map { it.key })
        assertFalse(ev.failReasonsForPoster.isEmpty())
    }

    @Test
    fun settingsHoursSourcesAndPureFileGuards() {
        assertEquals(0, normalizeTradeAssetRefreshHours(0))
        assertEquals(6, normalizeTradeAssetRefreshHours(6))
        assertEquals(24, normalizeTradeAssetRefreshHours(24))
        assertEquals(12, normalizeTradeAssetRefreshHours(5))
        val ss = readMain("com/yiyu/app/data/SettingsStore.kt")
        assertTrue(ss.contains("val tradeAssetRefreshHours: Int = 12"))
        assertTrue(ss.contains("prefs.getInt(\"tradeAssetRefreshHours\", 12)"))
        assertTrue(ss.contains(".putInt(\"tradeAssetRefreshHours\", next.tradeAssetRefreshHours)"))
        assertTrue(ss.contains("fun setTradeAssetRefreshHours(hours: Int)"))
        val ds = readMain("com/yiyu/app/ui/screens/SettingsAndAboutScreens.kt")
        assertTrue(ds.contains("ds_card_trade_sim") && ds.contains("ds_card_update_local"))
        assertTrue(ds.contains("SalarySwish") && ds.contains("MyMemory"))
        val prefixes = listOf("import and" + "roid.", "import and" + "roidx.", "import java." + "time", "import " + "org." + "json")
        for (rel in listOf("com/yiyu/app/data/SalarySwishParser.kt", "com/yiyu/app/data/TradeRuleEngine.kt", "com/yiyu/app/poster/TradeSimPosterSpec.kt")) {
            val src = readMain(rel)
            for (bp in prefixes) assertFalse(rel + bp, src.contains(bp))
            for (w in listOf("Money" + "line", "material" + "3", "Material" + "Theme", "rec" + "ycle(")) assertFalse(rel + w, src.contains(w))
        }
    }

    @Test
    fun tradeSimShareDialogDefaultEmptyAndNbaLabelGuard() {
        val tsScreen = readMain("com/yiyu/app/ui/screens/TradeSimScreen.kt")
        assertTrue(tsScreen.contains("PosterPreviewDialog("))
        assertTrue(tsScreen.contains("title = \"交易模拟海报\""))
        assertFalse(tsScreen.contains("2023 CBA"))
        assertTrue(tsScreen.contains("NBA 劳资协议"))

        val vmSrc = readMain("com/yiyu/app/ui/state/TradeSimViewModel.kt")
        assertTrue(vmSrc.contains("var leftId by mutableStateOf(\"\")"))
        assertTrue(vmSrc.contains("var rightId by mutableStateOf(\"\")"))
        assertTrue(vmSrc.contains("if (targetId.isBlank())"))

        val hub = readMain("com/yiyu/app/ui/screens/TradeHubScreen.kt")
        assertTrue(hub.contains("NBA 薪资匹配与选秀规则校验"))
        assertFalse(hub.contains("CBA 薪资匹配"))
    }

    @Test
    fun draftWordInsideRoundPickNormalizedTest() {
        val cn: (String) -> String? = { null }
        val l1 = com.yiyu.app.data.TradeHubLogic.cleanAssetList(listOf("a 2032 first-round draft pick"), cn)
        assertEquals(listOf("2032 首轮 ×1"), l1)
        assertEquals("首轮签", com.yiyu.app.data.TradeHubLogic.cleanAsset("first-round draft pick", cn))
        assertEquals("次轮签", com.yiyu.app.data.TradeHubLogic.cleanAsset("a second-round draft pick", cn))
        assertEquals(listOf("2031 次轮 ×1"), com.yiyu.app.data.TradeHubLogic.cleanAssetList(listOf("a 2031 second-round draft pick"), cn))
    }
}
