package com.yiyu.app.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kyant.shapes.Capsule
import com.yiyu.app.data.PlayerSearchCandidate
import com.yiyu.app.data.PlayerTeamExtraLogic
import com.yiyu.app.data.SearchDirectLogic
import com.yiyu.app.data.SettingsStore
import com.yiyu.app.data.buildPlayerCompareMetrics
import com.yiyu.app.data.compareBrandHexPair
import com.yiyu.app.data.compareSalaryText
import com.yiyu.app.data.decodeRecentEntries
import com.yiyu.app.data.pickerHeadshotUrl
import com.yiyu.app.data.remainingYearsText
import com.yiyu.app.poster.PlayerComparePosterData
import com.yiyu.app.poster.renderPlayerComparePoster
import com.yiyu.app.ui.components.AppIcon
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.LiquidDialogButton
import com.yiyu.app.ui.components.LiquidToastBus
import com.yiyu.app.ui.components.MatchTeamBadge
import com.yiyu.app.ui.components.PosterPreviewDialog
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.components.liquidRowPress
import com.yiyu.app.ui.liquidglass.LargeSegmentedControl
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.LocalContentBackdrop
import com.yiyu.app.ui.liquidglass.TopBarIconButton
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.liquidglass.solidGlassButton
import com.yiyu.app.ui.state.CompareSide
import com.yiyu.app.ui.state.PlayerCompareUiState
import com.yiyu.app.ui.state.PlayerCompareViewModel
import kotlinx.coroutines.CancellationException

private fun cpText(
    color: Color,
    sp: Int,
    lh: Int,
    weight: FontWeight = FontWeight.Normal,
    align: TextAlign = TextAlign.Start,
    tnum: Boolean = false,
): TextStyle = TextStyle(
    color = color,
    fontSize = sp.sp,
    fontWeight = weight,
    lineHeight = lh.sp,
    letterSpacing = 0.sp,
    lineHeightStyle = LiquidLineHeightStyle,
    textAlign = align,
    fontFeatureSettings = if (tnum) "tnum" else null,
)

private fun cpHexColor(hex: String, fallback: Color): Color =
    runCatching { Color(hex.trim().removePrefix("#").toLong(16) or 0xFF000000L) }.getOrDefault(fallback)

