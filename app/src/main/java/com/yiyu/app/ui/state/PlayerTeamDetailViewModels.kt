package com.yiyu.app.ui.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yiyu.app.data.AppRepository
import com.yiyu.app.data.EspnEvent
import com.yiyu.app.data.FeedItem
import com.yiyu.app.data.LeagueStandingRow
import com.yiyu.app.data.NbaPlayerCareerSeason
import com.yiyu.app.data.NbaPlayerDetail
import com.yiyu.app.data.NbaPlayerGameLogItem
import com.yiyu.app.data.NbaPlayerProfile
import com.yiyu.app.data.NbaPlayerSeasonAverages
import com.yiyu.app.data.NbaRosterPlayer
import com.yiyu.app.data.PlayerTeamExtraLogic
import com.yiyu.app.data.ShotPoint
import com.yiyu.app.data.TeamHistoryLiveLogic
import com.yiyu.app.data.TeamNewsLogic
import com.yiyu.app.data.parser.EspnParser
import com.yiyu.app.data.TeamDirectory
import com.yiyu.app.data.TeamSeasonLeaders
import com.yiyu.app.data.TeamSeasonProfileStats
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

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

    var detail by mutableStateOf<NbaPlayerDetail?>(repo.peekCachedNbaPlayerDetail(athleteId))
        private set
    var loading by mutableStateOf(detail == null)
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

    val currentSeasonYear: Int = EspnParser.nbaSeasonYearFor(System.currentTimeMillis())

    var heatYear by mutableIntStateOf(currentSeasonYear)
        private set
    var heatStageType by mutableIntStateOf(REG_TYPE)
        private set
    var heatData by mutableStateOf<PlayerTeamExtraLogic.ShootHeatmapData?>(null)
        private set
    var heatLoading by mutableStateOf(false)
        private set
    private var heatReqSeq = 0
    private var heatJob: Job? = null
    private var heatLoadedKey: String? = null
    private var heatLoadingKey: String? = null
    private var contractsLoadedOnce = false
    private var awardsLoadedOnce = false

    var selectedTab by mutableIntStateOf(0)
        private set

    var dataYear by mutableIntStateOf(currentSeasonYear)
        private set
    var dataStageType by mutableIntStateOf(REG_TYPE)
        private set
    var dataBasic by mutableStateOf<List<PlayerTeamExtraLogic.HupuStatQuota>>(emptyList())
        private set
    var dataAdvanced by mutableStateOf<List<PlayerTeamExtraLogic.HupuStatQuota>>(emptyList())
        private set
    var dataGames by mutableStateOf<List<NbaPlayerGameLogItem>>(emptyList())
        private set
    var dataLoading by mutableStateOf(false)
        private set
    var dataGamesLoading by mutableStateOf(false)
        private set

    private var dataStatsReqSeq = 0
    private var dataStatsRawJson: String? = null
    private var dataStatsYearLoaded: Int? = null
    private var dataGamesReqSeq = 0
    private var dataGamesLoadedKey: String? = null
    private val dataGamesMemCache = HashMap<String, List<NbaPlayerGameLogItem>>()

    var careerStageType by mutableIntStateOf(REG_TYPE)
        private set
    var careerTableList by mutableStateOf<List<NbaPlayerCareerSeason>>(emptyList())
        private set
    var careerMaxList by mutableStateOf<List<PlayerTeamExtraLogic.HupuStatQuota>>(emptyList())
        private set
    var careerTotalList by mutableStateOf<List<PlayerTeamExtraLogic.HupuStatQuota>>(emptyList())
        private set
    var careerLoading by mutableStateOf(false)
        private set
    private var careerAllJson: String? = null
    private var careerStatsJson: String? = null
    private var careerLoadedOnce = false
    private var careerLoadingKey: String? = null

    var contracts by mutableStateOf<List<PlayerTeamExtraLogic.PlayerContractItem>>(emptyList())
        private set
    var contractsSourceLabel by mutableStateOf("ESPN 合同记录")
        private set
    var contractsLoading by mutableStateOf(false)
        private set
    private var contractsReqSeq = 0
    private var contractsJob: Job? = null

    var awards by mutableStateOf<List<PlayerTeamExtraLogic.PlayerAwardSummary>>(emptyList())
        private set
    var awardsLoading by mutableStateOf(false)
        private set
    private var awardsReqSeq = 0
    private var awardsJob: Job? = null

    fun selectTab(i: Int) {
        selectedTab = i.coerceIn(0, 4)
    }

    fun selectHeatYear(year: Int) {
        if (year > currentSeasonYear || year < currentSeasonYear - 9) return
        if (heatYear == year) return
        heatYear = year
        heatData = null
        heatLoadedKey = null
        loadHeatmap(force = false)
    }

    fun setHeatStage(type: Int) {
        if (type != REG_TYPE && type != POST_TYPE) return
        if (heatStageType == type) return
        heatStageType = type
        heatData = null
        heatLoadedKey = null
        loadHeatmap(force = false)
    }

    fun loadHeatmap(force: Boolean = false) {
        val p = detail?.profile ?: return
        val key = "${heatYear}_${if (heatStageType == REG_TYPE) "REGULAR" else "PLAYOFF"}"
        if (!force && ((heatLoadedKey == key && heatData != null) || (heatLoading && heatLoadingKey == key))) return
        val seq = ++heatReqSeq
        heatJob?.cancel()
        val stage = if (heatStageType == REG_TYPE) "REGULAR" else "PLAYOFF"
        heatLoading = true
        heatLoadingKey = key
        heatJob = viewModelScope.launch {
            try {
                val res = runCatching {
                    repo.loadHupuShotHeatmap(
                        athleteId = athleteId,
                        playerNameEn = p.nameEn,
                        teamNameCn = p.teamNameCn,
                        year = heatYear,
                        stage = stage,
                        forceRefresh = force,
                    )
                }.getOrNull()
                if (!isActive || seq != heatReqSeq) return@launch
                heatData = res?.data
                heatLoadedKey = key
            } finally {
                if (seq == heatReqSeq) {
                    heatLoading = false
                    heatLoadingKey = null
                }
            }
        }
    }

    fun loadContracts(force: Boolean = false) {
        if (!force && contractsLoadedOnce) return
        if (!force && contractsJob?.isActive == true) return
        val seq = ++contractsReqSeq
        contractsJob?.cancel()
        contractsLoading = true
        contractsJob = viewModelScope.launch {
            try {
                val esList = runCatching { repo.loadPlayerContracts(athleteId, force) }.getOrDefault(emptyList())
                val curYear = currentSeasonYear
                val esHasCur = esList.any { it.year == curYear }
                val p = detail?.profile
                val hList = if (!esHasCur && p != null) {
                    runCatching {
                        repo.loadHupuPlayerContracts(athleteId, p.nameEn, p.teamNameCn, curYear, force)
                    }.getOrDefault(emptyList())
                } else emptyList()
                if (!isActive || seq != contractsReqSeq) return@launch
                contractsLoadedOnce = true
                val hSupplied = hList.filter { h -> esList.none { it.year == h.year } }
                val merged = (esList + hSupplied).distinctBy { it.year }.sortedBy { it.year }
                if (merged.isNotEmpty() || contracts.isEmpty()) {
                    contracts = merged
                    contractsSourceLabel = when {
                        esList.isEmpty() && hList.isNotEmpty() -> "虎扑合同记录"
                        hSupplied.isNotEmpty() -> "ESPN / 虎扑合同"
                        else -> "ESPN 合同记录"
                    }
                }
            } finally {
                if (seq == contractsReqSeq) contractsLoading = false
            }
        }
    }

    fun loadAwards(force: Boolean = false) {
        if (!force && awardsLoadedOnce) return
        if (!force && awardsJob?.isActive == true) return
        val seq = ++awardsReqSeq
        awardsJob?.cancel()
        awardsLoading = true
        awardsJob = viewModelScope.launch {
            try {
                val list = runCatching { repo.loadPlayerAwardSummaries(athleteId, force) }.getOrDefault(emptyList())
                if (!isActive || seq != awardsReqSeq) return@launch
                awardsLoadedOnce = true
                if (list.isNotEmpty() || awards.isEmpty()) awards = list
            } finally {
                if (seq == awardsReqSeq) awardsLoading = false
            }
        }
    }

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
        get() = currentGames.ifEmpty { detail?.recentGames.orEmpty() }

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
        when (selectedTab) {
            1 -> ensureDataTabLoaded(force = true)
            2 -> {
                loadHeatmap(force = true)
                if (loadedShotIds.isNotEmpty()) ensureShotsLoaded(lastShotRange, force = true)
            }
            3 -> ensureCareerTabLoaded(force = true)
            4 -> loadContracts(force = true)
            else -> Unit
        }
    }

    fun selectDataYear(year: Int) {
        if (year > currentSeasonYear || year < currentSeasonYear - 9) return
        if (dataYear == year) return
        dataYear = year
        loadDataSeasonStats(force = false)
        loadDataGames(force = false)
    }

    fun setDataStage(type: Int) {
        if (type != REG_TYPE && type != POST_TYPE) return
        if (dataStageType == type) return
        dataStageType = type
        if (dataStatsYearLoaded == dataYear && dataStatsRawJson != null) {
            rebuildDataStatsFromRaw(dataStatsRawJson)
        } else {
            loadDataSeasonStats(force = false)
        }
        loadDataGames(force = false)
    }

    fun ensureDataTabLoaded(force: Boolean = false) {
        loadDataSeasonStats(force = force)
        loadDataGames(force = force)
    }

    fun retryDataGames() {
        loadDataGames(force = true)
    }

    fun retryDataStats() {
        loadDataSeasonStats(force = true)
    }

    private fun rebuildDataStatsFromRaw(raw: String?) {
        val reg = dataStageType == REG_TYPE
        dataBasic = raw?.let { runCatching { PlayerTeamExtraLogic.parseHupuSeasonStageQuotas(it, reg, false) }.getOrDefault(emptyList()) } ?: emptyList()
        dataAdvanced = raw?.let { runCatching { PlayerTeamExtraLogic.parseHupuSeasonStageQuotas(it, reg, true) }.getOrDefault(emptyList()) } ?: emptyList()
    }

    private fun loadDataSeasonStats(force: Boolean) {
        val p = detail?.profile
        if (p == null || (p.nameEn.isBlank() && p.teamNameCn.isBlank())) {
            dataLoading = (detail == null && loading)
            return
        }
        val y = dataYear
        if (!force && dataStatsYearLoaded == y && dataStatsRawJson != null) {
            rebuildDataStatsFromRaw(dataStatsRawJson)
            return
        }
        val seq = ++dataStatsReqSeq
        dataLoading = true
        viewModelScope.launch {
            try {
                val raw = runCatching {
                    repo.loadHupuPlayerSeasonStats(athleteId, p?.nameEn.orEmpty(), p?.teamNameCn.orEmpty(), y, force)
                }.getOrNull()
                if (!isActive || seq != dataStatsReqSeq || y != dataYear) return@launch
                if (raw != null) {
                    dataStatsRawJson = raw
                    dataStatsYearLoaded = y
                }
                val effective = raw ?: dataStatsRawJson?.takeIf { dataStatsYearLoaded == y }
                val reg = dataStageType == REG_TYPE
                val basic = withContext(Dispatchers.IO) {
                    effective?.let { runCatching { PlayerTeamExtraLogic.parseHupuSeasonStageQuotas(it, reg, false) }.getOrDefault(emptyList()) } ?: emptyList()
                }
                val adv = withContext(Dispatchers.IO) {
                    effective?.let { runCatching { PlayerTeamExtraLogic.parseHupuSeasonStageQuotas(it, reg, true) }.getOrDefault(emptyList()) } ?: emptyList()
                }
                if (!isActive || seq != dataStatsReqSeq || y != dataYear) return@launch
                dataBasic = basic
                dataAdvanced = adv
            } finally {
                if (seq == dataStatsReqSeq) dataLoading = false
            }
        }
    }

    private fun loadDataGames(force: Boolean) {
        val y = dataYear
        val t = dataStageType
        val key = "${y}_${t}"
        val seq = ++dataGamesReqSeq
        if (!force) {
            dataGamesMemCache[key]?.let { cached ->
                dataGames = cached
                dataGamesLoadedKey = key
                dataGamesLoading = false
                return
            }
        }
        if (dataGamesLoadedKey != key) dataGames = emptyList()
        dataGamesLoading = true
        viewModelScope.launch {
            try {
                val list = runCatching {
                    repo.loadNbaPlayerGameLogForSeason(athleteId, y, force, if (t == REG_TYPE) "Regular Season" else "Postseason")
                }.getOrDefault(emptyList())
                dataGamesMemCache[key] = list
                if (!isActive || seq != dataGamesReqSeq || key != "${dataYear}_${dataStageType}") return@launch
                dataGames = list
                dataGamesLoadedKey = key
            } finally {
                if (seq == dataGamesReqSeq) dataGamesLoading = false
            }
        }
    }

    private fun rebuildCareerFromMemory() {
        val reg = careerStageType == REG_TYPE
        careerTableList = careerAllJson?.let { runCatching { PlayerTeamExtraLogic.parseHupuCareerRows(it, reg) }.getOrDefault(emptyList()) } ?: emptyList()
        careerMaxList = careerStatsJson?.let { runCatching { PlayerTeamExtraLogic.parseHupuCareerMax(it, reg) }.getOrDefault(emptyList()) } ?: emptyList()
        careerTotalList = careerStatsJson?.let { runCatching { PlayerTeamExtraLogic.parseHupuCareerTotal(it, reg) }.getOrDefault(emptyList()) } ?: emptyList()
    }

    fun setCareerStage(type: Int) {
        if (type != REG_TYPE && type != POST_TYPE) return
        if (careerStageType == type) return
        careerStageType = type
        rebuildCareerFromMemory()
    }

    fun ensureCareerTabLoaded(force: Boolean = false) {
        if (!force && careerLoadedOnce && (careerAllJson != null || careerStatsJson != null)) {
            rebuildCareerFromMemory()
            return
        }
        val key = "$athleteId|career"
        if (!force && careerLoading && careerLoadingKey == key) return
        careerLoading = true
        careerLoadingKey = key
        viewModelScope.launch {
            try {
                val p = detail?.profile
                val nameEn = p?.nameEn.orEmpty()
                val teamCn = p?.teamNameCn.orEmpty()
                coroutineScope {
                    val allDef = async { runCatching { repo.loadHupuPlayerAllSeasonStats(athleteId, nameEn, teamCn, force) }.getOrNull() }
                    val statsDef = async { runCatching { repo.loadHupuPlayerCareerStats(athleteId, nameEn, teamCn, force) }.getOrNull() }
                    loadAwards(force = force)
                    val allRaw = allDef.await()
                    val statsRaw = statsDef.await()
                    if (!isActive) return@coroutineScope
                    if (allRaw != null) careerAllJson = allRaw
                    if (statsRaw != null) careerStatsJson = statsRaw
                    if (careerAllJson != null || careerStatsJson != null) careerLoadedOnce = true
                    withContext(Dispatchers.IO) { rebuildCareerFromMemory() }
                }
            } finally {
                if (isActive) {
                    careerLoading = false
                    careerLoadingKey = null
                }
            }
        }
    }

    fun refreshShots() = ensureShotsLoaded(lastShotRange, force = true)

    fun setSeasonType(type: Int) {
        if (type != REG_TYPE && type != POST_TYPE) return
        if (statSeasonType == type) return
        statSeasonType = type
        loadAveragesOnly(force = false)
    }

    fun setSeasonYear(year: Int) {
        if (year != CAREER_YEAR && year <= 0) return
        if (selectedSeasonYear == year) return
        selectedSeasonYear = year
        loadAveragesOnly(force = false)
    }

    fun retrySeason() {
        loadAveragesOnly(force = true)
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

    private fun loadAveragesOnly(force: Boolean) {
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
                if (y == CAREER_YEAR) {
                    loadCareerAvgIfNeeded(reg = type == REG_TYPE, force = force)
                }
            } finally {
                if (seq == seasonReqSeq) seasonLoading = false
            }
        }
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
                if (y == CAREER_YEAR) {
                    loadCareerAvgIfNeeded(reg = type == REG_TYPE, force = force)
                    if (!isActive || seq != seasonReqSeq) return@launch
                }
                // 近期比赛/走势保持当前季常规赛口径，不随场均卡的常规赛/季后赛分段切换
                val gameYear = currentSeasonYear
                val games = repo.loadNbaPlayerGameLogForSeason(athleteId, gameYear, force, "Regular Season")
                if (!isActive || seq != seasonReqSeq) return@launch
                currentGames = games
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
            if (detail == null) loading = true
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

