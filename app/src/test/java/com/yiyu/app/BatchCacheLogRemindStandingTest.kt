package com.yiyu.app

import com.yiyu.app.data.BUILT_IN_VERSION_LOGS
import com.yiyu.app.data.CLEANUP_ITEMS
import com.yiyu.app.data.CleanupKind
import com.yiyu.app.data.LeagueStandingRow
import com.yiyu.app.data.NBA_STANDING_COLUMNS
import com.yiyu.app.data.avgPointDiffText
import com.yiyu.app.data.compareReleaseVersion
import com.yiyu.app.data.folderBytes
import com.yiyu.app.data.formatStorageSize
import com.yiyu.app.data.nbaStandingColumnValues
import com.yiyu.app.data.resolveCurrentLogEntry
import com.yiyu.app.data.sumSelectedBytes
import com.yiyu.app.remind.MatchResultReminderItem
import com.yiyu.app.remind.MatchResultReminderLogic
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BatchCacheLogRemindStandingTest {
    private val baseDir: File = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }

    private fun readMain(rel: String): String =
        File(baseDir, rel).readText(Charsets.UTF_8)

    private fun methodSlice(src: String, name: String): String {
        val regex = Regex("""\n    (?:private\s+)?(?:suspend\s+)?fun\s+\w+""")
        val matches = regex.findAll(src).toList()
        val idx = matches.indexOfFirst { it.value.endsWith("fun $name") || it.value.endsWith("fun $name(") }
        assertTrue("method not found: $name", idx >= 0)
        val start = matches[idx].range.first
        val end = if (idx + 1 < matches.size) matches[idx + 1].range.first else src.length
        return src.substring(start, end)
    }

    private fun forbiddenWords(): List<String> = listOf(
        "评" + "分",
        "打" + "分",
        "赔" + "率",
        "盘" + "口",
        "Money" + "line",
        "mate" + "rial3",
        "Material" + "Theme",
        "re" + "cycle(",
    )

    @Test
    fun versionCompareAndResolveWork() {
        assertTrue(compareReleaseVersion("1.1.0", "1.0.10") > 0)
        assertTrue(compareReleaseVersion("1.1.1-beta.2", "1.1.1") < 0)
        assertEquals(0, compareReleaseVersion("v1.1.0", "1.1.0"))

        for (i in 0 until BUILT_IN_VERSION_LOGS.lastIndex) {
            assertTrue(
                "logs not strictly descending at $i",
                compareReleaseVersion(BUILT_IN_VERSION_LOGS[i].version, BUILT_IN_VERSION_LOGS[i + 1].version) > 0,
            )
        }
        val exact = resolveCurrentLogEntry(BUILT_IN_VERSION_LOGS, "1.1.0")
        assertNotNull(exact)
        assertEquals("1.1.0", exact!!.first.version)
        assertTrue(exact.second)

        val exactNew = resolveCurrentLogEntry(BUILT_IN_VERSION_LOGS, "1.1.1")
        assertNotNull(exactNew)
        assertEquals("1.1.1", exactNew!!.first.version)
        assertTrue(exactNew.second)

        val betaMainMatch = resolveCurrentLogEntry(BUILT_IN_VERSION_LOGS, "1.1.1-beta.1")
        assertNotNull(betaMainMatch)
        assertEquals("1.1.1", betaMainMatch!!.first.version)

        val betaNextMainMatch = resolveCurrentLogEntry(BUILT_IN_VERSION_LOGS, "1.1.2-beta.1")
        assertNotNull(betaNextMainMatch)
        assertEquals("1.1.2", betaNextMainMatch!!.first.version)
        assertTrue(betaNextMainMatch.second)

        val fallback = resolveCurrentLogEntry(BUILT_IN_VERSION_LOGS, "1.1.4-beta.1")
        assertNotNull(fallback)
        assertEquals("1.1.3", fallback!!.first.version)
        assertFalse(fallback.second)

        assertNull(resolveCurrentLogEntry(BUILT_IN_VERSION_LOGS, "0.0.1"))
        for (entry in BUILT_IN_VERSION_LOGS) {
            assertTrue(entry.groups.map { it.first }.all { it in listOf("新增", "优化", "修复") })
            for (bad in forbiddenWords()) {
                assertFalse(entry.version, entry.groups.toString().contains(bad))
            }
        }
    }

    @Test
    fun storageFormatFolderBytesAndSumWork() {
        assertEquals("0 B", formatStorageSize(0L))
        assertEquals("1023 B", formatStorageSize(1023L))
        assertEquals("1.5 KB", formatStorageSize(1536L))
        assertEquals("0 B", formatStorageSize(-10L))

        val root = java.nio.file.Files.createTempDirectory("cleanup_test").toFile()
        try {
            val sub = File(root, "a/b").apply { mkdirs() }
            File(root, "x.bin").writeBytes(ByteArray(100))
            File(sub, "y.bin").writeBytes(ByteArray(250))
            assertEquals(350L, folderBytes(root))
            assertEquals(0L, folderBytes(File(root, "missing")))
            assertEquals(0L, folderBytes(root, depth = 17))
        } finally {
            root.deleteRecursively()
        }

        assertEquals(300L, sumSelectedBytes(mapOf("a" to 100L, "b" to 200L, "c" to 400L), setOf("a", "b")))
        assertEquals(6, CLEANUP_ITEMS.size)
        assertEquals(listOf(false, false, false, false, true, true), CLEANUP_ITEMS.map { it.caution })
        assertEquals(CleanupKind.IMAGE_HTTP, CLEANUP_ITEMS.first().kind)
        assertEquals(CleanupKind.POSTER_TMP, CLEANUP_ITEMS.last().kind)
    }

    @Test
    fun avgPointDiffAndStandingColumnsWork() {
        assertEquals("+10.5", avgPointDiffText(348, 33))
        assertEquals("-0.1", avgPointDiffText(-2, 34))
        assertEquals("0.0", avgPointDiffText(-1, 30))
        assertEquals("0.0", avgPointDiffText(0, 20))
        assertEquals("—", avgPointDiffText(null, 20))
        assertEquals("—", avgPointDiffText(10, 0))

        assertEquals(
            listOf("win", "loss", "pct", "gb", "l10", "home", "road", "pts", "opp", "diff"),
            NBA_STANDING_COLUMNS.map { it.key },
        )
        assertEquals(
            listOf("胜", "负", "胜率", "胜差", "近10场", "主场", "客场", "得分", "失分", "净胜"),
            NBA_STANDING_COLUMNS.map { it.header },
        )

        val row = LeagueStandingRow(
            teamKey = "LAL", espnTeamId = "13", nameCn = "湖人", nameEn = "Lakers", abbr = "LAL",
            logoUrl = null, groupLabel = "西部", rank = 1, wins = 25, losses = 8, draws = 0,
            played = 33, winPct = 75.8, gamesBack = "0.0", points = null, goalDiff = 348,
            streak = "W3", lastTenRecord = "8-2", homeRecord = "14-3", awayRecord = "11-5",
            avgPointsForText = "118.4", avgPointsAgainstText = "107.9",
        )
        assertEquals(
            listOf("25", "8", "75.8%", "0.0", "8-2", "14-3", "11-5", "118.4", "107.9", "+10.5"),
            nbaStandingColumnValues(row),
        )
        val nullRow = row.copy(winPct = null, gamesBack = null, lastTenRecord = " ", goalDiff = null)
        val vals = nbaStandingColumnValues(nullRow)
        assertEquals("—", vals[2])
        assertEquals("—", vals[3])
        assertEquals("—", vals[4])
        assertEquals("—", vals[9])
    }

    @Test
    fun selectForegroundCheckItemsFiltersCorrectly() {
        val now = 1_700_000_000_000L
        val item0800 = MatchResultReminderItem(
            id = "res_a", startTimeMs = now - 2 * 3_600_000L - 43 * 60_000L,
            triggerAtMs = now - 43 * 60_000L, expireAtMs = now + 5 * 3_600_000L,
        )
        val item1000 = MatchResultReminderItem(
            id = "res_b", startTimeMs = now - 45 * 60_000L,
            triggerAtMs = now + 60_000L, expireAtMs = now + 6 * 3_600_000L,
        )
        val itemExpired = item0800.copy(id = "res_old", expireAtMs = now - 1L)
        val itemNotRes = item0800.copy(id = "trade_1")
        val all = listOf(item1000, item0800, itemExpired, itemNotRes)

        assertEquals(listOf("res_a"), MatchResultReminderLogic.selectForegroundCheckItems(all, now, manual = false).map { it.id })
        assertEquals(listOf("res_a", "res_b"), MatchResultReminderLogic.selectForegroundCheckItems(all, now, manual = true).map { it.id })
        assertEquals(listOf("res_a"), MatchResultReminderLogic.selectForegroundCheckItems(all, now, manual = true, maxCount = 1).map { it.id })

        val dueByTrigger = item1000.copy(triggerAtMs = now + 2_000L)
        assertEquals(listOf("res_b"), MatchResultReminderLogic.selectForegroundCheckItems(listOf(dueByTrigger), now, manual = false).map { it.id })
    }

    @Test
    fun imageAndDataCacheSourceGuards() {
        val appSrc = readMain("com/yiyu/app/HuJrsApp.kt")
        assertTrue(appSrc.contains("addNetworkInterceptor"))
        assertTrue(appSrc.contains("max-age=2592000"))
        assertTrue(appSrc.contains("128L * 1024L * 1024L"))
        assertTrue(appSrc.contains("fun imageDiskCacheBytes()"))
        assertTrue(appSrc.contains("fun clearImageDiskCache()"))
        assertFalse(appSrc.contains("respect" + "CacheHeaders"))

        val repoSrc = readMain("com/yiyu/app/data/AppRepository.kt")
        assertTrue(repoSrc.contains("match_data_cache"))
        assertTrue(repoSrc.contains("player_data_cache"))
        assertTrue(repoSrc.contains("maxFiles = 600"))
        assertTrue(repoSrc.contains("maxFiles = 800"))
        assertTrue(repoSrc.contains("clearDataMemoryCache"))
        assertTrue(repoSrc.contains("peekCachedNbaPlayerDetail"))
        assertFalse(methodSlice(repoSrc, "loadMatchSummary").contains("diskCache."))
        assertFalse(methodSlice(repoSrc, "loadNbaPlayerDetail").contains("diskCache."))
        assertTrue(methodSlice(repoSrc, "loadNbaPlayerDetail").contains("2 * 3_600_000L"))

        val vmSrc = readMain("com/yiyu/app/ui/state/PlayerTeamDetailViewModels.kt")
        val pdStart = vmSrc.indexOf("class PlayerDetailViewModel")
        assertTrue(pdStart >= 0)
        val pdNext = vmSrc.indexOf("\nclass ", pdStart + 10).let { if (it < 0) vmSrc.length else it }
        val pdSlice = vmSrc.substring(pdStart, pdNext)
        assertTrue(pdSlice.contains("repo.peekCachedNbaPlayerDetail(athleteId)"))
        assertTrue(pdSlice.contains("if (detail == null) loading = true"))

        val posterBase = readMain("com/yiyu/app/poster/PosterBitmapRenderer.kt")
        assertTrue(posterBase.contains("Semaphore(5)"))
        assertTrue(posterBase.contains("5000L"))
        assertTrue(posterBase.contains("internal suspend fun loadOneImage(appContext: Context, u: String, reqSize: Int = 300)"))
        assertTrue(posterBase.contains("internal suspend fun loadAllImages("))
        assertFalse(posterBase.contains("Poster" + "Palette."))

        val posterThread = readMain("com/yiyu/app/poster/ThreadPosterRenderer.kt")
        assertTrue(posterThread.contains("wrapPosterTextFull"))
        assertTrue(posterThread.contains("4500L"))
        for (src in listOf(posterBase, posterThread)) {
            for (bad in forbiddenWords()) assertFalse(src.contains(bad))
        }
    }

    @Test
    fun aboutRoutesAndCleanupSourceGuards() {
        val aboutSrc = readMain("com/yiyu/app/ui/screens/SettingsAndAboutScreens.kt")
        val aboutStart = aboutSrc.indexOf("fun AboutScreen(")
        assertTrue(aboutStart >= 0)
        val aboutSlice = aboutSrc.substring(aboutStart)
        val iCheck = aboutSlice.indexOf("\"检查更新\"")
        val iLog = aboutSlice.indexOf("\"当前版本日志\"")
        val iAuto = aboutSlice.indexOf("\"自动检查更新\"")
        assertTrue(iCheck >= 0 && iLog > iCheck && iAuto > iLog)
        assertFalse(aboutSlice.contains("storage_card"))
        val meSrc = readMain("com/yiyu/app/ui/screens/MeScreen.kt")
        assertTrue(meSrc.contains("item(key = \"group_storage\""))
        assertTrue(meSrc.contains("\"数据清理中心\""))
        val iApp = meSrc.indexOf("item(key = \"group_appearance\"")
        val iStore = meSrc.indexOf("item(key = \"group_storage\"")
        val iAbout = meSrc.indexOf("item(key = \"group_about\"")
        assertTrue(iApp in 0 until iStore && iStore < iAbout)

        val routesSrc = readMain("com/yiyu/app/ui/navigation/Routes.kt")
        assertTrue(routesSrc.contains("VersionLogRoute"))
        assertTrue(routesSrc.contains("DataCleanupRoute"))

        val appRoot = readMain("com/yiyu/app/AppRoot.kt")
        val literal = "transition = if (reduceMotion) NavTransitions.None else detailExpansion"
        assertEquals(16, appRoot.split(literal).size - 1)
        for (entryName in listOf("entry<VersionLogRoute>")) {
            val s = appRoot.indexOf(entryName)
            assertTrue(s >= 0)
            val next = appRoot.indexOf("entry<", s + entryName.length).let { if (it < 0) appRoot.length else it }
            val seg = appRoot.substring(s, next)
            assertFalse(seg.contains("transition"))
            assertFalse(seg.contains("detailExpansion"))
        }
        val dcIdx = appRoot.indexOf("entry<DataCleanupRoute>")
        assertTrue(dcIdx >= 0)
        val dcNext = appRoot.indexOf("entry<", dcIdx + "entry<DataCleanupRoute>".length).let { if (it < 0) appRoot.length else it }
        assertTrue(appRoot.substring(dcIdx, dcNext).contains("detailExpansion"))
        val gsStart = meSrc.indexOf("item(key = \"group_storage\"")
        val gsEnd = meSrc.indexOf("item(key = \"group_about\"", gsStart)
        val gsBlock = meSrc.substring(gsStart, gsEnd)
        assertTrue(gsBlock.contains("navTransitionSource"))
        assertTrue(gsBlock.contains("sourceKey = \"me_data_cleanup\""))

        val cleanSrc = readMain("com/yiyu/app/data/CleanupLogic.kt")
        assertFalse(cleanSrc.contains("saved_threads_cache"))
        assertFalse(cleanSrc.contains("player_cn_dict_cache"))
        assertFalse(cleanSrc.lineSequence().any { it.trim().startsWith("import android") || it.trim().startsWith("import java.time") })
        val vlogSrc = readMain("com/yiyu/app/data/VersionLogLogic.kt")
        assertFalse(vlogSrc.lineSequence().any { it.trim().startsWith("import android") || it.trim().startsWith("import java.time") })
        val colSrc = readMain("com/yiyu/app/data/NbaStandingColumns.kt")
        assertFalse(colSrc.lineSequence().any { it.trim().startsWith("import android") || it.trim().startsWith("import java.time") })
    }

    @Test
    fun reminderAndStandingSourceGuards() {
        val manifest = File("src/main/AndroidManifest.xml").takeIf { it.isFile } ?: File("app/src/main/AndroidManifest.xml")
        val mSrc = manifest.readText(Charsets.UTF_8)
        assertTrue(mSrc.contains("android.permission.SCHEDULE_EXACT_ALARM"))
        assertFalse(mSrc.contains("android.permission.USE_EXACT_ALARM"))

        val mgrSrc = readMain("com/yiyu/app/remind/MatchResultReminderManager.kt")
        assertTrue(mgrSrc.contains("setExactAndAllowWhileIdle"))
        assertTrue(mgrSrc.contains("am.setAndAllowWhileIdle"))
        assertFalse(mgrSrc.contains("setWindow"))

        val runnerSrc = readMain("com/yiyu/app/remind/ResultReminderCheckRunner.kt")
        assertTrue(runnerSrc.contains("tryLock()"))
        assertTrue(runnerSrc.contains("60_000L"))

        val receiverSrc = readMain("com/yiyu/app/remind/MatchReminderReceiver.kt")
        assertFalse(receiverSrc.contains("ResultReminderCheckRunner"))

        val usageSrc = readMain("com/yiyu/app/ui/screens/UsagePrefsScreens.kt")
        assertTrue(usageSrc.contains("起检查"))
        assertTrue(usageSrc.contains("每 5 分钟复查一次"))
        assertTrue(usageSrc.contains("mrr_exact_tip"))
        assertTrue(usageSrc.contains("mrr_check_now"))

        val ldSrc = readMain("com/yiyu/app/ui/screens/LeagueDataScreen.kt")
        assertTrue(ldSrc.split("horizontalScroll(hScroll)").size - 1 >= 2)
        assertTrue(ldSrc.contains("NBA_STANDING_COLUMNS"))
        val iCap = ldSrc.indexOf("\"ld_nba_stand_cap\"")
        val iSim = ldSrc.indexOf("\"ld_nba_playoff_sim_entry\"")
        val iEast = ldSrc.indexOf("\"ld_nba_east\"")
        assertTrue(iCap >= 0 && iSim > iCap && iEast > iSim)
        for (bad in forbiddenWords()) assertFalse(ldSrc.contains(bad))

        val parserSrc = readMain("com/yiyu/app/data/parser/EspnParser.kt")
        val wStart = parserSrc.indexOf("TEAM_STAT_WHITELIST = listOf(")
        assertTrue(wStart >= 0)
        val wEnd = parserSrc.indexOf(")", parserSrc.indexOf("\n    )", wStart))
        val wBlock = parserSrc.substring(wStart, wEnd)
        assertEquals(9, Regex("""Triple\(""").findAll(wBlock).count())
        assertFalse(wBlock.contains("offensiveRebounds"))
    }
}
