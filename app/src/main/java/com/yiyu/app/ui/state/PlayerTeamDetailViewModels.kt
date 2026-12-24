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
import com.yiyu.app.data.NbaRosterPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PlayerDetailViewModel(
    private val repo: AppRepository,
    private val athleteId: String,
) : ViewModel() {
    var detail by mutableStateOf<NbaPlayerDetail?>(null)
        private set
    var loading by mutableStateOf(true)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    private var dictTick by mutableIntStateOf(0)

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
    var schedule by mutableStateOf<List<EspnEvent>>(emptyList())
        private set
    var selectedTab by mutableIntStateOf(0)
        private set
    var loading by mutableStateOf(true)
        private set

    private var pendingJobs = 0
    private var dictTick by mutableIntStateOf(0)

    init {
        load(force = false)
    }

    fun selectTab(i: Int) {
        selectedTab = i.coerceIn(0, 1)
    }

    fun refresh() = load(force = true)

    private fun jobDone() {
        pendingJobs = (pendingJobs - 1).coerceAtLeast(0)
        loading = pendingJobs > 0
    }

    private fun load(force: Boolean) {
        pendingJobs = 3
        loading = true

        viewModelScope.launch {
            val list = runCatching { repo.loadNbaTeamRoster(espnTeamId, forceRefresh = force) }.getOrDefault(emptyList())
            if (!isActive) return@launch
            roster = list
            jobDone()
        }
        viewModelScope.launch {
            val st = runCatching {
                repo.loadLeagueStandingsList("basketball/nba", forceRefresh = force).firstOrNull { it.espnTeamId == espnTeamId }
            }.getOrNull()
            if (!isActive) return@launch
            standing = st
            jobDone()
        }
        viewModelScope.launch {
            val sc = runCatching { repo.loadNbaTeamSchedule(espnTeamId, forceRefresh = force) }.getOrDefault(emptyList())
            if (!isActive) return@launch
            schedule = sc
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

    fun playerDisplayName(en: String): String {
        dictTick
        return repo.playerCnFor(en)?.takeIf { it.isNotBlank() } ?: en
    }
}
