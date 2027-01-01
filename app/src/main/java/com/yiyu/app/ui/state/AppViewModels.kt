package com.yiyu.app.ui.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.yiyu.app.AppForegroundTracker
import com.yiyu.app.data.AppRepository
import com.yiyu.app.data.BoardCategory
import com.yiyu.app.data.BoardTopic
import com.yiyu.app.data.ContentBlock
import com.yiyu.app.data.FloorSubReply
import com.yiyu.app.data.FeedItem
import com.yiyu.app.data.HomeChannel
import com.yiyu.app.data.parseVisibleHomeChannelIds
import com.yiyu.app.data.resolveHomeDefaultChannelId
import com.yiyu.app.data.sortZoneCategoriesNbaFirst
import com.yiyu.app.data.MatchEspnOverlay
import com.yiyu.app.data.MatchFilterLogic
import com.yiyu.app.data.MatchItem
import com.yiyu.app.data.MatchStatus
import com.yiyu.app.data.NbaInjuryPlayerItem
import com.yiyu.app.data.TeamDirectory
import com.yiyu.app.data.TeamNewsLogic
import com.yiyu.app.data.decodeRecentEntries
import com.yiyu.app.data.selectFavStripMatchesByNames
import com.yiyu.app.data.MatchSportFilter
import com.yiyu.app.data.PregameProb
import com.yiyu.app.data.TeamRecentGame
import com.yiyu.app.data.ShotPoint
import com.yiyu.app.data.TeamSeasonLeaders
import com.yiyu.app.data.TeamSeasonProfileStats
import com.yiyu.app.data.ReplyItem
import com.yiyu.app.data.decodeSearchHistory
import com.yiyu.app.data.SaveResult
import com.yiyu.app.data.SavedThreadItem
import com.yiyu.app.data.SettingsStore
import com.yiyu.app.data.ThreadDetail
import com.yiyu.app.data.WinProbMath
import com.yiyu.app.data.WinProbSummary
import com.yiyu.app.data.autoNearestDayTarget
import com.yiyu.app.data.resolveDefaultSport
import com.yiyu.app.data.sportFilterToKey
import com.yiyu.app.ui.components.LiquidToastBus
import com.yiyu.app.ui.navigation.MatchDetailRoute
import com.yiyu.app.data.RecentEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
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
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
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
    val visibleChannels: List<HomeChannel> = AppRepository.HOME_CHANNELS,
)

data class FollowPlayerStatus(
    val athleteId: String,
    val name: String,
    val headshotUrl: String?,
    val tag: String,
    val tagType: Int,
    val detail: String,
)

data class FollowNewsRow(
    val teamAbbr: String,
    val teamShort: String,
    val item: FeedItem,
)

class HomeViewModel(private val repo: AppRepository) : ViewModel() {
    private val _ui = MutableStateFlow(HomeUiState())
    val ui: StateFlow<HomeUiState> = _ui.asStateFlow()

    private val _scrollTopEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val scrollTopEvents: SharedFlow<String> = _scrollTopEvents.asSharedFlow()

    private val jobs = HashMap<String, Job>()
    private fun curChannels(): List<HomeChannel> = _ui.value.visibleChannels.ifEmpty { AppRepository.HOME_CHANNELS }

    private fun updatePage(channelId: String, transform: (FeedPageUiState) -> FeedPageUiState) {
        val cur = _ui.value.pages[channelId] ?: FeedPageUiState()
        _ui.value = _ui.value.copy(pages = _ui.value.pages + (channelId to transform(cur)))
    }

    fun ensureLoaded(index: Int) {
        val cs = curChannels()
        val id = cs.getOrElse(index) { cs[0] }.id
        val p = _ui.value.pages[id]
        if (p == null || (p.items.isEmpty() && p.error == null && !p.initialLoading)) {
            loadChannel(id, pull = false)
        }
    }

    fun selectChannel(index: Int) {
        val cs = curChannels()
        if (index !in cs.indices) return
        val current = _ui.value.selectedIndex
        if (index == current) {
            val id = cs[current].id
            viewModelScope.launch { _scrollTopEvents.emit(id) }
            loadChannel(id, pull = true)
            return
        }
        _ui.value = _ui.value.copy(selectedIndex = index)
        ensureLoaded(index)
    }

    fun pullRefresh(index: Int) {
        val cs = curChannels()
        val id = cs.getOrElse(index) { cs[0] }.id
        loadChannel(id, pull = true)
    }

    var followTeamsSchedule by mutableStateOf<List<MatchItem>>(emptyList())
        private set
    var followPlayerStatuses by mutableStateOf<List<FollowPlayerStatus>>(emptyList())
        private set
    var followNews by mutableStateOf<List<FollowNewsRow>>(emptyList())
        private set
    var followTeamCount by mutableIntStateOf(0)
        private set
    var followNewsLoadingMore by mutableStateOf(false)
        private set
    var followNewsHasNext by mutableStateOf(true)
        private set
    private var followJob: Job? = null
    private var followMoreJob: Job? = null
    private val followNewsTeams = LinkedHashMap<String, RecentEntry>()
    private val followNewsNextPage = HashMap<String, Int>()
    private val followNewsDone = HashSet<String>()
    private val followNewsSeenTids = HashSet<String>()
    private var followNewsFailStreak = 0
    private var followMoreFailAtMs = 0L

    private suspend fun fetchFollowNewsPage(entry: RecentEntry, page: Int, forceRefresh: Boolean): Pair<List<FollowNewsRow>, Boolean>? {
        val kw = TeamNewsLogic.teamNewsKeyword(entry.id) ?: entry.name
        val abbr = TeamDirectory.keyForInLeague("basketball/nba", entry.name)?.substringAfter(':').orEmpty()
        val res = try {
            repo.loadTeamNewsPage(kw, "createtime", page, forceRefresh)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            null
        } ?: return null
        val rows = res.first.filter { it.tid.isNotBlank() }.map { FollowNewsRow(teamAbbr = abbr, teamShort = entry.name, item = it) }
        return rows to res.second
    }

    private fun sortedFollowNews(list: List<FollowNewsRow>): List<FollowNewsRow> {
        val now = System.currentTimeMillis()
        return list.distinctBy { it.item.tid }.sortedByDescending { TeamNewsLogic.relativeTimeToMs(it.item.timeText, now) }
    }

    fun loadMoreFollowNews() {
        if (followNewsLoadingMore || !followNewsHasNext || followNewsTeams.isEmpty()) return
        if (followJob?.isActive == true) return
        if (System.currentTimeMillis() - followMoreFailAtMs < 4_000L) return
        followMoreJob?.cancel()
        followMoreJob = viewModelScope.launch {
            followNewsLoadingMore = true
            try {
                val remaining = followNewsTeams.filterKeys { it !in followNewsDone }
                if (remaining.isEmpty()) {
                    followNewsHasNext = false
                    return@launch
                }
                val results = ArrayList<Triple<String, Int, Pair<List<FollowNewsRow>, Boolean>?>>()
                for (chunk in remaining.entries.chunked(4)) {
                    if (!isActive) return@launch
                    val part = coroutineScope {
                        chunk.map { (k, entry) ->
                            async {
                                val p = (followNewsNextPage[k] ?: 1).coerceIn(1, 50)
                                Triple(k, p, fetchFollowNewsPage(entry, p, false))
                            }
                        }.awaitAll()
                    }
                    results.addAll(part)
                }
                if (!isActive) return@launch
                val fresh = ArrayList<FollowNewsRow>()
                var okCount = 0
                for ((k, p, res) in results) {
                    if (res == null) continue
                    okCount++
                    var added = 0
                    for (r in res.first) {
                        if (followNewsSeenTids.add(r.item.tid)) {
                            fresh.add(r)
                            added++
                        }
                    }
                    val nextP = p + 1
                    followNewsNextPage[k] = nextP
                    if (!res.second || added == 0 || nextP > 50) followNewsDone.add(k)
                }
                if (okCount == 0 && results.isNotEmpty()) {
                    followNewsFailStreak++
                    followMoreFailAtMs = System.currentTimeMillis()
                } else {
                    followNewsFailStreak = 0
                }
                if (fresh.isNotEmpty()) followNews = sortedFollowNews(followNews + fresh)
                followNewsHasNext = followNewsFailStreak < 2 && followNewsDone.size < followNewsTeams.size
            } finally {
                followNewsLoadingMore = false
            }
        }
    }

