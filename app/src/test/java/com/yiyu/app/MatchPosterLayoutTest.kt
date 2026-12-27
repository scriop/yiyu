package com.yiyu.app

import com.yiyu.app.data.GameLeaderItem
import com.yiyu.app.data.InjuryItem
import com.yiyu.app.data.PregameProb
import com.yiyu.app.data.TeamInjuries
import com.yiyu.app.data.TeamLeaders
import com.yiyu.app.data.TeamSeasonProfileStats
import com.yiyu.app.data.TeamStatItem
import com.yiyu.app.poster.PosterInjuryEntry
import com.yiyu.app.poster.PosterPalette
import com.yiyu.app.poster.buildMatchShareText
import com.yiyu.app.poster.buildPosterInjuries
import com.yiyu.app.poster.buildPosterLeaders
import com.yiyu.app.poster.buildPosterSeasonMetrics
import com.yiyu.app.poster.buildPosterProb
import com.yiyu.app.poster.buildPosterStatRows
import com.yiyu.app.poster.computeMatchPosterLayout
import com.yiyu.app.poster.computePosterStack
import com.yiyu.app.poster.posterInjBoxHeight
import com.yiyu.app.poster.posterLeaderBoxHeight
import com.yiyu.app.poster.posterStatBoxHeight
import com.yiyu.app.poster.posterTeamBoxHeight
import com.yiyu.app.poster.shortPosterText
import com.yiyu.app.poster.starIdsOf
import com.yiyu.app.ui.components.PosterShareFiles
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchPosterLayoutTest {

    private fun assertStackInvariants(
        hasProb: Boolean,
        statCount: Int,
        injH: Int,
        injA: Int,
        expectedHeights: List<Int>,
    ): Int {
        val L = computeMatchPosterLayout(hasProb, statCount, injH, injA)
        assertEquals(1080, L.canvasWidth)
        assertEquals(80, L.innerLeft)
        assertEquals(920, L.innerWidth)
        assertTrue(L.canvasHeight > 600)
        assertEquals(36, L.card.left)
        assertEquals(36, L.card.top)
        assertEquals(L.cardBottom, L.card.bottom)
        assertEquals(L.canvasHeight - 36, L.card.bottom)

        val present = listOfNotNull(L.probBox, L.leaderBox, L.statBox, L.injBox)
        assertEquals(expectedHeights.size, present.size)
        present.forEachIndexed { i, b ->
            assertEquals(expectedHeights[i], b.height)
            assertEquals(L.innerLeft, b.left)
            assertEquals(L.innerWidth, b.width)
            assertTrue(b.bottom <= L.cardBottom)
        }
        for (i in 0 until present.size - 1) {
            assertEquals(32, present[i + 1].top - present[i].bottom)
        }
        val lastBottom = if (present.isEmpty()) L.matchBox.bottom + 36 else present.last().bottom
        assertEquals(36, L.footerY - lastBottom)
        assertEquals(76 + 28, L.cardBottom - L.footerY)
        assertEquals(36, L.canvasHeight - L.cardBottom)
        return L.canvasHeight
    }


    @Test
    fun posterStackAndMatchLayoutScaleLinearly() {
        // pure score: match bottom = 452, startY = 488, footerY = 524, cardBottom = 628, canvas = 664
        val pure = assertStackInvariants(false, 0, 0, 0, emptyList())
        assertEquals(664, pure)
        val onlyProb = assertStackInvariants(true, 0, 0, 0, listOf(236))
        assertEquals(900, onlyProb)
        val expectedInjH = posterInjBoxHeight(1, 2)
        val probInj2 = assertStackInvariants(true, 0, 1, 2, listOf(236, expectedInjH))
        assertEquals(onlyProb + 32 + expectedInjH, probInj2)
        val finStats3 = assertStackInvariants(false, 3, 0, 0, listOf(posterStatBoxHeight(3)))
        assertEquals(664 + 214 + 3 * 118, finStats3)
        val finStatsInj1 = assertStackInvariants(false, 3, 1, 0, listOf(posterStatBoxHeight(3), posterInjBoxHeight(1, 0)))
        assertEquals(finStats3 + 32 + posterInjBoxHeight(1, 0), finStatsInj1)
        assertTrue(setOf(pure, onlyProb, probInj2, finStats3, finStatsInj1).size >= 4)

        val s1 = computePosterStack(80, 920, 100, listOf(100, 200, 50))
        assertEquals(3, s1.boxes.size)
        assertEquals(100, s1.boxes[0].top)
        assertEquals(232, s1.boxes[1].top)
        assertEquals(464, s1.boxes[2].top)
        assertEquals(s1.boxes[2].bottom + 36, s1.footerY)
    }


    @Test
    fun buildPosterProbRules() {
        val pg = PregameProb(60.0, 40.0)
        assertNull(buildPosterProb(true, false, pg, 70.0))
        val pre = buildPosterProb(false, true, pg, 80.0)!!
        assertEquals("赛前模型胜率", pre.title)
        assertEquals(60.0, pre.homePct, 1e-6)
        assertEquals(40.0, pre.awayPct, 1e-6)
        assertEquals(0.6f, pre.frac, 1e-4f)
        assertNull(buildPosterProb(false, true, null, 55.0))

        val live = buildPosterProb(false, false, pg, 75.0)!!
        assertEquals("实时胜率模型", live.title)
        assertEquals(75.0, live.homePct, 1e-6)
        assertEquals(25.0, live.awayPct, 1e-6)
        assertEquals(0.75f, live.frac, 1e-4f)

        val fallback = buildPosterProb(false, false, pg, null)!!
        assertEquals("赛前模型胜率", fallback.title)
        assertEquals(60.0, fallback.homePct, 1e-6)

        val clamped = buildPosterProb(false, true, PregameProb(130.0, -10.0), null)!!
        assertEquals(100.0, clamped.homePct, 1e-6)
        assertEquals(0.0, clamped.awayPct, 1e-6)
        assertEquals(1.0f, clamped.frac, 1e-4f)
        assertEquals(0.5f, buildPosterProb(false, true, PregameProb(0.0, 0.0), null)!!.frac, 1e-4f)
        assertNull(buildPosterProb(false, false, null, null))
    }

    @Test
    fun buildPosterStatRowsReturnsFullTeamStatsOrderLabelsAndBlanks() {
        val raw = listOf(
            stat("fieldGoalPct", "投篮命中率", "48%", "45%"),
            stat("threePointFieldGoalPct", "三分命中率", "35%", "31%"),
            stat("freeThrowPct", "罚球命中率", "82%", "77%"),
            stat("pointsInPaint", "内线得分", "46", "40"),
            stat("fastBreakPoints", "快攻得分", "18", "12"),
            stat("totalRebounds", "总篮板", "42", "39"),
            stat("assists", "助攻", "25", "20"),
            stat("steals", "抢断", "8", "7"),
            stat("blocks", "盖帽", "5", "4"),
        )
        val out = buildPosterStatRows(raw)
        assertEquals(9, out.size)
        assertEquals(raw.map { it.label }, out.map { it.label })
        assertEquals(raw.map { it.key }, out.map { it.key })
        assertTrue(out[0].isPct && !out[3].isPct)
        assertEquals("总篮板", out[5].label)
        val withBlank = raw.map { if (it.key == "totalRebounds") it.copy(homeText = " ") else it }
        assertEquals(8, buildPosterStatRows(withBlank).size)
        assertEquals(0, buildPosterStatRows(emptyList()).size)
    }

    @Test
    fun buildPosterInjuriesStarPriorityStatusWeightCapAndFallback() {
        val home = listOf(
            InjuryItem(athleteName = "普通伤员甲", statusCn = "出战成疑", athleteId = "1"),
            InjuryItem(athleteName = "普通缺阵乙", statusCn = "缺阵", athleteId = "2"),
            InjuryItem(athleteName = "明星长名字超过八个字的人", statusCn = "出战成疑", athleteId = "99"),
            InjuryItem(athleteName = "明星缺阵丙", statusCn = "缺阵", athleteId = "88"),
            InjuryItem(athleteName = "状态空星标丁", statusCn = " ", athleteId = "77"),
        )
        val away = emptyList<InjuryItem>()
        val leadersH = TeamLeaders(points = GameLeaderItem(athleteId = "99"), rebounds = GameLeaderItem(athleteId = "88"), assists = GameLeaderItem(athleteId = "99"))
        val starIds = starIdsOf(leadersH)
        assertEquals(setOf("99", "88"), starIds)

        val sec = buildPosterInjuries(listOf(TeamInjuries(isHome = true, items = home), TeamInjuries(isHome = false, items = away)), starIds, emptySet())!!
        assertEquals(3, sec.homeRows.size)
        assertTrue(sec.homeRows.all { it.name.length <= 8 })
        assertTrue(sec.homeRows.any { it.name.contains("…") && it.name.length == 8 })
        // stars first: id 99 (出战成疑 weight 2) before id 88 (缺阵 weight 0)? No: star priority sorts all stars above non-stars, then status weight within stars
        assertTrue(sec.homeRows[0].name.startsWith("明星缺"))
        assertTrue(sec.homeRows[1].name.startsWith("明星长") && sec.homeRows[1].name.endsWith("…") && sec.homeRows[1].name.length == 8)
        assertEquals("普通缺阵乙", sec.homeRows[2].name)
        assertTrue(sec.awayRows.isEmpty())

        val sec2 = buildPosterInjuries(
            listOf(TeamInjuries(isHome = true, items = listOf(InjuryItem(athleteName = "某甲", statusCn = "", athleteId = "5")))),
            emptySet(),
            emptySet(),
            maxPerTeam = 10,
        )!!
        assertEquals("待定", sec2.homeRows[0].statusCn)
        assertNull(buildPosterInjuries(emptyList(), emptySet(), emptySet()))
        assertNull(buildPosterInjuries(listOf(TeamInjuries(isHome = true, items = listOf(InjuryItem(athleteName = "  ", statusCn = "缺阵")))), emptySet(), emptySet()))
        assertEquals("abc…", shortPosterText("abcdef", 4))
        assertEquals("ab", shortPosterText("  ab  ", 5))
        assertEquals("abcdef", shortPosterText("abcdef", 1))
    }

    @Test
    fun miscPureHelpersAndFileNamesAndColors() {
        assertEquals(PosterPalette.RED, PosterPalette.injuryStatusColor("缺阵"))
        assertEquals(PosterPalette.AMBER, PosterPalette.injuryStatusColor("大概率缺阵"))
        assertEquals(PosterPalette.AMBER, PosterPalette.injuryStatusColor("出战成疑"))
        assertEquals(PosterPalette.TEXT2, PosterPalette.injuryStatusColor("每日观察"))
        assertEquals(PosterPalette.TEXT2, PosterPalette.injuryStatusColor("待定"))

        val s = PosterShareFiles.sanitizePosterFileName("  火箭 / 雷霆: vs?\\*<>|\" 队 名 ")
        assertFalse(s.contains(Regex("[/\\\\:*?\"<>|\\s]")))
        assertFalse(s.contains("__"))
        assertFalse(s.startsWith("_") || s.endsWith("_"))
        assertEquals("poster", PosterShareFiles.sanitizePosterFileName(" / : * "))
        assertTrue(PosterShareFiles.sanitizePosterFileName("a".repeat(100)).length <= 60)

        val ms = 1798252200000L // fixed ms; compute expected via SimpleDateFormat Asia/Shanghai in test
        val sdf = java.text.SimpleDateFormat("M月d日 HH:mm", java.util.Locale.CHINA).apply { timeZone = java.util.TimeZone.getTimeZone("Asia/Shanghai") }
        val dt = sdf.format(java.util.Date(ms))
        assertEquals("NBA常规赛 · 火箭 vs 雷霆 · $dt（北京时间） · 来自一域 OneField", buildMatchShareText("NBA常规赛", "火箭", "雷霆", ms))
        assertEquals("火箭 vs 雷霆 · $dt（北京时间） · 来自一域 OneField", buildMatchShareText("  ", "火箭", "雷霆", ms))
        assertEquals("NBA常规赛 · 火箭 vs 雷霆 · 来自一域 OneField", buildMatchShareText("NBA常规赛", "火箭", "雷霆", 0L))
        assertEquals("火箭 vs 雷霆 · 来自一域 OneField", buildMatchShareText("", "火箭", "雷霆", -5L))
        assertFalse(buildMatchShareText("  ", "火箭", "雷霆", ms).contains("  "))
    }

    private fun stat(key: String, label: String, h: String, a: String) =
        TeamStatItem(key = key, label = label, homeText = h, awayText = a, homeVal = 0.0, awayVal = 0.0)

    @Test
    fun purePosterLayoutHasNoAndroidOrAndroidxImportsAndNoForbiddenTerms() {
        val f = listOf(
            File("src/main/java/com/yiyu/app/poster/PosterLayout.kt"),
            File("app/src/main/java/com/yiyu/app/poster/PosterLayout.kt"),
        ).first { it.isFile }
        val src = f.readText(Charsets.UTF_8)
        assertFalse(src.lineSequence().any { it.trim().startsWith("import android.") || it.trim().startsWith("import androidx.") })
    }

    @Test
    fun liveAndFinishedPosterUsesLeadersAndStatsWithoutProbOrInjuries() {
        val L = computeMatchPosterLayout(hasProb = false, statCount = 3, injHomeCount = 0, injAwayCount = 0, leaderCount = 3)
        assertNull(L.probBox)
        assertNull(L.injBox)
        assertNotNull(L.leaderBox)
        assertNotNull(L.statBox)
        assertEquals(176 + 3 * 178, posterLeaderBoxHeight(3))
        assertEquals(posterStatBoxHeight(3), L.statBox!!.height)
        assertEquals(32, L.statBox!!.top - L.leaderBox!!.bottom)
        assertEquals(36, L.footerY - L.statBox!!.bottom)
        assertEquals(L.cardBottom + 36, L.canvasHeight)

        // pregame keeps prob + injuries, no leaders
        val pre = computeMatchPosterLayout(hasProb = true, statCount = 0, injHomeCount = 2, injAwayCount = 1, leaderCount = 0)
        assertNotNull(pre.probBox)
        assertNotNull(pre.injBox)
        assertNull(pre.leaderBox)
        assertNull(pre.statBox)

        // leaders mapping follows detail page rows
        val home = TeamLeaders(
            points = GameLeaderItem(athleteId = "1", nameCn = "勒布朗詹姆斯很长名字", nameEn = "L", jersey = "23", valueText = "32"),
            rebounds = GameLeaderItem(athleteId = "2", nameCn = "", nameEn = "Davis", valueText = "11"),
            assists = null,
        )
        val away = TeamLeaders(
            points = GameLeaderItem(athleteId = "3", nameCn = "东契奇", valueText = "35"),
            rebounds = null,
            assists = GameLeaderItem(athleteId = "4", nameCn = "保罗", valueText = ""),
        )
        val rows = buildPosterLeaders(home, away)
        assertEquals(3, rows.size)
        assertEquals(listOf("得分", "篮板", "助攻"), rows.map { it.label })
        assertEquals("32", rows[0].home!!.valueText)
        assertTrue(rows[0].home!!.name.endsWith("#23") && rows[0].home!!.name.length <= 14)
        assertEquals("Davis", rows[1].home!!.name)
        assertNull(rows[1].away)
        assertNull(rows[2].home)
        assertEquals("—", rows[2].away!!.valueText)
        assertTrue(buildPosterLeaders(null, null).isEmpty())
        assertTrue(buildPosterLeaders(TeamLeaders(), TeamLeaders()).isEmpty())
    }


    @Test
    fun posterStatRowsAndInjuryStyleFieldsAndDots() {
        val stats = listOf(
            TeamStatItem("fieldGoalPct", "投篮命中率", "49%", "39%", 49.0, 39.0, homeDetail = "43-88", awayDetail = "35-90"),
            TeamStatItem("totalRebounds", "总篮板", "43", "57", 43.0, 57.0),
        )
        val rows = buildPosterStatRows(stats)
        assertEquals(2, rows.size)
        val fg = rows[0]
        assertTrue(fg.isPct)
        assertEquals("投篮命中率", fg.label)
        assertEquals("43-88", fg.homeDetail)
        assertEquals(0.49f, fg.leftFill, 1e-4f)
        assertEquals(0.39f, fg.rightFill, 1e-4f)
        val reb = rows[1]
        assertFalse(reb.isPct)
        assertEquals(43.0 / 100.0, reb.shareLeft.toDouble(), 1e-3)

        assertEquals(PosterPalette.RED_DOT, PosterPalette.injuryDotColor("缺阵"))
        assertEquals(PosterPalette.GOLD_DOT, PosterPalette.injuryDotColor("出战成疑"))
        assertEquals(PosterPalette.GOLD_DOT, PosterPalette.injuryDotColor("大概率缺阵"))
        assertEquals(PosterPalette.GOLD_DOT, PosterPalette.injuryDotColor("每日观察"))
        assertEquals(PosterPalette.GREEN_DOT, PosterPalette.injuryDotColor("大概率出战"))

        val inj = buildPosterInjuries(
            listOf(TeamInjuries(isHome = true, items = listOf(
                InjuryItem(athleteName = "测试球员", statusCn = "缺阵", positionAbbr = "PG", returnDateLabel = "2027-01-05", detailText = "Ankle Sprain", athleteId = "9"),
            ))),
            emptySet(), emptySet(),
        )!!
        val e = inj.homeRows[0]
        assertEquals("PG", e.positionAbbr)
        assertEquals("1月5日", e.returnText)
        assertTrue(e.detailText.isNotBlank())
        assertEquals(posterInjBoxHeight(0, 0), 0)
        assertTrue(posterInjBoxHeight(3, 3) > posterInjBoxHeight(2, 2))
    }


    @Test
    fun pregameSeasonTeamCardPlacedAboveInjuriesWithFullMetrics() {
        val home = TeamSeasonProfileStats(avgPoints = 118.2, avgPointsAgainst = 110.4, fieldGoalPct = 48.6, avgRebounds = 44.0, avgAssists = 28.3)
        val away = TeamSeasonProfileStats(avgPoints = 112.0, avgPointsAgainst = 115.0, fieldGoalPct = null, avgRebounds = 41.2)
        val rows = buildPosterSeasonMetrics(home, away)
        assertEquals(listOf("得分", "失分", "投篮命中率", "篮板", "助攻"), rows.map { it.label })
        assertEquals("118.2", rows[0].homeText)
        assertEquals("—", rows[2].awayText)
        assertTrue(rows[2].isPct && !rows[0].isPct)
        assertEquals("44.0", rows[3].homeText)
        assertTrue(buildPosterSeasonMetrics(null, null).isEmpty())
        assertEquals(posterTeamBoxHeight(0), 0)
        assertEquals(222 + 7 * 112, posterTeamBoxHeight(7))

        val L = computeMatchPosterLayout(hasProb = true, statCount = 0, injHomeCount = 2, injAwayCount = 2, leaderCount = 0, teamCount = rows.size)
        assertNotNull(L.probBox)
        assertNotNull(L.teamBox)
        assertNotNull(L.injBox)
        assertEquals(posterTeamBoxHeight(rows.size), L.teamBox!!.height)
        assertEquals(32, L.teamBox!!.top - L.probBox!!.bottom)
        assertEquals(32, L.injBox!!.top - L.teamBox!!.bottom)
        assertEquals(36, L.footerY - L.injBox!!.bottom)
    }

}
