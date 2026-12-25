package com.yiyu.app.data

object LocalTeamLogos {

    val localKeys: Set<String> = setOf(
        "epl:ARS", "epl:AVL", "epl:BHA", "epl:BOU", "epl:BRE", "epl:CHE",
        "epl:CRY", "epl:EVE", "epl:FUL", "epl:IPS", "epl:LEE", "epl:LIV",
        "epl:MCI", "epl:MUN", "epl:NEW", "epl:NFO", "epl:SUN", "epl:TOT",
        "nba:ATL", "nba:BKN", "nba:BOS", "nba:CHA", "nba:CHI", "nba:CLE",
        "nba:DAL", "nba:DEN", "nba:DET", "nba:GSW", "nba:HOU", "nba:IND",
        "nba:LAC", "nba:LAL", "nba:MEM", "nba:MIA", "nba:MIL", "nba:MIN",
        "nba:NOP", "nba:NYK", "nba:OKC", "nba:ORL", "nba:PHI", "nba:PHX",
        "nba:POR", "nba:SAC", "nba:SAS", "nba:TOR", "nba:UTA", "nba:WAS",
    )

    private val nbaSlugToKey: Map<String, String> = mapOf(
        "atl" to "nba:ATL", "bkn" to "nba:BKN", "bos" to "nba:BOS", "cha" to "nba:CHA",
        "chi" to "nba:CHI", "cle" to "nba:CLE", "dal" to "nba:DAL", "den" to "nba:DEN",
        "det" to "nba:DET", "gs" to "nba:GSW", "gsw" to "nba:GSW", "hou" to "nba:HOU",
        "ind" to "nba:IND", "lac" to "nba:LAC", "lal" to "nba:LAL", "mem" to "nba:MEM",
        "mia" to "nba:MIA", "mil" to "nba:MIL", "min" to "nba:MIN", "no" to "nba:NOP",
        "nop" to "nba:NOP", "ny" to "nba:NYK", "nyk" to "nba:NYK", "okc" to "nba:OKC",
        "orl" to "nba:ORL", "phi" to "nba:PHI", "phx" to "nba:PHX", "por" to "nba:POR",
        "sa" to "nba:SAS", "sac" to "nba:SAC", "sas" to "nba:SAS", "tor" to "nba:TOR",
        "uta" to "nba:UTA", "utah" to "nba:UTA", "was" to "nba:WAS", "wsh" to "nba:WAS",
    )

    private val soccerIdToKey: Map<String, String> = mapOf(
        "331" to "epl:BHA", "337" to "epl:BRE", "349" to "epl:BOU", "357" to "epl:LEE",
        "359" to "epl:ARS", "360" to "epl:MUN", "361" to "epl:NEW", "362" to "epl:AVL",
        "363" to "epl:CHE", "364" to "epl:LIV", "366" to "epl:SUN", "367" to "epl:TOT",
        "368" to "epl:EVE", "370" to "epl:FUL", "373" to "epl:IPS", "382" to "epl:MCI",
        "384" to "epl:CRY", "393" to "epl:NFO",
    )

    private val nbaLogoRegex = Regex("""teamlogos/nba/[^/?]+/([a-z0-9]+)\.png""", RegexOption.IGNORE_CASE)
    private val soccerLogoRegex = Regex("""teamlogos/soccer/[^/?]+/(\d+)\.png""", RegexOption.IGNORE_CASE)

    fun localKeyFor(logoUrl: String?, teamName: String?): String? {
        val url = logoUrl.orEmpty()
        if (url.isNotBlank()) {
            val nm = nbaLogoRegex.find(url)
            if (nm != null) {
                val k = nbaSlugToKey[nm.groupValues[1].lowercase()]
                if (k != null) return k
            }
            val sm = soccerLogoRegex.find(url)
            if (sm != null) {
                val k = soccerIdToKey[sm.groupValues[1]]
                if (k != null) return k
            }
        }
        val direct = TeamDirectory.keyFor(teamName)
        if (direct != null && direct in localKeys) return direct
        if (!teamName.isNullOrBlank()) {
            if (url.contains("/nba/")) {
                val k = TeamDirectory.keyForInLeague("basketball/nba", teamName)
                if (k != null && k in localKeys) return k
            }
            val kNba = TeamDirectory.keyForInLeague("basketball/nba", teamName)
            if (kNba != null && kNba in localKeys && !url.contains("soccer")) return kNba
            val kEpl = TeamDirectory.keyForInLeague("soccer/eng.1", teamName)
            if (kEpl != null && kEpl in localKeys) return kEpl
        }
        return null
    }
}
