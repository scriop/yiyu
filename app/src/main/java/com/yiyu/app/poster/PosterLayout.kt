package com.yiyu.app.poster

import com.yiyu.app.data.EspnMatchMapping
import com.yiyu.app.data.GameLeaderItem
import com.yiyu.app.data.InjuryItem
import com.yiyu.app.data.PregameProb
import com.yiyu.app.data.TeamDetailLogic
import com.yiyu.app.data.TeamDirectory
import com.yiyu.app.data.TeamInjuries
import com.yiyu.app.data.TeamSeasonProfileStats
import com.yiyu.app.data.TeamLeaders
import com.yiyu.app.data.TeamStatItem
import com.yiyu.app.data.WinProbPoint
import com.yiyu.app.data.WinProbTurningLogic
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

object PosterPalette {
    const val BG: Long = 0xFFF2F2F7L
    const val CARD: Long = 0xFFFFFFFFL
    const val RING: Long = 0xFFCFD8E4L
    const val INK: Long = 0xFF10141FL
    const val SUB: Long = 0xFF616975L
    const val TEXT2: Long = 0xFF5A6069L
    const val RED: Long = 0xFFC11010L
    const val RED_DOT: Long = 0xFFF04444L
    const val AMBER: Long = 0xFF8A5200L
    const val INNER: Long = 0xFFF4F6F9L
    const val TRACK: Long = 0xFFDEE4EEL
    const val HAIR: Long = 0xFFEAEFF5L
    const val PILL: Long = 0xFFF1F3F7L
    const val PILL_INK: Long = 0xFF3E4653L
    const val BRAND_INK: Long = 0xFF28303DL
    const val ROW_LINE: Long = 0xFFE6EBF2L
    const val GOLD_DOT: Long = 0xFFC98A00L
    const val GREEN_DOT: Long = 0xFF2E9E5BL

    fun injuryStatusColor(statusCn: String): Long = when (statusCn.trim()) {
        "缺阵" -> RED
        "大概率缺阵", "出战成疑" -> AMBER
        else -> TEXT2
    }

    fun injuryDotColor(statusCn: String): Long {
        val s = statusCn.trim()
        return when {
            s == "缺阵" -> RED_DOT
            "成疑" in s || "大概率缺阵" in s || "观察" in s -> GOLD_DOT
            else -> GREEN_DOT
        }
    }

    fun injuryStatusWeight(statusCn: String): Int = when (statusCn.trim()) {
        "缺阵" -> 0
        "大概率缺阵" -> 1
        "出战成疑" -> 2
        else -> 3
    }
}

data class PosterColors(
    val BG: Long,
    val CARD: Long,
    val RING: Long,
    val INK: Long,
    val SUB: Long,
    val TEXT2: Long,
    val RED: Long,
    val RED_DOT: Long,
    val AMBER: Long,
    val INNER: Long,
    val TRACK: Long,
    val HAIR: Long,
    val PILL: Long,
    val PILL_INK: Long,
    val BRAND_INK: Long,
    val ROW_LINE: Long,
    val GOLD_DOT: Long,
    val GREEN_DOT: Long,
) {
    fun injuryDotColor(statusCn: String): Long {
        val s = statusCn.trim()
        return when {
            s == "缺阵" -> RED_DOT
            "成疑" in s || "大概率缺阵" in s || "观察" in s -> GOLD_DOT
            else -> GREEN_DOT
        }
    }
}

fun posterColorsFor(dark: Boolean): PosterColors = if (dark) {
    PosterColors(
        BG = 0xFF111418L,
        CARD = 0xFF1A1D22L,
        RING = 0xFF353D49L,
        INK = 0xFFF2F4F8L,
        SUB = 0xFFA8B1BEL,
        TEXT2 = 0xFFB9C2CEL,
        RED = 0xFFF66666L,
        RED_DOT = 0xFFF04444L,
        AMBER = 0xFFE8AC42L,
        INNER = 0xFF232832L,
        TRACK = 0xFF394350L,
        HAIR = 0xFF2D3440L,
        PILL = 0xFF2B323DL,
        PILL_INK = 0xFFDDE3ECL,
        BRAND_INK = 0xFFE8ECF2L,
        ROW_LINE = 0xFF2D3440L,
        GOLD_DOT = 0xFFE0A832L,
        GREEN_DOT = 0xFF3BC47AL,
    )
} else {
    PosterColors(
        BG = PosterPalette.BG,
        CARD = PosterPalette.CARD,
        RING = PosterPalette.RING,
        INK = PosterPalette.INK,
        SUB = PosterPalette.SUB,
        TEXT2 = PosterPalette.TEXT2,
        RED = PosterPalette.RED,
        RED_DOT = PosterPalette.RED_DOT,
        AMBER = PosterPalette.AMBER,
        INNER = PosterPalette.INNER,
        TRACK = PosterPalette.TRACK,
        HAIR = PosterPalette.HAIR,
        PILL = PosterPalette.PILL,
        PILL_INK = PosterPalette.PILL_INK,
        BRAND_INK = PosterPalette.BRAND_INK,
        ROW_LINE = PosterPalette.ROW_LINE,
        GOLD_DOT = PosterPalette.GOLD_DOT,
        GREEN_DOT = PosterPalette.GREEN_DOT,
    )
}

