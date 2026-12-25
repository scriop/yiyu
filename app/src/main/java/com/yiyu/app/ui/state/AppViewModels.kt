package com.yiyu.app.ui.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.yiyu.app.data.AppRepository
import com.yiyu.app.data.BoardCategory
import com.yiyu.app.data.BoardTopic
import com.yiyu.app.data.FeedItem
import com.yiyu.app.data.HomeChannel
import com.yiyu.app.data.MatchEspnOverlay
import com.yiyu.app.data.MatchFilterLogic
import com.yiyu.app.data.MatchItem
import com.yiyu.app.data.MatchStatus
import com.yiyu.app.data.MatchSportFilter
import com.yiyu.app.data.PregameProb
import com.yiyu.app.data.TeamRecentGame
import com.yiyu.app.data.TeamSeasonLeaders
import com.yiyu.app.data.TeamSeasonProfileStats
import com.yiyu.app.data.ThreadDetail
import com.yiyu.app.data.WinProbMath
import com.yiyu.app.data.WinProbSummary
import com.yiyu.app.ui.navigation.MatchDetailRoute
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class SimpleVmFactory<T : ViewModel>(private val creator: () -> T) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T = modelClass.cast(creator())
}

data class FeedPageUiState(
    val items: List<FeedItem> = emptyList(),
    val initialLoading: Boolean = false,
    val refreshing: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
)

data class HomeUiState(
    val selectedIndex: Int = 0,
    val pages: Map<String, FeedPageUiState> = emptyMap(),
)

class HomeViewModel(private val repo: AppRepository) : ViewModel() {
    private val channels = AppRepository.HOME_CHANNELS
    private val _ui = MutableStateFlow(HomeUiState())
    val ui: StateFlow<HomeUiState> = _ui.asStateFlow()

    private val _scrollTopEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val scrollTopEvents: SharedFlow<String> = _scrollTopEvents.asSharedFlow()

    private val jobs = HashMap<String, Job>()

    init {
        ensureLoaded(0)
    }

    private fun updatePage(channelId: String, transform: (FeedPageUiState) -> FeedPageUiState) {
        val cur = _ui.value.pages[channelId] ?: FeedPageUiState()
        _ui.value = _ui.value.copy(pages = _ui.value.pages + (channelId to transform(cur)))
    }

    fun ensureLoaded(index: Int) {
        val id = channels.getOrElse(index) { channels[0] }.id
        val p = _ui.value.pages[id]
        if (p == null || (p.items.isEmpty() && p.error == null && !p.initialLoading)) {
            loadChannel(id, pull = false)
        }
    }

    fun selectChannel(index: Int) {
        val current = _ui.value.selectedIndex
        if (index == current) {
            val id = channels.getOrElse(current) { channels[0] }.id
            viewModelScope.launch { _scrollTopEvents.emit(id) }
            loadChannel(id, pull = true)
            return
        }
        _ui.value = _ui.value.copy(selectedIndex = index)
        ensureLoaded(index)
    }

    fun pullRefresh(index: Int) {
        val id = channels.getOrElse(index) { channels[0] }.id
        loadChannel(id, pull = true)
    }

    private fun loadChannel(channelId: String, pull: Boolean) {
        jobs[channelId]?.cancel()
        jobs[channelId] = viewModelScope.launch {
            if (!pull) {
                val cached = repo.cachedHomeFeed(channelId)
                if (!isActive) return@launch
                if (!cached.isNullOrEmpty()) {
                    updatePage(channelId) { it.copy(items = cached, initialLoading = false) }
                } else {
                    updatePage(channelId) { it.copy(initialLoading = true, error = null) }
                }
            } else {
                updatePage(channelId) { it.copy(refreshing = true, error = null) }
            }

            val result = repo.fetchHomeFeed(channelId)
            if (!isActive) return@launch
            result.onSuccess { list ->
                updatePage(channelId) {
                    it.copy(items = list, initialLoading = false, refreshing = false, error = null, notice = null)
                }
            }.onFailure { e ->
                if (e is CancellationException) throw e
                updatePage(channelId) { cur ->
                    if (cur.items.isEmpty()) {
                        cur.copy(initialLoading = false, refreshing = false, error = e.message ?: "加载失败，请重试")
                    } else {
                        cur.copy(initialLoading = false, refreshing = false, notice = "网络异常，已展示已有内容")
                    }
                }
                val failedPage = _ui.value.pages[channelId]
                if (failedPage?.notice != null) {
                    launch {
                        delay(2600)
                        if (isActive) updatePage(channelId) { it.copy(notice = null) }
                    }
                }
            }
        }
    }
}

