package com.yiyu.app

import com.yiyu.app.data.TradeHubEntry
import com.yiyu.app.data.TradeHubLogic
import com.yiyu.app.remind.TradeAlertLogic
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TradeShamsMergeTest {

    private val adShamsText =
        "BLOCKBUSTER: The Washington Wizards are trading 10-time NBA All-Star Anthony Davis to the Golden State Warriors for Draymond Green, Kristaps Porzingis, Moses Moody and an unprotected 2032 first-round pick, sources tell ESPN."

    private val cnMap = mapOf(
        "Anthony Davis" to "安东尼·戴维斯",
        "Draymond Green" to "德雷蒙德·格林",
        "Kristaps Porzingis" to "克里斯塔普斯·波尔津吉斯",
        "Moses Moody" to "摩西·穆迪",
        "Luka Doncic" to "卢卡·东契奇",
    )
    private val cn: (String) -> String? = { cnMap[it] }

    private fun shamsJson(
        items: List<Triple<String, String, Pair<String, String>>>,
        league: String = "NBA",
    ): String {
        val feed = JSONArray()
        for ((id, text, teams) in items) {
            val cats = JSONArray()
                .put(JSONObject().put("type", "contributor").put("description", "Shams Charania"))
                .put(JSONObject().put("type", "league").put("description", league))
                .put(JSONObject().put("type", "team").put("description", teams.first))
                .put(JSONObject().put("type", "team").put("description", teams.second))
            feed.put(
                JSONObject()
                    .put("id", id)
                    .put("type", "shortstop")
                    .put("dates", JSONObject().put("created", "2026-12-29T18:23:34.057Z"))
                    .put("payload", text)
                    .put("categories", cats)
                    .put("links", JSONArray().put(JSONObject().put("rels", JSONArray().put("web")).put("href", "https://www.espn.com/story/ad-trade"))),
            )
        }
        return JSONObject()
            .put("columns", JSONArray().put(JSONObject().put("name", "middlecolumn").put("items", JSONArray().put(JSONObject().put("feed", feed)))))
            .toString()
    }

    private fun adShamsParsed(): List<TradeHubEntry> = TradeHubLogic.parseShams(
        shamsJson(listOf(Triple("ad1", adShamsText, "Golden State Warriors" to "Washington Wizards"))),
    )

    @Test
    fun realAdShamsUpgradesToTradeBucketWithStableFields() {
        val parsed = adShamsParsed()
        assertEquals(1, parsed.size)
        assertEquals("shams", parsed[0].entryType)
        assertEquals("Shams 爆料", parsed[0].kindLabel)

        val (trades, remainingShams) = TradeHubLogic.mergeTradeSources(emptyList(), parsed, cn)
        assertTrue(remainingShams.isEmpty())
        assertEquals(1, trades.size)
        val t = trades.first()
        assertEquals("trade", t.entryType)
        assertEquals("shams", t.origin)
        assertEquals("交易达成", t.kindLabel)
        assertEquals("nba:WAS", t.teamAKey)
        assertEquals("nba:GSW", t.teamBKey)
        assertEquals("奇才", t.teamACn)
        assertEquals("勇士", t.teamBCn)
        assertEquals("27", t.teamAId)
        assertEquals("9", t.teamBId)
        val logoA = t.teamALogo.orEmpty()
        val logoB = t.teamBLogo.orEmpty()
        assertEquals("https://a.espncdn.com/i/teamlogos/nba/500/was.png", logoA)
        assertEquals("https://a.espncdn.com/i/teamlogos/nba/500/gsw.png", logoB)
        assertEquals(listOf("德雷蒙德·格林", "克里斯塔普斯·波尔津吉斯", "摩西·穆迪", "2032 首轮 ×1"), t.teamAGets)
        assertEquals(listOf("安东尼·戴维斯"), t.teamBGets)
        val expectedMs = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.parse("2026-12-29T18:23:34")!!.time
        assertEquals(expectedMs, t.timeMs)
        assertTrue(t.id.startsWith("trd_"))
        assertEquals(20, t.id.length)
        assertEquals("https://www.espn.com/story/ad-trade", t.webUrl)

        val remapped = TradeHubLogic.remapTradeEntryAssets(t) { cnMap[it] }
        assertEquals(t.teamAGets, remapped.teamAGets)
        assertEquals(t.teamBGets, remapped.teamBGets)
    }

    @Test
    fun rumorVetoKeepsRumorsInShamsBucketAndNonNbaIgnored() {
        val rumors = listOf(
            "The Golden State Warriors could trade Draymond Green to the Washington Wizards for Anthony Davis, sources tell ESPN.",
            "The Los Angeles Lakers are exploring trade options involving draft picks, sources tell ESPN.",
            "Anthony Davis has requested a trade from the Washington Wizards, sources tell ESPN.",
            "The Miami Heat and Golden State Warriors are in talks on a trade for Jimmy Butler, sources tell ESPN.",
            "The Washington Wizards are trading Anthony Davis to the Golden State Warriors, though the framework could still change, sources tell ESPN.",
        )
        for (r in rumors) {
            assertFalse("rumor must not upgrade: $r", TradeHubLogic.isShamsConfirmedTrade(r))
        }
        val items = rumors.mapIndexed { i, text -> Triple("rumor_$i", text, "Golden State Warriors" to "Washington Wizards") }
        val parsed = TradeHubLogic.parseShams(shamsJson(items))
        assertEquals(rumors.size, parsed.size)
        val (trades, remainingShams) = TradeHubLogic.mergeTradeSources(emptyList(), parsed, cn)
        assertTrue(trades.isEmpty())
        assertEquals(rumors.size, remainingShams.size)
        assertTrue(remainingShams.all { it.entryType == "shams" })

        val nflOnly = TradeHubLogic.parseShams(
            shamsJson(listOf(Triple("nfl1", adShamsText, "Golden State Warriors" to "Washington Wizards")), league = "NFL"),
        )
        assertTrue(nflOnly.isEmpty())
    }

    @Test
    fun sentenceDirectionsS1S2S3AndPrefixStrip() {
        val s3 = TradeHubEntry(
            id = "sh_s3", entryType = "shams", timeMs = 1_798_000_000_000L, kindLabel = "Shams 爆料",
            rawText = "The Golden State Warriors have acquired Anthony Davis from the Washington Wizards for Draymond Green, sources tell ESPN.",
            relatedTeamKeys = listOf("nba:GSW", "nba:WAS"),
        )
        val b3 = TradeHubLogic.buildShamsTradeEntry(s3, cn)
        assertNotNull(b3)
        assertEquals("nba:GSW", b3!!.teamAKey)
        assertEquals("nba:WAS", b3.teamBKey)
        assertEquals(listOf("安东尼·戴维斯"), b3.teamAGets)
        assertEquals(listOf("德雷蒙德·格林"), b3.teamBGets)

        val s2 = TradeHubEntry(
            id = "sh_s2", entryType = "shams", timeMs = 1_798_000_000_000L, kindLabel = "Shams 爆料",
            rawText = "BREAKING: The Dallas Mavericks have traded Luka Doncic to the Los Angeles Lakers for Anthony Davis, sources tell ESPN.",
        )
        val b2 = TradeHubLogic.buildShamsTradeEntry(s2, cn)
        assertNotNull(b2)
        assertEquals("nba:DAL", b2!!.teamAKey)
        assertEquals("nba:LAL", b2.teamBKey)
        assertEquals(listOf("安东尼·戴维斯"), b2.teamAGets)
        assertEquals(listOf("卢卡·东契奇"), b2.teamBGets)
        assertFalse(b2.teamACn.contains("BREAKING"))
        assertFalse(b2.teamBCn.contains("BREAKING"))

        val b1 = TradeHubLogic.buildShamsTradeEntry(adShamsParsed().first(), cn)!!
        assertFalse(b1.teamACn.contains("BLOCKBUSTER"))
        assertFalse(b1.teamBCn.contains("BLOCKBUSTER"))
        assertFalse(b1.teamBGets.joinToString("").contains("All-Star"))
    }

    private fun officialTxJson(teamId: String, teamDisplay: String, desc: String, date: String): String {
        val loc = teamDisplay.substringBeforeLast(" ")
        val nm = teamDisplay.substringAfterLast(" ")
        val team = JSONObject()
            .put("id", teamId).put("displayName", teamDisplay).put("location", loc).put("name", nm)
            .put("abbreviation", if (teamId == "9") "GS" else "WSH")
        return JSONObject().put("transactions", JSONArray().put(JSONObject().put("date", date).put("team", team).put("description", desc))).toString()
    }

    @Test
    fun officialMergeUpgradesInPlaceAlignsByKeyAndIsIdempotent() {
        val shamsList = adShamsParsed()
        val (firstTrades, firstShams) = TradeHubLogic.mergeTradeSources(emptyList(), shamsList, cn)
        assertEquals(1, firstTrades.size)
        assertTrue(firstShams.isEmpty())
        val id0 = firstTrades.first().id
        val shamsTime = firstTrades.first().timeMs

        val officialJson = officialTxJson(
            "9",
            "Golden State Warriors",
            "Acquired Anthony Davis from the Washington Wizards in exchange for Draymond Green, Kristaps Porzingis, Moses Moody and a 2032 first-round pick and cash considerations.",
            "2026-12-30T08:00Z",
        )
        val officialList = TradeHubLogic.parseTransactions(officialJson, cn)
        assertEquals(1, officialList.size)
        assertEquals("nba:GSW", officialList.first().teamAKey)
        assertEquals("", officialList.first().origin)

        val (mergedTrades, mergedShams) = TradeHubLogic.mergeTradeSources(officialList, shamsList, cn)
        assertTrue(mergedShams.isEmpty())
        assertEquals(1, mergedTrades.size)
        val m = mergedTrades.first()
        assertEquals(id0, m.id)
        assertEquals(shamsTime, m.timeMs)
        assertEquals("shams_official", m.origin)
        assertEquals("trade", m.entryType)
        assertEquals("交易达成", m.kindLabel)
        assertEquals("https://www.espn.com/story/ad-trade", m.webUrl)

        val aSideAssets = if (m.teamAKey == "nba:WAS") m.teamAGets else m.teamBGets
        val bSideAssets = if (m.teamAKey == "nba:GSW") m.teamAGets else m.teamBGets
        assertEquals(listOf("德雷蒙德·格林", "克里斯塔普斯·波尔津吉斯", "摩西·穆迪", "2032 首轮 ×1", "现金"), aSideAssets)
        assertEquals(listOf("安东尼·戴维斯"), bSideAssets)

        val remapped = TradeHubLogic.remapTradeEntryAssets(m, cn)
        assertEquals(m.teamAGets, remapped.teamAGets)
        assertEquals(m.teamBGets, remapped.teamBGets)

        val (againTrades, againShams) = TradeHubLogic.mergeTradeSources(mergedTrades, shamsList, cn)
        assertEquals(mergedTrades.size, againTrades.size)
        assertEquals(mergedTrades, againTrades)
        assertEquals(mergedShams, againShams)

        val (shamsAgain, shamsOnlyAgain) = TradeHubLogic.mergeTradeSources(firstTrades, shamsList, cn)
        assertEquals(firstTrades.size, shamsAgain.size)
        assertEquals(firstTrades, shamsAgain)
        assertEquals(firstShams, shamsOnlyAgain)

        val farOfficial = TradeHubLogic.parseTransactions(
            officialTxJson(
                "9", "Golden State Warriors",
                "Acquired Anthony Davis from the Washington Wizards in exchange for Draymond Green.",
                "2027-01-05T08:00Z",
            ),
            cn,
        )
        val (outOfWindow, _) = TradeHubLogic.mergeTradeSources(farOfficial, shamsList, cn)
        assertEquals(2, outOfWindow.size)
        assertEquals(1, outOfWindow.count { it.origin == "shams" })
        assertEquals(1, outOfWindow.count { it.origin.isEmpty() })
    }

    @Test
    fun tradeAlertUsesMergedTradeIdWithoutDuplicatePush() {
        val shamsList = adShamsParsed()
        val shamsTrades = TradeHubLogic.mergeTradeSources(emptyList(), shamsList, cn).first
        val now = shamsTrades.first().timeMs + 3_600_000L

        val (notify1, seen1) = TradeAlertLogic.computeNewTrades(shamsTrades, emptyList(), now, isBaseline = false)
        assertEquals(listOf(shamsTrades.first().id), notify1.map { it.id })

        val officialList = TradeHubLogic.parseTransactions(
            officialTxJson(
                "27", "Washington Wizards",
                "Acquired Draymond Green from the Golden State Warriors in exchange for Anthony Davis.",
                "2026-12-30T08:00Z",
            ),
            cn,
        )
        val mergedTrades = TradeHubLogic.mergeTradeSources(officialList, shamsList, cn).first
        assertEquals("shams_official", mergedTrades.first().origin)
        assertEquals(shamsTrades.first().id, mergedTrades.first().id)

        val (notifyAfterMerge, _) = TradeAlertLogic.computeNewTrades(mergedTrades, seen1, now, isBaseline = false)
        assertTrue(notifyAfterMerge.isEmpty())

        val (notifyFreshOfficialMerge, _) = TradeAlertLogic.computeNewTrades(mergedTrades, emptyList(), now, isBaseline = false)
        assertEquals(1, notifyFreshOfficialMerge.size)
        assertTrue(notifyFreshOfficialMerge.first().origin == "shams_official")

        val (notifyBaseline, seenBaseline) = TradeAlertLogic.computeNewTrades(shamsTrades, emptyList(), now, isBaseline = true)
        assertTrue(notifyBaseline.isEmpty())
        assertTrue(shamsTrades.first().id in seenBaseline)
    }

    @Test
    fun samePairSameBeijingDayDeduplicatesShamsCandidates() {
        val followUp = "The Washington Wizards are trading Anthony Davis to the Golden State Warriors for Draymond Green and more picks, sources tell ESPN."
        val older = shamsJson(listOf(Triple("old1", adShamsText, "Golden State Warriors" to "Washington Wizards")))
            .replace("2026-12-29T18:23:34.057Z", "2026-12-29T17:00:00Z")
        val newerJson = shamsJson(listOf(Triple("new1", followUp, "Golden State Warriors" to "Washington Wizards")))
        val s1 = TradeHubLogic.parseShams(older)
        val s2 = TradeHubLogic.parseShams(newerJson)
        val merged = TradeHubLogic.mergeTradeSources(emptyList(), s1 + s2, cn)
        assertEquals(1, merged.first.size)
        assertTrue(merged.second.isEmpty())
        assertEquals(s2.first().timeMs, merged.first.first().timeMs)
    }

    @Test
    fun alertManagerAndRepositoryWiringGuards() {
        val base = listOf(java.io.File("src/main/java"), java.io.File("app/src/main/java")).first { it.isDirectory }
        val repo = java.io.File(base, "com/yiyu/app/data/AppRepository.kt").readText(Charsets.UTF_8)
        assertTrue(repo.contains("transactions?limit=100"))
        assertTrue(repo.contains(".addQueryParameter(\"limit\", \"30\")"))
        val mgr = java.io.File(base, "com/yiyu/app/remind/TradeAlertManager.kt").readText(Charsets.UTF_8)
        assertTrue(mgr.contains("loadShamsShortstops(forceRefresh = true)"))
        assertTrue(mgr.contains("mergeTradeSources"))
        assertTrue(mgr.contains("withTimeoutOrNull(22_000L)"))
    }
}
