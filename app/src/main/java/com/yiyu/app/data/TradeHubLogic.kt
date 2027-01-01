package com.yiyu.app.data

import org.json.JSONObject
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class TradeHubEntry(
    val id: String,
    val entryType: String,
    val timeMs: Long,
    val kindLabel: String,
    val teamAKey: String = "",
    val teamAId: String = "",
    val teamACn: String = "",
    val teamALogo: String? = null,
    val teamBKey: String = "",
    val teamBId: String = "",
    val teamBCn: String = "",
    val teamBLogo: String? = null,
    val teamAGets: List<String> = emptyList(),
    val teamBGets: List<String> = emptyList(),
    val rawText: String = "",
    val relatedTeamKeys: List<String> = emptyList(),
    val relatedLogoUrls: List<String> = emptyList(),
    val webUrl: String = "",
    val teamAActionLabel: String = "得到",
    val teamBActionLabel: String = "得到",
    val origin: String = "",
)

object TradeHubLogic {
    private val ISO_RE = Regex("""^(\d{4}-\d{2}-\d{2}T\d{2}:\d{2})(?::(\d{2}))?""")
    private val SPLIT_RE = Regex("""(?:,\s*(?:and\s+)?|\s+and\s+)""", RegexOption.IGNORE_CASE)
    private val TRADE_RE = Regex("""^Acquired\s+(.+?)\s+from\s+(?:the\s+)?(.+?)\s+(?:in exchange for|for)\s+(.+?)\.?$""", RegexOption.IGNORE_CASE)
    private val TRADED_TO_FOR_RE = Regex("""^Traded\s+(.+?)\s+to\s+(?:the\s+)?(.+?)\s+(?:in exchange for|for)\s+(.+?)\.?$""", RegexOption.IGNORE_CASE)
    private val TRADED_TO_RE = Regex("""^Traded\s+(.+?)\s+to\s+(?:the\s+)?(.+?)\.?$""", RegexOption.IGNORE_CASE)
    private val POS_PREFIX_RE = Regex("""^(?:PG|SG|SF|PF|Gs|Fs|Cs|G|F|C)\s+""")
    private val LEAD_ARTICLE_RE = Regex("""^(?:a|an|the)\s+""")
    private val LEAD_AND_RE = Regex("""^and\s+""", RegexOption.IGNORE_CASE)

    private val NBA_CITY_ALIAS: Map<String, String> = mapOf(
        "brooklyn" to "nba:BKN",
        "neworleans" to "nba:NOP",
        "newyork" to "nba:NYK",
        "lalakers" to "nba:LAL",
        "laclippers" to "nba:LAC",
        "losangeleslakers" to "nba:LAL",
        "losangelesclippers" to "nba:LAC",
        "oklahomacity" to "nba:OKC",
        "sanantonio" to "nba:SAS",
        "goldenstate" to "nba:GSW",
        "utah" to "nba:UTA",
        "indiana" to "nba:IND",
        "miami" to "nba:MIA",
        "boston" to "nba:BOS",
        "denver" to "nba:DEN",
        "chicago" to "nba:CHI",
        "cleveland" to "nba:CLE",
        "dallas" to "nba:DAL",
        "detroit" to "nba:DET",
        "houston" to "nba:HOU",
        "memphis" to "nba:MEM",
        "milwaukee" to "nba:MIL",
        "minnesota" to "nba:MIN",
        "orlando" to "nba:ORL",
        "philadelphia" to "nba:PHI",
        "phoenix" to "nba:PHX",
        "portland" to "nba:POR",
        "sacramento" to "nba:SAC",
        "toronto" to "nba:TOR",
        "washington" to "nba:WAS",
        "atlanta" to "nba:ATL",
        "charlotte" to "nba:CHA",
    )

