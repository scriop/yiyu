package com.yiyu.app.data

import java.util.Locale
import kotlin.math.roundToInt

object EspnMatchMapping {

    fun toStatus(statusName: String): MatchStatus = when {
        statusName.startsWith("STATUS_FINAL") || statusName == "STATUS_FULL_TIME" -> MatchStatus.FINISHED
        statusName.contains("IN_PROGRESS") || statusName == "STATUS_LIVE" -> MatchStatus.LIVE
        statusName.contains("CANCELLED") || statusName.contains("CANCELED") ||
            statusName.contains("POSTPONED") || statusName.contains("DELAYED") -> MatchStatus.CANCELED
        else -> MatchStatus.NOT_STARTED
    }

    fun statusDescOf(status: MatchStatus, detail: String = ""): String = when (status) {
        MatchStatus.NOT_STARTED -> "未开始"
        MatchStatus.FINISHED -> "已结束"
        MatchStatus.CANCELED -> "已取消"
        MatchStatus.LIVE -> if (detail.equals("Halftime", ignoreCase = true)) "中场休息" else "直播中"
    }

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
        val st = toStatus(ev.statusName)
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
