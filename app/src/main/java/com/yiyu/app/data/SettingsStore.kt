package com.yiyu.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

const val DEFAULT_THEME_MODE = "system"
private val VALID_THEME_MODES = setOf("system", "light", "dark")
private val VALID_STARTUP_TABS = setOf("home", "match", "data", "zone", "me", "last")
private val VALID_LAST_MAIN_TABS = setOf("home", "match", "data", "zone", "me")
private val VALID_MATCH_DEFAULT_SPORTS = setOf("all", "remember", "basket", "football", "esport")
private val VALID_MATCH_LAST_SPORTS = setOf("all", "basket", "football", "esport")
private val VALID_LEAD_MINUTES = setOf(15, 30, 60)

private val settingsJson = Json { ignoreUnknownKeys = true }

fun normalizeThemeMode(raw: String?): String =
    if (raw in VALID_THEME_MODES) raw!! else DEFAULT_THEME_MODE

fun normalizeTradeAssetRefreshHours(v: Int): Int = if (v in setOf(0, 6, 12, 24)) v else 12

fun normalizeStartupTab(raw: String?): String = if (raw in VALID_STARTUP_TABS) raw!! else "home"

fun normalizeLastMainTab(raw: String?): String = if (raw in VALID_LAST_MAIN_TABS) raw!! else "home"

fun normalizeMatchDefaultSport(raw: String?): String = if (raw in VALID_MATCH_DEFAULT_SPORTS) raw!! else "all"

fun normalizeLastMatchSport(raw: String?): String = if (raw in VALID_MATCH_LAST_SPORTS) raw!! else "all"

fun normalizeLeadMinutes(v: Int): Int = if (v in VALID_LEAD_MINUTES) v else 15

fun parseVisibleHomeChannelIds(
    raw: String,
    allIds: List<String>,
    defaultIds: List<String> = allIds.filterNot { it == "follow" },
): List<String> {
    if (raw.isBlank()) return defaultIds
    val seen = LinkedHashSet<String>()
    for (part in raw.split(',')) {
        val t = part.trim()
        if (t.isNotEmpty() && t in allIds) seen.add(t)
    }
    return if (seen.isEmpty()) defaultIds else seen.toList()
}

fun resolveHomeDefaultChannelId(defaultId: String, visibleIds: List<String>): String =
    if (defaultId in visibleIds) defaultId else (visibleIds.firstOrNull() ?: defaultId)

fun toggleHomeChannelVisible(raw: String, channelId: String, allIds: List<String>): Pair<String, Boolean> {
    if (channelId !in allIds) return raw to false
    val cur = parseVisibleHomeChannelIds(raw, allIds)
    if (channelId in cur) {
        if (cur.size <= 1) return raw to false
        val next = cur.filterNot { it == channelId }
        return next.joinToString(",") to true
    }
    val next = (cur + channelId).sortedBy { allIds.indexOf(it) }
    return next.joinToString(",") to true
}

fun moveHomeVisibleChannel(raw: String, channelId: String, delta: Int, allIds: List<String>): String {
    if (delta != -1 && delta != 1) return raw
    val cur = parseVisibleHomeChannelIds(raw, allIds).toMutableList()
    val idx = cur.indexOf(channelId)
    if (idx < 0) return cur.joinToString(",")
    val target = idx + delta
    if (target !in cur.indices) return cur.joinToString(",")
    val tmp = cur[idx]
    cur[idx] = cur[target]
    cur[target] = tmp
    return cur.joinToString(",")
}

@Serializable
data class RecentEntry(val id: String = "", val name: String = "", val logoUrl: String? = null)

fun upsertRecent(list: List<RecentEntry>, item: RecentEntry, max: Int = 8): List<RecentEntry> {
    if (item.id.isBlank()) return list
    if (max <= 0) return emptyList()
    return (listOf(item) + list.filter { it.id != item.id && it.id.isNotBlank() }).take(max)
}

fun encodeRecentEntries(list: List<RecentEntry>): String =
    runCatching { settingsJson.encodeToString(list) }.getOrDefault("[]")

