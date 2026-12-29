package com.yiyu.app.poster

data class TradeAssetLine(val text: String, val isPick: Boolean)

data class TradeReportPosterData(
    val kindLabel: String,
    val timeText: String,
    val teamAName: String,
    val teamALogoUrl: String?,
    val teamBName: String,
    val teamBLogoUrl: String?,
    val teamAGets: List<String>,
    val teamBGets: List<String>,
    val rawText: String,
)

data class ShamsPosterData(
    val timeText: String,
    val relatedLogoUrls: List<String>,
    val relatedLabel: String,
    val bodyText: String,
    val isOriginal: Boolean,
    val rawText: String,
)

fun isTradePickAsset(s: String): Boolean =
    s.contains("选秀") || s.contains("次轮") || s.contains("首轮") || s.contains("现金") || s.contains("互换")

fun toTradeAssetLines(list: List<String>, maxShow: Int = 4): List<TradeAssetLine> {
    val lim = maxShow.coerceAtLeast(0)
    val out = ArrayList<TradeAssetLine>(minOf(list.size, lim) + 1)
    list.take(lim).forEach { out.add(TradeAssetLine(text = it, isPick = isTradePickAsset(it))) }
    if (list.size > lim) out.add(TradeAssetLine(text = "等 ${list.size} 项", isPick = true))
    return out
}

fun wrapShamsMixedText(
    text: String,
    maxW: Float,
    maxLines: Int,
    measure: (String) -> Float,
): List<String> {
    if (text.isBlank() || maxLines <= 0) return emptyList()
    val normalized = text.replace(Regex("\\s+"), " ").trim()
    val tokens = Regex("[A-Za-z0-9]+(?:[.'’][A-Za-z0-9]+)*%?|\\s+|.").findAll(normalized).map { it.value }.toList()
    val lines = ArrayList<String>()
    var cur = ""
    for (tok in tokens) {
        if (tok.all { it.isWhitespace() }) {
            if (cur.isNotEmpty() && !cur.endsWith(' ')) cur += " "
            continue
        }
        val candidate = cur + tok
        if (cur.isEmpty() || measure(candidate) <= maxW) {
            if (measure(candidate) <= maxW || measure(tok) <= maxW) {
                cur = candidate
            } else {
                var part = tok
                while (part.isNotEmpty()) {
                    var cut = 0
                    for (idx in part.indices) {
                        if (measure(part.substring(0, idx + 1)) > maxW) break
                        cut = idx + 1
                    }
                    if (cut <= 0) cut = 1
                    val chunk = part.substring(0, cut)
                    if (measure(cur + chunk) <= maxW) {
                        cur += chunk
                    } else {
                        if (cur.trimEnd().isNotEmpty()) lines.add(cur.trimEnd())
                        cur = chunk
                    }
                    part = part.substring(cut)
                }
            }
        } else {
            val trimmed = cur.trimEnd()
            if (trimmed.isNotEmpty()) lines.add(trimmed)
            cur = tok
        }
    }
    if (cur.trimEnd().isNotEmpty()) lines.add(cur.trimEnd())
    if (lines.size <= maxLines) return lines
    val kept = lines.take(maxLines).toMutableList()
    var last = kept.last().trimEnd('…')
    while (last.isNotEmpty() && measure("$last…") > maxW) last = last.dropLast(1)
    kept[kept.lastIndex] = last + "…"
    return kept
}

fun wrapPosterByWords(
    text: String,
    maxW: Float,
    maxLines: Int,
    measure: (String) -> Float,
): List<String> {
    if (text.isBlank() || maxLines <= 0) return emptyList()
    val words = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    val lines = ArrayList<String>()
    var cur = ""
    for (word in words) {
        var w = word
        while (w.isNotEmpty()) {
            val candidate = if (cur.isEmpty()) w else "$cur $w"
            if (measure(candidate) <= maxW) {
                cur = candidate
                w = ""
            } else if (cur.isNotEmpty()) {
                lines.add(cur)
                cur = ""
            } else {
                var cut = 0
                for (idx in w.indices) {
                    if (measure(w.substring(0, idx + 1)) > maxW) break
                    cut = idx + 1
                }
                if (cut <= 0) cut = 1
                lines.add(w.substring(0, cut))
                w = w.substring(cut)
            }
        }
    }
    if (cur.isNotEmpty()) lines.add(cur)
    if (lines.size <= maxLines) return lines
    val kept = lines.take(maxLines).toMutableList()
    var last = kept.last().trimEnd('…')
    while (last.isNotEmpty() && measure("$last…") > maxW) {
        last = last.dropLast(1)
    }
    kept[kept.lastIndex] = last + "…"
    return kept
}

data class TradePosterOffsets(
    val headCyRel: Float,
    val firstAssetCyRel: Float,
    val assetStepPx: Float,
    val hairlineRel: Float,
    val enFirstCyRel: Float,
    val enStepPx: Float,
    val sourceCyRel: Float,
    val contentH: Int,
)

fun computeTradePosterOffsets(aLineCount: Int, bLineCount: Int, enLineCount: Int): TradePosterOffsets {
    val headCyRel = 118f
    val firstAssetCyRel = 206f
    val assetStepPx = 60f
    val enStepPx = 46f
    val lastAssetBottomRel = firstAssetCyRel + (maxOf(aLineCount, bLineCount, 1) - 1) * assetStepPx + 24f
    val hairlineRel = lastAssetBottomRel + 28f
    val enFirstCyRel = if (enLineCount > 0) hairlineRel + 44f else 0f
    val sourceCyRel = if (enLineCount > 0) {
        val enLastBottomRel = enFirstCyRel + (enLineCount - 1) * enStepPx + 16f
        enLastBottomRel + 36f
    } else {
        hairlineRel + 40f
    }
    val lastRel = sourceCyRel + 15f
    return TradePosterOffsets(
        headCyRel = headCyRel,
        firstAssetCyRel = firstAssetCyRel,
        assetStepPx = assetStepPx,
        hairlineRel = hairlineRel,
        enFirstCyRel = enFirstCyRel,
        enStepPx = enStepPx,
        sourceCyRel = sourceCyRel,
        contentH = lastRel.toInt(),
    )
}

fun computeTradePosterStack(aLineCount: Int, bLineCount: Int, enLineCount: Int): PosterStackResult {
    val offsets = computeTradePosterOffsets(aLineCount, bLineCount, enLineCount)
    return computePosterStack(
        left = 80,
        width = 920,
        startY = 84,
        sectionHeights = listOf(offsets.contentH),
    )
}
