package com.yiyu.app.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class MatchResult(
    val maxIncoming: Long,
    val tierLabel: String,
    val passed: Boolean,
)

data class RuleItem(
    val key: String,
    val title: String,
    val detail: String,
    val level: Int,
)

data class TradeEvalResult(
    val items: List<RuleItem>,
    val badCount: Int,
    val warnCount: Int,
    val netA: Long,
    val netB: Long,
    val postA: Long,
    val postB: Long,
    val failReasonsForPoster: List<String>,
)

object TradeRuleEngine {
    const val SALARY_CAP: Long = 164_961_000L
    const val TAX_LINE: Long = 200_428_000L
    const val APRON1_LINE: Long = 209_015_000L
    const val APRON2_LINE: Long = 221_686_000L
    const val CAP_CUSHION: Long = 100_000L
    const val MATCH_CUSHION: Long = 250_000L
    const val TIER1_MAX_OUT: Long = 9_100_000L
    const val TIER2_MAX_OUT: Long = 35_200_000L
    const val DEADLINE_BJ: String = "2027-02-12"

    private fun m(v: Long): String = "$${PlayerTeamExtraLogic.formatM(v)}M"

    private fun overCapLimit(out: Long): Long {
        if (out <= TIER1_MAX_OUT) return out * 2L + MATCH_CUSHION
        if (out <= TIER2_MAX_OUT) return out + TIER1_MAX_OUT
        return out + out / 4L + MATCH_CUSHION
    }

    fun evaluateMatch(
        prePayroll: Long,
        outSalary: Long,
        inSalary: Long,
        hardCapLevel: Int,
        cap: Long = SALARY_CAP,
        apron1: Long = APRON1_LINE,
        apron2: Long = APRON2_LINE,
    ): MatchResult {
        val postActual = prePayroll - outSalary + inSalary
        val maxIn: Long
        val label: String
        if (postActual >= apron2) {
            maxIn = outSalary
            label = "二土 100% 档"
        } else if (postActual >= apron1) {
            maxIn = outSalary
            label = "一土 100% 档"
        } else if (postActual >= cap) {
            maxIn = overCapLimit(outSalary)
            label = when {
                outSalary <= TIER1_MAX_OUT -> "超帽 200% 档"
                outSalary <= TIER2_MAX_OUT -> "超帽中档"
                else -> "超帽 125% 档"
            }
        } else {
            val roomOnly = (cap - prePayroll).coerceAtLeast(0L) + CAP_CUSHION
            maxIn = maxOf(roomOnly, overCapLimit(outSalary))
            label = if (inSalary <= roomOnly) "帽下空间吸纳" else "帽下空间+匹配"
        }
        return MatchResult(maxIn, label, inSalary <= maxIn + 1000L)
    }

    fun canMatchWithoutAggregation(outgoingSalaries: List<Long>, incomingSalaries: List<Long>): Boolean {
        val outs = outgoingSalaries.filter { it > 0L }.sortedDescending()
        val ins = incomingSalaries.filter { it > 0L }.sortedDescending()
        if (ins.isEmpty()) return true
        if (outs.isEmpty() || outs.size < ins.size) return false
        val used = BooleanArray(outs.size)
        var budget = 50_000
        fun dfs(idx: Int): Boolean {
            if (idx >= ins.size) return true
            budget--
            if (budget <= 0) return greedyFits(outs, ins)
            val need = ins[idx]
            var lastTried = -1L
            for (j in outs.indices) {
                if (used[j]) continue
                val v = outs[j]
                if (v == lastTried) continue
                if (v < need) break
                lastTried = v
                used[j] = true
                val ok = dfs(idx + 1)
                used[j] = false
                if (ok) return true
            }
            return false
        }
        return dfs(0)
    }

    private fun greedyFits(outs: List<Long>, ins: List<Long>): Boolean {
        for (i in ins.indices) {
            if (i >= outs.size || outs[i] < ins[i]) return false
        }
        return true
    }