data class PosterBox(val left: Int, val top: Int, val width: Int, val height: Int) {
    val bottom: Int get() = top + height
    val right: Int get() = left + width
}

data class PosterStackResult(val boxes: List<PosterBox>, val footerY: Int, val cardBottom: Int, val canvasHeight: Int)

fun computePosterStack(
    left: Int,
    width: Int,
    startY: Int,
    sectionHeights: List<Int>,
    gapPx: Int = 32,
    footerGapPx: Int = 36,
    footerH: Int = 76,
    cardBottomPadPx: Int = 28,
    outerBottomPx: Int = 36,
): PosterStackResult {
    val boxes = ArrayList<PosterBox>(sectionHeights.size)
    var top = startY
    sectionHeights.forEachIndexed { index, h ->
        if (index > 0) top += gapPx
        val b = PosterBox(left, top, width, h)
        boxes.add(b)
        top = b.bottom
    }
    val lastBottom = if (boxes.isEmpty()) startY else boxes.last().bottom
    val footerY = lastBottom + footerGapPx
    val cardBottom = footerY + footerH + cardBottomPadPx
    val canvasHeight = cardBottom + outerBottomPx
    return PosterStackResult(boxes, footerY, cardBottom, canvasHeight)
}

data class PosterProb(val title: String, val homePct: Double, val awayPct: Double, val frac: Float)
data class PosterInjuryEntry(
    val name: String,
    val statusCn: String,
    val positionAbbr: String = "",
    val returnText: String = "待定",
    val detailText: String = "",
    val headshotUrl: String? = null,
)
data class PosterInjurySection(val homeRows: List<PosterInjuryEntry>, val awayRows: List<PosterInjuryEntry>)
data class PosterLeaderSlot(
    val name: String,
    val valueText: String,
    val subText: String = "",
    val headshotUrl: String? = null,
    val statusTag: String? = null,
)
data class PosterSeasonMetric(
    val label: String,
    val homeText: String,
    val awayText: String,
    val isPct: Boolean,
    val leftFill: Float,
    val rightFill: Float,
    val shareLeft: Float,
)
data class PosterStatRow(
    val key: String,
    val label: String,
    val homeText: String,
    val awayText: String,
    val homeVal: Double,
    val awayVal: Double,
    val homeDetail: String? = null,
    val awayDetail: String? = null,
    val isPct: Boolean = false,
    val leftFill: Float = 0.5f,
    val rightFill: Float = 0.5f,
    val shareLeft: Float = 0.5f,
)
data class PosterLeaderRow(val label: String, val home: PosterLeaderSlot?, val away: PosterLeaderSlot?)

data class PosterTurningEvent(
    val timeTag: String,
    val desc: String,
    val homeWpBefore: Int,
    val homeWpAfter: Int,
)

fun posterTurnBoxHeight(n: Int): Int = if (n <= 0) 0 else 116 + n * 92

