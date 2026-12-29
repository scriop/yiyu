package com.yiyu.app

import com.yiyu.app.data.ContentBlock
import com.yiyu.app.data.NbaDetailCacheCodec
import com.yiyu.app.data.parser.HupuHtml
import com.yiyu.app.data.parser.HupuThreadParser
import com.yiyu.app.poster.posterImageUrls
import com.yiyu.app.poster.posterPlainBody
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThreadVideoParseTest {

    private fun htmlFor(thread: JSONObject): String {
        val root = JSONObject()
            .put("props", JSONObject().put("pageProps", JSONObject().put("detail", JSONObject().put("thread", thread))))
        return "<html><body><script id=\"__NEXT_DATA__\" type=\"application/json\">${root.toString()}</script></body></html>"
    }

    private fun baseThread(): JSONObject =
        JSONObject()
            .put("tid", "643662016")
            .put("title", "主帖视频测试")
            .put("topic", JSONObject().put("name", "步行街").put("url", "https://bbs.hupu.com/1"))
            .put("author", JSONObject().put("puname", "楼主甲"))
            .put("content", "<p>第一段正文</p><p>第二段正文</p>")

    private fun v3Doc(content: JSONArray): String =
        JSONObject().put("jsonV3", JSONObject().put("content", content)).toString()

    private fun textNode(text: String): JSONObject =
        JSONObject().put("type", "paragraph").put("content", JSONArray().put(JSONObject().put("type", "text").put("text", text)))

    @Test
    fun mainVideoFieldPrependsVideoBlockAndPosterIgnoresIt() {
        val th = baseThread()
            .put("video", "http://v.hoopchina.com.cn/a.mp4?auth_key=1")
            .put("videoCover", "http://i1.hoopchina.com.cn/a.jpg")
        val d = HupuThreadParser.parseThreadDetail(htmlFor(th))
        assertNotNull(d)
        d!!
        val first = d.content.first()
        assertTrue(first is ContentBlock.Video)
        val v = first as ContentBlock.Video
        assertEquals("https://v.hoopchina.com.cn/a.mp4?auth_key=1", v.url)
        assertEquals("https://i1.hoopchina.com.cn/a.jpg", v.coverUrl)
        assertTrue(posterPlainBody(d.content).contains("第一段正文"))
        assertTrue(posterPlainBody(d.content).contains("第二段正文"))
        assertFalse(posterPlainBody(d.content).contains("mp4"))
        assertTrue(posterImageUrls(d.content).isEmpty())
    }

    @Test
    fun jsonV3VideoAndThVideoSameUrlAreDeduplicatedAndCoverFilled() {
        val u = "https://v.hoopchina.com.cn/b.mp4?auth_key=2"
        val v3 = JSONArray()
            .put(textNode("视频前文字"))
            .put(JSONObject().put("type", "video").put("attrs", JSONObject().put("src", u)))
            .put(textNode("视频后文字"))
        val th = baseThread()
            .put("format", v3Doc(v3))
            .put("video", u)
            .put("videoCover", "https://i1.hoopchina.com.cn/b.jpg")
        val d = HupuThreadParser.parseThreadDetail(htmlFor(th))!!
        val videos = d.content.filterIsInstance<ContentBlock.Video>()
        assertEquals(1, videos.size)
        assertEquals(u, videos[0].url)
        assertEquals("https://i1.hoopchina.com.cn/b.jpg", videos[0].coverUrl)
        val texts = d.content.filterIsInstance<ContentBlock.Text>().joinToString("|") { it.text }
        assertTrue(texts.contains("视频前文字"))
        assertTrue(texts.contains("视频后文字"))

        val docOnly = JSONObject(v3Doc(JSONArray().put(
            JSONObject().put("type", "video").put("attrs", JSONObject().put("url", "https://v.hoopchina.com.cn/c.mp4").put("cover", "https://i1.hoopchina.com.cn/c.jpg")),
        ))).optJSONObject("jsonV3")!!
        val parsedOnly = HupuThreadParser.blocksFromJsonV3(docOnly).filterIsInstance<ContentBlock.Video>()
        assertEquals(1, parsedOnly.size)
        assertEquals("https://v.hoopchina.com.cn/c.mp4", parsedOnly[0].url)
        assertEquals("https://i1.hoopchina.com.cn/c.jpg", parsedOnly[0].coverUrl)
    }

    @Test
    fun distinctJsonV3VideoKeptAlongsideMainVideoAndPlainThreadUnchanged() {
        val u1 = "https://v.hoopchina.com.cn/main.mp4"
        val u2 = "https://v.hoopchina.com.cn/inline.mp4"
        val v3 = JSONArray()
            .put(textNode("开头"))
            .put(JSONObject().put("type", "video").put("attrs", JSONObject().put("src", u2)))
        val th = baseThread().put("format", v3Doc(v3)).put("video", u1)
        val d = HupuThreadParser.parseThreadDetail(htmlFor(th))!!
        assertEquals(listOf(u1, u2), d.content.filterIsInstance<ContentBlock.Video>().map { it.url })
        assertTrue(d.content.filterIsInstance<ContentBlock.Text>().any { it.text.contains("开头") })

        val plain = HupuThreadParser.parseThreadDetail(htmlFor(baseThread()))!!
        assertTrue(plain.content.none { it is ContentBlock.Video })
        assertEquals("第一段正文 第二段正文", posterPlainBody(plain.content))

        val replyBlocks = HupuHtml.htmlToBlocks("<p>回复文字</p><video src=\"https://v.hoopchina.com.cn/reply.mp4\"></video>")
        assertTrue(replyBlocks.none { it is ContentBlock.Video })
        assertEquals("回复文字", posterPlainBody(replyBlocks))
    }

    @Test
    fun careerAveragesSummaryAggregatesTotalsAndSurvivesCodec() {
        val names = JSONArray(listOf("gamesPlayed", "avgPoints", "avgRebounds", "avgAssists", "avgSteals", "avgBlocks", "fieldGoalPct", "threePointFieldGoalPct", "freeThrowPct", "avgMinutes"))
        val avgStats = JSONArray()
            .put(JSONObject().put("season", JSONObject().put("year", 2026).put("displayName", "2025-26")).put("teamSlug", "Totals").put("stats", JSONArray(listOf("30", "30.0", "7.0", "8.0", "1.2", "0.5", "50.0", "38.0", "85.0", "34.0"))))
            .put(JSONObject().put("season", JSONObject().put("year", 2025).put("displayName", "2024-25")).put("teamSlug", "Totals").put("stats", JSONArray(listOf("50", "20.0", "6.0", "7.0", "1.0", "0.4", "48.0", "36.0", "80.0", "32.0"))))
        val tNames = JSONArray(listOf("gamesPlayed", "points", "totalRebounds", "assists", "steals", "blocks", "fieldGoalsMade-fieldGoalsAttempted", "threePointFieldGoalsMade-threePointFieldGoalsAttempted", "freeThrowsMade-freeThrowsAttempted"))
        val tStats = JSONArray()
            .put(JSONObject().put("season", JSONObject().put("year", 2026)).put("teamSlug", "Totals").put("stats", JSONArray(listOf("30", "900", "210", "240", "36", "15", "320-640", "60-180", "200-240"))))
            .put(JSONObject().put("season", JSONObject().put("year", 2025)).put("teamSlug", "Totals").put("stats", JSONArray(listOf("50", "1000", "300", "350", "50", "20", "380-800", "100-300", "120-160"))))
        val root = JSONObject().put(
            "categories",
            JSONArray()
                .put(JSONObject().put("name", "averages").put("names", names).put("statistics", avgStats))
                .put(JSONObject().put("name", "totals").put("names", tNames).put("statistics", tStats)),
        )

        val career = com.yiyu.app.data.parser.EspnParser.parseNbaPlayerCareerAverages(root.toString())
        assertNotNull(career)
        career!!
        assertEquals("生涯", career.seasonLabel)
        assertEquals("80", career.stats["gamesPlayed"])
        assertEquals("23.8", career.stats["avgPoints"])
        assertEquals("6.4", career.stats["avgRebounds"])
        assertEquals("48.6", career.stats["fieldGoalPct"])
        assertEquals("33.3", career.stats["threePointFieldGoalPct"])
        assertEquals("80.0", career.stats["freeThrowPct"])

        val restored = NbaDetailCacheCodec.averagesFromJson(NbaDetailCacheCodec.averagesToJson(career))
        assertEquals(career, restored)

        assertNull(com.yiyu.app.data.parser.EspnParser.parseNbaPlayerCareerAverages("bad json"))
        assertNull(com.yiyu.app.data.parser.EspnParser.parseNbaPlayerCareerAverages(JSONObject().put("categories", JSONArray().put(JSONObject().put("name", "averages").put("names", names).put("statistics", avgStats))).toString()))
    }
}
