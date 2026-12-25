package com.yiyu.app.data

import org.json.JSONArray
import org.json.JSONObject

internal object NbaDetailCacheCodec {

    private fun stringMapToJson(map: Map<String, String>): JSONObject {
        val o = JSONObject()
        for ((k, v) in map) if (k.isNotBlank()) o.put(k, v)
        return o
    }

    private fun stringMapFromJson(o: JSONObject?): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        o?.let {
            val keys = it.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = it.optString(k, "").trim()
                if (k.isNotBlank() && v.isNotEmpty()) out[k] = v
            }
        }
        return out
    }

    fun playerDetailToJson(d: NbaPlayerDetail): String {
        val root = JSONObject()
        d.profile?.let { p ->
            root.put(
                "profile",
                JSONObject()
                    .put("athleteId", p.athleteId)
                    .put("nameEn", p.nameEn)
                    .put("jersey", p.jersey)
                    .put("position", p.position)
                    .put("heightText", p.heightText)
                    .put("weightText", p.weightText)
                    .put("teamEspnId", p.teamEspnId)
                    .put("teamNameCn", p.teamNameCn)
                    .put("headshotUrl", p.headshotUrl ?: JSONObject.NULL)
                    .put("age", p.age)
                    .put("experienceYears", p.experienceYears)
                    .put("birthDate", p.birthDate)
                    .put("countryLabel", p.countryLabel)
                    .put("draftYear", p.draftYear)
                    .put("draftRound", p.draftRound)
                    .put("draftPick", p.draftPick)
                    .put("teamLogoUrl", p.teamLogoUrl ?: JSONObject.NULL)
                    .put("injuryStatus", p.injuryStatus),
            )
        }
        root.put("averages", JSONObject().put("seasonLabel", d.averages.seasonLabel).put("stats", stringMapToJson(d.averages.stats)))
        val games = JSONArray()
        for (g in d.recentGames) {
            games.put(
                JSONObject()
                    .put("eventId", g.eventId)
                    .put("gameDateMs", g.gameDateMs)
                    .put("dateLabel", g.dateLabel)
                    .put("isHome", g.isHome)
                    .put("opponentNameCn", g.opponentNameCn)
                    .put("opponentAbbr", g.opponentAbbr)
                    .put("resultTag", g.resultTag)
                    .put("ownScore", g.ownScore ?: JSONObject.NULL)
                    .put("oppScore", g.oppScore ?: JSONObject.NULL)
                    .put("scoreText", g.scoreText)
                    .put("pts", g.pts)
                    .put("reb", g.reb)
                    .put("ast", g.ast)
                    .put("fgText", g.fgText)
                    .put("minText", g.minText)
                    .put("stl", g.stl)
                    .put("homeTeamId", g.homeTeamId)
                    .put("awayTeamId", g.awayTeamId)
                    .put("homeScoreInt", g.homeScoreInt ?: JSONObject.NULL)
                    .put("awayScoreInt", g.awayScoreInt ?: JSONObject.NULL)
                    .put("teamEspnId", g.teamEspnId),
            )
        }
        root.put("recentGames", games)
        val ranks = JSONObject()
        for ((k, v) in d.averagesRanks) ranks.put(k, v)
        root.put("averagesRanks", ranks)
        val career = JSONArray()
        for (c in d.careerSeasons) {
            career.put(
                JSONObject()
                    .put("seasonLabel", c.seasonLabel)
                    .put("seasonYear", c.seasonYear)
                    .put("teamEspnId", c.teamEspnId)
                    .put("teamNameCn", c.teamNameCn)
                    .put("isTotal", c.isTotal)
                    .put("stats", stringMapToJson(c.stats))
                    .put("isCareer", c.isCareer),
            )
        }
        root.put("careerSeasons", career)
        return root.toString()
    }

    fun playerDetailFromJson(raw: String): NbaPlayerDetail? = runCatching {
        val root = JSONObject(raw)
        val po = root.optJSONObject("profile")
        val profile = po?.let { o ->
            NbaPlayerProfile(
                athleteId = o.optString("athleteId", ""),
                nameEn = o.optString("nameEn", ""),
                jersey = o.optString("jersey", ""),
                position = o.optString("position", ""),
                heightText = EspnMatchMapping.heightToMetricCm(o.optString("heightText", "")),
                weightText = EspnMatchMapping.weightToMetricKg(o.optString("weightText", "")),
                teamEspnId = o.optString("teamEspnId", ""),
                teamNameCn = o.optString("teamNameCn", ""),
                headshotUrl = if (o.isNull("headshotUrl")) null else o.optString("headshotUrl", "").ifBlank { null },
                age = o.optInt("age", 0).let { if (it > 0) it else 0 },
                experienceYears = o.optInt("experienceYears", 0).let { if (it > 0) it else 0 },
                birthDate = o.optString("birthDate", ""),
                countryLabel = o.optString("countryLabel", ""),
                draftYear = o.optInt("draftYear", 0),
                draftRound = o.optInt("draftRound", 0),
                draftPick = o.optInt("draftPick", 0),
                teamLogoUrl = if (o.isNull("teamLogoUrl")) null else o.optString("teamLogoUrl", "").ifBlank { null },
                injuryStatus = o.optString("injuryStatus", ""),
            )
        }
        val ao = root.optJSONObject("averages")
        val averages = NbaPlayerSeasonAverages(
            seasonLabel = ao?.optString("seasonLabel", "").orEmpty(),
            stats = stringMapFromJson(ao?.optJSONObject("stats")),
        )
        val games = ArrayList<NbaPlayerGameLogItem>()
        val ga = root.optJSONArray("recentGames")
        if (ga != null) {
            for (i in 0 until ga.length()) {
                val g = ga.optJSONObject(i) ?: continue
                games.add(
                    repairGameLogScore(
                        NbaPlayerGameLogItem(
                            eventId = g.optString("eventId", ""),
                            gameDateMs = g.optLong("gameDateMs", 0L),
                            dateLabel = g.optString("dateLabel", ""),
                            isHome = g.optBoolean("isHome", false),
                            opponentNameCn = g.optString("opponentNameCn", ""),
                            opponentAbbr = g.optString("opponentAbbr", ""),
                            resultTag = g.optString("resultTag", ""),
                            ownScore = if (g.isNull("ownScore")) null else g.optInt("ownScore"),
                            oppScore = if (g.isNull("oppScore")) null else g.optInt("oppScore"),
                            scoreText = g.optString("scoreText", ""),
                            pts = g.optInt("pts", 0),
                            reb = g.optInt("reb", 0),
                            ast = g.optInt("ast", 0),
                            fgText = g.optString("fgText", "—"),
                            minText = g.optString("minText", "—"),
                            stl = g.optInt("stl", 0),
                            homeTeamId = g.optString("homeTeamId", ""),
                            awayTeamId = g.optString("awayTeamId", ""),
                            homeScoreInt = if (g.isNull("homeScoreInt")) null else g.optInt("homeScoreInt"),
                            awayScoreInt = if (g.isNull("awayScoreInt")) null else g.optInt("awayScoreInt"),
                            teamEspnId = g.optString("teamEspnId", ""),
                        ),
                    )
                )
            }
        }
        val ranks = LinkedHashMap<String, Int>()
        root.optJSONObject("averagesRanks")?.let { ro ->
            val keys = ro.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = ro.optInt(k, 0)
                if (k.isNotBlank() && v > 0) ranks[k] = v
            }
        }
        val career = ArrayList<NbaPlayerCareerSeason>()
        val ca = root.optJSONArray("careerSeasons")
        if (ca != null) {
            for (i in 0 until ca.length()) {
                val co = ca.optJSONObject(i) ?: continue
                career.add(
                    NbaPlayerCareerSeason(
                        seasonLabel = co.optString("seasonLabel", ""),
                        seasonYear = co.optInt("seasonYear", 0),
                        teamEspnId = co.optString("teamEspnId", ""),
                        teamNameCn = co.optString("teamNameCn", ""),
                        isTotal = co.optBoolean("isTotal", false),
                        stats = stringMapFromJson(co.optJSONObject("stats")),
                        isCareer = co.optBoolean("isCareer", false),
                    ),
                )
            }
        }
        if (profile == null && averages.stats.isEmpty() && games.isEmpty() && career.isEmpty()) null
        else NbaPlayerDetail(
            profile = profile,
            averages = averages,
            recentGames = games,
            averagesRanks = ranks,
            careerSeasons = career,
        )
    }.getOrNull()

    fun ranksToJson(ranks: Map<String, Int>): String {
        val o = JSONObject()
        for ((k, v) in ranks) {
            if (k in setOf("avgPoints", "avgRebounds", "avgAssists", "fieldGoalPct", "threePointFieldGoalPct", "freeThrowPct") && v > 0) {
                o.put(k, v)
            }
        }
        return o.toString()
    }

    fun ranksFromJson(raw: String): Map<String, Int> = runCatching {
        val o = JSONObject(raw)
        val out = LinkedHashMap<String, Int>()
        val keys = o.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = o.optInt(k, 0)
            if (v > 0) out[k] = v
        }
        out
    }.getOrDefault(emptyMap())

    private fun repairGameLogScore(g: NbaPlayerGameLogItem): NbaPlayerGameLogItem {
        val h = g.homeScoreInt
        val a = g.awayScoreInt
        if ((g.ownScore != null && g.oppScore != null) || h == null || a == null || h < 0 || a < 0) return g
        val own = if (g.isHome) h else a
        val opp = if (g.isHome) a else h
        return g.copy(ownScore = own, oppScore = opp, scoreText = "$own-$opp")
    }

    fun shotPointsToJson(list: List<ShotPoint>): String {
        val arr = JSONArray()
        for (p in list) {
            if (!p.x.isFinite() || !p.y.isFinite()) continue
            arr.put(
                JSONObject()
                    .put("x", p.x.toDouble())
                    .put("y", p.y.toDouble())
                    .put("m", p.made)
                    .put("t", p.threePoint),
            )
        }
        return arr.toString()
    }

    fun shotPointsFromJson(raw: String): List<ShotPoint> = runCatching {
        val arr = JSONArray(raw)
        val out = ArrayList<ShotPoint>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.isNull("x") || o.isNull("y")) continue
            val x = o.optDouble("x", Double.NaN).toFloat()
            val y = o.optDouble("y", Double.NaN).toFloat()
            if (!x.isFinite() || !y.isFinite()) continue
            out.add(
                ShotPoint(
                    x = x,
                    y = y,
                    made = o.optBoolean("m", false),
                    threePoint = o.optBoolean("t", false),
                ),
            )
        }
        out
    }.getOrDefault(emptyList())

    fun rosterToJson(list: List<NbaRosterPlayer>): String {
        val arr = JSONArray()
        for (p in list) {
            arr.put(
                JSONObject()
                    .put("athleteId", p.athleteId)
                    .put("nameEn", p.nameEn)
                    .put("jersey", p.jersey)
                    .put("positionAbbr", p.positionAbbr)
                    .put("positionName", p.positionName)
                    .put("heightText", p.heightText)
                    .put("weightText", p.weightText)
                    .put("headshotUrl", p.headshotUrl ?: JSONObject.NULL),
            )
        }
        return arr.toString()
    }

    fun rosterFromJson(raw: String): List<NbaRosterPlayer>? = runCatching {
        val arr = JSONArray(raw)
        val out = ArrayList<NbaRosterPlayer>()
        for (i in 0 until arr.length()) {
            val p = arr.optJSONObject(i) ?: continue
            out.add(
                NbaRosterPlayer(
                    athleteId = p.optString("athleteId", ""),
                    nameEn = p.optString("nameEn", ""),
                    jersey = p.optString("jersey", ""),
                    positionAbbr = p.optString("positionAbbr", ""),
                    positionName = p.optString("positionName", ""),
                    heightText = EspnMatchMapping.heightToMetricCm(p.optString("heightText", "")),
                    weightText = EspnMatchMapping.weightToMetricKg(p.optString("weightText", "")),
                    headshotUrl = if (p.isNull("headshotUrl")) null else p.optString("headshotUrl", "").ifBlank { null },
                )
            )
        }
        out
    }.getOrNull()

    fun averagesToJson(a: NbaPlayerSeasonAverages): String {
        val stats = JSONObject()
        for ((k, v) in a.stats) {
            if (k.isNotBlank() && v.isNotEmpty()) stats.put(k, v)
        }
        return JSONObject().put("seasonLabel", a.seasonLabel).put("stats", stats).toString()
    }

    fun averagesFromJson(raw: String): NbaPlayerSeasonAverages = runCatching {
        val root = JSONObject(raw)
        val avgStats = LinkedHashMap<String, String>()
        root.optJSONObject("stats")?.let { so ->
            val keys = so.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = so.optString(k, "").trim()
                if (k.isNotBlank() && v.isNotEmpty()) avgStats[k] = v
            }
        }
        NbaPlayerSeasonAverages(
            seasonLabel = root.optString("seasonLabel", "").orEmpty(),
            stats = avgStats,
        )
    }.getOrDefault(NbaPlayerSeasonAverages())

    fun rosterBundleToJson(b: TeamRosterBundle): String {
        val arr = JSONArray()
        for (p in b.players) {
            arr.put(
                JSONObject()
                    .put("athleteId", p.athleteId)
                    .put("nameEn", p.nameEn)
                    .put("jersey", p.jersey)
                    .put("positionAbbr", p.positionAbbr)
                    .put("positionName", p.positionName)
                    .put("heightText", p.heightText)
                    .put("weightText", p.weightText)
                    .put("headshotUrl", p.headshotUrl ?: JSONObject.NULL)
                    .put("age", p.age)
                    .put("injuryStatus", p.injuryStatus),
            )
        }
        return JSONObject()
            .put("coachName", b.coachName)
            .put("divisionLabel", b.divisionLabel)
            .put("abbr", b.abbr)
            .put("players", arr)
            .toString()
    }

    fun rosterBundleFromJson(raw: String): TeamRosterBundle? = runCatching {
        val root = JSONObject(raw)
        val coachName = root.optString("coachName", "")
        val arr = root.optJSONArray("players")
        val players = ArrayList<NbaRosterPlayer>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val p = arr.optJSONObject(i) ?: continue
                players.add(
                    NbaRosterPlayer(
                        athleteId = p.optString("athleteId", ""),
                        nameEn = p.optString("nameEn", ""),
                        jersey = p.optString("jersey", ""),
                        positionAbbr = p.optString("positionAbbr", ""),
                        positionName = p.optString("positionName", ""),
                        heightText = EspnMatchMapping.heightToMetricCm(p.optString("heightText", "")),
                        weightText = EspnMatchMapping.weightToMetricKg(p.optString("weightText", "")),
                        headshotUrl = if (p.isNull("headshotUrl")) null else p.optString("headshotUrl", "").ifBlank { null },
                        age = p.optInt("age", 0).let { if (it > 0) it else 0 },
                        injuryStatus = p.optString("injuryStatus", ""),
                    )
                )
            }
        }
        if (players.isEmpty() && coachName.isBlank()) null
        else TeamRosterBundle(
            coachName = coachName,
            divisionLabel = root.optString("divisionLabel", ""),
            abbr = root.optString("abbr", ""),
            players = players,
        )
    }.getOrNull()
}
