package com.yiyu.app.data

object NbaTeamHistoryFacts {

    data class RetiredJersey(
        val number: Int,
        val playerCn: String,
        val year: Int = 0,
    )

    data class TeamHistoryFact(
        val championships: List<Int> = emptyList(),
        val cupYears: List<Int> = emptyList(),
        val retiredJerseys: List<RetiredJersey> = emptyList(),
        val bestSeason: String = "",
        val bestSeasonSub: String = "",
        val longestStreak: String = "",
        val longestStreakSub: String = "",
        val scorerKing: String = "",
        val scorerKingSub: String = "",
        val reboundKing: String = "",
        val reboundKingSub: String = "",
        val assistKing: String = "",
        val assistKingSub: String = "",
        val blockKing: String = "",
        val blockKingSub: String = "",
        val finalsCount: Int = -1,
        val finalsRecord: String = "",
        val playoffNote: String = "",
    ) {
        fun sortedRetiredJerseys(): List<RetiredJersey> =
            retiredJerseys.sortedWith(compareByDescending<RetiredJersey> { it.year }.thenBy { it.number })
    }

    val LAKERS_FACT: TeamHistoryFact = TeamHistoryFact(
        championships = listOf(2020, 2010, 2009, 2002, 2001, 2000, 1988, 1987, 1985, 1982, 1980, 1972, 1954, 1953, 1952, 1950, 1949),
        cupYears = listOf(2023),
        retiredJerseys = listOf(
            RetiredJersey(99, "乔治·迈肯", 2022),
            RetiredJersey(13, "威尔特·张伯伦", 1983),
            RetiredJersey(22, "埃尔金·贝勒", 1983),
            RetiredJersey(25, "盖尔·古德里奇", 1996),
            RetiredJersey(32, "魔术师·约翰逊", 1992),
            RetiredJersey(33, "卡里姆·贾巴尔", 1989),
            RetiredJersey(34, "沙奎尔·奥尼尔", 2013),
            RetiredJersey(42, "詹姆斯·沃西", 1997),
            RetiredJersey(44, "杰里·韦斯特", 1983),
            RetiredJersey(52, "贾马尔·威尔克斯", 2012),
            RetiredJersey(16, "保罗·加索尔", 2023),
            RetiredJersey(8, "科比·布莱恩特", 2017),
            RetiredJersey(24, "科比·布莱恩特", 2017),
        ),
        bestSeason = "69胜13负",
        bestSeasonSub = "1971-72 赛季",
        longestStreak = "33 连胜",
        longestStreakSub = "1971-72 创造",
        scorerKing = "科比",
        scorerKingSub = "33,643 分",
        reboundKing = "贝勒",
        reboundKingSub = "11,463 个",
        assistKing = "魔术师",
        assistKingSub = "10,141 次",
        blockKing = "贾巴尔",
        blockKingSub = "2,694 次",
        finalsCount = 32,
        finalsRecord = "17胜15负",
    )

    val FACTS_BY_ESPN_ID: Map<String, TeamHistoryFact> = mapOf(
        "13" to LAKERS_FACT,
        "2" to TeamHistoryFact(championships = listOf(2024, 2008, 1986, 1984, 1981, 1976, 1974, 1969, 1968, 1966, 1965, 1964, 1963, 1962, 1961, 1960, 1959, 1957)),
        "9" to TeamHistoryFact(championships = listOf(2022, 2018, 2017, 2015, 1975, 1956, 1947)),
        "4" to TeamHistoryFact(championships = listOf(1998, 1997, 1996, 1993, 1992, 1991)),
        "24" to TeamHistoryFact(championships = listOf(2014, 2007, 2005, 2003, 1999)),
        "14" to TeamHistoryFact(championships = listOf(2013, 2012, 2006)),
        "8" to TeamHistoryFact(championships = listOf(2004, 1990, 1989)),
        "20" to TeamHistoryFact(championships = listOf(1983, 1967, 1955)),
        "18" to TeamHistoryFact(championships = listOf(1973, 1970)),
        "10" to TeamHistoryFact(championships = listOf(1995, 1994)),
        "15" to TeamHistoryFact(championships = listOf(2021, 1971), cupYears = listOf(2024)),
        "7" to TeamHistoryFact(championships = listOf(2023)),
        "6" to TeamHistoryFact(championships = listOf(2011)),
        "5" to TeamHistoryFact(championships = listOf(2016)),
        "28" to TeamHistoryFact(championships = listOf(2019)),
        "22" to TeamHistoryFact(championships = listOf(1977)),
        "1" to TeamHistoryFact(championships = listOf(1958)),
        "23" to TeamHistoryFact(championships = listOf(1951)),
        "27" to TeamHistoryFact(championships = listOf(1978)),
        "11" to TeamHistoryFact(),
        "21" to TeamHistoryFact(),
        "26" to TeamHistoryFact(),
        "19" to TeamHistoryFact(),
        "17" to TeamHistoryFact(),
        "16" to TeamHistoryFact(),
        "29" to TeamHistoryFact(),
        "12" to TeamHistoryFact(),
        "3" to TeamHistoryFact(),
        "30" to TeamHistoryFact(),
        "25" to TeamHistoryFact(),
    )

    fun factFor(espnTeamId: String): TeamHistoryFact = FACTS_BY_ESPN_ID[espnTeamId.trim()] ?: TeamHistoryFact()

    fun regularSeasonMetrics(f: TeamHistoryFact): List<Triple<String, String, String>> = listOf(
        Triple("最佳单季战绩", f.bestSeason.ifBlank { "—" }, f.bestSeasonSub),
        Triple("最长连胜", f.longestStreak.ifBlank { "—" }, f.longestStreakSub),
        Triple("队史得分王", f.scorerKing.ifBlank { "—" }, f.scorerKingSub),
        Triple("队史篮板王", f.reboundKing.ifBlank { "—" }, f.reboundKingSub),
        Triple("队史助攻王", f.assistKing.ifBlank { "—" }, f.assistKingSub),
        Triple("队史盖帽王", f.blockKing.ifBlank { "—" }, f.blockKingSub),
    )

    fun playoffMetrics(f: TeamHistoryFact): List<Triple<String, String, String>> = listOf(
        Triple("总冠军次数", "${f.championships.size} 次", ""),
        Triple("总决赛次数", if (f.finalsCount >= 0) "${f.finalsCount} 次" else "—", ""),
        Triple("总决赛战绩", f.finalsRecord.ifBlank { "—" }, ""),
        Triple("最近夺冠", f.championships.maxOrNull()?.let { "$it 年" } ?: "—", ""),
        Triple("NBA 杯冠军", "${f.cupYears.size} 次", f.cupYears.joinToString("、")),
        Triple("季后赛说明", f.playoffNote.ifBlank { "—" }, ""),
    )
}
