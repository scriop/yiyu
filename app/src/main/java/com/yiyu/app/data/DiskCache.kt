package com.yiyu.app.data

import java.io.File
import java.security.MessageDigest

class DiskCache(private val dir: File, private val maxFiles: Int = 100) {

    init {
        if (!dir.exists()) dir.mkdirs()
    }

    @Synchronized
    fun read(key: String, maxAgeMs: Long, nowMs: Long = System.currentTimeMillis()): String? {
        val entry = readEntry(key) ?: return null
        return if (nowMs - entry.first <= maxAgeMs) entry.second else null
    }

    @Synchronized
    fun readAnyAge(key: String): String? = readEntry(key)?.second

    @Synchronized
    fun write(key: String, body: String, nowMs: Long = System.currentTimeMillis()) {
        runCatching {
            if (!dir.exists()) dir.mkdirs()
            val target = fileFor(key)
            val tmp = File(dir, target.name + ".tmp")
            tmp.writeText("$nowMs\n$body", Charsets.UTF_8)
            if (!tmp.renameTo(target)) {
                target.delete()
                if (!tmp.renameTo(target)) {
                    target.writeText("$nowMs\n$body", Charsets.UTF_8)
                    tmp.delete()
                }
            }
            prune()
        }
    }

    @Synchronized
    fun clear() {
        dir.listFiles()?.forEach { it.delete() }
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
