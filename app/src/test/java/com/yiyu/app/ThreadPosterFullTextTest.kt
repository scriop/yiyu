package com.yiyu.app

import com.yiyu.app.data.ContentBlock
import com.yiyu.app.poster.THREAD_POSTER_MAX_CANVAS_H
import com.yiyu.app.poster.computeThreadPosterLayout
import com.yiyu.app.poster.maxBodyLinesWithinBudget
import com.yiyu.app.poster.posterPlainBodyFull
import com.yiyu.app.poster.wrapPosterTextFull
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThreadPosterFullTextTest {

    private val baseDir: File = listOf(File("app/src/main/java"), File("src/main/java")).first { it.isDirectory }

    private fun readMain(rel: String): String = File(baseDir, rel).readText(Charsets.UTF_8)

    @Test
    fun fullBodyKeepsParagraphBreaksAndAllCharacters() {
        val base = "湖人客场在第三节打出一波进攻高潮全队的防守强度和传导球质量都非常出色"
        val blocks = listOf(
            ContentBlock.Text("<p>" + base + "第1段</p>"),
            ContentBlock.Image("https://example.test/a.jpg"),
            ContentBlock.Text(base + "第2段  多出的  空格\u3000全角"),
            ContentBlock.Text("<b>" + base + "第3段</b>"),
            ContentBlock.Text(base + "第4段"),
            ContentBlock.Text(base + "第5段"),
            ContentBlock.Text(base + "第6段"),
            ContentBlock.Text(base + "第7段"),
        )
        val body = posterPlainBodyFull(blocks)
        val expected = listOf(
            base + "第1段",
            base + "第2段 多出的 空格 全角",
            base + "第3段",
            base + "第4段",
            base + "第5段",
            base + "第6段",
            base + "第7段",
        ).joinToString("\n")
        assertEquals(expected, body)
        assertEquals(7, body.split("\n").size)
        assertTrue(body.contains("\n"))
        assertFalse(body.contains("<p>") || body.contains("<b>"))
    }

    @Test
    fun longParagraphTextAndTitleWrapWithoutEllipsis() {
        val sentence = "这一段用来验证帖子海报全文完整放全不截断省略号行为正文需要足够长度超过五行显示上限"
        val rawParas = (1..7).map { "第${it}段：" + sentence.repeat(2) }
        val raw = rawParas.joinToString("\n")
        val lines = wrapPosterTextFull(raw, 120f) { s -> s.length * 10f }

        assertTrue("expected many wrapped lines, got ${lines.size}", lines.size > 5)
        assertEquals(raw.replace("\n", ""), lines.joinToString(""))
        assertFalse(lines.last().endsWith("…"))

        val longTitle = ("一条超级长的标题用来验证不再限制两行截断").repeat(4)
        val tLines = wrapPosterTextFull(longTitle, 200f) { s -> s.length * 10f }
        assertTrue(tLines.size > 2)
        assertEquals(longTitle, tLines.joinToString(""))
        assertFalse(tLines.last().endsWith("…"))

        assertEquals(listOf("（无文字正文）"), wrapPosterTextFull("", 120f) { s -> s.length * 10f })
        assertEquals(listOf("（无文字正文）"), wrapPosterTextFull("\n\n", 120f) { s -> s.length * 10f })
    }

    @Test
    fun maxBodyLinesWithinBudgetExactBoundary() {
        val titleLines = 2
        val imageBoxH = 500
        val l = maxBodyLinesWithinBudget(titleLines, imageBoxH, THREAD_POSTER_MAX_CANVAS_H)
        assertEquals(8000, THREAD_POSTER_MAX_CANVAS_H)
        assertTrue(l > 50)
        assertTrue(computeThreadPosterLayout(titleLines, l, imageBoxH).canvasHeight <= 8000)
        assertTrue(computeThreadPosterLayout(titleLines, l + 1, imageBoxH).canvasHeight > 8000)

        val noImgBudget = maxBodyLinesWithinBudget(1, null, 8000)
        assertTrue(computeThreadPosterLayout(1, noImgBudget, null).canvasHeight <= 8000)
        assertTrue(computeThreadPosterLayout(1, noImgBudget + 1, null).canvasHeight > 8000)
    }

    @Test
    fun sourceGuards() {
        val logicSrc = readMain("com/yiyu/app/poster/ThreadPosterLogic.kt")
        assertFalse(logicSrc.contains("import android"))
        assertFalse(logicSrc.contains("import androidx"))
        assertFalse(logicSrc.contains("java.time"))
        assertFalse(logicSrc.contains("Static" + "Layout"))
        assertTrue(logicSrc.contains("fun wrapPosterText("))
        assertTrue(logicSrc.contains("fun posterPlainBody("))
        assertTrue(logicSrc.contains("fun wrapPosterTextFull("))
        assertTrue(logicSrc.contains("fun posterPlainBodyFull("))

        val rendererSrc = readMain("com/yiyu/app/poster/ThreadPosterRenderer.kt")
        assertFalse(rendererSrc.contains("if (hasImg) 3 else 5"))
        assertTrue(rendererSrc.contains("wrapPosterTextFull"))
        assertTrue(rendererSrc.contains("maxBodyLinesWithinBudget"))

        val thSrc = readMain("com/yiyu/app/ui/screens/ThreadDetailScreen.kt")
        assertTrue(thSrc.contains("bodyText = posterPlainBodyFull(cur.content)"))

        val pd = readMain("com/yiyu/app/ui/screens/PlayerDetailScreen.kt")
        val pStart = pd.indexOf("item(key = \"pd_player_compare_entry\")")
        val pEnd = pd.indexOf("item(key = \"pd_data_basic\")", pStart)
        assertTrue(pStart >= 0 && pEnd > pStart)
        val pBlock = pd.substring(pStart, pEnd)
        assertTrue(pBlock.contains("BasicText(\"VS\""))
        assertFalse(pBlock.contains("FontStyle.Italic"))
        assertFalse(pBlock.contains("/VS"))
        assertFalse(pBlock.contains("FontStyle"))
        assertTrue(pBlock.contains("Color(0xFFD93025)"))
        assertTrue(pBlock.contains("size(36.dp)"))
        assertTrue(pBlock.contains("Spacer(Modifier.width(12.dp))"))

        val zone = readMain("com/yiyu/app/ui/screens/ZoneScreen.kt")
        val tAnchor = zone.indexOf("onClick = onOpenTradeHub")
        val tEnd = zone.indexOf("Column(modifier = Modifier.weight(1f))", tAnchor)
        val tradeBlock = zone.substring(tAnchor, tEnd)
        assertTrue(tradeBlock.contains("SolidSwapGlyph()"))
        assertTrue(tradeBlock.contains("size(36.dp)") && tradeBlock.contains(".background(Color.White)"))
        assertFalse(tradeBlock.contains("strokeWidth = 1.8f"))
        assertFalse(tradeBlock.contains("AppIcons.Swap"))
        assertFalse(zone.contains("FontStyle.Italic"))

        val injAnchor = zone.indexOf("onClick = onOpenInjuriesHub")
        val injEnd = zone.indexOf("Column(modifier = Modifier.weight(1f))", injAnchor)
        val injBlock = zone.substring(injAnchor, injEnd)
        assertTrue(injBlock.contains("width(6.dp).height(20.dp)") && injBlock.contains("width(20.dp).height(6.dp)"))
        assertTrue(injBlock.contains("Color(0xFFD93025)"))

        val ld = readMain("com/yiyu/app/ui/screens/LeagueDataScreen.kt")
        val lStart = ld.indexOf("item(key = \"ld_nba_playoff_sim_entry\"")
        val lEnd = ld.indexOf("val east =", lStart)
        assertTrue(lStart >= 0 && lEnd > lStart)
        val lBlock = ld.substring(lStart, lEnd)
        assertTrue(lBlock.contains("SolidTrophyGlyph()"))
        assertFalse(lBlock.contains("AppIcons.Trophy"))
        assertFalse(lBlock.contains("strokeWidth = 1.8f"))
        assertTrue(lBlock.contains("Color.White") && lBlock.contains("size(36.dp)"))

        val forbidden = listOf("评分", "打分", "赔率", "盘口", "Moneyline", "material3", "MaterialTheme", "recycle(")
        listOf(logicSrc, rendererSrc, pd, zone, ld).forEach { text ->
            forbidden.forEach { w -> assertFalse("forbidden token $w found", text.contains(w)) }
        }
    }
}
