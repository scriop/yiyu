package com.yiyu.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.kyant.shapes.Capsule
import com.yiyu.app.data.NbaTeamHistoryFacts
import com.yiyu.app.data.TeamHistoryLiveLogic
import com.yiyu.app.data.PlayerTeamExtraLogic
import com.yiyu.app.ui.components.AppIcon
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.formatFullDateTime
import com.yiyu.app.ui.components.liquidRowPress
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.LocalMotionReduced
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.liquidglass.solidGlassButton
import com.yiyu.app.ui.state.TeamDetailViewModel
import java.util.Locale

@Composable
private fun MiniTrackSegment(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    trackWidth: Dp? = null,
    visualHeight: Dp = 32.dp,
) {
    val colors = LiquidTheme.colors
    Box(modifier = modifier.height(44.dp), contentAlignment = Alignment.Center) {
        val trackMod = Modifier
            .then(if (trackWidth != null) Modifier.width(trackWidth) else Modifier.fillMaxWidth())
            .height(visualHeight)
            .clip(Capsule())
            .background(colors.innerFill)
        Box(modifier = trackMod)
        Row(
            modifier = Modifier
                .then(if (trackWidth != null) Modifier.width(trackWidth) else Modifier.fillMaxWidth())
                .height(44.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEachIndexed { idx, label ->
                val sel = selectedIndex == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Tab) { onSelect(idx) },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp)
                            .height(visualHeight - 4.dp)
                            .then(if (sel) Modifier.solidGlassButton(Capsule()) else Modifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            label,
                            style = extTextStyle(if (sel) colors.accentText else colors.text2, 12, 16, FontWeight.SemiBold),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StageLabelDropdown(
    selectedType: Int,
    onSelect: (Int) -> Unit,
) {
    val colors = LiquidTheme.colors
    val density = LocalDensity.current
    var menuOpen by remember { mutableStateOf(false) }
    var popupMounted by remember { mutableStateOf(false) }
    val menuProgress = remember { Animatable(0f) }
    val dropdownReduceMotion = LocalMotionReduced.current

    LaunchedEffect(popupMounted, menuOpen, dropdownReduceMotion) {
        if (!popupMounted) return@LaunchedEffect
        if (menuOpen) {
            if (dropdownReduceMotion) menuProgress.snapTo(1f)
            else menuProgress.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
        } else {
            if (dropdownReduceMotion) menuProgress.snapTo(0f)
            else menuProgress.animateTo(0f, tween(160, easing = FastOutLinearInEasing))
            menuProgress.snapTo(0f)
            popupMounted = false
        }
    }

    Box(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) {
                if (menuOpen) menuOpen = false else {
                    popupMounted = true
                    menuOpen = true
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .height(38.dp)
                .clip(Capsule())
                .solidGlassButton(Capsule())
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                if (selectedType == 2) "常规赛 ▾" else "季后赛 ▾",
                style = extTextStyle(colors.text1, 13, 18, FontWeight.SemiBold),
                maxLines = 1,
                softWrap = false,
            )
        }
        if (popupMounted) {
            Popup(
                alignment = Alignment.TopStart,
                offset = IntOffset(0, with(density) { 44.dp.roundToPx() }),
                onDismissRequest = { menuOpen = false },
                properties = PopupProperties(focusable = true),
            ) {
                Column(
                    modifier = Modifier
                        .width(108.dp)
                        .graphicsLayer {
                            val p = menuProgress.value
                            alpha = p
                            scaleX = 0.88f + 0.12f * p
                            scaleY = 0.78f + 0.22f * p
                            translationY = (1f - p) * (-8.dp.toPx())
                            transformOrigin = TransformOrigin(0f, 0f)
                        }
                        .shadow(10.dp, RoundedCornerShape(32.dp))
                        .clip(RoundedCornerShape(32.dp))
                        .background(colors.l1Bg.copy(alpha = 1f))
                        .border(0.5.dp, colors.edgeRing, RoundedCornerShape(32.dp))
                        .padding(8.dp),
                ) {
                    listOf(Pair(2, "常规赛"), Pair(3, "季后赛")).forEach { (t, label) ->
                        val sel = selectedType == t
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .liquidRowPress(RoundedCornerShape(20.dp), role = Role.Button) {
                                    menuOpen = false
                                    onSelect(t)
                                }
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(modifier = Modifier.width(18.dp), contentAlignment = Alignment.Center) {
                                if (sel) AppIcon(pathData = AppIcons.Check, tint = colors.text1, size = 15.dp, strokeWidth = 2.4f)
                            }
                            Spacer(Modifier.width(4.dp))
                            BasicText(label, style = extTextStyle(colors.text1, 14, 20, if (sel) FontWeight.SemiBold else FontWeight.Medium), maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.ByteamMetricCell(
    label: String,
    valueText: String,
    rank: Int?,
    weight: Float,
    modifier: Modifier = Modifier,
) {
    val colors = LiquidTheme.colors
    Column(
        modifier = modifier.then(Modifier.weight(weight)).padding(horizontal = 1.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicText(
            valueText,
            style = extTextStyle(colors.text1, 17, 22, FontWeight.Bold, align = TextAlign.Center, tnum = true),
            maxLines = 1,
            softWrap = false,
        )
        Spacer(Modifier.height(3.dp))
        BasicText(
            label,
            style = extTextStyle(colors.text3, 11, 13, align = TextAlign.Center),
            maxLines = 1,
            softWrap = false,
        )
        Spacer(Modifier.height(3.dp))
        if (rank != null) {
            val rankStr = buildAnnotatedString {
                append("联盟第")
                withStyle(SpanStyle(color = colors.accentText, fontWeight = FontWeight.SemiBold)) {
                    append(rank.toString())
                }
            }
            BasicText(
                rankStr,
                style = extTextStyle(colors.text3, 11, 13, align = TextAlign.Center, tnum = true),
                maxLines = 1,
                softWrap = false,
            )
        } else {
            BasicText("—", style = extTextStyle(colors.text3, 11, 13, align = TextAlign.Center), maxLines = 1, softWrap = false)
        }
    }
}

@Composable
fun TeamDataTab(
    vm: TeamDetailViewModel,
    listState: LazyListState,
    contentPadding: PaddingValues,
    motionReduced: Boolean,
    onOpenPlayer: (String) -> Unit,
) {
    LaunchedEffect(Unit) { vm.ensureTeamDataLoaded() }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "td_pa_card", contentType = "card") {
            TeamPlayerAvgCard(vm = vm, onOpenPlayer = onOpenPlayer)
        }
        item(key = "td_byteam_card", contentType = "card") {
            Column(modifier = Modifier.fillMaxWidth()) {
                TeamByteamCard(vm = vm, motionReduced = motionReduced)
                SectionFooter("球队数据来自 ESPN；切季后赛时「联盟第X」按季后赛参赛队排名计算。")
            }
        }
        item(key = "td_history_card", contentType = "card") {
            Column(modifier = Modifier.fillMaxWidth()) {
                TeamHistorySeasonCard(vm = vm)
                SectionFooter("数据来自 ESPN；胜率按胜场/(胜场+负场)计算，「总数」优先取赛季累计值，缺失时按场均×场数四舍五入估算。")
            }
        }
    }
}

@Composable
private fun TeamPlayerAvgCard(vm: TeamDetailViewModel, onOpenPlayer: (String) -> Unit) {
    val colors = LiquidTheme.colors
    var expanded by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BasicText("球员赛季场均", style = extTextStyle(colors.text1, 17, 22, FontWeight.SemiBold), modifier = Modifier.weight(1f), maxLines = 1, softWrap = false)
            BasicText(PlayerTeamExtraLogic.contractSeasonLabel(vm.currentSeasonYear), style = extTextStyle(colors.text3, 11, 13, tnum = true), maxLines = 1, softWrap = false)
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ExtRegPostSegment(selectedType = vm.paType, onSelect = { vm.selectPaType(it) }, modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(10.dp))

        val hasAnyStats = vm.paRows.any { row ->
            val s = row.second
            s != null && (s["avgPoints"] != null || s["avgRebounds"] != null || s["avgAssists"] != null)
        }
        if (!hasAnyStats && vm.paLoading) {
            repeat(6) { i ->
                Row(modifier = Modifier.fillMaxWidth().height(37.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(2.3f), contentAlignment = Alignment.CenterStart) { ExtSkeletonBar(96.dp, 14.dp) }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { ExtSkeletonBar(28.dp, 14.dp) }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { ExtSkeletonBar(28.dp, 14.dp) }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { ExtSkeletonBar(28.dp, 14.dp) }
                }
                if (i < 5) Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
            }
        } else if (!hasAnyStats) {
            Box(
                modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(14.dp)).background(colors.innerFill),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(if (vm.paType == 3) "当前赛季季后赛暂无场均数据" else "当前赛季暂无场均数据", style = extTextStyle(colors.text2, 13, 18), maxLines = 1)
            }
        } else {
            val shown = if (expanded) vm.paRows else vm.paRows.take(6)
            Row(modifier = Modifier.fillMaxWidth().height(30.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicText("球员", style = extTextStyle(colors.text3, 11, 13), modifier = Modifier.weight(2.3f), maxLines = 1)
                listOf("得分", "篮板", "助攻").forEach { h ->
                    BasicText(h, style = extTextStyle(colors.text3, 11, 13, align = TextAlign.Center), modifier = Modifier.weight(1f), maxLines = 1)
                }
            }
            Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
            shown.forEachIndexed { idx, (p, stats) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(37.dp)
                        .liquidRowPress(RoundedCornerShape(8.dp), role = Role.Button) {
                            if (p.athleteId.isNotBlank()) onOpenPlayer(p.athleteId)
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(modifier = Modifier.weight(2.3f), verticalAlignment = Alignment.CenterVertically) {
                        BasicText(
                            p.jersey.ifBlank { "—" },
                            style = extTextStyle(colors.text3, 12, 16, tnum = true),
                            modifier = Modifier.width(24.dp),
                            maxLines = 1,
                            softWrap = false,
                        )
                        BasicText(
                            vm.playerDisplayName(p.nameEn),
                            style = extTextStyle(colors.text1, 13, 18, FontWeight.Medium),
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }
                    val pts = stats?.get("avgPoints")
                    val reb = stats?.get("avgRebounds")
                    val ast = stats?.get("avgAssists")
                    BasicText(pts?.takeIf { it.isNotBlank() } ?: "—", style = extTextStyle(colors.text1, 13, 18, FontWeight.SemiBold, align = TextAlign.Center, tnum = true), modifier = Modifier.weight(1f), maxLines = 1, softWrap = false)
                    BasicText(reb?.takeIf { it.isNotBlank() } ?: "—", style = extTextStyle(colors.text2, 13, 18, FontWeight.Medium, align = TextAlign.Center, tnum = true), modifier = Modifier.weight(1f), maxLines = 1, softWrap = false)
                    BasicText(ast?.takeIf { it.isNotBlank() } ?: "—", style = extTextStyle(colors.text2, 13, 18, FontWeight.Medium, align = TextAlign.Center, tnum = true), modifier = Modifier.weight(1f), maxLines = 1, softWrap = false)
                }
                if (idx < shown.size - 1) Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
            }
        }

        if (hasAnyStats && vm.paRows.size > 6) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) { expanded = !expanded },
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    if (expanded) "收起球员列表" else "展开全部 ${vm.paRows.size} 名球员 ⌄",
                    style = extTextStyle(colors.accentText, 14, 20, FontWeight.Medium),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        BasicText("展示当前赛季在队球员的场均数据，点击球员行进入球员详情", style = extTextStyle(colors.text3, 11, 13))
    }
}

@Composable
private fun TeamByteamCard(vm: TeamDetailViewModel, motionReduced: Boolean) {
    val colors = LiquidTheme.colors
    var expanded by rememberSaveable { mutableStateOf(false) }
    val isCurrentFilterData = vm.byteamDataKey == "${vm.tdStatType}_${vm.tdStatYear}"
    val myMap = if (isCurrentFilterData) vm.tdByteamMaps[vm.espnTeamId] else null

    Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(16.dp)) {
        BasicText("赛季数据", style = extTextStyle(colors.text1, 17, 22, FontWeight.SemiBold), maxLines = 1, softWrap = false)
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ExtSeasonDropdown(selectedYear = vm.tdStatYear, onSelect = { vm.selectTdStatYear(it) })
            Spacer(Modifier.width(10.dp))
            ExtRegPostSegment(selectedType = vm.tdStatType, onSelect = { vm.selectTdStatType(it) }, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))

        when {
            myMap == null && vm.tdByteamLoading -> {
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.innerFill).padding(vertical = 14.dp, horizontal = 6.dp),
                ) {
                    repeat(2) {
                        Row(modifier = Modifier.fillMaxWidth().height(58.dp)) {
                            repeat(5) { Box(Modifier.weight(1f).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) { ExtSkeletonBar(34.dp, 16.dp) } }
                        }
                    }
                }
            }

            myMap == null -> {
                Column(
                    modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(16.dp)).background(colors.innerFill),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    BasicText("所选赛季阶段暂无球队数据", style = extTextStyle(colors.text2, 13, 18), maxLines = 1)
                    Spacer(Modifier.height(8.dp))
                    ExtRetryCapsule(onClick = { vm.loadTdByteam(force = true) })
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.innerFill)
                        .padding(vertical = 12.dp, horizontal = 4.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf(
                            Triple("avgPoints", "得分", 1.0f),
                            Triple("avgRebounds", "篮板", 1.0f),
                            Triple("avgAssists", "助攻", 1.0f),
                            Triple("avgTurnovers", "失误", 1.0f),
                            Triple("avgSteals", "抢断", 1.0f),
                        ).forEach { (key, label, w) ->
                            ByteamMetricCell(
                                label = label,
                                valueText = PlayerTeamExtraLogic.formatByteamAvg(myMap[key]),
                                rank = PlayerTeamExtraLogic.byteamStatRank(vm.tdByteamMaps, vm.espnTeamId, key),
                                weight = w,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        ByteamMetricCell("盖帽", PlayerTeamExtraLogic.formatByteamAvg(myMap["avgBlocks"]), PlayerTeamExtraLogic.byteamStatRank(vm.tdByteamMaps, vm.espnTeamId, "avgBlocks"), 0.86f)
                        ByteamMetricCell("投篮命中率", PlayerTeamExtraLogic.formatByteamPct(myMap["fieldGoalPct"]), PlayerTeamExtraLogic.byteamStatRank(vm.tdByteamMaps, vm.espnTeamId, "fieldGoalPct"), 1.2f)
                        ByteamMetricCell("三分命中率", PlayerTeamExtraLogic.formatByteamPct(myMap["threePointFieldGoalPct"]), PlayerTeamExtraLogic.byteamStatRank(vm.tdByteamMaps, vm.espnTeamId, "threePointFieldGoalPct"), 1.2f)
                        ByteamMetricCell("三分命中", PlayerTeamExtraLogic.formatByteamAvg(myMap["avgThreePointFieldGoalsMade"]), PlayerTeamExtraLogic.byteamStatRank(vm.tdByteamMaps, vm.espnTeamId, "avgThreePointFieldGoalsMade"), 0.87f)
                        ByteamMetricCell("三分出手", PlayerTeamExtraLogic.formatByteamAvg(myMap["avgThreePointFieldGoalsAttempted"]), PlayerTeamExtraLogic.byteamStatRank(vm.tdByteamMaps, vm.espnTeamId, "avgThreePointFieldGoalsAttempted"), 0.87f)
                    }

                    Column(modifier = if (motionReduced) Modifier else Modifier.animateContentSize(animationSpec = tween(200))) {
                        if (expanded) {
                            Spacer(Modifier.height(10.dp))
                            Row(modifier = Modifier.fillMaxWidth()) {
                                ByteamMetricCell("罚球命中率", PlayerTeamExtraLogic.formatByteamPct(myMap["freeThrowPct"]), PlayerTeamExtraLogic.byteamStatRank(vm.tdByteamMaps, vm.espnTeamId, "freeThrowPct"), 1f)
                                ByteamMetricCell("投篮命中", PlayerTeamExtraLogic.formatByteamAvg(myMap["avgFieldGoalsMade"]), null, 1f)
                                ByteamMetricCell("投篮出手", PlayerTeamExtraLogic.formatByteamAvg(myMap["avgFieldGoalsAttempted"]), null, 1f)
                                ByteamMetricCell("场均失分", PlayerTeamExtraLogic.formatByteamAvg(PlayerTeamExtraLogic.byteamPointsAgainst(myMap)), null, 1f)
                                ByteamMetricCell("净胜分", PlayerTeamExtraLogic.formatSigned1(myMap["avgPointsDifferential"]), null, 1f)
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) { expanded = !expanded },
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(if (expanded) "收起 ⌃" else "展开 ⌄", style = extTextStyle(colors.accentText, 13, 18, FontWeight.Medium), maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamHistorySeasonCard(vm: TeamDetailViewModel) {
    val colors = LiquidTheme.colors
    var expanded by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(16.dp)) {
        BasicText("历史赛季数据", style = extTextStyle(colors.text1, 17, 22, FontWeight.SemiBold), maxLines = 1, softWrap = false)
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            StageLabelDropdown(selectedType = vm.thType, onSelect = { vm.selectThType(it) })
            MiniTrackSegment(
                options = listOf("场均", "总数"),
                selectedIndex = if (vm.thAvgMode) 0 else 1,
                onSelect = { vm.selectThAvgMode(it == 0) },
                trackWidth = 128.dp,
            )
        }
        Spacer(Modifier.height(10.dp))

        val weights = listOf(1.0f, 0.8f, 1.75f, 1.15f, 1.0f, 1.0f)
        val headers = listOf("赛季", "场数", "胜负", "胜率", "得分", "篮板")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.innerFill)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            headers.forEachIndexed { i, h ->
                Box(modifier = Modifier.weight(weights[i]), contentAlignment = if (i == 0) Alignment.CenterStart else Alignment.Center) {
                    BasicText(h, style = extTextStyle(colors.text3, 12, 16, FontWeight.SemiBold), maxLines = 1, softWrap = false)
                }
            }
        }

        when {
            vm.thRows.isEmpty() && vm.thLoading -> {
                repeat(8) {
                    Row(modifier = Modifier.fillMaxWidth().height(37.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        ExtSkeletonBar(40.dp, 13.dp)
                        Spacer(Modifier.weight(1f))
                        ExtSkeletonBar(24.dp, 13.dp)
                        Spacer(Modifier.weight(1f))
                        ExtSkeletonBar(54.dp, 13.dp)
                        Spacer(Modifier.weight(1f))
                        ExtSkeletonBar(36.dp, 13.dp)
                    }
                    Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
                }
            }

            vm.thRows.isEmpty() -> {
                Column(
                    modifier = Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(14.dp)).background(colors.innerFill),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    BasicText("该阶段暂无历史赛季记录", style = extTextStyle(colors.text2, 13, 18), maxLines = 1)
                    Spacer(Modifier.height(8.dp))
                    ExtRetryCapsule(onClick = { vm.loadThHistory(force = true) })
                }
            }

            else -> {
                val shown = if (expanded) vm.thRows else vm.thRows.take(8)
                shown.forEachIndexed { idx, row ->
                    val ptCell = PlayerTeamExtraLogic.historyPointsCell(row, vm.thAvgMode).first
                    val rebCell = PlayerTeamExtraLogic.historyReboundsCell(row, vm.thAvgMode).first
                    val cells = listOf(
                        PlayerTeamExtraLogic.shortSeasonLabel(row.year),
                        row.games.toString(),
                        PlayerTeamExtraLogic.winLossText(row.wins, row.losses),
                        PlayerTeamExtraLogic.winPctText(row.wins, row.losses),
                        ptCell,
                        rebCell,
                    )
                    val w = if (idx == 0) FontWeight.SemiBold else FontWeight.Medium
                    Row(
                        modifier = Modifier.fillMaxWidth().height(37.dp).padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        cells.forEachIndexed { i, txt ->
                            Box(modifier = Modifier.weight(weights[i]), contentAlignment = if (i == 0) Alignment.CenterStart else Alignment.Center) {
                                BasicText(
                                    txt,
                                    style = extTextStyle(colors.text1, 12, 16, if (idx == 0) FontWeight.SemiBold else if (i == 2) FontWeight.Normal else w, tnum = true),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                    if (idx < shown.size - 1) Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
                }
                if (vm.thRows.size > 8) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) { expanded = !expanded },
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            if (expanded) "收起" else "查看更早赛季（还有 ${vm.thRows.size - 8} 个赛季）⌄",
                            style = extTextStyle(colors.accentText, 13, 18, FontWeight.Medium),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TeamSalaryTab(
    vm: TeamDetailViewModel,
    listState: LazyListState,
    contentPadding: PaddingValues,
    motionReduced: Boolean,
    onOpenPlayer: (String) -> Unit,
) {
    LaunchedEffect(Unit) { vm.ensureTeamSalaryLoaded() }
    val curYear = vm.currentSeasonYear
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "ts_summary", contentType = "card") {
            Column(modifier = Modifier.fillMaxWidth()) {
                TeamSalaryOverviewCard(vm = vm)
                SectionFooter(
                    if (vm.tsSalaryAsset != null) {
                        "总薪资含死钱、不含双向合同与未签约占位；土豪线与硬帽状态供对照参考。"
                    } else if (PlayerTeamExtraLogic.isOfficialCapSeason(curYear)) {
                        "工资帽与奢侈税线采用 2026-27 赛季官方公布值；帽税状态按已披露合同总额对照计算。"
                    } else {
                        "工资帽与奢侈税线回退按 2026-27 赛季口径估算，帽税状态仅供对照参考。"
                    },
                )
            }
        }
        item(key = "ts_players", contentType = "card") {
            Column(modifier = Modifier.fillMaxWidth()) {
                TeamSalaryPlayersCard(vm = vm, onOpenPlayer = onOpenPlayer)
                SectionFooter(
                    vm.tsSalaryAsset?.let { a ->
                        "标准合同按年薪降序，剩余年限含当季与选项年；最后更新 ${formatFullDateTime(a.fetchedAtMs)}，以球队正式公告为准。"
                    } ?: "按已披露当季基础年薪汇总估算，不含奖金与特例；合同待更新球员未计入总薪资。",
                )
            }
        }
    }
}

@Composable
private fun TeamSalaryOverviewCard(vm: TeamDetailViewModel) {
    val colors = LiquidTheme.colors
    val curYear = vm.currentSeasonYear
    val asset = vm.tsSalaryAsset
    val cap = asset?.capLine?.takeIf { it > 0L } ?: PlayerTeamExtraLogic.salaryCapLinesForSeason(curYear).first
    val taxLine = asset?.taxLine?.takeIf { it > 0L } ?: PlayerTeamExtraLogic.salaryCapLinesForSeason(curYear).second
    val total = asset?.basePayroll?.takeIf { it > 0L } ?: vm.tsRows.sumOf { it.salary }
    val space = cap - total

    Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BasicText("薪资概况", style = extTextStyle(colors.text1, 17, 22, FontWeight.SemiBold), modifier = Modifier.weight(1f), maxLines = 1, softWrap = false)
            BasicText("${PlayerTeamExtraLogic.contractSeasonLabel(curYear)} 赛季", style = extTextStyle(colors.text3, 12, 16, tnum = true), maxLines = 1, softWrap = false)
        }
        Spacer(Modifier.height(12.dp))

        if (vm.tsLoading && vm.tsRows.isEmpty()) {
            Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.innerFill).padding(14.dp)) {
                ExtSkeletonBar(240.dp, 44.dp)
                Spacer(Modifier.height(16.dp))
                ExtSkeletonBar(220.dp, 8.dp)
            }
            return@Column
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.innerFill)
                .padding(horizontal = 12.dp, vertical = 12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                BasicText("总薪资", style = extTextStyle(colors.text3, 11, 13), maxLines = 1, softWrap = false)
                Spacer(Modifier.height(4.dp))
                BasicText("$${PlayerTeamExtraLogic.formatM(total)}M", style = extTextStyle(colors.text1, 17, 22, FontWeight.Bold, tnum = true), maxLines = 1, softWrap = false)
                Spacer(Modifier.height(3.dp))
                BasicText(
                    if (asset != null && asset.deadCapHit > 0L) "死钱 ${PlayerTeamExtraLogic.formatM(asset.deadCapHit)}M" else " ",
                    style = extTextStyle(colors.text3, 11, 13),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                BasicText("薪资空间", style = extTextStyle(colors.text3, 11, 13), maxLines = 1, softWrap = false)
                Spacer(Modifier.height(4.dp))
                if (space >= 0) {
                    BasicText("$${PlayerTeamExtraLogic.formatM(space)}M", style = extTextStyle(colors.text1, 17, 22, FontWeight.Bold, tnum = true), maxLines = 1, softWrap = false)
                    Spacer(Modifier.height(3.dp))
                    BasicText(" ", style = extTextStyle(colors.text3, 11, 13), maxLines = 1)
                } else {
                    BasicText("超帽", style = extTextStyle(colors.accentText, 17, 22, FontWeight.Bold), maxLines = 1, softWrap = false)
                    Spacer(Modifier.height(3.dp))
                    BasicText("-$${PlayerTeamExtraLogic.formatM(-space)}M", style = extTextStyle(colors.text3, 11, 13, tnum = true), maxLines = 1, softWrap = false)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                BasicText("奢侈税", style = extTextStyle(colors.text3, 11, 13), maxLines = 1, softWrap = false)
                Spacer(Modifier.height(4.dp))
                if (total >= taxLine) {
                    BasicText("已触发", style = extTextStyle(colors.accentText, 17, 22, FontWeight.Bold), maxLines = 1, softWrap = false)
                    Spacer(Modifier.height(3.dp))
                    BasicText("超税线 $${PlayerTeamExtraLogic.formatM(total - taxLine)}M", style = extTextStyle(colors.text3, 11, 13, tnum = true), maxLines = 1, softWrap = false)
                } else {
                    BasicText("未触发", style = extTextStyle(colors.text1, 17, 22, FontWeight.Bold), maxLines = 1, softWrap = false)
                    Spacer(Modifier.height(3.dp))
                    BasicText("距税线 $${PlayerTeamExtraLogic.formatM(taxLine - total)}M", style = extTextStyle(colors.text3, 11, 13, tnum = true), maxLines = 1, softWrap = false)
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        val denom = maxOf(taxLine * 1.15f, (asset?.secondApron ?: 0L).toFloat() * 1.03f)
        val frac = (total.toFloat() / denom).coerceIn(0f, 1f)
        val capFrac = (cap.toFloat() / denom).coerceIn(0f, 1f)
        val taxFrac = (taxLine.toFloat() / denom).coerceIn(0f, 1f)

        Box(modifier = Modifier.fillMaxWidth().height(16.dp)) {
            Box(modifier = Modifier.fillMaxWidth(capFrac).fillMaxHeight(), contentAlignment = Alignment.CenterEnd) {
                BasicText(
                    "工资帽 ${PlayerTeamExtraLogic.formatM(cap)}M",
                    style = extTextStyle(colors.text3, 11, 13, tnum = true),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(end = 2.dp),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(colors.innerFill),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(frac)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(colors.accent),
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                drawLine(colors.text3, Offset(w * capFrac, 0f), Offset(w * capFrac, size.height), strokeWidth = 2.dp.toPx())
                drawLine(colors.text3, Offset(w * taxFrac, 0f), Offset(w * taxFrac, size.height), strokeWidth = 2.dp.toPx())
                if (asset != null) {
                    val a1Frac = (asset.firstApron.toFloat() / denom).coerceIn(0f, 1f)
                    val a2Frac = (asset.secondApron.toFloat() / denom).coerceIn(0f, 1f)
                    drawLine(colors.text2, Offset(w * a1Frac, 0f), Offset(w * a1Frac, size.height), strokeWidth = 1.5.dp.toPx())
                    drawLine(colors.text2, Offset(w * a2Frac, 0f), Offset(w * a2Frac, size.height), strokeWidth = 1.5.dp.toPx())
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Box(modifier = Modifier.fillMaxWidth().height(16.dp)) {
            Box(modifier = Modifier.fillMaxWidth(taxFrac).fillMaxHeight(), contentAlignment = Alignment.CenterEnd) {
                BasicText(
                    "奢侈税线 ${PlayerTeamExtraLogic.formatM(taxLine)}M",
                    style = extTextStyle(colors.accentText, 11, 13, FontWeight.Medium, tnum = true),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(end = 2.dp),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        if (asset == null) {
            BasicText(PlayerTeamExtraLogic.salaryCapStatusSummary(total, curYear), style = extTextStyle(colors.text2, 12, 16))
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.innerFill)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        BasicText("一土空间", style = extTextStyle(colors.text3, 11, 13), maxLines = 1, softWrap = false)
                        Spacer(Modifier.height(4.dp))
                        BasicText(
                            PlayerTeamExtraLogic.apronRoomText(asset.firstApron, total),
                            style = extTextStyle(if (asset.firstApron >= total) colors.text1 else colors.accentText, 13, 18, FontWeight.SemiBold, tnum = true),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        BasicText("二土空间", style = extTextStyle(colors.text3, 11, 13), maxLines = 1, softWrap = false)
                        Spacer(Modifier.height(4.dp))
                        BasicText(
                            PlayerTeamExtraLogic.apronRoomText(asset.secondApron, total),
                            style = extTextStyle(if (asset.secondApron >= total) colors.text1 else colors.accentText, 13, 18, FontWeight.SemiBold, tnum = true),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    BasicText("硬帽状态", style = extTextStyle(colors.text2, 12, 16), modifier = Modifier.weight(1f), maxLines = 1, softWrap = false)
                    Spacer(Modifier.width(8.dp))
                    Box(modifier = Modifier.solidGlassButton(Capsule()).padding(horizontal = 10.dp, vertical = 4.dp)) {
                        BasicText(PlayerTeamExtraLogic.hardCapLabel(asset.hardCapLevel), style = extTextStyle(colors.accentText, 11, 14, FontWeight.SemiBold), maxLines = 1, softWrap = false)
                    }
                }
                if (asset.tpeLines.isNotEmpty()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            BasicText("交易特例（TPE）", style = extTextStyle(colors.text2, 12, 16), modifier = Modifier.weight(1f), maxLines = 1, softWrap = false)
                            BasicText("未到期 · 最多列 3 条", style = extTextStyle(colors.text3, 11, 13), maxLines = 1, softWrap = false)
                        }
                        Spacer(Modifier.height(4.dp))
                        asset.tpeLines.take(3).forEachIndexed { i, line ->
                            if (i > 0) Spacer(Modifier.height(4.dp))
                            BasicText(line, style = extTextStyle(colors.text1, 13, 18), maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamSalaryPlayersCard(vm: TeamDetailViewModel, onOpenPlayer: (String) -> Unit) {
    val colors = LiquidTheme.colors
    val rows = vm.tsRows
    val asset = vm.tsSalaryAsset
    val shareDenom = asset?.rosterCapHit?.takeIf { it > 0L } ?: rows.sumOf { it.salary }

    Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BasicText("球员合同薪资", style = extTextStyle(colors.text1, 17, 22, FontWeight.SemiBold), modifier = Modifier.weight(1f), maxLines = 1, softWrap = false)
            Spacer(Modifier.width(8.dp))
            BasicText(
                if (asset != null) "标准合同 ${rows.size} 人 · 双向 ${asset.twoWayCount} 人" else "按年薪降序",
                style = extTextStyle(colors.text3, 12, 16),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }
        Spacer(Modifier.height(8.dp))

        if (vm.tsLoading && rows.isEmpty()) {
            repeat(8) {
                Row(modifier = Modifier.fillMaxWidth().height(58.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(32.dp).clip(RoundedCornerShape(16.dp)).background(colors.innerFill))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        ExtSkeletonBar(90.dp, 15.dp)
                        Spacer(Modifier.height(6.dp))
                        ExtSkeletonBar(70.dp, 12.dp)
                    }
                    ExtSkeletonBar(56.dp, 15.dp)
                }
            }
            return@Column
        }

        if (rows.isEmpty() && vm.tsFallbackPending.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(14.dp)).background(colors.innerFill),
                contentAlignment = Alignment.Center,
            ) {
                BasicText("暂无当季合同列表", style = extTextStyle(colors.text2, 13, 18), maxLines = 1)
            }
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                ExtRetryCapsule(onClick = { vm.ensureTeamSalaryLoaded(force = true) })
            }
            return@Column
        }

        rows.forEachIndexed { idx, entry ->
            val salary = entry.salary
            val share = if (shareDenom > 0L) salary * 100.0 / shareDenom.toDouble() else 0.0
            val sub = buildString {
                append(entry.positionAbbr.ifBlank { "合同" })
                if (entry.yearsCovered > 0) append(" · 剩余 ${entry.yearsCovered} 年")
                if (entry.optionLabel.isNotBlank()) append(" · ${entry.optionLabel}")
            }
            val rowModifier = if (entry.athleteId.isNotBlank()) {
                Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .liquidRowPress(RoundedCornerShape(10.dp), role = Role.Button) { onOpenPlayer(entry.athleteId) }
            } else {
                Modifier.fillMaxWidth().height(58.dp)
            }
            Column {
                Row(modifier = rowModifier, verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(32.dp).clip(RoundedCornerShape(16.dp)).background(colors.innerFill),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(entry.jersey.ifBlank { entry.positionAbbr.ifBlank { "—" } }, style = extTextStyle(colors.text2, 13, 18, FontWeight.SemiBold, tnum = true), maxLines = 1, softWrap = false)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        BasicText(vm.playerDisplayName(entry.nameEn), style = extTextStyle(colors.text1, 15, 20, FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                        Spacer(Modifier.height(2.dp))
                        BasicText(sub, style = extTextStyle(colors.text3, 12, 16, tnum = true), maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        BasicText("$${PlayerTeamExtraLogic.formatM(salary)}M", style = extTextStyle(colors.text1, 15, 20, FontWeight.SemiBold, tnum = true), maxLines = 1, softWrap = false)
                        Spacer(Modifier.height(2.dp))
                        BasicText(String.format(Locale.US, "占 %.1f%%", share), style = extTextStyle(colors.text3, 11, 13, tnum = true), maxLines = 1, softWrap = false)
                    }
                }
                if (idx < rows.size - 1 || (vm.tsSalaryAsset == null && vm.tsFallbackPending.isNotEmpty())) {
                    Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
                }
            }
        }

        if (vm.tsSalaryAsset == null && vm.tsFallbackPending.isNotEmpty()) {
            val pending = vm.tsFallbackPending
            Spacer(Modifier.height(4.dp))
            Box(Modifier.fillMaxWidth().height(32.dp), contentAlignment = Alignment.CenterStart) {
                BasicText("合同待更新", style = extTextStyle(colors.text2, 13, 18, FontWeight.SemiBold), maxLines = 1, softWrap = false)
            }
            pending.forEach { entry ->
                Row(modifier = Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicText(vm.playerDisplayName(entry.nameEn), style = extTextStyle(colors.text1, 15, 20), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                    Spacer(Modifier.width(8.dp))
                    BasicText("未披露当季薪资", style = extTextStyle(colors.text3, 12, 16), maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeamHeritageTab(
    vm: TeamDetailViewModel,
    listState: LazyListState,
    contentPadding: PaddingValues,
    motionReduced: Boolean,
) {
    val colors = LiquidTheme.colors
    val baseFact = remember(vm.espnTeamId) { NbaTeamHistoryFacts.factFor(vm.espnTeamId) }
    val fact = remember(baseFact, vm.liveHeritage, vm.espnTeamId) { TeamHistoryLiveLogic.mergeHeritageFact(baseFact, vm.liveHeritage, vm.espnTeamId) }
    LaunchedEffect(vm.espnTeamId) { vm.ensureTeamHeritageLoaded() }
    var stageType by rememberSaveable { mutableIntStateOf(2) }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "he_records", contentType = "card") {
            Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    BasicText("队史纪录", style = extTextStyle(colors.text1, 17, 22, FontWeight.SemiBold), modifier = Modifier.weight(1f), maxLines = 1, softWrap = false)
                    MiniTrackSegment(
                        options = listOf("常规赛", "季后赛"),
                        selectedIndex = if (stageType == 2) 0 else 1,
                        onSelect = { stageType = if (it == 0) 2 else 3 },
                        trackWidth = 148.dp,
                        visualHeight = 32.dp,
                    )
                }
                Spacer(Modifier.height(10.dp))
                val live = vm.liveHeritage
                when {
                    live != null -> {
                        val metrics = if (stageType == 2) TeamHistoryLiveLogic.regularKingMetrics(live) else TeamHistoryLiveLogic.playoffKingMetrics(live)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            metrics.chunked(3).forEach { rowItems ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    rowItems.forEach { (label, main, sub) ->
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(88.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(colors.innerFill)
                                                .padding(horizontal = 9.dp, vertical = 10.dp),
                                        ) {
                                            BasicText(label, style = extTextStyle(colors.text3, 11, 13), maxLines = 1, softWrap = false)
                                            Spacer(Modifier.height(5.dp))
                                            BasicText(
                                                main,
                                                style = extTextStyle(colors.text1, 17, 22, FontWeight.Bold, tnum = true),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                softWrap = false,
                                            )
                                            Spacer(Modifier.height(3.dp))
                                            if (sub.isNotBlank()) {
                                                BasicText(sub, style = extTextStyle(colors.text3, 11, 13, tnum = true), maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                            }
                                        }
                                    }
                                    repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                    vm.liveHeritageLoading || !vm.liveHeritageError -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            repeat(2) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    repeat(3) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(88.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(colors.innerFill),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(88.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.innerFill),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                BasicText("队史数据加载失败", style = extTextStyle(colors.text2, 13, 18), maxLines = 1)
                                Box(
                                    modifier = Modifier
                                        .height(44.dp)
                                        .clickable(role = Role.Button) { vm.ensureTeamHeritageLoaded(force = true) }
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText("重试", style = extTextStyle(colors.accentText, 13, 18, FontWeight.Medium), maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "he_trophies", contentType = "card") {
            Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    BasicText("球队荣誉", style = extTextStyle(colors.text1, 17, 22, FontWeight.SemiBold), modifier = Modifier.weight(1f), maxLines = 1, softWrap = false)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BasicText("总冠军 ", style = extTextStyle(colors.text2, 13, 18))
                        BasicText("${fact.championships.size} 次", style = extTextStyle(colors.accentText, 20, 25, FontWeight.Bold, tnum = true), maxLines = 1, softWrap = false)
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (fact.championships.isEmpty()) {
                    BasicText("暂无总冠军年份记录", style = extTextStyle(colors.text3, 13, 18), maxLines = 1)
                } else {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        fact.championships.sortedDescending().forEach { yr ->
                            Box(
                                modifier = Modifier
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(15.dp))
                                    .background(colors.innerFill)
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText(yr.toString(), style = extTextStyle(colors.text2, 13, 18, FontWeight.Medium, tnum = true), maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
                Row(modifier = Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    BasicText("NBA 杯冠军（季中锦标赛）", style = extTextStyle(colors.text1, 14, 20), maxLines = 1, softWrap = false)
                    Spacer(Modifier.width(8.dp))
                    val cupText = if (fact.cupYears.isEmpty()) "0 次" else "${fact.cupYears.size} 次 · ${fact.cupYears.sortedDescending().joinToString("、")}"
                    BasicText(cupText, style = extTextStyle(colors.text2, 14, 20, tnum = true), maxLines = 1, softWrap = false)
                }
            }
        }

        item(key = "he_jerseys", contentType = "card") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(16.dp)) {
                    BasicText("退役球衣", style = extTextStyle(colors.text1, 17, 22, FontWeight.SemiBold), maxLines = 1, softWrap = false)
                    Spacer(Modifier.height(12.dp))
                    val jerseys = fact.sortedRetiredJerseys()
                    if (jerseys.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(88.dp).clip(RoundedCornerShape(14.dp)).background(colors.innerFill),
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText("暂无退役球衣", style = extTextStyle(colors.text3, 13, 18), maxLines = 1)
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            jerseys.chunked(3).forEach { rowItems ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    rowItems.forEach { j ->
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(colors.innerFill)
                                                .padding(12.dp),
                                        ) {
                                            BasicText(
                                                if (j.number == 0) "00" else j.number.toString(),
                                                style = extTextStyle(colors.accentText, 22, 28, FontWeight.Bold, tnum = true).copy(fontStyle = FontStyle.Italic),
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            BasicText(j.playerCn, style = extTextStyle(colors.text1, 12, 16, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                            if (j.year != 0) {
                                                Spacer(Modifier.height(2.dp))
                                                BasicText("${j.year} 退役", style = extTextStyle(colors.text3, 11, 13, tnum = true), maxLines = 1, softWrap = false)
                                            }
                                        }
                                    }
                                    repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                }
                SectionFooter("常规赛与季后赛数据王、退役球衣同步自虎扑球队资料（约 12 小时缓存）；湖人与雷霆退役球衣沿用本地核准名单，冠军与 NBA 杯合并本地记录。")
            }
        }
    }
}
