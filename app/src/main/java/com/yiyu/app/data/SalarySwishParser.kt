package com.yiyu.app.data

import kotlinx.serialization.Serializable
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@Serializable
data class SwPlayer(
    val id: String = "",
    val firstLastEn: String = "",
    val salary: Long = 0L,
    val originSlug: String = "",
    val yearsCovered: Int = 0,
    val optionLabel: String = "",
    val positionAbbr: String = "",
)

@Serializable
data class SwPick(
    val key: String = "",
    val year: Int = 0,
    val round: Int = 1,
    val isOwnOrigin: Boolean = true,
    val originShortCn: String = "",
    val tradedAway: Boolean = false,
    val hasSwap: Boolean = false,
    val conditionTag: String = "",
    val rawTitle: String = "",
    val logoSlug: String = "",
)

@Serializable
data class SwTeamAsset(
    val espnTeamId: String = "",
    val slug: String = "",
    val fetchedAtMs: Long = 0L,
    val rosterCapHit: Long = 0L,
    val deadCapHit: Long = 0L,
    val holds: Long = 0L,
    val basePayroll: Long = rosterCapHit + deadCapHit,
    val capLine: Long = 164_961_000L,
    val taxLine: Long = 200_428_000L,
    val firstApron: Long = 209_015_000L,
    val secondApron: Long = 221_686_000L,
    val hardCapLevel: Int = 0,
    val standardCount: Int = 0,
    val twoWayCount: Int = 0,
    val tpeLines: List<String> = emptyList(),
    val players: List<SwPlayer> = emptyList(),
    val picks: List<SwPick> = emptyList(),
)

object SalarySwishParser {
    private val SAL_RE = Regex("""\$([\d,]+)""")
    private val P_OPT_RE = Regex("""^P(?=\s|\$)""")
    private val T_OPT_RE = Regex("""^T(?=\s|\$)""")

    private val SLUG_BY_KEY: Map<String, String> = mapOf(
        "nba:ATL" to "hawks", "nba:BOS" to "celtics", "nba:BKN" to "nets", "nba:CHA" to "hornets",
        "nba:CHI" to "bulls", "nba:CLE" to "cavaliers", "nba:DAL" to "mavericks", "nba:DEN" to "nuggets",
        "nba:DET" to "pistons", "nba:GSW" to "warriors", "nba:HOU" to "rockets", "nba:IND" to "pacers",
        "nba:MIA" to "heat", "nba:LAC" to "clippers", "nba:LAL" to "lakers", "nba:MEM" to "grizzlies",
        "nba:MIL" to "bucks", "nba:MIN" to "timberwolves", "nba:NOP" to "pelicans", "nba:NYK" to "knicks",
        "nba:OKC" to "thunder", "nba:ORL" to "magic", "nba:PHI" to "sixers", "nba:PHX" to "suns",
        "nba:POR" to "trailblazers", "nba:SAC" to "kings", "nba:SAS" to "spurs", "nba:TOR" to "raptors",
        "nba:UTA" to "jazz", "nba:WAS" to "wizards", "nba:WSH" to "wizards",
    )

    fun slugFor(teamKey: String?, espnTeamId: String): String? {
        SLUG_BY_KEY[teamKey?.trim()]?.let { return it }
        val abbr = teamKey?.substringAfter(':')?.trim()?.uppercase(Locale.US)
        if (!abbr.isNullOrBlank()) SLUG_BY_KEY["nba:$abbr"]?.let { return it }
        return SLUG_BY_KEY[TeamDirectory.keyForNbaEspnTeamId(espnTeamId)]
    }

    fun shouldFetchNetwork(nowMs: Long, fetchedAtMs: Long, hours: Int, forceRefresh: Boolean): Boolean =
        forceRefresh || fetchedAtMs <= 0L || hours <= 0 ||
            nowMs - fetchedAtMs >= normalizeTradeAssetRefreshHours(hours).coerceAtLeast(1) * 3_600_000L

