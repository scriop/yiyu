package com.yiyu.app

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FollowExpansionSourceTest {
    private val lit = "transition = if (reduceMotion) NavTransitions.None else detailExpansion"

    private fun readMain(rel: String): String {
        val candidates = listOf(
            File("app/src/main/java/$rel"),
            File("src/main/java/$rel"),
            File("../app/src/main/java/$rel"),
        )
        return candidates.first { it.exists() }.readText(Charsets.UTF_8).replace("\r\n", "\n")
    }

    @Test
    fun playerDetailEntryExpansionAndLiteralCountIs17() {
        val root = readMain("com/yiyu/app/AppRoot.kt")
        assertTrue(root.contains("entry<PlayerDetailRoute>($lit)"))
        assertEquals(17, root.split(lit).size - 1)
        val defIdx = root.indexOf("val detailExpansion = remember(colors.bgBase)")
        assertTrue(defIdx >= 0)
        val defLine = root.substring(defIdx, root.indexOf("\n", defIdx))
        assertTrue(defLine.contains("NavTransitions.expansion(containerColor = colors.bgBase)"))
        assertTrue(root.contains("backStack.add(ThreadRoute(tid))"))
    }

    @Test
    fun teamNewsSourceRouteMatchesPushedThreadRoute() {
        val tnt = readMain("com/yiyu/app/ui/screens/TeamNewsTab.kt")
        val fnStart = tnt.indexOf("internal fun TeamNewsCard(")
        assertTrue(fnStart >= 0)
        val cardBody = tnt.substring(fnStart)
        assertTrue(cardBody.contains("expansionRoute: ThreadRoute? = null"))
        assertTrue(cardBody.contains("route = expansionRoute ?: ThreadRoute(item.tid, \"篮球资讯\")"))
        assertTrue(cardBody.contains("cornerRadius = 16.dp") && cardBody.contains("sourceKey = \"thread_\${item.tid}\""))
        val srcPos = cardBody.indexOf("navTransitionSource")
        val cardGlassPos = cardBody.indexOf("glassCard", srcPos)
        assertTrue(srcPos >= 0 && cardGlassPos > srcPos)

        val home = readMain("com/yiyu/app/ui/screens/HomeScreen.kt")
        assertTrue(
            home.contains(
                "expansionRoute = ThreadRoute(row.item.tid),\n                            onClick = { onOpenThread(row.item.tid) },",
            ),
        )
        assertFalse(home.contains("TeamNewsCard(\n                            item = row.item,\n                            teamShort = row.teamShort,\n                            logoUrl = null,\n                            motionReduced = motionReduced,\n                            onClick = { onOpenThread(row.item.tid) },"))
    }

    @Test
    fun followScheduleAndPlayerSourcesBeforeGlass() {
        val home = readMain("com/yiyu/app/ui/screens/HomeScreen.kt")
        assertTrue(home.contains("sourceKey = \"follow_match_\${m.matchId}\""))
        assertTrue(home.contains("sourceKey = \"follow_player_\${st.athleteId}\""))
        assertTrue(home.contains("route = PlayerDetailRoute(st.athleteId)"))
        assertTrue(home.contains("onOpenPlayer(st.athleteId)"))
        assertTrue(home.contains("val mRoute = matchRouteFor(m)"))

        val schedStart = home.indexOf("item(key = \"follow_schedule_block\"")
        val schedEnd = home.indexOf("item(key = \"follow_players_card\"", schedStart)
        assertTrue(schedStart >= 0 && schedEnd > schedStart)
        val schedSlice = home.substring(schedStart, schedEnd)
        assertTrue(schedSlice.contains("navTransitionSource"))
        assertTrue(schedSlice.indexOf("navTransitionSource") < schedSlice.indexOf("glassCard"))

        val plStart = home.indexOf("item(key = \"follow_players_card\"")
        val plEnd = home.indexOf("item(key = \"follow_news_header\"", plStart)
        assertTrue(plStart >= 0 && plEnd > plStart)
        val plSlice = home.substring(plStart, plEnd)
        assertTrue(plSlice.contains("glassCard(20.dp)"))
        assertFalse(plSlice.contains("forEachIndexed"))
        assertTrue(plSlice.indexOf("navTransitionSource") < plSlice.indexOf("glassCard"))

        val root = readMain("com/yiyu/app/AppRoot.kt")
        assertTrue(root.contains("backStack.add(PlayerDetailRoute(pid))"))
        assertTrue(root.contains("backStack.lastOrNull() !is PlayerDetailRoute"))
    }

    @Test
    fun mainShellFavStripAndEspnOverlayGuards() {
        val shell = readMain("com/yiyu/app/ui/MainShell.kt")
        assertTrue(shell.contains("sourceKey = \"home_fav_match_\${m.matchId}\""))
        assertTrue(shell.contains("MatchDetailRoute.from(m, matchUi.espnMap[m.matchId])"))
        assertFalse(shell.contains("MatchDetailRoute.from(m, null)"))

        val stripStart = shell.indexOf("private fun FavScheduleStrip(")
        assertTrue(stripStart >= 0)
        val stripSlice = shell.substring(stripStart)
        assertTrue(stripSlice.indexOf("navTransitionSource") < stripSlice.indexOf("glassCard"))
        assertTrue(stripSlice.contains("onClick = { onOpenMatch(mRoute) }"))

        val m3 = "material" + "3"
        assertFalse(homeM3Check(m3))
    }

    private fun homeM3Check(m3: String): Boolean =
        readMain("com/yiyu/app/ui/screens/HomeScreen.kt").contains(m3)
}
