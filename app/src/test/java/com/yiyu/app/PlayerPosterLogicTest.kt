package com.yiyu.app

import com.yiyu.app.data.MatchStatus
import com.yiyu.app.data.NbaPlayerProfile
import com.yiyu.app.data.NbaPlayerSeasonAverages
import com.yiyu.app.data.TeamBoxPlayer
import com.yiyu.app.data.TeamBoxScore
import com.yiyu.app.poster.buildPlayerSeasonData
import com.yiyu.app.poster.buildPlayerSingleData
import com.yiyu.app.poster.boxStat
import com.yiyu.app.poster.computePlayerDetailBoxHeight
import com.yiyu.app.poster.computePosterStack
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerPosterLogicTest {

    private val cols = listOf("MIN", "PTS", "REB", "AST", "FG", "3PT", "FT", "TO", "STL", "BLK", "+/-")

    private fun player(
        name: String = "Stephen Curry",
        nameCn: String? = "斯蒂芬·库里",
        jersey: String = "30",
        stats: List<String> = listOf("36", "32", "6", "8", "11-22", "5-12", "5-5", "3", "2", "1", "+14"),
        didNotPlay: Boolean = false,
    ) = TeamBoxPlayer(
        athleteId = "3975",
        name = name,
        jersey = jersey,
        headshotUrl = "https://a.espncdn.com/i/headshots/nba/players/full/3975.png",
        starter = true,
        didNotPlay = didNotPlay,
        stats = stats,
        nameCn = nameCn,
    )

    private fun box(
        homeAway: String = "home",
        teamName: String = "勇士",
        columns: List<String> = cols,
        players: List<TeamBoxPlayer> = listOf(player()),
    ) = TeamBoxScore(
        teamEspnId = if (homeAway == "home") "9" else "2",
        teamName = teamName,
        teamLogoUrl = "https://a.espncdn.com/i/teamlogos/nba/500/gs.png",
        homeAway = homeAway,
        columns = columns,
        players = players,
        totals = emptyList(),
    )

    @Test
    fun boxStatReadsByColumnNameAndNormalizesMissing() {
        val b = box()
        val p = b.players[0]
        assertEquals("32", boxStat(b, p, "PTS"))
        assertEquals("2", boxStat(b, p, "STL"))
        assertEquals("1", boxStat(b, p, "BLK"))
        assertEquals("3", boxStat(b, p, "TO"))
        assertEquals("+14", boxStat(b, p, "+/-"))
        assertEquals("—", boxStat(b, p, "STLXX"))

        val shortStats = p.copy(stats = listOf("30", "20"))
        assertEquals("20", boxStat(b, shortStats, "PTS"))
        assertEquals("—", boxStat(b, shortStats, "AST"))
        assertEquals("—", boxStat(b, p.copy(stats = p.stats.mapIndexed { i, v -> if (cols[i] == "STL" || cols[i] == "BLK" || cols[i] == "TO") "DNP" else v }), "STL"))
        val missingVals = p.copy(stats = p.stats.map { "—" })
        assertEquals("—", boxStat(b, missingVals, "PTS"))
        val emptyVal = p.copy(stats = p.stats.mapIndexed { i, v -> if (cols[i] == "BLK") "  " else v })
        assertEquals("—", boxStat(b, emptyVal, "BLK"))
        val dashPrefix = p.copy(stats = p.stats.mapIndexed { i, v -> if (cols[i] == "STL") "—-" else v })
        assertEquals("—", boxStat(b, dashPrefix, "STL"))

        val partialCols = listOf("MIN", "PTS")
        val bPartial = box(columns = partialCols)
        assertEquals("36", boxStat(bPartial, p, "MIN"))
        assertEquals("—", boxStat(bPartial, p, "STL"))
    }

    @Test
    fun singleDataDefRowVisibilityAndHomeAwayWinLoss() {
        val p = player()
        val bHome = box(homeAway = "home")
        val dWinHome = buildPlayerSingleData(bHome, p, "勇士", "湖人", 120, 110)
        assertTrue(dWinHome.hasDefRow)
        assertEquals(true, dWinHome.isWin)
        assertEquals("斯蒂芬·库里", dWinHome.name)
        assertEquals("勇士 #30", dWinHome.subLine)
        assertEquals("120:110", dWinHome.centerText)
        assertEquals("完赛", dWinHome.statusText)
        assertTrue(dWinHome.playerIsHome)
        assertEquals("胜", dWinHome.playerResultText)
        assertFalse(dWinHome.isPre)
        assertEquals("出场时间 36 · 正负值 +14", dWinHome.bottomText)
        assertEquals("32", dWinHome.pts)
        assertEquals("11-22", dWinHome.fg)

        val dLoseHome = buildPlayerSingleData(bHome, p, "勇士", "湖人", 100, 110)
        assertEquals(false, dLoseHome.isWin)
        assertEquals("负", dLoseHome.playerResultText)

        val bAway = box(homeAway = "away", teamName = "湖人")
        assertEquals(true, buildPlayerSingleData(bAway, p, "勇士", "湖人", 100, 115).isWin)
        assertEquals(false, buildPlayerSingleData(bAway, p, "勇士", "湖人", 115, 100).isWin)
        assertNull(buildPlayerSingleData(bAway, p, "勇士", "湖人", 100, 100).isWin)

        val notStarted = buildPlayerSingleData(bHome, p, "勇士", "湖人", null, null, status = MatchStatus.NOT_STARTED)
        assertTrue(notStarted.isPre)
        assertNull(notStarted.isWin)
        assertNull(notStarted.playerResultText)
        assertEquals("未开始", notStarted.statusText)
        assertEquals("--:--", notStarted.centerText)

        val allMissingDef = p.copy(stats = p.stats.mapIndexed { i, v -> if (cols[i] in listOf("STL", "BLK", "TO")) "—" else v })
        val dNoDef = buildPlayerSingleData(box(), allMissingDef, "勇士", "湖人", 120, 110)
        assertFalse(dNoDef.hasDefRow)
        assertEquals("出场时间 36 · 正负值 +14", dNoDef.bottomText)
        val noPm = allMissingDef.copy(stats = allMissingDef.stats.mapIndexed { i, v -> if (cols[i] == "+/-") "—" else v })
        val dNoPm = buildPlayerSingleData(box(), noPm, "勇士", "湖人", 120, 110)
        assertEquals("出场时间 36", dNoPm.bottomText)
        val fallbackName = player(name = "Luka Doncic", nameCn = "  ")
        assertEquals("Luka Doncic", buildPlayerSingleData(box(), fallbackName, "A", "B", 1, 2).name)
    }

    @Test
    fun seasonDataPctTovFallbackAndCleanInfoLine() {
        val profile = NbaPlayerProfile(
            nameEn = "Stephen Curry",
            jersey = "30",
            position = "后卫",
            heightText = "188cm",
            weightText = "84kg",
            experienceYears = 16,
            teamNameCn = "勇士",
            headshotUrl = "https://example.com/a.png",
            teamLogoUrl = "https://example.com/l.png",
        )
        val avg = NbaPlayerSeasonAverages(
            seasonLabel = "2025-26",
            stats = mapOf(
                "avgPoints" to "28.4",
                "avgRebounds" to "4.5",
                "avgAssists" to "6.2",
                "avgSteals" to "1.3",
                "avgBlocks" to "0.4",
                "avgTurnovers" to "2.9",
                "turnovers" to "99",
                "fieldGoalPct" to "46.8%",
                "threePointFieldGoalPct" to "39.7",
                "freeThrowPct" to "—",
                "gamesPlayed" to "60",
            ),
        )
        val d = buildPlayerSeasonData(profile, avg, "库里")
        assertEquals("库里", d.name)
        assertEquals("勇士 · #30 · 后卫", d.subLine)
        assertEquals("28.4", d.ppg)
        assertEquals("4.5", d.rpg)
        assertEquals("6.2", d.apg)
        assertEquals("1.3", d.stl)
        assertEquals("0.4", d.blk)
        assertEquals("2.9", d.tov)
        assertTrue(d.hasDefRow)
        assertEquals("46.8%", d.fg)
        assertEquals("39.7%", d.tp)
        assertEquals("—", d.ft)
        assertEquals("188cm · 84kg · 球龄 16 年", d.infoLine)
        assertEquals("2025-26", d.seasonLabel)

        val fallbackAvg = avg.copy(
            stats = mapOf("avgTurnovers" to " ", "turnovers" to "3.1", "gamesPlayed" to "12"),
        )
        val sparseProfile = profile.copy(heightText = "", weightText = "—", experienceYears = 0)
        val dSparse = buildPlayerSeasonData(sparseProfile, fallbackAvg, "")
        assertEquals("3.1", dSparse.tov)
        assertTrue(dSparse.hasDefRow)
        assertFalse(buildPlayerSeasonData(sparseProfile, avg.copy(stats = mapOf("gamesPlayed" to "12")), "").hasDefRow)
        assertEquals("出场 12 场", dSparse.infoLine)
        assertFalse(dSparse.infoLine.contains("null"))
        assertEquals("Stephen Curry", dSparse.name)

        val emptyProfile = profile.copy(teamNameCn = "", jersey = "", position = "", heightText = "—", weightText = "—", experienceYears = 0, nameEn = "")
        val dEmpty = buildPlayerSeasonData(emptyProfile, NbaPlayerSeasonAverages(), "")
        assertEquals("NBA 球员", dEmpty.subLine)
        assertEquals("球员", dEmpty.name)
        assertFalse(dEmpty.infoLine.contains("null"))
        assertEquals("—", dEmpty.tov)
        assertEquals("—", dEmpty.fg)
        assertEquals("—", dEmpty.tp)
        assertEquals("—", dEmpty.ft)
    }

    @Test
    fun seasonAveragesParserIncludesAvgTurnoversFromFixture() {
        val f = listOf(
            File("src/test/resources/fixtures/espn_nba_player_stats_snippet.json"),
            File("app/src/test/resources/fixtures/espn_nba_player_stats_snippet.json"),
        ).first { it.isFile }
        val av = com.yiyu.app.data.parser.EspnParser.parseNbaPlayerSeasonAverages(f.readText(Charsets.UTF_8))
        assertEquals("4.8", av.stats["avgTurnovers"])
        val career = com.yiyu.app.data.parser.EspnParser.parseNbaPlayerCareerSeasons(f.readText(Charsets.UTF_8))
        assertTrue(career.isNotEmpty())
        assertFalse(career[0].stats.containsKey("avgTurnovers"))
        val p = buildPlayerSeasonData(NbaPlayerProfile(), av, "测试球员")
        assertEquals("4.8", p.tov)
        val posCn = buildPlayerSeasonData(NbaPlayerProfile(position = "Forward"), NbaPlayerSeasonAverages(stats = mapOf("avgPoints" to "10")), "x")
        assertEquals("前锋", posCn.subLine)
    }

    @Test
    fun livePreAndNewScoreStripStack() {
        val p = player()
        val bHome = box(homeAway = "home")
        val bAway = box(homeAway = "away", teamName = "湖人")

        val liveHome = buildPlayerSingleData(bHome, p, "勇士", "湖人", 100, 115, status = MatchStatus.LIVE, liveStageText = "第4节 05:20")
        assertTrue(liveHome.isLive)
        assertFalse(liveHome.isPre)
        assertNull(liveHome.isWin)
        assertNull(liveHome.playerResultText)
        assertEquals("100:115", liveHome.centerText)
        assertEquals("第4节 05:20", liveHome.statusText)
        assertNull(buildPlayerSingleData(bAway, p, "勇士", "湖人", 100, 115, status = MatchStatus.LIVE).isWin)
        assertEquals("中场", buildPlayerSingleData(bHome, p, "勇士", "湖人", 100, 115, status = MatchStatus.LIVE, liveStageText = "  ", statusDesc = "中场").statusText)
        assertEquals("直播中", buildPlayerSingleData(bHome, p, "勇士", "湖人", 100, 115, status = MatchStatus.LIVE, liveStageText = null, statusDesc = "").statusText)

        val awayWin = buildPlayerSingleData(bAway, p, "勇士", "湖人", 100, 115, status = MatchStatus.FINISHED)
        assertFalse(awayWin.playerIsHome)
        assertEquals(true, awayWin.isWin)
        assertEquals("胜", awayWin.playerResultText)
        assertEquals("负", buildPlayerSingleData(bHome, p, "勇士", "湖人", 100, 115, status = MatchStatus.FINISHED).playerResultText)

        val fixedMs = 1798403400000L
        val expectedHm = SimpleDateFormat("HH:mm", Locale.CHINA).apply { timeZone = TimeZone.getTimeZone("Asia/Shanghai") }.format(Date(fixedMs))
        val pre = buildPlayerSingleData(bHome, p, "勇士", "湖人", null, null, status = MatchStatus.NOT_STARTED, startTimeMs = fixedMs)
        assertTrue(pre.isPre)
        assertEquals(expectedHm, pre.centerText)
        assertEquals("未开始", pre.statusText)
        assertEquals("--:--", buildPlayerSingleData(bHome, p, "勇士", "湖人", null, null, status = MatchStatus.NOT_STARTED, startTimeMs = 0L).centerText)
        assertEquals("--:--", buildPlayerSingleData(bHome, p, "勇士", "湖人", null, null, status = MatchStatus.NOT_STARTED, startTimeMs = -5L).centerText)

        val sWithDef = computePosterStack(left = 80, width = 920, startY = 388, sectionHeights = listOf(168, 216, computePlayerDetailBoxHeight(true)))
        val sNoDef = computePosterStack(left = 80, width = 920, startY = 388, sectionHeights = listOf(168, 216, computePlayerDetailBoxHeight(false)))
        assertEquals(1318, sWithDef.canvasHeight)
        assertEquals(1198, sNoDef.canvasHeight)
        assertEquals(388, sWithDef.boxes[0].top)
        assertEquals(168, sWithDef.boxes[0].height)
        assertEquals(588, sWithDef.boxes[1].top)
        assertEquals(836, sWithDef.boxes[2].top)
        assertEquals(120, sWithDef.canvasHeight - sNoDef.canvasHeight)
        val oldS1 = computePosterStack(left = 80, width = 920, startY = 412, sectionHeights = listOf(216, computePlayerDetailBoxHeight(true)))
        val oldS2 = computePosterStack(left = 80, width = 920, startY = 412, sectionHeights = listOf(216, computePlayerDetailBoxHeight(false)))
        assertEquals(oldS1.canvasHeight - oldS2.canvasHeight, sWithDef.canvasHeight - sNoDef.canvasHeight)
    }

    @Test
    fun detailBoxHeightExactAndPosterStackDeltaIs120() {
        assertEquals(306, computePlayerDetailBoxHeight(true))
        assertEquals(186, computePlayerDetailBoxHeight(false))
        val s1 = computePosterStack(left = 80, width = 920, startY = 412, sectionHeights = listOf(216, computePlayerDetailBoxHeight(true)))
        val s2 = computePosterStack(left = 80, width = 920, startY = 412, sectionHeights = listOf(216, computePlayerDetailBoxHeight(false)))
        assertEquals(120, s1.canvasHeight - s2.canvasHeight)
        assertEquals(1142, s1.canvasHeight)
        assertEquals(1022, s2.canvasHeight)
    }

    @Test
    fun playerPosterSourcesArePureJvmAndCompliant() {
        val baseDir = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }
        val specSrc = File(baseDir, "com/yiyu/app/poster/PlayerPosterSpec.kt").readText(Charsets.UTF_8)
        assertFalse(specSrc.contains("import android."))
        assertFalse(specSrc.contains("import androidx."))
        val files = listOf(
            "com/yiyu/app/poster/PlayerPosterSpec.kt",
            "com/yiyu/app/poster/PlayerPosterRenderer.kt",
            "com/yiyu/app/ui/screens/MatchPlayerPosterSheets.kt",
        )
        for (rel in files) {
            val src = File(baseDir, rel).readText(Charsets.UTF_8)
            for (bad in listOf("评分", "打分", "赔率", "盘口", "Moneyline", "material3", "MaterialTheme", "recycle(")) {
                assertFalse("$bad found in $rel", src.contains(bad))
            }
        }
        val sheetSrc = File(baseDir, "com/yiyu/app/ui/screens/MatchPlayerPosterSheets.kt").readText(Charsets.UTF_8)
        assertTrue(sheetSrc.contains("letterSpacing = 0.sp"))
        assertTrue(sheetSrc.contains("lineHeightStyle = LiquidLineHeightStyle"))
    }
}
