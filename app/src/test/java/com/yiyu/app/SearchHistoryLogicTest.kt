package com.yiyu.app

import com.yiyu.app.data.MAX_SEARCH_HISTORY
import com.yiyu.app.data.MAX_SEARCH_KEYWORD_LENGTH
import com.yiyu.app.data.decodeSearchHistory
import com.yiyu.app.data.encodeSearchHistory
import com.yiyu.app.data.putSearchHistory
import com.yiyu.app.data.removeSearchHistory
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchHistoryLogicTest {
    @Test
    fun decodeHandlesEmptyDirtyAndNonArray() {
        assertEquals(emptyList<String>(), decodeSearchHistory(null))
        assertEquals(emptyList<String>(), decodeSearchHistory(""))
        assertEquals(emptyList<String>(), decodeSearchHistory("   "))
        assertEquals(emptyList<String>(), decodeSearchHistory("not json"))
        assertEquals(emptyList<String>(), decodeSearchHistory("{broken"))
        assertEquals(emptyList<String>(), decodeSearchHistory("{\"q\":1}"))
        assertEquals(emptyList<String>(), decodeSearchHistory("123"))
        assertEquals(emptyList<String>(), decodeSearchHistory("\"str\""))
    }

    @Test
    fun decodeTrimsDedupesCaseInsensitivelyAndCapsAt20() {
        val raw = "[\" 湖人 \",\"湖人\",\"LAL\",\"lal\",\"\",\"   \",\"Celtics\"]"
        assertEquals(listOf("湖人", "LAL", "Celtics"), decodeSearchHistory(raw))

        val many = (1..35).map { "\"词$it\"" }
        val decodedMany = decodeSearchHistory("[" + many.joinToString(",") + "]")
        assertEquals(MAX_SEARCH_HISTORY, decodedMany.size)
        assertEquals("词1", decodedMany.first())
        assertEquals("词20", decodedMany.last())

        val longWord = "a".repeat(MAX_SEARCH_KEYWORD_LENGTH + 1)
        val okWord = "b".repeat(MAX_SEARCH_KEYWORD_LENGTH)
        assertEquals(listOf(okWord, "好"), decodeSearchHistory("[\"$longWord\",\"$okWord\",\"好\"]"))
    }

    @Test
    fun putAndRemoveBehaviorsWork() {
        val cur = listOf("勇士", "湖人", "雷霆")
        assertEquals(listOf("凯尔特人", "勇士", "湖人", "雷霆"), putSearchHistory(cur, "  凯尔特人 "))
        assertEquals(listOf("湖人", "勇士", "雷霆"), putSearchHistory(cur, "  湖人  "))
        assertEquals(listOf("lal", "湖人", "勇士"), putSearchHistory(listOf("湖人", "LAL", "勇士"), "lal"))
        assertEquals(cur, putSearchHistory(cur, "   "))
        assertEquals(cur, putSearchHistory(cur, "x".repeat(31)))

        val twenty = (1..20).map { "词$it" }
        val evicted = putSearchHistory(twenty, "新词")
        assertEquals(20, evicted.size)
        assertEquals("新词", evicted.first())
        assertFalse("词20" in evicted)
        assertEquals("词1", evicted[1])
        assertEquals("词19", evicted.last())

        assertEquals(listOf("勇士", "雷霆"), removeSearchHistory(cur, "  湖人 "))
        assertEquals(listOf("湖人"), removeSearchHistory(listOf("LAL", "湖人"), "lal"))
        assertEquals(cur, removeSearchHistory(cur, "不存在的词"))
    }

    @Test
    fun encodeDecodeRoundTripKeepsChineseAndEnglish() {
        val list = listOf("湖人", "LAL", "Celtics 凯尔特人", "76人", "A\"B")
        val encoded = encodeSearchHistory(list)
        assertTrue(encoded.startsWith("[") && encoded.endsWith("]"))
        assertEquals(list, decodeSearchHistory(encoded))
        assertEquals(20, decodeSearchHistory(encodeSearchHistory((1..30).map { "词$it" })).size)
    }

    @Test
    fun pureJvmSourceGuards() {
        val base = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }
        val sh = File(base, "com/yiyu/app/data/SearchHistoryLogic.kt").readText(Charsets.UTF_8)
        assertFalse(sh.contains("import android"))
        assertFalse(sh.contains("import androidx"))
        assertFalse(sh.contains("java.time"))

        val facts = File(base, "com/yiyu/app/data/NbaTeamHistoryFacts.kt").readText(Charsets.UTF_8)
        assertFalse(facts.contains("import android."))
        assertFalse(facts.contains("java.time"))
        assertFalse(facts.contains("EXTRA_REG_METRICS_BY_ESPN_ID"))
        assertFalse(facts.contains("FINALS_BY_ESPN_ID"))
    }
}
