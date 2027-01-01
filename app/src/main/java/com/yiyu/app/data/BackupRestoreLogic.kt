package com.yiyu.app.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

const val BACKUP_APP_TAG = "yiyu-onefield"
const val BACKUP_FORMAT_VERSION = 1
const val BACKUP_MAX_BYTES = 5 * 1024 * 1024

val BACKUP_SETTINGS_KEYS: Set<String> = setOf(
    "themeMode",
    "accentIndex",
    "glassLevel",
    "motionReduced",
    "matchTeamFilter",
    "autoCheckUpdate",
    "ignoredUpdateVersionName",
    "startupTab",
    "matchDefaultSport",
    "autoApplyTeamFilter",
    "autoNearestMatchDay",
    "remindLeadMinutes",
    "homeFavSchedule",
    "matchRemindersJson",
    "recentPlayersJson",
    "recentTeamsJson",
    "followedTeamsJson",
    "followedPlayersJson",
    "recentThreadsJson",
    "homeVisibleChannelIds",
    "homeDefaultChannelId",
    "hapticsEnabled",
    "hideFinishedMatches",
    "leagueVisiblePaths",
    "leagueDefaultPath",
    "showCbaMatches",
    "showOtherLeagueMatches",
    "matchResultRemindersJson",
    "tradeAlertEnabled",
    "blockedThreadKeywordsJson",
    "threadReadProgressJson",
    "recordThreadReadPosition",
    "searchHistoryJson",
)

data class ParsedBackup(
    val exportedAtMs: Long,
    val appVersion: String,
    val settings: JsonObject,
    val savedThreads: List<SavedThreadItem>,
)

private val backupJsonParser = Json { ignoreUnknownKeys = true }

fun buildBackupJson(settings: AppSettings, saved: List<SavedThreadItem>, exportedAtMs: Long, appVersion: String): String {
    val settingsObj = JsonObject(
        mapOf(
            "themeMode" to JsonPrimitive(settings.themeMode),
            "accentIndex" to JsonPrimitive(settings.accentIndex),
            "glassLevel" to JsonPrimitive(settings.glassLevel),
            "motionReduced" to JsonPrimitive(settings.motionReduced),
            "matchTeamFilter" to JsonArray(settings.matchTeamFilter.map { JsonPrimitive(it) }),
            "autoCheckUpdate" to JsonPrimitive(settings.autoCheckUpdate),
            "ignoredUpdateVersionName" to JsonPrimitive(settings.ignoredUpdateVersionName),
            "startupTab" to JsonPrimitive(settings.startupTab),
            "matchDefaultSport" to JsonPrimitive(settings.matchDefaultSport),
            "autoApplyTeamFilter" to JsonPrimitive(settings.autoApplyTeamFilter),
            "autoNearestMatchDay" to JsonPrimitive(settings.autoNearestMatchDay),
            "remindLeadMinutes" to JsonPrimitive(settings.remindLeadMinutes),
            "homeFavSchedule" to JsonPrimitive(settings.homeFavSchedule),
            "matchRemindersJson" to JsonPrimitive(settings.matchRemindersJson),
            "recentPlayersJson" to JsonPrimitive(settings.recentPlayersJson),
            "recentTeamsJson" to JsonPrimitive(settings.recentTeamsJson),
            "followedTeamsJson" to JsonPrimitive(settings.followedTeamsJson),
            "followedPlayersJson" to JsonPrimitive(settings.followedPlayersJson),
            "recentThreadsJson" to JsonPrimitive(settings.recentThreadsJson),
            "homeVisibleChannelIds" to JsonPrimitive(settings.homeVisibleChannelIds),
            "homeDefaultChannelId" to JsonPrimitive(settings.homeDefaultChannelId),
            "hapticsEnabled" to JsonPrimitive(settings.hapticsEnabled),
            "hideFinishedMatches" to JsonPrimitive(settings.hideFinishedMatches),
            "leagueVisiblePaths" to JsonPrimitive(settings.leagueVisiblePaths),
            "leagueDefaultPath" to JsonPrimitive(settings.leagueDefaultPath),
            "showCbaMatches" to JsonPrimitive(settings.showCbaMatches),
            "showOtherLeagueMatches" to JsonPrimitive(settings.showOtherLeagueMatches),
            "matchResultRemindersJson" to JsonPrimitive(settings.matchResultRemindersJson),
            "tradeAlertEnabled" to JsonPrimitive(settings.tradeAlertEnabled),
            "blockedThreadKeywordsJson" to JsonPrimitive(settings.blockedThreadKeywordsJson),
            "threadReadProgressJson" to JsonPrimitive(settings.threadReadProgressJson),
            "recordThreadReadPosition" to JsonPrimitive(settings.recordThreadReadPosition),
            "searchHistoryJson" to JsonPrimitive(settings.searchHistoryJson),
        ),
    )
    val savedArr = JsonArray(
        saved.map { item ->
            JsonObject(
                mapOf(
                    "tid" to JsonPrimitive(item.tid),
                    "title" to JsonPrimitive(item.title),
                    "author" to JsonPrimitive(item.authorName),
                    "board" to JsonPrimitive(item.boardName),
                    "cover" to (item.coverUrl?.let { JsonPrimitive(it) } ?: JsonNull),
                    "lights" to JsonPrimitive(item.lights),
                    "reply" to JsonPrimitive(item.replyCount),
                    "created" to JsonPrimitive(item.createdAtText),
                    "savedAt" to JsonPrimitive(item.savedAtMs),
                ),
            )
        },
    )
    val root = JsonObject(
        mapOf(
            "app" to JsonPrimitive(BACKUP_APP_TAG),
            "version" to JsonPrimitive(BACKUP_FORMAT_VERSION),
            "exportedAt" to JsonPrimitive(exportedAtMs),
            "appVersion" to JsonPrimitive(appVersion),
            "settings" to settingsObj,
            "savedThreads" to savedArr,
        ),
    )
    return root.toString()
}

