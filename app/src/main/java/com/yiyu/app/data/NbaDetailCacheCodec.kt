package com.yiyu.app.data

import org.json.JSONArray
import org.json.JSONObject

internal object NbaDetailCacheCodec {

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
                    .put("headshotUrl", p.headshotUrl ?: JSONObject.NULL),
            )
        }
        val avgStats = JSONObject()
        for ((k, v) in d.averages.stats) avgStats.put(k, v)
        root.put("averages", JSONObject().put("seasonLabel", d.averages.seasonLabel).put("stats", avgStats))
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
                    .put("minText", g.minText),
            )
        }
        root.put("recentGames", games)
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
            )
        }
        val ao = root.optJSONObject("averages")
        val avgStats = LinkedHashMap<String, String>()
        ao?.optJSONObject("stats")?.let { so ->
            val keys = so.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = so.optString(k, "").trim()
                if (k.isNotBlank() && v.isNotEmpty()) avgStats[k] = v
            }
        }
        val averages = NbaPlayerSeasonAverages(
            seasonLabel = ao?.optString("seasonLabel", "").orEmpty(),
            stats = avgStats,
        )
        val games = ArrayList<NbaPlayerGameLogItem>()
        val ga = root.optJSONArray("recentGames")
        if (ga != null) {
            for (i in 0 until ga.length()) {
                val g = ga.optJSONObject(i) ?: continue
                games.add(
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
                    )
                )
            }
        }
        if (profile == null && averages.stats.isEmpty() && games.isEmpty()) null
        else NbaPlayerDetail(profile = profile, averages = averages, recentGames = games)
    }.getOrNull()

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
}
