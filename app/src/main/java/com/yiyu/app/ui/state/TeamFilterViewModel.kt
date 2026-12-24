package com.yiyu.app.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yiyu.app.data.AppRepository
import com.yiyu.app.data.AppSettings
import com.yiyu.app.data.MatchItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class TeamFilterViewModel(private val repo: AppRepository) : ViewModel() {

    val settings: StateFlow<AppSettings> = repo.settingsStore.settings

    private val _matches = MutableStateFlow<List<MatchItem>>(emptyList())
    val matches: StateFlow<List<MatchItem>> = _matches.asStateFlow()

    private val _loading = MutableStateFlow(true)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _loading.value = _matches.value.isEmpty()
            try {
                val r = repo.loadAllMatches(forceRefresh = _matches.value.isNotEmpty())
                if (!isActive) return@launch
                r.onSuccess { _matches.value = it }
                _loading.value = false
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                if (isActive) _loading.value = false
            }
        }
    }

    fun setSelected(keys: Set<String>) {
        repo.settingsStore.setMatchTeamFilter(keys)
    }

    fun toggle(key: String) {
        val cur = repo.settingsStore.settings.value.matchTeamFilter
        val next = if (key in cur) cur - key else cur + key
        repo.settingsStore.setMatchTeamFilter(next)
    }
}
