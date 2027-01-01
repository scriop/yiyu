package com.yiyu.app.ui.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yiyu.app.data.AppRepository
import com.yiyu.app.data.SwPick
import com.yiyu.app.data.SwTeamAsset
import com.yiyu.app.data.SalarySwishParser
import com.yiyu.app.data.TeamDirectory
import com.yiyu.app.data.parser.EspnParser
import com.yiyu.app.ui.components.LiquidToastBus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class TradeSimTeam(val espnTeamId: String, val nameCn: String, val logoUrl: String?, val teamKey: String? = null)

data class TradeSimPlayer(
    val id: String,
    val name: String,
    val jersey: String,
    val salary: Long?,
    val headshotUrl: String?,
)

class TradeSimViewModel(private val repo: AppRepository) : ViewModel() {
    val curYear: Int = EspnParser.nbaSeasonYearFor(System.currentTimeMillis())

    var teams by mutableStateOf<List<TradeSimTeam>>(emptyList())
        private set
    var leftId by mutableStateOf("")
        private set
    var leftName by mutableStateOf("")
        private set
    var leftLogo by mutableStateOf<String?>(null)
        private set
    var rightId by mutableStateOf("")
        private set
    var rightName by mutableStateOf("")
        private set
    var rightLogo by mutableStateOf<String?>(null)
        private set
    var leftEntries by mutableStateOf<List<TradeSimPlayer>>(emptyList())
        private set
    var rightEntries by mutableStateOf<List<TradeSimPlayer>>(emptyList())
        private set
    var leftSel by mutableStateOf<Set<String>>(emptySet())
        private set
    var rightSel by mutableStateOf<Set<String>>(emptySet())
        private set
    var leftLoading by mutableStateOf(false)
        private set
    var rightLoading by mutableStateOf(false)
        private set

    var leftAsset by mutableStateOf<SwTeamAsset?>(null)
        private set
    var rightAsset by mutableStateOf<SwTeamAsset?>(null)
        private set
    var leftPicks by mutableStateOf<List<SwPick>>(emptyList())
        private set
    var rightPicks by mutableStateOf<List<SwPick>>(emptyList())
        private set
    var leftPickSel by mutableStateOf<Set<String>>(emptySet())
        private set
    var rightPickSel by mutableStateOf<Set<String>>(emptySet())
        private set
    var prePayrollOverrideA by mutableStateOf<Long?>(null)
        private set
    var prePayrollOverrideB by mutableStateOf<Long?>(null)
        private set

    val assetLoading: Boolean get() = leftLoading || rightLoading

    private var leftCustomPicks = emptyList<SwPick>()
    private var rightCustomPicks = emptyList<SwPick>()
    private var leftJob: Job? = null
    private var rightJob: Job? = null

    init {
        loadTeams()
    }

    private fun applyAsset(left: Boolean, a: SwTeamAsset?) {
        if (a == null) return
        val targetId = if (left) leftId else rightId
        if (a.espnTeamId != targetId) return
        val players = a.players.map { sp ->
            val cn = runCatching { repo.playerCnFor(sp.firstLastEn) }.getOrNull()
            val display = if (!cn.isNullOrBlank()) cn else sp.firstLastEn
            TradeSimPlayer(sp.id, display, "", sp.salary, null)
        }.sortedByDescending { it.salary ?: 0L }
        if (left) {
            leftAsset = a
            leftEntries = players
            leftPicks = a.picks.filter { !it.tradedAway } + leftCustomPicks
        } else {
            rightAsset = a
            rightEntries = players
            rightPicks = a.picks.filter { !it.tradedAway } + rightCustomPicks
        }
    }

    private fun loadTeams() {
        viewModelScope.launch(Dispatchers.IO) {
            val rows = runCatching { repo.loadLeagueStandingsList("basketball/nba", false) }.getOrDefault(emptyList())
            if (!isActive || rows.isEmpty()) return@launch
            val mapped = rows.map { r -> TradeSimTeam(r.espnTeamId, r.nameCn, r.logoUrl, r.teamKey) }.distinctBy { it.espnTeamId }
            teams = mapped
            mapped.firstOrNull { it.espnTeamId == leftId }?.let {
                leftLogo = it.logoUrl ?: leftLogo
                leftName = it.nameCn.ifBlank { leftName }
            }
            mapped.firstOrNull { it.espnTeamId == rightId }?.let {
                rightLogo = it.logoUrl ?: rightLogo
                rightName = it.nameCn.ifBlank { rightName }
            }
        }
    }

