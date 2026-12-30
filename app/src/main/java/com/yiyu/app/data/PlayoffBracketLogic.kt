package com.yiyu.app.data

data class BracketSlot(
    val seed: Int,
    val key: String,
    val espnTeamId: String,
    val nameCn: String,
    val logoUrl: String?,
    val isTbd: Boolean,
)

data class MatchPair(val label: String, val left: BracketSlot, val right: BracketSlot)

data class ConferenceBracket(
    val title: String,
    val includePlayIn: Boolean,
    val playInPairs: List<MatchPair>,
    val firstRoundPairs: List<MatchPair>,
)

object PlayoffBracketLogic {
    fun rowKeyOf(r: LeagueStandingRow): String = r.teamKey?.takeIf { it.isNotBlank() } ?: ("id:" + r.espnTeamId)

    private fun sortedGroupRows(rows: List<LeagueStandingRow>, isEast: Boolean): List<LeagueStandingRow> {
        val label = if (isEast) "东部" else "西部"
        return rows.filter { it.groupLabel == label }
            .sortedWith(compareBy({ it.rank }, { -(it.wins - it.losses) }, { it.nameCn }))
    }

    private fun slotOfRow(seed: Int, r: LeagueStandingRow): BracketSlot = BracketSlot(
        seed = seed,
        key = rowKeyOf(r),
        espnTeamId = r.espnTeamId,
        nameCn = r.nameCn,
        logoUrl = r.logoUrl,
        isTbd = false,
    )

    private fun tbdSlot(slotSeed: Int): BracketSlot = BracketSlot(
        seed = slotSeed,
        key = "",
        espnTeamId = "",
        nameCn = "待定",
        logoUrl = null,
        isTbd = true,
    )

    fun buildConferenceBracket(
        rows: List<LeagueStandingRow>,
        isEast: Boolean,
        includePlayIn: Boolean,
    ): ConferenceBracket? {
        val groupRows = sortedGroupRows(rows, isEast)
        if (groupRows.size < 10) return null
        val top10 = groupRows.take(10)
        fun rowAt(n: Int): LeagueStandingRow = top10[n - 1]

        val playInPairs = if (includePlayIn) {
            listOf(
                MatchPair("7 vs 8", slotOfRow(7, rowAt(7)), slotOfRow(8, rowAt(8))),
                MatchPair("9 vs 10", slotOfRow(9, rowAt(9)), slotOfRow(10, rowAt(10))),
            )
        } else {
            emptyList()
        }

        val firstRoundPairs = if (!includePlayIn) {
            listOf(
                MatchPair("1 vs 8", slotOfRow(1, rowAt(1)), slotOfRow(8, rowAt(8))),
                MatchPair("4 vs 5", slotOfRow(4, rowAt(4)), slotOfRow(5, rowAt(5))),
                MatchPair("3 vs 6", slotOfRow(3, rowAt(3)), slotOfRow(6, rowAt(6))),
                MatchPair("2 vs 7", slotOfRow(2, rowAt(2)), slotOfRow(7, rowAt(7))),
            )
        } else {
            listOf(
                MatchPair("1 vs 8", slotOfRow(1, rowAt(1)), tbdSlot(8)),
                MatchPair("4 vs 5", slotOfRow(4, rowAt(4)), slotOfRow(5, rowAt(5))),
                MatchPair("3 vs 6", slotOfRow(3, rowAt(3)), slotOfRow(6, rowAt(6))),
                MatchPair("2 vs 7", slotOfRow(2, rowAt(2)), tbdSlot(7)),
            )
        }

        return ConferenceBracket(
            title = if (isEast) "东部联盟" else "西部联盟",
            includePlayIn = includePlayIn,
            playInPairs = playInPairs,
            firstRoundPairs = firstRoundPairs,
        )
    }

    fun topOneSummary(rows: List<LeagueStandingRow>): String {
        val e1 = sortedGroupRows(rows, true).firstOrNull()
        val w1 = sortedGroupRows(rows, false).firstOrNull()
        if (e1 == null && w1 == null) return "附加赛 · 首轮对阵按当前排名推演"
        val eName = e1?.nameCn ?: "—"
        val wName = w1?.nameCn ?: "—"
        return "当前第 1：东 · $eName / 西 · $wName"
    }
}
