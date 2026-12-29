package com.yiyu.app.data

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt

object ShotChartMath {

    const val R3: Double = 23.75
    const val R1: Double = 15.0
    val A7: List<Double> = listOf(-20.0, 22.0, 48.0, 70.0, 110.0, 132.0, 158.0, 200.0)

    private val yCorner: Double = sqrt(R3 * R3 - 22.0 * 22.0)
    val THREE_C_RIGHT: Double = atan2(yCorner, 22.0) * 180.0 / PI
    val THREE_C_LEFT: Double = atan2(yCorner, -22.0) * 180.0 / PI

    val ZONE_IDS: IntRange = 0..12
    val CORNER_THREE_ZONE_IDS: Set<Int> = setOf(8, 12)

    fun rThree(deg: Double): Double {
        val c = abs(cos(deg * PI / 180.0))
        return min(R3, 22.0 / max(c, 1e-6))
    }

    fun degOf(x: Double, y: Double): Double {
        var d = atan2(y, x - 25.0) * 180.0 / PI
        if (d < -20.0) d += 360.0
        return d
    }

    fun zoneOf(x: Float, y: Float): Int = zoneOf(x.toDouble(), y.toDouble())

    fun zoneOf(x: Double, y: Double): Int {
        val r = hypot(x - 25.0, y)
        val d = degOf(x, y)
        if (r >= rThree(d)) return when {
            d < THREE_C_RIGHT -> 12
            d < 68.0 -> 11
            d < 112.0 -> 10
            d < THREE_C_LEFT -> 9
            else -> 8
        }
        if (r <= R1) return 0
        for (i in 0 until 7) {
            if (A7[i] <= d && d < A7[i + 1]) return 1 + i
        }
        return 7
    }

    fun arcTr(
        thA: Double,
        thB: Double,
        rFn: (Double) -> Double,
        step: Double = 0.5,
    ): List<Pair<Double, Double>> {
        val ts = ArrayList<Double>()
        ts.add(thA)
        val dir = if (thB >= thA) 1.0 else -1.0
        var k = (if (dir > 0) ceil(thA / step - 1e-9) else floor(thA / step + 1e-9)) * step
        while ((dir > 0 && k < thB - 1e-9) || (dir < 0 && k > thB + 1e-9)) {
            if ((dir > 0 && k > thA + 1e-9) || (dir < 0 && k < thA - 1e-9)) {
                ts.add(round(k * 10000.0) / 10000.0)
            }
            k += dir * step
        }
        ts.add(thB)
        return ts.map { t -> t to rFn(t) }
    }

    private fun toXY(t: Double, r: Double): Pair<Float, Float> {
        val a = t * PI / 180.0
        return Pair((25.0 + r * cos(a)).toFloat(), (r * sin(a)).toFloat())
    }

    val ZONE_SHAPES: List<Pair<Int, List<Pair<Float, Float>>>> by lazy {
        val out = ArrayList<Pair<Int, List<Pair<Float, Float>>>>(13)
        val c0 = ArrayList<Pair<Float, Float>>(720)
        for (i in 0 until 720) c0.add(toXY(i * 0.5, R1))
        out.add(0 to c0)

        for (i in 0 until 7) {
            val a = A7[i]
            val b = A7[i + 1]
            val inn = arcTr(a, b, { R1 }).map { toXY(it.first, it.second) }
            val ext = arcTr(a, b, { rThree(it) }).map { toXY(it.first, it.second) }.reversed()
            out.add((1 + i) to (inn + ext))
        }

        val threeRanges = listOf(
            8 to Pair(THREE_C_LEFT, 200.0),
            9 to Pair(112.0, THREE_C_LEFT),
            10 to Pair(68.0, 112.0),
            11 to Pair(THREE_C_RIGHT, 68.0),
            12 to Pair(-20.0, THREE_C_RIGHT),
        )
        for ((zoneId, range) in threeRanges) {
            val a = range.first
            val b = range.second
            val inn = arcTr(a, b, { rThree(it) }).map { toXY(it.first, it.second) }
            val ext = arcTr(a, b, { 75.0 }, 1.0).map { toXY(it.first, it.second) }.reversed()
            out.add(zoneId to (inn + ext))
        }
        out
    }