fun parseBackupJson(raw: String): ParsedBackup {
    if (raw.length > BACKUP_MAX_BYTES) throw IllegalArgumentException("备份文件过大（超过 5MB）")
    val root = try {
        backupJsonParser.parseToJsonElement(raw) as? JsonObject
    } catch (_: Exception) {
        null
    } ?: throw IllegalArgumentException("文件不是有效的备份 JSON")

    val tag = (root["app"] as? JsonPrimitive)?.let { if (it.isString) it.content else null }
    if (tag != BACKUP_APP_TAG) throw IllegalArgumentException("这不是一域的备份文件")
    val ver = (root["version"] as? JsonPrimitive)?.intOrNull
    if (ver != BACKUP_FORMAT_VERSION) throw IllegalArgumentException("不支持的备份版本")

    val settings = root["settings"] as? JsonObject ?: JsonObject(emptyMap())
    val savedThreads = (root["savedThreads"] as? JsonArray)?.mapNotNull { el ->
        val o = el as? JsonObject ?: return@mapNotNull null
        val tid = o.strOrNull("tid")?.trim().orEmpty()
        if (tid.isEmpty()) return@mapNotNull null
        SavedThreadItem(
            tid = tid,
            title = o.strOrNull("title") ?: "",
            authorName = o.strOrNull("author") ?: "",
            boardName = o.strOrNull("board") ?: "",
            coverUrl = o["cover"]?.let { if (it is JsonNull) null else (it as? JsonPrimitive)?.content?.trim()?.takeIf { s -> s.isNotEmpty() } },
            lights = o.intOrNull("lights") ?: 0,
            replyCount = o.intOrNull("reply") ?: 0,
            createdAtText = o.strOrNull("created") ?: "",
            savedAtMs = o.longOrNull("savedAt") ?: 0L,
        )
    } ?: emptyList()

    return ParsedBackup(
        exportedAtMs = oLong(root, "exportedAt") ?: 0L,
        appVersion = root.strOrNull("appVersion") ?: "",
        settings = settings,
        savedThreads = savedThreads,
    )
}

