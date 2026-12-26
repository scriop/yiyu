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
            ts.put(
                JSONArray().put(t.key).put(t.label).put(t.homeText).put(t.awayText).put(t.homeVal).put(t.awayVal)
                    .put(t.homeOreb ?: JSONObject.NULL).put(t.awayOreb ?: JSONObject.NULL)
                    .put(t.homeDreb ?: JSONObject.NULL).put(t.awayDreb ?: JSONObject.NULL)
                    .put(t.homeDetail ?: JSONObject.NULL).put(t.awayDetail ?: JSONObject.NULL),
            )
        }
        root.put("teamStats", ts)

        val injArr = JSONArray()
        for (t in s.injuries) {
            val list = JSONArray()
            for (it in t.items) {
                list.put(
                    JSONObject()
                        .put("n", it.athleteName)
                        .put("s", it.statusCn)
                        .put("d", it.detailText)
                        .put("r", it.returnDateLabel)
                        .put("aid", it.athleteId)
                        .put("pos", it.positionAbbr)
                        .put("hs", it.headshotUrl ?: JSONObject.NULL)
                )
            }
            injArr.put(JSONObject().put("id", t.teamEspnId).put("ha", t.isHome).put("list", list))
        }
        root.put("injuries", injArr)
        root.put("seasonSeriesSummary", s.seasonSeriesSummary)
        val ssArr = JSONArray()
        for (g in s.seasonSeriesItems) {
            ssArr.put(
                JSONObject()
                    .put("d", g.dateMs)
                    .put("dl", g.dateLabel)
                    .put("hid", g.homeTeamId)
                    .put("aid", g.awayTeamId)
                    .put("hs", g.homeScore)
                    .put("as", g.awayScore)
                    .put("ha", g.homeAbbr)
                    .put("aa", g.awayAbbr)
            )
        }
        root.put("seasonSeriesItems", ssArr)
        s.gameInfo?.let { g ->
            root.put(
                "gameInfo",
                JSONObject()
                    .put("venueName", g.venueName)
                    .put("cityText", g.cityText)
                    .put("attendance", g.attendance ?: JSONObject.NULL)
                    .put("officialsText", g.officialsText)
            )
        }
        root.put("homeLeaders", leadersJson(s.homeLeaders))
        root.put("awayLeaders", leadersJson(s.awayLeaders))
        root.put("homeTeamEspnId", s.homeTeamEspnId)
        root.put("awayTeamEspnId", s.awayTeamEspnId)
        root.put("completed", s.isCompleted)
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
                        homeOreb = if (a.length() > 6 && !a.isNull(6)) a.optDouble(6) else null,
                        awayOreb = if (a.length() > 7 && !a.isNull(7)) a.optDouble(7) else null,
                        homeDreb = if (a.length() > 8 && !a.isNull(8)) a.optDouble(8) else null,
                        awayDreb = if (a.length() > 9 && !a.isNull(9)) a.optDouble(9) else null,
                        homeDetail = if (a.length() > 10 && !a.isNull(10)) a.optString(10, "").ifBlank { null } else null,
                        awayDetail = if (a.length() > 11 && !a.isNull(11)) a.optString(11, "").ifBlank { null } else null,
                    )
                )
            }
        }

        val injuries = ArrayList<TeamInjuries>()
        val injArr = root.optJSONArray("injuries")
        if (injArr != null) {
            for (i in 0 until injArr.length()) {
                val o = injArr.optJSONObject(i) ?: continue
                val items = ArrayList<InjuryItem>()
                val list = o.optJSONArray("list")
                if (list != null) {
                    for (j in 0 until list.length()) {
                        val jo = list.optJSONObject(j) ?: continue
                        items.add(
                            InjuryItem(
                                athleteName = jo.optString("n", ""),
                                statusCn = jo.optString("s", ""),
                                detailText = jo.optString("d", ""),
                                returnDateLabel = jo.optString("r", ""),
                                athleteId = jo.optString("aid", ""),
                                positionAbbr = jo.optString("pos", ""),
                                headshotUrl = if (jo.isNull("hs")) null else jo.optString("hs", "").ifBlank { null },
                            )
                        )
                    }
                }
                injuries.add(TeamInjuries(teamEspnId = o.optString("id", ""), isHome = o.optBoolean("ha", false), items = items))
            }
        }
        val seasonSeriesSummary = root.optString("seasonSeriesSummary", "")
        val seasonSeriesItems = ArrayList<SeasonSeriesGame>()
        val ssArr = root.optJSONArray("seasonSeriesItems")
        if (ssArr != null) {
            for (i in 0 until ssArr.length()) {
                val o = ssArr.optJSONObject(i) ?: continue
                seasonSeriesItems.add(
                    SeasonSeriesGame(
                        dateMs = o.optLong("d", 0L),
                        dateLabel = o.optString("dl", ""),
                        homeTeamId = o.optString("hid", ""),
                        awayTeamId = o.optString("aid", ""),
                        homeScore = o.optInt("hs", 0),
                        awayScore = o.optInt("as", 0),
                        homeAbbr = o.optString("ha", ""),
                        awayAbbr = o.optString("aa", ""),
                    )
                )
            }
        }
        val gameInfo = root.optJSONObject("gameInfo")?.let { o ->
            GameInfoExtra(
                venueName = o.optString("venueName", ""),
                cityText = o.optString("cityText", ""),
                attendance = if (!o.has("attendance") || o.isNull("attendance")) null else o.optLong("attendance").takeIf { it > 0L },
                officialsText = o.optString("officialsText", ""),
            )
        }
        val homeLeaders = leadersFromJson(root.optJSONObject("homeLeaders"))
        val awayLeaders = leadersFromJson(root.optJSONObject("awayLeaders"))

        if (
            pts.isEmpty() && modelPred == null && plays.isEmpty() && boxes.isEmpty() &&
            teamStats.isEmpty() && injuries.isEmpty() && seasonSeriesSummary.isBlank() && seasonSeriesItems.isEmpty() &&
            gameInfo == null && homeLeaders == null && awayLeaders == null
        ) {
            return null
        }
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
            injuries = injuries,
            seasonSeriesSummary = seasonSeriesSummary,
            seasonSeriesItems = seasonSeriesItems,
            gameInfo = gameInfo,
            homeLeaders = homeLeaders,
            awayLeaders = awayLeaders,
            homeTeamEspnId = root.optString("homeTeamEspnId", ""),
            awayTeamEspnId = root.optString("awayTeamEspnId", ""),
            isCompleted = root.optBoolean("completed", false),
        )
    }.getOrNull()

    private fun gameItemJson(it: GameLeaderItem?): Any {
        if (it == null) return JSONObject.NULL
        return JSONObject()
            .put("id", it.athleteId)
            .put("en", it.nameEn)
            .put("cn", it.nameCn)
            .put("j", it.jersey)
            .put("hs", it.headshotUrl ?: JSONObject.NULL)
            .put("v", it.valueText)
            .put("sub", it.subStatsText)
    }

    private fun gameItemFromJson(raw: Any?): GameLeaderItem? {
        if (raw == null || raw == JSONObject.NULL) return null
        if (raw is String) {
            val idx = raw.lastIndexOf(' ')
            if (idx <= 0 || idx >= raw.length - 1) return null
            val name = raw.substring(0, idx)
            return GameLeaderItem(nameEn = name, nameCn = name, valueText = raw.substring(idx + 1))
        }
        val o = raw as? JSONObject ?: return null
        val en = o.optString("en", "")
        val valueText = o.optString("v", "")
        if (en.isBlank() || valueText.isBlank()) return null
        return GameLeaderItem(
            athleteId = o.optString("id", ""),
            nameEn = en,
            nameCn = o.optString("cn", "").ifBlank { en },
            jersey = o.optString("j", ""),
            headshotUrl = if (o.isNull("hs")) null else o.optString("hs", "").ifBlank { null },
            valueText = valueText,
            subStatsText = o.optString("sub", ""),
        )
    }

    private fun leadersJson(t: TeamLeaders?): JSONObject? {
        if (t == null) return null
        return JSONObject()
            .put("id", t.teamEspnId)
            .put("ha", t.isHome)
            .put("p", gameItemJson(t.points))
            .put("r", gameItemJson(t.rebounds))
            .put("a", gameItemJson(t.assists))
    }

    private fun leadersFromJson(o: JSONObject?): TeamLeaders? {
        if (o == null) return null
        val tl = TeamLeaders(
            teamEspnId = o.optString("id", ""),
            isHome = o.optBoolean("ha", false),
            points = gameItemFromJson(o.opt("p")),
            rebounds = gameItemFromJson(o.opt("r")),
            assists = gameItemFromJson(o.opt("a")),
        )
        return if (tl.isEmpty) null else tl
    }

    private fun strList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).map { arr.optString(it, "") }
    }
}
