package com.yiyu.app

import com.yiyu.app.data.OfflineBannerLogic
import com.yiyu.app.data.PlayerTeamExtraLogic
import com.yiyu.app.data.TradeHubEntry
import com.yiyu.app.data.TradeHubLogic
import com.yiyu.app.poster.buildTeamTradeSummaryData
import com.yiyu.app.poster.computeTeamTradeSummaryLayout
import com.yiyu.app.poster.teamTradeAssetLines
import com.yiyu.app.poster.teamTradeItemHeight
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardTradeOfflineBatchTest {
    private fun readMain(rel: String): String {
        val candidates = listOf(
            File("app/src/main/java/$rel"),
            File("src/main/java/$rel"),
            File("../app/src/main/java/$rel"),
        )
        return candidates.first { it.exists() }.readText(Charsets.UTF_8)
    }

    private fun bjMs(text: String): Long {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA)
        sdf.timeZone = TimeZone.getTimeZone("Asia/Shanghai")
        return sdf.parse(text)!!.time
    }

    @Test
    fun byteamBoardMetricsSortAndFormat() {
        val map = mapOf("avgPoints" to 118.6, "avgPointsDifferential" to 4.2, "gamesPlayed" to 20.0, "fieldGoalPct" to 47.34)
        assertEquals(114.4, PlayerTeamExtraLogic.byteamMetricValue(map, "pointsAgainst")!!, 0.001)
        assertEquals("114.4", PlayerTeamExtraLogic.formatByteamBoardValue(map, "pointsAgainst"))
        assertEquals("47.3%", PlayerTeamExtraLogic.formatByteamBoardValue(map, "fieldGoalPct"))
        assertEquals("+4.2", PlayerTeamExtraLogic.formatByteamBoardValue(map, "avgPointsDifferential"))
        assertEquals("20", PlayerTeamExtraLogic.formatByteamBoardValue(map, "gamesPlayed"))
        assertEquals("—", PlayerTeamExtraLogic.formatByteamBoardValue(emptyMap(), "avgPoints"))
        assertEquals(12, PlayerTeamExtraLogic.BYTEAM_BOARD_SORT_KEYS.size)

        val maps = mapOf(
            "a" to mapOf("gamesPlayed" to 10.0, "avgPoints" to 110.0, "avgTurnovers" to 15.0),
            "b" to mapOf("gamesPlayed" to 10.0, "avgPoints" to 115.0, "avgTurnovers" to 12.0),
            "c" to mapOf("gamesPlayed" to 10.0, "avgPoints" to 120.0, "avgTurnovers" to 15.0),
            "d" to mapOf("gamesPlayed" to 0.0, "avgPoints" to 200.0, "avgTurnovers" to 1.0),
            "e" to mapOf("gamesPlayed" to 10.0, "avgPoints" to 105.0),
        )
        val desc = PlayerTeamExtraLogic.sortByteamTeamIds(maps, "avgPoints", ascending = false)
        assertEquals(listOf("c", "b", "a", "e"), desc)
        val ascTo = PlayerTeamExtraLogic.sortByteamTeamIds(maps, "avgTurnovers", ascending = true)
        assertEquals(listOf("b", "c", "a", "e"), ascTo)
        val descTo = PlayerTeamExtraLogic.sortByteamTeamIds(maps, "avgTurnovers", ascending = false)
        assertEquals("e", descTo.last())

        val fixtureRaw = File("app/src/test/resources/fixtures/byteam_lakers_sample.json")
        val fixtureFile = listOf(fixtureRaw, File("src/test/resources/fixtures/byteam_lakers_sample.json"), File("../app/src/test/resources/fixtures/byteam_lakers_sample.json")).first { it.exists() }
        val parsed = PlayerTeamExtraLogic.parseByteamStatsMaps(fixtureFile.readText(Charsets.UTF_8))
        assertEquals(30, parsed.size)
        val topSorted = PlayerTeamExtraLogic.sortByteamTeamIds(parsed, "avgPoints", ascending = false)
        assertEquals(30, topSorted.size)
        val maxPts = parsed.filterValues { (it["gamesPlayed"] ?: 0.0) > 0.0 }.maxOf { it.value["avgPoints"] ?: 0.0 }
        assertEquals(maxPts, parsed[topSorted.first()]!!["avgPoints"]!!, 0.001)
    }

    @Test
    fun tradeDeadlineCountdownLogic() {
        assertEquals(42, TradeHubLogic.daysUntilTradeDeadline(bjMs("2027-01-01 12:00"), "2027-02-12"))
        assertEquals(0, TradeHubLogic.daysUntilTradeDeadline(bjMs("2027-02-12 08:00"), "2027-02-12"))
        assertNull(TradeHubLogic.daysUntilTradeDeadline(bjMs("2027-02-13 00:30"), "2027-02-12"))
        assertEquals("今天截止", TradeHubLogic.tradeDeadlineLabel(0))
        assertEquals("还剩 42 天", TradeHubLogic.tradeDeadlineLabel(42))
        assertEquals("", TradeHubLogic.tradeDeadlineLabel(null))
        assertEquals(30, TradeHubLogic.quickTrackTeamPool().size)
        assertEquals(30, TradeHubLogic.quickTrackTeamPool().map { it.first }.toSet().size)
        assertTrue(TradeHubLogic.quickTrackTeamPool().all { it.first.startsWith("nba:") && it.third?.startsWith("https://") == true })
    }

    private fun tx(id: String, aKey: String, bKey: String, aGets: List<String>, bGets: List<String>, time: Long, type: String = "trade") =
        TradeHubEntry(
            id = id, entryType = type, timeMs = time, kindLabel = type,
            teamAKey = aKey, teamACn = if (aKey == "nba:LAL") "湖人" else "队$aKey", teamAGets = aGets,
            teamBKey = bKey, teamBCn = if (bKey == "nba:LAL") "湖人" else "队$bKey", teamBGets = bGets,
            relatedTeamKeys = listOf(aKey, bKey),
        )

    @Test
    fun teamTradeSummaryDataMappingAndLayout() {
        val trades = listOf(
            tx("t1", "nba:LAL", "nba:BOS", listOf("湖人得到A"), listOf("凯尔特人得到A"), bjMs("2026-12-31 10:00")),
            tx("t2", "nba:BOS", "nba:LAL", listOf("凯尔特人筹码B"), listOf("湖人右列得到B"), bjMs("2027-01-01 11:00")),
            tx("t3", "nba:LAL", "nba:GSW", listOf("湖人得到C"), listOf("勇士得到C"), bjMs("2026-12-31 18:00")),
            tx("t4", "nba:NOP", "nba:MEM", listOf("鹈鹕筹码"), listOf("灰熊筹码"), bjMs("2027-01-01 12:00")),
            tx("o1", "nba:LAL", "nba:OTHER", emptyList(), emptyList(), bjMs("2026-12-30 10:00"), type = "official_other"),
        )
        val shams = listOf(
            TradeHubEntry(id = "s1", entryType = "shams", timeMs = bjMs("2027-01-01 09:00"), kindLabel = "流言", rawText = "Lakers rumor raw", relatedTeamKeys = listOf("nba:LAL")),
            TradeHubEntry(id = "s2", entryType = "shams", timeMs = bjMs("2026-12-31 09:00"), kindLabel = "流言", rawText = "Second raw", relatedTeamKeys = listOf("nba:LAL")),
            TradeHubEntry(id = "s3", entryType = "shams", timeMs = bjMs("2027-01-01 10:00"), kindLabel = "流言", rawText = "Noise rumor", relatedTeamKeys = listOf("nba:BOS")),
        )
        val translations = mapOf("s1" to "湖人中文爆料译文")
        val spec = buildTeamTradeSummaryData("nba:LAL", "湖人", null, trades, shams, translations, daysLeft = 42, maxTrades = 2, maxShams = 3)
        assertNotNull(spec)
        spec!!
        assertEquals(3, spec.tradeCount)
        assertEquals(1, spec.officialCount)
        assertEquals(2, spec.shamsCount)
        assertEquals(2, spec.trades.size)
        assertEquals(listOf("湖人右列得到B"), spec.trades[0].bGets)
        assertEquals(listOf("凯尔特人筹码B"), spec.trades[0].aGets)
        assertEquals("湖人", spec.trades[0].bCn)
        assertEquals(listOf("湖人得到C"), spec.trades[1].aGets)
        assertEquals(2, spec.rumors.size)
        assertTrue(spec.rumors[0].isTranslated && spec.rumors[0].text == "湖人中文爆料译文")
        assertFalse(spec.rumors[1].isTranslated && spec.rumors[1].text == "湖人中文爆料译文")
        assertEquals("Second raw", spec.rumors[1].text)
        assertTrue(spec.anyTranslated)
        assertTrue(spec.trades.all { it.dateLabel.contains("年") && it.aCn.isNotEmpty() })

        val noZh = buildTeamTradeSummaryData("nba:LAL", "湖人", null, trades, shams, emptyMap(), null)!!
        assertFalse(noZh.anyTranslated)
        assertNull(buildTeamTradeSummaryData("nba:LAL", "湖人", null, listOf(trades[4]), emptyList(), emptyMap(), null))
        assertNull(buildTeamTradeSummaryData("nba:NYK", "尼克斯", null, listOf(trades[4]), emptyList(), emptyMap(), null))

        assertEquals(4, teamTradeAssetLines(listOf("a", "b", "c", "d")).size)
        assertEquals("等 1 项", teamTradeAssetLines(listOf("a", "b", "c", "d")).last())
        assertEquals(listOf("a"), teamTradeAssetLines(listOf(" a ", " ")))
        assertEquals(176, teamTradeItemHeight(1))
        assertEquals(326, teamTradeItemHeight(4))

        val lNoRum = computeTeamTradeSummaryLayout(listOf(176, 226), false, emptyList())
        val lWithRum = computeTeamTradeSummaryLayout(listOf(176, 226), false, listOf(2, 3))
        val rumorsH = 76 + (2 * 46) + (3 * 46) + 1 * 24 + 24
        assertNull(lNoRum.rumorsBox)
        assertNotNull(lWithRum.rumorsBox)
        assertEquals(rumorsH + 32, lWithRum.canvasHeight - lNoRum.canvasHeight)

        val lNoTrade = computeTeamTradeSummaryLayout(emptyList(), false, listOf(1))
        assertNull(lNoTrade.tradesBox)
        val lastBottom = lWithRum.rumorsBox!!.bottom
        assertEquals(78, lWithRum.footerY - lastBottom)
        assertEquals(lWithRum.footerY + 76 + 28, lWithRum.cardBottom)
        assertEquals(lWithRum.cardBottom + 36, lWithRum.canvasHeight)
        assertTrue(lWithRum.canvasHeight < 2400)
    }

    @Test
    fun offlineMessageAndSourceGuards() {
        assertEquals("", OfflineBannerLogic.offlineBannerMessage(true, true, bjMs("2027-01-01 09:08")))
        assertEquals("", OfflineBannerLogic.offlineBannerMessage(false, false, bjMs("2027-01-01 09:08")))
        assertEquals("离线模式 · 缓存更新于 09:08", OfflineBannerLogic.offlineBannerMessage(false, true, bjMs("2027-01-01 09:08")))
        assertEquals("离线模式 · 展示本地缓存", OfflineBannerLogic.offlineBannerMessage(false, true, 0L))

        val ld = readMain("com/yiyu/app/ui/screens/LeagueDataScreen.kt")
        assertTrue(ld.contains("ld_board_type_seg") && ld.contains("if (vm.teamBoardMode == 0)"))
        val segS = ld.indexOf("item(key = \"ld_ath_seg\"")
        val segE = ld.indexOf("item(key = \"ld_ath_table\"", segS)
        assertTrue(segS >= 0 && segE > segS)
        assertFalse(ld.substring(segS, segE).contains("animateScrollToItem"))
        val boardStart = ld.indexOf("private fun TeamByteamBoardCard(")
        assertTrue(boardStart >= 0)
        val boardSlice = ld.substring(boardStart)
        assertTrue(boardSlice.contains("standingsHorizontalDragGuard") && boardSlice.contains("horizontalScroll(hScroll)"))

        val th = readMain("com/yiyu/app/ui/screens/TradeHubScreen.kt")
        for (k in listOf("th_seg", "th_trade_sim_entry", "th_partial_err", "th_skeleton", "th_all_error", "th_empty_filter", "th_empty")) {
            assertTrue("missing key $k", th.contains("item(key = \"$k\""))
        }
        val simIdx = th.indexOf("item(key = \"th_trade_sim_entry\"")
        for (k in listOf("th_deadline_bar", "th_team_quick_strip", "th_team_summary_card")) {
            val idx = th.indexOf("item(key = \"$k\"")
            assertTrue("key order $k", idx > simIdx)
        }
        assertTrue(readMain("com/yiyu/app/ui/state/TradeHubViewModel.kt").contains("fun toggleSingleTeamKey("))

        val renderer = readMain("com/yiyu/app/poster/TeamTradeSummaryPosterRenderer.kt")
        assertTrue(renderer.contains("dark: Boolean = false") && renderer.contains("loadAllImages"))
        val specSrc = readMain("com/yiyu/app/poster/TeamTradeSummarySpec.kt")
        assertFalse(specSrc.contains("import android"))
        assertFalse(specSrc.contains("java.time"))
        assertFalse(specSrc.contains("import " + "org." + "json"))

        val ms = readMain("com/yiyu/app/ui/MainShell.kt")
        assertTrue(ms.contains("registerDefaultNetworkCallback") && ms.contains("unregisterNetworkCallback"))
        assertTrue(readMain("com/yiyu/app/data/AppRepository.kt").contains("lastNetSuccessAtMs"))

        val appRoot = readMain("com/yiyu/app/AppRoot.kt")
        assertEquals(17, appRoot.split("transition = if (reduceMotion) NavTransitions.None else detailExpansion").size - 1)
        val m3 = "material" + "3"
        val forbidden = listOf("Money" + "line", m3, "Material" + "Theme", "rec" + "ycle(")
        for (s in listOf(specSrc, renderer)) {
            for (w in forbidden) assertFalse(s.contains(w))
        }
    }
}
