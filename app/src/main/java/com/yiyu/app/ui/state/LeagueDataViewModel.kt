package com.yiyu.app.ui.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yiyu.app.data.AppRepository
import com.yiyu.app.data.AthleteSeasonStat
import com.yiyu.app.data.LeagueStandingRow
import com.yiyu.app.data.PlayerTeamExtraLogic
import com.yiyu.app.data.parser.EspnParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class AthleteStatCategory(
    val label: String,
    val sortKey: String,
    val statKey: String,
    val unitLabel: String,
)

val AthleteStatCategories = listOf(
    AthleteStatCategory("得分", "offensive.avgPoints", "avgPoints", "场均得分"),
    AthleteStatCategory("篮板", "general.avgRebounds", "avgRebounds", "场均篮板"),
    AthleteStatCategory("助攻", "offensive.avgAssists", "avgAssists", "场均助攻"),
    AthleteStatCategory("抢断", "defensive.avgSteals", "avgSteals", "场均抢断"),
    AthleteStatCategory("盖帽", "defensive.avgBlocks", "avgBlocks", "场均盖帽"),
)

val ExtraAthleteStatCategories = listOf(
    AthleteStatCategory("场均三分", "offensive.avgThreePointFieldGoalsMade", "avgThreePointFieldGoalsMade", "场均三分命中数"),
    AthleteStatCategory("投篮命中率", "offensive.fieldGoalPct", "fieldGoalPct", "投篮命中率"),
    AthleteStatCategory("三分命中率", "offensive.threePointFieldGoalPct", "threePointFieldGoalPct", "三分命中率"),
    AthleteStatCategory("罚球命中率", "offensive.freeThrowPct", "freeThrowPct", "罚球命中率"),
    AthleteStatCategory("上场时间", "general.avgMinutes", "avgMinutes", "场均上场时间"),
)

val AllAthleteStatCategories = AthleteStatCategories + ExtraAthleteStatCategories

val LeagueTabs = listOf(
    "NBA" to "basketball/nba",
    "英超" to "soccer/eng.1",
    "西甲" to "soccer/esp.1",
    "德甲" to "soccer/ger.1",
    "意甲" to "soccer/ita.1",
    "欧冠" to "soccer/uefa.champions",
)

class LeagueDataViewModel(private val repo: AppRepository) : ViewModel() {

    var selectedLeague by mutableIntStateOf(0)
        private set

    var nbaStandings by mutableStateOf<List<LeagueStandingRow>>(emptyList())
        private set
    var nbaStandingsLoading by mutableStateOf(false)
        private set
    var nbaStandingsError by mutableStateOf<String?>(null)
        private set

    @set:JvmName("setStandingsScopeInternal")
    var standingsScope by mutableStateOf(1)
        private set
    var standingsSeason by mutableIntStateOf(EspnParser.nbaSeasonYearFor(System.currentTimeMillis()))
        private set
    var standingsDetailRows by mutableStateOf<List<LeagueStandingRow>>(emptyList())
        private set
    var standingsDetailLoading by mutableStateOf(false)
        private set
    var standingsDetailError by mutableStateOf<String?>(null)
        private set
    private var loadedStandingsSeason = -1
    private var standingsDetailJob: Job? = null
    private var standingsDetailSeq = 0

    var statCategoryIndex by mutableIntStateOf(0)
        private set
    var activeStatSortKey by mutableStateOf(AthleteStatCategories[0].sortKey)
        private set
    val activeAthleteCategory: AthleteStatCategory
        get() = AllAthleteStatCategories.firstOrNull { it.sortKey == activeStatSortKey } ?: AthleteStatCategories[0]
    private val athleteCache = HashMap<String, List<AthleteSeasonStat>>()
    var athleteStats by mutableStateOf<List<AthleteSeasonStat>>(emptyList())
        private set
    var athleteLoading by mutableStateOf(false)
        private set
    var athleteError by mutableStateOf<String?>(null)
        private set
    private var athleteJob: Job? = null

