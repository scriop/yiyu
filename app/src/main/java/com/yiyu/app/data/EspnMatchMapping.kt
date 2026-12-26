package com.yiyu.app.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

object EspnMatchMapping {

    fun toStatus(statusName: String, statusState: String = ""): MatchStatus {
        val n = statusName.uppercase(Locale.ROOT)
        val st = statusState.trim().lowercase(Locale.ROOT)
        if (n.contains("CANCELLED") || n.contains("CANCELED") ||
            n.contains("POSTPONED") || n.contains("DELAYED")
        ) return MatchStatus.CANCELED
        if (st == "post" || n.startsWith("STATUS_FINAL") || n == "STATUS_FULL_TIME") return MatchStatus.FINISHED
        if (st == "in" || n.contains("IN_PROGRESS") || n == "STATUS_LIVE" || n.contains("HALFTIME") ||
            n.contains("END_PERIOD") || n.contains("FIRST_HALF") || n.contains("SECOND_HALF") ||
            n.contains("OVERTIME") || n == "STATUS_OT"
        ) return MatchStatus.LIVE
        return MatchStatus.NOT_STARTED
    }

    fun unifiedStatusLabel(status: MatchStatus, statusDesc: String, liveStageText: String? = null): String = when (status) {
        MatchStatus.LIVE -> liveStageText?.takeIf { it.isNotBlank() } ?: statusDesc.ifBlank { "直播中" }
        MatchStatus.FINISHED -> statusDesc.ifBlank { "已结束" }
        MatchStatus.NOT_STARTED -> statusDesc.ifBlank { "未开始" }
        MatchStatus.CANCELED -> statusDesc.ifBlank { "已取消" }
    }

    fun statusDescOf(status: MatchStatus, detail: String = ""): String = when (status) {
        MatchStatus.NOT_STARTED -> "未开始"
        MatchStatus.FINISHED -> "已结束"
        MatchStatus.CANCELED -> "已取消"
        MatchStatus.LIVE -> if (detail.equals("Halftime", ignoreCase = true)) "中场休息" else "直播中"
    }

    fun injuryStatusCn(status: String): String = when (status.trim().lowercase(Locale.US)) {
        "out" -> "缺阵"
        "questionable" -> "出战成疑"
        "doubtful" -> "大概率缺阵"
        "probable" -> "大概率出战"
        "day-to-day" -> "每日观察"
        "active", "available" -> "可出战"
        "suspended" -> "禁赛"
        else -> status
    }

    private val injuryBodyMap = mapOf(
        "ankle" to "脚踝", "knee" to "膝", "foot" to "足", "toe" to "脚趾", "leg" to "腿",
        "achilles" to "跟腱", "quadriceps" to "股四头肌", "quad" to "股四头肌", "quads" to "股四头肌",
        "hamstring" to "腿筋", "calf" to "小腿", "shin" to "胫骨", "hip" to "髋部", "groin" to "腹股沟",
        "soleus" to "比目鱼肌", "adductor" to "内收肌", "back" to "背部", "lower" to "腰部",
        "shoulder" to "肩", "wrist" to "手腕", "hand" to "手", "finger" to "手指", "thumb" to "拇指",
        "elbow" to "肘部", "forearm" to "前臂", "arm" to "手臂", "biceps" to "肱二头肌", "bicep" to "肱二头肌",
        "triceps" to "肱三头肌", "chest" to "胸部", "pectoral" to "胸肌", "head" to "头部", "neck" to "颈部",
        "eye" to "眼部", "abdomen" to "腹部", "abdominal" to "腹部", "core" to "腹部", "rib" to "肋骨", "ribs" to "肋骨",
        "pelvis" to "骨盆", "pelvic" to "骨盆", "tailbone" to "尾骨", "collarbone" to "锁骨", "clavicle" to "锁骨",
        "acl" to "前交叉韧带", "mcl" to "内侧副韧带", "pcl" to "后交叉韧带", "meniscus" to "半月板", "labrum" to "盂唇",
        "hip flexor" to "髋屈肌", "flexor" to "屈肌", "lower back" to "腰部",
    )

