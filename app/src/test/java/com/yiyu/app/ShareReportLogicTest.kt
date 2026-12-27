package com.yiyu.app

import com.yiyu.app.data.MatchItem
import com.yiyu.app.data.MatchStatus
import com.yiyu.app.data.MatchTeam
import com.yiyu.app.data.SportKind
import com.yiyu.app.poster.buildLeagueChips
import com.yiyu.app.poster.buildReportRows
import com.yiyu.app.poster.computePosterStack
import com.yiyu.app.poster.computeReportPosterHeight
import com.yiyu.app.poster.filterReportByLeague
import com.yiyu.app.poster.shortLeagueLabelOf
import com.yiyu.app.poster.toggleMatchInSelection
import com.yiyu.app.poster.toggleSelectAllVisible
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

class ShareReportLogicTest {

    private fun mi(
        id: String,
        league: String,
        status: MatchStatus = MatchStatus.NOT_STARTED,
        startMs: Long = 1798403400000L,
        intro: String = league,
        liveStage: String? = null,
        statusDescOverride: String? = null,
        hs: Int? = null,
        as_: Int? = null,
    ) = MatchItem(
        matchId = id,
        businessType = "",
        sport = SportKind.BASKETBALL,
        status = status,
        statusDesc = statusDescOverride ?: "状态_$status",
        startTimeMs = startMs,
        dayTime = "",
        leagueIntro = intro,
        leagueName = league,
        home = MatchTeam("主队$id", null, hs, "h$id"),
        away = MatchTeam("客队$id", null, as_, "a$id"),
        winnerMemberId = null,
        liveStageText = liveStage,
    )

    @Test
    fun shortLeagueLabelStripsSuffixTruncatesAndFallbacks() {
        assertEquals("NBA", shortLeagueLabelOf("NBA常规赛"))
        assertEquals("英超", shortLeagueLabelOf("英超联赛"))
        assertEquals("英超", shortLeagueLabelOf("英超"))
        assertEquals("联赛", shortLeagueLabelOf("联赛"))
        assertEquals("常规赛", shortLeagueLabelOf("常规赛"))
        assertEquals("NBA", shortLeagueLabelOf("  ", "NBA常规赛"))
        assertEquals("赛事", shortLeagueLabelOf("", ""))
        assertEquals("NBA", shortLeagueLabelOf("篮球常规赛", "NBA常规赛"))
        assertEquals("英超", shortLeagueLabelOf("足球", "英超联赛"))
        assertEquals("欧洲冠军联赛", shortLeagueLabelOf("欧洲冠军联赛冠军"))
        assertEquals(6, shortLeagueLabelOf("欧洲冠军联赛冠军").length)
    }

    @Test
    fun leagueChipsDedupAndFilter() {
        val list = listOf(mi("1", "NBA常规赛"), mi("2", "英超联赛"), mi("3", "NBA常规赛"), mi("4", "英超联赛"))
        assertEquals(listOf("全部", "NBA", "英超"), buildLeagueChips(list))
        assertEquals(list, filterReportByLeague(list, "全部"))
        assertEquals(listOf("2", "4"), filterReportByLeague(list, "英超").map { it.matchId })
        assertEquals(listOf("1", "3"), filterReportByLeague(list, "NBA").map { it.matchId })
    }

    @Test
    fun toggleSingleRespectsMaxAndRemove() {
        var ids = listOf<String>()
        var tip: String? = null
        for (i in 1..12) {
            val r = toggleMatchInSelection(ids, "m$i")
            ids = r.first
            tip = r.second
        }
        assertEquals(12, ids.size)
        assertNull(tip)
        val capped = toggleMatchInSelection(ids, "m13")
        assertEquals(ids, capped.first)
        assertTrue(capped.second!!.contains("12"))
        val removed = toggleMatchInSelection(ids, "m5")
        assertEquals(11, removed.first.size)
        assertFalse("m5" in removed.first)
        assertNull(removed.second)
    }

