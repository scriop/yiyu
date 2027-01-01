package com.yiyu.app.data

import kotlin.math.abs

data class WinTurningPoint(
    val targetIndex: Int,
    val label: String,
    val periodEnd: Int,
    val clockEnd: String,
    val ownPoints: Int,
    val side: String,
    val homePctBefore: Double,
    val homePctAfter: Double,
)

object WinProbTurningLogic {

    fun findTurningPoints(rawPoints: List<WinProbPoint>, maxCount: Int = 3): List<WinTurningPoint> {
        if (maxCount <= 0 || rawPoints.isEmpty()) return emptyList()
        val dedup = LinkedHashMap<Double, WinProbPoint>()
        for (p in rawPoints.sortedBy { it.minute }) {
            dedup[p.minute] = p
        }
        val pts = dedup.values.toList()
        if (pts.size < 2) return emptyList()

        data class Cand(val tp: WinTurningPoint, val startMin: Double)
        val candidates = ArrayList<Cand>()

        var segSide: String? = null
        var segStartIdx = 0
        var segLastIdx = 0
        var segOwn = 0

        fun closeSegment() {
            val side = segSide ?: return
            val endIdx = segLastIdx
            if (segOwn >= 8 && segStartIdx in pts.indices && endIdx in pts.indices) {
                val startMin = pts[segStartIdx].minute
                val endMin = pts[endIdx].minute
                if (endMin > startMin) {
                    val sp = pts[segStartIdx].period
                    val ep = pts[endIdx].period
                    val label = if (sp != ep) {
                        if (sp > 4) "加时末 · ${segOwn}-0" else "第${sp}节末 · ${segOwn}-0"
                    } else {
                        if (ep > 4) "加时 · ${segOwn}-0" else "第${ep}节 · ${segOwn}-0"
                    }
                    candidates.add(
                        Cand(
                            WinTurningPoint(
                                targetIndex = endIdx,
                                label = label,
                                periodEnd = ep,
                                clockEnd = pts[endIdx].clock,
                                ownPoints = segOwn,
                                side = side,
                                homePctBefore = pts[segStartIdx].homePct,
                                homePctAfter = pts[endIdx].homePct,
                            ),
                            startMin,
                        ),
                    )
                }
            }
            segSide = null
            segOwn = 0
        }

        for (i in 1 until pts.size) {
            val dh = pts[i].homeScore - pts[i - 1].homeScore
            val da = pts[i].awayScore - pts[i - 1].awayScore
            val scorer: String? = when {
                dh > 0 && da == 0 -> "home"
                da > 0 && dh == 0 -> "away"
                else -> null
            }
            if (scorer != null) {
                if (segSide != scorer) {
                    if (segSide != null) closeSegment()
                    segSide = scorer
                    segStartIdx = i - 1
                    segOwn = 0
                }
                segOwn += if (scorer == "home") dh else da
                segLastIdx = i
            }
        }
        closeSegment()

        val sorted = candidates.sortedWith(
            compareByDescending<Cand> { it.tp.ownPoints }
                .thenByDescending { abs(it.tp.homePctAfter - it.tp.homePctBefore) },
        )
        val picked = ArrayList<Cand>()
        for (c in sorted) {
            if (picked.none { abs(it.startMin - c.startMin) < 4.0 }) {
                picked.add(c)
                if (picked.size >= maxCount) break
            }
        }
        return picked.map { it.tp }.sortedBy { it.targetIndex }
    }
}

fun findTurningPoints(rawPoints: List<WinProbPoint>, maxCount: Int = 3): List<WinTurningPoint> =
    WinProbTurningLogic.findTurningPoints(rawPoints, maxCount)