    fun labelPointForZone(zoneId: Int): Pair<Float, Float> = when (zoneId) {
        0 -> Pair(25f, 10.0f)
        8 -> Pair(1.5f, 2.8f)
        9 -> Pair(7.2f, 22.5f)
        10 -> Pair(25f, 26.9f)
        11 -> Pair(42.8f, 22.5f)
        12 -> Pair(48.5f, 2.8f)
        in 1..7 -> {
            val i = zoneId - 1
            val tm = (A7[i] + A7[i + 1]) / 2.0
            val rm = R1 + (rThree(tm) - R1) * 0.48
            toXY(tm, rm)
        }
        else -> Pair(25f, 10.0f)
    }

    fun threePointLinePath(): List<Pair<Float, Float>> {
        val dA = THREE_C_LEFT
        val dB = THREE_C_RIGHT
        val arc = arcTr(dA, dB, { R3 }, 0.5).map { toXY(it.first, it.second) }
        val out = ArrayList<Pair<Float, Float>>(arc.size + 3)
        out.add(Pair(3f, -4.5f))
        out.addAll(arc)
        out.add(Pair(47f, yCorner.toFloat()))
        out.add(Pair(47f, -4.5f))
        return out
    }

    fun circlePoints(cx: Double, cy: Double, r: Double, steps: Int = 48): List<Pair<Float, Float>> {
        val out = ArrayList<Pair<Float, Float>>(steps)
        for (i in 0 until steps) {
            val t = i * 360.0 / steps * PI / 180.0
            out.add(Pair((cx + r * cos(t)).toFloat(), (cy + r * sin(t)).toFloat()))
        }
        return out
    }

    fun arcPoints(cx: Double, cy: Double, r: Double, aDeg: Double, bDeg: Double, steps: Int = 32): List<Pair<Float, Float>> {
        val out = ArrayList<Pair<Float, Float>>(steps + 1)
        for (i in 0..steps) {
            val deg = aDeg + (bDeg - aDeg) * i / steps
            val t = deg * PI / 180.0
            out.add(Pair((cx + r * cos(t)).toFloat(), (cy + r * sin(t)).toFloat()))
        }
        return out
    }

    fun zoneColorHex(zoneId: Int, pct: Double, n: Int): String? {
        if (n <= 0) return null
        return if (zoneId in 0..7) {
            when {
                pct >= 52.0 -> "#FF782D"
                pct >= 40.0 -> "#FFD600"
                else -> "#46B6F5"
            }
        } else {
            when {
                pct >= 36.0 -> "#FF782D"
                pct >= 29.0 -> "#FFD600"
                else -> "#46B6F5"
            }
        }
    }

    fun zoneCounts(points: List<ShotPoint>): Map<Int, Pair<Int, Int>> {
        val made = IntArray(13)
        val total = IntArray(13)
        for (p in points) {
            val z = zoneOf(p.x, p.y)
            if (z in 0..12) {
                total[z]++
                if (p.made) made[z]++
            }
        }
        val out = LinkedHashMap<Int, Pair<Int, Int>>(13)
        for (z in 0..12) out[z] = Pair(made[z], total[z])
        return out
    }

    fun matchShotSlices(points: List<ShotPoint>): Triple<Pair<Int, Int>, Pair<Int, Int>, Pair<Int, Int>> {
        var allM = 0
        var allA = 0
        var threeM = 0
        var threeA = 0
        var rimM = 0
        var rimA = 0
        for (p in points) {
            allA++
            if (p.made) allM++
            if (p.threePoint) {
                threeA++
                if (p.made) threeM++
            } else {
                val dx = p.x - 25f
                if (dx * dx + p.y * p.y <= 25f) {
                    rimA++
                    if (p.made) rimM++
                }
            }
        }
        return Triple(Pair(allM, allA), Pair(threeM, threeA), Pair(rimM, rimA))
    }

    fun formatShotSlice(ma: Pair<Int, Int>): String {
        val m = ma.first
        val n = ma.second
        if (n <= 0) return "0/0 · —"
        return "$m/$n · " + String.format(java.util.Locale.US, "%.1f%%", m * 100.0 / n)
    }
}
