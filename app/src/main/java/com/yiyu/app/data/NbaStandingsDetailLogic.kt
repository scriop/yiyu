package com.yiyu.app.data

import org.json.JSONObject
import java.util.Locale

object NbaStandingsDetailLogic {

    fun parseLevel3(json: String): List<LeagueStandingRow> = runCatching {
        val root = JSONObject(json)
        val out = ArrayList<LeagueStandingRow>()
        val confNodes = arrList(root, "children")
        for (conf in confNodes) {
            val groupLabel = conferenceCn(str(conf, "name"), str(conf, "abbreviation"))
            if (groupLabel.isEmpty()) continue
            val divNodes = arrList(conf, "children")
            for (div in divNodes) {
                val divGroup = divisionCn(str(div, "name"), str(div, "abbreviation")) ?: str(div, "name")
                val entries = arrList(obj(div, "standings"), "entries")
                val groupRows = ArrayList<LeagueStandingRow>()
                for (e in entries) {
                    val row = parseEntry(e, groupLabel, divGroup) ?: continue
                    groupRows.add(row)
                }
                out.addAll(sortRanked(groupRows))
            }
        }
        out
    }.getOrDefault(emptyList())

    fun leagueStandingsView(rows: List<LeagueStandingRow>): List<LeagueStandingRow> = sortRanked(rows)

    fun conferenceStandingsView(rows: List<LeagueStandingRow>): Pair<List<LeagueStandingRow>, List<LeagueStandingRow>> =
        Pair(
            sortRanked(rows.filter { it.groupLabel == "东部" }),
            sortRanked(rows.filter { it.groupLabel == "西部" }),
        )

    internal fun formatGb(leadW: Int, leadL: Int, w: Int, l: Int): String {
        val gb = ((leadW - w) + (l - leadL)) / 2.0
        if (gb <= 0.0) return "-"
        return if (gb == kotlin.math.floor(gb)) gb.toInt().toString() else String.format(Locale.US, "%.1f", gb)
    }

    private fun parseEntry(e: JSONObject, groupLabel: String, divGroup: String): LeagueStandingRow? {
        val t = obj(e, "team") ?: return null
        val teamId = str(t, "id")
        if (teamId.isEmpty() || !teamId.all { it.isDigit() }) return null
        val displayName = str(t, "displayName")
        val shortName = str(t, "shortDisplayName").ifEmpty { displayName }
        val abbr = str(t, "abbreviation")

        val statsArr = arrList(e, "stats")
        val statByName = HashMap<String, JSONObject>()
        for (s in statsArr) {
            val n = str(s, "name")
            if (n.isNotEmpty()) statByName[n] = s
        }
        val wins = intVal(statByName["wins"], "value") ?: return null
        val losses = intVal(statByName["losses"], "value") ?: 0

        val key = TeamDirectory.teamKeyFromEspn(
            "basketball/nba",
            displayName.ifBlank { null },
            shortName.ifBlank { null },
            str(t, "location").ifBlank { null },
            str(t, "name").ifBlank { null },
        )
        val cn = key?.let { TeamDirectory.cnNameForKey(it) }
            ?: TeamDirectory.cnNameForEnglish(shortName, "basketball/nba")
            ?: TeamDirectory.cnNameForEnglish(displayName, "basketball/nba")
            ?: shortName.ifBlank { displayName }

        val logoRaw = arrList(t, "logos").firstOrNull()?.let { strOrNull(it, "href") }?.trim().orEmpty()
        val logoUrl = when {
            logoRaw.startsWith("http://") -> "https://" + logoRaw.substring(7)
            logoRaw.startsWith("https://") -> logoRaw
            else -> "https://a.espncdn.com/i/teamlogos/basketball/500/${abbr.lowercase(Locale.US)}.png"
        }

        return LeagueStandingRow(
            teamKey = key,
            espnTeamId = teamId,
            nameCn = cn.ifBlank { shortName },
            nameEn = shortName,
            abbr = abbr,
            logoUrl = logoUrl,
            groupLabel = groupLabel,
            rank = 1,
            wins = wins,
            losses = losses,
            draws = 0,
            played = wins + losses,
            winPct = winPctOf(statByName["winPercent"]),
            gamesBack = null,
            points = null,
            goalDiff = intVal(statByName["pointDifferential"], "value"),
            streak = statDisp(statsArr, statByName, "streak"),
            lastTenRecord = statDisp(statsArr, statByName, "Last Ten Games"),
            homeRecord = statDisp(statsArr, statByName, "Home"),
            awayRecord = statDisp(statsArr, statByName, "Road"),
            avgPointsForText = statDisp(statsArr, statByName, "avgPointsFor"),
            avgPointsAgainstText = statDisp(statsArr, statByName, "avgPointsAgainst"),
            divisionRecord = statDisp(statsArr, statByName, "vs. Div.", abbrFallback = "DIV"),
            conferenceRecord = statDisp(statsArr, statByName, "vs. Conf.", abbrFallback = "CONF"),
            divisionGroup = divGroup,
        )
    }