data class ZoneUiState(
    val categories: List<BoardCategory> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val query: String = "",
    val expandedGroups: Set<String> = emptySet(),
)

fun pickFavTopics(cats: List<BoardCategory>): List<BoardTopic> {
    val all = cats.flatMap { it.topics }
    val preferred = listOf("/lakers", "/topic-daily", "/lol", "/warriors")
    val out = ArrayList<BoardTopic>()
    for (u in preferred) {
        all.firstOrNull { it.url == u }?.let { if (it !in out) out.add(it) }
    }
    for (t in all) {
        if (out.size >= 4) break
        if (t !in out) out.add(t)
    }
    return out.take(4)
}

fun favShortLabel(t: BoardTopic): String =
    t.name.removeSuffix("专区").removeSuffix("主干道").take(6)

class ZoneViewModel(private val repo: AppRepository) : ViewModel() {
    private val _ui = MutableStateFlow(ZoneUiState())
    val ui: StateFlow<ZoneUiState> = _ui.asStateFlow()

    init {
        load(false)
    }

    fun load(force: Boolean) {
        viewModelScope.launch {
            _ui.value = _ui.value.copy(loading = _ui.value.categories.isEmpty(), error = null)
            val cats = repo.loadCategories(force)
            if (!isActive) return@launch
            _ui.value = _ui.value.copy(
                categories = cats,
                loading = false,
                error = if (cats.isEmpty()) "专区列表加载失败，请重试" else null,
            )
        }
    }

    fun setQuery(q: String) {
        _ui.value = _ui.value.copy(query = q)
    }

    fun toggleGroup(name: String) {
        val cur = _ui.value.expandedGroups
        _ui.value = _ui.value.copy(
            expandedGroups = if (name in cur) cur - name else cur + name,
        )
    }
}

class BoardFeedViewModel(private val repo: AppRepository, private val url: String) : ViewModel() {
    private val _ui = MutableStateFlow(FeedPageUiState())
    val ui: StateFlow<FeedPageUiState> = _ui.asStateFlow()

    private var loadedOnce = false

    init {
        load(false)
    }

    fun load(pull: Boolean) {
        viewModelScope.launch {
            _ui.value = _ui.value.copy(
                initialLoading = !pull && _ui.value.items.isEmpty(),
                refreshing = pull,
                error = null,
            )
            val result = repo.loadTopicFeed(url)
            if (!isActive) return@launch
            loadedOnce = true
            result.onSuccess { list ->
                _ui.value = FeedPageUiState(items = list, initialLoading = false, refreshing = false, error = null)
            }.onFailure { e ->
                if (e is CancellationException) throw e
                _ui.value = _ui.value.copy(
                    initialLoading = false,
                    refreshing = false,
                    error = if (_ui.value.items.isEmpty()) e.message ?: "加载失败" else null,
                    notice = if (_ui.value.items.isNotEmpty()) "网络异常，展示已有内容" else null,
                )
            }
        }
    }
}

data class MatchUiState(
    val allMatches: List<MatchItem> = emptyList(),
    val espnMap: Map<String, MatchEspnOverlay> = emptyMap(),
    val selectedDay: String = "",
    val sportFilter: MatchSportFilter = MatchSportFilter.ALL,
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val espnLoading: Boolean = false,
    val filterTeamKeys: Set<String> = emptySet(),
)

class MatchViewModel(private val repo: AppRepository) : ViewModel() {
    private val _ui = MutableStateFlow(
        MatchUiState(
            selectedDay = MatchFilterLogic.formatBjDay(System.currentTimeMillis()),
            filterTeamKeys = repo.settingsStore.settings.value.matchTeamFilter,
        )
    )
    val ui: StateFlow<MatchUiState> = _ui.asStateFlow()

    private var hupuMatches: List<MatchItem> = emptyList()
    private val espnEnriched = HashMap<String, MatchItem>()
    private val knownEspn = HashMap<String, MatchEspnOverlay>()
    private var espnJob: Job? = null

    private var liveTickerStarted = false

