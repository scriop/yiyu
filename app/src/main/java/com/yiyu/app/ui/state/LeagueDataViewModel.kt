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

    var eplStandings by mutableStateOf<List<LeagueStandingRow>>(emptyList())
        private set
    var eplLoading by mutableStateOf(false)
        private set
    var eplError by mutableStateOf<String?>(null)
        private set
    private var eplLoadedOnce = false

    init {
        loadNbaStandings(false)
        loadAthletes(AthleteStatCategories[0].sortKey, false)
        syncPlayerNameDictionary()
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
        if (selectedLeague == index) return
        selectedLeague = index
        if (index == 1 && !eplLoadedOnce) {
            eplLoadedOnce = true
            loadEplStandings(false)
        }
    }

    fun selectStatCategory(index: Int) {
        val cat = AthleteStatCategories.getOrElse(index) { AthleteStatCategories[0] }
        if (statCategoryIndex == index && athleteStats.isNotEmpty()) return
        statCategoryIndex = AthleteStatCategories.indexOfFirst { it.sortKey == cat.sortKey }.coerceAtLeast(0)
        loadAthletes(cat.sortKey, false)
    }

    fun refresh() {
        when (selectedLeague) {
            0 -> {
                loadNbaStandings(true)
                loadAthletes(AthleteStatCategories[statCategoryIndex].sortKey, true)
            }
            1 -> loadEplStandings(true)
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

    private fun loadEplStandings(force: Boolean) {
        viewModelScope.launch {
            eplLoading = eplStandings.isEmpty()
            eplError = null
            try {
                val rows = repo.loadLeagueStandingsList("soccer/eng.1", force)
                if (!isActive) return@launch
                eplLoading = false
                if (rows.isNotEmpty()) {
                    eplStandings = rows
                } else if (eplStandings.isEmpty()) {
                    eplError = "英超积分榜加载失败，请重试"
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                if (!isActive) return@launch
                eplLoading = false
                eplError = "英超积分榜加载失败，请重试"
            }
        }
    }
}
