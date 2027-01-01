package com.yiyu.app.data

import java.util.Calendar
import java.util.TimeZone
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class ShamsPendingItem(
    val id: String,
    val titleCn: String,
    val raw: String,
    val timeMs: Long,
)

data class ShamsUpdateResult(
    val toDeliver: List<ShamsPendingItem>,
    val nextPending: List<ShamsPendingItem>,
    val nextSeenIds: List<String>,
)

object ShamsAlertLogic {
    const val MAX_SEEN: Int = 300
    const val FRESH_WINDOW_MS: Long = 24 * 3_600_000L
    const val MAX_PENDING: Int = 20

    private val json = Json { ignoreUnknownKeys = true }

    fun encodePending(list: List<ShamsPendingItem>): String =
        runCatching { json.encodeToString(list) }.getOrDefault("[]")

    fun decodePending(raw: String?): List<ShamsPendingItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<ShamsPendingItem>>(raw) }.getOrDefault(emptyList())
    }

    fun isQuietNow(nowMs: Long, enabled: Boolean, startMin: Int, endMin: Int): Boolean {
        if (!enabled || startMin == endMin) return false
        val s = startMin.coerceIn(0, 1439)
        val e = endMin.coerceIn(0, 1439)
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Shanghai"))
        cal.timeInMillis = nowMs
        val cur = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return if (s < e) cur in s until e else (cur >= s || cur < e)
    }

    fun computeShamsUpdate(
        shamsEntries: List<TradeHubEntry>,
        seenIds: List<String>,
        currentPending: List<ShamsPendingItem>,
        nowMs: Long,
        quietActive: Boolean,
    ): ShamsUpdateResult {
        val allShams = shamsEntries.filter { it.entryType == "shams" && it.origin.isBlank() }
        val allCurrentShamsIds = shamsEntries.filter { it.entryType == "shams" }.map { it.id }.filter { it.isNotBlank() }
        val nextSeenIds = (seenIds + allCurrentShamsIds).asReversed().distinct().asReversed().takeLast(MAX_SEEN)
        val validCurrent = currentPending.filter { it.id.isNotBlank() && it.timeMs >= nowMs - FRESH_WINDOW_MS }.distinctBy { it.id }

        if (seenIds.isEmpty()) {
            val nextPendingBaseline = validCurrent.sortedByDescending { it.timeMs }.take(MAX_PENDING)
            return ShamsUpdateResult(toDeliver = emptyList(), nextPending = nextPendingBaseline, nextSeenIds = nextSeenIds)
        }

        val seenSet = seenIds.toSet()
        val fresh = allShams
            .filter { it.id.isNotBlank() && it.timeMs >= nowMs - FRESH_WINDOW_MS && it.id !in seenSet }
            .distinctBy { it.id }
            .sortedBy { it.timeMs }

        val freshItems = fresh.map { entry ->
            val cnFromKey = entry.relatedTeamKeys.firstOrNull()?.let { TeamDirectory.cnNameForKey(it) }?.takeIf { it.isNotBlank() }
            val titleCn = entry.teamACn.takeIf { it.isNotBlank() } ?: cnFromKey ?: "NBA 流言"
            ShamsPendingItem(id = entry.id, titleCn = titleCn, raw = entry.rawText.trim().take(120), timeMs = entry.timeMs)
        }

        if (quietActive) {
            val mergedPending = (validCurrent + freshItems).distinctBy { it.id }.sortedByDescending { it.timeMs }.take(MAX_PENDING)
            return ShamsUpdateResult(toDeliver = emptyList(), nextPending = mergedPending, nextSeenIds = nextSeenIds)
        }

        val toDeliver = (validCurrent + freshItems).distinctBy { it.id }.sortedBy { it.timeMs }
        return ShamsUpdateResult(toDeliver = toDeliver, nextPending = emptyList(), nextSeenIds = nextSeenIds)
    }
}
