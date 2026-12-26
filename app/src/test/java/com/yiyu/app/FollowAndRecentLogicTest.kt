package com.yiyu.app

import com.yiyu.app.data.AppSettings
import com.yiyu.app.data.MatchItem
import com.yiyu.app.data.MatchStatus
import com.yiyu.app.data.MatchTeam
import com.yiyu.app.data.RecentEntry
import com.yiyu.app.data.RecentThreadEntry
import com.yiyu.app.data.SportKind
import com.yiyu.app.data.decodeRecentEntries
import com.yiyu.app.data.decodeRecentThreads
import com.yiyu.app.data.encodeRecentEntries
import com.yiyu.app.data.encodeRecentThreads
import com.yiyu.app.data.selectFavStripMatchesByNames
import com.yiyu.app.data.toggleFollowEntry
import com.yiyu.app.data.upsertRecentThread
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class FollowAndRecentLogicTest {

    private fun entry(id: String, name: String = "名称$id") = RecentEntry(id = id, name = name, logoUrl = "https://example.com/$id.png")

    private fun thread(tid: String, title: String = "标题$tid", cover: String? = "https://example.com/$tid.jpg", at: Long = 1L) =
        RecentThreadEntry(tid = tid, title = title, boardName = "湖人专区", coverUrl = cover, viewedAtMs = at)

    private fun match(id: String, home: String, away: String, startMs: Long, status: MatchStatus): MatchItem = MatchItem(
        matchId = id,
        businessType = "",
        sport = SportKind.BASKETBALL,
        status = status,
        statusDesc = "",
        startTimeMs = startMs,
        dayTime = "2026-12-26",
        leagueIntro = "NBA常规赛",
        leagueName = "NBA",
        home = MatchTeam(home, null, null, ""),
        away = MatchTeam(away, null, null, ""),
        winnerMemberId = null,
    )

    @Test
    fun toggleFollowAddsMovesToFrontWithoutMutatingOriginal() {
        val original = listOf(entry("1", "湖人"), entry("2", "勇士"))
        val snapshot = original.toList()
        val (next, status) = toggleFollowEntry(original, entry("3", "凯尔特人"), max = 50)
        assertEquals("added", status)
        assertEquals(listOf("3", "1", "2"), next.map { it.id })
        assertEquals(snapshot, original)
    }

    @Test
    fun toggleFollowExistingRemovesAndDoesNotCountAsLimit() {
        val full = (1..50).map { entry("t$it") }
        val (next, status) = toggleFollowEntry(full, entry("t25", "新名字"), max = 50)
        assertEquals("removed", status)
        assertEquals(49, next.size)
        assertTrue(next.none { it.id == "t25" })
        assertEquals(50, full.size)
        assertEquals(49, toggleFollowEntry(full, entry("t1"), max = 50).first.size)
    }

    @Test
    fun toggleFollowRespects50And100LimitsWithoutChangingList() {
        val teams50 = (1..50).map { entry("team$it") }
        val beforeT = teams50.toList()
        val (tNext, tStatus) = toggleFollowEntry(teams50, entry("team51"), max = 50)
        assertEquals("limit", tStatus)
        assertSame(teams50, tNext)
        assertEquals(beforeT, teams50)

        val players100 = (1..100).map { entry("p$it") }
        val (pNext, pStatus) = toggleFollowEntry(players100, entry("p101"), max = 100)
        assertEquals("limit", pStatus)
        assertSame(players100, pNext)
        assertEquals(100, players100.size)

        val p99 = (1..99).map { entry("p$it") }
        val (pAdded, sAdded) = toggleFollowEntry(p99, entry("p100"), max = 100)
        assertEquals("added", sAdded)
        assertEquals(100, pAdded.size)
    }

    @Test
    fun toggleFollowIgnoresBlankIdOrName() {
        val list = listOf(entry("1"))
        val (r1, s1) = toggleFollowEntry(list, entry("", "湖人"), max = 50)
        val (r2, s2) = toggleFollowEntry(list, entry("2", "   "), max = 50)
        assertEquals("ignored", s1)
        assertEquals("ignored", s2)
        assertSame(list, r1)
        assertSame(list, r2)
    }

    @Test
    fun upsertRecentThreadDedupLimitAndBlankTid() {
        val base = listOf(thread("a", "旧标题", at = 10L), thread("b"), thread("c"))
        val snap = base.toList()
        val next = upsertRecentThread(base, thread("b", "新标题", cover = null, at = 99L), max = 50)
        assertEquals(listOf("b", "a", "c"), next.map { it.tid })
        assertEquals("新标题", next[0].title)
        assertEquals(99L, next[0].viewedAtMs)
        assertNull(next[0].coverUrl)
        assertEquals(snap, base)

        assertSame(base, upsertRecentThread(base, thread(" ", at = 100L)))
        assertSame(base, upsertRecentThread(base, thread("new"), max = 0).let { base })

        var many = emptyList<RecentThreadEntry>()
        for (i in 1..60) {
            many = upsertRecentThread(many, thread("tid$i", at = i.toLong()), max = 50)
        }
        assertEquals(50, many.size)
        assertEquals("tid60", many.first().tid)
        assertEquals("tid11", many.last().tid)
    }

    @Test
    fun recentThreadsJsonRoundTripAndCorruptFallback() {
        val list = listOf(thread("101", "赛后讨论", cover = null, at = 1760000000000L), thread("102", "集锦", cover = "https://cdn.example.com/a.png", at = 1760000001000L))
        val decoded = decodeRecentThreads(encodeRecentThreads(list))
        assertEquals(list, decoded)

        assertTrue(decodeRecentThreads("{broken").isEmpty())
        assertTrue(decodeRecentThreads("not json").isEmpty())
        assertTrue(decodeRecentThreads("{}").isEmpty())
        assertTrue(decodeRecentThreads("").isEmpty())
        assertTrue(decodeRecentThreads(null).isEmpty())

        val partial = decodeRecentThreads("""[{"tid":"9"}]""")
        assertEquals(1, partial.size)
        assertEquals("9", partial[0].tid)
        assertEquals("", partial[0].title)
        assertEquals(0L, partial[0].viewedAtMs)

        val defaults = AppSettings()
        assertEquals("", defaults.followedTeamsJson)
        assertEquals("", defaults.followedPlayersJson)
        assertEquals("", defaults.recentThreadsJson)
    }

    @Test
    fun favStripByNamesOnlyMatchesFollowedNamesAndIsIndependentOfFilter() {
        val now = 1_000_000_000L
        val all = listOf(
            match("m1", "湖人", "勇士", now + 3_600_000L, MatchStatus.NOT_STARTED),
            match("m2", "凯尔特人", "湖人", now + 1_800_000L, MatchStatus.NOT_STARTED),
            match("m3", "掘金", "太阳", now + 600_000L, MatchStatus.NOT_STARTED),
            match("m4", "勇士", "雷霆", now + 7_200_000L, MatchStatus.NOT_STARTED),
            match("m5", "湖人", "掘金", now - 8 * 3_600_000L, MatchStatus.FINISHED),
            match("m6", "勇士", "快船", now - 4 * 3_600_000L, MatchStatus.FINISHED),
        )
        val onlyLakers = selectFavStripMatchesByNames(all, setOf("湖人"), now)
        assertEquals(listOf("m2", "m1"), onlyLakers.map { it.matchId })
        assertTrue(onlyLakers.all { it.home.name == "湖人" || it.away.name == "湖人" })

        val lakersAndWarriors = selectFavStripMatchesByNames(all, setOf("湖人", "勇士"), now)
        assertEquals(listOf("m2", "m1", "m4"), lakersAndWarriors.map { it.matchId })

        val finishedOnly = listOf(
            match("f1", "湖人", "掘金", now - 10 * 3_600_000L, MatchStatus.FINISHED),
            match("f2", "勇士", "湖人", now - 8 * 3_600_000L, MatchStatus.FINISHED),
            match("f3", "掘金", "太阳", now - 7 * 3_600_000L, MatchStatus.FINISHED),
            match("f4", "湖人", "凯尔特人", now - 5 * 3_600_000L, MatchStatus.FINISHED),
            match("f5", "勇士", "快船", now - 3 * 3_600_000L, MatchStatus.FINISHED),
        )
        val fallback = selectFavStripMatchesByNames(finishedOnly, setOf("湖人", "勇士"), now)
        assertEquals(listOf("f2", "f4", "f5"), fallback.map { it.matchId })
        assertTrue(fallback.none { it.matchId == "f3" })

        assertTrue(selectFavStripMatchesByNames(all, emptySet(), now).isEmpty())
        assertTrue(selectFavStripMatchesByNames(all, setOf("湖人"), now, limit = 0).isEmpty())

        val followedJson = encodeRecentEntries(listOf(RecentEntry("13", "湖人", null)))
        val settings = AppSettings(matchTeamFilter = setOf("nba:勇士"), followedTeamsJson = followedJson)
        val updated = settings.copy(followedTeamsJson = "[]")
        assertEquals(setOf("nba:勇士"), updated.matchTeamFilter)
        assertEquals(listOf("湖人"), decodeRecentEntries(settings.followedTeamsJson).map { it.name })
        assertTrue(decodeRecentEntries(updated.followedTeamsJson).isEmpty())
    }
}
