package com.yiyu.app.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.provider.CalendarContract
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import com.yiyu.app.poster.MatchPosterDrawSpec
import com.yiyu.app.poster.buildPosterInjuries
import com.yiyu.app.poster.buildPosterLeaders
import com.yiyu.app.poster.buildPosterSeasonMetrics
import com.yiyu.app.poster.buildPosterProb
import com.yiyu.app.poster.buildPosterStatRows
import com.yiyu.app.poster.buildPosterTurningEvents
import com.yiyu.app.data.WinProbTurningLogic
import com.yiyu.app.poster.buildPlayerSingleData
import com.yiyu.app.poster.renderPlayerSinglePoster
import com.yiyu.app.poster.renderMatchPoster
import com.yiyu.app.poster.shortPosterText
import com.yiyu.app.poster.starIdsOf
import com.yiyu.app.ui.components.MatchReminderSheetDialog
import com.yiyu.app.ui.components.MatchShareActionSheet
import com.yiyu.app.ui.components.PosterPreviewDialog
import com.yiyu.app.ui.components.formatClockHm
import com.yiyu.app.ui.components.ColoredScoreText
import com.yiyu.app.ui.components.LiquidToastBus
import com.yiyu.app.remind.MatchReminderManager
import com.yiyu.app.remind.MatchResultReminderLogic
import com.yiyu.app.remind.MatchResultReminderManager
import com.yiyu.app.data.decodeRecentEntries
import com.yiyu.app.data.SettingsStore
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.LifecycleEventEffect
import com.yiyu.app.ui.liquidglass.glassCapsule
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.yiyu.app.data.EspnMatchMapping
import com.yiyu.app.data.GameInfoExtra
import com.yiyu.app.data.GameLeaderItem
import com.yiyu.app.data.HupuLivePlay
import com.yiyu.app.data.MatchItem
import com.yiyu.app.data.SeasonLeaderItem
import com.yiyu.app.data.SeasonSeriesGame
import com.yiyu.app.data.SportKind
import com.yiyu.app.data.TeamBoxPlayer
import com.yiyu.app.data.TeamBoxScore
import com.yiyu.app.data.TeamInjuries
import com.yiyu.app.data.TeamLeaders
import com.yiyu.app.data.TeamRecentGame
import com.yiyu.app.data.TeamSeasonLeaders
import com.yiyu.app.data.TeamSeasonProfileStats
import com.yiyu.app.data.TeamStatItem
import com.yiyu.app.data.MatchStatus
import com.yiyu.app.data.ShotChartMath
import com.yiyu.app.data.ShotPoint
import com.yiyu.app.data.SkeletonMetrics
import com.yiyu.app.data.PregameProb
import com.yiyu.app.data.WinProbMath
import com.yiyu.app.data.WinProbPoint
import com.yiyu.app.data.WinProbSummary
import com.yiyu.app.data.TeamBrandColors
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.ErrorRetryCard
import com.yiyu.app.ui.components.MatchTeamBadge
import com.yiyu.app.ui.components.PlayerHeadshotImage
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.components.formatFullDateTime
import com.yiyu.app.ui.components.formatMonthDayCn
import com.yiyu.app.ui.components.formatProbPct
import com.yiyu.app.ui.components.pressScaleFeedback
import com.yiyu.app.ui.liquidglass.LargeSegmentedControl
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidSlider
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.LocalContentBackdrop
import com.yiyu.app.ui.liquidglass.TopBarIconButton
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.liquidglass.solidGlassButton
import com.yiyu.app.ui.navigation.MatchDetailRoute
import com.yiyu.app.ui.navigation.TeamDetailRoute
import com.yiyu.app.ui.state.MatchDetailViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

private fun f1(v: Double): String = String.format(Locale.CHINA, "%.1f", v)

private data class LiveListEntry(
    val key: String,
    val header: String? = null,
    val play: HupuLivePlay? = null,
)

