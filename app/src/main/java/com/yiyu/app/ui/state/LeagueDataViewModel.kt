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

    var statCategoryIndex by mutableIntStateOf(0)
        private set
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

    init {
        loadNbaStandings(false)
        loadAthletes(AthleteStatCategories[0].sortKey, false)
        syncPlayerNameDictionary()
        val s = repo.settingsStore.settings.value
        val vis = com.yiyu.app.data.LeagueDisplayLogic.parseLeagueOrderAndVisible(s.leagueVisiblePaths, com.yiyu.app.data.LEAGUE_MAIN_PATHS)
        val defPath = com.yiyu.app.data.LeagueDisplayLogic.resolveLeagueDefaultPath(s.leagueDefaultPath, vis)
        val targetIdx = LeagueTabs.indexOfFirst { it.second == defPath }.takeIf { it >= 0 } ?: 0
        if (targetIdx != 0) selectLeague(targetIdx)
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
        val cat = AthleteStatCategories.getOrElse(index) { AthleteStatCategories[0] }
        if (statCategoryIndex == index && athleteStats.isNotEmpty()) return
        statCategoryIndex = AthleteStatCategories.indexOfFirst { it.sortKey == cat.sortKey }.coerceAtLeast(0)
        loadAthletes(cat.sortKey, false)
    }

    fun refresh() {
        if (selectedLeague == 0) {
            loadNbaStandings(true)
            loadAthletes(AthleteStatCategories[statCategoryIndex].sortKey, true)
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
                athleteStats = withCnNames(cached)
                athleteLoading = false
                athleteError = null
                return@launch
            }
            athleteLoading = athleteStats.isEmpty() || cached != null
            athleteError = null
            try {
                val rows = repo.loadNbaAthleteStats(sortKey, force)
                if (!isActive) return@launch
                athleteLoading = false
                if (rows.isNotEmpty()) {
                    athleteCache[sortKey] = rows
                    if (AthleteStatCategories[statCategoryIndex].sortKey == sortKey) athleteStats = withCnNames(rows)
                    athleteError = null
                } else if (athleteStats.isEmpty() || cached != null) {
                    if (athleteStats.isEmpty()) athleteStats = rows
                    athleteError = if (athleteStats.isEmpty()) "球员赛季数据加载失败，请重试" else null
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                if (!isActive) return@launch
                athleteLoading = false
                if (athleteStats.isEmpty()) athleteError = "球员赛季数据加载失败，请重试"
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