    init {
        load(force = false)
        viewModelScope.launch {
            repo.settingsStore.settings.collect { s ->
                if (_ui.value.filterTeamKeys != s.matchTeamFilter) {
                    _ui.value = _ui.value.copy(filterTeamKeys = s.matchTeamFilter)
                }
            }
        }
        if (!liveTickerStarted) {
            liveTickerStarted = true
            viewModelScope.launch {
                while (isActive) {
                    delay(30_000L)
                    refreshLiveProbabilitiesSilently()
                }
            }
        }
    }

    private fun mergedMatches(): List<MatchItem> =
        hupuMatches.map { m -> espnEnriched[m.matchId] ?: m }

    private fun refreshLiveProbabilitiesSilently() {
        if (_ui.value.sportFilter == MatchSportFilter.FOOTBALL || _ui.value.sportFilter == MatchSportFilter.ESPORT) return
        val liveMatches = hupuMatches.filter { m -> espnEnriched[m.matchId]?.status == MatchStatus.LIVE }
        if (liveMatches.isEmpty()) return
        val enrichedMap = liveMatches.associate { it.matchId to espnEnriched[it.matchId]!! }
        viewModelScope.launch {
            val res = runCatching {
                repo.loadEspnProbOverlays(
                    baseOverlays = knownEspn,
                    enrichedMatches = enrichedMap,
                    forceRefresh = false,
                    maxItems = 12,
                    onBatch = { batch ->
                        if (isActive) {
                            knownEspn.putAll(batch)
                            _ui.value = _ui.value.copy(espnMap = knownEspn.toMap())
                        }
                    },
                )
            }.getOrNull() ?: return@launch
            knownEspn.putAll(res)
            _ui.value = _ui.value.copy(espnMap = knownEspn.toMap())
        }
    }

    fun load(force: Boolean) {
        viewModelScope.launch {
            _ui.value = _ui.value.copy(
                loading = _ui.value.allMatches.isEmpty(),
                refreshing = force && _ui.value.allMatches.isNotEmpty(),
                error = null,
            )
            val result = repo.loadAllMatches(forceRefresh = force)
            if (!isActive) return@launch
            result.onSuccess { list ->
                hupuMatches = list
                _ui.value = _ui.value.copy(
                    allMatches = mergedMatches(),
                    loading = false,
                    refreshing = false,
                    error = null,
                )
                loadEspnForVisible(forceEspn = force)
            }.onFailure { e ->
                if (e is CancellationException) throw e
                _ui.value = _ui.value.copy(
                    loading = false,
                    refreshing = false,
                    error = if (_ui.value.allMatches.isEmpty()) e.message ?: "赛程加载失败" else null,
                )
            }
        }
    }

    private fun loadEspnForVisible(forceEspn: Boolean) {
        espnJob?.cancel()
        if (_ui.value.sportFilter == MatchSportFilter.FOOTBALL || _ui.value.sportFilter == MatchSportFilter.ESPORT) {
            _ui.value = _ui.value.copy(espnLoading = false)
            return
        }
        val nbaVisible = MatchFilterLogic.filterMatches(hupuMatches, _ui.value.selectedDay, MatchSportFilter.ALL)
            .filter { MatchFilterLogic.isNbaMatch(it) }
        if (nbaVisible.isEmpty()) {
            _ui.value = _ui.value.copy(espnLoading = false)
            return
        }
        espnJob = viewModelScope.launch {
            _ui.value = _ui.value.copy(espnLoading = true)
            val sb = runCatching {
                repo.loadEspnScoreboardForNba(nbaVisible, forceRefresh = forceEspn)
            }.getOrNull()
            if (!isActive) return@launch
            if (sb != null && sb.enrichedMatches.isNotEmpty()) {
                espnEnriched.putAll(sb.enrichedMatches)
                knownEspn.putAll(sb.baseOverlays)
                _ui.value = _ui.value.copy(
                    allMatches = mergedMatches(),
                    espnMap = knownEspn.toMap(),
                    espnLoading = true,
                )
                runCatching {
                    repo.loadEspnProbOverlays(
                        baseOverlays = knownEspn,
                        enrichedMatches = sb.enrichedMatches,
                        forceRefresh = forceEspn,
                        maxItems = 24,
                        onBatch = { batch ->
                            if (isActive) {
                                knownEspn.putAll(batch)
                                _ui.value = _ui.value.copy(espnMap = knownEspn.toMap())
                            }
                        },
                    )
                }
            }
            if (!isActive) return@launch
            _ui.value = _ui.value.copy(espnMap = knownEspn.toMap(), espnLoading = false)
        }
    }