@Composable
fun MatchDetailScreen(
    route: MatchDetailRoute,
    vm: MatchDetailViewModel,
    onBack: () -> Unit,
    onOpenPlayer: (String) -> Unit = {},
    onOpenTeam: (TeamBoxScore) -> Unit = {},
    onOpenTeamDetail: (TeamDetailRoute) -> Unit = {},
    motionReduced: Boolean = false,
    settingsStore: SettingsStore? = null,
) {
    val colors = LiquidTheme.colors
    val match = vm.displayMatch
    val summary = vm.summary
    val points = summary?.points.orEmpty()
    val hasCurve = points.isNotEmpty()
    val pregame = summary?.modelPrediction ?: vm.pregameFromRoute

    val isNbaGame = route.isNba
    val tabs = if (isNbaGame) listOf("比赛前瞻", "球员数据", "文字直播") else listOf("比赛数据", "场次信息")
    var selectedTab by rememberSaveable(route.matchId) { mutableIntStateOf(0) }
    val tabIndex = selectedTab.coerceIn(0, tabs.lastIndex)
    var pbpDescending by rememberSaveable(route.matchId) { mutableStateOf(false) }
    var selectedQuarter by rememberSaveable(route.matchId) { mutableStateOf<Int?>(null) }
    val pbp = vm.playByPlay
    val pbpQuarters = remember(pbp, match.liveStageText, match.status) {
        if (pbp == null) emptyList() else com.yiyu.app.data.MatchFilterLogic.playByPlayQuarters(pbp.plays, match.liveStageText, match.status == MatchStatus.LIVE)
    }
    val currentLiveStageQuarter: Int? = if (match.status == MatchStatus.LIVE) {
        Regex("第(\\d{1,2})节").find(match.liveStageText.orEmpty())?.groupValues?.get(1)?.toIntOrNull()
    } else {
        null
    }

    LaunchedEffect(pbpQuarters) {
        if (selectedQuarter != null && selectedQuarter !in pbpQuarters) selectedQuarter = null
    }

    var manualPbpRefresh by remember { mutableStateOf(false) }
    LaunchedEffect(vm.playByPlayLoading) {
        if (!vm.playByPlayLoading) manualPbpRefresh = false
    }

    val filteredPbpPlays = remember(pbp, selectedQuarter) {
        pbp?.let { com.yiyu.app.data.MatchFilterLogic.filterPlaysByQuarter(it.plays, selectedQuarter) }.orEmpty()
    }

    val liveEntries = remember(filteredPbpPlays, tabIndex, isNbaGame, pbpDescending) {
        if (isNbaGame && tabIndex == 2) {
            com.yiyu.app.data.MatchFilterLogic.buildPlayByPlayList(filteredPbpPlays, pbpDescending).mapIndexed { idx, item ->
                LiveListEntry(
                    key = if (item.headerQuarter != null) "pbp_q_${item.headerQuarter}_$idx" else "pbp_p_${item.play?.id ?: idx}_$idx",
                    header = item.headerQuarter?.let { periodTitle(it) },
                    play = item.play,
                )
            }
        } else emptyList()
    }

    val listState = rememberLazyListState()

    var pbpLifecycleResumed by remember { mutableStateOf(true) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME, lifecycleOwner) { pbpLifecycleResumed = true }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE, lifecycleOwner) { pbpLifecycleResumed = false }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP, lifecycleOwner) { pbpLifecycleResumed = false }

    LaunchedEffect(tabIndex, isNbaGame, match.status, pbpLifecycleResumed) {
        if (isNbaGame && tabIndex == 2 && match.status == MatchStatus.LIVE && pbpLifecycleResumed) {
            while (isActive) {
                vm.loadPlayByPlay(forceRefresh = false)
                delay(5_000L)
            }
        }
    }

    LaunchedEffect(selectedTab, match.status, vm.summary) {
        if (selectedTab == 1 && route.isNba) {
            vm.loadMatchTeamShots()
        }
    }

    val scope = rememberCoroutineScope()
    var pendingNewCount by remember(route.matchId, selectedQuarter, pbpDescending, tabIndex) { mutableIntStateOf(0) }
    var lastTailId by remember(route.matchId, selectedQuarter, pbpDescending, tabIndex) { mutableStateOf<Long?>(null) }
    var prevTailListSize by remember(route.matchId, selectedQuarter, pbpDescending, tabIndex) { mutableIntStateOf(filteredPbpPlays.size) }
    var wasNearBottom by remember { mutableStateOf(true) }

    LaunchedEffect(listState, tabIndex, pbpDescending) {
        if (tabIndex != 2) return@LaunchedEffect
        snapshotFlow {
            val info = listState.layoutInfo
            if (info.totalItemsCount == 0) {
                true
            } else {
                !listState.canScrollForward || (info.visibleItemsInfo.lastOrNull()?.index ?: 0) >= info.totalItemsCount - 2
            }
        }.distinctUntilChanged().collect { nearBottom ->
            if (nearBottom) pendingNewCount = 0
            wasNearBottom = nearBottom
        }
    }

    LaunchedEffect(filteredPbpPlays.lastOrNull()?.id, pbpDescending, selectedQuarter, tabIndex) {
        val tailId = filteredPbpPlays.lastOrNull()?.id
        if (!pbpDescending && tabIndex == 2 && tailId != null) {
            val prevTail = lastTailId
            if (prevTail != null && prevTail != tailId) {
                if (wasNearBottom) {
                    val target = listState.layoutInfo.totalItemsCount - 1
                    if (target >= 0) listState.animateScrollToItem(target)
                } else {
                    pendingNewCount += maxOf(1, filteredPbpPlays.size - prevTailListSize)
                }
            }
            prevTailListSize = filteredPbpPlays.size
            lastTailId = tailId
        } else if (pbpDescending) {
            pendingNewCount = 0
        }
    }

    val context = LocalContext.current

    fun teamEspnIdOf(isHomeSide: Boolean): String {
        val s = summary ?: return ""
        val direct = if (isHomeSide) s.homeTeamEspnId else s.awayTeamEspnId
        if (direct.isNotBlank()) return direct
        val fromBox = s.playerBoxes.firstOrNull { b ->
            (if (isHomeSide) b.homeAway == "home" else b.homeAway == "away") && b.teamEspnId.isNotBlank()
        }?.teamEspnId
        if (!fromBox.isNullOrBlank()) return fromBox
        val fromInj = s.injuries.firstOrNull { it.isHome == isHomeSide && it.teamEspnId.isNotBlank() }?.teamEspnId
        if (!fromInj.isNullOrBlank()) return fromInj
        return (if (isHomeSide) s.homeLeaders?.teamEspnId else s.awayLeaders?.teamEspnId).orEmpty()
    }

    val reminderStore = settingsStore ?: remember(context) { SettingsStore(context.applicationContext) }
    val reminderSettings by reminderStore.settings.collectAsStateWithLifecycle()
    var showReminderSheet by remember { mutableStateOf(false) }
    var showShareSheet by remember { mutableStateOf(false) }
    var showSharePreview by remember { mutableStateOf(false) }
    var shareBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var shareLoading by remember { mutableStateOf(false) }
    var shareError by remember { mutableStateOf(false) }
    var shareGenTick by remember { mutableIntStateOf(0) }
    var showPlayerPick by remember { mutableStateOf(false) }
    var showSinglePreview by remember { mutableStateOf(false) }
    var pickedPlayer by remember { mutableStateOf<Pair<TeamBoxScore, TeamBoxPlayer>?>(null) }
    var pBmp by remember { mutableStateOf<Bitmap?>(null) }
    var pLoading by remember { mutableStateOf(false) }
    var pErr by remember { mutableStateOf(false) }
    var pTick by remember { mutableIntStateOf(0) }
    val reminderId = remember(route) { MatchReminderManager.reminderIdOf(route) }
    val resultReminderId = remember(reminderId) { MatchResultReminderLogic.resultIdOf(reminderId) }
    LaunchedEffect(reminderId, resultReminderId) {
        MatchReminderManager.dismissDisplayed(context, reminderId)
        MatchResultReminderManager.dismissDisplayed(context, resultReminderId)
    }
    val isReminded = remember(reminderSettings.matchRemindersJson, reminderId) {
        MatchReminderManager.activeItems(reminderStore).any { it.id == reminderId }
    }
    val isResultReminded = remember(reminderSettings.matchResultRemindersJson, resultReminderId) {
        MatchResultReminderManager.activeItems(reminderStore).any { it.id == resultReminderId }
    }
    val followedPlayerIds = remember(reminderSettings.followedPlayersJson) {
        decodeRecentEntries(reminderSettings.followedPlayersJson).map { it.id }.filter { it.isNotBlank() }.toSet()
    }

    val openSystemCalendar: () -> Unit = {
        val durationMs = when (match.sport) {
            SportKind.BASKETBALL -> 9_000_000L
            else -> 7_200_000L
        }
        val venueName = summary?.gameInfo?.venueName.orEmpty()
        val desc = "${match.leagueName} · 一域赛程提醒" + if (venueName.isNotBlank()) " · $venueName" else ""
        val intent = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI).apply {
            putExtra(CalendarContract.Events.TITLE, "${match.home.name} vs ${match.away.name}")
            putExtra(CalendarContract.Events.DESCRIPTION, desc)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, match.startTimeMs)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, match.startTimeMs + durationMs)
        }
        // shortcut: ACTION_INSERT 协议不保证各厂商日历预设提醒分钟数, 用户可在系统日历确认页自行设置
        val ok = runCatching { context.startActivity(intent) }.isSuccess
        LiquidToastBus.show(if (ok) "请在日历中确认保存提醒" else "未找到可用的日历应用")
    }

    if (showReminderSheet && (match.status == MatchStatus.NOT_STARTED || match.status == MatchStatus.LIVE)) {
        MatchReminderSheetDialog(
            route = route,
            homeName = match.home.name,
            awayName = match.away.name,
            startTimeMs = match.startTimeMs,
            settingsStore = reminderStore,
            onOpenCalendar = openSystemCalendar,
            onDismiss = { showReminderSheet = false },
            matchStatus = match.status,
            liveStageText = match.liveStageText,
            homeScore = match.home.score,
            awayScore = match.away.score,
        )
    }

    if (showShareSheet) {
        MatchShareActionSheet(
            homeName = match.home.name,
            awayName = match.away.name,
            startTimeMs = match.startTimeMs,
            leagueLabel = match.leagueName.ifBlank { match.leagueIntro },
            onGenerate = {
                shareBitmap = null
                shareError = false
                shareGenTick++
                showSharePreview = true
            },
            onDismiss = { showShareSheet = false },
            onPlayerPoster = {
                val playable = summary?.playerBoxes.orEmpty().filter { b -> b.players.any { !it.didNotPlay } }
                if (playable.isEmpty()) {
                    LiquidToastBus.show("本场暂无球员技术统计数据")
                } else {
                    showPlayerPick = true
                }
            },
        )
    }

    if (showPlayerPick) {
        MatchPlayerPosterPickerDialog(
            boxes = summary?.playerBoxes.orEmpty(),
            onPick = { box, player ->
                showPlayerPick = false
                pickedPlayer = box to player
                pBmp = null
                pErr = false
                pLoading = true
                pTick++
                showSinglePreview = true
            },
            onDismiss = { showPlayerPick = false },
        )
    }

    LaunchedEffect(showSharePreview, shareGenTick) {
        if (showSharePreview && shareBitmap == null) {
            shareLoading = true
            shareError = false
            val m = match
            val s = summary
            val pg = pregame
            val sProfH = vm.seasonProfilesHome
            val sProfA = vm.seasonProfilesAway
            try {
                val isNotStarted = m.status == MatchStatus.NOT_STARTED
                val isFinished = m.status == MatchStatus.FINISHED
                val dateText = if (m.startTimeMs > 0) {
                    SimpleDateFormat("M月d日 EEEE", Locale.CHINA).apply { timeZone = TimeZone.getTimeZone("Asia/Shanghai") }.format(Date(m.startTimeMs))
                } else "待定日期"
                val midTime = when {
                    !isNotStarted -> null
                    m.startTimeMs > 0 -> formatClockHm(m.startTimeMs).ifBlank { "待定" }
                    else -> "待定"
                }
                val rawStatus = if (isNotStarted) "未开始" else if (isFinished) "完赛" else (m.liveStageText?.takeIf { it.isNotBlank() } ?: m.statusDesc.ifBlank { "直播中" })
                val spec = MatchPosterDrawSpec(
                    league = m.leagueName.ifBlank { m.leagueIntro }.ifBlank { "比赛" },
                    dateText = dateText,
                    homeName = m.home.name,
                    awayName = m.away.name,
                    homeRec = m.homeRecordText?.takeIf { it.isNotBlank() } ?: "主队",
                    awayRec = m.awayRecordText?.takeIf { it.isNotBlank() } ?: "客队",
                    homeLogoUrl = m.home.logoUrl,
                    awayLogoUrl = m.away.logoUrl,
                    midTime = midTime,
                    scoreText = "${m.home.score ?: 0}:${m.away.score ?: 0}",
                    isLive = m.status == MatchStatus.LIVE,
                    statusText = if (isNotStarted || isFinished) rawStatus else shortPosterText(rawStatus, 14),
                    prob = if (isNotStarted) buildPosterProb(false, true, pg, null) else null,
                    seasonStats = if (isNotStarted) buildPosterSeasonMetrics(sProfH, sProfA) else emptyList(),
                    injuries = if (isNotStarted) buildPosterInjuries(s?.injuries.orEmpty(), starIdsOf(s?.homeLeaders), starIdsOf(s?.awayLeaders)) else null,
                    leaders = if (!isNotStarted) buildPosterLeaders(s?.homeLeaders, s?.awayLeaders, s?.injuries.orEmpty()) else emptyList(),
                    stats = if (!isNotStarted) buildPosterStatRows(s?.teamStats.orEmpty()) else emptyList(),
                    turningEvents = if (!isNotStarted) buildPosterTurningEvents(s?.points.orEmpty(), m.away.name, m.home.name) else emptyList(),
                )
                val result = renderMatchPoster(context, spec, dark = colors.isDark)
                shareBitmap = result
                shareLoading = false
            } catch (ce: kotlinx.coroutines.CancellationException) {
                android.util.Log.w("PosterRender", "renderMatchPoster cancelled", ce)
                throw ce
            } catch (e: Exception) {
                android.util.Log.w("PosterRender", "renderMatchPoster failed", e)
                shareError = true
                shareLoading = false
            }
        }
    }

    if (showSharePreview) {
        PosterPreviewDialog(
            title = "分享图片",
            bitmap = shareBitmap,
            loading = shareLoading,
            error = shareError,
            fileNameHint = "${match.home.name}_vs_${match.away.name}_${match.startTimeMs}",
            onRetry = {
                shareBitmap = null
                shareGenTick++
            },
            onDismiss = { showSharePreview = false },
        )
    }

    LaunchedEffect(showSinglePreview, pickedPlayer, pTick) {
        val pair = pickedPlayer
        if (showSinglePreview && pair != null && pBmp == null) {
            pLoading = true
            pErr = false
            try {
                val (box, pl) = pair
                pBmp = renderPlayerSinglePoster(
                    context,
                    buildPlayerSingleData(
                        box,
                        pl,
                        match.home.name,
                        match.away.name,
                        match.home.score,
                        match.away.score,
                        homeLogoUrl = match.home.logoUrl,
                        awayLogoUrl = match.away.logoUrl,
                        status = match.status,
                        startTimeMs = match.startTimeMs,
                        liveStageText = match.liveStageText,
                        statusDesc = match.statusDesc,
                    ),
                    dark = colors.isDark,
                )
                pLoading = false
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                android.util.Log.w("PosterRender", "renderPlayerSinglePoster failed", e)
                pErr = true
                pLoading = false
            }
        }
    }

    if (showSinglePreview) {
        val pl = pickedPlayer?.second
        val plName = pl?.nameCn?.takeIf { it.isNotBlank() } ?: pl?.name ?: "球员"
        PosterPreviewDialog(
            title = "单场数据海报",
            bitmap = pBmp,
            loading = pLoading,
            error = pErr,
            fileNameHint = "${plName}_单场数据_${match.matchId}",
            onRetry = {
                pBmp = null
                pLoading = true
                pTick++
            },
            onDismiss = { showSinglePreview = false },
        )
    }

    SubPageScaffold(
        title = "${match.home.name} vs ${match.away.name}",
        onBack = onBack,
        rightAction = { bd ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TopBarIconButton(
                    iconPath = AppIcons.Share,
                    contentDescription = "分享",
                    onClick = { showShareSheet = true },
                    backdrop = bd,
                )
                if (match.status == MatchStatus.NOT_STARTED || match.status == MatchStatus.LIVE) {
                    Box {
                        TopBarIconButton(
                            iconPath = AppIcons.Bell,
                            contentDescription = "比赛提醒",
                            onClick = { showReminderSheet = true },
                            backdrop = bd,
                        )
                        if (isReminded || isResultReminded) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 5.dp, end = 5.dp)
                                    .size(6.dp)
                                    .background(colors.accent, CircleShape),
                            )
                        }
                    }
                }
            }
        },
    ) { pad ->
        Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "scoreboard", contentType = "scoreboard") {
                val homeEspnId = if (isNbaGame) teamEspnIdOf(true) else ""
                val awayEspnId = if (isNbaGame) teamEspnIdOf(false) else ""
                ScoreboardCard(
                    match = match,
                    summary = summary,
                    onClickHomeTeam = if (homeEspnId.isNotBlank()) {
                        { onOpenTeamDetail(TeamDetailRoute(homeEspnId, match.home.name, match.home.logoUrl)) }
                    } else null,
                    onClickAwayTeam = if (awayEspnId.isNotBlank()) {
                        { onOpenTeamDetail(TeamDetailRoute(awayEspnId, match.away.name, match.away.logoUrl)) }
                    } else null,
                )
            }

            item(key = "seg_control", contentType = "seg") {
                LargeSegmentedControl(
                    options = tabs,
                    selectedIndex = tabIndex,
                    onSelected = { idx ->
                        if (idx != selectedTab) {
                            selectedTab = idx
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    backdrop = LocalContentBackdrop.current,
                )
            }

            when {
                !isNbaGame -> {
                    if (tabIndex == 0) {
                        item(key = "cba_score_data", contentType = "score_data") {
                            MatchScoreDataCard(match = match)
                        }
                    } else {
                        item(key = "info_tab", contentType = "info") {
                            MatchInfoCard(match = match)
                        }
                    }
                }
                tabIndex == 0 -> {
                    if (hasCurve) {
                        item(key = "wp_curve_card", contentType = "wp_curve") {
                            WinProbReplayCard(
                                route = route,
                                points = points,
                                index = vm.selectedIndex.coerceIn(0, points.lastIndex),
                                match = match,
                                onSelectIndex = { vm.selectPoint(it) },
                                onSeekMinute = { vm.jumpToMinute(it) },
                                onJumpEnd = { vm.jumpToEnd() },
                                motionReduced = motionReduced,
                            )
                        }
                    } else {
                        if (pregame != null) {
                            item(key = "pregame_card", contentType = "pregame") {
                                PregameProbCard(match = match, pregame = pregame)
                            }
                        }
                        if (vm.summaryLoading && pregame == null) {
                            item(key = "wp_loading", contentType = "loading") {
                                WinProbReplaySkeletonCard(match = match)
                            }
                        }
                    }

                    val injList = summary?.injuries.orEmpty()
                    val ssSummaryText = summary?.seasonSeriesSummary.orEmpty()
                    val ssItems = summary?.seasonSeriesItems.orEmpty()
                    val venueInfo = summary?.gameInfo
                    val venueRows = venueInfo?.let { venueInfoRows(it) }.orEmpty()
                    val officialsText = venueInfo?.officialsText.orEmpty()
                    val seasonLeadersH = vm.seasonLeadersHome
                    val seasonLeadersA = vm.seasonLeadersAway
                    val showSeasonLeaders = seasonLeadersH?.isEmpty == false || seasonLeadersA?.isEmpty == false
                    val seasonProfH = vm.seasonProfilesHome
                    val seasonProfA = vm.seasonProfilesAway
                    val showSeasonProf = seasonProfH?.hasAny == true || seasonProfA?.hasAny == true
                    val last5H = vm.last5GamesHome
                    val last5A = vm.last5GamesAway
                    val showLast5 = last5H.isNotEmpty() || last5A.isNotEmpty()
                    val showInj = injList.isNotEmpty()
                    val showSs = ssSummaryText.isNotBlank() || ssItems.isNotEmpty()
                    val showVenue = venueRows.isNotEmpty()
                    val showOfficials = officialsText.isNotBlank()
                    val showAnyInsights = showInj || showSs || showVenue || showOfficials ||
                        showSeasonLeaders || showSeasonProf || showLast5

                    if (vm.insightsReady) {
                        if (showSeasonLeaders) {
                            item(key = "sl_insights", contentType = "sl_insights") {
                                SeasonLeadersCompareCard(
                                    homeLeaders = seasonLeadersH,
                                    awayLeaders = seasonLeadersA,
                                    homeName = match.home.name,
                                    awayName = match.away.name,
                                    homeLogo = match.home.logoUrl,
                                    awayLogo = match.away.logoUrl,
                                    injuries = injList,
                                    onOpenPlayer = onOpenPlayer,
                                )
                            }
                        }
                        if (showSeasonProf) {
                            item(key = "season_prof_insights", contentType = "season_prof") {
                                val brandPair = remember(match.home.name, match.away.name, colors.isDark) {
                                    TeamBrandColors.comparisonColors(match.home.name, match.away.name, colors.isDark)
                                }
                                SeasonTeamStatsCompareCard(
                                    homeStats = seasonProfH,
                                    awayStats = seasonProfA,
                                    homeName = match.home.name,
                                    awayName = match.away.name,
                                    homeLogo = match.home.logoUrl,
                                    awayLogo = match.away.logoUrl,
                                    motionReduced = motionReduced,
                                    homeColor = Color(brandPair.first.removePrefix("#").toLong(16) or 0xFF000000L),
                                    awayColor = Color(brandPair.second.removePrefix("#").toLong(16) or 0xFF000000L),
                                )
                            }
                        }
                        if (showLast5) {
                            item(key = "last5_insights", contentType = "last5") {
                                LastFiveGamesCard(
                                    routeKey = route.matchId,
                                    homeGames = last5H,
                                    awayGames = last5A,
                                    homeName = match.home.name,
                                    awayName = match.away.name,
                                    homeLogo = match.home.logoUrl,
                                    awayLogo = match.away.logoUrl,
                                    onOpenFullSchedule = { side ->
                                        val isHomeSide = side == 0
                                        val tid = teamEspnIdOf(isHomeSide)
                                        if (tid.isNotBlank()) {
                                            onOpenTeamDetail(
                                                TeamDetailRoute(
                                                    tid,
                                                    if (isHomeSide) match.home.name else match.away.name,
                                                    if (isHomeSide) match.home.logoUrl else match.away.logoUrl,
                                                )
                                            )
                                        }
                                    },
                                )
                            }
                        }
                    } else {
                        item(key = "sl_insights", contentType = "sl_insights") {
                            LeadersShellSkeletonCard(
                                title = "赛季数据王",
                                centerHeader = "场均数据",
                                homeName = match.home.name,
                                awayName = match.away.name,
                                homeLogo = match.home.logoUrl,
                                awayLogo = match.away.logoUrl,
                            )
                        }
                        item(key = "season_prof_insights", contentType = "season_prof") {
                            SeasonProfSkeletonCard(
                                homeName = match.home.name,
                                awayName = match.away.name,
                                homeLogo = match.home.logoUrl,
                                awayLogo = match.away.logoUrl,
                            )
                        }
                        item(key = "last5_insights", contentType = "last5") {
                            LastFiveCompareSkeletonCard()
                        }
                    }
                    if (showInj) {
                        item(key = "inj_insights", contentType = "inj_insights") {
                            InjuriesInsightCard(
                                injuries = injList,
                                homeName = match.home.name,
                                awayName = match.away.name,
                                homeLogo = match.home.logoUrl,
                                awayLogo = match.away.logoUrl,
                            )
                        }
                    }
                    if (showSs) {
                        item(key = "ss_insights", contentType = "ss_insights") {
                            SeasonSeriesInsightCard(
                                items = ssItems,
                                homeTeamId = teamEspnIdOf(true),
                                awayTeamId = teamEspnIdOf(false),
                                homeName = match.home.name,
                                awayName = match.away.name,
                                homeLogo = match.home.logoUrl,
                                awayLogo = match.away.logoUrl,
                                matchStartMs = match.startTimeMs,
                            )
                        }
                    }
                    if (showVenue && venueInfo != null) {
                        item(key = "venue_insights", contentType = "venue_insights") {
                            VenueInsightCard(info = venueInfo, rows = venueRows)
                        }
                    }
                    if (showOfficials) {
                        item(key = "ref_insights", contentType = "ref_insights") {
                            OfficialsInsightCard(officialsText = officialsText)
                        }
                    }

                    if (vm.insightsReady && !hasCurve && pregame == null && !vm.summaryLoading && showAnyInsights) {
                        item(key = "no_pregame_model_note", contentType = "note") {
                            BasicText(
                                "暂未提供本场赛前胜率模型预测",
                                style = TextStyle(color = colors.text2, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                modifier = Modifier.padding(start = 4.dp, end = 4.dp),
                            )
                        }
                    }
                    if (vm.insightsReady && !hasCurve && !showAnyInsights && pregame == null && !vm.summaryLoading) {
                        item(key = "score_fallback_data", contentType = "score_data") {
                            MatchScoreDataCard(match = match)
                        }
                    }
                }
                tabIndex == 1 -> {
                    item(key = "ps_caption", contentType = "caption") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicText(
                                "球员技术统计",
                                style = TextStyle(color = colors.text1, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 21.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                            )
                            BasicText(
                                if (vm.summaryLoading) "更新中…" else "刷新",
                                style = TextStyle(color = colors.accentText, fontSize = 13.sp, fontWeight = FontWeight.Medium, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,role = Role.Button) { vm.retrySummary() }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                    val homeLeaders = summary?.homeLeaders
                    val awayLeaders = summary?.awayLeaders
                    if ((hasCurve || match.status != MatchStatus.NOT_STARTED) && (homeLeaders != null || awayLeaders != null)) {
                        item(key = "ps_leaders", contentType = "leaders") {
                            TeamLeadersInsightCard(
                                homeLeaders = homeLeaders,
                                awayLeaders = awayLeaders,
                                homeName = match.home.name,
                                awayName = match.away.name,
                                homeLogo = match.home.logoUrl,
                                awayLogo = match.away.logoUrl,
                                injuries = summary?.injuries.orEmpty(),
                                onOpenPlayer = onOpenPlayer,
                            )
                        }
                    } else if (vm.summaryLoading && (match.status != MatchStatus.NOT_STARTED || hasCurve)) {
                        item(key = "ps_leaders", contentType = "leaders") {
                            LeadersShellSkeletonCard(
                                title = "场次数据王",
                                centerHeader = "",
                                homeName = match.home.name,
                                awayName = match.away.name,
                                homeLogo = match.home.logoUrl,
                                awayLogo = match.away.logoUrl,
                            )
                        }
                    }
                    val boxes = summary?.playerBoxes.orEmpty()
                    when {
                        boxes.isEmpty() && vm.summaryLoading -> {
                            item(key = "ps_sk_box_1", contentType = "player_box") {
                                TeamBoxSkeletonCard(playerCount = 12)
                            }
                            item(key = "ps_sk_box_2", contentType = "player_box") {
                                TeamBoxSkeletonCard(playerCount = 12)
                            }
                        }
                        boxes.isEmpty() -> {
                            item(key = "ps_empty", contentType = "empty") {
                                Column(
                                    modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    BasicText(
                                        if (match.status == MatchStatus.NOT_STARTED) "比赛尚未开始，球员技术统计将在开赛后更新。" else "暂未提供本场比赛的球员技术统计。",
                                        style = TextStyle(color = colors.text2, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    BasicText(
                                        "重新加载",
                                        style = TextStyle(color = colors.accentText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,role = Role.Button) { vm.retrySummary() }
                                            .padding(horizontal = 14.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                        else -> {
                            val teamStats = summary?.teamStats.orEmpty()
                            for (box in boxes) {
                                item(key = "ps_team_${box.teamEspnId}", contentType = "player_box") {
                                    TeamBoxScoreCard(
                                        box = box,
                                        onOpenPlayer = onOpenPlayer,
                                        onOpenTeam = if (route.isNba && box.teamEspnId.isNotBlank()) ({ onOpenTeam(box) }) else null,
                                        followedPlayerIds = followedPlayerIds,
                                    )
                                }
                            }
                            item(key = "ps_note", contentType = "note") {
                                BasicText(
                                    "左列球员固定，右侧数据列可左右滑动；加粗行为首发球员，主题色底为已关注球员。",
                                    style = TextStyle(color = colors.text3, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                    modifier = Modifier.padding(start = 4.dp, end = 4.dp),
                                )
                            }
                            if (teamStats.isNotEmpty()) {
                                item(key = "ps_team_compare", contentType = "team_compare") {
                                    val brandPair = remember(match.home.name, match.away.name, colors.isDark) {
                                        TeamBrandColors.comparisonColors(match.home.name, match.away.name, colors.isDark)
                                    }
                                    TeamStatsCompareCard(
                                        items = teamStats,
                                        homeName = match.home.name,
                                        awayName = match.away.name,
                                        homeLogo = match.home.logoUrl,
                                        awayLogo = match.away.logoUrl,
                                        motionReduced = motionReduced,
                                        homeColor = Color(brandPair.first.removePrefix("#").toLong(16) or 0xFF000000L),
                                        awayColor = Color(brandPair.second.removePrefix("#").toLong(16) or 0xFF000000L),
                                    )
                                }
                            }
                            val teamShots = vm.matchTeamShots
                            if (teamShots != null && (teamShots.first.size + teamShots.second.size) > 0) {
                                item(key = "ps_team_shots", contentType = "team_shots") {
                                    MatchTeamShotsCard(
                                        homeName = match.home.name,
                                        awayName = match.away.name,
                                        homeLogoUrl = match.home.logoUrl,
                                        awayLogoUrl = match.away.logoUrl,
                                        homeShots = teamShots.first,
                                        awayShots = teamShots.second,
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {
                    item(key = "live_source_header", contentType = "caption") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                if (match.status == MatchStatus.LIVE) {
                                    val dotColor = if (vm.playByPlayError != null && pbp != null) colors.gold else colors.accent
                                    Box(Modifier.size(6.dp).clip(CircleShape).background(dotColor))
                                }
                                val statusLabel = when {
                                    match.status == MatchStatus.FINISHED && pbp != null -> "文字实录 · 共 ${pbp.plays.size} 条"
                                    match.status == MatchStatus.LIVE && vm.playByPlayError != null && pbp != null -> "自动更新 · 本次未成功"
                                    match.status == MatchStatus.LIVE -> "直播中 · 自动更新"
                                    match.status == MatchStatus.NOT_STARTED -> "赛前 · 开赛后更新"
                                    else -> "文字直播"
                                }
                                BasicText(
                                    statusLabel,
                                    style = TextStyle(color = colors.text2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                            if (match.status != MatchStatus.NOT_STARTED) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .widthIn(min = 44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) { pbpDescending = !pbpDescending }
                                            .padding(horizontal = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        BasicText(
                                            text = if (pbpDescending) "排序：倒序" else "排序：正序",
                                            style = TextStyle(color = colors.accentText, fontSize = 13.sp, fontWeight = FontWeight.Medium, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .widthIn(min = 44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) {
                                                manualPbpRefresh = true
                                                vm.loadPlayByPlay(forceRefresh = true)
                                            }
                                            .padding(horizontal = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        BasicText(
                                            text = if (manualPbpRefresh && vm.playByPlayLoading) "更新中…" else "刷新",
                                            style = TextStyle(color = colors.accentText, fontSize = 13.sp, fontWeight = FontWeight.Medium, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (match.status != MatchStatus.NOT_STARTED) {
                        item(key = "pbp_quarter_chips", contentType = "chips") {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val quarterOptions = listOf<Int?>(null) + pbpQuarters
                                for (q in quarterOptions) {
                                    val active = selectedQuarter == q
                                    val label = if (q == null) "全部" else periodTitle(q)
                                    val showLiveDot = q != null && currentLiveStageQuarter != null && q == currentLiveStageQuarter
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) { selectedQuarter = q },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .then(if (active) Modifier.solidGlassButton(RoundedCornerShape(16.5.dp)) else Modifier.glassCapsule(backdrop = null, surfaceAlphaBoost = 0.18f))
                                                .height(33.dp)
                                                .padding(horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            BasicText(
                                                text = label,
                                                style = TextStyle(
                                                    color = if (active) colors.accentText else colors.text1,
                                                    fontSize = 13.sp,
                                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                                    lineHeight = 18.sp,
                                                    letterSpacing = 0.sp,
                                                    lineHeightStyle = LiquidLineHeightStyle,
                                                ),
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                            if (showLiveDot) {
                                                Box(Modifier.size(5.dp).clip(CircleShape).background(colors.accent))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (selectedQuarter != null) {
                        item(key = "pbp_quarter_count", contentType = "caption") {
                            BasicText(
                                "${periodTitle(selectedQuarter!!)} · 共 ${liveEntries.count { it.play != null }} 条",
                                style = TextStyle(color = colors.text3, fontSize = 13.sp, fontWeight = FontWeight.Normal, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                modifier = Modifier.padding(start = 4.dp),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }

                    when {
                        match.status == MatchStatus.NOT_STARTED -> {
                            item(key = "pbp_not_started", contentType = "empty") {
                                Box(Modifier.fillMaxWidth().glassCard(26.dp).padding(28.dp), contentAlignment = Alignment.Center) {
                                    BasicText("比赛尚未开始，文字直播将在开赛后自动更新", style = TextStyle(color = colors.text2, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                                }
                            }
                        }
                        vm.playByPlayLoading && vm.playByPlay == null -> {
                            item(key = "pbp_loading", contentType = "loading") {
                                Box(
                                    modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(28.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText("正在加载文字直播…", style = TextStyle(color = colors.text2, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                                }
                            }
                        }
                        vm.playByPlayError != null && vm.playByPlay == null -> {
                            item(key = "pbp_error", contentType = "error") {
                                ErrorRetryCard(message = vm.playByPlayError ?: "文字直播加载失败", onRetry = { vm.loadPlayByPlay(forceRefresh = true) })
                            }
                        }
                        selectedQuarter == null && liveEntries.isEmpty() -> {
                            item(key = "pbp_empty", contentType = "empty") {
                                Box(
                                    modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(28.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText("暂无文字直播记录（比赛开始后更新）", style = TextStyle(color = colors.text2, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                                }
                            }
                        }
                        pbp != null && liveEntries.isEmpty() && selectedQuarter != null -> {
                            item(key = "pbp_quarter_pending", contentType = "empty") {
                                Box(
                                    modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(24.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText(
                                        "${periodTitle(selectedQuarter!!)}刚开始，实录即将更新…",
                                        style = TextStyle(color = colors.text2, fontSize = 16.sp, fontWeight = FontWeight.Medium, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                    )
                                }
                            }
                        }
                        else -> {
                            items(items = liveEntries, key = { it.key }, contentType = { if (it.header != null) "play_header" else "play_row" }) { entry ->
                                if (entry.header != null) {
                                    BasicText(
                                        entry.header,
                                        style = TextStyle(color = colors.text2, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                        modifier = Modifier.padding(start = 6.dp, top = 8.dp, bottom = 2.dp),
                                    )
                                } else {
                                    entry.play?.let { p -> HupuLivePlayRow(p) }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (tabIndex == 2 && !pbpDescending && pendingNewCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 24.dp)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) {
                            pendingNewCount = 0
                            scope.launch {
                                val target = listState.layoutInfo.totalItemsCount - 1
                                if (target >= 0) listState.animateScrollToItem(target)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .height(40.dp)
                            .solidGlassButton(RoundedCornerShape(20.dp), fillColor = colors.l1Bg)
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            "有 $pendingNewCount 条新实录 · 查看最新",
                            style = TextStyle(color = colors.accentText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

private fun periodTitle(period: Int): String = when {
    period in 1..4 -> "第 $period 节"
    else -> "加时第 ${period - 4} 节"
}

@Composable
private fun ScoreboardCard(
    match: MatchItem,
    summary: WinProbSummary?,
    onClickHomeTeam: (() -> Unit)? = null,
    onClickAwayTeam: (() -> Unit)? = null,
) {
    val colors = LiquidTheme.colors
    val liveHomeScore: Int? = when {
        match.status == MatchStatus.NOT_STARTED -> null
        summary?.isCompleted == true && summary.finalHomeScore != null -> summary.finalHomeScore
        match.home.score != null -> match.home.score
        else -> summary?.finalHomeScore
    }
    val liveAwayScore: Int? = when {
        match.status == MatchStatus.NOT_STARTED -> null
        summary?.isCompleted == true && summary.finalAwayScore != null -> summary.finalAwayScore
        match.away.score != null -> match.away.score
        else -> summary?.finalAwayScore
    }
    val scoreText = if (liveHomeScore != null && liveAwayScore != null) "$liveHomeScore : $liveAwayScore" else "VS"
    val badgeText = when {
        match.status == MatchStatus.NOT_STARTED -> "${formatFullDateTime(match.startTimeMs)} 开赛"
        match.status == MatchStatus.FINISHED || summary?.isCompleted == true -> "比赛结束 · 全场"
        match.status == MatchStatus.LIVE -> match.liveStageText?.takeIf { it.isNotBlank() } ?: match.statusDesc.ifBlank { "直播中" }
        match.status == MatchStatus.CANCELED -> match.statusDesc.ifBlank { "已取消" }
        else -> match.statusDesc.ifBlank { "已结束" }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(26.dp)
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        val leagueLine = buildString {
            append(match.leagueIntro.ifBlank { match.leagueName })
            if (match.status == MatchStatus.NOT_STARTED) append(" · 赛前")
        }
        BasicText(
            text = leagueLine,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            style = TextStyle(color = colors.text2, fontSize = 12.sp, textAlign = TextAlign.Center, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .then(
                        onClickHomeTeam?.let { cb ->
                            Modifier.clip(RoundedCornerShape(16.dp)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,role = Role.Button, onClick = cb)
                        } ?: Modifier,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                MatchTeamBadge(logoUrl = match.home.logoUrl, teamName = match.home.name, size = 62.dp, cornerRadius = 21.dp)
                Spacer(Modifier.height(8.dp))
                BasicText(match.home.name, style = TextStyle(color = colors.text1, fontSize = 14.sp, fontWeight = FontWeight.Bold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1)
            }

            Column(
                modifier = Modifier.padding(horizontal = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ColoredScoreText(
                    text = scoreText,
                    color = colors.text1,
                    mutedColor = colors.text2,
                    fontSize = 34.sp,
                    lineHeight = 41.sp,
                    fontWeight = FontWeight.ExtraBold,
                    enabled = match.status != MatchStatus.NOT_STARTED && scoreText != "VS",
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .background(colors.accentSoft, RoundedCornerShape(10.dp))
                        .padding(horizontal = 9.dp, vertical = 3.dp),
                ) {
                    BasicText(
                        text = badgeText,
                        style = TextStyle(color = colors.accentText, fontSize = 11.sp, fontWeight = FontWeight.Bold, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .then(
                        onClickAwayTeam?.let { cb ->
                            Modifier.clip(RoundedCornerShape(16.dp)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,role = Role.Button, onClick = cb)
                        } ?: Modifier,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                MatchTeamBadge(logoUrl = match.away.logoUrl, teamName = match.away.name, size = 62.dp, cornerRadius = 21.dp)
                Spacer(Modifier.height(8.dp))
                BasicText(match.away.name, style = TextStyle(color = colors.text1, fontSize = 14.sp, fontWeight = FontWeight.Bold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1)
            }
        }

        val hLines = summary?.homeLinescores.orEmpty().ifEmpty { match.homeLinescores }
        val aLines = summary?.awayLinescores.orEmpty().ifEmpty { match.awayLinescores }
        if (match.status != MatchStatus.NOT_STARTED && (hLines.isNotEmpty() || aLines.isNotEmpty())) {
            QuarterTable(
                homeName = match.home.name,
                awayName = match.away.name,
                homeCells = hLines.map { it.toString() },
                awayCells = aLines.map { it.toString() },
                homeTotal = (liveHomeScore ?: hLines.sum()).toString(),
                awayTotal = (liveAwayScore ?: aLines.sum()).toString(),
            )
        }

    }
}

@Composable
private fun TwoWayWinBar(homePct: Float, heightDp: androidx.compose.ui.unit.Dp) {
    val colors = LiquidTheme.colors
    val frac = (homePct / 100f).coerceIn(0f, 1f)
    Box(
        Modifier
            .fillMaxWidth()
            .height(heightDp)
            .clip(RoundedCornerShape(heightDp / 2))
            .background(colors.awayBlue.copy(alpha = 0.42f)),
    ) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(frac).background(colors.accent))
        Box(
            Modifier
                .align(Alignment.Center)
                .width(1.5.dp)
                .height(heightDp)
                .background(Color.White.copy(alpha = 0.85f)),
        )
    }
}

@Composable
private fun WinProbReplayCard(
    route: MatchDetailRoute,
    points: List<WinProbPoint>,
    index: Int,
    match: MatchItem,
    onSelectIndex: (Int) -> Unit,
    onSeekMinute: (Double) -> Unit,
    onJumpEnd: () -> Unit,
    motionReduced: Boolean = false,
) {
    val colors = LiquidTheme.colors
    val turningPoints = remember(points) { WinProbTurningLogic.findTurningPoints(points) }
    val pt = points[index.coerceIn(0, points.lastIndex)]
    val homePct = pt.homePct
    val awayPct = 100.0 - homePct
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(26.dp)
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            BasicText("实时胜率走势", style = TextStyle(color = colors.text1, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
            BasicText(
                if (match.status == MatchStatus.FINISHED) "历史全场回放" else "实时赛况",
                style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column {
                BasicText(f1(homePct) + "%", style = TextStyle(color = colors.accentText, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum", lineHeight = 36.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                Spacer(Modifier.height(3.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Dot(colors.accent)
                    BasicText("${match.home.name}（主）", style = TextStyle(color = colors.text2, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                BasicText(f1(awayPct) + "%", style = TextStyle(color = colors.awayBlue, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum", lineHeight = 36.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                Spacer(Modifier.height(3.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicText("${match.away.name}（客）", style = TextStyle(color = colors.text2, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                    Dot(colors.awayBlue)
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        TwoWayWinBar(homePct.toFloat(), heightDp = 8.dp)

        Spacer(Modifier.height(14.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.innerFill, RoundedCornerShape(18.dp))
                .padding(6.dp),
        ) {
            WinProbCurveCanvas(
                points = points,
                index = index,
                accent = colors.accent,
                awayBlue = colors.awayBlue,
                textColor = colors.text1,
                labelColor = colors.text3,
                onSeekFraction = { frac -> onSeekMinute(frac * maxOf(48.0, points.lastOrNull()?.minute ?: 48.0)) },
                turningIndices = turningPoints.map { it.targetIndex },
            )
        }

        Spacer(Modifier.height(8.dp))
        LiquidSlider(
            value = { if (points.size > 1) index.toFloat() / (points.size - 1) else 0f },
            onValueChange = { frac -> onSelectIndex((frac * (points.size - 1)).roundToInt()) },
            valueRange = 0f..1f,
            visibilityThreshold = 0.0005f,
            backdrop = LocalContentBackdrop.current,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (match.status == MatchStatus.FINISHED) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,role = Role.Button, onClick = { onSelectIndex(0) })
                        .padding(end = 8.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    BasicText(
                        "跳至开场",
                        style = TextStyle(color = colors.accentText, fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                    )
                }
            } else {
                BasicText("首节 12:00", style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1)
            }
            BasicText(WinProbMath.periodLabel(pt), style = TextStyle(color = colors.text1, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1)
            Box(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .widthIn(min = 72.dp)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,role = Role.Button, onClick = onJumpEnd)
                    .padding(start = 8.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                BasicText(
                    "跳至终场",
                    style = TextStyle(color = colors.accentText, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    maxLines = 1,
                )
            }
        }

        val activeJump = WinProbMath.activeReplayJumpLabel(pt.minute)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WinProbMath.REPLAY_JUMP_TARGETS.forEachIndexed { idx, (label, minute) ->
                val isActive = label == activeJump
                Box(
                    modifier = Modifier
                        .weight(if (idx == 3) 1.7f else 1f)
                        .height(36.dp)
                        .pressScaleFeedback(targetScale = 0.96f, enabled = !motionReduced)
                        .then(
                            if (isActive) Modifier.solidGlassButton(RoundedCornerShape(14.dp))
                            else Modifier.solidGlassButton(RoundedCornerShape(14.dp), fillColor = colors.innerFill),
                        )
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,role = Role.Button, onClick = { onSeekMinute(minute) })
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = label,
                        style = TextStyle(
                            color = if (isActive) colors.accentText else colors.text2,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 16.sp,
                            letterSpacing = 0.sp,
                            lineHeightStyle = LiquidLineHeightStyle,
                        ),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }

        if (match.status != MatchStatus.NOT_STARTED && turningPoints.isNotEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(0.5.dp).background(colors.hairline))
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText("转折点", style = TextStyle(color = colors.text2, fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                BasicText("点击胶囊回放该时刻", style = TextStyle(color = colors.text3, fontSize = 11.sp, fontWeight = FontWeight.Normal, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                turningPoints.forEach { tp ->
                    val selectedTp = index == tp.targetIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .pressScaleFeedback(0.94f, !motionReduced)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = { onSelectIndex(tp.targetIndex) }),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(32.dp)
                                .then(
                                    if (selectedTp) Modifier.solidGlassButton(RoundedCornerShape(16.dp))
                                    else Modifier.solidGlassButton(RoundedCornerShape(16.dp), fillColor = colors.innerFill),
                                )
                                .padding(horizontal = 3.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText(
                                text = tp.label,
                                style = TextStyle(
                                    color = if (selectedTp) colors.accentText else colors.text1,
                                    fontSize = 12.sp,
                                    fontWeight = if (selectedTp) FontWeight.SemiBold else FontWeight.Medium,
                                    lineHeight = 16.sp,
                                    letterSpacing = 0.sp,
                                    lineHeightStyle = LiquidLineHeightStyle,
                                ),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .background(colors.innerFill, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            BasicText(
                "${match.away.name} ${pt.awayScore} - ${pt.homeScore} ${match.home.name} · 主胜 ${f1(pt.homePct)}%",
                style = TextStyle(color = colors.accentText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum", lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            )
            Spacer(Modifier.height(3.dp))
            BasicText(
                "对应比赛时钟 ${WinProbMath.formatClockDisplay(pt.clock)}",
                style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                maxLines = 1,
            )
        }

        BasicText(
            text = "拖动滑块或在曲线上左右滑动，可回看当时的比分与胜率。模型概率仅供参考。",
            style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}

@Composable
private fun WinProbCurveCanvas(
    points: List<WinProbPoint>,
    index: Int,
    accent: Color,
    awayBlue: Color,
    textColor: Color,
    labelColor: Color,
    onSeekFraction: (Float) -> Unit,
    turningIndices: List<Int> = emptyList(),
) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val labelPaint = remember(labelColor.toArgb()) {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = labelColor.toArgb()
            textSize = with(density) { 9.sp.toPx() }
        }
    }
    labelPaint.color = labelColor.toArgb()

    val seekCb by rememberUpdatedState(onSeekFraction)
    val turnPaints = remember(accent, density) {
        listOf(
            android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE; style = android.graphics.Paint.Style.FILL },
            android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = accent.toArgb(); style = android.graphics.Paint.Style.STROKE; strokeWidth = with(density) { 2.dp.toPx() } },
            android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = accent.toArgb(); style = android.graphics.Paint.Style.FILL },
            android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE; style = android.graphics.Paint.Style.STROKE; strokeWidth = with(density) { 2.dp.toPx() } },
        )
    }
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .pointerInput(points) {
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downPos = down.position
                    var mode = 0
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        val isUp = change.changedToUpIgnoreConsumed() || (event.type == PointerEventType.Release && !change.pressed)
                        if (!change.pressed && !isUp) break
                        val dx = change.position.x - downPos.x
                        val dy = change.position.y - downPos.y
                        if (isUp) {
                            if (mode == 0 && !change.isConsumed && size.width > 0) {
                                seekCb((change.position.x / size.width).coerceIn(0f, 1f))
                            }
                            break
                        }
                        if (mode == 0 && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                            mode = if (abs(dx) > abs(dy)) 1 else -1
                        }
                        if (mode == -1) break
                        if (mode == 1) {
                            change.consume()
                            if (size.width > 0) seekCb((change.position.x / size.width).coerceIn(0f, 1f))
                        }
                    }
                }
            },
    ) {
        val padL = 30.dp.toPx()
        val padR = 12.dp.toPx()
        val padT = 12.dp.toPx()
        val padB = 24.dp.toPx()
        val pw = (size.width - padL - padR).coerceAtLeast(1f)
        val ph = (size.height - padT - padB).coerceAtLeast(1f)

        val maxMinute = maxOf(48.0, points.lastOrNull()?.minute ?: 48.0)
        fun xOf(m: Double) = (padL + (m.coerceIn(0.0, maxMinute) / maxMinute) * pw).toFloat()
        fun yOf(hp: Double) = (padT + (1f - (hp.coerceIn(0.0, 100.0) / 100.0)) * ph).toFloat()

        val gridColor = Color(110, 120, 145, 255).copy(alpha = 0.14f)
        for (v in listOf(0, 25, 50, 75, 100)) {
            val y = yOf(v.toDouble())
            if (v == 50) {
                val seg = pw / 28f
                for (s in 0 until 28 step 2) {
                    drawLine(
                        color = Color(110, 120, 145).copy(alpha = 0.45f),
                        start = Offset(padL + seg * s, y),
                        end = Offset(padL + seg * (s + 1), y),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
            } else {
                drawLine(color = gridColor, start = Offset(padL, y), end = Offset(padL + pw, y), strokeWidth = 1.dp.toPx())
            }
        }

        for (m in if (maxMinute > 48.05) listOf(12.0, 24.0, 36.0, 48.0) else listOf(12.0, 24.0, 36.0)) {
            val x = xOf(m)
            val seg = ph / 24f
            for (s in 0 until 24 step 2) {
                drawLine(
                    color = Color(110, 120, 145).copy(alpha = 0.18f),
                    start = Offset(x, padT + seg * s),
                    end = Offset(x, padT + seg * (s + 1)),
                    strokeWidth = 1.dp.toPx(),
                )
            }
        }

        val linePath = Path()
        val areaPath = Path()
        points.forEachIndexed { i, p ->
            val x = xOf(p.minute)
            val y = yOf(p.homePct)
            if (i == 0) {
                linePath.moveTo(x, y)
                areaPath.moveTo(x, padT + ph)
                areaPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                areaPath.lineTo(x, y)
            }
        }
        if (points.isNotEmpty()) {
            val last = points.last()
            areaPath.lineTo(xOf(last.minute), padT + ph)
            areaPath.close()
            drawPath(
                path = areaPath,
                brush = Brush.verticalGradient(
                    colors = listOf(accent.copy(alpha = 0.24f), accent.copy(alpha = 0.01f)),
                    startY = padT,
                    endY = padT + ph,
                ),
            )
            drawPath(
                path = linePath,
                color = accent,
                style = Stroke(width = 2.4.dp.toPx()),
            )
        }

        val cur = points.getOrNull(index.coerceIn(0, (points.size - 1).coerceAtLeast(0)))
        if (cur != null) {
            val cx = xOf(cur.minute)
            drawLine(
                color = textColor.copy(alpha = 0.5f),
                start = Offset(cx, padT),
                end = Offset(cx, padT + ph),
                strokeWidth = 1.2.dp.toPx(),
            )
            drawCircle(color = accent, radius = 4.5.dp.toPx(), center = Offset(cx, yOf(cur.homePct)))
            drawCircle(color = Color.White, radius = 4.5.dp.toPx(), center = Offset(cx, yOf(cur.homePct)), style = Stroke(1.8.dp.toPx()))
            drawCircle(color = awayBlue, radius = 4.dp.toPx(), center = Offset(cx, yOf(100.0 - cur.homePct)))
        }

        if (turningIndices.isNotEmpty()) {
            val ncTurn = drawContext.canvas.nativeCanvas
            for (ti in turningIndices.distinct()) {
                val tp = points.getOrNull(ti) ?: continue
                val tx = xOf(tp.minute)
                val ty = yOf(tp.homePct)
                if (ti == index) {
                    ncTurn.drawCircle(tx, ty, 6.dp.toPx(), turnPaints[2])
                    ncTurn.drawCircle(tx, ty, 6.dp.toPx(), turnPaints[3])
                } else {
                    ncTurn.drawCircle(tx, ty, 4.dp.toPx(), turnPaints[0])
                    ncTurn.drawCircle(tx, ty, 4.dp.toPx(), turnPaints[1])
                }
            }
        }

        val nc = drawContext.canvas.nativeCanvas
        labelPaint.textAlign = android.graphics.Paint.Align.RIGHT
        nc.drawText("100", padL - 4.dp.toPx(), yOf(100.0) + 3.dp.toPx(), labelPaint)
        nc.drawText("50", padL - 4.dp.toPx(), yOf(50.0) + 3.dp.toPx(), labelPaint)
        nc.drawText("0", padL - 4.dp.toPx(), yOf(0.0) + 3.dp.toPx(), labelPaint)


        if (maxMinute > 48.05) {
            labelPaint.textAlign = android.graphics.Paint.Align.LEFT
            nc.drawText("0分", padL + 4.dp.toPx(), size.height - 4.dp.toPx(), labelPaint)
            labelPaint.textAlign = android.graphics.Paint.Align.CENTER
            for (m in listOf(12, 24, 36)) {
                nc.drawText("${m}分", xOf(m.toDouble()), size.height - 4.dp.toPx(), labelPaint)
            }
            labelPaint.textAlign = android.graphics.Paint.Align.RIGHT
            nc.drawText("加时", padL + pw - 4.dp.toPx(), size.height - 4.dp.toPx(), labelPaint)
        } else {
            for (m in listOf(0, 12, 24, 36, 48)) {
                val alignX = when (m) {
                    0 -> padL + 4.dp.toPx()
                    48 -> padL + pw - 4.dp.toPx()
                    else -> xOf(m.toDouble())
                }
                labelPaint.textAlign = when (m) {
                    0 -> android.graphics.Paint.Align.LEFT
                    48 -> android.graphics.Paint.Align.RIGHT
                    else -> android.graphics.Paint.Align.CENTER
                }
                nc.drawText("${m}分", alignX, size.height - 4.dp.toPx(), labelPaint)
            }
        }
    }
}

@Composable
private fun PregameProbCard(match: MatchItem, pregame: PregameProb?) {
    val colors = LiquidTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(26.dp)
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            BasicText("赛前模型预测胜率", style = TextStyle(color = colors.text1, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
            BasicText(if (match.status == MatchStatus.NOT_STARTED) "未开赛" else "赛前模型", style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
        }
        if (pregame == null) {
            BasicText(
                "正在加载赛前模型预测…",
                style = TextStyle(color = colors.text2, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                modifier = Modifier.padding(vertical = 12.dp),
            )
            return@Column
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                BasicText(formatProbPct(pregame.homePct) + "%", style = TextStyle(color = colors.accentText, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum", lineHeight = 36.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                Spacer(Modifier.height(3.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Dot(colors.accent)
                    BasicText("${match.home.name}（主）", style = TextStyle(color = colors.text2, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                BasicText(formatProbPct(pregame.awayPct) + "%", style = TextStyle(color = colors.awayBlue, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum", lineHeight = 36.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                Spacer(Modifier.height(3.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicText("${match.away.name}（客）", style = TextStyle(color = colors.text2, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                    Dot(colors.awayBlue)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        TwoWayWinBar(pregame.homePct.toFloat(), heightDp = 8.dp)
    }
}

@Composable
private fun QuarterTable(
    homeName: String,
    awayName: String,
    homeCells: List<String>,
    awayCells: List<String>,
    homeTotal: String,
    awayTotal: String,
) {
    val colors = LiquidTheme.colors
    val count = maxOf(homeCells.size, awayCells.size).coerceAtLeast(4)
    val hVals = homeCells.take(count) + List((count - homeCells.size).coerceAtLeast(0)) { "—" }
    val aVals = awayCells.take(count) + List((count - awayCells.size).coerceAtLeast(0)) { "—" }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp)
            .background(colors.innerFill, RoundedCornerShape(14.dp))
            .padding(horizontal = 4.dp, vertical = 8.dp),
    ) {
        QuarterTableRow("球队", (1..count).map { i -> when (i) { in 1..4 -> "${i}节"; 5 -> "加时"; else -> "加时${i - 4}" } }, "总分", header = true)
        Spacer(Modifier.height(4.dp))
        QuarterTableRow(homeName, hVals, homeTotal, header = false)
        Spacer(Modifier.height(4.dp))
        QuarterTableRow(awayName, aVals, awayTotal, header = false)
    }
}

@Composable
private fun QuarterTableRow(label: String, values: List<String>, total: String, header: Boolean) {
    val colors = LiquidTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            label,
            modifier = Modifier.weight(1.5f),
            style = TextStyle(
                color = if (header) colors.text3 else colors.text1,
                fontSize = if (header) 11.sp else 12.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
                fontWeight = if (header) FontWeight.Normal else FontWeight.SemiBold,
                letterSpacing = 0.sp,
                lineHeightStyle = LiquidLineHeightStyle,
            ),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        values.forEach { v ->
            BasicText(
                v,
                modifier = Modifier.weight(1f),
                style = TextStyle(
                    color = if (header) colors.text3 else colors.text2,
                    fontSize = if (header) 11.sp else 12.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center,
                    fontFeatureSettings = "tnum",
                    letterSpacing = 0.sp,
                    lineHeightStyle = LiquidLineHeightStyle,
                ),
                maxLines = 1,
            )
        }
        BasicText(
            total,
            modifier = Modifier.weight(1.15f),
            style = TextStyle(
                color = if (header) colors.text3 else colors.text1,
                fontSize = if (header) 11.sp else 12.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
                letterSpacing = 0.sp,
                lineHeightStyle = LiquidLineHeightStyle,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun HupuLivePlayRow(p: HupuLivePlay) {
    val colors = LiquidTheme.colors
    if (p.note) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.innerFill, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                p.text,
                style = TextStyle(color = colors.text2, fontSize = 13.sp, fontWeight = if (p.important) FontWeight.SemiBold else FontWeight.Normal, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        return
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(20.dp)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            modifier = Modifier.width(46.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BasicText(
                p.clock.ifBlank { "—" },
                style = TextStyle(color = colors.accentText, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum", lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                maxLines = 1,
            )
            if (p.team.isNotBlank()) {
                BasicText(
                    p.team,
                    style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                p.text,
                style = TextStyle(
                    color = colors.text1,
                    fontSize = 14.sp,
                    fontWeight = if (p.important) FontWeight.SemiBold else FontWeight.Normal,
                    lineHeight = 20.sp,
                    letterSpacing = 0.sp,
                    lineHeightStyle = LiquidLineHeightStyle,
                ),
            )
            if (p.score.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                BasicText(
                    "比分 ${p.score}",
                    style = TextStyle(color = colors.text3, fontSize = 12.sp, fontFeatureSettings = "tnum", lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                )
            }
        }
    }
}

@Composable
private fun MatchScoreDataCard(match: MatchItem) {
    val colors = LiquidTheme.colors
    val hs = match.home.score
    val as_ = match.away.score
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(26.dp)
            .padding(16.dp),
    ) {
        BasicText(
            "比分与赛果数据",
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            style = TextStyle(color = colors.text1, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
        )

        if (hs != null && as_ != null) {
            val total = (hs + as_).coerceAtLeast(1)
            val homeShare = hs * 100.0 / total
            val awayShare = 100.0 - homeShare
            val resultText = when {
                match.status == MatchStatus.FINISHED -> when {
                    hs > as_ -> "${match.home.name} 获胜，净胜 ${hs - as_} 分"
                    as_ > hs -> "${match.away.name} 获胜，净胜 ${as_ - hs} 分"
                    else -> "双方战平"
                }
                match.status == MatchStatus.LIVE -> "比赛进行中 · ${match.liveStageText ?: match.statusDesc.ifBlank { "直播中" }}"
                else -> "当前比分 ${hs} : ${as_}"
            }
            BasicText(
                resultText,
                style = TextStyle(color = colors.text1, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            )
            TwoWayWinBar(homeShare.toFloat(), heightDp = 8.dp)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                BasicText(
                    "${match.home.name} 得分占比 ${formatProbPct(homeShare)}%",
                    style = TextStyle(color = colors.accentText, fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                BasicText(
                    "${match.away.name} ${formatProbPct(awayShare)}%",
                    style = TextStyle(color = colors.awayBlue, fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(6.dp))
            BasicText(
                "注：条形表示两队全场得分占总得分的比例，仅反映比分构成。",
                style = TextStyle(color = colors.text3, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            )
            Spacer(Modifier.height(10.dp))
        } else {
            BasicText(
                "开赛时间（北京时间）：${formatFullDateTime(match.startTimeMs)}，当前${match.statusDesc.ifBlank { "未开始" }}。",
                style = TextStyle(color = colors.text2, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            )
        }

        val rows = listOf(
            "全场比分" to (if (hs != null && as_ != null) "$hs : $as_" else "—"),
            "分差" to (if (hs != null && as_ != null) "${abs(hs - as_)} 分" else "—"),
            "赛事名称" to match.leagueIntro.ifBlank { match.leagueName },
            "当前状态" to (match.liveStageText ?: match.statusDesc.ifBlank { "未开始" }),
            "开赛时间（北京时间）" to formatFullDateTime(match.startTimeMs),
        )
        rows.forEachIndexed { idx, (k, v) ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(k, style = TextStyle(color = colors.text3, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), modifier = Modifier.weight(1.2f), maxLines = 1, softWrap = false)
                Spacer(Modifier.width(12.dp))
                BasicText(v, style = TextStyle(color = colors.text1, fontSize = 14.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.End, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), modifier = Modifier.weight(1.2f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (idx < rows.lastIndex) Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
        }
    }
}

@Composable
private fun MatchInfoCard(match: MatchItem) {
    val colors = LiquidTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(26.dp)
            .padding(16.dp),
    ) {
        BasicText("场次信息", style = TextStyle(color = colors.text1, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
        Spacer(Modifier.height(8.dp))
        val rows = listOf(
            "赛事阶段" to match.leagueIntro.ifBlank { match.leagueName },
            "开赛时间（北京时间）" to formatFullDateTime(match.startTimeMs),
            "当前状态" to (match.liveStageText ?: match.statusDesc),
            "比分数据" to (if (match.home.score != null && match.away.score != null) "${match.home.score} : ${match.away.score}" else "—"),
            "主队 / 客队" to "${match.home.name} / ${match.away.name}",
        )
        rows.forEachIndexed { idx, (k, v) ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                BasicText(k, style = TextStyle(color = colors.text3, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), modifier = Modifier.weight(1.2f), maxLines = 1, softWrap = false)
                Spacer(Modifier.width(12.dp))
                BasicText(v, style = TextStyle(color = colors.text1, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), modifier = Modifier.weight(1.2f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (idx < rows.lastIndex) Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
        }
    }
}

@Composable
private fun MatchTeamShotsCard(
    homeName: String,
    awayName: String,
    homeLogoUrl: String?,
    awayLogoUrl: String?,
    homeShots: List<ShotPoint>,
    awayShots: List<ShotPoint>,
) {
    val colors = LiquidTheme.colors
    val brandPair = remember(homeName, awayName, colors.isDark) {
        TeamBrandColors.comparisonColors(homeName, awayName, colors.isDark)
    }
    val homeColor = Color(brandPair.first.removePrefix("#").toLong(16) or 0xFF000000L)
    val awayColor = Color(brandPair.second.removePrefix("#").toLong(16) or 0xFF000000L)

    Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(16.dp)) {
        InsightCardHeader("本场投篮分布", subtitle = "主队在上 · 客队在下")
        TeamShotBlock(
            name = homeName,
            sideTag = "（主）",
            logoUrl = homeLogoUrl,
            shots = homeShots,
            teamColor = homeColor,
        )
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
        Spacer(Modifier.height(12.dp))
        TeamShotBlock(
            name = awayName,
            sideTag = "（客）",
            logoUrl = awayLogoUrl,
            shots = awayShots,
            teamColor = awayColor,
        )
        Box(modifier = Modifier.fillMaxWidth().padding(top = 12.dp), contentAlignment = Alignment.Center) {
            BasicText(
                text = "实心为命中 · 空心为未命中；篮下为距篮筐 5ft 内两分，不含罚球",
                style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun TeamShotBlock(
    name: String,
    sideTag: String,
    logoUrl: String?,
    shots: List<ShotPoint>,
    teamColor: Color,
) {
    val colors = LiquidTheme.colors
    val slices = remember(shots) { ShotChartMath.matchShotSlices(shots) }
    val threeLine = remember { ShotChartMath.threePointLinePath() }
    val ftOuter = remember { ShotChartMath.arcPoints(25.0, 14.0, 6.0, 0.0, 180.0) }
    val rimCircle = remember { ShotChartMath.circlePoints(25.0, 0.0, 0.85) }
    val paintRect = remember { listOf(17f to -4.5f, 17f to 14f, 33f to 14f, 33f to -4.5f) }
    val boardLine = remember { listOf(22f to -1.6f, 28f to -1.6f) }
    val courtLineColor = colors.text3.copy(alpha = 0.28f)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                MatchTeamBadge(logoUrl = logoUrl, teamName = name, size = 22.dp)
                Spacer(Modifier.width(8.dp))
                BasicText(
                    text = name,
                    style = TextStyle(color = colors.text1, fontSize = 15.sp, fontWeight = FontWeight.Bold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                BasicText(
                    text = sideTag,
                    style = TextStyle(color = colors.text2, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            BasicText(
                text = "全场命中 ${ShotChartMath.formatShotSlice(slices.first)}",
                style = TextStyle(color = colors.text2, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                maxLines = 1,
                softWrap = false,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(264.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.innerFill),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pxPerFt = minOf(size.width / 52.64f, size.height / 42f)
                val ox = (size.width - 50f * pxPerFt) / 2f
                val oy = (size.height - 41f * pxPerFt) / 2f
                fun sx(x: Float): Float = ox + x * pxPerFt
                fun sy(y: Float): Float = oy + (y + 5.5f) * pxPerFt

                val linePath = Path()
                fun drawPoly(pts: List<Pair<Float, Float>>, widthPx: Float, close: Boolean) {
                    linePath.reset()
                    if (pts.isEmpty()) return
                    linePath.moveTo(sx(pts[0].first), sy(pts[0].second))
                    for (i in 1 until pts.size) {
                        linePath.lineTo(sx(pts[i].first), sy(pts[i].second))
                    }
                    if (close) linePath.close()
                    drawPath(linePath, color = courtLineColor, style = Stroke(width = widthPx, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }

                drawPoly(paintRect, 1.2.dp.toPx(), close = true)
                drawPoly(threeLine, 1.6.dp.toPx(), close = false)
                drawPoly(ftOuter, 1.2.dp.toPx(), close = false)
                drawPoly(rimCircle, 1.2.dp.toPx(), close = true)
                drawPoly(boardLine, 1.2.dp.toPx(), close = false)

                val rDot = 3.5.dp.toPx()
                for (p in shots) {
                    if (!p.made) {
                        drawCircle(
                            color = teamColor.copy(alpha = 0.42f),
                            radius = rDot,
                            center = Offset(sx(p.x), sy(p.y)),
                            style = Stroke(width = 1.2.dp.toPx()),
                        )
                    }
                }
                for (p in shots) {
                    if (p.made) {
                        drawCircle(
                            color = teamColor.copy(alpha = 0.9f),
                            radius = rDot,
                            center = Offset(sx(p.x), sy(p.y)),
                        )
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
            listOf(
                ShotChartMath.formatShotSlice(slices.first) to "投篮",
                ShotChartMath.formatShotSlice(slices.second) to "三分",
                ShotChartMath.formatShotSlice(slices.third) to "篮下（5ft 内）",
            ).forEach { (valueText, label) ->
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    BasicText(
                        text = valueText,
                        style = TextStyle(
                            color = teamColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 20.sp,
                            letterSpacing = 0.sp,
                            lineHeightStyle = LiquidLineHeightStyle,
                            fontFeatureSettings = "tnum",
                        ),
                        maxLines = 1,
                        softWrap = false,
                    )
                    Spacer(Modifier.height(2.dp))
                    BasicText(
                        text = label,
                        style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun InsightCardHeader(title: String, subtitle: String? = null) {
    val colors = LiquidTheme.colors
    Column(
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
    ) {
        BasicText(
            title,
            style = TextStyle(color = colors.text1, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            BasicText(
                subtitle,
                style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val WinGreen = Color(0xFF2E9E5B)

@Composable
private fun CardHairline(modifier: Modifier = Modifier) {
    val colors = LiquidTheme.colors
    Box(modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
}

@Composable
private fun PlayerAvatar(
    url: String?,
    fallbackName: String,
    sizeDp: Dp,
    onClick: (() -> Unit)? = null,
    athleteId: String? = null,
) {
    val colors = LiquidTheme.colors
    Box(
        modifier = Modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(colors.innerFill)
            .then(if (onClick != null) Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,role = Role.Button, onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        PlayerHeadshotImage(
            athleteId = athleteId,
            url = url,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

private data class LeaderSlotView(
    val athleteId: String,
    val nameText: String,
    val jersey: String,
    val headshotUrl: String?,
    val valueText: String,
    val subStatsText: String,
    val statusTag: String?,
)

private data class LeaderRowView(
    val label: String,
    val home: LeaderSlotView?,
    val away: LeaderSlotView?,
)

private fun injuryStatusFor(athleteId: String, injuries: List<TeamInjuries>): String? {
    if (athleteId.isBlank()) return null
    return injuries.asSequence()
        .flatMap { it.items.asSequence() }
        .firstOrNull { it.athleteId == athleteId }?.statusCn?.takeIf { s -> s.isNotBlank() && s != "大概率出战" }
}

@Composable
private fun LeaderSlotNameColumn(
    slot: LeaderSlotView?,
    alignEnd: Boolean,
    onOpenPlayer: (String) -> Unit,
) {
    val colors = LiquidTheme.colors
    if (slot == null) {
        BasicText("—", style = TextStyle(color = colors.text3, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
        return
    }
    val fullLine = slot.nameText + if (slot.jersey.isNotBlank()) " #${slot.jersey}" else ""
    Row(
        modifier = Modifier.fillMaxWidth().then(
            if (slot.athleteId.isNotBlank()) Modifier.clip(RoundedCornerShape(8.dp)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,role = Role.Button) { onOpenPlayer(slot.athleteId) } else Modifier
        ),
        horizontalArrangement = if (alignEnd) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            fullLine,
            style = TextStyle(color = colors.text1, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            modifier = Modifier.weight(1f, fill = false),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        val tag = slot.statusTag
        if (!tag.isNullOrBlank()) {
            val tagColor = when {
                tag == "缺阵" -> colors.accentText
                tag.contains("成疑") || tag.contains("大概率缺阵") -> colors.gold
                else -> colors.text2
            }
            Spacer(Modifier.width(4.dp))
            BasicText(
                tag.take(2),
                style = TextStyle(color = tagColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, lineHeight = 15.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun LeadersCompareShell(
    title: String,
    centerHeader: String,
    homeName: String,
    awayName: String,
    homeLogo: String?,
    awayLogo: String?,
    rows: List<LeaderRowView>,
    onOpenPlayer: (String) -> Unit,
) {
    val colors = LiquidTheme.colors
    Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(16.dp)) {
        InsightCardHeader(title)
        CardHairline()
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                MatchTeamBadge(logoUrl = homeLogo, teamName = homeName, size = 28.dp)
                Spacer(Modifier.width(8.dp))
                BasicText(
                    homeName,
                    style = TextStyle(color = colors.text1, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicText(
                centerHeader,
                modifier = Modifier.weight(0.9f),
                style = TextStyle(color = colors.text2, fontSize = 13.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                maxLines = 1,
            )
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    awayName,
                    style = TextStyle(color = colors.text1, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(8.dp))
                MatchTeamBadge(logoUrl = awayLogo, teamName = awayName, size = 28.dp)
            }
        }
        CardHairline()
        rows.forEachIndexed { idx, row ->
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        PlayerAvatar(
                            url = row.home?.headshotUrl,
                            fallbackName = row.home?.nameText.orEmpty(),
                            sizeDp = 44.dp,
                            onClick = if (row.home?.athleteId?.isNotBlank() == true) ({ onOpenPlayer(row.home!!.athleteId) }) else null,
                            athleteId = row.home?.athleteId,
                        )
                        if (row.home != null) {
                            Spacer(Modifier.width(10.dp))
                            BasicText(
                                row.home.valueText.ifBlank { "—" },
                                style = TextStyle(color = colors.text1, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum", lineHeight = 30.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                maxLines = 1,
                            )
                        }
                    }
                    BasicText(
                        row.label,
                        modifier = Modifier.weight(0.9f),
                        style = TextStyle(color = colors.text1, fontSize = 14.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                    )
                    Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                        if (row.away != null) {
                            BasicText(
                                row.away.valueText.ifBlank { "—" },
                                style = TextStyle(color = colors.text1, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum", lineHeight = 30.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                maxLines = 1,
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        PlayerAvatar(
                            url = row.away?.headshotUrl,
                            fallbackName = row.away?.nameText.orEmpty(),
                            sizeDp = 44.dp,
                            onClick = if (row.away?.athleteId?.isNotBlank() == true) ({ onOpenPlayer(row.away!!.athleteId) }) else null,
                            athleteId = row.away?.athleteId,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(1f)) {
                        LeaderSlotNameColumn(row.home, alignEnd = false, onOpenPlayer = onOpenPlayer)
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        LeaderSlotNameColumn(row.away, alignEnd = true, onOpenPlayer = onOpenPlayer)
                    }
                }
                val hSub = row.home?.subStatsText.orEmpty()
                val aSub = row.away?.subStatsText.orEmpty()
                if (hSub.isNotBlank() || aSub.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        BasicText(
                            hSub,
                            modifier = Modifier.weight(1f),
                            style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(12.dp))
                        BasicText(
                            aSub,
                            modifier = Modifier.weight(1f),
                            style = TextStyle(color = colors.text3, fontSize = 11.sp, textAlign = TextAlign.End, lineHeight = 15.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (idx < rows.lastIndex) CardHairline()
        }
    }
}

@Composable
private fun SeasonLeadersCompareCard(
    homeLeaders: TeamSeasonLeaders?,
    awayLeaders: TeamSeasonLeaders?,
    homeName: String,
    awayName: String,
    homeLogo: String?,
    awayLogo: String?,
    injuries: List<TeamInjuries>,
    onOpenPlayer: (String) -> Unit,
) {
    fun slot(it: SeasonLeaderItem?): LeaderSlotView? {
        if (it == null) return null
        val raw = it.nameCn.ifBlank { it.nameEn }
        return LeaderSlotView(
            athleteId = it.athleteId,
            nameText = EspnMatchMapping.playerDisplayName(raw, maxLen = 10),
            jersey = it.jersey,
            headshotUrl = it.headshotUrl,
            valueText = it.valueText,
            subStatsText = it.subStatsText,
            statusTag = injuryStatusFor(it.athleteId, injuries),
        )
    }
    val rows = listOfNotNull(
        Triple("得分", slot(homeLeaders?.points), slot(awayLeaders?.points)).let { t -> if (t.second != null || t.third != null) LeaderRowView(t.first, t.second, t.third) else null },
        Triple("篮板", slot(homeLeaders?.rebounds), slot(awayLeaders?.rebounds)).let { t -> if (t.second != null || t.third != null) LeaderRowView(t.first, t.second, t.third) else null },
        Triple("助攻", slot(homeLeaders?.assists), slot(awayLeaders?.assists)).let { t -> if (t.second != null || t.third != null) LeaderRowView(t.first, t.second, t.third) else null },
    )
    if (rows.isEmpty()) return
    LeadersCompareShell(
        title = "赛季数据王",
        centerHeader = "场均数据",
        homeName = homeName,
        awayName = awayName,
        homeLogo = homeLogo,
        awayLogo = awayLogo,
        rows = rows,
        onOpenPlayer = onOpenPlayer,
    )
}

@Composable
private fun TeamLeadersInsightCard(
    homeLeaders: TeamLeaders?,
    awayLeaders: TeamLeaders?,
    homeName: String,
    awayName: String,
    homeLogo: String?,
    awayLogo: String?,
    injuries: List<TeamInjuries>,
    onOpenPlayer: (String) -> Unit,
) {
    fun slot(it: GameLeaderItem?): LeaderSlotView? {
        if (it == null) return null
        val raw = it.nameCn.ifBlank { it.nameEn }
        return LeaderSlotView(
            athleteId = it.athleteId,
            nameText = EspnMatchMapping.playerDisplayName(raw, maxLen = 10),
            jersey = it.jersey,
            headshotUrl = it.headshotUrl,
            valueText = it.valueText,
            subStatsText = it.subStatsText,
            statusTag = injuryStatusFor(it.athleteId, injuries),
        )
    }
    val rows = listOfNotNull(
        Triple("得分", slot(homeLeaders?.points), slot(awayLeaders?.points)).let { t -> if (t.second != null || t.third != null) LeaderRowView(t.first, t.second, t.third) else null },
        Triple("篮板", slot(homeLeaders?.rebounds), slot(awayLeaders?.rebounds)).let { t -> if (t.second != null || t.third != null) LeaderRowView(t.first, t.second, t.third) else null },
        Triple("助攻", slot(homeLeaders?.assists), slot(awayLeaders?.assists)).let { t -> if (t.second != null || t.third != null) LeaderRowView(t.first, t.second, t.third) else null },
    )
    if (rows.isEmpty()) return
    LeadersCompareShell(
        title = "场次数据王",
        centerHeader = "",
        homeName = homeName,
        awayName = awayName,
        homeLogo = homeLogo,
        awayLogo = awayLogo,
        rows = rows,
        onOpenPlayer = onOpenPlayer,
    )
}

@Composable
private fun HatchSwatch(widthDp: Dp = 14.dp, heightDp: Dp = 14.dp, color: Color? = null) {
    val colors = LiquidTheme.colors
    val stripeColor = color ?: colors.text2
    Canvas(
        modifier = Modifier
            .size(widthDp, heightDp)
            .clip(RoundedCornerShape(3.dp)),
    ) {
        drawRect(colors.innerFill)
        val step = 4.dp.toPx()
        var x = -size.height
        while (x < size.width + size.height) {
            drawLine(stripeColor, Offset(x, size.height), Offset(x + size.height, 0f), strokeWidth = 1.8.dp.toPx())
            x += step
        }
    }
}

@Composable
private fun SeasonTeamStatsCompareCard(
    homeStats: TeamSeasonProfileStats?,
    awayStats: TeamSeasonProfileStats?,
    homeName: String,
    awayName: String,
    homeLogo: String?,
    awayLogo: String?,
    motionReduced: Boolean = false,
    homeColor: Color? = null,
    awayColor: Color? = null,
) {
    val colors = LiquidTheme.colors
    data class Metric(val label: String, val lv: Double?, val rv: Double?, val pct: Boolean)
    val metrics = listOf(
        Metric("得分", homeStats?.avgPoints, awayStats?.avgPoints, false),
        Metric("失分", homeStats?.avgPointsAgainst, awayStats?.avgPointsAgainst, false),
        Metric("投篮命中率", homeStats?.fieldGoalPct, awayStats?.fieldGoalPct, true),
        Metric("篮板", homeStats?.avgRebounds, awayStats?.avgRebounds, false),
        Metric("助攻", homeStats?.avgAssists, awayStats?.avgAssists, false),
        Metric("盖帽", homeStats?.avgBlocks, awayStats?.avgBlocks, false),
        Metric("抢断", homeStats?.avgSteals, awayStats?.avgSteals, false),
    ).filter { it.lv != null || it.rv != null }
    if (metrics.isEmpty()) return

    Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(16.dp)) {
        InsightCardHeader("球队对比", subtitle = "赛季场均数据")
        CardHairline()
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MatchTeamBadge(logoUrl = homeLogo, teamName = homeName, size = 26.dp)
                Spacer(Modifier.width(8.dp))
                HatchSwatch(14.dp, 14.dp, color = homeColor)
                Spacer(Modifier.width(6.dp))
                BasicText(homeName, style = TextStyle(color = colors.text2, fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(awayName, style = TextStyle(color = colors.text2, fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1)
                Spacer(Modifier.width(6.dp))
                Box(Modifier.size(14.dp).background(awayColor ?: colors.accent, RoundedCornerShape(3.dp)))
                Spacer(Modifier.width(8.dp))
                MatchTeamBadge(logoUrl = awayLogo, teamName = awayName, size = 26.dp)
            }
        }
        metrics.forEach { m ->
            val targetL = if (m.pct) EspnMatchMapping.seasonPctHalfFill(m.lv) else EspnMatchMapping.seasonCompareShare(m.lv, m.rv)
            val targetR = if (m.pct) EspnMatchMapping.seasonPctHalfFill(m.rv) else (1f - targetL).coerceIn(0f, 1f)
            val animL by animateFloatAsState(
                targetValue = targetL,
                animationSpec = if (motionReduced) tween(0) else tween(450, easing = FastOutSlowInEasing),
                label = "seasonBarLeft",
            )
            val animR by animateFloatAsState(
                targetValue = targetR,
                animationSpec = if (motionReduced) tween(0) else tween(450, easing = FastOutSlowInEasing),
                label = "seasonBarRight",
            )
            fun valStr(v: Double?): String = when {
                v == null -> "—"
                m.pct -> "${v.roundToInt()}%"
                else -> f1(v)
            }
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    BasicText(
                        valStr(m.lv),
                        modifier = Modifier.weight(1f),
                        style = TextStyle(color = homeColor ?: colors.text1, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum", lineHeight = 24.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                    )
                    BasicText(
                        m.label,
                        modifier = Modifier.weight(1f),
                        style = TextStyle(color = colors.text2, fontSize = 13.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                    )
                    BasicText(
                        valStr(m.rv),
                        modifier = Modifier.weight(1f),
                        style = TextStyle(color = awayColor ?: colors.text1, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.End, fontFeatureSettings = "tnum", lineHeight = 24.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(5.dp))
                val trackColor = colors.innerFillStrong
                val hatchColor = homeColor ?: colors.text2
                val solidColor = awayColor ?: colors.accent
                Canvas(modifier = Modifier.fillMaxWidth().height(8.dp)) {
                    val w = size.width
                    val h = size.height
                    val r = h / 2f
                    val gapPx = 8.dp.toPx()
                    fun roundPath(x0: Float, x1: Float): Path {
                        return Path().apply { addRoundRect(RoundRect(x0, 0f, x1, h, CornerRadius(r, r), CornerRadius(r, r), CornerRadius(r, r), CornerRadius(r, r))) }
                    }
                    fun drawHatchRange(x0: Float, x1: Float) {
                        if (x1 <= x0) return
                        clipRect(x0, 0f, x1, h) {
                            val step = 5.dp.toPx()
                            val sw = 1.5.dp.toPx()
                            var x = x0 - h
                            while (x < x1 + h) {
                                drawLine(hatchColor, Offset(x, h), Offset(x + h, 0f), strokeWidth = sw)
                                x += step
                            }
                        }
                    }
                    if (m.pct) {
                        val halfW = ((w - gapPx).coerceAtLeast(0f)) / 2f
                        val lw = halfW * (if (motionReduced) targetL else animL).coerceIn(0f, 1f)
                        val rw = halfW * (if (motionReduced) targetR else animR).coerceIn(0f, 1f)
                        clipPath(roundPath(0f, halfW)) {
                            drawRect(trackColor, topLeft = Offset.Zero, size = Size(halfW, h))
                            drawHatchRange(0f, lw)
                        }
                        clipPath(roundPath(halfW + gapPx, w)) {
                            drawRect(trackColor, topLeft = Offset(halfW + gapPx, 0f), size = Size(halfW, h))
                            if (rw > 0f) drawRect(solidColor, topLeft = Offset(size.width - rw, 0f), size = Size(rw, h))
                        }
                    } else {
                        val f = (if (motionReduced) targetL else animL).coerceIn(0f, 1f)
                        val segs = EspnMatchMapping.splitBarSegments(w, gapPx, f)
                        val leftEnd = segs.first
                        val rightStart = segs.second
                        if (leftEnd > 0f) {
                            clipPath(roundPath(0f, leftEnd)) {
                                drawHatchRange(0f, leftEnd)
                            }
                        }
                        if (rightStart < w) {
                            clipPath(roundPath(rightStart, w)) {
                                drawRect(solidColor, topLeft = Offset(rightStart, 0f), size = Size((w - rightStart).coerceAtLeast(0f), h))
                            }
                        }
                    }
                }
            }
        }
        BasicText(
            "场均失分越低越好；命中率按 100% 刻度显示，其余按双方数值比例划分",
            style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun LastFiveGamesCard(
    routeKey: String,
    homeGames: List<TeamRecentGame>,
    awayGames: List<TeamRecentGame>,
    homeName: String,
    awayName: String,
    homeLogo: String?,
    awayLogo: String?,
    onOpenFullSchedule: (Int) -> Unit,
) {
    val colors = LiquidTheme.colors
    var selectedSide by rememberSaveable(routeKey) { mutableIntStateOf(0) }
    val side = selectedSide.coerceIn(0, 1)
    val games = if (side == 0) homeGames else awayGames
    Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(16.dp)) {
        InsightCardHeader("过去 5 场对比")
        CardHairline()
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0 to (homeName to homeLogo), 1 to (awayName to awayLogo)).forEach { (idx, pair) ->
                val isSel = side == idx
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .then(
                            if (isSel) Modifier.solidGlassButton(RoundedCornerShape(percent = 50))
                            else Modifier.solidGlassButton(RoundedCornerShape(percent = 50), fillColor = colors.innerFill)
                        )
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,role = Role.Tab) { selectedSide = idx }
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MatchTeamBadge(logoUrl = pair.second, teamName = pair.first, size = 20.dp)
                    Spacer(Modifier.width(6.dp))
                    BasicText(
                        pair.first,
                        style = TextStyle(
                            color = if (isSel) colors.accentText else colors.text2,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 18.sp,
                            letterSpacing = 0.sp,
                            lineHeightStyle = LiquidLineHeightStyle,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText("日期", modifier = Modifier.width(62.dp), style = TextStyle(color = colors.text3, fontSize = 11.sp, fontWeight = FontWeight.Medium, lineHeight = 15.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1)
            BasicText("对手", modifier = Modifier.weight(1f), style = TextStyle(color = colors.text3, fontSize = 11.sp, fontWeight = FontWeight.Medium, lineHeight = 15.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1)
            BasicText("结果", modifier = Modifier.width(26.dp), style = TextStyle(color = colors.text3, fontSize = 11.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, lineHeight = 15.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1, softWrap = false)
            BasicText("比分", modifier = Modifier.width(66.dp), style = TextStyle(color = colors.text3, fontSize = 11.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.End, lineHeight = 15.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1)
        }
        CardHairline()
        if (games.isEmpty()) {
            BasicText(
                "该队近 5 场赛程数据暂未获取",
                style = TextStyle(color = colors.text3, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                modifier = Modifier.padding(vertical = 14.dp),
            )
        } else {
            games.take(5).forEachIndexed { idx, g ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (idx % 2 == 1) colors.innerFill.copy(alpha = 0.7f) else Color.Transparent)
                        .height(40.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        formatMonthDayCn(g.dateMs),
                        modifier = Modifier.width(62.dp),
                        style = TextStyle(color = colors.text2, fontSize = 12.sp, fontFeatureSettings = "tnum", lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                        softWrap = false,
                    )
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        BasicText(
                            if (g.isHome) "vs" else "@",
                            modifier = Modifier.width(24.dp),
                            style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                            maxLines = 1,
                        )
                        MatchTeamBadge(logoUrl = g.oppLogoUrl, teamName = g.oppNameCn, size = 20.dp)
                        Spacer(Modifier.width(6.dp))
                        BasicText(
                            g.oppNameCn.ifBlank { g.oppAbbr },
                            style = TextStyle(color = colors.text1, fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicText(
                        g.resultPrefix,
                        modifier = Modifier.width(26.dp),
                        style = TextStyle(color = if (g.isWin) WinGreen else colors.accentText, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                    )
                    BasicText(
                        g.resultScoreText,
                        modifier = Modifier.width(66.dp),
                        style = TextStyle(color = colors.text1, fontSize = 12.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.End, fontFeatureSettings = "tnum", lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .height(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,role = Role.Button) { onOpenFullSchedule(side) }
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                "查看完整赛程",
                style = TextStyle(color = colors.accentText, fontSize = 13.sp, fontWeight = FontWeight.Medium, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SeasonSeriesInsightCard(
    items: List<SeasonSeriesGame>,
    homeTeamId: String,
    awayTeamId: String,
    homeName: String,
    awayName: String,
    homeLogo: String?,
    awayLogo: String?,
    matchStartMs: Long,
) {
    val colors = LiquidTheme.colors
    fun homeTeamWon(g: SeasonSeriesGame): Boolean? = when (homeTeamId) {
        g.homeTeamId -> g.homeScore > g.awayScore
        g.awayTeamId -> g.awayScore > g.homeScore
        else -> null
    }
    val sortedItems = items.sortedBy { it.dateMs }
    val homeWins = sortedItems.count { homeTeamWon(it) == true }
    val awayWins = sortedItems.count { homeTeamWon(it) == false }

    Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(16.dp)) {
        InsightCardHeader("本季交锋")
        CardHairline()
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                MatchTeamBadge(logoUrl = homeLogo, teamName = homeName, size = 40.dp)
                Spacer(Modifier.height(4.dp))
                BasicText(homeName, style = TextStyle(color = colors.text2, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column(modifier = Modifier.weight(1.5f), horizontalAlignment = Alignment.CenterHorizontally) {
                if (sortedItems.isNotEmpty()) {
                    BasicText(
                        when {
                            homeWins > awayWins -> "${homeName}赛季领先"
                            homeWins < awayWins -> "${awayName}赛季领先"
                            else -> "双方战平"
                        },
                        style = TextStyle(color = colors.text3, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    BasicText(
                        "$homeWins-$awayWins",
                        style = TextStyle(color = colors.text1, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum", lineHeight = 38.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                    )
                } else {
                    BasicText(
                        "尚未交手",
                        style = TextStyle(color = colors.text2, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                MatchTeamBadge(logoUrl = awayLogo, teamName = awayName, size = 40.dp)
                Spacer(Modifier.height(4.dp))
                BasicText(awayName, style = TextStyle(color = colors.text2, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        sortedItems.forEachIndexed { idx, g ->
            CardHairline()
            val ourHomeScore = if (g.homeTeamId == homeTeamId) g.homeScore else g.awayScore
            val ourAwayScore = if (g.homeTeamId == homeTeamId) g.awayScore else g.homeScore
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    BasicText(
                        ourHomeScore.toString(),
                        style = TextStyle(color = if (ourHomeScore >= ourAwayScore) colors.text1 else colors.text3, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum", lineHeight = 30.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                    )
                }
                Column(modifier = Modifier.weight(1.5f), horizontalAlignment = Alignment.CenterHorizontally) {
                    BasicText(
                        "第 ${idx + 1} 场 · " + if (g.homeTeamId == homeTeamId) "主场" else "客场",
                        style = TextStyle(color = colors.text2, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                    )
                    BasicText(
                        "已结束",
                        style = TextStyle(color = colors.text1, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 17.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        modifier = Modifier.padding(top = 2.dp),
                        maxLines = 1,
                    )
                    BasicText(
                        formatMonthDayCn(g.dateMs),
                        style = TextStyle(color = colors.text3, fontSize = 11.sp, fontFeatureSettings = "tnum", lineHeight = 15.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        modifier = Modifier.padding(top = 1.dp),
                        maxLines = 1,
                    )
                }
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    BasicText(
                        ourAwayScore.toString(),
                        style = TextStyle(color = if (ourAwayScore >= ourHomeScore) colors.text1 else colors.text3, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum", lineHeight = 30.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                    )
                }
            }
        }
        if (sortedItems.isEmpty()) {
            CardHairline()
            BasicText(
                EspnMatchMapping.seasonSeriesEmptyHint(matchStartMs),
                style = TextStyle(color = colors.text3, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
private fun InjuriesInsightCard(
    injuries: List<TeamInjuries>,
    homeName: String,
    awayName: String,
    homeLogo: String?,
    awayLogo: String?,
) {
    val colors = LiquidTheme.colors
    val ordered = injuries.sortedByDescending { it.isHome }
    Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(16.dp)) {
        InsightCardHeader("伤停名单")
        ordered.forEachIndexed { gIdx, group ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = if (gIdx == 0) 12.dp else 18.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MatchTeamBadge(logoUrl = if (group.isHome) homeLogo else awayLogo, teamName = if (group.isHome) homeName else awayName, size = 28.dp)
                Spacer(Modifier.width(8.dp))
                BasicText(
                    if (group.isHome) homeName else awayName,
                    style = TextStyle(color = colors.text1, fontSize = 15.sp, fontWeight = FontWeight.Bold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(modifier = Modifier.weight(1.25f), verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(35.dp))
                    BasicText("姓名", style = TextStyle(color = colors.text3, fontSize = 11.sp, fontWeight = FontWeight.Medium, lineHeight = 15.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1)
                }
                BasicText("状态", modifier = Modifier.weight(1f), style = TextStyle(color = colors.text3, fontSize = 11.sp, fontWeight = FontWeight.Medium, lineHeight = 15.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1)
                BasicText("预计回归", modifier = Modifier.width(58.dp), style = TextStyle(color = colors.text3, fontSize = 11.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.End, lineHeight = 15.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1)
            }
            CardHairline()
            group.items.forEachIndexed { idx, item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (idx % 2 == 1) colors.innerFill.copy(alpha = 0.7f) else Color.Transparent)
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(modifier = Modifier.weight(1.25f), verticalAlignment = Alignment.CenterVertically) {
                        PlayerAvatar(item.headshotUrl, item.athleteName, 30.dp, athleteId = item.athleteId)
                        Spacer(Modifier.width(5.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            BasicText(
                                EspnMatchMapping.playerDisplayName(item.athleteName, maxLen = 8),
                                style = TextStyle(color = colors.text1, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (item.positionAbbr.isNotBlank()) {
                                BasicText(
                                    item.positionAbbr,
                                    style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val dotColor = when {
                                item.statusCn == "缺阵" -> colors.accent
                                item.statusCn.contains("成疑") || item.statusCn.contains("大概率缺阵") || item.statusCn.contains("观察") -> colors.gold
                                else -> WinGreen
                            }
                            Dot(dotColor)
                            Spacer(Modifier.width(4.dp))
                            BasicText(
                                item.statusCn,
                                style = TextStyle(color = colors.text1, fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (item.detailText.isNotBlank()) {
                            BasicText(
                                EspnMatchMapping.injuryDetailTextCn(item.detailText),
                                style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                modifier = Modifier.padding(top = 1.dp),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Box(modifier = Modifier.width(58.dp), contentAlignment = Alignment.CenterEnd) {
                        BasicText(
                            EspnMatchMapping.formatInjuryReturnShort(item.returnDateLabel),
                            style = TextStyle(color = colors.text2, fontSize = 11.sp, lineHeight = 15.sp, textAlign = TextAlign.End, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        BasicText(
            "临场状态可能变动，仅供参考",
            style = TextStyle(color = colors.text3, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}

private fun venueInfoRows(info: GameInfoExtra): List<Pair<String, String>> = buildList {
    if (info.venueName.isNotBlank()) add("球馆" to info.venueName)
    if (info.cityText.isNotBlank()) add("城市" to info.cityText)
    EspnMatchMapping.venueCapacityOf(info.venueName)?.let { add("可容纳人数" to (NumberFormat.getInstance(Locale.US).format(it) + " 人")) }
    info.attendance?.takeIf { it > 0L }?.let { add("现场观众" to (NumberFormat.getInstance(Locale.US).format(it) + " 人")) }
}

@Composable
private fun VenueInsightCard(info: GameInfoExtra, rows: List<Pair<String, String>>) {
    val colors = LiquidTheme.colors
    if (rows.isEmpty()) return
    Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(16.dp)) {
        InsightCardHeader("场馆信息")
        rows.forEachIndexed { idx, (k, v) ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    k,
                    style = TextStyle(color = colors.text3, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(12.dp))
                BasicText(
                    v,
                    style = TextStyle(color = colors.text1, fontSize = 14.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.End, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    modifier = Modifier.weight(1.4f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (idx < rows.lastIndex) CardHairline()
        }
        if (info.attendance == null) {
            BasicText(
                "现场观众人数以后续公布进度为准",
                style = TextStyle(color = colors.text3, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun OfficialsInsightCard(officialsText: String) {
    val colors = LiquidTheme.colors
    val names = officialsText.split("、").map { it.trim() }.filter { it.isNotEmpty() }
    if (names.isEmpty()) return
    Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(16.dp)) {
        InsightCardHeader("裁判信息")
        CardHairline()
        names.forEachIndexed { idx, name ->
            BasicText(
                name,
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                style = TextStyle(color = colors.text1, fontSize = 14.sp, fontWeight = FontWeight.Medium, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (idx < names.lastIndex) CardHairline()
        }
        BasicText(
            "临场执裁以官方公布为准",
            style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun Dot(color: Color) {
    Box(Modifier.size(7.dp).background(color, RoundedCornerShape(percent = 50)))
}

@Composable
private fun TeamBoxScoreCard(
    box: TeamBoxScore,
    onOpenPlayer: (String) -> Unit = {},
    onOpenTeam: (() -> Unit)? = null,
    followedPlayerIds: Set<String> = emptySet(),
) {
    val colors = LiquidTheme.colors
    val hScroll = rememberScrollState()
    val activePlayers = box.players.filter { !it.didNotPlay }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(20.dp)
            .padding(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (onOpenTeam != null) Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,role = Role.Button, onClick = onOpenTeam)
                        else Modifier
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MatchTeamBadge(logoUrl = box.teamLogoUrl, teamName = box.teamName, size = 24.dp)
                Spacer(Modifier.width(8.dp))
                BasicText(
                    box.teamName,
                    style = TextStyle(color = colors.text1, fontSize = 15.sp, fontWeight = FontWeight.Bold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            if (box.players.any { it.athleteId.isNotBlank() && it.athleteId in followedPlayerIds }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).background(colors.accentSoft, RoundedCornerShape(3.dp)))
                    Spacer(Modifier.width(4.dp))
                    BasicText(
                        "已关注",
                        style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                        softWrap = false,
                    )
                    Spacer(Modifier.width(10.dp))
                }
            }
            BasicText(
                "上场 ${activePlayers.size} 人",
                style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                maxLines = 1,
            )
        }

        val rightColsWidth = box.columns.fold(0.dp) { acc, col -> acc + boxColWidth(col) }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.innerFill, RoundedCornerShape(14.dp))
                .padding(horizontal = 8.dp, vertical = 8.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.width(118.dp)) {
                    Box(Modifier.width(118.dp).height(34.dp), contentAlignment = Alignment.CenterStart) {
                        BoxScorePlayerCell(jersey = "", name = "球员", color = colors.text3, bold = true)
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
                    Spacer(Modifier.height(4.dp))
                    box.players.forEach { p ->
                        val hl = p.athleteId.isNotBlank() && p.athleteId in followedPlayerIds
                        Box(Modifier.width(118.dp).height(34.dp), contentAlignment = Alignment.CenterStart) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(32.dp)
                                    .then(if (hl) Modifier.background(colors.accentSoft, RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp)) else Modifier),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                BoxScorePlayerCell(
                                    jersey = p.jersey,
                                    name = EspnMatchMapping.playerDisplayName(p.nameCn ?: p.name, maxLen = 8),
                                    color = if (hl) colors.accentText else if (p.starter) colors.text1 else colors.text2,
                                    bold = p.starter || hl,
                                    onClick = if (p.athleteId.isNotBlank()) ({ onOpenPlayer(p.athleteId) }) else null,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.width(118.dp).height(32.dp), contentAlignment = Alignment.CenterStart) {
                        BoxScorePlayerCell(jersey = "", name = "总计", color = colors.text1, bold = true)
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(hScroll),
                ) {
                    Row(modifier = Modifier.width(rightColsWidth).height(34.dp), verticalAlignment = Alignment.CenterVertically) {
                        box.columns.forEach { col ->
                            BasicText(
                                text = EspnMatchMapping.boxColumnLabelCn(col),
                                modifier = Modifier.width(boxColWidth(col)),
                                style = TextStyle(color = colors.text3, fontSize = 11.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.width(rightColsWidth).height(0.5.dp).background(colors.hairline))
                    Spacer(Modifier.height(4.dp))
                    box.players.forEach { p ->
                        val hl = p.athleteId.isNotBlank() && p.athleteId in followedPlayerIds
                        Box(modifier = Modifier.width(rightColsWidth).height(34.dp), contentAlignment = Alignment.CenterStart) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(32.dp)
                                    .then(if (hl) Modifier.background(colors.accentSoft) else Modifier),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                box.columns.forEachIndexed { idx, col ->
                                    BasicText(
                                        text = if (col == "MIN" && p.didNotPlay) "DNP" else p.stats.getOrElse(idx) { "—" },
                                        modifier = Modifier.width(boxColWidth(col)),
                                        style = TextStyle(
                                            color = if (col == "PTS") colors.accentText else if (p.starter) colors.text1 else colors.text2,
                                            fontSize = 12.sp,
                                            fontWeight = if (col == "PTS" || p.starter) FontWeight.SemiBold else FontWeight.Normal,
                                            textAlign = TextAlign.Center,
                                            fontFeatureSettings = "tnum",
                                            lineHeight = 16.sp,
                                            letterSpacing = 0.sp,
                                            lineHeightStyle = LiquidLineHeightStyle,
                                        ),
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Box(Modifier.width(rightColsWidth).height(0.5.dp).background(colors.hairline))
                    Spacer(Modifier.height(4.dp))
                    Row(modifier = Modifier.width(rightColsWidth).height(32.dp), verticalAlignment = Alignment.CenterVertically) {
                        box.columns.forEachIndexed { idx, col ->
                            BasicText(
                                text = box.totals.getOrElse(idx) { "—" },
                                modifier = Modifier.width(boxColWidth(col)),
                                style = TextStyle(color = colors.text1, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, fontFeatureSettings = "tnum", lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BoxScorePlayerCell(jersey: String, name: String, color: Color, bold: Boolean, onClick: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .width(118.dp)
            .then(
                if (onClick != null) Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null,role = Role.Button, onClick = onClick)
                else Modifier
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = jersey.ifBlank { " " },
            modifier = Modifier.width(18.dp),
            style = TextStyle(color = color.copy(alpha = 0.8f), fontSize = 11.sp, fontFeatureSettings = "tnum", lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            maxLines = 1,
        )
        BasicText(
            text = name,
            modifier = Modifier.weight(1f),
            style = TextStyle(color = color, fontSize = 12.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TeamStatsCompareCard(
    items: List<TeamStatItem>,
    homeName: String,
    awayName: String,
    motionReduced: Boolean = false,
    homeColor: Color? = null,
    awayColor: Color? = null,
    homeLogo: String? = null,
    awayLogo: String? = null,
) {
    val colors = LiquidTheme.colors
    val hatchColor = homeColor ?: colors.text2
    val solidColor = awayColor ?: colors.accent
    val homeTextColor = homeColor ?: colors.text1
    val awayTextColor = awayColor ?: colors.text1
    val clipPathState = remember { Path() }

    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(horizontal = 12.dp, vertical = 12.dp),
        ) {
            BasicText(
                "两队数据对比",
                modifier = Modifier.fillMaxWidth(),
                style = TextStyle(color = colors.text1, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                maxLines = 1,
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp).height(26.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    MatchTeamBadge(logoUrl = homeLogo, teamName = homeName, size = 22.dp)
                    Spacer(Modifier.width(6.dp))
                    HatchSwatch(12.dp, 12.dp, color = hatchColor)
                    Spacer(Modifier.width(6.dp))
                    BasicText(
                        homeName,
                        style = TextStyle(color = colors.text2, fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(96.dp))
                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    BasicText(
                        awayName,
                        style = TextStyle(color = colors.text2, fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(6.dp))
                    Box(Modifier.size(12.dp).background(solidColor, RoundedCornerShape(3.dp)))
                    Spacer(Modifier.width(6.dp))
                    MatchTeamBadge(logoUrl = awayLogo, teamName = awayName, size = 22.dp)
                }
            }
            Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))

            items.forEachIndexed { idx, item ->
                val isPct = EspnMatchMapping.isTeamPctStatKey(item.key)
                val targetL = if (isPct) EspnMatchMapping.seasonPctHalfFill(item.homeVal) else EspnMatchMapping.seasonCompareShare(item.homeVal, item.awayVal)
                val targetR = if (isPct) EspnMatchMapping.seasonPctHalfFill(item.awayVal) else (1f - targetL).coerceIn(0f, 1f)
                val animL by animateFloatAsState(
                    targetValue = targetL,
                    animationSpec = if (motionReduced) tween(0) else tween(500, easing = FastOutSlowInEasing),
                    label = "teamStatBarLeft",
                )
                val animR by animateFloatAsState(
                    targetValue = targetR,
                    animationSpec = if (motionReduced) tween(0) else tween(500, easing = FastOutSlowInEasing),
                    label = "teamStatBarRight",
                )
                Column(modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = if (idx < items.lastIndex) 2.dp else 0.dp)) {
                    TeamStatValueRow(
                        label = item.label,
                        homeText = item.homeText,
                        awayText = item.awayText,
                        homeValueColor = homeTextColor,
                        awayValueColor = awayTextColor,
                        homeDetail = item.homeDetail,
                        awayDetail = item.awayDetail,
                    )
                    Spacer(Modifier.height(5.dp))
                    val trackColor = colors.innerFillStrong
                    Canvas(modifier = Modifier.fillMaxWidth().height(8.dp)) {
                        val w = size.width
                        val h = size.height
                        val r = h / 2f
                        val gapPx = 8.dp.toPx()
                        fun roundPath(x0: Float, x1: Float): Path {
                            clipPathState.rewind()
                            clipPathState.addRoundRect(RoundRect(x0, 0f, x1, h, CornerRadius(r, r), CornerRadius(r, r), CornerRadius(r, r), CornerRadius(r, r)))
                            return clipPathState
                        }
                        fun drawHatchRange(x0: Float, x1: Float) {
                            if (x1 <= x0) return
                            clipRect(x0, 0f, x1, h) {
                                val step = 5.dp.toPx()
                                val sw = 1.5.dp.toPx()
                                var x = x0 - h
                                while (x < x1 + h) {
                                    drawLine(hatchColor, Offset(x, h), Offset(x + h, 0f), strokeWidth = sw)
                                    x += step
                                }
                            }
                        }
                        if (isPct) {
                            val halfW = ((w - gapPx).coerceAtLeast(0f)) / 2f
                            val lw = halfW * (if (motionReduced) targetL else animL).coerceIn(0f, 1f)
                            val rw = halfW * (if (motionReduced) targetR else animR).coerceIn(0f, 1f)
                            clipPath(roundPath(0f, halfW)) {
                                drawRect(trackColor, topLeft = Offset.Zero, size = Size(halfW, h))
                                drawHatchRange(0f, lw)
                            }
                            clipPath(roundPath(halfW + gapPx, w)) {
                                drawRect(trackColor, topLeft = Offset(halfW + gapPx, 0f), size = Size(halfW, h))
                                if (rw > 0f) drawRect(solidColor, topLeft = Offset(size.width - rw, 0f), size = Size(rw, h))
                            }
                        } else {
                            val f = (if (motionReduced) targetL else animL).coerceIn(0f, 1f)
                            val segs = EspnMatchMapping.splitBarSegments(w, gapPx, f)
                            val leftEnd = segs.first
                            val rightStart = segs.second
                            if (leftEnd > 0f) {
                                clipPath(roundPath(0f, leftEnd)) {
                                    drawHatchRange(0f, leftEnd)
                                }
                            }
                            if (rightStart < w) {
                                clipPath(roundPath(rightStart, w)) {
                                    drawRect(solidColor, topLeft = Offset(rightStart, 0f), size = Size((w - rightStart).coerceAtLeast(0f), h))
                                }
                            }
                        }
                    }
                }
            }
        }
        BasicText(
            "命中率按 100% 刻度显示，其余指标按两者数值比例绘制",
            style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 2.dp),
        )
    }
}

@Composable
private fun TeamStatValueRow(
    label: String,
    homeText: String,
    awayText: String,
    homeValueColor: Color,
    awayValueColor: Color,
    homeDetail: String? = null,
    awayDetail: String? = null,
) {
    val colors = LiquidTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 28.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            BasicText(
                homeText,
                style = TextStyle(color = homeValueColor, fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum", lineHeight = 24.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                maxLines = 1,
                softWrap = false,
            )
            if (!homeDetail.isNullOrBlank()) {
                Spacer(Modifier.width(4.dp))
                BasicText(
                    "($homeDetail)",
                    style = TextStyle(color = colors.text3, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Box(modifier = Modifier.width(96.dp), contentAlignment = Alignment.Center) {
            BasicText(
                label,
                style = TextStyle(color = colors.text2, fontSize = 12.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                maxLines = 1,
                softWrap = false,
            )
        }
        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            if (!awayDetail.isNullOrBlank()) {
                BasicText(
                    "($awayDetail)",
                    style = TextStyle(color = colors.text3, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(4.dp))
            }
            BasicText(
                awayText,
                style = TextStyle(color = awayValueColor, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, fontFeatureSettings = "tnum", lineHeight = 24.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

private fun boxColWidth(col: String): androidx.compose.ui.unit.Dp =
    if (col == "FG" || col == "3PT" || col == "FT") 48.dp else 38.dp

@Composable
private fun SkBar(widthDp: androidx.compose.ui.unit.Dp, heightDp: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier) {
    val colors = LiquidTheme.colors
    Box(
        modifier
            .width(widthDp)
            .height(heightDp)
            .clip(RoundedCornerShape(percent = 50))
            .background(colors.text3.copy(alpha = 0.12f)),
    )
}

@Composable
private fun SkCircle(sizeDp: androidx.compose.ui.unit.Dp) {
    val colors = LiquidTheme.colors
    Box(
        Modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(colors.text3.copy(alpha = 0.12f)),
    )
}

@Composable
private fun WinProbReplaySkeletonCard(match: MatchItem) {
    val colors = LiquidTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(26.dp)
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            BasicText("实时胜率走势", style = TextStyle(color = colors.text1, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
            BasicText(
                if (match.status == MatchStatus.FINISHED) "历史全场回放" else "实时赛况",
                style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().height(55.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column {
                Box(Modifier.height(36.dp), contentAlignment = Alignment.CenterStart) { SkBar(72.dp, 26.dp) }
                Spacer(Modifier.height(3.dp))
                Row(Modifier.height(16.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Dot(colors.accent)
                    BasicText("${match.home.name}（主）", style = TextStyle(color = colors.text2, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Box(Modifier.height(36.dp), contentAlignment = Alignment.CenterEnd) { SkBar(72.dp, 26.dp) }
                Spacer(Modifier.height(3.dp))
                Row(Modifier.height(16.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicText("${match.away.name}（客）", style = TextStyle(color = colors.text2, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1)
                    Dot(colors.awayBlue)
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(colors.text3.copy(alpha = 0.10f)),
        )

        Spacer(Modifier.height(14.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.innerFill, RoundedCornerShape(18.dp))
                .padding(6.dp),
        ) {
            Box(Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
                SkBar(120.dp, 14.dp)
            }
        }

        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(colors.text3.copy(alpha = 0.12f)),
            )
        }

        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth().height(44.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                if (match.status == MatchStatus.FINISHED) "跳至开场" else "首节 12:00",
                style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                maxLines = 1,
            )
            BasicText("—", style = TextStyle(color = colors.text3, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1)
            BasicText(
                "跳至终场",
                style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                maxLines = 1,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WinProbMath.REPLAY_JUMP_TARGETS.forEachIndexed { idx, target ->
                Box(
                    modifier = Modifier
                        .weight(if (idx == 3) 1.7f else 1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.innerFill)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = target.first,
                        style = TextStyle(color = colors.text3, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .background(colors.innerFill, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Column {
                Box(Modifier.fillMaxWidth().height(16.dp), contentAlignment = Alignment.CenterStart) { SkBar(168.dp, 12.dp) }
                Spacer(Modifier.height(3.dp))
                Box(Modifier.fillMaxWidth().height(13.dp), contentAlignment = Alignment.CenterStart) { SkBar(112.dp, 10.dp) }
            }
        }

        BasicText(
            text = "拖动滑块或在曲线上左右滑动，可回看当时的比分与胜率。模型概率仅供参考。",
            style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}

@Composable
private fun LeadersShellSkeletonCard(
    title: String,
    centerHeader: String,
    homeName: String = "",
    awayName: String = "",
    homeLogo: String? = null,
    awayLogo: String? = null,
) {
    val colors = LiquidTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(SkeletonMetrics.leadersShellHeightDp().dp)
            .glassCard(26.dp)
            .padding(16.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(32.dp)) { InsightCardHeader(title) }
        CardHairline()
        Row(
            modifier = Modifier.fillMaxWidth().height(52.dp).padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                MatchTeamBadge(logoUrl = homeLogo, teamName = homeName, size = 28.dp)
                Spacer(Modifier.width(8.dp))
                if (homeName.isNotBlank()) {
                    BasicText(homeName, style = TextStyle(color = colors.text1, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (centerHeader.isNotBlank()) {
                BasicText(
                    centerHeader,
                    modifier = Modifier.weight(0.9f),
                    style = TextStyle(color = colors.text2, fontSize = 13.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    maxLines = 1,
                )
            } else {
                Spacer(Modifier.weight(0.9f))
            }
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                if (awayName.isNotBlank()) {
                    BasicText(awayName, style = TextStyle(color = colors.text1, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.width(8.dp))
                MatchTeamBadge(logoUrl = awayLogo, teamName = awayName, size = 28.dp)
            }
        }
        CardHairline()
        listOf("得分", "篮板", "助攻").forEachIndexed { idx, label ->
            Column(modifier = Modifier.fillMaxWidth().height(118.dp).padding(vertical = 14.dp)) {
                Row(modifier = Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        SkCircle(44.dp)
                        Spacer(Modifier.width(10.dp))
                        SkBar(44.dp, 22.dp)
                    }
                    BasicText(
                        label,
                        modifier = Modifier.weight(0.9f),
                        style = TextStyle(color = colors.text1, fontSize = 14.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                    )
                    Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                        SkBar(44.dp, 22.dp)
                        Spacer(Modifier.width(10.dp))
                        SkCircle(44.dp)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth().height(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { SkBar(76.dp, 13.dp) }
                    Spacer(Modifier.width(12.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { SkBar(76.dp, 13.dp) }
                }
                Spacer(Modifier.height(3.dp))
                Row(modifier = Modifier.fillMaxWidth().height(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { SkBar(104.dp, 10.dp) }
                    Spacer(Modifier.width(12.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { SkBar(104.dp, 10.dp) }
                }
            }
            if (idx < 2) CardHairline()
        }
    }
}

@Composable
private fun SeasonProfSkeletonCard(
    homeName: String = "",
    awayName: String = "",
    homeLogo: String? = null,
    awayLogo: String? = null,
) {
    val colors = LiquidTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(SkeletonMetrics.seasonProfHeightDp().dp)
            .glassCard(26.dp)
            .padding(16.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(47.dp)) { InsightCardHeader("球队对比", subtitle = "赛季场均数据") }
        CardHairline()
        Row(
            modifier = Modifier.fillMaxWidth().height(44.dp).padding(top = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MatchTeamBadge(logoUrl = homeLogo, teamName = homeName, size = 26.dp)
                Spacer(Modifier.width(8.dp))
                Box(Modifier.size(14.dp).clip(RoundedCornerShape(3.dp)).background(colors.text3.copy(alpha = 0.12f)))
                Spacer(Modifier.width(6.dp))
                BasicText(homeName, style = TextStyle(color = colors.text2, fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(awayName, style = TextStyle(color = colors.text2, fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1)
                Spacer(Modifier.width(6.dp))
                Box(Modifier.size(14.dp).clip(RoundedCornerShape(3.dp)).background(colors.text3.copy(alpha = 0.12f)))
                Spacer(Modifier.width(8.dp))
                MatchTeamBadge(logoUrl = awayLogo, teamName = awayName, size = 26.dp)
            }
        }
        listOf("得分", "失分", "投篮命中率", "篮板", "助攻", "盖帽", "抢断").forEach { label ->
            Column(modifier = Modifier.fillMaxWidth().height(51.dp).padding(vertical = 7.dp)) {
                Row(modifier = Modifier.fillMaxWidth().height(24.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { SkBar(38.dp, 16.dp) }
                    BasicText(
                        label,
                        modifier = Modifier.weight(1f),
                        style = TextStyle(color = colors.text2, fontSize = 13.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                    )
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { SkBar(38.dp, 16.dp) }
                }
                Spacer(Modifier.height(5.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(colors.text3.copy(alpha = 0.10f)),
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(21.dp)) {
            BasicText(
                "场均失分越低越好；命中率按 100% 刻度显示，其余按双方数值比例划分",
                style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
private fun LastFiveCompareSkeletonCard() {
    val colors = LiquidTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(SkeletonMetrics.lastFiveCompareHeightDp().dp)
            .glassCard(26.dp)
            .padding(16.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(32.dp)) { InsightCardHeader("过去 5 场对比") }
        CardHairline()
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth().height(38.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(2) {
                Box(
                    Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(19.dp))
                        .background(colors.text3.copy(alpha = 0.12f)),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth().height(27.dp).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText("日期", modifier = Modifier.width(62.dp), style = TextStyle(color = colors.text3, fontSize = 11.sp, fontWeight = FontWeight.Medium, lineHeight = 15.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1)
            BasicText("对手", modifier = Modifier.weight(1f), style = TextStyle(color = colors.text3, fontSize = 11.sp, fontWeight = FontWeight.Medium, lineHeight = 15.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1)
            BasicText("结果", modifier = Modifier.width(26.dp), style = TextStyle(color = colors.text3, fontSize = 11.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, lineHeight = 15.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1, softWrap = false)
            BasicText("比分", modifier = Modifier.width(66.dp), style = TextStyle(color = colors.text3, fontSize = 11.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.End, lineHeight = 15.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle), maxLines = 1)
        }
        CardHairline()
        repeat(5) { idx ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (idx % 2 == 1) colors.innerFill.copy(alpha = 0.7f) else Color.Transparent)
                    .height(40.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.width(62.dp)) { SkBar(38.dp, 12.dp) }
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    SkCircle(20.dp)
                    Spacer(Modifier.width(6.dp))
                    SkBar(52.dp, 12.dp)
                }
                Box(modifier = Modifier.width(26.dp), contentAlignment = Alignment.Center) { SkBar(14.dp, 12.dp) }
                Box(modifier = Modifier.width(66.dp), contentAlignment = Alignment.CenterEnd) { SkBar(44.dp, 12.dp) }
            }
        }
        Box(Modifier.fillMaxWidth().height(44.dp), contentAlignment = Alignment.Center) {
            BasicText(
                "查看完整赛程",
                style = TextStyle(color = colors.text3, fontSize = 13.sp, fontWeight = FontWeight.Medium, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TeamBoxSkeletonCard(playerCount: Int = 12) {
    val colors = LiquidTheme.colors
    val columns = listOf("MIN", "PTS", "REB", "AST", "FG", "3PT", "FT", "TO", "STL", "BLK")
    val rightColsWidth = columns.fold(0.dp) { acc, col -> acc + boxColWidth(col) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(SkeletonMetrics.matchBoxHeightDp(playerCount).dp)
            .glassCard(20.dp)
            .padding(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(34.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SkCircle(24.dp)
                Spacer(Modifier.width(8.dp))
                SkBar(64.dp, 14.dp)
            }
            SkBar(60.dp, 12.dp)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.innerFill, RoundedCornerShape(14.dp))
                .padding(horizontal = 8.dp, vertical = 8.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.width(118.dp)) {
                    Box(Modifier.width(118.dp).height(34.dp), contentAlignment = Alignment.CenterStart) {
                        BoxScorePlayerCell(jersey = "", name = "球员", color = colors.text3, bold = true)
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
                    Spacer(Modifier.height(4.dp))
                    repeat(playerCount) {
                        Box(Modifier.width(118.dp).height(34.dp), contentAlignment = Alignment.CenterStart) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.width(18.dp), contentAlignment = Alignment.CenterStart) { SkBar(10.dp, 10.dp) }
                                SkBar(54.dp, 12.dp)
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.width(118.dp).height(32.dp), contentAlignment = Alignment.CenterStart) {
                        BoxScorePlayerCell(jersey = "", name = "总计", color = colors.text1, bold = true)
                    }
                }
                Box(modifier = Modifier.weight(1f).clipToBounds()) {
                    Column {
                        Row(modifier = Modifier.width(rightColsWidth).height(34.dp), verticalAlignment = Alignment.CenterVertically) {
                            columns.forEach { col ->
                                BasicText(
                                    text = EspnMatchMapping.boxColumnLabelCn(col),
                                    modifier = Modifier.width(boxColWidth(col)),
                                    style = TextStyle(color = colors.text3, fontSize = 11.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Box(Modifier.width(rightColsWidth).height(0.5.dp).background(colors.hairline))
                        Spacer(Modifier.height(4.dp))
                        repeat(playerCount) {
                            Row(modifier = Modifier.width(rightColsWidth).height(34.dp), verticalAlignment = Alignment.CenterVertically) {
                                columns.forEach { col ->
                                    Box(modifier = Modifier.width(boxColWidth(col)), contentAlignment = Alignment.Center) {
                                        SkBar(20.dp, 12.dp)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Box(Modifier.width(rightColsWidth).height(0.5.dp).background(colors.hairline))
                        Spacer(Modifier.height(4.dp))
                        Row(modifier = Modifier.width(rightColsWidth).height(32.dp), verticalAlignment = Alignment.CenterVertically) {
                            columns.forEach { col ->
                                Box(modifier = Modifier.width(boxColWidth(col)), contentAlignment = Alignment.Center) {
                                    SkBar(22.dp, 12.dp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
