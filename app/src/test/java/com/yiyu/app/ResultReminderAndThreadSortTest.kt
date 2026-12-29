package com.yiyu.app

import com.yiyu.app.data.ReplyItem
import com.yiyu.app.data.ThreadReplySortLogic
import com.yiyu.app.remind.MatchResultReminderItem
import com.yiyu.app.remind.MatchResultReminderLogic
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ResultReminderAndThreadSortTest {

    private fun reply(pid: String, lights: Int, replyNum: Int, isStarter: Boolean = false, author: String = "路人", quotePid: String = "") =
        ReplyItem(
            pid = pid,
            authorName = author,
            avatarUrl = null,
            content = emptyList(),
            lights = lights,
            createdAtText = "",
            location = "",
            isStarter = isStarter,
            replyNum = replyNum,
            quoteAuthor = null,
            quoteText = null,
            quotePid = quotePid,
        )

    @Test
    fun resultReminderIdPrefixAndActiveFiltering() {
        assertEquals("res_abc", MatchResultReminderLogic.resultIdOf("abc"))
        val now = 1_000_000_000L
        val items = listOf(
            MatchResultReminderItem(id = "res_started", startTimeMs = now - 3_600_000L, triggerAtMs = now + 500L, expireAtMs = now + 3_600_000L),
            MatchResultReminderItem(id = "res_later", startTimeMs = now - 600_000L, triggerAtMs = now + 100L, expireAtMs = now + 3_600_000L),
            MatchResultReminderItem(id = "res_expired", triggerAtMs = now, expireAtMs = now),
            MatchResultReminderItem(id = "pre_normal", triggerAtMs = now + 50L, expireAtMs = now + 3_600_000L),
        )
        val active = MatchResultReminderLogic.activeResultReminders(items, now)
        assertEquals(listOf("res_later", "res_started"), active.map { it.id })
    }

    @Test
    fun initialTriggerBranches() {
        val start = 1_700_000_000_000L
        val win = MatchResultReminderLogic.RESULT_EXPIRE_WINDOW_MS
        assertEquals(8 * 3_600_000L, win)
        assertEquals(9_000_000L, MatchResultReminderLogic.durationMsOf(true))
        assertEquals(7_200_000L, MatchResultReminderLogic.durationMsOf(false))

        assertNull(MatchResultReminderLogic.initialTriggerAtMs(0L, start, true))
        assertNull(MatchResultReminderLogic.initialTriggerAtMs(start, start + win, true))

        val futureNow = start - 60_000L
        assertEquals(start + 9_000_000L, MatchResultReminderLogic.initialTriggerAtMs(start, futureNow, true))
        assertEquals(start + 7_200_000L, MatchResultReminderLogic.initialTriggerAtMs(start, futureNow, false))

        val afterExpectedEnd = start + 9_500_000L
        assertEquals(afterExpectedEnd + 10_000L, MatchResultReminderLogic.initialTriggerAtMs(start, afterExpectedEnd, true))

        val nearExpire = start + win - 5_000L
        assertEquals(start + win, MatchResultReminderLogic.initialTriggerAtMs(start, nearExpire, true))
    }

    @Test
    fun nextCheckRetryAndBoundary() {
        val now = 5_000_000L
        val exp = now + 3_600_000L
        assertEquals(now + 30 * 60_000L, MatchResultReminderLogic.nextCheckAtMs(now, exp))
        val nearExp = now + 5 * 60_000L
        assertEquals(nearExp, MatchResultReminderLogic.nextCheckAtMs(now, nearExp))
        assertNull(MatchResultReminderLogic.nextCheckAtMs(exp, exp))
        assertNull(MatchResultReminderLogic.nextCheckAtMs(exp + 1L, exp))
    }

    @Test
    fun buildContentFormats() {
        val c1 = MatchResultReminderLogic.buildContent(" 湖人 ", " 勇士 ", "NBA常规赛", 110, 108, listOf(28, 30, 25, 27), listOf(26, 28, 30, 24))
        assertEquals("湖人 110 - 108 勇士", c1.title)
        assertEquals("NBA常规赛", c1.subText)
        assertEquals("已完赛 · 点击查看技术统计", c1.contentText)
        assertEquals("湖人（主）：28 / 30 / 25 / 27\n勇士（客）：26 / 28 / 30 / 24", c1.bigText)
        assertEquals("点击查看技术统计与文字直播", c1.summaryText)

        val c2 = MatchResultReminderLogic.buildContent("", "", "", 0, 0, listOf(1, 2), listOf(1))
        assertEquals("比赛已结束", c2.title)
        assertEquals("完赛比分", c2.subText)
        assertEquals("比赛已结束，点击查看全场技术统计与文字直播", c2.bigText)

        val c3 = MatchResultReminderLogic.buildContent("A", "B", "英超", 1, 0, emptyList(), emptyList())
        assertEquals("比赛已结束，点击查看全场技术统计与文字直播", c3.bigText)
    }

    @Test
    fun jsonRoundTrip() {
        val list = listOf(
            MatchResultReminderItem(
                id = "res_m1",
                homeName = "甲",
                awayName = "乙",
                startTimeMs = 123456789L,
                triggerAtMs = 123500000L,
                expireAtMs = 124000000L,
                routeJson = "{\"a\":1}",
            ),
        )
        val encoded = MatchResultReminderLogic.encodeItems(list)
        assertEquals(list, MatchResultReminderLogic.decodeItems(encoded))
        assertEquals(emptyList<MatchResultReminderItem>(), MatchResultReminderLogic.decodeItems(""))
        assertEquals(emptyList<MatchResultReminderItem>(), MatchResultReminderLogic.decodeItems("not json"))
    }

    @Test
    fun settingsStoreFieldSyncedInThreePlaces() {
        val candidates = listOf(
            File("src/main/java/com/yiyu/app/data/SettingsStore.kt"),
            File("app/src/main/java/com/yiyu/app/data/SettingsStore.kt"),
        )
        val src = candidates.first { it.isFile }.readText(Charsets.UTF_8)
        assertTrue(src.contains("val matchResultRemindersJson: String = \"\""))
        assertTrue(src.contains("prefs.getString(\"matchResultRemindersJson\", \"\")"))
        assertTrue(src.contains(".putString(\"matchResultRemindersJson\", next.matchResultRemindersJson)"))
        assertTrue(src.contains("fun setMatchResultRemindersJson(value: String)"))
    }

    @Test
    fun threadDisplayRepliesSortFilterAndDedup() {
        val list = listOf(
            reply("p1", lights = 10, replyNum = 3),
            reply("p2", lights = 50, replyNum = 5),
            reply("p3", lights = 50, replyNum = 2),
            reply("p4", lights = 50, replyNum = 0),
            reply("p5", lights = 20, replyNum = 1, isStarter = true, author = "楼主"),
            reply("p6", lights = 99, replyNum = 6, author = "楼主"),
            reply("p7", lights = 80, replyNum = 7, author = "楼主", quotePid = "p1"),
            reply("p2", lights = 999, replyNum = 8),
        )
        val normal = ThreadReplySortLogic.displayReplies(list, false, "楼主", false)
        assertEquals(listOf("p1", "p2", "p3", "p4", "p5", "p6", "p7"), normal.map { it.pid })

        val hot = ThreadReplySortLogic.displayReplies(list, false, "楼主", true)
        assertEquals(listOf("p6", "p7", "p3", "p2", "p4", "p5", "p1"), hot.map { it.pid })

        val tiePid = ThreadReplySortLogic.displayReplies(
            listOf(reply("b", 50, 2), reply("a", 50, 2)),
            false,
            "",
            true,
        )
        assertEquals(listOf("a", "b"), tiePid.map { it.pid })

        val starterOnly = ThreadReplySortLogic.displayReplies(list, true, "楼主", false)
        assertEquals(listOf("p5", "p6"), starterOnly.map { it.pid })

        val starterHot = ThreadReplySortLogic.displayReplies(list, true, "楼主", true)
        assertEquals(listOf("p6", "p5"), starterHot.map { it.pid })
    }

    @Test
    fun threadSortLogicIsPureJvm() {
        val f = listOf(
            File("src/main/java/com/yiyu/app/data/ThreadReplySortLogic.kt"),
            File("app/src/main/java/com/yiyu/app/data/ThreadReplySortLogic.kt"),
        ).first { it.isFile }
        val src = f.readText(Charsets.UTF_8)
        assertFalse(src.contains("import android"))
        assertFalse(src.contains("import androidx"))
        val logicFile = listOf(
            File("src/main/java/com/yiyu/app/remind/MatchResultReminderLogic.kt"),
            File("app/src/main/java/com/yiyu/app/remind/MatchResultReminderLogic.kt"),
        ).first { it.isFile }.readText(Charsets.UTF_8)
        assertFalse(logicFile.contains("import android"))
        assertFalse(logicFile.contains("import androidx"))
    }
}
