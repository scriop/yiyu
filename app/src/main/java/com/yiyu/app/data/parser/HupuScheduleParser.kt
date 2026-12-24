package com.yiyu.app.data.parser

import com.yiyu.app.data.MatchItem
import com.yiyu.app.data.MatchStatus
import com.yiyu.app.data.MatchTeam
import com.yiyu.app.data.SportKind
import org.json.JSONObject

object HupuScheduleParser {

    fun parseScheduleDays(json: String): List<Pair<String, List<MatchItem>>> {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyList()
        if (root.has("success") && !root.optBool2("success", true)) return emptyList()
        val days = root.optObj("result")?.optArr("dayGameData") ?: return emptyList()
        val out = ArrayList<Pair<String, List<MatchItem>>>()
        for (i in 0 until days.length()) {
            val day = days.objAt(i) ?: continue
            val dayTime = day.optText("dayTime")
            val arr = day.optArr("matchData") ?: continue
            val items = ArrayList<MatchItem>()
            for (j in 0 until arr.length()) {
                val o = arr.objAt(j) ?: continue
                matchFrom(o, dayTime)?.let { items.add(it) }
            }
            out.add(dayTime to items)
        }
        return out
    }

    private fun matchFrom(o: JSONObject, dayTime: String): MatchItem? {
        val matchId = o.optText("matchId")
        if (matchId.isEmpty() || matchId == "0") return null
        if (o.optText("matchType").let { it.isNotEmpty() && it != "against" }) return null

        val members = o.optObj("againstInfo")?.optArr("memberInfos") ?: return null
        if (members.length() < 2) return null
        val m0 = members.objAt(0) ?: return null
        val m1 = members.objAt(1) ?: return null
        if (m0.optText("memberName").isEmpty() || m1.optText("memberName").isEmpty()) return null

        val businessType = o.optText("businessType")
        val sport = when (businessType) {
            "basketball" -> SportKind.BASKETBALL
            "football", "soccer" -> SportKind.FOOTBALL
            "esports" -> SportKind.ESPORTS
            else -> when {
                businessType.contains("basket", true) -> SportKind.BASKETBALL
                businessType.contains("foot", true) || businessType.contains("soccer", true) -> SportKind.FOOTBALL
                else -> SportKind.ESPORTS
            }
        }

        val statusRaw = o.optText("matchStatus").uppercase().replace("_", "")
        val status = when (statusRaw) {
            "NOTSTARTED" -> MatchStatus.NOT_STARTED
            "COMPLETED", "FINISHED" -> MatchStatus.FINISHED
            "CANCELED", "CANCELLED", "POSTPONED", "DELAYED" -> MatchStatus.CANCELED
            "INPROGRESS", "LIVE" -> MatchStatus.LIVE
            else -> if (statusRaw.contains("PROGRESS")) MatchStatus.LIVE else MatchStatus.NOT_STARTED
        }

        val started = status == MatchStatus.LIVE || status == MatchStatus.FINISHED

        fun teamOf(obj: JSONObject): MatchTeam {
            val score = if (started) obj.optTextOrNull("memberBaseScore")?.toIntOrNull() else null
            return MatchTeam(
                name = obj.optText("memberName"),
                logoUrl = HupuHtml.toHttps(obj.optTextOrNull("memberLogo")),
                score = score,
                memberId = obj.optText("memberId"),
            )
        }

        val (homeObj, awayObj) = when (sport) {
            SportKind.BASKETBALL -> m1 to m0
            SportKind.FOOTBALL -> m0 to m1
            SportKind.ESPORTS -> m0 to m1
        }

        var ts = o.optLong2("matchStartTimeStamp", 0L)
        if (ts in 1 until 10_000_000_000L) ts *= 1000L

        val desc = o.optText("matchStatusDesc")
        val liveStage = if (status == MatchStatus.LIVE) {
            val mid = o.optObj("midGameStageInfo")
            listOfNotNull(
                mid?.optTextOrNull("midGameStage") ?: mid?.optTextOrNull("periodDesc") ?: mid?.optTextOrNull("stageDesc") ?: mid?.optTextOrNull("periodText"),
                mid?.optTextOrNull("extraGameStageInfo") ?: mid?.optTextOrNull("clock") ?: mid?.optTextOrNull("playTime") ?: mid?.optTextOrNull("timeText"),
            ).filter { it.isNotBlank() && it != "直播中" }.distinct().joinToString(" · ").ifBlank {
                if (desc.isNotBlank() && desc != "进行中" && desc != "直播中") desc else "直播中"
            }
        } else null

        return MatchItem(
            matchId = matchId,
            businessType = businessType,
            sport = sport,
            status = status,
            statusDesc = desc,
            startTimeMs = ts,
            dayTime = dayTime.ifEmpty { o.optText("matchStartDate") },
            leagueIntro = o.optText("matchIntroduction").ifEmpty { o.optText("matchName") },
            leagueName = o.optText("matchName"),
            home = teamOf(homeObj),
            away = teamOf(awayObj),
            winnerMemberId = o.optObj("againstInfo")?.optTextOrNull("winnerMemberId"),
            liveStageText = liveStage,
        )
    }
}
