package com.yiyu.app

import com.yiyu.app.data.EspnEvent
import com.yiyu.app.remind.MatchResultReminderItem
import com.yiyu.app.remind.MatchResultReminderLogic
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ResultReminderReliabilityTest {

    private fun readSource(relPath: String): String {
        val candidates = listOf(File(relPath), File("app/$relPath"))
        return candidates.first { it.isFile }.readText(Charsets.UTF_8)
    }

    private fun utcMs(text: String): Long =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.parse(text)!!.time

    private fun event(
        eventId: String,
        startTimeMs: Long,
        homeKey: String?,
        awayKey: String?,
        homeScore: Int?,
        awayScore: Int?,
        homeLines: List<Int>,
        awayLines: List<Int>,
        statusName: String,
        statusState: String,
    ) = EspnEvent(
        eventId = eventId,
        startTimeMs = startTimeMs,
        leaguePath = "basketball/nba",
        homeName = homeKey.orEmpty(),
        awayName = awayKey.orEmpty(),
        homeKey = homeKey,
        awayKey = awayKey,
        homeScore = homeScore,
        awayScore = awayScore,
        homeLinescores = homeLines,
        awayLinescores = awayLines,
        statusName = statusName,
        statusState = statusState,
    )

    @Test
    fun twoHourFirstCheckAndFiveMinuteRetry() {
        val start = 1_800_000_000_000L
        assertEquals(7_200_000L, MatchResultReminderLogic.durationMsOf(true))
        assertEquals(7_200_000L, MatchResultReminderLogic.durationMsOf(false))
        assertEquals(8 * 3_600_000L, MatchResultReminderLogic.RESULT_EXPIRE_WINDOW_MS)
        assertEquals(start + 7_200_000L, MatchResultReminderLogic.initialTriggerAtMs(start, start - 60_000L, true))

        val now = start + 7_300_000L
        val exp = start + 8 * 3_600_000L
        assertEquals(now + 5 * 60_000L, MatchResultReminderLogic.nextCheckAtMs(now, exp))
    }

    @Test
    fun startupTriggerPullsOverdueForwardAndKeepsNormalFuture() {
        val start = 1_800_000_000_000L
        val now = start + 3 * 3_600_000L + 16 * 60_000L
        val overdueItem = MatchResultReminderItem(
            id = "res_1",
            startTimeMs = start,
            triggerAtMs = now + 30 * 60_000L,
            expireAtMs = start + 8 * 3_600_000L,
        )
        assertEquals(now + 20_000L, MatchResultReminderLogic.startupTriggerAtMs(overdueItem, now, 0))
        assertEquals(now + 40_000L, MatchResultReminderLogic.startupTriggerAtMs(overdueItem, now, 2))

        val missedAlarmItem = overdueItem.copy(triggerAtMs = now - 1_000L)
        assertEquals(now + 20_000L, MatchResultReminderLogic.startupTriggerAtMs(missedAlarmItem, now, 0))

        val normalFuture = MatchResultReminderItem(
            id = "res_2",
            startTimeMs = now + 30 * 60_000L,
            triggerAtMs = now + 10 * 60_000L,
            expireAtMs = now + 30 * 60_000L + 8 * 3_600_000L,
        )
        assertEquals(normalFuture.triggerAtMs, MatchResultReminderLogic.startupTriggerAtMs(normalFuture, now, 0))

        assertNull(MatchResultReminderLogic.startupTriggerAtMs(overdueItem.copy(expireAtMs = now), now, 0))
        assertNull(MatchResultReminderLogic.startupTriggerAtMs(overdueItem.copy(expireAtMs = now - 1L), now, 0))
    }

    @Test
    fun etDateKeyUsesEasternDayBoundary() {
        val estEarlyMorning = utcMs("2026-12-30T05:30:00")
        assertEquals("20261230", MatchResultReminderLogic.etDateKeyOf(estEarlyMorning, 0))
        assertEquals("20261229", MatchResultReminderLogic.etDateKeyOf(estEarlyMorning, -1))
        assertEquals("20261231", MatchResultReminderLogic.etDateKeyOf(estEarlyMorning, 1))

        val utcNextDayButEstPrevDay = utcMs("2026-12-30T04:30:00")
        assertEquals("20261229", MatchResultReminderLogic.etDateKeyOf(utcNextDayButEstPrevDay, 0))
        assertEquals("20261228", MatchResultReminderLogic.etDateKeyOf(utcNextDayButEstPrevDay, -1))
    }

    @Test
    fun findFinishedNbaScoreMatchingAndOrientation() {
        val start = utcMs("2026-12-30T00:00:00")
        val inProgress = event(
            eventId = "4011",
            startTimeMs = start,
            homeKey = "nba:BOS",
            awayKey = "nba:MIA",
            homeScore = 60,
            awayScore = 58,
            homeLines = listOf(30, 30),
            awayLines = listOf(28, 30),
            statusName = "STATUS_END_PERIOD",
            statusState = "in",
        )
        val finished = event(
            eventId = "4012",
            startTimeMs = start,
            homeKey = "nba:LAL",
            awayKey = "nba:PHI",
            homeScore = 110,
            awayScore = 108,
            homeLines = listOf(28, 30, 25, 27),
            awayLines = listOf(26, 28, 30, 24),
            statusName = "STATUS_FINAL",
            statusState = "post",
        )

        assertNull(MatchResultReminderLogic.findFinishedNbaScore(listOf(inProgress), "4011", start, "凯尔特人", "热火"))
        assertNull(MatchResultReminderLogic.findFinishedNbaScore(listOf(inProgress), "4011", start, "湖人", "76人"))

        val byId = MatchResultReminderLogic.findFinishedNbaScore(listOf(inProgress, finished), "4012", start, "湖人", "76人")
        assertEquals(110, byId?.home)
        assertEquals(108, byId?.away)
        assertEquals(listOf(28, 30, 25, 27), byId?.homeLines)
        assertEquals(listOf(26, 28, 30, 24), byId?.awayLines)

        val byTeams = MatchResultReminderLogic.findFinishedNbaScore(listOf(inProgress, finished), null, start, "湖人", "76人")
        assertEquals(110, byTeams?.home)
        assertEquals(108, byTeams?.away)
        assertEquals(listOf(28, 30, 25, 27), byTeams?.homeLines)
        assertEquals(listOf(26, 28, 30, 24), byTeams?.awayLines)

        val swapped = MatchResultReminderLogic.findFinishedNbaScore(listOf(finished), null, start, "76人", "湖人")
        assertEquals(108, swapped?.home)
        assertEquals(110, swapped?.away)
        assertEquals(listOf(26, 28, 30, 24), swapped?.homeLines)
        assertEquals(listOf(28, 30, 25, 27), swapped?.awayLines)

        assertNull(MatchResultReminderLogic.findFinishedNbaScore(listOf(finished), null, start + 4 * 3_600_000L, "湖人", "76人"))
    }

    @Test
    fun sourceGuardsForReminderAndScoreboardDecoupling() {
        val logicSrc = readSource("src/main/java/com/yiyu/app/remind/MatchResultReminderLogic.kt")
        assertFalse(logicSrc.contains("import android"))
        assertFalse(logicSrc.contains("import androidx"))
        assertFalse(logicSrc.contains("java.time"))

        val managerSrc = readSource("src/main/java/com/yiyu/app/remind/MatchResultReminderManager.kt")
        assertTrue(managerSrc.contains("setAndAllowWhileIdle"))
        assertFalse(managerSrc.contains("setWindow"))

        val receiverSrc = readSource("src/main/java/com/yiyu/app/remind/MatchReminderReceiver.kt")
        val resultStart = receiverSrc.indexOf("private fun handleResultAlarm")
        val resultEnd = receiverSrc.indexOf("private suspend fun queryResultReminderScore", resultStart)
        assertTrue(resultStart >= 0 && resultEnd > resultStart)
        val resultBlock = receiverSrc.substring(resultStart, resultEnd)
        assertTrue(resultBlock.trimStart().startsWith("private fun handleResultAlarm(context: Context, intent: Intent) {\n        val pendingResult = goAsync()"))
        assertFalse(resultBlock.contains("if (AppForegroundTracker.isForeground"))
        assertTrue(resultBlock.contains(".setContentIntent(tapIntent)"))
        assertTrue(resultBlock.contains("rescheduleResultNextIfStillStored"))
        assertTrue(resultBlock.contains("withTimeoutOrNull(14_000L)"))
        assertFalse(receiverSrc.contains("进入比赛"))
        assertEquals(2, receiverSrc.split(".addAction(0, \"关闭提醒\", dismissPi)").size - 1)
        assertEquals(2, receiverSrc.split(".setContentIntent(contentIntent)").size - 1)
        assertEquals(1, receiverSrc.split("nm.notify(notifyId, notif)").size - 1)

        val repoSrc = readSource("src/main/java/com/yiyu/app/data/AppRepository.kt")
        val checkStart = repoSrc.indexOf("suspend fun loadNbaScoreboardEventsForResultCheck")
        val checkEnd = repoSrc.indexOf("fun translateTradeText", checkStart)
        assertTrue(checkStart >= 0 && checkEnd > checkStart)
        val checkBlock = repoSrc.substring(checkStart, checkEnd)
        assertTrue(checkBlock.contains("site.web.api.espn.com"))
        assertFalse(checkBlock.contains("site.api.espn.com"))

        val detailSrc = readSource("src/main/java/com/yiyu/app/ui/screens/MatchDetailScreen.kt")
        val sbItemStart = detailSrc.indexOf("item(key = \"scoreboard\"")
        val sbItemEnd = detailSrc.indexOf("item(key = \"seg_control\"", sbItemStart)
        assertTrue(sbItemStart >= 0 && sbItemEnd > sbItemStart)
        assertFalse(detailSrc.substring(sbItemStart, sbItemEnd).contains("point = curPoint"))

        val cardStart = detailSrc.indexOf("private fun ScoreboardCard(")
        val cardColors = detailSrc.indexOf("val colors = LiquidTheme.colors", cardStart)
        assertTrue(cardStart >= 0 && cardColors > cardStart)
        val sigBlock = detailSrc.substring(cardStart, cardColors)
        assertFalse(sigBlock.contains("point:"))
        assertFalse(sigBlock.contains("isPointGameEnd"))
        assertFalse(sigBlock.contains("isLastPoint"))

        val cardEnd = detailSrc.indexOf("@Composable", cardColors)
        val cardBody = detailSrc.substring(cardStart, cardEnd)
        assertFalse(cardBody.contains("effectivePoint"))
        assertTrue(cardBody.contains("liveHomeScore"))

        val sheetSrc = readSource("src/main/java/com/yiyu/app/ui/components/MatchReminderSheets.kt")
        assertTrue(sheetSrc.contains("预计开赛后约 2 小时起检查"))
        assertTrue(sheetSrc.contains("每 5 分钟自动复查"))

        val usageSrc = readSource("src/main/java/com/yiyu/app/ui/screens/UsagePrefsScreens.kt")
        assertTrue(usageSrc.contains("起检查"))
        assertTrue(usageSrc.contains("每 5 分钟复查一次"))
        assertFalse(usageSrc.contains("每 30 分钟"))

        val forbidden = listOf("评分", "打分", "赔率", "盘口", "Moneyline", "recycle(")
        listOf(logicSrc, managerSrc, receiverSrc, detailSrc, sheetSrc, checkBlock).forEach { text ->
            forbidden.forEach { word -> assertFalse("forbidden token found: $word", text.contains(word)) }
        }
    }
}
