package com.yiyu.app.data

import java.util.Locale

object TeamDirectory {

    private class Entry(
        val key: String,
        val cn: List<String>,
        val en: List<String>,
        val abbr: String,
        val color1: String,
        val color2: String,
    )

    private val entries = listOf(
        Entry("nba:ATL", listOf("老鹰", "亚特兰大老鹰"), listOf("Atlanta Hawks", "Hawks"), "ATL", "#E03A3E", "#C1D32F"),
        Entry("nba:BOS", listOf("凯尔特人", "波士顿凯尔特人", "绿军"), listOf("Boston Celtics", "Celtics"), "BOS", "#007A33", "#BA9653"),
        Entry("nba:BKN", listOf("篮网", "布鲁克林篮网"), listOf("Brooklyn Nets", "Nets"), "BKN", "#111111", "#555555"),
        Entry("nba:CHA", listOf("黄蜂", "夏洛特黄蜂"), listOf("Charlotte Hornets", "Hornets"), "CHA", "#1D1160", "#00788C"),
        Entry("nba:CHI", listOf("公牛", "芝加哥公牛"), listOf("Chicago Bulls", "Bulls"), "CHI", "#CE1141", "#000000"),
        Entry("nba:CLE", listOf("骑士", "克利夫兰骑士"), listOf("Cleveland Cavaliers", "Cavaliers"), "CLE", "#860038", "#FDBB30"),
        Entry("nba:DAL", listOf("独行侠", "达拉斯独行侠", "小牛"), listOf("Dallas Mavericks", "Mavericks"), "DAL", "#00538C", "#002B5E"),
        Entry("nba:DEN", listOf("掘金", "丹佛掘金"), listOf("Denver Nuggets", "Nuggets"), "DEN", "#0E2240", "#FEC524"),
        Entry("nba:DET", listOf("活塞", "底特律活塞"), listOf("Detroit Pistons", "Pistons"), "DET", "#C8102E", "#1D42BA"),
        Entry("nba:GSW", listOf("勇士", "金州勇士"), listOf("Golden State Warriors", "Warriors"), "GSW", "#1D428A", "#FFC72C"),
        Entry("nba:HOU", listOf("火箭", "休斯顿火箭"), listOf("Houston Rockets", "Rockets"), "HOU", "#CE1141", "#000000"),
        Entry("nba:IND", listOf("步行者", "印第安纳步行者"), listOf("Indiana Pacers", "Pacers"), "IND", "#002D62", "#FDBB30"),
        Entry("nba:LAC", listOf("快船", "洛杉矶快船"), listOf("LA Clippers", "Los Angeles Clippers", "Clippers"), "LAC", "#C8102E", "#1D42BA"),
        Entry("nba:LAL", listOf("湖人", "洛杉矶湖人"), listOf("Los Angeles Lakers", "Lakers"), "LAL", "#552583", "#FDBB30"),
        Entry("nba:MEM", listOf("灰熊", "孟菲斯灰熊"), listOf("Memphis Grizzlies", "Grizzlies"), "MEM", "#5D76A9", "#12173F"),
        Entry("nba:MIA", listOf("热火", "迈阿密热火"), listOf("Miami Heat", "Heat"), "MIA", "#98002E", "#F9A01B"),
        Entry("nba:MIL", listOf("雄鹿", "密尔沃基雄鹿"), listOf("Milwaukee Bucks", "Bucks"), "MIL", "#00471B", "#EEE1C6"),
        Entry("nba:MIN", listOf("森林狼", "明尼苏达森林狼"), listOf("Minnesota Timberwolves", "Timberwolves"), "MIN", "#0C2340", "#236192"),
        Entry("nba:NOP", listOf("鹈鹕", "新奥尔良鹈鹕"), listOf("New Orleans Pelicans", "Pelicans"), "NOP", "#0C2340", "#C8102E"),
        Entry("nba:NYK", listOf("尼克斯", "纽约尼克斯"), listOf("New York Knicks", "Knicks"), "NYK", "#006BB6", "#F58426"),
        Entry("nba:OKC", listOf("雷霆", "俄克拉荷马雷霆"), listOf("Oklahoma City Thunder", "Thunder"), "OKC", "#007AC1", "#EF3B24"),
        Entry("nba:ORL", listOf("魔术", "奥兰多魔术"), listOf("Orlando Magic", "Magic"), "ORL", "#0077C0", "#C4CED4"),
        Entry("nba:PHI", listOf("76人", "费城76人", "费城"), listOf("Philadelphia 76ers", "76ers"), "PHI", "#006BB6", "#ED174C"),
        Entry("nba:PHX", listOf("太阳", "菲尼克斯太阳"), listOf("Phoenix Suns", "Suns"), "PHX", "#1D1160", "#E56020"),
        Entry("nba:POR", listOf("开拓者", "波特兰开拓者"), listOf("Portland Trail Blazers", "Trail Blazers", "Blazers"), "POR", "#E03A3E", "#000000"),
        Entry("nba:SAC", listOf("国王", "萨克拉门托国王"), listOf("Sacramento Kings", "Kings"), "SAC", "#5A2D81", "#63727A"),
        Entry("nba:SAS", listOf("马刺", "圣安东尼奥马刺"), listOf("San Antonio Spurs", "Spurs"), "SAS", "#C4CED4", "#000000"),
        Entry("nba:TOR", listOf("猛龙", "多伦多猛龙"), listOf("Toronto Raptors", "Raptors"), "TOR", "#CE1141", "#000000"),
        Entry("nba:UTA", listOf("爵士", "犹他爵士"), listOf("Utah Jazz", "Jazz"), "UTA", "#002B5C", "#00471B"),
        Entry("nba:WAS", listOf("奇才", "华盛顿奇才"), listOf("Washington Wizards", "Wizards"), "WAS", "#002B5C", "#E31837"),

        Entry("epl:AVL", listOf("阿斯顿维拉", "维拉"), listOf("Aston Villa"), "AVL", "#670E36", "#95B8D1"),
        Entry("epl:LEE", listOf("利兹联", "利兹"), listOf("Leeds United", "Leeds"), "LEE", "#1D428A", "#FFCD00"),
        Entry("epl:LIV", listOf("利物浦"), listOf("Liverpool"), "LIV", "#C8102E", "#00B2A9"),
        Entry("epl:TOT", listOf("托特纳姆热刺", "热刺"), listOf("Tottenham Hotspur", "Spurs"), "TOT", "#132257", "#FFFFFF"),
        Entry("epl:BHA", listOf("布莱顿"), listOf("Brighton & Hove Albion", "Brighton"), "BHA", "#0057B8", "#FFFFFF"),
        Entry("epl:IPS", listOf("伊普斯维奇"), listOf("Ipswich Town"), "IPS", "#0055A4", "#D71920"),
        Entry("epl:SUN", listOf("桑德兰"), listOf("Sunderland"), "SUN", "#EB172B", "#FFFFFF"),
        Entry("epl:CRY", listOf("水晶宫"), listOf("Crystal Palace"), "CRY", "#1B458F", "#C4122E"),
        Entry("epl:NFO", listOf("诺丁汉森林"), listOf("Nottingham Forest"), "NFO", "#DD0000", "#FFFFFF"),
        Entry("epl:EVE", listOf("埃弗顿"), listOf("Everton"), "EVE", "#003399", "#FFFFFF"),
        Entry("epl:ARS", listOf("阿森纳"), listOf("Arsenal"), "ARS", "#EF0107", "#9C824A"),
        Entry("epl:MUN", listOf("曼联", "曼彻斯特联"), listOf("Manchester United"), "MUN", "#DA291C", "#FBE122"),
        Entry("epl:CHE", listOf("切尔西"), listOf("Chelsea"), "CHE", "#034694", "#FFFFFF"),
        Entry("epl:MCI", listOf("曼城", "曼彻斯特城"), listOf("Manchester City"), "MCI", "#6CABDD", "#1C2C5B"),
        Entry("epl:NEW", listOf("纽卡斯尔联", "纽卡斯尔", "纽卡"), listOf("Newcastle United", "Newcastle"), "NEW", "#241F20", "#FFFFFF"),
        Entry("epl:WHU", listOf("西汉姆联", "西汉姆"), listOf("West Ham United", "West Ham"), "WHU", "#7A263A", "#1BB1E7"),
        Entry("epl:FUL", listOf("富勒姆"), listOf("Fulham"), "FUL", "#000000", "#CC0000"),
        Entry("epl:BOU", listOf("伯恩茅斯"), listOf("AFC Bournemouth", "Bournemouth"), "BOU", "#DA291C", "#000000"),
        Entry("epl:BRE", listOf("布伦特福德"), listOf("Brentford"), "BRE", "#E30613", "#FFFFFF"),
        Entry("epl:WOL", listOf("狼队", "伍尔弗汉普顿"), listOf("Wolverhampton Wanderers", "Wolves"), "WOL", "#FDB913", "#231F20"),
        Entry("epl:BUR", listOf("伯恩利"), listOf("Burnley"), "BUR", "#6C1D45", "#99D6EA"),
    )