fun buildPosterTurningEvents(
    points: List<WinProbPoint>,
    awayShort: String,
    homeShort: String,
    maxCount: Int = 3,
): List<PosterTurningEvent> {
    return WinProbTurningLogic.findTurningPoints(points, maxCount).map { tp ->
        val rawClock = tp.clockEnd.substringBefore('.').trim()
        val totalSec = if (rawClock.contains(':')) {
            val parts = rawClock.split(':')
            val mPart = parts.getOrNull(parts.size - 2)?.toIntOrNull() ?: 0
            val sPart = parts.lastOrNull()?.toIntOrNull() ?: 0
            mPart.coerceAtLeast(0) * 60 + sPart.coerceIn(0, 59)
        } else {
            (rawClock.toIntOrNull() ?: 0).coerceAtLeast(0)
        }
        val clockMmss = String.format(Locale.US, "%02d:%02d", totalSec / 60, totalSec % 60)
        val pTag = if (tp.periodEnd > 4) "加时" else "第${tp.periodEnd}节"
        val rawTeam = if (tp.side == "home") homeShort else awayShort
        val key = TeamDirectory.keyForInLeague("basketball/nba", rawTeam)
        val cnName = TeamDetailLogic.teamShortCn(rawTeam.trim(), key)
        val teamShort = shortPosterText(cnName, 8)
        PosterTurningEvent(
            timeTag = "$pTag $clockMmss",
            desc = "$teamShort ${tp.ownPoints}-0 攻势",
            homeWpBefore = tp.homePctBefore.roundToInt(),
            homeWpAfter = tp.homePctAfter.roundToInt(),
        )
    }
}

data class MatchPosterLayout(
    val canvasWidth: Int,
    val canvasHeight: Int,
    val card: PosterBox,
    val innerLeft: Int,
    val innerWidth: Int,
    val topBox: PosterBox,
    val matchBox: PosterBox,
    val probBox: PosterBox?,
    val statBox: PosterBox?,
    val injBox: PosterBox?,
    val leaderBox: PosterBox?,
    val teamBox: PosterBox?,
    val footerY: Int,
    val cardBottom: Int,
    val turnBox: PosterBox? = null,
)

private fun pregamePosterProb(pregame: PregameProb): PosterProb {
    val home = pregame.homePct.coerceIn(0.0, 100.0)
    val away = pregame.awayPct.coerceIn(0.0, 100.0)
    val frac = if (home + away <= 0.0001) 0.5f else (home / (home + away)).toFloat()
    return PosterProb("赛前模型胜率", home, away, frac)
}

fun buildPosterProb(isFinished: Boolean, isNotStarted: Boolean, pregame: PregameProb?, liveHomePct: Double?): PosterProb? {
    if (isFinished) return null
    if (isNotStarted) return pregame?.let { pregamePosterProb(it) }
    if (liveHomePct != null) {
        val home = liveHomePct.coerceIn(0.0, 100.0)
        val away = 100.0 - home
        return PosterProb("实时胜率模型", home, away, (home / 100.0).toFloat())
    }
    return pregame?.let { pregamePosterProb(it) }
}

fun buildPosterStatRows(stats: List<TeamStatItem>): List<PosterStatRow> {
    return stats.mapNotNull { item ->
        if (item.homeText.isBlank() || item.awayText.isBlank()) return@mapNotNull null
        val isPct = EspnMatchMapping.isTeamPctStatKey(item.key)
        val shareL = EspnMatchMapping.seasonCompareShare(item.homeVal, item.awayVal).coerceIn(0f, 1f)
        PosterStatRow(
            key = item.key,
            label = item.label,
            homeText = item.homeText,
            awayText = item.awayText,
            homeVal = item.homeVal,
            awayVal = item.awayVal,
            homeDetail = item.homeDetail?.takeIf { it.isNotBlank() },
            awayDetail = item.awayDetail?.takeIf { it.isNotBlank() },
            isPct = isPct,
            leftFill = if (isPct) EspnMatchMapping.seasonPctHalfFill(item.homeVal) else shareL,
            rightFill = if (isPct) EspnMatchMapping.seasonPctHalfFill(item.awayVal) else (1f - shareL).coerceIn(0f, 1f),
            shareLeft = shareL,
        )
    }
}

