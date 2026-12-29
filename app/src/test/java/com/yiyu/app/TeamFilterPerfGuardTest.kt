package com.yiyu.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TeamFilterPerfGuardTest {

    private fun src(rel: String): String {
        val baseDir = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }
        return File(baseDir, rel).readText(Charsets.UTF_8)
    }

    @Test
    fun loadAllMatchesHasResultSnapshotAndNonBlockingPeek() {
        val repo = src("com/yiyu/app/data/AppRepository.kt")
        assertTrue(repo.contains("private const val ALL_MATCHES_RESULT_TTL_MS: Long = 5 * 60_000L"))

        val fnStart = repo.indexOf("suspend fun loadAllMatches(")
        val fnEnd = repo.indexOf("private fun ", fnStart)
        val body = repo.substring(fnStart, if (fnEnd > fnStart) fnEnd else fnStart + 2500)
        assertTrue(body.contains("if (!forceRefresh) {"))
        assertTrue(body.contains("memoryGet<List<MatchItem>>(\"all_matches_parsed_result\", ALL_MATCHES_RESULT_TTL_MS)"))
        assertTrue(body.contains("memoryPut(\"all_matches_parsed_result\", distinct)"))

        val peekStart = repo.indexOf("fun peekAllMatchesMemory()")
        assertTrue(peekStart > 0)
        assertFalse(repo.substring(peekStart - 10, peekStart).contains("suspend"))
        val peekBody = repo.substring(peekStart, peekStart + 220)
        assertFalse(peekBody.contains("httpGet("))
        assertFalse(peekBody.contains("loadScheduleRaw("))
        assertFalse(peekBody.contains("diskCache"))
        assertTrue(repo.contains("prewarmTeamLogos(distinct)"))
        assertTrue(repo.contains("TeamLogoCache.warm(appContext, entries, refreshExisting = false)"))
        val cache = src("com/yiyu/app/data/TeamLogoCache.kt")
        assertTrue(cache.contains("LruCache<String, Bitmap>(MAX_BYTES)"))
        assertTrue(cache.contains("SingletonImageLoader.get(appContext).execute("))
        assertTrue(cache.contains("old.sameAs(bmp)"))
        assertTrue(cache.contains("fun getBitmap("))
    }

    @Test
    fun teamFilterViewModelPrefillsSynchronouslyAndSkipsRedundantAssign() {
        val vm = src("com/yiyu/app/ui/state/TeamFilterViewModel.kt")
        assertTrue(vm.contains("MutableStateFlow<List<MatchItem>>(repo.peekAllMatchesMemory())"))
        assertTrue(vm.contains("MutableStateFlow(_matches.value.isEmpty())"))
        assertTrue(vm.contains("fun load(force: Boolean = false)"))
        assertTrue(vm.contains("repo.loadAllMatches(forceRefresh = force)"))
        assertTrue(vm.contains("list != _matches.value"))
        assertFalse(vm.contains("forceRefresh = _matches.value.isNotEmpty()"))
    }

    @Test
    fun routePushGuardAndCapsulePressSpecPreserved() {
        val appRoot = src("com/yiyu/app/AppRoot.kt")
        assertTrue(appRoot.contains("if (backStack.lastOrNull() !is TeamFilterRoute) backStack.add(TeamFilterRoute)"))
        assertFalse(appRoot.contains("backStack.add(TeamFilterRoute),"))

        val routes = src("com/yiyu/app/ui/navigation/Routes.kt")
        assertTrue(routes.contains("data object TeamFilterRoute : YiyuNavRoute"))

        val screen = src("com/yiyu/app/ui/screens/TeamFilterScreen.kt")
        assertTrue(screen.contains("transitionSettled"))
        assertTrue(screen.contains("if (settings.motionReduced)"))
        assertTrue(screen.contains("delay(380L)"))
        assertTrue(screen.contains("!transitionSettled || (loading && groups.isEmpty())"))
        assertTrue(screen.contains("TeamLogoCache.getBitmap"))
        assertTrue(screen.contains("TeamLogoCache.warm(context, logoEntries, refreshExisting = true)"))
        assertTrue(screen.contains("pressScaleFeedback"))
        assertTrue(screen.contains("item(key = \"tf_loading\""))
        assertFalse(screen.contains("material3"))
        assertFalse(screen.contains("虎扑"))
        assertFalse(screen.contains("ESPN"))
    }
}