    fun selectDay(day: String) {
        if (_ui.value.selectedDay == day) return
        _ui.value = _ui.value.copy(selectedDay = day)
        loadEspnForVisible(forceEspn = false)
    }

    fun setSportFilter(filter: MatchSportFilter) {
        if (_ui.value.sportFilter == filter) return
        _ui.value = _ui.value.copy(sportFilter = filter)
        loadEspnForVisible(forceEspn = false)
    }

    fun clearTeamFilter() {
        repo.settingsStore.setMatchTeamFilter(emptySet())
    }
}

data class ThreadDetailUiState(
    val detail: ThreadDetail? = null,
    val loading: Boolean = true,
    val error: String? = null,
)

class ThreadDetailViewModel(private val repo: AppRepository, private val tid: String) : ViewModel() {
    private val _ui = MutableStateFlow(ThreadDetailUiState())
    val ui: StateFlow<ThreadDetailUiState> = _ui.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _ui.value = _ui.value.copy(loading = _ui.value.detail == null, error = null)
            val result = repo.loadThreadDetail(tid, forceRefresh = _ui.value.detail != null)
            if (!isActive) return@launch
            result.onSuccess { d ->
                _ui.value = ThreadDetailUiState(detail = d, loading = false, error = null)
            }.onFailure { e ->
                if (e is CancellationException) throw e
                _ui.value = _ui.value.copy(loading = false, error = e.message ?: "帖子加载失败")
            }
        }
    }
}

