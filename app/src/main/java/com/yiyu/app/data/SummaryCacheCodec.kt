package com.yiyu.app.data

import org.json.JSONArray
import org.json.JSONObject

object SummaryCacheCodec {

    fun toJson(s: WinProbSummary): String {
        val root = JSONObject()
        root.put("eventId", s.eventId)
        val pts = JSONArray()
        for (p in s.points) {
            pts.put(
                JSONArray().put(p.minute).put(p.homePct).put(p.awayScore).put(p.homeScore)
                    .put(p.period).put(p.clock).put(p.text)
            )
        }
        root.put("points", pts)
        val plays = JSONArray()
        for (p in s.plays) {
            plays.put(JSONArray().put(p.period).put(p.clock).put(p.text).put(p.awayScore).put(p.homeScore))
        }
        root.put("plays", plays)
        s.modelPrediction?.let { m ->
            root.put("modelPred", JSONObject().put("hp", m.homePct).put("ap", m.awayPct))
        }
        root.put("fhs", s.finalHomeScore ?: JSONObject.NULL)
        root.put("fas", s.finalAwayScore ?: JSONObject.NULL)
        root.put("hls", JSONArray(s.homeLinescores))
        root.put("als", JSONArray(s.awayLinescores))
        val boxes = JSONArray()
        for (b in s.playerBoxes) {
            val bo = JSONObject()
                .put("id", b.teamEspnId)
                .put("n", b.teamName)
                .put("l", b.teamLogoUrl ?: JSONObject.NULL)
                .put("ha", b.homeAway)
                .put("c", JSONArray(b.columns))
                .put("tot", JSONArray(b.totals))
            val pa = JSONArray()
            for (p in b.players) {
                pa.put(
                    JSONArray()
                        .put(p.athleteId).put(p.name).put(p.jersey)
                        .put(p.headshotUrl ?: JSONObject.NULL)
                        .put(if (p.starter) 1 else 0).put(if (p.didNotPlay) 1 else 0)
                        .put(JSONArray(p.stats))
                        .put(p.nameCn ?: JSONObject.NULL)
                )
            }
            bo.put("p", pa)
            boxes.put(bo)
        }
        root.put("boxes", boxes)
        val ts = JSONArray()
        for (t in s.teamStats) {
            ts.put(JSONArray().put(t.key).put(t.label).put(t.homeText).put(t.awayText).put(t.homeVal).put(t.awayVal))
        }
        root.put("teamStats", ts)
        return root.toString()
    }

    fun fromJson(raw: String): WinProbSummary? = runCatching {
        val root = JSONObject(raw)
        val pts = ArrayList<WinProbPoint>()
        val pa = root.optJSONArray("points")
        if (pa != null) {
            for (i in 0 until pa.length()) {
                val a = pa.optJSONArray(i) ?: continue
                if (a.length() < 7) continue
                pts.add(
                    WinProbPoint(
                        minute = a.optDouble(0),
                        homePct = a.optDouble(1),
                        awayScore = a.optInt(2),
                        homeScore = a.optInt(3),
                        period = a.optInt(4),
                        clock = a.optString(5, ""),
                        text = a.optString(6, ""),
                    )
                )
            }
        }
        val plays = ArrayList<PlayEvent>()
        val pla = root.optJSONArray("plays")
        if (pla != null) {
            for (i in 0 until pla.length()) {
                val a = pla.optJSONArray(i) ?: continue
                if (a.length() < 5) continue
                plays.add(
                    PlayEvent(
                        period = a.optInt(0, 1),
                        clock = a.optString(1, ""),
                        text = a.optString(2, ""),
                        awayScore = a.optInt(3, 0),
                        homeScore = a.optInt(4, 0),
                    )
                )
            }
        }
        val mpObj = root.optJSONObject("modelPred")
        val modelPred = mpObj?.let { o ->
            if (!o.has("hp") || !o.has("ap")) null else PregameProb(homePct = o.optDouble("hp"), awayPct = o.optDouble("ap"))
        }
        val hls = ArrayList<Int>()
        val hlsa = root.optJSONArray("hls")
        if (hlsa != null) for (i in 0 until hlsa.length()) hls.add(hlsa.optInt(i))
        val als = ArrayList<Int>()
        val alsa = root.optJSONArray("als")
        if (alsa != null) for (i in 0 until alsa.length()) als.add(alsa.optInt(i))

        val boxes = ArrayList<TeamBoxScore>()
        val ba = root.optJSONArray("boxes")
        if (ba != null) {
            for (i in 0 until ba.length()) {
                val bo = ba.optJSONObject(i) ?: continue
                val cols = strList(bo.optJSONArray("c"))
                val totals = strList(bo.optJSONArray("tot"))
                val players = ArrayList<TeamBoxPlayer>()
                val pa = bo.optJSONArray("p")
                if (pa != null) {
                    for (j in 0 until pa.length()) {
                        val a = pa.optJSONArray(j) ?: continue
                        if (a.length() < 7) continue
                        players.add(
                            TeamBoxPlayer(
                                athleteId = a.optString(0, ""),
                                name = a.optString(1, ""),
                                jersey = a.optString(2, ""),
                                headshotUrl = if (a.isNull(3)) null else a.optString(3, "").ifBlank { null },
                                starter = a.optInt(4) == 1,
                                didNotPlay = a.optInt(5) == 1,
                                stats = strList(a.optJSONArray(6)),
                                nameCn = if (a.length() > 7 && !a.isNull(7)) a.optString(7, "").ifBlank { null } else null,
                            )
                        )
                    }
                }
                boxes.add(
                    TeamBoxScore(
                        teamEspnId = bo.optString("id", ""),
                        teamName = bo.optString("n", ""),
                        teamLogoUrl = if (bo.isNull("l")) null else bo.optString("l", "").ifBlank { null },
                        homeAway = bo.optString("ha", ""),
                        columns = cols,
                        players = players,
                        totals = totals,
                    )
                )
            }
        }

        val teamStats = ArrayList<TeamStatItem>()
        val tsa = root.optJSONArray("teamStats")
        if (tsa != null) {
            for (i in 0 until tsa.length()) {
                val a = tsa.optJSONArray(i) ?: continue
                if (a.length() < 6) continue
                teamStats.add(
                    TeamStatItem(
                        key = a.optString(0, ""),
                        label = a.optString(1, ""),
                        homeText = a.optString(2, ""),
                        awayText = a.optString(3, ""),
                        homeVal = a.optDouble(4),
                        awayVal = a.optDouble(5),
                    )
                )
            }
        }

        if (pts.isEmpty() && modelPred == null && plays.isEmpty() && boxes.isEmpty()) return null
        val fhs = if (root.isNull("fhs")) null else root.optInt("fhs")
        val fas = if (root.isNull("fas")) null else root.optInt("fas")
        WinProbSummary(
            eventId = root.optString("eventId"),
            points = pts,
            plays = plays,
            modelPrediction = modelPred,
            finalHomeScore = fhs,
            finalAwayScore = fas,
            homeLinescores = hls,
            awayLinescores = als,
            playerBoxes = boxes,
            teamStats = teamStats,
        )
    }.getOrNull()

    private fun strList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).map { arr.optString(it, "") }
    }
}
