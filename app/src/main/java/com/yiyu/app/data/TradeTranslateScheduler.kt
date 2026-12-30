package com.yiyu.app.data

import kotlinx.coroutines.CancellationException

const val TRADE_TRANSLATE_BATCH_SIZE: Int = 8

fun selectTradeTranslationCandidates(
    displayList: List<TradeHubEntry>,
    translations: Map<String, String>,
    priorityIds: Collection<String> = emptyList(),
): List<TradeHubEntry> {
    val base = displayList.filter { e ->
        when {
            e.entryType == "shams" -> e.rawText.isNotBlank()
            e.entryType == "trade" && e.origin.startsWith("shams") ->
                e.rawText.isNotBlank() && (e.teamAGets.isEmpty() || e.teamBGets.isEmpty())
            e.entryType == "official_other" -> e.rawText.isNotBlank()
            else -> false
        }
    }.filter { e -> translations[e.id].isNullOrBlank() }.distinctBy { it.id }

    if (priorityIds.isEmpty()) return base
    val byId = base.associateBy { it.id }
    val ordered = LinkedHashMap<String, TradeHubEntry>()
    for (pid in priorityIds) {
        byId[pid]?.let { ordered[it.id] = it }
    }
    for (e in base) {
        if (e.id !in ordered) ordered[e.id] = e
    }
    return ordered.values.toList()
}

suspend fun runTradeTranslationBatch(
    candidates: List<TradeHubEntry>,
    maxItems: Int = TRADE_TRANSLATE_BATCH_SIZE,
    translate: suspend (TradeHubEntry) -> String?,
    onBatchStart: (Set<String>) -> Unit = {},
    onItemResult: (entryId: String, zh: String?) -> Unit,
    onBatchEnd: (failedIds: Set<String>) -> Unit,
): Set<String> {
    val batch = candidates.take(maxItems.coerceAtLeast(1))
    if (batch.isEmpty()) {
        onBatchEnd(emptySet())
        return emptySet()
    }
    val failedIds = LinkedHashSet<String>()
    var consecutiveFails = 0
    onBatchStart(batch.map { it.id }.toSet())
    try {
        for (item in batch) {
            val zh = try {
                translate(item)
            } catch (ce: CancellationException) {
                throw ce
            }
            if (!zh.isNullOrBlank()) {
                consecutiveFails = 0
                onItemResult(item.id, zh)
            } else {
                consecutiveFails++
                failedIds.add(item.id)
                onItemResult(item.id, null)
                if (consecutiveFails >= 2) break
            }
        }
    } finally {
        onBatchEnd(failedIds.toSet())
    }
    return failedIds.toSet()
}
