package com.yiyu.app

import com.yiyu.app.data.DiskCache
import com.yiyu.app.data.PlayerNameDictionary
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PlayerNameDictionaryTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private fun fixture(name: String): String =
        javaClass.classLoader!!.getResourceAsStream("fixtures/$name")!!
            .bufferedReader(Charsets.UTF_8).readText()

    @Test
    fun `normalizePlayerKey strips accents punctuation case and hyphens`() {
        assertEquals("lukadoncic", PlayerNameDictionary.normalizePlayerKey("Luka Doncic"))
        assertEquals("lukadoncic", PlayerNameDictionary.normalizePlayerKey("Luka Dončić"))
        assertEquals("shaigilgeousalexander", PlayerNameDictionary.normalizePlayerKey("Shai Gilgeous-Alexander"))
        assertEquals("vjedgecombe", PlayerNameDictionary.normalizePlayerKey("VJ Edgecombe"))
        assertEquals("deaaronfox", PlayerNameDictionary.normalizePlayerKey("De'Aaron Fox"))
    }

    @Test
    fun `stats page snippet parses slug chinese names with middle dot and cnNameFor hits`() {
        val map = PlayerNameDictionary.parseStatsPagePlayerNames(fixture("hupu_nba_players_pts_snippet.html"))
        assertTrue(map.size >= 10)
        assertEquals("卢卡·东契奇", map["lukadoncic"])
        assertEquals("谢伊·吉尔杰斯·亚历山大", map["shaigilgeousalexander"])

        val dict = PlayerNameDictionary()
        dict.mergeFromEntries(map)
        assertEquals("卢卡·东契奇", dict.cnNameFor("Luka Doncic"))
        assertEquals("卢卡·东契奇", dict.cnNameFor("Luka Dončić"))
        assertEquals("谢伊·吉尔杰斯·亚历山大", dict.cnNameFor("Shai Gilgeous-Alexander"))
        assertNull(dict.cnNameFor("Some Unknown Rookie"))
    }

    @Test
    fun `boxscore snippet parses 15 player links from two team tables`() {
        val map = PlayerNameDictionary.parseBoxScorePlayerNames(fixture("hupu_boxscore_players_snippet.html"))
        assertEquals(15, map.size)
        assertEquals("谢伊·吉尔杰斯·亚历山大", map["shaigilgeousalexander"])
        val dict = PlayerNameDictionary()
        dict.mergeFromEntries(map)
        assertEquals("谢伊·吉尔杰斯·亚历山大", dict.cnNameFor("Shai Gilgeous-Alexander"))
    }

    @Test
    fun `suffix fallback only applies on unique candidate mapping`() {
        val dict = PlayerNameDictionary()
        dict.mergeFromEntries(
            mapOf(
                "michaelporter" to "迈克尔·波特",
                "timhardaway" to "蒂姆·哈达威",
                "timhardawayjr" to "小蒂姆·哈达威",
                "lebronjamesjr" to "布朗尼·詹姆斯",
            )
        )
        assertEquals("迈克尔·波特", dict.cnNameFor("Michael Porter Jr."))
        assertEquals("小蒂姆·哈达威", dict.cnNameFor("Tim Hardaway Jr."))
        assertNull(dict.cnNameFor("Tim Hardaway III"))
        assertNull(dict.cnNameFor("LeBron James"))
    }

    @Test
    fun `dictionary persists whitelist map json to disk and respects sync freshness window`() {
        val cacheDir = tmp.newFolder("dict_cache")
        val dc = DiskCache(cacheDir)
        var clock = 1_700_000_000_000L
        val nowMs = { clock }

        val d1 = PlayerNameDictionary(dc, nowMs)
        assertTrue(d1.needsHupuStatsSync())
        d1.mergeFromEntries(mapOf("lukadoncic" to "卢卡·东契奇", "shaigilgeousalexander" to "谢伊·吉尔杰斯·亚历山大"))
        d1.flushToDisk()
        d1.markHupuStatsSynced()
        assertFalse(d1.needsHupuStatsSync())

        val filesWithMap = cacheDir.listFiles()?.filter { it.isFile && it.readText(Charsets.UTF_8).contains("lukadoncic") }.orEmpty()
        assertTrue(filesWithMap.isNotEmpty())
        for (f in filesWithMap) {
            val body = f.readText(Charsets.UTF_8).substringAfter('\n')
            val obj = JSONObject(body)
            assertEquals("卢卡·东契奇", obj.getString("lukadoncic"))
            assertTrue(!body.contains("<") && !body.contains(">"))
        }

        clock += 6L * 24L * 3600L * 1000L
        val d2 = PlayerNameDictionary(DiskCache(File(cacheDir.absolutePath)), nowMs)
        assertEquals("卢卡·东契奇", d2.cnNameFor("Luka Doncic"))
        assertTrue(d2.needsHupuStatsSync())
        d2.markHupuStatsSynced()
        assertFalse(d2.needsHupuStatsSync())

        clock += 3L * 3600L * 1000L
        assertTrue(PlayerNameDictionary(DiskCache(cacheDir), nowMs).needsHupuStatsSync())
    }

    @Test
    fun `empty dictionary never clobbers existing disk map and empty map self heals sync flag`() {
        val cacheDir = tmp.newFolder("dict_guard_cache")
        var clock = 1_700_100_000_000L
        val nowMs = { clock }
        val dc = DiskCache(cacheDir)

        val d1 = PlayerNameDictionary(dc, nowMs)
        d1.mergeFromEntries(mapOf("lukadoncic" to "卢卡·东契奇"))
        d1.flushToDisk()
        d1.markHupuStatsSynced()
        assertFalse(d1.needsHupuStatsSync())

        val d2 = PlayerNameDictionary(DiskCache(File(cacheDir.absolutePath)), nowMs)
        d2.flushToDisk()
        val d3 = PlayerNameDictionary(DiskCache(File(cacheDir.absolutePath)), nowMs)
        assertEquals("卢卡·东契奇", d3.cnNameFor("Luka Doncic"))
        assertFalse(d3.needsHupuStatsSync())

        val emptyCacheDir = tmp.newFolder("dict_empty_selfheal")
        val dEmpty = PlayerNameDictionary(DiskCache(emptyCacheDir), nowMs)
        dEmpty.markHupuStatsSynced()
        assertTrue(PlayerNameDictionary(DiskCache(File(emptyCacheDir.absolutePath)), nowMs).needsHupuStatsSync())
    }
}
