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
import com.yiyu.app.data.NbaPlayerGameLogItem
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
        const val REG_TYPE = 2
        const val POST_TYPE = 3
        const val CAREER_YEAR = -1
    }

    var detail by mutableStateOf<NbaPlayerDetail?>(null)
        private set
    var loading by mutableStateOf(true)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    var statSeasonType by mutableIntStateOf(REG_TYPE)
        private set
    var selectedSeasonYear by mutableStateOf<Int?>(null)
        private set
    var regAvgMap by mutableStateOf<Map<Int, NbaPlayerSeasonAverages>>(emptyMap())
        private set
    var postAvgMap by mutableStateOf<Map<Int, NbaPlayerSeasonAverages>>(emptyMap())
        private set
    var regCareerAvg by mutableStateOf<NbaPlayerSeasonAverages?>(null)
        private set
    var postCareerAvg by mutableStateOf<NbaPlayerSeasonAverages?>(null)
        private set
    var currentGames by mutableStateOf<List<NbaPlayerGameLogItem>>(emptyList())
        private set
    var seasonLoading by mutableStateOf(false)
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

    val currentAvgMap: Map<Int, NbaPlayerSeasonAverages>
        get() = if (statSeasonType == REG_TYPE) regAvgMap else postAvgMap

    val displayedAverages: NbaPlayerSeasonAverages?
        get() = if (selectedSeasonYear == CAREER_YEAR) {
            if (statSeasonType == REG_TYPE) regCareerAvg else postCareerAvg
        } else {
            currentAvgMap[selectedSeasonYear] ?: (if (statSeasonType == REG_TYPE && !loadedRegMap) detail?.averages else null)
        }

    val selectedSeasonLabel: String
        get() = selectedYearLabel()

    val displayGames: List<NbaPlayerGameLogItem>
        get() = if (currentGames.isNotEmpty()) currentGames else (if (statSeasonType == REG_TYPE && !seasonLoading) detail?.recentGames.orEmpty() else currentGames)

    fun selectedYearLabel(): String {
        val y = selectedSeasonYear
        if (y == CAREER_YEAR) return "生涯"
        return if (y != null) "${y - 1}-${(y % 100).toString().padStart(2, '0')}" else displayedAverages?.seasonLabel.orEmpty()
    }

    private var dictTick by mutableIntStateOf(0)
    private val loadedShotIds = HashSet<String>()
    private var shotJob: Job? = null
    private var lastShotRange = 10
    private var shotReqSeq = 0
    private var seasonReqSeq = 0
    private var seasonJob: Job? = null
    private var loadedRegMap = false
    private var loadedPostMap = false
    private var loadedRegCareer = false
    private var loadedPostCareer = false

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

    fun refresh() {
        load(force = true)
        loadSelection(force = true)
    }

    fun refreshShots() = ensureShotsLoaded(lastShotRange, force = true)

    fun setSeasonType(type: Int) {
        if (type != REG_TYPE && type != POST_TYPE) return
        if (statSeasonType == type) return
        statSeasonType = type
        loadSelection(force = false)
    }

    fun setSeasonYear(year: Int) {
        if (year != CAREER_YEAR && year <= 0) return
        if (selectedSeasonYear == year) return
        selectedSeasonYear = year
        loadSelection(force = false)
    }

    fun retrySeason() {
        loadSelection(force = true)
    }

    private suspend fun loadAveragesMapIfNeeded(reg: Boolean, force: Boolean): Map<Int, NbaPlayerSeasonAverages> {
        if (!force) {
            if (reg && loadedRegMap) return regAvgMap
            if (!reg && loadedPostMap) return postAvgMap
        }
        val m = repo.loadPlayerSeasonAveragesMap(athleteId, reg, forceRefresh = force)
        if (reg) {
            regAvgMap = m
            loadedRegMap = true
        } else {
            postAvgMap = m
            loadedPostMap = true
        }
        return m
    }

    private suspend fun loadCareerAvgIfNeeded(reg: Boolean, force: Boolean): NbaPlayerSeasonAverages? {
        if (!force) {
            if (reg && loadedRegCareer) return regCareerAvg
            if (!reg && loadedPostCareer) return postCareerAvg
        }
        val av = repo.loadPlayerCareerAverages(athleteId, reg, forceRefresh = force)
        if (reg) {
            if (av != null) {
                regCareerAvg = av
                loadedRegCareer = true
            }
        } else {
            if (av != null) {
                postCareerAvg = av
                loadedPostCareer = true
            }
        }
        return av
    }

    private fun loadSelection(force: Boolean) {
        val seq = ++seasonReqSeq
        seasonJob?.cancel()
        seasonJob = viewModelScope.launch {
            seasonLoading = true
            try {
                val type = statSeasonType
                val map = loadAveragesMapIfNeeded(reg = type == REG_TYPE, force = force)
                if (!isActive || seq != seasonReqSeq) return@launch
                var y = selectedSeasonYear
                if (y == null || (y != CAREER_YEAR && y !in map.keys && map.isNotEmpty())) {
                    y = map.keys.maxOrNull()
                    selectedSeasonYear = y
                }
                val kw = if (type == REG_TYPE) "Regular Season" else "Postseason"
                if (y == CAREER_YEAR) {
                    loadCareerAvgIfNeeded(reg = type == REG_TYPE, force = force)
                    if (!isActive || seq != seasonReqSeq) return@launch
                }
                val gameYear = if (y == CAREER_YEAR) null else y
                val games = if (y != null) repo.loadNbaPlayerGameLogForSeason(athleteId, gameYear, force, kw) else emptyList()
                if (!isActive || seq != seasonReqSeq) return@launch
                currentGames = games
                ensureShotsLoaded(lastShotRange, force = force)
            } finally {
                if (seq == seasonReqSeq) seasonLoading = false
            }
        }
    }

    private fun shotSourceGames(): List<NbaPlayerGameLogItem> = when {
        currentGames.isNotEmpty() -> currentGames
        statSeasonType == REG_TYPE -> detail?.recentGames.orEmpty()
        else -> emptyList()
    }

    fun ensureShotsLoaded(maxGames: Int, force: Boolean = false) {
        lastShotRange = maxGames.coerceIn(1, SEASON_SHOT_RANGE)
        val seq = ++shotReqSeq
        shotJob?.cancel()

        val target = shotSourceGames().take(lastShotRange).map { it.eventId }.filter { it.isNotBlank() }.distinct()
        shotGames = target
        shotTotalTarget = target.size
        shotLoadedGames = target.count { loadedShotIds.contains(it) }
        shotLoading = target.any { !loadedShotIds.contains(it) }

        shotJob = viewModelScope.launch {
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
                                    shotLoadedGames = curTarget.count { loadedShotIds.contains(it) }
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
                ensureShotsLoaded(lastShotRange, force = false)
                if (!force) loadSelection(force = false)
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
