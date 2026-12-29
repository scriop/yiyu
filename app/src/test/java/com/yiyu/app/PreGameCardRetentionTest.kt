package com.yiyu.app

import com.yiyu.app.data.MatchFilterLogic
import com.yiyu.app.data.MatchItem
import com.yiyu.app.data.MatchStatus
import com.yiyu.app.data.MatchTeam
import com.yiyu.app.data.SportKind
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PreGameCardRetentionTest {

    private val hourMs = 3_600_000L
    private val dayMs = 24L * hourMs
    private val start = 1_800_000_000_000L

    private fun match(status: MatchStatus, startTimeMs: Long, leagueName: String = "NBA常规赛"): MatchItem =
        MatchItem(
            matchId = "m_${status.name}_$startTimeMs",
            businessType = "",
            sport = SportKind.BASKETBALL,
            status = status,
            statusDesc = "",
            startTimeMs = startTimeMs,
            dayTime = "",
            leagueIntro = "",
            leagueName = leagueName,
            home = MatchTeam("主队", null, null, "h"),
            away = MatchTeam("客队", null, null, "a"),
            winnerMemberId = null,
        )

    @Test
    fun finishedShowsOnlyBeforeStartPlus24HoursExactBoundary() {
        assertTrue(MatchFilterLogic.shouldShowPreGameProbOnCard(match(MatchStatus.FINISHED, start), start))
        assertTrue(MatchFilterLogic.shouldShowPreGameProbOnCard(match(MatchStatus.FINISHED, start), start + dayMs - 1L))
        assertFalse(MatchFilterLogic.shouldShowPreGameProbOnCard(match(MatchStatus.FINISHED, start), start + dayMs))
        assertFalse(MatchFilterLogic.shouldShowPreGameProbOnCard(match(MatchStatus.FINISHED, start), start + dayMs + 1000L))
        assertWindowAt(start)
    }

    private fun assertWindowAt(s: Long) {
        assertTrue(MatchFilterLogic.shouldShowPreGameProbOnCard(match(MatchStatus.FINISHED, s), s + dayMs - 1L))
        assertFalse(MatchFilterLogic.shouldShowPreGameProbOnCard(match(MatchStatus.FINISHED, s), s + dayMs))
    }

    @Test
    fun windowIsPureRolling24HoursIndependentOfClockHour() {
        val base = 1_800_000_000_000L
        val s21 = base + 21 * hourMs
        val s2330 = base + 23 * hourMs + 30 * 60_000L
        assertTrue(MatchFilterLogic.shouldShowPreGameProbOnCard(match(MatchStatus.FINISHED, s21), s21 + 23 * hourMs + 59 * 60_000L))
        assertFalse(MatchFilterLogic.shouldShowPreGameProbOnCard(match(MatchStatus.FINISHED, s21), s21 + dayMs))
        assertTrue(MatchFilterLogic.shouldShowPreGameProbOnCard(match(MatchStatus.FINISHED, s2330), s2330 + dayMs - 1L))
        assertFalse(MatchFilterLogic.shouldShowPreGameProbOnCard(match(MatchStatus.FINISHED, s2330), s2330 + dayMs))
        assertWindowAt(base + 3 * hourMs)
    }

    @Test
    fun nonFinishedStatusesKeepOriginalSemantics() {
        assertTrue(MatchFilterLogic.shouldShowPreGameProbOnCard(match(MatchStatus.LIVE, start), start + dayMs * 3))
        assertTrue(MatchFilterLogic.shouldShowPreGameProbOnCard(match(MatchStatus.NOT_STARTED, start), start + dayMs * 3))
        assertFalse(MatchFilterLogic.shouldShowPreGameProbOnCard(match(MatchStatus.CANCELED, start), start))
        assertFalse(MatchFilterLogic.shouldShowPreGameProbOnCard(match(MatchStatus.FINISHED, 0L), 1L))
        assertFalse(MatchFilterLogic.shouldShowPreGameProbOnCard(match(MatchStatus.FINISHED, -500L), 1L))
    }

    @Test
    fun sourceWiringGuardsMatchRetentionContract() {
        val baseDir = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }
        val common = File(baseDir, "com/yiyu/app/ui/components/CommonUi.kt").readText(Charsets.UTF_8)
        val cardPart = common.substring(common.indexOf("fun MatchHorizontalCard("), common.indexOf("fun FixedNbaProbInset("))
        val bottomProbWhen = cardPart.substring(cardPart.lastIndexOf("when {"))
        assertTrue(bottomProbWhen.contains("match.status == MatchStatus.FINISHED &&\n                    MatchFilterLogic.shouldShowPreGameProbOnCard(match) &&\n                    espn?.preGameProb != null"))
        assertTrue(bottomProbWhen.contains("!MatchFilterLogic.isNbaMatch(match) && espn != null"))
        assertFalse(bottomProbWhen.contains("FINISHED ->"))

        val repo = File(baseDir, "com/yiyu/app/data/AppRepository.kt").readText(Charsets.UTF_8)
        val overlayFn = repo.substring(repo.indexOf("suspend fun loadEspnProbOverlays("), repo.indexOf("private suspend fun loadNbaDatePageHtml("))
        assertTrue(overlayFn.contains("it.value.status == MatchStatus.NOT_STARTED || it.value.status == MatchStatus.LIVE"))
        assertTrue(overlayFn.contains("HashMap(baseOverlays)"))

        val vm = File(baseDir, "com/yiyu/app/ui/state/AppViewModels.kt").readText(Charsets.UTF_8)
        val loadFn = vm.substring(vm.indexOf("private fun loadEspnForVisible("), vm.indexOf("fun selectDay(day: String)"))
        assertTrue(loadFn.contains("ov.copy(preGameProb = cachedMap[id] ?: knownEspn[id]?.preGameProb)"))
        assertFalse(loadFn.contains("import android.app"))
    }
}
