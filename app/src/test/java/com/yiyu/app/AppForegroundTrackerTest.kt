package com.yiyu.app

import com.yiyu.app.remind.LiveIslandLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Instant

class AppForegroundTrackerTest {

    @Test
    fun singleActivityStartStopTracksForeground() {
        try {
            AppForegroundTracker.resetForTest()
            assertFalse(AppForegroundTracker.isForeground)
            AppForegroundTracker.onActivityStarted()
            assertTrue(AppForegroundTracker.isForeground)
            AppForegroundTracker.onActivityStopped()
            assertFalse(AppForegroundTracker.isForeground)
        } finally {
            AppForegroundTracker.resetForTest()
        }
    }

    @Test
    fun multiActivityOverlapKeepsForegroundUntilAllStopped() {
        try {
            AppForegroundTracker.resetForTest()
            AppForegroundTracker.onActivityStarted()
            AppForegroundTracker.onActivityStarted()
            assertTrue(AppForegroundTracker.isForeground)
            AppForegroundTracker.onActivityStopped()
            assertTrue(AppForegroundTracker.isForeground)
            AppForegroundTracker.onActivityStopped()
            assertFalse(AppForegroundTracker.isForeground)
        } finally {
            AppForegroundTracker.resetForTest()
        }
    }

    @Test
    fun extraStopsNeverUnderflowCounter() {
        try {
            AppForegroundTracker.resetForTest()
            repeat(5) { AppForegroundTracker.onActivityStopped() }
            assertFalse(AppForegroundTracker.isForeground)
            AppForegroundTracker.onActivityStarted()
            assertTrue(AppForegroundTracker.isForeground)
            AppForegroundTracker.onActivityStopped()
            assertFalse(AppForegroundTracker.isForeground)
        } finally {
            AppForegroundTracker.resetForTest()
        }
    }

    @Test
    fun reminderContentHasNoClickInstructionsOrDuplicateTime() {
        val nowMs = Instant.parse("2026-12-25T21:45:00Z").toEpochMilli()
        val startMs = Instant.parse("2026-12-25T22:00:00Z").toEpochMilli()
        val c = LiveIslandLogic.buildReminderCardContent("湖人", "76人", "NBA常规赛", startMs, nowMs)
        assertFalse(c.contentText.contains("点击查看"))
        assertFalse(c.bigText.contains("点击查看"))
        assertEquals(1, c.contentText.split("06:00").size - 1)
        assertEquals("今天 06:00 开赛", c.contentText)
        assertEquals("开赛时间：今天 06:00（北京时间）\n开赛后 15 分钟自动收起", c.bigText)

        val noTime = LiveIslandLogic.buildReminderCardContent("湖人", "76人", "NBA常规赛", 0L, nowMs)
        assertEquals("开赛时间待定", noTime.contentText)
        assertEquals("比赛时间待定\n开赛后 15 分钟自动收起", noTime.bigText)
        assertFalse(noTime.contentText.contains("点击查看"))
        assertEquals("开赛", noTime.chipText)
    }

    private fun readSource(relModulePath: String, relRepoPath: String): String {
        val candidates = listOf(
            File(relModulePath),
            File("app/$relModulePath"),
            File("../app/$relModulePath"),
            File(relRepoPath),
        )
        val f = candidates.firstOrNull { it.isFile }
        assertNotNull("source not found: $relModulePath", f)
        return f!!.readText(Charsets.UTF_8)
    }

    @Test
    fun receiverAndAppWiringMatchesForegroundToastAndSingleActionSpec() {
        val receiver = readSource(
            "src/main/java/com/yiyu/app/remind/MatchReminderReceiver.kt",
            "app/src/main/java/com/yiyu/app/remind/MatchReminderReceiver.kt",
        )
        assertFalse("重复「进入比赛」Action 必须移除", receiver.contains("进入比赛"))
        assertEquals(2, receiver.split(".addAction(0, \"关闭提醒\", dismissPi)").size - 1)
        assertEquals(2, receiver.split(".setContentIntent(contentIntent)").size - 1)
        assertEquals("nm.notify 只能出现在后台分支中", 1, receiver.split("nm.notify(notifyId, notif)").size - 1)

        val fgIdx = receiver.indexOf("if (AppForegroundTracker.isForeground)")
        val notifyIdx = receiver.indexOf("nm.notify(notifyId, notif)")
        val fgEndIdx = receiver.indexOf("} else {", fgIdx)
        assertTrue(fgIdx > 0 && fgEndIdx > fgIdx && notifyIdx > fgEndIdx)
        val fgBranch = receiver.substring(fgIdx, fgEndIdx)
        assertTrue(fgBranch.contains("LiquidToastBus.show("))
        assertFalse(fgBranch.contains("nm.notify"))
        assertFalse(fgBranch.contains("goAsync()"))
        assertTrue(fgBranch.contains("removeStored"))

        for (kept in listOf(
            "setRequestPromotedOngoing(true)",
            "setShortCriticalText(content.chipText)",
            ".setTimeoutAfter(timeoutMs)",
            ".setShowWhen(false)",
            ".setAutoCancel(true)",
            ".setOnlyAlertOnce(true)",
            ".setOngoing(false)",
            "loadCompositeBadge",
            "Notification.BigTextStyle()",
            "NotificationCompat.BigTextStyle()",
            "removeStored",
        )) {
            assertTrue("expected retained notification feature: $kept", receiver.contains(kept))
        }

        val legacyGuardIdx = receiver.indexOf("if (intent?.action == \"com.yiyu.app.action.UPDATE_LIVE_REMIND\")")
        val dismissGuardIdx = receiver.indexOf("if (intent?.action == MatchReminderManager.ACTION_DISMISS_LIVE_REMIND)")
        val goAsyncIdx = receiver.indexOf("goAsync()")
        assertTrue(legacyGuardIdx in 0 until goAsyncIdx)
        assertTrue(dismissGuardIdx in 0 until goAsyncIdx)

        val appClass = readSource(
            "src/main/java/com/yiyu/app/HuJrsApp.kt",
            "app/src/main/java/com/yiyu/app/HuJrsApp.kt",
        )
        assertTrue(appClass.contains("registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks"))
        assertTrue(appClass.contains("onActivityStarted(activity: Activity) = AppForegroundTracker.onActivityStarted()"))
        assertTrue(appClass.contains("onActivityStopped(activity: Activity) = AppForegroundTracker.onActivityStopped()"))

        val logic = readSource(
            "src/main/java/com/yiyu/app/remind/LiveIslandLogic.kt",
            "app/src/main/java/com/yiyu/app/remind/LiveIslandLogic.kt",
        )
        assertFalse(logic.contains("java.time"))
        assertFalse(logic.contains("点击查看"))

        val gradleKts = readSource("build.gradle.kts", "app/build.gradle.kts")
        assertFalse("不应引入 lifecycle-process", gradleKts.contains("lifecycle-process"))
        val tomlCandidates = listOf(File("../gradle/libs.versions.toml"), File("gradle/libs.versions.toml"))
        val tomlFile = tomlCandidates.firstOrNull { it.isFile }
        if (tomlFile != null) {
            assertFalse(tomlFile.readText(Charsets.UTF_8).contains("lifecycle-process"))
        }
    }
}
