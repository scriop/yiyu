package com.yiyu.app.data

data class TradeSimDelta(
    val sentA: Long,
    val sentB: Long,
    val netA: Long,
    val netB: Long,
    val unknownA: Int,
    val unknownB: Int,
)

object TradeSimLogic {

    fun sideSentSummary(entries: List<PlayerTeamExtraLogic.RosterSalaryEntry>, selectedIds: Set<String>): Pair<Long, Int> {
        val chosen = entries.filter { it.athleteId in selectedIds }
        val sum = chosen.sumOf { e -> e.salary?.takeIf { it > 0L } ?: 0L }
        val unknown = chosen.count { e -> e.salary == null || e.salary <= 0L }
        return sum to unknown
    }

    fun sideSentSummaryFromMap(salaryById: Map<String, Long?>, selectedIds: Set<String>): Pair<Long, Int> {
        var sum = 0L
        var unknown = 0
        for (id in selectedIds) {
            val s = salaryById[id]
            if (s != null && s > 0L) sum += s else unknown++
        }
        return sum to unknown
    }

    fun computeDeltaFromMaps(salaryA: Map<String, Long?>, selA: Set<String>, salaryB: Map<String, Long?>, selB: Set<String>): TradeSimDelta {
        val (sumA, unkA) = sideSentSummaryFromMap(salaryA, selA)
        val (sumB, unkB) = sideSentSummaryFromMap(salaryB, selB)
        return TradeSimDelta(sentA = sumA, sentB = sumB, netA = sumB - sumA, netB = sumA - sumB, unknownA = unkA, unknownB = unkB)
    }

    fun computeDelta(
        entriesA: List<PlayerTeamExtraLogic.RosterSalaryEntry>,
        selA: Set<String>,
        entriesB: List<PlayerTeamExtraLogic.RosterSalaryEntry>,
        selB: Set<String>,
    ): TradeSimDelta {
        val (sumA, unkA) = sideSentSummary(entriesA, selA)
        val (sumB, unkB) = sideSentSummary(entriesB, selB)
        return TradeSimDelta(sentA = sumA, sentB = sumB, netA = sumB - sumA, netB = sumA - sumB, unknownA = unkA, unknownB = unkB)
    }

    fun signedMoneyM(delta: Long): String {
        val sign = if (delta >= 0L) "+" else "-"
        val mag = if (delta < 0L) -delta else delta
        return sign + "$" + PlayerTeamExtraLogic.formatM(mag) + "M"
    }

    fun draftLabel(option: Int): String = when (option) {
        1 -> "附加 1 个未来首轮签"
        2 -> "附加 1 个未来次轮签"
        else -> "无"
    }
}
