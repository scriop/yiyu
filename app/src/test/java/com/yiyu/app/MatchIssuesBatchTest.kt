package com.yiyu.app

import com.yiyu.app.data.EspnMatchMapping
import com.yiyu.app.data.HupuLivePlay
import com.yiyu.app.data.MatchFilterLogic
import com.yiyu.app.data.MatchStatus
import com.yiyu.app.data.SummaryCacheCodec
import com.yiyu.app.data.WinProbMath
import com.yiyu.app.data.parser.EspnParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class MatchIssuesBatchTest {

    @Test
    fun espnToStatusRecognizesHalftimeAndState() {
        assertEquals(MatchStatus.LIVE, EspnMatchMapping.toStatus("STATUS_IN_PROGRESS", "in"))
        assertEquals(MatchStatus.LIVE, EspnMatchMapping.toStatus("STATUS_HALFTIME", "in"))
        assertEquals(MatchStatus.LIVE, EspnMatchMapping.toStatus("STATUS_END_PERIOD", "in"))
        assertEquals(MatchStatus.LIVE, EspnMatchMapping.toStatus("STATUS_OVERTIME", "in"))
        assertEquals(MatchStatus.NOT_STARTED, EspnMatchMapping.toStatus("STATUS_SCHEDULED", "pre"))
        assertEquals(MatchStatus.FINISHED, EspnMatchMapping.toStatus("STATUS_FINAL", "post"))
        assertEquals(MatchStatus.FINISHED, EspnMatchMapping.toStatus("", "post"))
        assertEquals(MatchStatus.CANCELED, EspnMatchMapping.toStatus("STATUS_POSTPONED", "post"))
        assertEquals(MatchStatus.LIVE, EspnMatchMapping.toStatus("STATUS_IN_PROGRESS", ""))

        val sbJson = """
        {
          "events": [{
            "id": "e_ht",
            "date": "2026-12-25T19:30:00Z",
            "status": {"type": {"name": "STATUS_HALFTIME", "state": "in", "shortDetail": "Halftime"}},
            "competitions": [{
              "competitors": [
                {"homeAway": "away", "score": "48", "team": {"id": "20", "abbreviation": "PHI", "shortDisplayName": "76ers"}},
                {"homeAway": "home", "score": "55", "team": {"id": "13", "abbreviation": "LAL", "shortDisplayName": "Lakers"}}
              ]
            }]
          }]
        }
        """.trimIndent()
        val list = EspnParser.parseScoreboard(sbJson, "basketball/nba")
        assertEquals(1, list.size)
        assertEquals("in", list[0].statusState)
        val st = EspnMatchMapping.toStatus(list[0].statusName, list[0].statusState)
        assertEquals(MatchStatus.LIVE, st)
        assertEquals("中场休息", EspnMatchMapping.statusDescOf(st, list[0].statusDetail))
    }

    @Test
    fun summaryHeaderCompletionAuthoritativeAndIsCompletedFlag() {
        fun summaryJson(statusName: String, state: String, completed: Boolean, hScore: String, aScore: String): String = """
        {
          "header": {"competitions": [{
            "status": {"type": {"name": "$statusName", "state": "$state", "completed": $completed, "shortDetail": "$statusName"}},
            "competitors": [
              {"homeAway": "away", "score": "$aScore", "team": {"id": "20"}},
              {"homeAway": "home", "score": "$hScore", "team": {"id": "13"}}
            ]
          }]},
          "plays": [
            {"id": "p1", "period": {"number": 1}, "clock": {"displayValue": "10:00"}, "awayScore": 2, "homeScore": 4, "text": "a"},
            {"id": "p2", "period": {"number": 3}, "clock": {"displayValue": "5:00"}, "awayScore": 55, "homeScore": 58, "text": "b"}
          ],
          "winprobability": [
            {"homeWinPercentage": 0.52, "playId": "p1"},
            {"homeWinPercentage": 0.61, "playId": "p2"}
          ]
        }
        """.trimIndent()

        // Live game header score is already non-null (58:55); caller stale matchCompleted=true must NOT force finish.
        val live = EspnParser.parseSummary(summaryJson("STATUS_IN_PROGRESS", "in", false, "58", "55"), "e_live", "basketball/nba", matchCompleted = true)!!
        assertFalse(live.isCompleted)
        assertNotNull(live.finalHomeScore)
        assertFalse(live.points.last().text == "比赛结束")
        assertFalse(live.points.last().clock == "0.0")
        assertFalse(WinProbMath.isGameEndPoint(live.points.last(), isLastPoint = true, matchFinished = live.isCompleted))

        // Pre game with score "0" must not be completed either.
        val pre = EspnParser.parseSummary(summaryJson("STATUS_SCHEDULED", "pre", false, "0", "0"), "e_pre", "basketball/nba", matchCompleted = true)!!
        assertFalse(pre.isCompleted)

        // Final header even when caller passes matchCompleted=false -> completed.
        val fin = EspnParser.parseSummary(summaryJson("STATUS_FINAL", "post", true, "104", "126"), "e_fin", "basketball/nba", matchCompleted = false)!!
        assertTrue(fin.isCompleted)
        assertEquals("比赛结束", fin.points.last().text)
        assertEquals(104, fin.points.last().homeScore)
        assertEquals(126, fin.points.last().awayScore)
        assertTrue(WinProbMath.isGameEndPoint(fin.points.last(), isLastPoint = true, matchFinished = fin.isCompleted))

        val restored = SummaryCacheCodec.fromJson(SummaryCacheCodec.toJson(fin))!!
        assertEquals(fin, restored)
    }

    @Test
    fun teamStatsTotalReboundHomeAwayAndOreDrebBreakdownAndCodec() {
        val json = """
        {
          "header": {"competitions": [{
            "status": {"type": {"name": "STATUS_FINAL", "state": "post", "completed": true}},
            "competitors": [
              {"homeAway": "home", "score": "104", "team": {"id": "13", "displayName": "Los Angeles Lakers", "shortDisplayName": "Lakers"}},
              {"homeAway": "away", "score": "126", "team": {"id": "20", "displayName": "Philadelphia 76ers", "shortDisplayName": "76ers"}}
            ]
          }]},
          "boxscore": {"teams": [
            {"homeAway": "away", "statistics": [
              {"name": "totalRebounds", "displayValue": "46"},
              {"name": "offensiveRebounds", "displayValue": "14"},
              {"name": "defensiveRebounds", "displayValue": "32"}
            ]},
            {"homeAway": "home", "statistics": [
              {"name": "totalRebounds", "displayValue": "47"},
              {"name": "offensiveRebounds", "displayValue": "21"},
              {"name": "defensiveRebounds", "displayValue": "26"}
            ]}
          ]}
        }
        """.trimIndent()
        val s = EspnParser.parseSummary(json, "401909099", "basketball/nba", matchCompleted = false)!!
        val reb = s.teamStats.first { it.key == "totalRebounds" }
        assertEquals("47", reb.homeText)
        assertEquals("46", reb.awayText)
        assertEquals(47.0, reb.homeVal, 0.0001)
        assertEquals(46.0, reb.awayVal, 0.0001)
        assertEquals(21.0, reb.homeOreb!!, 0.0001)
        assertEquals(14.0, reb.awayOreb!!, 0.0001)
        assertEquals(26.0, reb.homeDreb!!, 0.0001)
        assertEquals(32.0, reb.awayDreb!!, 0.0001)

        val roundTrip = SummaryCacheCodec.fromJson(SummaryCacheCodec.toJson(s))!!
        assertEquals(s.teamStats, roundTrip.teamStats)

        val legacy = SummaryCacheCodec.fromJson(
            """{"modelPred":{"hp":60.0,"ap":40.0},"teamStats":[["totalRebounds","总篮板","47","46",47.0,46.0]]}"""
        )!!
        assertNull(legacy.teamStats[0].homeOreb)
        assertEquals("47", legacy.teamStats[0].homeText)
    }

    @Test
    fun injuryChineseDetailsAndPlayerNameResolution() {
        assertEquals("左脚踝扭伤", EspnMatchMapping.injuryDetailCn("Left", "Leg", "Sprain", "Ankle"))
        assertEquals("右跟腱手术", EspnMatchMapping.injuryDetailCn("Right", "Leg", "Surgery", "Achilles"))
        assertEquals("右股四头肌伤势", EspnMatchMapping.injuryDetailCn("Right", "Leg", "", "Quadriceps"))
        assertEquals("左膝扭伤", EspnMatchMapping.injuryDetailCn("Left", "Knee", "Sprain", ""))
        assertEquals("左腿扭伤", EspnMatchMapping.injuryDetailTextCn("Left Leg Sprain"))
        assertEquals("右脚踝扭伤", EspnMatchMapping.injuryDetailTextCn("右脚踝扭伤"))

        assertEquals("卢卡·东契奇", EspnMatchMapping.resolveInjuryPlayerName("Luka Doncic", "1", null, mapOf("1" to "卢卡·东契奇")))
        assertEquals("卢卡·东契奇", EspnMatchMapping.resolveInjuryPlayerName("Luka Doncic", "1", "卢卡·东契奇", emptyMap()))
        assertEquals("Luka Doncic", EspnMatchMapping.resolveInjuryPlayerName("Luka Doncic", "1", null, emptyMap()))

        val json = """
        {
          "header": {"competitions": [{
            "status": {"type": {"name": "STATUS_SCHEDULED", "state": "pre", "completed": false}},
            "competitors": [
              {"homeAway": "home", "team": {"id": "13"}},
              {"homeAway": "away", "team": {"id": "20"}}
            ]
          }]},
          "injuries": [
            {"team": {"id": "13"}, "injuries": [
              {"athlete": {"id": "99", "displayName": "Test Star", "position": {"abbreviation": "G"}}, "status": "Questionable",
               "details": {"side": "Left", "location": "Leg", "detail": "Sprain", "type": "Ankle"}}
            ]},
            {"team": {"id": "20"}, "injuries": []}
          ]
        }
        """.trimIndent()
        val s = EspnParser.parseSummary(json, "e_inj", "basketball/nba")!!
        assertEquals(1, s.injuries.size)
        assertTrue(s.injuries[0].isHome)
        val item = s.injuries[0].items[0]
        assertEquals("左脚踝扭伤", item.detailText)
        assertEquals("出战成疑", item.statusCn)
        assertEquals("99", item.athleteId)
    }

    @Test
    fun playByPlayDefaultAscendingAndToggleDescending() {
        fun p(id: Long, q: Int, text: String) = HupuLivePlay(
            id = id, quarter = q, clock = "10:00", team = "", text = text, score = "", important = false, note = false,
        )
        val plays = listOf(p(1, 1, "q1-a"), p(2, 1, "q1-b"), p(3, 2, "q2-a"), p(4, 2, "q2-b"), p(5, 4, "q4-a"), p(6, 4, "q4-b"))

        val asc = MatchFilterLogic.buildPlayByPlayList(plays, descending = false)
        assertEquals(listOf(1, 2, 4), asc.mapNotNull { it.headerQuarter })
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L, 6L), asc.mapNotNull { it.play?.id })

        val desc = MatchFilterLogic.buildPlayByPlayList(plays, descending = true)
        assertEquals(listOf(4, 2, 1), desc.mapNotNull { it.headerQuarter })
        assertEquals(listOf(6L, 5L, 4L, 3L, 2L, 1L), desc.mapNotNull { it.play?.id })
        assertEquals(4, desc.first { it.headerQuarter != null }.headerQuarter)
        assertEquals(1, desc.last { it.headerQuarter != null }.headerQuarter)
    }

    @Test
    fun matchDayLabelAndUnifiedStatusLabel() {
        val nowMs = Instant.parse("2026-12-26T15:50:00Z").toEpochMilli() // 北京 12-26 23:50
        val crossMidnight = Instant.parse("2026-12-26T16:10:00Z").toEpochMilli() // 北京 12-27 00:10
        assertEquals("明天", MatchFilterLogic.formatMatchDayLabel(crossMidnight, nowMs))
        assertEquals("今天", MatchFilterLogic.formatMatchDayLabel(Instant.parse("2026-12-26T12:00:00Z").toEpochMilli(), nowMs))
        assertEquals("12月28日", MatchFilterLogic.formatMatchDayLabel(Instant.parse("2026-12-27T22:00:00Z").toEpochMilli(), nowMs))
        assertEquals("", MatchFilterLogic.formatMatchDayLabel(0L, nowMs))

        assertEquals("第3节 · 5:22", EspnMatchMapping.unifiedStatusLabel(MatchStatus.LIVE, "直播中", "第3节 · 5:22"))
        assertEquals("已取消", EspnMatchMapping.unifiedStatusLabel(MatchStatus.CANCELED, "", null))
        assertEquals("未开始", EspnMatchMapping.unifiedStatusLabel(MatchStatus.NOT_STARTED, "", null))
    }
}