fun mergeSavedItems(local: List<SavedThreadItem>, backup: List<SavedThreadItem>, replace: Boolean, max: Int = 200): List<SavedThreadItem> {
    if (max <= 0) return emptyList()
    if (replace) {
        return backup.filter { it.tid.isNotBlank() }.distinctBy { it.tid }.sortedByDescending { it.savedAtMs }.take(max)
    }
    val byTid = LinkedHashMap<String, SavedThreadItem>()
    for (item in local + backup) {
        if (item.tid.isBlank()) continue
        val prev = byTid[item.tid]
        if (prev == null || item.savedAtMs >= prev.savedAtMs) byTid[item.tid] = item
    }
    return byTid.values.sortedByDescending { it.savedAtMs }.take(max)
}

fun mergeSettingsForRestore(local: AppSettings, backupSettings: JsonObject, replace: Boolean): AppSettings {
    fun strField(key: String, fallback: String): String {
        val p = backupSettings[key] as? JsonPrimitive
        return if (p != null && p.isString) p.content else fallback
    }
    fun boolField(key: String, fallback: Boolean): Boolean {
        val p = backupSettings[key] as? JsonPrimitive
        return if (p != null && !p.isString) (p.booleanOrNull ?: fallback) else fallback
    }
    fun intField(key: String, fallback: Int): Int {
        val p = backupSettings[key] as? JsonPrimitive
        return if (p != null && !p.isString) (p.intOrNull ?: fallback) else fallback
    }
    fun arrField(key: String, fallback: String): String {
        val s = strField(key, fallback)
        return if (s.isBlank() || parseArrOrNull(s) == null) fallback else s
    }
    fun objField(key: String, fallback: String): String {
        val s = strField(key, fallback)
        return if (s.isBlank() || parseObjOrNull(s) == null) fallback else s
    }

    val filterEl = backupSettings["matchTeamFilter"] as? JsonArray
    val parsedFilter = if (filterEl != null) {
        filterEl.mapNotNull { (it as? JsonPrimitive)?.let { p -> if (p.isString) p.content else null } }.toSet()
    } else {
        local.matchTeamFilter
    }

    var next = local.copy(
        themeMode = normalizeThemeMode(strField("themeMode", local.themeMode)),
        accentIndex = intField("accentIndex", local.accentIndex).coerceIn(0, 4),
        glassLevel = intField("glassLevel", local.glassLevel).coerceIn(0, 4),
        motionReduced = boolField("motionReduced", local.motionReduced),
        matchTeamFilter = parsedFilter,
        autoCheckUpdate = boolField("autoCheckUpdate", local.autoCheckUpdate),
        ignoredUpdateVersionName = strField("ignoredUpdateVersionName", local.ignoredUpdateVersionName),
        startupTab = normalizeStartupTab(strField("startupTab", local.startupTab)),
        matchDefaultSport = normalizeMatchDefaultSport(strField("matchDefaultSport", local.matchDefaultSport)),
        autoApplyTeamFilter = boolField("autoApplyTeamFilter", local.autoApplyTeamFilter),
        autoNearestMatchDay = boolField("autoNearestMatchDay", local.autoNearestMatchDay),
        remindLeadMinutes = normalizeLeadMinutes(intField("remindLeadMinutes", local.remindLeadMinutes)),
        homeFavSchedule = boolField("homeFavSchedule", local.homeFavSchedule),
        matchRemindersJson = arrField("matchRemindersJson", local.matchRemindersJson),
        recentPlayersJson = arrField("recentPlayersJson", local.recentPlayersJson),
        recentTeamsJson = arrField("recentTeamsJson", local.recentTeamsJson),
        followedTeamsJson = arrField("followedTeamsJson", local.followedTeamsJson),
        followedPlayersJson = arrField("followedPlayersJson", local.followedPlayersJson),
        recentThreadsJson = arrField("recentThreadsJson", local.recentThreadsJson),
        homeVisibleChannelIds = strField("homeVisibleChannelIds", local.homeVisibleChannelIds),
        homeDefaultChannelId = strField("homeDefaultChannelId", local.homeDefaultChannelId),
        hapticsEnabled = boolField("hapticsEnabled", local.hapticsEnabled),
        hideFinishedMatches = boolField("hideFinishedMatches", local.hideFinishedMatches),
        leagueVisiblePaths = strField("leagueVisiblePaths", local.leagueVisiblePaths),
        leagueDefaultPath = strField("leagueDefaultPath", local.leagueDefaultPath),
        showCbaMatches = boolField("showCbaMatches", local.showCbaMatches),
        showOtherLeagueMatches = boolField("showOtherLeagueMatches", local.showOtherLeagueMatches),
        matchResultRemindersJson = arrField("matchResultRemindersJson", local.matchResultRemindersJson),
        tradeAlertEnabled = boolField("tradeAlertEnabled", local.tradeAlertEnabled),
        blockedThreadKeywordsJson = arrField("blockedThreadKeywordsJson", local.blockedThreadKeywordsJson),
        threadReadProgressJson = objField("threadReadProgressJson", local.threadReadProgressJson),
        recordThreadReadPosition = boolField("recordThreadReadPosition", local.recordThreadReadPosition),
        searchHistoryJson = arrField("searchHistoryJson", local.searchHistoryJson),
    )

    val visIds = next.homeVisibleChannelIds.split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    if (visIds.isNotEmpty()) {
        val parsedVis = parseVisibleHomeChannelIds(next.homeVisibleChannelIds, visIds)
        next = next.copy(homeDefaultChannelId = resolveHomeDefaultChannelId(next.homeDefaultChannelId, parsedVis))
    }

    if (!replace) {
        val mergedFollowTeams = (decodeRecentEntries(local.followedTeamsJson) + decodeRecentEntries(strField("followedTeamsJson", local.followedTeamsJson)))
            .distinctBy { it.id }.take(50)
        val mergedFollowPlayers = (decodeRecentEntries(local.followedPlayersJson) + decodeRecentEntries(strField("followedPlayersJson", local.followedPlayersJson)))
            .distinctBy { it.id }.take(100)

        var accTeams = decodeRecentEntries(local.recentTeamsJson)
        decodeRecentEntries(strField("recentTeamsJson", local.recentTeamsJson)).asReversed().forEach { item ->
            accTeams = upsertRecent(accTeams, item, max = 50)
        }
        var accPlayers = decodeRecentEntries(local.recentPlayersJson)
        decodeRecentEntries(strField("recentPlayersJson", local.recentPlayersJson)).asReversed().forEach { item ->
            accPlayers = upsertRecent(accPlayers, item, max = 50)
        }
        var accThreads = decodeRecentThreads(local.recentThreadsJson)
        decodeRecentThreads(strField("recentThreadsJson", local.recentThreadsJson)).asReversed().forEach { item ->
            accThreads = upsertRecentThread(accThreads, item, max = 50)
        }

        val mergedSearchHistory = encodeSearchHistory(
            (decodeSearchHistory(strField("searchHistoryJson", local.searchHistoryJson)) + decodeSearchHistory(local.searchHistoryJson))
                .distinctBy { it.lowercase() },
        )

        val mergedPreReminders = mergeReminderJsonArrays(local.matchRemindersJson, strField("matchRemindersJson", local.matchRemindersJson))
        val mergedResReminders = mergeReminderJsonArrays(local.matchResultRemindersJson, strField("matchResultRemindersJson", local.matchResultRemindersJson))

        val rawProg = strField("threadReadProgressJson", local.threadReadProgressJson)
        val lProg = if (local.threadReadProgressJson.isBlank()) JsonObject(emptyMap()) else parseObjOrNull(local.threadReadProgressJson)
        val bProg = if (rawProg.isBlank()) null else parseObjOrNull(rawProg)
        val mergedProg = if (lProg != null && bProg != null) JsonObject(lProg + bProg).toString() else local.threadReadProgressJson

        val rawBlocked = strField("blockedThreadKeywordsJson", local.blockedThreadKeywordsJson)
        val lBlocked = parseStringListOrNull(local.blockedThreadKeywordsJson) ?: if (local.blockedThreadKeywordsJson.isBlank()) emptyList() else null
        val bBlocked = parseStringListOrNull(rawBlocked)
        val mergedBlocked = if (lBlocked != null && bBlocked != null) {
            JsonArray((lBlocked + bBlocked).distinct().map { JsonPrimitive(it) }).toString()
        } else {
            local.blockedThreadKeywordsJson
        }

        next = next.copy(
            followedTeamsJson = encodeRecentEntries(mergedFollowTeams),
            followedPlayersJson = encodeRecentEntries(mergedFollowPlayers),
            recentTeamsJson = encodeRecentEntries(accTeams),
            recentPlayersJson = encodeRecentEntries(accPlayers),
            recentThreadsJson = encodeRecentThreads(accThreads),
            searchHistoryJson = mergedSearchHistory,
            matchRemindersJson = mergedPreReminders,
            matchResultRemindersJson = mergedResReminders,
            threadReadProgressJson = mergedProg,
            blockedThreadKeywordsJson = mergedBlocked,
            matchTeamFilter = local.matchTeamFilter + next.matchTeamFilter,
        )
    }

    return next.copy(disclaimerAccepted = local.disclaimerAccepted)
}