    var soccerStandings by mutableStateOf<List<LeagueStandingRow>>(emptyList())
        private set
    var soccerLoading by mutableStateOf(false)
        private set
    var soccerError by mutableStateOf<String?>(null)
        private set
    private val soccerCache = HashMap<String, List<LeagueStandingRow>>()
    private val soccerLoadedOnce = mutableSetOf<String>()
    private var soccerJob: Job? = null

    @set:JvmName("setTeamBoardModeInternal")
    var teamBoardMode by mutableIntStateOf(0)
        private set
    var teamBoardYear by mutableIntStateOf(EspnParser.nbaSeasonYearFor(System.currentTimeMillis()))
        private set
    var teamBoardType by mutableIntStateOf(2)
        private set
    var teamBoardMaps by mutableStateOf<Map<String, Map<String, Double>>>(emptyMap())
        private set
    var teamBoardLoadedKey by mutableStateOf("")
        private set
    var teamBoardLoading by mutableStateOf(false)
        private set
    var teamBoardError by mutableStateOf(false)
        private set
    var teamBoardSortKey by mutableStateOf("avgPoints")
        private set
    var teamBoardSortAsc by mutableStateOf(false)
        private set
    private var teamBoardJob: Job? = null
    private var teamBoardSeq = 0
    private var teamBoardLoadingKey = ""

    init {
        loadNbaStandings(false)
        loadAthletes(AthleteStatCategories[0].sortKey, false)
        syncPlayerNameDictionary()
        val s = repo.settingsStore.settings.value
        val vis = com.yiyu.app.data.LeagueDisplayLogic.parseLeagueOrderAndVisible(s.leagueVisiblePaths, com.yiyu.app.data.LEAGUE_MAIN_PATHS)
        val defPath = com.yiyu.app.data.LeagueDisplayLogic.resolveLeagueDefaultPath(s.leagueDefaultPath, vis)
        val targetIdx = LeagueTabs.indexOfFirst { it.second == defPath }.takeIf { it >= 0 } ?: 0
        if (targetIdx != 0) selectLeague(targetIdx)
        ensureStandingsDetailLoaded()
    }

    fun setStandingsScope(scope: Int) {
        standingsScope = scope.coerceIn(0, 2)
    }

    fun selectStandingsSeason(year: Int) {
        val curYear = EspnParser.nbaSeasonYearFor(System.currentTimeMillis())
        if (year == standingsSeason || year !in (curYear - 9)..curYear) return
        standingsSeason = year
        standingsDetailRows = emptyList()
        standingsDetailError = null
        loadStandingsDetail(year, force = false)
    }

    fun retryStandingsDetail() {
        loadStandingsDetail(standingsSeason, force = true)
    }

    private fun ensureStandingsDetailLoaded() {
        if (loadedStandingsSeason != standingsSeason || standingsDetailRows.isEmpty()) {
            loadStandingsDetail(standingsSeason, force = false)
        }
    }

    private fun loadStandingsDetail(year: Int, force: Boolean) {
        standingsDetailJob?.cancel()
        val seq = ++standingsDetailSeq
        standingsDetailLoading = true
        standingsDetailError = null
        standingsDetailJob = viewModelScope.launch {
            val rows = try {
                repo.loadNbaStandingsBySeason(year, force)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                emptyList()
            }
            if (isActive && seq == standingsDetailSeq && year == standingsSeason) {
                if (rows.size >= 30) {
                    standingsDetailRows = rows
                    loadedStandingsSeason = year
                } else if (standingsDetailRows.isEmpty()) {
                    standingsDetailError = "排名加载失败，请重试"
                }
            }
            if (seq == standingsDetailSeq) {
                standingsDetailLoading = false
            }
        }
    }

    private fun withCnNames(rows: List<AthleteSeasonStat>): List<AthleteSeasonStat> {
        if (rows.isEmpty()) return rows
        var changed = false
        val out = rows.map { p ->
            val cn = repo.playerCnFor(p.name) ?: p.nameCn
            if (cn != p.nameCn) {
                changed = true
                p.copy(nameCn = cn)
            } else p
        }
        return if (changed) out else rows
    }