fun buildPosterLeaders(home: TeamLeaders?, away: TeamLeaders?, injuries: List<TeamInjuries> = emptyList()): List<PosterLeaderRow> {
    fun statusTagOf(athleteId: String): String? {
        if (athleteId.isBlank()) return null
        return injuries.asSequence()
            .flatMap { it.items.asSequence() }
            .firstOrNull { it.athleteId == athleteId }
            ?.statusCn?.takeIf { s -> s.isNotBlank() && s != "大概率出战" }
    }
    fun slot(g: GameLeaderItem?): PosterLeaderSlot? {
        if (g == null) return null
        val rawName = shortPosterText(g.nameCn.ifBlank { g.nameEn }, 9)
        val fullName = if (g.jersey.isNotBlank()) "$rawName #${g.jersey}" else rawName
        return PosterLeaderSlot(
            name = fullName,
            valueText = g.valueText.ifBlank { "—" },
            subText = shortPosterText(g.subStatsText, 22),
            headshotUrl = g.headshotUrl,
            statusTag = statusTagOf(g.athleteId),
        )
    }
    return listOfNotNull(
        run {
            val h = slot(home?.points)
            val a = slot(away?.points)
            if (h != null || a != null) PosterLeaderRow("得分", h, a) else null
        },
        run {
            val h = slot(home?.rebounds)
            val a = slot(away?.rebounds)
            if (h != null || a != null) PosterLeaderRow("篮板", h, a) else null
        },
        run {
            val h = slot(home?.assists)
            val a = slot(away?.assists)
            if (h != null || a != null) PosterLeaderRow("助攻", h, a) else null
        },
    )
}

fun shortPosterText(raw: String, maxLen: Int): String {
    val t = raw.trim()
    return if (maxLen >= 2 && t.length > maxLen) t.take(maxLen - 1) + "…" else t
}

fun buildPosterInjuries(
    injuries: List<TeamInjuries>,
    homeStarIds: Set<String>,
    awayStarIds: Set<String>,
    maxPerTeam: Int = 3,
): PosterInjurySection? {
    val limit = maxPerTeam.coerceIn(1, 5)
    fun pick(teamList: List<TeamInjuries>, starIds: Set<String>): List<PosterInjuryEntry> {
        return teamList.filter { it.items.isNotEmpty() }.flatMap { it.items }
            .filter { it.athleteName.isNotBlank() }
            .sortedWith(
                compareByDescending<InjuryItem> { it.athleteId.isNotBlank() && it.athleteId in starIds }
                    .thenBy { PosterPalette.injuryStatusWeight(it.statusCn) },
            )
            .take(limit)
            .map {
                PosterInjuryEntry(
                    name = EspnMatchMapping.playerDisplayName(it.athleteName, maxLen = 8),
                    statusCn = it.statusCn.ifBlank { "待定" },
                    positionAbbr = it.positionAbbr.trim(),
                    returnText = EspnMatchMapping.formatInjuryReturnShort(it.returnDateLabel),
                    detailText = shortPosterText(EspnMatchMapping.injuryDetailTextCn(it.detailText), 14),
                    headshotUrl = it.headshotUrl,
                )
            }
    }
    val home = pick(injuries.filter { it.isHome }, homeStarIds)
    val away = pick(injuries.filter { !it.isHome }, awayStarIds)
    if (home.isEmpty() && away.isEmpty()) return null
    return PosterInjurySection(home, away)
}

fun starIdsOf(leaders: TeamLeaders?): Set<String> {
    if (leaders == null) return emptySet()
    return listOfNotNull(leaders.points, leaders.rebounds, leaders.assists)
        .map { it.athleteId }
        .filter { it.isNotBlank() }
        .toSet()
}

fun buildPosterSeasonMetrics(home: TeamSeasonProfileStats?, away: TeamSeasonProfileStats?): List<PosterSeasonMetric> {
    data class Raw(val label: String, val lv: Double?, val rv: Double?, val pct: Boolean)
    val raw = listOf(
        Raw("得分", home?.avgPoints, away?.avgPoints, false),
        Raw("失分", home?.avgPointsAgainst, away?.avgPointsAgainst, false),
        Raw("投篮命中率", home?.fieldGoalPct, away?.fieldGoalPct, true),
        Raw("篮板", home?.avgRebounds, away?.avgRebounds, false),
        Raw("助攻", home?.avgAssists, away?.avgAssists, false),
        Raw("盖帽", home?.avgBlocks, away?.avgBlocks, false),
        Raw("抢断", home?.avgSteals, away?.avgSteals, false),
    ).filter { it.lv != null || it.rv != null }
    fun valStr(v: Double?, pct: Boolean): String = when {
        v == null -> "—"
        pct -> "${v.roundToInt()}%"
        else -> String.format(java.util.Locale.CHINA, "%.1f", v)
    }
    return raw.map { m ->
        val shareL = EspnMatchMapping.seasonCompareShare(m.lv, m.rv).coerceIn(0f, 1f)
        PosterSeasonMetric(
            label = m.label,
            homeText = valStr(m.lv, m.pct),
            awayText = valStr(m.rv, m.pct),
            isPct = m.pct,
            leftFill = if (m.pct) EspnMatchMapping.seasonPctHalfFill(m.lv) else shareL,
            rightFill = if (m.pct) EspnMatchMapping.seasonPctHalfFill(m.rv) else (1f - shareL).coerceIn(0f, 1f),
            shareLeft = shareL,
        )
    }
}

