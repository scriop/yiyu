package com.yiyu.app

import com.yiyu.app.data.DiskCache
import com.yiyu.app.data.TradeHubEntry
import com.yiyu.app.data.TradeHubLogic
import com.yiyu.app.data.TradeTranslator
import com.yiyu.app.remind.TradeAlertLogic
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TradeHubAndAlertTest {

    private fun entry(id: String, type: String, time: Long, aKey: String = "", bKey: String = "", related: List<String> = emptyList()) =
        TradeHubEntry(
            id = id,
            entryType = type,
            timeMs = time,
            kindLabel = when (type) {
                "trade" -> "交易达成"
                "shams" -> "Shams 爆料"
                else -> "官方签约"
            },
            teamAKey = aKey,
            teamBKey = bKey,
            relatedTeamKeys = related,
        )

    @Test
    fun isoParsingCoversNoSecondsAndTwoOrThreeDigitMillis() {
        assertEquals(1798444800000L, TradeHubLogic.parseIsoToMs("2026-12-28T08:00Z"))
        assertEquals(1798160739000L, TradeHubLogic.parseIsoToMs("2026-12-25T01:05:39.92Z"))
        assertEquals(1798160739000L, TradeHubLogic.parseIsoToMs("2026-12-25T01:05:39.123Z"))
        assertEquals(1798492333000L, TradeHubLogic.parseIsoToMs("2026-12-28T21:12:13.192Z"))
        assertEquals(0L, TradeHubLogic.parseIsoToMs(""))
        assertEquals(0L, TradeHubLogic.parseIsoToMs("not-a-date"))
        assertEquals(0L, TradeHubLogic.parseIsoToMs("2026-13-40T99:99Z"))
    }

    @Test
    fun teamKeyAndLogoMappingsHandleCitiesAndSlugs() {
        assertEquals("https://a.espncdn.com/i/teamlogos/nba/500/no.png", TradeHubLogic.nbaLogoUrlForKey("nba:NOP"))
        assertEquals("https://a.espncdn.com/i/teamlogos/nba/500/utah.png", TradeHubLogic.nbaLogoUrlForKey("nba:UTA"))
        assertEquals("https://a.espncdn.com/i/teamlogos/nba/500/lal.png", TradeHubLogic.nbaLogoUrlForKey("nba:LAL"))
        assertEquals("nba:BKN", TradeHubLogic.nbaTeamKeyForName("Brooklyn"))
        assertEquals("nba:NOP", TradeHubLogic.nbaTeamKeyForName("New Orleans"))
        assertEquals("nba:LAC", TradeHubLogic.nbaTeamKeyForName("L.A. Clippers"))
        assertEquals("nba:DEN", TradeHubLogic.nbaTeamKeyForName("Denver"))
    }

    @Test
    fun splitAndCleanAssetsNormalizesPicksAndPositions() {
        assertEquals(
            listOf("G A", "F B", "draft consideration"),
            TradeHubLogic.splitAssets("G A, F B, and draft consideration."),
        )
        assertEquals(
            listOf("G One", "F Two", "G Three"),
            TradeHubLogic.splitAssets("G One and F Two, G Three"),
        )
        val cnMap = mapOf("Kriss Dunn" to "克里斯·邓恩", "Rui Hachimura" to "八村塁")
        val cn: (String) -> String? = { cnMap[it] }
        assertEquals("选秀权补偿", TradeHubLogic.cleanAsset("draft consideration", cn))
        assertEquals("未来次轮签", TradeHubLogic.cleanAsset("a future second-round pick", cn))
        assertEquals("次轮签互换权", TradeHubLogic.cleanAsset("second-round pick swap", cn))
        assertEquals("次轮签", TradeHubLogic.cleanAsset("a second-round picks", cn))
        assertEquals("首轮签", TradeHubLogic.cleanAsset("first-round pick", cn))
        assertEquals("克里斯·邓恩", TradeHubLogic.cleanAsset("G Kriss Dunn", cn))
        assertEquals("Unknown Player", TradeHubLogic.cleanAsset("Fs Unknown Player", cn))
    }

    @Test
    fun parseTransactionsMergesMirrorsAndClassifiesOfficial() {
        val denTeam = JSONObject()
            .put("id", "7").put("displayName", "Denver Nuggets").put("abbreviation", "DEN")
            .put("location", "Denver").put("name", "Nuggets")
            .put("logos", JSONArray().put(JSONObject().put("href", "https://a.espncdn.com/i/teamlogos/nba/500/den.png")))
        val lacTeam = JSONObject()
            .put("id", "13").put("displayName", "LA Clippers").put("abbreviation", "LAC")
            .put("location", "Los Angeles").put("name", "Clippers")
            .put("logos", JSONArray().put(JSONObject().put("href", "https://a.espncdn.com/i/teamlogos/nba/500/lac.png")))

        val arr = JSONArray()
            .put(JSONObject().put("date", "2026-12-17T08:00Z").put("team", denTeam)
                .put("description", "Acquired G Kriss Dunn and Fs Rui Hachimura and draft consideration from the L.A. Clippers in exchange for G Aaron Gordon and Zeke Nnaji."))
            .put(JSONObject().put("date", "2026-12-17T08:00Z").put("team", lacTeam)
                .put("description", "Acquired F Aaron Gordon and F Zeke Nnaji from Denver in exchange for G Kriss Dunn and F Rui Hachimura and draft consideration."))
            .put(JSONObject().put("date", "2026-12-16T08:00Z").put("team", denTeam).put("description", "Signed G Blake Wesley."))
            .put(JSONObject().put("date", "2026-12-15T08:00Z").put("team", denTeam).put("description", "Waived G DeMar DeRozan."))
            .put(JSONObject().put("date", "2026-12-14T08:00Z").put("team", denTeam).put("description", "Fired head coach Doug Christie."))

        val list = TradeHubLogic.parseTransactions(JSONObject().put("transactions", arr).toString()) { en ->
            mapOf("Kriss Dunn" to "邓恩", "Rui Hachimura" to "八村", "Aaron Gordon" to "戈登", "Zeke Nnaji" to "纳吉")[en]
        }
        val trades = list.filter { it.entryType == "trade" }
        assertEquals(1, trades.size)
        val t = trades.first()
        assertEquals("nba:DEN", t.teamAKey)
        assertEquals("nba:LAC", t.teamBKey)
        assertEquals("7", t.teamAId)
        assertEquals("13", t.teamBId)
        assertEquals(listOf("邓恩", "八村", "选秀权补偿"), t.teamAGets)
        assertEquals(listOf("戈登", "纳吉"), t.teamBGets)
        assertEquals("交易达成", t.kindLabel)
        assertTrue(t.rawText.startsWith("Acquired"))

        val others = list.filter { it.entryType == "official_other" }
        assertEquals(3, others.size)
        assertEquals(listOf("官方签约", "官方裁减", "官方调整"), others.map { it.kindLabel })
    }

    @Test
    fun draftPickQuantitiesSummarizedAndOfficialTranslated() {
        val cnMap = mapOf("Kriss Dunn" to "克里斯·邓恩", "Dejounte Murray" to "德章泰·穆雷")
        val cn: (String) -> String? = { cnMap[it] }
        assertEquals(
            listOf("2028 首轮 ×3", "2027 次轮 ×1"),
            TradeHubLogic.cleanAssetList(
                listOf("a 2028 first-round pick", "two 2028 first-round picks", "a 2027 second-round pick"),
                cn,
            ),
        )
        assertEquals(
            listOf("2027/2029 首轮 ×2"),
            TradeHubLogic.cleanAssetList(TradeHubLogic.splitAssets("a first-round pick in 2027 and 2029"), cn),
        )
        assertEquals(
            listOf("2027/2029 次轮互换 ×2"),
            TradeHubLogic.cleanAssetList(TradeHubLogic.splitAssets("2027 and 2029 second-round pick swaps"), cn),
        )
        val dejounteLabels = TradeHubLogic.cleanAssetList(
            TradeHubLogic.splitAssets("G Dejounte Murray, a future second-round pick and a second-round pick swap"),
            cn,
        )
        assertEquals(listOf("德章泰·穆雷", "未来次轮 ×1", "次轮互换 ×1"), dejounteLabels)
        assertTrue(dejounteLabels.none { it.contains("次次") })
        assertEquals(
            listOf("首轮 ×1", "选秀权补偿", "现金"),
            TradeHubLogic.cleanAssetList(listOf("a 1st round pick", "draft consideration", "cash considerations"), cn),
        )
        // cleanAsset 单条旧签名与返回值保持兼容
        assertEquals("首轮签", TradeHubLogic.cleanAsset("first-round pick", cn))

        val vmSrc = readSource("com/yiyu/app/ui/state/TradeHubViewModel.kt")
        assertTrue(vmSrc.contains("it.entryType == \"official_other\""))
        val screenSrc = readSource("com/yiyu/app/ui/screens/TradeHubScreen.kt")
        assertTrue(screenSrc.contains("zhText = ui.translations[entry.id]"))
        assertTrue(screenSrc.contains("alignEnd = true"))
    }

    @Test
    fun tradedToOnlyPopulatesBothSidesWithoutBlankCard() {
        val sac = JSONObject()
            .put("id", "23").put("displayName", "Sacramento Kings").put("abbreviation", "SAC")
            .put("location", "Sacramento").put("name", "Kings")
        val arr = JSONArray()
            .put(JSONObject().put("date", "2026-11-08T08:00Z").put("team", sac)
                .put("description", "Traded G Nique Clifford to the Oklahoma City Thunder."))
            .put(JSONObject().put("date", "2026-11-08T08:00Z").put("team", sac)
                .put("description", "Traded G Example One to Denver Nuggets for F Example Two."))
        val list = TradeHubLogic.parseTransactions(JSONObject().put("transactions", arr).toString()) { en ->
            if (en == "Nique Clifford") "尼基尔·克利福德" else en
        }
        val trades = list.filter { it.entryType == "trade" }
        assertEquals(2, trades.size)
        val oneWay = trades.first { it.rawText.startsWith("Traded G Nique Clifford") }
        assertEquals("国王", oneWay.teamACn)
        assertEquals("送出", oneWay.teamAActionLabel)
        assertEquals("得到", oneWay.teamBActionLabel)
        assertTrue(oneWay.teamBGets.isNotEmpty())
        assertEquals(oneWay.teamAGets, oneWay.teamBGets)
        assertEquals(listOf("尼基尔·克利福德"), oneWay.teamAGets)
        assertTrue(oneWay.teamBCn.contains("雷霆"))

        val twoWayFor = trades.first { it.rawText.contains("for F Example Two") }
        assertEquals("得到", twoWayFor.teamAActionLabel)
        assertEquals("得到", twoWayFor.teamBActionLabel)
        assertTrue(twoWayFor.teamAGets.isNotEmpty() && twoWayFor.teamBGets.isNotEmpty())
        assertTrue(twoWayFor.teamAGets != twoWayFor.teamBGets)
    }

    private fun sampleShamsJson(): String {
        val catsNba = JSONArray()
            .put(JSONObject().put("type", "contributor").put("description", "Shams Charania"))
            .put(JSONObject().put("type", "league").put("description", "NBA"))
            .put(JSONObject().put("type", "team").put("description", "Denver Nuggets").put("images", JSONArray().put(JSONObject().put("href", "https://img.example/den.png"))))
            .put(JSONObject().put("type", "team").put("description", "LA Clippers"))

        val feed = JSONArray()
            .put(JSONObject()
                .put("id", "abc1").put("type", "shortstop")
                .put("dates", JSONObject().put("created", "2026-12-28T21:12:13.192Z"))
                .put("payload", "Nuggets are active on the trade market.")
                .put("categories", catsNba)
                .put("links", JSONArray()
                    .put(JSONObject().put("rels", JSONArray().put("api")).put("href", "https://api.example/1"))
                    .put(JSONObject().put("rels", JSONArray().put("web")).put("href", "https://www.espn.com/story/1"))))
            .put(JSONObject()
                .put("id", "nfl1").put("type", "shortstop")
                .put("dates", JSONObject().put("created", "2026-12-28T22:00:00Z"))
                .put("payload", "Football news.")
                .put("categories", JSONArray().put(JSONObject().put("type", "league").put("description", "NFL"))))
            .put(JSONObject()
                .put("id", "news1").put("type", "news")
                .put("dates", JSONObject().put("created", "2026-12-28T23:00:00Z"))
                .put("payload", "Long form article.")
                .put("categories", JSONArray().put(JSONObject().put("type", "league").put("description", "NBA"))))
            .put(JSONObject()
                .put("id", "abc2").put("type", "shortstop")
                .put("dates", JSONObject().put("created", "2026-12-25T01:05:39.92Z"))
                .put("payload", "Lakers monitoring guards.")
                .put("categories", JSONArray()
                    .put(JSONObject().put("type", "league").put("description", "NBA"))
                    .put(JSONObject().put("type", "team").put("description", "Los Angeles Lakers"))))

        return JSONObject()
            .put("columns", JSONArray()
                .put(JSONObject().put("name", "leftcolumn").put("items", JSONArray()))
                .put(JSONObject().put("name", "middlecolumn").put("items", JSONArray().put(JSONObject().put("feed", feed)))))
            .toString()
    }

    @Test
    fun parseShamsAndFilterSorting() {
        val list = TradeHubLogic.parseShams(sampleShamsJson())
        assertEquals(2, list.size)
        val first = list.first()
        assertEquals("sh_abc1", first.id)
        assertEquals("shams", first.entryType)
        assertEquals("Shams 爆料", first.kindLabel)
        assertEquals(1798492333000L, first.timeMs)
        assertEquals(listOf("nba:DEN", "nba:LAC"), first.relatedTeamKeys)
        assertEquals(2, first.relatedLogoUrls.size)
        assertEquals("https://img.example/den.png", first.relatedLogoUrls[0])
        assertEquals(TradeHubLogic.nbaLogoUrlForKey("nba:LAC"), first.relatedLogoUrls[1])
        assertEquals("https://www.espn.com/story/1", first.webUrl)

        val trades = listOf(
            entry("t1", "trade", 300L, aKey = "nba:DEN", bKey = "nba:LAC"),
            entry("o1", "official_other", 200L, aKey = "nba:NYK"),
            entry("t2", "trade", 100L, aKey = "nba:LAL", bKey = "nba:GSW"),
        )
        val shams = listOf(
            entry("s1", "shams", 250L, related = listOf("nba:NYK")),
            entry("s2", "shams", 50L, related = listOf("nba:LAL")),
            entry("tie_official", "trade", 250L, aKey = "nba:BOS"),
        )
        // Use deterministic non-overlapping timestamps for tie-free checks
        val cleanTrades = trades.filter { it.entryType == "trade" } + listOf(entry("o1", "official_other", 200L, aKey = "nba:NYK"))
        val cleanShams = shams.filter { it.id == "s1" || it.id == "s2" }

        val allDefault = TradeHubLogic.filterEntries(cleanTrades, cleanShams, 0, false, emptySet(), emptySet(), false)
        assertEquals(listOf("t1", "s1", "t2", "s2"), allDefault.map { it.id })
        assertTrue(allDefault.zipWithNext().all { (a, b) -> a.timeMs >= b.timeMs })

        val withOther = TradeHubLogic.filterEntries(cleanTrades, cleanShams, 0, false, emptySet(), emptySet(), true)
        assertEquals(listOf("t1", "s1", "o1", "t2", "s2"), withOther.map { it.id })

        assertEquals(listOf("t1", "t2"), TradeHubLogic.filterEntries(cleanTrades, cleanShams, 1, false, emptySet(), emptySet(), false).map { it.id })
        assertEquals(listOf("s1", "s2"), TradeHubLogic.filterEntries(cleanTrades, cleanShams, 2, false, emptySet(), emptySet(), false).map { it.id })

        val followLal = TradeHubLogic.filterEntries(cleanTrades, cleanShams, 0, true, setOf("nba:LAL"), setOf("nba:NYK"), false)
        assertEquals(listOf("t2", "s2"), followLal.map { it.id })

        val manualNyk = TradeHubLogic.filterEntries(cleanTrades, cleanShams, 0, false, setOf("nba:LAL"), setOf("nba:NYK"), true)
        assertEquals(listOf("s1", "o1"), manualNyk.map { it.id })

        // Tie-break: same timestamp official before shams
        val tie = TradeHubLogic.filterEntries(
            listOf(entry("z_trade", "trade", 999L)),
            listOf(entry("a_sham", "shams", 999L)),
            0,
            false,
            emptySet(),
            emptySet(),
            false,
        )
        assertEquals(listOf("z_trade", "a_sham"), tie.map { it.id })
    }

    @Test
    fun timeLabelAndSplitTranslation() {
        val now = 10_000_000_000L
        assertEquals("", TradeHubLogic.timeLabel(0L, now))
        assertEquals("刚刚", TradeHubLogic.timeLabel(now - 30_000L, now))
        assertEquals("5分钟前", TradeHubLogic.timeLabel(now - 5 * 60_000L, now))
        assertEquals("3小时前", TradeHubLogic.timeLabel(now - 3 * 3_600_000L, now))
        assertTrue(TradeHubLogic.timeLabel(now - 3 * 86_400_000L, now).contains("月"))

        val s1 = "The Denver Nuggets are discussing a deal involving multiple rotation players and future draft picks".padEnd(180, 'x') + "."
        val s2 = "The Los Angeles Clippers are listening to offers before the trade deadline approaches this season".padEnd(180, 'y') + "."
        val full = "$s1 $s2"
        val chunks = TradeHubLogic.splitForTranslation(full, maxChars = 300)
        assertEquals(2, chunks.size)
        assertTrue(chunks.all { it.isNotBlank() && it.length <= 300 })
        assertTrue(TradeHubLogic.mergeChunks(chunks).isNotBlank())
    }

    @Test
    fun translatorUsesChunkCacheAndRejectsBadResponses() {
        val tmp = Files.createTempDirectory("tr-cache-test").toFile()
        try {
            val cache = DiskCache(tmp)
            val s1 = "The Denver Nuggets are discussing a deal involving multiple rotation players and future draft picks".padEnd(180, 'x') + "."
            val s2 = "The Los Angeles Clippers are listening to offers before the trade deadline approaches this season".padEnd(180, 'y') + "."
            val full = "$s1 $s2"

            var calls = 0
            val tr = TradeTranslator(cache) { chunk ->
                calls++
                JSONObject()
                    .put("responseStatus", 200)
                    .put("quotaFinished", false)
                    .put("responseData", JSONObject().put("translatedText", "译文${calls}段"))
                    .toString()
            }

            val r1 = runBlocking { tr.translate(full) }
            assertNotNull(r1)
            assertEquals(2, calls)
            val r2 = runBlocking { tr.translate(full) }
            assertEquals(r1, r2)
            assertEquals(2, calls)

            // Partial failure on fresh text must return null and not poison existing chunk cache
            var partialCalls = 0
            val trPartial = TradeTranslator(cache) { chunk ->
                partialCalls++
                if (partialCalls == 1) {
                    JSONObject().put("responseStatus", 200).put("responseData", JSONObject().put("translatedText", "前半成功")).toString()
                } else {
                    JSONObject().put("responseStatus", 429).put("responseData", JSONObject()).toString()
                }
            }
            val otherFull = "Another sentence about a potential trade between two teams in the league".padEnd(170, 'a') + ". Second sentence with more details".padEnd(170, 'b') + "."
            assertNull(runBlocking { trPartial.translate(otherFull) })
            assertEquals(2, partialCalls)
            // First chunk of otherFull was cached -> retry only fetches remaining second chunk
            val retryPartial = runBlocking { trPartial.translate(otherFull) }
            assertNull(retryPartial)
            assertEquals(3, partialCalls)

            assertNull(TradeTranslator.parseTranslationJson("""{"responseStatus":200,"responseData":{"translatedText":"MYMEMORY WARNING: quota exceeded"}}"""))
            assertNull(TradeTranslator.parseTranslationJson("""{"responseStatus":429,"responseData":{"translatedText":"x"}}"""))
            assertNull(TradeTranslator.parseTranslationJson("""{"responseStatus":"200","quotaFinished":true,"responseData":{"translatedText":"好"}}"""))
            assertEquals("好", TradeTranslator.parseTranslationJson("""{"responseStatus":"200","quotaFinished":false,"responseData":{"translatedText":"好"}}"""))
            assertNull(TradeTranslator.parseTranslationJson(null))
            assertNull(TradeTranslator.parseTranslationJson("not json"))
        } finally {
            tmp.deleteRecursively()
        }
    }

    @Test
    fun tradeAlertComputeNewTradesBaselineFreshWindowAndCap() {
        val now = 1_800_000_000_000L
        val tOld = entry("t_old", "trade", now - 25 * 3_600_000L)
        val t1 = entry("t_1", "trade", now - 2 * 3_600_000L)
        val t2 = entry("t_2", "trade", now - 30 * 60_000L)
        val t3 = entry("t_3", "trade", now - 10 * 60_000L)
        val official = entry("off_1", "official_other", now - 5 * 60_000L)

        val (notifyBaseline, seenBaseline) = TradeAlertLogic.computeNewTrades(
            listOf(tOld, t1, official), emptyList(), now, isBaseline = true,
        )
        assertTrue(notifyBaseline.isEmpty())
        assertTrue("t_old" in seenBaseline && "t_1" in seenBaseline)
        assertFalse("off_1" in seenBaseline)

        val (notifySecond, seenSecond) = TradeAlertLogic.computeNewTrades(
            listOf(tOld, t1, t2, t3, official), listOf("t_1"), now, isBaseline = false,
        )
        assertEquals(listOf("t_2", "t_3"), notifySecond.map { it.id })
        assertTrue(seenSecond.containsAll(listOf("t_1", "t_2", "t_3")))
        assertFalse(seenSecond.contains("off_1"))

        val manySeen = (0 until 300).map { "s$it" }
        val currentBatch = (0 until 10).map { entry("c$it", "trade", now) }
        val (_, capped) = TradeAlertLogic.computeNewTrades(currentBatch, manySeen, now, isBaseline = true)
        assertEquals(TradeAlertLogic.MAX_SEEN, capped.size)
        assertFalse("s0" in capped)
        assertEquals("c9", capped.last())

        val enc = TradeAlertLogic.encodeSeen(listOf("a", "b"))
        assertEquals(listOf("a", "b"), TradeAlertLogic.decodeSeen(enc))
        assertEquals(emptyList<String>(), TradeAlertLogic.decodeSeen("broken json"))
        assertEquals(20 * 60_000L, TradeAlertLogic.POLL_INTERVAL_MS)
        assertEquals(24 * 3_600_000L, TradeAlertLogic.FRESH_WINDOW_MS)
    }

    @Test
    fun settingsStoreThreeTradeFieldsSynced() {
        val src = readSource("com/yiyu/app/data/SettingsStore.kt")
        assertTrue(src.contains("val tradeAlertEnabled: Boolean = false"))
        assertTrue(src.contains("tradeAlertEnabled = prefs.getBoolean(\"tradeAlertEnabled\", false)"))
        assertTrue(src.contains(".putBoolean(\"tradeAlertEnabled\", next.tradeAlertEnabled)"))

        assertTrue(src.contains("val tradeAlertSeenJson: String = \"\""))
        assertTrue(src.contains("tradeAlertSeenJson = prefs.getString(\"tradeAlertSeenJson\", \"\") ?: \"\""))
        assertTrue(src.contains(".putString(\"tradeAlertSeenJson\", next.tradeAlertSeenJson)"))

        assertTrue(src.contains("val tradeAlertLastCheckMs: Long = 0L"))
        assertTrue(src.contains("tradeAlertLastCheckMs = prefs.getLong(\"tradeAlertLastCheckMs\", 0L)"))
        assertTrue(src.contains(".putLong(\"tradeAlertLastCheckMs\", next.tradeAlertLastCheckMs)"))
    }

    @Test
    fun foregroundFlowStateAndPollingGuards() {
        try {
            AppForegroundTracker.resetForTest()
            assertFalse(AppForegroundTracker.foregroundFlow.value)
            AppForegroundTracker.onActivityStarted()
            assertTrue(AppForegroundTracker.foregroundFlow.value)
            AppForegroundTracker.onActivityStarted()
            AppForegroundTracker.onActivityStopped()
            assertTrue(AppForegroundTracker.foregroundFlow.value)
            AppForegroundTracker.onActivityStopped()
            assertFalse(AppForegroundTracker.foregroundFlow.value)
        } finally {
            AppForegroundTracker.resetForTest()
        }
        assertFalse(AppForegroundTracker.foregroundFlow.value)

        val vmSrc = readSource("com/yiyu/app/ui/state/AppViewModels.kt")
        val mvStart = vmSrc.indexOf("class MatchViewModel")
        val mdStart = vmSrc.indexOf("class MatchDetailViewModel")
        assertTrue(mvStart in 0 until mdStart)
        val matchVmBlock = vmSrc.substring(mvStart, mdStart)
        val detailVmBlock = vmSrc.substring(mdStart)

        assertTrue(matchVmBlock.contains("AppForegroundTracker.foregroundFlow.first { it }"))
        assertTrue(matchVmBlock.contains("delay(30_000L)"))

        assertEquals(2, detailVmBlock.split("AppForegroundTracker.foregroundFlow.first { it }").size - 1)
        assertFalse(detailVmBlock.contains("delay(20_000L)"))
        assertEquals(2, detailVmBlock.split("delay(30_000L)").size - 1)
    }

    @Test
    fun pureLogicFilesHaveNoAndroidOrJavaTimeAndPollingUrlDomainGuard() {
        for (rel in listOf(
            "com/yiyu/app/data/TradeHubLogic.kt",
            "com/yiyu/app/data/TradeTranslator.kt",
            "com/yiyu/app/remind/TradeAlertLogic.kt",
        )) {
            val t = readSource(rel)
            assertFalse("no java.time in $rel", t.contains("java.time"))
            assertFalse("no android import in $rel", t.lineSequence().any { it.trim().startsWith("import android") })
        }
        val repo = readSource("com/yiyu/app/data/AppRepository.kt")
        val txFn = repo.substring(repo.indexOf("suspend fun loadNbaTransactions"), repo.indexOf("suspend fun loadShamsShortstops"))
        assertTrue(txFn.contains("https://site.web.api.espn.com/apis/site/v2/sports/basketball/nba/transactions?limit=100"))
        assertTrue(txFn.contains("readTimeoutSec = 15"))
        assertFalse(txFn.contains("site.api.espn.com"))
        val alertMgr = readSource("com/yiyu/app/remind/TradeAlertManager.kt")
        assertFalse(alertMgr.contains("setRequestPromotedOngoing"))
        assertFalse(alertMgr.contains("setTimeoutAfter"))
        assertTrue(alertMgr.contains("setAndAllowWhileIdle"))
        assertTrue(alertMgr.contains("FLAG_NO_CREATE"))
    }

    private fun readSource(relModulePath: String): String {
        val candidates = listOf(
            File("src/main/java/$relModulePath"),
            File("app/src/main/java/$relModulePath"),
            File("../app/src/main/java/$relModulePath"),
        )
        val f = candidates.firstOrNull { it.isFile } ?: error("Source not found: $relModulePath")
        return f.readText(Charsets.UTF_8)
    }
}
