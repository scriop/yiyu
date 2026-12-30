package com.yiyu.app.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yiyu.app.data.AppRepository
import com.yiyu.app.data.NbaInjuryTeamGroup
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

data class InjuriesHubUiState(
    val groups: List<NbaInjuryTeamGroup> = emptyList(),
    val loading: Boolean = false,
    val loadedOnce: Boolean = false,
    val refreshing: Boolean = false,
    val error: String? = null,
    val statusFilter: Int = 0,
    val followOnly: Boolean = false,
)

class InjuriesHubViewModel(private val repo: AppRepository) : ViewModel() {
    private val _ui = MutableStateFlow(InjuriesHubUiState())
    val ui: StateFlow<InjuriesHubUiState> = _ui.asStateFlow()

    private var loadJob: Job? = null

    fun ensureLoaded() {
        val s = _ui.value
        if (!s.loadedOnce && s.groups.isEmpty() && loadJob?.isActive != true) {
            load(false)
        }
    }

    fun refresh() {
        load(true)
    }

    fun selectStatusFilter(i: Int) {
        _ui.update { it.copy(statusFilter = i.coerceIn(0, 2)) }
    }

    fun setFollowOnly(b: Boolean) {
        _ui.update { it.copy(followOnly = b) }
    }

    private fun load(force: Boolean) {
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            val hasData = _ui.value.groups.isNotEmpty()
            _ui.update {
                it.copy(
                    loading = !hasData,
                    refreshing = force && hasData,
                    error = if (it.groups.isEmpty()) null else it.error,
                )
            }
            val res = try {
                repo.loadNbaInjuriesHub(forceRefresh = force)
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                null
            }
            if (!isActive) return@launch
            if (res != null && res.isSuccess) {
                val list = res.getOrDefault(emptyList())
                _ui.update {
                    it.copy(
                        groups = list,
                        loading = false,
                        refreshing = false,
                        loadedOnce = true,
                        error = null,
                    )
                }
            } else {
                _ui.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        loadedOnce = true,
                        error = "伤病数据加载失败",
                    )
                }
            }
        }
    }
}