    fun loadSide(left: Boolean, forceRefresh: Boolean = false) {
        val targetId = if (left) leftId else rightId
        if (targetId.isBlank()) {
            if (left) { leftJob?.cancel(); leftLoading = false } else { rightJob?.cancel(); rightLoading = false }
            return
        }
        val teamKey = teams.firstOrNull { it.espnTeamId == targetId }?.teamKey
            ?: TeamDirectory.keyForNbaEspnTeamId(targetId)
        if (left) {
            leftJob?.cancel()
            leftLoading = true
        } else {
            rightJob?.cancel()
            rightLoading = true
        }
        val job = viewModelScope.launch(Dispatchers.IO) {
            try {
                val cached = repo.peekSalarySwishTeamAsset(targetId)
                if (!isActive) return@launch
                applyAsset(left, cached)
                val fresh = try {
                    repo.fetchSalarySwishTeamAsset(targetId, teamKey, forceRefresh)
                } catch (ce: kotlinx.coroutines.CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    null
                }
                if (!isActive) return@launch
                applyAsset(left, fresh)
            } finally {
                if (isActive && (if (left) leftId else rightId) == targetId) {
                    if (left) leftLoading = false else rightLoading = false
                }
            }
        }
        if (left) leftJob = job else rightJob = job
    }

    fun refreshAssets() {
        loadSide(true, forceRefresh = true)
        loadSide(false, forceRefresh = true)
    }

    fun selectTeam(left: Boolean, team: TradeSimTeam) {
        if ((left && team.espnTeamId == rightId) || (!left && team.espnTeamId == leftId)) {
            LiquidToastBus.show("两队请选择不同球队")
            return
        }
        if (left) {
            leftId = team.espnTeamId
            leftName = team.nameCn
            leftLogo = team.logoUrl
            leftSel = emptySet()
            leftEntries = emptyList()
            leftAsset = null
            leftPickSel = emptySet()
            leftCustomPicks = emptyList()
            prePayrollOverrideA = null
        } else {
            rightId = team.espnTeamId
            rightName = team.nameCn
            rightLogo = team.logoUrl
            rightSel = emptySet()
            rightEntries = emptyList()
            rightAsset = null
            rightPickSel = emptySet()
            rightCustomPicks = emptyList()
            prePayrollOverrideB = null
        }
        loadSide(left, forceRefresh = false)
    }

    fun togglePlayer(left: Boolean, id: String) {
        if (id.isBlank()) return
        if (left) leftSel = if (id in leftSel) leftSel - id else leftSel + id
        else rightSel = if (id in rightSel) rightSel - id else rightSel + id
    }

    fun togglePick(left: Boolean, key: String) {
        if (key.isBlank()) return
        if (left) leftPickSel = if (key in leftPickSel) leftPickSel - key else leftPickSel + key
        else rightPickSel = if (key in rightPickSel) rightPickSel - key else rightPickSel + key
    }

    fun setPrePayrollOverride(left: Boolean, value: Long?) {
        if (left) prePayrollOverrideA = value else prePayrollOverrideB = value
    }

    fun addCustomPick(
        left: Boolean,
        year: Int,
        round: Int,
        isSwap: Boolean,
        originAbbrOrSlug: String,
        protection: String,
    ) {
        val sideTeam = teams.firstOrNull { it.espnTeamId == (if (left) leftId else rightId) }
        val originTeam = teams.firstOrNull { it.espnTeamId == originAbbrOrSlug || it.teamKey == originAbbrOrSlug }
            ?: teams.firstOrNull { SalarySwishParser.slugFor(it.teamKey, it.espnTeamId) == originAbbrOrSlug }
        val originEspnId = originTeam?.espnTeamId ?: originAbbrOrSlug.filter { it.isDigit() }
        val originKey = originTeam?.teamKey
            ?: TeamDirectory.keyForNbaEspnTeamId(originEspnId)
            ?: TeamDirectory.keyForInLeague("basketball/nba", originAbbrOrSlug)
        val originShort = originTeam?.nameCn?.ifBlank { null }
            ?: originKey?.let { TeamDirectory.cnNameForKey(it) }
            ?: originAbbrOrSlug.ifBlank { sideTeam?.nameCn ?: "本队" }
        val ownKey = TeamDirectory.keyForNbaEspnTeamId(if (left) leftId else rightId)
        val isOwn = (originKey != null && originKey == ownKey) || originEspnId == (if (left) leftId else rightId)
        val cond = when {
            protection.isNotBlank() && protection != "无保护" -> protection.take(14)
            isSwap -> "含互换"
            else -> SalarySwishParser.buildConditionTag("", isOwn, originShort)
        }
        val key = "custom_${year}_${round}_${originKey ?: originAbbrOrSlug}_${if (isSwap) "sw" else "pk"}_$cond"
        val existing = if (left) leftPicks else rightPicks
        if (existing.any { it.key == key }) {
            LiquidToastBus.show("该选秀权已在列表中")
            return
        }
        val pick = SwPick(
            key = key,
            year = year.coerceIn(curYear - 1, curYear + 10),
            round = if (round == 1) 1 else 2,
            isOwnOrigin = isOwn,
            originShortCn = originShort,
            tradedAway = false,
            hasSwap = isSwap,
            conditionTag = cond,
            rawTitle = "",
        )
        if (left) {
            leftCustomPicks = leftCustomPicks + pick
            leftPicks = leftPicks + pick
            leftPickSel = leftPickSel + key
        } else {
            rightCustomPicks = rightCustomPicks + pick
            rightPicks = rightPicks + pick
            rightPickSel = rightPickSel + key
        }
    }
}
