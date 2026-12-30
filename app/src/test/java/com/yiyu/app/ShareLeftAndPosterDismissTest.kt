package com.yiyu.app

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareLeftAndPosterDismissTest {

    private val baseDir: File = listOf(File("app/src/main/java"), File("src/main/java")).first { it.isDirectory }

    private fun readMain(rel: String): String = File(baseDir, rel).readText(Charsets.UTF_8)

    @Test
    fun matchTopChromeShareIsLeftOfFilter() {
        val matchSrc = readMain("com/yiyu/app/ui/screens/MatchScreen.kt")
        val start = matchSrc.indexOf("fun MatchTopChrome(")
        assertTrue(start >= 0)
        val header = matchSrc.indexOf("MainTabHeaderBar(", start)
        assertTrue(header > start)
        val spacer = matchSrc.indexOf("Spacer(", header)
        assertTrue(spacer > header)
        val block = matchSrc.substring(start, spacer)

        val shareIdx = block.indexOf("AppIcons.Share")
        val filterIdx = block.indexOf("AppIcons.Filter")
        assertTrue(shareIdx >= 0 && filterIdx >= 0 && shareIdx < filterIdx)
        assertTrue(block.contains("contentDescription = \"分享战报\""))
        assertTrue(block.contains("contentDescription = \"筛选球队\""))
        assertTrue(block.contains("if (filterActive)"))
    }

    @Test
    fun threadDetailShareIsLeftOfBookmarkAndKeysUnchanged() {
        val th = readMain("com/yiyu/app/ui/screens/ThreadDetailScreen.kt")
        val start = th.indexOf("rightAction = { bd ->")
        assertTrue(start >= 0)
        val end = th.indexOf(") { pad ->", start)
        assertTrue(end > start)
        val block = th.substring(start, end)

        val shareIdx = block.indexOf("AppIcons.Share")
        val bookmarkIdx = block.indexOf("LiquidIconButton(")
        assertTrue(shareIdx >= 0 && bookmarkIdx >= 0 && shareIdx < bookmarkIdx)
        assertTrue(block.contains("onClick = { showThreadShareSheet = true }"))
        assertTrue(block.contains("vm.toggleCurrentSaved()"))

        assertTrue(th.contains("tStyle(colors.accentText"))
        assertFalse(th.contains("tStyle(colors.accent,"))
        assertTrue(th.contains("ThreadShareActionSheet("))
        assertTrue(th.contains("PosterPreviewDialog("))

        val kMain = th.indexOf("item(key = \"main_post\"")
        val kSp1 = th.indexOf("item(key = \"sp_1\"")
        val kRc = th.indexOf("item(key = \"reply_control\"")
        val kSp2 = th.indexOf("item(key = \"sp_2\"")
        assertTrue(kMain in 0 until kSp1 && kSp1 < kRc && kRc < kSp2)
    }

    @Test
    fun posterPreviewDismissesAfterSuccessfulSaveOrShare() {
        val ui = readMain("com/yiyu/app/ui/components/PosterShareUi.kt")
        val start = ui.indexOf("fun PosterPreviewDialog(")
        assertTrue(start >= 0)
        val end = ui.indexOf("fun MatchShareActionSheet(", start)
        assertTrue(end > start)
        val block = ui.substring(start, end)

        assertTrue(block.contains("onDismiss()"))
        assertTrue(block.contains("if (savedMsg != null)"))
        assertTrue(block.contains("if (sharedOk)"))
        assertTrue(block.contains("onDismissRequest = onDismiss"))
        assertTrue(block.contains("onClick = onDismiss"))

        val saveStart = block.indexOf("text = \"保存图片\"")
        val shareStart = block.indexOf("text = \"分享图片\"")
        assertTrue(saveStart >= 0 && shareStart > saveStart)
        val saveBlock = block.substring(saveStart, shareStart)
        val shareBlock = block.substring(shareStart)

        val saveFinallyIdx = saveBlock.indexOf("finally")
        val saveBusyResetIdx = saveBlock.indexOf("busy = false")
        val saveCondIdx = saveBlock.indexOf("if (savedMsg != null)")
        val saveDismissIdx = saveBlock.indexOf("onDismiss()", saveCondIdx)
        assertTrue(saveFinallyIdx in 0 until saveBusyResetIdx)
        assertTrue(saveBusyResetIdx < saveCondIdx && saveCondIdx < saveDismissIdx)
        assertTrue(saveBlock.contains("LiquidToastBus.show(savedMsg!!)"))
        assertTrue(saveBlock.contains("LiquidToastBus.show(\"保存失败，请稍后重试\")"))

        val shareFinallyIdx = shareBlock.indexOf("finally")
        val shareBusyResetIdx = shareBlock.indexOf("busy = false")
        val shareCondIdx = shareBlock.indexOf("if (sharedOk)")
        val shareDismissIdx = shareBlock.indexOf("onDismiss()", shareCondIdx)
        assertTrue(shareFinallyIdx in 0 until shareBusyResetIdx)
        assertTrue(shareBusyResetIdx < shareCondIdx && shareCondIdx < shareDismissIdx)
        assertTrue(shareBlock.contains("LiquidToastBus.show(\"未找到可分享的应用\")"))
    }
}
