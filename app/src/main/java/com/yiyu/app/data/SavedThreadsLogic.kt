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

fun applySaveToggle(current: List<SavedThreadItem>, item: SavedThreadItem, maxCount: Int = 200): Pair<List<SavedThreadItem>, Boolean> {
    if (item.tid.isBlank()) return current to false
    if (current.any { it.tid == item.tid }) {
        return current.filterNot { it.tid == item.tid } to false
    }
    val next = (listOf(item) + current.filterNot { it.tid == item.tid }).take(maxCount.coerceIn(1, 500))
    return next to true
}
