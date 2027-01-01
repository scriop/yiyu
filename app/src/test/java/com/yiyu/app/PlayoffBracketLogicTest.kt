package com.yiyu.app

import com.yiyu.app.data.LeagueStandingRow
import com.yiyu.app.data.PlayoffBracketLogic
import com.yiyu.app.poster.PLAYOFF_PLAYIN_BLOCK_H
import com.yiyu.app.poster.computePlayoffSimPosterLayout
import com.yiyu.app.poster.playoffConfPosterHeight
import java.io.File
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayoffBracketLogicTest {

    private val baseDir: File = listOf(File("app/src/main/java"), File("src/main/java")).first { it.isDirectory }

    private fun readMain(rel: String): String = File(baseDir, rel).readText(Charsets.UTF_8)

    private fun row(teamKey: String?, rank: Int, group: String, nameCn: String): LeagueStandingRow {
        val wins = 60 - rank
        val losses = 20 + rank
        return LeagueStandingRow(
            teamKey = teamKey,
            espnTeamId = (teamKey ?: "t$rank").removePrefix("E").removePrefix("W") + group.first(),
            nameCn = nameCn,
            nameEn = nameCn,
            abbr = "T$rank",
            logoUrl = "https://example.test/logo_$teamKey.png",
            groupLabel = group,
            rank = rank,
            wins = wins,
            losses = losses,
            draws = 0,
            played = wins + losses,
            winPct = 0.5,
            gamesBack = "0.0",
            points = null,
            goalDiff = null,
            streak = null,
        )
    }

    private fun full30(): List<LeagueStandingRow> {
        val list = mutableListOf<LeagueStandingRow>()
        for (r in 1..15) list.add(row("E$r", r, "东部", "东${r}队"))
        for (r in 1..15) list.add(row("W$r", r, "西部", "西${r}队"))
        return list.shuffled(Random(42))
    }

    @Test
    fun groupFilteringAndRankSorting() {
        val rows = full30()
        val east = PlayoffBracketLogic.buildConferenceBracket(rows, true, true)
        assertNotNull(east)
        assertEquals("东部联盟", east!!.title)
        assertEquals(listOf("7 vs 8", "9 vs 10"), east.playInPairs.map { it.label })
        assertEquals("东7队", east.playInPairs[0].left.nameCn)
        assertEquals(7, east.playInPairs[0].left.seed)
        assertEquals("东8队", east.playInPairs[0].right.nameCn)
        assertEquals("东9队", east.playInPairs[1].left.nameCn)
        assertEquals("东10队", east.playInPairs[1].right.nameCn)

        val west = PlayoffBracketLogic.buildConferenceBracket(rows, false, true)
        assertNotNull(west)
        assertEquals("西部联盟", west!!.title)
        assertEquals("西7队", west.playInPairs[0].left.nameCn)
        assertEquals("西8队", west.playInPairs[0].right.nameCn)

        assertNull(PlayoffBracketLogic.buildConferenceBracket(rows.filter { it.groupLabel != "东部" }, true, true))
        assertNull(PlayoffBracketLogic.buildConferenceBracket(rows.filterNot { it.groupLabel == "东部" && it.rank > 9 }, true, true))
    }

    @Test
    fun playInIncludedNeverSimulatesSeatsAlwaysTbd() {
        val rows = full30()
        val b = PlayoffBracketLogic.buildConferenceBracket(rows, true, true)!!
        assertEquals(listOf("1 vs 8", "4 vs 5", "3 vs 6", "2 vs 7"), b.firstRoundPairs.map { it.label })

        val r0 = b.firstRoundPairs[0]
        assertFalse(r0.left.isTbd)
        assertEquals("东1队", r0.left.nameCn)
        assertEquals(1, r0.left.seed)
        assertTrue(r0.right.isTbd)
        assertEquals(8, r0.right.seed)
        assertEquals("待定", r0.right.nameCn)
        assertTrue(r0.right.espnTeamId.isEmpty())
        assertTrue(r0.right.key.isEmpty())
        assertNull(r0.right.logoUrl)

        val r1 = b.firstRoundPairs[1]
        assertEquals("东4队", r1.left.nameCn)
        assertEquals("东5队", r1.right.nameCn)
        assertFalse(r1.left.isTbd || r1.right.isTbd)

        val r2 = b.firstRoundPairs[2]
        assertEquals("东3队", r2.left.nameCn)
        assertEquals("东6队", r2.right.nameCn)
        assertFalse(r2.left.isTbd || r2.right.isTbd)

        val r3 = b.firstRoundPairs[3]
        assertEquals("东2队", r3.left.nameCn)
        assertTrue(r3.right.isTbd)
        assertEquals(7, r3.right.seed)

        val concreteNames = b.firstRoundPairs.flatMap { listOf(it.left, it.right) }.filterNot { it.isTbd }.map { it.nameCn }
        assertFalse("东7队" in concreteNames)
        assertFalse("东8队" in concreteNames)
        assertFalse(b.playInPairs.any { it.left.isTbd || it.right.isTbd })
    }

    @Test
    fun playInSwitchOffDirectRegularSeasonPairing() {
        val b = PlayoffBracketLogic.buildConferenceBracket(full30(), true, false)!!
        assertTrue(b.playInPairs.isEmpty())
        assertEquals(listOf("1 vs 8", "4 vs 5", "3 vs 6", "2 vs 7"), b.firstRoundPairs.map { it.label })
        assertEquals("东8队", b.firstRoundPairs[0].right.nameCn)
        assertFalse(b.firstRoundPairs[0].right.isTbd)
        assertEquals("东7队", b.firstRoundPairs[3].right.nameCn)
        assertFalse(b.firstRoundPairs[3].right.isTbd)
    }

    @Test
    fun topOneSummaryAndRowKey() {
        val rows = full30()
        val summary = PlayoffBracketLogic.topOneSummary(rows)
        assertTrue(summary.contains("东1队") && summary.contains("西1队"))
        assertTrue(PlayoffBracketLogic.topOneSummary(emptyList()).isNotBlank())
        assertEquals("id:99", PlayoffBracketLogic.rowKeyOf(row(null, 3, "东部", "无key队").copy(espnTeamId = "99")))
    }

    @Test
    fun posterHeightAndSourceGuards() {
        val lTrue = computePlayoffSimPosterLayout(true)
        val lFalse = computePlayoffSimPosterLayout(false)
        assertEquals(1080, lTrue.canvasWidth)
        assertTrue(lTrue.canvasHeight > lFalse.canvasHeight)
        assertEquals(2 * PLAYOFF_PLAYIN_BLOCK_H, lTrue.canvasHeight - lFalse.canvasHeight)
        assertEquals(playoffConfPosterHeight(true), lTrue.eastBox.height)
        assertEquals(playoffConfPosterHeight(false), lFalse.eastBox.height)

        val logicSrc = readMain("com/yiyu/app/data/PlayoffBracketLogic.kt")
        val specSrc = readMain("com/yiyu/app/poster/PlayoffSimPosterSpec.kt")
        listOf(logicSrc, specSrc).forEach { s ->
            assertFalse(s.contains("import android"))
            assertFalse(s.contains("import androidx"))
            assertFalse(s.contains("java.time"))
        }

        val rendererSrc = readMain("com/yiyu/app/poster/PlayoffSimPosterRenderer.kt")
        assertTrue(rendererSrc.contains("dark: Boolean = false"))
        assertTrue(rendererSrc.contains("drawTeamLogo"))
        assertTrue(rendererSrc.contains("loadAllImages"))
        assertFalse(rendererSrc.contains("." + "recycle" + "("))

        val screenSrc = readMain("com/yiyu/app/ui/screens/PlayoffSimScreen.kt")
        assertFalse(screenSrc.contains("ShareSheetShell"))
        assertFalse(screenSrc.contains("确认第"))
        assertFalse(screenSrc.contains("selectPlayInSeat"))
        assertFalse(screenSrc.contains("playoffSimConfirmedSeedsJson"))
        assertTrue(screenSrc.contains("wrapContentWidth()"))
        assertTrue(screenSrc.contains("Arrangement.spacedBy(6.dp)"))

        val ss = readMain("com/yiyu/app/data/SettingsStore.kt")
        assertFalse(ss.contains("playoffSimConfirmedSeedsJson"))

        val forbidden = listOf("评" + "分", "打" + "分", "赔" + "率", "盘" + "口", "Money" + "line", "re" + "cycle(", "material" + "3", "Material" + "Theme")
        listOf(logicSrc, specSrc, rendererSrc, screenSrc, readMain("com/yiyu/app/ui/state/PlayoffSimViewModel.kt")).forEach { text ->
            forbidden.forEach { w -> assertFalse("forbidden token $w", text.contains(w)) }
        }

        val appRoot = readMain("com/yiyu/app/AppRoot.kt")
        val psIdx = appRoot.indexOf("entry<PlayoffSimRoute> {")
        assertTrue(psIdx >= 0)
        val nextEntry = appRoot.indexOf("entry<", psIdx + 10)
        assertTrue(nextEntry > psIdx)
        assertFalse(appRoot.substring(psIdx, nextEntry).contains("detailExpansion"))
        assertEquals(16, appRoot.split("transition = if (reduceMotion) NavTransitions.None else detailExpansion").size - 1)

        val ld = readMain("com/yiyu/app/ui/screens/LeagueDataScreen.kt")
        assertTrue(ld.contains("ld_nba_playoff_sim_entry"))
        assertTrue(ld.contains("onSelected = { slot -> pairs.getOrNull(slot)?.first?.let { onSelectLeague(it) } }"))
        assertTrue(ld.indexOf("ld_nba_stand_cap") < ld.indexOf("ld_nba_playoff_sim_entry"))
        assertTrue(ld.indexOf("ld_nba_playoff_sim_entry") < ld.indexOf("ld_nba_east"))
    }
}
