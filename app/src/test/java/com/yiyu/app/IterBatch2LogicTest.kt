package com.yiyu.app

import com.yiyu.app.data.LeagueStandingRow
import com.yiyu.app.data.PlayerTeamExtraLogic
import com.yiyu.app.data.SavedThreadItem
import com.yiyu.app.data.ShamsAlertLogic
import com.yiyu.app.data.ShamsPendingItem
import com.yiyu.app.data.TeamDetailLogic
import com.yiyu.app.data.TeamNewsLogic
import com.yiyu.app.data.TradeHubEntry
import com.yiyu.app.data.TradeSimLogic
import com.yiyu.app.data.WinProbPoint
import com.yiyu.app.data.WinProbTurningLogic
import com.yiyu.app.data.EspnEvent
import com.yiyu.app.data.filterAndSortSavedThreads
import com.yiyu.app.data.parseVisibleHomeChannelIds
import com.yiyu.app.poster.buildPosterTurningEvents
import com.yiyu.app.poster.computeMatchPosterLayout
import com.yiyu.app.poster.computeTradeSimPosterLayout
import com.yiyu.app.poster.posterTurnBoxHeight
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IterBatch2LogicTest {

    private fun readMain(rel: String): String {
        val candidates = listOf(
            File("app/src/main/java/$rel"),
            File("src/main/java/$rel"),
            File("../app/src/main/java/$rel"),
        )
        val f = candidates.firstOrNull { it.isFile }
        assertTrue("missing $rel", f != null)
        return f!!.readText(Charsets.UTF_8)
    }

    private fun wp(min: Double, homePct: Double, hs: Int, ascore: Int, period: Int, clock: String): WinProbPoint =
        WinProbPoint(minute = min, homePct = homePct, awayScore = ascore, homeScore = hs, period = period, clock = clock, text = "")

    @Test
    fun turningPointsStrictRunRulesAndLabels() {
        assertTrue(WinProbTurningLogic.findTurningPoints(emptyList()).isEmpty())
        // 7-0 small run rejected
        val small = listOf(
            wp(0.0, 50.0, 0, 0, 1, "12:00"),
            wp(1.0, 55.0, 4, 0, 1, "11:00"),
            wp(2.0, 60.0, 7, 0, 1, "10:00"),
        )
        assertTrue(WinProbTurningLogic.findTurningPoints(small).isEmpty())

        // 10-0 cross quarter boundary (start Q1 min 10.5, end Q2 min 12.5 -> Q1末 · 10-0)
        val crossQ = listOf(
            wp(10.5, 50.0, 20, 20, 1, "01:30"),
            wp(11.0, 54.0, 24, 20, 1, "01:00"),
            wp(11.5, 58.0, 28, 20, 1, "00:30"),
            wp(12.0, 62.0, 32, 20, 2, "12:00"),
            wp(12.5, 66.0, 36, 20, 2, "11:30"),
        )
        val crossTps = WinProbTurningLogic.findTurningPoints(crossQ)
        assertEquals(1, crossTps.size)
        assertEquals("第1节末 · 16-0", crossTps[0].label)
        assertEquals(crossQ.lastIndex, crossTps[0].targetIndex)
        assertEquals(2, crossTps[0].periodEnd)
        assertEquals("home", crossTps[0].side)
        assertEquals(50.0, crossTps[0].homePctBefore, 0.01)
        assertEquals(66.0, crossTps[0].homePctAfter, 0.01)

        // same period label + opponent break cuts run + zero-change point does not clear run
        val withOpp = listOf(
            wp(5.0, 50.0, 60, 50, 3, "07:00"),
            wp(6.5, 55.0, 64, 50, 3, "05:30"),
            wp(8.0, 60.0, 68, 50, 3, "04:00"),
            wp(9.5, 61.0, 68, 50, 3, "02:30"),
            wp(10.5, 62.0, 68, 52, 3, "01:30"),
            wp(12.5, 66.0, 68, 58, 3, "35.5"),
            wp(14.0, 70.0, 68, 64, 3, "33.0"),
        )
        val wTps = WinProbTurningLogic.findTurningPoints(withOpp)
        assertEquals(2, wTps.size)
        assertEquals(2, wTps[0].targetIndex)
        assertEquals(8, wTps[0].ownPoints)
        assertEquals("第3节 · 8-0", wTps[0].label)
        assertEquals("home", wTps[0].side)
        assertEquals(6, wTps[1].targetIndex)
        assertEquals(14, wTps[1].ownPoints)
        assertEquals("away", wTps[1].side)

        // dedupe same minute keeps later item, input unsorted still sorted
        val shuffled = listOf(
            wp(4.0, 66.0, 12, 0, 1, "08:00"),
            wp(0.0, 50.0, 0, 0, 1, "12:00"),
            wp(2.0, 58.0, 8, 0, 1, "10:00"),
            wp(1.0, 54.0, 4, 0, 1, "11:00"),
            wp(3.0, 62.0, 10, 0, 1, "09:00"),
            wp(3.0, 62.0, 10, 0, 1, "09:00"),
        )
        val shTps = WinProbTurningLogic.findTurningPoints(shuffled, maxCount = 1)
        assertEquals(1, shTps.size)
        assertEquals(4, shTps[0].targetIndex)
        assertEquals(12, shTps[0].ownPoints)

        // OT label
        val otList = listOf(
            wp(48.5, 50.0, 100, 100, 5, "04:30"),
            wp(49.0, 54.0, 104, 100, 5, "04:00"),
            wp(49.5, 58.0, 108, 100, 5, "03:30"),
        )
        // OT +8 over 3 intervals? pts: (48.5->49.0 +4, 49.0->49.5 +4 = 8 points over 1.0 min)
        val otTps = WinProbTurningLogic.findTurningPoints(otList)
        assertEquals(1, otTps.size)
        assertEquals("加时 · 8-0", otTps[0].label)

        // overlap filter: two runs starting < 4 min apart keeps stronger one only
        val overlap = listOf(
            wp(0.0, 50.0, 0, 0, 1, "12:00"),
            wp(1.0, 55.0, 8, 0, 1, "11:00"),
            wp(2.0, 60.0, 16, 0, 1, "10:00"),
            wp(2.5, 62.0, 16, 2, 1, "09:30"),
            wp(3.0, 66.0, 24, 2, 1, "09:00"),
            wp(3.6, 70.0, 32, 2, 1, "08:24"),
        )
        val ovTps = WinProbTurningLogic.findTurningPoints(overlap, maxCount = 3)
        assertEquals(1, ovTps.size)
    }

    @Test
    fun posterTurnBoxDefaultAndEventsMapping() {
        val baseA = computeMatchPosterLayout(hasProb = false, statCount = 3, injHomeCount = 0, injAwayCount = 0, leaderCount = 3)
        val baseB = computeMatchPosterLayout(hasProb = false, statCount = 3, injHomeCount = 0, injAwayCount = 0, leaderCount = 3, turnCount = 0)
        assertNull(baseA.turnBox)
        assertEquals(baseA.canvasHeight, baseB.canvasHeight)
        assertEquals(baseA.canvasHeight, computeMatchPosterLayout(false, 3, 0, 0, 3).canvasHeight)

        val withTurn = computeMatchPosterLayout(hasProb = false, statCount = 3, injHomeCount = 0, injAwayCount = 0, leaderCount = 3, turnCount = 3)
        assertNotNull(withTurn.turnBox)
        assertEquals(baseA.canvasHeight + posterTurnBoxHeight(3) + 32, withTurn.canvasHeight)
        assertEquals(withTurn.turnBox!!.bottom + 32, withTurn.leaderBox!!.top)
        assertEquals(withTurn.statBox!!.bottom + 36, withTurn.footerY)
        assertEquals(0, posterTurnBoxHeight(0))

        val pts = listOf(
            wp(0.0, 48.0, 0, 0, 2, "12:00"),
            wp(1.0, 53.0, 4, 0, 2, "11:00"),
            wp(2.0, 58.0, 8, 0, 2, "10:00"),
            wp(3.0, 63.0, 12, 0, 2, "09:03"),
        )
        val evs = buildPosterTurningEvents(pts, awayShort = "勇士", homeShort = "湖人")
        assertEquals(1, evs.size)
        assertEquals("湖人 12-0 攻势", evs[0].desc)
        assertTrue(evs[0].timeTag.startsWith("第2节 "))
        val enEv = buildPosterTurningEvents(pts, awayShort = "Spurs", homeShort = "Hornets")
        assertEquals("黄蜂 12-0 攻势", enEv[0].desc)
        assertTrue(evs[0].timeTag.contains(":"))
        assertEquals(63, evs[0].homeWpAfter)

        val awayEv = buildPosterTurningEvents(listOf(
            wp(0.0, 50.0, 0, 0, 2, "05:00"),
            wp(1.0, 45.0, 0, 6, 2, "04:00"),
            wp(2.0, 40.0, 0, 12, 2, "30.7"),
        ), awayShort = "勇士", homeShort = "湖人")
        assertEquals(1, awayEv.size)
        assertEquals("勇士 12-0 攻势", awayEv[0].desc)
        assertEquals("第2节 00:30", awayEv[0].timeTag)

        val layoutL = computeTradeSimPosterLayout(1, 5)
        val layoutR = computeTradeSimPosterLayout(5, 5)
        assertEquals(layoutL.canvasHeight, layoutR.canvasHeight)
        val layout2 = computeTradeSimPosterLayout(6, 5)
        assertEquals(layoutL.canvasHeight + 104, layout2.canvasHeight)
        assertEquals(layoutL.netBox.bottom + 36, layoutL.footerY)
    }

    @Test
    fun homeFollowChannelVisibilityDefaults() {
        val all7 = listOf("follow", "recommend", "hot", "gambia", "basketball", "esport", "digital")
        val expectedDefault = all7.filterNot { it == "follow" }
        assertEquals(expectedDefault, parseVisibleHomeChannelIds("", all7))
        assertEquals(expectedDefault, parseVisibleHomeChannelIds("unknownId", all7))
        assertEquals(listOf("follow"), parseVisibleHomeChannelIds("follow", all7))
        assertEquals(listOf("follow", "recommend"), parseVisibleHomeChannelIds("follow,recommend", all7))
        val old6 = expectedDefault
        assertEquals(old6, parseVisibleHomeChannelIds("", old6))
    }

    @Test
    fun savedThreadsFilterAndSort() {
        fun item(tid: String, title: String, author: String, board: String, lights: Int, savedMs: Long) =
            SavedThreadItem(tid, title, author, board, null, lights, 5, "", savedMs)
        val list = listOf(
            item("1", "湖人季后赛展望", "老张", "湖人专区", 10, 100L),
            item("2", "勇士战术分析", "小李", "勇士专区", 80, 200L),
            item("3", "湖人新星观察", "小张", "湖人专区", 10, 300L),
        )
        assertEquals(listOf("1", "3"), filterAndSortSavedThreads(list, "湖人", null, false).map { it.tid })
        assertEquals(listOf("2"), filterAndSortSavedThreads(list, "", "勇士专区", false).map { it.tid })
        assertEquals(listOf("2", "3", "1"), filterAndSortSavedThreads(list, nullOrEmpty(), null, true).map { it.tid })
        assertEquals(listOf("3"), filterAndSortSavedThreads(list, "小张", "湖人专区", true).map { it.tid })
        assertTrue(filterAndSortSavedThreads(list, "不存在的词", null, false).isEmpty())
    }

    private fun nullOrEmpty(): String = ""

    @Test
    fun tradeSimMathAndMappingGuards() {
        fun e(id: String, salary: Long?) = PlayerTeamExtraLogic.RosterSalaryEntry(id, "Player $id", "1", "G", salary)
        val entriesA = listOf(e("a1", 10_000_000L), e("a2", 2_500_000L), e("a3", null))
        val entriesB = listOf(e("b1", 8_190_000L), e("b2", null))
        val (sA, uA) = TradeSimLogic.sideSentSummary(entriesA, setOf("a1", "a2", "a3", "not_here"))
        assertEquals(12_500_000L, sA)
        assertEquals(1, uA)

        val d = TradeSimLogic.computeDelta(entriesA, setOf("a1", "a3"), entriesB, setOf("b1", "b2"))
        assertEquals(10_000_000L, d.sentA)
        assertEquals(8_190_000L, d.sentB)
        assertEquals(d.sentB - d.sentA, d.netA)
        assertEquals(d.sentA - d.sentB, d.netB)
        assertEquals(1, d.unknownA)
        assertEquals(1, d.unknownB)
        assertEquals("+\$1.81M", TradeSimLogic.signedMoneyM(1_810_000L))
        assertEquals("-\$1.81M", TradeSimLogic.signedMoneyM(-1_810_000L))
        assertEquals("无", TradeSimLogic.draftLabel(0))
        assertEquals("附加 1 个未来首轮签", TradeSimLogic.draftLabel(1))
        assertEquals("附加 1 个未来次轮签", TradeSimLogic.draftLabel(2))

        val screen = readMain("com/yiyu/app/ui/screens/TradeSimScreen.kt")
        assertTrue(screen.contains("leftGetsList = vm.rightEntries.filter { it.id in vm.rightSel }"))
        assertTrue(screen.contains("rightGetsList = vm.leftEntries.filter { it.id in vm.leftSel }"))
    }

    private fun standingRow(id: String, wins: Int, losses: Int): LeagueStandingRow =
        LeagueStandingRow(
            teamKey = "nba:$id", espnTeamId = id, nameCn = "队$id", nameEn = "Team$id", abbr = id,
            logoUrl = null, groupLabel = "东部", rank = 1, wins = wins, losses = losses, draws = 0, played = wins + losses,
            winPct = null, gamesBack = null, points = null, goalDiff = null, streak = null,
        )

    private fun bjMs(day: String): Long =
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply { timeZone = TimeZone.getTimeZone("Asia/Shanghai") }.parse("$day 19:30")!!.time

    private fun ev(id: String, day: String, homeId: String, awayId: String, statusState: String = "pre"): EspnEvent =
        EspnEvent(
            eventId = id, startTimeMs = bjMs(day), leaguePath = "basketball/nba",
            homeName = "队$homeId", awayName = "队$awayId", homeKey = null, awayKey = null,
            homeScore = null, awayScore = null, homeLinescores = emptyList(), awayLinescores = emptyList(),
            statusName = "STATUS_SCHEDULED", homeTeamId = homeId, awayTeamId = awayId, statusState = statusState,
        )

    @Test
    fun futureScheduleStrengthMathAndOffsetGuards() {
        val now = bjMs("2030-01-01")
        val standings = listOf(standingRow("O1", 50, 30), standingRow("O2", 30, 30), standingRow("O4", 60, 20))
        val schedule = listOf(
            ev("past", "2029-12-30", "T", "O1", "post"),
            ev("pastPost", "2030-01-01", "O1", "T", "post"),
            ev("g1", "2030-01-02", "T", "O1"),
            ev("g2", "2030-01-03", "O2", "T"),
            ev("g3", "2030-01-04", "T", "O3"), // O3 not in standings -> excluded from avg denominator, keeps streak day
            ev("g4", "2030-01-06", "T", "O1"),
            ev("g5", "2030-01-08", "O4", "T"),
            ev("g6", "2030-01-09", "O2", "T"),
        )
        val s = TeamDetailLogic.futureScheduleStrength(schedule, "T", standings, nowMs = now, limit = 10)
        assertEquals(6, s.count)
        // expected avg over O1, O2, O1, O4, O2 = (0.625 + 0.5 + 0.625 + 0.75 + 0.5)/5 * 100 = 60.0%
        assertEquals(60.0, s.avgOppWinPct!!, 0.001)
        assertEquals(3, s.homeCount)
        assertEquals(3, s.awayCount)
        // segments: Jan2-4 (3 days = 1 group), Jan8-9 (2 days = 1 group); Jan6 alone no group
        assertEquals(2, s.b2bCount)
        assertEquals(2, s.b2bLines.size)

        val screen = readMain("com/yiyu/app/ui/screens/TeamDetailScreen.kt")
        assertTrue(screen.contains("strengthOffset"))
        assertTrue(screen.contains("item(key = \"sc_future_strength\""))
        val wStart = screen.indexOf("when (vm.selectedTab)")
        val wEnd = screen.indexOf("\n                }\n", wStart)
        assertTrue(wStart >= 0 && wEnd > wStart)
        assertFalse(screen.substring(wStart, wEnd).contains("else ->"))
        assertTrue(screen.contains("TeamDetailLogic.findTodaySchedulePosition(scheduleMonths)"))
    }

    private fun sh(id: String, entryType: String = "shams", origin: String = "", timeMs: Long, teamCn: String = "湖人", raw: String = "test raw"): TradeHubEntry =
        TradeHubEntry(id = id, entryType = entryType, timeMs = timeMs, kindLabel = "Shams 爆料", teamACn = teamCn, rawText = raw, origin = origin)

    private fun bjTime(hour: Int, minute: Int): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Shanghai"))
        cal.set(2030, Calendar.JANUARY, 10, hour, minute, 0)
        return cal.timeInMillis
    }

    @Test
    fun shamsBaselineQuietAndCatchUpLogic() {
        assertFalse(ShamsAlertLogic.isQuietNow(bjTime(22, 59), true, 23 * 60, 8 * 60))
        assertTrue(ShamsAlertLogic.isQuietNow(bjTime(23, 0), true, 23 * 60, 8 * 60))
        assertTrue(ShamsAlertLogic.isQuietNow(bjTime(7, 59), true, 23 * 60, 8 * 60))
        assertFalse(ShamsAlertLogic.isQuietNow(bjTime(8, 0), true, 23 * 60, 8 * 60))
        assertFalse(ShamsAlertLogic.isQuietNow(bjTime(23, 30), false, 23 * 60, 8 * 60))
        assertFalse(ShamsAlertLogic.isQuietNow(bjTime(23, 30), true, 480, 480))

        assertTrue(ShamsAlertLogic.decodePending("broken json {").isEmpty())
        val p0 = ShamsPendingItem("old", "湖人", "raw", 100L)
        val encoded = ShamsAlertLogic.encodePending(listOf(p0))
        assertEquals(listOf(p0), ShamsAlertLogic.decodePending(encoded))

        val now = bjTime(12, 0)
        val entries = listOf(
            sh("s1", timeMs = now - 60_000L, teamCn = "湖人"),
            sh("t1", entryType = "trade", origin = "shams", timeMs = now - 30_000L),
            sh("s2", origin = "shams", timeMs = now - 20_000L),
            sh("s3", timeMs = now - 10_000L, teamCn = "凯尔特人"),
        )
        // baseline: seen empty -> no history push, nextSeen includes current shams ids, expired pending dropped
        val oldPending = listOf(ShamsPendingItem("exp", "旧", "r", now - 25 * 3600_000L))
        val baseline = ShamsAlertLogic.computeShamsUpdate(entries, emptyList(), oldPending, now, quietActive = false)
        assertTrue(baseline.toDeliver.isEmpty())
        assertTrue(baseline.nextPending.isEmpty())
        assertTrue(baseline.nextSeenIds.contains("s1") && baseline.nextSeenIds.contains("s3") && baseline.nextSeenIds.contains("s2"))
        assertFalse(baseline.nextSeenIds.contains("t1"))

        // non quiet fresh unseen pushes new items only, ignores upgraded origin
        val fresh = ShamsAlertLogic.computeShamsUpdate(entries, listOf("s1"), emptyList(), now, quietActive = false)
        assertEquals(listOf("s3"), fresh.toDeliver.map { it.id })
        assertTrue(fresh.nextPending.isEmpty())

        // quiet queues pending with empty delivery, exit quiet merges pending + fresh into one batch
        val q1 = ShamsAlertLogic.computeShamsUpdate(entries, listOf("s1"), emptyList(), now, quietActive = true)
        assertTrue(q1.toDeliver.isEmpty())
        assertEquals(listOf("s3"), q1.nextPending.map { it.id })
        val entriesNext = entries + sh("s4", timeMs = now + 30_000L, teamCn = "勇士")
        val exitQ = ShamsAlertLogic.computeShamsUpdate(entriesNext, q1.nextSeenIds, q1.nextPending, now + 60_000L, quietActive = false)
        assertEquals(listOf("s3", "s4"), exitQ.toDeliver.map { it.id }.sorted())
        assertTrue(exitQ.nextPending.isEmpty())
    }

    @Test
    fun sourceGuardsForBatch() {
        val st = readMain("com/yiyu/app/data/SettingsStore.kt")
        val boolFields = listOf("shamsAlertEnabled" to false, "shamsQuietEnabled" to false)
        for ((name, def) in boolFields) {
            assertTrue(st.contains("val $name: Boolean = $def"))
            assertTrue(st.contains("$name = prefs.getBoolean(\"$name\", $def)"))
            assertTrue(st.contains(".putBoolean(\"$name\", next.$name)"))
        }
        val strFields = listOf("shamsAlertSeenJson", "shamsAlertPendingJson")
        for (name in strFields) {
            assertTrue(st.contains("val $name: String = \"\""))
            assertTrue(st.contains("$name = prefs.getString(\"$name\", \"\") ?: \"\""))
            assertTrue(st.contains(".putString(\"$name\", next.$name)"))
        }
        val intFields = listOf("shamsQuietStartMin" to 1380, "shamsQuietEndMin" to 480)
        for ((name, def) in intFields) {
            assertTrue(st.contains("val $name: Int = $def"))
            assertTrue(st.contains("$name = prefs.getInt(\"$name\", $def)"))
            assertTrue(st.contains(".putInt(\"$name\", next.$name)"))
        }

        val mgr = readMain("com/yiyu/app/remind/TradeAlertManager.kt")
        assertFalse(mgr.contains("setTimeoutAfter"))
        assertFalse(mgr.contains("setRequestPromotedOngoing"))
        assertTrue(mgr.contains("setAndAllowWhileIdle"))
        assertTrue(mgr.contains("FLAG_NO_CREATE"))
        assertTrue(mgr.contains("SHAMS_CHANNEL_ID"))
        assertTrue(mgr.contains("putExtra(EXTRA_OPEN_TRADE_TAB, 2)"))
        assertTrue(mgr.contains("fun enableShamsAlert(") && mgr.contains("fun disableShamsAlert("))

        val rh = readMain("com/yiyu/app/ui/screens/ReminderHubScreen.kt")
        assertTrue(rh.contains("item(key = \"rh_group_trade\""))
        assertTrue(rh.contains("item(key = \"rh_group_pre\"") && rh.contains("item(key = \"rh_group_res\""))

        val root = readMain("com/yiyu/app/AppRoot.kt")
        assertEquals(17, root.split("transition = if (reduceMotion) NavTransitions.None else detailExpansion").size - 1)
        assertTrue(root.contains("entry<TradeSimRoute> { TradeSimScreen(repo = repo, onBack = pop) }"))

        val pureFiles = listOf(
            "com/yiyu/app/data/WinProbTurningLogic.kt",
            "com/yiyu/app/data/TradeSimLogic.kt",
            "com/yiyu/app/data/ShamsAlertLogic.kt",
            "com/yiyu/app/poster/TradeSimPosterSpec.kt",
        )
        val badPrefixes = listOf("import and" + "roid.", "import and" + "roidx.", "import java." + "time", "import " + "org.json")
        for (p in pureFiles) {
            val t = readMain(p)
            for (bp in badPrefixes) assertFalse("$p has $bp", t.contains(bp))
        }
        val tsPoster = readMain("com/yiyu/app/poster/TradeSimPosterRenderer.kt")
        assertFalse(tsPoster.contains("rec" + "ycle("))
    }

    @Test
    fun followNewsPagingAndHomeChannelRowRelocation() {
        val now = 1_800_000_000_000L
        val tJust = TeamNewsLogic.relativeTimeToMs("刚刚", now)
        val t10m = TeamNewsLogic.relativeTimeToMs("10分钟前", now)
        val t2h = TeamNewsLogic.relativeTimeToMs("2小时前", now)
        val t3d = TeamNewsLogic.relativeTimeToMs("3天前", now)
        assertTrue(tJust > t10m && t10m > t2h && t2h > t3d)
        assertEquals(now - 10 * 60_000L, t10m)
        val md = TeamNewsLogic.relativeTimeToMs("12月30日", now)
        assertTrue(md > 0L && md < now)

        val vmSrc = readMain("com/yiyu/app/ui/state/AppViewModels.kt")
        val lfStart = vmSrc.indexOf("private fun loadFollowChannel(pull: Boolean)")
        val lfEnd = vmSrc.indexOf("private fun loadChannel(", lfStart)
        val lfBlock = vmSrc.substring(lfStart, lfEnd)
        val newsSlice = lfBlock.substring(lfBlock.indexOf("val teamMap = "))
        assertFalse(newsSlice.contains(".take(3)") || newsSlice.contains(".take(8)"))
        assertTrue(vmSrc.contains("fun loadMoreFollowNews()"))
        assertTrue(vmSrc.contains("TeamNewsLogic.teamNewsKeyword(entry.id)"))

        val homeSrc = readMain("com/yiyu/app/ui/screens/HomeScreen.kt")
        assertTrue(homeSrc.contains("item(key = \"follow_news_footer\""))
        assertTrue(homeSrc.contains("vm.loadMoreFollowNews()"))

        val upSrc = readMain("com/yiyu/app/ui/screens/UsagePrefsScreens.kt")
        val upFn = upSrc.substring(upSrc.indexOf("fun UsagePrefsScreen("), upSrc.indexOf("private data class UsageOptionSpec"))
        assertTrue(upFn.contains("UNavRow(\"首页顶栏展示\""))
        assertFalse(upFn.contains("up_group_home_channels"))

        val meSrc = readMain("com/yiyu/app/ui/screens/MeScreen.kt")
        val gaStart = meSrc.indexOf("item(key = \"group_appearance\"")
        val gaEnd = meSrc.indexOf("item(key = \"group_storage\"", gaStart)
        val gaBlock = meSrc.substring(gaStart, gaEnd)
        assertFalse(gaBlock.contains("me_home_channels"))
        assertFalse(gaBlock.contains("首页顶栏展示"))

        val root = readMain("com/yiyu/app/AppRoot.kt")
        assertEquals(17, root.split("transition = if (reduceMotion) NavTransitions.None else detailExpansion").size - 1)
    }
}