    fun evaluateTrade(
        left: SwTeamAsset,
        right: SwTeamAsset,
        leftPlayers: List<SwPlayer>,
        leftSel: Set<String>,
        rightPlayers: List<SwPlayer>,
        rightSel: Set<String>,
        leftPicksOut: List<SwPick>,
        rightPicksOut: List<SwPick>,
        prePayrollOverrideA: Long?,
        prePayrollOverrideB: Long?,
        nowMs: Long,
    ): TradeEvalResult {
        val preA = prePayrollOverrideA ?: left.basePayroll
        val preB = prePayrollOverrideB ?: right.basePayroll
        val outA = leftPlayers.filter { it.id in leftSel }.sumOf { it.salary.coerceAtLeast(0L) }
        val outB = rightPlayers.filter { it.id in rightSel }.sumOf { it.salary.coerceAtLeast(0L) }
        val inA = outB
        val inB = outA
        val netA = inA - outA
        val netB = inB - outB
        val postA = preA - outA + inA
        val postB = preB - outB + inB
        val capA = if (left.capLine > 0L) left.capLine else SALARY_CAP
        val capB = if (right.capLine > 0L) right.capLine else SALARY_CAP
        val a1A = if (left.firstApron > 0L) left.firstApron else APRON1_LINE
        val a1B = if (right.firstApron > 0L) right.firstApron else APRON1_LINE
        val a2A = if (left.secondApron > 0L) left.secondApron else APRON2_LINE
        val a2B = if (right.secondApron > 0L) right.secondApron else APRON2_LINE
        val mA = evaluateMatch(preA, outA, inA, left.hardCapLevel, capA, a1A, a2A)
        val mB = evaluateMatch(preB, outB, inB, right.hardCapLevel, capB, a1B, a2B)
        val outSalA = leftPlayers.filter { it.id in leftSel }.map { it.salary }
        val outSalB = rightPlayers.filter { it.id in rightSel }.map { it.salary }
        val items = ArrayList<RuleItem>()
        items.add(RuleItem("match_a", "左队薪资匹配", "${mA.tierLabel}：送出 ${m(outA)}，上限 ${m(mA.maxIncoming)}，实接 ${m(inA)}" + if (!mA.passed) "（超 ${m(inA - mA.maxIncoming)}）" else "", if (mA.passed) 0 else 2))
        items.add(RuleItem("hard_a", "左队既有硬帽", "", 0))
        items.add(RuleItem("match_b", "右队薪资匹配", "${mB.tierLabel}：送出 ${m(outB)}，上限 ${m(mB.maxIncoming)}，实接 ${m(inB)}" + if (!mB.passed) "（超 ${m(inB - mB.maxIncoming)}）" else "", if (mB.passed) 0 else 2))
        items.add(RuleItem("hard_b", "右队既有硬帽", "", 0))

        val capLimitA = if (left.hardCapLevel == 1) a1A else a2A
        val capLimitB = if (right.hardCapLevel == 1) a1B else a2B
        items[1] = hardRule("hard_a", "左队既有硬帽", left.hardCapLevel, postA, capLimitA)
        items[3] = hardRule("hard_b", "右队既有硬帽", right.hardCapLevel, postB, capLimitB)

        val aggAOk = canMatchWithoutAggregation(outSalA, outSalB)
        val aggBOk = canMatchWithoutAggregation(outSalB, outSalA)
        val badA = postA >= a2A && !aggAOk
        val badB = postB >= a2B && !aggBOk
        val aggDetail = when {
            badA -> "左队交易后达二土区间，多份合同合并配对未满足一对一限制"
            badB -> "右队交易后达二土区间，多份合同合并配对未满足一对一限制"
            else -> "未触发二土禁聚合限制"
        }
        items.add(RuleItem("agg_2nd", "二土禁聚合", aggDetail, if (badA || badB) 2 else 0))

        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("Asia/Shanghai") }
        val todayStr = sdf.format(Date(nowMs))
        val windowLate = todayStr > DEADLINE_BJ
        val selPicks = leftPicksOut + rightPicksOut
        val yearsList = selPicks.filter { it.round == 1 && it.isOwnOrigin && !it.hasSwap }.map { it.year }.toSortedSet().toList()
        val stepienHit = yearsList.zipWithNext().any { (a, b) -> b - a == 1 }
        val winReason = buildList {
            if (windowLate) add("当前北京时间 $todayStr 已过交易截止日 $DEADLINE_BJ")
            if (stepienHit) add("选中的本队无互换首轮含连续年份（Stepien 连续首轮提示）")
        }
        val winDetail = if (winReason.isEmpty()) "交易窗口内且未触发连续首轮提示（截止日 $DEADLINE_BJ）" else winReason.joinToString("；")
        items.add(RuleItem("window_stepien", "交易窗口与 Stepien", winDetail, if (winReason.isNotEmpty()) 1 else 0))

