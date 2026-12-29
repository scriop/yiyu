package com.yiyu.app.poster

import com.yiyu.app.data.NbaTeamHistoryFacts

fun buildHeritageSumCells(fact: NbaTeamHistoryFacts.TeamHistoryFact): List<Pair<String, String>> {
    val out = ArrayList<Pair<String, String>>(3)
    if (fact.championships.isNotEmpty()) out.add("总冠军次数" to "${fact.championships.size}")
    if (fact.finalsCount >= 0) out.add("总决赛次数" to "${fact.finalsCount}")
    if (fact.cupYears.isNotEmpty()) out.add("NBA 杯冠军" to "${fact.cupYears.size}")
    return out
}

fun heritageHeights(sumCount: Int, yearCount: Int, retiredCount: Int): List<Int> = buildList {
    if (sumCount > 0) add(196)
    if (yearCount > 0) add((yearCount + 4) / 5 * 68 + 104)
    if (retiredCount > 0) add((retiredCount + 3) / 4 * 112 + 90)
}
