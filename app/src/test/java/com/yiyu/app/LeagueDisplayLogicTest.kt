package com.yiyu.app

import com.yiyu.app.data.LeagueDisplayLogic
import com.yiyu.app.data.LEAGUE_MAIN_PATHS
import com.yiyu.app.data.MatchItem
import com.yiyu.app.data.MatchStatus
import com.yiyu.app.data.MatchTeam
import com.yiyu.app.data.SportKind
import com.yiyu.app.data.moveVisibleLeaguePath
import com.yiyu.app.data.parseLeagueOrderAndVisible
import com.yiyu.app.data.resolveLeagueDefaultPath
import com.yiyu.app.data.toggleVisibleLeaguePath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LeagueDisplayLogicTest {

    private val pool = LEAGUE_MAIN_PATHS

    private fun m(league: String, sport: SportKind = SportKind.BASKETBALL): MatchItem =
        MatchItem(
            matchId = "id_${league}",
            businessType = "",
            sport = sport,
            status = MatchStatus.NOT_STARTED,
            statusDesc = "",
            startTimeMs = 1_800_000_000_000L,
            dayTime = "2026-12-29",
            leagueIntro = "",
            leagueName = league,
            home = MatchTeam("主", null, null, "h"),
            away = MatchTeam("客", null, null, "a"),
            winnerMemberId = null,
        )

    @Test
    fun parseOrderVisibleMatchesHomeChannelSemantics() {
        assertEquals(pool, parseLeagueOrderAndVisible("", pool))
        assertEquals(pool, parseLeagueOrderAndVisible("   ", pool))
        assertEquals(pool, parseLeagueOrderAndVisible("unknown1,unknown2", pool))
        assertEquals(
            listOf("soccer/eng.1", "soccer/ita.1"),
            parseLeagueOrderAndVisible("soccer/eng.1, bad, soccer/eng.1, soccer/ita.1", pool),
        )
        assertEquals(
            listOf("soccer/esp.1", "basketball/nba"),
            parseLeagueOrderAndVisible(" soccer/esp.1 , basketball/nba ", pool),
        )
        assertEquals(pool, LeagueDisplayLogic.parseLeagueOrderAndVisible("", pool))
    }

    @Test
    fun toggleKeepsAtLeastOneAndReinsertsInPoolOrder() {
        val (raw1, ok1) = toggleVisibleLeaguePath("basketball/nba", "basketball/nba", pool)
        assertFalse(ok1)
        assertEquals("basketball/nba", raw1)

        val (raw2, ok2) = toggleVisibleLeaguePath("unknown", "soccer/csl", pool)
        assertFalse(ok2)
        assertEquals("unknown", raw2)

        val (raw3, ok3) = toggleVisibleLeaguePath("soccer/ita.1,soccer/eng.1", "soccer/ger.1", pool)
        assertTrue(ok3)
        assertEquals("soccer/eng.1,soccer/ger.1,soccer/ita.1", raw3)

        val (raw4, ok4) = toggleVisibleLeaguePath("", "soccer/esp.1", pool)
        assertTrue(ok4)
        assertEquals(pool.filter { it != "soccer/esp.1" }.joinToString(","), raw4)
    }

    @Test
    fun moveAdjacentAndResolveDefaultFallback() {
        val raw = "soccer/esp.1,basketball/nba,soccer/ger.1"
        assertEquals("basketball/nba,soccer/esp.1,soccer/ger.1", moveVisibleLeaguePath(raw, "soccer/esp.1", 1, pool))
        assertEquals("soccer/esp.1,soccer/ger.1,basketball/nba", moveVisibleLeaguePath(raw, "soccer/ger.1", -1, pool))
        assertEquals(raw, moveVisibleLeaguePath(raw, "soccer/esp.1", -1, pool))
        assertEquals(raw, moveVisibleLeaguePath(raw, "soccer/ger.1", 1, pool))
        assertEquals(raw, moveVisibleLeaguePath(raw, "soccer/esp.1", 2, pool))
        assertEquals(raw, moveVisibleLeaguePath(raw, "soccer/eng.1", 1, pool))

        assertEquals("soccer/eng.1", resolveLeagueDefaultPath("soccer/eng.1", listOf("soccer/eng.1", "basketball/nba")))
        assertEquals("basketball/nba", resolveLeagueDefaultPath("soccer/eng.1", listOf("basketball/nba", "soccer/ger.1")))
        assertEquals("basketball/nba", resolveLeagueDefaultPath("soccer/eng.1", emptyList()))
    }

    @Test
    fun matchBucketsAndLeagueDisplayFilters() {
        assertEquals("basketball/nba", LeagueDisplayLogic.matchLeagueBucket(m("NBA常规赛")))
        assertEquals("basketball/nba", LeagueDisplayLogic.matchLeagueBucket(m("NBA季后赛")))
        assertEquals("soccer/eng.1", LeagueDisplayLogic.matchLeagueBucket(m("英超", SportKind.FOOTBALL)))
        assertEquals("soccer/esp.1", LeagueDisplayLogic.matchLeagueBucket(m("西甲", SportKind.FOOTBALL)))
        assertEquals("soccer/ger.1", LeagueDisplayLogic.matchLeagueBucket(m("德甲", SportKind.FOOTBALL)))
        assertEquals("soccer/ita.1", LeagueDisplayLogic.matchLeagueBucket(m("意甲", SportKind.FOOTBALL)))
        assertEquals("soccer/uefa.champions", LeagueDisplayLogic.matchLeagueBucket(m("欧冠联赛", SportKind.FOOTBALL)))
        assertEquals("CBA", LeagueDisplayLogic.matchLeagueBucket(m("CBA常规赛")))
        assertEquals("OTHER", LeagueDisplayLogic.matchLeagueBucket(m("欧联杯", SportKind.FOOTBALL)))
        assertEquals("OTHER", LeagueDisplayLogic.matchLeagueBucket(m("中超", SportKind.FOOTBALL)))
        assertEquals("OTHER", LeagueDisplayLogic.matchLeagueBucket(m("英雄联盟LPL", SportKind.ESPORTS)))

        val vis4 = pool.filterNot { it == "soccer/esp.1" || it == "soccer/ita.1" }
        assertFalse(LeagueDisplayLogic.matchesLeagueDisplay(m("西甲", SportKind.FOOTBALL), vis4, true, true))
        assertTrue(LeagueDisplayLogic.matchesLeagueDisplay(m("英超", SportKind.FOOTBALL), vis4, true, true))

        assertFalse(LeagueDisplayLogic.matchesLeagueDisplay(m("CBA常规赛"), vis4, showCba = false, showOther = true))
        assertTrue(LeagueDisplayLogic.matchesLeagueDisplay(m("中超", SportKind.FOOTBALL), vis4, showCba = false, showOther = true))
        assertFalse(LeagueDisplayLogic.matchesLeagueDisplay(m("中超", SportKind.FOOTBALL), vis4, showCba = true, showOther = false))
        assertTrue(LeagueDisplayLogic.matchesLeagueDisplay(m("CBA常规赛"), vis4, showCba = true, showOther = false))
        assertTrue(LeagueDisplayLogic.matchesLeagueDisplay(m("NBA常规赛"), vis4, showCba = false, showOther = false))
    }

    @Test
    fun settingsStoreThreePlacesSyncedAndResetWired() {
        val baseDir = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }
        val src = File(baseDir, "com/yiyu/app/data/SettingsStore.kt").readText(Charsets.UTF_8)
        assertTrue(src.contains("val leagueVisiblePaths: String = \"\""))
        assertTrue(src.contains("val leagueDefaultPath: String = \"\""))
        assertTrue(src.contains("val showCbaMatches: Boolean = true"))
        assertTrue(src.contains("val showOtherLeagueMatches: Boolean = true"))

        assertTrue(src.contains("leagueVisiblePaths = prefs.getString(\"leagueVisiblePaths\", \"\")"))
        assertTrue(src.contains("leagueDefaultPath = prefs.getString(\"leagueDefaultPath\", \"\")"))
        assertTrue(src.contains("showCbaMatches = prefs.getBoolean(\"showCbaMatches\", true)"))
        assertTrue(src.contains("showOtherLeagueMatches = prefs.getBoolean(\"showOtherLeagueMatches\", true)"))

        assertTrue(src.contains(".putString(\"leagueVisiblePaths\", next.leagueVisiblePaths)"))
        assertTrue(src.contains(".putString(\"leagueDefaultPath\", next.leagueDefaultPath)"))
        assertTrue(src.contains(".putBoolean(\"showCbaMatches\", next.showCbaMatches)"))
        assertTrue(src.contains(".putBoolean(\"showOtherLeagueMatches\", next.showOtherLeagueMatches)"))

        assertTrue(src.contains("fun resetLeagueDisplay()"))
        assertTrue(src.contains("leagueVisiblePaths = \"\", leagueDefaultPath = \"\", showCbaMatches = true, showOtherLeagueMatches = true"))
        assertTrue(src.contains("fun setLeagueDefaultPath(path: String)"))
        assertTrue(src.contains("fun toggleLeagueVisiblePath(path: String): Boolean"))
        assertTrue(src.contains("fun moveLeagueVisiblePath(path: String, delta: Int)"))

        val pureFile = File(baseDir, "com/yiyu/app/data/LeagueDisplayLogic.kt").readText(Charsets.UTF_8)
        assertFalse(pureFile.contains("import android."))
        assertFalse(pureFile.contains("import androidx."))
        assertEquals(6, pool.size)
    }

    @Test
    fun uiAndViewModelWiringGuards() {
        val baseDir = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }
        fun read(rel: String) = File(baseDir, rel).readText(Charsets.UTF_8)

        val me = read("com/yiyu/app/ui/screens/MeScreen.kt")
        val keys = listOf("brand_header", "browse_saved_group", "group_match", "group_notify", "group_appearance", "group_about")
        var lastIdx = -1
        for (k in keys) {
            val idx = me.indexOf("item(key = \"$k\"")
            assertTrue("missing or out of order $k", idx > lastIdx)
            lastIdx = idx
        }
        assertTrue(me.contains("GroupCaption(\"通知与提醒\")"))
        assertTrue(me.indexOf("本地通知权限") < me.indexOf("me_reminder_hub", me.indexOf("本地通知权限")))
        assertTrue(me.contains("onOpenReminderHub"))
        assertFalse(me.contains("\"已设开赛提醒\""))

        val up = read("com/yiyu/app/ui/screens/UsagePrefsScreens.kt")
        val upFn = up.substring(up.indexOf("fun UsagePrefsScreen("), up.indexOf("private data class UsageOptionSpec"))
        assertTrue(upFn.contains("up_group_start"))
        assertTrue(upFn.contains("up_group_filter"))
        assertTrue(upFn.contains("GroupCaption(\"筛选与首页赛程\")"))
        assertFalse(upFn.contains("up_group_home_channels"))
        assertFalse(upFn.contains("up_group_notify"))
        assertFalse(upFn.contains("up_group_lead"))
        assertTrue(up.contains("\"remindLead\" -> UsageOptionSpec("))
        assertTrue(up.contains("\"remindLead\" -> settingsStore.setRemindLeadMinutes(value.toIntOrNull() ?: 15)"))
        assertTrue(up.contains("private fun USwitchRow"))

        val ldScreen = read("com/yiyu/app/ui/screens/LeagueDataScreen.kt")
        assertTrue(ldScreen.contains("onSelected = { slot -> pairs.getOrNull(slot)?.first?.let { onSelectLeague(it) } }"))

        val ms = read("com/yiyu/app/ui/screens/MatchScreen.kt")
        assertTrue(ms.contains("LeagueDisplayLogic.matchesLeagueDisplay("))
        assertTrue(ms.contains("当前联赛显示设置下暂无比赛"))
        assertTrue(ms.contains("vm.resetLeagueDisplay()"))

        val tf = read("com/yiyu/app/ui/screens/TeamFilterScreen.kt")
        assertTrue(tf.contains("LeagueDisplayLogic.matchesLeagueDisplay("))
        assertTrue(tf.contains("MatchFilterLogic.buildTeamFilterGroups(visibleMatches)"))
        assertTrue(tf.contains("remember(matches, settings.leagueVisiblePaths, settings.showCbaMatches, settings.showOtherLeagueMatches)"))
    }
}
