package com.yiyu.app

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DataStatsAndMotionBatchTest {

    private fun readMain(rel: String): String {
        val path = rel.removePrefix("app/")
        val candidates = listOf(
            File(rel),
            File("src/main/java/$path"),
            File("app/src/main/java/$path"),
            File("app/$rel"),
        )
        val f = candidates.firstOrNull { it.isFile }
        assertTrue("file not found: $rel", f != null)
        return f!!.readText(Charsets.UTF_8)
    }

    private fun sliceBetween(src: String, startMarker: String, endMarker: String? = null): String {
        val s = src.indexOf(startMarker)
        assertTrue("start marker missing: $startMarker", s >= 0)
        val e = endMarker?.let { m -> src.indexOf(m, s + startMarker.length) } ?: -1
        return if (e > s) src.substring(s, e) else src.substring(s)
    }

    private fun functionBody(src: String, sig: String, endMarker: String = "\n@Composable"): String {
        val s = src.indexOf(sig)
        assertTrue("sig missing: $sig", s >= 0)
        val e = src.indexOf(endMarker, s + sig.length).let { if (it > s) it else src.length }
        return src.substring(s, e)
    }

    @Test
    fun hupuPageTatumAliasNormalizedToStandardCn() {
        assertEquals(
            "杰森·塔图姆",
            com.yiyu.app.data.PlayerNameDictionary.cleanChineseName("杰森-塔特姆"),
        )
    }

    @Test
    fun hupuNegativeCacheGuardAndRetrySelfHeal() {
        val repo = readMain("com/yiyu/app/data/AppRepository.kt")
        assertTrue(repo.contains("playerNameEn.isBlank() && teamNameCn.isBlank()"))
        val pidCacheBody = functionBody(repo, "private fun readCachedHupuPidBody(", "\n    private fun parseHupuIdsBody(")
        assertTrue(pidCacheBody.contains("2L * 3600_000L"))
        assertFalse(pidCacheBody.contains("until 24L * 3600_000L"))
        val rawLoader = functionBody(repo, "private suspend fun loadHupuExtRawJsonCached(", "\n    suspend fun loadHupuPlayerSeasonStats(")
        assertTrue(rawLoader.contains("resolveHupuIds(athleteId, playerNameEn, teamNameCn, forceRefresh)"))
        assertTrue(repo.contains("if (playerNameEn.isBlank() && teamNameCn.isBlank()) return@withLock null"))
    }

    @Test
    fun playerDetailStatsGuardRetryAndUiWiring() {
        val vm = readMain("com/yiyu/app/ui/state/PlayerTeamDetailViewModels.kt")
        assertTrue(vm.contains("fun retryDataStats()"))
        assertTrue(vm.contains("dataLoading = (detail == null && loading)"))
        val loadFn = functionBody(vm, "private fun loadDataSeasonStats(force: Boolean)", "\n    private fun ")
        assertEquals(1, loadFn.split("val p = detail?.profile").size - 1)
        assertTrue(loadFn.contains("if (p == null || (p.nameEn.isBlank() && p.teamNameCn.isBlank()))"))

        val screen = readMain("com/yiyu/app/ui/screens/PlayerDetailScreen.kt")
        assertTrue(screen.contains("LaunchedEffect(vm.detail != null)"))

        val extra = readMain("com/yiyu/app/ui/screens/PlayerExtraCards.kt")
        assertEquals(2, extra.split("onRetry = { vm.retryDataStats() }").size - 1)
        assertEquals(2, extra.split("onRetry = { vm.ensureCareerTabLoaded(force = true) }").size - 1)
    }

    @Test
    fun threeDropdownsKeepWidthGuardsAndAnimateOpenClose() {
        val extra = readMain("com/yiyu/app/ui/screens/PlayerExtraCards.kt")
        val extBody = functionBody(extra, "fun ExtSeasonDropdown(")
        assertTrue(extBody.contains("width(116.dp)"))
        assertTrue(extBody.contains("Alignment.TopEnd"))
        assertTrue(extBody.contains("shortSeasonLabel"))
        assertFalse(extBody.contains("width(196.dp)"))
        assertFalse(extBody.contains("background(if (selected)"))
        assertTrue(extBody.contains("popupMounted") && extBody.contains("menuProgress"))

        val teamExtra = readMain("com/yiyu/app/ui/screens/TeamExtraTabs.kt")
        val stBody = functionBody(teamExtra, "fun StageLabelDropdown(")
        assertTrue(stBody.contains("width(108.dp)"))
        assertFalse(stBody.contains("width(160.dp)"))
        assertFalse(stBody.contains("background(if (sel)"))
        assertTrue(stBody.contains("popupMounted") && stBody.contains("menuProgress"))

        val player = readMain("com/yiyu/app/ui/screens/PlayerDetailScreen.kt")
        assertTrue(player.contains("width(124.dp)"))
        assertTrue(player.contains("\"暂无赛季\""))
        assertFalse(player.contains("width(216.dp)"))
        assertFalse(player.contains("暂无赛季列表"))
        assertTrue(player.contains("popupMounted") && player.contains("menuProgress"))
    }

    @Test
    fun sheetCloseAnimationAndExpandTransitionsPresent() {
        val sheets = readMain("com/yiyu/app/ui/screens/PlayerTeamShareSheets.kt")
        val shell = functionBody(sheets, "internal fun ShareSheetShell(", "\n@Composable")
        assertTrue(shell.contains("requestClose"))
        assertTrue(shell.contains("latestOnDismiss.value()"))
        assertTrue(shell.contains("enterAnim"))

        val trade = readMain("com/yiyu/app/ui/screens/TradeHubScreen.kt")
        val filter = functionBody(trade, "private fun TradeFilterSheet(")
        assertTrue(filter.contains("requestClose") && filter.contains("enterAnim"))
        val te = functionBody(trade, "private fun TradeEntryCard(")
        val cs = te.indexOf("Column(")
        val ce = te.indexOf(") {", cs)
        assertTrue(cs >= 0 && ce > cs)
        assertFalse(te.substring(cs, ce).contains("onClick = onToggleExpand"))
        assertEquals(1, te.substring(ce).split("onToggleExpand").size - 1)
        assertTrue(te.contains("animateContentSize("))

        val mr = readMain("com/yiyu/app/ui/components/MatchReminderSheets.kt")
        assertTrue(mr.contains("if (stage != \"main\") dragY.snapTo(0f)"))
        assertTrue(mr.contains("pointerInput(stage, reduceMotion)"))
        assertTrue(mr.contains("shouldDismissSheetByDrag("))
        assertTrue(mr.contains("spring(dampingRatio = 1f, stiffness = 520f, visibilityThreshold = 0.5f)"))
        val mainStart = mr.indexOf("if (stage == \"main\")")
        val elseIdx = mr.indexOf("\n            } else {", mainStart)
        val permSeg = mr.substring(elseIdx)
        assertFalse(permSeg.contains("pointerInput"))
        assertFalse(permSeg.contains("36.dp"))
        val scrimBg = mr.indexOf(".background(LiquidDialogOverlayColor(colors.isDark))")
        assertTrue(scrimBg >= 0 && mr.lastIndexOf(".graphicsLayer", scrimBg) < scrimBg)

        val extra = readMain("com/yiyu/app/ui/screens/PlayerExtraCards.kt")
        val basicFn = functionBody(extra, "fun PlayerBasicStatsCard(", "\n@Composable")
        val advFn = functionBody(extra, "fun PlayerAdvancedStatsCard(", "\n@Composable")
        assertTrue(basicFn.contains("animateContentSize("))
        assertTrue(advFn.contains("animateContentSize("))

        val player = readMain("com/yiyu/app/ui/screens/PlayerDetailScreen.kt")
        val careerFn = functionBody(player, "private fun CareerTableCard(", "\n@Composable")
        assertTrue(careerFn.contains("animateContentSize("))

        val thread = readMain("com/yiyu/app/ui/screens/ThreadDetailScreen.kt")
        val replyFn = functionBody(thread, "private fun ReplyRowItem(", "\n@Composable")
        assertTrue(replyFn.contains("animateContentSize("))
        assertTrue(thread.contains("REPLY_START_LAZY_INDEX"))
    }
}
