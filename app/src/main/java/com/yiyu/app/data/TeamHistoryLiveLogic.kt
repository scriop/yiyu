package com.yiyu.app.data

import org.json.JSONObject
import java.util.Locale

object TeamHistoryLiveLogic {
    data class KingItem(val itemName: String, val playerName: String, val value: String)

    data class HupuTeamHeritage(
        val regularKings: List<KingItem>,
        val playoffKings: List<KingItem>,
        val championships: List<Int>,
        val cupYears: List<Int>,
        val retiredJerseys: List<NbaTeamHistoryFacts.RetiredJersey>,
    )

    private val MEMBER_IDS: Map<String, String> = mapOf(
        "1" to "1901000000501284", "2" to "1901000000501263", "3" to "1901000000501296", "4" to "1901000000501286",
        "5" to "1901000000501288", "6" to "1901000000501300", "7" to "1901000000501301", "8" to "1901000000501290",
        "9" to "1901000000501331", "10" to "1901000000501311", "11" to "1901000000501292", "12" to "1901000000501333",
        "13" to "1901000000501323", "14" to "1901000000501267", "15" to "1901000000501294", "16" to "1901000000501315",
        "17" to "1901000000501336", "18" to "1901000000501273", "19" to "1901000000501279", "20" to "1901000000501281",
        "21" to "1901000000501327", "22" to "1901000000501325", "23" to "1901000000501321", "24" to "1901000000501317",
        "25" to "1901000000501329", "26" to "1901000000501320", "27" to "1901000000501283", "28" to "1901000000501298",
        "29" to "1901000000501313", "30" to "1901000000501334",
    )

    fun memberIdForEspnTeam(espnTeamId: String): String? = MEMBER_IDS[espnTeamId.trim()]

    private val SPECIAL_SHORT_NAMES: Map<String, String> = mapOf(
        "魔术师约翰逊" to "魔术师",
        "威斯布鲁克" to "威少",
        "阿德托昆博" to "字母哥",
    )

    fun shortPlayerName(raw: String): String {
        val s = raw.trim()
        if (s.isEmpty()) return ""
        SPECIAL_SHORT_NAMES[s]?.let { return it }
        if ('-' in s) {
            val tail = s.substringAfterLast('-').trim()
            if (tail.isNotEmpty()) return tail
        }
        return s
    }

    private fun safeStr(o: JSONObject?, key: String): String {
        val v = o?.opt(key) ?: return ""
        if (v == JSONObject.NULL) return ""
        return v.toString().trim()
    }

    private fun intOrNullOf(v: Any?): Int? = when (v) {
        null, JSONObject.NULL -> null
        is Number -> v.toInt()
        is String -> v.trim().toIntOrNull()
        else -> v.toString().trim().toIntOrNull()
    }

    private fun parseKings(arr: org.json.JSONArray?): List<KingItem> {
        if (arr == null) return emptyList()
        val out = ArrayList<KingItem>()
        for (i in 0 until arr.length()) {
            val o = arr.opt(i) as? JSONObject ?: continue
            val item = KingItem(
                itemName = safeStr(o, "itemName"),
                playerName = safeStr(o, "playerName"),
                value = safeStr(o, "value"),
            )
            if (item.itemName.isNotEmpty() && item.value.isNotEmpty()) out.add(item)
        }
        return out
    }

