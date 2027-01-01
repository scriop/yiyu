package com.yiyu.app.data

data class SavedThreadItem(
    val tid: String,
    val title: String,
    val authorName: String,
    val boardName: String,
    val coverUrl: String?,
    val lights: Int,
    val replyCount: Int,
    val createdAtText: String,
    val savedAtMs: Long,
)

data class SaveResult(val added: Boolean, val trimmedOldest: Boolean)

fun filterAndSortSavedThreads(
    items: List<SavedThreadItem>,
    query: String,
    board: String?,
    byLights: Boolean,
): List<SavedThreadItem> {
    val b = board?.trim().orEmpty()
    val q = query.trim()
    val filtered = items.filter { item ->
        (b.isEmpty() || b == "全部" || item.boardName == b) &&
            (q.isEmpty() || item.title.contains(q, ignoreCase = true) || item.authorName.contains(q, ignoreCase = true))
    }
    return if (byLights) {
        filtered.sortedWith(compareByDescending<SavedThreadItem> { it.lights }.thenByDescending { it.savedAtMs })
    } else {
        filtered
    }
}

fun applySaveToggle(current: List<SavedThreadItem>, item: SavedThreadItem, maxCount: Int = 200): Pair<List<SavedThreadItem>, Boolean> {
    if (item.tid.isBlank()) return current to false
    if (current.any { it.tid == item.tid }) {
        return current.filterNot { it.tid == item.tid } to false
    }
    val next = (listOf(item) + current.filterNot { it.tid == item.tid }).take(maxCount.coerceIn(1, 500))
    return next to true
}
