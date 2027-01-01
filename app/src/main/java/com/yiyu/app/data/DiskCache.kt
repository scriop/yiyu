package com.yiyu.app.data

import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

class DiskCache(private val dir: File, private val maxFiles: Int = 100) {
    companion object {
        private val dirLocks = ConcurrentHashMap<String, Any>()
    }

    private val lock: Any = dirLocks.getOrPut(dir.absoluteFile.path) { Any() }

    init {
        if (!dir.exists()) dir.mkdirs()
    }

    fun read(key: String, maxAgeMs: Long, nowMs: Long = System.currentTimeMillis()): String? = synchronized(lock) {
        val entry = readEntry(key) ?: return@synchronized null
        return@synchronized if (nowMs - entry.first <= maxAgeMs) entry.second else null
    }

    fun readAnyAge(key: String): String? = synchronized(lock) { readEntry(key)?.second }

    fun write(key: String, body: String, nowMs: Long = System.currentTimeMillis()) {
        synchronized(lock) {
            runCatching {
                if (!dir.exists()) dir.mkdirs()
                val target = fileFor(key)
                val tmp = File(dir, target.name + ".tmp")
                tmp.writeText("$nowMs\n$body", Charsets.UTF_8)
                if (!tmp.renameTo(target)) {
                    target.writeText("$nowMs\n$body", Charsets.UTF_8)
                    runCatching { tmp.delete() }
                }
                prune()
            }
        }
    }

    fun clear() {
        synchronized(lock) {
            dir.listFiles()?.forEach { it.delete() }
        }
    }

    private fun readEntry(key: String): Pair<Long, String>? {
        val f = fileFor(key)
        if (!f.isFile) return null
        val entry = runCatching {
            val text = f.readText(Charsets.UTF_8)
            val nl = text.indexOf('\n')
            if (nl <= 0) return null
            val ts = text.substring(0, nl).trim().toLongOrNull() ?: return null
            ts to text.substring(nl + 1)
        }.getOrNull() ?: return null
        runCatching { f.setLastModified(System.currentTimeMillis()) }
        return entry
    }

    private fun prune() {
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".cache") } ?: return
        if (maxFiles <= 0 || files.size <= maxFiles) return
        files.sortedBy { it.lastModified() }.take(files.size - maxFiles).forEach { it.delete() }
    }

    private fun fileFor(key: String): File {
        val hex = MessageDigest.getInstance("SHA-256")
            .digest(key.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return File(dir, "$hex.cache")
    }
}
