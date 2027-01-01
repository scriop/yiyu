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
import com.yiyu.app.data.NbaPlayerCareerSeason
import com.yiyu.app.data.ShotPoint
import com.yiyu.app.data.NbaPlayerSeasonAverages
import com.yiyu.app.data.NbaPlayerGameLogItem
import com.yiyu.app.data.NbaRosterPlayer
import com.yiyu.app.data.TeamRosterBundle
import com.yiyu.app.data.EspnMatchMapping
import java.util.Date

import com.yiyu.app.data.AthleteSeasonStat
import com.yiyu.app.data.EspnEvent
import com.yiyu.app.data.EspnTeamStanding
import com.yiyu.app.data.LeagueStandingRow
import com.yiyu.app.data.PlayerAvatarLogic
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

        private fun leadingScoreInt(raw: String?): Int? {
        val s = raw?.trim().orEmpty()
        if (s.isEmpty()) return null
        s.toIntOrNull()?.let { return if (it >= 0) it else null }
        val m = Regex("""(\d+)""").find(s) ?: return null
        return m.groupValues[1].toIntOrNull()?.takeIf { it >= 0 }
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
            val isReb = key == "totalRebounds"
            val detailKey = if (isPct) EspnMatchMapping.teamPctDetailKey(key) else null
            val hDetail = detailKey?.let { dk -> hm[dk]?.trim()?.takeIf { Regex("^\\d+-\\d+$").matches(it) } }
            val aDetail = detailKey?.let { dk -> am[dk]?.trim()?.takeIf { Regex("^\\d+-\\d+$").matches(it) } }
            out.add(
                TeamStatItem(
                    key, label, homeText, awayText, hv, av,
                    homeOreb = if (isReb) hm["offensiveRebounds"]?.toDoubleOrNull() else null,
                    awayOreb = if (isReb) am["offensiveRebounds"]?.toDoubleOrNull() else null,
                    homeDreb = if (isReb) hm["defensiveRebounds"]?.toDoubleOrNull() else null,
                    awayDreb = if (isReb) am["defensiveRebounds"]?.toDoubleOrNull() else null,
                    homeDetail = hDetail,
                    awayDetail = aDetail,
                ),
            )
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
                    val stats = indices.map { idx ->
                        if (dnp && labels.getOrNull(idx) == "MIN") "DNP" else statsArr?.optString(idx, "")?.ifBlank { "—" } ?: "—"
                    }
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
        val draft = draftTripleOf(a.optTextOrNull("displayDraft"))
        return NbaPlayerProfile(
            athleteId = id,
            nameEn = a.optTextOrNull("displayName") ?: a.optText("fullName"),
            jersey = a.optText("jersey"),
            position = posObj?.optTextOrNull("displayName") ?: posObj?.optText("abbreviation").orEmpty(),
            heightText = EspnMatchMapping.heightToMetricCm(a.optTextOrNull("displayHeight")),
            weightText = EspnMatchMapping.weightToMetricKg(a.optTextOrNull("displayWeight")),
            teamEspnId = teamObj?.optText("id").orEmpty(),
            teamNameCn = teamCn,
            headshotUrl = PlayerAvatarLogic.resolve(a.optObj("headshot")?.optTextOrNull("href"), id),
            age = a.optInt("age", 0).let { if (it > 0) it else 0 },
            experienceYears = experienceYearsOf(a.optTextOrNull("displayExperience")),
            birthDate = parseBirthDateDMY(a.optTextOrNull("displayDOB")),
            countryLabel = countryLabelOf(a.optTextOrNull("displayBirthPlace")),
            draftYear = draft.first,
            draftRound = draft.second,
            draftPick = draft.third,
            teamLogoUrl = teamLogoHrefOf(teamObj),
            injuryStatus = a.optJSONArray("injuries")?.optJSONObject(0)?.optText("status").orEmpty(),
        )
    }

    private val US_STATE_ABBR = setOf(
        "AL", "AK", "AZ", "AR", "CA", "CO", "CT", "DE", "DC", "FL", "GA", "HI", "ID", "IL", "IN", "IA",
        "KS", "KY", "LA", "ME", "MD", "MA", "MI", "MN", "MS", "MO", "MT", "NE", "NV", "NH", "NJ", "NM",
        "NY", "NC", "ND", "OH", "OK", "OR", "PA", "RI", "SC", "SD", "TN", "TX", "UT", "VT", "VA", "WA",
        "WV", "WI", "WY",
    )

    private val COUNTRY_CN_MAP = mapOf(
        "slovenia" to "斯洛文尼亚", "serbia" to "塞尔维亚", "greece" to "希腊", "canada" to "加拿大",
        "france" to "法国", "germany" to "德国", "australia" to "澳大利亚", "spain" to "西班牙",
        "latvia" to "拉脱维亚", "lithuania" to "立陶宛", "poland" to "波兰", "turkey" to "土耳其",
        "türkiye" to "土耳其", "nigeria" to "尼日利亚", "cameroon" to "喀麦隆", "south sudan" to "南苏丹",
        "ukraine" to "乌克兰", "russia" to "俄罗斯", "italy" to "意大利", "united kingdom" to "英国",
        "england" to "英国", "jamaica" to "牙买加", "bahamas" to "巴哈马", "the bahamas" to "巴哈马",
        "puerto rico" to "波多黎各", "brazil" to "巴西", "argentina" to "阿根廷", "belgium" to "比利时",
        "austria" to "奥地利", "bosnia and herzegovina" to "波黑", "croatia" to "克罗地亚", "montenegro" to "黑山",
        "netherlands" to "荷兰", "the netherlands" to "荷兰", "israel" to "以色列", "japan" to "日本",
        "south korea" to "韩国", "china" to "中国", "new zealand" to "新西兰", "dominican republic" to "多米尼加",
        "georgia" to "格鲁吉亚", "congo" to "刚果（金）", "dr congo" to "刚果（金）", "drc" to "刚果（金）",
        "congo-kinshasa" to "刚果（金）", "senegal" to "塞内加尔", "angola" to "安哥拉", "mali" to "马里",
        "guinea" to "几内亚", "gabon" to "加蓬", "chad" to "乍得", "benin" to "贝宁",
        "switzerland" to "瑞士", "finland" to "芬兰", "estonia" to "爱沙尼亚", "czech republic" to "捷克",
        "czechia" to "捷克", "norway" to "挪威", "sweden" to "瑞典", "denmark" to "丹麦", "mexico" to "墨西哥",
        "venezuela" to "委内瑞拉", "uruguay" to "乌拉圭", "usa" to "美国", "united states" to "美国",
        "united states of america" to "美国", "virgin islands" to "美属维尔京群岛", "us virgin islands" to "美属维尔京群岛",
    )

    private fun experienceYearsOf(raw: String?): Int =
        raw?.let { Regex("""(\d+)""").find(it)?.groupValues?.get(1)?.toIntOrNull() } ?: 0

    private fun parseBirthDateDMY(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val parts = raw.trim().split('/')
        if (parts.size != 3) return ""
        val d = parts[0].trim().toIntOrNull() ?: return ""
        val m = parts[1].trim().toIntOrNull() ?: return ""
        val y = parts[2].trim().toIntOrNull() ?: return ""
        if (d !in 1..31 || m !in 1..12 || y !in 1901..2030) return ""
        val formatted = String.format(Locale.ROOT, "%04d-%02d-%02d", y, m, d)
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false }
        return runCatching {
            val dt = sdf.parse(formatted) ?: return ""
            if (sdf.format(dt) != formatted) "" else formatted
        }.getOrDefault("")
    }

    private fun countryLabelOf(raw: String?): String {
        val s = raw?.trim().orEmpty()
        if (s.isEmpty()) return ""
        val lastSeg = s.split(',').lastOrNull()?.trim().orEmpty()
        if (lastSeg in US_STATE_ABBR) return "美国"
        val lower = lastSeg.lowercase(Locale.ROOT)
        COUNTRY_CN_MAP[lower]?.let { return it }
        return lastSeg.ifBlank { s }
    }

    private fun draftTripleOf(raw: String?): Triple<Int, Int, Int> {
        val s = raw?.trim().orEmpty()
        if (s.isEmpty()) return Triple(0, 0, 0)
        val m = Regex("""(\d{4})\s*:\s*Rd\s*(\d+)\s*,\s*Pk\s*(\d+)""", RegexOption.IGNORE_CASE).find(s)
            ?: Regex("""(\d{4}).*Rd\s*(\d+).*Pk\s*(\d+)""", RegexOption.IGNORE_CASE).find(s)
            ?: return Triple(0, 0, 0)
        val y = m.groupValues[1].toIntOrNull() ?: return Triple(0, 0, 0)
        val r = m.groupValues[2].toIntOrNull() ?: 0
        val p = m.groupValues[3].toIntOrNull() ?: 0
        if (y !in 1940..2100 || r !in 1..10 || p !in 1..200) return Triple(0, 0, 0)
        return Triple(y, r, p)
    }

    private fun teamLogoHrefOf(teamObj: JSONObject?): String? {
        val arr = teamObj?.optJSONArray("logos") ?: return null
        var fallback: String? = null
        for (i in 0 until arr.length()) {
            val o = arr.objAt(i) ?: continue
            val href = o.optTextOrNull("href") ?: continue
            val relArr = o.optArr("rel")
            var hasDark = false
            var hasScoreboard = false
            var hasFullOrDefault = false
            if (relArr != null) {
                for (k in 0 until relArr.length()) {
                    val rel = relArr.optString(k, "").lowercase(Locale.ROOT)
                    if (rel == "dark") hasDark = true
                    if (rel == "scoreboard") hasScoreboard = true
                    if (rel == "full" || rel == "default") hasFullOrDefault = true
                }
            }
            if (!hasDark && !href.contains("-dark", ignoreCase = true)) {
                if (!hasScoreboard && hasFullOrDefault) return HupuHtml.toHttps(href)
                if (fallback == null && !hasScoreboard) fallback = HupuHtml.toHttps(href)
            }
        }
        return fallback
    }

    fun seasonAvgMapOf(item: JSONObject, names: List<String>, avgWhitelist: List<String>): Map<String, String> {
        val entryStats = item.optArr("stats") ?: return emptyMap()
        val out = LinkedHashMap<String, String>()
        for (key in avgWhitelist) {
            val idx = names.indexOf(key)
            if (idx < 0 || idx >= entryStats.length()) continue
            val v = entryStats.optString(idx, "").trim()
            if (v.isNotEmpty()) out[key] = v
        }
        return out
    }

    private fun isTotalsAvgRow(item: JSONObject): Boolean =
        item.optTextOrNull("teamId").isNullOrBlank() &&
            item.optText("teamSlug").contains("Totals", ignoreCase = true)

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
        for (i in 0 until statsArr.length()) {
            val item = statsArr.objAt(i) ?: continue
            val st = item.optArr("stats") ?: continue
            if (st.length() == 0) continue
            val y = item.optObj("season")?.optInt2("year", Int.MIN_VALUE) ?: Int.MIN_VALUE
            if (y > bestYear) bestYear = y
        }
        if (bestYear == Int.MIN_VALUE) return NbaPlayerSeasonAverages()
        val candidates = ArrayList<JSONObject>()
        for (i in 0 until statsArr.length()) {
            val item = statsArr.objAt(i) ?: continue
            val st = item.optArr("stats") ?: continue
            if (st.length() == 0) continue
            val y = item.optObj("season")?.optInt2("year", Int.MIN_VALUE) ?: Int.MIN_VALUE
            if (y == bestYear) candidates.add(item)
        }
        val entry = candidates.firstOrNull { isTotalsAvgRow(it) } ?: candidates.firstOrNull()
            ?: return NbaPlayerSeasonAverages()
        return buildSeasonAveragesOfEntry(entry, names)
    }

    private fun buildSeasonAveragesOfEntry(entry: JSONObject, names: List<String>): NbaPlayerSeasonAverages {
        val stats = LinkedHashMap(seasonAvgMapOf(entry, names, NBA_AVG_WHITELIST))
        val toVal = seasonAvgMapOf(entry, names, listOf("avgTurnovers")).values.firstOrNull()
            ?: seasonAvgMapOf(entry, names, listOf("turnovers")).values.firstOrNull()
        if (!toVal.isNullOrBlank()) stats["avgTurnovers"] = toVal
        return NbaPlayerSeasonAverages(
            seasonLabel = entry.optObj("season")?.optTextOrNull("displayName") ?: "",
            stats = stats,
        )
    }

    fun parseNbaPlayerSeasonAveragesMap(json: String): Map<Int, NbaPlayerSeasonAverages> {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyMap()
        val cats = root.optArr("categories") ?: return emptyMap()
        var avgCat: JSONObject? = null
        for (i in 0 until cats.length()) {
            val c = cats.objAt(i) ?: continue
            if (c.optText("name") == "averages") {
                avgCat = c
                break
            }
        }
        val c = avgCat ?: return emptyMap()
        val namesArr = c.optArr("names") ?: return emptyMap()
        val names = (0 until namesArr.length()).map { namesArr.optString(it, "") }
        val statsArr = c.optArr("statistics") ?: return emptyMap()
        val byYear = LinkedHashMap<Int, MutableList<JSONObject>>()
        for (i in 0 until statsArr.length()) {
            val item = statsArr.objAt(i) ?: continue
            val st = item.optArr("stats") ?: continue
            if (st.length() == 0) continue
            val y = item.optObj("season")?.optInt2("year", Int.MIN_VALUE) ?: Int.MIN_VALUE
            if (y == Int.MIN_VALUE || y <= 0) continue
            byYear.getOrPut(y) { ArrayList() }.add(item)
        }
        val out = LinkedHashMap<Int, NbaPlayerSeasonAverages>()
        for ((y, list) in byYear) {
            val entry = list.firstOrNull { isTotalsAvgRow(it) } ?: list.firstOrNull() ?: continue
            out[y] = buildSeasonAveragesOfEntry(entry, names)
        }
        return out
    }

    fun parseNbaPlayerCareerAverages(json: String): NbaPlayerSeasonAverages? {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return null
        val cats = root.optArr("categories") ?: return null
        val c = (0 until cats.length()).mapNotNull { cats.objAt(it) }.firstOrNull { it.optText("name") == "averages" } ?: return null
        val namesArr = c.optArr("names") ?: return null
        val names = (0 until namesArr.length()).map { namesArr.optString(it, "") }
        val statsArr = c.optArr("statistics") ?: return null
        val byYear = LinkedHashMap<Int, MutableList<JSONObject>>()
        for (i in 0 until statsArr.length()) {
            val item = statsArr.objAt(i) ?: continue
            val st = item.optArr("stats") ?: continue
            if (st.length() == 0) continue
            val y = item.optObj("season")?.optInt2("year", Int.MIN_VALUE) ?: Int.MIN_VALUE
            if (y == Int.MIN_VALUE || y <= 0) continue
            byYear.getOrPut(y) { ArrayList() }.add(item)
        }
        val row = buildCareerSummaryRow(root, aNames = names, byYear = byYear) ?: return null
        return NbaPlayerSeasonAverages(seasonLabel = "生涯", stats = row.stats).takeIf { it.stats.isNotEmpty() }
    }

    fun parseNbaPlayerCareerSeasons(json: String): List<NbaPlayerCareerSeason> = runCatching {
        val root = JSONObject(json)
        val cats = root.optArr("categories") ?: return emptyList()
        var avgCat: JSONObject? = null
        for (i in 0 until cats.length()) {
            val c = cats.objAt(i) ?: continue
            if (c.optText("name") == "averages") {
                avgCat = c
                break
            }
        }
        val c = avgCat ?: return emptyList()
        val namesArr = c.optArr("names") ?: return emptyList()
        val names = (0 until namesArr.length()).map { namesArr.optString(it, "") }
        val statsArr = c.optArr("statistics") ?: return emptyList()
        val byYear = sortedMapOf<Int, MutableList<JSONObject>>(reverseOrder())
        for (i in 0 until statsArr.length()) {
            val item = statsArr.objAt(i) ?: continue
            val st = item.optArr("stats") ?: continue
            if (st.length() == 0) continue
            val y = item.optObj("season")?.optInt2("year", 0) ?: 0
            if (y <= 0) continue
            byYear.getOrPut(y) { ArrayList() }.add(item)
        }
        val out = ArrayList<NbaPlayerCareerSeason>()
        for ((year, group) in byYear) {
            val total = group.firstOrNull { isTotalsAvgRow(it) }
            if (total != null) {
                val stats = seasonAvgMapOf(total, names, NBA_AVG_WHITELIST)
                if (stats.isNotEmpty()) {
                    out.add(
                        NbaPlayerCareerSeason(
                            seasonLabel = total.optObj("season")?.optTextOrNull("displayName") ?: "",
                            seasonYear = year,
                            isTotal = true,
                            stats = stats,
                        )
                    )
                }
            } else {
                val row = group.firstOrNull { !it.optTextOrNull("teamId").isNullOrBlank() } ?: group.first()
                val tid = row.optTextOrNull("teamId").orEmpty()
                val slug = row.optTextOrNull("teamSlug").orEmpty()
                val teamKey = TeamDirectory.keyForInLeague("basketball/nba", slug)
                    ?: TeamDirectory.keyForInLeague("basketball/nba", slug.replace('-', ' '))
                var cn = TeamDirectory.cnNameForKey(teamKey)
                if (cn.isNullOrBlank()) {
                    val tail = slug.split('-').lastOrNull().orEmpty()
                    if (tail.isNotBlank() && !tail.equals("totals", ignoreCase = true)) {
                        cn = TeamDirectory.cnNameForEnglish(tail, "basketball/nba")
                    }
                }
                if (cn.isNullOrBlank()) {
                    val tail = slug.split('-').lastOrNull().orEmpty()
                    cn = if (tail.isNotBlank() && !tail.equals("totals", ignoreCase = true)) tail else ""
                }
                val stats = seasonAvgMapOf(row, names, NBA_AVG_WHITELIST)
                if (stats.isNotEmpty()) {
                    out.add(
                        NbaPlayerCareerSeason(
                            seasonLabel = row.optObj("season")?.optTextOrNull("displayName") ?: "",
                            seasonYear = year,
                            teamEspnId = tid,
                            teamNameCn = cn,
                            isTotal = false,
                            stats = stats,
                        )
                    )
                }
            }
        }
        val careerRow = buildCareerSummaryRow(root, aNames = names, byYear = byYear)
        if (careerRow != null) listOf(careerRow) + out else out
    }.getOrDefault(emptyList())

    private fun buildCareerSummaryRow(
        root: JSONObject,
        aNames: List<String>,
        byYear: Map<Int, List<JSONObject>>,
    ): NbaPlayerCareerSeason? {
        val cats = root.optArr("categories") ?: return null
        var totCat: JSONObject? = null
        for (i in 0 until cats.length()) {
            val c = cats.objAt(i) ?: continue
            if (c.optText("name") == "totals") {
                totCat = c
                break
            }
        }
        val tc = totCat ?: return null
        val tNamesArr = tc.optArr("names") ?: return null
        val tNames = (0 until tNamesArr.length()).map { tNamesArr.optString(it, "") }
        val tArr = tc.optArr("statistics") ?: return null
        val tRows = ArrayList<JSONObject>()
        for (i in 0 until tArr.length()) tArr.objAt(i)?.let { tRows.add(it) }
        if (tRows.isEmpty() || byYear.isEmpty()) return null

        fun statStr(row: JSONObject, ns: List<String>, key: String): String? {
            val idx = ns.indexOf(key)
            if (idx < 0) return null
            val v = row.optArr("stats")?.optString(idx, "")?.trim()
            return v?.takeIf { it.isNotBlank() && it != "—" }
        }
        fun statInt(row: JSONObject, ns: List<String>, key: String): Int =
            statStr(row, ns, key)?.toDoubleOrNull()?.toInt() ?: 0
        fun statDouble(row: JSONObject, ns: List<String>, key: String): Double? =
            statStr(row, ns, key)?.replace("%", "")?.toDoubleOrNull()
        fun statPair(row: JSONObject, ns: List<String>, key: String): Pair<Long, Long>? {
            val raw = statStr(row, ns, key) ?: return null
            val parts = raw.split('-')
            if (parts.size != 2) return null
            val m = parts[0].trim().toLongOrNull() ?: return null
            val a = parts[1].trim().toLongOrNull() ?: return null
            if (m < 0 || a < 0) return null
            return m to a
        }
        fun matchTotRow(aRow: JSONObject, used: MutableSet<Int>): Int {
            val y = aRow.optObj("season")?.optInt2("year", 0) ?: 0
            val slug = aRow.optTextOrNull("teamSlug").orEmpty()
            val tid = aRow.optTextOrNull("teamId").orEmpty()
            for (k in tRows.indices) {
                if (k in used) continue
                val t = tRows[k]
                val ty = t.optObj("season")?.optInt2("year", 0) ?: 0
                if (ty != y) continue
                val tslug = t.optTextOrNull("teamSlug").orEmpty()
                val ttid = t.optTextOrNull("teamId").orEmpty()
                if (slug.isNotBlank() && tslug == slug) return k
                if (tid.isNotBlank() && ttid == tid) return k
                if (tid.isBlank() && ttid.isBlank() && tslug.contains("totals", ignoreCase = true)) return k
            }
            return -1
        }

        var gpSum = 0
        var ptsSum = 0.0
        var rebSum = 0.0
        var astSum = 0.0
        var stlSum = 0.0
        var blkSum = 0.0
        var fgmSum = 0L
        var fgaSum = 0L
        var tpmSum = 0L
        var tpaSum = 0L
        var ftmSum = 0L
        var ftaSum = 0L
        var minWeighted = 0.0
        var minGp = 0
        val usedTot = HashSet<Int>()

        for ((_, group) in byYear) {
            val totalRow = group.firstOrNull { isTotalsAvgRow(it) }
            val rows = if (totalRow != null) listOf(totalRow) else group
            for (ar in rows) {
                val gp = statInt(ar, aNames, "gamesPlayed")
                if (gp <= 0) continue
                gpSum += gp
                val minV = statDouble(ar, aNames, "avgMinutes")
                if (minV != null && minV > 0.0) {
                    minWeighted += minV * gp
                    minGp += gp
                }
                val tk = matchTotRow(ar, usedTot)
                if (tk >= 0) {
                    usedTot.add(tk)
                    val tr = tRows[tk]
                    ptsSum += statInt(tr, tNames, "points")
                    rebSum += statInt(tr, tNames, "totalRebounds")
                    astSum += statInt(tr, tNames, "assists")
                    stlSum += statInt(tr, tNames, "steals")
                    blkSum += statInt(tr, tNames, "blocks")
                    statPair(tr, tNames, "fieldGoalsMade-fieldGoalsAttempted")?.let { fgmSum += it.first; fgaSum += it.second }
                    statPair(tr, tNames, "threePointFieldGoalsMade-threePointFieldGoalsAttempted")?.let { tpmSum += it.first; tpaSum += it.second }
                    statPair(tr, tNames, "freeThrowsMade-freeThrowsAttempted")?.let { ftmSum += it.first; ftaSum += it.second }
                } else {
                    ptsSum += (statDouble(ar, aNames, "avgPoints") ?: 0.0) * gp
                    rebSum += (statDouble(ar, aNames, "avgRebounds") ?: 0.0) * gp
                    astSum += (statDouble(ar, aNames, "avgAssists") ?: 0.0) * gp
                    stlSum += (statDouble(ar, aNames, "avgSteals") ?: 0.0) * gp
                    blkSum += (statDouble(ar, aNames, "avgBlocks") ?: 0.0) * gp
                    val fgP = statPair(ar, aNames, "avgFieldGoalsMade-avgFieldGoalsAttempted")
                    if (fgP != null) { fgmSum += fgP.first; fgaSum += fgP.second }
                }
            }
        }
        if (gpSum <= 0) return null
        fun f1(v: Double): String = String.format(java.util.Locale.US, "%.1f", v)
        val map = linkedMapOf(
            "gamesPlayed" to gpSum.toString(),
            "avgMinutes" to if (minGp > 0) f1(minWeighted / minGp) else "—",
            "avgPoints" to f1(ptsSum / gpSum),
            "avgRebounds" to f1(rebSum / gpSum),
            "avgAssists" to f1(astSum / gpSum),
            "fieldGoalPct" to if (fgaSum > 0) f1(fgmSum * 100.0 / fgaSum) else "—",
            "threePointFieldGoalPct" to if (tpaSum > 0) f1(tpmSum * 100.0 / tpaSum) else "—",
            "freeThrowPct" to if (ftaSum > 0) f1(ftmSum * 100.0 / ftaSum) else "—",
            "avgSteals" to f1(stlSum / gpSum),
            "avgBlocks" to f1(blkSum / gpSum),
        )
        return NbaPlayerCareerSeason(
            seasonLabel = "生涯",
            seasonYear = 0,
            teamEspnId = "",
            teamNameCn = "",
            isTotal = true,
            stats = map,
            isCareer = true,
        )
    }

    fun nbaSeasonYearForStats(json: String): Int = runCatching {
        val root = JSONObject(json)
        val cats = root.optArr("categories") ?: return 0
        var best = 0
        for (i in 0 until cats.length()) {
            val c = cats.objAt(i) ?: continue
            if (c.optText("name") != "averages") continue
            val arr = c.optArr("statistics") ?: continue
            for (k in 0 until arr.length()) {
                val item = arr.objAt(k) ?: continue
                val y = item.optObj("season")?.optInt2("year", 0) ?: 0
                if (y > best) best = y
            }
        }
        best
    }.getOrDefault(0)

    private val CORE_RANK_WHITELIST = setOf(
        "avgPoints", "avgRebounds", "avgAssists", "fieldGoalPct", "threePointFieldGoalPct", "freeThrowPct",
    )

    fun parseNbaPlayerCoreRanks(json: String): Map<String, Int> {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyMap()
        val cats = root.optObj("splits")?.optArr("categories") ?: return emptyMap()
        val out = LinkedHashMap<String, Int>()
        for (i in 0 until cats.length()) {
            val c = cats.objAt(i) ?: continue
            val stats = c.optArr("stats") ?: continue
            for (j in 0 until stats.length()) {
                val s = stats.objAt(j) ?: continue
                val name = s.optText("name")
                if (name !in CORE_RANK_WHITELIST) continue
                val rawRank = s.opt("rank")
                val rank = when (rawRank) {
                    is Number -> rawRank.toInt()
                    is String -> rawRank.toIntOrNull() ?: 0
                    else -> 0
                }
                if (rank > 0) out[name] = rank
            }
        }
        return out
    }

    fun parseNbaPlayerAveragesRanks(json: String): Map<String, Int> {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyMap()
        val a = root.optObj("athlete") ?: root
        val arr = a.optObj("statsSummary")?.optArr("statistics") ?: return emptyMap()
        val allowed = setOf("avgPoints", "avgRebounds", "avgAssists", "fieldGoalPct", "threePointFieldGoalPct", "freeThrowPct")
        val out = LinkedHashMap<String, Int>()
        for (i in 0 until arr.length()) {
            val o = arr.objAt(i) ?: continue
            val name = o.optText("name")
            val rawRank = o.opt("rank")
            val rank = when (rawRank) {
                is Number -> rawRank.toInt()
                is String -> rawRank.toIntOrNull() ?: 0
                else -> 0
            }
            if (name in allowed && rank > 0) out[name] = rank
        }
        return out
    }

    fun parseNbaPlayerGameLog(json: String, limit: Int = 20, seasonBlockKeyword: String = "Regular Season"): List<NbaPlayerGameLogItem> {
        if (limit <= 0) return emptyList()
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyList()
        val labelsArr = root.optArr("labels") ?: return emptyList()
        val labels = (0 until labelsArr.length()).map { labelsArr.optString(it, "") }
        if (labels.isEmpty()) return emptyList()
        val stArr = root.optArr("seasonTypes") ?: return emptyList()
        var chosen: JSONObject? = null
        for (i in 0 until stArr.length()) {
            val st = stArr.objAt(i) ?: continue
            val dn = st.optText("displayName")
            if (dn.contains(seasonBlockKeyword, ignoreCase = true)) {
                if (seasonBlockKeyword == "Regular Season" && dn.contains("Play In", ignoreCase = true)) continue
                chosen = st
                break
            }
        }
        if (chosen == null && seasonBlockKeyword == "Regular Season") {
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
                if (meta != null) {
                    val teamObj = meta.optObj("team")
                    val oppObj = meta.optObj("opponent")
                    val allStarAbbrs = setOf("STRIPES", "STARS", "WORLD", "USA", "EAST", "WEST")
                    val tAbbr = teamObj?.optText("abbreviation").orEmpty().trim().uppercase(Locale.ROOT)
                    val oAbbr = oppObj?.optText("abbreviation").orEmpty().trim().uppercase(Locale.ROOT)
                    val allStarHit = teamObj?.optBoolean("isAllStar", false) == true ||
                        oppObj?.optBoolean("isAllStar", false) == true ||
                        tAbbr in allStarAbbrs ||
                        oAbbr in allStarAbbrs ||
                        meta.optText("eventNote").orEmpty().contains("All-Star", ignoreCase = true)
                    if (allStarHit) continue
                }
                val gameDateMs = parseIsoTimeMs(meta?.optTextOrNull("gameDate"))
                val atVs = meta?.optText("atVs").orEmpty()
                val isHome = atVs.equals("vs", ignoreCase = true)
                val gr = meta?.optText("gameResult").orEmpty().trim().uppercase(Locale.ROOT)
                val scoreRaw = meta?.optText("score").orEmpty().trim()
                val hInt = meta?.opt("homeTeamScore")?.let { if (it == JSONObject.NULL) null else leadingScoreInt(it.toString()) }
                val aInt = meta?.opt("awayTeamScore")?.let { if (it == JSONObject.NULL) null else leadingScoreInt(it.toString()) }
                var ownScore: Int? = null
                var oppScore: Int? = null
                if (hInt != null && aInt != null) {
                    ownScore = if (isHome) hInt else aInt
                    oppScore = if (isHome) aInt else hInt
                } else {
                    val sm = Regex("""(\d+)\s*[-–—]\s*(\d+)""").find(scoreRaw)
                    val sa = sm?.groupValues?.getOrNull(1)?.toIntOrNull()
                    val sb = sm?.groupValues?.getOrNull(2)?.toIntOrNull()
                    if (sa != null && sb != null) {
                        when {
                            gr.startsWith("W") -> { ownScore = maxOf(sa, sb); oppScore = minOf(sa, sb) }
                            gr.startsWith("L") -> { ownScore = minOf(sa, sb); oppScore = maxOf(sa, sb) }
                            else -> { ownScore = sa; oppScore = sb }
                        }
                    }
                }
                val scoreText = if (ownScore != null && oppScore != null) "$ownScore-$oppScore" else ""
                val resultTag = when {
                    gr.startsWith("W") -> "胜"
                    gr.startsWith("L") -> "负"
                    else -> ""
                }

                val opp = meta?.optObj("opponent")
                val oppDisplay = opp?.optTextOrNull("displayName")
                val oppAbbr = opp?.optTextOrNull("abbreviation") ?: ""
                val oppCnById = TeamDirectory.keyForNbaEspnTeamId(opp?.optTextOrNull("id"))
                    ?.let { TeamDirectory.cnNameForKey(it) }
                    ?.takeIf { it.isNotBlank() }
                val oppCn = oppCnById ?: run {
                    val oppKey = TeamDirectory.teamKeyFromEspn("basketball/nba", oppDisplay, oppAbbr, null, oppAbbr)
                        ?: TeamDirectory.keyForInLeague("basketball/nba", oppDisplay)
                    TeamDirectory.cnNameForKey(oppKey)
                        ?: TeamDirectory.cnNameForEnglish(oppDisplay, "basketball/nba")
                        ?: TeamDirectory.cnNameForEnglish(oppAbbr, "basketball/nba")
                        ?: oppAbbr.ifBlank { oppDisplay.orEmpty() }
                }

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
                        stl = statByLabel("STL")?.toIntOrNull() ?: 0,
                        homeTeamId = meta?.optTextOrNull("homeTeamId").orEmpty(),
                        awayTeamId = meta?.optTextOrNull("awayTeamId").orEmpty(),
                        homeScoreInt = hInt,
                        awayScoreInt = aInt,
                        teamEspnId = meta?.optObj("team")?.optText("id").orEmpty(),
                    )
                )
            }
        }
        return out.sortedByDescending { it.gameDateMs }.take(limit)
    }

    fun isExpectedGameLogSeason(raw: String, seasonYear: Int?): Boolean {
        if (seasonYear == null || seasonYear <= 0) return true
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return false
        val filters = root.optArr("filters") ?: return true
        for (i in 0 until filters.length()) {
            val f = filters.objAt(i) ?: continue
            if (f.optText("name") == "season") {
                val v = f.optText("value").trim()
                return v.isEmpty() || v == seasonYear.toString()
            }
        }
        return true
    }

    fun parsePlayerShotsFromSummary(json: String, athleteId: String): List<ShotPoint> {
        if (athleteId.isBlank() || !athleteId.all { it.isDigit() }) return emptyList()
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyList()
        val eventId = root.optObj("header")?.optTextOrNull("id") ?: root.optTextOrNull("id")
        if (eventId.isNullOrBlank()) return emptyList()
        val plays = root.optArr("plays") ?: return emptyList()
        val seenIds = HashSet<String>()
        val out = ArrayList<ShotPoint>()
        for (i in 0 until plays.length()) {
            val p = plays.objAt(i) ?: continue
            if (!p.optBoolean("shootingPlay", false)) continue
            val pa = p.optInt("pointsAttempted", 0)
            if (pa != 2 && pa != 3) continue
            val parts = p.optArr("participants") ?: continue
            val p0 = parts.optJSONObject(0) ?: continue
            val aid = p0.optObj("athlete")?.optText("id").orEmpty()
            if (aid != athleteId) continue
            val c = p.optObj("coordinate") ?: continue
            val x = c.opt("x")?.toString()?.toFloatOrNull() ?: continue
            val y = c.opt("y")?.toString()?.toFloatOrNull() ?: continue
            if (!x.isFinite() || !y.isFinite()) continue
            if (x < -3f || x > 53f || y < -5f || y > 47f) continue
            val pid = p.optText("id")
            if (pid.isNotEmpty() && !seenIds.add(pid)) continue
            out.add(
                ShotPoint(
                    x = x,
                    y = y,
                    made = p.optBoolean("scoringPlay", false),
                    threePoint = pa == 3,
                ),
            )
        }
        return out
    }

    fun parseMatchTeamShots(json: String): Pair<List<ShotPoint>, List<ShotPoint>> {
        val empty = Pair(emptyList<ShotPoint>(), emptyList<ShotPoint>())
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return empty
        val comps = root.optObj("header")?.optArr("competitions") ?: return empty
        val comp0 = comps.objAt(0) ?: return empty
        val competitors = comp0.optArr("competitors") ?: return empty
        var hid: String? = null
        var aid: String? = null
        for (i in 0 until competitors.length()) {
            val c = competitors.objAt(i) ?: continue
            val tid = c.optObj("team")?.optTextOrNull("id") ?: continue
            when (c.optText("homeAway")) {
                "home" -> if (hid == null) hid = tid
                "away" -> if (aid == null) aid = tid
            }
        }
        val homeId = hid ?: return empty
        val awayId = aid ?: return empty
        if (homeId.isBlank() || awayId.isBlank()) return empty
        val plays = root.optArr("plays") ?: return empty
        val seenIds = HashSet<String>()
        val homeShots = ArrayList<ShotPoint>()
        val awayShots = ArrayList<ShotPoint>()
        for (i in 0 until plays.length()) {
            val p = plays.objAt(i) ?: continue
            if (!p.optBoolean("shootingPlay", false)) continue
            val pa = p.optInt("pointsAttempted", 0)
            if (pa != 2 && pa != 3) continue
            val c = p.optObj("coordinate") ?: continue
            val x = c.opt("x")?.toString()?.toFloatOrNull() ?: continue
            val y = c.opt("y")?.toString()?.toFloatOrNull() ?: continue
            if (!x.isFinite() || !y.isFinite()) continue
            if (x < -3f || x > 53f || y < -5f || y > 47f) continue
            val pid = p.optText("id")
            if (pid.isNotEmpty() && !seenIds.add(pid)) continue
            val tid = p.optObj("team")?.optText("id").orEmpty()
            val sp = ShotPoint(
                x = x,
                y = y,
                made = p.optBoolean("scoringPlay", false),
                threePoint = pa == 3,
            )
            when (tid) {
                homeId -> homeShots.add(sp)
                awayId -> awayShots.add(sp)
            }
        }
        return Pair(homeShots, awayShots)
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
                    headshotUrl = PlayerAvatarLogic.resolve(p.optObj("headshot")?.optTextOrNull("href"), id),
                    age = p.optInt("age", 0).let { if (it > 0) it else 0 },
                    injuryStatus = p.optJSONArray("injuries")?.optJSONObject(0)?.optText("status").orEmpty(),
                )
            )
        }
        return out
    }

    private val NBA_DIVISION_CN = mapOf(
        "Atlantic Division" to "大西洋赛区",
        "Central Division" to "中部赛区",
        "Southeast Division" to "东南赛区",
        "Northwest Division" to "西北赛区",
        "Pacific Division" to "太平洋赛区",
        "Southwest Division" to "西南赛区",
    )

    fun parseTeamRosterMeta(json: String): Triple<String, String, String> = runCatching {
        val root = JSONObject(json)
        val coachObj = root.optJSONArray("coach")?.optJSONObject(0)
        val fl = listOf(coachObj?.optTextOrNull("firstName").orEmpty(), coachObj?.optTextOrNull("lastName").orEmpty())
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .trim()
        val coachName = fl.ifBlank { coachObj?.optTextOrNull("displayName").orEmpty() }

        val teamObj = root.optJSONObject("team")
        val summary = teamObj?.optTextOrNull("standingSummary").orEmpty()
        val divEn = if (summary.contains(" in ")) summary.substringAfter(" in ").trim() else summary.trim()
        val divCn = NBA_DIVISION_CN[divEn].orEmpty()
        val abbr = teamObj?.optTextOrNull("abbreviation").orEmpty()
        Triple(coachName, divCn, abbr)
    }.getOrDefault(Triple("", "", ""))

    fun parseNbaTeamRosterBundle(json: String): TeamRosterBundle {
        val meta = parseTeamRosterMeta(json)
        return TeamRosterBundle(
            coachName = meta.first,
            divisionLabel = meta.second,
            abbr = meta.third,
            players = parseNbaTeamRoster(json),
        )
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
                    statusState = statusObj?.optTextOrNull("state").orEmpty(),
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
                    statusState = statusObj?.optTextOrNull("state").orEmpty(),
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
        val statusState = statusType?.optTextOrNull("state").orEmpty()
        val headerHasStatus = statusType != null && (statusName.isNotBlank() || statusState.isNotBlank())
        val headerCompleted = !statusName.contains("CANCEL") && !statusName.contains("POSTPONED") &&
            (statusType?.optBool2("completed", false) == true || statusState == "post" ||
                statusName.startsWith("STATUS_FINAL") || statusName == "STATUS_FULL_TIME")
        val isCompleted = if (headerHasStatus) headerCompleted else matchCompleted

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
                    val hLs = linescoresOf(homeC)
                    val aLs = linescoresOf(awayC)
                    val lastPeriod = maxOf(4, hLs.size, aLs.size, dedup.lastOrNull()?.period ?: 4)
                    val targetMin = if (lastPeriod <= 4) lastPeriod * 12.0 else 48.0 + (lastPeriod - 4) * 5.0
                    val finalHomePct = when {
                        finalHomeScore > finalAwayScore -> 100.0
                        finalHomeScore < finalAwayScore -> 0.0
                        else -> 50.0
                    }
                    if (dedup.isNotEmpty() && dedup.last().minute >= targetMin - 0.0005) {
                        val last = dedup.last()
                        dedup[dedup.lastIndex] = last.copy(
                            minute = targetMin,
                            homePct = finalHomePct,
                            awayScore = finalAwayScore,
                            homeScore = finalHomeScore,
                            period = lastPeriod,
                            clock = "0.0",
                            text = "比赛结束",
                        )
                    } else {
                        dedup.add(
                            WinProbPoint(
                                minute = targetMin,
                                homePct = finalHomePct,
                                awayScore = finalAwayScore,
                                homeScore = finalHomeScore,
                                period = lastPeriod,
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
            isCompleted = isCompleted,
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
                val statusCn = EspnMatchMapping.injuryStatusCn(rawStatus)
                val det = inj.optObj("details")
                val detailText = EspnMatchMapping.injuryDetailCn(
                    side = det?.optText("side").orEmpty(),
                    location = det?.optText("location").orEmpty(),
                    detail = det?.optText("detail").orEmpty(),
                    typeName = det?.optText("type").orEmpty(),
                )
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