    private fun norm(s: String): String =
        s.trim().lowercase(Locale.ROOT).replace(Regex("[^\\p{L}\\p{N}]"), "")

    private val aliasMap: Map<String, Entry> by lazy {
        val m = HashMap<String, Entry>()
        for (e in entries) {
            for (a in e.cn + e.en) m[norm(a)] = e
        }
        m
    }

    private val byKey: Map<String, Entry> = entries.associateBy { it.key }

    fun keyFor(name: String?): String? {
        if (name.isNullOrBlank()) return null
        return aliasMap[norm(name)]?.key
    }

    fun teamKeyFromEspn(leaguePath: String, displayName: String?, shortName: String?, location: String?, name: String?): String? {
        val prefix = when (leaguePath) {
            "basketball/nba" -> "nba:"
            "soccer/eng.1" -> "epl:"
            else -> null
        }
        val candidates = listOfNotNull(
            displayName,
            if (!location.isNullOrBlank() && !name.isNullOrBlank()) "$location $name" else null,
            shortName,
            name,
        )
        if (prefix != null) {
            for (c in candidates) {
                val k = aliasMap[norm(c)]?.key
                if (k != null && k.startsWith(prefix)) return k
            }
        }
        for (c in candidates) {
            val k = keyFor(c)
            if (k != null) return k
        }
        return null
    }

    fun abbrFor(teamName: String?): String {
        val e = entries.firstOrNull { it.key == keyFor(teamName) }
        if (e != null) return e.abbr
        val clean = teamName.orEmpty().trim()
        return if (clean.isNotEmpty()) clean.take(2).uppercase(Locale.ROOT) else "JR"
    }

    fun colorsFor(teamName: String?): Pair<String, String> {
        val e = entries.firstOrNull { it.key == keyFor(teamName) }
        return if (e != null) e.color1 to e.color2 else "#F04444" to "#3898FF"
    }

    private val extraCnByEn = mapOf(
        "hullcity" to "赫尔城",
        "coventrycity" to "考文垂",
    )

    fun cnNameForKey(key: String?): String? = key?.let { byKey[it]?.cn?.firstOrNull() }

    fun cnNameForEnglish(name: String?): String? {
        if (name.isNullOrBlank()) return null
        keyFor(name)?.let { k -> cnNameForKey(k)?.let { return it } }
        return extraCnByEn[norm(name)]
    }
}