    private val injuryDetailMap = mapOf(
        "sprain" to "扭伤", "strain" to "拉伤", "surgery" to "手术", "soreness" to "酸痛", "sore" to "酸痛",
        "tightness" to "紧绷", "contusion" to "挫伤", "bruise" to "挫伤", "fracture" to "骨折", "broken" to "骨折",
        "tear" to "撕裂", "torn" to "撕裂", "rupture" to "断裂", "inflammation" to "炎症", "tendinitis" to "肌腱炎",
        "tendinopathy" to "肌腱炎", "bursitis" to "滑囊炎", "dislocation" to "脱臼", "dislocated" to "脱臼",
        "stiffness" to "僵硬", "spasm" to "痉挛", "spasms" to "痉挛", "cramp" to "抽筋", "cramps" to "抽筋", "cramping" to "抽筋",
        "concussion" to "脑震荡", "illness" to "生病", "rest" to "轮休", "personal" to "个人原因",
        "injury" to "伤势", "issue" to "不适", "discomfort" to "不适", "swelling" to "肿胀", "effusion" to "积液",
        "arthritis" to "关节炎", "impingement" to "撞击综合征",
    )

    private fun lookupPart(raw: String): String {
        val k = raw.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")
        return injuryBodyMap[k] ?: injuryDetailMap[k] ?: ""
    }

    fun injuryDetailCn(side: String, location: String, detail: String, typeName: String): String {
        val rawParts = listOf(typeName, detail, location, side).map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val rawText = rawParts.joinToString(" ")
        if (rawText.isEmpty()) return ""
        if (rawText.any { it.code in 0x4E00..0x9FFF } && rawText.none { it.code < 128 && it.isLetter() }) return rawText

        val sideCn = when (side.trim().lowercase(Locale.ROOT)) {
            "left" -> "左"
            "right" -> "右"
            "both", "bilateral" -> "双"
            else -> ""
        }
        val typeKey = typeName.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")
        val locKey = location.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")
        val bodyCn = injuryBodyMap[typeKey].orEmpty().ifEmpty { injuryBodyMap[locKey].orEmpty() }
        val detailCn = injuryDetailMap[detail.trim().lowercase(Locale.ROOT)].orEmpty()
            .ifEmpty { injuryDetailMap[typeKey].orEmpty() }

        val base = when {
            typeKey == "concussion" || typeKey == "illness" -> sideCn + detailCn
            bodyCn.isNotEmpty() && detailCn.isNotEmpty() -> "$sideCn$bodyCn$detailCn"
            bodyCn.isNotEmpty() -> sideCn + bodyCn + (if (bodyCn.length == 1) "部伤势" else "伤势")
            detailCn.isNotEmpty() -> "$sideCn$detailCn"
            else -> ""
        }
        if (base.isNotEmpty()) return base

        val fallbackTranslated = injuryDetailTextCn(listOf(side, detail, typeName).filter { it.isNotBlank() }.joinToString(" "))
        return fallbackTranslated.ifBlank { rawParts.joinToString(" ") }
    }

    fun injuryDetailTextCn(raw: String): String {
        val s = raw.trim()
        if (s.isEmpty()) return ""
        if (s.any { it.code in 0x4E00..0x9FFF } && s.none { it.code < 128 && it.isLetter() }) return s
        val low = s.lowercase(Locale.ROOT)
        injuryBodyMap[low]?.let { return it }
        injuryDetailMap[low]?.let { return it }
        val words = s.split(Regex("[\\s/-]+")).filter { it.isNotBlank() }
        val out = ArrayList<String>()
        val unknown = ArrayList<String>()
        var i = 0
        while (i < words.size) {
            val w = words[i].lowercase(Locale.ROOT)
            if (i + 1 < words.size) {
                val two = "$w ${words[i + 1].lowercase(Locale.ROOT)}"
                val twoCn = injuryBodyMap[two]
                if (twoCn != null) {
                    out.add(twoCn); i += 2; continue
                }
            }
            when (w) {
                "left" -> out.add("左")
                "right" -> out.add("右")
                "both", "bilateral" -> out.add("双")
                else -> {
                    val cn = injuryBodyMap[w] ?: injuryDetailMap[w]
                    if (cn != null) out.add(cn) else unknown.add(words[i])
                }
            }
            i++
        }
        if (out.isEmpty()) return s
        val joined = StringBuilder(out.joinToString(""))
        if (unknown.isNotEmpty()) joined.append(" ").append(unknown.joinToString(" "))
        return joined.toString()
    }

    fun resolveInjuryPlayerName(enName: String, athleteId: String, dictCn: String?, boxCnById: Map<String, String>): String =
        dictCn?.takeIf { it.isNotBlank() }
            ?: boxCnById[athleteId]?.takeIf { it.isNotBlank() }
            ?: enName

    private val IMPERIAL_HEIGHT_REGEX = Regex("""(\d+)\s*'\s*(\d+(?:\.\d+)?)\s*["″]?""")
    private val LBS_WEIGHT_REGEX = Regex("""(\d+(?:\.\d+)?)\s*lbs?""", RegexOption.IGNORE_CASE)
    private val NUM_PREFIX_REGEX = Regex("""(\d+(?:\.\d+)?)""")