fun decodeRecentEntries(raw: String?): List<RecentEntry> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching { settingsJson.decodeFromString<List<RecentEntry>>(raw) }.getOrDefault(emptyList())
}

@Serializable
data class RecentThreadEntry(
    val tid: String = "",
    val title: String = "",
    val boardName: String = "",
    val coverUrl: String? = null,
    val viewedAtMs: Long = 0L,
)

fun encodeRecentThreads(list: List<RecentThreadEntry>): String =
    runCatching { settingsJson.encodeToString(list) }.getOrDefault("[]")

fun decodeRecentThreads(raw: String?): List<RecentThreadEntry> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching { settingsJson.decodeFromString<List<RecentThreadEntry>>(raw) }.getOrDefault(emptyList())
}

fun upsertRecentThread(list: List<RecentThreadEntry>, item: RecentThreadEntry, max: Int = 50): List<RecentThreadEntry> {
    if (item.tid.isBlank()) return list
    if (max <= 0) return emptyList()
    return (listOf(item) + list.filter { it.tid != item.tid && it.tid.isNotBlank() }).take(max)
}

fun toggleFollowEntry(list: List<RecentEntry>, item: RecentEntry, max: Int): Pair<List<RecentEntry>, String> {
    if (item.id.isBlank() || item.name.isBlank()) return list to "ignored"
    if (list.any { it.id == item.id }) {
        return list.filter { it.id != item.id } to "removed"
    }
    if (max <= 0 || list.size >= max) return list to "limit"
    return (listOf(item) + list.filter { it.id != item.id }).take(max) to "added"
}

data class AppSettings(
    val themeMode: String = DEFAULT_THEME_MODE,
    val accentIndex: Int = 0,
    val glassLevel: Int = 2,
    val motionReduced: Boolean = false,
    val disclaimerAccepted: Boolean = false,
    val matchTeamFilter: Set<String> = emptySet(),
    val autoCheckUpdate: Boolean = true,
    val ignoredUpdateVersionName: String = "",
    val startupTab: String = "home",
    val lastMainTab: String = "home",
    val matchDefaultSport: String = "all",
    val lastMatchSport: String = "all",
    val autoApplyTeamFilter: Boolean = true,
    val autoNearestMatchDay: Boolean = false,
    val remindLeadMinutes: Int = 15,
    val homeFavSchedule: Boolean = true,
    val matchRemindersJson: String = "",
    val recentPlayersJson: String = "",
    val recentTeamsJson: String = "",
    val followedTeamsJson: String = "",
    val followedPlayersJson: String = "",
    val recentThreadsJson: String = "",
    val remindPermGuideShown: Boolean = false,
    val homeVisibleChannelIds: String = "",
    val homeDefaultChannelId: String = "recommend",
    val hapticsEnabled: Boolean = true,
    val hideFinishedMatches: Boolean = false,
    val leagueVisiblePaths: String = "",
    val leagueDefaultPath: String = "",
    val showCbaMatches: Boolean = true,
    val showOtherLeagueMatches: Boolean = true,
    val matchResultRemindersJson: String = "",
    val tradeAlertEnabled: Boolean = false,
    val tradeAlertSeenJson: String = "",
    val tradeAlertLastCheckMs: Long = 0L,
    val blockedThreadKeywordsJson: String = "",
    val threadReadProgressJson: String = "",
    val recordThreadReadPosition: Boolean = true,
    val searchHistoryJson: String = "",
    val shamsAlertEnabled: Boolean = false,
    val shamsAlertSeenJson: String = "",
    val shamsAlertPendingJson: String = "",
    val shamsQuietEnabled: Boolean = false,
    val shamsQuietStartMin: Int = 1380,
    val shamsQuietEndMin: Int = 480,
    val tradeAssetRefreshHours: Int = 12,
)

class SettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("hujrs_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun read(): AppSettings = AppSettings(
        themeMode = normalizeThemeMode(prefs.getString("themeMode", DEFAULT_THEME_MODE)),
        accentIndex = prefs.getInt("accentIndex", 0).coerceIn(0, 4),
        glassLevel = prefs.getInt("glassLevel", 2).coerceIn(0, 4),
        motionReduced = prefs.getBoolean("motionReduced", false),
        disclaimerAccepted = prefs.getBoolean("disclaimerAccepted", false),
        matchTeamFilter = prefs.getStringSet("matchTeamFilter", emptySet())?.toSet() ?: emptySet(),
        autoCheckUpdate = prefs.getBoolean("autoCheckUpdate", true),
        ignoredUpdateVersionName = prefs.getString("ignoredUpdateVersionName", "") ?: "",
        startupTab = normalizeStartupTab(prefs.getString("startupTab", "home")),
        lastMainTab = normalizeLastMainTab(prefs.getString("lastMainTab", "home")),
        matchDefaultSport = normalizeMatchDefaultSport(prefs.getString("matchDefaultSport", "all")),
        lastMatchSport = normalizeLastMatchSport(prefs.getString("lastMatchSport", "all")),
        autoApplyTeamFilter = prefs.getBoolean("autoApplyTeamFilter", true),
        autoNearestMatchDay = prefs.getBoolean("autoNearestMatchDay", false),
        remindLeadMinutes = normalizeLeadMinutes(prefs.getInt("remindLeadMinutes", 15)),
        homeFavSchedule = prefs.getBoolean("homeFavSchedule", true),
        matchRemindersJson = prefs.getString("matchRemindersJson", "") ?: "",
        recentPlayersJson = prefs.getString("recentPlayersJson", "") ?: "",
        recentTeamsJson = prefs.getString("recentTeamsJson", "") ?: "",
        followedTeamsJson = prefs.getString("followedTeamsJson", "") ?: "",
        followedPlayersJson = prefs.getString("followedPlayersJson", "") ?: "",
        recentThreadsJson = prefs.getString("recentThreadsJson", "") ?: "",
        remindPermGuideShown = prefs.getBoolean("remindPermGuideShown", false),
        homeVisibleChannelIds = prefs.getString("homeVisibleChannelIds", "") ?: "",
        homeDefaultChannelId = prefs.getString("homeDefaultChannelId", "recommend") ?: "recommend",
        hapticsEnabled = prefs.getBoolean("hapticsEnabled", true),
        hideFinishedMatches = prefs.getBoolean("hideFinishedMatches", false),
        leagueVisiblePaths = prefs.getString("leagueVisiblePaths", "") ?: "",
        leagueDefaultPath = prefs.getString("leagueDefaultPath", "") ?: "",
        showCbaMatches = prefs.getBoolean("showCbaMatches", true),
        showOtherLeagueMatches = prefs.getBoolean("showOtherLeagueMatches", true),
        matchResultRemindersJson = prefs.getString("matchResultRemindersJson", "") ?: "",
        tradeAlertEnabled = prefs.getBoolean("tradeAlertEnabled", false),
        tradeAlertSeenJson = prefs.getString("tradeAlertSeenJson", "") ?: "",
        tradeAlertLastCheckMs = prefs.getLong("tradeAlertLastCheckMs", 0L),
        blockedThreadKeywordsJson = prefs.getString("blockedThreadKeywordsJson", "") ?: "",
        threadReadProgressJson = prefs.getString("threadReadProgressJson", "") ?: "",
        searchHistoryJson = prefs.getString("searchHistoryJson", "") ?: "",
        shamsAlertEnabled = prefs.getBoolean("shamsAlertEnabled", false),
        shamsAlertSeenJson = prefs.getString("shamsAlertSeenJson", "") ?: "",
        shamsAlertPendingJson = prefs.getString("shamsAlertPendingJson", "") ?: "",
        shamsQuietEnabled = prefs.getBoolean("shamsQuietEnabled", false),
        shamsQuietStartMin = prefs.getInt("shamsQuietStartMin", 1380),
        shamsQuietEndMin = prefs.getInt("shamsQuietEndMin", 480),
        tradeAssetRefreshHours = prefs.getInt("tradeAssetRefreshHours", 12),
        recordThreadReadPosition = prefs.getBoolean("recordThreadReadPosition", true),
    )

    private fun update(block: (AppSettings) -> AppSettings) {
        val next = block(_settings.value)
        _settings.value = next
        prefs.edit()
            .putString("themeMode", next.themeMode)
            .putInt("accentIndex", next.accentIndex)
            .putInt("glassLevel", next.glassLevel)
            .putBoolean("motionReduced", next.motionReduced)
            .putBoolean("disclaimerAccepted", next.disclaimerAccepted)
            .putStringSet("matchTeamFilter", next.matchTeamFilter.toSet())
            .putBoolean("autoCheckUpdate", next.autoCheckUpdate)
            .putString("ignoredUpdateVersionName", next.ignoredUpdateVersionName)
            .putString("startupTab", next.startupTab)
            .putString("lastMainTab", next.lastMainTab)
            .putString("matchDefaultSport", next.matchDefaultSport)
            .putString("lastMatchSport", next.lastMatchSport)
            .putBoolean("autoApplyTeamFilter", next.autoApplyTeamFilter)
            .putBoolean("autoNearestMatchDay", next.autoNearestMatchDay)
            .putInt("remindLeadMinutes", next.remindLeadMinutes)
            .putBoolean("homeFavSchedule", next.homeFavSchedule)
            .putString("matchRemindersJson", next.matchRemindersJson)
            .putString("recentPlayersJson", next.recentPlayersJson)
            .putString("recentTeamsJson", next.recentTeamsJson)
            .putString("followedTeamsJson", next.followedTeamsJson)
            .putString("followedPlayersJson", next.followedPlayersJson)
            .putString("recentThreadsJson", next.recentThreadsJson)
            .putBoolean("remindPermGuideShown", next.remindPermGuideShown)
            .putString("homeVisibleChannelIds", next.homeVisibleChannelIds)
            .putString("homeDefaultChannelId", next.homeDefaultChannelId)
            .putBoolean("hapticsEnabled", next.hapticsEnabled)
            .putBoolean("hideFinishedMatches", next.hideFinishedMatches)
            .putString("leagueVisiblePaths", next.leagueVisiblePaths)
            .putString("leagueDefaultPath", next.leagueDefaultPath)
            .putBoolean("showCbaMatches", next.showCbaMatches)
            .putBoolean("showOtherLeagueMatches", next.showOtherLeagueMatches)
            .putString("matchResultRemindersJson", next.matchResultRemindersJson)
            .putBoolean("tradeAlertEnabled", next.tradeAlertEnabled)
            .putString("tradeAlertSeenJson", next.tradeAlertSeenJson)
            .putLong("tradeAlertLastCheckMs", next.tradeAlertLastCheckMs)
            .putString("blockedThreadKeywordsJson", next.blockedThreadKeywordsJson)
            .putString("threadReadProgressJson", next.threadReadProgressJson)
            .putBoolean("recordThreadReadPosition", next.recordThreadReadPosition)
            .putString("searchHistoryJson", next.searchHistoryJson)
            .putBoolean("shamsAlertEnabled", next.shamsAlertEnabled)
            .putString("shamsAlertSeenJson", next.shamsAlertSeenJson)
            .putString("shamsAlertPendingJson", next.shamsAlertPendingJson)
            .putBoolean("shamsQuietEnabled", next.shamsQuietEnabled)
            .putInt("shamsQuietStartMin", next.shamsQuietStartMin)
            .putInt("shamsQuietEndMin", next.shamsQuietEndMin)
            .putInt("tradeAssetRefreshHours", next.tradeAssetRefreshHours)
            .apply()
    }

    fun setThemeMode(mode: String) {
        if (mode in VALID_THEME_MODES) update { it.copy(themeMode = mode) }
    }
    fun setAccentIndex(index: Int) = update { it.copy(accentIndex = index.coerceIn(0, 4)) }
    fun setGlassLevel(level: Int) = update { it.copy(glassLevel = level.coerceIn(0, 4)) }
    fun setMotionReduced(reduced: Boolean) = update { it.copy(motionReduced = reduced) }
    fun setHapticsEnabled(enabled: Boolean) = update { it.copy(hapticsEnabled = enabled) }
    fun setHideFinishedMatches(enabled: Boolean) = update { it.copy(hideFinishedMatches = enabled) }
    fun setMatchTeamFilter(keys: Set<String>) = update { it.copy(matchTeamFilter = keys.toSet()) }
    fun acceptDisclaimer() = update { it.copy(disclaimerAccepted = true) }
    fun setAutoCheckUpdate(enabled: Boolean) = update { it.copy(autoCheckUpdate = enabled) }
    fun ignoreUpdateVersionName(versionName: String) = update { it.copy(ignoredUpdateVersionName = versionName) }

    fun setStartupTab(value: String) = update { it.copy(startupTab = normalizeStartupTab(value)) }
    fun setLastMainTab(value: String) = update { it.copy(lastMainTab = normalizeLastMainTab(value)) }
    fun setMatchDefaultSport(value: String) = update { it.copy(matchDefaultSport = normalizeMatchDefaultSport(value)) }
    fun setLastMatchSport(value: String) = update { it.copy(lastMatchSport = normalizeLastMatchSport(value)) }
    fun setAutoApplyTeamFilter(enabled: Boolean) = update { it.copy(autoApplyTeamFilter = enabled) }
    fun setAutoNearestMatchDay(enabled: Boolean) = update { it.copy(autoNearestMatchDay = enabled) }
    fun setRemindLeadMinutes(value: Int) = update { it.copy(remindLeadMinutes = normalizeLeadMinutes(value)) }
    fun setHomeFavSchedule(enabled: Boolean) = update { it.copy(homeFavSchedule = enabled) }
    fun setMatchRemindersJson(value: String) = update { it.copy(matchRemindersJson = value) }
    fun setMatchResultRemindersJson(value: String) = update { it.copy(matchResultRemindersJson = value) }
    fun setTradeAlertEnabled(enabled: Boolean) = update { it.copy(tradeAlertEnabled = enabled) }
    fun setTradeAlertSeenJson(value: String) = update { it.copy(tradeAlertSeenJson = value) }
    fun setTradeAlertLastCheckMs(value: Long) = update { it.copy(tradeAlertLastCheckMs = value) }
    fun setShamsAlertEnabled(v: Boolean) = update { it.copy(shamsAlertEnabled = v) }
    fun setShamsAlertSeenJson(v: String) = update { it.copy(shamsAlertSeenJson = v) }
    fun setShamsAlertPendingJson(v: String) = update { it.copy(shamsAlertPendingJson = v) }
    fun setShamsQuiet(enabled: Boolean, startMin: Int, endMin: Int) = update {
        it.copy(
            shamsQuietEnabled = enabled,
            shamsQuietStartMin = startMin.coerceIn(0, 1439),
            shamsQuietEndMin = endMin.coerceIn(0, 1439),
        )
    }
    fun setTradeAssetRefreshHours(hours: Int) = update { it.copy(tradeAssetRefreshHours = normalizeTradeAssetRefreshHours(hours)) }

    fun setRemindPermGuideShown(shown: Boolean = true) = update { it.copy(remindPermGuideShown = shown) }

    fun addBlockedThreadKeyword(rawWord: String): Boolean {
        var ok = false
        update { cur ->
            val (nextList, added) = addBlockedKeywordToList(decodeBlockedThreadKeywords(cur.blockedThreadKeywordsJson), rawWord)
            ok = added
            if (!added) cur else cur.copy(blockedThreadKeywordsJson = encodeBlockedThreadKeywords(nextList))
        }
        return ok
    }

    fun removeBlockedThreadKeyword(word: String) = update { cur ->
        cur.copy(blockedThreadKeywordsJson = encodeBlockedThreadKeywords(removeBlockedKeywordFromList(decodeBlockedThreadKeywords(cur.blockedThreadKeywordsJson), word)))
    }

    fun clearBlockedThreadKeywords() = update { it.copy(blockedThreadKeywordsJson = "[]") }

    fun setRecordThreadReadPosition(enabled: Boolean) = update {
        it.copy(
            recordThreadReadPosition = enabled,
            threadReadProgressJson = if (enabled) it.threadReadProgressJson else "",
        )
    }

    fun recordThreadReadPage(tid: String, page: Int) {
        if (!_settings.value.recordThreadReadPosition) return
        val nowMs = System.currentTimeMillis()
        update { cur ->
            val map = decodeThreadReadProgress(cur.threadReadProgressJson)
            val existing = map[tid]
            if (!shouldWriteReadProgress(existing?.page, page)) return@update cur
            if (existing != null && existing.page == page && nowMs - existing.updatedAtMs < 5 * 60_000L) return@update cur
            val nextMap = putThreadReadProgress(map, tid, page, nowMs)
            val encoded = encodeThreadReadProgress(nextMap)
            if (encoded == cur.threadReadProgressJson) cur else cur.copy(threadReadProgressJson = encoded)
        }
    }

    fun recordSearchQuery(raw: String): Boolean {
        val q = raw.trim()
        if (q.isEmpty() || q.length > MAX_SEARCH_KEYWORD_LENGTH) return false
        var changed = false
        update { cur ->
            val curList = decodeSearchHistory(cur.searchHistoryJson)
            val next = putSearchHistory(curList, q)
            if (next == curList) {
                cur
            } else {
                changed = true
                cur.copy(searchHistoryJson = encodeSearchHistory(next))
            }
        }
        return changed
    }

    fun removeSearchHistoryItem(word: String) = update { cur ->
        cur.copy(searchHistoryJson = encodeSearchHistory(removeSearchHistory(decodeSearchHistory(cur.searchHistoryJson), word)))
    }

    fun clearSearchHistory() = update { cur ->
        if (cur.searchHistoryJson.isBlank() || cur.searchHistoryJson.trim() == "[]") cur
        else cur.copy(searchHistoryJson = "")
    }

    private fun homeChannelPoolIds(): List<String> = AppRepository.HOME_CHANNELS.map { it.id }

    fun toggleHomeChannel(channelId: String): Boolean {
        val s = _settings.value
        val allIds = homeChannelPoolIds()
        val (newRaw, ok) = toggleHomeChannelVisible(s.homeVisibleChannelIds, channelId, allIds)
        if (!ok) return false
        val newVis = parseVisibleHomeChannelIds(newRaw, allIds)
        update { cur ->
            cur.copy(
                homeVisibleChannelIds = newRaw,
                homeDefaultChannelId = resolveHomeDefaultChannelId(cur.homeDefaultChannelId, newVis),
            )
        }
        return true
    }

    fun moveHomeChannel(channelId: String, delta: Int) = update {
        it.copy(homeVisibleChannelIds = moveHomeVisibleChannel(it.homeVisibleChannelIds, channelId, delta, homeChannelPoolIds()))
    }

    fun setHomeDefaultChannel(channelId: String) {
        val vis = parseVisibleHomeChannelIds(_settings.value.homeVisibleChannelIds, homeChannelPoolIds())
        if (channelId in vis) update { it.copy(homeDefaultChannelId = channelId) }
    }

    fun resetHomeChannels() = update { it.copy(homeVisibleChannelIds = "", homeDefaultChannelId = "recommend") }

    fun toggleLeagueVisiblePath(path: String): Boolean {
        val s = _settings.value
        val allPaths = LEAGUE_MAIN_PATHS
        val (newRaw, ok) = toggleVisibleLeaguePath(s.leagueVisiblePaths, path, allPaths)
        if (!ok) return false
        val newVis = parseLeagueOrderAndVisible(newRaw, allPaths)
        update { cur ->
            cur.copy(
                leagueVisiblePaths = newRaw,
                leagueDefaultPath = resolveLeagueDefaultPath(cur.leagueDefaultPath, newVis),
            )
        }
        return true
    }

    fun moveLeagueVisiblePath(path: String, delta: Int) = update {
        it.copy(leagueVisiblePaths = moveVisibleLeaguePath(it.leagueVisiblePaths, path, delta, LEAGUE_MAIN_PATHS))
    }

    fun setLeagueDefaultPath(path: String) {
        val vis = parseLeagueOrderAndVisible(_settings.value.leagueVisiblePaths, LEAGUE_MAIN_PATHS)
        if (path in vis) update { it.copy(leagueDefaultPath = path) }
    }

    fun setShowCbaMatches(enabled: Boolean) = update { it.copy(showCbaMatches = enabled) }
    fun setShowOtherLeagueMatches(enabled: Boolean) = update { it.copy(showOtherLeagueMatches = enabled) }

    fun resetLeagueDisplay() = update {
        it.copy(leagueVisiblePaths = "", leagueDefaultPath = "", showCbaMatches = true, showOtherLeagueMatches = true)
    }

    fun recentPlayers(): List<RecentEntry> = decodeRecentEntries(_settings.value.recentPlayersJson)
    fun recentTeams(): List<RecentEntry> = decodeRecentEntries(_settings.value.recentTeamsJson)

    fun recordRecentPlayer(id: String, name: String, logoUrl: String? = null) {
        if (id.isBlank()) return
        update { s ->
            val existingLogo = decodeRecentEntries(s.recentPlayersJson).firstOrNull { it.id == id }?.logoUrl
            val cleanLogo = logoUrl?.takeIf { it.isNotBlank() } ?: existingLogo
            s.copy(recentPlayersJson = encodeRecentEntries(upsertRecent(decodeRecentEntries(s.recentPlayersJson), RecentEntry(id = id, name = name, logoUrl = cleanLogo))))
        }
    }

    fun recordRecentTeam(id: String, name: String, logoUrl: String?) {
        if (id.isBlank()) return
        update { s ->
            s.copy(recentTeamsJson = encodeRecentEntries(upsertRecent(decodeRecentEntries(s.recentTeamsJson), RecentEntry(id = id, name = name, logoUrl = logoUrl))))
        }
    }

    fun clearRecentPlayers() = update { it.copy(recentPlayersJson = "[]") }
    fun clearRecentTeams() = update { it.copy(recentTeamsJson = "[]") }

    fun toggleFollowTeam(id: String, name: String, logoUrl: String?): String {
        val (newList, status) = toggleFollowEntry(decodeRecentEntries(_settings.value.followedTeamsJson), RecentEntry(id, name, logoUrl), max = 50)
        update { it.copy(followedTeamsJson = encodeRecentEntries(newList)) }
        return status
    }

    fun removeFollowTeam(id: String) {
        update { s -> s.copy(followedTeamsJson = encodeRecentEntries(decodeRecentEntries(s.followedTeamsJson).filter { it.id != id })) }
    }

    fun toggleFollowPlayer(id: String, name: String, logoUrl: String?): String {
        val (newList, status) = toggleFollowEntry(decodeRecentEntries(_settings.value.followedPlayersJson), RecentEntry(id, name, logoUrl), max = 100)
        update { it.copy(followedPlayersJson = encodeRecentEntries(newList)) }
        return status
    }

    fun removeFollowPlayer(id: String) {
        update { s -> s.copy(followedPlayersJson = encodeRecentEntries(decodeRecentEntries(s.followedPlayersJson).filter { it.id != id })) }
    }

    fun recordRecentThread(tid: String, title: String, boardName: String, coverUrl: String?) {
        if (tid.isBlank()) return
        update { s ->
            val existingCover = decodeRecentThreads(s.recentThreadsJson).firstOrNull { it.tid == tid }?.coverUrl
            val cleanCover = coverUrl?.takeIf { it.isNotBlank() } ?: existingCover
            s.copy(
                recentThreadsJson = encodeRecentThreads(
                    upsertRecentThread(
                        decodeRecentThreads(s.recentThreadsJson),
                        RecentThreadEntry(tid = tid, title = title, boardName = boardName, coverUrl = cleanCover, viewedAtMs = System.currentTimeMillis()),
                        max = 50,
                    ),
                ),
            )
        }
    }

    fun clearRecentThreads() = update { it.copy(recentThreadsJson = "[]") }

    fun clearAllRecent() = update {
        it.copy(recentTeamsJson = "[]", recentPlayersJson = "[]", recentThreadsJson = "[]")
    }

    fun importBackupSettings(next: AppSettings) = update { cur -> next.copy(disclaimerAccepted = cur.disclaimerAccepted) }
}
