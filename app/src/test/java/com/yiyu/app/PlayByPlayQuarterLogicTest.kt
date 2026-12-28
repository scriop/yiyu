package com.yiyu.app

import com.yiyu.app.data.HupuLivePlay
import com.yiyu.app.data.MatchFilterLogic
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayByPlayQuarterLogicTest {

    private fun play(
        id: Long,
        quarter: Int,
        text: String = "回合",
        note: Boolean = false,
        score: String = "0:0",
    ): HupuLivePlay = HupuLivePlay(
        id = id,
        quarter = quarter,
        clock = "12:00",
        team = "",
        text = text,
        score = score,
        important = false,
        note = note,
    )

    @Test
    fun quartersIncludeNoteStartRowForNextQuarterImmediately() {
        val plays = listOf(
            play(1, 1, "第1节开始", note = true),
            play(2, 1, "得分", score = "2:0"),
            play(3, 2, "第2节开始", note = true),
            play(4, 2, "篮板"),
            play(5, 3, "投篮未中"),
            play(6, 4, "第4节开始", note = true),
        )
        assertEquals(listOf(1, 2, 3, 4), MatchFilterLogic.playByPlayQuarters(plays, "第3节 · 00:05", isLive = true))
    }

    @Test
    fun liveStageTextSuppliesNewQuarterBeforeAnyPlayOfItExists() {
        val plays = listOf(play(1, 1), play(2, 2), play(3, 3))
        assertEquals(listOf(1, 2, 3, 4), MatchFilterLogic.playByPlayQuarters(plays, "第4节 · 12:00", isLive = true))
        assertEquals(listOf(1, 2, 3), MatchFilterLogic.playByPlayQuarters(plays, "第4节 · 12:00", isLive = false))
    }

    @Test
    fun halftimeDoesNotAddNextQuarterEarlyAndNonLiveIgnoresStage() {
        val only12 = listOf(play(1, 2), play(2, 1), play(3, 2), play(4, 0, "开场提示", note = true))
        assertEquals(listOf(1, 2), MatchFilterLogic.playByPlayQuarters(only12, "中场休息", isLive = true))
        assertEquals(listOf(1, 2), MatchFilterLogic.playByPlayQuarters(only12, "中场休息", isLive = true))
        assertEquals(listOf(1, 2), MatchFilterLogic.playByPlayQuarters(only12, "第3节 · 11:59", isLive = false))
        assertEquals(listOf(1, 2), MatchFilterLogic.playByPlayQuarters(only12, null, isLive = true))
        assertEquals(listOf(1, 2), MatchFilterLogic.playByPlayQuarters(only12, "第4节 · 12:00", isLive = false))
    }

    @Test
    fun quartersAreDeduplicatedSortedAndBounded() {
        val plays = listOf(play(1, 5), play(2, 1), play(3, 3), play(4, 1), play(5, 2))
        assertEquals(listOf(1, 2, 3, 5), MatchFilterLogic.playByPlayQuarters(plays, null, isLive = false))
        assertEquals(listOf(1, 2, 3, 5), MatchFilterLogic.playByPlayQuarters(plays, "第99节 · 1:00", isLive = true))
    }

    @Test
    fun filterByQuarterKeepsOrderAndNoteRows() {
        val plays = listOf(
            play(1, 1, "得分A"),
            play(2, 4, "第4节开始", note = true),
            play(3, 2, "换人"),
            play(4, 4, "篮板"),
            play(5, 4, "暂停", note = true),
        )
        assertEquals(plays, MatchFilterLogic.filterPlaysByQuarter(plays, null))
        assertTrue(MatchFilterLogic.filterPlaysByQuarter(plays, null) === plays)
        val q4 = MatchFilterLogic.filterPlaysByQuarter(plays, 4)
        assertEquals(listOf(2L, 4L, 5L), q4.map { it.id })
        assertEquals(listOf(true, false, true), q4.map { it.note })
        assertEquals(emptyList<HupuLivePlay>(), MatchFilterLogic.filterPlaysByQuarter(plays, 9))
    }

    @Test
    fun matchFilterSourceStaysPureJvmAndScreenUsesQuarterFilterWithoutForbiddenApis() {
        val baseDir = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }
        val mf = File(baseDir, "com/yiyu/app/data/MatchFilter.kt").readText(Charsets.UTF_8)
        assertFalse(mf.contains("import android."))
        assertFalse(mf.contains("import androidx."))

        val screen = File(baseDir, "com/yiyu/app/ui/screens/MatchDetailScreen.kt").readText(Charsets.UTF_8)
        assertTrue(screen.contains("MatchFilterLogic.filterPlaysByQuarter"))
        assertTrue(screen.contains("MatchFilterLogic.playByPlayQuarters"))
        assertTrue(screen.contains("vm.loadPlayByPlay(forceRefresh = false)"))
        assertTrue(screen.contains("selectedQuarter = q"))
        assertFalse(screen.contains("androidx.navigation3"))
    }
}