fun posterTeamBoxHeight(count: Int): Int =
    if (count <= 0) 0 else 222 + count * 112

fun posterLeaderBoxHeight(leaderCount: Int): Int =
    if (leaderCount <= 0) 0 else 176 + leaderCount * 178

fun posterStatBoxHeight(statCount: Int): Int =
    if (statCount <= 0) 0 else 214 + statCount * 118

fun posterInjBoxHeight(homeCount: Int, awayCount: Int): Int {
    val counts = listOf(homeCount, awayCount).filter { it > 0 }
    if (counts.isEmpty()) return 0
    return 96 + counts.sumOf { 102 + it * 108 } + (counts.size - 1) * 22 + 80
}

fun computeMatchPosterLayout(hasProb: Boolean, statCount: Int, injHomeCount: Int, injAwayCount: Int, leaderCount: Int = 0, teamCount: Int = 0, turnCount: Int = 0): MatchPosterLayout {
    val innerLeft = 80
    val innerW = 920
    val topBox = PosterBox(80, 80, 920, 52)
    val matchBox = PosterBox(80, topBox.bottom + 48, 920, 272)
    val startY = matchBox.bottom + 36

    val kinds = ArrayList<String>()
    val heights = ArrayList<Int>()
    if (hasProb) {
        kinds.add("prob")
        heights.add(236)
    }
    if (teamCount > 0) {
        kinds.add("team")
        heights.add(posterTeamBoxHeight(teamCount))
    }
    if (turnCount > 0) {
        kinds.add("turn")
        heights.add(posterTurnBoxHeight(turnCount))
    }
    if (leaderCount > 0) {
        kinds.add("leader")
        heights.add(posterLeaderBoxHeight(leaderCount))
    }
    if (statCount > 0) {
        kinds.add("stat")
        heights.add(posterStatBoxHeight(statCount))
    }
    val injH = posterInjBoxHeight(injHomeCount, injAwayCount)
    if (injH > 0) {
        kinds.add("inj")
        heights.add(injH)
    }

    val stack = computePosterStack(left = innerLeft, width = innerW, startY = startY, sectionHeights = heights)
    var probBox: PosterBox? = null
    var statBox: PosterBox? = null
    var injBox: PosterBox? = null
    var leaderBox: PosterBox? = null
    var teamBox: PosterBox? = null
    var turnBox: PosterBox? = null
    kinds.forEachIndexed { i, kind ->
        when (kind) {
            "prob" -> probBox = stack.boxes[i]
            "team" -> teamBox = stack.boxes[i]
            "stat" -> statBox = stack.boxes[i]
            "inj" -> injBox = stack.boxes[i]
            "leader" -> leaderBox = stack.boxes[i]
            "turn" -> turnBox = stack.boxes[i]
        }
    }
    val card = PosterBox(36, 36, 1008, stack.cardBottom - 36)
    return MatchPosterLayout(
        canvasWidth = 1080,
        canvasHeight = stack.canvasHeight,
        card = card,
        innerLeft = innerLeft,
        innerWidth = innerW,
        topBox = topBox,
        matchBox = matchBox,
        probBox = probBox,
        statBox = statBox,
        injBox = injBox,
        leaderBox = leaderBox,
        teamBox = teamBox,
        footerY = stack.footerY,
        cardBottom = stack.cardBottom,
        turnBox = turnBox,
    )
}

fun buildMatchShareText(leagueLabel: String, homeName: String, awayName: String, startTimeMs: Long): String {
    val parts = ArrayList<String>()
    val league = leagueLabel.trim()
    if (league.isNotEmpty()) parts.add(league)
    parts.add("${homeName.trim()} vs ${awayName.trim()}")
    if (startTimeMs > 0L) parts.add("${posterFullDateTime(startTimeMs)}（北京时间）")
    parts.add("来自一域 OneField")
    return parts.joinToString(" · ")
}

fun posterFullDateTime(ms: Long): String {
    val sdf = SimpleDateFormat("M月d日 HH:mm", Locale.CHINA)
    sdf.timeZone = TimeZone.getTimeZone("Asia/Shanghai")
    return sdf.format(Date(ms))
}
