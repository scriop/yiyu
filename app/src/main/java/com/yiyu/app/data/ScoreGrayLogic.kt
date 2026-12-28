package com.yiyu.app.data

data class ScoreGrayParts(
    val left: String,
    val sep: String,
    val right: String,
    val loser: Int,
)

private val scoreGrayRegex = Regex("^(\\d+)(\\s*[:：]\\s*)(\\d+)$")

fun splitLoserScore(text: String): ScoreGrayParts? {
    val m = scoreGrayRegex.matchEntire(text.trim()) ?: return null
    val l = m.groupValues[1].toIntOrNull() ?: return null
    val r = m.groupValues[3].toIntOrNull() ?: return null
    val loser = when {
        l == r -> 0
        l < r -> 1
        else -> 2
    }
    return ScoreGrayParts(
        left = m.groupValues[1],
        sep = m.groupValues[2],
        right = m.groupValues[3],
        loser = loser,
    )
}
