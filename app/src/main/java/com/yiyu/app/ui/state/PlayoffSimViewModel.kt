package com.yiyu.app.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yiyu.app.data.AppRepository
import com.yiyu.app.data.LeagueStandingRow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlayoffSimUiState(
    val rows: List<LeagueStandingRow> = emptyList(),
    val loading: Boolean = false,
    val loadedOnce: Boolean = false,
    val error: String? = null,
    val includePlayIn: Boolean = true,
)

class PlayoffSimViewModel(private val repo: AppRepository) : ViewModel() {
    private val _ui = MutableStateFlow(PlayoffSimUiState())
    val ui: StateFlow<PlayoffSimUiState> = _ui.asStateFlow()

    private var loadJob: Job? = null

    fun ensureLoaded() {
        val s = _ui.value
        if (!s.loadedOnce && s.rows.isEmpty()) {
            refresh(false)
        }
    }

    fun refresh(force: Boolean = true) {
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            _ui.update { it.copy(loading = true, error = if (it.rows.isEmpty()) null else it.error) }
            val list = try {
                repo.loadLeagueStandingsList("basketball/nba", force)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                emptyList()
            }
            if (!isActive) return@launch
            if (list.isNotEmpty()) {
                _ui.update { it.copy(rows = list, loading = false, loadedOnce = true, error = null) }
            } else {
                _ui.update {
                    it.copy(
                        loading = false,
                        loadedOnce = true,
                        error = if (it.rows.isEmpty()) "排名加载失败，请重试" else it.error,
                    )
                }
            }
        }
    }

    fun setIncludePlayIn(b: Boolean) {
        _ui.update { it.copy(includePlayIn = b) }
    }
}
