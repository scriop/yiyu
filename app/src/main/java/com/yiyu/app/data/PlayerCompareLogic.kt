package com.yiyu.app.data

data class CompareMetricRow(
    val label: String,
    val leftText: String,
    val rightText: String,
    val isPct: Boolean,
    val winner: Int,
    val leftFillPct: Float,
    val rightFillPct: Float,
)

private val COMPARE_METRIC_SPECS = listOf(
    Triple("avgPoints", "得分", false),
    Triple("avgRebounds", "篮板", false),
    Triple("avgAssists", "助攻", false),
    Triple("avgSteals", "抢断", false),
    Triple("avgBlocks", "盖帽", false),
    Triple("fieldGoalPct", "投篮命中率", true),
    Triple("threePointFieldGoalPct", "三分命中率", true),
    Triple("freeThrowPct", "罚球命中率", true),
)

fun buildPlayerCompareMetrics(a: NbaPlayerSeasonAverages?, b: NbaPlayerSeasonAverages?): List<CompareMetricRow> {
    return COMPARE_METRIC_SPECS.map { (key, label, isPct) ->
        val ra = a?.stats?.get(key)?.trim().orEmpty()
        val rb = b?.stats?.get(key)?.trim().orEmpty()
        val leftText = if (isPct) {
            if (ra.isNotEmpty() && ra != "—") ra.removeSuffix("%") + "%" else "—"
        } else {
            if (ra.isNotEmpty()) ra else "—"
        }
        val rightText = if (isPct) {
            if (rb.isNotEmpty() && rb != "—") rb.removeSuffix("%") + "%" else "—"
        } else {
            if (rb.isNotEmpty()) rb else "—"
        }
        val lv = if (ra.isEmpty() || ra == "—") null else ra.removeSuffix("%").trim().toDoubleOrNull()
        val rv = if (rb.isEmpty() || rb == "—") null else rb.removeSuffix("%").trim().toDoubleOrNull()
        if (lv == null || rv == null) {
            CompareMetricRow(label, leftText, rightText, isPct, 0, 0f, 0f)
        } else {
            val winner = when {
                lv > rv -> 1
                rv > lv -> 2
                else -> 0
            }
            val lFill: Float
            val rFill: Float
            if (isPct) {
                lFill = lv.coerceIn(0.0, 100.0).toFloat()
                rFill = rv.coerceIn(0.0, 100.0).toFloat()
            } else {
                val m = maxOf(lv, rv)
                lFill = if (m <= 0) 0f else (lv / m * 100.0).toFloat().coerceIn(0f, 100f)
                rFill = if (m <= 0) 0f else (rv / m * 100.0).toFloat().coerceIn(0f, 100f)
            }
            CompareMetricRow(label, leftText, rightText, isPct, winner, lFill, rFill)
        }
    }
}

fun compareBrandHexPair(teamACn: String, teamBCn: String, dark: Boolean): Pair<String, String> =
    TeamBrandColors.comparisonColors(teamACn, teamBCn, dark)

fun pickerHeadshotUrl(logoOrHeadUrl: String?, athleteId: String): String {
    val u = logoOrHeadUrl?.trim().orEmpty()
    return when {
        u.isNotEmpty() && "headshot" in u -> u
        athleteId.isNotBlank() -> "https://a.espncdn.com/i/headshots/nba/players/full/${athleteId}.png"
        else -> ""
    }
}

fun compareSalaryText(contracts: List<PlayerTeamExtraLogic.PlayerContractItem>, year: Int): String {
    val item = contracts.firstOrNull { it.year == year && it.salary > 0L } ?: return "—"
    return "$${PlayerTeamExtraLogic.formatM(item.salary)}M"
}

fun remainingYearsText(contracts: List<PlayerTeamExtraLogic.PlayerContractItem>, year: Int): String {
    val n = contracts.firstOrNull { it.year == year }?.yearsRemaining ?: return "—"
    return if (n > 0) "剩余 $n 年" else "—"
}

private fun compareHexToArgbLong(hex: String): Long =
    (hex.trim().removePrefix("#").toLongOrNull(16) ?: 0L) or 0xFF000000L

fun comparePosterMetricStyle(
    winner: Int,
    brandAHex: String,
    brandBHex: String,
    neutralHex: String,
    mutedHex: String,
): Pair<Long, Long> {
    val a = compareHexToArgbLong(brandAHex)
    val b = compareHexToArgbLong(brandBHex)
    val neutral = compareHexToArgbLong(neutralHex)
    val muted = compareHexToArgbLong(mutedHex)
    return when (winner) {
        1 -> Pair(a, muted)
        2 -> Pair(muted, b)
        else -> Pair(neutral, neutral)
    }
}
