package com.yiyu.app.data

fun formatAthleteStatValue(statKey: String, raw: String?): String {
    val s = raw?.trim().orEmpty()
    if (s.isEmpty() || s == "—") return "—"
    if (statKey.endsWith("Pct")) {
        val bare = s.removeSuffix("%").trim()
        if (bare.toDoubleOrNull() != null) return bare + "%"
    }
    return s
}
