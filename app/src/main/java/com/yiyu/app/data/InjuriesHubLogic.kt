package com.yiyu.app.data

import org.json.JSONObject
import java.util.Locale

data class NbaInjuryPlayerItem(
    val athleteId: String,
    val nameEn: String,
    val nameCn: String,
    val posAbbr: String,
    val headshotUrl: String,
    val statusLabel: String,
    val groupKey: String,
    val detailLine: String,
)

data class NbaInjuryTeamGroup(
    val teamKey: String,
    val espnTeamId: String,
    val teamNameCn: String,
    val logoUrl: String,
    val players: List<NbaInjuryPlayerItem>,
)

private val INJURY_LINK_ID_RE = Regex("""/id/(\d+)""")
private val INJURY_HEADSHOT_ID_RE = Regex("""(\d+)\.png""")
private val INJURY_RETURN_DATE_RE = Regex("""(\d{4})-(\d{2})-(\d{2})""")

private val INJURY_PART_CN: Map<String, String> = mapOf(
    "knee" to "膝部",
    "back" to "背部",
    "ankle" to "脚踝",
    "foot" to "足部",
    "achilles" to "跟腱",
    "quadriceps" to "股四头肌",
    "groin" to "腹股沟",
    "wrist" to "手腕",
    "shoulder" to "肩部",
    "hamstring" to "腿筋",
    "hip" to "髋部",
    "thumb" to "拇指",
    "hand" to "手部",
    "calf" to "小腿",
    "elbow" to "肘部",
    "neck" to "颈部",
    "concussion" to "脑震荡",
    "arm" to "手臂",
    "illness" to "生病",
    "rest" to "轮休",
    "personal" to "个人事务",
    "not injury related" to "非伤病原因",
)

private val NBA_ABBR_TO_KEY: Map<String, String> = mapOf(
    "GS" to "nba:GSW", "NO" to "nba:NOP", "SA" to "nba:SAS", "NY" to "nba:NYK",
    "WSH" to "nba:WAS", "UTAH" to "nba:UTA",
)

private fun injuryOptClean(obj: JSONObject?, key: String): String {
    val v = obj?.opt(key) ?: return ""
    if (v == JSONObject.NULL) return ""
    return v.toString().trim()
}

private fun injuryAbbrToKey(abbr: String): String? {
    if (abbr.isBlank()) return null
    TradeHubLogic.nbaTeamKeyForName(abbr)?.let { return it }
    val up = abbr.uppercase(Locale.ROOT)
    NBA_ABBR_TO_KEY[up]?.let { return it }
    return if (up.length in 2..3 && up.all { it.isLetter() }) "nba:$up" else null
}

private fun mapInjuryStatus(statusRaw: String): Pair<String, String> {
    val s = statusRaw.trim()
    return when {
        s.equals("Out", ignoreCase = true) -> "out" to "缺阵"
        s.equals("Day-To-Day", ignoreCase = true) -> "watch" to "每日观察"
        s.equals("Questionable", ignoreCase = true) -> "watch" to "出战成疑"
        s.equals("Probable", ignoreCase = true) -> "watch" to "大概率出战"
        s.isNotBlank() -> {
            val label = if (s.equals("Injured Reserve", ignoreCase = true) || s.equals("IR", ignoreCase = true)) {
                "伤病名单"
            } else {
                "待定"
            }
            "watch" to label
        }
        else -> "watch" to "待定"
    }
}

