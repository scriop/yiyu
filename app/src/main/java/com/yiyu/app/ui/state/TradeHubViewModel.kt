package com.yiyu.app.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yiyu.app.data.AppRepository
import com.yiyu.app.data.TradeHubEntry
import com.yiyu.app.data.TradeHubLogic
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class TradeHubUiState(
    val tab: Int = 0,
    val loading: Boolean = false,
    val loadedOnce: Boolean = false,
    val refreshing: Boolean = false,
    val trades: List<TradeHubEntry> = emptyList(),
    val shams: List<TradeHubEntry> = emptyList(),
    val translations: Map<String, String> = emptyMap(),
    val originalIds: Set<String> = emptySet(),
    val expandedIds: Set<String> = emptySet(),
    val followOnly: Boolean = false,
    val teamKeys: Set<String> = emptySet(),
    val includeOfficialOther: Boolean = false,
    val txFailed: Boolean = false,
    val shamsFailed: Boolean = false,
    val translationFailedIds: Set<String> = emptySet(),
)

class TradeHubViewModel(
    private val repo: AppRepository,
    initialTab: Int = 0,
) : ViewModel() {
    private val _ui = MutableStateFlow(TradeHubUiState(tab = initialTab.coerceIn(0, 2)))
    val ui: StateFlow<TradeHubUiState> = _ui.asStateFlow()

    val filterActive: Boolean
        get() = _ui.value.followOnly || _ui.value.teamKeys.isNotEmpty() || _ui.value.includeOfficialOther

    private var loadJob: Job? = null
    private var translateJob: Job? = null
    private var enrichJob: Job? = null
    private val assetFallbackZh = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val assetFallbackTried = java.util.Collections.synchronizedSet(LinkedHashSet<String>())

    fun ensureLoaded() {
        if (!_ui.value.loadedOnce && _ui.value.trades.isEmpty() && _ui.value.shams.isEmpty()) {
            load(false)
        } else if (_ui.value.loadedOnce) {
            startTradeNameEnrichment()
        }
    }

    fun refresh() {
        load(true)
    }

    private fun load(force: Boolean) {
        if (loadJob?.isActive == true || _ui.value.loading || _ui.value.refreshing) return
        val hadAny = _ui.value.trades.isNotEmpty() || _ui.value.shams.isNotEmpty()
        _ui.value = _ui.value.copy(
            loading = !hadAny,
            refreshing = force && hadAny,
        )
        loadJob = viewModelScope.launch {
            coroutineScope {
                val txDeferred = async {
                    try {
                        repo.loadNbaTransactions(forceRefresh = force)
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (e: Exception) {
                        Result.failure<List<TradeHubEntry>>(e)
                    }
                }
                val shDeferred = async {
                    try {
                        repo.loadShamsShortstops(forceRefresh = force)
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (e: Exception) {
                        Result.failure<List<TradeHubEntry>>(e)
                    }
                }
                val txRes = txDeferred.await()
                val shRes = shDeferred.await()
                if (!isActive) return@coroutineScope

                val cur = _ui.value
                val txList = if (txRes.isSuccess) txRes.getOrNull() else null
                val shList = if (shRes.isSuccess) shRes.getOrNull() else null
                val nextTrades = if (txList != null && (txList.isNotEmpty() || cur.trades.isEmpty())) txList else cur.trades
                val nextShams = if (shList != null && (shList.isNotEmpty() || cur.shams.isEmpty())) shList else cur.shams

                _ui.value = cur.copy(
                    trades = nextTrades,
                    shams = nextShams,
                    loading = false,
                    refreshing = false,
                    loadedOnce = true,
                    txFailed = txList == null,
                    shamsFailed = shList == null,
                )
                startTranslations(nextTrades, nextShams)
                startTradeNameEnrichment()
            }
        }
    }

    private fun applyLocalTradeNamesOnIo() {
        _ui.update { cur ->
            val next = cur.trades.map { e ->
                TradeHubLogic.applyTradeAssetNameOverrides(
                    TradeHubLogic.remapTradeEntryAssets(e) { en -> repo.playerCnFor(en) },
                    assetFallbackZh,
                )
            }
            if (next == cur.trades) cur else cur.copy(trades = next)
        }
    }

    private fun startTradeNameEnrichment() {
        if (_ui.value.trades.none { it.entryType == "trade" }) return
        enrichJob?.cancel()
        enrichJob = viewModelScope.launch(Dispatchers.IO) {
            applyLocalTradeNamesOnIo()
            runCatching { repo.syncAllNbaRosterPlayerNames(force = false) }
            if (!isActive) return@launch
            applyLocalTradeNamesOnIo()

            val remaining = TradeHubLogic.findUntranslatedPlayerAssets(_ui.value.trades)
                .filter { it !in assetFallbackTried }
                .take(30)
            if (remaining.isEmpty()) return@launch
            remaining.forEach { assetFallbackTried.add(it) }
            val translated = runCatching { repo.translateTradePlayerNames(remaining) }.getOrDefault(emptyMap())
            if (!isActive || translated.isEmpty()) return@launch
            assetFallbackZh.putAll(translated)
            applyLocalTradeNamesOnIo()
        }
    }

    private fun startTranslations(trades: List<TradeHubEntry>, shamsList: List<TradeHubEntry>) {
        translateJob?.cancel()
        val officialTargets = trades.filter { it.entryType == "official_other" && it.rawText.isNotBlank() }
        val shamsTargets = shamsList.filter { it.entryType == "shams" && it.rawText.isNotBlank() }
        val targets = officialTargets + shamsTargets
        if (targets.isEmpty()) return
        translateJob = viewModelScope.launch {
            for (item in targets) {
                if (!isActive) return@launch
                val zh = try {
                    repo.translateTradeText(item.rawText)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (e: Exception) {
                    null
                }
                if (!isActive) return@launch
                val cur = _ui.value
                if (!zh.isNullOrBlank()) {
                    _ui.value = cur.copy(
                        translations = cur.translations + (item.id to zh),
                        translationFailedIds = cur.translationFailedIds - item.id,
                    )
                } else {
                    _ui.value = cur.copy(
                        translationFailedIds = cur.translationFailedIds + item.id,
                    )
                }
            }
        }
    }

    fun selectTab(i: Int) {
        _ui.value = _ui.value.copy(tab = i.coerceIn(0, 2))
    }

    fun toggleOriginal(id: String) {
        val cur = _ui.value
        val next = if (id in cur.originalIds) cur.originalIds - id else cur.originalIds + id
        _ui.value = cur.copy(originalIds = next)
    }

    fun toggleExpand(id: String) {
        val cur = _ui.value
        val next = if (id in cur.expandedIds) cur.expandedIds - id else cur.expandedIds + id
        _ui.value = cur.copy(expandedIds = next)
    }

    fun setFollowOnly(b: Boolean) {
        _ui.value = _ui.value.copy(followOnly = b)
    }

    fun toggleTeamKey(k: String) {
        val cur = _ui.value
        val nextKeys = if (k in cur.teamKeys) cur.teamKeys - k else cur.teamKeys + k
        _ui.value = cur.copy(followOnly = false, teamKeys = nextKeys)
    }

    fun setIncludeOfficialOther(b: Boolean) {
        _ui.value = _ui.value.copy(includeOfficialOther = b)
    }

    fun resetFilters() {
        _ui.value = _ui.value.copy(followOnly = false, teamKeys = emptySet(), includeOfficialOther = false)
    }
}
