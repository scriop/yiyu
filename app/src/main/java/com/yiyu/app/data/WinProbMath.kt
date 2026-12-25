package com.yiyu.app.data

import kotlin.math.abs
import kotlin.math.roundToInt

data class MomentChip(val pointIndex: Int, val label: String, val sub: String)

object WinProbMath {

    fun nearestIndexForMinute(points: List<WinProbPoint>, minute: Double): Int {
        if (points.isEmpty()) return 0
        var lo = 0
        var hi = points.size - 1
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (points[mid].minute < minute) lo = mid + 1 else hi = mid
        }
        if (lo > 0 && abs(points[lo - 1].minute - minute) < abs(points[lo].minute - minute)) return lo - 1
        return lo
    }

    fun defaultReplayIndex(points: List<WinProbPoint>): Int = points.lastIndex

    val REPLAY_JUMP_TARGETS: List<Pair<String, Double>> = listOf(
        "Q1" to 0.0,
        "Q2" to 12.0,
        "Q3" to 24.0,
        "Q4 决胜时刻" to 43.0,
    )

    fun activeReplayJumpLabel(minute: Double): String? = when {
        minute < 12.0 -> "Q1"
        minute < 24.0 -> "Q2"
        minute < 36.0 -> "Q3"
        minute >= 43.0 && minute < 47.99 -> "Q4 决胜时刻"
        else -> null
    }

    fun isGameEndPoint(point: WinProbPoint, isLastPoint: Boolean, matchFinished: Boolean): Boolean {
        if (!isLastPoint) return false
        if (matchFinished) return true
        return point.text == "比赛结束" || (point.minute >= 47.999 && point.clock.trim() in listOf("0", "0.0", "0:00"))
    }

    fun periodLabel(point: WinProbPoint): String {
        if (point.text == "比赛结束" || (point.minute >= 47.999 && point.period <= 4 && point.clock in listOf("0", "0.0", "0:00"))) return "比赛结束"
        val c = formatClockDisplay(point.clock)
        val q = when (point.period) {
            1 -> "第1节"
            2 -> "第2节"
            3 -> "第3节"
            4 -> "第4节"
            5 -> "加时"
            else -> "加时${point.period - 4}"
        }
        return "$q $c"
    }

    fun formatClockDisplay(raw: String): String {
        val s = raw.trim()
        if (s.contains(":")) return s
        val sec = s.toDoubleOrNull() ?: return s
        if (sec >= 59.95) {
            val total = (sec + 0.05).toInt()
            val m = total / 60
            val r = total % 60
            return "$m:${r.toString().padStart(2, '0')}"
        }
        val v = if (abs(sec - sec.toInt()) < 0.001) sec.toInt().toString().padStart(2, '0') else String.format(java.util.Locale.CHINA, "%.1f", sec)
        return "0:$v"
    }

    fun runningQuarterCells(
        finalHomeLinescores: List<Int>,
        finalAwayLinescores: List<Int>,
        point: WinProbPoint,
        isEnd: Boolean? = null,
    ): List<Pair<String, String>> {
        val ended = isEnd ?: (point.minute >= 47.999 && point.clock.trim() in listOf("0", "0.0", "0:00"))
        val maxQ = maxOf(4, finalHomeLinescores.size, finalAwayLinescores.size, point.period.coerceAtLeast(1))
        val out = ArrayList<Pair<String, String>>(maxQ)
        var prevH = 0
        var prevA = 0
        val period = point.period.coerceAtLeast(1)
        for (q in 1..maxQ) {
            val h = finalHomeLinescores.getOrNull(q - 1)
            val a = finalAwayLinescores.getOrNull(q - 1)
            if (ended || q < period) {
                if (h != null && a != null) {
                    out.add(h.toString() to a.toString())
                    prevH += h
                    prevA += a
                } else {
                    out.add("—" to "—")
                }
            } else if (q == period) {
                val hNow = (point.homeScore - prevH).coerceAtLeast(0)
                val aNow = (point.awayScore - prevA).coerceAtLeast(0)
                out.add(hNow.toString() to aNow.toString())
            } else {
                out.add("—" to "—")
            }
        }
        return out
    }

    fun keyMoments(points: List<WinProbPoint>, homeName: String, awayName: String): List<MomentChip> {
        val n = points.size
        if (n < 40) return emptyList()
        data class Cand(val i: Int, val j: Int, val delta: Double)
        val cands = ArrayList<Cand>()
        var i = 0
        while (i < n - 36) {
            val j = i + 32
            cands.add(Cand(i, j, points[j].homePct - points[i].homePct))
            i += 4
        }
        cands.sortByDescending { abs(it.delta) }
        val chosen = ArrayList<Cand>()
        for (c in cands) {
            if (c.j < 20 || c.i > n - 20) continue
            if (chosen.any { abs(it.j - c.j) < 50 }) continue
            chosen.add(c)
            if (chosen.size >= 2) break
        }
        chosen.sortBy { it.j }
        val out = chosen.map { c ->
            val who = if (c.delta >= 0) homeName else awayName
            val sign = if (c.delta >= 0) "+" else ""
            MomentChip(
                pointIndex = c.j,
                label = "$who $sign${c.delta.roundToInt()}%",
                sub = "Q${points[c.j].period}",
            )
        }.toMutableList()
        val clutchIdx = nearestIndexForMinute(points, 43.0)
        out.add(MomentChip(clutchIdx, "末节决胜时刻", "Q${points[clutchIdx].period}"))
        return out
    }
}