fun parseInjuriesHub(json: String, playerCn: (String) -> String?): List<NbaInjuryTeamGroup> {
    val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyList()
    val groupsArr = root.optJSONArray("injuries") ?: return emptyList()
    val outGroups = ArrayList<NbaInjuryTeamGroup>()
    for (i in 0 until groupsArr.length()) {
        val group = groupsArr.optJSONObject(i) ?: continue
        val groupDisplay = injuryOptClean(group, "displayName")
        val groupTeamKey = TradeHubLogic.nbaTeamKeyForName(groupDisplay)
        val groupEspnId = injuryOptClean(group, "id")
        val injArr = group.optJSONArray("injuries") ?: continue

        val players = ArrayList<NbaInjuryPlayerItem>()
        var fallbackTeamKey: String? = null
        var fallbackEspnId = ""
        var fallbackTeamDisplay = ""
        var logoFromAthlete = ""

        for (j in 0 until injArr.length()) {
            val inj = injArr.optJSONObject(j) ?: continue
            val athlete = inj.optJSONObject("athlete") ?: continue
            val nameEn = injuryOptClean(athlete, "displayName").ifBlank {
                listOf(injuryOptClean(athlete, "firstName"), injuryOptClean(athlete, "lastName"))
                    .filter { it.isNotBlank() }.joinToString(" ").trim()
            }
            if (nameEn.isBlank()) continue

            val teamObj = athlete.optJSONObject("team")
            val abbr = injuryOptClean(teamObj, "abbreviation")
            val itemTeamKey = injuryAbbrToKey(abbr)
            if (fallbackTeamKey == null) fallbackTeamKey = itemTeamKey
            if (fallbackEspnId.isEmpty()) fallbackEspnId = injuryOptClean(teamObj, "id")
            if (fallbackTeamDisplay.isBlank()) fallbackTeamDisplay = injuryOptClean(teamObj, "displayName")

            if (logoFromAthlete.isBlank()) {
                val logos = teamObj?.optJSONArray("logos")
                val href = if (logos != null && logos.length() > 0) injuryOptClean(logos.optJSONObject(0), "href") else ""
                if (href.isNotBlank()) logoFromAthlete = href
            }

            var athleteId = ""
            val links = athlete.optJSONArray("links")
            if (links != null) {
                for (l in 0 until links.length()) {
                    val href = injuryOptClean(links.optJSONObject(l), "href")
                    val m = INJURY_LINK_ID_RE.find(href)
                    if (m != null) {
                        athleteId = m.groupValues[1]
                        break
                    }
                }
            }
            val rawHeadshot = athlete.optJSONObject("headshot")?.let { injuryOptClean(it, "href") }.orEmpty()
            if (athleteId.isEmpty() && rawHeadshot.isNotEmpty()) {
                INJURY_HEADSHOT_ID_RE.find(rawHeadshot)?.let { athleteId = it.groupValues[1] }
            }

            val headshotUrl = rawHeadshot.ifBlank {
                if (athleteId.isNotBlank()) {
                    "https://a.espncdn.com/i/headshots/nba/players/full/$athleteId.png"
                } else {
                    ""
                }
            }
            val nameCn = runCatching { playerCn(nameEn) }.getOrNull()?.takeIf { it.isNotBlank() } ?: nameEn
            val (groupKey, statusLabel) = mapInjuryStatus(injuryOptClean(inj, "status"))

            val details = inj.optJSONObject("details")
            val typeRaw = injuryOptClean(details, "type")
            val partCn = INJURY_PART_CN[typeRaw.lowercase(Locale.ROOT)]
                ?: if (typeRaw.isNotEmpty()) typeRaw else "伤情未披露"
            val rdRaw = injuryOptClean(details, "returnDate")
            val rdMatch = INJURY_RETURN_DATE_RE.find(rdRaw)
            val dateCn = rdMatch?.let { m ->
                val mon = m.groupValues[2].toInt()
                val day = m.groupValues[3].toInt()
                if (mon in 1..12 && day in 1..31) "${mon}月${day}日" else null
            }
            val detailLine = partCn + if (dateCn != null) " · 预计 $dateCn" else ""

            players.add(
                NbaInjuryPlayerItem(
                    athleteId = athleteId,
                    nameEn = nameEn,
                    nameCn = nameCn,
                    posAbbr = athlete.optJSONObject("position")?.let { injuryOptClean(it, "abbreviation") }.orEmpty(),
                    headshotUrl = headshotUrl,
                    statusLabel = statusLabel,
                    groupKey = groupKey,
                    detailLine = detailLine,
                ),
            )
        }

        if (players.isEmpty()) continue
        val teamKey = groupTeamKey ?: fallbackTeamKey.orEmpty()
        val espnTeamId = groupEspnId.ifBlank { fallbackEspnId }
        val teamNameCn = (if (teamKey.isNotBlank()) TeamDirectory.cnNameForKey(teamKey) else null)
            ?.takeIf { it.isNotBlank() }
            ?: groupDisplay.ifBlank { fallbackTeamDisplay.ifBlank { espnTeamId } }
        val logoUrl = logoFromAthlete.ifBlank {
            if (teamKey.isNotBlank()) TradeHubLogic.nbaLogoUrlForKey(teamKey) else ""
        }
        outGroups.add(
            NbaInjuryTeamGroup(
                teamKey = teamKey,
                espnTeamId = espnTeamId,
                teamNameCn = teamNameCn,
                logoUrl = logoUrl,
                players = players,
            ),
        )
    }
    return outGroups
}

fun filterAndSortInjuryGroups(
    groups: List<NbaInjuryTeamGroup>,
    statusFilter: Int,
    followOnly: Boolean,
    followedTeamKeys: Set<String>,
): Pair<List<NbaInjuryTeamGroup>, Int> {
    val filtered = groups.mapNotNull { g ->
        if (followOnly && (g.teamKey.isBlank() || g.teamKey !in followedTeamKeys)) return@mapNotNull null
        val ps = g.players.filter { p ->
            when (statusFilter) {
                1 -> p.groupKey == "out"
                2 -> p.groupKey == "watch"
                else -> true
            }
        }
        if (ps.isEmpty()) null else g.copy(players = ps)
    }.sortedByDescending { it.teamKey.isNotBlank() && it.teamKey in followedTeamKeys }
    return Pair(filtered, filtered.sumOf { it.players.size })
}

fun summarizeInjuryCounts(groups: List<NbaInjuryTeamGroup>): Triple<Int, Int, Int> {
    var outN = 0
    var watchN = 0
    for (g in groups) {
        for (p in g.players) {
            if (p.groupKey == "out") outN++ else watchN++
        }
    }
    return Triple(outN + watchN, outN, watchN)
}

fun sortZoneCategoriesNbaFirst(cats: List<BoardCategory>): List<BoardCategory> =
    cats.sortedByDescending { it.name.trim().equals("NBA", ignoreCase = true) }
