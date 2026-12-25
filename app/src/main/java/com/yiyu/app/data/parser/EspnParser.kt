package com.yiyu.app.data.parser

import com.yiyu.app.data.GameInfoExtra
import com.yiyu.app.data.GameLeaderItem
import com.yiyu.app.data.InjuryItem
import com.yiyu.app.data.SeasonLeaderItem
import com.yiyu.app.data.SeasonSeriesGame
import com.yiyu.app.data.TeamInjuries
import com.yiyu.app.data.TeamLeaders
import com.yiyu.app.data.TeamRecentGame
import com.yiyu.app.data.TeamSeasonLeaders
import com.yiyu.app.data.TeamSeasonProfileStats
import com.yiyu.app.data.TeamStatItem
import com.yiyu.app.data.NbaPlayerProfile
import com.yiyu.app.data.NbaPlayerSeasonAverages
import com.yiyu.app.data.NbaPlayerGameLogItem
import com.yiyu.app.data.NbaRosterPlayer
import com.yiyu.app.data.EspnMatchMapping
import java.util.Date

import com.yiyu.app.data.AthleteSeasonStat
import com.yiyu.app.data.EspnEvent
import com.yiyu.app.data.EspnTeamStanding
import com.yiyu.app.data.LeagueStandingRow
import com.yiyu.app.data.PlayEvent
import com.yiyu.app.data.PregameProb
import com.yiyu.app.data.TeamBoxPlayer
import com.yiyu.app.data.TeamBoxScore
import com.yiyu.app.data.TeamDirectory
import com.yiyu.app.data.WinProbPoint
import com.yiyu.app.data.WinProbSummary
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

object EspnParser {

    fun parseClockSeconds(display: String?): Double? {
        val s = display?.trim().orEmpty()
        if (s.isEmpty()) return null
        if (s.contains(":")) {
            val parts = s.split(":")
            if (parts.size != 2) return null
            val m = parts[0].toDoubleOrNull() ?: return null
            val sec = parts[1].toDoubleOrNull() ?: return null
            return m * 60.0 + sec
        }
        return s.toDoubleOrNull()
    }

