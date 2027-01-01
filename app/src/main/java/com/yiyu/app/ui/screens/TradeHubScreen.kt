package com.yiyu.app.ui.screens

import android.Manifest
import android.content.Intent
import android.graphics.Bitmap
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.shapes.Capsule
import com.yiyu.app.data.LocalTeamLogos
import com.yiyu.app.data.SettingsStore
import com.yiyu.app.data.TeamDirectory
import com.yiyu.app.data.TradeHubEntry
import com.yiyu.app.data.TradeHubLogic
import com.yiyu.app.data.decodeRecentEntries
import com.yiyu.app.poster.ShamsPosterData
import com.yiyu.app.poster.TradeReportPosterData
import com.yiyu.app.poster.renderShamsPoster
import com.yiyu.app.poster.renderTradeReportPoster
import com.yiyu.app.remind.TradeAlertManager
import com.yiyu.app.ui.components.AppIcon
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.ErrorRetryCard
import com.yiyu.app.ui.components.LiquidDialogButton
import com.yiyu.app.ui.components.LiquidDialogOverlayColor
import com.yiyu.app.ui.components.LiquidDialogPanel
import com.yiyu.app.ui.components.LiquidToastBus
import com.yiyu.app.ui.components.MatchTeamBadge
import com.yiyu.app.ui.components.PosterPreviewDialog
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.components.liquidRowPress
import com.yiyu.app.ui.components.pullToRefresh
import com.yiyu.app.ui.liquidglass.AppHapticLogic
import com.yiyu.app.ui.liquidglass.GlassSwitch
import com.yiyu.app.ui.liquidglass.LargeSegmentedControl
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.LocalHapticsEnabled
import com.yiyu.app.ui.liquidglass.LocalMotionReduced
import com.yiyu.app.ui.liquidglass.TopBarIconButton
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.liquidglass.solidGlassButton
import com.yiyu.app.ui.navigation.TeamDetailRoute
import com.yiyu.app.ui.state.TradeHubViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.graphics.Brush
import com.yiyu.app.data.TradeRuleEngine
import com.yiyu.app.poster.TeamTradeSummaryPosterData
import com.yiyu.app.poster.buildTeamTradeSummaryData
import com.yiyu.app.poster.renderTeamTradeSummaryPoster
import com.yiyu.app.ui.components.liquidButtonPress
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
private fun TradeQuickChip(
    label: String,
    logoUrl: String?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = LiquidTheme.colors
    Box(
        modifier = Modifier.heightIn(min = 44.dp).liquidRowPress(Capsule(), role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .height(34.dp)
                .then(if (selected) Modifier.solidGlassButton(Capsule()) else Modifier.background(colors.innerFill, Capsule()))
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!logoUrl.isNullOrBlank()) {
                MatchTeamBadge(logoUrl = logoUrl, teamName = label, size = 18.dp)
                Spacer(Modifier.width(6.dp))
            }
            BasicText(
                label,
                style = thText(if (selected) colors.accentText else colors.text1, 13, 18, if (selected) FontWeight.SemiBold else FontWeight.Medium),
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

private fun thText(
    color: Color,
    sp: Int,
    lh: Int,
    weight: FontWeight = FontWeight.Normal,
): TextStyle = TextStyle(
    color = color,
    fontSize = sp.sp,
    fontWeight = weight,
    lineHeight = lh.sp,
    letterSpacing = 0.sp,
    lineHeightStyle = LiquidLineHeightStyle,
)

private fun isDraftLikeAsset(asset: String): Boolean =
    asset.contains("选秀") || asset.contains("次轮") || asset.contains("首轮") || asset.contains("现金")

private val ALL_NBA_TEAM_KEYS: List<String> by lazy {
    LocalTeamLogos.localKeys.filter { it.startsWith("nba:") }.sorted()
}

@Composable
fun TradeHubScreen(
    vm: TradeHubViewModel,
    settingsStore: SettingsStore,
    onBack: () -> Unit,
    onOpenTeam: (TeamDetailRoute) -> Unit,
    modifier: Modifier = Modifier,
    onOpenTradeSim: () -> Unit = {},
) {
    val colors = LiquidTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by settingsStore.settings.collectAsStateWithLifecycle()
    val ui by vm.ui.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { vm.ensureLoaded() }

    var showFilterSheet by rememberSaveable { mutableStateOf(false) }
    var shareEntry by remember { mutableStateOf<TradeHubEntry?>(null) }
    var shBmp by remember { mutableStateOf<Bitmap?>(null) }
    var shLoading by remember { mutableStateOf(false) }
    var shErr by remember { mutableStateOf(false) }
    var shTick by remember { mutableIntStateOf(0) }

    var summarySpec by remember { mutableStateOf<TeamTradeSummaryPosterData?>(null) }
    var sBmp by remember { mutableStateOf<Bitmap?>(null) }
    var sLoading by remember { mutableStateOf(false) }
    var sErr by remember { mutableStateOf(false) }
    var sTick by remember { mutableIntStateOf(0) }

    var nowTick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(60_000L)
            nowTick = System.currentTimeMillis()
        }
    }
    val daysLeft = remember(nowTick) { TradeHubLogic.daysUntilTradeDeadline(nowTick) }

    LaunchedEffect(summarySpec, sTick, colors.isDark) {
        val spec = summarySpec ?: return@LaunchedEffect
        try {
            sBmp = renderTeamTradeSummaryPoster(context, spec, dark = colors.isDark)
            sErr = false
            sLoading = false
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (e: Exception) {
            sErr = true
            sLoading = false
        }
    }

    LaunchedEffect(shareEntry, shTick) {
        val e = shareEntry
        if (e != null && shBmp == null) {
            shLoading = true
            shErr = false
            try {
                val timeText = if (e.timeMs > 0L) {
                    SimpleDateFormat("M月d日 HH:mm", Locale.CHINA).apply {
                        timeZone = TimeZone.getTimeZone("Asia/Shanghai")
                    }.format(Date(e.timeMs))
                } else ""
                if (e.entryType == "shams") {
                    val isOriginal = (e.id in ui.originalIds) || ui.translations[e.id].isNullOrBlank()
                    val bodyText = if (isOriginal) e.rawText else ui.translations[e.id].orEmpty()
                    val teamShort = e.relatedTeamKeys.firstOrNull()?.let { TeamDirectory.cnNameForKey(it).orEmpty() }.orEmpty()
                    val relatedLabel = "Shams Charania" + (if (teamShort.isNotEmpty()) " · 相关：$teamShort" else " · ESPN")
                    shBmp = renderShamsPoster(
                        context = context,
                        d = ShamsPosterData(
                            timeText = timeText,
                            relatedLogoUrls = e.relatedLogoUrls,
                            relatedLabel = relatedLabel,
                            bodyText = bodyText,
                            isOriginal = isOriginal,
                            rawText = e.rawText,
                        ),
                        dark = colors.isDark,
                    )
                } else {
                    shBmp = renderTradeReportPoster(
                        context = context,
                        d = TradeReportPosterData(
                            kindLabel = if (e.origin.startsWith("shams")) "交易达成 · Shams" else e.kindLabel.ifBlank { "交易达成" },
                            timeText = timeText,
                            teamAName = e.teamACn,
                            teamALogoUrl = e.teamALogo,
                            teamBName = e.teamBCn,
                            teamBLogoUrl = e.teamBLogo,
                            teamAGets = e.teamAGets,
                            teamBGets = e.teamBGets,
                            rawText = e.rawText,
                        ),
                        dark = colors.isDark,
                    )
                }
                shLoading = false
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (_: Exception) {
                shErr = true
                shLoading = false
            }
        }
    }

    val onShareTrade: (TradeHubEntry) -> Unit = { entry ->
        shBmp = null
        shErr = false
        shLoading = true
        shTick++
        shareEntry = entry
    }

    val followedKeys = remember(settings.followedTeamsJson) {
        decodeRecentEntries(settings.followedTeamsJson)
            .mapNotNull { TeamDirectory.keyForInLeague("basketball/nba", it.name) }
            .toSet()
    }

    val displayList = remember(ui.trades, ui.shams, ui.tab, ui.followOnly, ui.teamKeys, ui.includeOfficialOther, followedKeys) {
        TradeHubLogic.filterEntries(
            trades = ui.trades,
            shams = ui.shams,
            tab = ui.tab,
            followOnly = ui.followOnly,
            followedTeamKeys = followedKeys,
            selectedTeamKeys = ui.teamKeys,
            includeOfficialOther = ui.includeOfficialOther,
        )
    }
    val filterActive = ui.followOnly || ui.teamKeys.isNotEmpty() || ui.includeOfficialOther

    fun canNotifyNow(): Boolean {
        val enabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        val perm = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return enabled && perm
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && canNotifyNow()) {
            LiquidToastBus.show("已开启交易达成通知")
            scope.launch { TradeAlertManager.enableTradeAlert(context.applicationContext) }
        } else {
            LiquidToastBus.show("未获得通知权限，可在系统设置中开启")
        }
    }

    val onToggleTradeAlert: (Boolean) -> Unit = { enable ->
        if (!enable) {
            TradeAlertManager.disableTradeAlert(context.applicationContext)
            LiquidToastBus.show("已关闭交易达成通知")
        } else if (canNotifyNow()) {
            LiquidToastBus.show("已开启交易达成通知")
            scope.launch { TradeAlertManager.enableTradeAlert(context.applicationContext) }
        } else if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            LiquidToastBus.show("未获得通知权限，可在系统设置中开启")
        }
    }

    Box(modifier = modifier) {
    SubPageScaffold(
        title = "交易与流言",
        onBack = onBack,
        rightAction = { bd ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box {
                    TopBarIconButton(
                        iconPath = AppIcons.Bell,
                        contentDescription = "交易达成通知",
                        onClick = { onToggleTradeAlert(!settings.tradeAlertEnabled) },
                        backdrop = bd,
                    )
                    if (settings.tradeAlertEnabled) {
                        Box(
                            Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 5.dp, end = 5.dp)
                                .size(6.dp)
                                .background(colors.accent, CircleShape),
                        )
                    }
                }
                Box {
                    TopBarIconButton(
                        iconPath = AppIcons.Filter,
                        contentDescription = "筛选",
                        onClick = { showFilterSheet = true },
                        backdrop = bd,
                    )
                    if (filterActive) {
                        Box(
                            Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 5.dp, end = 5.dp)
                                .size(6.dp)
                                .background(colors.accent, CircleShape),
                        )
                    }
                }
            }
        },
    ) { pad ->
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val listState = rememberLazyListState()
        LaunchedEffect(listState, displayList) {
            snapshotFlow { listState.layoutInfo.visibleItemsInfo.mapNotNull { it.key as? String } }
                .distinctUntilChanged()
                .collect { keys ->
                    val visibleEntryIds = keys.filter { k -> displayList.any { it.id == k } }
                    vm.ensureVisibleTranslations(visibleEntryIds)
                }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .pullToRefresh(
                    isRefreshing = ui.refreshing,
                    onRefresh = { vm.refresh() },
                    indicatorTopPadding = statusTop + 64.dp,
                ),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            overscrollEffect = null,
        ) {
            item(key = "th_seg", contentType = "seg") {
                LargeSegmentedControl(
                    options = listOf("全部", "交易达成", "流言爆料"),
                    selectedIndex = ui.tab,
                    onSelected = { vm.selectTab(it) },
                    modifier = Modifier.fillMaxWidth(),
                    backdrop = null,
                )
            }

            item(key = "th_trade_sim_entry", contentType = "entry") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .glassCard(20.dp)
                        .liquidRowPress(RoundedCornerShape(20.dp), role = Role.Button) { onOpenTradeSim() }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TradeSimSolidSwapGlyph()
                    Column(modifier = Modifier.weight(1f)) {
                        BasicText("交易模拟", style = thText(colors.text1, 15, 20, FontWeight.SemiBold))
                        Spacer(Modifier.height(2.dp))
                        BasicText("NBA 薪资匹配与选秀规则校验", style = thText(colors.text2, 12, 16), maxLines = 1, softWrap = false)
                    }
                    AppIcon(pathData = AppIcons.Chevron, tint = colors.text3, size = 16.dp, strokeWidth = 2f)
                }
            }

            val dl = daysLeft
            if (dl != null) {
                item(key = "th_deadline_bar", contentType = "card") {
                    val parts = TradeRuleEngine.DEADLINE_BJ.split("-")
                    val dateTxt = "${parts.getOrNull(1)?.toIntOrNull() ?: 0}月${parts.getOrNull(2)?.toIntOrNull() ?: 0}日"
                    Row(
                        modifier = Modifier.fillMaxWidth().height(50.dp).glassCard(20.dp).padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppIcon(pathData = AppIcons.Calendar, tint = colors.accentText, size = 17.dp)
                        Spacer(Modifier.width(8.dp))
                        BasicText(
                            "交易截止日 · $dateTxt",
                            style = thText(colors.text1, 14, 20, FontWeight.SemiBold),
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(8.dp))
                        if (dl > 0) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                BasicText("还剩", style = thText(colors.text3, 12, 16), maxLines = 1, softWrap = false)
                                Spacer(Modifier.width(4.dp))
                                BasicText("$dl", style = thText(colors.accentText, 17, 22, FontWeight.Bold).copy(fontFeatureSettings = "tnum"), maxLines = 1, softWrap = false)
                                Spacer(Modifier.width(2.dp))
                                BasicText("天", style = thText(colors.accentText, 12, 16, FontWeight.SemiBold), maxLines = 1, softWrap = false)
                            }
                        } else {
                            BasicText("今天截止", style = thText(colors.accentText, 15, 20, FontWeight.Bold), maxLines = 1, softWrap = false)
                        }
                    }
                }
            }

            item(key = "th_team_quick_strip", contentType = "seg") {
                Box(modifier = Modifier.fillMaxWidth().height(44.dp)) {
                    LazyRow(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        contentPadding = PaddingValues(0.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        item(key = "qt_all", contentType = "qt_chip") {
                            TradeQuickChip(label = "全部", logoUrl = null, selected = ui.teamKeys.isEmpty() && !ui.followOnly, onClick = { vm.clearTeamSelection() })
                        }
                        item(key = "qt_follow", contentType = "qt_chip") {
                            TradeQuickChip(label = "关注", logoUrl = null, selected = ui.followOnly, onClick = { vm.setFollowOnlyQuick(!ui.followOnly) })
                        }
                        items(items = TradeHubLogic.quickTrackTeamPool(), key = { it.first }, contentType = { "qt_team_chip" }) { (tk, label, logo) ->
                            TradeQuickChip(
                                label = label,
                                logoUrl = logo,
                                selected = ui.teamKeys.contains(tk),
                                onClick = { vm.toggleSingleTeamKey(tk) },
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(24.dp)
                            .height(44.dp)
                            .background(Brush.horizontalGradient(listOf(colors.bgBase.copy(alpha = 0f), colors.bgBase))),
                    )
                }
            }

            if (ui.teamKeys.size == 1 && !ui.followOnly) {
                item(key = "th_team_summary_card", contentType = "card") {
                    val tk = ui.teamKeys.first()
                    val poolItem = remember(tk) { TradeHubLogic.quickTrackTeamPool().firstOrNull { it.first == tk } }
                    val teamCn = poolItem?.second ?: TeamDirectory.cnNameForKey(tk).orEmpty()
                    val teamLogo = poolItem?.third ?: TradeHubLogic.nbaLogoUrlForKey(tk)
                    val tCount = ui.trades.count { it.entryType == "trade" && tk in listOf(it.teamAKey, it.teamBKey) }
                    val oCount = ui.trades.count { it.entryType == "official_other" && tk in listOf(it.teamAKey, it.teamBKey) }
                    val sCount = ui.shams.count { it.entryType == "shams" && tk in it.relatedTeamKeys }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassCard(20.dp)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            MatchTeamBadge(logoUrl = teamLogo, teamName = teamCn, size = 28.dp)
                            Spacer(Modifier.width(8.dp))
                            BasicText(
                                "$teamCn · 交易动态汇总",
                                style = thText(colors.text1, 15, 20, FontWeight.SemiBold),
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier.heightIn(min = 44.dp).liquidButtonPress {
                                    val spec = buildTeamTradeSummaryData(
                                        teamKey = tk,
                                        teamCn = teamCn,
                                        teamLogoUrl = teamLogo,
                                        trades = ui.trades,
                                        shams = ui.shams,
                                        translations = ui.translations,
                                        daysLeft = daysLeft,
                                    )
                                    if (spec == null) {
                                        LiquidToastBus.show("当前暂无该队可汇总的海报条目")
                                    } else {
                                        sBmp = null
                                        sErr = false
                                        sLoading = true
                                        sTick++
                                        summarySpec = spec
                                    }
                                },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier.height(32.dp).solidGlassButton(Capsule()).padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText("生成海报", style = thText(colors.accentText, 12, 16, FontWeight.SemiBold), maxLines = 1, softWrap = false)
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        BasicText(
                            "交易达成 $tCount 笔 · Shams 爆料 $sCount 条 · 官方变动 $oCount 条",
                            style = thText(colors.text1, 12, 16, FontWeight.Medium),
                            maxLines = 1,
                            softWrap = false,
                        )
                        Spacer(Modifier.height(3.dp))
                        BasicText(
                            "统计已加载全部类型 · 下方列表随上方分段筛选",
                            style = thText(colors.text3, 11, 13),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }
                }
            }

            val allEmpty = ui.trades.isEmpty() && ui.shams.isEmpty()
            val bothFailed = ui.txFailed && ui.shamsFailed && allEmpty
            if ((ui.txFailed || ui.shamsFailed) && !bothFailed) {
                item(key = "th_partial_err", contentType = "notice") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .liquidRowPress(RoundedCornerShape(12.dp), role = Role.Button) { vm.refresh() },
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        BasicText(
                            text = "部分数据源暂不可用 · 点击重试",
                            style = thText(colors.accentText, 12, 16, FontWeight.Medium),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }
            }

            if (ui.loading && allEmpty) {
                item(key = "th_skeleton", contentType = "skeleton") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        repeat(3) {
                            ThSkeletonCard()
                        }
                    }
                }
            } else if (bothFailed) {
                item(key = "th_all_error", contentType = "error") {
                    ErrorRetryCard(
                        message = "交易与流言数据加载失败，请检查网络后重试",
                        onRetry = { vm.refresh() },
                    )
                }
            } else if (displayList.isEmpty()) {
                if (filterActive) {
                    item(key = "th_empty_filter", contentType = "empty") {
                        Column(
                            modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            BasicText("暂无符合筛选条件的动态", style = thText(colors.text2, 14, 20), maxLines = 1)
                            Spacer(Modifier.height(12.dp))
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .widthIn(min = 44.dp)
                                    .liquidRowPress(Capsule(), role = Role.Button) { vm.resetFilters() },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    Modifier
                                        .height(34.dp)
                                        .solidGlassButton(Capsule())
                                        .padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText("重置筛选", style = thText(colors.accentText, 13, 18, FontWeight.Medium), maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                } else {
                    item(key = "th_empty", contentType = "empty") {
                        Column(
                            modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            BasicText("暂无交易与流言数据", style = thText(colors.text2, 14, 20), maxLines = 1)
                            Spacer(Modifier.height(12.dp))
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .widthIn(min = 44.dp)
                                    .liquidRowPress(Capsule(), role = Role.Button) { vm.refresh() },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    Modifier
                                        .height(34.dp)
                                        .solidGlassButton(Capsule())
                                        .padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText("重试", style = thText(colors.accentText, 13, 18, FontWeight.Medium), maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }
            } else {
                items(
                    items = displayList,
                    key = { it.id },
                    contentType = { it.entryType },
                ) { entry ->
                    when {
                        entry.entryType == "trade" -> TradeEntryCard(
                            entry = entry,
                            expanded = entry.id in ui.expandedIds,
                            onToggleExpand = { vm.toggleExpand(entry.id) },
                            onOpenTeam = onOpenTeam,
                            onSharePoster = onShareTrade,
                            translation = ui.translations[entry.id],
                        )
                        entry.entryType == "official_other" -> OfficialOtherCard(
                            entry = entry,
                            zhText = ui.translations[entry.id],
                            manualOriginal = entry.id in ui.originalIds,
                            translateFailed = entry.id in ui.translationFailedIds,
                            onToggleOriginal = { vm.toggleOriginal(entry.id) },
                            onOpenTeam = onOpenTeam,
                            inTranslationBatch = entry.id in ui.activeTranslationIds,
                            onRequestTranslation = { vm.requestTranslation(entry.id) },
                        )
                        else -> ShamsCard(
                            entry = entry,
                            zhText = ui.translations[entry.id],
                            manualOriginal = entry.id in ui.originalIds,
                            translateFailed = entry.id in ui.translationFailedIds,
                            onToggleOriginal = { vm.toggleOriginal(entry.id) },
                            onSharePoster = onShareTrade,
                            inTranslationBatch = entry.id in ui.activeTranslationIds,
                            onRequestTranslation = { vm.requestTranslation(entry.id) },
                        )
                    }
                }
            }
        }
    }
    }

    if (shareEntry != null) {
        PosterPreviewDialog(
            title = if (shareEntry?.entryType == "shams") "流言爆料海报" else "交易速报海报",
            bitmap = shBmp,
            loading = shLoading,
            error = shErr,
            fileNameHint = if (shareEntry?.entryType == "shams") "流言爆料海报" else "交易速报海报",
            onRetry = {
                shBmp = null
                shErr = false
                shLoading = true
                shTick++
            },
            onDismiss = { shareEntry = null },
        )
    }

    summarySpec?.let { sp ->
        PosterPreviewDialog(
            title = "球队交易汇总海报",
            bitmap = sBmp,
            loading = sLoading,
            error = sErr,
            fileNameHint = "${sp.teamCn}_交易汇总海报",
            onRetry = {
                sBmp = null
                sErr = false
                sLoading = true
                sTick++
            },
            onDismiss = { summarySpec = null },
        )
    }

    if (showFilterSheet) {
        TradeFilterSheet(
            followOnly = ui.followOnly,
            teamKeys = ui.teamKeys,
            includeOfficialOther = ui.includeOfficialOther,
            onFollowOnlyChange = { v -> vm.setFollowOnly(v) },
            onIncludeOtherChange = { v -> vm.setIncludeOfficialOther(v) },
            onToggleTeam = { vm.toggleTeamKey(it) },
            onReset = { vm.resetFilters() },
            onDismiss = { showFilterSheet = false },
        )
    }
}

@Composable
private fun ThSkeletonCard() {
    val colors = LiquidTheme.colors
    Column(
        modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.width(84.dp).height(16.dp).clip(RoundedCornerShape(6.dp)).background(colors.innerFill))
        Box(Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(6.dp)).background(colors.innerFill))
        Box(Modifier.fillMaxWidth(0.68f).height(16.dp).clip(RoundedCornerShape(6.dp)).background(colors.innerFill))
        Box(Modifier.width(110.dp).height(14.dp).clip(RoundedCornerShape(6.dp)).background(colors.innerFill))
    }
}

@Composable
private fun TradeEntryCard(
    entry: TradeHubEntry,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpenTeam: (TeamDetailRoute) -> Unit,
    onSharePoster: (TradeHubEntry) -> Unit = {},
    translation: String? = null,
) {
    val colors = LiquidTheme.colors
    val reduceMotion = LocalMotionReduced.current
    val nowMs = remember(entry.id, entry.timeMs) { System.currentTimeMillis() }
    val twoWay = entry.teamAGets.isNotEmpty() && entry.teamBGets.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = if (reduceMotion) snap() else tween(220, easing = FastOutSlowInEasing))
            .glassCard(20.dp)
            .padding(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                BasicText(entry.kindLabel, style = thText(colors.accentText, 13, 18, FontWeight.SemiBold), maxLines = 1)
                if (entry.origin.startsWith("shams")) {
                    Spacer(Modifier.width(6.dp))
                    BasicText(
                        text = if (entry.origin == "shams_official") "官方已核对" else "Shams 确认",
                        style = thText(colors.text3, 11, 16),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            BasicText(TradeHubLogic.timeLabel(entry.timeMs, nowMs), style = thText(colors.text3, 12, 16), maxLines = 1)
        }

        if (twoWay) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                verticalAlignment = Alignment.Top,
            ) {
                TradeSideColumn(
                    name = entry.teamACn,
                    logo = entry.teamALogo,
                    espnTeamId = entry.teamAId,
                    assets = entry.teamAGets,
                    onOpenTeam = onOpenTeam,
                    modifier = Modifier.weight(1f),
                    alignEnd = false,
                    actionLabel = entry.teamAActionLabel,
                )
                Box(
                    modifier = Modifier.width(44.dp).height(44.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier.size(30.dp).background(colors.innerFill, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        AppIcon(pathData = AppIcons.Swap, tint = colors.accentText, size = 16.dp, strokeWidth = 1.8f)
                    }
                }
                TradeSideColumn(
                    name = entry.teamBCn,
                    logo = entry.teamBLogo,
                    espnTeamId = entry.teamBId,
                    assets = entry.teamBGets,
                    onOpenTeam = onOpenTeam,
                    modifier = Modifier.weight(1f),
                    alignEnd = true,
                    actionLabel = entry.teamBActionLabel,
                )
            }
        } else if (entry.origin.startsWith("shams")) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .then(
                            if (entry.teamAId.isNotBlank()) {
                                Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(role = Role.Button) {
                                        onOpenTeam(TeamDetailRoute(entry.teamAId, entry.teamACn, entry.teamALogo))
                                    }
                            } else Modifier,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MatchTeamBadge(entry.teamALogo, entry.teamACn, size = 24.dp)
                    Spacer(Modifier.width(7.dp))
                    BasicText(
                        entry.teamACn,
                        style = thText(colors.text1, 15, 20, FontWeight.SemiBold),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
                Box(modifier = Modifier.width(24.dp).height(24.dp), contentAlignment = Alignment.Center) {
                    AppIcon(pathData = AppIcons.Swap, tint = colors.accentText, size = 16.dp, strokeWidth = 1.8f)
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .then(
                            if (entry.teamBId.isNotBlank()) {
                                Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(role = Role.Button) {
                                        onOpenTeam(TeamDetailRoute(entry.teamBId, entry.teamBCn, entry.teamBLogo))
                                    }
                            } else Modifier,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                ) {
                    BasicText(
                        entry.teamBCn,
                        style = thText(colors.text1, 15, 20, FontWeight.SemiBold),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.width(7.dp))
                    MatchTeamBadge(entry.teamBLogo, entry.teamBCn, size = 24.dp)
                }
            }
            val summaryText = (if (!translation.isNullOrBlank()) translation else entry.rawText).take(120)
            if (summaryText.isNotBlank()) {
                BasicText(
                    text = summaryText,
                    style = thText(colors.text1, 13, 18),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    maxLines = 3,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .heightIn(min = 44.dp)
                    .then(
                        if (entry.teamAId.isNotBlank()) {
                            Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(role = Role.Button) {
                                    onOpenTeam(TeamDetailRoute(entry.teamAId, entry.teamACn, entry.teamALogo))
                                }
                        } else Modifier,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MatchTeamBadge(entry.teamALogo, entry.teamACn, size = 24.dp)
                Spacer(Modifier.width(8.dp))
                BasicText(entry.teamACn, style = thText(colors.text1, 15, 20, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            val oneWayLines = entry.teamAGets.ifEmpty { listOf(entry.rawText) }.filter { it.isNotBlank() }
            if (oneWayLines.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    oneWayLines.take(4).forEach { line ->
                        BasicText(line, style = thText(colors.text1, 13, 18), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText("英文原文", style = thText(colors.text3, 12, 16), modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .widthIn(min = 44.dp)
                    .liquidRowPress(RoundedCornerShape(8.dp), role = Role.Button, onClick = onToggleExpand),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = if (expanded) "收起" else "展开",
                    style = thText(colors.accentText, 14, 20, FontWeight.Medium),
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .liquidRowPress(RoundedCornerShape(8.dp), role = Role.Button, onClick = { onSharePoster(entry) }),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(pathData = AppIcons.Share, tint = colors.text2, size = 18.dp)
            }
        }
        if (expanded) {
            BasicText(
                text = entry.rawText,
                style = thText(colors.text2, 14, 20),
                maxLines = Int.MAX_VALUE,
                softWrap = true,
                overflow = TextOverflow.Visible,
                modifier = Modifier.padding(top = 4.dp, bottom = 6.dp),
            )
        }
    }
}

@Composable
private fun TradeSideColumn(
    name: String,
    logo: String?,
    espnTeamId: String,
    assets: List<String>,
    onOpenTeam: (TeamDetailRoute) -> Unit,
    modifier: Modifier = Modifier,
    alignEnd: Boolean = false,
    actionLabel: String = "得到",
) {
    val colors = LiquidTheme.colors
    Column(
        modifier = modifier,
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 44.dp)
                .then(
                    if (espnTeamId.isNotBlank()) {
                        Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button) { onOpenTeam(TeamDetailRoute(espnTeamId, name, logo)) }
                    } else Modifier,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (alignEnd) {
                BasicText(actionLabel, style = thText(colors.text3, 11, 13), maxLines = 1, softWrap = false)
                Spacer(Modifier.width(6.dp))
                BasicText(
                    text = name,
                    style = thText(colors.text1, 15, 20, FontWeight.SemiBold),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(7.dp))
                MatchTeamBadge(logo, name, size = 24.dp)
            } else {
                MatchTeamBadge(logo, name, size = 24.dp)
                Spacer(Modifier.width(7.dp))
                BasicText(
                    text = name,
                    style = thText(colors.text1, 15, 20, FontWeight.SemiBold),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(6.dp))
                BasicText(actionLabel, style = thText(colors.text3, 11, 13), maxLines = 1, softWrap = false)
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
            horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
        ) {
            assets.take(4).forEach { asset ->
                val draftLike = isDraftLikeAsset(asset)
                BasicText(
                    text = asset,
                    style = (if (draftLike) thText(colors.text2, 13, 18, FontWeight.Normal) else thText(colors.text1, 13, 18, FontWeight.Medium))
                        .copy(textAlign = if (alignEnd) TextAlign.End else TextAlign.Start),
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (assets.size > 4) {
                BasicText("等 ${assets.size} 项", style = thText(colors.text3, 12, 16), maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun OfficialOtherCard(
    entry: TradeHubEntry,
    zhText: String?,
    manualOriginal: Boolean,
    translateFailed: Boolean,
    onToggleOriginal: () -> Unit,
    onOpenTeam: (TeamDetailRoute) -> Unit,
    inTranslationBatch: Boolean = true,
    onRequestTranslation: () -> Unit = {},
) {
    val colors = LiquidTheme.colors
    val nowMs = remember(entry.id, entry.timeMs) { System.currentTimeMillis() }
    val hasZh = !zhText.isNullOrBlank()
    val isOriginal = manualOriginal || !hasZh
    val bodyText = if (isOriginal) entry.rawText else zhText.orEmpty()
    val statusText = when {
        !hasZh && translateFailed -> "翻译暂不可用"
        !hasZh && manualOriginal -> "英文原文"
        !hasZh -> if (inTranslationBatch) "翻译中…" else "英文原文"
        isOriginal -> "英文原文"
        else -> "机器翻译"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(20.dp)
            .padding(start = 14.dp, end = 14.dp, top = 13.dp, bottom = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(entry.kindLabel, style = thText(colors.text2, 13, 18, FontWeight.SemiBold), maxLines = 1)
            BasicText(TradeHubLogic.timeLabel(entry.timeMs, nowMs), style = thText(colors.text3, 12, 16), maxLines = 1)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
                .heightIn(min = 44.dp)
                .then(
                    if (entry.teamAId.isNotBlank()) {
                        Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button) {
                                onOpenTeam(TeamDetailRoute(entry.teamAId, entry.teamACn, entry.teamALogo))
                            }
                    } else Modifier,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MatchTeamBadge(entry.teamALogo, entry.teamACn, size = 24.dp)
            Spacer(Modifier.width(8.dp))
            BasicText(entry.teamACn, style = thText(colors.text1, 15, 20, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        BasicText(
            text = bodyText,
            style = thText(colors.text1, 14, 20),
            modifier = Modifier.padding(top = 4.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = statusText,
                style = thText(colors.text3, 12, 16),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (hasZh) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .widthIn(min = 44.dp)
                        .liquidRowPress(RoundedCornerShape(8.dp), role = Role.Button, onClick = onToggleOriginal),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = if (isOriginal) "查看译文" else "查看原文",
                        style = thText(colors.accentText, 14, 20, FontWeight.Medium),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .widthIn(min = 44.dp)
                        .liquidRowPress(RoundedCornerShape(8.dp), role = Role.Button, onClick = onRequestTranslation),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = "翻译",
                        style = thText(colors.accentText, 14, 20, FontWeight.Medium),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun ShamsCard(
    entry: TradeHubEntry,
    zhText: String?,
    manualOriginal: Boolean,
    translateFailed: Boolean,
    onToggleOriginal: () -> Unit,
    onSharePoster: (TradeHubEntry) -> Unit = {},
    inTranslationBatch: Boolean = true,
    onRequestTranslation: () -> Unit = {},
) {
    val colors = LiquidTheme.colors
    val context = LocalContext.current
    val nowMs = remember(entry.id, entry.timeMs) { System.currentTimeMillis() }
    val hasZh = !zhText.isNullOrBlank()
    val isOriginal = manualOriginal || !hasZh
    val bodyText = if (isOriginal) entry.rawText else zhText.orEmpty()

    val statusText = when {
        !hasZh && translateFailed -> "翻译暂不可用"
        !hasZh && manualOriginal -> "英文原文"
        !hasZh -> if (inTranslationBatch) "翻译中…" else "英文原文"
        isOriginal -> "英文原文"
        else -> "机器翻译"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(20.dp)
            .padding(start = 14.dp, end = 14.dp, top = 13.dp, bottom = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText("Shams 爆料", style = thText(colors.accentText, 13, 18, FontWeight.SemiBold), maxLines = 1, softWrap = false)
            Row(verticalAlignment = Alignment.CenterVertically) {
                entry.relatedLogoUrls.take(3).forEachIndexed { idx, logo ->
                    MatchTeamBadge(
                        logoUrl = logo,
                        teamName = entry.relatedTeamKeys.getOrNull(idx).orEmpty(),
                        size = 18.dp,
                        modifier = if (idx > 0) Modifier.padding(start = 2.dp) else Modifier,
                    )
                }
                Spacer(Modifier.width(8.dp))
                BasicText(TradeHubLogic.timeLabel(entry.timeMs, nowMs), style = thText(colors.text3, 12, 16), maxLines = 1, softWrap = false)
            }
        }

        BasicText(
            text = bodyText,
            style = thText(colors.text1, 15, 22, FontWeight.Normal),
            modifier = Modifier.padding(top = 8.dp),
        )

        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = statusText,
                style = thText(colors.text3, 12, 16),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (hasZh) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .widthIn(min = 44.dp)
                        .liquidRowPress(RoundedCornerShape(8.dp), role = Role.Button, onClick = onToggleOriginal),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = if (isOriginal) "查看译文" else "查看原文",
                        style = thText(colors.accentText, 14, 20, FontWeight.Medium),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .widthIn(min = 44.dp)
                        .liquidRowPress(RoundedCornerShape(8.dp), role = Role.Button, onClick = onRequestTranslation),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = "翻译",
                        style = thText(colors.accentText, 14, 20, FontWeight.Medium),
                        maxLines = 1,
                    )
                }
            }
            if (isOriginal && entry.webUrl.isNotBlank()) {
                Spacer(Modifier.width(14.dp))
                Box(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .widthIn(min = 44.dp)
                        .liquidRowPress(RoundedCornerShape(8.dp), role = Role.Button) {
                            val ok = runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(entry.webUrl)))
                            }.isSuccess
                            if (!ok) LiquidToastBus.show("未找到可打开链接的应用")
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText("原帖 ↗", style = thText(colors.text2, 13, 18, FontWeight.Medium), maxLines = 1, softWrap = false)
                }
            }
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .liquidRowPress(RoundedCornerShape(8.dp), role = Role.Button, onClick = { onSharePoster(entry) }),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(pathData = AppIcons.Share, tint = colors.text2, size = 18.dp)
            }
        }
    }
}

@Composable
private fun TradeFilterSheet(
    followOnly: Boolean,
    teamKeys: Set<String>,
    includeOfficialOther: Boolean,
    onFollowOnlyChange: (Boolean) -> Unit,
    onIncludeOtherChange: (Boolean) -> Unit,
    onToggleTeam: (String) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LiquidTheme.colors
    val reduceMotion = LocalMotionReduced.current
    val enterAnim = remember { Animatable(if (reduceMotion) 1f else 0f) }
    var closing by remember { mutableStateOf(false) }
    val sheetScope = rememberCoroutineScope()
    val latestOnDismiss = rememberUpdatedState(onDismiss)
    val requestClose: () -> Unit = {
        if (!closing) {
            closing = true
            if (reduceMotion) {
                onDismiss()
            } else {
                sheetScope.launch {
                    enterAnim.animateTo(0f, tween(180, easing = FastOutLinearInEasing))
                    latestOnDismiss.value()
                }
            }
        }
    }
    LaunchedEffect(Unit) {
        if (reduceMotion) enterAnim.snapTo(1f)
        else enterAnim.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
    }

    Dialog(
        onDismissRequest = { requestClose() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val maxPanelH = maxHeight - 96.dp
            val travelPx = with(LocalDensity.current) { maxHeight.toPx() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = enterAnim.value }
                    .background(LiquidDialogOverlayColor(colors.isDark))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { requestClose() },
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 20.dp)
                    .fillMaxWidth()
                    .graphicsLayer { translationY = (1f - enterAnim.value) * travelPx },
            ) {
                LiquidDialogPanel(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = maxPanelH)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp)
                            .padding(bottom = 14.dp),
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(28.dp).padding(top = 8.dp),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(percent = 50))
                                    .background(if (colors.isDark) Color(0xFF636366) else Color(0xFFC7C7CC)),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicText("筛选", style = thText(colors.text1, 17, 22, FontWeight.SemiBold), maxLines = 1)
                            Spacer(Modifier.weight(1f))
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .widthIn(min = 44.dp)
                                    .liquidRowPress(Capsule(), role = Role.Button, onClick = onReset),
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText("重置", style = thText(colors.accentText, 14, 20, FontWeight.Medium), maxLines = 1, softWrap = false)
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(colors.innerFill),
                        ) {
                            TradeSwitchRow(
                                title = "只看我的关注球队",
                                checked = followOnly,
                                onCheckedChange = onFollowOnlyChange,
                            )
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp)
                                    .height(0.5.dp)
                                    .background(colors.hairline),
                            )
                            TradeSwitchRow(
                                title = "包含官方签约 / 裁减记录",
                                checked = includeOfficialOther,
                                onCheckedChange = onIncludeOtherChange,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 16.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicText("指定球队", style = thText(colors.text2, 13, 18, FontWeight.SemiBold), maxLines = 1)
                            BasicText("不选为全部球队", style = thText(colors.text3, 12, 16), maxLines = 1)
                        }

                        Column(modifier = Modifier.alpha(if (followOnly) 0.45f else 1f)) {
                            ALL_NBA_TEAM_KEYS.chunked(4).forEach { rowKeys ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    rowKeys.forEach { key ->
                                        val cn = TeamDirectory.cnNameForKey(key) ?: key.removePrefix("nba:")
                                        val selected = key in teamKeys
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .clickable(
                                                    enabled = !followOnly,
                                                    role = Role.Button,
                                                    onClick = { onToggleTeam(key) },
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(36.dp)
                                                    .then(
                                                        if (selected) {
                                                            Modifier.solidGlassButton(Capsule())
                                                        } else {
                                                            Modifier
                                                                .clip(Capsule())
                                                                .background(colors.innerFill)
                                                                .border(1.dp, colors.hairline, Capsule())
                                                        },
                                                    )
                                                    .padding(horizontal = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center,
                                            ) {
                                                MatchTeamBadge(
                                                    logoUrl = TradeHubLogic.nbaLogoUrlForKey(key),
                                                    teamName = cn,
                                                    size = 16.dp,
                                                )
                                                Spacer(Modifier.width(3.dp))
                                                BasicText(
                                                    text = cn,
                                                    style = if (selected) {
                                                        thText(colors.accentText, 12, 16, FontWeight.SemiBold)
                                                    } else {
                                                        thText(colors.text1, 12, 16, FontWeight.Normal)
                                                    },
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                    if (rowKeys.size < 4) {
                                        repeat(4 - rowKeys.size) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        SectionFooter("开启「只看我的关注球队」时手动选队不生效，手动选队会自动关闭该开关。球队筛选同时作用于官方交易与 Shams 爆料。")

                        Spacer(Modifier.height(8.dp))
                        LiquidDialogButton(
                            text = "完成",
                            primary = true,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onDismiss,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TradeSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = LiquidTheme.colors
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .toggleable(
                value = checked,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
                onValueChange = { v -> if (hapticsEnabled) view.performHapticFeedback(AppHapticLogic.constantForToggle()); onCheckedChange(v) },
            )
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        BasicText(
            title,
            style = thText(colors.text1, 17, 22),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        GlassSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            reduceMotion = LocalMotionReduced.current,
        )
    }
}


@Composable
private fun TradeSimSolidSwapGlyph() {
    Box(
        modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(Color.White),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(20.dp)) {
            val w = size.width
            val h = size.height
            val p1 = androidx.compose.ui.graphics.Path().apply {
                moveTo(0.08f * w, 0.2f * h)
                lineTo(0.66f * w, 0.2f * h)
                lineTo(0.66f * w, 0.08f * h)
                lineTo(0.96f * w, 0.29f * h)
                lineTo(0.66f * w, 0.5f * h)
                lineTo(0.66f * w, 0.38f * h)
                lineTo(0.08f * w, 0.38f * h)
                close()
            }
            val p2 = androidx.compose.ui.graphics.Path().apply {
                moveTo(0.92f * w, 0.62f * h)
                lineTo(0.34f * w, 0.62f * h)
                lineTo(0.34f * w, 0.5f * h)
                lineTo(0.04f * w, 0.71f * h)
                lineTo(0.34f * w, 0.92f * h)
                lineTo(0.34f * w, 0.8f * h)
                lineTo(0.92f * w, 0.8f * h)
                close()
            }
            drawPath(path = p1, color = Color(0xFFD93025))
            drawPath(path = p2, color = Color(0xFFD93025))
        }
    }
}
