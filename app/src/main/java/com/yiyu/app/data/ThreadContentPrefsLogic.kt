package com.yiyu.app.data

import java.util.Locale
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

const val MAX_BLOCKED_KEYWORDS = 30
const val MAX_THREAD_READ_PROGRESS = 25
const val MAX_KEYWORD_LENGTH = 30

private val prefsLogicJson = Json { ignoreUnknownKeys = true }

@Serializable
data class ThreadReadProgress(val page: Int = 1, val updatedAtMs: Long = 0L)

fun decodeBlockedThreadKeywords(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    val t = raw.trim()
    val parts: List<String?> = when {
        t.startsWith("[") -> runCatching { prefsLogicJson.decodeFromString<List<String?>>(t) }.getOrNull() ?: return emptyList()
        t.startsWith("{") -> return emptyList()
        else -> t.split(',')
    }
    val seen = HashSet<String>()
    val out = ArrayList<String>()
    for (p in parts) {
        val w = p?.trim().orEmpty()
        if (w.isBlank()) continue
        val k = w.lowercase(Locale.ROOT)
        if (seen.add(k)) out.add(w)
        if (out.size >= MAX_BLOCKED_KEYWORDS) break
    }
    return out
}

fun encodeBlockedThreadKeywords(list: List<String>): String =
    runCatching { prefsLogicJson.encodeToString(list) }.getOrDefault("[]")

fun addBlockedKeywordToList(list: List<String>, rawWord: String): Pair<List<String>, Boolean> {
    val word = rawWord.trim()
    if (word.isEmpty() || word.length > MAX_KEYWORD_LENGTH || list.size >= MAX_BLOCKED_KEYWORDS) {
        return list to false
    }
    if (list.any { it.equals(word, ignoreCase = true) }) return list to false
    return (list + word) to true
}

fun removeBlockedKeywordFromList(list: List<String>, word: String): List<String> {
    val w = word.trim()
    if (w.isEmpty()) return list
    return list.filterNot { it.equals(w, ignoreCase = true) }
}

fun titleMatchesBlockedKeyword(title: String, keywords: List<String>): Boolean {
    if (title.isEmpty() || keywords.isEmpty()) return false
    for (kw in keywords) {
        val k = kw.trim()
        if (k.isNotEmpty() && title.contains(k, ignoreCase = true)) return true
    }
    return false
}

fun filterBlockedFeedItems(items: List<FeedItem>, keywords: List<String>): Pair<List<FeedItem>, Int> {
    val validKws = keywords.map { it.trim() }.filter { it.isNotEmpty() }
    if (validKws.isEmpty() || items.isEmpty()) return items to 0
    val visible = ArrayList<FeedItem>(items.size)
    var hidden = 0
    for (item in items) {
        if (titleMatchesBlockedKeyword(item.title, validKws)) {
            hidden++
        } else {
            visible.add(item)
        }
    }
    if (hidden == 0) return items to 0
    return visible to hidden
}

fun decodeThreadReadProgress(raw: String?): Map<String, ThreadReadProgress> {
    if (raw.isNullOrBlank()) return emptyMap()
    val map = runCatching { prefsLogicJson.decodeFromString<Map<String, ThreadReadProgress>>(raw) }.getOrNull()
        ?: return emptyMap()
    val clean = LinkedHashMap<String, ThreadReadProgress>()
    for ((k, v) in map) {
        if (k.isNotBlank() && v.page >= 1) clean[k] = v
    }
    return clean
}

fun encodeThreadReadProgress(map: Map<String, ThreadReadProgress>): String =
    runCatching { prefsLogicJson.encodeToString(map) }.getOrDefault("{}")

fun putThreadReadProgress(
    current: Map<String, ThreadReadProgress>,
    tid: String,
    page: Int,
    nowMs: Long,
    maxEntries: Int = MAX_THREAD_READ_PROGRESS,
): Map<String, ThreadReadProgress> {
    if (tid.isBlank() || page < 1) return current
    val limit = maxEntries.coerceAtLeast(1)
    val next = LinkedHashMap<String, ThreadReadProgress>(current)
    next[tid] = ThreadReadProgress(page = page, updatedAtMs = nowMs)
    if (next.size > limit) {
        val evictCount = next.size - limit
        val oldestKeys = next.entries
            .sortedWith(compareBy<Map.Entry<String, ThreadReadProgress>> { it.value.updatedAtMs }.thenBy { it.key })
            .take(evictCount)
            .map { it.key }
        for (k in oldestKeys) next.remove(k)
    }
    return next
}

fun pageForThread(map: Map<String, ThreadReadProgress>, tid: String): Int {
    val p = map[tid]?.page ?: return 0
    return if (p >= 2) p else 0
}

fun shouldWriteReadProgress(existingPage: Int?, page: Int): Boolean {
    if (page < 1) return false
    if (page >= 2) return true
    return existingPage != null
}
