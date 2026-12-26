package com.yiyu.app

import com.yiyu.app.data.AthleteSeasonStat
import com.yiyu.app.data.EspnMatchMapping
import com.yiyu.app.data.WinProbMath
import com.yiyu.app.data.parser.EspnParser
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class MatchPreviewIterationTest {

    @Test
    fun parseTeamCoreStatsReadsSplitsCategoriesByName() {
        fun cat(name: String, vararg pairs: Pair<String, Double>) = JSONObject()
            .put("name", name)
            .put(
                "stats",
                JSONArray().apply {
                    pairs.forEach { (k, v) ->
                        put(JSONObject().put("name", k).put("value", v).put("displayValue", v.toString()))
                    }
                }
            )
        val json = JSONObject()
            .put(
                "splits",
                JSONObject().put(
                    "categories",
                    JSONArray()
                        .put(cat("defensive", "avgBlocks" to 5.7, "avgSteals" to 10.2))
                        .put(cat("general", "avgRebounds" to 41.8))
                        .put(cat("offensive", "avgPoints" to 117.1, "fieldGoalPct" to 48.0, "avgAssists" to 24.5))
                )
            )
            .toString()
        val s = EspnParser.parseTeamCoreStats(json, "13")
        assertEquals("13", s.teamEspnId)
        assertEquals(117.1, s.avgPoints!!, 0.001)
        assertEquals(48.0, s.fieldGoalPct!!, 0.001)
        assertEquals(41.8, s.avgRebounds!!, 0.001)
        assertEquals(24.5, s.avgAssists!!, 0.001)
        assertEquals(5.7, s.avgBlocks!!, 0.001)
        assertEquals(10.2, s.avgSteals!!, 0.001)
        assertTrue(s.hasAny)
        assertNull(s.avgPointsAgainst)
    }

    private fun schedEvent(id: String, isoDate: String, homeId: String, homeScore: Int?, awayId: String, awayScore: Int?, state: String, completed: Boolean): JSONObject {
        fun scoreObj(v: Int?) = if (v == null) JSONObject.NULL else JSONObject().put("value", v.toDouble()).put("displayValue", v.toString())
        return JSONObject()
            .put("id", id)
            .put("date", isoDate)
            .put(
                "competitions",
                JSONArray().put(
                    JSONObject()
                        .put("date", isoDate)
                        .put("status", JSONObject().put("type", JSONObject().put("name", if (completed) "STATUS_FINAL" else if (state == "in") "STATUS_IN_PROGRESS" else "STATUS_SCHEDULED").put("state", state).put("completed", completed)))
                        .put(
                            "competitors",
                            JSONArray()
                                .put(JSONObject().put("id", homeId).put("homeAway", "home").put("score", scoreObj(homeScore)).put("team", JSONObject().put("id", homeId).put("abbreviation", "ATL").put("shortDisplayName", "Hawks")))
                                .put(JSONObject().put("id", awayId).put("homeAway", "away").put("score", scoreObj(awayScore)).put("team", JSONObject().put("id", awayId).put("abbreviation", "HOU").put("shortDisplayName", "Rockets")))
                        )
                )
            )
    }

    @Test
    fun parseTeamLastGamesPicksLast5CompletedWinnerScoreFirstAndVsAt() {
        val arr = JSONArray()
            .put(schedEvent("g1", "2026-12-13T01:00:00Z", "1", 118, "19", 100, "post", true))
            .put(schedEvent("g2", "2026-12-15T01:00:00Z", "1", 101, "19", 133, "post", true))
            .put(schedEvent("g3", "2026-12-18T01:00:00Z", "19", 108, "1", 111, "post", true))
            .put(schedEvent("g4", "2026-12-22T01:00:00Z", "19", 107, "1", 96, "post", true))
            .put(schedEvent("g5", "2026-12-24T01:00:00Z", "1", 97, "19", 124, "post", true))
            .put(schedEvent("pre1", "2026-12-26T01:00:00Z", "1", 0, "19", 0, "pre", false))
            .put(schedEvent("live1", "2026-12-25T01:00:00Z", "1", 50, "19", 60, "in", false))
        val list = EspnParser.parseTeamLastGames(JSONObject().put("events", arr).toString(), "1", 5)
        assertEquals(5, list.size)
        assertEquals(listOf("g5", "g4", "g3", "g2", "g1"), list.map { it.eventId })

        val last = list[0]
        assertTrue(last.isHome)
        assertEquals(97, last.ownScore)
        assertEquals(124, last.oppScore)
        assertFalse(last.isWin)
        assertEquals("L", last.resultPrefix)
        assertEquals("124-97", last.resultScoreText)

        val awayWin = list[2]
        assertFalse(awayWin.isHome)
        assertEquals(111, awayWin.ownScore)
        assertEquals(108, awayWin.oppScore)
        assertTrue(awayWin.isWin)
        assertEquals("W", awayWin.resultPrefix)
        assertEquals("111-108", awayWin.resultScoreText)
        assertEquals("12-18", list[2].dateLabel.replace("/", "-"))
    }

    private fun poolStat(teamId: String, athId: String, name: String, vararg kv: Pair<String, String>): AthleteSeasonStat =
        AthleteSeasonStat(
            athleteId = athId,
            name = name,
            teamKey = null,
            teamAbbr = "T",
            teamNameCn = "T",
            teamLogoUrl = null,
            headshotUrl = null,
            stats = mapOf(*kv),
            teamEspnId = teamId,
        )

    @Test
    fun buildTeamSeasonLeadersSelectsPerTeamMaxByEspnIdAndFormatsSubStats() {
        val pts = listOf(
            poolStat("13", "a1", "Luka Doncic", "avgPoints" to "36.0", "fieldGoalPct" to "45.7", "freeThrowPct" to "85.3"),
            poolStat("13", "a2", "Other Laker", "avgPoints" to "20.1", "fieldGoalPct" to "40.0"),
            poolStat("1", "b1", "Trae Young", "avgPoints" to "24.0", "fieldGoalPct" to "45.0", "freeThrowPct" to "88.6"),
        )
        val reb = listOf(
            poolStat("13", "c1", "Center Laker", "avgRebounds" to "11.2", "avgMinutes" to "34.5"),
            poolStat("1", "c2", "Center Hawks", "avgRebounds" to "8.8", "avgMinutes" to "32.0"),
        )
        val ast = listOf(
            poolStat("13", "a1", "Luka Doncic", "avgAssists" to "7.8", "avgTurnovers" to "4.9", "avgMinutes" to "35.9"),
            poolStat("1", "b1", "Trae Young", "avgAssists" to "10.2", "avgTurnovers" to "3.8", "avgMinutes" to "34.0"),
        )
        val tl = EspnParser.buildTeamSeasonLeaders("13", pts, reb, ast, mapOf("a1" to "77", "c1" to "14"))
        assertEquals("36.0", tl.points!!.valueText)
        assertEquals("45.7 FG%, 85.3 FT%", tl.points!!.subStatsText)
        assertEquals("77", tl.points!!.jersey)
        assertEquals("11.2", tl.rebounds!!.valueText)
        assertEquals("7.8", tl.assists!!.valueText)

        val ta = EspnParser.buildTeamSeasonLeaders("1", pts, reb, ast, emptyMap())
        assertEquals("b1", ta.points!!.athleteId)
        assertEquals("24.0", ta.points!!.valueText)
        assertEquals("", ta.points!!.jersey)
        assertEquals("c2", ta.rebounds!!.athleteId)
        assertEquals("b1", ta.assists!!.athleteId)
    }

    @Test
    fun realAthleteStatsFixtureProvidesTeamEspnIdForPoolMatching() {
        val raw = javaClass.classLoader!!.getResourceAsStream("fixtures/espn_athlete_stats_pts.json")!!
            .bufferedReader(Charsets.UTF_8).readText()
        val list = EspnParser.parseAthleteSeasonStats(raw)
        assertTrue(list.isNotEmpty())
        assertTrue(list.all { it.teamEspnId.isNotBlank() })
        val firstTeam = list.first().teamEspnId
        val tl = EspnParser.buildTeamSeasonLeaders(firstTeam, list, list, list)
        assertEquals(firstTeam, tl.teamEspnId)
        assertEquals(firstTeam, tl.points?.let { p -> list.firstOrNull { it.athleteId == p.athleteId }?.teamEspnId })
    }

    @Test
    fun playerDisplayNameNormalOrderAndEightCharCap() {
        assertEquals("卢卡·东契奇", EspnMatchMapping.playerDisplayName("卢卡·东契奇"))
        assertEquals("勒布朗·詹姆斯", EspnMatchMapping.playerDisplayName("勒布朗·詹姆斯"))
        assertEquals("LeBron James", EspnMatchMapping.playerDisplayName("LeBron James"))
        assertEquals("吕冈茨·多尔特", EspnMatchMapping.playerDisplayName("吕冈茨·多尔特", maxLen = 8))
        val longCn = EspnMatchMapping.playerDisplayName("谢伊·吉尔杰斯·亚历山大", maxLen = 8)
        assertEquals(8, longCn.length)
        assertTrue(longCn.startsWith("谢伊"))
        assertTrue(longCn.endsWith("…"))

        val en = EspnMatchMapping.playerDisplayName("Luguentz Dort", maxLen = 8)
        assertEquals(8, en.length)
        assertTrue(en.startsWith("Luguent"))
        assertEquals("", EspnMatchMapping.playerDisplayName(null))
    }

    @Test
    fun injuryReturnShortAndSeasonYearAndReplayJumps() {
        assertEquals("首场交锋 12/25", EspnMatchMapping.seriesEmptyLeadText("Series starts 12/25"))
        assertEquals("首场交锋 1/3", EspnMatchMapping.seriesEmptyLeadText("series starts 1/3"))
        assertEquals("赛季交锋", EspnMatchMapping.seriesEmptyLeadText(""))
        assertEquals("两队本赛季尚未交手，第一场比赛时间是 12月28日 07:00", EspnMatchMapping.seasonSeriesEmptyHint(1798412400000L))
        assertEquals("两队本赛季尚未交手", EspnMatchMapping.seasonSeriesEmptyHint(0L))
        assertEquals("12月28日", com.yiyu.app.ui.components.formatMonthDayCn(1798412400000L))
        assertEquals("1月6日", com.yiyu.app.ui.components.formatMonthDayCn(1767628800000L))
        assertEquals("3月15日", EspnMatchMapping.formatInjuryReturnShort("2099-03-15"))
        assertEquals("待定", EspnMatchMapping.formatInjuryReturnShort(""))
        assertEquals("待定", EspnMatchMapping.formatInjuryReturnShort(null))
        assertEquals("待定", EspnMatchMapping.formatInjuryReturnShort("2099-13-40"))

        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        assertEquals(2027, EspnParser.nbaSeasonYearFor(fmt.parse("2026-12-25T00:00:00Z")!!.time))
        assertEquals(2027, EspnParser.nbaSeasonYearFor(fmt.parse("2027-01-15T00:00:00Z")!!.time))
        assertEquals(2027, EspnParser.nbaSeasonYearFor(fmt.parse("2027-06-20T00:00:00Z")!!.time))
        assertEquals(2028, EspnParser.nbaSeasonYearFor(fmt.parse("2027-10-20T00:00:00Z")!!.time))

        assertEquals(listOf("Q1", "Q2", "Q3", "Q4 决胜时刻"), WinProbMath.REPLAY_JUMP_TARGETS.map { it.first })
        assertEquals("Q1", WinProbMath.activeReplayJumpLabel(0.0))
        assertEquals("Q2", WinProbMath.activeReplayJumpLabel(12.0))
        assertEquals("Q3", WinProbMath.activeReplayJumpLabel(24.0))
        assertNull(WinProbMath.activeReplayJumpLabel(38.0))
        assertEquals("Q4 决胜时刻", WinProbMath.activeReplayJumpLabel(43.0))
        assertNull(WinProbMath.activeReplayJumpLabel(48.0))

        assertEquals(17, com.yiyu.app.data.MatchFilterLogic.dateWindowStartAfterSwipe(14, 29, forward = true, step = 3, windowSize = 5))
        assertEquals(24, com.yiyu.app.data.MatchFilterLogic.dateWindowStartAfterSwipe(22, 29, forward = true, step = 3, windowSize = 5))
        assertEquals(0, com.yiyu.app.data.MatchFilterLogic.dateWindowStartAfterSwipe(2, 29, forward = false, step = 3, windowSize = 5))
    }

    @Test
    fun seasonCompareBarMathAndSevenDayWindow() {
        assertEquals(0.5f, EspnMatchMapping.seasonCompareShare(110.0, 110.0), 0.0001f)
        assertEquals(0.6f, EspnMatchMapping.seasonCompareShare(120.0, 80.0), 0.0001f)
        assertEquals(0.5f, EspnMatchMapping.seasonCompareShare(0.0, 0.0), 0.0001f)
        assertEquals(0.0f, EspnMatchMapping.seasonCompareShare(null, 50.0), 0.0001f)

        // 命中率各自按 100% 刻度，不互相按较大值归一
        assertEquals(0.45f, EspnMatchMapping.seasonPctHalfFill(45.0), 0.0001f)
        assertEquals(0.46f, EspnMatchMapping.seasonPctHalfFill(46.0), 0.0001f)
        assertEquals(1.0f, EspnMatchMapping.seasonPctHalfFill(120.0), 0.0001f)
        assertEquals(0.0f, EspnMatchMapping.seasonPctHalfFill(null), 0.0001f)

        // 一周窗口（7 天）翻页与边界钳制：29 天列表 maxStart = 22
        assertEquals(17, com.yiyu.app.data.MatchFilterLogic.dateWindowStartAfterSwipe(14, 29, forward = true, step = 3, windowSize = 7))
        assertEquals(22, com.yiyu.app.data.MatchFilterLogic.dateWindowStartAfterSwipe(20, 29, forward = true, step = 3, windowSize = 7))
        assertEquals(0, com.yiyu.app.data.MatchFilterLogic.dateWindowStartAfterSwipe(2, 29, forward = false, step = 3, windowSize = 7))
    }

    @Test
    fun spursAliasResolvesByLeagueAndNeverCrossesLeagueInNbaSchedule() {
        val td = com.yiyu.app.data.TeamDirectory
        assertNull(td.keyFor("Spurs"))
        assertNull(td.cnNameForEnglish("Spurs"))
        assertEquals("nba:SAS", td.keyForInLeague("basketball/nba", "Spurs"))
        assertEquals("epl:TOT", td.keyForInLeague("soccer/eng.1", "Spurs"))
        assertEquals("马刺", td.cnNameForEnglish("Spurs", "basketball/nba"))
        assertEquals("托特纳姆热刺", td.cnNameForEnglish("Spurs", "soccer/eng.1"))

        assertEquals("nba:SAS", td.teamKeyFromEspn("basketball/nba", "San Antonio Spurs", "Spurs", "San Antonio", "Spurs"))
        assertEquals("nba:SAS", td.teamKeyFromEspn("basketball/nba", null, "Spurs", null, "Spurs"))
        assertEquals("epl:TOT", td.teamKeyFromEspn("soccer/eng.1", "Tottenham Hotspur", "Spurs", null, "Spurs"))
        assertNull(td.teamKeyFromEspn("basketball/nba", null, null, null, "Tottenham Hotspur"))
        assertEquals("nba:SAS", td.keyFor("马刺"))
        assertEquals("马刺", td.cnNameForKey("nba:SAS"))

        fun game(id: String, iso: String, oppShort: String, oppFull: String, oppAbbr: String): JSONObject {
            val ownC = JSONObject().put("id", "1").put("homeAway", "home")
                .put("score", JSONObject().put("value", 110.0).put("displayValue", "110"))
                .put("team", JSONObject().put("id", "1").put("abbreviation", "ATL").put("shortDisplayName", "Hawks"))
            val oppC = JSONObject().put("id", "24").put("homeAway", "away")
                .put("score", JSONObject().put("value", 104.0).put("displayValue", "104"))
                .put("team", JSONObject().put("id", "24").put("abbreviation", oppAbbr).put("shortDisplayName", oppShort).put("displayName", oppFull).put("location", "San Antonio"))
            val status = JSONObject().put("type", JSONObject().put("name", "STATUS_FINAL").put("state", "post").put("completed", true))
            val comp = JSONObject().put("status", status).put("competitors", JSONArray().put(ownC).put(oppC))
            return JSONObject().put("id", id).put("date", iso).put("competitions", JSONArray().put(comp))
        }
        val schedJson = JSONObject().put("events", JSONArray()
            .put(game("gOld", "2026-12-10T00:00:00Z", "Celtics", "Boston Celtics", "BOS"))
            .put(game("gSpurs", "2026-12-20T00:00:00Z", "Spurs", "San Antonio Spurs", "SA"))
            .put(game("gNew", "2026-12-24T00:00:00Z", "Pistons", "Detroit Pistons", "DET"))
        ).toString()
        val last5 = EspnParser.parseTeamLastGames(schedJson, "1", 5)
        val spursGame = last5.first { it.eventId == "gSpurs" }
        assertEquals("马刺", spursGame.oppNameCn)
        assertTrue(last5.none { it.oppNameCn.contains("热刺") })

        val sbComp = JSONObject().put("competitors", JSONArray()
            .put(JSONObject().put("homeAway", "home").put("score", "110").put("team", JSONObject().put("id", "1").put("abbreviation", "ATL").put("displayName", "Atlanta Hawks").put("shortDisplayName", "Hawks").put("name", "Hawks").put("location", "Atlanta")))
            .put(JSONObject().put("homeAway", "away").put("score", "104").put("team", JSONObject().put("id", "24").put("abbreviation", "SA").put("displayName", "San Antonio Spurs").put("shortDisplayName", "Spurs").put("name", "Spurs").put("location", "San Antonio"))))
        val sbEv = JSONObject().put("id", "e1").put("date", "2026-12-28T00:00:00Z")
            .put("status", JSONObject().put("type", JSONObject().put("name", "STATUS_SCHEDULED")))
            .put("competitions", JSONArray().put(sbComp))
        val sbList = EspnParser.parseScoreboard(JSONObject().put("events", JSONArray().put(sbEv)).toString(), "basketball/nba")
        assertEquals(1, sbList.size)
        assertEquals("nba:SAS", sbList[0].awayKey)
        assertEquals("马刺", td.cnNameForKey(sbList[0].awayKey))
        assertEquals("马刺", td.cnNameForEnglish(sbList[0].awayName, "basketball/nba"))
    }

    @Test
    fun structuredSummaryLeadersAndInjuryExtrasRoundTrip() {
        val homeTeam = JSONObject().put("id", "1").put("abbreviation", "ATL")
        val awayTeam = JSONObject().put("id", "2").put("abbreviation", "BOS")
        val comps = JSONArray()
            .put(JSONObject().put("homeAway", "home").put("score", "110").put("team", homeTeam))
            .put(JSONObject().put("homeAway", "away").put("score", "100").put("team", awayTeam))
        val header = JSONObject().put("competitions", JSONArray().put(JSONObject().put("competitors", comps)))
        val ath = JSONObject()
            .put("id", "99")
            .put("displayName", "Test Player")
            .put("jersey", "7")
            .put("headshot", JSONObject().put("href", "https://a.espncdn.com/i/headshots/nba/players/full/99.png"))
        val leaderItem = JSONObject().put("displayValue", "27").put("summary", "7/11 FG, 9/9 FT").put("athlete", ath)
        val cat = JSONObject().put("name", "points").put("leaders", JSONArray().put(leaderItem))
        val teamLeaders = JSONObject().put("team", JSONObject().put("id", "1")).put("leaders", JSONArray().put(cat))
        val json = JSONObject().put("header", header).put("leaders", JSONArray().put(teamLeaders)).toString()
        val s = EspnParser.parseSummary(json, "e1", "basketball/nba")!!
        val p = s.homeLeaders!!.points!!
        assertEquals("99", p.athleteId)
        assertEquals("7", p.jersey)
        assertEquals("7/11 FG, 9/9 FT", p.subStatsText)
        val r = com.yiyu.app.data.SummaryCacheCodec.fromJson(com.yiyu.app.data.SummaryCacheCodec.toJson(s))!!
        assertEquals(s, r)
        assertFalse(json.contains("od" + "ds"))
        assertFalse(json.contains("pick" + "center"))
    }

    @Test
    fun teamScheduleEventsParseFullTeamScheduleWithCompStatusAndObjectScore() {
        fun teamObj(id: String, name: String, short: String, loc: String, abbr: String, logo: String) = JSONObject()
            .put("id", id).put("displayName", name).put("shortDisplayName", short)
            .put("location", loc).put("abbreviation", abbr)
            .put("logos", JSONArray().put(JSONObject().put("href", logo).put("rel", JSONArray().put("full"))))
        fun comp(id: String, homeAway: String, scoreObj: Any?, team: JSONObject) = JSONObject()
            .put("id", id).put("homeAway", homeAway).put("team", team)
            .apply { if (scoreObj != null) put("score", scoreObj) }
            .put("linescores", JSONArray().put(JSONObject().put("value", 28.0)))
        fun ev(id: String, iso: String, stName: String, state: String, c1: JSONObject, c2: JSONObject) = JSONObject()
            .put("id", id).put("date", iso)
            .put("competitions", JSONArray().put(
                JSONObject().put("date", iso)
                    .put("status", JSONObject().put("type", JSONObject().put("name", stName).put("state", state).put("shortDetail", if (state == "pre") "12/28" else "Final")))
                    .put("competitors", JSONArray().put(c1).put(c2))
            ))

        val atl = teamObj("1", "Atlanta Hawks", "Hawks", "Atlanta", "ATL", "https://a.espncdn.com/i/teamlogos/nba/500/atl.png")
        val sas = teamObj("24", "San Antonio Spurs", "Spurs", "San Antonio", "SA", "https://a.espncdn.com/i/teamlogos/nba/500/sa.png")
        val det = teamObj("8", "Detroit Pistons", "Pistons", "Detroit", "DET", "https://a.espncdn.com/i/teamlogos/nba/500/det.png")
        val json = JSONObject().put("events", JSONArray()
            .put(ev("future1", "2026-12-28T00:30:00Z", "STATUS_SCHEDULED", "pre", comp("c1", "home", null, atl), comp("c2", "away", null, sas)))
            .put(ev("past1", "2026-12-24T00:30:00Z", "STATUS_FINAL", "post",
                comp("c1", "home", JSONObject().put("value", 118.0).put("displayValue", "118"), atl),
                comp("c2", "away", JSONObject().put("value", 104.0).put("displayValue", "104"), det)))
        ).toString()

        val list = EspnParser.parseTeamScheduleEvents(json)
        assertEquals(2, list.size)
        assertEquals("past1", list[0].eventId)
        assertEquals("future1", list[1].eventId)
        assertEquals(118, list[0].homeScore)
        assertEquals(104, list[0].awayScore)
        assertEquals("STATUS_FINAL", list[0].statusName)
        assertEquals("1", list[1].homeTeamId)
        assertEquals("24", list[1].awayTeamId)
        assertEquals("nba:SAS", list[1].awayKey)
        assertEquals("马刺", com.yiyu.app.data.TeamDirectory.cnNameForKey(list[1].awayKey))
        assertTrue(list[1].homeLogo!!.startsWith("https://"))
        assertEquals(listOf(28), list[0].homeLinescores)
    }

    @Test
    fun themeModeDefaultsToFollowSystemAndNormalizesInvalidValues() {
        assertEquals("system", com.yiyu.app.data.DEFAULT_THEME_MODE)
        assertEquals("system", com.yiyu.app.data.AppSettings().themeMode)
        assertEquals("system", com.yiyu.app.data.normalizeThemeMode(null))
        assertEquals("system", com.yiyu.app.data.normalizeThemeMode(""))
        assertEquals("system", com.yiyu.app.data.normalizeThemeMode("unknown"))
        assertEquals("system", com.yiyu.app.data.normalizeThemeMode("system"))
        assertEquals("light", com.yiyu.app.data.normalizeThemeMode("light"))
        assertEquals("dark", com.yiyu.app.data.normalizeThemeMode("dark"))
    }
}
