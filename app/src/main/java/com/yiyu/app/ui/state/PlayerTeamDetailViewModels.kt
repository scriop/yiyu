package com.yiyu.app.ui.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yiyu.app.data.AppRepository
import com.yiyu.app.data.EspnEvent
import com.yiyu.app.data.LeagueStandingRow
import com.yiyu.app.data.NbaPlayerDetail
import com.yiyu.app.data.NbaPlayerSeasonAverages
import com.yiyu.app.data.NbaRosterPlayer
import com.yiyu.app.data.ShotPoint
import com.yiyu.app.data.TeamDirectory
import com.yiyu.app.data.TeamSeasonLeaders
import com.yiyu.app.data.TeamSeasonProfileStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PlayerDetailViewModel(
    private val repo: AppRepository,
    val athleteId: String,
) : ViewModel() {
    companion object {
        const val SEASON_SHOT_RANGE = 100
    }
    var detail by mutableStateOf<NbaPlayerDetail?>(null)
        private set
    var loading by mutableStateOf(true)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    var shotPointsByGame by mutableStateOf<Map<String, List<ShotPoint>>>(emptyMap())
        private set
    var shotGames by mutableStateOf<List<String>>(emptyList())
        private set
    var shotLoading by mutableStateOf(false)
        private set
    var shotLoadedGames by mutableIntStateOf(0)
        private set
    var shotTotalTarget by mutableIntStateOf(0)
        private set

    private var dictTick by mutableIntStateOf(0)
    private val loadedShotIds = HashSet<String>()
    private var shotJob: Job? = null
    private var lastShotRange = 10
    private var shotReqSeq = 0

    init {
        load(force = false)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (repo.playerNameDictionary.needsHupuStatsSync()) {
                    repo.syncNbaPlayerNamesFromHupuStats(force = false)
                    dictTick++
                }
            } catch (_: Exception) {
            }
        }
    }

    fun refresh() = load(force = true)

    fun refreshShots() = ensureShotsLoaded(lastShotRange, force = true)

    fun ensureShotsLoaded(maxGames: Int, force: Boolean = false) {
        val d = detail ?: return
        lastShotRange = maxGames.coerceIn(1, SEASON_SHOT_RANGE)
        val seq = ++shotReqSeq
        shotJob?.cancel()

        val syncTarget = if (maxGames <= 20) {
            d.recentGames.take(maxGames).map { it.eventId }.filter { it.isNotBlank() }.distinct()
        } else {
            emptyList()
        }
        if (maxGames <= 20) {
            shotGames = syncTarget
            shotTotalTarget = syncTarget.size
            shotLoadedGames = syncTarget.count { loadedShotIds.contains(it) }
        }

        shotJob = viewModelScope.launch {
            val target = if (maxGames > 20) {
                shotLoading = true
                val logEvents = runCatching {
                    repo.loadNbaPlayerSeasonGameLog(athleteId, forceRefresh = force)
                }.getOrDefault(emptyList())
                if (!isActive || seq != shotReqSeq) return@launch
                val ids = logEvents.map { it.eventId }.filter { it.isNotBlank() }.distinct()
                if (ids.isNotEmpty()) ids else d.recentGames.map { it.eventId }.filter { it.isNotBlank() }.distinct()
            } else {
                syncTarget
            }
            if (!isActive || seq != shotReqSeq) return@launch
            shotGames = target
            shotTotalTarget = target.size
            shotLoadedGames = target.count { loadedShotIds.contains(it) }
            if (target.isEmpty()) {
                shotLoading = false
                shotLoadedGames = 0
                return@launch
            }

            try {
                val pending = if (force) target else target.filter { !loadedShotIds.contains(it) }
                if (pending.isEmpty()) {
                    shotLoading = false
                    return@launch
                }
                shotLoading = true
                for (batch in pending.chunked(5)) {
                    if (!isActive || seq != shotReqSeq) break
                    coroutineScope {
                        batch.map { eid ->
                            async {
                                val pts = runCatching {
                                    repo.loadPlayerShotPoints(athleteId, eid, forceRefresh = force)
                                }.getOrDefault(emptyList())
                                if (isActive && seq == shotReqSeq) {
                                    shotPointsByGame = shotPointsByGame + (eid to pts)
                                    loadedShotIds.add(eid)
                                    val curTarget = shotGames
                                    val done = curTarget.count { loadedShotIds.contains(it) }
                                    shotLoadedGames = done
                                    shotLoading = done < curTarget.size
                                }
                            }
                        }.awaitAll()
                    }
                }
            } finally {
                if (isActive && seq == shotReqSeq) {
                    val curTarget = shotGames
                    shotLoadedGames = curTarget.count { loadedShotIds.contains(it) }
                    shotLoading = false
                }
            }
        }
    }

    private fun load(force: Boolean) {
        viewModelScope.launch {
            loading = true
            error = null
            val d = repo.loadNbaPlayerDetail(athleteId, forceRefresh = force)
            if (!isActive) return@launch
            loading = false
            if (d != null) {
                detail = d
                error = null
                d.profile?.let { p ->
                    repo.settingsStore.recordRecentPlayer(athleteId, displayName(p.nameEn).ifBlank { p.nameEn }, p.headshotUrl.orEmpty().ifBlank { "https://a.espncdn.com/i/headshots/nba/players/full/$athleteId.png" })
                }
                ensureShotsLoaded(if (force) lastShotRange else 10, force = force)
            } else if (detail == null) {
                error = "球员数据加载失败，请稍后重试"
            }
        }
    }

    fun displayName(en: String): String {
        dictTick
        return repo.playerCnFor(en)?.takeIf { it.isNotBlank() } ?: en
    }
}

