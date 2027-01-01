package com.yiyu.app.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yiyu.app.data.AppRepository
import com.yiyu.app.data.TeamDirectory
import com.yiyu.app.data.TradeHubEntry
import com.yiyu.app.data.TradeHubLogic
import com.yiyu.app.data.decodeRecentEntries
import com.yiyu.app.data.runTradeTranslationBatch
import com.yiyu.app.data.selectTradeTranslationCandidates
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
    val activeTranslationIds: Set<String> = emptySet(),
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
    private var translateSeq: Long = 0L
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
                val mergedPair = if (txList != null || shList != null) {
                    TradeHubLogic.mergeTradeSources(txList ?: cur.trades, shList ?: cur.shams) { en ->
                        runCatching { repo.playerCnFor(en) }.getOrNull()
                    }
                } else null
                val nextTrades = mergedPair?.first ?: cur.trades
                val nextShams = mergedPair?.second ?: cur.shams

                _ui.value = cur.copy(
                    trades = nextTrades,
                    shams = nextShams,
                    loading = false,
                    refreshing = false,
                    loadedOnce = true,
                    txFailed = txList == null,
                    shamsFailed = shList == null,
                )
                startTranslations()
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

    private fun followedTeamKeysNow(): Set<String> =
        decodeRecentEntries(repo.settingsStore.settings.value.followedTeamsJson)
            .mapNotNull { TeamDirectory.keyForInLeague("basketball/nba", it.name) }
            .toSet()

    private fun currentDisplayList(): List<TradeHubEntry> {
        val s = _ui.value
        return TradeHubLogic.filterEntries(
            trades = s.trades,
            shams = s.shams,
            tab = s.tab,
            followOnly = s.followOnly,
            followedTeamKeys = followedTeamKeysNow(),
            selectedTeamKeys = s.teamKeys,
            includeOfficialOther = s.includeOfficialOther,
        )
    }

    fun startTranslations(priorityIds: List<String> = emptyList()) {
        translateJob?.cancel()
        val seq = ++translateSeq
        val cur = _ui.value
        val base = selectTradeTranslationCandidates(currentDisplayList(), cur.translations, priorityIds).toMutableList()
        if (priorityIds.isNotEmpty()) {
            val allKnown = cur.trades + cur.shams
            val manual = priorityIds.mapNotNull { pid -> allKnown.firstOrNull { it.id == pid } }
                .filter {
                    it.rawText.isNotBlank() && cur.translations[it.id].isNullOrBlank() &&
                        (it.entryType == "shams" || it.entryType == "official_other" || it.origin.startsWith("shams"))
                }
            for (e in manual.asReversed()) {
                base.removeAll { it.id == e.id }
                base.add(0, e)
            }
        }
        if (base.isEmpty()) {
            _ui.update { if (it.activeTranslationIds.isEmpty()) it else it.copy(activeTranslationIds = emptySet()) }
            return
        }
        translateJob = viewModelScope.launch {
            runTradeTranslationBatch(
                candidates = base,
                translate = { item ->
                    try {
                        repo.translateTradeText(item.rawText)
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (e: Exception) {
                        null
                    }
                },
                onBatchStart = { ids ->
                    if (seq == translateSeq) _ui.update { it.copy(activeTranslationIds = ids) }
                },
                onItemResult = { entryId, zh ->
                    if (!zh.isNullOrBlank()) {
                        _ui.update {
                            it.copy(
                                translations = it.translations + (entryId to zh),
                                translationFailedIds = it.translationFailedIds - entryId,
                            )
                        }
                    } else {
                        _ui.update { it.copy(translationFailedIds = it.translationFailedIds + entryId) }
                    }
                },
                onBatchEnd = {
                    if (seq == translateSeq) _ui.update { it.copy(activeTranslationIds = emptySet()) }
                },
            )
        }
    }

    fun requestTranslation(id: String) {
        _ui.update { it.copy(translationFailedIds = it.translationFailedIds - id) }
        startTranslations(priorityIds = listOf(id))
    }

    fun ensureVisibleTranslations(visibleIds: List<String>) {
        if (translateJob?.isActive == true) return
        val s = _ui.value
        val candIds = selectTradeTranslationCandidates(currentDisplayList(), s.translations).map { it.id }.toSet()
        val priority = visibleIds.filter { it in candIds && s.translations[it].isNullOrBlank() }.distinct().take(4)
        if (priority.isEmpty()) return
        startTranslations(priorityIds = priority)
    }

    fun selectTab(i: Int) {
        _ui.value = _ui.value.copy(tab = i.coerceIn(0, 2))
        startTranslations()
    }

    fun toggleOriginal(id: String) {
        val cur = _ui.value
        val next = if (id in cur.originalIds) cur.originalIds - id else cur.originalIds + id
        _ui.update { it.copy(originalIds = next) }
        if (_ui.value.translations[id].isNullOrBlank()) requestTranslation(id)
    }

    fun toggleExpand(id: String) {
        val cur = _ui.value
        val next = if (id in cur.expandedIds) cur.expandedIds - id else cur.expandedIds + id
        _ui.value = cur.copy(expandedIds = next)
    }

    fun setFollowOnly(b: Boolean) {
        _ui.value = _ui.value.copy(followOnly = b)
        startTranslations()
    }

    fun toggleSingleTeamKey(k: String) {
        _ui.update { cur ->
            if (!cur.followOnly && cur.teamKeys == setOf(k)) cur.copy(teamKeys = emptySet())
            else cur.copy(teamKeys = setOf(k), followOnly = false)
        }
        startTranslations()
    }

    fun clearTeamSelection() {
        _ui.update { it.copy(teamKeys = emptySet(), followOnly = false) }
        startTranslations()
    }

    fun setFollowOnlyQuick(b: Boolean) {
        _ui.update { cur ->
            cur.copy(followOnly = b, teamKeys = if (b) emptySet() else cur.teamKeys)
        }
        startTranslations()
    }

    fun toggleTeamKey(k: String) {
        val cur = _ui.value
        val nextKeys = if (k in cur.teamKeys) cur.teamKeys - k else cur.teamKeys + k
        _ui.value = cur.copy(followOnly = false, teamKeys = nextKeys)
        startTranslations()
    }

    fun setIncludeOfficialOther(b: Boolean) {
        _ui.value = _ui.value.copy(includeOfficialOther = b)
        startTranslations()
    }

    fun resetFilters() {
        _ui.value = _ui.value.copy(followOnly = false, teamKeys = emptySet(), includeOfficialOther = false)
        startTranslations()
    }
}
