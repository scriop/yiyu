package com.yiyu.app

import com.yiyu.app.data.FeedItem
import com.yiyu.app.data.TeamNewsLogic
import com.yiyu.app.data.parser.HupuFeedParser
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TeamNewsLogicTest {
    private val baseDir: File = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }

    private fun readMain(rel: String): String = File(baseDir, rel).readText(Charsets.UTF_8)

    private fun readFixture(name: String): String {
        val f = listOf(File("src/test/resources/fixtures"), File("app/src/test/resources/fixtures"))
            .map { File(it, name) }.firstOrNull { it.isFile }
            ?: error("fixture missing: $name")
        return f.readText(Charsets.UTF_8)
    }

    private fun forbiddenWords(): List<String> = listOf(
        "评" + "分",
        "打" + "分",
        "赔" + "率",
        "盘" + "口",
        "Money" + "line",
        "mate" + "rial3",
        "Material" + "Theme",
        "re" + "cycle(",
    )

    @Test
    fun realFixtureParsesOfficialNewsFeed() {
        val html = readFixture("hupu_team_news_celtics.html")
        assertTrue(html.length > 50_000)
        val (items, hasNext) = HupuFeedParser.parseTeamNews(html, 1798700900_000L)
        assertTrue(items.size >= 15)
        assertTrue(hasNext)
        assertTrue(items.map { it.tid }.toSet().size == items.size)
        for (it in items) {
            assertTrue(it.tid.isNotBlank())
            assertTrue(it.title.isNotBlank())
            assertFalse(it.title.contains("<font"))
            assertEquals("篮球资讯", it.boardName)
            assertNotNull(it.timeText)
        }
        assertEquals(3, items.first().lights)
        assertTrue(items.first().coverUrl.orEmpty().contains("w_320,h_240"))
    }

    @Test
    fun syntheticHtmlFiltersBoardAndTypeAndUsesRecNum() {
        val d = '\u0024'
        val json = """
            {
              "searchRes": {
                "hasNextPage": 1,
                "data": [
                  {"itemType":"post","id":"101","fid":"502","title":"<font color='#ff0000'>凯尔特人</font> 赢下比赛","content":"<p>塔图姆</p> 砍下30分","picture":"https://i1.hoopchina.com.cn/newsPost/abc_","recNum":42,"lights":0,"replies":5,"addtime":1700000000,"username":"虎扑篮球资讯"},
                  {"itemType":"post","id":"102","fid":"177","title":"不该出现的专区帖","recNum":9,"lights":0,"replies":0,"addtime":1700000000},
                  {"itemType":"reply","id":"103","fid":"502","title":"回复类型","recNum":9,"lights":0,"replies":0,"addtime":1700000000},
                  {"itemType":"post","id":"101","fid":"502","title":"重复tid应去重","recNum":1,"lights":0,"replies":0,"addtime":1700000000},
                  {"itemType":"post","id":"104","fid":"502","title":"无recNum回退lights","lights":7,"replies":2,"addtime":"1700000060"}
                ]
              }
            }
        """.trimIndent()
        val html = "<html><body><script>window.$d${d}data = $json;</script></body></html>"
        val (items, hasNext) = HupuFeedParser.parseTeamNews(html, 1700000200_000L)
        assertTrue(hasNext)
        assertEquals(2, items.size)
        val first = items.first { it.tid == "101" }
        assertEquals(42, first.lights)
        assertEquals("凯尔特人 赢下比赛", first.title)
        assertEquals("塔图姆 砍下30分", first.excerpt)
        assertTrue(first.coverUrl.orEmpty().contains("w_320,h_240"))
        assertEquals("虎扑篮球资讯", first.authorName)
        assertEquals("2分钟前", items.first { it.tid == "104" }.timeText)

        val badHtml = "<script>window.$d${d}data = {\"foo\":1};</script>"
        val (emptyItems, noNext) = HupuFeedParser.parseTeamNews(badHtml, 0L)
        assertTrue(emptyItems.isEmpty())
        assertFalse(noNext)
    }

    @Test
    fun urlKeywordAndSlotMappingsWork() {
        val u1 = TeamNewsLogic.buildTeamNewsUrl("湖人", "invalid", 0)
        assertTrue(u1.contains("sortby=createtime"))
        assertTrue(u1.contains("page=1"))
        assertTrue(u1.endsWith("&topicId=502"))
        assertTrue(u1.contains("q=%E6%B9%96%E4%BA%BA"))
        assertFalse(u1.contains("湖人"))

        val u2 = TeamNewsLogic.buildTeamNewsUrl("凯尔特人", "general", 2)
        assertTrue(u2.contains("sortby=general"))
        assertTrue(u2.contains("page=2"))
        assertTrue(u2.endsWith("&topicId=502"))

        val kws = (1..30).map { TeamNewsLogic.teamNewsKeyword(it.toString()) }
        assertTrue(kws.all { !it.isNullOrBlank() })
        assertEquals(30, kws.toSet().size)
        assertEquals("湖人", TeamNewsLogic.teamNewsKeyword("13"))
        assertEquals("湖人", TeamNewsLogic.teamNewsKeyword(" 13 "))
        assertEquals("76人", TeamNewsLogic.teamNewsKeyword("20"))
        assertNull(TeamNewsLogic.teamNewsKeyword("359"))
        assertNull(TeamNewsLogic.teamNewsKeyword(""))

        for (tabId in 0..6) {
            assertEquals(tabId, TeamNewsLogic.teamTabIdAtSlot(TeamNewsLogic.teamTabSlotOf(tabId, true), true))
        }
        assertEquals(1, TeamNewsLogic.teamTabSlotOf(6, true))
        assertEquals(6, TeamNewsLogic.teamTabIdAtSlot(1, true))
        assertEquals(6, TeamNewsLogic.teamTabSlotOf(5, true))
        assertEquals(5, TeamNewsLogic.teamTabIdAtSlot(6, true))

        for (tabId in 0..5) {
            assertEquals(tabId, TeamNewsLogic.teamTabSlotOf(tabId, false))
            assertEquals(tabId, TeamNewsLogic.teamTabIdAtSlot(tabId, false))
        }
        assertEquals(1, TeamNewsLogic.teamTabIdAtSlot(1, false))
        assertEquals(5, TeamNewsLogic.teamTabIdAtSlot(6, false))
    }

    @Test
    fun relativeTimeAndBlockedFilterWork() {
        val nowSec = 1_700_000_000L
        val nowMs = nowSec * 1000L
        assertEquals("刚刚", TeamNewsLogic.relativeTimeText(nowSec - 30L, nowMs))
        assertEquals("2分钟前", TeamNewsLogic.relativeTimeText(nowSec - 120L, nowMs))
        assertEquals("2小时前", TeamNewsLogic.relativeTimeText(nowSec - 7200L, nowMs))
        assertEquals("2天前", TeamNewsLogic.relativeTimeText(nowSec - 2L * 86400L, nowMs))
        val old = TeamNewsLogic.relativeTimeText(nowSec - 10L * 86400L, nowMs)
        assertTrue(old.contains("月") && old.contains("日"))
        assertEquals("", TeamNewsLogic.relativeTimeText(0L, nowMs))
        assertEquals("刚刚", TeamNewsLogic.relativeTimeText(nowSec + 50L, nowMs))

        val items = listOf(
            FeedItem(tid = "1", title = "湖人交易詹姆斯", excerpt = null, coverUrl = null, lights = 1, replies = 1, boardName = "篮球资讯"),
            FeedItem(tid = "2", title = "Celtics Win Big", excerpt = null, coverUrl = null, lights = 1, replies = 1, boardName = "篮球资讯"),
            FeedItem(tid = "3", title = "正常新闻", excerpt = null, coverUrl = null, lights = 1, replies = 1, boardName = "篮球资讯"),
        )
        val (visible, hidden) = TeamNewsLogic.filterBlockedNews(items, listOf(" 交易 ", "celtics", "   "))
        assertEquals(listOf("3"), visible.map { it.tid })
        assertEquals(2, hidden)

        val (all, noneHidden) = TeamNewsLogic.filterBlockedNews(items, listOf("  "))
        assertEquals(items, all)
        assertEquals(0, noneHidden)
    }

    @Test
    fun sourceGuardsPass() {
        val teamSrc = readMain("com/yiyu/app/ui/screens/TeamDetailScreen.kt")
        assertTrue(teamSrc.contains("TeamNewsLogic.teamTabSlotOf"))
        assertTrue(teamSrc.contains("6 -> TeamNewsTab("))
        val wIdx = teamSrc.indexOf("when (vm.selectedTab)")
        assertTrue(wIdx >= 0)
        val wEnd = teamSrc.indexOf("\n                }\n", wIdx)
        assertTrue(wEnd > wIdx)
        val whenBlock = teamSrc.substring(wIdx, wEnd)
        assertFalse(whenBlock.contains("else ->"))
        for (bad in forbiddenWords()) assertFalse(teamSrc.contains(bad))

        val appRoot = readMain("com/yiyu/app/AppRoot.kt")
        val literal = "transition = if (reduceMotion) NavTransitions.None else detailExpansion"
        assertEquals(16, appRoot.split(literal).size - 1)

        val vmSrc = readMain("com/yiyu/app/ui/state/PlayerTeamDetailViewModels.kt")
        val tdStart = vmSrc.indexOf("class TeamDetailViewModel(")
        assertTrue(tdStart >= 0)
        val tdSlice = vmSrc.substring(tdStart)
        assertTrue(tdSlice.contains("i.coerceIn(0, 6)"))
        assertTrue(tdSlice.contains("ensureTeamNewsLoaded"))
        assertTrue(vmSrc.contains("repo.peekCachedNbaPlayerDetail(athleteId)"))
        assertTrue(vmSrc.contains("if (detail == null) loading = true"))

        val logicSrc = readMain("com/yiyu/app/data/TeamNewsLogic.kt")
        assertFalse(logicSrc.lineSequence().any { it.trim().startsWith("import android") || it.trim().startsWith("import androidx") || it.contains("java.time") })

        val tabSrc = readMain("com/yiyu/app/ui/screens/TeamNewsTab.kt")
        assertFalse(tabSrc.contains(".distinctUntilChanged()"))
        for (bad in forbiddenWords()) assertFalse(tabSrc.contains(bad))
    }
}