    fun parseIsoTimeMs(iso: String?): Long {
        if (iso.isNullOrBlank()) return 0L
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mmXXX",
        )
        for (p in patterns) {
            try {
                val sdf = SimpleDateFormat(p, Locale.US)
                sdf.timeZone = TimeZone.getTimeZone("UTC")
                sdf.isLenient = false
                return sdf.parse(iso)!!.time
            } catch (_: Exception) {
            }
        }
        return 0L
    }

    private fun round1(v: Double): Double = (v * 10.0).roundToInt() / 10.0
    private fun round3(v: Double): Double = (v * 1000.0).roundToInt() / 1000.0

    private fun rawDouble(o: JSONObject?, key: String): Double? {
        if (o == null) return null
        val v = o.opt(key) ?: return null
        if (v == JSONObject.NULL) return null
        return v.toString().trim().toDoubleOrNull()
    }

    fun parseModelPrediction(predictor: JSONObject?): PregameProb? {
        predictor ?: return null
        val hp = rawDouble(predictor.optObj("homeTeam"), "gameProjection") ?: return null
        val ap = rawDouble(predictor.optObj("awayTeam"), "gameProjection") ?: return null
        if (hp <= 0.0 || ap <= 0.0 || hp.isNaN() || ap.isNaN()) return null
        val sum = hp + ap
        if (sum <= 0.0) return null
        val home1 = round1(hp / sum * 100.0)
        val away1 = round1(100.0 - home1)
        return PregameProb(homePct = home1, awayPct = away1)
    }

    private fun linescoresOf(comp: JSONObject?): List<Int> {
        val arr = comp?.optArr("linescores") ?: return emptyList()
        val out = ArrayList<Int>()
        for (i in 0 until arr.length()) {
            val item = arr.opt(i) ?: continue
            val v: String? = when (item) {
                is JSONObject -> item.optTextOrNull("displayValue") ?: item.opt("value")?.toString()
                else -> item.toString()
            }
            v?.trim()?.toDoubleOrNull()?.toInt()?.let { out.add(it) }
        }
        return out
    }

    private fun teamKeyOf(leaguePath: String, comp: JSONObject?): String? {
        val t = comp?.optObj("team")
        return TeamDirectory.teamKeyFromEspn(
            leaguePath = leaguePath,
            displayName = t?.optTextOrNull("displayName"),
            shortName = t?.optTextOrNull("shortDisplayName"),
            location = t?.optTextOrNull("location"),
            name = t?.optTextOrNull("name"),
        )
    }

    private fun compBySide(arr: JSONArray?, side: String): JSONObject? {
        if (arr == null) return null
        for (i in 0 until arr.length()) {
            val c = arr.objAt(i) ?: continue
            if (c.optText("homeAway") == side) return c
        }
        return null
    }

    private fun overallRecordSummary(comp: JSONObject): String? {
        val arr = comp.optArr("records") ?: return null
        for (i in 0 until arr.length()) {
            val o = arr.objAt(i) ?: continue
            val n = o.optText("name")
            val t = o.optText("type")
            if (n.equals("overall", ignoreCase = true) || t.equals("total", ignoreCase = true)) {
                return o.optTextOrNull("summary")
            }
        }
        return null
    }

    private fun intFieldLoose(obj: JSONObject?, key: String): Int? {
        obj ?: return null
        val v = obj.opt(key) ?: return null
        if (v == JSONObject.NULL) return null
        return v.toString().trim().toDoubleOrNull()?.toInt()
    }

    fun parseStandings(json: String): Map<String, EspnTeamStanding> {
        val out = LinkedHashMap<String, EspnTeamStanding>()
        for (r in parseLeagueStandings(json, "basketball/nba")) {
            val tk = r.teamKey ?: continue
            if (!out.containsKey(tk)) {
                out[tk] = EspnTeamStanding(
                    teamKey = tk,
                    conferenceLabel = r.groupLabel,
                    rank = r.rank,
                    wins = r.wins,
                    losses = r.losses,
                    winPct = r.winPct,
                    gamesBack = r.gamesBack,
                    logoUrl = r.logoUrl,
                    abbr = r.abbr,
                )
            }
        }
        return out
    }

    fun parseLeagueStandings(json: String, leaguePath: String): List<LeagueStandingRow> {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyList()
        val children = root.optArr("children") ?: return emptyList()
        val isBasketball = leaguePath.startsWith("basketball/")
        val rows = ArrayList<LeagueStandingRow>()

        for (i in 0 until children.length()) {
            val ch = children.objAt(i) ?: continue
            val abbr = ch.optText("abbreviation")
            val cName = ch.optText("name")
            val confLabel = when {
                abbr.equals("East", ignoreCase = true) || cName.contains("Eastern", ignoreCase = true) -> "东部"
                abbr.equals("West", ignoreCase = true) || cName.contains("Western", ignoreCase = true) -> "西部"
                else -> ""
            }
            val entries = ch.optObj("standings")?.optArr("entries") ?: continue
            val groupRows = ArrayList<LeagueStandingRow>()
            for (j in 0 until entries.length()) {
                val e = entries.objAt(j) ?: continue
                val t = e.optObj("team") ?: continue
                val stats = e.optArr("stats") ?: continue
                var rank: Int? = null
                var seed: Int? = null
                var wins = 0
                var losses = 0
                var draws = 0
                var played = 0
                var winPctRaw: Double? = null
                var gamesBack: String? = null
                var points: Int? = null
                var goalDiff: Int? = null
                var streak: String? = null
                var lastTenRecord: String? = null
                var homeRecord: String? = null
                var awayRecord: String? = null
                var avgPointsForText: String? = null
                var avgPointsAgainstText: String? = null
                for (s in 0 until stats.length()) {
                    val st = stats.objAt(s) ?: continue
                    when (st.optText("name")) {
                        "playoffSeed" -> seed = intFieldLoose(st, "value") ?: intFieldLoose(st, "displayValue")
                        "rank" -> rank = intFieldLoose(st, "value") ?: intFieldLoose(st, "displayValue")
                        "wins" -> wins = intFieldLoose(st, "value") ?: intFieldLoose(st, "displayValue") ?: 0
                        "losses" -> losses = intFieldLoose(st, "value") ?: intFieldLoose(st, "displayValue") ?: 0
                        "ties" -> draws = intFieldLoose(st, "value") ?: intFieldLoose(st, "displayValue") ?: 0
                        "gamesPlayed" -> played = intFieldLoose(st, "value") ?: intFieldLoose(st, "displayValue") ?: 0
                        "points" -> points = intFieldLoose(st, "value") ?: intFieldLoose(st, "displayValue")
                        "pointDifferential" -> goalDiff = intFieldLoose(st, "value") ?: intFieldLoose(st, "displayValue")
                        "gamesBehind" -> {
                            val disp = st.optText("displayValue").trim()
                            gamesBack = if (disp.isNotEmpty() && !disp.equals("null", true)) disp else null
                        }
                        "winPercent" -> {
                            winPctRaw = rawDouble(st, "value") ?: run {
                                val d = st.optText("displayValue").trim().removeSuffix("%")
                                val n = d.toDoubleOrNull()
                                if (n != null && d.startsWith(".")) n * 100.0 else n
                            }
                        }
                        "streak" -> streak = st.optTextOrNull("displayValue")
                        "Last Ten Games" -> lastTenRecord = st.optTextOrNull("displayValue")?.trim()?.takeIf { it.isNotEmpty() && it != "null" }
                        "Home" -> homeRecord = st.optTextOrNull("displayValue")?.trim()?.takeIf { it.isNotEmpty() && it != "null" }
                        "Road" -> awayRecord = st.optTextOrNull("displayValue")?.trim()?.takeIf { it.isNotEmpty() && it != "null" }
                        "avgPointsFor" -> avgPointsForText = st.optTextOrNull("displayValue")?.trim()?.takeIf { it.isNotEmpty() && it != "null" }
                        "avgPointsAgainst" -> avgPointsAgainstText = st.optTextOrNull("displayValue")?.trim()?.takeIf { it.isNotEmpty() && it != "null" }
                    }
                }
                val finalRank = seed ?: rank ?: (j + 1)
                val winPct = when {
                    winPctRaw == null -> null
                    winPctRaw <= 1.0 -> round1(winPctRaw * 100.0)
                    else -> round1(winPctRaw)
                }
                val enShort = t.optTextOrNull("shortDisplayName") ?: t.optText("displayName")
                val enFull = t.optTextOrNull("displayName") ?: enShort
                val teamKey = TeamDirectory.teamKeyFromEspn(
                    leaguePath,
                    t.optTextOrNull("displayName"),
                    t.optTextOrNull("shortDisplayName"),
                    t.optTextOrNull("location"),
                    t.optTextOrNull("name"),
                )
                val cn = teamKey?.let { TeamDirectory.cnNameForKey(it) }
                    ?: TeamDirectory.cnNameForEnglish(enShort, leaguePath)
                    ?: TeamDirectory.cnNameForEnglish(enFull, leaguePath)
                    ?: (if (!isBasketball) TeamDirectory.soccerClubCnName(enFull) else null)
                    ?: enShort.ifBlank { enFull }
                val teamId = t.optText("id")
                val tAbbr = t.optText("abbreviation")
                val logo = pickLogoHref(t.optArr("logos")) ?: t.optTextOrNull("logo")?.let { HupuHtml.toHttps(it) }
                    ?: if (teamId.isNotEmpty()) {
                        if (isBasketball) "https://a.espncdn.com/i/teamlogos/basketball/500/${tAbbr.lowercase(Locale.ROOT)}.png"
                        else "https://a.espncdn.com/i/teamlogos/soccer/500/$teamId.png"
                    } else null

                groupRows.add(
                    LeagueStandingRow(
                        teamKey = teamKey,
                        espnTeamId = teamId,
                        nameCn = cn,
                        nameEn = enShort,
                        abbr = tAbbr,
                        logoUrl = logo,
                        groupLabel = confLabel,
                        rank = finalRank,
                        wins = wins,
                        losses = losses,
                        draws = draws,
                        played = if (played > 0) played else wins + losses + draws,
                        winPct = winPct,
                        gamesBack = gamesBack,
                        points = points,
                        goalDiff = goalDiff,
                        streak = streak,
                        lastTenRecord = lastTenRecord,
                        homeRecord = homeRecord,
                        awayRecord = awayRecord,
                        avgPointsForText = avgPointsForText,
                        avgPointsAgainstText = avgPointsAgainstText,
                    )
                )
            }
            val sorted = groupRows.sortedBy { it.rank }
            if (isBasketball) {
                val leader = sorted.firstOrNull()
                val leadW = leader?.wins ?: 0
                val leadL = leader?.losses ?: 0
                sorted.forEach { r ->
                    rows.add(
                        if (r.gamesBack.isNullOrBlank()) {
                            val gb = ((leadW - r.wins) + (r.losses - leadL)) / 2.0
                            val gbText = if (gb <= 0.0) "-" else (if (gb % 1.0 == 0.0) gb.toInt().toString() else gb.toString())
                            r.copy(gamesBack = gbText)
                        } else r
                    )
                }
            } else {
                rows.addAll(sorted)
            }
        }
        val groupOrder = compareBy<LeagueStandingRow>(
            { when (it.groupLabel) { "东部" -> 0; "西部" -> 1; else -> 2 } },
            { it.rank },
        )
        return rows.sortedWith(groupOrder)
    }

    private fun pickLogoHref(arr: JSONArray?): String? {
        if (arr == null || arr.length() == 0) return null
        var first: String? = null
        for (i in 0 until arr.length()) {
            val o = arr.objAt(i) ?: continue
            val href = o.optTextOrNull("href") ?: continue
            if (first == null) first = href
            val relArr = o.optArr("rel")
            var isFull = false
            var isDark = false
            if (relArr != null) {
                for (k in 0 until relArr.length()) {
                    val v = relArr.optString(k, "")
                    if (v == "full") isFull = true
                    if (v == "dark") isDark = true
                }
            } else {
                val rel = o.optText("rel")
                isFull = rel.contains("full")
                isDark = rel.contains("dark")
            }
            if (isFull && !isDark) return HupuHtml.toHttps(href)
        }
        return first?.let { HupuHtml.toHttps(it) }
    }

    fun parseAthleteSeasonStats(json: String): List<AthleteSeasonStat> {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyList()
        val schema = HashMap<String, List<String>>()
        root.optArr("categories")?.let { cats ->
            for (i in 0 until cats.length()) {
                val c = cats.objAt(i) ?: continue
                val names = c.optArr("names")
                if (names != null) {
                    val list = ArrayList<String>()
                    for (k in 0 until names.length()) list.add(names.optString(k, ""))
                    schema[c.optText("name")] = list
                }
            }
        }
        val out = ArrayList<AthleteSeasonStat>()
        val athletes = root.optArr("athletes") ?: return emptyList()
        for (i in 0 until athletes.length()) {
            val item = athletes.objAt(i) ?: continue
            val at = item.optObj("athlete") ?: continue
            val team0 = at.optArr("teams")?.objAt(0)
            val teamDisplay = team0?.optTextOrNull("displayName")
            val teamKey = TeamDirectory.keyForInLeague("basketball/nba", teamDisplay)
                ?: TeamDirectory.keyForInLeague("basketball/nba", at.optTextOrNull("teamName"))
            val teamAbbr = at.optTextOrNull("teamShortName")
                ?: team0?.optTextOrNull("abbreviation")
                ?: teamDisplay.orEmpty().take(3).uppercase(Locale.ROOT)
            val teamCn = teamKey?.let { TeamDirectory.cnNameForKey(it) }
                ?: TeamDirectory.cnNameForEnglish(at.optTextOrNull("teamName"), "basketball/nba")
                ?: at.optTextOrNull("teamName")
                ?: teamAbbr
            val logo = pickLogoHref(team0?.optArr("logos")) ?: pickLogoHref(at.optArr("teamLogos"))
                ?: "https://a.espncdn.com/i/teamlogos/nba/500/${teamAbbr.lowercase(Locale.ROOT)}.png"
            val stats = LinkedHashMap<String, String>()
            val cats = item.optArr("categories")
            if (cats != null) {
                for (cIdx in 0 until cats.length()) {
                    val c = cats.objAt(cIdx) ?: continue
                    val names = schema[c.optText("name")] ?: run {
                        val nArr = c.optArr("names") ?: continue
                        (0 until nArr.length()).map { nArr.optString(it, "") }
                    }
                    val totals = c.optArr("totals") ?: continue
                    val count = minOf(names.size, totals.length())
                    for (k in 0 until count) {
                        val key = names[k]
                        val v = totals.optString(k, "").trim()
                        if (key.isNotEmpty() && v.isNotEmpty()) stats[key] = v
                    }
                }
            }
            out.add(
                AthleteSeasonStat(
                    athleteId = at.optText("id"),
                    name = at.optTextOrNull("displayName") ?: at.optText("shortName"),
                    teamKey = teamKey,
                    teamAbbr = teamAbbr,
                    teamNameCn = teamCn,
                    teamLogoUrl = logo,
                    headshotUrl = at.optObj("headshot")?.optTextOrNull("href")?.let { HupuHtml.toHttps(it) },
                    stats = stats,
                    teamEspnId = at.optTextOrNull("teamId") ?: team0?.optTextOrNull("id").orEmpty(),
                )
            )
        }
        return out
    }

    private val BOX_COLUMNS = listOf("MIN", "PTS", "REB", "AST", "FG", "3PT", "FT", "TO", "STL", "BLK", "+/-")

    private val TEAM_STAT_WHITELIST = listOf(
        Triple("fieldGoalPct", "投篮命中率", true),
        Triple("threePointFieldGoalPct", "三分命中率", true),
        Triple("freeThrowPct", "罚球命中率", true),
        Triple("pointsInPaint", "内线得分", false),
        Triple("fastBreakPoints", "快攻得分", false),
        Triple("totalRebounds", "总篮板", false),
        Triple("assists", "助攻", false),
        Triple("steals", "抢断", false),
        Triple("blocks", "盖帽", false),
    )

    internal fun parseTeamStats(root: JSONObject): List<TeamStatItem> {
        val teamsArr = root.optObj("boxscore")?.optArr("teams") ?: return emptyList()
        var homeMap: Map<String, String>? = null
        var awayMap: Map<String, String>? = null
        for (i in 0 until teamsArr.length()) {
            val t = teamsArr.objAt(i) ?: continue
            val side = t.optTextOrNull("homeAway") ?: continue
            val map = HashMap<String, String>()
            val stats = t.optArr("statistics")
            if (stats != null) {
                for (j in 0 until stats.length()) {
                    val s = stats.objAt(j) ?: continue
                    val n = s.optTextOrNull("name") ?: continue
                    val v = s.optTextOrNull("displayValue") ?: continue
                    map[n] = v
                }
            }
            if (side == "home") homeMap = map else if (side == "away") awayMap = map
        }
        val hm = homeMap ?: return emptyList()
        val am = awayMap ?: return emptyList()
        val out = ArrayList<TeamStatItem>()
        for ((key, label, isPct) in TEAM_STAT_WHITELIST) {
            val hvRaw = hm[key]?.trim()?.takeIf { it.isNotEmpty() } ?: continue
            val avRaw = am[key]?.trim()?.takeIf { it.isNotEmpty() } ?: continue
            val hv = hvRaw.removeSuffix("%").trim().toDoubleOrNull() ?: continue
            val av = avRaw.removeSuffix("%").trim().toDoubleOrNull() ?: continue
            val homeText = if (isPct) "${hvRaw.removeSuffix("%").trim()}%" else hvRaw
            val awayText = if (isPct) "${avRaw.removeSuffix("%").trim()}%" else avRaw
            out.add(TeamStatItem(key, label, homeText, awayText, hv, av))
        }
        return out
    }

    private fun parseBoxScorePlayers(root: JSONObject, leaguePath: String): List<TeamBoxScore> {
        val box = root.optObj("boxscore") ?: return emptyList()
        val playersBlocks = box.optArr("players") ?: return emptyList()
        val homeAwayById = HashMap<String, String>()
        val headerComp = root.optObj("header")?.optArr("competitions")?.objAt(0)
        headerComp?.optArr("competitors")?.let { arr ->
            for (i in 0 until arr.length()) {
                val c = arr.objAt(i) ?: continue
                val id = c.optObj("team")?.optText("id").orEmpty()
                if (id.isNotEmpty()) homeAwayById[id] = c.optText("homeAway")
            }
        }

        val out = ArrayList<TeamBoxScore>()
        for (i in 0 until playersBlocks.length()) {
            val block = playersBlocks.objAt(i) ?: continue
            val t = block.optObj("team") ?: continue
            val st = block.optArr("statistics")?.objAt(0) ?: continue
            val labelsArr = st.optArr("labels") ?: st.optArr("names") ?: continue
            val labels = ArrayList<String>()
            for (k in 0 until labelsArr.length()) labels.add(labelsArr.optString(k, ""))
            val indices = BOX_COLUMNS.mapNotNull { col -> labels.indexOf(col).takeIf { it >= 0 } }
            if (indices.isEmpty()) continue
            val columns = indices.map { labels[it] }
            val totalsArr = st.optArr("totals")
            val totals = indices.map { idx -> totalsArr?.optString(idx, "")?.ifBlank { "—" } ?: "—" }

            val teamId = t.optText("id")
            val homeAway = t.optTextOrNull("homeAway") ?: homeAwayById[teamId].orEmpty()
            val teamKey = TeamDirectory.teamKeyFromEspn(
                leaguePath,
                t.optTextOrNull("displayName"),
                t.optTextOrNull("shortDisplayName"),
                t.optTextOrNull("location"),
                t.optTextOrNull("name"),
            )
            val teamCn = teamKey?.let { TeamDirectory.cnNameForKey(it) }
                ?: TeamDirectory.cnNameForEnglish(t.optTextOrNull("shortDisplayName"), leaguePath)
                ?: t.optTextOrNull("shortDisplayName")
                ?: t.optText("displayName")
            val teamLogo = t.optTextOrNull("logo")?.let { HupuHtml.toHttps(it) } ?: pickLogoHref(t.optArr("logos"))

            val players = ArrayList<TeamBoxPlayer>()
            val athletes = st.optArr("athletes")
            if (athletes != null) {
                for (j in 0 until athletes.length()) {
                    val a = athletes.objAt(j) ?: continue
                    val ao = a.optObj("athlete") ?: continue
                    val dnp = a.optBool2("didNotPlay", false) || a.optArr("stats") == null
                    val statsArr = a.optArr("stats")
                    val stats = indices.map { idx -> statsArr?.optString(idx, "")?.ifBlank { "—" } ?: "—" }
                    players.add(
                        TeamBoxPlayer(
                            athleteId = ao.optText("id"),
                            name = ao.optTextOrNull("displayName") ?: ao.optText("shortName"),
                            jersey = ao.optTextOrNull("jersey") ?: a.optTextOrNull("jersey") ?: "",
                            headshotUrl = ao.optObj("headshot")?.optTextOrNull("href")?.let { HupuHtml.toHttps(it) },
                            starter = a.optBool2("starter", false),
                            didNotPlay = dnp,
                            stats = stats,
                        )
                    )
                }
            }
            out.add(
                TeamBoxScore(
                    teamEspnId = teamId,
                    teamName = teamCn,
                    teamLogoUrl = teamLogo,
                    homeAway = homeAway,
                    columns = columns,
                    players = players.sortedWith(compareBy({ it.didNotPlay }, { !it.starter })),
                    totals = totals,
                )
            )
        }
        return out.sortedBy { if (it.homeAway == "home") 0 else 1 }
    }

    private val NBA_AVG_WHITELIST = listOf(
        "gamesPlayed",
        "avgPoints",
        "avgRebounds",
        "avgAssists",
        "avgSteals",
        "avgBlocks",
        "fieldGoalPct",
        "threePointFieldGoalPct",
        "freeThrowPct",
        "avgMinutes",
    )

    private fun nbaCnForTeamObj(t: JSONObject?): Pair<String?, String> {
        val display = t?.optTextOrNull("displayName") ?: t?.optTextOrNull("name")
        val short = t?.optTextOrNull("shortDisplayName") ?: t?.optTextOrNull("abbreviation")
        val key = TeamDirectory.teamKeyFromEspn(
            "basketball/nba",
            display,
            short ?: t?.optTextOrNull("shortDisplayName"),
            t?.optTextOrNull("location"),
            t?.optTextOrNull("name"),
        ) ?: TeamDirectory.keyForInLeague("basketball/nba", display) ?: TeamDirectory.keyForInLeague("basketball/nba", short)
        val cn = TeamDirectory.cnNameForKey(key) ?: TeamDirectory.cnNameForEnglish(display, "basketball/nba") ?: TeamDirectory.cnNameForEnglish(short, "basketball/nba")
        return key to (cn ?: display ?: short.orEmpty())
    }

    fun parseNbaPlayerProfile(json: String): NbaPlayerProfile? {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return null
        val a = root.optObj("athlete") ?: return null
        val id = a.optText("id")
        if (id.isBlank()) return null
        val teamObj = a.optObj("team")
        val (_, teamCn) = nbaCnForTeamObj(teamObj)
        val posObj = a.optObj("position")
        return NbaPlayerProfile(
            athleteId = id,
            nameEn = a.optTextOrNull("displayName") ?: a.optText("fullName"),
            jersey = a.optText("jersey"),
            position = posObj?.optTextOrNull("displayName") ?: posObj?.optText("abbreviation").orEmpty(),
            heightText = EspnMatchMapping.heightToMetricCm(a.optTextOrNull("displayHeight")),
            weightText = EspnMatchMapping.weightToMetricKg(a.optTextOrNull("displayWeight")),
            teamEspnId = teamObj?.optText("id").orEmpty(),
            teamNameCn = teamCn,
            headshotUrl = a.optObj("headshot")?.optTextOrNull("href")?.let { HupuHtml.toHttps(it) },
        )
    }

    fun parseNbaPlayerSeasonAverages(json: String): NbaPlayerSeasonAverages {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return NbaPlayerSeasonAverages()
        val cats = root.optArr("categories") ?: return NbaPlayerSeasonAverages()
        var avgCat: JSONObject? = null
        for (i in 0 until cats.length()) {
            val c = cats.objAt(i) ?: continue
            if (c.optText("name") == "averages") {
                avgCat = c
                break
            }
        }
        val c = avgCat ?: return NbaPlayerSeasonAverages()
        val namesArr = c.optArr("names") ?: return NbaPlayerSeasonAverages()
        val names = (0 until namesArr.length()).map { namesArr.optString(it, "") }
        val statsArr = c.optArr("statistics") ?: return NbaPlayerSeasonAverages()
        var bestYear = Int.MIN_VALUE
        var bestEntry: JSONObject? = null
        for (i in 0 until statsArr.length()) {
            val item = statsArr.objAt(i) ?: continue
            val st = item.optArr("stats") ?: continue
            if (st.length() == 0) continue
            val y = item.optObj("season")?.optInt2("year", Int.MIN_VALUE) ?: Int.MIN_VALUE
            if (y > bestYear) {
                bestYear = y
                bestEntry = item
            }
        }
        val entry = bestEntry ?: return NbaPlayerSeasonAverages()
        val entryStats = entry.optArr("stats") ?: return NbaPlayerSeasonAverages()
        val out = LinkedHashMap<String, String>()
        for (key in NBA_AVG_WHITELIST) {
            val idx = names.indexOf(key)
            if (idx < 0 || idx >= entryStats.length()) continue
            val v = entryStats.optString(idx, "").trim()
            if (v.isNotEmpty()) out[key] = v
        }
        return NbaPlayerSeasonAverages(
            seasonLabel = entry.optObj("season")?.optTextOrNull("displayName") ?: "",
            stats = out,
        )
    }

    fun parseNbaPlayerGameLog(json: String, limit: Int = 20): List<NbaPlayerGameLogItem> {
        if (limit <= 0) return emptyList()
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyList()
        val labelsArr = root.optArr("labels") ?: return emptyList()
        val labels = (0 until labelsArr.length()).map { labelsArr.optString(it, "") }
        if (labels.isEmpty()) return emptyList()
        val stArr = root.optArr("seasonTypes") ?: return emptyList()
        var chosen: JSONObject? = null
        for (i in 0 until stArr.length()) {
            val st = stArr.objAt(i) ?: continue
            if (st.optText("displayName").contains("Regular Season", ignoreCase = true)) {
                chosen = st
                break
            }
        }
        if (chosen == null) {
            for (i in 0 until stArr.length()) {
                val st = stArr.objAt(i) ?: continue
                if (!st.optText("displayName").contains("Preseason", ignoreCase = true)) {
                    chosen = st
                    break
                }
            }
        }
        val seasonBlock = chosen ?: return emptyList()
        val cats = seasonBlock.optArr("categories") ?: return emptyList()
        val eventsMeta = root.optObj("events")
        val seen = HashSet<String>()
        val out = ArrayList<NbaPlayerGameLogItem>()
        val dateFmt = SimpleDateFormat("MM-dd", Locale.CHINA).apply { timeZone = TimeZone.getTimeZone("Asia/Shanghai") }

        for (ci in 0 until cats.length()) {
            val cat = cats.objAt(ci) ?: continue
            val evs = cat.optArr("events") ?: continue
            for (ei in 0 until evs.length()) {
                val e = evs.objAt(ei) ?: continue
                val eid = e.optTextOrNull("eventId") ?: e.optTextOrNull("id") ?: continue
                if (!seen.add(eid)) continue
                val s = e.optArr("stats") ?: continue
                if (s.length() == 0 || s.length() < labels.size) continue

                val meta = eventsMeta?.optObj(eid)
                val gameDateMs = parseIsoTimeMs(meta?.optTextOrNull("gameDate"))
                val atVs = meta?.optText("atVs").orEmpty()
                val isHome = atVs.equals("vs", ignoreCase = true)
                val gr = meta?.optText("gameResult").orEmpty().trim().uppercase(Locale.ROOT)
                val scoreRaw = meta?.optText("score").orEmpty().trim()
                val parts = scoreRaw.split('-', '–', '—').map { it.trim() }
                val sa = parts.getOrNull(0)?.toIntOrNull()
                val sb = parts.getOrNull(1)?.toIntOrNull()
                var ownScore: Int? = null
                var oppScore: Int? = null
                if (sa != null && sb != null && sa >= 0 && sb >= 0) {
                    when (gr) {
                        "W" -> { ownScore = maxOf(sa, sb); oppScore = minOf(sa, sb) }
                        "L" -> { ownScore = minOf(sa, sb); oppScore = maxOf(sa, sb) }
                    }
                }
                val scoreText = if (ownScore != null && oppScore != null) "$ownScore-$oppScore" else ""
                val resultTag = when (gr) {
                    "W" -> "胜"
                    "L" -> "负"
                    else -> ""
                }

                val opp = meta?.optObj("opponent")
                val oppDisplay = opp?.optTextOrNull("displayName")
                val oppAbbr = opp?.optTextOrNull("abbreviation") ?: ""
                val oppKey = TeamDirectory.teamKeyFromEspn("basketball/nba", oppDisplay, oppAbbr, null, oppAbbr)
                    ?: TeamDirectory.keyForInLeague("basketball/nba", oppDisplay)
                val oppCn = TeamDirectory.cnNameForKey(oppKey)
                    ?: TeamDirectory.cnNameForEnglish(oppDisplay, "basketball/nba")
                    ?: TeamDirectory.cnNameForEnglish(oppAbbr, "basketball/nba")
                    ?: oppAbbr.ifBlank { oppDisplay.orEmpty() }

                fun statByLabel(label: String): String? {
                    val idx = labels.indexOf(label)
                    if (idx < 0 || idx >= s.length()) return null
                    return s.optString(idx, "").trim().ifBlank { null }
                }

                out.add(
                    NbaPlayerGameLogItem(
                        eventId = eid,
                        gameDateMs = gameDateMs,
                        dateLabel = if (gameDateMs > 0L) dateFmt.format(Date(gameDateMs)) else "",
                        isHome = isHome,
                        opponentNameCn = oppCn,
                        opponentAbbr = oppAbbr,
                        resultTag = resultTag,
                        ownScore = ownScore,
                        oppScore = oppScore,
                        scoreText = scoreText,
                        pts = statByLabel("PTS")?.toIntOrNull() ?: 0,
                        reb = statByLabel("REB")?.toIntOrNull() ?: 0,
                        ast = statByLabel("AST")?.toIntOrNull() ?: 0,
                        fgText = statByLabel("FG") ?: "—",
                        minText = statByLabel("MIN") ?: "—",
                    )
                )
            }
        }
        return out.sortedByDescending { it.gameDateMs }.take(limit)
    }

    fun parseNbaTeamRoster(json: String): List<NbaRosterPlayer> {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyList()
        val arr = root.optArr("athletes") ?: return emptyList()
        val out = ArrayList<NbaRosterPlayer>()
        for (i in 0 until arr.length()) {
            val p = arr.objAt(i) ?: continue
            val id = p.optText("id")
            if (id.isBlank()) continue
            val pos = p.optObj("position")
            out.add(
                NbaRosterPlayer(
                    athleteId = id,
                    nameEn = p.optTextOrNull("displayName") ?: p.optText("fullName"),
                    jersey = p.optText("jersey"),
                    positionAbbr = pos?.optTextOrNull("abbreviation") ?: "",
                    positionName = pos?.optTextOrNull("displayName") ?: "",
                    heightText = EspnMatchMapping.heightToMetricCm(p.optTextOrNull("displayHeight")),
                    weightText = EspnMatchMapping.weightToMetricKg(p.optTextOrNull("displayWeight")),
                    headshotUrl = p.optObj("headshot")?.optTextOrNull("href")?.let { HupuHtml.toHttps(it) },
                )
            )
        }
        return out
    }

    fun parseScoreboard(json: String, leaguePath: String): List<EspnEvent> {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyList()
        val events = root.optArr("events") ?: return emptyList()
        val out = ArrayList<EspnEvent>()
        for (i in 0 until events.length()) {
            val ev = events.objAt(i) ?: continue
            val eventId = ev.optText("id")
            val comp = ev.optArr("competitions")?.objAt(0) ?: continue
            val comps = comp.optArr("competitors")
            val home = compBySide(comps, "home") ?: continue
            val away = compBySide(comps, "away") ?: continue
            val dateMs = parseIsoTimeMs(ev.optTextOrNull("date") ?: comp.optTextOrNull("date"))
            val statusObj = (ev.optObj("status") ?: comp.optObj("status"))?.optObj("type")
            val statusName = statusObj?.optText("name").orEmpty()
            val hScore = home.opt("score")?.let { if (it == JSONObject.NULL) null else it.toString().toDoubleOrNull()?.toInt() }
            val aScore = away.opt("score")?.let { if (it == JSONObject.NULL) null else it.toString().toDoubleOrNull()?.toInt() }
            out.add(
                EspnEvent(
                    eventId = eventId,
                    startTimeMs = dateMs,
                    leaguePath = leaguePath,
                    homeName = home.optObj("team")?.optText("shortDisplayName")?.ifEmpty { null }
                        ?: home.optObj("team")?.optText("displayName").orEmpty(),
                    awayName = away.optObj("team")?.optText("shortDisplayName")?.ifEmpty { null }
                        ?: away.optObj("team")?.optText("displayName").orEmpty(),
                    homeKey = teamKeyOf(leaguePath, home),
                    awayKey = teamKeyOf(leaguePath, away),
                    homeScore = hScore,
                    awayScore = aScore,
                    homeLinescores = linescoresOf(home),
                    awayLinescores = linescoresOf(away),
                    statusName = statusName,
                    homeLogo = home.optObj("team")?.optTextOrNull("logo")?.let { HupuHtml.toHttps(it) },
                    awayLogo = away.optObj("team")?.optTextOrNull("logo")?.let { HupuHtml.toHttps(it) },
                    statusDetail = statusObj?.optText("shortDetail")?.ifBlank { statusObj.optText("description") }.orEmpty(),
                    homeRecordSummary = overallRecordSummary(home),
                    awayRecordSummary = overallRecordSummary(away),
                    seriesHomeWins = intFieldLoose(home, "seriesScore"),
                    seriesAwayWins = intFieldLoose(away, "seriesScore"),
                    homeTeamId = home.optObj("team")?.optText("id").orEmpty(),
                    awayTeamId = away.optObj("team")?.optText("id").orEmpty(),
                )
            )
        }
        return out
    }

    fun parseTeamScheduleEvents(json: String, leaguePath: String = "basketball/nba"): List<EspnEvent> {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyList()
        val events = root.optArr("events") ?: return emptyList()
        val out = ArrayList<EspnEvent>()
        for (i in 0 until events.length()) {
            val ev = events.objAt(i) ?: continue
            val comp = ev.optArr("competitions")?.objAt(0) ?: continue
            val comps = comp.optArr("competitors")
            val home = compBySide(comps, "home") ?: continue
            val away = compBySide(comps, "away") ?: continue
            val dateMs = parseIsoTimeMs(ev.optTextOrNull("date") ?: comp.optTextOrNull("date"))
            if (dateMs <= 0L) continue
            val statusObj = (ev.optObj("status") ?: comp.optObj("status"))?.optObj("type")
            val statusName = statusObj?.optText("name").orEmpty()
            val homeTeam = home.optObj("team")
            val awayTeam = away.optObj("team")
            out.add(
                EspnEvent(
                    eventId = ev.optText("id"),
                    startTimeMs = dateMs,
                    leaguePath = leaguePath,
                    homeName = homeTeam?.optText("shortDisplayName")?.ifEmpty { null }
                        ?: homeTeam?.optText("displayName").orEmpty(),
                    awayName = awayTeam?.optText("shortDisplayName")?.ifEmpty { null }
                        ?: awayTeam?.optText("displayName").orEmpty(),
                    homeKey = teamKeyOf(leaguePath, home),
                    awayKey = teamKeyOf(leaguePath, away),
                    homeScore = scoreIntOf(home.opt("score")),
                    awayScore = scoreIntOf(away.opt("score")),
                    homeLinescores = linescoresOf(home),
                    awayLinescores = linescoresOf(away),
                    statusName = statusName,
                    homeLogo = homeTeam?.optTextOrNull("logo")?.let { HupuHtml.toHttps(it) }
                        ?: pickLogoHref(homeTeam?.optArr("logos"))?.let { HupuHtml.toHttps(it) },
                    awayLogo = awayTeam?.optTextOrNull("logo")?.let { HupuHtml.toHttps(it) }
                        ?: pickLogoHref(awayTeam?.optArr("logos"))?.let { HupuHtml.toHttps(it) },
                    statusDetail = statusObj?.optText("shortDetail")?.ifBlank { statusObj.optText("description") }.orEmpty(),
                    homeRecordSummary = overallRecordSummary(home),
                    awayRecordSummary = overallRecordSummary(away),
                    homeTeamId = homeTeam?.optTextOrNull("id") ?: home.optTextOrNull("id").orEmpty(),
                    awayTeamId = awayTeam?.optTextOrNull("id") ?: away.optTextOrNull("id").orEmpty(),
                )
            )
        }
        return out.distinctBy { it.eventId }.sortedBy { it.startTimeMs }
    }

    fun parseSummary(
        json: String,
        eventId: String,
        leaguePath: String,
        matchCompleted: Boolean = false,
    ): WinProbSummary? {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return null
        val isSoccer = leaguePath.startsWith("soccer/")
        val modelPrediction = parseModelPrediction(root.optObj("predictor"))

        val comp0 = root.optObj("header")?.optArr("competitions")?.objAt(0)
        val comps = comp0?.optArr("competitors")
        val homeC = compBySide(comps, "home")
        val awayC = compBySide(comps, "away")
        val homeTeamId = homeC?.optObj("team")?.optText("id").orEmpty()
        val awayTeamId = awayC?.optObj("team")?.optText("id").orEmpty()
        val injuries = if (isSoccer) emptyList() else parseInjuries(root, homeTeamId)
        val (seasonSeriesSummary, seasonSeriesItems) = if (isSoccer) "" to emptyList() else parseSeasonSeries(root)
        val gameInfo = parseGameInfoExtra(root)
        val (homeLeaders, awayLeaders) = if (isSoccer) null to null else parseTeamLeaders(root, homeTeamId)
        val finalHomeScore = homeC?.opt("score")?.let { if (it == JSONObject.NULL) null else it.toString().toDoubleOrNull()?.toInt() }
        val finalAwayScore = awayC?.opt("score")?.let { if (it == JSONObject.NULL) null else it.toString().toDoubleOrNull()?.toInt() }

        val statusType = comp0?.optObj("status")?.optObj("type")
        val statusName = statusType?.optText("name").orEmpty()
        val isCompleted = matchCompleted || statusType?.optBool2("completed", false) == true ||
            statusName.startsWith("STATUS_FINAL") || statusName == "STATUS_FULL_TIME"

        val playsArr = root.optArr("plays")
        val playsById = HashMap<String, JSONObject>()
        val playEvents = ArrayList<PlayEvent>()
        if (playsArr != null) {
            for (i in 0 until playsArr.length()) {
                val p = playsArr.objAt(i) ?: continue
                playsById[p.optText("id")] = p
                val clk = p.optObj("clock")?.optText("displayValue").orEmpty()
                val txt = p.optText("text")
                if (txt.isNotBlank()) {
                    playEvents.add(
                        PlayEvent(
                            period = p.optObj("period")?.optInt2("number", 1) ?: 1,
                            clock = clk,
                            text = txt,
                            awayScore = p.optInt2("awayScore"),
                            homeScore = p.optInt2("homeScore"),
                        )
                    )
                }
            }
        }

        val points = ArrayList<WinProbPoint>()
        if (!isSoccer) {
            val wp = root.optArr("winprobability")
            if (wp != null && wp.length() > 0) {
                val playOrder = if (playsArr != null) {
                    (0 until playsArr.length()).mapNotNull { playsArr.objAt(it)?.optText("id") }
                } else emptyList()
                val lastKnownScore = HashMap<String, Pair<Int, Int>>()
                var runAway = 0
                var runHome = 0
                for (pid in playOrder) {
                    val p = playsById[pid] ?: continue
                    val aObj = p.opt("awayScore")
                    val hObj = p.opt("homeScore")
                    if (aObj != null && aObj != JSONObject.NULL) runAway = p.optInt2("awayScore", runAway)
                    if (hObj != null && hObj != JSONObject.NULL) runHome = p.optInt2("homeScore", runHome)
                    lastKnownScore[pid] = runAway to runHome
                }

                val mapped = ArrayList<WinProbPoint>(wp.length())
                for (i in 0 until wp.length()) {
                    val w = wp.objAt(i) ?: continue
                    val pid = w.optText("playId")
                    if (pid.isEmpty()) continue
                    val p = playsById[pid] ?: continue
                    val per = p.optObj("period")?.optInt2("number", 1) ?: 1
                    if (per < 1) continue
                    val clk = p.optObj("clock")?.optText("displayValue").orEmpty()
                    val sec = parseClockSeconds(clk) ?: continue
                    val scores = lastKnownScore[pid] ?: (p.optInt2("awayScore") to p.optInt2("homeScore"))
                    val baseMin = if (per <= 4) (per - 1) * 12.0 else 48.0 + (per - 5) * 5.0
                    val quarterSec = if (per <= 4) 720.0 else 300.0
                    val minute = round3((baseMin + (quarterSec - sec) / 60.0).coerceAtLeast(0.0))
                    val hp = round1(w.optDouble2("homeWinPercentage", 0.0) * 100.0).coerceIn(0.0, 100.0)
                    mapped.add(
                        WinProbPoint(
                            minute = minute,
                            homePct = hp,
                            awayScore = scores.first,
                            homeScore = scores.second,
                            period = per,
                            clock = clk,
                            text = p.optText("text"),
                        )
                    )
                }
                mapped.sortBy { it.minute }
                val dedup = ArrayList<WinProbPoint>()
                for (pt in mapped) {
                    if (dedup.isNotEmpty() && abs(dedup.last().minute - pt.minute) < 0.0005) {
                        dedup[dedup.lastIndex] = pt
                    } else {
                        dedup.add(pt)
                    }
                }

                if (isCompleted && finalHomeScore != null && finalAwayScore != null) {
                    val targetMin = if (dedup.isEmpty() || dedup.last().minute < 48.0) 48.0 else dedup.last().minute
                    val finalHomePct = when {
                        finalHomeScore > finalAwayScore -> 100.0
                        finalHomeScore < finalAwayScore -> 0.0
                        else -> 50.0
                    }
                    if (dedup.isNotEmpty() && abs(dedup.last().minute - targetMin) < 0.0005) {
                        val last = dedup.last()
                        dedup[dedup.lastIndex] = last.copy(
                            homePct = finalHomePct,
                            awayScore = finalAwayScore,
                            homeScore = finalHomeScore,
                        )
                    } else {
                        dedup.add(
                            WinProbPoint(
                                minute = targetMin,
                                homePct = finalHomePct,
                                awayScore = finalAwayScore,
                                homeScore = finalHomeScore,
                                period = dedup.lastOrNull()?.period ?: 4,
                                clock = "0.0",
                                text = "比赛结束",
                            )
                        )
                    }
                }
                points.addAll(dedup)
            }
        }

        return WinProbSummary(
            eventId = eventId,
            points = points,
            plays = playEvents,
            modelPrediction = modelPrediction,
            finalHomeScore = finalHomeScore,
            finalAwayScore = finalAwayScore,
            homeLinescores = linescoresOf(homeC),
            awayLinescores = linescoresOf(awayC),
            playerBoxes = if (isSoccer) emptyList() else parseBoxScorePlayers(root, leaguePath),
            teamStats = if (isSoccer) emptyList() else parseTeamStats(root),
            injuries = injuries,
            seasonSeriesSummary = seasonSeriesSummary,
            seasonSeriesItems = seasonSeriesItems,
            gameInfo = gameInfo,
            homeLeaders = homeLeaders,
            awayLeaders = awayLeaders,
            homeTeamEspnId = homeTeamId,
            awayTeamEspnId = awayTeamId,
        )
    }

    private fun isValidIsoDateLabel(s: String): Boolean {
        if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(s)) return false
        return runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                isLenient = false
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val d = fmt.parse(s) ?: return false
            fmt.format(d) == s
        }.getOrDefault(false)
    }

    private fun parseInjuries(root: JSONObject, homeTeamId: String): List<TeamInjuries> = runCatching {
        val arr = root.optArr("injuries") ?: return@runCatching emptyList()
        val todayBj = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            .apply { timeZone = TimeZone.getTimeZone("Asia/Shanghai") }
            .format(Date())
        val out = ArrayList<TeamInjuries>()
        for (i in 0 until arr.length()) {
            val entry = arr.objAt(i) ?: continue
            val teamId = entry.optObj("team")?.optText("id").orEmpty()
            val list = entry.optArr("injuries") ?: continue
            val items = ArrayList<InjuryItem>()
            for (j in 0 until list.length()) {
                val inj = list.objAt(j) ?: continue
                val ath = inj.optObj("athlete")
                val athleteName = ath?.optText("displayName").orEmpty()
                if (athleteName.isBlank()) continue
                val rawStatus = inj.optText("status")
                val statusCn = when (rawStatus.lowercase(Locale.US)) {
                    "out" -> "缺阵"
                    "questionable" -> "出战成疑"
                    "doubtful" -> "大概率缺阵"
                    "probable" -> "大概率出战"
                    "day-to-day" -> "每日观察"
                    else -> rawStatus
                }
                val det = inj.optObj("details")
                val parts = listOf(
                    det?.optText("side").orEmpty(),
                    det?.optText("location").orEmpty(),
                    det?.optText("detail").orEmpty(),
                ).filter { it.isNotBlank() }
                val detailText = if (parts.isNotEmpty()) parts.joinToString(" ") else det?.optText("type").orEmpty()
                val retRaw = det?.optText("returnDate").orEmpty()
                val candidate = if (retRaw.length >= 10) retRaw.substring(0, 10) else ""
                val returnDateLabel = if (isValidIsoDateLabel(candidate) && candidate >= todayBj) candidate else ""
                items.add(
                    InjuryItem(
                        athleteName = athleteName,
                        statusCn = statusCn,
                        detailText = detailText,
                        returnDateLabel = returnDateLabel,
                        athleteId = ath?.optText("id").orEmpty(),
                        positionAbbr = ath?.optObj("position")?.optTextOrNull("abbreviation").orEmpty(),
                        headshotUrl = ath?.optObj("headshot")?.optTextOrNull("href")?.let { HupuHtml.toHttps(it) },
                    )
                )
            }
            if (items.isNotEmpty()) {
                out.add(TeamInjuries(teamEspnId = teamId, isHome = teamId == homeTeamId, items = items))
            }
        }
        out.sortedByDescending { it.isHome }
    }.getOrDefault(emptyList())

    private fun parseSeasonSeries(root: JSONObject): Pair<String, List<SeasonSeriesGame>> = runCatching {
        val arr = root.optArr("seasonseries") ?: return@runCatching ("" to emptyList())
        if (arr.length() == 0) return@runCatching ("" to emptyList())
        val summaryText = arr.objAt(0)?.optText("summary").orEmpty()
        val games = ArrayList<SeasonSeriesGame>()
        val fmt = SimpleDateFormat("MM-dd", Locale.CHINA).apply { timeZone = TimeZone.getTimeZone("Asia/Shanghai") }
        val seenIds = HashSet<String>()
        for (s in 0 until arr.length()) {
            val events = arr.objAt(s)?.optArr("events") ?: continue
            for (e in 0 until events.length()) {
                val ev = events.objAt(e) ?: continue
                val id = ev.optText("id")
                if (id.isNotEmpty() && !seenIds.add(id)) continue
                val comps = ev.optArr("competitors")
                    ?: ev.optObj("competitions")?.optArr("competitors")
                val statusObj = ev.optObj("statusType") ?: ev.optObj("status")?.optObj("type")
                val isPre = statusObj?.optText("state") == "pre" || statusObj?.optText("name") == "STATUS_SCHEDULED" || ev.optText("status") == "pre"
                if (isPre || statusObj?.optText("state") == "in") continue
                val home = compBySide(comps, "home") ?: continue
                val away = compBySide(comps, "away") ?: continue
                val hScore = scoreIntOf(home.opt("score")) ?: continue
                val aScore = scoreIntOf(away.opt("score")) ?: continue
                val dateMs = parseIsoTimeMs(ev.optText("date"))
                if (dateMs <= 0L) continue
                games.add(
                    SeasonSeriesGame(
                        dateMs = dateMs,
                        dateLabel = fmt.format(Date(dateMs)),
                        homeTeamId = home.optObj("team")?.optText("id").orEmpty(),
                        awayTeamId = away.optObj("team")?.optText("id").orEmpty(),
                        homeScore = hScore,
                        awayScore = aScore,
                        homeAbbr = home.optObj("team")?.let { it.optTextOrNull("abbreviation") ?: it.optText("shortDisplayName") }.orEmpty(),
                        awayAbbr = away.optObj("team")?.let { it.optTextOrNull("abbreviation") ?: it.optText("shortDisplayName") }.orEmpty(),
                    )
                )
            }
        }
        val sorted = games.sortedBy { it.dateMs }.let { if (it.size > 5) it.takeLast(5) else it }
        Pair(summaryText, sorted)
    }.getOrDefault("" to emptyList())

    private fun scoreIntOf(v: Any?): Int? = when (v) {
        null, JSONObject.NULL -> null
        is JSONObject -> v.optTextOrNull("displayValue")?.toDoubleOrNull()?.toInt()
            ?: v.opt("value")?.let { if (it == JSONObject.NULL) null else it.toString().toDoubleOrNull()?.toInt() }
        else -> v.toString().toDoubleOrNull()?.toInt()
    }

    private fun parseGameInfoExtra(root: JSONObject): GameInfoExtra? = runCatching {
        val gi = root.optObj("gameInfo") ?: return@runCatching null
        val venue = gi.optObj("venue")
        val venueName = venue?.optText("fullName").orEmpty()
        val addr = venue?.optObj("address")
        val cityText = listOf(addr?.optText("city").orEmpty(), addr?.optText("state").orEmpty())
            .filter { it.isNotBlank() }
            .joinToString(", ")
        val att = gi.optLong2("attendance", 0L)
        val attendance = if (att > 0L) att else null
        val offArr = gi.optArr("officials")
        val officials = ArrayList<String>()
        if (offArr != null) {
            val limit = minOf(3, offArr.length())
            for (i in 0 until limit) {
                val o = offArr.objAt(i) ?: continue
                val name = o.optTextOrNull("displayName") ?: o.optText("name")
                if (name.isNotBlank()) officials.add(name)
            }
        }
        val officialsText = officials.joinToString("、")
        if (venueName.isBlank() && cityText.isBlank() && attendance == null && officialsText.isBlank()) {
            null
        } else {
            GameInfoExtra(venueName = venueName, cityText = cityText, attendance = attendance, officialsText = officialsText)
        }
    }.getOrNull()

    private fun parseTeamLeaders(root: JSONObject, homeTeamId: String): Pair<TeamLeaders?, TeamLeaders?> = runCatching {
        val arr = root.optArr("leaders") ?: return@runCatching (null to null)
        var homeLeaders: TeamLeaders? = null
        var awayLeaders: TeamLeaders? = null
        for (i in 0 until arr.length()) {
            val entry = arr.objAt(i) ?: continue
            val teamId = entry.optObj("team")?.optText("id").orEmpty()
            val isHome = teamId == homeTeamId
            val cats = entry.optArr("leaders") ?: continue
            fun leaderItem(catName: String): GameLeaderItem? {
                for (c in 0 until cats.length()) {
                    val cat = cats.objAt(c) ?: continue
                    if (cat.optText("name") != catName) continue
                    val first = cat.optArr("leaders")?.objAt(0) ?: return null
                    val ath = first.optObj("athlete")
                    val athleteName = ath?.optTextOrNull("displayName") ?: ath?.optText("fullName").orEmpty()
                    if (athleteName.isBlank()) return null
                    val dv = first.optTextOrNull("displayValue")
                    val valText = if (!dv.isNullOrBlank()) {
                        dv
                    } else {
                        val v = first.opt("value")
                        when {
                            v == null || v == JSONObject.NULL -> ""
                            v is Number -> if (v.toDouble() % 1.0 == 0.0) v.toLong().toString() else v.toString()
                            else -> v.toString().removeSuffix(".0")
                        }
                    }
                    if (valText.isBlank()) return null
                    return GameLeaderItem(
                        athleteId = ath?.optText("id").orEmpty(),
                        nameEn = athleteName,
                        nameCn = athleteName,
                        jersey = ath?.optText("jersey").orEmpty(),
                        headshotUrl = ath?.optObj("headshot")?.optTextOrNull("href")?.let { HupuHtml.toHttps(it) },
                        valueText = valText,
                        subStatsText = first.optText("summary").orEmpty(),
                    )
                }
                return null
            }
            val tl = TeamLeaders(
                teamEspnId = teamId,
                isHome = isHome,
                points = leaderItem("points"),
                rebounds = leaderItem("rebounds"),
                assists = leaderItem("assists"),
            )
            if (tl.isEmpty) continue
            if (isHome) homeLeaders = tl else awayLeaders = tl
        }
        Pair(homeLeaders, awayLeaders)
    }.getOrDefault(null to null)

    fun nbaSeasonYearFor(nowMs: Long): Int {
        val cal = java.util.Calendar.getInstance(TimeZone.getTimeZone("America/New_York"), Locale.US)
        cal.timeInMillis = nowMs
        val y = cal.get(java.util.Calendar.YEAR)
        return if (cal.get(java.util.Calendar.MONTH) >= java.util.Calendar.SEPTEMBER) y + 1 else y
    }

    fun parseTeamCoreStats(json: String, teamId: String): TeamSeasonProfileStats {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return TeamSeasonProfileStats(teamEspnId = teamId)
        val cats = root.optObj("splits")?.optArr("categories") ?: root.optArr("categories")
            ?: return TeamSeasonProfileStats(teamEspnId = teamId)
        val values = HashMap<String, Double>()
        for (i in 0 until cats.length()) {
            val stats = cats.objAt(i)?.optArr("stats") ?: continue
            for (j in 0 until stats.length()) {
                val s = stats.objAt(j) ?: continue
                val name = s.optTextOrNull("name") ?: continue
                val v = s.opt("value")?.let { o -> if (o == JSONObject.NULL) null else o.toString().toDoubleOrNull() }
                    ?: s.optTextOrNull("displayValue")?.toDoubleOrNull()
                if (v != null) values[name] = v
            }
        }
        return TeamSeasonProfileStats(
            teamEspnId = teamId,
            avgPoints = values["avgPoints"],
            fieldGoalPct = values["fieldGoalPct"],
            avgRebounds = values["avgRebounds"],
            avgAssists = values["avgAssists"],
            avgBlocks = values["avgBlocks"],
            avgSteals = values["avgSteals"],
        )
    }

    fun parseTeamLastGames(json: String, teamId: String, limit: Int = 5): List<TeamRecentGame> {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyList()
        val events = root.optArr("events") ?: return emptyList()
        val out = ArrayList<TeamRecentGame>()
        val fmt = SimpleDateFormat("MM/dd", Locale.CHINA).apply { timeZone = TimeZone.getTimeZone("Asia/Shanghai") }
        for (i in 0 until events.length()) {
            val ev = events.objAt(i) ?: continue
            val comp = ev.optArr("competitions")?.objAt(0) ?: continue
            val comps = comp.optArr("competitors") ?: continue
            val statusType = (ev.optObj("status") ?: comp.optObj("status"))?.optObj("type")
            val stName = statusType?.optText("name").orEmpty()
            val completed = statusType?.optBool2("completed", false) == true ||
                statusType?.optText("state") == "post" || stName.startsWith("STATUS_FINAL")
            if (!completed) continue
            var ownC: JSONObject? = null
            var oppC: JSONObject? = null
            for (j in 0 until comps.length()) {
                val c = comps.objAt(j) ?: continue
                val tid = c.optObj("team")?.optTextOrNull("id") ?: c.optTextOrNull("id").orEmpty()
                if (tid == teamId) ownC = c else oppC = c
            }
            val oc = ownC ?: continue
            val pc = oppC ?: continue
            val ownScore = scoreIntOf(oc.opt("score")) ?: continue
            val oppScore = scoreIntOf(pc.opt("score")) ?: continue
            val dateMs = parseIsoTimeMs(ev.optTextOrNull("date") ?: comp.optTextOrNull("date"))
            if (dateMs <= 0L) continue
            val oppTeam = pc.optObj("team")
            val oppKey = TeamDirectory.teamKeyFromEspn(
                "basketball/nba",
                oppTeam?.optTextOrNull("displayName"),
                oppTeam?.optTextOrNull("shortDisplayName"),
                oppTeam?.optTextOrNull("location"),
                oppTeam?.optTextOrNull("name"),
            )
            val oppCn = oppKey?.let { TeamDirectory.cnNameForKey(it) }
                ?: oppTeam?.optTextOrNull("shortDisplayName")
                ?: oppTeam?.optTextOrNull("abbreviation").orEmpty()
            val oppLogo = oppTeam?.optTextOrNull("logo")?.let { HupuHtml.toHttps(it) }
                ?: pickLogoHref(oppTeam?.optArr("logos"))?.let { HupuHtml.toHttps(it) }
            out.add(
                TeamRecentGame(
                    eventId = ev.optText("id"),
                    dateMs = dateMs,
                    dateLabel = fmt.format(Date(dateMs)),
                    isHome = oc.optText("homeAway") == "home",
                    oppEspnId = pc.optObj("team")?.optTextOrNull("id").orEmpty(),
                    oppNameCn = oppCn,
                    oppAbbr = oppTeam?.optTextOrNull("abbreviation").orEmpty(),
                    oppLogoUrl = oppLogo,
                    ownScore = ownScore,
                    oppScore = oppScore,
                    isWin = ownScore > oppScore,
                )
            )
        }
        return out.sortedByDescending { it.dateMs }.take(limit)
    }

    fun buildTeamSeasonLeaders(
        teamId: String,
        pointsPool: List<AthleteSeasonStat>,
        reboundsPool: List<AthleteSeasonStat>,
        assistsPool: List<AthleteSeasonStat>,
        jerseyByAthleteId: Map<String, String> = emptyMap(),
    ): TeamSeasonLeaders {
        fun leaderOf(pool: List<AthleteSeasonStat>, statKey: String): AthleteSeasonStat? =
            pool.filter { it.teamEspnId == teamId && it.stats.containsKey(statKey) }
                .maxByOrNull { it.stats[statKey]?.toDoubleOrNull() ?: Double.NEGATIVE_INFINITY }

        fun itemOf(s: AthleteSeasonStat?, kind: String): SeasonLeaderItem? {
            if (s == null) return null
            val st = s.stats
            val minTxt = st["avgMinutes"].orEmpty()
            val sub = when (kind) {
                "points" -> listOfNotNull(
                    st["fieldGoalPct"]?.takeIf { it.isNotBlank() }?.let { "$it FG%" },
                    st["freeThrowPct"]?.takeIf { it.isNotBlank() }?.let { "$it FT%" },
                ).joinToString(", ")
                "rebounds" -> if (minTxt.isNotBlank()) "场均出场 $minTxt 分钟" else ""
                else -> {
                    val to = st["avgTurnovers"].orEmpty()
                    when {
                        to.isNotBlank() && minTxt.isNotBlank() -> "失误 $to · 出场 $minTxt 分钟"
                        to.isNotBlank() -> "场均失误 $to 次"
                        else -> ""
                    }
                }
            }
            val vKey = when (kind) {
                "points" -> "avgPoints"
                "rebounds" -> "avgRebounds"
                else -> "avgAssists"
            }
            return SeasonLeaderItem(
                athleteId = s.athleteId,
                nameEn = s.name,
                nameCn = s.nameCn ?: "",
                jersey = jerseyByAthleteId[s.athleteId].orEmpty(),
                headshotUrl = s.headshotUrl ?: if (s.athleteId.isNotBlank()) "https://a.espncdn.com/i/headshots/nba/players/full/${s.athleteId}.png" else null,
                valueText = st[vKey].orEmpty(),
                subStatsText = sub,
            )
        }

        return TeamSeasonLeaders(
            teamEspnId = teamId,
            points = itemOf(leaderOf(pointsPool, "avgPoints"), "points"),
            rebounds = itemOf(leaderOf(reboundsPool, "avgRebounds"), "rebounds"),
            assists = itemOf(leaderOf(assistsPool, "avgAssists"), "assists"),
        )
    }
}