    private fun loadFollowChannel(pull: Boolean) {
        followJob?.cancel()
        followMoreJob?.cancel()
        followNewsLoadingMore = false
        followNewsTeams.clear()
        followNewsNextPage.clear()
        followNewsDone.clear()
        followNewsSeenTids.clear()
        followNewsFailStreak = 0
        followNewsHasNext = false
        followJob = viewModelScope.launch {
            val cid = AppRepository.HOME_FOLLOW_CHANNEL_ID
            val hadAny = followTeamsSchedule.isNotEmpty() || followPlayerStatuses.isNotEmpty() || followNews.isNotEmpty()
            updatePage(cid) {
                it.copy(
                    refreshing = pull,
                    initialLoading = if (pull || hadAny) false else true,
                    error = null,
                )
            }
            val st = repo.settingsStore.settings.value
            val teamEntries = runCatching { decodeRecentEntries(st.followedTeamsJson) }.getOrDefault(emptyList())
            val playerEntries = runCatching { decodeRecentEntries(st.followedPlayersJson) }.getOrDefault(emptyList()).take(8)
            val names = teamEntries.map { it.name }.filter { it.isNotBlank() }.toSet()

            val allMatches = runCatching { repo.loadAllMatches(false).getOrNull().orEmpty() }.getOrDefault(emptyList())
            val sched = selectFavStripMatchesByNames(allMatches, names, System.currentTimeMillis(), limit = 6)

            val groups = runCatching { repo.loadNbaInjuriesHub(forceRefresh = pull).getOrNull() }.getOrNull().orEmpty()
            val injMap = HashMap<String, NbaInjuryPlayerItem>()
            for (g in groups) {
                for (it in g.players) {
                    if (it.athleteId.isNotBlank() && !injMap.containsKey(it.athleteId)) injMap[it.athleteId] = it
                }
            }
            val statuses = playerEntries.map { entry ->
                val inj = injMap[entry.id]
                when {
                    inj == null -> FollowPlayerStatus(entry.id, entry.name, entry.logoUrl, "可出战", 0, "近期未列入伤病名单")
                    inj.groupKey == "out" -> FollowPlayerStatus(entry.id, entry.name, entry.logoUrl, "缺阵", 2, inj.detailLine.ifBlank { inj.statusLabel })
                    else -> {
                        val tag = inj.statusLabel.ifBlank { "每日观察" }
                        FollowPlayerStatus(entry.id, entry.name, entry.logoUrl, tag, 1, inj.detailLine.ifBlank { inj.statusLabel })
                    }
                }
            }

            val teamMap = LinkedHashMap<String, RecentEntry>()
            for (entry in teamEntries) {
                val k = entry.id.ifBlank { entry.name }
                if (k.isNotBlank()) teamMap[k] = entry
            }
            followNewsTeams.clear()
            followNewsTeams.putAll(teamMap)
            val firstRows = ArrayList<FollowNewsRow>()
            var firstOk = 0
            for (chunk in teamMap.entries.chunked(4)) {
                if (!isActive) return@launch
                val part = coroutineScope {
                    chunk.map { (k, entry) ->
                        async { k to fetchFollowNewsPage(entry, 1, pull) }
                    }.awaitAll()
                }
                for ((k, res) in part) {
                    if (res == null) continue
                    firstOk++
                    for (r in res.first) {
                        if (followNewsSeenTids.add(r.item.tid)) firstRows.add(r)
                    }
                    val nextP = 2
                    followNewsNextPage[k] = nextP
                    if (!res.second || res.first.isEmpty()) followNewsDone.add(k)
                }
            }
            if (!isActive) return@launch
            followTeamsSchedule = sched
            followPlayerStatuses = statuses
            followNews = sortedFollowNews(firstRows)
            followNewsHasNext = teamMap.isNotEmpty() && followNewsDone.size < teamMap.size
            followTeamCount = teamEntries.size
            updatePage(cid) { it.copy(refreshing = false, initialLoading = false, error = null) }
        }
    }

