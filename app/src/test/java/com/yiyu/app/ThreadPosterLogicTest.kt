package com.yiyu.app

import com.yiyu.app.data.ContentBlock
import com.yiyu.app.poster.THREAD_SOURCE_NOTE
import com.yiyu.app.poster.computeThreadPosterLayout
import com.yiyu.app.poster.posterImageBoxSpec
import com.yiyu.app.poster.posterImageUrls
import com.yiyu.app.poster.posterPlainBody
import com.yiyu.app.poster.wrapPosterText
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThreadPosterLogicTest {

    private val punct = "，。！？；：、）】》”’…,.!?;:"

    private fun fakeMeasure(size: Float = 10f): (String) -> Float = { s ->
        s.sumOf { ch -> if (ch.code < 128) (size * 0.52).toDouble() else size.toDouble() }.toFloat()
    }

    @Test
    fun wrapNormalLinesDoesNotLoseCharacters() {
        val m = fakeMeasure(10f)
        val text = "今天NBA常规赛迎来焦点对决，湖人主场迎战凯尔特人，双方打得非常激烈。"
        val lines = wrapPosterText(text, 120f, 20, m)
        assertTrue(lines.size >= 2)
        assertEquals(text, lines.joinToString(""))

        val multiPara = "第一段话含English words混排。\n第二段话继续测试，标点，符号：冒号；分号！"
        val pLines = wrapPosterText(multiPara, 130f, 20, m)
        assertEquals(multiPara.replace("\n", ""), pLines.joinToString(""))
    }

    @Test
    fun kinsokuForbiddenPunctuationNeverStartsLine() {
        val m = fakeMeasure(10f)
        val maxW = 50f  // exactly 5 full-width chars
        val s1 = "一二三四五。六七八九十，甲乙丙丁戊！己庚辛壬癸：子丑寅卯辰、巳午未申酉。"
        val lines = wrapPosterText(s1, maxW, 30, m)
        assertEquals("一二三四五。", lines[0])
        assertTrue("no line may start with forbidden punctuation: $lines", lines.all { it.first().toString() !in punct })
        assertEquals(s1, lines.joinToString(""))

        // Mixed ASCII narrow chars hitting punctuation boundary
        val s2 = "abcd一二三四，efgh五六七八。"
        val l2 = wrapPosterText(s2, maxW, 30, m)
        assertTrue(l2.all { it.first().toString() !in punct })
        assertEquals(s2, l2.joinToString(""))
    }

    @Test
    fun truncationEllipsisAndExactFit() {
        val m = fakeMeasure(10f)
        val maxW = 80f
        val longText = "这是一段很长很长的中文测试文本，用来验证超过最大行数限制之后能不能正确加上省略号，而且最后一行不能超出最大宽度限制。"
        val t = wrapPosterText(longText, maxW, 5, m)
        assertTrue(t.size <= 5)
        assertTrue(t.last().endsWith("…"))
        assertTrue("last line width ${m(t.last())} must <= $maxW", m(t.last()) <= maxW)

        val shortText = "短短一句话。"
        val st = wrapPosterText(shortText, maxW, 5, m)
        assertEquals(listOf(shortText), st)
        assertFalse(st.last().endsWith("…"))

        // exact fit at maxLines boundary must NOT get ellipsis
        val exact = wrapPosterText("一二三四五。六七八九十", 50f, 2, m)
        assertEquals(listOf("一二三四五。", "六七八九十"), exact)

        // 3-line body policy for image case
        val three = wrapPosterText(longText, 120f, 3, m)
        assertTrue(three.size <= 3)
        assertTrue(three.last().endsWith("…"))
        assertTrue(m(three.last()) <= 120f)

        assertEquals(emptyList<String>(), wrapPosterText(longText, maxW, 0, m))
    }

    @Test
    fun plainBodyAndImageUrlsExtraction() {
        val blocks = listOf(
            ContentBlock.Text("<b>第一段</b>  你好\n世界", emojis = listOf("e1")),
            ContentBlock.Image("https://i1.hoopchina.com.cn/a.jpg"),
            ContentBlock.Image(""),
            ContentBlock.Image("  "),
            ContentBlock.Image(" https://i1.hoopchina.com.cn/a.jpg "),
            ContentBlock.Text("第二段   文字  "),
            ContentBlock.Image("https://i2.hoopchina.com.cn/b.jpg"),
        )
        assertEquals(listOf("https://i1.hoopchina.com.cn/a.jpg", "https://i2.hoopchina.com.cn/b.jpg"), posterImageUrls(blocks))
        assertEquals("第一段 你好 世界 第二段 文字", posterPlainBody(blocks))
        assertEquals("", posterPlainBody(listOf(ContentBlock.Image("https://x.jpg"))))
    }

    @Test
    fun imageBoxSpecFullWidth920() {
        val wide = posterImageBoxSpec(1600, 900)
        assertEquals(920, wide.drawW)
        assertEquals(518, wide.drawH)
        assertEquals(518, wide.boxH)
        assertTrue(kotlin.math.abs(wide.drawW.toFloat() / wide.drawH - 1600f / 900f) < 0.01f)

        val tall = posterImageBoxSpec(540, 1160)
        assertEquals(920, tall.drawW)
        assertEquals(1976, tall.drawH)
        assertEquals(1976, tall.boxH)
        assertTrue(kotlin.math.abs(tall.drawW.toFloat() / tall.drawH - 540f / 1160f) < 0.01f)

        val shortWide = posterImageBoxSpec(1600, 280)
        assertEquals(920, shortWide.drawW)
        assertEquals(161, shortWide.drawH)
        assertEquals(161, shortWide.boxH)
        assertTrue(kotlin.math.abs(shortWide.drawW.toFloat() / shortWide.drawH - 1600f / 280f) < 0.01f)

        val invalid = posterImageBoxSpec(0, 100)
        assertEquals(120, invalid.boxH)
        assertEquals(0, invalid.drawW)
        assertEquals(0, invalid.drawH)
    }

    @Test
    fun layoutMathExactAndStacking() {
        assertEquals(1286, computeThreadPosterLayout(2, 1, 460).canvasHeight)
        assertEquals(960, computeThreadPosterLayout(2, 4, null).canvasHeight)

        val noImg2 = computeThreadPosterLayout(2, 2, null)
        val noImg5 = computeThreadPosterLayout(2, 5, null)
        assertEquals(3 * 54, noImg5.canvasHeight - noImg2.canvasHeight)
        assertEquals(64, computeThreadPosterLayout(2, 2, null).canvasHeight - computeThreadPosterLayout(1, 2, null).canvasHeight)

        for (h in listOf(120, 248, 460)) {
            val withImg = computeThreadPosterLayout(2, 3, h)
            val withoutImg = computeThreadPosterLayout(2, 3, null)
            assertEquals(28 + h, withImg.canvasHeight - withoutImg.canvasHeight)
            assertEquals(104, withImg.cardBottom - withImg.footerY)
            assertEquals(36, withImg.canvasHeight - withImg.cardBottom)
            assertEquals(h, withImg.imgBox!!.height)
        }
        assertEquals(104, noImg5.cardBottom - noImg5.footerY)
        assertEquals("内容来自虎扑社区，版权归原作者所有 · 非官方客户端", THREAD_SOURCE_NOTE)
    }

    @Test
    fun sourceGuardPureJvmAndWiring() {
        val baseDir = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }
        val logicSrc = File(baseDir, "com/yiyu/app/poster/ThreadPosterLogic.kt").readText(Charsets.UTF_8)
        assertFalse(logicSrc.contains("import android."))
        assertFalse(logicSrc.contains("import androidx."))
        assertFalse(logicSrc.contains("StaticLayout"))

        for (rel in listOf(
            "com/yiyu/app/poster/ThreadPosterLogic.kt",
            "com/yiyu/app/poster/ThreadPosterRenderer.kt",
            "com/yiyu/app/ui/screens/ThreadShareSheets.kt",
        )) {
            val src = File(baseDir, rel).readText(Charsets.UTF_8)
            for (bad in listOf("评分", "打分", "赔率", "盘口", "Moneyline", "material3", "MaterialTheme", "recycle(")) {
                assertFalse("$bad found in $rel", src.contains(bad))
            }
        }
        val rendererSrc = File(baseDir, "com/yiyu/app/poster/ThreadPosterRenderer.kt").readText(Charsets.UTF_8)
        assertTrue(rendererSrc.contains("if (hasImg) 3 else 5"))
        assertTrue(rendererSrc.contains("renderThreadPoster"))

        val sheetSrc = File(baseDir, "com/yiyu/app/ui/screens/ThreadShareSheets.kt").readText(Charsets.UTF_8)
        assertTrue(sheetSrc.contains("letterSpacing = 0.sp"))
        assertTrue(sheetSrc.contains("lineHeightStyle = LiquidLineHeightStyle"))
        assertFalse(sheetSrc.contains("verticalScroll"))

        val screenSrc = File(baseDir, "com/yiyu/app/ui/screens/ThreadDetailScreen.kt").readText(Charsets.UTF_8)
        assertTrue(screenSrc.contains("onClick = { showThreadShareSheet = true }"))
        assertTrue(screenSrc.contains("ThreadShareActionSheet("))
        assertTrue(screenSrc.contains("PosterPreviewDialog("))
        assertTrue(screenSrc.contains("posterImageUrls(d.content)") || screenSrc.contains("posterImageUrls(cur.content)"))
    }
}
