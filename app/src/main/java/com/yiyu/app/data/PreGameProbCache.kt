package com.yiyu.app.data

import org.json.JSONObject

class PreGameProbCache(
    private val diskCache: DiskCache,
    private val nowMs: () -> Long = System::currentTimeMillis,
) {
    companion object {
        const val KEY_PREFIX = "pre_game_prob_v1_"
        const val TTL_MS: Long = 2 * 3600_000L
    }

    fun readCachedOrStale(matchId: String): PregameProb? {
        val key = KEY_PREFIX + matchId
        val raw = diskCache.read(key, TTL_MS, nowMs()) ?: diskCache.readAnyAge(key) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            val h = obj.getDouble("h")
            val a = obj.getDouble("a")
            if (!isValidPct(h) || !isValidPct(a)) return null
            PregameProb(h, a)
        }.getOrNull()
    }

    fun write(matchId: String, prob: PregameProb?) {
        if (prob == null) return
        if (!isValidPct(prob.homePct) || !isValidPct(prob.awayPct)) return
        runCatching {
            val json = JSONObject()
                .put("h", prob.homePct)
                .put("a", prob.awayPct)
                .toString()
            diskCache.write(KEY_PREFIX + matchId, json, nowMs())
        }
    }

    private fun isValidPct(v: Double): Boolean = !v.isNaN() && v in 0.0..100.0
}
