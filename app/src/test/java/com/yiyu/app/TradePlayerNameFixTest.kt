package com.yiyu.app

import com.yiyu.app.data.DiskCache
import com.yiyu.app.data.PlayerNameDictionary
import com.yiyu.app.data.TradeHubEntry
import com.yiyu.app.data.TradeHubLogic
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TradePlayerNameFixTest {

    private fun buildTxJson(): String {
        fun team(id: String, name: String, loc: String, abbr: String) = JSONObject()
            .put("id", id).put("displayName", "$loc $name").put("name", name).put("location", loc).put("abbreviation", abbr)
        val txs = JSONArray()
            .put(
                JSONObject().put("date", "2026-12-17T08:00Z")
                    .put("team", team("6", "Mavericks", "Dallas", "DAL"))
                    .put("description", "Acquired F Michael Porter Jr. and G Kriss Dunn from the Denver Nuggets for F Aaron Gordon."),
            )
            .put(
                JSONObject().put("date", "2026-11-08T08:00Z")
                    .put("team", team("23", "Kings", "Sacramento", "SAC"))
                    .put("description", "Traded G Nique Clifford to the Oklahoma City Thunder."),
            )
        return JSONObject().put("transactions", txs).toString()
    }

    @Test
    fun remapMatchesFullParseWithEnrichedDictionary() {
        val raw = buildTxJson()
        val initial = TradeHubLogic.parseTransactions(raw) { null }
        assertEquals(listOf("Michael Porter Jr", "Kriss Dunn"), initial[0].teamAGets)

        val cnMap = mapOf(
            "Michael Porter Jr" to "小迈克尔·波特",
            "Kriss Dunn" to "克里斯·邓恩",
            "Aaron Gordon" to "阿隆·戈登",
            "Nique Clifford" to "尼基尔·克利福德",
        )
        val fullReparsed = TradeHubLogic.parseTransactions(raw) { cnMap[it] }
        val remapped = initial.map { TradeHubLogic.remapTradeEntryAssets(it) { en -> cnMap[en] } }
        assertEquals(fullReparsed, remapped)
        assertEquals(listOf("小迈克尔·波特", "克里斯·邓恩"), remapped[0].teamAGets)
        assertEquals(listOf("阿隆·戈登"), remapped[0].teamBGets)

        val shams = TradeHubEntry(id = "s1", entryType = "shams", timeMs = 0L, kindLabel = "Shams", rawText = "Some text")
        assertEquals(shams, TradeHubLogic.remapTradeEntryAssets(shams) { cnMap[it] })
    }

    @Test
    fun dictionarySuffixFallbackCoversRosterKeysWithoutSuffix() {
        val dir = File(System.getProperty("java.io.tmpdir"), "trade_dict_test_${System.nanoTime()}")
        try {
            val dict = PlayerNameDictionary(DiskCache(dir))
            // Hupu roster p-text omits Jr/III suffixes (Michael Porter, Trey Murphy) and uses hyphens in cn
            dict.mergeFromEntries(
                mapOf(
                    "michaelporter" to "小迈克尔-波特",
                    "treymurphy" to "特雷-墨菲",
                    "jordanpoole" to "乔丹-普尔",
                ),
            )
            val e = TradeHubEntry(
                id = "tx1", entryType = "trade", timeMs = 0L, kindLabel = "交易达成",
                rawText = "Acquired F Michael Porter Jr. and G Jordan Poole and F Trey Murphy III from the Nets for cash.",
                teamAGets = listOf("Michael Porter Jr", "Jordan Poole", "Trey Murphy III"),
            )
            val out = TradeHubLogic.remapTradeEntryAssets(e) { dict.cnNameFor(it) }
            assertEquals(listOf("小迈克尔·波特", "乔丹·普尔", "特雷·墨菲"), out.teamAGets)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun overridesAndUntranslatedCandidatesAndCleaning() {
        val e = TradeHubEntry(
            id = "t1", entryType = "trade", timeMs = 0L, kindLabel = "交易达成",
            teamAGets = listOf("Kriss Dunn", "八村垒", "2028 首轮 ×1", "选秀权补偿", "Zeke Nnaji", "2028"),
            teamBGets = listOf("Jordan Poole", "Kriss Dunn"),
        )
        val shams = TradeHubEntry(
            id = "s1", entryType = "shams", timeMs = 0L, kindLabel = "Shams", teamAGets = listOf("English Person"),
        )
        val cands = TradeHubLogic.findUntranslatedPlayerAssets(listOf(e, shams))
        assertEquals(listOf("Kriss Dunn", "Zeke Nnaji", "Jordan Poole"), cands)

        val over = TradeHubLogic.applyTradeAssetNameOverrides(e, mapOf("Kriss Dunn" to "克里斯·邓恩"))
        assertEquals(listOf("克里斯·邓恩", "八村垒", "2028 首轮 ×1", "选秀权补偿", "Zeke Nnaji", "2028"), over.teamAGets)
        assertEquals(listOf("Jordan Poole", "克里斯·邓恩"), over.teamBGets)

        assertEquals("迈克尔·波特", TradeHubLogic.cleanPlayerNameTranslation("Michael Porter Jr", "Michael Porter（迈克尔·波特）"))
        assertEquals("德章泰·穆雷", TradeHubLogic.cleanPlayerNameTranslation("Dejounte Murray", "德章泰-穆雷"))
        assertEquals("小德里克·琼斯", TradeHubLogic.cleanPlayerNameTranslation("Derrick Jones Jr", "德里克·琼斯二世"))
        assertNull(TradeHubLogic.cleanPlayerNameTranslation("Zeke Nnaji", "Zeke Nnaji"))
        assertNull(TradeHubLogic.cleanPlayerNameTranslation("abc", "No Chinese Here"))
        assertNull(TradeHubLogic.cleanPlayerNameTranslation("abc", "德章泰 Dejounte Murray"))
        assertNull(TradeHubLogic.cleanPlayerNameTranslation("abc", null))
    }

    @Test
    fun sourcesStayPureAndGuarded() {
        val base = listOf(File("app/src/main/java"), File("src/main/java")).first { it.isDirectory }
        val logic = File(base, "com/yiyu/app/data/TradeHubLogic.kt").readText(Charsets.UTF_8)
        assertFalse(logic.contains("import android."))
        assertFalse(logic.contains("import androidx."))
        assertFalse(logic.contains("java.time"))

        val vm = File(base, "com/yiyu/app/ui/state/TradeHubViewModel.kt").readText(Charsets.UTF_8)
        assertTrue(vm.contains("startTradeNameEnrichment"))
        assertTrue(vm.contains("syncAllNbaRosterPlayerNames"))
        assertTrue(vm.contains("it.entryType == \"official_other\""))

        val repo = File(base, "com/yiyu/app/data/AppRepository.kt").readText(Charsets.UTF_8)
        assertTrue(repo.contains("trade_player_name_cache"))
        assertTrue(repo.contains("player_name_zh_v1_"))

        val banned = listOf("评" + "分", "打" + "分", "赔" + "率", "盘" + "口", "Money" + "line", "material" + "3", "Material" + "Theme", "recycle" + "(")
        for (s in listOf(logic, vm)) {
            for (b in banned) assertFalse(s.contains(b))
        }
    }
}