    @Test
    fun toggleSelectAllVisibleOnlyAffectsVisibleAndCapsAt12() {
        val cur = listOf("a", "b", "x")
        // partial visible -> select all unselected in visible, keep "x" outside visible
        val (sel, tip1) = toggleSelectAllVisible(cur, listOf("c", "b", "d"))
        assertEquals(listOf("a", "b", "x", "c", "d"), sel)
        assertNull(tip1)

        // all visible already selected -> remove only visible, keep outside "a","x","d"
        val (desel, tip2) = toggleSelectAllVisible(sel, listOf("b", "c"))
        assertEquals(listOf("a", "x", "d"), desel)
        assertNull(tip2)

        // cap overflow truncates with message
        val cur11 = (1..11).map { "id$it" }
        val (capped, tip3) = toggleSelectAllVisible(cur11, listOf("n1", "n2", "n3"), maxTotal = 12)
        assertEquals(12, capped.size)
        assertEquals(cur11, capped.take(11))
        assertEquals("n1", capped.last())
        assertEquals("已达 12 场战报上限", tip3)

        // empty visible returns unchanged
        assertEquals(cur11, toggleSelectAllVisible(cur11, emptyList()).first)
    }

    @Test
    fun buildReportRowsKeepsCandidateOrderAndCrossLeagueFields() {
        val start = 1798403400000L // 2026-12-28 04:30 Asia/Shanghai? verify via SimpleDateFormat below
        val list = listOf(
            mi("m1", "NBA常规赛", MatchStatus.FINISHED, start, hs = 112, as_ = 108),
            mi("m2", "英超联赛", MatchStatus.NOT_STARTED, start),
            mi("m3", "NBA常规赛", MatchStatus.LIVE, start, liveStage = "第3节 5:12", hs = 71, as_ = 85),
            mi("m4", "英超联赛", MatchStatus.LIVE, start, liveStage = "", statusDescOverride = null),
        )
        val rows = buildReportRows(list, setOf("m4", "m2", "m1"))
        assertEquals(listOf("m1", "m2", "m4"), rows.map { it.matchId })
        assertEquals("完赛", rows[0].statusText)
        assertEquals("112:108", rows[0].centerText)
        assertEquals("英超", rows[1].leagueShort)
        assertEquals("未开始", rows[1].statusText)
        val expectedHm = SimpleDateFormat("HH:mm", Locale.CHINA).apply { timeZone = TimeZone.getTimeZone("Asia/Shanghai") }.format(Date(start))
        assertEquals(expectedHm, rows[1].centerText)
        assertFalse(rows[1].isLive)
        // m4 liveStage blank falls back to statusDesc
        assertEquals("状态_LIVE", rows[2].statusText)
        assertTrue(rows[2].isLive)

        val liveRows = buildReportRows(listOf(list[2]), setOf("m3"))
        assertEquals("第3节 5:12", liveRows[0].statusText)
        assertTrue(liveRows[0].isLive)

        val many = (1..15).map { mi("id$it", "NBA常规赛") }
        assertEquals(12, buildReportRows(many, (1..15).map { "id$it" }.toSet()).size)
    }

    @Test
    fun reportPosterHeightLinearAndMatchesComputeStack() {
        val h3 = computeReportPosterHeight(3)
        val h10 = computeReportPosterHeight(10)
        assertEquals(7 * 116, h10 - h3)
        assertEquals(1588, h10)
        val stack = computePosterStack(left = 80, width = 920, startY = 220, sectionHeights = listOf(32 + 3 * 116))
        assertEquals(stack.canvasHeight, h3)
        assertEquals(220 + stack.boxes[0].height + 36, stack.footerY)
    }

    @Test
    fun pureReportLogicHasNoAndroidImportsAndBaseToolsInternal() {
        val baseDir = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }
        for (rel in listOf("com/yiyu/app/poster/PosterLayout.kt", "com/yiyu/app/poster/ReportPosterLogic.kt")) {
            val src = File(baseDir, rel).readText(Charsets.UTF_8)
            assertFalse(src.lineSequence().any { it.trim().startsWith("import android.") || it.trim().startsWith("import androidx.") })
        }
        val rendererSrc = File(baseDir, "com/yiyu/app/poster/PosterBitmapRenderer.kt").readText(Charsets.UTF_8)
        for (needle in listOf(
            "internal fun drawPosterBaseCard(",
            "internal fun drawPosterBrandFooter(",
            "internal fun loadPosterBrandLogo(",
            "internal fun drawCenterY(",
            "internal suspend fun loadOneImage(appContext: Context, u: String, reqSize: Int = 300)",
            "internal suspend fun loadAllImages(",
            "internal val TF_BOLD",
        )) {
            assertTrue("missing internal base tool: $needle", rendererSrc.contains(needle))
        }
    }
}
