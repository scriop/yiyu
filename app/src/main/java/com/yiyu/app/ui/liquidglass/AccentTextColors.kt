package com.yiyu.app.ui.liquidglass

object AccentTextColors {
    val lightHex: List<Long> = listOf(0xFFC11010L, 0xFF005FBFL, 0xFF642AFFL, 0xFF007055L, 0xFF905700L)
    val darkHex: List<Long> = listOf(0xFFF58989L, 0xFF64ADF5L, 0xFFB399F8L, 0xFF0CC093L, 0xFFED940FL)

    fun forAccent(dark: Boolean, accentIndex: Int): Long {
        val list = if (dark) darkHex else lightHex
        return list[accentIndex.coerceIn(0, list.lastIndex)]
    }

    private fun channelLum(v8: Int): Double {
        val c = v8 / 255.0
        return if (c <= 0.04045) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
    }

    fun relativeLuminance(hex: Long): Double {
        val r = channelLum(((hex shr 16) and 0xFFL).toInt())
        val g = channelLum(((hex shr 8) and 0xFFL).toInt())
        val b = channelLum((hex and 0xFFL).toInt())
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    fun contrastRatio(hexA: Long, hexB: Long): Double {
        val l1 = relativeLuminance(hexA)
        val l2 = relativeLuminance(hexB)
        val hi = maxOf(l1, l2)
        val lo = minOf(l1, l2)
        return (hi + 0.05) / (lo + 0.05)
    }

    fun blendOver(fgHex: Long, alpha: Float, bgHex: Long): Long {
        val fr = ((fgHex shr 16) and 0xFFL).toInt(); val fg = ((fgHex shr 8) and 0xFFL).toInt(); val fb = (fgHex and 0xFFL).toInt()
        val br = ((bgHex shr 16) and 0xFFL).toInt(); val bg = ((bgHex shr 8) and 0xFFL).toInt(); val bb = (bgHex and 0xFFL).toInt()
        val a = alpha.coerceIn(0f, 1f)
        fun mix(f: Int, b: Int) = Math.round(f * a + b * (1f - a)).toInt().coerceIn(0, 255).toLong()
        return 0xFF000000L or (mix(fr, br) shl 16) or (mix(fg, bg) shl 8) or mix(fb, bb)
    }
}
