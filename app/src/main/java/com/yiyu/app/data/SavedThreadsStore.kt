package com.yiyu.app.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

fun savedItemsToJson(items: List<SavedThreadItem>): String {
    val arr = JSONArray()
    for (e in items) {
        val o = JSONObject()
        o.put("tid", e.tid)
        o.put("title", e.title)
        o.put("author", e.authorName)
        o.put("board", e.boardName)
        o.put("cover", e.coverUrl ?: JSONObject.NULL)
        o.put("lights", e.lights)
        o.put("reply", e.replyCount)
        o.put("created", e.createdAtText)
        o.put("savedAt", e.savedAtMs)
        arr.put(o)
    }
    return arr.toString()
}

fun parseSavedItemsJson(raw: String?): List<SavedThreadItem> {
    if (raw.isNullOrBlank()) return emptyList()
    val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
    val out = ArrayList<SavedThreadItem>()
    for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        val tid = o.optString("tid", "").trim()
        if (tid.isEmpty()) continue
        out.add(
            SavedThreadItem(
                tid = tid,
                title = o.optString("title", ""),
                authorName = o.optString("author", ""),
                boardName = o.optString("board", ""),
                coverUrl = if (o.isNull("cover")) null else o.optString("cover", "").trim().ifBlank { null },
                lights = o.optInt("lights", 0),
                replyCount = o.optInt("reply", 0),
                createdAtText = o.optString("created", ""),
                savedAtMs = o.optLong("savedAt", 0L),
            ),
        )
    }
    return out.distinctBy { it.tid }.sortedByDescending { it.savedAtMs }
}

class SavedThreadsStore(private val cache: DiskCache) {
    companion object {
        const val KEY = "saved_threads_v1"
        const val MAX = 200
    }

    private val _items = MutableStateFlow<List<SavedThreadItem>>(emptyList())
    val items: StateFlow<List<SavedThreadItem>> = _items.asStateFlow()
    private val lock = Any()
    private var startedLoad = false
    private var loadApplied = false
    private var clearAllBeforeLoad = false
    private val removedTidsBeforeLoad = HashSet<String>()
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val persistLock = Any()
    private var stateGen = 0L
    private var lastPersistedGen = 0L

    fun ensureLoaded() {
        synchronized(lock) {
            if (startedLoad) return
            startedLoad = true
        }
        ioScope.launch {
            val diskList = parseSavedItemsJson(cache.readAnyAge(KEY))
            synchronized(lock) {
                val cur = _items.value
                val fromDisk = if (clearAllBeforeLoad) diskList.take(0) else diskList.filter { it.tid !in removedTidsBeforeLoad }
                val merged = when {
                    loadApplied -> cur
                    cur.isEmpty() && !clearAllBeforeLoad -> fromDisk
                    else -> {
                        val memTids = cur.mapTo(HashSet()) { it.tid }
                        (cur + fromDisk.filter { it.tid !in memTids }).sortedByDescending { it.savedAtMs }.take(MAX)
                    }
                }
                _items.value = merged
                if (merged != diskList) {
                    cache.write(KEY, savedItemsToJson(merged))
                }
                loadApplied = true
                clearAllBeforeLoad = false
                removedTidsBeforeLoad.clear()
            }
        }
    }

    fun toggle(item: SavedThreadItem): SaveResult {
        ensureLoaded()
        val result: SaveResult
        synchronized(lock) {
            val before = _items.value
            val beforeDistinct = before.mapTo(HashSet()) { it.tid }.size
            val (next, added) = applySaveToggle(before, item, MAX)
            if (!loadApplied) {
                if (added) removedTidsBeforeLoad.remove(item.tid) else removedTidsBeforeLoad.add(item.tid)
            }
            _items.value = next
            result = SaveResult(added = added, trimmedOldest = added && beforeDistinct >= MAX)
        }
        persistAsync()
        return result
    }

    fun remove(tids: Set<String>) {
        if (tids.isEmpty()) return
        ensureLoaded()
        synchronized(lock) {
            if (!loadApplied) removedTidsBeforeLoad.addAll(tids)
            _items.value = _items.value.filterNot { it.tid in tids }
        }
        persistAsync()
    }

    fun clear() {
        ensureLoaded()
        synchronized(lock) {
            if (!loadApplied) {
                clearAllBeforeLoad = true
                removedTidsBeforeLoad.clear()
            }
            _items.value = emptyList()
        }
        persistAsync()
    }

    private fun persistAsync() {
        synchronized(lock) {
            stateGen++
        }
        ioScope.launch {
            synchronized(persistLock) {
                val snapshot: List<SavedThreadItem>? = synchronized(lock) {
                    if (!loadApplied || stateGen == lastPersistedGen) {
                        null
                    } else {
                        lastPersistedGen = stateGen
                        _items.value
                    }
                }
                if (snapshot != null) {
                    cache.write(KEY, savedItemsToJson(snapshot))
                }
            }
        }
    }

    private fun ensureLoadedSyncLocked() {
        if (!loadApplied) {
            val diskList = parseSavedItemsJson(cache.readAnyAge(KEY))
            val cur = _items.value
            val fromDisk = if (clearAllBeforeLoad) emptyList() else diskList.filter { it.tid !in removedTidsBeforeLoad }
            val merged = when {
                cur.isEmpty() && !clearAllBeforeLoad -> fromDisk
                else -> {
                    val memTids = cur.mapTo(HashSet()) { it.tid }
                    (cur + fromDisk.filter { it.tid !in memTids }).sortedByDescending { it.savedAtMs }.take(MAX)
                }
            }
            _items.value = merged
            if (merged != diskList) {
                cache.write(KEY, savedItemsToJson(merged))
            }
            startedLoad = true
            loadApplied = true
            clearAllBeforeLoad = false
            removedTidsBeforeLoad.clear()
        }
    }

    fun snapshotForBackup(): List<SavedThreadItem> {
        synchronized(lock) {
            ensureLoadedSyncLocked()
            return _items.value
        }
    }

    fun importItems(items: List<SavedThreadItem>, replace: Boolean, max: Int = MAX) {
        synchronized(lock) {
            ensureLoadedSyncLocked()
            val next = mergeSavedItems(_items.value, items, replace, max)
            _items.value = next
            cache.write(KEY, savedItemsToJson(next))
        }
    }
}
