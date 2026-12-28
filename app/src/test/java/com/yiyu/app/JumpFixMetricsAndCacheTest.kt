package com.yiyu.app

import com.yiyu.app.data.DiskCache
import com.yiyu.app.data.PreGameProbCache
import com.yiyu.app.data.PregameProb
import com.yiyu.app.data.SkeletonMetrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class JumpFixMetricsAndCacheTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun skeletonMetricsMatchRealCardFormulas() {
        assertEquals(472f, SkeletonMetrics.leadersShellHeightDp(), 0f)
        assertEquals(501.5f, SkeletonMetrics.seasonProfHeightDp(), 0f)
        assertEquals(396f, SkeletonMetrics.lastFiveCompareHeightDp(), 0f)
        assertEquals(850.5f, SkeletonMetrics.nbaStandingHeightDp(), 0f)
        assertEquals(854.5f, SkeletonMetrics.leagueStandingHeightDp(20), 0f)
        assertEquals(774.5f, SkeletonMetrics.leagueStandingHeightDp(18), 0f)

        assertEquals(20, SkeletonMetrics.expectedLeagueRows("soccer/eng.1"))
        assertEquals(20, SkeletonMetrics.expectedLeagueRows("soccer/esp.1"))
        assertEquals(18, SkeletonMetrics.expectedLeagueRows("soccer/ger.1"))
        assertEquals(20, SkeletonMetrics.expectedLeagueRows("soccer/ita.1"))
        assertEquals(36, SkeletonMetrics.expectedLeagueRows("soccer/uefa.champions"))
        assertEquals(20, SkeletonMetrics.expectedLeagueRows("soccer/unknown"))

        assertEquals(190f, SkeletonMetrics.teamTripleHeightDp(), 0f)
        assertEquals(202f, SkeletonMetrics.teamSixGridHeightDp(), 0f)
        assertEquals(274f, SkeletonMetrics.teamLast5HeightDp(), 0f)
        assertEquals(706.5f, SkeletonMetrics.teamRosterHeightDp(15), 0f)
        assertEquals(563f, SkeletonMetrics.matchBoxHeightDp(12), 0f)

        assertEquals(34f, SkeletonMetrics.matchBoxHeightDp(13) - SkeletonMetrics.matchBoxHeightDp(12), 0f)
        assertEquals(44f, SkeletonMetrics.teamRosterHeightDp(16) - SkeletonMetrics.teamRosterHeightDp(15), 0f)
        assertEquals(40f, SkeletonMetrics.leagueStandingHeightDp(21) - SkeletonMetrics.leagueStandingHeightDp(20), 0f)
    }

    @Test
    fun preGameProbCacheRoundTripNullSafetyAndStaleFallback() {
        val disk = DiskCache(tempFolder.root)
        var now = 1_700_000_000_000L
        val cache = PreGameProbCache(disk) { now }

        cache.write("m1", PregameProb(58.2, 41.8))
        assertEquals(PregameProb(58.2, 41.8), cache.readCachedOrStale("m1"))

        cache.write("m1", null)
        assertEquals(PregameProb(58.2, 41.8), cache.readCachedOrStale("m1"))

        cache.write("m1", PregameProb(-5.0, 105.0))
        assertEquals(PregameProb(58.2, 41.8), cache.readCachedOrStale("m1"))
        cache.write("m_bad", PregameProb(Double.NaN, 50.0))
        assertNull(cache.readCachedOrStale("m_bad"))
        cache.write("m_over", PregameProb(105.0, 50.0))
        assertNull(cache.readCachedOrStale("m_over"))
        cache.write("m_neg", PregameProb(50.0, -1.0))
        assertNull(cache.readCachedOrStale("m_neg"))

        disk.write(PreGameProbCache.KEY_PREFIX + "corrupt", "{broken-json", now)
        assertNull(cache.readCachedOrStale("corrupt"))

        now += PreGameProbCache.TTL_MS + 60_000L
        assertEquals(PregameProb(58.2, 41.8), cache.readCachedOrStale("m1"))
    }

    @Test
    fun newDataFilesArePureJvm() {
        val baseDir = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }
        for (name in listOf("PreGameProbCache.kt", "SkeletonMetrics.kt")) {
            val src = File(baseDir, "com/yiyu/app/data/$name").readText(Charsets.UTF_8)
            assertFalse(src.contains("import android."))
            assertFalse(src.contains("import androidx."))
        }
        assertTrue(SkeletonMetrics.expectedLeagueRows("basketball/nba") == 20)
    }
}