        val postStdA = leftPlayers.size - leftSel.size + rightSel.size
        val postStdB = rightPlayers.size - rightSel.size + leftSel.size
        val rosterOk = postStdA in 14..15 && postStdB in 14..15
        val rosterDetail = if (rosterOk) {
            "左队标准合同 $postStdA 人 · 右队 $postStdB 人（均在 14–15 区间）"
        } else {
            "左队 $postStdA 人 / 右队 $postStdB 人：超出 15 人需裁减，低于 14 人需在规则期限内补员"
        }
        items.add(RuleItem("roster_size", "阵容人数（标准合同）", rosterDetail, if (rosterOk) 0 else 1))

        val condPicks = selPicks.filter { it.conditionTag == "归属待定" || it.conditionTag.startsWith("前") || it.conditionTag == "含互换" }
        val condDetail = if (condPicks.isEmpty()) "本笔选中选秀权均为常规直持签或纯条件清晰签" else {
            condPicks.joinToString("、") { "${it.year} ${if (it.round == 1) "首轮" else "次轮"}(${it.conditionTag})" }.take(60) + " 含条件/归属/互换条款"
        }
        items.add(RuleItem("pick_cond", "选秀权条件提示", condDetail, if (condPicks.isEmpty()) 0 else 1))

        val shortList = ArrayList<String>()
        if (!mA.passed) shortList.add(matchFailLabel(mA.tierLabel) + " " + m(inA - mA.maxIncoming))
        if (left.hardCapLevel > 0 && postA > (if (left.hardCapLevel == 1) a1A else a2A)) {
            val diffA = postA - (if (left.hardCapLevel == 1) a1A else a2A)
            shortList.add((if (left.hardCapLevel == 1) "超一土硬帽线 " else "超二土硬帽线 ") + m(diffA))
        }
        if (!mB.passed) shortList.add(matchFailLabel(mB.tierLabel) + " " + m(inB - mB.maxIncoming))
        if (right.hardCapLevel > 0 && postB > (if (right.hardCapLevel == 1) a1B else a2B)) {
            val diffB = postB - (if (right.hardCapLevel == 1) a1B else a2B)
            shortList.add((if (right.hardCapLevel == 1) "超一土硬帽线 " else "超二土硬帽线 ") + m(diffB))
        }
        if (badA || badB) shortList.add("二土禁聚合规则未满足")

        return TradeEvalResult(
            items = items,
            badCount = items.count { it.level == 2 },
            warnCount = items.count { it.level == 1 },
            netA = netA,
            netB = netB,
            postA = postA,
            postB = postB,
            failReasonsForPoster = shortList.take(3),
        )
    }

    private fun matchFailLabel(tierLabel: String): String {
        if (tierLabel.contains("二土")) return "超二土匹配上限"
        if (tierLabel.contains("一土")) return "超一土匹配上限"
        return "超薪资匹配上限"
    }

    private fun hardRule(key: String, title: String, hardLevel: Int, post: Long, limit: Long): RuleItem {
        if (hardLevel == 0) return RuleItem(key, title, "未处于既有硬帽状态", 0)
        return if (post <= limit) {
            RuleItem(key, title, "交易后 ${m(post)} 低于硬帽 ${m(limit)}（余量 ${m(limit - post)}）", 0)
        } else {
            RuleItem(key, title, "交易后 ${m(post)} 超硬帽 ${m(limit)}（超 ${m(post - limit)}）".replace("硬帽线", "硬帽线"), 2)
        }
    }
}
