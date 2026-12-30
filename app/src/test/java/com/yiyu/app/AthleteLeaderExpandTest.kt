package com.yiyu.app

import com.yiyu.app.data.AppRepository
import com.yiyu.app.data.formatAthleteStatValue
import com.yiyu.app.data.parser.EspnParser
import com.yiyu.app.poster.AthleteLeaderPosterRow
import com.yiyu.app.poster.LEADER_POSTER_ROW_H
import com.yiyu.app.poster.buildAthleteLeaderPosterData
import com.yiyu.app.poster.computeAthleteLeaderPosterLayout
import com.yiyu.app.ui.state.AthleteStatCategories
import com.yiyu.app.ui.state.AllAthleteStatCategories
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AthleteLeaderExpandTest {

    private val baseDir: File = listOf(File("app/src/main/java"), File("src/main/java")).first { it.isDirectory }

    private fun readMain(rel: String): String = File(baseDir, rel).readText(Charsets.UTF_8)

    @Test
    fun allTenCategoriesAndAllowlist() {
        assertEquals(10, AllAthleteStatCategories.size)
        assertEquals(AthleteStatCategories.map { it.sortKey }, AllAthleteStatCategories.take(5).map { it.sortKey })
        val expectedExtra = listOf(
            "offensive.avgThreePointFieldGoalsMade",
            "offensive.fieldGoalPct",
            "offensive.threePointFieldGoalPct",
            "offensive.freeThrowPct",
            "general.avgMinutes",
        )
        assertEquals(expectedExtra, AllAthleteStatCategories.drop(5).map { it.sortKey })
        assertEquals(10, AllAthleteStatCategories.map { it.sortKey }.toSet().size)
        assertEquals(10, AllAthleteStatCategories.map { it.label }.toSet().size)
        AllAthleteStatCategories.forEach { c ->
            assertTrue(c.label.isNotBlank())
            assertTrue(c.unitLabel.isNotBlank())
            assertTrue(AppRepository.ALLOWED_ATHLETE_SORTS.contains(c.sortKey))
            assertTrue(c.sortKey.startsWith("offensive.") || c.sortKey.startsWith("general.") || c.sortKey.startsWith("defensive."))
        }
        assertEquals(10, AppRepository.ALLOWED_ATHLETE_SORTS.size)
    }

    @Test
    fun formatAthleteStatValuePctAndPlain() {
        assertEquals("68.4%", formatAthleteStatValue("fieldGoalPct", "68.4"))
        assertEquals("68.4%", formatAthleteStatValue("fieldGoalPct", "68.4%"))
        assertEquals("41.2%", formatAthleteStatValue("threePointFieldGoalPct", "41.2%"))
        assertEquals("91.5%", formatAthleteStatValue("freeThrowPct", "91.5"))
        assertEquals("36.0", formatAthleteStatValue("avgPoints", "36.0"))
        assertEquals("4.8", formatAthleteStatValue("avgThreePointFieldGoalsMade", "4.8"))
        assertEquals("36.7", formatAthleteStatValue("avgMinutes", "36.7"))
        assertEquals("—", formatAthleteStatValue("fieldGoalPct", ""))
        assertEquals("—", formatAthleteStatValue("fieldGoalPct", null))
        assertEquals("—", formatAthleteStatValue("fieldGoalPct", "—"))
        assertEquals("N/A", formatAthleteStatValue("fieldGoalPct", "N/A"))
    }

    @Test
    fun parserSupportsNewSortStatKeys() {
        val json = """
            {
              "categories": [
                {"name": "offensive", "names": ["fieldGoalPct", "avgThreePointFieldGoalsMade", "avgPoints"]},
                {"name": "general", "names": ["gamesPlayed", "avgMinutes"]}
              ],
              "athletes": [
                {
                  "athlete": {"id": "101", "displayName": "Tester One", "teamShortName": "LAL"},
                  "categories": [
                    {"name": "offensive", "totals": ["68.4", "4.8", "25.3"]},
                    {"name": "general", "totals": ["62", "36.7"]}
                  ]
                }
              ]
            }
        """.trimIndent()
        val list = EspnParser.parseAthleteSeasonStats(json)
        assertEquals(1, list.size)
        val s = list[0].stats
        assertEquals("68.4", s["fieldGoalPct"])
        assertEquals("4.8", s["avgThreePointFieldGoalsMade"])
        assertEquals("62", s["gamesPlayed"])
        assertEquals("36.7", s["avgMinutes"])
        assertEquals("68.4%", formatAthleteStatValue("fieldGoalPct", s["fieldGoalPct"]))
    }

    @Test
    fun posterSpecRowCapAndLinearHeight() {
        val rows15 = (1..15).map { i ->
            AthleteLeaderPosterRow(rank = i, nameText = "球员$i", teamText = "球队", valueText = "${30 - i}.0", headshotUrl = null)
        }
        val d1 = buildAthleteLeaderPosterData(rows15, "投篮命中率", "投篮命中率")
        assertEquals(10, d1.rows.size)
        assertEquals((1..10).toList(), d1.rows.map { it.rank })
        assertEquals("投篮命中率榜", d1.pillLabel)
        assertEquals("赛季场均 · Top 10", d1.subtitle)
        assertTrue(d1.noteText.contains("投篮命中率仅供参考"))

        val d2 = buildAthleteLeaderPosterData(rows15.take(3), "得分榜", "场均得分")
        assertEquals("得分榜", d2.pillLabel)
        assertEquals(3, d2.rows.size)
        assertEquals("赛季场均 · Top 3", d2.subtitle)

        val l10 = computeAthleteLeaderPosterLayout(10)
        val l5 = computeAthleteLeaderPosterLayout(5)
        assertTrue(l10.canvasHeight > l5.canvasHeight)
        assertEquals(5 * LEADER_POSTER_ROW_H, l10.canvasHeight - l5.canvasHeight)
        assertEquals(5 * LEADER_POSTER_ROW_H, l10.listBox.height - l5.listBox.height)
    }

    @Test
    fun leaderBarFractionRules() {
        assertEquals(0.5f, com.yiyu.app.poster.athleteLeaderBarFraction("50.0%", 100.0, true), 1e-5f)
        assertEquals(0.684f, com.yiyu.app.poster.athleteLeaderBarFraction("68.4", 100.0, true), 1e-5f)
        assertEquals(0.5f, com.yiyu.app.poster.athleteLeaderBarFraction("36.0", 72.0, false), 1e-5f)
        assertEquals(1f, com.yiyu.app.poster.athleteLeaderBarFraction("36.0", 36.0, false), 1e-5f)
        assertEquals(0f, com.yiyu.app.poster.athleteLeaderBarFraction("—", 36.0, false), 1e-5f)
        assertEquals(0f, com.yiyu.app.poster.athleteLeaderBarFraction("0.0", 36.0, false), 1e-5f)
        assertTrue(buildAthleteLeaderPosterData(listOf(AthleteLeaderPosterRow(1, "A", "B", "50.0%", null)), "三分命中率", "三分命中率", isPercent = true).isPercent)
    }

    @Test
    fun sourceGuards() {
        val repoSrc = readMain("com/yiyu/app/data/AppRepository.kt")
        val expectedAll = listOf(
            "offensive.avgPoints", "general.avgRebounds", "offensive.avgAssists", "defensive.avgSteals", "defensive.avgBlocks",
            "offensive.avgThreePointFieldGoalsMade", "offensive.fieldGoalPct", "offensive.threePointFieldGoalPct", "offensive.freeThrowPct", "general.avgMinutes",
        )
        expectedAll.forEach { k -> assertTrue(repoSrc.contains("\"$k\"")) }

        val vmSrc = readMain("com/yiyu/app/ui/state/LeagueDataViewModel.kt")
        assertTrue(vmSrc.contains("activeStatSortKey"))
        assertTrue(vmSrc.contains("if (activeStatSortKey == sortKey) athleteStats = withCnNames(rows)"))
        assertTrue(vmSrc.contains("loadAthletes(activeStatSortKey, true)"))

        val screenSrc = readMain("com/yiyu/app/ui/screens/LeagueDataScreen.kt")
        assertTrue(screenSrc.contains("ld_ath_seg"))
        assertTrue(screenSrc.contains("LazyRow"))
        assertTrue(screenSrc.contains("formatAthleteStatValue"))
        assertTrue(screenSrc.contains("ld_nba_ath_cap"))
        assertTrue(screenSrc.contains("onSelected = { slot -> pairs.getOrNull(slot)?.first?.let { onSelectLeague(it) } }"))
        assertTrue(screenSrc.contains("renderAthleteLeaderPoster("))
        assertTrue(screenSrc.contains("PosterPreviewDialog("))

        val segStart = screenSrc.indexOf("item(key = \"ld_ath_seg\"")
        val segEnd = screenSrc.indexOf("item(key = \"ld_ath_table\"", segStart)
        assertTrue(segStart >= 0 && segEnd > segStart)
        assertFalse("chip click must not auto-scroll selected chip to first slot", screenSrc.substring(segStart, segEnd).contains("animateScrollToItem"))

        val specSrc = readMain("com/yiyu/app/poster/AthleteLeaderPosterSpec.kt")
        val dispSrc = readMain("com/yiyu/app/data/AthleteStatDisplay.kt")
        listOf(specSrc, dispSrc).forEach { s ->
            assertFalse(s.contains("import android"))
            assertFalse(s.contains("java.time"))
        }

        val rendererSrc = readMain("com/yiyu/app/poster/AthleteLeaderPosterRenderer.kt")
        assertTrue(rendererSrc.contains("dark: Boolean = false"))
        assertTrue(rendererSrc.contains("loadAllImages"))
        assertTrue(rendererSrc.contains("athleteLeaderBarFraction("))
        assertFalse(rendererSrc.contains("." + "recycle" + "("))

        val forbidden = listOf("评" + "分", "打" + "分", "赔" + "率", "盘" + "口", "Money" + "line", "re" + "cycle(", "material" + "3", "Material" + "Theme")
        listOf(specSrc, dispSrc, rendererSrc, vmSrc, screenSrc).forEach { text ->
            forbidden.forEach { w -> assertFalse("forbidden token $w", text.contains(w)) }
        }
    }
}
