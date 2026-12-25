package com.yiyu.app.data.update

object UpdateNotesFade {

    fun stops(
        canScrollUp: Boolean,
        canScrollDown: Boolean,
        heightPx: Float,
        topFadePx: Float,
        bottomFadePx: Float,
    ): List<Pair<Float, Float>> {
        val h = heightPx.coerceAtLeast(1f)
        var topFraction = if (canScrollUp) (topFadePx / h).coerceIn(0f, 0.25f) else 0f
        var bottomFraction = if (canScrollDown) (bottomFadePx / h).coerceIn(0f, 0.30f) else 0f
        val fractionSum = topFraction + bottomFraction
        if (fractionSum > 0.85f) {
            val scale = 0.85f / fractionSum
            topFraction *= scale
            bottomFraction *= scale
        }
        if (topFraction == 0f && bottomFraction == 0f) {
            return listOf(0f to 1f, 1f to 1f)
        }
        val out = mutableListOf(0f to if (canScrollUp) 0f else 1f)
        if (canScrollUp && topFraction > 0f) {
            out += topFraction to 1f
        }
        val bottomStart = 1f - bottomFraction
        if (bottomFraction > 0f && bottomStart > out.last().first + 0.001f) {
            out += bottomStart to 1f
        }
        if (out.last().first < 1f) {
            out += 1f to if (canScrollDown) 0f else 1f
        }
        return out
    }
}