class MatchDetailViewModel(
    private val repo: AppRepository,
    private val route: MatchDetailRoute,
) : ViewModel() {
    private val hasEspnSummarySource: Boolean = route.eventId != null && route.leaguePath == "basketball/nba"

    var summary by mutableStateOfNullable(WinProbSummary::class.java)
        private set
    var summaryLoading by mutableStateOfBool(hasEspnSummarySource)
        private set

    var playByPlay by androidx.compose.runtime.mutableStateOf<com.yiyu.app.data.HupuPlayByPlay?>(null)
        private set
    var playByPlayLoading by mutableStateOfBool(false)
        private set
    var playByPlayError by mutableStateOfNullable(String::class.java)
        private set

    var selectedIndex by mutableIntStateOfInitial(0)
    private var userScrubbed = false

    var seasonLeadersHome by androidx.compose.runtime.mutableStateOf<TeamSeasonLeaders?>(null)
        private set
    var seasonLeadersAway by androidx.compose.runtime.mutableStateOf<TeamSeasonLeaders?>(null)
        private set
    var seasonProfilesHome by androidx.compose.runtime.mutableStateOf<TeamSeasonProfileStats?>(null)
        private set
    var seasonProfilesAway by androidx.compose.runtime.mutableStateOf<TeamSeasonProfileStats?>(null)
        private set
    var last5GamesHome by androidx.compose.runtime.mutableStateOf<List<TeamRecentGame>>(emptyList())
        private set
    var last5GamesAway by androidx.compose.runtime.mutableStateOf<List<TeamRecentGame>>(emptyList())
        private set
    var previewExtraLoading by mutableStateOfBool(false)
        private set
    private var previewExtrasKey: String = ""

    val pregameFromRoute: PregameProb? =
        if (route.preModelHomePct != null && route.preModelAwayPct != null) {
            PregameProb(
                homePct = route.preModelHomePct,
                awayPct = route.preModelAwayPct,
            )
        } else null

    private var liveMatch by androidx.compose.runtime.mutableStateOf<MatchItem?>(null)
    val displayMatch: MatchItem
        get() = liveMatch ?: route.toMatchItem()

    private fun currentStatus(): MatchStatus = displayMatch.status
    private fun currentStartMs(): Long = displayMatch.startTimeMs.takeIf { it > 0L } ?: route.startTimeMs

    private var metaRunning = false
    private var lastPbpKey: String? = null

    init {
        viewModelScope.launch { refreshMatchMetaNow(force = false) }
        if (hasEspnSummarySource) {
            loadSummary()
            viewModelScope.launch {
                while (isActive) {
                    delay(20_000L)
                    if (!isActive) break
                    val wasFinished = currentStatus() == MatchStatus.FINISHED
                    refreshMatchMetaNow(force = true)
                    val nowFinished = currentStatus() == MatchStatus.FINISHED
                    if (!nowFinished || !wasFinished) {
                        loadSummary(silent = true, force = true)
                    }
                    if (nowFinished) break
                }
            }
        } else {
            viewModelScope.launch {
                while (isActive && currentStatus() != MatchStatus.FINISHED) {
                    delay(30_000L)
                    if (!isActive || currentStatus() == MatchStatus.FINISHED) break
                    refreshMatchMetaNow(force = false)
                }
            }
        }
        if (route.isNba) {
            loadPlayByPlay(forceRefresh = false)
        }
    }

    private suspend fun refreshMatchMetaNow(force: Boolean) {
        if (metaRunning) return
        metaRunning = true
        try {
            val base = repo.loadAllMatches(forceRefresh = false).getOrNull()
                ?.firstOrNull { it.matchId == route.matchId }
                ?: liveMatch
                ?: route.toMatchItem()
            val merged = if (MatchFilterLogic.isNbaMatch(base)) {
                val sb = runCatching { repo.loadEspnScoreboardForNba(listOf(base), forceRefresh = force) }.getOrNull()
                sb?.enrichedMatches?.get(base.matchId) ?: base
            } else base
            liveMatch = merged
            if (route.isNba) loadPlayByPlay(forceRefresh = false)
        } finally {
            metaRunning = false
        }
    }

    fun loadPlayByPlay(forceRefresh: Boolean) {
        val completed = currentStatus() == MatchStatus.FINISHED
        val day = MatchFilterLogic.formatBjDay(currentStartMs())
        val key = "$day|$completed"
        if (!forceRefresh && lastPbpKey == key && (playByPlay != null || playByPlayLoading)) return
        lastPbpKey = key
        viewModelScope.launch {
            playByPlayLoading = true
            playByPlayError = null
            try {
                val gameId = repo.loadHupuNbaGameId(day, route.homeName, route.awayName, forceRefresh)
                if (gameId == null) {
                    if (isActive) {
                        playByPlayLoading = false
                        playByPlayError = "暂未收录该场比赛的文字实录页"
                    }
                    return@launch
                }
                val result = repo.loadHupuPlayByPlay(gameId, completed, forceRefresh)
                if (!isActive) return@launch
                result.onSuccess { pbp ->
                    playByPlay = pbp
                    playByPlayLoading = false
                    playByPlayError = null
                }.onFailure { e ->
                    if (e is CancellationException) throw e
                    playByPlayLoading = false
                    playByPlayError = e.message ?: "文字直播加载失败"
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                if (!isActive) return@launch
                playByPlayLoading = false
                playByPlayError = e.message ?: "文字直播加载失败"
            }
        }
    }

    fun retrySummary() {
        viewModelScope.launch { refreshMatchMetaNow(force = true) }
        loadSummary(force = true)
    }

    private var boxNameSyncStarted = false

    private fun loadSummary(silent: Boolean = false, force: Boolean = false) {
        viewModelScope.launch {
            val wasNull = summary == null
            if (!silent) summaryLoading = true
            val rawSummary = repo.loadMatchSummary(
                eventId = route.eventId!!,
                leaguePath = route.leaguePath!!,
                matchCompleted = currentStatus() == MatchStatus.FINISHED,
                forceRefresh = force,
            )
            if (!isActive) return@launch
            if (rawSummary != null) {
                val s = repo.applyPlayerCnNames(rawSummary)
                summary = s
                if (s.points.isNotEmpty() && !userScrubbed) {
                    selectedIndex = WinProbMath.defaultReplayIndex(s.points)
                }
                maybeSyncBoxPlayerNames(s)
                val hid = s.homeTeamEspnId.ifBlank { s.playerBoxes.firstOrNull { b -> b.homeAway == "home" }?.teamEspnId.orEmpty() }
                val aid = s.awayTeamEspnId.ifBlank { s.playerBoxes.firstOrNull { b -> b.homeAway == "away" }?.teamEspnId.orEmpty() }
                if (hid.isNotBlank() && aid.isNotBlank()) {
                    loadPreviewExtras(hid, aid, force = force)
                }
            } else if (wasNull) {
                summary = null
            }
            summaryLoading = false
        }
    }

    private fun maybeSyncBoxPlayerNames(current: WinProbSummary) {
        if (!route.isNba || boxNameSyncStarted || current.playerBoxes.isEmpty()) return
        boxNameSyncStarted = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val day = MatchFilterLogic.formatBjDay(currentStartMs())
                val gameId = repo.loadHupuNbaGameId(day, route.homeName, route.awayName, false) ?: return@launch
                val ok = repo.mergeNbaPlayerNamesFromBoxScore(gameId)
                if (!ok || !isActive) return@launch
                val cur = summary ?: return@launch
                val updated = repo.applyPlayerCnNames(cur)
                if (updated.playerBoxes != cur.playerBoxes) summary = updated
                seasonLeadersHome?.let { seasonLeadersHome = repo.localizeSeasonLeaders(it) }
                seasonLeadersAway?.let { seasonLeadersAway = repo.localizeSeasonLeaders(it) }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
            }
        }
    }

    private fun loadPreviewExtras(homeId: String, awayId: String, force: Boolean) {
        val key = "$homeId:$awayId"
        if (!force && previewExtrasKey == key) return
        previewExtrasKey = key
        viewModelScope.launch {
            previewExtraLoading = true
            try {
                val result = coroutineScope {
                    val a1 = async { runCatching { repo.loadTeamSeasonLeaders(homeId, awayId, force) }.getOrNull() }
                    val a2 = async { runCatching { repo.loadTeamSeasonProfiles(homeId, awayId, force) }.getOrNull() }
                    val a3 = async { runCatching { repo.loadTeamLastGames(homeId, force) }.getOrDefault(emptyList()) }
                    val a4 = async { runCatching { repo.loadTeamLastGames(awayId, force) }.getOrDefault(emptyList()) }
                    Triple(a1.await(), a2.await(), Pair(a3.await(), a4.await()))
                }
                if (!isActive) return@launch
                result.first?.let {
                    seasonLeadersHome = it.first
                    seasonLeadersAway = it.second
                }
                result.second?.let {
                    seasonProfilesHome = it.first
                    seasonProfilesAway = it.second
                }
                last5GamesHome = result.third.first
                last5GamesAway = result.third.second
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
            } finally {
                if (currentCoroutineContext().isActive) previewExtraLoading = false
            }
        }
    }

    fun selectPoint(index: Int) {
        val pts = summary?.points.orEmpty()
        if (pts.isEmpty()) return
        userScrubbed = true
        selectedIndex = index.coerceIn(0, pts.lastIndex)
    }

    fun jumpToMinute(minute: Double) {
        val pts = summary?.points.orEmpty()
        if (pts.isEmpty()) return
        userScrubbed = true
        selectedIndex = WinProbMath.nearestIndexForMinute(pts, minute)
    }

    fun jumpToEnd() {
        val pts = summary?.points.orEmpty()
        if (pts.isEmpty()) return
        userScrubbed = false
        selectedIndex = pts.lastIndex
    }

    private fun <T> mutableStateOfNullable(type: Class<T>) = androidx.compose.runtime.mutableStateOf<T?>(null)
    private fun mutableStateOfBool(initial: Boolean) = androidx.compose.runtime.mutableStateOf(initial)
    private fun mutableIntStateOfInitial(initial: Int) = androidx.compose.runtime.mutableIntStateOf(initial)
}