    fun heightToMetricCm(raw: String?): String {
        val s = raw?.trim().orEmpty()
        if (s.isEmpty()) return ""
        if (s.contains("cm", ignoreCase = true)) {
            val m = NUM_PREFIX_REGEX.find(s)
            return if (m != null) "${m.value.toDouble().roundToInt()}cm" else s
        }
        val m = IMPERIAL_HEIGHT_REGEX.find(s) ?: return s
        val ft = m.groupValues[1].toIntOrNull() ?: return s
        val inch = m.groupValues[2].toDoubleOrNull() ?: return s
        return "${((ft * 12.0 + inch) * 2.54).roundToInt()}cm"
    }

    fun weightToMetricKg(raw: String?): String {
        val s = raw?.trim().orEmpty()
        if (s.isEmpty()) return ""
        if (s.contains("kg", ignoreCase = true)) {
            val m = NUM_PREFIX_REGEX.find(s)
            return if (m != null) "${m.value.toDouble().roundToInt()}kg" else s
        }
        val m = LBS_WEIGHT_REGEX.find(s) ?: return s
        val lb = m.groupValues[1].toDoubleOrNull() ?: return s
        return "${(lb * 0.45359237).roundToInt()}kg"
    }

    fun playerPositionCn(raw: String?): String {
        val s = raw?.trim().orEmpty()
        if (s.isEmpty()) return ""
        if (s.any { it.code in 0x4E00..0x9FFF }) return s
        return when (s.uppercase(Locale.ROOT)) {
            "GUARD", "G", "PG", "SG" -> "后卫"
            "FORWARD", "F", "PF", "SF" -> "前锋"
            "CENTER", "C" -> "中锋"
            "GUARD-FORWARD", "FORWARD-GUARD" -> "锋卫摇摆"
            "FORWARD-CENTER", "CENTER-FORWARD" -> "锋线"
            else -> s
        }
    }

    fun boxColumnLabelCn(col: String): String = when (col) {
        "MIN" -> "分钟"
        "PTS" -> "得分"
        "REB" -> "篮板"
        "AST" -> "助攻"
        "FG" -> "投篮"
        "3PT" -> "三分"
        "FT" -> "罚球"
        "TO" -> "失误"
        "STL" -> "抢断"
        "BLK" -> "盖帽"
        "+/-" -> "正负"
        else -> col
    }

    fun streakLabelOf(streak: String?): String? {
        val s = streak?.trim().orEmpty()
        if (s.isEmpty()) return null
        if (s.startsWith("W", ignoreCase = true)) {
            val n = s.drop(1).toIntOrNull() ?: return null
            return if (n > 0) "${n}连胜" else null
        }
        if (s.startsWith("L", ignoreCase = true)) {
            val n = s.drop(1).toIntOrNull() ?: return null
            return if (n > 0) "${n}连败" else null
        }
        val n = s.toIntOrNull() ?: return null
        return when {
            n > 0 -> "${n}连胜"
            n < 0 -> "${-n}连败"
            else -> null
        }
    }

    fun formatBasketballRecord(raw: String?): String? {
        val s = raw?.trim().orEmpty()
        if (s.isEmpty()) return null
        val m = Regex("^(\\d+)-(\\d+)$").matchEntire(s) ?: return s
        return "${m.groupValues[1]}胜${m.groupValues[2]}负"
    }

    // ESPN gameInfo.venue JSON 不提供 capacity 字段，这里用公开篮球座位容量表按归一化场馆名查询（含更名前旧名兼容缓存）
    private val nbaVenueCapacity = mapOf(
        "statefarmarena" to 17044L,
        "tdgarden" to 19156L,
        "barclayscenter" to 17732L,
        "spectrumcenter" to 19077L,
        "unitedcenter" to 20917L,
        "rocketarena" to 19432L,
        "rocketmortgagefieldhouse" to 19432L,
        "americanairlinescenter" to 19200L,
        "ballarena" to 19520L,
        "littlecaesarsarena" to 20332L,
        "chasecenter" to 18064L,
        "toyotacenterhouston" to 18055L,
        "toyotacenter" to 18055L,
        "gainbridgefieldhouse" to 17274L,
        "intuitdome" to 18000L,
        "cryptocomarena" to 19079L,
        "fedexforum" to 17794L,
        "kaseyacenter" to 19600L,
        "fiservforum" to 17341L,
        "targetcenter" to 18798L,
        "smoothiekingcenter" to 16867L,
        "madisonsquaregarden" to 19812L,
        "paycomcenter" to 18203L,
        "kiacenter" to 18846L,
        "xfinitymobilearena" to 20007L,
        "wellsfargocenter" to 20007L,
        "mortgagematchupcenter" to 17071L,
        "footprintcenter" to 17071L,
        "phxarena" to 17071L,
        "modacenter" to 19393L,
        "golden1center" to 17608L,
        "frostbankcenter" to 18418L,
        "scotiabankarena" to 19800L,
        "deltacenter" to 18306L,
        "vivintarena" to 18306L,
        "capitalonearena" to 20333L,
    )

