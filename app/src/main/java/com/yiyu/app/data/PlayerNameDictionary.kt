package com.yiyu.app.data

import org.json.JSONObject
import org.jsoup.Jsoup
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class PlayerNameDictionary(
    private val diskCache: DiskCache? = null,
    private val nowMs: () -> Long = System::currentTimeMillis,
) {
    companion object {
        const val MAP_CACHE_KEY = "nba_player_cn_map_v1"
        private const val SYNC_META_KEY = "nba_player_cn_map_hupu_stats_sync_v1"
        private const val DISK_TTL_MS = 7L * 24L * 3600L * 1000L
        private const val STATS_SYNC_INTERVAL_MS = 2L * 3600L * 1000L
        private const val ROSTER_SYNC_META_PREFIX = "nba_player_cn_map_roster_sync_v1_"
        private const val ROSTER_SYNC_INTERVAL_MS = 7L * 24L * 3600L * 1000L
        private const val WRITE_THROTTLE_MS = 2_000L
        private val SLUG_REGEX_PRIMARY = Regex("""players/([A-Za-z0-9-]+)-\d+""")
        private val SLUG_REGEX_FALLBACK = Regex("""players/([^/?#]+?)-(\d+)""")
        private val TRAILING_SUFFIX_REGEX = Regex("""^(.*?)\s+(jr|ii|iii|iv)\.?$""", RegexOption.IGNORE_CASE)
        private val SUFFIXES = listOf("jr", "ii", "iii", "iv")

        val HUPU_STATS_METRICS = listOf("pts", "reb", "asts", "stl", "blk")

        fun normalizePlayerKey(raw: String): String {
            val nfd = Normalizer.normalize(raw, Normalizer.Form.NFD)
            val sb = StringBuilder(nfd.length)
            for (ch in nfd) {
                if (Character.getType(ch) != Character.NON_SPACING_MARK.toInt()) sb.append(ch)
            }
            return sb.toString().lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }
        }

        fun cleanChineseName(raw: String): String =
            raw.replace(' ', ' ')
                .replace('-', '·')
                .replace('‑', '·')
                .replace('–', '·')
                .replace('—', '·')
                .trim()
                .replace("塔特姆", "塔图姆")

        private fun entryFromHref(href: String, text: String): Pair<String, String>? {
            val slug = SLUG_REGEX_PRIMARY.find(href)?.groupValues?.get(1)
                ?: SLUG_REGEX_FALLBACK.find(href)?.groupValues?.get(1)
                ?: return null
            val key = normalizePlayerKey(slug)
            val cn = cleanChineseName(text)
            if (key.isEmpty() || cn.isEmpty() || !cn.any { it.isLetterOrDigit() }) return null
            return key to cn
        }

        fun parseStatsPagePlayerNames(html: String): Map<String, String> {
            val out = LinkedHashMap<String, String>()
            val doc = runCatching { Jsoup.parse(html) }.getOrNull() ?: return emptyMap()
            for (tr in doc.select("tr")) {
                val a = tr.selectFirst("a[href*='/players/']") ?: continue
                val entry = entryFromHref(a.attr("href"), a.text()) ?: continue
                out[entry.first] = entry.second
            }
            return out
        }

        fun parseBoxScorePlayerNames(html: String): Map<String, String> {
            val out = LinkedHashMap<String, String>()
            val doc = runCatching { Jsoup.parse(html) }.getOrNull() ?: return emptyMap()
            for (a in doc.select("a[href*='/players/']")) {
                val entry = entryFromHref(a.attr("href"), a.text()) ?: continue
                out[entry.first] = entry.second
            }
            return out
        }

        fun parseTeamRosterPageNames(html: String): Map<String, String> {
            val out = LinkedHashMap<String, String>()
            val doc = runCatching { Jsoup.parse(html) }.getOrNull() ?: return emptyMap()
            for (tr in doc.select("tr")) {
                val a = tr.select("a[href*='/players/']").firstOrNull { it.text().isNotBlank() } ?: continue
                val cn = cleanChineseName(a.text())
                val pText = a.closest("td")?.selectFirst("p")?.text().orEmpty().trim()
                    .trim('(', ')', '（', '）').trim()
                val enKey = if (pText.isNotEmpty()) {
                    normalizePlayerKey(pText)
                } else {
                    val href = a.attr("href")
                    val slug = SLUG_REGEX_PRIMARY.find(href)?.groupValues?.get(1)
                        ?: SLUG_REGEX_FALLBACK.find(href)?.groupValues?.get(1).orEmpty()
                    normalizePlayerKey(slug)
                }
                if (cn.isNotEmpty() && cn.any { it.isLetterOrDigit() } && enKey.isNotEmpty()) {
                    out[enKey] = cn
                }
            }
            return out
        }
    }

    private val lock = Any()
    private val map = ConcurrentHashMap<String, String>()

    @Volatile
    private var loadedFromDisk = false

    @Volatile
    private var lastWriteAtMs: Long = Long.MIN_VALUE / 2

    private fun ensureLoadedFromDisk() {
        if (loadedFromDisk) return
        synchronized(lock) {
            if (loadedFromDisk) return
            loadedFromDisk = true
            val dc = diskCache ?: return
            val raw = dc.read(MAP_CACHE_KEY, DISK_TTL_MS, nowMs()) ?: dc.readAnyAge(MAP_CACHE_KEY) ?: return
            try {
                val obj = JSONObject(raw)
                val keys = obj.keys()
                val loaded = HashMap<String, String>()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.optString(k, "").trim()
                    if (k.isNotBlank() && v.isNotEmpty()) loaded[k] = v
                }
                map.putAll(loaded)
            } catch (_: Exception) {
            }
        }
    }

    fun cnNameFor(englishName: String): String? {
        ensureLoadedFromDisk()
        val key = normalizePlayerKey(englishName)
        if (key.isEmpty()) return null
        map[key]?.let { return it.replace("塔特姆", "塔图姆") }

        val m = TRAILING_SUFFIX_REGEX.find(englishName.trim()) ?: return null
        val shortKey = normalizePlayerKey(m.groupValues[1])
        if (shortKey.isEmpty()) return null
        val candidates = LinkedHashSet<String>()
        map[shortKey]?.let { candidates.add(it) }
        for (s in SUFFIXES) map[shortKey + s]?.let { candidates.add(it) }
        return (if (candidates.size == 1) candidates.first() else null)?.replace("塔特姆", "塔图姆")
    }

    fun mergeFromEntries(entries: Map<String, String>) {
        if (entries.isEmpty()) return
        ensureLoadedFromDisk()
        synchronized(lock) {
            for ((rawK, rawV) in entries) {
                val k = normalizePlayerKey(rawK)
                val v = cleanChineseName(rawV)
                if (k.isNotEmpty() && v.isNotEmpty() && v.any { it.isLetterOrDigit() }) {
                    map[k] = v
                }
            }
        }
        persistIfDue(force = false)
    }

    fun flushToDisk() {
        ensureLoadedFromDisk()
        persistIfDue(force = true)
    }

    fun needsHupuStatsSync(): Boolean {
        ensureLoadedFromDisk()
        if (map.isEmpty()) return true
        val dc = diskCache ?: return true
        return dc.read(SYNC_META_KEY, STATS_SYNC_INTERVAL_MS, nowMs()) == null
    }

    fun markHupuStatsSynced() {
        diskCache?.write(SYNC_META_KEY, "1", nowMs())
    }

    fun needsRosterSync(teamKey: String): Boolean {
        if (teamKey.isBlank()) return false
        val dc = diskCache ?: return true
        return dc.read(ROSTER_SYNC_META_PREFIX + teamKey, ROSTER_SYNC_INTERVAL_MS, nowMs()) == null
    }

    fun markRosterSynced(teamKey: String) {
        if (teamKey.isBlank()) return
        diskCache?.write(ROSTER_SYNC_META_PREFIX + teamKey, "1", nowMs())
    }

    private fun persistIfDue(force: Boolean) {
        val dc = diskCache ?: return
        synchronized(lock) {
            if (map.isEmpty()) return
            val now = nowMs()
            if (!force && now - lastWriteAtMs < WRITE_THROTTLE_MS) return
            val snapshot = HashMap(map)
            val obj = JSONObject()
            for ((k, v) in snapshot) obj.put(k, v)
            dc.write(MAP_CACHE_KEY, obj.toString(), now)
            lastWriteAtMs = now
        }
    }
}