class SearchViewModel(private val repo: AppRepository) : ViewModel() {
    var query by androidx.compose.runtime.mutableStateOf("")
        private set
    var loading by androidx.compose.runtime.mutableStateOf(false)
        private set
    var results by androidx.compose.runtime.mutableStateOf<List<FeedItem>?>(null)
        private set
    var error by androidx.compose.runtime.mutableStateOf<String?>(null)
        private set
    var hotWords by androidx.compose.runtime.mutableStateOf<List<String>>(emptyList())
        private set

    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            hotWords = runCatching { repo.loadTrendingKeywords() }.getOrDefault(emptyList()).take(10)
        }
    }

    fun onQueryChange(q: String, immediate: Boolean = false) {
        query = q
        searchJob?.cancel()
        if (q.trim().isEmpty()) {
            results = null
            loading = false
            error = null
            return
        }
        searchJob = viewModelScope.launch {
            if (!immediate) delay(380)
            runSearchNow(q)
        }
    }

    fun submitSearch() {
        searchJob?.cancel()
        if (query.trim().isEmpty()) return
        searchJob = viewModelScope.launch { runSearchNow(query) }
    }

    private suspend fun runSearchNow(q: String) {
        loading = true
        error = null
        val r = repo.searchThreads(q)
        if (!currentCoroutineContext().isActive) return
        loading = false
        r.onSuccess {
            results = it
            error = null
        }.onFailure { e ->
            if (e is CancellationException) throw e
            error = e.message ?: "搜索失败"
        }
    }
}
