package com.yiyu.app

import com.yiyu.app.data.MatchEspnOverlay
import com.yiyu.app.data.MatchItem
import com.yiyu.app.data.MatchStatus
import com.yiyu.app.data.MatchTeam
import com.yiyu.app.data.SportKind
import com.yiyu.app.ui.navigation.MatchDetailRoute
import com.yiyu.app.ui.navigation.matchExpansionRoute
import com.yiyu.app.ui.navigation.matchExpansionSourceKey
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchCardTransitionTest {

    private fun sampleMatch(id: String = "m1"): MatchItem = MatchItem(
        matchId = id,
        businessType = "",
        sport = SportKind.BASKETBALL,
        status = MatchStatus.FINISHED,
        statusDesc = "已结束",
        startTimeMs = 1798308000000L,
        dayTime = "",
        leagueIntro = "NBA常规赛",
        leagueName = "篮球常规赛",
        home = MatchTeam("奇才", null, 123, "h1"),
        away = MatchTeam("开拓者", null, 113, "a1"),
        winnerMemberId = "h1",
    )

    @Test
    fun sourceKeyRulesAreStableAndUnique() {
        assertEquals("match_123", matchExpansionSourceKey("123"))
        assertEquals("match_", matchExpansionSourceKey(""))
        assertNotEquals(matchExpansionSourceKey("12"), matchExpansionSourceKey("123"))
    }

    @Test
    fun expansionRouteMatchesNavigationRouteExactly() {
        val m = sampleMatch()
        val route = matchExpansionRoute(m, null)
        assertEquals(MatchDetailRoute.from(m, null), route)
        assertEquals(MatchDetailRoute.from(sampleMatch("m1"), null), route)
        assertNotEquals(route, matchExpansionRoute(sampleMatch("m2"), null))
        assertEquals("m1", route.matchId)
    }

    @Test
    fun appUsesMiuixNativeExpansionWithoutLegacySharedBoundsOrSelfEngine() {
        val baseDir = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }
        val appRoot = File(baseDir, "com/yiyu/app/AppRoot.kt").readText(Charsets.UTF_8)
        val commonUi = File(baseDir, "com/yiyu/app/ui/components/CommonUi.kt").readText(Charsets.UTF_8)
        val routes = File(baseDir, "com/yiyu/app/ui/navigation/Routes.kt").readText(Charsets.UTF_8)

        assertTrue(appRoot.contains("top.yukonga.miuix.kmp.nav.core.NavDisplay"))
        assertTrue(appRoot.contains("NavTransitions.expansion(containerColor = colors.bgBase)"))
        assertTrue(appRoot.contains("entry<MatchDetailRoute>(transition = if (reduceMotion) NavTransitions.None else detailExpansion)"))
        assertTrue(appRoot.contains("NavTransitions.None else slideTransition"))
        assertFalse(appRoot.contains("SharedTransitionLayout"))
        assertFalse(appRoot.contains("sharedBounds"))
        assertFalse(appRoot.contains("androidx.navigation3"))
        assertFalse(appRoot.contains("MatchExpansionTarget"))

        assertTrue(commonUi.contains(".navTransitionSource("))
        assertTrue(commonUi.contains("route = expansionRoute"))
        assertTrue(commonUi.contains(".glassCard(cornerRadius = 20.dp)"))
        assertFalse(commonUi.contains("matchExpansionSource("))

        assertTrue(routes.contains("top.yukonga.miuix.kmp.nav.core.NavKey"))
        assertTrue(routes.contains("sealed interface YiyuNavRoute : NavKey"))
        assertFalse(routes.contains("androidx.navigation3"))
        assertFalse(File(baseDir, "com/yiyu/app/ui/components/MatchCardSharedTransition.kt").exists())
        assertTrue(MatchEspnOverlay::class.java.simpleName.isNotEmpty())
    }

    @Test
    fun homeAndMeCardsBindToTheirMatchingExpansionRoutes() {
        val baseDir = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }
        val appRoot = File(baseDir, "com/yiyu/app/AppRoot.kt").readText(Charsets.UTF_8)
        val commonUi = File(baseDir, "com/yiyu/app/ui/components/CommonUi.kt").readText(Charsets.UTF_8)
        val me = File(baseDir, "com/yiyu/app/ui/screens/MeScreen.kt").readText(Charsets.UTF_8)
        val board = File(baseDir, "com/yiyu/app/ui/screens/BoardAndSearchScreens.kt").readText(Charsets.UTF_8)

        val reminderHub = File(baseDir, "com/yiyu/app/ui/screens/ReminderHubScreen.kt").readText(Charsets.UTF_8)

        val expansionBranches = appRoot.split("transition = if (reduceMotion) NavTransitions.None else detailExpansion").size - 1
        // MatchDetail + Thread + UsagePrefs + FollowHub + RecentHistory + SavedThreads + Appearance + About + HomeChannels + LeagueDisplayPrefs + MatchReminders + MatchResultReminders + UsageOption + ReminderHub + DataCleanup + BackupRestore + PlayerDetail = 17
        assertEquals(17, expansionBranches)
        assertTrue(appRoot.contains("entry<TradeHubRoute> {"))
        assertTrue(appRoot.contains("entry<ReminderHubRoute>(transition = if (reduceMotion) NavTransitions.None else detailExpansion)"))

        assertTrue(commonUi.contains("sourceKey = \"thread_\${item.tid}\""))
        assertTrue(commonUi.contains("val threadRoute = expansionRoute ?: ThreadRoute(item.tid)"))
        assertTrue(commonUi.contains("cornerRadius = 16.dp"))
        assertTrue(board.contains("expansionRoute = ThreadRoute(item.tid, boardName)"))

        for (key in listOf("me_recent", "me_saved", "me_follow", "me_prefs", "me_appearance", "me_about", "me_reminder_hub")) {
            assertTrue("missing me sourceKey $key", me.contains("sourceKey = \"$key\""))
        }
        for (route in listOf("RecentHistoryRoute", "SavedThreadsRoute", "FollowHubRoute", "UsagePrefsRoute", "AppearanceRoute", "AboutRoute", "ReminderHubRoute")) {
            assertTrue("missing me route $route", me.contains("route = $route"))
        }
        assertFalse(me.contains("\"已设开赛提醒\""))
        assertFalse(me.contains("\"已设完赛提醒\""))
        assertFalse(me.contains("\"默认提前提醒\""))

        assertSourceBeforeGlass(reminderHub, "me_reminders")
        assertSourceBeforeGlass(reminderHub, "me_result_reminders")
        assertSourceBeforeGlass(reminderHub, "me_remind_lead")
        assertSourceBeforeGlass(me, "me_reminder_hub")
        assertTrue(reminderHub.contains("route = MatchRemindersRoute"))
        assertTrue(reminderHub.contains("route = MatchResultRemindersRoute"))
        assertTrue(reminderHub.contains("route = UsageOptionRoute"))
        assertTrue(me.contains("route = ReminderHubRoute"))
        assertTrue(commonUi.contains(".glassCard(cornerRadius = 16.dp)"))
        assertTrue(me.contains(".glassCard(26.dp)"))
        assertEquals(com.yiyu.app.ui.navigation.ThreadRoute("1"), com.yiyu.app.ui.navigation.ThreadRoute("1", ""))
    }

    private fun assertSourceBeforeGlass(src: String, key: String) {
        val keyIdx = src.indexOf("sourceKey = \"$key\"")
        assertTrue("missing sourceKey $key", keyIdx > 0)
        val colStart = src.lastIndexOf("Column(", keyIdx)
        assertTrue(colStart in 0 until keyIdx)
        val seg = src.substring(colStart, minOf(src.length, keyIdx + 300))
        val navIdx = seg.indexOf("navTransitionSource")
        val glassIdx = seg.indexOf(".glassCard(20.dp)")
        assertTrue("$key navTransitionSource must precede glassCard", navIdx >= 0 && glassIdx > navIdx)
    }
}