    private fun sortRanked(rows: List<LeagueStandingRow>): List<LeagueStandingRow> {
        if (rows.isEmpty()) return emptyList()
        val sorted = rows.sortedWith(
            compareByDescending<LeagueStandingRow> { winRate(it) }
                .thenByDescending { it.wins }
                .thenBy { it.losses }
                .thenBy { it.espnTeamId },
        )
        val leader = sorted.first()
        return sorted.mapIndexed { idx, r ->
            r.copy(rank = idx + 1, gamesBack = formatGb(leader.wins, leader.losses, r.wins, r.losses))
        }
    }

    private fun winRate(r: LeagueStandingRow): Double =
        if (r.wins + r.losses > 0) r.wins.toDouble() / (r.wins + r.losses) else 0.0

    private fun winPctOf(st: JSONObject?): Double? {
        val v = doubleVal(st, "value") ?: return null
        val pct = if (v <= 1.0) v * 100.0 else v
        return kotlin.math.round(pct * 10.0) / 10.0
    }

    private fun statDisp(arr: List<JSONObject>, byName: Map<String, JSONObject>, name: String, abbrFallback: String? = null): String? {
        byName[name]?.let { st ->
            val v = strOrNull(st, "displayValue")?.trim()
            if (!v.isNullOrEmpty() && !v.equals("null", true)) return v
        }
        if (abbrFallback != null) {
            for (s in arr) {
                if (str(s, "abbreviation") == abbrFallback) {
                    val v = strOrNull(s, "displayValue")?.trim()
                    if (!v.isNullOrEmpty() && !v.equals("null", true)) return v
                }
            }
        }
        return null
    }

    private fun conferenceCn(name: String, abbr: String): String {
        val a = abbr.trim().lowercase(Locale.US)
        val n = name.trim().lowercase(Locale.US)
        return when {
            a == "east" || n == "east" || n.contains("eastern") -> "东部"
            a == "west" || n == "west" || n.contains("western") -> "西部"
            else -> ""
        }
    }

    private fun divisionCn(name: String, abbr: String): String? {
        for (raw in listOf(name, abbr)) {
            val k = raw.trim().lowercase(Locale.US).removeSuffix(" division").trim()
            when (k) {
                "atlantic", "at" -> return "大西洋赛区"
                "central", "ce" -> return "中部赛区"
                "southeast", "se" -> return "东南赛区"
                "northwest", "nw" -> return "西北赛区"
                "pacific", "pa" -> return "太平洋赛区"
                "southwest", "sw" -> return "西南赛区"
            }
        }
        return null
    }

    private fun obj(o: JSONObject?, key: String): JSONObject? =
        if (o != null && !o.isNull(key)) o.optJSONObject(key) else null

    private fun arrList(o: JSONObject?, key: String): List<JSONObject> {
        val a = if (o != null && !o.isNull(key)) o.optJSONArray(key) else null
        if (a == null) return emptyList()
        val out = ArrayList<JSONObject>(a.length())
        for (i in 0 until a.length()) {
            val item = a.optJSONObject(i)
            if (item != null) out.add(item)
        }
        return out
    }

    private fun str(o: JSONObject?, key: String): String = strOrNull(o, key).orEmpty()

    private fun strOrNull(o: JSONObject?, key: String): String? {
        if (o == null || o.isNull(key)) return null
        return o.optString(key, "").takeIf { !it.equals("null", ignoreCase = true) }
    }

    private fun intVal(o: JSONObject?, key: String): Int? {
        if (o == null || o.isNull(key)) return null
        return when (val v = o.opt(key)) {
            is Number -> v.toInt()
            is String -> v.trim().toDoubleOrNull()?.toInt()
            else -> null
        }
    }

    private fun doubleVal(o: JSONObject?, key: String): Double? {
        if (o == null || o.isNull(key)) return null
        return when (val v = o.opt(key)) {
            is Number -> v.toDouble()
            is String -> v.trim().toDoubleOrNull()
            else -> null
        }
    }
}
