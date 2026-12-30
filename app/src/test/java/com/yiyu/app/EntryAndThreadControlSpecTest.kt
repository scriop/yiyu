package com.yiyu.app

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EntryAndThreadControlSpecTest {

    private val baseDir: File = listOf(File("app/src/main/java"), File("src/main/java")).first { it.isDirectory }

    private fun readMain(rel: String): String = File(baseDir, rel).readText(Charsets.UTF_8)

    @Test
    fun zoneEntryIconsUseWhiteBoxAndRedSymbols() {
        val zone = readMain("com/yiyu/app/ui/screens/ZoneScreen.kt")

        val tradeAnchor = zone.indexOf("onClick = onOpenTradeHub")
        assertTrue(tradeAnchor >= 0)
        val tradeEnd = zone.indexOf("Column(modifier = Modifier.weight(1f))", tradeAnchor)
        assertTrue(tradeEnd > tradeAnchor)
        val tradeBlock = zone.substring(tradeAnchor, tradeEnd)
        assertTrue(tradeBlock.contains(".background(Color.White)"))
        assertTrue(tradeBlock.contains("size(36.dp)"))
        assertTrue(tradeBlock.contains("AppIcon(pathData = AppIcons.Swap, tint = Color(0xFFC11010), size = 20.dp, strokeWidth = 1.8f)"))
        assertFalse(tradeBlock.contains(".border("))
        assertFalse(tradeBlock.contains("colors.innerFill"))

        val injAnchor = zone.indexOf("onClick = onOpenInjuriesHub")
        assertTrue(injAnchor >= 0)
        val injEnd = zone.indexOf("Column(modifier = Modifier.weight(1f))", injAnchor)
        assertTrue(injEnd > injAnchor)
        val injBlock = zone.substring(injAnchor, injEnd)
        assertTrue(injBlock.contains(".background(Color.White)"))
        assertTrue(injBlock.contains("size(36.dp)"))
        assertTrue(injBlock.contains("Color(0xFFD93025)"))
        assertTrue(injBlock.contains("width(6.dp).height(20.dp)"))
        assertTrue(injBlock.contains("width(20.dp).height(6.dp)"))
        assertFalse(injBlock.contains("AppIcons.Plus"))
        assertFalse(injBlock.contains(".border("))
        assertFalse(injBlock.contains("colors.innerFill"))
    }

    @Test
    fun playerCompareEntryIconIsItalicPlainVsOnWhite() {
        val pd = readMain("com/yiyu/app/ui/screens/PlayerDetailScreen.kt")
        val cStart = pd.indexOf("item(key = \"pd_player_compare_entry\")")
        val cEnd = pd.indexOf("item(key = \"pd_data_basic\")", cStart)
        assertTrue(cStart >= 0 && cEnd > cStart)
        val cBlock = pd.substring(cStart, cEnd)
        assertTrue(cBlock.contains("BasicText(\"VS\""))
        assertTrue(cBlock.contains("FontStyle.Italic"))
        assertTrue(cBlock.contains("Color.White"))
        assertTrue(cBlock.contains("Color(0xFFC11010)"))
        assertFalse(cBlock.contains("/VS"))
        assertFalse(cBlock.contains("text = /"))
        assertFalse(cBlock.contains("AppIcons.Swap"))
        assertTrue(cBlock.contains("Spacer(Modifier.width(12.dp))"))

        val fIdx = pd.indexOf("item(key = \"pd_data_filter\")")
        assertTrue(fIdx in 0 until cStart && cStart < cEnd)

        val forbidden = listOf("评分", "打分", "赔率", "盘口", "Moneyline", "material3", "MaterialTheme", "recycle(")
        forbidden.forEach { word -> assertFalse("PlayerDetailScreen forbidden: $word", pd.contains(word)) }
    }

    @Test
    fun compareScreenAndPosterVersusRemainUntouched() {
        val pcScreen = readMain("com/yiyu/app/ui/screens/PlayerCompareScreen.kt")
        assertTrue(pcScreen.contains("BasicText(\"VS\""))

        val posterRenderer = readMain("com/yiyu/app/poster/PlayerComparePosterRenderer.kt")
        assertTrue(posterRenderer.contains("drawCenterY(canvas, \"VS\","))
    }

    @Test
    fun threadReplyControlUsesLargeSegmentedAndPillJump() {
        val th = readMain("com/yiyu/app/ui/screens/ThreadDetailScreen.kt")
        val start = th.indexOf("private fun ReplyControlBar(")
        assertTrue(start >= 0)
        val nextComp = th.indexOf("@Composable", start)
        assertTrue(nextComp > start)
        val block = th.substring(start, nextComp)

        assertEquals(2, block.split("LargeSegmentedControl(").size - 1)
        assertTrue(block.contains("\"全部回复\"") && block.contains("\"只看楼主\""))
        assertTrue(block.contains("\"正序\"") && block.contains("\"亮评\""))
        assertTrue(block.contains("selectedIndex = if (onlyStarter) 1 else 0"))
        assertTrue(block.contains("selectedIndex = if (hotSort) 1 else 0"))
        assertTrue(block.contains("modifier = Modifier.fillMaxWidth()"))
        assertTrue(block.contains("modifier = Modifier.width(176.dp)"))
        assertTrue(block.contains("displayPage"))
        assertTrue(block.contains("页 · 跳页"))
        assertTrue(block.contains("solidGlassButton(Capsule())"))
        assertTrue(block.contains("liquidButtonPress { onOpenJump() }"))
        assertTrue(block.contains("已加载 \$loadedCount 条"))
        assertFalse(block.contains("ControlSegSlot"))
        assertFalse(block.contains("height(36.dp)"))
        assertFalse(block.contains("scheme1TrackCapsule"))

        assertFalse(th.contains("ControlSegSlot"))
        assertFalse(th.contains("scheme1TrackCapsule"))
        assertFalse(th.contains("tStyle(colors.accent,"))

        val kMain = th.indexOf("item(key = \"main_post\"")
        val kSp1 = th.indexOf("item(key = \"sp_1\"")
        val kRc = th.indexOf("item(key = \"reply_control\"")
        val kSp2 = th.indexOf("item(key = \"sp_2\"")
        assertTrue(kMain in 0 until kSp1 && kSp1 < kRc && kRc < kSp2)

        val forbidden = listOf("评分", "打分", "赔率", "盘口", "Moneyline", "material3", "MaterialTheme", "recycle(")
        forbidden.forEach { word -> assertFalse("ThreadDetail forbidden in ReplyControlBar: $word", block.contains(word)) }
    }
}
