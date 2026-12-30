package com.yiyu.app

import com.yiyu.app.data.FeedItem
import com.yiyu.app.data.MAX_BLOCKED_KEYWORDS
import com.yiyu.app.data.MAX_KEYWORD_LENGTH
import com.yiyu.app.data.MAX_THREAD_READ_PROGRESS
import com.yiyu.app.data.ThreadReadProgress
import com.yiyu.app.data.addBlockedKeywordToList
import com.yiyu.app.data.decodeBlockedThreadKeywords
import com.yiyu.app.data.decodeThreadReadProgress
import com.yiyu.app.data.encodeBlockedThreadKeywords
import com.yiyu.app.data.encodeThreadReadProgress
import com.yiyu.app.data.filterBlockedFeedItems
import com.yiyu.app.data.pageForThread
import com.yiyu.app.data.putThreadReadProgress
import com.yiyu.app.data.removeBlockedKeywordFromList
import com.yiyu.app.data.shouldWriteReadProgress
import com.yiyu.app.data.titleMatchesBlockedKeyword
import java.io.File
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ThreadContentPrefsTest {

    private fun feed(tid: String, title: String) = FeedItem(
        tid = tid, title = title, excerpt = null, coverUrl = null,
        lights = 1, replies = 2, boardName = "篮球资讯",
    )

    @Test
    fun keywordDecodeAddRemoveAndLimits() {
        assertEquals(emptyList<String>(), decodeBlockedThreadKeywords(null))
        assertEquals(emptyList<String>(), decodeBlockedThreadKeywords(""))
        assertEquals(emptyList<String>(), decodeBlockedThreadKeywords("   "))
        assertEquals(emptyList<String>(), decodeBlockedThreadKeywords("{broken"))
        assertEquals(emptyList<String>(), decodeBlockedThreadKeywords("["))
        assertEquals(listOf("NBA", "湖人"), decodeBlockedThreadKeywords("NBA, 湖人"))

        val arr = JSONArray()
            .put(" NBA ").put(JSONObjectNullHolder.NULL_SENTINEL).put("").put("   ").put("nba").put("湖人")
        val decoded = decodeBlockedThreadKeywords(arr.toString())
        assertEquals(listOf("NBA", "湖人"), decoded)

        val bigArr = JSONArray()
        for (i in 1..40) bigArr.put("词$i")
        val capped = decodeBlockedThreadKeywords(bigArr.toString())
        assertEquals(30, capped.size)
        assertEquals("词1", capped.first())
        assertEquals("词30", capped.last())

        assertEquals(30, MAX_BLOCKED_KEYWORDS)
        assertEquals(30, MAX_KEYWORD_LENGTH)
        val base = listOf("NBA")
        assertEquals(Pair(listOf("NBA", "湖人"), true), addBlockedKeywordToList(base, "  湖人  "))
        assertEquals(Pair(base, false), addBlockedKeywordToList(base, "nba"))
        assertEquals(Pair(base, false), addBlockedKeywordToList(base, "   "))
        assertEquals(Pair(base, false), addBlockedKeywordToList(base, "x".repeat(31)))
        assertEquals(true, addBlockedKeywordToList(base, "x".repeat(30)).second)
        val full = (1..30).map { "k$it" }
        assertEquals(Pair(full, false), addBlockedKeywordToList(full, "k31"))

        assertEquals(listOf("湖人"), removeBlockedKeywordFromList(listOf("NBA", "湖人"), "nba"))
        assertTrue(encodeBlockedThreadKeywords(listOf("A", "B")) == "[\"A\",\"B\"]" || decodeBlockedThreadKeywords(encodeBlockedThreadKeywords(listOf("A", "B"))) == listOf("A", "B"))
        assertTrue(titleMatchesBlockedKeyword("湖人 TRADE 达成", listOf("trade")))
        assertFalse(titleMatchesBlockedKeyword("湖人 TRADE 达成", listOf("  ")))
    }

    private object JSONObjectNullHolder {
        val NULL_SENTINEL: Any = org.json.JSONObject.NULL
    }

    @Test
    fun filterFeedItemsReferenceOrderAndCount() {
        val i0 = feed("1", "湖人客场大胜勇士")
        val i1 = feed("2", "Lakers vs Celtics 广告合集")
        val i2 = feed("3", "今日精彩集锦")
        val i3 = feed("4", "赛后复盘")
        val items = listOf(i0, i1, i2, i3)

        val (visible, hidden) = filterBlockedFeedItems(items, listOf("lakers", "广告"))
        assertEquals(1, hidden)
        assertEquals(3, visible.size)
        assertSame(i0, visible[0])
        assertSame(i2, visible[1])
        assertSame(i3, visible[2])

        val sameList = filterBlockedFeedItems(items, listOf("  ", ""))
        assertEquals(0, sameList.second)
        assertSame(items, sameList.first)
    }

    @Test
    fun progressPutLru25PageForThreadAndRoundtrip() {
        assertEquals(25, MAX_THREAD_READ_PROGRESS)
        var map = emptyMap<String, ThreadReadProgress>()
        for (i in 1..26) {
            map = putThreadReadProgress(map, "tid$i", page = i, nowMs = i.toLong())
        }
        assertEquals(25, map.size)
        assertFalse("tid1" in map)
        assertTrue("tid26" in map)
        assertEquals(3, pageForThread(map, "tid3"))
        assertEquals(0, pageForThread(mapOf("x" to ThreadReadProgress(1, 10L)), "x"))
        assertEquals(0, pageForThread(map, "missing"))

        // same updatedAtMs tie-break: lexicographically smallest tid evicted first
        var tie = mapOf("b" to ThreadReadProgress(2, 100L), "a" to ThreadReadProgress(2, 100L))
        tie = putThreadReadProgress(tie, "c", 2, 100L, maxEntries = 2)
        assertEquals(setOf("b", "c"), tie.keys)

        val enc = encodeThreadReadProgress(map)
        assertEquals(map, decodeThreadReadProgress(enc))
        assertEquals(emptyMap<String, ThreadReadProgress>(), decodeThreadReadProgress("not json"))
        assertEquals(emptyMap<String, ThreadReadProgress>(), decodeThreadReadProgress(""))
        assertEquals(emptyMap<String, ThreadReadProgress>(), decodeThreadReadProgress(null))

        assertFalse(shouldWriteReadProgress(null, 1))
        assertTrue(shouldWriteReadProgress(3, 1))
        assertTrue(shouldWriteReadProgress(null, 3))
        assertFalse(shouldWriteReadProgress(null, 0))
    }

    @Test
    fun settingsStoreThreeSyncAndSourceGuardSlices() {
        val base = listOf(File("app/src/main/java"), File("src/main/java")).first { it.isDirectory }
        fun read(rel: String) = File(base, rel).readText(Charsets.UTF_8)

        val s = read("com/yiyu/app/data/SettingsStore.kt")
        assertTrue(s.contains("val blockedThreadKeywordsJson: String = \"\""))
        assertTrue(s.contains("blockedThreadKeywordsJson = prefs.getString(\"blockedThreadKeywordsJson\", \"\") ?: \"\""))
        assertTrue(s.contains(".putString(\"blockedThreadKeywordsJson\", next.blockedThreadKeywordsJson)"))
        assertTrue(s.contains("val threadReadProgressJson: String = \"\""))
        assertTrue(s.contains("threadReadProgressJson = prefs.getString(\"threadReadProgressJson\", \"\") ?: \"\""))
        assertTrue(s.contains(".putString(\"threadReadProgressJson\", next.threadReadProgressJson)"))
        assertTrue(s.contains("val recordThreadReadPosition: Boolean = true"))
        assertTrue(s.contains("recordThreadReadPosition = prefs.getBoolean(\"recordThreadReadPosition\", true)"))
        assertTrue(s.contains(".putBoolean(\"recordThreadReadPosition\", next.recordThreadReadPosition)"))

        val root = read("com/yiyu/app/AppRoot.kt")
        assertTrue(root.contains("entry<BlockedKeywordsRoute> {"))
        val bStart = root.indexOf("entry<BlockedKeywordsRoute> {")
        val bNext = root.indexOf("entry<", bStart + 10)
        val bBlock = root.substring(bStart, if (bNext > bStart) bNext else bStart + 300)
        assertFalse(bBlock.contains("detailExpansion"))
        assertEquals(14, root.split("transition = if (reduceMotion) NavTransitions.None else detailExpansion").size - 1)
        assertTrue(root.contains("entry<UsagePrefsRoute>(transition = if (reduceMotion) NavTransitions.None else detailExpansion)"))
        assertTrue(root.contains("entry<TradeHubRoute> {"))

        val up = read("com/yiyu/app/ui/screens/UsagePrefsScreens.kt")
        val upFn = up.substring(up.indexOf("fun UsagePrefsScreen("), up.indexOf("private data class UsageOptionSpec"))
        assertTrue(upFn.contains("up_group_start"))
        assertTrue(upFn.contains("up_group_filter"))
        assertTrue(upFn.contains("GroupCaption(\"筛选与首页赛程\")"))
        assertTrue(upFn.contains("up_group_content"))
        assertFalse(upFn.contains("up_group_home_channels"))
        assertFalse(upFn.contains("up_group_notify"))
        assertFalse(upFn.contains("up_group_lead"))

        val board = read("com/yiyu/app/ui/screens/BoardAndSearchScreens.kt")
        assertTrue(board.contains("expansionRoute = ThreadRoute(item.tid, boardName)"))
        val searchFn = board.substring(board.indexOf("fun SearchScreen("))
        assertFalse(searchFn.contains("虎扑"))
        assertFalse(searchFn.contains("ESPN"))
        assertFalse(searchFn.contains("expansionRoute"))
        assertFalse(searchFn.contains("androidx.navigation3"))
        assertTrue(searchFn.contains("search_mode_seg"))

        val th = read("com/yiyu/app/ui/screens/ThreadDetailScreen.kt")
        assertTrue(th.contains("tStyle(colors.accentText"))
        assertFalse(th.contains("tStyle(colors.accent,"))
        assertTrue(th.contains("onClick = { showThreadShareSheet = true }"))
        assertTrue(th.contains("ThreadShareActionSheet("))
        assertTrue(th.contains("PosterPreviewDialog("))
        assertEquals(1, th.split("item(key = \"reply_control\"").size - 1)
        val mPost = th.indexOf("item(key = \"main_post\"")
        val s1 = th.indexOf("item(key = \"sp_1\"")
        val rc = th.indexOf("item(key = \"reply_control\"")
        val s2 = th.indexOf("item(key = \"sp_2\"")
        assertTrue(mPost in 0 until s1 && s1 < rc && rc < s2)

        val avm = read("com/yiyu/app/ui/state/AppViewModels.kt")
        val thVmStart = avm.indexOf("class ThreadDetailViewModel")
        assertTrue(thVmStart >= 0)
        val thVmSrc = avm.substring(thVmStart)
        val loadBlock = thVmSrc.substring(thVmSrc.indexOf("fun load() {"), thVmSrc.indexOf("fun loadMore() {"))
        assertFalse("load() must not overwrite saved reading page on reopen", loadBlock.contains("recordNormalPageIfNeeded("))
        val loadMoreBlock = thVmSrc.substring(thVmSrc.indexOf("fun loadMore() {"), thVmSrc.indexOf("fun setOnlyStarter("))
        assertTrue(loadMoreBlock.contains("recordNormalPageIfNeeded(newPage)"))
        val jumpBlock = thVmSrc.substring(thVmSrc.indexOf("fun jumpToPage(target: Int)"), thVmSrc.indexOf("fun toggleFloor("))
        assertTrue(jumpBlock.contains("recordNormalPageIfNeeded(dp)"))

        val logic = read("com/yiyu/app/data/ThreadContentPrefsLogic.kt")
        assertFalse(logic.contains("java.time"))
        assertFalse(logic.lineSequence().any { it.trim().startsWith("import android") || it.trim().startsWith("import androidx") })

        val banned = listOf("评" + "分", "打" + "分", "赔" + "率", "盘" + "口", "Money" + "line", "material" + "3", "Material" + "Theme", "recycle" + "(")
        for (rel in listOf(
            "com/yiyu/app/data/ThreadContentPrefsLogic.kt",
            "com/yiyu/app/ui/screens/BlockedKeywordsScreen.kt",
        )) {
            val text = read(rel)
            for (b in banned) assertFalse("$b found in $rel", text.contains(b))
        }
    }
}
