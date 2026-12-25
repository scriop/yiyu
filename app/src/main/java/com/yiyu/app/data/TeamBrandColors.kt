package com.yiyu.app.data

import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.sqrt

object TeamBrandColors {

    fun readableColor(hex: String, dark: Boolean): String {
        val rgb = hexToRgb(hex) ?: return if (dark) "#A9B2C0" else "#4A5568"
        val luma = lumaOfRgb(rgb)
        val hsl = rgbToHsl(rgb)
        val h = hsl[0]
        val s = hsl[1]
        return when {
            s < 0.12f -> if (dark) "#B8C0CC" else "#4A5568"
            !dark && luma > 165.0 -> hslToHex(h, s, 0.46f)
            dark && luma < 65.0 -> {
                val c = hslToHex(h, s, 0.55f)
                if (lumaOf(c) < 75.0) hslToHex(h, s, 0.62f) else c
            }
            else -> rgbToHex(rgb[0], rgb[1], rgb[2])
        }
    }

    fun comparisonColors(homeName: String, awayName: String, dark: Boolean): Pair<String, String> {
        val leftPair = TeamDirectory.colorHexPairForName(homeName)
        val rightPair = TeamDirectory.colorHexPairForName(awayName)
        val left = readableColor(leftPair?.first ?: if (dark) "#B0B7C3" else "#6B7280", dark)
        var right = readableColor(rightPair?.first ?: if (dark) "#FF6B6B" else "#F04444", dark)
        if (rgbDistance(left, right) < 55.0) {
            val alt = rightPair?.second
            if (!alt.isNullOrBlank()) right = readableColor(alt, dark)
        }
        if (rgbDistance(left, right) < 45.0) {
            right = if (dark) "#3B9EFF" else "#0A84FF"
        }
        return left to right
    }

    fun lumaOf(hex: String): Double = hexToRgb(hex)?.let { lumaOfRgb(it) } ?: 128.0

    fun rgbDistance(hexA: String, hexB: String): Double {
        val a = hexToRgb(hexA) ?: return 0.0
        val b = hexToRgb(hexB) ?: return 0.0
        val dr = a[0] - b[0]
        val dg = a[1] - b[1]
        val db = a[2] - b[2]
        return sqrt((dr * dr + dg * dg + db * db).toDouble())
    }

    private fun lumaOfRgb(rgb: IntArray): Double =
        0.299 * rgb[0] + 0.587 * rgb[1] + 0.114 * rgb[2]

    private fun hexToRgb(hex: String): IntArray? {
        val s = hex.trim().removePrefix("#")
        if (s.length != 6) return null
        val v = s.toIntOrNull(16) ?: return null
        return intArrayOf((v shr 16) and 0xFF, (v shr 8) and 0xFF, v and 0xFF)
    }

    private fun rgbToHex(r: Int, g: Int, b: Int): String =
        String.format(Locale.US, "#%02X%02X%02X", r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))

    private fun rgbToHsl(rgb: IntArray): FloatArray {
        val r = rgb[0] / 255f
        val g = rgb[1] / 255f
        val b = rgb[2] / 255f
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val l = (max + min) / 2f
        if (max == min) return floatArrayOf(0f, 0f, l)
        val d = max - min
        val s = if (l > 0.5f) d / (2f - max - min) else d / (max + min)
        val h = when (max) {
            r -> (g - b) / d + (if (g < b) 6f else 0f)
            g -> (b - r) / d + 2f
            else -> (r - g) / d + 4f
        } * 60f
        return floatArrayOf(h, s, l)
    }

    private fun hue2rgb(p: Float, q: Float, tIn: Float): Float {
        var t = tIn
        if (t < 0f) t += 1f
        if (t > 1f) t -= 1f
        return when {
            t < 1f / 6f -> p + (q - p) * 6f * t
            t < 1f / 2f -> q
            t < 2f / 3f -> p + (q - p) * (2f / 3f - t) * 6f
            else -> p
        }
    }

    private fun hslToHex(hDeg: Float, s: Float, l: Float): String {
        val h = ((hDeg % 360f) + 360f) % 360f / 360f
        val sc = s.coerceIn(0f, 1f)
        val lc = l.coerceIn(0f, 1f)
        if (sc == 0f) {
            val v = (lc * 255f).roundToInt()
            return rgbToHex(v, v, v)
        }
        val q = if (lc < 0.5f) lc * (1f + sc) else lc + sc - lc * sc
        val p = 2f * lc - q
        val r = (hue2rgb(p, q, h + 1f / 3f) * 255f).roundToInt()
        val g = (hue2rgb(p, q, h) * 255f).roundToInt()
        val b = (hue2rgb(p, q, h - 1f / 3f) * 255f).roundToInt()
        return rgbToHex(r, g, b)
    }
}
