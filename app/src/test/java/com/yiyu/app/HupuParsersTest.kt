package com.yiyu.app

import com.yiyu.app.data.ContentBlock
import com.yiyu.app.data.MatchStatus
import com.yiyu.app.data.SportKind
import com.yiyu.app.data.parser.HupuFeedParser
import com.yiyu.app.data.parser.HupuHtml
import com.yiyu.app.data.parser.HupuScheduleParser
import com.yiyu.app.data.parser.HupuThreadParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HupuParsersTest {

    private fun fixture(name: String): String {
        val stream = javaClass.classLoader!!.getResourceAsStream("fixtures/$name")
            ?: error("Missing fixture $name")
        return stream.bufferedReader(Charsets.UTF_8).readText()
    }

    @Test
    fun `board threads parse real fields with null recommend fallback and 320 thumb cover`() {
        val html = fixture("board_gambia.html")
        val items = HupuFeedParser.parseBoardThreads(html)
        assertTrue(items.size >= 5)
        val first = items.first()
        assertTrue(first.tid.isNotBlank())
        assertTrue(first.title.isNotBlank())
        assertTrue(first.replies > 0)
        assertTrue(first.lights >= 0)
        assertTrue(first.boardName.isNotBlank())
        assertNotNull(first.boardName)
        assertTrue(first.coverUrl == null || first.coverUrl!!.startsWith("https://"))
        assertTrue(first.coverUrl == null || first.coverUrl!!.contains("w_320"))
        assertFalse(first.title.contains("[图片]"))
    }

    @Test
    fun `categories parse real topics with url and countText`() {
        val cats = HupuFeedParser.parseCategories(fixture("board_gambia.html"))
        assertTrue(cats.size >= 5)
        val nba = cats.firstOrNull { it.name == "NBA" }
        assertNotNull(nba)
        assertTrue(nba!!.topics.size >= 10)
        assertTrue(nba.topics.any { it.name.contains("湖人") && it.url == "/lakers" })
        val digital = cats.firstOrNull { it.name == "数码" }
        assertNotNull(digital)
        assertTrue(digital!!.topics.any { it.url == "/digital" })
    }

    @Test
    fun `topic threads parse list structure`() {
        val (board, items) = HupuFeedParser.parseTopicThreads(fixture("topic_nba.html"))
        assertEquals("篮球场", board)
        assertTrue(items.size >= 5)
        assertTrue(items.all { it.tid.isNotBlank() && it.title.isNotBlank() })
    }

    @Test
    fun `walking street parses picList video cover cursor and numeric tid`() {
        val page = HupuFeedParser.parseWalkingStreet(fixture("walking_street.json"))
        assertTrue(page.items.isNotEmpty())
        assertTrue(page.cursor.isNotBlank())
        assertTrue(page.nextPage)
        val first = page.items.first()
        assertEquals("644745215", first.tid)
        assertEquals(131, first.lights)
        assertEquals(1219, first.replies)
        assertNotNull(first.coverUrl)
        assertTrue(first.coverUrl!!.contains("w_320"))
        val videoItem = page.items.firstOrNull { it.tid == "644869558" }
        assertNotNull(videoItem)
        assertNotNull(videoItem!!.coverUrl)
        assertTrue(videoItem.coverUrl!!.startsWith("https://"))
    }

    @Test
    fun `thread detail jsonV3 preserves text image order and replies fields`() {
        val detail = HupuThreadParser.parseThreadDetail(fixture("thread_detail_format.html"))
        assertNotNull(detail)
        detail!!
        assertEquals("644745215", detail.tid)
        assertEquals("美媒发问：选出21世纪最强的三个状元秀？", detail.title)
        assertEquals(131, detail.lights)
        assertEquals(1220, detail.replyCount)
        assertTrue(detail.content.isNotEmpty())
        assertTrue(detail.content.any { it is ContentBlock.Image })
        assertTrue(detail.content.filterIsInstance<ContentBlock.Image>().all { it.url.startsWith("https://") })
        assertTrue(detail.replies.isNotEmpty())
        val r0 = detail.replies.first()
        assertTrue(r0.authorName.isNotBlank())
        assertTrue(r0.content.isNotEmpty())
        val quoted = detail.replies.firstOrNull { it.quoteText != null }
        if (quoted != null) {
            assertNotNull(quoted.quoteText)
        }
        assertTrue(detail.replies.none { it.content.isEmpty() })
    }

    @Test
    fun `thread detail html fallback parses p and img in order`() {
        val detail = HupuThreadParser.parseThreadDetail(fixture("thread_detail_html.html"))
        assertNotNull(detail)
        detail!!
        assertEquals("644867041", detail.tid)
        val blocks = detail.content
        val imgIdx = blocks.indexOfFirst { it is ContentBlock.Image }
        val textIdx = blocks.indexOfFirst { it is ContentBlock.Text }
        assertTrue(imgIdx >= 0 && textIdx >= 0)
        assertTrue(imgIdx < textIdx)
        val text = blocks.filterIsInstance<ContentBlock.Text>().joinToString("\n") { it.text }
        assertTrue(text.contains("拉斯维加斯"))
        assertFalse(text.contains("<p>"))
        assertFalse(text.contains("display:none"))
        assertTrue(detail.replies.isNotEmpty())
    }

    @Test
    fun `nba schedule memberInfos index 0 is away and index 1 is home`() {
        val days = HupuScheduleParser.parseScheduleDays(fixture("schedule_nba.json"))
        val today = days.first { it.first == "2026-12-23" }.second
        assertEquals(3, today.size)
        val gsw = today.first { it.home.name == "勇士" || it.away.name == "勇士" }
        assertEquals("勇士", gsw.home.name)
        assertEquals(118, gsw.home.score)
        assertEquals("独行侠", gsw.away.name)
        assertEquals(128, gsw.away.score)
        assertEquals(MatchStatus.FINISHED, gsw.status)
        assertEquals(SportKind.BASKETBALL, gsw.sport)
        assertEquals(1797996600000L, gsw.startTimeMs)
        assertTrue(gsw.home.logoUrl!!.startsWith("https://"))

        val tomorrow = days.first { it.first == "2026-12-24" }.second
        val lakers = tomorrow.first { it.home.name == "湖人" }
        assertEquals("湖人", lakers.home.name)
        assertEquals("掘金", lakers.away.name)
        assertEquals(MatchStatus.NOT_STARTED, lakers.status)
        assertNull(lakers.home.score)
        assertNull(lakers.away.score)
    }

    @Test
    fun `epl schedule memberInfos index 0 is home and index 1 is away`() {
        val days = HupuScheduleParser.parseScheduleDays(fixture("schedule_epl.json"))
        val pre = days.first { it.first == "2026-12-26" }.second
        val avl = pre.first { it.home.name.contains("阿斯顿维拉") || it.away.name.contains("阿斯顿维拉") }
        assertEquals("阿斯顿维拉", avl.home.name)
        assertEquals("利兹联", avl.away.name)
        assertEquals(SportKind.FOOTBALL, avl.sport)
        assertEquals(MatchStatus.NOT_STARTED, avl.status)
    }

    @Test
    fun `search strips font highlight tags and parses string numbers`() {
        val items = HupuFeedParser.parseSearch(fixture("search_lakers.html"))
        assertTrue(items.isNotEmpty())
        assertTrue(items.none { it.title.contains("<font") || it.excerpt.orEmpty().contains("<font") })
        val first = items.first()
        assertTrue(first.title.contains("湖人"))
        assertEquals(123, first.replies)
        assertEquals("篮球资讯", first.boardName)
        assertNotNull(first.coverUrl)
    }

    @Test
    fun `cba finished schedule keeps scores winner and non-NBA classification`() {
        val days = HupuScheduleParser.parseScheduleDays(fixture("schedule_cba.json"))
        val finished = days.first { it.first == "2026-12-23" }.second
        assertEquals(7, finished.size)
        assertTrue(finished.all { it.status == MatchStatus.FINISHED })
        val guangsha = finished.first { it.home.name == "广厦" || it.away.name == "广厦" }
        assertEquals("广厦", guangsha.home.name)
        assertEquals(105, guangsha.home.score)
        assertEquals("广州", guangsha.away.name)
        assertEquals(101, guangsha.away.score)
        assertEquals(guangsha.home.memberId, guangsha.winnerMemberId)
        assertFalse(com.yiyu.app.data.MatchFilterLogic.isNbaMatch(guangsha))

        val nextDay = days.first { it.first == "2026-12-24" }.second
        assertTrue(nextDay.any { it.status == MatchStatus.NOT_STARTED && it.home.score == null })
    }

    @Test
    fun `nba live schedule parses midGameStage and extraGameStageInfo stage text`() {
        val days = HupuScheduleParser.parseScheduleDays(fixture("schedule_nba_live.json"))
        val today = days.first { it.first == "2026-12-24" }.second
        val live = today.filter { it.status == MatchStatus.LIVE }
        assertTrue(live.size >= 8)
        val sample = live.first { it.liveStageText.orEmpty().contains("节") }
        assertTrue(sample.liveStageText!!.contains("第三节") || sample.liveStageText!!.contains("第"))
        assertTrue(sample.liveStageText!!.contains("剩") || sample.liveStageText!!.contains(":"))
        assertNotNull(sample.home.score)
        assertNotNull(sample.away.score)
        assertTrue(com.yiyu.app.data.MatchFilterLogic.isNbaMatch(sample))
    }

    @Test
    fun `thumbUrl upgrades http to https and rewrites resize width`() {
        val u = HupuHtml.thumbUrl("http://i11.hoopchina.com.cn/a_w_1056_h_1435_.jpg?x-oss-process=image/resize,w_800/format,webp")
        assertEquals("https://i11.hoopchina.com.cn/a_w_1056_h_1435_.jpg?x-oss-process=image/resize,m_fill,w_320,h_240", u)
    }

    @Test
    fun `malformed html and json do not throw`() {
        assertNull(HupuThreadParser.parseThreadDetail("<html><body>no next data</body></html>"))
        assertTrue(HupuFeedParser.parseBoardThreads("<html>{}</html>").isEmpty())
        assertTrue(HupuScheduleParser.parseScheduleDays("not json").isEmpty())
        assertTrue(HupuHtml.htmlToBlocks("<p><img src='x'></p><script>alert(1)</script><span style='display:none'>hidden</span>可见").none { it is ContentBlock.Text && it.text.contains("hidden") })
    }
}