    fun venueCapacityOf(venueName: String?): Long? {
        if (venueName.isNullOrBlank()) return null
        val key = venueName.trim().lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }
        return nbaVenueCapacity[key]
    }

    // 保持原始「名·姓 / 名 姓」顺序展示，不做姓氏前置；超长仅末尾截断补省略号
    fun playerDisplayName(raw: String?, maxLen: Int? = null): String {
        val s = raw?.trim().orEmpty()
        if (s.isEmpty()) return ""
        if (maxLen == null || maxLen <= 0 || s.length <= maxLen) return s
        if (maxLen == 1) return s.take(1)
        return s.take(maxLen - 1) + "…"
    }

    fun seriesEmptyLeadText(summaryText: String?): String {
        val s = summaryText?.trim().orEmpty()
        val m = Regex("^Series\\s+starts\\s+(.+)$", RegexOption.IGNORE_CASE).find(s)
        return if (m != null) "首场交锋 ${m.groupValues[1].trim()}" else s.ifBlank { "赛季交锋" }
    }

    fun seasonSeriesEmptyHint(matchStartMs: Long): String {
        if (matchStartMs <= 0L) return "两队本赛季尚未交手"
        val fmt = SimpleDateFormat("M月d日 HH:mm", Locale.CHINA).apply { timeZone = TimeZone.getTimeZone("Asia/Shanghai") }
        return "两队本赛季尚未交手，第一场比赛时间是 " + fmt.format(Date(matchStartMs))
    }

    // 非百分比对比条：左方占双方总和的比例（整条比例槽切分点）
    fun seasonCompareShare(left: Double?, right: Double?): Float {
        val l = (left ?: 0.0).coerceAtLeast(0.0)
        val r = (right ?: 0.0).coerceAtLeast(0.0)
        val total = l + r
        return if (total > 0.0) (l / total).toFloat().coerceIn(0f, 1f) else 0.5f
    }

    // 命中率对比条：单边按自身 0–100% 刻度占对应半槽比例
    fun seasonPctHalfFill(valuePct: Double?): Float =
        ((valuePct ?: 0.0).coerceIn(0.0, 100.0) / 100.0).toFloat()

    // 非命中率比例条交界中缝：返回左段终点 leftEnd 与右段起点 rightStart（左段 0..leftEnd、右段 rightStart..widthPx）
    fun splitBarSegments(widthPx: Float, gapPx: Float, leftFrac: Float): Pair<Float, Float> {
        val w = widthPx.coerceAtLeast(0f)
        val g = gapPx.coerceIn(0f, w)
        val f = leftFrac.coerceIn(0f, 1f)
        if (f <= 0f || w <= 0f) return 0f to 0f
        if (f >= 1f) return w to w
        val cx = (w * f).coerceIn(g / 2f, (w - g / 2f).coerceAtLeast(g / 2f))
        val leftEnd = (cx - g / 2f).coerceIn(0f, w)
        val rightStart = (cx + g / 2f).coerceIn(leftEnd, w)
        return leftEnd to rightStart
    }

    private val TEAM_PCT_STAT_KEYS = setOf("fieldGoalPct", "threePointFieldGoalPct", "freeThrowPct")

    fun isTeamPctStatKey(key: String): Boolean = key in TEAM_PCT_STAT_KEYS

    fun teamPctDetailKey(key: String): String? = when (key) {
        "fieldGoalPct" -> "fieldGoalsMade-fieldGoalsAttempted"
        "threePointFieldGoalPct" -> "threePointFieldGoalsMade-threePointFieldGoalsAttempted"
        "freeThrowPct" -> "freeThrowsMade-freeThrowsAttempted"
        else -> null
    }

    fun formatInjuryReturnShort(raw: String?): String {
        val s = raw?.trim().orEmpty()
        if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(s)) return "待定"
        val m = s.substring(5, 7).toIntOrNull() ?: return "待定"
        val d = s.substring(8, 10).toIntOrNull() ?: return "待定"
        if (m !in 1..12 || d !in 1..31) return "待定"
        return "${m}月${d}日"
    }

    fun liveStageOf(status: MatchStatus, detail: String): String? {
        if (status != MatchStatus.LIVE) return null
        val s = detail.trim()
        if (s.isBlank()) return "直播中"
        if (s.equals("Halftime", ignoreCase = true) || s.equals("Half", ignoreCase = true)) return "中场休息"

        Regex("^([\\d:.]+)\\s*-\\s*(\\d+)(?:st|nd|rd|th)$", RegexOption.IGNORE_CASE).find(s)?.let { m ->
            val clk = m.groupValues[1]
            val clkText = if (clk.contains(":")) clk else "${clk}秒"
            return "第${m.groupValues[2]}节 · $clkText"
        }
        Regex("^Q([1-4])\\s+(.+)$", RegexOption.IGNORE_CASE).find(s)?.let { m ->
            return "第${m.groupValues[1]}节 · ${m.groupValues[2]}"
        }
        Regex("^(\\d+)(?:st|nd|rd|th)\\s+Quarter", RegexOption.IGNORE_CASE).find(s)?.let { m ->
            val rest = s.substring(m.range.last + 1).trim().trimStart('-', ' ').trim()
            return if (rest.isNotBlank()) "第${m.groupValues[1]}节 · $rest" else "第${m.groupValues[1]}节"
        }
        Regex("^(OT\\d*)\\s+(.+)$", RegexOption.IGNORE_CASE).find(s)?.let { m ->
            return "加时 · ${m.groupValues[2]}"
        }
        return s
    }

    fun formatRecordSummary(summary: String?): String? {
        val s = summary?.trim().orEmpty()
        if (s.isBlank()) return null
        val m = Regex("""(\d+)\s*-\s*(\d+)""").find(s) ?: return s.takeIf { it.length <= 12 }
        return "${m.groupValues[1]}胜${m.groupValues[2]}负"
    }

    fun recordLabel(standing: EspnTeamStanding?, recordSummary: String?): String? {
        if (standing != null) {
            val rankPart = if (!standing.conferenceLabel.isBlank() && standing.rank != null) "${standing.conferenceLabel}第${standing.rank}" else null
            val recordPart = if (standing.wins != null && standing.losses != null) "${standing.wins}胜${standing.losses}负" else formatRecordSummary(recordSummary)
            val joined = listOfNotNull(rankPart, recordPart).joinToString(" · ")
            if (joined.isNotBlank()) return joined
        }
        return formatRecordSummary(recordSummary)
    }

    fun seriesScoreTextOf(ev: EspnEvent): String? {
        val h = ev.seriesHomeWins
        val a = ev.seriesAwayWins
        return if (h != null && a != null) "大比分 $h : $a" else null
    }

    fun applyEspnToMatch(
        hupu: MatchItem,
        ev: EspnEvent,
        standingsMap: Map<String, EspnTeamStanding> = emptyMap(),
    ): MatchItem {
        val st = toStatus(ev.statusName, ev.statusState)
        val hs = if (st == MatchStatus.NOT_STARTED) null else (ev.homeScore ?: hupu.home.score)
        val as_ = if (st == MatchStatus.NOT_STARTED) null else (ev.awayScore ?: hupu.away.score)
        val winner = if (st == MatchStatus.FINISHED && hs != null && as_ != null) {
            when {
                hs > as_ -> hupu.home.memberId
                as_ > hs -> hupu.away.memberId
                else -> null
            }
        } else null

        val homeSt = ev.homeKey?.let { standingsMap[it] }
        val awaySt = ev.awayKey?.let { standingsMap[it] }

        return hupu.copy(
            status = st,
            statusDesc = statusDescOf(st, ev.statusDetail),
            startTimeMs = if (ev.startTimeMs > 0) ev.startTimeMs else hupu.startTimeMs,
            home = hupu.home.copy(score = hs, logoUrl = ev.homeLogo ?: hupu.home.logoUrl),
            away = hupu.away.copy(score = as_, logoUrl = ev.awayLogo ?: hupu.away.logoUrl),
            winnerMemberId = winner,
            liveStageText = liveStageOf(st, ev.statusDetail),
            homeLinescores = ev.homeLinescores.ifEmpty { hupu.homeLinescores },
            awayLinescores = ev.awayLinescores.ifEmpty { hupu.awayLinescores },
            homeRecordText = recordLabel(homeSt, ev.homeRecordSummary) ?: hupu.homeRecordText,
            awayRecordText = recordLabel(awaySt, ev.awayRecordSummary) ?: hupu.awayRecordText,
            seriesScoreText = seriesScoreTextOf(ev) ?: hupu.seriesScoreText,
        )
    }
}