@Composable
fun PlayerCompareScreen(
    routeLeftId: String,
    routeRightId: String,
    vm: PlayerCompareViewModel,
    onBack: () -> Unit,
    onOpenPlayer: (String) -> Unit = {},
    settingsStore: SettingsStore,
) {
    val colors = LiquidTheme.colors
    val context = androidx.compose.ui.platform.LocalContext.current
    val ui by vm.ui.collectAsStateWithLifecycle()
    val settings by settingsStore.settings.collectAsStateWithLifecycle()

    var pickerTarget by remember { mutableStateOf<String?>(null) }
    var showPoster by remember { mutableStateOf(false) }
    var pBmp by remember { mutableStateOf<Bitmap?>(null) }
    var pLoading by remember { mutableStateOf(false) }
    var pErr by remember { mutableStateOf(false) }
    var pTick by remember { mutableIntStateOf(0) }

    val daListState = rememberLazyListState()
    val heListState = rememberLazyListState()
    val saListState = rememberLazyListState()

    LaunchedEffect(routeLeftId, routeRightId) { vm.ensureLoaded() }

    val isDark = colors.isDark
    val leftNameNow = vm.sideDisplayName(ui.left)
    val rightNameNow = vm.sideDisplayName(ui.right)

    LaunchedEffect(showPoster, pTick, ui.year, ui.stageType, ui.left.athleteId, ui.right.athleteId, isDark) {
        if (!showPoster) return@LaunchedEffect
        pLoading = true
        pErr = false
        pBmp = null
        try {
            val s = vm.ui.value
            val (cA, cB) = vm.loadContractsForPoster()
            val teamACn = s.left.profile?.teamNameCn.orEmpty()
            val teamBCn = s.right.profile?.teamNameCn.orEmpty()
            val (hexA, hexB) = compareBrandHexPair(teamACn, teamBCn, dark = isDark)
            val spec = PlayerComparePosterData(
                filterLabel = "${PlayerTeamExtraLogic.contractSeasonLabel(s.year)} · ${if (s.stageType == 2) "常规赛" else "季后赛"}",
                stageLabel = if (s.stageType == 2) "常规赛场均" else "季后赛场均",
                salaryLabel = "${PlayerTeamExtraLogic.contractSeasonLabel(s.year)} 赛季 · 单位百万美元",
                leftName = vm.sideDisplayName(s.left),
                leftTeamName = teamACn,
                leftLogoUrl = s.left.profile?.teamLogoUrl,
                leftHeadshotUrl = pickerHeadshotUrl(s.left.profile?.headshotUrl, s.left.athleteId).ifBlank { null },
                rightName = vm.sideDisplayName(s.right),
                rightTeamName = teamBCn,
                rightLogoUrl = s.right.profile?.teamLogoUrl,
                rightHeadshotUrl = pickerHeadshotUrl(s.right.profile?.headshotUrl, s.right.athleteId).ifBlank { null },
                metrics = buildPlayerCompareMetrics(s.left.averagesMap[s.year], s.right.averagesMap[s.year]),
                brandAHex = hexA,
                brandBHex = hexB,
                salaryA = compareSalaryText(cA, s.year),
                salaryB = compareSalaryText(cB, s.year),
                salarySubA = remainingYearsText(cA, s.year),
                salarySubB = remainingYearsText(cB, s.year),
            )
            pBmp = renderPlayerComparePoster(context, spec, dark = isDark)
            pLoading = false
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            pErr = true
            pLoading = false
        }
    }

    SubPageScaffold(
        title = "球员对比",
        onBack = onBack,
        rightAction = { bd ->
            TopBarIconButton(
                iconPath = AppIcons.Share,
                contentDescription = "分享球员对比",
                onClick = {
                    val cur = vm.ui.value
                    if (cur.left.profile == null || cur.right.profile == null) {
                        LiquidToastBus.show("球员数据加载中，请稍后再试")
                    } else {
                        showPoster = true
                        pTick++
                    }
                },
                backdrop = bd,
            )
        },
    ) { pad ->
        val listPad = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 2.dp,
            bottom = maxOf(28.dp, pad.calculateBottomPadding()),
        )
        Column(modifier = Modifier.fillMaxSize().background(colors.bgBase)) {
            Spacer(Modifier.height(pad.calculateTopPadding()))
            Column(
                modifier = Modifier.fillMaxWidth().background(colors.bgBase).padding(horizontal = 16.dp).padding(bottom = 8.dp),
            ) {
                LargeSegmentedControl(
                    options = listOf("数据", "热图", "薪资"),
                    selectedIndex = ui.selectedTab,
                    onSelected = { vm.selectTab(it) },
                    backdrop = LocalContentBackdrop.current,
                    reduceMotion = settings.motionReduced,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (ui.selectedTab != 2) {
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        ExtSeasonDropdown(
                            selectedYear = ui.year,
                            onSelect = { vm.selectFilter(it, ui.stageType) },
                        )
                        Spacer(Modifier.width(10.dp))
                        ExtRegPostSegment(
                            selectedType = ui.stageType,
                            onSelect = { vm.selectFilter(ui.year, it) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (ui.selectedTab) {
                    0 -> LazyColumn(
                        state = daListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = listPad,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item(key = "pc_header", contentType = "pc_header") {
                            CompareHeaderCards(
                                ui = ui,
                                leftName = vm.sideDisplayName(ui.left),
                                rightName = vm.sideDisplayName(ui.right),
                                onOpenPlayer = onOpenPlayer,
                                onChangeSide = { which -> pickerTarget = if (which == 0) "L" else "R" },
                            )
                        }
                        item(key = "pc_metrics", contentType = "pc_metrics") {
                            CompareMetricsCard(ui, vm.sideDisplayName(ui.left), vm.sideDisplayName(ui.right))
                        }
                    }
                    1 -> LazyColumn(
                        state = heListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = listPad,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item(key = "pc_heat_header", contentType = "pc_header") {
                            CompareHeaderCards(
                                ui = ui,
                                leftName = vm.sideDisplayName(ui.left),
                                rightName = vm.sideDisplayName(ui.right),
                                onOpenPlayer = onOpenPlayer,
                                onChangeSide = { which -> pickerTarget = if (which == 0) "L" else "R" },
                            )
                        }
                        item(key = "pc_heat_left", contentType = "heat_card") {
                            CompareHeatCard(side = ui.left, displayName = vm.sideDisplayName(ui.left), onRetry = { vm.ensureHeatmapsLoaded(force = true) })
                        }
                        item(key = "pc_heat_right", contentType = "heat_card") {
                            CompareHeatCard(side = ui.right, displayName = vm.sideDisplayName(ui.right), onRetry = { vm.ensureHeatmapsLoaded(force = true) })
                        }
                    }
                    2 -> LazyColumn(
                        state = saListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = listPad,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item(key = "pc_salary_header", contentType = "pc_header") {
                            CompareHeaderCards(
                                ui = ui,
                                leftName = vm.sideDisplayName(ui.left),
                                rightName = vm.sideDisplayName(ui.right),
                                onOpenPlayer = onOpenPlayer,
                                onChangeSide = { which -> pickerTarget = if (which == 0) "L" else "R" },
                            )
                        }
                        item(key = "pc_salary_cur", contentType = "salary_cur") {
                            CompareCurrentSalaryCard(ui)
                        }
                        item(key = "pc_salary_years", contentType = "salary_years") {
                            CompareYearlySalaryCard(ui)
                        }
                        item(key = "pc_salary_note", contentType = "footer") {
                            SectionFooter("单位 M = 百万美元，薪资数据来自 ESPN 合同接口")
                        }
                    }
                    else -> Unit
                }
            }
        }
    }

    val target = pickerTarget
    if (target != null) {
        PlayerPickerSheet(
            targetLabel = if (target == "L") "左侧球员" else "右侧球员",
            currentLeftId = ui.left.athleteId,
            currentRightId = ui.right.athleteId,
            settings = settings,
            onLoadPool = { vm.loadPlayerSearchPool() },
            onDismiss = { pickerTarget = null },
            onSelect = { id, name ->
                val otherId = if (target == "L") ui.right.athleteId else ui.left.athleteId
                if (id == otherId) {
                    LiquidToastBus.show("两侧请选择不同球员")
                } else {
                    vm.setPlayer(if (target == "L") 0 else 1, id, name)
                    pickerTarget = null
                }
            },
        )
    }

    if (showPoster) {
        PosterPreviewDialog(
            title = "球员对比海报",
            bitmap = pBmp,
            loading = pLoading,
            error = pErr,
            fileNameHint = "${leftNameNow}_${rightNameNow}_球员对比",
            onRetry = { pTick++ },
            onDismiss = { showPoster = false },
        )
    }
}

@Composable
private fun CompareHeaderCards(
    ui: PlayerCompareUiState,
    leftName: String,
    rightName: String,
    onOpenPlayer: (String) -> Unit,
    onChangeSide: (Int) -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Box(modifier = Modifier.weight(1f)) {
                CompareSideHeaderCard(side = ui.left, displayName = leftName, onOpenPlayer = onOpenPlayer, onChange = { onChangeSide(0) })
            }
            Spacer(Modifier.width(52.dp))
            Box(modifier = Modifier.weight(1f)) {
                CompareSideHeaderCard(side = ui.right, displayName = rightName, onOpenPlayer = onOpenPlayer, onChange = { onChangeSide(1) })
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(40.dp)
                .clip(CircleShape)
                .background(if (ui.left.athleteId.isEmpty() && ui.right.athleteId.isEmpty()) LiquidTheme.colors.l2Bg else Color(0xFFF9FAFD).let { if (LiquidTheme.colors.isDark) Color(0xFF24272D) else it })
                .border(1.dp, LiquidTheme.colors.hairline, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            BasicText("VS", style = cpText(LiquidTheme.colors.accentText, 13, 18, FontWeight.ExtraBold), maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun CompareSideHeaderCard(
    side: CompareSide,
    displayName: String,
    onOpenPlayer: (String) -> Unit,
    onChange: () -> Unit,
) {
    val colors = LiquidTheme.colors
    val teamCn = side.profile?.teamNameCn.orEmpty()
    val logoUrl = side.profile?.teamLogoUrl
    val headUrl = pickerHeadshotUrl(side.profile?.headshotUrl, side.athleteId)
    Column(
        modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (side.athleteId.isNotBlank()) {
                        Modifier.liquidRowPress(RoundedCornerShape(12.dp), role = Role.Button) { onOpenPlayer(side.athleteId) }
                    } else Modifier,
                )
                .padding(vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CompareAvatar(headUrl, displayName, 48.dp)
            Spacer(Modifier.height(4.dp))
            BasicText(
                text = if (side.loading && side.profile == null) "加载中…" else displayName,
                style = cpText(colors.text1, 15, 20, FontWeight.SemiBold),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier.height(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (logoUrl != null && logoUrl.isNotBlank()) {
                    AsyncImage(model = logoUrl, contentDescription = null, modifier = Modifier.size(12.dp), contentScale = ContentScale.Fit)
                    Spacer(Modifier.width(4.dp))
                }
                BasicText(
                    text = teamCn.ifBlank { "NBA" },
                    style = cpText(colors.text3, 11, 16),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 104.dp),
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp)
                .liquidRowPress(Capsule(), role = Role.Button, onClick = onChange)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().height(28.dp).clip(Capsule()).background(colors.innerFill),
                contentAlignment = Alignment.Center,
            ) {
                BasicText("换人", style = cpText(colors.accentText, 12, 16, FontWeight.Medium), maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun CompareAvatar(url: String, fallbackName: String, sizeDp: androidx.compose.ui.unit.Dp) {
    val colors = LiquidTheme.colors
    Box(
        modifier = Modifier.size(sizeDp).clip(CircleShape).background(colors.innerFill),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = fallbackName.trim().take(1).ifBlank { "球" },
            style = cpText(colors.text2, 14, 20, FontWeight.SemiBold),
            maxLines = 1,
            softWrap = false,
        )
        if (url.isNotBlank()) {
            AsyncImage(model = url, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
    }
}

@Composable
private fun CompareMetricsCard(ui: PlayerCompareUiState, leftName: String, rightName: String) {
    val colors = LiquidTheme.colors
    val teamACn = ui.left.profile?.teamNameCn.orEmpty()
    val teamBCn = ui.right.profile?.teamNameCn.orEmpty()
    val (hexA, hexB) = compareBrandHexPair(teamACn, teamBCn, dark = colors.isDark)
    val cA = cpHexColor(hexA, colors.accent)
    val cB = cpHexColor(hexB, colors.accent)
    val rows = remember(ui.left.averagesMap[ui.year], ui.right.averagesMap[ui.year], ui.year) {
        buildPlayerCompareMetrics(ui.left.averagesMap[ui.year], ui.right.averagesMap[ui.year])
    }
    val loadingNow = ui.left.loading || ui.right.loading

    Column(modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(14.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BasicText("基础数据对比", style = cpText(colors.text1, 15, 20, FontWeight.SemiBold), modifier = Modifier.weight(1f), maxLines = 1)
            BasicText(if (ui.stageType == 2) "常规赛场均" else "季后赛场均", style = cpText(colors.text3, 12, 16), maxLines = 1, softWrap = false)
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(cA))
                Spacer(Modifier.width(5.dp))
                BasicText(teamACn.ifBlank { "左方" }, style = cpText(colors.text2, 11, 16), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
            BasicText(
                text = "左：$leftName / 右：$rightName",
                style = cpText(colors.text3, 11, 16),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                BasicText(teamBCn.ifBlank { "右方" }, style = cpText(colors.text2, 11, 16), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.width(5.dp))
                Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(cB))
            }
        }
        Spacer(Modifier.height(6.dp))

        if (loadingNow) {
            repeat(8) {
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.width(64.dp).height(16.dp).clip(RoundedCornerShape(6.dp)).background(colors.innerFill))
                        Spacer(Modifier.weight(1f))
                        Box(Modifier.width(60.dp).height(14.dp).clip(RoundedCornerShape(6.dp)).background(colors.innerFill))
                        Spacer(Modifier.weight(1f))
                        Box(Modifier.width(64.dp).height(16.dp).clip(RoundedCornerShape(6.dp)).background(colors.innerFill))
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(colors.innerFill))
                }
            }
        } else {
            rows.forEach { row ->
                val leftStyle = when (row.winner) {
                    1 -> cpText(colors.text1, 14, 20, FontWeight.ExtraBold)
                    2 -> cpText(colors.text2, 14, 20, FontWeight.Normal)
                    else -> cpText(colors.text2, 14, 20, FontWeight.Medium)
                }
                val rightStyle = when (row.winner) {
                    2 -> cpText(colors.text1, 14, 20, FontWeight.ExtraBold, align = TextAlign.End)
                    1 -> cpText(colors.text2, 14, 20, FontWeight.Normal, align = TextAlign.End)
                    else -> cpText(colors.text2, 14, 20, FontWeight.Medium, align = TextAlign.End)
                }
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        BasicText(
                            text = row.leftText,
                            style = leftStyle,
                            modifier = Modifier.width(76.dp),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        BasicText(
                            text = row.label,
                            style = cpText(colors.text2, 12, 16),
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            softWrap = false,
                        )
                        BasicText(
                            text = row.rightText,
                            style = rightStyle,
                            modifier = Modifier.width(76.dp),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        CompareHalfBar(row.leftFillPct, cA, colors.innerFill, Modifier.weight(1f))
                        Spacer(Modifier.width(4.dp))
                        CompareHalfBar(row.rightFillPct, cB, colors.innerFill, Modifier.weight(1f))
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        BasicText(
            "比例条：命中率按 0~100% 刻度，其余按两者较高值归一",
            style = cpText(colors.text3, 11, 16),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun CompareHalfBar(fillPct: Float, fillColor: Color, trackColor: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.height(5.dp).clip(RoundedCornerShape(3.dp)).background(trackColor),
    ) {
        val f = (fillPct / 100f).coerceIn(0f, 1f)
        if (f > 0f) {
            Box(
                modifier = Modifier.fillMaxWidth(f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(fillColor),
            )
        }
    }
}

@Composable
private fun CompareHeatCard(side: CompareSide, displayName: String, onRetry: () -> Unit) {
    val colors = LiquidTheme.colors
    val teamCn = side.profile?.teamNameCn.orEmpty()
    Column(modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            MatchTeamBadge(side.profile?.teamLogoUrl, teamCn, size = 16.dp)
            Spacer(Modifier.width(6.dp))
            BasicText(
                text = "$displayName · $teamCn",
                style = cpText(colors.text1, 13, 18, FontWeight.SemiBold),
                modifier = Modifier.weight(1f),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.width(6.dp))
            BasicText("官方热区 · 命中率 / 命中-出手", style = cpText(colors.text3, 10, 14), maxLines = 1, softWrap = false)
        }
        Spacer(Modifier.height(8.dp))
        HeatLegendRow(isDark = colors.isDark)
        Spacer(Modifier.height(6.dp))
        val hd = side.heatData
        if (hd != null) {
            OfficialHeatmapCanvas(
                data = hd,
                modifier = Modifier.fillMaxWidth().aspectRatio(750f / 616f),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(750f / 616f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.innerFill),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    BasicText(
                        text = when {
                            side.profile == null -> "球员资料加载中…"
                            side.heatLoading || !side.heatLoaded -> "官方热图加载中…"
                            else -> "该球员该阶段暂无官方热图数据"
                        },
                        style = cpText(colors.text3, 12, 16),
                        maxLines = 1,
                    )
                    if (side.heatLoaded && side.profile != null) {
                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .liquidRowPress(Capsule(), role = Role.Button, onClick = onRetry)
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier.height(30.dp).solidGlassButton(Capsule()).padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText("重试", style = cpText(colors.accentText, 12, 16, FontWeight.Medium), maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeatLegendRow(isDark: Boolean) {
    val colors = LiquidTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf("1" to "高于平均水平", "2" to "处于平均水平", "3" to "低于平均水平").forEach { (lv, label) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(9.dp).clip(RoundedCornerShape(3.dp))
                        .background(Color(PlayerTeamExtraLogic.heatLevelColorArgb(lv, isDark))),
                )
                Spacer(Modifier.width(4.dp))
                BasicText(label, style = cpText(colors.text3, 11, 16), maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun CompareCurrentSalaryCard(ui: PlayerCompareUiState) {
    val colors = LiquidTheme.colors
    Column(modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(14.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BasicText("本赛季薪水", style = cpText(colors.text1, 15, 20, FontWeight.SemiBold), modifier = Modifier.weight(1f), maxLines = 1)
            BasicText(PlayerTeamExtraLogic.contractSeasonLabel(ui.year), style = cpText(colors.text3, 12, 16), maxLines = 1, softWrap = false)
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    compareSalaryText(ui.left.contracts, ui.year),
                    style = cpText(colors.text1, 28, 36, FontWeight.Bold, tnum = true),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                BasicText("${PlayerTeamExtraLogic.contractSeasonLabel(ui.year)} 赛季薪水", style = cpText(colors.text3, 12, 16), maxLines = 1, softWrap = false)
                Spacer(Modifier.height(2.dp))
                BasicText(remainingYearsText(ui.left.contracts, ui.year), style = cpText(colors.text2, 12, 16), maxLines = 1, softWrap = false)
            }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                BasicText(
                    compareSalaryText(ui.right.contracts, ui.year),
                    style = cpText(colors.text1, 28, 36, FontWeight.Bold, align = TextAlign.End, tnum = true),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(4.dp))
                BasicText("${PlayerTeamExtraLogic.contractSeasonLabel(ui.year)} 赛季薪水", style = cpText(colors.text3, 12, 16), maxLines = 1, softWrap = false)
                Spacer(Modifier.height(2.dp))
                BasicText(remainingYearsText(ui.right.contracts, ui.year), style = cpText(colors.text2, 12, 16), maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun CompareYearlySalaryCard(ui: PlayerCompareUiState) {
    val colors = LiquidTheme.colors
    val years = remember(ui.left.contracts, ui.right.contracts, ui.year) {
        (ui.left.contracts.map { it.year } + ui.right.contracts.map { it.year })
            .filter { it >= ui.year }
            .distinct()
            .sorted()
            .take(5)
    }
    Column(modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(14.dp)) {
        BasicText("逐年薪资对照", style = cpText(colors.text1, 15, 20, FontWeight.SemiBold), maxLines = 1)
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText(ui.left.profile?.teamNameCn?.ifBlank { "左方" } ?: "左方", style = cpText(colors.text2, 12, 16), modifier = Modifier.weight(1f), maxLines = 1, softWrap = false)
            BasicText("赛季", style = cpText(colors.text3, 12, 16, align = TextAlign.Center), modifier = Modifier.width(88.dp), maxLines = 1, softWrap = false)
            BasicText(ui.right.profile?.teamNameCn?.ifBlank { "右方" } ?: "右方", style = cpText(colors.text2, 12, 16, align = TextAlign.End), modifier = Modifier.weight(1f), maxLines = 1, softWrap = false)
        }
        if (years.isEmpty()) {
            if (!ui.left.contractsLoaded && !ui.right.contractsLoaded) {
                repeat(4) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp).height(20.dp).clip(RoundedCornerShape(8.dp)).background(colors.innerFill))
                }
            } else {
                BasicText("暂无该赛季及以后的合同年份记录", style = cpText(colors.text3, 12, 16), modifier = Modifier.padding(vertical = 12.dp), maxLines = 1)
            }
        } else {
            years.forEach { y ->
                val cur = y == ui.year
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (cur) Modifier.clip(RoundedCornerShape(12.dp)).background(colors.innerFill) else Modifier)
                        .padding(horizontal = if (cur) 8.dp else 0.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(compareSalaryText(ui.left.contracts, y), style = cpText(if (compareSalaryText(ui.left.contracts, y) == "—") colors.text3 else colors.text1, 14, 20, if (cur) FontWeight.SemiBold else FontWeight.Medium), modifier = Modifier.weight(1f), maxLines = 1, softWrap = false)
                    BasicText(PlayerTeamExtraLogic.contractSeasonLabel(y), style = cpText(if (cur) colors.accentText else colors.text2, 13, 18, if (cur) FontWeight.SemiBold else FontWeight.Normal, align = TextAlign.Center), modifier = Modifier.width(88.dp), maxLines = 1, softWrap = false)
                    BasicText(compareSalaryText(ui.right.contracts, y), style = cpText(if (compareSalaryText(ui.right.contracts, y) == "—") colors.text3 else colors.text1, 14, 20, if (cur) FontWeight.SemiBold else FontWeight.Medium, align = TextAlign.End), modifier = Modifier.weight(1f), maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

private data class PickerRowItem(val id: String, val name: String, val subtitle: String, val headUrl: String)

private data class PickerGroup(val title: String, val items: List<PickerRowItem>)

@Composable
private fun PlayerPickerSheet(
    targetLabel: String,
    currentLeftId: String,
    currentRightId: String,
    settings: com.yiyu.app.data.AppSettings,
    onLoadPool: suspend () -> List<PlayerSearchCandidate>,
    onDismiss: () -> Unit,
    onSelect: (String, String) -> Unit,
) {
    val colors = LiquidTheme.colors
    var query by remember { mutableStateOf("") }
    var pool by remember { mutableStateOf<List<PlayerSearchCandidate>>(emptyList()) }
    var poolLoading by remember { mutableStateOf(false) }

    LaunchedEffect(query.isNotBlank()) {
        if (query.isNotBlank() && pool.isEmpty() && !poolLoading) {
            poolLoading = true
            pool = onLoadPool()
            poolLoading = false
        }
    }

    val followed = remember(settings.followedPlayersJson) { decodeRecentEntries(settings.followedPlayersJson) }
    val recent = remember(settings.recentPlayersJson) { decodeRecentEntries(settings.recentPlayersJson) }
    val isLeftTarget = targetLabel == "左侧球员"
    val selfId = if (isLeftTarget) currentLeftId else currentRightId
    val otherId = if (isLeftTarget) currentRightId else currentLeftId

    val groups: List<PickerGroup> = if (query.isBlank()) {
        val followedItems = followed.map { PickerRowItem(it.id, it.name, "", pickerHeadshotUrl(it.logoUrl, it.id)) }
        val fIds = followed.map { it.id }.toSet()
        val recentItems = recent.filter { it.id !in fIds }.map { PickerRowItem(it.id, it.name, "", pickerHeadshotUrl(it.logoUrl, it.id)) }
        buildList {
            if (followedItems.isNotEmpty()) add(PickerGroup("我关注的球员", followedItems))
            if (recentItems.isNotEmpty()) add(PickerGroup("最近浏览", recentItems))
        }
    } else {
        val fromPool = SearchDirectLogic.searchPlayers(query, pool, maxCount = 30).map {
            PickerRowItem(it.athleteId, it.nameCn.ifBlank { it.nameEn }, it.teamName, pickerHeadshotUrl(it.headshotUrl, it.athleteId))
        }
        val localAll = (followed + recent).distinctBy { it.id }
        val localMatches = localAll.mapNotNull { e ->
            val match = e.name.contains(query.trim(), ignoreCase = true)
            if (match) PickerRowItem(e.id, e.name, "", pickerHeadshotUrl(e.logoUrl, e.id)) else null
        }
        val merged = (localMatches + fromPool).distinctBy { it.id }.take(30)
        listOf(PickerGroup("搜索结果", merged))
    }

    ShareSheetShell(
        title = "选择对比球员",
        subtitle = "正在为${targetLabel}挑选，不能与另一侧重复",
        onDismiss = onDismiss,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(44.dp).clip(Capsule()).background(colors.innerFill).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(pathData = AppIcons.Search, tint = colors.text3, size = 18.dp, strokeWidth = 2f)
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                textStyle = cpText(colors.text1, 15, 20),
                keyboardOptions = KeyboardOptions.Default,
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            BasicText("搜索球员姓名（中/英文）", style = cpText(colors.text3, 14, 20), maxLines = 1, softWrap = false)
                        }
                        inner()
                    }
                },
            )
            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier.size(28.dp).clip(CircleShape).liquidRowPress(CircleShape, role = Role.Button, onClick = { query = "" }),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText("×", style = cpText(colors.text2, 16, 20), maxLines = 1)
                }
            }
        }

        if (query.isBlank() && groups.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp), contentAlignment = Alignment.Center) {
                BasicText("暂无关注或最近浏览球员，输入姓名搜索", style = cpText(colors.text3, 13, 18), maxLines = 1)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                groups.forEach { g ->
                    item(key = "grp_${g.title}", contentType = "caption") {
                        BasicText(
                            text = if (g.title == "搜索结果" && poolLoading) "搜索结果（球员池加载中…）" else g.title,
                            style = cpText(colors.text2, 12, 16, FontWeight.SemiBold),
                            modifier = Modifier.padding(start = 6.dp, top = 6.dp, bottom = 4.dp),
                            maxLines = 1,
                        )
                    }
                    if (g.items.isEmpty() && g.title == "搜索结果" && !poolLoading) {
                        item(key = "empty_${g.title}", contentType = "empty") {
                            BasicText("未找到匹配的球员", style = cpText(colors.text3, 13, 18), modifier = Modifier.padding(start = 6.dp, top = 12.dp), maxLines = 1)
                        }
                    }
                    items(items = g.items, key = { "${g.title}_${it.id}" }, contentType = { "picker_row" }) { item ->
                        PickerPlayerRow(
                            item = item,
                            isSelf = item.id == selfId,
                            isOther = otherId.isNotBlank() && item.id == otherId,
                            onSelect = { onSelect(item.id, item.name) },
                        )
                    }
                }
            }
        }

        LiquidDialogButton(
            text = "取消",
            primary = false,
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PickerPlayerRow(item: PickerRowItem, isSelf: Boolean, isOther: Boolean, onSelect: () -> Unit) {
    val colors = LiquidTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompareAvatar(item.headUrl, item.name, 36.dp)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            BasicText(item.name, style = cpText(colors.text1, 14, 20, FontWeight.Medium), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            if (item.subtitle.isNotBlank()) {
                BasicText(item.subtitle, style = cpText(colors.text3, 11, 16), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(8.dp))
        when {
            isOther -> PickerStaticTag("另一侧已选", colors.innerFill, colors.text3)
            isSelf -> PickerStaticTag("当前球员", colors.innerFill, colors.text3)
            else -> {
                Box(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .widthIn(min = 64.dp)
                        .liquidRowPress(Capsule(), role = Role.Button, onClick = onSelect)
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier.height(32.dp).solidGlassButton(Capsule()).padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText("选择", style = cpText(colors.accentText, 12, 16, FontWeight.Medium), maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerStaticTag(text: String, bg: Color, fg: Color) {
    Box(
        modifier = Modifier.height(32.dp).clip(Capsule()).background(bg).padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, style = cpText(fg, 11, 16), maxLines = 1, softWrap = false)
    }
}
