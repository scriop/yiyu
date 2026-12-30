package com.yiyu.app.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yiyu.app.data.AppRepository
import com.yiyu.app.data.parser.EspnParser
import com.yiyu.app.data.NbaPlayerProfile
import com.yiyu.app.data.NbaPlayerSeasonAverages
import com.yiyu.app.data.PlayerTeamExtraLogic
import com.yiyu.app.data.PlayerSearchCandidate
import com.yiyu.app.data.SearchDirectLogic
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CompareSide(
    val athleteId: String = "",
    val profile: NbaPlayerProfile? = null,
    val nameFallback: String = "",
    val averagesMap: Map<Int, NbaPlayerSeasonAverages> = emptyMap(),
    val contracts: List<PlayerTeamExtraLogic.PlayerContractItem> = emptyList(),
    val contractsLoaded: Boolean = false,
    val heatData: PlayerTeamExtraLogic.ShootHeatmapData? = null,
    val loading: Boolean = false,
    val heatLoading: Boolean = false,
    val heatLoaded: Boolean = false,
    val heatToken: String = "",
    val displayName: String = "",
)

data class PlayerCompareUiState(
    val left: CompareSide = CompareSide(),
    val right: CompareSide = CompareSide(),
    val year: Int = EspnParser.nbaSeasonYearFor(System.currentTimeMillis()),
    val stageType: Int = 2,
    val selectedTab: Int = 0,
)