class TeamDetailViewModel(
    private val repo: AppRepository,
    val espnTeamId: String,
    val nameCn: String,
    val logoUrl: String?,
) : ViewModel() {
    var roster by mutableStateOf<List<NbaRosterPlayer>>(emptyList())
        private set
    var standing by mutableStateOf<LeagueStandingRow?>(null)
        private set
    var leagueStandings by mutableStateOf<List<LeagueStandingRow>>(emptyList())
        private set
    var schedule by mutableStateOf<List<EspnEvent>>(emptyList())
        private set
    var selectedTab by mutableIntStateOf(0)
        private set
    var loading by mutableStateOf(true)
        private set

    var coachName by mutableStateOf("")
        private set
    var divisionLabel by mutableStateOf("")
        private set
    var teamColorHex by mutableStateOf("")
        private set
    var seasonLeaders by mutableStateOf<TeamSeasonLeaders?>(null)
        private set
    var teamProfile by mutableStateOf<TeamSeasonProfileStats?>(null)
        private set
    var playerAverages by mutableStateOf<Map<String, NbaPlayerSeasonAverages>>(emptyMap())
        private set
    var playerAvgLoading by mutableStateOf(false)
        private set

    private var teamAbbr by mutableStateOf("")
    private var pendingJobs = 0
    private var dictTick by mutableIntStateOf(0)
    private var playerAvgJob: Job? = null
    private var playerAveragesInitialized = false
    private var rosterNameSyncStarted = false

    init {
        if (nameCn.isNotBlank()) {
            repo.settingsStore.recordRecentTeam(espnTeamId, nameCn, logoUrl)
        }
        load(force = false)
    }

    fun selectTab(i: Int) {
        selectedTab = i.coerceIn(0, 3)
        if (selectedTab == 2) ensurePlayerAveragesLoaded()
    }

    fun refresh() = load(force = true)

    private fun jobDone() {
        pendingJobs = (pendingJobs - 1).coerceAtLeast(0)
        loading = pendingJobs > 0
    }

    private fun resolvedTeamKey(): String? =
        standing?.teamKey?.takeIf { it.startsWith("nba:") }
            ?: teamAbbr.takeIf { it.isNotBlank() }?.let { "nba:$it" }

    private fun updateTeamColorHex() {
        val key = resolvedTeamKey()
        teamColorHex = TeamDirectory.colorHexPairForKey(key)?.first.orEmpty()
    }

    private fun load(force: Boolean) {
        pendingJobs = 5
        loading = true

        viewModelScope.launch {
            val b = runCatching { repo.loadTeamRosterBundle(espnTeamId, forceRefresh = force) }.getOrDefault(null)
            if (!isActive) return@launch
            try {
                if (b != null) {
                    if (b.players.isNotEmpty()) roster = b.players
                    if (b.coachName.isNotBlank()) coachName = b.coachName
                    if (b.divisionLabel.isNotBlank()) divisionLabel = b.divisionLabel
                    if (b.abbr.isNotBlank()) teamAbbr = b.abbr
                    updateTeamColorHex()
                }
            } finally {
                jobDone()
            }
            if (isActive && selectedTab == 2) {
                ensurePlayerAveragesLoaded(force = force)
            } else if (isActive && force && playerAverages.isNotEmpty()) {
                ensurePlayerAveragesLoaded(force = true)
            }
            if (isActive) launchRosterNameSync(force = force)
        }
        viewModelScope.launch {
            val all = runCatching {
                repo.loadLeagueStandingsList("basketball/nba", forceRefresh = force)
            }.getOrDefault(emptyList())
            if (!isActive) return@launch
            if (all.isNotEmpty()) {
                leagueStandings = all
                val st = all.firstOrNull { it.espnTeamId == espnTeamId }
                if (st != null) standing = st
            }
            updateTeamColorHex()
            jobDone()
        }
        viewModelScope.launch {
            val sc = runCatching { repo.loadNbaTeamSchedule(espnTeamId, forceRefresh = force) }.getOrDefault(emptyList())
            if (!isActive) return@launch
            if (sc.isNotEmpty() || schedule.isEmpty()) schedule = sc
            jobDone()
        }
        viewModelScope.launch {
            val s = runCatching { repo.loadSingleTeamSeasonLeaders(espnTeamId, forceRefresh = force) }.getOrDefault(null)
            if (!isActive) return@launch
            if (s != null && (!s.isEmpty || seasonLeaders == null)) seasonLeaders = s
            jobDone()
        }
        viewModelScope.launch {
            val p = runCatching { repo.loadSingleTeamSeasonProfile(espnTeamId, forceRefresh = force) }.getOrDefault(null)
            if (!isActive) return@launch
            if (p != null && (p.avgPoints != null || teamProfile == null)) teamProfile = p
            jobDone()
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (repo.playerNameDictionary.needsHupuStatsSync()) {
                    repo.syncNbaPlayerNamesFromHupuStats(force = false)
                    dictTick++
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun launchRosterNameSync(force: Boolean) {
        if (rosterNameSyncStarted && !force) return
        val teamKey = resolvedTeamKey() ?: return
        if (TeamDirectory.hupuSlugForNbaKey(teamKey) == null) return
        rosterNameSyncStarted = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (!repo.needsTeamRosterNameSync(teamKey)) return@launch
                val parsed = runCatching { repo.fetchHupuTeamRosterCnMap(teamKey) }.getOrDefault(emptyMap())
                if (parsed.isNotEmpty() && isActive) {
                    repo.mergePlayerNameEntries(parsed)
                    repo.markTeamRosterNamesSynced(teamKey)
                    dictTick++
                }
            } catch (_: Exception) {
            }
        }
    }

    fun ensurePlayerAveragesLoaded(force: Boolean = false) {
        val currentRoster = roster.filter { it.athleteId.isNotBlank() }
        if (currentRoster.isEmpty()) return
        if (!force && playerAveragesInitialized) return
        if (playerAvgJob?.isActive == true) {
            if (!force) return
            playerAvgJob?.cancel()
        }
        playerAveragesInitialized = true
        playerAvgJob = viewModelScope.launch {
            playerAvgLoading = true
            try {
                val cachedMap = withContext(Dispatchers.IO) {
                    val m = HashMap<String, NbaPlayerSeasonAverages>()
                    for (p in currentRoster) {
                        val c = repo.readCachedPlayerSeasonAverages(p.athleteId, includeAnyAge = !force)
                        if (c != null && c.stats.isNotEmpty()) m[p.athleteId] = c
                    }
                    m
                }
                if (!isActive) return@launch
                playerAverages = if (force) cachedMap else (playerAverages + cachedMap)
                val toFetch = if (force) {
                    currentRoster
                } else {
                    currentRoster.filter { !cachedMap.containsKey(it.athleteId) && !playerAverages.containsKey(it.athleteId) }
                }
                for (batch in toFetch.chunked(4)) {
                    coroutineScope {
                        batch.map { p ->
                            async {
                                val avg = runCatching {
                                    repo.loadPlayerSeasonAverages(p.athleteId, forceRefresh = force)
                                }.getOrDefault(NbaPlayerSeasonAverages())
                                if (isActive && avg.stats.isNotEmpty()) {
                                    playerAverages = playerAverages + (p.athleteId to avg)
                                }
                            }
                        }.awaitAll()
                    }
                }
            } finally {
                playerAvgLoading = false
            }
        }
    }

    fun playerDisplayName(en: String): String {
        dictTick
        return repo.playerCnFor(en)?.takeIf { it.isNotBlank() } ?: en
    }
}