class PlayerSeasonGamesViewModel(
    private val repo: AppRepository,
    val athleteId: String,
    initialSeasonYear: Int,
    initialRegularSeason: Boolean,
) : ViewModel() {
    private val defaultYear: Int = if (initialSeasonYear > 0) {
        initialSeasonYear
    } else {
        EspnParser.nbaSeasonYearFor(System.currentTimeMillis())
    }

    var year by mutableIntStateOf(defaultYear)
        private set
    var type by mutableIntStateOf(if (initialRegularSeason) 2 else 3)
        private set
    var games by mutableStateOf<List<NbaPlayerGameLogItem>>(emptyList())
        private set
    var profile by mutableStateOf<NbaPlayerProfile?>(null)
        private set
    var loading by mutableStateOf(true)
        private set
    var loadedKey: String? = null
        private set

    private var reqSeq = 0
    private var loadingKey: String? = null
    private val memCache = HashMap<String, List<NbaPlayerGameLogItem>>()

    init {
        loadForFilter(force = false)
    }

    fun selectFilter(newYear: Int, newType: Int) {
        if (newYear <= 0 || (newType != 2 && newType != 3)) return
        if (year == newYear && type == newType) return
        year = newYear
        type = newType
        loadForFilter(force = false)
    }

    fun refresh() {
        loadForFilter(force = true)
    }

    private fun loadForFilter(force: Boolean) {
        val y = year
        val t = type
        val key = "${y}_${t}"
        if (!force && loading && loadingKey == key) return
        if (!force) {
            memCache[key]?.let { cached ->
                reqSeq++
                games = cached
                loadedKey = key
                loading = false
                loadingKey = null
                return
            }
        }
        val seq = ++reqSeq
        if (loadedKey != key) games = emptyList()
        loading = true
        loadingKey = key
        viewModelScope.launch {
            try {
                coroutineScope {
                    val pDef = async { runCatching { repo.loadNbaPlayerDetail(athleteId, false) }.getOrNull() }
                    val gDef = async {
                        runCatching {
                            repo.loadNbaPlayerGameLogForSeason(
                                athleteId,
                                y,
                                force,
                                if (t == 2) "Regular Season" else "Postseason",
                            )
                        }.getOrDefault(emptyList())
                    }
                    val d = pDef.await()
                    val list = gDef.await()
                    if (!isActive || seq != reqSeq || key != "${year}_${type}") return@coroutineScope
                    if (d?.profile != null) profile = d.profile
                    games = list
                    loadedKey = key
                    memCache[key] = list
                }
            } finally {
                if (seq == reqSeq) {
                    loading = false
                    loadingKey = null
                }
            }
        }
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

    val currentSeasonYear: Int = EspnParser.nbaSeasonYearFor(System.currentTimeMillis())

    var paYear by mutableIntStateOf(currentSeasonYear)
        private set
    var paType by mutableIntStateOf(2)
        private set
    val playerAvgMapCache = mutableStateMapOf<String, Map<Int, NbaPlayerSeasonAverages>>()
    var paRows by mutableStateOf<List<Pair<NbaRosterPlayer, Map<String, String>?>>>(emptyList())
        private set
    var paLoading by mutableStateOf(false)
        private set
    private var paLoadingKey = ""
    private var paReqSeq = 0
    private var paJob: Job? = null

    var tdStatYear by mutableIntStateOf(currentSeasonYear)
        private set
    var tdStatType by mutableIntStateOf(2)
        private set
    var tdByteamMaps by mutableStateOf<Map<String, Map<String, Double>>>(emptyMap())
        private set
    var tdByteamLoading by mutableStateOf(false)
        private set
    private var tdByteamLoadingKey = ""
    private var tdByteamLoadedKey by mutableStateOf("")
    val byteamDataKey: String
        get() = tdByteamLoadedKey
    private var tdByteamReqSeq = 0
    private var tdByteamJob: Job? = null

    var thType by mutableIntStateOf(2)
        private set
    var thAvgMode by mutableStateOf(true)
        private set
    var thRows by mutableStateOf<List<PlayerTeamExtraLogic.HistorySeasonRow>>(emptyList())
        private set
    var thLoading by mutableStateOf(false)
        private set
    private var thLoadingType = -1
    private var thRowsType by mutableIntStateOf(-1)
    private var thReqSeq = 0
    private var thJob: Job? = null

    var tsEntries by mutableStateOf<List<PlayerTeamExtraLogic.RosterSalaryEntry>>(emptyList())
        private set
    var tsLoading by mutableStateOf(false)
        private set
    var tsYearsRemaining by mutableStateOf<Map<String, Int>>(emptyMap())
        private set
    var tsHupuSalaryIds by mutableStateOf<Set<String>>(emptySet())
        private set
    private var tsHupuTriedYear by mutableIntStateOf(-1)
    private var tsLoadedYear by mutableIntStateOf(-1)
    private var tsReqSeq = 0
    private var tsJob: Job? = null

    private var teamAbbr by mutableStateOf("")
    private var pendingJobs = 0
    private var dictTick by mutableIntStateOf(0)
    private var playerAvgJob: Job? = null
    private var playerAveragesInitialized = false
    private var rosterNameSyncStarted = false

    val isNbaTeam: Boolean get() = TeamNewsLogic.teamNewsKeyword(espnTeamId) != null

    var newsSort by mutableStateOf("createtime")
        private set
    var newsItems by mutableStateOf<List<FeedItem>>(emptyList())
        private set
    var newsLoading by mutableStateOf(false)
        private set
    var newsLoadingMore by mutableStateOf(false)
        private set
    var newsError by mutableStateOf<String?>(null)
        private set
    var newsHasNext by mutableStateOf(true)
        private set
    var newsLoadedOnce = false
        private set
    private var newsNextPage = 1
    private var newsJob: Job? = null
    private var newsMoreJob: Job? = null
    private var newsSeq = 0
    private var lastMoreFailAt = 0L

    var liveHeritage by mutableStateOf<TeamHistoryLiveLogic.HupuTeamHeritage?>(null)
        private set
    var liveHeritageLoading by mutableStateOf(false)
        private set
    var liveHeritageError by mutableStateOf(false)
        private set
    private var liveHeritageLoadedOnce = false
    private var liveHeritageJob: Job? = null
    private var liveHeritageSeq = 0

    init {
        if (nameCn.isNotBlank()) {
            repo.settingsStore.recordRecentTeam(espnTeamId, nameCn, logoUrl)
        }
        load(force = false)
    }

    fun selectTab(i: Int) {
        selectedTab = i.coerceIn(0, 6)
        when (selectedTab) {
            2 -> ensureTeamDataLoaded()
            4 -> ensureTeamSalaryLoaded()
            5 -> ensureTeamHeritageLoaded()
            6 -> ensureTeamNewsLoaded()
            else -> Unit
        }
    }

    fun refresh() {
        load(force = true)
        when (selectedTab) {
            2 -> ensureTeamDataLoaded(force = true)
            4 -> ensureTeamSalaryLoaded(force = true)
            5 -> ensureTeamHeritageLoaded(force = true)
            6 -> ensureTeamNewsLoaded(force = true)
            else -> Unit
        }
    }

    fun ensureTeamHeritageLoaded(force: Boolean = false) {
        if (!isNbaTeam) return
        if (!force && (liveHeritageLoadedOnce || liveHeritageLoading)) return
        liveHeritageJob?.cancel()
        val seq = ++liveHeritageSeq
        liveHeritageLoading = true
        liveHeritageError = false
        liveHeritageJob = viewModelScope.launch {
            try {
                val res = try {
                    repo.loadHupuTeamHeritage(espnTeamId, force)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (e: Exception) {
                    null
                }
                if (seq != liveHeritageSeq || !currentCoroutineContext().isActive) return@launch
                if (res != null) {
                    liveHeritage = res
                    liveHeritageLoadedOnce = true
                    liveHeritageError = false
                } else if (liveHeritage == null) {
                    liveHeritageError = true
                }
            } finally {
                if (seq == liveHeritageSeq) liveHeritageLoading = false
            }
        }
    }

    fun ensureTeamNewsLoaded(force: Boolean = false) {
        if (!isNbaTeam) return
        if (!force && (newsLoadedOnce || newsLoading)) return
        newsJob?.cancel()
        val seq = ++newsSeq
        newsJob = viewModelScope.launch {
            loadTeamNewsInternal(1, replace = true, force = force, seq = seq)
        }
    }

    fun selectNewsSort(sort: String) {
        val s = if (sort == "general") "general" else "createtime"
        if (s == newsSort) return
        newsSort = s
        newsSeq++
        newsJob?.cancel()
        newsMoreJob?.cancel()
        newsJob = null
        newsMoreJob = null
        newsLoading = false
        newsLoadingMore = false
        newsHasNext = true
        newsNextPage = 1
        newsError = null
        ensureTeamNewsLoaded(force = true)
    }

    private suspend fun loadTeamNewsInternal(page: Int, replace: Boolean, force: Boolean, seq: Int) {
        val mySort = newsSort
        val kw = TeamNewsLogic.teamNewsKeyword(espnTeamId) ?: return
        if (replace && newsItems.isEmpty()) newsLoading = true
        try {
            val res = try {
                repo.loadTeamNewsPage(kw, mySort, page, force)
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                null
            }
            if (coroutineContext.isActive == false || seq != newsSeq || mySort != newsSort) return
            if (res != null) {
                newsItems = (if (replace) res.first else newsItems + res.first).distinctBy { it.tid }
                newsNextPage = page + 1
                newsHasNext = res.second && page < 50
                newsLoadedOnce = true
                newsError = null
            } else if (replace && newsItems.isEmpty()) {
                newsError = "球队资讯加载失败，请稍后重试"
            }
        } finally {
            if (seq == newsSeq) newsLoading = false
        }
    }

    fun loadMoreTeamNews() {
        if (!isNbaTeam || newsLoading || newsLoadingMore || !newsHasNext || !newsLoadedOnce || newsItems.isEmpty()) return
        if (System.currentTimeMillis() - lastMoreFailAt < 2_000L) return
        val page = newsNextPage
        val mySort = newsSort
        val seq = newsSeq
        newsLoadingMore = true
        newsMoreJob = viewModelScope.launch {
            try {
                val kw = TeamNewsLogic.teamNewsKeyword(espnTeamId) ?: return@launch
                val res = try {
                    repo.loadTeamNewsPage(kw, mySort, page, forceRefresh = false)
                } catch (ce: kotlinx.coroutines.CancellationException) {
                    throw ce
                } catch (e: Exception) {
                    null
                }
                if (coroutineContext.isActive == false || seq != newsSeq || mySort != newsSort) return@launch
                if (res != null) {
                    val merged = (newsItems + res.first).distinctBy { it.tid }
                    if (merged.size == newsItems.size) {
                        newsHasNext = false
                    } else {
                        newsItems = merged
                        newsNextPage++
                        newsHasNext = res.second && newsNextPage <= 50
                    }
                    newsLoadedOnce = true
                } else {
                    lastMoreFailAt = System.currentTimeMillis()
                }
            } finally {
                if (seq == newsSeq) newsLoadingMore = false
            }
        }
    }



    fun selectPaType(type: Int) {
        if (type != 2 && type != 3) return
        if (paType == type) return
        paType = type
        rebuildPaRowsFromCache()
        loadPaAverages(force = false)
    }

    fun selectTdStatYear(year: Int) {
        if (year > currentSeasonYear || year < currentSeasonYear - 9) return
        if (tdStatYear == year) return
        tdStatYear = year
        loadTdByteam(force = false)
    }

    fun selectTdStatType(type: Int) {
        if (type != 2 && type != 3) return
        if (tdStatType == type) return
        tdStatType = type
        loadTdByteam(force = false)
    }

    fun selectThType(type: Int) {
        if (type != 2 && type != 3) return
        if (thType == type) return
        thType = type
        loadThHistory(force = false)
    }

    fun selectThAvgMode(avg: Boolean) {
        thAvgMode = avg
    }

    fun ensureTeamDataLoaded(force: Boolean = false) {
        loadPaAverages(force = force)
        loadTdByteam(force = force)
        if (force || thRowsType != thType) loadThHistory(force = force)
    }

    private fun rebuildPaRowsFromCache() {
        val type = paType
        val year = paYear
        val list = roster.filter { it.athleteId.isNotBlank() }.map { p ->
            val stats = playerAvgMapCache["${p.athleteId}_$type"]?.get(year)?.stats
            Pair(p, stats)
        }.sortedWith(
            compareByDescending<Pair<NbaRosterPlayer, Map<String, String>?>> {
                it.second?.get("avgPoints")?.toDoubleOrNull() ?: -1.0
            }.thenBy { it.first.jersey.toIntOrNull() ?: 999 },
        )
        paRows = list
    }

    fun loadPaAverages(force: Boolean = false) {
        val ids = roster.map { it.athleteId }.filter { it.isNotBlank() }.distinct()
        val type = paType
        val toFetch = if (force) ids else ids.filter { "${it}_$type" !in playerAvgMapCache.keys }
        if (toFetch.isEmpty()) {
            rebuildPaRowsFromCache()
            paLoading = false
            return
        }
        val loadKey = type.toString()
        if (!force && paJob?.isActive == true && paLoadingKey == loadKey) return
        val seq = ++paReqSeq
        paJob?.cancel()
        paLoadingKey = loadKey
        paLoading = true
        paJob = viewModelScope.launch {
            try {
                for (batch in toFetch.chunked(4)) {
                    if (!isActive || seq != paReqSeq) break
                    val fetched = coroutineScope {
                        batch.map { id ->
                            async {
                                val m = runCatching {
                                    repo.loadPlayerSeasonAveragesMap(id, regularSeason = type == 2, forceRefresh = force)
                                }.getOrDefault(emptyMap())
                                Pair(id, m)
                            }
                        }.awaitAll()
                    }
                    if (!isActive || seq != paReqSeq) break
                    fetched.forEach { (id, m) ->
                        if (m.isNotEmpty()) playerAvgMapCache["${id}_$type"] = m
                    }
                    rebuildPaRowsFromCache()
                }
            } finally {
                if (seq == paReqSeq) paLoading = false
            }
        }
    }

    fun loadTdByteam(force: Boolean = false) {
        val key = "${tdStatType}_${tdStatYear}"
        if (!force && tdByteamLoadedKey == key && tdByteamMaps.isNotEmpty()) return
        if (!force && tdByteamJob?.isActive == true && tdByteamLoadingKey == key) return
        val type = tdStatType
        val year = tdStatYear
        val seq = ++tdByteamReqSeq
        tdByteamJob?.cancel()
        tdByteamLoadingKey = key
        tdByteamLoading = true
        tdByteamJob = viewModelScope.launch {
            try {
                val maps = runCatching { repo.loadTeamByteamMaps(type, year, forceRefresh = force) }.getOrDefault(emptyMap())
                if (!isActive || seq != tdByteamReqSeq) return@launch
                if (maps.isNotEmpty()) {
                    tdByteamMaps = maps
                    tdByteamLoadedKey = key
                }
            } finally {
                if (seq == tdByteamReqSeq) tdByteamLoading = false
            }
        }
    }

    fun loadThHistory(force: Boolean = false) {
        val type = thType
        if (!force && thJob?.isActive == true && thLoadingType == type) return
        val seq = ++thReqSeq
        thJob?.cancel()
        if (thRowsType != type) {
            thRows = emptyList()
            thRowsType = type
        }
        thLoadingType = type
        thLoading = true
        val years = (0 until 14).map { currentSeasonYear - it }
        thJob = viewModelScope.launch {
            try {
                for (batch in years.chunked(3)) {
                    if (!isActive || seq != thReqSeq) break
                    val part = coroutineScope {
                        batch.map { y ->
                            async {
                                runCatching {
                                    repo.loadTeamHistorySeasonRow(espnTeamId, y, type, forceRefresh = force)
                                }.getOrNull()
                            }
                        }.awaitAll()
                    }.filterNotNull()
                    if (!isActive || seq != thReqSeq) break
                    if (part.isNotEmpty()) {
                        thRows = (thRows + part).associateBy { it.year }.values.sortedByDescending { it.year }.toList()
                    }
                }
            } finally {
                if (isActive && seq == thReqSeq) {
                    thLoading = false
                }
            }
        }
    }

    fun ensureTeamSalaryLoaded(force: Boolean = false) {
        if (!force && tsLoadedYear == currentSeasonYear && tsEntries.isNotEmpty() && tsJob?.isActive != true) return
        val seq = ++tsReqSeq
        tsJob?.cancel()
        val year = currentSeasonYear
        tsLoading = true
        tsJob = viewModelScope.launch {
            try {
                val entries = runCatching {
                    repo.loadTeamSalaryRosterEntries(espnTeamId, year, forceRefresh = force)
                }.getOrDefault(emptyList())
                if (!isActive || seq != tsReqSeq) return@launch
                if (!force && tsLoadedYear == year && tsEntries.isNotEmpty()) {
                    // 复用已含虎扑补充的 tsEntries，不把补过的行重置回缺失
                } else if (entries.isNotEmpty()) {
                    tsEntries = entries
                }
                if (force || tsHupuTriedYear != year) {
                    val missingRows = tsEntries.filter { (it.salary ?: 0L) <= 0L && it.athleteId.isNotBlank() }
                    val newHupuIds = mutableSetOf<String>()
                    val hupuYears = mutableMapOf<String, Int>()
                    for (batch in missingRows.chunked(4)) {
                        if (!isActive || seq != tsReqSeq) return@launch
                        val part = coroutineScope {
                            batch.map { entry ->
                                async {
                                    val cs = runCatching {
                                        repo.loadHupuPlayerContracts(entry.athleteId, entry.nameEn, nameCn, year, force)
                                    }.getOrDefault(emptyList())
                                    Pair(entry.athleteId, cs.firstOrNull { it.year == year && it.salary > 0L })
                                }
                            }.awaitAll()
                        }
                        if (!isActive || seq != tsReqSeq) return@launch
                        for ((id, c) in part) {
                            if (c != null) {
                                newHupuIds.add(id)
                                tsEntries = tsEntries.map { e -> if (e.athleteId == id) e.copy(salary = c.salary) else e }
                                c.yearsRemaining?.takeIf { it > 0 }?.let { hupuYears[id] = it }
                            }
                        }
                    }
                    tsHupuSalaryIds = newHupuIds
                    if (hupuYears.isNotEmpty()) tsYearsRemaining = tsYearsRemaining + hupuYears
                    tsHupuTriedYear = year
                }
                val withSalaryIds = tsEntries.filter { (it.salary ?: 0L) > 0L && !tsYearsRemaining.containsKey(it.athleteId) }.map { it.athleteId }.distinct()
                for (batch in withSalaryIds.chunked(4)) {
                    if (!isActive || seq != tsReqSeq) break
                    val part = coroutineScope {
                        batch.map { id ->
                            async {
                                val yr = runCatching {
                                    repo.loadContractYearsRemaining(id, year, forceRefresh = force)
                                }.getOrNull()
                                Pair(id, yr)
                            }
                        }.awaitAll()
                    }
                    if (!isActive || seq != tsReqSeq) break
                    val add = part.mapNotNull { (id, yr) -> if (yr != null) id to yr else null }.toMap()
                    if (add.isNotEmpty()) tsYearsRemaining = tsYearsRemaining + add
                }
            } finally {
                if (isActive && seq == tsReqSeq) {
                    tsLoading = false
                    tsLoadedYear = year
                }
            }
        }
    }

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
                ensureTeamDataLoaded(force = force)
            } else if (isActive && force && selectedTab == 4) {
                ensureTeamSalaryLoaded(force = true)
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
