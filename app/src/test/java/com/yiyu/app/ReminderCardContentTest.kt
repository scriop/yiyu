package com.yiyu.app

import com.yiyu.app.remind.LiveIslandLogic
import com.yiyu.app.remind.MatchReminderManager
import com.yiyu.app.remind.NotificationBadgeBitmap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import kotlin.math.hypot

class ReminderCardContentTest {

    @Test
    fun sameDayContentExactFieldsAndSingleTimeOccurrence() {
        val nowMs = Instant.parse("2026-12-25T21:45:00Z").toEpochMilli()
        val startMs = Instant.parse("2026-12-25T22:00:00Z").toEpochMilli()
        val c = LiveIslandLogic.buildReminderCardContent("湖人", "76人", "NBA常规赛", startMs, nowMs)

        assertEquals("湖人 vs 76人", c.title)
        assertEquals("NBA常规赛", c.subText)
        assertEquals("今天 06:00 开赛", c.contentText)
        assertEquals("开赛时间：今天 06:00（北京时间）\n开赛后 15 分钟自动收起", c.bigText)
        assertEquals("本机定时提醒 · 到点自动触发", c.summaryText)
        assertEquals("06:00", c.chipText)
        assertTrue(c.chipText.length < 7)
        assertFalse(c.contentText.contains("05:45"))
        assertEquals(1, c.contentText.split("06:00").size - 1)

        assertEquals("401909099".hashCode(), MatchReminderManager.liveNotifyId("401909099"))
    }

    @Test
    fun dayBoundaryTomorrowFutureDateAndCrossMidnight() {
        val tomorrowStart = Instant.parse("2026-12-25T22:00:00Z").toEpochMilli()
        val prevDayNow = Instant.parse("2026-12-24T21:45:00Z").toEpochMilli()
        val cTomorrow = LiveIslandLogic.buildReminderCardContent("湖人", "76人", "NBA常规赛", tomorrowStart, prevDayNow)
        assertEquals("明天 06:00 开赛", cTomorrow.contentText)
        assertEquals("开赛时间：明天 06:00（北京时间）\n开赛后 15 分钟自动收起", cTomorrow.bigText)

        val dayAfterPlus2 = Instant.parse("2026-12-27T22:00:00Z").toEpochMilli()
        val nowDec25 = Instant.parse("2026-12-24T21:45:00Z").toEpochMilli()
        val cFar = LiveIslandLogic.buildReminderCardContent("湖人", "76人", "NBA常规赛", dayAfterPlus2, nowDec25)
        assertEquals("12月28日 06:00 开赛", cFar.contentText)
        assertEquals("开赛时间：12月28日 06:00（北京时间）\n开赛后 15 分钟自动收起", cFar.bigText)

        val crossZeroNow = Instant.parse("2026-12-25T15:50:00Z").toEpochMilli()
        val crossZeroStart = Instant.parse("2026-12-25T16:10:00Z").toEpochMilli()
        val cCross = LiveIslandLogic.buildReminderCardContent("湖人", "76人", "NBA常规赛", crossZeroStart, crossZeroNow)
        assertEquals("明天 00:10 开赛", cCross.contentText)
        assertEquals("00:10", cCross.chipText)
        assertEquals("开赛时间：明天 00:10（北京时间）\n开赛后 15 分钟自动收起", cCross.bigText)

        val sameEarlyNow = Instant.parse("2026-12-25T16:05:00Z").toEpochMilli()
        val cSameEarly = LiveIslandLogic.buildReminderCardContent("湖人", "76人", "NBA常规赛", crossZeroStart, sameEarlyNow)
        assertEquals("今天 00:10 开赛", cSameEarly.contentText)
    }

    @Test
    fun fallbackLabelsAndTeamNameBoundaries() {
        val nowMs = Instant.parse("2026-12-25T21:45:00Z").toEpochMilli()
        val startMs = Instant.parse("2026-12-25T22:00:00Z").toEpochMilli()

        val blankLeague = LiveIslandLogic.buildReminderCardContent("湖人", "76人", "   ", startMs, nowMs)
        assertEquals("开赛提醒", blankLeague.subText)

        val noTime = LiveIslandLogic.buildReminderCardContent("湖人", "76人", "NBA常规赛", 0L, nowMs)
        assertEquals("比赛时间待定\n开赛后 15 分钟自动收起", noTime.bigText)
        assertEquals("开赛", noTime.chipText)
        assertEquals("开赛时间待定", noTime.contentText)
        assertTrue(noTime.contentText.contains("待定"))

        val bothEmpty = LiveIslandLogic.buildReminderCardContent("", "  ", "NBA常规赛", startMs, nowMs)
        assertEquals("比赛开赛提醒", bothEmpty.title)
        assertEquals("湖人", LiveIslandLogic.buildReminderCardContent(" 湖人 ", "", "NBA常规赛", startMs, nowMs).title)
        assertEquals("76人", LiveIslandLogic.buildReminderCardContent("", " 76人 ", "NBA常规赛", startMs, nowMs).title)
    }

    @Test
    fun badgeGeometryAndUrlRules() {
        assertEquals(192, NotificationBadgeBitmap.CANVAS)
        assertEquals(44f, NotificationBadgeBitmap.BADGE_R, 0.001f)
        val expectedDist = hypot(130.0 - 62.0, 130.0 - 62.0).toFloat()
        assertEquals(expectedDist, NotificationBadgeBitmap.centerDistance(), 0.001f)
        assertTrue(expectedDist >= 2f * NotificationBadgeBitmap.BADGE_R)
        assertTrue(NotificationBadgeBitmap.badgesDoNotOverlap())
        val expectedOuter = hypot(34.0, 34.0).toFloat() + NotificationBadgeBitmap.BADGE_R
        assertEquals(expectedOuter, NotificationBadgeBitmap.maxOuterRadiusFromCenter(), 0.001f)
        assertTrue(expectedOuter <= NotificationBadgeBitmap.CANVAS / 2f)
        assertTrue(NotificationBadgeBitmap.allInsideInscribedCircle())
        assertTrue(NotificationBadgeBitmap.singleBadgeInsideSafeCircle())

        val fitSquare = NotificationBadgeBitmap.logoFitRect(62f, 62f, 38f, 100, 100)
        assertEquals(62f - 38f, fitSquare[0], 0.01f)
        assertEquals(62f + 38f, fitSquare[2], 0.01f)
        assertEquals(76f, fitSquare[2] - fitSquare[0], 0.01f)
        assertEquals(fitSquare[2] - fitSquare[0], fitSquare[3] - fitSquare[1], 0.01f)

        val fitWide = NotificationBadgeBitmap.logoFitRect(96f, 96f, 68f, 200, 100)
        assertEquals(2f * 68f, fitWide[2] - fitWide[0], 0.01f)
        assertEquals(fitWide[2] - fitWide[0] / 1f, 2f * 68f, 0.01f)
        assertEquals(68f, fitWide[3] - fitWide[1], 0.01f)

        assertEquals("https://a.espncdn.com/i/teamlogos/nba/500/lal.png", NotificationBadgeBitmap.normalizeLogoUrl("http://a.espncdn.com/i/teamlogos/nba/500/lal.png"))
        assertEquals("https://a.espncdn.com/x.png", NotificationBadgeBitmap.normalizeLogoUrl("https://a.espncdn.com/x.png"))
        assertNull(NotificationBadgeBitmap.normalizeLogoUrl(null))
        assertNull(NotificationBadgeBitmap.normalizeLogoUrl("ftp://bad"))
        assertNull(NotificationBadgeBitmap.normalizeLogoUrl(""))
    }
}