    private fun loadChannel(channelId: String, pull: Boolean) {
        if (channelId == AppRepository.HOME_FOLLOW_CHANNEL_ID) { loadFollowChannel(pull); return }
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

    init {
        var firstEmission = true
        viewModelScope.launch {
            repo.settingsStore.settings
                .distinctUntilChangedBy { it.homeVisibleChannelIds to it.homeDefaultChannelId }
                .collect { s ->
                    val allIds = AppRepository.HOME_CHANNELS.map { it.id }
                    val visible = parseVisibleHomeChannelIds(s.homeVisibleChannelIds, allIds)
                        .mapNotNull { id -> AppRepository.HOME_CHANNELS.firstOrNull { it.id == id } }
                        .ifEmpty { AppRepository.HOME_CHANNELS }
                    if (firstEmission) {
                        val defId = resolveHomeDefaultChannelId(s.homeDefaultChannelId, visible.map { it.id })
                        val initIdx = visible.indexOfFirst { it.id == defId }.coerceAtLeast(0)
                        _ui.value = _ui.value.copy(visibleChannels = visible, selectedIndex = initIdx)
                        ensureLoaded(initIdx)
                        firstEmission = false
                    } else {
                        val prevId = curChannels().getOrNull(_ui.value.selectedIndex)?.id
                        val newIdx = visible.indexOfFirst { it.id == prevId }
                        val resolvedIdx = if (newIdx >= 0) newIdx else 0
                        if (_ui.value.visibleChannels != visible || _ui.value.selectedIndex != resolvedIdx) {
                            _ui.value = _ui.value.copy(visibleChannels = visible, selectedIndex = resolvedIdx)
                            ensureLoaded(resolvedIdx)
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
                categories = sortZoneCategoriesNbaFirst(cats),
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
    val teamFilterPaused: Boolean = false,
    val savedTeamFilterCount: Int = 0,
    val probDoneIds: Set<String> = emptySet(),
    val hideFinishedMatches: Boolean = false,
    val leagueVisiblePaths: String = "",
    val showCbaMatches: Boolean = true,
    val showOtherLeagueMatches: Boolean = true,
)

class MatchViewModel(private val repo: AppRepository) : ViewModel() {
    private val initSettings = repo.settingsStore.settings.value
    private val _ui = MutableStateFlow(
        MatchUiState(
            selectedDay = MatchFilterLogic.formatBjDay(System.currentTimeMillis()),
            sportFilter = resolveDefaultSport(initSettings.matchDefaultSport, initSettings.lastMatchSport),
            filterTeamKeys = if (initSettings.autoApplyTeamFilter) initSettings.matchTeamFilter else emptySet(),
            teamFilterPaused = !initSettings.autoApplyTeamFilter && initSettings.matchTeamFilter.isNotEmpty(),
            savedTeamFilterCount = initSettings.matchTeamFilter.size,
            hideFinishedMatches = initSettings.hideFinishedMatches,
            leagueVisiblePaths = initSettings.leagueVisiblePaths,
            showCbaMatches = initSettings.showCbaMatches,
            showOtherLeagueMatches = initSettings.showOtherLeagueMatches,
        )
    )
    val ui: StateFlow<MatchUiState> = _ui.asStateFlow()

    private var savedTeamKeys: Set<String> = initSettings.matchTeamFilter
    private var initialNearestChecked = false
    private var lastCollectedFilterKeys: Set<String>? = null
    private var lastAutoApplyFilter: Boolean = initSettings.autoApplyTeamFilter
    private var lastAutoNearest: Boolean = initSettings.autoNearestMatchDay

    private var hupuMatches: List<MatchItem> = emptyList()
    private val espnEnriched = HashMap<String, MatchItem>()
    private val knownEspn = HashMap<String, MatchEspnOverlay>()
    private var espnJob: Job? = null

    private var liveTickerStarted = false

    init {
        load(force = false)
        viewModelScope.launch {
            repo.settingsStore.settings.collect { s ->
                savedTeamKeys = s.matchTeamFilter
                val manualChanged = lastCollectedFilterKeys != null && lastCollectedFilterKeys != s.matchTeamFilter
                lastCollectedFilterKeys = s.matchTeamFilter
                val autoJustDisabled = lastAutoApplyFilter && !s.autoApplyTeamFilter
                lastAutoApplyFilter = s.autoApplyTeamFilter
                val autoNearestJustEnabled = !lastAutoNearest && s.autoNearestMatchDay
                lastAutoNearest = s.autoNearestMatchDay

                val newPaused = when {
                    manualChanged -> false
                    autoJustDisabled -> s.matchTeamFilter.isNotEmpty()
                    else -> _ui.value.teamFilterPaused && s.matchTeamFilter.isNotEmpty()
                }
                val newKeys = if (newPaused) emptySet() else s.matchTeamFilter
                if (_ui.value.filterTeamKeys != newKeys || _ui.value.teamFilterPaused != newPaused || _ui.value.savedTeamFilterCount != s.matchTeamFilter.size || _ui.value.hideFinishedMatches != s.hideFinishedMatches || _ui.value.leagueVisiblePaths != s.leagueVisiblePaths || _ui.value.showCbaMatches != s.showCbaMatches || _ui.value.showOtherLeagueMatches != s.showOtherLeagueMatches) {
                    _ui.value = _ui.value.copy(
                        filterTeamKeys = newKeys,
                        teamFilterPaused = newPaused,
                        savedTeamFilterCount = s.matchTeamFilter.size,
                        hideFinishedMatches = s.hideFinishedMatches,
                        leagueVisiblePaths = s.leagueVisiblePaths,
                        showCbaMatches = s.showCbaMatches,
                        showOtherLeagueMatches = s.showOtherLeagueMatches,
                    )
                }
                if (autoNearestJustEnabled) {
                    maybeAutoNearestDay(isInitialAutoCheck = true)
                }
            }
        }
        if (!liveTickerStarted) {
            liveTickerStarted = true
            viewModelScope.launch {
                while (isActive) {
                    delay(30_000L)
                    AppForegroundTracker.foregroundFlow.first { it }
                    if (isActive) refreshLiveScoreboardSilently()
                }
            }
        }
    }

    private fun maybeAutoNearestDay(isInitialAutoCheck: Boolean) {
        val s = repo.settingsStore.settings.value
        val target = autoNearestDayTarget(
            autoEnabled = s.autoNearestMatchDay,
            isInitialAutoCheck = isInitialAutoCheck,
            currentDay = _ui.value.selectedDay,
            nearestDay = MatchFilterLogic.nearestDayWithMatches(_ui.value.allMatches, _ui.value.sportFilter, _ui.value.selectedDay),
        )
        if (target != null) selectDay(target)
    }

    private fun mergedMatches(): List<MatchItem> =
        hupuMatches.map { m -> espnEnriched[m.matchId] ?: m }

    private fun refreshLiveScoreboardSilently() {
        loadEspnForVisible(forceEspn = true, silent = true)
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
                espnEnriched.clear()
                _ui.value = _ui.value.copy(
                    allMatches = mergedMatches(),
                    loading = false,
                    refreshing = false,
                    error = null,
                )
                if (!initialNearestChecked) {
                    initialNearestChecked = true
                    maybeAutoNearestDay(isInitialAutoCheck = true)
                }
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

    private fun loadEspnForVisible(forceEspn: Boolean, silent: Boolean = false) {
        if (silent && espnJob?.isActive == true) return
        espnJob?.cancel()
        if (_ui.value.sportFilter == MatchSportFilter.FOOTBALL || _ui.value.sportFilter == MatchSportFilter.ESPORT) {
            if (!silent) _ui.value = _ui.value.copy(espnLoading = false)
            return
        }
        val nbaVisible = MatchFilterLogic.filterMatches(hupuMatches, _ui.value.selectedDay, MatchSportFilter.ALL)
            .filter { MatchFilterLogic.isNbaMatch(it) }
        if (nbaVisible.isEmpty()) {
            if (!silent) _ui.value = _ui.value.copy(espnLoading = false)
            return
        }
        val statusById = nbaVisible.associate { it.matchId to it.status }
        espnJob = viewModelScope.launch {
            if (!silent) _ui.value = _ui.value.copy(espnLoading = true)
            val cachedMap = repo.peekPreGameProbMap(nbaVisible.map { it.matchId })
            if (!isActive) return@launch
            if (cachedMap.isNotEmpty()) {
                var changed = false
                for ((id, pre) in cachedMap) {
                    val ov = knownEspn[id]
                    if (ov != null && ov.preGameProb == null) {
                        knownEspn[id] = ov.copy(preGameProb = pre)
                        changed = true
                    }
                }
                val cachedPreDone = nbaVisible
                    .filter { it.status == MatchStatus.NOT_STARTED && cachedMap.containsKey(it.matchId) }
                    .map { it.matchId }
                    .toSet()
                if (changed || cachedPreDone.isNotEmpty()) {
                    _ui.value = _ui.value.copy(
                        espnMap = knownEspn.toMap(),
                        probDoneIds = _ui.value.probDoneIds + cachedPreDone,
                    )
                }
            }
            val sb = runCatching {
                repo.loadEspnScoreboardForNba(nbaVisible, forceRefresh = forceEspn)
            }.getOrNull()
            if (!isActive) return@launch
            if (sb != null && sb.enrichedMatches.isNotEmpty()) {
                espnEnriched.putAll(sb.enrichedMatches)
                val mergedBase = sb.baseOverlays.mapValues { (id, ov) ->
                    val st = sb.enrichedMatches[id]?.status ?: statusById[id]
                    if (st == MatchStatus.FINISHED) {
                        ov.copy(preGameProb = cachedMap[id] ?: knownEspn[id]?.preGameProb)
                    } else {
                        ov.copy(preGameProb = ov.preGameProb ?: cachedMap[id] ?: knownEspn[id]?.preGameProb)
                    }
                }
                knownEspn.putAll(mergedBase)
                val basePreDone = nbaVisible
                    .filter { it.status == MatchStatus.NOT_STARTED && knownEspn[it.matchId]?.preGameProb != null }
                    .map { it.matchId }
                    .toSet()
                _ui.value = _ui.value.copy(
                    allMatches = mergedMatches(),
                    espnMap = knownEspn.toMap(),
                    probDoneIds = _ui.value.probDoneIds + basePreDone,
                    espnLoading = if (silent) _ui.value.espnLoading else true,
                )
                runCatching {
                    repo.loadEspnProbOverlays(
                        baseOverlays = knownEspn,
                        enrichedMatches = sb.enrichedMatches,
                        forceRefresh = forceEspn,
                        maxItems = 24,
                        priorityMatchIds = nbaVisible
                            .filter { it.status == MatchStatus.NOT_STARTED || it.status == MatchStatus.LIVE }
                            .map { it.matchId },
                        onBatchWithDone = { batch, doneIds ->
                            if (isActive) {
                                val keepPre = batch.mapValues { (id, ov) ->
                                    val st = sb.enrichedMatches[id]?.status ?: statusById[id]
                                    if (st == MatchStatus.FINISHED) {
                                        ov.copy(preGameProb = cachedMap[id] ?: knownEspn[id]?.preGameProb)
                                    } else {
                                        ov.copy(preGameProb = ov.preGameProb ?: knownEspn[id]?.preGameProb ?: cachedMap[id])
                                    }
                                }
                                knownEspn.putAll(keepPre)
                                _ui.value = _ui.value.copy(
                                    espnMap = knownEspn.toMap(),
                                    probDoneIds = _ui.value.probDoneIds + doneIds,
                                )
                            }
                        },
                    )
                }
            }
            if (!isActive) return@launch
            _ui.value = _ui.value.copy(
                espnMap = knownEspn.toMap(),
                probDoneIds = _ui.value.probDoneIds + nbaVisible.map { it.matchId },
                espnLoading = false,
            )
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
        repo.settingsStore.setLastMatchSport(sportFilterToKey(filter))
        loadEspnForVisible(forceEspn = false)
    }

    fun setHideFinishedMatches(v: Boolean) {
        repo.settingsStore.setHideFinishedMatches(v)
    }

    fun resetLeagueDisplay() = repo.settingsStore.resetLeagueDisplay()

    fun pauseTeamFilter() {
        if (_ui.value.teamFilterPaused) return
        _ui.value = _ui.value.copy(
            teamFilterPaused = true,
            filterTeamKeys = emptySet(),
            savedTeamFilterCount = savedTeamKeys.size,
        )
    }

    fun resumeTeamFilter() {
        if (!_ui.value.teamFilterPaused) return
        val restore = savedTeamKeys
        _ui.value = _ui.value.copy(
            teamFilterPaused = false,
            filterTeamKeys = restore,
            savedTeamFilterCount = restore.size,
        )
        loadEspnForVisible(forceEspn = false)
    }

    fun clearTeamFilter() {
        _ui.value = _ui.value.copy(
            filterTeamKeys = emptySet(),
            teamFilterPaused = false,
            savedTeamFilterCount = 0,
        )
        repo.settingsStore.setMatchTeamFilter(emptySet())
    }
}

data class ThreadDetailUiState(
    val detail: ThreadDetail? = null,
    val loading: Boolean = true,
    val error: String? = null,
    val replies: List<ReplyItem> = emptyList(),
    val displayPage: Int = 1,
    val totalPages: Int = 1,
    val loadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val onlyStarter: Boolean = false,
    val floorCache: Map<String, List<FloorSubReply>> = emptyMap(),
    val expandedFloors: Set<String> = emptySet(),
    val floorLoading: Set<String> = emptySet(),
    val floorLoadingMore: Set<String> = emptySet(),
    val floorNextCursor: Map<String, String?> = emptyMap(),
    val floorError: Set<String> = emptySet(),
    val hotSort: Boolean = false,
)

fun topLevelOnly(list: List<ReplyItem>): List<ReplyItem> =
    list.filter { it.quotePid.isBlank() && it.pid.isNotBlank() }.distinctBy { it.pid }

fun mergeTopLevelReplies(existing: List<ReplyItem>, incomingRaw: List<ReplyItem>): List<ReplyItem> {
    val seen = HashSet<String>()
    val out = ArrayList<ReplyItem>(existing.size + incomingRaw.size)
    for (r in existing) if (r.pid.isNotBlank() && seen.add(r.pid)) out.add(r)
    for (r in incomingRaw) {
        if (r.quotePid.isNotBlank() || r.pid.isBlank()) continue
        if (seen.add(r.pid)) out.add(r)
    }
    return out
}

fun isStarterTopLevel(r: ReplyItem, starterName: String): Boolean =
    r.quotePid.isBlank() && (r.isStarter || (starterName.isNotBlank() && r.authorName == starterName))

fun mergeFloorReplies(existing: List<FloorSubReply>, incoming: List<FloorSubReply>): List<FloorSubReply> {
    val seen = HashSet<String>()
    val out = ArrayList<FloorSubReply>(existing.size + incoming.size)
    for (s in existing) if (s.pid.isNotBlank() && seen.add(s.pid)) out.add(s)
    for (s in incoming) if (s.pid.isNotBlank() && seen.add(s.pid)) out.add(s)
    return out
}

class ThreadDetailViewModel(private val repo: AppRepository, private val tid: String) : ViewModel() {
    private val _ui = MutableStateFlow(ThreadDetailUiState())
    val ui: StateFlow<ThreadDetailUiState> = _ui.asStateFlow()

    private val _scrollToControlEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 2)
    val scrollToControlEvents: SharedFlow<Unit> = _scrollToControlEvents.asSharedFlow()

    private var pageJob: Job? = null
    private var modeToken = 0L
    private var lastPageReqAt = 0L

    init {
        load()
    }

    private suspend fun fetchPage(p: Int, force: Boolean, minIntervalMs: Long): Result<ThreadDetail> {
        val now = System.currentTimeMillis()
        val waitMs = lastPageReqAt + minIntervalMs - now
        if (waitMs > 0L) delay(waitMs)
        if (!kotlinx.coroutines.currentCoroutineContext().isActive) return Result.failure(CancellationException("cancelled"))
        lastPageReqAt = System.currentTimeMillis()
        return try {
            repo.loadThreadDetail(tid, forceRefresh = force, page = p)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun appendRecent(d: ThreadDetail) {
        repo.settingsStore.recordRecentThread(
            tid = d.tid.ifBlank { tid },
            title = d.title,
            boardName = d.topicName,
            coverUrl = d.content.filterIsInstance<ContentBlock.Image>().firstOrNull()?.url,
        )
    }

    private fun recordNormalPageIfNeeded(page: Int) {
        if (page < 1) return
        val s = _ui.value
        if (s.onlyStarter || s.hotSort) return
        runCatching { repo.settingsStore.recordThreadReadPage(tid, page) }
    }

    fun load() {
        pageJob?.cancel()
        val token = ++modeToken
        val hadDetail = _ui.value.detail != null
        lastPageReqAt = 0L
        _ui.value = _ui.value.copy(
            loading = _ui.value.detail == null,
            error = null,
            loadingMore = false,
            onlyStarter = false,
            expandedFloors = emptySet(),
        )
        pageJob = viewModelScope.launch {
            val res = fetchPage(1, force = hadDetail, minIntervalMs = 0L)
            if (!isActive || token != modeToken) return@launch
            val d = res.getOrNull()
            if (d == null) {
                _ui.value = _ui.value.copy(
                    loading = false,
                    loadingMore = false,
                    error = if (_ui.value.detail == null) (res.exceptionOrNull()?.message ?: "帖子加载失败") else _ui.value.error,
                )
                return@launch
            }
            val dp = d.replyPage.coerceAtLeast(1)
            val tp = maxOf(d.replyTotalPages, dp).coerceAtLeast(1)
            _ui.value = _ui.value.copy(
                detail = d,
                loading = false,
                error = null,
                replies = topLevelOnly(d.replies),
                displayPage = dp,
                totalPages = tp,
                hasMore = dp < tp,
                loadingMore = false,
                onlyStarter = false,
            )
            appendRecent(d)

            var extraPages = 0
            while (token == modeToken && isActive) {
                val cur = _ui.value
                if (cur.onlyStarter || cur.replies.size >= 15 || !cur.hasMore || extraPages >= 3) break
                _ui.value = cur.copy(loadingMore = true)
                val nextP = cur.displayPage + 1
                val nr = fetchPage(nextP, force = true, minIntervalMs = 700L)
                if (!isActive || token != modeToken) return@launch
                val nd = nr.getOrNull()
                if (nd == null) {
                    _ui.value = _ui.value.copy(loadingMore = false)
                    break
                }
                val latest = _ui.value
                val newTotal = maxOf(latest.totalPages, nd.replyTotalPages, nextP).coerceAtLeast(1)
                val newPage = maxOf(latest.displayPage + 1, nd.replyPage.coerceAtLeast(1)).coerceAtMost(newTotal)
                _ui.value = latest.copy(
                    replies = mergeTopLevelReplies(latest.replies, nd.replies),
                    displayPage = newPage,
                    totalPages = newTotal,
                    hasMore = newPage < newTotal,
                    loadingMore = false,
                )
                extraPages++
            }
            if (isActive && token == modeToken) {
                _ui.value = _ui.value.copy(loadingMore = false)
            }
        }
    }

    fun loadMore() {
        val cur = _ui.value
        if (cur.hotSort) {
            loadHotBatch()
            return
        }
        if (cur.onlyStarter || cur.loadingMore || !cur.hasMore || cur.detail == null) return
        pageJob?.cancel()
        val token = ++modeToken
        _ui.value = cur.copy(loadingMore = true)
        pageJob = viewModelScope.launch {
            var zeroYieldRounds = 0
            while (token == modeToken && isActive) {
                val before = _ui.value
                val reqPage = before.displayPage + 1
                val res = fetchPage(reqPage, force = true, minIntervalMs = 700L)
                if (!isActive || token != modeToken) return@launch
                val d = res.getOrNull()
                if (d == null) {
                    _ui.value = _ui.value.copy(loadingMore = false)
                    LiquidToastBus.show("加载更多失败，请重试")
                    return@launch
                }
                val latest = _ui.value
                val merged = mergeTopLevelReplies(latest.replies, d.replies)
                val added = merged.size - latest.replies.size
                val newTotal = maxOf(latest.totalPages, d.replyTotalPages, reqPage).coerceAtLeast(1)
                val newPage = maxOf(latest.displayPage + 1, d.replyPage.coerceAtLeast(1)).coerceAtMost(newTotal)
                val more = newPage < newTotal
                zeroYieldRounds = if (added == 0) zeroYieldRounds + 1 else 0
                _ui.value = latest.copy(
                    replies = merged,
                    displayPage = newPage,
                    totalPages = newTotal,
                    hasMore = more,
                    loadingMore = more && added == 0 && zeroYieldRounds < 3,
                )
                recordNormalPageIfNeeded(newPage)
                if (!more || added > 0 || zeroYieldRounds >= 3) break
            }
            if (isActive && token == modeToken) {
                _ui.value = _ui.value.copy(loadingMore = false)
            }
        }
    }

    fun setOnlyStarter(enabled: Boolean) {
        if (enabled == _ui.value.onlyStarter) return
        if (!enabled) {
            load()
            return
        }
        val cur = _ui.value
        if (cur.detail == null) {
            load()
            return
        }
        val starterName = cur.detail?.authorName.orEmpty()
        pageJob?.cancel()
        val token = ++modeToken
        _ui.value = cur.copy(
            onlyStarter = true,
            replies = emptyList(),
            displayPage = 1,
            loadingMore = true,
            hasMore = true,
            expandedFloors = emptySet(),
        )
        pageJob = viewModelScope.launch {
            val found = ArrayList<ReplyItem>()
            val seen = HashSet<String>()
            var lastFetched = 0
            var rounds = 0
            var failed = false
            while (token == modeToken && isActive && rounds < 5) {
                val res = fetchPage(lastFetched + 1, force = true, minIntervalMs = 800L)
                if (!isActive || token != modeToken) return@launch
                val d = res.getOrNull()
                if (d == null) {
                    failed = true
                    break
                }
                for (r in d.replies) {
                    if (isStarterTopLevel(r, starterName) && r.pid.isNotBlank() && seen.add(r.pid)) found.add(r)
                }
                lastFetched = maxOf(lastFetched + 1, d.replyPage.coerceAtLeast(1))
                val tp = maxOf(_ui.value.totalPages, d.replyTotalPages, lastFetched).coerceAtLeast(1)
                rounds++
                val more = lastFetched < tp
                _ui.value = _ui.value.copy(
                    replies = found.toList(),
                    displayPage = lastFetched,
                    totalPages = tp,
                    hasMore = more,
                    loadingMore = more && found.size < 15,
                )
                if (found.size >= 15 || !more) break
            }
            if (isActive && token == modeToken) {
                val tp = _ui.value.totalPages
                _ui.value = _ui.value.copy(loadingMore = false, hasMore = lastFetched < tp)
                if (failed) LiquidToastBus.show("楼主回复加载失败，请重试")
            }
        }
    }

    fun loadMoreStarter() {
        val cur = _ui.value
        if (!cur.onlyStarter || cur.loadingMore || !cur.hasMore || cur.detail == null) return
        val starterName = cur.detail?.authorName.orEmpty()
        pageJob?.cancel()
        val token = ++modeToken
        _ui.value = cur.copy(loadingMore = true)
        pageJob = viewModelScope.launch {
            val found = _ui.value.replies.toMutableList()
            val seen = found.mapTo(HashSet()) { it.pid }
            var lastFetched = cur.displayPage
            var rounds = 0
            var failed = false
            while (token == modeToken && isActive && rounds < 5) {
                val res = fetchPage(lastFetched + 1, force = true, minIntervalMs = 800L)
                if (!isActive || token != modeToken) return@launch
                val d = res.getOrNull()
                if (d == null) {
                    failed = true
                    break
                }
                for (r in d.replies) {
                    if (isStarterTopLevel(r, starterName) && r.pid.isNotBlank() && seen.add(r.pid)) found.add(r)
                }
                lastFetched = maxOf(lastFetched + 1, d.replyPage.coerceAtLeast(1))
                val tp = maxOf(_ui.value.totalPages, d.replyTotalPages, lastFetched).coerceAtLeast(1)
                rounds++
                _ui.value = _ui.value.copy(
                    replies = found.toList(),
                    displayPage = lastFetched,
                    totalPages = tp,
                    hasMore = lastFetched < tp,
                    loadingMore = true,
                )
            }
            if (isActive && token == modeToken) {
                _ui.value = _ui.value.copy(loadingMore = false, hasMore = lastFetched < _ui.value.totalPages)
                if (failed) LiquidToastBus.show("加载更多失败，请重试")
            }
        }
    }

    fun setHotSort(enabled: Boolean) {
        if (enabled == _ui.value.hotSort) return
        pageJob?.cancel()
        modeToken++
        _ui.value = _ui.value.copy(hotSort = enabled, loadingMore = false)
        if (enabled && _ui.value.detail != null) {
            loadHotBatch()
        }
    }

    fun loadHotBatch() {
        val cur = _ui.value
        if (cur.loadingMore || !cur.hasMore || cur.detail == null) return
        pageJob?.cancel()
        val token = ++modeToken
        var pool = cur.replies
        var lastFetched = cur.displayPage.coerceAtLeast(1)
        var newTotal = cur.totalPages.coerceAtLeast(1)
        _ui.value = cur.copy(loadingMore = true)
        pageJob = viewModelScope.launch {
            var failed = false
            var rounds = 0
            while (isActive && token == modeToken && rounds < 4) {
                val nextP = lastFetched + 1
                if (nextP > newTotal) break
                val res = try {
                    fetchPage(nextP, force = false, minIntervalMs = 700L)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (e: Exception) {
                    Result.failure(e)
                }
                if (!isActive || token != modeToken) return@launch
                val nd = res.getOrNull()
                if (nd == null) {
                    failed = true
                    break
                }
                pool = mergeTopLevelReplies(pool, nd.replies)
                newTotal = maxOf(newTotal, nd.replyTotalPages, nextP).coerceAtLeast(1)
                lastFetched = maxOf(lastFetched + 1, nd.replyPage.coerceAtLeast(1)).coerceAtMost(newTotal)
                rounds++
                if (lastFetched >= newTotal) break
            }
            if (isActive && token == modeToken) {
                val latest = _ui.value
                _ui.value = latest.copy(
                    replies = pool,
                    displayPage = lastFetched,
                    totalPages = newTotal,
                    hasMore = lastFetched < newTotal,
                    loadingMore = false,
                )
                if (failed) LiquidToastBus.show("加载更多失败，请重试")
            }
        }
    }

    fun jumpToPage(target: Int) {
        val cur = _ui.value
        if (cur.hotSort) return
        if (cur.detail == null) return
        val p = target.coerceIn(1, cur.totalPages.coerceAtLeast(1))
        pageJob?.cancel()
        val token = ++modeToken
        _ui.value = cur.copy(loadingMore = true)
        pageJob = viewModelScope.launch {
            val res = fetchPage(p, force = true, minIntervalMs = 700L)
            if (!isActive || token != modeToken) return@launch
            val d = res.getOrNull()
            if (d == null) {
                _ui.value = _ui.value.copy(loadingMore = false)
                LiquidToastBus.show("跳转失败，请重试")
                return@launch
            }
            val latest = _ui.value
            val dp = (d.replyPage.takeIf { it >= 1 } ?: p).coerceAtLeast(1)
            val tp = maxOf(latest.totalPages, d.replyTotalPages, dp).coerceAtLeast(dp)
            val newReplies = if (latest.onlyStarter) {
                d.replies.filter { isStarterTopLevel(it, latest.detail?.authorName.orEmpty()) }.distinctBy { it.pid }
            } else {
                topLevelOnly(d.replies)
            }
            _ui.value = latest.copy(
                displayPage = dp,
                totalPages = tp,
                replies = newReplies,
                expandedFloors = emptySet(),
                hasMore = dp < tp,
                loadingMore = false,
            )
            _scrollToControlEvents.emit(Unit)
            recordNormalPageIfNeeded(dp)
        }
    }

    fun toggleFloor(pid: String) {
        if (pid.isBlank()) return
        val cur = _ui.value
        if (pid in cur.expandedFloors) {
            _ui.value = cur.copy(expandedFloors = cur.expandedFloors - pid)
        } else {
            _ui.value = cur.copy(expandedFloors = cur.expandedFloors + pid, floorError = cur.floorError - pid)
            if (cur.floorCache[pid] == null) fetchFloorPage1(pid)
        }
    }

    fun retryFloor(pid: String) {
        if (pid.isBlank()) return
        _ui.value = _ui.value.copy(floorError = _ui.value.floorError - pid, expandedFloors = _ui.value.expandedFloors + pid)
        fetchFloorPage1(pid)
    }

    private fun fetchFloorPage1(pid: String) {
        if (pid in _ui.value.floorLoading) return
        _ui.value = _ui.value.copy(floorLoading = _ui.value.floorLoading + pid, floorError = _ui.value.floorError - pid)
        viewModelScope.launch {
            val res = repo.loadFloorReplies(tid, pid, null)
            if (!isActive) return@launch
            res.onSuccess { (list, cursor) ->
                val merged = mergeFloorReplies(emptyList(), list)
                _ui.value = _ui.value.copy(
                    floorCache = _ui.value.floorCache + (pid to merged),
                    floorNextCursor = _ui.value.floorNextCursor + (pid to cursor),
                    floorLoading = _ui.value.floorLoading - pid,
                    floorError = _ui.value.floorError - pid,
                )
            }.onFailure { e ->
                if (e is CancellationException) throw e
                _ui.value = _ui.value.copy(
                    floorLoading = _ui.value.floorLoading - pid,
                    floorError = _ui.value.floorError + pid,
                )
            }
        }
    }

    fun loadMoreFloorSubReplies(pid: String) {
        val cursor = _ui.value.floorNextCursor[pid] ?: return
        if (pid in _ui.value.floorLoadingMore || pid.isBlank()) return
        _ui.value = _ui.value.copy(floorLoadingMore = _ui.value.floorLoadingMore + pid)
        viewModelScope.launch {
            val res = repo.loadFloorReplies(tid, pid, cursor)
            if (!isActive) return@launch
            res.onSuccess { (list, nextCursor) ->
                val old = _ui.value.floorCache[pid].orEmpty()
                val merged = mergeFloorReplies(old, list)
                _ui.value = _ui.value.copy(
                    floorCache = _ui.value.floorCache + (pid to merged),
                    floorNextCursor = _ui.value.floorNextCursor + (pid to nextCursor),
                    floorLoadingMore = _ui.value.floorLoadingMore - pid,
                )
            }.onFailure { e ->
                if (e is CancellationException) throw e
                _ui.value = _ui.value.copy(floorLoadingMore = _ui.value.floorLoadingMore - pid)
                LiquidToastBus.show("楼中楼加载失败，请重试")
            }
        }
    }

    fun findReplyIndex(pid: String): Int = com.yiyu.app.data.ThreadReplySortLogic.displayReplies(
        _ui.value.replies,
        _ui.value.onlyStarter,
        _ui.value.detail?.authorName.orEmpty(),
        _ui.value.hotSort,
    ).indexOfFirst { it.pid == pid }

    val savedItems: StateFlow<List<SavedThreadItem>> get() = repo.savedThreadsStore.items

    fun ensureSavedLoaded() = repo.savedThreadsStore.ensureLoaded()

    fun toggleCurrentSaved(): SaveResult? {
        val d = _ui.value.detail ?: return null
        val cover = d.content.filterIsInstance<ContentBlock.Image>().firstOrNull()?.url?.takeIf { it.isNotBlank() }
            ?: d.content.filterIsInstance<ContentBlock.Video>().firstOrNull()?.coverUrl?.takeIf { it.isNotBlank() }
        val item = SavedThreadItem(
            tid = d.tid.ifBlank { this.tid },
            title = d.title,
            authorName = d.authorName,
            boardName = d.topicName,
            coverUrl = cover,
            lights = d.lights,
            replyCount = d.replyCount,
            createdAtText = d.createdAtText,
            savedAtMs = System.currentTimeMillis(),
        )
        return repo.savedThreadsStore.toggle(item)
    }

    fun refreshVideoSource(onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val res = fetchPage(1, force = true, minIntervalMs = 0L)
            val fresh = res.getOrNull()
            if (fresh != null && isActive) {
                val cur = _ui.value
                _ui.value = cur.copy(detail = fresh.copy(replies = cur.detail?.replies ?: fresh.replies))
            }
            if (isActive) {
                onResult(fresh?.content?.filterIsInstance<ContentBlock.Video>()?.firstOrNull()?.url)
            }
        }
    }
}

class MatchDetailViewModel(
    private val repo: AppRepository,
    private val route: MatchDetailRoute,
) : ViewModel() {
    private var resolvedEventId by androidx.compose.runtime.mutableStateOf(route.eventId)
    private val hasEspnSummarySource: Boolean =
        (route.eventId != null && route.leaguePath == "basketball/nba") || (route.isNba && route.leaguePath.isNullOrBlank())

    private val initialSummary: WinProbSummary? = run {
        val eid = route.eventId
        val lp = if (route.isNba) "basketball/nba" else route.leaguePath
        if (!eid.isNullOrBlank() && !lp.isNullOrBlank()) repo.peekCachedMatchSummary(eid, lp, route.status == MatchStatus.FINISHED.name) else null
    }
    var summary by androidx.compose.runtime.mutableStateOf<WinProbSummary?>(initialSummary)
        private set
    var summaryLoading by mutableStateOfBool(initialSummaryLoading(summary != null, hasEspnSummarySource))
        private set

    var playByPlay by androidx.compose.runtime.mutableStateOf<com.yiyu.app.data.HupuPlayByPlay?>(null)
        private set
    var playByPlayLoading by mutableStateOfBool(false)
        private set
    var playByPlayError by mutableStateOfNullable(String::class.java)
        private set

    var selectedIndex by mutableIntStateOfInitial(
        initialSummary?.points?.takeIf { it.isNotEmpty() }?.let { WinProbMath.defaultReplayIndex(it) } ?: 0,
    )
    private var userScrubbed = false

    private val initialTeamIds: Pair<String, String>? = initialSummary?.let { s ->
        val hid = s.homeTeamEspnId.ifBlank { s.playerBoxes.firstOrNull { b -> b.homeAway == "home" }?.teamEspnId.orEmpty() }
        val aid = s.awayTeamEspnId.ifBlank { s.playerBoxes.firstOrNull { b -> b.homeAway == "away" }?.teamEspnId.orEmpty() }
        if (hid.isNotBlank() && aid.isNotBlank()) hid to aid else null
    }
    private val initialLeadersPair = initialTeamIds?.let { repo.peekCachedTeamSeasonLeaders(it.first, it.second) }
    private val initialProfilesPair = initialTeamIds?.let { repo.peekCachedTeamSeasonProfiles(it.first, it.second) }

    var seasonLeadersHome by androidx.compose.runtime.mutableStateOf<TeamSeasonLeaders?>(initialLeadersPair?.first)
        private set
    var seasonLeadersAway by androidx.compose.runtime.mutableStateOf<TeamSeasonLeaders?>(initialLeadersPair?.second)
        private set
    var seasonProfilesHome by androidx.compose.runtime.mutableStateOf<TeamSeasonProfileStats?>(initialProfilesPair?.first)
        private set
    var seasonProfilesAway by androidx.compose.runtime.mutableStateOf<TeamSeasonProfileStats?>(initialProfilesPair?.second)
        private set
    var last5GamesHome by androidx.compose.runtime.mutableStateOf<List<TeamRecentGame>>(
        initialTeamIds?.let { repo.peekCachedTeamLastGames(it.first) }.orEmpty(),
    )
        private set
    var last5GamesAway by androidx.compose.runtime.mutableStateOf<List<TeamRecentGame>>(
        initialTeamIds?.let { repo.peekCachedTeamLastGames(it.second) }.orEmpty(),
    )
        private set
    var previewExtraLoading by mutableStateOfBool(false)
        private set
    var insightsReady by mutableStateOfBool(
        initialInsightsReady(
            isNba = route.isNba,
            leadersSeeded = initialLeadersPair?.let { !it.first.isEmpty || !it.second.isEmpty } == true,
            profilesSeeded = initialProfilesPair?.let { it.first.hasAny || it.second.hasAny } == true,
            last5Count = maxOf(last5GamesHome.size, last5GamesAway.size),
        ),
    )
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
    private var lastPbpFetchMs: Long = 0L
    private var pbpJob: Job? = null

    init {
        viewModelScope.launch { refreshMatchMetaNow(force = false) }
        if (route.isNba) {
            initialTeamIds?.let { loadPreviewExtras(it.first, it.second, force = false) }
        }
        if (hasEspnSummarySource) {
            loadSummary(silent = summary != null)
            viewModelScope.launch {
                while (isActive) {
                    delay(30_000L)
                    AppForegroundTracker.foregroundFlow.first { it }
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
                    AppForegroundTracker.foregroundFlow.first { it }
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
            val allBase = repo.loadAllMatches(forceRefresh = false).getOrNull().orEmpty()
            val base = allBase.firstOrNull { it.matchId == route.matchId }
                ?: allBase.firstOrNull { m ->
                    MatchFilterLogic.isNbaMatch(m) && m.home.name == route.homeName && m.away.name == route.awayName &&
                        kotlin.math.abs(m.startTimeMs - route.startTimeMs) <= 15 * 60_000L
                }
                ?: liveMatch
                ?: route.toMatchItem()
            var merged = base
            if (MatchFilterLogic.isNbaMatch(base) || route.isNba) {
                val sb = runCatching { repo.loadEspnScoreboardForNba(listOf(base), forceRefresh = force) }.getOrNull()
                val resolvedMatch = sb?.enrichedMatches?.get(base.matchId)
                if (resolvedMatch != null) merged = resolvedMatch
                val eid = sb?.baseOverlays?.get(base.matchId)?.eventId?.takeIf { it.isNotBlank() } ?: route.eventId
                if (!eid.isNullOrBlank() && resolvedEventId != eid) {
                    resolvedEventId = eid
                    if (hasEspnSummarySource || route.isNba) loadSummary(silent = summary != null, force = false)
                }
            }
            liveMatch = merged
            if (route.isNba) loadPlayByPlay(forceRefresh = false)
        } finally {
            metaRunning = false
        }
    }

    fun loadPlayByPlay(forceRefresh: Boolean) {
        if (currentStatus() == MatchStatus.NOT_STARTED) {
            pbpJob?.cancel()
            playByPlayLoading = false
            playByPlayError = null
            return
        }
        val completed = currentStatus() == MatchStatus.FINISHED
        val day = MatchFilterLogic.formatBjDay(currentStartMs())
        val key = "$day|$completed"
        if (!forceRefresh) {
            if (playByPlayLoading || pbpJob?.isActive == true) return
            if (lastPbpKey == key && playByPlay != null &&
                (completed || System.currentTimeMillis() - lastPbpFetchMs < 30_000L)
            ) return
        } else {
            pbpJob?.cancel()
        }
        lastPbpKey = key
        lastPbpFetchMs = System.currentTimeMillis()
        pbpJob = viewModelScope.launch {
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

    var matchTeamShots by androidx.compose.runtime.mutableStateOf<Pair<List<ShotPoint>, List<ShotPoint>>?>(null)
        private set
    private var matchShotsLoading = false
    private var lastMatchShotsKey: String? = null
    private var lastMatchShotsAt: Long = 0L

    fun loadMatchTeamShots(force: Boolean = false) {
        val eid = resolvedEventId ?: return
        val completed = currentStatus() == MatchStatus.FINISHED
        val key = "$eid|$completed"
        if (matchShotsLoading) return
        val now = System.currentTimeMillis()
        if (!force && lastMatchShotsKey == key && now - lastMatchShotsAt < 30_000L) return
        matchShotsLoading = true
        lastMatchShotsKey = key
        lastMatchShotsAt = now
        viewModelScope.launch {
            try {
                val res = runCatching { repo.loadMatchTeamShots(eid, completed, forceRefresh = force) }.getOrNull()
                if (isActive && res != null) {
                    matchTeamShots = res
                }
            } finally {
                matchShotsLoading = false
            }
        }
    }

    fun retrySummary() {
        viewModelScope.launch { refreshMatchMetaNow(force = true) }
        loadSummary(force = true)
    }

    private var boxNameSyncStarted = false

    private fun loadSummary(silent: Boolean = false, force: Boolean = false) {
        val eid = resolvedEventId ?: route.eventId
        val lp = if (route.isNba) "basketball/nba" else route.leaguePath
        if (eid.isNullOrBlank() || lp.isNullOrBlank()) {
            summaryLoading = false
            return
        }
        viewModelScope.launch {
            val wasNull = summary == null
            if (!silent) summaryLoading = true
            val rawSummary = repo.loadMatchSummary(
                eventId = eid,
                leaguePath = lp,
                matchCompleted = summary?.isCompleted ?: (currentStatus() == MatchStatus.FINISHED),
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
                val gameId = repo.loadHupuNbaGameId(day, route.homeName, route.awayName, false)
                if (gameId != null) runCatching { repo.mergeNbaPlayerNamesFromBoxScore(gameId) }
                val teamKeys = setOfNotNull(
                    com.yiyu.app.data.TeamDirectory.keyFor(route.homeName),
                    com.yiyu.app.data.TeamDirectory.keyFor(route.awayName),
                )
                for (tk in teamKeys) {
                    if (runCatching { repo.needsTeamRosterNameSync(tk) }.getOrDefault(false)) {
                        val entries = runCatching { repo.fetchHupuTeamRosterCnMap(tk) }.getOrDefault(emptyMap())
                        if (entries.isNotEmpty() && isActive) {
                            repo.mergePlayerNameEntries(entries)
                            repo.markTeamRosterNamesSynced(tk)
                        }
                    }
                }
                if (runCatching { repo.playerNameDictionary.needsHupuStatsSync() }.getOrDefault(false)) {
                    runCatching { repo.syncNbaPlayerNamesFromHupuStats(force = false) }
                }
                if (!isActive) return@launch
                val cur = summary ?: return@launch
                val updated = repo.applyPlayerCnNames(cur)
                if (updated != cur) summary = updated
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
            val hasPreviewOnScreen = seasonLeadersHome != null || seasonProfilesHome?.hasAny == true || last5GamesHome.isNotEmpty() || last5GamesAway.isNotEmpty()
            if (!hasPreviewOnScreen) previewExtraLoading = true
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
                    val fetchedContent = !it.first.isEmpty || !it.second.isEmpty
                    if (shouldReplaceLeadersOrProfiles(seasonLeadersHome != null || seasonLeadersAway != null, fetchedContent)) {
                        seasonLeadersHome = it.first
                        seasonLeadersAway = it.second
                    }
                }
                result.second?.let {
                    val fetchedContent = it.first.hasAny || it.second.hasAny
                    if (shouldReplaceLeadersOrProfiles(seasonProfilesHome?.hasAny == true || seasonProfilesAway?.hasAny == true, fetchedContent)) {
                        seasonProfilesHome = it.first
                        seasonProfilesAway = it.second
                    }
                }
                if (shouldReplaceLast5Games(last5GamesHome.size, result.third.first.size)) {
                    last5GamesHome = result.third.first
                }
                if (shouldReplaceLast5Games(last5GamesAway.size, result.third.second.size)) {
                    last5GamesAway = result.third.second
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
            } finally {
                if (currentCoroutineContext().isActive) {
                    previewExtraLoading = false
                    insightsReady = true
                }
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

class SearchViewModel(private val repo: AppRepository, private val settingsStore: SettingsStore? = null) : ViewModel() {
    var searchHistory by androidx.compose.runtime.mutableStateOf(
        settingsStore?.let { decodeSearchHistory(it.settings.value.searchHistoryJson) } ?: emptyList(),
    )
        private set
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
    var teamStandings by androidx.compose.runtime.mutableStateOf<List<com.yiyu.app.data.LeagueStandingRow>>(emptyList())
        private set
    var playerCandidates by androidx.compose.runtime.mutableStateOf<List<com.yiyu.app.data.PlayerSearchCandidate>>(emptyList())
        private set
    private var searchModeInternal by androidx.compose.runtime.mutableStateOf(0)
    val searchMode: Int get() = searchModeInternal

    private var searchJob: Job? = null
    private var playerPoolRawLoaded = false
    private var localPoolJob: Job? = null
    private var playerPoolJob: Job? = null

    init {
        viewModelScope.launch {
            hotWords = runCatching { repo.loadTrendingKeywords() }.getOrDefault(emptyList()).take(10)
        }
        settingsStore?.let { store ->
            viewModelScope.launch {
                store.settings.collect { s -> searchHistory = decodeSearchHistory(s.searchHistoryJson) }
            }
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
        if (immediate) settingsStore?.recordSearchQuery(q)
        ensureLocalPoolsLoaded()
        searchJob = viewModelScope.launch {
            if (!immediate) delay(380)
            runSearchNow(q)
        }
    }

    fun ensureLocalPoolsLoaded() {
        if (teamStandings.isEmpty() && localPoolJob?.isActive != true) {
            localPoolJob = viewModelScope.launch {
                val list = runCatching { repo.loadLeagueStandingsList("basketball/nba", false) }.getOrDefault(emptyList())
                if (currentCoroutineContext().isActive && list.isNotEmpty() && teamStandings.isEmpty()) {
                    teamStandings = list
                }
            }
        }
        if (!playerPoolRawLoaded && playerPoolJob?.isActive != true) {
            playerPoolRawLoaded = true
            playerPoolJob = viewModelScope.launch {
                val raw = runCatching { repo.loadNbaAthleteStatPool("offensive.avgPoints", limit = 500, forceRefresh = false) }.getOrDefault(emptyList())
                if (currentCoroutineContext().isActive && raw.isNotEmpty()) {
                    playerCandidates = com.yiyu.app.data.SearchDirectLogic.buildPlayerSearchPool(raw) { name -> repo.playerCnFor(name) }
                }
            }
        }
    }

    fun setSearchMode(mode: Int) {
        searchModeInternal = mode.coerceIn(0, 2)
        if (searchMode == 1) ensureLocalPoolsLoaded()
        if (searchMode == 2 && query.trim().isNotEmpty() && results == null && !loading) {
            submitSearch()
        }
    }

    fun submitSearch() {
        searchJob?.cancel()
        if (query.trim().isEmpty()) return
        settingsStore?.recordSearchQuery(query)
        searchJob = viewModelScope.launch { runSearchNow(query) }
    }

    fun removeSearchHistory(word: String) {
        settingsStore?.removeSearchHistoryItem(word)
    }

    fun clearSearchHistory() {
        settingsStore?.clearSearchHistory()
        LiquidToastBus.show("已清空搜索历史")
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
