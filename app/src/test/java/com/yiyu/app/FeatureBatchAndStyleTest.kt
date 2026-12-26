package com.yiyu.app

import com.yiyu.app.data.AppSettings
import com.yiyu.app.data.MatchFilterLogic
import com.yiyu.app.data.MatchItem
import com.yiyu.app.data.MatchStatus
import com.yiyu.app.data.MatchTeam
import com.yiyu.app.data.RecentEntry
import com.yiyu.app.data.SportKind
import com.yiyu.app.data.upsertRecent
import com.yiyu.app.ui.navigation.MatchDetailRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureBatchAndStyleTest {

    @Test
    fun normalizeWhitelistRules() {
        assertEquals("zone", com.yiyu.app.data.normalizeStartupTab("zone"))
        assertEquals("home", com.yiyu.app.data.normalizeStartupTab("bad"))
        assertEquals("home", com.yiyu.app.data.normalizeStartupTab(null))
        assertEquals("last", com.yiyu.app.data.normalizeStartupTab("last"))
        assertEquals("remember", com.yiyu.app.data.normalizeMatchDefaultSport("remember"))
        assertEquals("all", com.yiyu.app.data.normalizeMatchDefaultSport("hack"))
        assertEquals("all", com.yiyu.app.data.normalizeMatchDefaultSport(null))
        assertEquals(30, com.yiyu.app.data.normalizeLeadMinutes(30))
        assertEquals(15, com.yiyu.app.data.normalizeLeadMinutes(45))
        assertEquals(60, com.yiyu.app.data.normalizeLeadMinutes(60))

        val s = AppSettings()
        assertEquals("home", s.startupTab)
        assertEquals("home", s.lastMainTab)
        assertEquals("all", s.matchDefaultSport)
        assertEquals(15, s.remindLeadMinutes)
        assertTrue(s.autoApplyTeamFilter)
        assertFalse(s.autoNearestMatchDay)
        assertTrue(s.homeFavSchedule)
        assertFalse(s.remindPermGuideShown)
    }

    @Test
    fun startupPageAndDefaultSportResolvers() {
        assertEquals(com.yiyu.app.data.MatchSportFilter.BASKET, com.yiyu.app.data.resolveDefaultSport("remember", "basket"))
        assertEquals(com.yiyu.app.data.MatchSportFilter.ALL, com.yiyu.app.data.resolveDefaultSport("all", "basket"))
        assertEquals(com.yiyu.app.data.MatchSportFilter.FOOTBALL, com.yiyu.app.data.resolveDefaultSport("football", "basket"))
        assertEquals(2, com.yiyu.app.data.resolveStartupPageIndex("last", "data"))
        assertEquals(1, com.yiyu.app.data.resolveStartupPageIndex("match", "home"))
        assertEquals(4, com.yiyu.app.data.resolveStartupPageIndex("me", "match"))
        assertEquals(0, com.yiyu.app.data.resolveStartupPageIndex("bad", "bad"))
        assertEquals("football", com.yiyu.app.data.sportFilterToKey(com.yiyu.app.data.MatchSportFilter.FOOTBALL))
    }

    private fun recent(id: String, name: String = id) = RecentEntry(id = id, name = name, logoUrl = null)

    @Test
    fun recentUpsertDedupLimitAndJsonRoundTrip() {
        var list = listOf(recent("1"), recent("2"), recent("3"))
        list = upsertRecent(list, recent("2", "new2"))
        assertEquals(listOf("2", "1", "3"), list.map { it.id })
        assertEquals("new2", list[0].name)
        assertEquals(3, list.size)

        assertEquals(list, upsertRecent(list, recent("")))

        var many = emptyList<RecentEntry>()
        for (i in 1..10) many = upsertRecent(many, recent("k$i"), max = 8)
        assertEquals(8, many.size)
        assertEquals("k10", many.first().id)
        assertEquals("k3", many.last().id)

        val encoded = com.yiyu.app.data.encodeRecentEntries(listOf(RecentEntry("13", "湖人", "https://example.com/a.png")))
        val decoded = com.yiyu.app.data.decodeRecentEntries(encoded)
        assertEquals(1, decoded.size)
        assertEquals("湖人", decoded[0].name)
        assertEquals("https://example.com/a.png", decoded[0].logoUrl)
        assertTrue(com.yiyu.app.data.decodeRecentEntries("{broken json").isEmpty())
        assertTrue(com.yiyu.app.data.decodeRecentEntries("").isEmpty())
    }

    @Test
    fun autoNearestDayOnlyOnAutoInitialCheck() {
        assertEquals("2026-12-26", com.yiyu.app.data.autoNearestDayTarget(true, true, "2026-12-25", "2026-12-26"))
        assertNull(com.yiyu.app.data.autoNearestDayTarget(true, false, "2026-12-25", "2026-12-26"))
        assertNull(com.yiyu.app.data.autoNearestDayTarget(false, true, "2026-12-25", "2026-12-26"))
        assertNull(com.yiyu.app.data.autoNearestDayTarget(true, true, "2026-12-25", "2026-12-25"))
        assertNull(com.yiyu.app.data.autoNearestDayTarget(true, true, "2026-12-25", null))
    }

    private fun matchItem(id: String, home: String, away: String, startMs: Long, status: MatchStatus, homeScore: Int? = null, awayScore: Int? = null): MatchItem =
        MatchItem(
            matchId = id,
            businessType = "",
            sport = SportKind.BASKETBALL,
            status = status,
            statusDesc = "",
            startTimeMs = startMs,
            dayTime = "2026-12-26",
            leagueIntro = "NBA常规赛",
            leagueName = "NBA",
            home = MatchTeam(home, null, homeScore, ""),
            away = MatchTeam(away, null, awayScore, ""),
            winnerMemberId = null,
        )

    @Test
    fun favStripSelectionPriorityAndFallback() {
        val now = 1_000_000L
        val mA1 = matchItem("a1", "湖人", "勇士", now + 3_600_000, MatchStatus.NOT_STARTED)
        val mA2 = matchItem("a2", "湖人", "掘金", now + 7_200_000, MatchStatus.NOT_STARTED)
        val mAOld = matchItem("a0", "湖人", "凯尔特人", now - 5 * 3_600_000L, MatchStatus.FINISHED, 110, 100)
        val mB = matchItem("b1", "骑士", "热火", now + 1_800_000, MatchStatus.NOT_STARTED)
        val all = listOf(mA2, mB, mAOld, mA1)
        val keyA = MatchFilterLogic.teamFilterKey(MatchFilterLogic.teamFilterGroupOf(mA1), "湖人")

        val upcoming = com.yiyu.app.data.selectFavStripMatches(all, setOf(keyA), now, limit = 6)
        assertEquals(listOf("a1", "a2"), upcoming.map { it.matchId })

        val fallback = com.yiyu.app.data.selectFavStripMatches(all, setOf(keyA), now + 100 * 3_600_000L, limit = 6)
        assertTrue(fallback.isEmpty() || fallback.all { MatchFilterLogic.matchesTeamFilter(it, setOf(keyA)) })

        val withFinishedOnly = listOf(mAOld, mAOld.copy(matchId = "old2", startTimeMs = now - 2 * 3_600_000L), mAOld.copy(matchId = "old3", startTimeMs = now - 4 * 3_600_000L), mAOld.copy(matchId = "old4", startTimeMs = now - 6 * 3_600_000L))
        val fb2 = com.yiyu.app.data.selectFavStripMatches(withFinishedOnly, setOf(keyA), now, limit = 6)
        assertEquals(3, fb2.size)
        assertEquals(listOf("a0", "old3", "old2"), fb2.map { it.matchId })
        assertTrue(com.yiyu.app.data.selectFavStripMatches(all, emptySet(), now).isEmpty())
    }

    private fun sampleRoute() = MatchDetailRoute(
        matchId = "m123",
        homeName = "湖人",
        awayName = "勇士",
        homeLogo = "https://example.com/h.png",
        awayLogo = "https://example.com/a.png",
        homeScore = null,
        awayScore = null,
        memberHomeId = "",
        memberAwayId = "",
        winnerMemberId = null,
        status = "NOT_STARTED",
        statusDesc = "未开始",
        startTimeMs = 2_000_000L,
        leagueIntro = "NBA常规赛",
        leagueName = "NBA",
        sportKind = "BASKETBALL",
        liveStageText = null,
        eventId = "401900123",
        leaguePath = "basketball/nba",
        preModelHomePct = null,
        preModelAwayPct = null,
    )

    @Test
    fun reminderPureFunctionsAndJsonRoundTrip() {
        val now = 1_000_000L
        val start = now + 60 * 60_000L
        assertEquals(start - 15 * 60_000L, com.yiyu.app.remind.MatchReminderManager.triggerAtMs(start, 15, now))
        assertEquals(now, com.yiyu.app.remind.MatchReminderManager.triggerAtMs(now + 5 * 60_000L, 15, now))
        assertNull(com.yiyu.app.remind.MatchReminderManager.triggerAtMs(now, 15, now))
        assertNull(com.yiyu.app.remind.MatchReminderManager.triggerAtMs(now - 1, 15, now))
        assertTrue(com.yiyu.app.remind.MatchReminderManager.isImmediateTrigger(now + 5 * 60_000L, 15, now))
        assertFalse(com.yiyu.app.remind.MatchReminderManager.isImmediateTrigger(now + 30 * 60_000L, 15, now))

        val r1 = com.yiyu.app.remind.MatchReminderItem("b", startTimeMs = start + 10_000L, leadMinutes = 15)
        val r2 = com.yiyu.app.remind.MatchReminderItem("a", startTimeMs = start, leadMinutes = 30)
        val expired = com.yiyu.app.remind.MatchReminderItem("old", startTimeMs = now - 1L, leadMinutes = 15)
        val active = com.yiyu.app.remind.MatchReminderManager.activeReminders(listOf(r1, expired, r2), now)
        assertEquals(listOf("a", "b"), active.map { it.id })

        val route = sampleRoute()
        assertEquals("401900123", com.yiyu.app.remind.MatchReminderManager.reminderIdOf(route))
        assertEquals("2000000_湖人", com.yiyu.app.remind.MatchReminderManager.reminderIdOf(route.copy(eventId = null)))

        val encoded = com.yiyu.app.remind.MatchReminderManager.encodeReminders(listOf(r2, r1))
        val decoded = com.yiyu.app.remind.MatchReminderManager.decodeReminders(encoded)
        assertEquals(listOf(r2, r1), decoded)
        assertTrue(com.yiyu.app.remind.MatchReminderManager.decodeReminders("not json").isEmpty())

        val routeJson = com.yiyu.app.remind.MatchReminderManager.encodeRoute(route)
        val routeBack = com.yiyu.app.remind.MatchReminderManager.decodeRoute(routeJson)
        assertNotNull(routeBack)
        assertEquals(route, routeBack)
        assertNull(com.yiyu.app.remind.MatchReminderManager.decodeRoute("{bad"))
    }

    @Test
    fun privacyCopyContainsLocalReminderSectionWithoutForbiddenWords() {
        val p = com.yiyu.app.ui.legal.LegalCopy.PRIVACY_TEXT
        assertTrue("虎扑" in p)
        assertTrue("Cookie" in p)
        assertTrue("统计" in p)
        assertTrue(p.contains("本地功能与权限说明："))
        assertTrue(p.contains("通知权限："))
        assertTrue(p.contains("本地偏好与记录："))
        assertTrue(p.length > 120)
        for (bad in listOf("赔率", "Moneyline", "去水", "投注建议")) {
            assertFalse("forbidden word $bad" , bad in p)
        }
    }
}