    fun sha256Hex(raw: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        val chars = "0123456789abcdef"
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            val v = b.toInt() and 0xFF
            sb.append(chars[v shr 4]).append(chars[v and 0x0F])
        }
        return sb.toString()
    }

    fun parseIsoToMs(iso: String): Long {
        val m = ISO_RE.find(iso.trim()) ?: return 0L
        val sec = m.groupValues.getOrNull(2)?.takeIf { it.isNotBlank() } ?: "00"
        val normalized = "${m.groupValues[1]}:$sec"
        return runCatching {
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
                isLenient = false
            }
            sdf.parse(normalized)?.time ?: 0L
        }.getOrDefault(0L)
    }

    fun nbaLogoUrlForKey(teamKey: String): String {
        val slug = when (teamKey) {
            "nba:NOP" -> "no"
            "nba:UTA" -> "utah"
            else -> teamKey.removePrefix("nba:").lowercase(Locale.ROOT)
        }
        return "https://a.espncdn.com/i/teamlogos/nba/500/$slug.png"
    }

    fun daysUntilTradeDeadline(nowMs: Long, deadlineDate: String = TradeRuleEngine.DEADLINE_BJ): Int? {
        val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).apply {
            timeZone = TimeZone.getTimeZone("Asia/Shanghai")
            isLenient = false
        }
        val todayStr = dayFmt.format(Date(nowMs))
        val todayStart = runCatching { dayFmt.parse(todayStr)?.time }.getOrNull() ?: return null
        val deadlineStart = runCatching { dayFmt.parse(deadlineDate)?.time }.getOrNull() ?: return null
        val days = (deadlineStart - todayStart) / 86_400_000L
        return if (days < 0L) null else days.toInt()
    }

    fun tradeDeadlineLabel(daysLeft: Int?): String = when (daysLeft) {
        null -> ""
        0 -> "今天截止"
        else -> "还剩 $daysLeft 天"
    }

    private val QUICK_TEAM_KEYS: List<String> = listOf(
        "nba:ATL", "nba:BOS", "nba:BKN", "nba:CHA", "nba:CHI", "nba:CLE", "nba:DAL", "nba:DEN",
        "nba:DET", "nba:GSW", "nba:HOU", "nba:IND", "nba:LAC", "nba:LAL", "nba:MEM", "nba:MIA",
        "nba:MIL", "nba:MIN", "nba:NOP", "nba:NYK", "nba:OKC", "nba:ORL", "nba:PHI", "nba:PHX",
        "nba:POR", "nba:SAC", "nba:SAS", "nba:TOR", "nba:UTA", "nba:WAS",
    )

    private val QUICK_SHORT_CN: Map<String, String> = mapOf(
        "nba:ATL" to "老鹰", "nba:BOS" to "凯尔特人", "nba:BKN" to "篮网", "nba:CHA" to "黄蜂",
        "nba:CHI" to "公牛", "nba:CLE" to "骑士", "nba:DAL" to "独行侠", "nba:DEN" to "掘金",
        "nba:DET" to "活塞", "nba:GSW" to "勇士", "nba:HOU" to "火箭", "nba:IND" to "步行者",
        "nba:LAC" to "快船", "nba:LAL" to "湖人", "nba:MEM" to "灰熊", "nba:MIA" to "热火",
        "nba:MIL" to "雄鹿", "nba:MIN" to "森林狼", "nba:NOP" to "鹈鹕", "nba:NYK" to "尼克斯",
        "nba:OKC" to "雷霆", "nba:ORL" to "魔术", "nba:PHI" to "76人", "nba:PHX" to "太阳",
        "nba:POR" to "开拓者", "nba:SAC" to "国王", "nba:SAS" to "马刺", "nba:TOR" to "猛龙",
        "nba:UTA" to "爵士", "nba:WAS" to "奇才",
    )

    fun quickTrackTeamPool(): List<Triple<String, String, String?>> =
        QUICK_TEAM_KEYS.map { k ->
            Triple(k, QUICK_SHORT_CN[k] ?: TeamDirectory.cnNameForKey(k).orEmpty(), nbaLogoUrlForKey(k))
        }

    fun nbaTeamKeyForName(raw: String): String? {
        val s = raw.trim()
        if (s.isBlank()) return null
        TeamDirectory.keyForInLeague("basketball/nba", s)?.let { return it }
        TeamDirectory.keyForInLeague("basketball/nba", s.replace("L.A.", "LA", ignoreCase = true))?.let { return it }
        val n = s.lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }
        return NBA_CITY_ALIAS[n]
    }

    fun splitAssets(raw: String): List<String> {
        val base = raw.trim().removeSuffix(".")
        if (base.isBlank()) return emptyList()
        return base.split(SPLIT_RE)
            .map { it.trim().removeSuffix(".").trim().replace(LEAD_AND_RE, "").trim() }
            .filter { it.isNotBlank() }
    }

    fun cleanAsset(en: String, playerCn: (String) -> String?): String {
        val seg = en.trim().replace(POS_PREFIX_RE, "").trim()
        if (seg.isBlank()) return ""
        val low = seg.lowercase(Locale.ROOT).replace('-', ' ').replace(Regex("""\s+"""), " ").trim()
        val noArt = low.replace(LEAD_ARTICLE_RE, "").replace(Regex("""\bdraft\s+(?=pick)"""), "").trim()
        when {
            "draft consideration" in noArt -> return "选秀权补偿"
            "second round pick swap" in noArt -> return "次轮签互换权"
            "future second round pick" in noArt -> return "未来次轮签"
            "second round pick" in noArt -> return "次轮签"
            "first round pick swap" in noArt -> return "首轮签互换权"
            "first round pick" in noArt -> return "首轮签"
            "cash" in low -> return "现金"
        }
        val cn = runCatching { playerCn(seg) }.getOrNull()
        return cn?.takeIf { it.isNotBlank() } ?: seg
    }

    private val YEAR_FIND_RE = Regex("""\b(?:19|20)\d{2}\b""")
    private val PURE_YEARS_RE = Regex("""^(?:and\s+)?(?:19|20)\d{2}(?:\s*(?:and|,)\s*(?:19|20)\d{2})*$""", RegexOption.IGNORE_CASE)
    private val PICK_QTY_RE = Regex("""^(?:the\s+)?(\d+|one|two|three|four|five|six|seven|eight|nine|ten)\s+""", RegexOption.IGNORE_CASE)
    private val NUM_WORD_TO_INT = mapOf(
        "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5,
        "six" to 6, "seven" to 7, "eight" to 8, "nine" to 9, "ten" to 10,
    )

    private data class DraftParsed(val kind: String, val yearTag: String, val count: Int)

    private fun draftKindAndCount(seg: String): DraftParsed? {
        val rawLow = seg.lowercase(Locale.ROOT)
        val years = YEAR_FIND_RE.findAll(rawLow).map { it.value }.distinct().sorted().toList()
        val norm = rawLow
            .replace(YEAR_FIND_RE, " ")
            .replace('-', ' ')
            .replace(Regex("""\b1st\b"""), "first")
            .replace(Regex("""\b2nd\b"""), "second")
            .replace("rounder", "round pick")
            .replace(Regex("""\bdraft\s+(?=pick)"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
        val kind = when {
            "first round pick" in norm && "swap" in norm -> "first_swap"
            "second round pick" in norm && "swap" in norm -> "second_swap"
            "first round pick" in norm -> "first_pick"
            "second round pick" in norm -> "second_pick"
            else -> return null
        }
        val qm = PICK_QTY_RE.find(norm)
        val rawCount = qm?.groupValues?.getOrNull(1)?.let { raw ->
            raw.toIntOrNull() ?: NUM_WORD_TO_INT[raw.lowercase(Locale.ROOT)]
        } ?: 1
        val count = maxOf(rawCount, years.size).coerceIn(1, 30)
        val yearTag = when {
            years.isNotEmpty() -> years.joinToString("/")
            "future" in norm -> "未来"
            else -> ""
        }
        return DraftParsed(kind, yearTag, count)
    }

    private fun formatDraftKindLabel(kind: String, yearTag: String, n: Int): String {
        val base = when (kind) {
            "first_pick" -> "首轮"
            "second_pick" -> "次轮"
            "first_swap" -> "首轮互换"
            "second_swap" -> "次轮互换"
            else -> "选秀权"
        }
        return when {
            yearTag.isEmpty() -> "$base ×$n"
            yearTag == "未来" -> "未来$base ×$n"
            else -> "$yearTag $base ×$n"
        }
    }

    /** 按（类别, 年份标签）汇总选秀权数量并带年份展示（如「2028 首轮 ×1」「次轮互换 ×1」「未来次轮 ×1」）；原文未写年份不编年份。 */
    fun cleanAssetList(segments: List<String>, playerCn: (String) -> String?): List<String> {
        // splitAssets 会把「2027 and 2029 first-round picks」从 and 处拆开，先把孤立年份段与相邻选秀段合并回去
        val mergedSegs = ArrayList<String>()
        var i = 0
        while (i < segments.size) {
            val s = segments[i].trim()
            if (PURE_YEARS_RE.matches(s)) {
                when {
                    i + 1 < segments.size && (segments[i + 1].contains("round", true) || segments[i + 1].contains("pick", true)) -> {
                        mergedSegs.add("$s ${segments[i + 1].trim()}")
                        i += 2
                        continue
                    }
                    mergedSegs.isNotEmpty() -> {
                        mergedSegs[mergedSegs.lastIndex] = mergedSegs.last() + " " + s
                        i++
                        continue
                    }
                }
            }
            mergedSegs.add(s)
            i++
        }
        val totals = LinkedHashMap<Pair<String, String>, Int>()
        val parsed = mergedSegs.map { seg -> Pair(seg, draftKindAndCount(seg)) }
        parsed.forEach { (_, info) ->
            if (info != null) {
                val key = info.kind to info.yearTag
                totals[key] = (totals[key] ?: 0) + info.count
            }
        }
        val emitted = HashSet<Pair<String, String>>()
        val out = ArrayList<String>()
        for ((seg, info) in parsed) {
            if (info != null) {
                val key = info.kind to info.yearTag
                if (emitted.add(key)) {
                    out.add(formatDraftKindLabel(key.first, key.second, totals[key] ?: info.count))
                }
            } else {
                val cleaned = cleanAsset(seg, playerCn)
                if (cleaned.isNotBlank()) out.add(cleaned)
            }
        }
        return out
    }

    private val PLAYER_ASSET_EN_NAME_RE = Regex("""^[A-Za-z][A-Za-z .'-]{1,48}$""")

    private fun hasCjkLetter(s: String): Boolean = s.any { it.code in 0x4E00..0x9FFF }

    fun remapTradeEntryAssets(entry: TradeHubEntry, playerCn: (String) -> String?): TradeHubEntry {
        if (entry.origin == "shams") {
            val parsed = parseShamsTradeAssets(entry.rawText, playerCn) ?: return entry
            return entry.copy(teamAGets = parsed.first, teamBGets = parsed.second)
        }
        if (entry.entryType != "trade") return entry
        val desc = entry.rawText
        TRADE_RE.find(desc)?.let { m ->
            return entry.copy(
                teamAGets = cleanAssetList(splitAssets(m.groupValues[1]), playerCn),
                teamBGets = cleanAssetList(splitAssets(m.groupValues[3]), playerCn),
            )
        }
        TRADED_TO_FOR_RE.find(desc)?.let { m ->
            val gGive = m.groupValues[1]
            val gBack = m.groupValues[3]
            return entry.copy(
                teamAGets = cleanAssetList(splitAssets(gBack), playerCn),
                teamBGets = cleanAssetList(splitAssets(gGive), playerCn),
            )
        }
        TRADED_TO_RE.find(desc)?.let { m ->
            val assets = cleanAssetList(splitAssets(m.groupValues[1]), playerCn)
            return entry.copy(teamAGets = assets, teamBGets = assets)
        }
        return entry
    }

    fun applyTradeAssetNameOverrides(entry: TradeHubEntry, overrides: Map<String, String>): TradeHubEntry {
        if (entry.entryType != "trade" || overrides.isEmpty()) return entry
        return entry.copy(
            teamAGets = entry.teamAGets.map { overrides[it] ?: it },
            teamBGets = entry.teamBGets.map { overrides[it] ?: it },
        )
    }

    fun findUntranslatedPlayerAssets(entries: List<TradeHubEntry>): List<String> {
        val out = LinkedHashSet<String>()
        for (e in entries) {
            if (e.entryType != "trade") continue
            for (s in (e.teamAGets + e.teamBGets)) {
                val t = s.trim()
                if (t.isNotEmpty() && !hasCjkLetter(t) && PLAYER_ASSET_EN_NAME_RE.matches(t)) out.add(t)
            }
        }
        return out.toList()
    }

    fun cleanPlayerNameTranslation(enSource: String, rawTranslated: String?): String? {
        val s = rawTranslated?.trim().orEmpty()
        if (s.isEmpty()) return null
        val innerMatches = Regex("""[（(]([^（）()]+)[）)]""").findAll(s).toList()
        var cand = innerMatches.lastOrNull()?.groupValues?.getOrNull(1)?.trim().orEmpty()
        if (cand.isEmpty() || !hasCjkLetter(cand)) cand = s
        cand = cand
            .replace(' ', ' ')
            .replace('-', '·')
            .replace('‑', '·')
            .replace('–', '·')
            .replace('—', '·')
            .trim(' ', '·')
        if (cand.isEmpty() || !hasCjkLetter(cand)) return null
        if (Regex("""[A-Za-z]{3,}""").containsMatchIn(cand)) return null
        if (Regex("""\bJr\.?\b""", RegexOption.IGNORE_CASE).containsMatchIn(enSource) && cand.endsWith("二世")) {
            cand = "小" + cand.removeSuffix("二世")
        }
        return cand
    }

    private fun parseTeamObject(t: org.json.JSONObject): Pair<String?, Triple<String, String, String?>> {
        val display = t.optString("displayName", "")
        val loc = t.optString("location", "")
        val nm = t.optString("name", "")
        val abbr = t.optString("abbreviation", "")
        val key = TeamDirectory.teamKeyFromEspn("basketball/nba", display, nm.ifBlank { abbr }, loc, nm)
        val id = t.optString("id", "")
        val logos = t.optJSONArray("logos")
        val logo = logos?.optJSONObject(0)?.optString("href")?.takeIf { it.isNotBlank() }
            ?: key?.let { nbaLogoUrlForKey(it) }
        val cn = TeamDirectory.cnNameForKey(key) ?: display.ifBlank { loc }
        return key to Triple(id, cn, logo)
    }

    fun parseTransactions(json: String, playerCn: (String) -> String?): List<TradeHubEntry> {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyList()
        val arr = root.optJSONArray("transactions") ?: return emptyList()
        val espnIdByKey = HashMap<String, String>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val teamObj = o.optJSONObject("team") ?: continue
            val (key, triple) = parseTeamObject(teamObj)
            if (!key.isNullOrBlank() && triple.first.isNotBlank()) {
                espnIdByKey.putIfAbsent(key, triple.first)
            }
        }

        val out = ArrayList<TradeHubEntry>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val date = o.optString("date", "")
            val desc = o.optString("description", "")
            if (desc.isBlank()) continue
            val teamObj = o.optJSONObject("team")
            val (aKeyRaw, aInfo) = if (teamObj != null) parseTeamObject(teamObj) else null to Triple("", "", null)
            val aKey = aKeyRaw.orEmpty()
            val aId = aInfo.first
            val aCn = aInfo.second
            val aLogo = aInfo.third

            val m = TRADE_RE.find(desc)
            when {
                m != null -> {
                    val g1 = m.groupValues[1]
                    val g2 = m.groupValues[2].trim()
                    val g3 = m.groupValues[3]
                    val bKey = nbaTeamKeyForName(g2).orEmpty()
                    val bCn = TeamDirectory.cnNameForKey(bKey) ?: g2
                    val bLogo = if (bKey.isNotBlank()) nbaLogoUrlForKey(bKey) else null
                    val bId = if (bKey.isNotBlank()) espnIdByKey[bKey].orEmpty() else ""
                    val pairKey = listOf(aKey, bKey).sorted().joinToString("|")
                    val id = "tx_" + sha256Hex("$date|$pairKey").take(16)
                    out.add(
                        TradeHubEntry(
                            id = id,
                            entryType = "trade",
                            timeMs = parseIsoToMs(date),
                            kindLabel = "交易达成",
                            teamAKey = aKey,
                            teamAId = aId,
                            teamACn = aCn,
                            teamALogo = aLogo,
                            teamBKey = bKey,
                            teamBId = bId,
                            teamBCn = bCn,
                            teamBLogo = bLogo,
                            teamAGets = cleanAssetList(splitAssets(g1), playerCn),
                            teamBGets = cleanAssetList(splitAssets(g3), playerCn),
                            rawText = desc,
                        ),
                    )
                }
                TRADED_TO_FOR_RE.find(desc) != null -> {
                    val mt = TRADED_TO_FOR_RE.find(desc)!!
                    val gGive = mt.groupValues[1]
                    val toTeam = mt.groupValues[2].trim()
                    val gBack = mt.groupValues[3]
                    val bKey = nbaTeamKeyForName(toTeam).orEmpty()
                    val bCn = TeamDirectory.cnNameForKey(bKey) ?: toTeam
                    val bLogo = if (bKey.isNotBlank()) nbaLogoUrlForKey(bKey) else null
                    val bId = if (bKey.isNotBlank()) espnIdByKey[bKey].orEmpty() else ""
                    val pairKey = listOf(aKey, bKey).sorted().joinToString("|")
                    val id = "tx_" + sha256Hex("$date|$pairKey").take(16)
                    out.add(
                        TradeHubEntry(
                            id = id,
                            entryType = "trade",
                            timeMs = parseIsoToMs(date),
                            kindLabel = "交易达成",
                            teamAKey = aKey,
                            teamAId = aId,
                            teamACn = aCn,
                            teamALogo = aLogo,
                            teamBKey = bKey,
                            teamBId = bId,
                            teamBCn = bCn,
                            teamBLogo = bLogo,
                            teamAGets = cleanAssetList(splitAssets(gBack), playerCn),
                            teamBGets = cleanAssetList(splitAssets(gGive), playerCn),
                            rawText = desc,
                        ),
                    )
                }
                TRADED_TO_RE.find(desc) != null -> {
                    val mt = TRADED_TO_RE.find(desc)!!
                    val gAssets = mt.groupValues[1]
                    val toTeam = mt.groupValues[2].trim()
                    val bKey = nbaTeamKeyForName(toTeam).orEmpty()
                    val bCn = TeamDirectory.cnNameForKey(bKey) ?: toTeam
                    val bLogo = if (bKey.isNotBlank()) nbaLogoUrlForKey(bKey) else null
                    val bId = if (bKey.isNotBlank()) espnIdByKey[bKey].orEmpty() else ""
                    val pairKey = listOf(aKey, bKey).sorted().joinToString("|")
                    val id = "tx_" + sha256Hex("$date|$pairKey").take(16)
                    val assets = cleanAssetList(splitAssets(gAssets), playerCn)
                    out.add(
                        TradeHubEntry(
                            id = id,
                            entryType = "trade",
                            timeMs = parseIsoToMs(date),
                            kindLabel = "交易达成",
                            teamAKey = aKey,
                            teamAId = aId,
                            teamACn = aCn,
                            teamALogo = aLogo,
                            teamBKey = bKey,
                            teamBId = bId,
                            teamBCn = bCn,
                            teamBLogo = bLogo,
                            teamAGets = assets,
                            teamBGets = assets,
                            teamAActionLabel = "送出",
                            teamBActionLabel = "得到",
                            rawText = desc,
                        ),
                    )
                }
                desc.contains("in exchange for", ignoreCase = true) || desc.contains("trade", ignoreCase = true) -> {
                    val id = "tx_" + sha256Hex("$date|$aKey|$desc").take(16)
                    out.add(
                        TradeHubEntry(
                            id = id,
                            entryType = "trade",
                            timeMs = parseIsoToMs(date),
                            kindLabel = "交易达成",
                            teamAKey = aKey,
                            teamAId = aId,
                            teamACn = aCn,
                            teamALogo = aLogo,
                            rawText = desc,
                        ),
                    )
                }
                else -> {
                    val kind = when {
                        desc.startsWith("Signed ", ignoreCase = true) -> "官方签约"
                        desc.startsWith("Waived ", ignoreCase = true) -> "官方裁减"
                        else -> "官方调整"
                    }
                    val id = "tx_" + sha256Hex("$date|$aKey|$desc").take(16)
                    out.add(
                        TradeHubEntry(
                            id = id,
                            entryType = "official_other",
                            timeMs = parseIsoToMs(date),
                            kindLabel = kind,
                            teamAKey = aKey,
                            teamAId = aId,
                            teamACn = aCn,
                            teamALogo = aLogo,
                            rawText = desc,
                        ),
                    )
                }
            }
        }
        return out.distinctBy { it.id }
    }

    fun parseShams(json: String): List<TradeHubEntry> {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyList()
        val cols = root.optJSONArray("columns") ?: return emptyList()
        var feed: org.json.JSONArray? = null
        for (i in 0 until cols.length()) {
            val col = cols.optJSONObject(i) ?: continue
            if (col.optString("name") == "middlecolumn") {
                feed = col.optJSONArray("items")?.optJSONObject(0)?.optJSONArray("feed")
                break
            }
        }
        val arr = feed ?: return emptyList()
        val out = ArrayList<TradeHubEntry>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            if (item.optString("type") != "shortstop") continue
            val cats = item.optJSONArray("categories") ?: continue
            var isNba = false
            for (c in 0 until cats.length()) {
                val cat = cats.optJSONObject(c) ?: continue
                if (cat.optString("type") == "league" && cat.optString("description") == "NBA") {
                    isNba = true
                    break
                }
            }
            if (!isNba) continue
            val rawId = item.optString("id", "")
            if (rawId.isBlank()) continue
            val logoByKey = LinkedHashMap<String, String>()
            for (c in 0 until cats.length()) {
                val cat = cats.optJSONObject(c) ?: continue
                if (cat.optString("type") == "team") {
                    val k = nbaTeamKeyForName(cat.optString("description", ""))
                    if (k != null && k !in logoByKey) {
                        val href = cat.optJSONArray("images")?.optJSONObject(0)?.optString("href")?.takeIf { it.isNotBlank() }
                            ?: nbaLogoUrlForKey(k)
                        logoByKey[k] = href
                    }
                }
            }
            val links = item.optJSONArray("links")
            var webUrl = ""
            if (links != null) {
                for (l in 0 until links.length()) {
                    val link = links.optJSONObject(l) ?: continue
                    val rels = link.optJSONArray("rels") ?: continue
                    var hasWeb = false
                    for (r in 0 until rels.length()) {
                        if (rels.optString(r) == "web") { hasWeb = true; break }
                    }
                    if (hasWeb) {
                        webUrl = link.optString("href", "")
                        if (webUrl.isNotBlank()) break
                    }
                }
            }
            out.add(
                TradeHubEntry(
                    id = "sh_$rawId",
                    entryType = "shams",
                    timeMs = parseIsoToMs(item.optJSONObject("dates")?.optString("created").orEmpty()),
                    kindLabel = "Shams 爆料",
                    rawText = item.optString("payload", ""),
                    relatedTeamKeys = logoByKey.keys.toList(),
                    relatedLogoUrls = logoByKey.values.toList(),
                    webUrl = webUrl,
                ),
            )
        }
        return out.distinctBy { it.id }
    }

    private val SHAMS_LEAD_PREFIX_RE = Regex("""^\s*(?:BREAKING|BLOCKBUSTER|JUST IN|REPORT)\s*:\s*""", RegexOption.IGNORE_CASE)
    private val SHAMS_TAIL = """(?:,\s*sources?\s+(?:tell|said|confirm).*|\.?\s*)$"""
    private val SHAMS_S1_RE = Regex("""^(?:The\s+)?(.+?)\s+(?:are|is)\s+trading\s+(.+?)\s+to\s+(?:the\s+)?(.+?)(?:\s+for\s+(.+?))?${SHAMS_TAIL}""", RegexOption.IGNORE_CASE)
    private val SHAMS_S2_RE = Regex("""^(?:The\s+)?(.+?)\s+(?:have\s+traded|has\s+traded|traded)\s+(.+?)\s+to\s+(?:the\s+)?(.+?)(?:\s+for\s+(.+?))?${SHAMS_TAIL}""", RegexOption.IGNORE_CASE)
    private val SHAMS_S3_RE = Regex("""^(?:The\s+)?(.+?)\s+(?:have\s+acquired|has\s+acquired|acquired)\s+(.+?)\s+from\s+(?:the\s+)?(.+?)(?:\s+(?:in\s+exchange\s+for|for)\s+(.+?))?${SHAMS_TAIL}""", RegexOption.IGNORE_CASE)
    private val SHAMS_RUMOR_RE = Regex("""\b(could|might|may|would|interested in|exploring|explore|in talks|monitoring|open to|trade request|requested a trade|request a trade|shopping)\b""", RegexOption.IGNORE_CASE)
    private val SHAMS_HONOR_PREFIX_RE = Regex("""^(?:(?:\d+|one|two|three)-time\s+(?:NBA\s+)?All-Star|NBA\s+All-Star|All-Star)\s+""", RegexOption.IGNORE_CASE)
    private val SHAMS_THE_PREFIX_RE = Regex("""^the\s+""", RegexOption.IGNORE_CASE)

    private val nbaKeyToEspnId: Map<String, String> by lazy {
        (1..30).mapNotNull { id ->
            val key = TeamDirectory.keyForNbaEspnTeamId(id.toString())
            if (!key.isNullOrBlank()) key to id.toString() else null
        }.toMap()
    }

    private class ShamsSentence(
        val firstTeamRaw: String,
        val secondTeamRaw: String,
        val firstGetsRaw: String?,
        val secondGetsRaw: String?,
    )

    private fun matchShamsSentence(rawText: String): ShamsSentence? {
        val body = rawText.replace(SHAMS_LEAD_PREFIX_RE, "")
        SHAMS_S1_RE.matchEntire(body)?.let { m ->
            return ShamsSentence(m.groupValues[1], m.groupValues[3], m.groupValues[4].ifBlank { null }, m.groupValues[2])
        }
        SHAMS_S2_RE.matchEntire(body)?.let { m ->
            return ShamsSentence(m.groupValues[1], m.groupValues[3], m.groupValues[4].ifBlank { null }, m.groupValues[2])
        }
        SHAMS_S3_RE.matchEntire(body)?.let { m ->
            return ShamsSentence(m.groupValues[1], m.groupValues[3], m.groupValues[2], m.groupValues[4].ifBlank { null })
        }
        return null
    }

    fun isShamsConfirmedTrade(rawText: String): Boolean {
        if (rawText.isBlank() || SHAMS_RUMOR_RE.containsMatchIn(rawText)) return false
        return matchShamsSentence(rawText) != null
    }

    private fun resolveShamsTeamKey(rawTeam: String, relatedKeys: List<String>): String? {
        val cleaned = rawTeam.trim()
            .trim { ch -> !ch.isLetterOrDigit() }
            .replace(SHAMS_THE_PREFIX_RE, "")
            .trim()
        if (cleaned.isBlank()) return null
        nbaTeamKeyForName(cleaned)?.let { return it }
        val words = cleaned.split(Regex("""\s+""")).filter { it.isNotBlank() }
        if (words.size >= 2) {
            nbaTeamKeyForName(words.takeLast(2).joinToString(" "))?.let { return it }
        }
        if (words.isNotEmpty()) {
            nbaTeamKeyForName(words.last())?.let { return it }
        }
        val tokens = words.map { w -> w.lowercase(Locale.ROOT).filter { it.isLetterOrDigit() } }.filter { it.isNotEmpty() }
        if (tokens.isNotEmpty()) {
            val candidates = relatedKeys.distinct().filter { k ->
                if (!k.startsWith("nba:")) return@filter false
                val cn = TeamDirectory.cnNameForKey(k).orEmpty()
                val abbr = if (cn.isNotEmpty()) TeamDirectory.abbrFor(cn) else k.removePrefix("nba:")
                val abbrLow = abbr.lowercase(Locale.ROOT)
                val suffixLow = k.removePrefix("nba:").lowercase(Locale.ROOT)
                tokens.any { t -> t == abbrLow || t == suffixLow }
            }
            if (candidates.size == 1) return candidates.first()
        }
        return null
    }

    fun parseShamsTradeAssets(rawText: String, playerCn: (String) -> String?): Pair<List<String>, List<String>>? {
        val m = matchShamsSentence(rawText) ?: return null
        fun cleanSide(seg: String?): List<String> {
            if (seg.isNullOrBlank()) return emptyList()
            val parts = splitAssets(seg).map { part ->
                var s = part.trim()
                while (true) {
                    val next = s.replace(SHAMS_HONOR_PREFIX_RE, "").trim()
                    if (next == s) break
                    s = next
                }
                s
            }.filter { it.isNotBlank() }
            return cleanAssetList(parts, playerCn)
        }
        return cleanSide(m.firstGetsRaw) to cleanSide(m.secondGetsRaw)
    }

    fun buildShamsTradeEntry(e: TradeHubEntry, playerCn: (String) -> String? = { null }): TradeHubEntry? {
        if (!isShamsConfirmedTrade(e.rawText)) return null
        val m = matchShamsSentence(e.rawText) ?: return null
        val related = e.relatedTeamKeys.filter { it.isNotBlank() }.distinct()
        var aKey: String? = resolveShamsTeamKey(m.firstTeamRaw, related)
        var bKey: String? = resolveShamsTeamKey(m.secondTeamRaw, related)
        if (related.size == 2) {
            if (aKey == null && bKey != null) aKey = related.firstOrNull { it != bKey }
            if (bKey == null && aKey != null) bKey = related.firstOrNull { it != aKey }
        }
        val keyA = aKey?.takeIf { it.isNotBlank() } ?: return null
        val keyB = bKey?.takeIf { it.isNotBlank() } ?: return null
        if (keyA == keyB) return null
        val dayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Asia/Shanghai")
        }.format(Date(e.timeMs))
        val pairSorted = listOf(keyA, keyB).sorted().joinToString("|")
        val id = "trd_" + sha256Hex("$pairSorted|$dayStr").take(16)
        val assets = parseShamsTradeAssets(e.rawText, playerCn)
        return TradeHubEntry(
            id = id,
            entryType = "trade",
            timeMs = e.timeMs,
            kindLabel = "交易达成",
            teamAKey = keyA,
            teamAId = nbaKeyToEspnId[keyA].orEmpty(),
            teamACn = TeamDirectory.cnNameForKey(keyA).orEmpty(),
            teamALogo = nbaLogoUrlForKey(keyA),
            teamBKey = keyB,
            teamBId = nbaKeyToEspnId[keyB].orEmpty(),
            teamBCn = TeamDirectory.cnNameForKey(keyB).orEmpty(),
            teamBLogo = nbaLogoUrlForKey(keyB),
            teamAGets = assets?.first.orEmpty(),
            teamBGets = assets?.second.orEmpty(),
            rawText = e.rawText,
            webUrl = e.webUrl,
            origin = "shams",
        )
    }

    fun mergeTradeSources(
        official: List<TradeHubEntry>,
        shams: List<TradeHubEntry>,
        playerCn: (String) -> String? = { null },
    ): Pair<List<TradeHubEntry>, List<TradeHubEntry>> {
        val cleanOfficial = official.filter { it.origin != "shams" && it.origin != "shams_official" }
        val priorMerged = official.filter { it.origin == "shams_official" }.distinctBy { it.id }
        val priorMergedById = priorMerged.associateBy { it.id }
        val claimedPriorIds = HashSet<String>()
        val candidates = ArrayList<TradeHubEntry>()
        val remainingShams = ArrayList<TradeHubEntry>()
        for (s in shams) {
            if (s.entryType == "shams") {
                val built = buildShamsTradeEntry(s, playerCn)
                if (built != null) {
                    candidates.add(built)
                    continue
                }
            }
            remainingShams.add(s)
        }
        val shamsCandidates = candidates.sortedByDescending { it.timeMs }.distinctBy { it.id }
        val usedOfficialIndices = HashSet<Int>()
        val mergedShamsItems = ArrayList<TradeHubEntry>()
        val windowMs = 3 * 24 * 3600_000L
        for (c in shamsCandidates) {
            val existing = priorMergedById[c.id]
            if (existing != null) {
                claimedPriorIds.add(c.id)
                mergedShamsItems.add(existing)
                continue
            }
            val cKeys = setOf(c.teamAKey, c.teamBKey)
            var bestIdx = -1
            var bestDiff = Long.MAX_VALUE
            for (i in cleanOfficial.indices) {
                if (i in usedOfficialIndices) continue
                val o = cleanOfficial[i]
                if (o.entryType != "trade") continue
                if (o.teamAKey.isBlank() || o.teamBKey.isBlank()) continue
                if (setOf(o.teamAKey, o.teamBKey) != cKeys) continue
                val diff = kotlin.math.abs(o.timeMs - c.timeMs)
                if (diff <= windowMs && diff < bestDiff) {
                    bestDiff = diff
                    bestIdx = i
                }
            }
            if (bestIdx < 0) {
                mergedShamsItems.add(c)
                continue
            }
            usedOfficialIndices.add(bestIdx)
            val o = cleanOfficial[bestIdx]
            val useOfficialRaw = o.rawText.isNotBlank()
            val base = if (useOfficialRaw) o else c
            val other = if (useOfficialRaw) c else o
            fun otherGets(key: String): List<String> = when (key) {
                other.teamAKey -> other.teamAGets
                other.teamBKey -> other.teamBGets
                else -> emptyList()
            }
            fun otherId(key: String): String = when (key) {
                other.teamAKey -> other.teamAId
                other.teamBKey -> other.teamBId
                else -> ""
            }
            fun otherCn(key: String): String = when (key) {
                other.teamAKey -> other.teamACn
                other.teamBKey -> other.teamBCn
                else -> ""
            }
            fun otherLogo(key: String): String? = when (key) {
                other.teamAKey -> other.teamALogo
                other.teamBKey -> other.teamBLogo
                else -> null
            }
            val mergedAId = (if (base.teamAId.isNotBlank()) base.teamAId else otherId(base.teamAKey))
                .let { if (it.isNotBlank()) it else nbaKeyToEspnId[base.teamAKey].orEmpty() }
            val mergedBId = (if (base.teamBId.isNotBlank()) base.teamBId else otherId(base.teamBKey))
                .let { if (it.isNotBlank()) it else nbaKeyToEspnId[base.teamBKey].orEmpty() }
            mergedShamsItems.add(
                base.copy(
                    id = c.id,
                    entryType = "trade",
                    timeMs = c.timeMs,
                    kindLabel = "交易达成",
                    teamAId = mergedAId,
                    teamACn = if (base.teamACn.isNotBlank()) base.teamACn else otherCn(base.teamAKey),
                    teamALogo = base.teamALogo ?: otherLogo(base.teamAKey) ?: nbaLogoUrlForKey(base.teamAKey),
                    teamBId = mergedBId,
                    teamBCn = if (base.teamBCn.isNotBlank()) base.teamBCn else otherCn(base.teamBKey),
                    teamBLogo = base.teamBLogo ?: otherLogo(base.teamBKey) ?: nbaLogoUrlForKey(base.teamBKey),
                    teamAGets = base.teamAGets.ifEmpty { otherGets(base.teamAKey) },
                    teamBGets = base.teamBGets.ifEmpty { otherGets(base.teamBKey) },
                    rawText = if (useOfficialRaw) o.rawText else c.rawText,
                    webUrl = if (c.webUrl.isNotBlank()) c.webUrl else o.webUrl,
                    teamAActionLabel = "得到",
                    teamBActionLabel = "得到",
                    relatedTeamKeys = emptyList(),
                    relatedLogoUrls = emptyList(),
                    origin = "shams_official",
                ),
            )
        }
        val remainingOfficial = cleanOfficial.filterIndexed { i, _ -> i !in usedOfficialIndices }
        val carriedMerged = priorMerged.filter { it.id !in claimedPriorIds }
        return Pair(remainingOfficial + carriedMerged + mergedShamsItems, remainingShams)
    }

    fun mergeSorted(all: List<TradeHubEntry>): List<TradeHubEntry> =
        all.sortedWith(compareByDescending<TradeHubEntry> { it.timeMs }.thenBy { if (it.entryType == "shams") 1 else 0 })

    fun filterEntries(
        trades: List<TradeHubEntry>,
        shams: List<TradeHubEntry>,
        tab: Int,
        followOnly: Boolean,
        followedTeamKeys: Set<String>,
        selectedTeamKeys: Set<String>,
        includeOfficialOther: Boolean,
    ): List<TradeHubEntry> {
        val filteredTrades = trades.filter { it.entryType == "trade" || (includeOfficialOther && it.entryType == "official_other") }
        val base = when (tab) {
            1 -> filteredTrades
            2 -> shams
            else -> filteredTrades + shams
        }
        val target = if (followOnly) followedTeamKeys else selectedTeamKeys
        val filtered = if (target.isEmpty()) base else base.filter { e ->
            val keys = if (e.entryType == "shams") e.relatedTeamKeys else listOf(e.teamAKey, e.teamBKey)
            keys.any { it.isNotBlank() && it in target }
        }
        return mergeSorted(filtered)
    }

    fun timeLabel(timeMs: Long, nowMs: Long): String {
        if (timeMs <= 0L) return ""
        val diff = nowMs - timeMs
        return when {
            diff < 60_000L -> "刚刚"
            diff < 3_600_000L -> "${diff / 60_000L}分钟前"
            diff < 86_400_000L -> "${diff / 3_600_000L}小时前"
            else -> {
                val sdf = SimpleDateFormat("M月d日", Locale.CHINA).apply { timeZone = TimeZone.getTimeZone("Asia/Shanghai") }
                sdf.format(Date(timeMs))
            }
        }
    }

    fun splitForTranslation(text: String, maxChars: Int = 300): List<String> {
        var rest = text.trim()
        if (rest.isEmpty() || maxChars <= 0) return emptyList()
        val out = ArrayList<String>()
        while (rest.isNotEmpty()) {
            if (rest.length <= maxChars) {
                out.add(rest.trim())
                break
            }
            var cut = -1
            var idx = rest.indexOf(". ")
            while (idx >= 0 && idx + 1 <= maxChars) {
                cut = idx + 1
                idx = rest.indexOf(". ", idx + 2)
            }
            if (cut > 0) {
                val piece = rest.substring(0, cut).trim()
                if (piece.isNotEmpty()) out.add(piece)
                rest = rest.substring(cut).trim()
            } else {
                val piece = rest.substring(0, maxChars).trim()
                if (piece.isNotEmpty()) out.add(piece)
                rest = rest.substring(maxChars).trim()
            }
        }
        return out.filter { it.isNotBlank() }
    }

    fun mergeChunks(parts: List<String>): String =
        parts.map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" ")
}