private fun mergeReminderJsonArrays(localRaw: String, backupRaw: String): String {
    val lArr = if (localRaw.isBlank()) JsonArray(emptyList()) else parseArrOrNull(localRaw)
    val bArr = if (backupRaw.isBlank()) null else parseArrOrNull(backupRaw)
    if (lArr == null || bArr == null) return localRaw
    val map = LinkedHashMap<String, JsonElement>()
    var noidIdx = 0
    for (el in lArr + bArr) {
        val obj = el as? JsonObject
        val id = obj?.strOrNull("id")
        val key = if (!id.isNullOrEmpty()) id else "__noid_${noidIdx++}"
        if (!map.containsKey(key)) map[key] = el
    }
    return JsonArray(map.values.toList()).toString()
}

private fun JsonObject.strOrNull(key: String): String? =
    (this[key] as? JsonPrimitive)?.let { if (it.isString) it.content else null }

private fun JsonObject.intOrNull(key: String): Int? =
    (this[key] as? JsonPrimitive)?.let { p -> p.intOrNull ?: (if (!p.isString) p.content.toIntOrNull() else null) }

private fun JsonObject.longOrNull(key: String): Long? =
    (this[key] as? JsonPrimitive)?.let { p -> p.longOrNull ?: (if (!p.isString) p.content.toLongOrNull() else null) }

private fun oLong(o: JsonObject, key: String): Long? = o.longOrNull(key)

private fun parseArrOrNull(s: String): JsonArray? =
    try { backupJsonParser.parseToJsonElement(s) as? JsonArray } catch (_: Exception) { null }

private fun parseObjOrNull(s: String): JsonObject? =
    try { backupJsonParser.parseToJsonElement(s) as? JsonObject } catch (_: Exception) { null }

private fun parseStringListOrNull(s: String): List<String>? {
    val arr = parseArrOrNull(s) ?: return null
    return arr.mapNotNull { (it as? JsonPrimitive)?.let { p -> if (p.isString) p.content else null } }
}