class PlayerCompareViewModel(
    private val repo: AppRepository,
    val initialLeftId: String,
    initialRightId: String = "",
    initialLeftName: String = "",
) : ViewModel() {
    private val _ui = MutableStateFlow(
        PlayerCompareUiState(
            left = CompareSide(athleteId = initialLeftId.trim(), nameFallback = initialLeftName),
            right = CompareSide(athleteId = initialRightId.trim()),
        ),
    )
    val ui: StateFlow<PlayerCompareUiState> = _ui.asStateFlow()

    private val profSeq = intArrayOf(0, 0)
    private val avgSeq = intArrayOf(0, 0)
    private val contractJobs = arrayOfNulls<Job>(2)
    private val heatJobs = arrayOfNulls<Job>(2)
    private var cachedSearchPool: List<PlayerSearchCandidate>? = null

    suspend fun loadPlayerSearchPool(): List<PlayerSearchCandidate> {
        cachedSearchPool?.let { return it }
        val raw = try {
            repo.loadNbaAthleteStatPool("offensive.avgPoints", 100, false)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            emptyList()
        }
        val built = SearchDirectLogic.buildPlayerSearchPool(raw) { name -> repo.playerCnFor(name) }
        if (built.isNotEmpty()) cachedSearchPool = built
        return built
    }

    init {
        ensureLoaded()
    }

    fun ensureLoaded() {
        if (_ui.value.left.athleteId.isNotBlank() && _ui.value.left.profile == null) fetchProfileFor(0)
        if (_ui.value.right.athleteId.isNotBlank() && _ui.value.right.profile == null) fetchProfileFor(1)
        if (_ui.value.left.athleteId.isNotBlank() && !_ui.value.left.loading && _ui.value.left.averagesMap.isEmpty()) fetchAveragesFor(0)
        if (_ui.value.right.athleteId.isNotBlank() && !_ui.value.right.loading && _ui.value.right.averagesMap.isEmpty()) fetchAveragesFor(1)
        if (_ui.value.selectedTab == 1) ensureHeatmapsLoaded()
        if (_ui.value.selectedTab == 2) ensureContractsLoaded()
    }

    private fun sideOf(s: PlayerCompareUiState, which: Int): CompareSide = if (which == 0) s.left else s.right

    private fun updateSide(which: Int, block: (CompareSide) -> CompareSide) {
        _ui.update { s ->
            if (which == 0) s.copy(left = block(s.left)) else s.copy(right = block(s.right))
        }
    }

    fun sideDisplayName(s: CompareSide): String =
        s.displayName.ifBlank { s.nameFallback }.ifBlank { if (s.athleteId.isBlank()) "待选择" else "球员 ${s.athleteId}" }

    private fun resolveDisplayName(p: NbaPlayerProfile?, fallback: String): String {
        val en = p?.nameEn?.trim().orEmpty()
        if (en.isNotEmpty()) {
            val cn = runCatching { repo.playerCnFor(en) }.getOrNull()
            if (!cn.isNullOrBlank()) return cn
            return en
        }
        return fallback
    }

    private fun fetchProfileFor(which: Int) {
        val id = sideOf(_ui.value, which).athleteId.trim()
        if (id.isEmpty() || !id.all { it.isDigit() }) return
        profSeq[which] += 1
        val seq = profSeq[which]
        viewModelScope.launch {
            val detail = try {
                repo.loadNbaPlayerDetail(id, false)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                null
            }
            if (profSeq[which] != seq) return@launch
            val p = detail?.profile
            val curFallback = sideOf(_ui.value, which).nameFallback
            updateSide(which) { cur ->
                if (cur.athleteId != id) cur
                else cur.copy(
                    profile = p ?: cur.profile,
                    displayName = resolveDisplayName(p, cur.nameFallback.ifBlank { curFallback }),
                    heatData = null,
                    heatLoaded = false,
                    heatToken = "",
                )
            }
            if (_ui.value.selectedTab == 1) ensureHeatmapsLoaded()
        }
    }

    private fun fetchAveragesFor(which: Int) {
        val id = sideOf(_ui.value, which).athleteId.trim()
        if (id.isEmpty() || !id.all { it.isDigit() }) {
            updateSide(which) { it.copy(loading = false) }
            return
        }
        avgSeq[which] += 1
        val seq = avgSeq[which]
        val regular = _ui.value.stageType == 2
        updateSide(which) { it.copy(loading = true) }
        viewModelScope.launch {
            val map = try {
                repo.loadPlayerSeasonAveragesMap(id, regular, false)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                emptyMap()
            }
            if (avgSeq[which] != seq) return@launch
            val curStageRegular = _ui.value.stageType == 2
            if (curStageRegular != regular) return@launch
            updateSide(which) { cur ->
                if (cur.athleteId != id) cur
                else cur.copy(
                    averagesMap = if (map.isNotEmpty()) map else cur.averagesMap,
                    loading = false,
                )
            }
        }
    }

    fun selectTab(i: Int) {
        val next = i.coerceIn(0, 2)
        _ui.update { it.copy(selectedTab = next) }
        if (next == 1) ensureHeatmapsLoaded()
        if (next == 2) ensureContractsLoaded()
    }

    fun selectFilter(year: Int, stageType: Int) {
        if (year !in 1990..2100 || stageType !in setOf(2, 3)) return
        val cur = _ui.value
        if (cur.year == year && cur.stageType == stageType) return
        heatJobs[0]?.cancel()
        heatJobs[1]?.cancel()
        _ui.update {
            it.copy(
                year = year,
                stageType = stageType,
                left = it.left.copy(heatData = null, heatLoaded = false, heatLoading = false),
                right = it.right.copy(heatData = null, heatLoaded = false, heatLoading = false),
            )
        }
        if (_ui.value.left.athleteId.isNotBlank()) fetchAveragesFor(0)
        if (_ui.value.right.athleteId.isNotBlank()) fetchAveragesFor(1)
        if (_ui.value.selectedTab == 1) ensureHeatmapsLoaded()
    }

    fun setPlayer(side: Int, athleteId: String, nameHint: String = "") {
        val cleanId = athleteId.trim()
        if (cleanId.isEmpty() || !cleanId.all { it.isDigit() }) return
        val idx = if (side == 0) 0 else 1
        val st = _ui.value
        val otherId = if (idx == 0) st.right.athleteId else st.left.athleteId
        if (cleanId == otherId) return
        val curSide = sideOf(st, idx)
        if (curSide.athleteId == cleanId) return

        contractJobs[idx]?.cancel()
        contractJobs[idx] = null
        heatJobs[idx]?.cancel()
        heatJobs[idx] = null
        profSeq[idx] += 1
        avgSeq[idx] += 1

        val fresh = CompareSide(athleteId = cleanId, nameFallback = nameHint)
        _ui.update { s -> if (idx == 0) s.copy(left = fresh) else s.copy(right = fresh) }
        fetchProfileFor(idx)
        fetchAveragesFor(idx)
        if (_ui.value.selectedTab == 2) ensureContractsLoaded()
    }

    fun ensureContractsLoaded() {
        for (which in 0..1) {
            val s = sideOf(_ui.value, which)
            val id = s.athleteId.trim()
            if (id.isBlank() || s.contractsLoaded || contractJobs[which]?.isActive == true) continue
            contractJobs[which] = viewModelScope.launch {
                val list = try {
                    repo.loadPlayerContracts(id, false)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (e: Exception) {
                    null
                }
                updateSide(which) { cur ->
                    if (cur.athleteId != id) cur
                    else if (list != null) cur.copy(contracts = list, contractsLoaded = true)
                    else cur
                }
            }
        }
    }

    fun ensureHeatmapsLoaded(force: Boolean = false) {
        val yr = _ui.value.year
        val stage = if (_ui.value.stageType == 2) "REGULAR" else "PLAYOFF"
        for (which in 0..1) {
            val s = sideOf(_ui.value, which)
            val id = s.athleteId.trim()
            val p = s.profile ?: continue
            if (id.isBlank()) continue
            val nameEn = p.nameEn.ifBlank { s.nameFallback }
            val token = "${yr}_${stage}_${id}_${nameEn}_${p.teamNameCn}"
            if (!force && s.heatLoaded && s.heatToken == token) continue
            if (heatJobs[which]?.isActive == true && s.heatToken == token && s.heatLoading) continue
            heatJobs[which]?.cancel()
            updateSide(which) { cur ->
                cur.copy(
                    heatData = if (cur.heatToken == token) cur.heatData else null,
                    heatToken = token,
                    heatLoading = true,
                    heatLoaded = false,
                )
            }
            val teamCn = p.teamNameCn
            heatJobs[which] = viewModelScope.launch {
                val res = try {
                    repo.loadHupuShotHeatmap(id, nameEn, teamCn, yr, stage, false)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (e: Exception) {
                    null
                }
                updateSide(which) { cur ->
                    if (cur.athleteId != id || cur.heatToken != token) cur
                    else cur.copy(
                        heatData = res?.data,
                        heatLoading = false,
                        heatLoaded = true,
                    )
                }
            }
        }
    }

    suspend fun loadContractsForPoster(): Pair<List<PlayerTeamExtraLogic.PlayerContractItem>, List<PlayerTeamExtraLogic.PlayerContractItem>> {
        val lId = _ui.value.left.athleteId
        val rId = _ui.value.right.athleteId
        return coroutineScope {
            val a = async { if (lId.isBlank()) emptyList() else runCatching { repo.loadPlayerContracts(lId, false) }.getOrDefault(emptyList()) }
            val b = async { if (rId.isBlank()) emptyList() else runCatching { repo.loadPlayerContracts(rId, false) }.getOrDefault(emptyList()) }
            val la = a.await()
            val lb = b.await()
            updateSide(0) { if (it.athleteId == lId && la.isNotEmpty()) it.copy(contracts = la, contractsLoaded = true) else it }
            updateSide(1) { if (it.athleteId == rId && lb.isNotEmpty()) it.copy(contracts = lb, contractsLoaded = true) else it }
            Pair(la, lb)
        }
    }
}
