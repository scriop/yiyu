package com.yiyu.app

import com.yiyu.app.data.AppSettings
import com.yiyu.app.data.BACKUP_APP_TAG
import com.yiyu.app.data.BACKUP_MAX_BYTES
import com.yiyu.app.data.BACKUP_SETTINGS_KEYS
import com.yiyu.app.data.DiskCache
import com.yiyu.app.data.PLAYER_NICKNAME_RULES
import com.yiyu.app.data.PlayerSearchCandidate
import com.yiyu.app.data.SavedThreadItem
import com.yiyu.app.data.SavedThreadsStore
import com.yiyu.app.data.SearchDirectLogic
import com.yiyu.app.data.buildBackupJson
import com.yiyu.app.data.decodeRecentEntries
import com.yiyu.app.data.decodeRecentThreads
import com.yiyu.app.data.decodeSearchHistory
import com.yiyu.app.data.encodeRecentEntries
import com.yiyu.app.data.encodeSearchHistory
import com.yiyu.app.data.mergeSavedItems
import com.yiyu.app.data.mergeSettingsForRestore
import com.yiyu.app.data.parseBackupJson
import java.io.File
import java.nio.file.Files
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class Tier1BackupNicknameShortcutTest {

    private fun readProjectFile(rel: String): String {
        val f = listOf(File(rel), File("app/$rel"), File("../$rel")).firstOrNull { it.isFile }
        assertNotNull("file not found: $rel", f)
        return f!!.readText(Charsets.UTF_8)
    }

    private fun cand(id: String, cn: String, en: String, team: String = "湖人") =
        PlayerSearchCandidate(athleteId = id, nameEn = en, nameCn = cn, teamName = team, ptsText = "25.0", headshotUrl = null)

    private fun samplePool() = listOf(
        cand("60", "卢卡·东契奇", "Luka Dončić"),
        cand("10", "安东尼·戴维斯", "Anthony Davis"),
        cand("20", "科怀·伦纳德", "Kawhi Leonard", "快船"),
        cand("30", "勒布朗·詹姆斯", "LeBron James"),
        cand("40", "斯蒂芬·库里", "Stephen Curry", "勇士"),
        cand("61", "布拉德利·比尔", "Bradley Beal", "太阳"),
    )

    @Test
    fun nicknameSearchDirectHitsAndDedupRules() {
        assertEquals(47, PLAYER_NICKNAME_RULES.size)
        val pool = samplePool()

        val thick = SearchDirectLogic.searchPlayers("浓眉", pool, 5)
        assertEquals("10", thick.first().athleteId)
        assertEquals("浓眉", thick.first().matchedNickname)

        val ad = SearchDirectLogic.searchPlayers("AD", pool, 5)
        assertEquals("10", ad.first().athleteId)
        assertEquals("AD", ad.first().matchedNickname)
        assertEquals(1, ad.count { it.athleteId == "10" })

        val adLower = SearchDirectLogic.searchPlayers("ad", pool, 5)
        assertEquals("10", adLower.first().athleteId)
        assertEquals("AD", adLower.first().matchedNickname)

        val nameOnly = SearchDirectLogic.searchPlayers("戴维斯", pool, 5)
        assertEquals(listOf("10"), nameOnly.map { it.athleteId })
        assertEquals("", nameOnly.first().matchedNickname)

        val kawhi = SearchDirectLogic.searchPlayers("小卡", pool, 5)
        assertEquals(listOf("20"), kawhi.map { it.athleteId })
        assertEquals("小卡", kawhi.first().matchedNickname)

        val bothHit = SearchDirectLogic.searchPlayers("勒布朗", pool, 5)
        assertEquals(1, bothHit.count { it.athleteId == "30" })

        val lbj = SearchDirectLogic.searchPlayers("LBJ", pool, 5)
        assertEquals("30", lbj.first().athleteId)
        assertEquals("LBJ", lbj.first().matchedNickname)

        assertEquals(1, SearchDirectLogic.searchPlayers("老詹", pool, 1).size)
        assertTrue(SearchDirectLogic.searchPlayers("老詹", pool, 0).isEmpty())
        assertTrue(SearchDirectLogic.searchPlayers("", pool, 5).isEmpty())
        assertTrue(SearchDirectLogic.searchPlayers("   ", pool, 5).isEmpty())
    }

    private fun sampleSaved(tid: String, savedAt: Long, cover: String? = null) =
        SavedThreadItem(
            tid = tid,
            title = "标题$tid",
            authorName = "作者",
            boardName = "湖人",
            coverUrl = cover,
            lights = 12,
            replyCount = 34,
            createdAtText = "12-30",
            savedAtMs = savedAt,
        )

    private fun sampleSettings() = AppSettings(
        themeMode = "light",
        accentIndex = 3,
        glassLevel = 1,
        motionReduced = true,
        disclaimerAccepted = false,
        matchTeamFilter = setOf("NBA|湖人"),
        startupTab = "match",
        remindLeadMinutes = 30,
        followedTeamsJson = encodeRecentEntries(listOf(com.yiyu.app.data.RecentEntry(id = "nba:LAL", name = "湖人"))),
        followedPlayersJson = encodeRecentEntries(listOf(com.yiyu.app.data.RecentEntry(id = "10", name = "安东尼·戴维斯"))),
        recentTeamsJson = encodeRecentEntries(listOf(com.yiyu.app.data.RecentEntry(id = "nba:LAL", name = "湖人"))),
        recentPlayersJson = encodeRecentEntries(listOf(com.yiyu.app.data.RecentEntry(id = "10", name = "AD"))),
        recentThreadsJson = "[]",
        searchHistoryJson = encodeSearchHistory(listOf("湖人", "浓眉")),
        blockedThreadKeywordsJson = "[\"广告词\"]",
        threadReadProgressJson = "{\"111\":{\"page\":2,\"updatedAtMs\":10}}",
        matchRemindersJson = "[{\"id\":\"r1\",\"title\":\"A\"}]",
    )

    @Test
    fun backupRoundTripWhitelistAndDisclaimerNeverRestored() {
        val s = sampleSettings()
        val saved = listOf(sampleSaved("t1", 100L), sampleSaved("t2", 200L, "https://example.com/c.jpg"))
        val raw = buildBackupJson(s, saved, exportedAtMs = 123456789L, appVersion = "v1.1.1")
        val parsed = parseBackupJson(raw)

        assertEquals(123456789L, parsed.exportedAtMs)
        assertEquals("v1.1.1", parsed.appVersion)
        assertEquals(saved, parsed.savedThreads)
        assertEquals(BACKUP_SETTINGS_KEYS, parsed.settings.keys)
        assertEquals(33, parsed.settings.size)
        for (forbiddenKey in listOf("disclaimerAccepted", "lastMainTab", "lastMatchSport", "tradeAlertSeenJson", "tradeAlertLastCheckMs", "remindPermGuideShown")) {
            assertFalse(parsed.settings.containsKey(forbiddenKey))
        }
        assertTrue(parsed.settings["matchTeamFilter"] is JsonArray)

        val localFalse = s.copy(disclaimerAccepted = false, lastMainTab = "me", remindPermGuideShown = true)
        val backupTrue = s.copy(disclaimerAccepted = true)
        val bTrue = parseBackupJson(buildBackupJson(backupTrue, emptyList(), 1L, "v1"))
        assertFalse(mergeSettingsForRestore(localFalse, bTrue.settings, replace = true).disclaimerAccepted)
        assertFalse(mergeSettingsForRestore(localFalse, bTrue.settings, replace = false).disclaimerAccepted)
        assertEquals("me", mergeSettingsForRestore(localFalse, bTrue.settings, replace = true).lastMainTab)
        assertTrue(mergeSettingsForRestore(localFalse, bTrue.settings, replace = true).remindPermGuideShown)

        val localTrue = s.copy(disclaimerAccepted = true)
        val bFalse = parseBackupJson(buildBackupJson(s.copy(disclaimerAccepted = false), emptyList(), 1L, "v1"))
        assertTrue(mergeSettingsForRestore(localTrue, bFalse.settings, replace = true).disclaimerAccepted)
        assertTrue(mergeSettingsForRestore(localTrue, bFalse.settings, replace = false).disclaimerAccepted)

        val restoredReplace = mergeSettingsForRestore(localFalse, parsed.settings, replace = true)
        assertEquals("light", restoredReplace.themeMode)
        assertEquals(3, restoredReplace.accentIndex)
        assertTrue("NBA|湖人" in restoredReplace.matchTeamFilter)
    }

    @Test
    fun backupInvalidInputsThrowIllegalArgument() {
        fun expectIae(block: () -> Unit) {
            try {
                block()
                fail("expected IllegalArgumentException")
            } catch (_: IllegalArgumentException) {
            }
        }
        val good = buildBackupJson(sampleSettings(), listOf(sampleSaved("1", 1L)), 1L, "v1")
        expectIae { parseBackupJson("x".repeat(BACKUP_MAX_BYTES + 1)) }
        expectIae { parseBackupJson("not-json{{{") }
        expectIae { parseBackupJson("[]") }

        val root = Json.parseToJsonElement(good).jsonObject
        expectIae { parseBackupJson(JsonObject(root + ("app" to JsonPrimitive("other"))).toString()) }
        expectIae { parseBackupJson(JsonObject(root + ("version" to JsonPrimitive(99))).toString()) }
        assertEquals(BACKUP_APP_TAG, root["app"]!!.jsonPrimitive.content)
    }

    @Test
    fun mergeAndReplaceSavedAndSettingsBehaveAsSpecified() {
        val localSaved = listOf(sampleSaved("A", 100L), sampleSaved("B", 200L))
        val backSaved = listOf(sampleSaved("A", 300L), sampleSaved("C", 400L))

        val merged = mergeSavedItems(localSaved, backSaved, replace = false, max = 200)
        assertEquals(3, merged.size)
        assertEquals(300L, merged.first { it.tid == "A" }.savedAtMs)
        assertEquals(listOf("C", "A", "B"), merged.map { it.tid })

        val replaced = mergeSavedItems(localSaved, backSaved, replace = true, max = 200)
        assertEquals(setOf("A", "C"), replaced.map { it.tid }.toSet())

        val manyLocal = (1..210).map { sampleSaved("id$it", it.toLong()) }
        val manyBack = (100..310).map { sampleSaved("id$it", (it + 1000).toLong()) }
        assertEquals(200, mergeSavedItems(manyLocal, manyBack, replace = false, max = 200).size)
        assertEquals(200, mergeSavedItems(manyLocal, manyBack, replace = true, max = 200).size)

        val localTeams = (0 until 45).map { com.yiyu.app.data.RecentEntry(id = "t$it", name = "队$it") }
        val backTeams = (30 until 60).map { com.yiyu.app.data.RecentEntry(id = "t$it", name = "队$it") }
        val localPlayers = (0 until 90).map { com.yiyu.app.data.RecentEntry(id = "p$it", name = "员$it") }
        val backPlayers = (80 until 110).map { com.yiyu.app.data.RecentEntry(id = "p$it", name = "员$it") }
        val local = sampleSettings().copy(
            followedTeamsJson = encodeRecentEntries(localTeams),
            followedPlayersJson = encodeRecentEntries(localPlayers),
            searchHistoryJson = encodeSearchHistory((0 until 15).map { "词$it" }),
            matchTeamFilter = setOf("NBA|湖人"),
        )
        val back = sampleSettings().copy(
            followedTeamsJson = encodeRecentEntries(backTeams),
            followedPlayersJson = encodeRecentEntries(backPlayers),
            recentTeamsJson = encodeRecentEntries(listOf(com.yiyu.app.data.RecentEntry(id = "tNew", name = "新队"))),
            searchHistoryJson = encodeSearchHistory((10 until 25).map { "词$it" }),
            matchTeamFilter = setOf("NBA|勇士"),
            matchRemindersJson = "[{\"id\":\"r1\",\"tag\":\"backup\"},{\"id\":\"r2\"}]",
            threadReadProgressJson = "{\"222\":{\"page\":3}}",
            blockedThreadKeywordsJson = "[\"广告词\",\"新词\"]",
        )
        val bObj = parseBackupJson(buildBackupJson(back, emptyList(), 1L, "v1")).settings

        val mergeOut = mergeSettingsForRestore(local, bObj, replace = false)
        assertEquals(50, decodeRecentEntries(mergeOut.followedTeamsJson).size)
        assertEquals(100, decodeRecentEntries(mergeOut.followedPlayersJson).size)
        assertEquals(20, decodeSearchHistory(mergeOut.searchHistoryJson).size)
        assertEquals(setOf("NBA|湖人", "NBA|勇士"), mergeOut.matchTeamFilter)
        assertTrue(decodeRecentEntries(mergeOut.recentTeamsJson).any { it.id == "tNew" })

        val mArr = Json.parseToJsonElement(mergeOut.matchRemindersJson).jsonArray
        assertEquals(2, mArr.size)
        assertEquals("A", mArr[0].jsonObject["title"]!!.jsonPrimitive.content)

        val progObj = Json.parseToJsonElement(mergeOut.threadReadProgressJson).jsonObject
        assertTrue("111" in progObj && "222" in progObj)
        assertEquals(listOf("广告词", "新词"), Json.parseToJsonElement(mergeOut.blockedThreadKeywordsJson).jsonArray.map { it.jsonPrimitive.content })

        val replaceOut = mergeSettingsForRestore(local, bObj, replace = true)
        assertEquals(setOf("NBA|勇士"), replaceOut.matchTeamFilter)
        assertEquals(decodeRecentEntries(back.followedTeamsJson).map { it.id }.toSet(), decodeRecentEntries(replaceOut.followedTeamsJson).map { it.id }.toSet())

        val normalized = mergeSettingsForRestore(
            local,
            JsonObject(
                mapOf(
                    "themeMode" to JsonPrimitive("weird"),
                    "accentIndex" to JsonPrimitive(99),
                    "glassLevel" to JsonPrimitive(-5),
                    "remindLeadMinutes" to JsonPrimitive(99),
                    "startupTab" to JsonPrimitive("nope"),
                    "matchDefaultSport" to JsonPrimitive("nope"),
                ),
            ),
            replace = true,
        )
        assertEquals("system", normalized.themeMode)
        assertEquals(4, normalized.accentIndex)
        assertEquals(0, normalized.glassLevel)
        assertEquals(15, normalized.remindLeadMinutes)
        assertEquals("home", normalized.startupTab)
        assertEquals("all", normalized.matchDefaultSport)
    }

    @Test
    fun badEmbeddedJsonFallsBackToLocalWithoutCrashing() {
        val local = sampleSettings()
        val badSettings = JsonObject(
            mapOf(
                "followedTeamsJson" to JsonPrimitive("{broken json"),
                "recentPlayersJson" to JsonPrimitive("123"),
                "searchHistoryJson" to JsonPrimitive(""),
                "matchRemindersJson" to JsonPrimitive("not array"),
                "threadReadProgressJson" to JsonPrimitive("[1,2]"),
            ),
        )
        val out = mergeSettingsForRestore(local, badSettings, replace = true)
        assertEquals(local.followedTeamsJson, out.followedTeamsJson)
        assertEquals(local.recentPlayersJson, out.recentPlayersJson)
        assertEquals(local.searchHistoryJson, out.searchHistoryJson)
        assertEquals(local.matchRemindersJson, out.matchRemindersJson)
        assertEquals(local.threadReadProgressJson, out.threadReadProgressJson)

        val mergeBadReminders = mergeSettingsForRestore(
            local.copy(matchRemindersJson = "{\"not\":\"array\"}"),
            JsonObject(mapOf("matchRemindersJson" to JsonPrimitive("[{\"id\":\"x\"}]"))),
            replace = false,
        )
        assertEquals("{\"not\":\"array\"}", mergeBadReminders.matchRemindersJson)
    }

    @Test
    fun savedStoreSyncSnapshotAndImportPersistImmediately() {
        val dir = Files.createTempDirectory("yiyu_saved_tier1").toFile()
        try {
            val cache = DiskCache(dir)
            val seed = listOf(sampleSaved("seed1", 100L))
            cache.write(SavedThreadsStore.KEY, com.yiyu.app.data.savedItemsToJson(seed))

            val store1 = SavedThreadsStore(cache)
            val snap = store1.snapshotForBackup()
            assertEquals(listOf("seed1"), snap.map { it.tid })

            store1.importItems(listOf(sampleSaved("imp1", 200L), sampleSaved("seed1", 300L)), replace = false)
            val store2 = SavedThreadsStore(DiskCache(dir))
            val snap2 = store2.snapshotForBackup()
            assertEquals(listOf("seed1", "imp1"), snap2.map { it.tid })
            assertEquals(300L, snap2.first { it.tid == "seed1" }.savedAtMs)

            store1.importItems(listOf(sampleSaved("only", 500L)), replace = true)
            assertEquals(listOf("only"), store1.snapshotForBackup().map { it.tid })
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun sourceAndResourceGuardsForTier1Features() {
        val badImports = listOf("import and" + "roid.", "import and" + "roidx.", "import java." + "time", "import or" + "g.json")
        for (path in listOf(
            "app/src/main/java/com/yiyu/app/data/BackupRestoreLogic.kt",
            "app/src/main/java/com/yiyu/app/data/PlayerNicknameLogic.kt",
        )) {
            val content = if (File(path).isFile) File(path).readText(Charsets.UTF_8) else readProjectFile(path.removePrefix("app/"))
            for (b in badImports) assertFalse("$path contains $b", content.contains(b))
        }

        val meSrc = readProjectFile("app/src/main/java/com/yiyu/app/ui/screens/MeScreen.kt")
        val gsStart = meSrc.indexOf("item(key = \"group_storage\"")
        val gsEnd = meSrc.indexOf("item(key = \"group_about\"", gsStart)
        assertTrue(gsStart >= 0 && gsEnd > gsStart)
        val gsBlock = meSrc.substring(gsStart, gsEnd)
        val iBackup = gsBlock.indexOf("me_backup_restore")
        val iClean = gsBlock.indexOf("me_data_cleanup")
        assertTrue(iBackup >= 0 && iClean > iBackup)
        assertEquals(2, gsBlock.split(".glassCard(20.dp)").size - 1)

        val shortcutsXml = readProjectFile("app/src/main/res/xml/shortcuts.xml")
        for (id in listOf("match", "search", "trade", "injuries")) {
            assertTrue(shortcutsXml.contains("shortcutId=\"$id\""))
            assertTrue(shortcutsXml.contains("yiyu://shortcut/$id\""))
        }
        assertEquals(4, Regex("<shortcut\\s").findAll(shortcutsXml).count())

        val manifest = readProjectFile("app/src/main/AndroidManifest.xml")
        assertTrue(manifest.contains("and" + "roid.app.shortcuts"))
        assertTrue(manifest.contains("SCHEDULE_EXACT_ALARM"))
        assertFalse(manifest.contains("USE_EXACT_ALARM"))

        val appRoot = readProjectFile("app/src/main/java/com/yiyu/app/AppRoot.kt")
        assertEquals(17, appRoot.split("transition = if (reduceMotion) NavTransitions.None else detailExpansion").size - 1)
        assertTrue(appRoot.contains("entry<BackupRestoreRoute>(transition = if (reduceMotion) NavTransitions.None else detailExpansion)"))
        val injIdx = appRoot.indexOf("entry<InjuriesHubRoute> {")
        assertTrue(injIdx >= 0)
        val injNext = appRoot.indexOf("entry<", injIdx + 10).let { if (it < 0) appRoot.length else it }
        assertFalse(appRoot.substring(injIdx, injNext).contains("detailExpansion"))
        assertTrue(appRoot.contains("transition = if (reduceMotion) NavTransitions.None else detailExpansion"))
    }
}
