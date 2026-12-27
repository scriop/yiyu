package com.yiyu.app

import com.yiyu.app.data.EspnEvent
import com.yiyu.app.data.LeagueStandingRow
import com.yiyu.app.data.SeasonLeaderItem
import com.yiyu.app.data.TeamSeasonLeaders
import com.yiyu.app.data.TeamSeasonProfileStats
import com.yiyu.app.poster.TEAM_L_BG
import com.yiyu.app.poster.TEAM_W_BG
import com.yiyu.app.poster.TEAM_W_FG
import com.yiyu.app.poster.TeamPosterGame
import com.yiyu.app.poster.buildTeamLastFive
import com.yiyu.app.poster.buildTeamLastFiveDetail
import com.yiyu.app.poster.buildTeamPosterLeaders
import com.yiyu.app.poster.buildTeamRecordCapsule
import com.yiyu.app.poster.buildTeamSeasonCells
import com.yiyu.app.poster.computeTeamSeasonPosterLayout
import com.yiyu.app.poster.formatTeamMetric
import com.yiyu.app.poster.posterColorsFor
import com.yiyu.app.poster.teamLastFiveSummary
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TeamPosterLogicTest {

    private fun standing(
        rank: Int = 3,
        wins: Int = 22,
        losses: Int = 8,
        draws: Int = 0,
        groupLabel: String = "西部",
    ) = LeagueStandingRow(
        teamKey = "hou",
        espnTeamId = "10",
        nameCn = "火箭",
        nameEn = "Houston Rockets",
        abbr = "HOU",
        logoUrl = "https://a.espncdn.com/i/teamlogos/nba/500/hou.png",
        groupLabel = groupLabel,
        rank = rank,
        wins = wins,
        losses = losses,
        draws = draws,
        played = wins + losses + draws,
        winPct = 0.73,
        gamesBack = null,
        points = null,
        goalDiff = null,
        streak = null,
    )

    private fun ev(
        id: String,
        t: Long,
        homeId: String,
        awayId: String,
        homeName: String = "H",
        awayName: String = "A",
        hs: Int? = 100,
        as_: Int? = 95,
        statusName: String = "STATUS_FINAL",
        statusState: String = "post",
        homeKey: String? = null,
        awayKey: String? = null,
        homeLogo: String? = null,
        awayLogo: String? = null,
    ) = EspnEvent(
        eventId = id,
        startTimeMs = t,
        leaguePath = "basketball/nba",
        homeName = homeName,
        awayName = awayName,
        homeKey = homeKey,
        awayKey = awayKey,
        homeScore = hs,
        awayScore = as_,
        homeLinescores = emptyList(),
        awayLinescores = emptyList(),
        statusName = statusName,
        homeLogo = homeLogo,
        awayLogo = awayLogo,
        homeTeamId = homeId,
        awayTeamId = awayId,
        statusState = statusState,
    )

    @Test
    fun seasonCellsTopSixAndFallbackOrdering() {
        val full = TeamSeasonProfileStats(
            avgPoints = 117.80,
            avgPointsAgainst = 112.34,
            fieldGoalPct = 48.56,
            avgRebounds = 45.2,
            avgAssists = 28.0,
            avgBlocks = 5.4,
            avgSteals = 7.7,
        )
        val cells = buildTeamSeasonCells(full)
        assertEquals(6, cells.size)
        assertEquals(listOf("场均得分", "场均失分", "投篮命中率", "场均篮板", "场均助攻", "场均抢断"), cells.map { it.label })
        assertEquals("117.8", cells[0].valueText)
        assertEquals("112.3", cells[1].valueText)
        assertEquals("49%", cells[2].valueText)
        assertEquals("45.2", cells[3].valueText)

        val missingPtsAgainst = full.copy(avgPointsAgainst = null)
        val c2 = buildTeamSeasonCells(missingPtsAgainst)
        assertEquals(6, c2.size)
        assertEquals(listOf("场均得分", "投篮命中率", "场均篮板", "场均助攻", "场均抢断", "场均盖帽"), c2.map { it.label })
        assertEquals("5.4", c2.last().valueText)

        assertEquals(emptyList<Any>(), buildTeamSeasonCells(null))
        assertNull(formatTeamMetric(null, false))
        assertNull(formatTeamMetric(null, true))
        assertEquals("49%", formatTeamMetric(48.5, true))
        assertEquals("100%", formatTeamMetric(120.0, true))
        assertEquals("0%", formatTeamMetric(-3.0, true))
        assertEquals("99.9", formatTeamMetric(99.94, false))

        val sparse = buildTeamSeasonCells(TeamSeasonProfileStats(avgPoints = 101.0, avgSteals = 8.0))
        assertEquals(listOf("场均得分", "场均抢断"), sparse.map { it.label })
    }

    @Test
    fun lastFiveFiltersFinalAndOwnTeamAndSortsChronologically() {
        val games = listOf(
            ev("m3", 4000L, homeId = "30", awayId = "10", hs = 120, as_ = 110),
            ev("mFuture", 99999L, homeId = "10", awayId = "30", hs = null, as_ = null, statusName = "STATUS_SCHEDULED", statusState = "pre"),
            ev("m0", 1000L, homeId = "10", awayId = "20", hs = 100, as_ = 90),
            ev("m1", 2000L, homeId = "30", awayId = "10", hs = 105, as_ = 110),
            ev("mOther", 7000L, homeId = "20", awayId = "30", hs = 99, as_ = 80),
            ev("m5", 6000L, homeId = "10", awayId = "20", hs = 95, as_ = 104),
            ev("m2", 3000L, homeId = "10", awayId = "30", hs = 100, as_ = 100),
            ev("m4", 5000L, homeId = "20", awayId = "10", hs = 98, as_ = 99),
        )
        val wl = buildTeamLastFive(games, espnTeamId = "10", teamNameHint = "")
        assertEquals(listOf("W", "D", "L", "W", "L"), wl)
        assertEquals(5, wl.size)

        val sevenInput = listOf(
            ev("a", 10L, "10", "20", hs = 90, as_ = 80),
            ev("b", 20L, "20", "10", hs = 70, as_ = 75),
            ev("c", 30L, "10", "20", hs = 88, as_ = 88),
            ev("d", 40L, "20", "10", hs = 60, as_ = 50),
            ev("e", 50L, "10", "20", hs = 101, as_ = 99),
            ev("f", 60L, "20", "10", hs = 110, as_ = 105),
            ev("g", 999L, "10", "20", hs = null, as_ = null, statusName = "STATUS_SCHEDULED", statusState = "pre"),
        )
        assertEquals(listOf("W", "D", "L", "W", "L"), buildTeamLastFive(sevenInput, "10"))

        val nameGames = listOf(
            ev("n2", 20L, "", "", homeName = "湖人", awayName = "凯尔特人", hs = 100, as_ = 111),
            ev("n1", 10L, "", "", homeName = "凯尔特人", awayName = "勇士", hs = 120, as_ = 115),
            ev("nOther", 30L, "", "", homeName = "火箭", awayName = "太阳", hs = 90, as_ = 80),
        )
        assertEquals(listOf("W", "W"), buildTeamLastFive(nameGames, espnTeamId = "", teamNameHint = "凯尔特人"))
        assertEquals(emptyList<String>(), buildTeamLastFive(nameGames, espnTeamId = "", teamNameHint = ""))
        assertEquals(emptyList<String>(), buildTeamLastFive(emptyList(), espnTeamId = "10", teamNameHint = "凯尔特人"))
    }

    @Test
    fun recordCapsuleFormattingAndFallback() {
        assertEquals("西部第 3 · 22胜8负", buildTeamRecordCapsule(standing()))
        assertEquals("第 5 · 10胜3平7负", buildTeamRecordCapsule(standing(rank = 5, wins = 10, losses = 7, draws = 3, groupLabel = "  ")))
        assertEquals("东部第 2 · 12胜2平4负", buildTeamRecordCapsule(standing(rank = 2, wins = 12, losses = 4, draws = 2, groupLabel = "东部")))
        assertEquals("赛季球队档案", buildTeamRecordCapsule(null))
        assertEquals("赛季球队档案", buildTeamRecordCapsule(standing(rank = 0, wins = 0, losses = 0)))
    }

    @Test
    fun layoutHeightsAndModuleStacking() {
        for (c in 1..3) {
            assertEquals(172, computeTeamSeasonPosterLayout(c, 0).gridBox!!.height)
        }
        for (c in 4..6) {
            assertEquals(336, computeTeamSeasonPosterLayout(c, 0).gridBox!!.height)
        }
        assertNull(computeTeamSeasonPosterLayout(0, 0).gridBox)

        val onlyGrid = computeTeamSeasonPosterLayout(6, 0)
        assertNull(onlyGrid.wlBox)
        assertNull(onlyGrid.leadersBox)
        assertEquals(onlyGrid.gridBox!!.bottom + 36, onlyGrid.footerY)

        val both = computeTeamSeasonPosterLayout(6, 3)
        assertEquals(32, both.wlBox!!.top - both.gridBox!!.bottom)
        assertEquals(216, both.wlBox.height)
        assertNull(both.leadersBox)

        val withL = computeTeamSeasonPosterLayout(6, 5, 3)
        assertEquals(292, withL.leadersBox!!.height)
        assertEquals(216, withL.wlBox!!.height)
        assertEquals(32, withL.leadersBox.top - withL.gridBox!!.bottom)
        assertEquals(32, withL.wlBox.top - withL.leadersBox.bottom)
        assertEquals(withL.wlBox.bottom + 36, withL.footerY)
        assertEquals(168, withL.headBox.top)
        assertEquals(348, withL.headBox.bottom)
        assertEquals(380, withL.gridBox.top)

        assertEquals(1464, computeTeamSeasonPosterLayout(6, 5, 3).canvasHeight)
        assertEquals(1140, computeTeamSeasonPosterLayout(6, 5, 0).canvasHeight)
        assertEquals(324, computeTeamSeasonPosterLayout(6, 5, 3).canvasHeight - computeTeamSeasonPosterLayout(6, 5, 0).canvasHeight)

        for (c in listOf(0, 2, 6)) {
            for (w in listOf(0, 3)) {
                for (lc in listOf(0, 3)) {
                    val L = computeTeamSeasonPosterLayout(c, w, lc)
                    assertEquals(1080, L.canvasWidth)
                    assertEquals(104, L.cardBottom - L.footerY)
                    assertEquals(36, L.canvasHeight - L.cardBottom)
                    val boxes = listOfNotNull(L.gridBox, L.leadersBox, L.wlBox)
                    if (boxes.isEmpty()) {
                        assertEquals(380 + 36, L.footerY)
                    } else {
                        assertEquals(boxes.last().bottom + 36, L.footerY)
                    }
                }
            }
        }
    }

    @Test
    fun lastFiveDetailFieldsAndDelegateConsistency() {
        val schedule = listOf(
            ev("g3", 3000L, "10", "20", homeName = "勇士", awayName = "Rock", hs = 100, as_ = 100,
                homeLogo = "https://example.com/gsw.png", awayLogo = "https://example.com/rock.png"),
            ev("g1", 1000L, "10", "30", homeName = "勇士", awayName = "Boston Celtics", hs = 110, as_ = 105,
                homeKey = "nba:GSW", awayKey = "nba:BOS", awayLogo = "https://example.com/bos.png"),
            ev("g4", 4000L, "40", "10", homeName = "Metropolitan Unicorns", awayName = "勇士", hs = 118, as_ = 112,
                homeLogo = "https://example.com/uni.png"),
            ev("g2", 2000L, "30", "10", homeName = "Los Angeles Lakers", awayName = "勇士", hs = 99, as_ = 101,
                homeKey = "nba:LAL", homeLogo = "https://example.com/lal.png"),
            ev("g5", 5000L, "10", "50", homeName = "勇士", awayName = "湖人", awayKey = "nba:LAL", hs = 120, as_ = 98,
                awayLogo = "https://example.com/lal2.png"),
            ev("gFuture", 9000L, "10", "30", hs = null, as_ = null, statusName = "STATUS_SCHEDULED", statusState = "pre"),
            ev("gOld", 500L, "10", "20", hs = 88, as_ = 80),
        )
        val detail = buildTeamLastFiveDetail(schedule, "10")
        assertEquals(5, detail.size)
        assertEquals(listOf("W", "W", "D", "L", "W"), detail.map { it.result })
        assertEquals(buildTeamLastFive(schedule, "10"), detail.map { it.result })

        val d0 = detail[0]
        assertEquals("110:105", d0.scoreText)
        assertTrue(d0.isHome)
        assertEquals("凯尔特人", d0.oppName)
        assertEquals("https://example.com/bos.png", d0.oppLogoUrl)

        val d1 = detail[1]
        assertEquals("101:99", d1.scoreText)
        assertFalse(d1.isHome)
        assertEquals("湖人", d1.oppName)
        assertEquals("https://example.com/lal.png", d1.oppLogoUrl)

        val d2 = detail[2]
        assertEquals("100:100", d2.scoreText)
        assertEquals("Rock", d2.oppName)
        assertEquals(4, d2.oppName.length)
        assertFalse(d2.oppName.contains("…"))
        assertEquals("https://example.com/rock.png", d2.oppLogoUrl)

        assertEquals("Met…", detail[3].oppName)
        assertEquals(4, detail[3].oppName.length)
        assertEquals("https://example.com/uni.png", detail[3].oppLogoUrl)
        assertEquals("112:118", detail[3].scoreText)

        assertEquals("W", detail[4].result)
        assertEquals("120:98", detail[4].scoreText)
        assertTrue(detail[4].isHome)
        assertEquals("湖人", detail[4].oppName)
        assertEquals("https://example.com/lal2.png", detail[4].oppLogoUrl)

        val hintGames = listOf(
            ev("h1", 10L, "", "", homeName = "波士顿 凯尔特人", awayName = "湖人", hs = 115, as_ = 102, awayLogo = "https://example.com/lal2.png"),
            ev("h2", 20L, "", "", homeName = "勇士", awayName = "凯尔特人", hs = 108, as_ = 99),
        )
        val hd = buildTeamLastFiveDetail(hintGames, espnTeamId = "", teamNameHint = "凯尔特人")
        assertEquals(2, hd.size)
        assertTrue(hd[0].isHome)
        assertEquals("W", hd[0].result)
        assertEquals("115:102", hd[0].scoreText)
        assertEquals("湖人", hd[0].oppName)
        assertEquals("https://example.com/lal2.png", hd[0].oppLogoUrl)
        assertFalse(hd[1].isHome)
        assertEquals("L", hd[1].result)
        assertEquals("99:108", hd[1].scoreText)
        assertEquals("勇士", hd[1].oppName)
        assertEquals(hd.map { it.result }, buildTeamLastFive(hintGames, espnTeamId = "", teamNameHint = "凯尔特人"))
        assertEquals(emptyList<TeamPosterGame>(), buildTeamLastFiveDetail(emptyList(), "10"))
    }

    @Test
    fun teamLastFiveSummaryWithAndWithoutDraws() {
        fun g(r: String) = TeamPosterGame(r, "1:0", true, "对手", null)
        assertEquals("2胜1平2负", teamLastFiveSummary(listOf(g("W"), g("W"), g("D"), g("L"), g("L"))))
        assertEquals("3胜2负", teamLastFiveSummary(listOf(g("W"), g("W"), g("W"), g("L"), g("L"))))
        assertEquals("0胜0负", teamLastFiveSummary(emptyList()))
        assertEquals("0胜1平0负", teamLastFiveSummary(listOf(g("D"))))
        assertEquals("5胜0负", teamLastFiveSummary(List(5) { g("W") }))
    }

    @Test
    fun teamPosterLeadersMappingAndFallbacks() {
        assertEquals(emptyList<Any>(), buildTeamPosterLeaders(null))
        assertEquals(emptyList<Any>(), buildTeamPosterLeaders(TeamSeasonLeaders()))

        val ls = TeamSeasonLeaders(
            points = SeasonLeaderItem(nameCn = " 斯蒂芬·库里 ", nameEn = "Stephen Curry", valueText = " 28.4 ", headshotUrl = "https://example.com/p.png"),
            rebounds = SeasonLeaderItem(nameCn = "", nameEn = "Draymond Green", valueText = "7.2"),
            assists = SeasonLeaderItem(nameCn = "某球员", valueText = "  "),
        )
        val out = buildTeamPosterLeaders(ls)
        assertEquals(2, out.size)
        assertEquals(listOf("得分", "篮板"), out.map { it.label })
        assertEquals("28.4", out[0].valueText)
        assertEquals("库里", out[0].name)
        assertEquals("https://example.com/p.png", out[0].headshotUrl)
        assertEquals("Green", out[1].name)
        assertNull(out[1].headshotUrl)

        val onlyAssist = buildTeamPosterLeaders(TeamSeasonLeaders(assists = SeasonLeaderItem(nameCn = "克里斯·保罗", valueText = "8.9")))
        assertEquals(listOf("助攻"), onlyAssist.map { it.label })
        assertEquals("保罗", onlyAssist[0].name)

        val fallbackName = buildTeamPosterLeaders(TeamSeasonLeaders(points = SeasonLeaderItem(valueText = "10"))).first()
        assertEquals("球员", fallbackName.name)

        val longEn = buildTeamPosterLeaders(TeamSeasonLeaders(points = SeasonLeaderItem(nameEn = "Giannis Antetokounmpo", valueText = "30.1"))).first()
        assertEquals("Antetok…", longEn.name)
        assertEquals(8, longEn.name.length)
    }

    @Test
    fun sourceGuardPureJvmNoForbiddenFieldsAndWlContrast() {
        val baseDir = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }
        val specSrc = File(baseDir, "com/yiyu/app/poster/TeamPosterSpec.kt").readText(Charsets.UTF_8)
        assertFalse(specSrc.contains("import android."))
        assertFalse(specSrc.contains("import androidx."))
        assertFalse("must not include three-point pct field/label in team poster logic", specSrc.contains("三分命中率"))

        val rendererSrc = File(baseDir, "com/yiyu/app/poster/TeamPosterRenderer.kt").readText(Charsets.UTF_8)
        assertFalse(rendererSrc.contains("三分命中率"))
        assertFalse(rendererSrc.contains("PosterPalette."))
        assertTrue(rendererSrc.contains("dark: Boolean = false"))
        assertFalse(rendererSrc.contains("recycle("))

        for (src in listOf(specSrc, rendererSrc)) {
            for (bad in listOf("评分", "打分", "赔率", "盘口", "material3", "MaterialTheme")) {
                assertFalse(bad in src)
            }
        }

        assertEquals(0xFFE8F5ECL, TEAM_W_BG)
        assertEquals(0xFF1F7A45L, TEAM_W_FG)
        assertEquals(0xFFECEFF4L, TEAM_L_BG)

        fun lum(h: Long): Double {
            val r = ((h shr 16) and 0xFF) / 255.0
            val g = ((h shr 8) and 0xFF) / 255.0
            val b = (h and 0xFF) / 255.0
            fun f(c: Double) = if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
            return 0.2126 * f(r) + 0.7152 * f(g) + 0.0722 * f(b)
        }
        fun cr(a: Long, b: Long) = (maxOf(lum(a), lum(b)) + 0.05) / (minOf(lum(a), lum(b)) + 0.05)
        assertTrue(cr(TEAM_W_FG, TEAM_W_BG) >= 4.5)
        assertTrue(cr(0xFF5A6069L, TEAM_L_BG) >= 4.5)
        assertTrue(cr(0xFF4EE38AL, 0xFF1E3D2BL) >= 4.5)
        val dc = posterColorsFor(true)
        assertTrue(cr(dc.TEXT2, 0xFF363D48L) >= 4.5)
        assertTrue(cr(dc.TEXT2, dc.PILL) >= 4.5)

        val tdScreen = File(baseDir, "com/yiyu/app/ui/screens/TeamDetailScreen.kt").readText(Charsets.UTF_8)
        assertTrue(tdScreen.contains("contentDescription = \"分享球队名片\""))
        assertTrue(tdScreen.contains("renderTeamSeasonPoster(context, spec, dark = colors.isDark)"))
        assertTrue(tdScreen.contains("PosterPreviewDialog("))
    }
}
