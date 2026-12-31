package com.yiyu.app.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive

const val MAX_SEARCH_HISTORY = 20
const val MAX_SEARCH_KEYWORD_LENGTH = 30

private val searchHistoryJsonParser = Json { ignoreUnknownKeys = true }

fun decodeSearchHistory(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
        val arr = searchHistoryJsonParser.parseToJsonElement(raw.trim()) as? JsonArray ?: return@runCatching emptyList()
        val out = ArrayList<String>()
        for (el in arr) {
            val s = (el as? JsonPrimitive)?.content?.trim().orEmpty()
            if (s.isEmpty() || s.length > MAX_SEARCH_KEYWORD_LENGTH) continue
            if (out.any { it.equals(s, ignoreCase = true) }) continue
            out.add(s)
            if (out.size >= MAX_SEARCH_HISTORY) break
        }
        out
    }.getOrDefault(emptyList())
}

fun encodeSearchHistory(list: List<String>): String =
    JsonArray(list.take(MAX_SEARCH_HISTORY).map { JsonPrimitive(it) }).toString()

fun putSearchHistory(current: List<String>, query: String): List<String> {
    val q = query.trim()
    if (q.isEmpty() || q.length > MAX_SEARCH_KEYWORD_LENGTH) return current.take(MAX_SEARCH_HISTORY)
    val rest = current.filterNot { it.equals(q, ignoreCase = true) }
    return (listOf(q) + rest).take(MAX_SEARCH_HISTORY)
}

fun removeSearchHistory(current: List<String>, word: String): List<String> {
    val w = word.trim()
    return current.filterNot { it.equals(w, ignoreCase = true) }.take(MAX_SEARCH_HISTORY)
}
