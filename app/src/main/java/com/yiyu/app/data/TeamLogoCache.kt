package com.yiyu.app.data

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import coil3.BitmapImage
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

object TeamLogoCache {
    private const val MAX_BYTES = 4 * 1024 * 1024
    private const val DECODE_PX = 48

    private val cache = object : LruCache<String, Bitmap>(MAX_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount.coerceAtLeast(1)
    }
    private val lock = Any()
    private val inFlight = ConcurrentHashMap.newKeySet<String>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _version = MutableStateFlow(0)
    val version: StateFlow<Int> = _version.asStateFlow()

    fun getBitmap(url: String?): Bitmap? = url?.let { cache.get(it) }

    fun warm(context: Context, entries: List<Pair<String, String?>>, refreshExisting: Boolean) {
        val appContext = context.applicationContext
        val candidates = LinkedHashMap<String, String?>()
        for ((url, teamName) in entries) {
            val u = url?.trim().orEmpty()
            if (u.isBlank()) continue
            val localKey = LocalTeamLogos.localKeyFor(u, teamName)
            if (localKey != null && localKey in LocalTeamLogos.localKeys) continue
            candidates[u] = teamName
        }
        val toLoad = ArrayList<String>()
        synchronized(lock) {
            for (u in candidates.keys) {
                if (!refreshExisting && cache.get(u) != null) continue
                if (inFlight.add(u)) toLoad.add(u)
            }
        }
        if (toLoad.isEmpty()) return

        scope.launch {
            try {
                for (batch in toLoad.chunked(8)) {
                    val loaded = coroutineScope {
                        batch.map { u ->
                            async {
                                u to runCatching {
                                    val req = ImageRequest.Builder(appContext)
                                        .data(u)
                                        .size(DECODE_PX)
                                        .allowHardware(false)
                                        .build()
                                    val res = SingletonImageLoader.get(appContext).execute(req)
                                    if (res is SuccessResult) {
                                        (res.image as? BitmapImage)?.bitmap
                                    } else null
                                }.getOrNull()
                            }
                        }.awaitAll()
                    }
                    var changed = false
                    synchronized(lock) {
                        for ((u, bmp) in loaded) {
                            if (bmp == null || bmp.isRecycled) continue
                            val old = cache.get(u)
                            val differs = if (old == null) true else runCatching { !old.sameAs(bmp) }.getOrDefault(true)
                            if (old == null || differs) {
                                cache.put(u, bmp)
                                changed = true
                            }
                        }
                        for (u in batch) inFlight.remove(u)
                        if (changed) _version.value = _version.value + 1
                    }
                }
            } finally {
                synchronized(lock) {
                    for (u in toLoad) inFlight.remove(u)
                }
            }
        }
    }
}