    private fun syncPlayerNameDictionary() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repo.syncNbaPlayerNamesFromHupuStats(force = false)
                if (!isActive) return@launch
                val mapped = withCnNames(athleteStats)
                if (mapped != athleteStats) athleteStats = mapped
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
            }
        }
    }

    fun selectLeague(index: Int) {
        if (index !in LeagueTabs.indices) return
        if (index == selectedLeague) return
        selectedLeague = index
        if (index == 0) return
        val path = LeagueTabs[index].second
        soccerJob?.cancel()
        soccerError = null
        val cached = soccerCache[path]
        if (!cached.isNullOrEmpty()) {
            soccerStandings = cached
            soccerLoading = false
        } else {
            soccerStandings = emptyList()
            soccerLoading = true
        }
        if (path !in soccerLoadedOnce || cached.isNullOrEmpty()) {
            soccerLoadedOnce.add(path)
            loadSoccerStandings(path, false)
        }
    }

    fun selectStatCategory(index: Int) {
        val cat = AthleteStatCategories.getOrNull(index) ?: return
        selectAthleteStatBySortKey(cat.sortKey)
    }

    fun selectAthleteStatBySortKey(sortKey: String) {
        val cat = AllAthleteStatCategories.firstOrNull { it.sortKey == sortKey } ?: return
        if (activeStatSortKey == sortKey && athleteStats.isNotEmpty()) return
        activeStatSortKey = sortKey
        val idx = AthleteStatCategories.indexOfFirst { it.sortKey == sortKey }
        if (idx >= 0) statCategoryIndex = idx
        loadAthletes(cat.sortKey, false)
    }

    fun setTeamBoardMode(mode: Int) {
        teamBoardMode = mode.coerceIn(0, 1)
        if (teamBoardMode == 1) ensureTeamBoardLoaded(false)
    }

    fun selectTeamBoardYear(y: Int) {
        val curYear = EspnParser.nbaSeasonYearFor(System.currentTimeMillis())
        if (y !in (curYear - 9)..curYear || y == teamBoardYear) return
        teamBoardYear = y
        ensureTeamBoardLoaded(false)
    }

    fun selectTeamBoardType(t: Int) {
        if ((t != 2 && t != 3) || t == teamBoardType) return
        teamBoardType = t
        ensureTeamBoardLoaded(false)
    }

    fun setTeamBoardSort(key: String) {
        if (key !in PlayerTeamExtraLogic.BYTEAM_BOARD_SORT_KEYS) return
        if (teamBoardSortKey == key) {
            teamBoardSortAsc = !teamBoardSortAsc
        } else {
            teamBoardSortKey = key
            teamBoardSortAsc = (key == "avgTurnovers")
        }
    }

    fun retryTeamBoard() {
        ensureTeamBoardLoaded(force = true)
    }

    fun ensureTeamBoardLoaded(force: Boolean = false) {
        val yr = teamBoardYear
        val tp = teamBoardType
        val key = "${yr}_${tp}"
        if (!force && teamBoardLoadedKey == key && teamBoardMaps.isNotEmpty()) return
        if (teamBoardJob?.isActive == true) {
            if (!force && teamBoardLoadingKey == key) return
            teamBoardJob?.cancel()
        }
        teamBoardLoadingKey = key
        val seq = ++teamBoardSeq
        teamBoardLoading = true
        teamBoardJob = viewModelScope.launch {
            try {
                val res = try {
                    repo.loadTeamByteamMaps(tp, yr, forceRefresh = force)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    emptyMap()
                }
                if (!isActive || seq != teamBoardSeq || yr != teamBoardYear || tp != teamBoardType) return@launch
                if (res.isNotEmpty()) {
                    teamBoardMaps = res
                    teamBoardLoadedKey = key
                    teamBoardError = false
                } else if (!(teamBoardLoadedKey == key && teamBoardMaps.isNotEmpty())) {
                    teamBoardError = true
                }
            } finally {
                if (seq == teamBoardSeq) teamBoardLoading = false
            }
        }
    }

    fun refresh() {
        if (selectedLeague == 0) {
            loadNbaStandings(true)
            loadStandingsDetail(standingsSeason, force = true)
            loadAthletes(activeStatSortKey, true)
            if (teamBoardMode == 1) ensureTeamBoardLoaded(force = true)
        } else {
            loadSoccerStandings(LeagueTabs.getOrElse(selectedLeague) { LeagueTabs[1] }.second, force = true)
        }
    }

    private fun loadNbaStandings(force: Boolean) {
        viewModelScope.launch {
            nbaStandingsLoading = nbaStandings.isEmpty()
            nbaStandingsError = null
            try {
                val rows = repo.loadLeagueStandingsList("basketball/nba", force)
                if (!isActive) return@launch
                nbaStandingsLoading = false
                if (rows.isNotEmpty()) {
                    nbaStandings = rows
                } else if (nbaStandings.isEmpty()) {
                    nbaStandingsError = "NBA 排名加载失败，请重试"
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                if (!isActive) return@launch
                nbaStandingsLoading = false
                nbaStandingsError = "NBA 排名加载失败，请重试"
            }
        }
    }

    private fun loadAthletes(sortKey: String, force: Boolean) {
        athleteJob?.cancel()
        val cached = athleteCache[sortKey]
        athleteJob = viewModelScope.launch {
            if (cached != null && cached.isNotEmpty() && !force) {
                if (activeStatSortKey == sortKey) {
                    athleteStats = withCnNames(cached)
                    athleteLoading = false
                    athleteError = null
                }
                return@launch
            }
            if (activeStatSortKey == sortKey) {
                if (cached.isNullOrEmpty()) athleteStats = emptyList()
                athleteLoading = true
                athleteError = null
            }
            try {
                val rows = repo.loadNbaAthleteStats(sortKey, force)
                if (!isActive) return@launch
                if (rows.isNotEmpty()) {
                    athleteCache[sortKey] = rows
                    if (activeStatSortKey == sortKey) athleteStats = withCnNames(rows)
                    if (activeStatSortKey == sortKey) {
                        athleteLoading = false
                        athleteError = null
                    }
                } else if (activeStatSortKey == sortKey) {
                    athleteLoading = false
                    if (athleteStats.isEmpty()) athleteError = "球员赛季数据加载失败，请重试"
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                if (!isActive) return@launch
                if (activeStatSortKey == sortKey) {
                    athleteLoading = false
                    if (athleteStats.isEmpty()) athleteError = "球员赛季数据加载失败，请重试"
                }
            }
        }
    }

    private fun loadSoccerStandings(leaguePath: String, force: Boolean) {
        soccerJob?.cancel()
        soccerLoadedOnce.add(leaguePath)
        val label = LeagueTabs.firstOrNull { it.second == leaguePath }?.first ?: "足球"
        soccerJob = viewModelScope.launch {
            val currentPath = { LeagueTabs.getOrNull(selectedLeague)?.second == leaguePath }
            val cached = soccerCache[leaguePath]
            if (!force && !cached.isNullOrEmpty()) {
                if (currentPath()) {
                    soccerStandings = cached
                    soccerLoading = false
                    soccerError = null
                }
                return@launch
            }
            if (currentPath()) {
                soccerLoading = soccerStandings.isEmpty()
                soccerError = null
            }
            try {
                val rows = repo.loadLeagueStandingsList(leaguePath, force)
                if (rows.isNotEmpty()) soccerCache[leaguePath] = rows
                if (currentPath()) {
                    if (rows.isNotEmpty()) {
                        soccerStandings = rows
                        soccerLoading = false
                        soccerError = null
                    } else {
                        soccerLoading = false
                        if (soccerCache[leaguePath].isNullOrEmpty()) {
                            soccerStandings = emptyList()
                            soccerError = "${label}积分榜加载失败，请重试"
                        }
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                if (!isActive) return@launch
                if (currentPath()) {
                    soccerLoading = false
                    if (soccerCache[leaguePath].isNullOrEmpty()) {
                        soccerStandings = emptyList()
                        soccerError = "${label}积分榜加载失败，请重试"
                    }
                }
            }
        }
    }
}
