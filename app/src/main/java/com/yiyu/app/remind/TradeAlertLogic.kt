package com.yiyu.app.remind

import com.yiyu.app.data.TradeHubEntry
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object TradeAlertLogic {
    const val POLL_INTERVAL_MS: Long = 20 * 60_000L
    const val MAX_SEEN: Int = 300
    const val FRESH_WINDOW_MS: Long = 24 * 3_600_000L

    private val json = Json { ignoreUnknownKeys = true }

    fun encodeSeen(ids: List<String>): String = runCatching { json.encodeToString(ids) }.getOrDefault("[]")

    fun decodeSeen(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

    fun computeNewTrades(
        allTrades: List<TradeHubEntry>,
        seenIds: List<String>,
        nowMs: Long,
        isBaseline: Boolean,
    ): Pair<List<TradeHubEntry>, List<String>> {
        val tradesOnly = allTrades.filter { it.entryType == "trade" }
        val currentIds = tradesOnly.map { it.id }
        val nextSeen = (seenIds + currentIds).asReversed().distinct().asReversed().takeLast(MAX_SEEN)
        val seenSet = seenIds.toSet()
        val toNotify = if (isBaseline) {
            emptyList()
        } else {
            tradesOnly
                .filter { it.timeMs >= nowMs - FRESH_WINDOW_MS && it.id !in seenSet }
                .distinctBy { it.id }
                .sortedBy { it.timeMs }
        }
        return toNotify to nextSeen
    }
}
