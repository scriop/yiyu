package com.yiyu.app

import com.yiyu.app.data.DiskCache
import com.yiyu.app.data.TradeHubEntry
import com.yiyu.app.data.TradeHubLogic
import com.yiyu.app.data.TradeTranslator
import com.yiyu.app.data.TRADE_TRANSLATE_BATCH_SIZE
import com.yiyu.app.data.runTradeTranslationBatch
import com.yiyu.app.data.selectTradeTranslationCandidates
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class TradeQuotaCacheTest {

    private fun cacheFiles(dir: File): Int =
        dir.listFiles { f -> f.isFile && f.name.endsWith(".cache") }?.size ?: 0

    private fun okJson(zh: String): String =
        JSONObject().put("responseStatus", 200).put("responseData", JSONObject().put("translatedText", zh)).toString()

    @Test
    fun diskCacheDefaultLimitCustomLimitAndLru() {
        val base = Files.createTempDirectory("dc-quota-test").toFile()
        try {
            val defDir = File(base, "def")
            val defCache = DiskCache(defDir)
            for (i in 0 until 120) {
                defCache.write("k$i", "v$i")
                Thread.sleep(3)
            }
            assertTrue(cacheFiles(defDir) <= 100)
            assertEquals("v119", defCache.readAnyAge("k119"))

            val bigDir = File(base, "big")
            val bigCache = DiskCache(bigDir, maxFiles = 500)
            for (i in 0 until 300) {
                bigCache.write("item$i", "body$i")
            }
            assertEquals(300, cacheFiles(bigDir))
            for (i in 0 until 300) {
                assertEquals("body$i", bigCache.readAnyAge("item$i"))
            }

            val lruDir = File(base, "lru")
            val lru = DiskCache(lruDir, maxFiles = 3)
            lru.write("A", "a")
            Thread.sleep(25)
            lru.write("B", "b")
            Thread.sleep(25)
            lru.write("C", "c")
            Thread.sleep(25)
            assertEquals("a", lru.readAnyAge("A"))
            Thread.sleep(25)
            lru.write("D", "d")
            assertNull("B should be evicted as least recently used", lru.readAnyAge("B"))
            assertEquals("a", lru.readAnyAge("A"))
            assertEquals("c", lru.readAnyAge("C"))
            assertEquals("d", lru.readAnyAge("D"))

            val ttlDir = File(base, "ttl")
            val ttlCache = DiskCache(ttlDir)
            ttlCache.write("t", "v", nowMs = 1_000L)
            Thread.sleep(10)
            assertEquals("v", ttlCache.read("t", maxAgeMs = 5_000L, nowMs = 2_000L))
            assertNull(ttlCache.read("t", maxAgeMs = 500L, nowMs = 2_000L))
        } finally {
            base.deleteRecursively()
        }
    }

    @Test
    fun translatorPersistsChunksAcrossInstancesAndStopsOnCancel() {
        val dir = Files.createTempDirectory("tr-persist-test").toFile()
        try {
            val s1 = "The Warriors and Lakers discussed a potential trade framework".padEnd(170, 'a') + "."
            val s2 = "The Wizards asked for draft picks in return for the veteran forward".padEnd(170, 'b') + "."
            val full = "$s1 $s2"
            assertEquals(2, TradeHubLogic.splitForTranslation(full).size)

            var firstRunCalls = 0
            val tr1 = TradeTranslator(DiskCache(dir)) { chunk ->
                firstRunCalls++
                if (firstRunCalls == 1) okJson("第一段译文") else null
            }
            assertNull(runBlocking { tr1.translate(full) })
            assertEquals(2, firstRunCalls)

            var secondRunCalls = 0
            val tr2 = TradeTranslator(DiskCache(dir)) { chunk ->
                secondRunCalls++
                assertEquals(s2, chunk)
                okJson("第二段译文")
            }
            val merged = runBlocking { tr2.translate(full) }
            assertEquals("第一段译文 第二段译文", merged)
            assertEquals(1, secondRunCalls)

            var cachedOnlyCalls = 0
            val tr3 = TradeTranslator(DiskCache(dir)) {
                cachedOnlyCalls++
                okJson("不应被调用")
            }
            assertEquals("第一段译文 第二段译文", runBlocking { tr3.translate(full) })
            assertEquals(0, cachedOnlyCalls)

            val s3 = "Another separate league rumor sentence for cancellation coverage".padEnd(170, 'c') + "."
            val threeChunks = "$s1 $s2 $s3"
            assertEquals(3, TradeHubLogic.splitForTranslation(threeChunks).size)
            val freshDir = File(dir, "cancel_case")
            var cancelFetchCalls = 0
            val trCancel = TradeTranslator(DiskCache(freshDir)) {
                cancelFetchCalls++
                throw CancellationException("manual-cancel")
            }
            try {
                runBlocking { trCancel.translate(threeChunks) }
                fail("CancellationException must propagate")
            } catch (ce: CancellationException) {
                assertEquals("manual-cancel", ce.message)
            }
            assertEquals(1, cancelFetchCalls)
        } finally {
            dir.deleteRecursively()
        }
    }

    private fun entry(
        id: String,
        type: String,
        time: Long,
        origin: String = "",
        aGets: List<String> = emptyList(),
        bGets: List<String> = emptyList(),
        raw: String = "Sample text for $id",
    ) = TradeHubEntry(
        id = id,
        entryType = type,
        timeMs = time,
        kindLabel = when (type) {
            "trade" -> "交易达成"
            "shams" -> "Shams 爆料"
            else -> "官方签约"
        },
        origin = origin,
        teamAGets = aGets,
        teamBGets = bGets,
        rawText = raw,
    )

    @Test
    fun candidateSelectionRespectsVisibilityAndShamsRules() {
        val sNormal = entry("s1", "shams", 300L)
        val tFull = entry("t_full", "trade", 100L, origin = "shams", aGets = listOf("格林"), bGets = listOf("戴维斯"))
        val tMiss = entry("t_miss", "trade", 200L, origin = "shams", aGets = listOf("格林"), bGets = emptyList())
        val tOfficial = entry("t_off", "trade", 150L, origin = "", aGets = listOf("甲"), bGets = listOf("乙"))
        val oOther = entry("o1", "official_other", 250L)
        val trades = listOf(tFull, tMiss, tOfficial, oOther)
        val shams = listOf(sNormal)

        val defaultDisplay = TradeHubLogic.filterEntries(
            trades, shams, 0, false, emptySet(), emptySet(), false,
        )
        assertFalse(defaultDisplay.any { it.id == "o1" })
        val cDefault = selectTradeTranslationCandidates(defaultDisplay, emptyMap())
        assertEquals(listOf("s1", "t_miss"), cDefault.map { it.id })

        val withOtherDisplay = TradeHubLogic.filterEntries(
            trades, shams, 0, false, emptySet(), emptySet(), true,
        )
        val cWithOther = selectTradeTranslationCandidates(withOtherDisplay, emptyMap())
        assertTrue(cWithOther.any { it.id == "o1" })
        assertFalse(cWithOther.any { it.id == "t_full" || it.id == "t_off" })

        val cTranslated = selectTradeTranslationCandidates(
            defaultDisplay,
            mapOf("s1" to "已翻译", "t_miss" to "   "),
        )
        assertEquals(listOf("t_miss"), cTranslated.map { it.id })

        val cPriority = selectTradeTranslationCandidates(
            defaultDisplay, emptyMap(), priorityIds = listOf("t_miss", "s1", "t_miss"),
        )
        assertEquals(listOf("t_miss", "s1"), cPriority.map { it.id })
    }

    @Test
    fun batchRunnerCapsSizeBreaksOnTwoFailsAndAlwaysEndsBatch() = runBlocking {
        val twenty = (0 until 20).map { entry("id$it", "shams", it.toLong()) }
        assertEquals(8, TRADE_TRANSLATE_BATCH_SIZE)

        var calls1 = 0
        var startIds: Set<String>? = null
        var endCount1 = 0
        val r1 = runTradeTranslationBatch(
            candidates = twenty,
            translate = { calls1++; "译${it.id}" },
            onBatchStart = { startIds = it },
            onItemResult = { _, _ -> },
            onBatchEnd = { f -> assertTrue(f.isEmpty()); endCount1++ },
        )
        assertEquals(8, calls1)
        assertEquals(8, startIds!!.size)
        assertEquals(1, endCount1)
        assertTrue(r1.isEmpty())

        var callsCircuit = 0
        val seenResults = mutableListOf<Pair<String, String?>>()
        var circuitEnd: Set<String>? = null
        val r2 = runTradeTranslationBatch(
            candidates = twenty,
            translate = {
                callsCircuit++
                if (callsCircuit <= 2) null else "不该翻到第三条"
            },
            onItemResult = { id, zh -> seenResults.add(id to zh) },
            onBatchEnd = { circuitEnd = it },
        )
        assertEquals(2, callsCircuit)
        assertEquals(listOf("id0" to null, "id1" to null), seenResults)
        assertEquals(setOf("id0", "id1"), circuitEnd)
        assertEquals(setOf("id0", "id1"), r2)

        val script = listOf(null, "好", null, "也好")
        var idx = 0
        var nonConsecEnd: Set<String>? = null
        val r3 = runTradeTranslationBatch(
            candidates = twenty.take(4),
            translate = { script[idx++] },
            onItemResult = { _, _ -> },
            onBatchEnd = { nonConsecEnd = it },
        )
        assertEquals(4, idx)
        assertEquals(setOf("id0", "id2"), nonConsecEnd)
        assertEquals(setOf("id0", "id2"), r3)

        var emptyEndCalls = 0
        var emptyTranslateCalls = 0
        val rEmpty = runTradeTranslationBatch(
            candidates = emptyList(),
            translate = { emptyTranslateCalls++; "x" },
            onItemResult = { _, _ -> },
            onBatchEnd = { assertTrue(it.isEmpty()); emptyEndCalls++ },
        )
        assertTrue(rEmpty.isEmpty())
        assertEquals(0, emptyTranslateCalls)
        assertEquals(1, emptyEndCalls)

        var cancelEndCalls = 0
        var cancelCalls = 0
        try {
            runTradeTranslationBatch(
                candidates = twenty,
                translate = {
                    cancelCalls++
                    throw CancellationException("cancel-batch")
                },
                onItemResult = { _, _ -> },
                onBatchEnd = { cancelEndCalls++ },
            )
            fail("expected CancellationException")
        } catch (ce: CancellationException) {
            assertEquals("cancel-batch", ce.message)
        }
        assertEquals(1, cancelCalls)
        assertEquals(1, cancelEndCalls)
    }

    @Test
    fun repositoryAndTranslatorWiringGuards() {
        val base = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }
        val repo = File(base, "com/yiyu/app/data/AppRepository.kt").readText(Charsets.UTF_8)
        assertTrue(repo.contains("\"trade_translate_cache\"), maxFiles = 2000"))
        assertTrue(repo.contains("\"trade_player_name_cache\"), maxFiles = 2000"))
        assertTrue(repo.contains("https://api.mymemory.translated.net/get?langpair=en|zh-CN&q="))
        assertFalse(repo.contains("api.mymemory.translated.net/get?langpair=en|zh-CN&de="))

        for (rel in listOf(
            "com/yiyu/app/data/TradeTranslator.kt",
            "com/yiyu/app/data/TradeTranslateScheduler.kt",
            "com/yiyu/app/data/DiskCache.kt",
        )) {
            val s = File(base, rel).readText(Charsets.UTF_8)
            assertFalse(s.contains("java.time"))
            assertFalse(s.lineSequence().any { it.trim().startsWith("import android") })
        }
    }
}
