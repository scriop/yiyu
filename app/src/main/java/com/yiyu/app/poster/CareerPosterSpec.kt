package com.yiyu.app.poster

import java.util.Locale

data class CareerHonorLine(val name: String, val years: String, val countText: String)

data class CareerHighlightPosterData(
    val name: String,
    val subLine: String,
    val logoUrl: String?,
    val avatarUrl: String?,
    val stageLabel: String,
    val totalValues: List<String>,
    val maxValues: List<String>,
    val honors: List<CareerHonorLine>,
)

fun formatCommaInt(raw: String): String {
    val s = raw.trim()
    if (s.isEmpty() || s == "-") return "—"
    val v = s.toLongOrNull() ?: return raw
    return String.format(Locale.US, "%,d", v)
}

fun careerHighlightHeights(honorCount: Int): List<Int> {
    val n = honorCount.coerceIn(0, 4)
    return listOf(196, 332) + if (n > 0) listOf(84 + n * 64 + 20) else emptyList()
}
