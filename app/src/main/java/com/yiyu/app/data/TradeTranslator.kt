package com.yiyu.app.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

class TradeTranslator(
    private val cache: DiskCache,
    private val fetch: suspend (String) -> String?,
) {
    suspend fun translate(fullEn: String): String? = withContext(Dispatchers.IO) {
        val chunks = TradeHubLogic.splitForTranslation(fullEn)
        if (chunks.isEmpty()) return@withContext null
        val out = ArrayList<String>(chunks.size)
        val missingIdx = ArrayList<Int>()
        for ((i, c) in chunks.withIndex()) {
            val hit = cache.readAnyAge("tr1_" + TradeHubLogic.sha256Hex(c))
            if (hit != null) {
                out.add(hit)
            } else {
                out.add("")
                missingIdx.add(i)
            }
        }
        for (i in missingIdx) {
            val chunk = chunks[i]
            val raw = try {
                fetch(chunk)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                null
            }
            val zh = parseTranslationJson(raw)
            if (zh.isNullOrBlank()) return@withContext null
            cache.write("tr1_" + TradeHubLogic.sha256Hex(chunk), zh)
            out[i] = zh
        }
        TradeHubLogic.mergeChunks(out)
    }

    companion object {
        fun parseTranslationJson(json: String?): String? {
            if (json.isNullOrBlank()) return null
            val o = runCatching { JSONObject(json) }.getOrNull() ?: return null
            val stRaw = o.opt("responseStatus")
            val status = when (stRaw) {
                is Number -> stRaw.toInt()
                is String -> stRaw.toIntOrNull()
                else -> null
            }
            if (status != 200) return null
            if (o.optBoolean("quotaFinished", false)) return null
            val rd = o.optJSONObject("responseData") ?: return null
            val zh = rd.optString("translatedText", "").trim()
            if (zh.isBlank() || zh.startsWith("MYMEMORY WARNING")) return null
            return zh
        }
    }
}
