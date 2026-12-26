package com.yiyu.app

import com.yiyu.app.data.AppRepository
import com.yiyu.app.data.ContentBlock
import com.yiyu.app.data.FloorSubReply
import com.yiyu.app.data.ReplyItem
import com.yiyu.app.data.parser.HupuThreadParser
import com.yiyu.app.ui.state.isStarterTopLevel
import com.yiyu.app.ui.state.mergeFloorReplies
import com.yiyu.app.ui.state.mergeTopLevelReplies
import com.yiyu.app.ui.state.topLevelOnly
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class ThreadReadingTest {

    private fun reply(
        pid: String,
        quotePid: String = "",
        isStarter: Boolean = false,
        authorName: String = "JR",
    ) = ReplyItem(
        pid = pid,
        authorName = authorName,
        avatarUrl = null,
        content = listOf(ContentBlock.Text("正文", emptyList())),
        lights = 0,
        createdAtText = "",
        location = "",
        isStarter = isStarter,
        replyNum = 0,
        quoteAuthor = null,
        quoteText = null,
        quotePid = quotePid,
    )

    @Test
    fun threadPageUrlFormats() {
        assertEquals("https://bbs.hupu.com/644934777.html", AppRepository.threadPageUrl("644934777", 1))
        assertEquals("https://bbs.hupu.com/644934777-3.html", AppRepository.threadPageUrl("644934777", 3))
        assertEquals("https://bbs.hupu.com/644934777.html", AppRepository.threadPageUrl("644934777", 0))
        assertEquals("https://bbs.hupu.com/644934777-2.html", AppRepository.threadPageUrl("bbs-644934777", 2))
        try {
            AppRepository.threadPageUrl("abc", 1)
            fail("expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            assertNotNull(e.message)
        }
    }

    @Test
    fun topLevelFilterAndMergeRules() {
        val raw = listOf(
            reply("p1"),
            reply("p2", quotePid = "p1"),
            reply("p3"),
            reply("", quotePid = ""),
            reply("p1"),
            reply("p4", quotePid = "p3"),
        )
        val top = topLevelOnly(raw)
        assertEquals(listOf("p1", "p3"), top.map { it.pid })

        val merged = mergeTopLevelReplies(
            existing = listOf(reply("p1"), reply("p3")),
            incomingRaw = listOf(
                reply("p3"),
                reply("p5"),
                reply("p6", quotePid = "p5"),
                reply(""),
                reply("p7"),
            ),
        )
        assertEquals(listOf("p1", "p3", "p5", "p7"), merged.map { it.pid })
    }

    @Test
    fun starterTopLevelRules() {
        assertTrue(isStarterTopLevel(reply("a", isStarter = true, authorName = "甲"), "甲"))
        assertFalse(isStarterTopLevel(reply("b", quotePid = "a", isStarter = true, authorName = "甲"), "甲"))
        assertTrue(isStarterTopLevel(reply("c", isStarter = false, authorName = "甲"), "甲"))
        assertFalse(isStarterTopLevel(reply("d", isStarter = false, authorName = "乙"), "甲"))
        assertFalse(isStarterTopLevel(reply("e", isStarter = false, authorName = "甲"), ""))
    }

    @Test
    fun mergeFloorRepliesDedupesByPid() {
        val a = FloorSubReply(pid = "11", authorName = "A")
        val b = FloorSubReply(pid = "12", authorName = "B")
        val a2 = FloorSubReply(pid = "11", authorName = "A2")
        val blank = FloorSubReply(pid = "")
        val merged = mergeFloorReplies(listOf(a), listOf(a2, b, blank))
        assertEquals(listOf("11", "12"), merged.map { it.pid })
        assertEquals("A", merged.first().authorName)
    }

    @Test
    fun parseFloorRepliesMapsFieldsAndCursorPid() {
        val json = """
            {
              "data": {
                "nextPage": 1,
                "replies": [
                  {
                    "pid": 101,
                    "user": {"username": "小明", "header": "http://w1.hoopchina.com.cn/a.png", "createDt": "12-26"},
                    "lz": true,
                    "allLightCount": 7,
                    "content": "<p>第一条</p>",
                    "quote": {"username": "楼上甲"}
                  },
                  {
                    "pid": "102",
                    "user": {"username": "", "header": null, "createDt": "null"},
                    "lz": false,
                    "lights": null,
                    "allLightCount": 9,
                    "content": "",
                    "dealContent": "<p>兜底正文</p>",
                    "quote": {"puname": "楼上乙"}
                  },
                  {"pid": "", "content": "<p>空pid跳过</p>"},
                  {"pid": null, "content": "<p>null pid跳过</p>"}
                ]
              }
            }
        """.trimIndent()

        val (list, cursor) = HupuThreadParser.parseFloorReplies(json)
        assertEquals(2, list.size)
        assertEquals("101", list[0].pid)
        assertEquals("小明", list[0].authorName)
        assertEquals("https://w1.hoopchina.com.cn/a.png", list[0].avatarUrl)
        assertTrue(list[0].isStarter)
        assertEquals(7, list[0].lights)
        assertEquals("楼上甲", list[0].quoteAuthor)
        assertEquals("12-26", list[0].createdAtText)
        assertTrue(list[0].content.isNotEmpty())

        assertEquals("102", list[1].pid)
        assertEquals("JRs", list[1].authorName)
        assertNull(list[1].avatarUrl)
        assertFalse(list[1].isStarter)
        assertEquals(9, list[1].lights)
        assertEquals("楼上乙", list[1].quoteAuthor)
        assertEquals("", list[1].createdAtText)
        assertTrue(list[1].content.any { it is ContentBlock.Text && it.text.contains("兜底正文") })

        assertEquals("102", cursor)
    }

    @Test
    fun parseFloorRepliesNextPageVariants() {
        fun withNext(next: String): String =
            """{"data":{"nextPage":$next,"replies":[{"pid":201,"user":{"username":"u"},"content":"<p>x</p>"}]}}"""

        assertNull(HupuThreadParser.parseFloorReplies(withNext("0")).second)
        assertNull(HupuThreadParser.parseFloorReplies(withNext("\"0\"")).second)
        assertEquals("201", HupuThreadParser.parseFloorReplies(withNext("5")).second)
        assertEquals("201", HupuThreadParser.parseFloorReplies(withNext("\"789\"")).second)
        assertNull(HupuThreadParser.parseFloorReplies("""{"data":{"replies":[{"pid":201,"content":"<p>x</p>"}]}}""").second)
    }

    @Test
    fun parseFloorRepliesBadJsonReturnsEmptyWithoutThrowing() {
        for (bad in listOf("{}", """{"data":{}}""", """{"data":{"replies":{}}}""", "not json")) {
            val (list, cursor) = HupuThreadParser.parseFloorReplies(bad)
            assertTrue(list.isEmpty())
            assertNull(cursor)
        }
    }

    @Test
    fun parseThreadDetailExtractsQuotePid() {
        val html = """
            <html><body>
            <script id="__NEXT_DATA__" type="application/json">
            {
              "props": {"pageProps": {"detail": {
                "thread": {"tid": "12345", "title": "标题", "topic": {"name": "篮球", "url": "https://bbs.hupu.com/1"}, "author": {"puname": "楼主"}, "content": "<p>主帖</p>"},
                "replies": {"current": 2, "total": 9, "count": 180, "list": [
                  {"pid": "501", "author": {"puname": "甲"}, "content": "<p>一级一</p>", "replyNum": 3},
                  {"pid": "502", "author": {"puname": "乙"}, "content": "<p>子回复</p>", "quote": {"pid": 501, "content": "一级一", "author": {"puname": "甲"}}},
                  {"pid": "503", "author": {"puname": "丙"}, "content": "<p>一级二</p>", "quote": {"pid": null}}
                ]}
              }}}
            }
            </script></body></html>
        """.trimIndent()

        val d = HupuThreadParser.parseThreadDetail(html)
        assertNotNull(d)
        d!!
        assertEquals(2, d.replyPage)
        assertEquals(9, d.replyTotalPages)
        assertEquals(3, d.replies.size)
        assertEquals("", d.replies[0].quotePid)
        assertEquals("501", d.replies[1].quotePid)
        assertEquals("甲", d.replies[1].quoteAuthor)
        assertEquals("", d.replies[2].quotePid)
        assertEquals(listOf("501", "503"), topLevelOnly(d.replies).map { it.pid })
    }
}