    fun parseFromNextData(root: JSONObject?): HupuTeamHeritage? {
        root ?: return null
        val props = root.opt("props") as? JSONObject ?: return null
        val pp = props.opt("pageProps") as? JSONObject ?: return null
        if (pp.length() == 0) return null

        val tr = pp.opt("teamRecords") as? JSONObject
        val success = tr?.opt("success") as? Boolean ?: (tr != null && tr.optBoolean("success", false))
        val regularKings = parseKings(tr?.opt("regular") as? org.json.JSONArray)
        val playoffKings = parseKings(tr?.opt("playoff") as? org.json.JSONArray)

        val champs = LinkedHashSet<Int>()
        val cups = LinkedHashSet<Int>()
        val honorArr = pp.opt("teamHonor") as? org.json.JSONArray
        if (honorArr != null) {
            for (i in 0 until honorArr.length()) {
                val o = honorArr.opt(i) as? JSONObject ?: continue
                val type = safeStr(o, "teamAwardType")
                if (type != "NBA_CHAMPIONSHIP" && type != "NBA_ISI_TEAM_CHAMPION") continue
                val sl = o.opt("seasonList") as? org.json.JSONArray ?: continue
                for (j in 0 until sl.length()) {
                    val raw = sl.opt(j)
                    val s = if (raw == null || raw == JSONObject.NULL) "" else raw.toString().trim()
                    if (s.isEmpty()) continue
                    if (type == "NBA_CHAMPIONSHIP") {
                        val y = s.substringAfterLast('-').trim().toIntOrNull()
                        if (y != null && y in 1946..2100) champs.add(y)
                    } else {
                        val y = s.substringBefore('-').trim().toIntOrNull()
                        if (y != null && y in 2020..2100) cups.add(y)
                    }
                }
            }
        }

        val jerseys = LinkedHashMap<Pair<Int, String>, NbaTeamHistoryFacts.RetiredJersey>()
        val rjArr = pp.opt("playerRetired") as? org.json.JSONArray
        if (rjArr != null) {
            for (i in 0 until rjArr.length()) {
                val o = rjArr.opt(i) as? JSONObject ?: continue
                val number = intOrNullOf(o.opt("shirt_number")) ?: continue
                if (number !in 0..99) continue
                val playerName = safeStr(o, "player_name")
                if (playerName.isEmpty()) continue
                val year = intOrNullOf(o.opt("retiredtime")) ?: 0
                val rj = NbaTeamHistoryFacts.RetiredJersey(number = number, playerCn = shortPlayerName(playerName), year = year)
                val key = rj.number to rj.playerCn
                if (!jerseys.containsKey(key)) jerseys[key] = rj
            }
        }
        val retiredList = jerseys.values.toList()
        val champList = champs.sortedDescending()
        val cupList = cups.sortedDescending()

        if (!success && regularKings.isEmpty() && playoffKings.isEmpty() && champList.isEmpty() && cupList.isEmpty() && retiredList.isEmpty()) {
            return null
        }
        return HupuTeamHeritage(
            regularKings = regularKings,
            playoffKings = playoffKings,
            championships = champList,
            cupYears = cupList,
            retiredJerseys = retiredList,
        )
    }

    private val KING_SLOTS: List<Triple<String, String, String>> = listOf(
        Triple("pts", "得分王", "分"),
        Triple("reb", "篮板王", "个"),
        Triple("ast", "助攻王", "次"),
        Triple("stl", "抢断王", "次"),
        Triple("blk", "盖帽王", "次"),
        Triple("tpm", "三分王", "个"),
    )

    private fun kingMetricsOf(kings: List<KingItem>): List<Triple<String, String, String>> {
        return KING_SLOTS.map { (key, label, unit) ->
            val hit = kings.firstOrNull { it.itemName == key }
            if (hit == null) {
                Triple(label, "—", "")
            } else {
                val player = shortPlayerName(hit.playerName).ifBlank { "—" }
                val n = hit.value.replace(",", "").trim().let { s -> s.toLongOrNull() ?: s.toDoubleOrNull()?.toLong() }
                val valText = if (n != null) String.format(Locale.US, "%,d", n) + " " + unit else "—"
                Triple(label, player, valText)
            }
        }
    }

    fun regularKingMetrics(h: HupuTeamHeritage): List<Triple<String, String, String>> = kingMetricsOf(h.regularKings)

    fun playoffKingMetrics(h: HupuTeamHeritage): List<Triple<String, String, String>> = kingMetricsOf(h.playoffKings)

    fun mergeHeritageFact(
        base: NbaTeamHistoryFacts.TeamHistoryFact,
        live: HupuTeamHeritage?,
        espnTeamId: String,
    ): NbaTeamHistoryFacts.TeamHistoryFact {
        live ?: return base
        val cleanId = espnTeamId.trim()
        val mergedChamps = (base.championships + live.championships).distinct().sortedDescending()
        val mergedCups = (base.cupYears + live.cupYears).distinct().sortedDescending()
        val rj = if (cleanId == "13" || cleanId == "25" || live.retiredJerseys.isEmpty()) {
            base.retiredJerseys
        } else {
            live.retiredJerseys
        }
        return base.copy(
            championships = mergedChamps,
            cupYears = mergedCups,
            retiredJerseys = rj,
        )
    }
}