    fun buildConditionTag(rawTitle: String, isOwnOrigin: Boolean, originShortCn: String): String {
        val tag1 = Regex("""protected\s+1-(\d+)""", RegexOption.IGNORE_CASE).find(rawTitle)
            ?.groupValues?.get(1)?.toIntOrNull()
        if (tag1 != null && tag1 > 0) return "前${tag1}保护".take(14)
        val tag2 = Regex("""top-?(\d+)\s*protected""", RegexOption.IGNORE_CASE).find(rawTitle)
            ?.groupValues?.get(1)?.toIntOrNull()
        if (tag2 != null && tag2 > 0) return "前${tag2}保护".take(14)
        if (rawTitle.contains("in contention", ignoreCase = true)) return "归属待定"
        if (rawTitle.contains("has swap option", ignoreCase = true)) return "含互换"
        if (rawTitle.contains("swap option", ignoreCase = true)) return "含互换"
        val shortCn = originShortCn.ifBlank { "未知队" }
        return (if (isOwnOrigin) "本队签" else "原${shortCn}签").take(14)
    }

    private fun directTd(tr: Element): List<Element> = tr.children().filter { it.tagName() == "td" }

    private fun seasonLabelOf(nowMs: Long): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("America/New_York"))
        cal.timeInMillis = nowMs
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val startYear = if (m >= 7) y else y - 1
        return String.format(Locale.US, "%d-%02d", startYear, (startYear + 1) % 100)
    }

    private fun amountOf(text: String): Long {
        val m = Regex("""-?\$[\d,]+""").find(text) ?: return 0L
        return m.value.replace("$", "").replace(",", "").toLongOrNull() ?: 0L
    }

    fun parse(html: String, espnTeamId: String, slug: String, nowMs: Long): SwTeamAsset? {
        if (html.isBlank()) return null
        val doc = Jsoup.parse(html)
        val ownKey = TeamDirectory.keyForNbaEspnTeamId(espnTeamId)
        val ownCn = TeamDirectory.cnNameForKey(ownKey)

        val stdTable = doc.select("table").firstOrNull {
            it.selectFirst("thead th")?.text()?.startsWith("Standard Roster") == true
        } ?: return null
        val headThs = stdTable.select("thead th").map { it.text().trim() }
        val declaredN = Regex("""Standard Roster \((\d+)""").find(headThs.firstOrNull().orEmpty())
            ?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val labelNow = seasonLabelOf(nowMs)
        val exactSeasonIdx = headThs.indexOfFirst { it == labelNow }
        val seasonIdx = if (exactSeasonIdx >= 0) exactSeasonIdx else 6

        val bodyRows = stdTable.selectFirst("tbody")?.children()?.filter { it.tagName() == "tr" } ?: emptyList()
        val parsedPlayers = ArrayList<SwPlayer>()
        for (tr in bodyRows) {
            val tds = directTd(tr)
            if (tds.size <= 7 || tds[0].text().contains("TOTAL", ignoreCase = true)) continue
            if (seasonIdx >= tds.size) continue
            val rawName = tds[0].text().trim()
            if (rawName.isEmpty()) continue
            val firstLast = if (rawName.contains(',')) {
                (rawName.substringAfter(',').trim() + " " + rawName.substringBefore(',').trim()).trim()
            } else {
                rawName
            }
            val salMatch = SAL_RE.find(tds[seasonIdx].text()) ?: continue
            val salary = salMatch.groupValues[1].replace(",", "").toLongOrNull() ?: continue
            if (salary <= 0L) continue
            val posAbbr = tds.getOrNull(4)?.text()?.trim()?.substringBefore(',')?.trim().orEmpty().take(4)
            var covered = 0
            var lastIdx = -1
            for (i in seasonIdx until tds.size) {
                val amt = SAL_RE.find(tds[i].text())?.groupValues?.get(1)?.replace(",", "")?.toLongOrNull() ?: 0L
                if (amt <= 0L) break
                covered++
                lastIdx = i
            }
            val lastCellText = if (lastIdx >= seasonIdx) tds[lastIdx].text().trim() else ""
            val optLabel = when {
                P_OPT_RE.containsMatchIn(lastCellText) -> "球员选项"
                T_OPT_RE.containsMatchIn(lastCellText) -> "球队选项"
                else -> ""
            }
            val cleanId = firstLast.filter { it.isLetterOrDigit() }.lowercase(Locale.US)
            parsedPlayers.add(
                SwPlayer(
                    id = "sw_${slug}_$cleanId",
                    firstLastEn = firstLast,
                    salary = salary,
                    originSlug = slug,
                    yearsCovered = covered,
                    optionLabel = optLabel,
                    positionAbbr = posAbbr,
                ),
            )
        }
        val cleanPlayers = parsedPlayers.distinctBy { it.id }
        val minPlayers = if (declaredN in 1..9) declaredN else 10
        if (cleanPlayers.size < minPlayers) return null

        val twoWayFromText = Regex("""TWO-WAY CONTRACTS:\s*(\d+)""", RegexOption.IGNORE_CASE)
            .find(doc.text())?.groupValues?.get(1)?.toIntOrNull()
        val twoWayCount = if (twoWayFromText != null) {
            twoWayFromText
        } else {
            val twTable = doc.select("table").firstOrNull {
                it.selectFirst("thead th")?.text()?.trim()?.startsWith("Two-Way") == true
            }
            twTable?.select("tbody tr")?.count { tr ->
                val firstCell = directTd(tr).firstOrNull()?.text().orEmpty()
                firstCell.isNotBlank() && !firstCell.contains("TOTAL", ignoreCase = true)
            } ?: 0
        }

        val labels = setOf("ROSTER CAP HIT", "DEAD CAP HIT", "HOLDS", "CAP", "LUXURY TAX", "APRON", "2ND APRON")
        val sums = HashMap<String, Long>()
        for (tr in doc.select("tr")) {
            val tds = tr.children().filter { it.tagName() == "td" || it.tagName() == "th" }
            for (i in tds.indices) {
                val lbl = tds[i].text().trim()
                if (lbl in labels && lbl !in sums) {
                    val valCell = tds.drop(i + 1).map { it.text().trim() }.firstOrNull { it.isNotEmpty() }.orEmpty()
                    sums[lbl] = amountOf(valCell)
                }
            }
        }
        val rosterCapHit = sums["ROSTER CAP HIT"] ?: 0L
        if (rosterCapHit <= 0L) return null
        val deadCapHit = (sums["DEAD CAP HIT"] ?: 0L).coerceAtLeast(0L)
        val holds = (sums["HOLDS"] ?: 0L).coerceAtLeast(0L)
        val capLine = (sums["CAP"] ?: 0L).takeIf { it > 0L } ?: 164_961_000L
        val taxLine = (sums["LUXURY TAX"] ?: 0L).takeIf { it > 0L } ?: 200_428_000L
        val apron1 = (sums["APRON"] ?: 0L).takeIf { it > 0L } ?: 209_015_000L
        val apron2 = (sums["2ND APRON"] ?: 0L).takeIf { it > 0L } ?: 221_686_000L

        val hcText = Regex("""HARD CAPPED\s*:\s*(No|1st Apron|2nd Apron)""", RegexOption.IGNORE_CASE)
            .find(doc.text())?.groupValues?.get(1).orEmpty().lowercase(Locale.US)
        val hardCapLevel = if (hcText == "1st apron") 1 else if (hcText == "2nd apron") 2 else 0

        val tpeList = ArrayList<String>()
        val tpeTable = doc.select("table").firstOrNull {
            val hs = it.select("thead th").map { th -> th.text().trim() }
            "Remaining" in hs && "End Date" in hs
        }
        if (tpeTable != null) {
            val heads = tpeTable.select("thead th").map { it.text().trim() }
            val remIdx = heads.indexOf("Remaining")
            val endIdx = heads.indexOf("End Date")
            if (remIdx >= 0 && endIdx >= 0) {
                val sdf = SimpleDateFormat("MMM d, yyyy", Locale.US).apply { isLenient = false }
                val rows = tpeTable.selectFirst("tbody")?.children()?.filter { it.tagName() == "tr" } ?: emptyList()
                for (tr in rows) {
                    val tds = directTd(tr)
                    if (tds.size <= maxOf(remIdx, endIdx)) continue
                    val endText = tds[endIdx].text().trim()
                    val endMs = runCatching { sdf.parse(endText)?.time }.getOrNull() ?: continue
                    if (endMs >= nowMs) {
                        tpeList.add("${tds[remIdx].text().trim()} · ${endText}到期")
                        if (tpeList.size >= 4) break
                    }
                }
            }
        }

        val picksList = ArrayList<SwPick>()
        val dtTable = doc.selectFirst("table#sw_teamProfile__draftTable")
        if (dtTable != null) {
            val years = dtTable.select("thead th").drop(1).mapNotNull { it.text().trim().toIntOrNull() }
            val dRows = dtTable.selectFirst("tbody")?.children()?.filter { it.tagName() == "tr" } ?: emptyList()
            var seq = 0
            for (tr in dRows) {
                val rowTds = directTd(tr)
                if (rowTds.isEmpty()) continue
                val rLabel = rowTds[0].text().trim()
                val roundNum = if (rLabel == "Round 1") 1 else if (rLabel == "Round 2") 2 else -1
                if (roundNum < 1) continue
                val colCount = minOf(years.size, rowTds.size - 1)
                for (ci in 0 until colCount) {
                    val yearVal = years[ci]
                    val cellTd = rowTds[ci + 1]
                    for (child in cellTd.children()) {
                        val childIsQ = child.hasClass("q")
                        val hasDPick = child.hasClass("d_pick") || child.select("div.d_pick").isNotEmpty()
                        if (!childIsQ && !hasDPick) continue
                        val rawTitle = if (child.attr("title").isNotBlank()) {
                            child.attr("title")
                        } else {
                            child.getAllElements().firstOrNull { it.attr("title").isNotBlank() }?.attr("title").orEmpty()
                        }
                        val logoImg = child.select("img").firstOrNull { it.attr("src").contains("/logos/") }
                            ?: child.selectFirst("img")
                        val logoSrc = logoImg?.attr("src").orEmpty()
                        val logoSlugVal = Regex("""/logos/([^/]+)\.svg""").find(logoSrc)?.groupValues?.get(1).orEmpty()
                        val altText = logoImg?.attr("alt").orEmpty().removePrefix("Logo of the ").trim()
                        val originEnName = if (altText.isNotBlank()) altText else logoSlugVal
                        val originKeyVal = TeamDirectory.keyForInLeague("basketball/nba", originEnName)
                        val cnName = originKeyVal?.let { TeamDirectory.cnNameForKey(it) }
                            ?: TeamDirectory.cnNameForEnglish(originEnName, "basketball/nba")
                            ?: originEnName
                        val shortCn = cnName.ifBlank { "未知队" }
                        val isOwnFlag = (originKeyVal != null && originKeyVal == ownKey) || (ownCn != null && shortCn == ownCn)
                        val tradedFlag = child.select("div.d_pick_traded").isNotEmpty() ||
                            rawTitle.startsWith("Pick traded away")
                        val swapFlag = rawTitle.contains("has swap option", ignoreCase = true) ||
                            rawTitle.contains("swap option", ignoreCase = true)
                        val hrefAttr = child.selectFirst("a[href]")?.attr("href").orEmpty()
                        val hrefClean = hrefAttr.filter { it.isLetterOrDigit() }
                        seq++
                        val idPart = if (hrefClean.isNotEmpty()) hrefClean else seq.toString()
                        val pickKey = "${yearVal}_${roundNum}_" + idPart + "_" + shortCn + "_" + rawTitle.hashCode().toString(16) + "_$seq"
                        val condTag = buildConditionTag(rawTitle, isOwnFlag, shortCn)
                        picksList.add(
                            SwPick(
                                key = pickKey,
                                year = yearVal,
                                round = roundNum,
                                isOwnOrigin = isOwnFlag,
                                originShortCn = shortCn,
                                tradedAway = tradedFlag,
                                hasSwap = swapFlag,
                                conditionTag = condTag,
                                rawTitle = rawTitle,
                                logoSlug = logoSlugVal,
                            ),
                        )
                    }
                }
            }
        }

        return SwTeamAsset(espnTeamId, slug, nowMs, rosterCapHit, deadCapHit, holds, rosterCapHit + deadCapHit, capLine, taxLine, apron1, apron2, hardCapLevel, if (declaredN > 0) declaredN else cleanPlayers.size, twoWayCount, tpeList.take(4), cleanPlayers, picksList)
    }
}
