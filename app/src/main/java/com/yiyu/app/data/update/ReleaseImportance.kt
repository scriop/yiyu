package com.yiyu.app.data.update

enum class ReleaseImportance(val id: String, val tag: String, val badgeLabel: String) {
    MAJOR("major", "【重大更新 · 强烈建议升级】", "重大更新 · 强烈建议升级"),
    RECOMMENDED("recommended", "【推荐更新 · 建议升级】", "建议更新"),
    MINOR("minor", "【常规维护 · 按需更新】", "常规维护 · 按需更新"),
}

fun importanceFromId(id: String?): ReleaseImportance =
    ReleaseImportance.entries.firstOrNull { it.id == id } ?: ReleaseImportance.RECOMMENDED

data class ParsedReleaseNotes(
    val importance: ReleaseImportance,
    val headline: String,
    val cleanNotes: String,
)

fun parseReleaseNotes(raw: String?): ParsedReleaseNotes {
    if (raw.isNullOrBlank()) return ParsedReleaseNotes(ReleaseImportance.RECOMMENDED, "", raw?.trim().orEmpty())
    val norm = raw.replace("\r\n", "\n").replace('\r', '\n')
    val lines = norm.split("\n").toMutableList()
    val firstIdx = lines.indexOfFirst { it.isNotBlank() }
    if (firstIdx < 0) return ParsedReleaseNotes(ReleaseImportance.RECOMMENDED, "", raw.trim())
    val firstLine = lines[firstIdx].trim()
    val matched = ReleaseImportance.entries.firstOrNull { it.tag == firstLine }
        ?: return ParsedReleaseNotes(ReleaseImportance.RECOMMENDED, "", raw.trim())
    lines.removeAt(firstIdx)
    var headline = ""
    val limit = minOf(3, lines.size)
    for (k in 0 until limit) {
        val t = lines[k].trim()
        if (t.isEmpty()) continue
        if (t.startsWith("亮点：") || t.startsWith("亮点:")) {
            headline = t.removePrefix("亮点：").removePrefix("亮点:").trim().take(60)
            lines.removeAt(k)
        }
        break
    }
    return ParsedReleaseNotes(matched, headline, lines.joinToString("\n").trim())
}
