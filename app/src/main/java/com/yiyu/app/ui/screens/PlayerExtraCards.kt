package com.yiyu.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.kyant.shapes.Capsule
import com.yiyu.app.data.NbaPlayerGameLogItem
import com.yiyu.app.data.PlayerTeamExtraLogic
import com.yiyu.app.data.distinctGameLogTeamIds
import com.yiyu.app.data.gameLogRowOwnTeamLabel
import com.yiyu.app.data.parser.EspnParser
import com.yiyu.app.data.playerGameLogToMatchRoute
import com.yiyu.app.ui.components.AppIcon
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.ColoredScoreText
import com.yiyu.app.ui.components.liquidRowPress
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.LocalMotionReduced
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.liquidglass.solidGlassButton
import com.yiyu.app.ui.navigation.MatchDetailRoute
import com.yiyu.app.ui.state.PlayerDetailViewModel
import java.util.Locale

internal fun extTextStyle(
    color: Color,
    sp: Int,
    lh: Int,
    weight: FontWeight = FontWeight.Normal,
    align: TextAlign = TextAlign.Start,
    tnum: Boolean = false,
): TextStyle = detailTextStyle(color, sp, weight, align, tnum).copy(lineHeight = lh.sp)

@Composable
internal fun ExtSkeletonBar(width: Dp, height: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(6.dp))
            .background(LiquidTheme.colors.text3.copy(alpha = 0.12f)),
    )
}

@Composable
internal fun ExtRetryCapsule(onClick: () -> Unit, text: String = "重试") {
    val colors = LiquidTheme.colors
    Box(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .height(32.dp)
                .solidGlassButton(Capsule())
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(text, style = extTextStyle(colors.accentText, 12, 16, FontWeight.SemiBold), maxLines = 1, softWrap = false)
        }
    }
}

private fun shortSeasonLabel(year: Int): String = "${year - 1}-${(year % 100).toString().padStart(2, '0')}"

@Composable
internal fun ExtSeasonDropdown(
    selectedYear: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LiquidTheme.colors
    val density = LocalDensity.current
    var menuOpen by remember { mutableStateOf(false) }
    var popupMounted by remember { mutableStateOf(false) }
    val menuProgress = remember { Animatable(0f) }
    val dropdownReduceMotion = LocalMotionReduced.current
    val curYear = remember { EspnParser.nbaSeasonYearFor(System.currentTimeMillis()) }
    val years = remember(curYear) { (0 until 10).map { curYear - it } }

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
        modifier = modifier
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
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    shortSeasonLabel(selectedYear),
                    style = extTextStyle(colors.text1, 13, 18, FontWeight.SemiBold, tnum = true),
                    maxLines = 1,
                    softWrap = false,
                )
                Spacer(Modifier.width(4.dp))
                BasicText(
                    "▾",
                    style = extTextStyle(colors.text3, 11, 13),
                    modifier = Modifier.graphicsLayer { rotationZ = -180f * menuProgress.value },
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        if (popupMounted) {
            Popup(
                alignment = Alignment.TopEnd,
                offset = IntOffset(0, with(density) { 44.dp.roundToPx() }),
                onDismissRequest = { menuOpen = false },
                properties = PopupProperties(focusable = true),
            ) {
                Column(
                    modifier = Modifier
                        .width(116.dp)
                        .graphicsLayer {
                            val p = menuProgress.value
                            alpha = p
                            scaleX = 0.88f + 0.12f * p
                            scaleY = 0.78f + 0.22f * p
                            translationY = (1f - p) * (-8.dp.toPx())
                            transformOrigin = TransformOrigin(1f, 0f)
                        }
                        .shadow(10.dp, RoundedCornerShape(32.dp))
                        .clip(RoundedCornerShape(32.dp))
                        .background(colors.l1Bg.copy(alpha = 1f))
                        .border(0.5.dp, colors.edgeRing, RoundedCornerShape(32.dp))
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(8.dp),
                ) {
                    years.forEach { y ->
                        val selected = selectedYear == y
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .liquidRowPress(RoundedCornerShape(20.dp), role = Role.Button) {
                                    menuOpen = false
                                    onSelect(y)
                                }
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(modifier = Modifier.width(18.dp), contentAlignment = Alignment.Center) {
                                if (selected) AppIcon(pathData = AppIcons.Check, tint = colors.text1, size = 15.dp, strokeWidth = 2.4f)
                            }
                            Spacer(Modifier.width(4.dp))
                            BasicText(
                                shortSeasonLabel(y),
                                style = extTextStyle(colors.text1, 14, 20, if (selected) FontWeight.SemiBold else FontWeight.Medium, tnum = true),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ExtRegPostSegment(
    selectedType: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    visualHeight: Dp = 38.dp,
) {
    val colors = LiquidTheme.colors
    Box(modifier = modifier.height(44.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(visualHeight)
                .clip(Capsule())
                .background(colors.innerFill),
        )
        Row(
            modifier = Modifier.fillMaxWidth().height(44.dp).padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(Pair(2, "常规赛"), Pair(3, "季后赛")).forEach { (type, label) ->
                val sel = selectedType == type
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Tab) { onSelect(type) },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp)
                            .height(visualHeight - 6.dp)
                            .then(if (sel) Modifier.solidGlassButton(Capsule()) else Modifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            label,
                            style = extTextStyle(if (sel) colors.accentText else colors.text2, 12, 16, if (sel) FontWeight.SemiBold else FontWeight.Medium),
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
fun PlayerSalaryCard(vm: PlayerDetailViewModel, motionReduced: Boolean) {
    val colors = LiquidTheme.colors
    val curYear = vm.currentSeasonYear
    Column(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BasicText("薪水与合同", style = extTextStyle(colors.text1, 17, 22, FontWeight.SemiBold), modifier = Modifier.weight(1f), maxLines = 1, softWrap = false)
                BasicText(vm.contractsSourceLabel, style = extTextStyle(colors.text3, 12, 16), maxLines = 1, softWrap = false)
            }
            Spacer(Modifier.height(12.dp))

            when {
                vm.contractsLoading && vm.contracts.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.innerFill).padding(16.dp),
                    ) {
                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                BasicText("${PlayerTeamExtraLogic.contractSeasonLabel(curYear)} 赛季薪水", style = extTextStyle(colors.text2, 14, 20), maxLines = 1)
                            }
                            Spacer(Modifier.height(12.dp))
                            ExtSkeletonBar(168.dp, 30.dp)
                            Spacer(Modifier.height(12.dp))
                            ExtSkeletonBar(200.dp, 13.dp)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    BasicText("近年薪资", style = extTextStyle(colors.text1, 15, 20, FontWeight.SemiBold), maxLines = 1)
                    Spacer(Modifier.height(8.dp))
                    repeat(5) {
                        Row(modifier = Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            ExtSkeletonBar(72.dp, 15.dp)
                            ExtSkeletonBar(64.dp, 15.dp)
                        }
                    }
                }

                vm.contracts.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.innerFill),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        BasicText("暂无薪资披露", style = extTextStyle(colors.text2, 13, 18), maxLines = 1)
                        Spacer(Modifier.height(8.dp))
                        ExtRetryCapsule(onClick = { vm.loadContracts(force = true) })
                    }
                }

                else -> {
                    val byYear = vm.contracts.associateBy { it.year }
                    val cur = byYear[curYear]
                    val remaining = PlayerTeamExtraLogic.remainingTotalIfCovered(vm.contracts, curYear)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.innerFill)
                            .padding(16.dp),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            BasicText(
                                "${PlayerTeamExtraLogic.contractSeasonLabel(curYear)} 赛季薪水",
                                style = extTextStyle(colors.text2, 14, 20),
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                softWrap = false,
                            )
                            val remYears = cur?.yearsRemaining
                            if (remYears != null && remYears > 0) {
                                Box(
                                    modifier = Modifier.height(26.dp).solidGlassButton(Capsule()).padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText("剩余 $remYears 年", style = extTextStyle(colors.text1, 11, 13, FontWeight.SemiBold, tnum = true), maxLines = 1, softWrap = false)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        if (cur != null) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                                BasicText(
                                    "$${PlayerTeamExtraLogic.formatM(cur.salary)}M",
                                    style = extTextStyle(colors.text1, 30, 36, FontWeight.Bold, tnum = true),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                                Spacer(Modifier.width(8.dp))
                                BasicText(
                                    String.format(Locale.US, "约 %,.1f 万美元", cur.salary / 1e4),
                                    style = extTextStyle(colors.text2, 13, 18, tnum = true),
                                    modifier = Modifier.padding(bottom = 4.dp).weight(1f),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        } else {
                            BasicText("本赛季合同待更新", style = extTextStyle(colors.text2, 13, 18), maxLines = 1)
                            Spacer(Modifier.height(4.dp))
                            BasicText("—", style = extTextStyle(colors.text1, 30, 36, FontWeight.Bold, tnum = true), maxLines = 1, softWrap = false)
                        }
                        Spacer(Modifier.height(10.dp))
                        if (remaining != null) {
                            val suffix = if (vm.contractsSourceLabel.contains("虎扑")) {
                                "按虎扑逐年明细累加"
                            } else if (remaining.second == 0) {
                                "赛季结束后到期"
                            } else {
                                "含选项年条款"
                            }
                            BasicText(
                                "合同剩余总薪资参考：$${PlayerTeamExtraLogic.formatM(remaining.first)}M · $suffix",
                                style = extTextStyle(colors.text2, 12, 16, tnum = true),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else {
                            BasicText("后续年度薪资以官方披露为准", style = extTextStyle(colors.text3, 12, 16), maxLines = 1)
                        }
                    }

                    val recent = PlayerTeamExtraLogic.recentSalaryItems(vm.contracts, curYear)
                    if (recent.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        BasicText("近年薪资", style = extTextStyle(colors.text1, 15, 20, FontWeight.SemiBold), maxLines = 1)
                        Spacer(Modifier.height(6.dp))
                        recent.forEach { item ->
                            val isCur = item.year == curYear
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .then(
                                        if (isCur) {
                                            Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(colors.accentText.copy(alpha = if (colors.isDark) 0.16f else 0.08f))
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                BasicText(
                                    if (isCur) "${PlayerTeamExtraLogic.contractSeasonLabel(curYear)} · 本赛季" else PlayerTeamExtraLogic.contractSeasonLabel(item.year),
                                    style = extTextStyle(if (isCur) colors.accentText else colors.text1, 15, 20, if (isCur) FontWeight.SemiBold else FontWeight.Normal, tnum = true),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                                BasicText(
                                    "$${PlayerTeamExtraLogic.formatM(item.salary)}M",
                                    style = extTextStyle(if (isCur) colors.accentText else colors.text1, 15, 20, if (isCur) FontWeight.SemiBold else FontWeight.Medium, tnum = true),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }
        }
        SectionFooter(
            if (vm.contractsSourceLabel.contains("虎扑")) {
                "部分当季薪资由虎扑合同记录补充（来源见右上角），不含奖金与未披露选项；剩余总额按虎扑已列年度累加仅供参考。"
            } else {
                "基础年薪来自 ESPN 合同记录，奖金、交易保证金与未披露选项条款未计入。"
            },
        )
    }
}

@Composable
fun PlayerHonorsCard(
    vm: PlayerDetailViewModel,
    careerSeasonsCount: Int,
    regAvgCount: Int,
    motionReduced: Boolean,
) {
    val colors = LiquidTheme.colors
    var expanded by remember { mutableStateOf(false) }
    val seasonCount = if (careerSeasonsCount > 0) careerSeasonsCount else regAvgCount

    Column(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BasicText("赛季与荣誉", style = extTextStyle(colors.text1, 17, 22, FontWeight.SemiBold), modifier = Modifier.weight(1f), maxLines = 1, softWrap = false)
                if (seasonCount > 0) {
                    BasicText("生涯 $seasonCount 个赛季", style = extTextStyle(colors.text3, 12, 16, tnum = true), maxLines = 1, softWrap = false)
                }
            }
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.innerFill)
                    .padding(vertical = 12.dp, horizontal = 4.dp),
            ) {
                listOf(
                    Triple("33", "常规赛 MVP", "常规赛MVP"),
                    Triple("43", "总决赛 MVP", "总决赛MVP"),
                    Triple("44", "最佳阵容一阵", "最佳一阵"),
                    Triple("53", "全明星赛 MVP", "全明星MVP"),
                ).forEach { (aid, fullName, shortLabel) ->
                    val count = vm.awards.firstOrNull { it.awardId == aid || it.name == fullName }?.years?.size ?: 0
                    Column(
                        modifier = Modifier.weight(1f).padding(horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        BasicText(
                            if (count > 0) "×$count" else "—",
                            style = extTextStyle(colors.accentText, 20, 25, FontWeight.Bold, align = TextAlign.Center, tnum = true),
                            maxLines = 1,
                            softWrap = false,
                        )
                        Spacer(Modifier.height(4.dp))
                        BasicText(
                            shortLabel,
                            style = extTextStyle(colors.text2, 11, 13, align = TextAlign.Center),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            when {
                vm.awardsLoading && vm.awards.isEmpty() -> {
                    Spacer(Modifier.height(10.dp))
                    repeat(6) {
                        Row(modifier = Modifier.fillMaxWidth().height(58.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                ExtSkeletonBar(112.dp, 15.dp)
                                Spacer(Modifier.height(6.dp))
                                ExtSkeletonBar(150.dp, 12.dp)
                            }
                            ExtSkeletonBar(28.dp, 15.dp)
                        }
                    }
                }

                vm.awards.isEmpty() -> {
                    Spacer(Modifier.height(10.dp))
                    Column(
                        modifier = Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(14.dp)).background(colors.innerFill),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        BasicText("暂无荣誉记录", style = extTextStyle(colors.text2, 13, 18), maxLines = 1)
                        Spacer(Modifier.height(8.dp))
                        ExtRetryCapsule(onClick = { vm.loadAwards(force = true) })
                    }
                }

                else -> {
                    val sorted = PlayerTeamExtraLogic.sortAwardSummaries(vm.awards)
                    val shown = if (expanded) sorted else sorted.take(8)
                    Spacer(Modifier.height(8.dp))
                    shown.forEachIndexed { idx, item ->
                        if (idx > 0) Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp).padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                BasicText(item.name, style = extTextStyle(colors.text1, 15, 20, FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                Spacer(Modifier.height(3.dp))
                                BasicText(
                                    PlayerTeamExtraLogic.formatAwardYearsLine(item.years),
                                    style = extTextStyle(colors.text3, 12, 16, tnum = true),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false,
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            BasicText("×${item.years.size}", style = extTextStyle(colors.accentText, 15, 20, FontWeight.SemiBold, tnum = true), maxLines = 1, softWrap = false)
                        }
                    }
                    if (sorted.size > 8) {
                        Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) { expanded = !expanded },
                            contentAlignment = Alignment.Center,
                        ) {
                            val text = if (expanded) {
                                "收起荣誉明细"
                            } else {
                                "展开全部 ${sorted.size} 项荣誉（还有 ${sorted.size - 8} 项）›"
                            }
                            BasicText(text, style = extTextStyle(colors.accentText, 14, 20, FontWeight.Medium), maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
        SectionFooter("荣誉统计来自 ESPN 官方奖项记录（获奖年份为该赛季结束年）；接口未收录的总冠军次数、全明星入选次数不混入本表统计。")
    }
}


@Composable
internal fun PlayerGameLogTableHeader() {
    val colors = LiquidTheme.colors
    Row(modifier = Modifier.fillMaxWidth().height(32.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicText("日期", modifier = Modifier.width(42.dp), style = extTextStyle(colors.text3, 11, 16), maxLines = 1, softWrap = false)
        BasicText("对手", modifier = Modifier.weight(1f).padding(start = 2.dp, end = 6.dp), style = extTextStyle(colors.text3, 11, 16), maxLines = 1, softWrap = false)
        BasicText("比分", modifier = Modifier.width(56.dp), style = extTextStyle(colors.text3, 11, 16, align = TextAlign.Center), maxLines = 1, softWrap = false)
        BasicText("结果", modifier = Modifier.width(30.dp), style = extTextStyle(colors.text3, 11, 16, align = TextAlign.Center), maxLines = 1, softWrap = false)
        BasicText("得分", modifier = Modifier.width(38.dp), style = extTextStyle(colors.text3, 11, 16, align = TextAlign.Center), maxLines = 1, softWrap = false)
        BasicText("篮板", modifier = Modifier.width(34.dp), style = extTextStyle(colors.text3, 11, 16, align = TextAlign.Center), maxLines = 1, softWrap = false)
        BasicText("助攻", modifier = Modifier.width(34.dp), style = extTextStyle(colors.text3, 11, 16, align = TextAlign.Center), maxLines = 1, softWrap = false)
        Spacer(Modifier.width(6.dp))
    }
}

@Composable
internal fun PlayerGameLogTableRow(
    g: NbaPlayerGameLogItem,
    onClick: (() -> Unit)?,
    showDivider: Boolean,
    ownTeamLabel: String? = null,
) {
    val colors = LiquidTheme.colors
    val winGreen = Color(0xFF2E9E5B)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(8.dp))
                .then(
                    if (onClick != null) {
                        Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onClick)
                    } else {
                        Modifier
                    },
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(g.dateLabel.ifBlank { "—" }, modifier = Modifier.width(42.dp), style = extTextStyle(colors.text3, 11, 16, tnum = true), maxLines = 1, softWrap = false)
            BasicText(
                if (!ownTeamLabel.isNullOrBlank()) "[$ownTeamLabel] ${if (g.isHome) "vs" else "@"} ${g.opponentNameCn}" else "${if (g.isHome) "vs" else "@"} ${g.opponentNameCn}",
                modifier = Modifier.weight(1f).padding(start = 2.dp, end = 6.dp),
                style = extTextStyle(colors.text1, 13, 18, FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
            ColoredScoreText(
                text = if (g.ownScore != null && g.oppScore != null) "${g.ownScore}:${g.oppScore}" else "—",
                color = colors.text1,
                mutedColor = colors.text2,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.width(56.dp),
                textAlign = TextAlign.Center,
                enabled = g.ownScore != null && g.oppScore != null,
            )
            Box(modifier = Modifier.width(30.dp), contentAlignment = Alignment.Center) {
                if (g.resultTag == "胜" || g.resultTag == "负") {
                    val isWin = g.resultTag == "胜"
                    BasicText(
                        if (isWin) "W" else "L",
                        style = extTextStyle(if (isWin) winGreen else colors.accentText, 12, 16, FontWeight.Bold, TextAlign.Center),
                        maxLines = 1,
                        softWrap = false,
                    )
                } else {
                    BasicText("—", style = extTextStyle(colors.text3, 12, 16, align = TextAlign.Center), maxLines = 1, softWrap = false)
                }
            }
            BasicText(g.pts.toString(), modifier = Modifier.width(38.dp), style = extTextStyle(colors.accentText, 13, 18, FontWeight.Bold, TextAlign.Center, tnum = true), maxLines = 1, softWrap = false)
            BasicText(g.reb.toString(), modifier = Modifier.width(34.dp), style = extTextStyle(colors.text2, 12, 16, align = TextAlign.Center, tnum = true), maxLines = 1, softWrap = false)
            BasicText(g.ast.toString(), modifier = Modifier.width(34.dp), style = extTextStyle(colors.text2, 12, 16, align = TextAlign.Center, tnum = true), maxLines = 1, softWrap = false)
            Spacer(Modifier.width(6.dp))
        }
        if (showDivider) {
            Box(Modifier.fillMaxWidth().padding(start = 44.dp).height(0.5.dp).background(colors.hairline))
        }
    }
}

@Composable
private fun ExtThreeColGrid(
    itemCount: Int,
    content: @Composable (index: Int, modifier: Modifier) -> Unit,
) {
    val rows = (itemCount + 2) / 3
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (r in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (c in 0 until 3) {
                    val idx = r * 3 + c
                    if (idx < itemCount) {
                        content(idx, Modifier.weight(1f))
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ExtQuotaCell(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    valueSp: Int = 20,
    valueLh: Int = 25,
    labelSp: Int = 12,
    labelLh: Int = 16,
    labelColor: Color? = null,
    vPad: Dp = 9.dp,
    showRankSlot: Boolean = false,
    rank: Int? = null,
) {
    val colors = LiquidTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.innerFill)
            .padding(horizontal = 4.dp, vertical = vPad),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicText(
            value,
            style = extTextStyle(colors.text1, valueSp, valueLh, FontWeight.Bold, align = TextAlign.Center, tnum = true),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
        Spacer(Modifier.height(2.dp))
        BasicText(
            label,
            style = extTextStyle(labelColor ?: colors.text2, labelSp, labelLh, align = TextAlign.Center),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
        if (showRankSlot) {
            Box(modifier = Modifier.height(14.dp), contentAlignment = Alignment.Center) {
                if (rank != null && rank > 0) {
                    BasicText(
                        "联盟第 $rank",
                        style = extTextStyle(colors.text3, 11, 13, align = TextAlign.Center, tnum = true),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun ExtStatSkeletonGrid() {
    val colors = LiquidTheme.colors
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(2) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(62.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.innerFill),
                        contentAlignment = Alignment.Center,
                    ) {
                        ExtSkeletonBar(40.dp, 18.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExtStatEmptyPanel(text: String, onRetry: (() -> Unit)? = null) {
    val colors = LiquidTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.innerFill)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        BasicText(text, style = extTextStyle(colors.text2, 13, 18), maxLines = 1, softWrap = false)
        if (onRetry != null) {
            Spacer(Modifier.height(4.dp))
            ExtRetryCapsule(onClick = onRetry)
        }
    }
}

@Composable
private fun ExtExpandChip(
    expanded: Boolean,
    expandText: String,
    collapseText: String,
    motionReduced: Boolean,
    onToggle: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.Center) {
        PdChip(
            text = if (expanded) collapseText else expandText,
            selected = !expanded,
            onClick = onToggle,
            motionReduced = motionReduced,
            visualHeight = 32.dp,
            fontSizeSp = 12,
            lineHeightSp = 16,
        )
    }
}

private fun hupuQuotaText(q: String?): String {
    val v = q?.trim().orEmpty()
    return if (v.isEmpty() || v == "-") "—" else v
}

@Composable
fun PlayerBasicStatsCard(vm: PlayerDetailViewModel, motionReduced: Boolean) {
    val colors = LiquidTheme.colors
    var basicExpanded by remember(vm.dataYear, vm.dataStageType) { mutableStateOf(false) }
    val stageText = if (vm.dataStageType == PlayerDetailViewModel.REG_TYPE) "常规赛" else "季后赛"
    val coreSpecs = listOf("ptsAvg" to "得分", "rebAvg" to "篮板", "astAvg" to "助攻", "stlAvg" to "抢断", "blkAvg" to "盖帽", "toAvg" to "失误")
    val coreNames = coreSpecs.map { it.first }.toSet()
    val pctSpecs = listOf("fgp" to "投篮命中率", "tpp" to "三分命中率", "ftp" to "罚球命中率")
    val pctNames = pctSpecs.map { it.first }.toSet()
    val byName = vm.dataBasic.associateBy { it.name }
    val hasData = PlayerTeamExtraLogic.hasValidHupuQuota(vm.dataBasic)
    val extraList = vm.dataBasic.filter { it.name !in coreNames && it.name !in pctNames && it.quota.isNotBlank() && it.quota.trim() != "-" }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = if (motionReduced) snap() else tween(220, easing = FastOutSlowInEasing))
            .glassCard(26.dp)
            .padding(16.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BasicText("基础数据", style = extTextStyle(colors.text1, 17, 22, FontWeight.SemiBold), modifier = Modifier.weight(1f), maxLines = 1, softWrap = false)
            BasicText("${vm.dataYear - 1}-${vm.dataYear} · $stageText", style = extTextStyle(colors.text3, 11, 13, tnum = true), maxLines = 1, softWrap = false)
        }
        Spacer(Modifier.height(12.dp))

        when {
            vm.dataLoading && !hasData -> ExtStatSkeletonGrid()
            !hasData -> ExtStatEmptyPanel("该赛季该阶段暂无基础数据", onRetry = { vm.retryDataStats() })
            else -> {
                ExtThreeColGrid(coreSpecs.size) { idx, mod ->
                    val (key, label) = coreSpecs[idx]
                    ExtQuotaCell(value = hupuQuotaText(byName[key]?.quota), label = label, modifier = mod)
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.innerFill)
                        .padding(10.dp),
                ) {
                    pctSpecs.forEach { (key, label) ->
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            BasicText(
                                hupuQuotaText(byName[key]?.quota),
                                style = extTextStyle(colors.text1, 15, 20, FontWeight.Bold, align = TextAlign.Center, tnum = true),
                                maxLines = 1,
                                softWrap = false,
                            )
                            Spacer(Modifier.height(2.dp))
                            BasicText(label, style = extTextStyle(colors.text3, 11, 13, align = TextAlign.Center), maxLines = 1, softWrap = false)
                        }
                    }
                }
                if (basicExpanded && extraList.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    ExtThreeColGrid(extraList.size) { idx, mod ->
                        val item = extraList[idx]
                        ExtQuotaCell(
                            value = item.quota,
                            label = item.cnName.ifBlank { item.name },
                            modifier = mod,
                            valueSp = 17,
                            valueLh = 22,
                            labelSp = 11,
                            labelLh = 13,
                            vPad = 8.dp,
                        )
                    }
                }
                if (extraList.isNotEmpty()) {
                    ExtExpandChip(
                        expanded = basicExpanded,
                        expandText = "更多基础数据",
                        collapseText = "收起基础数据",
                        motionReduced = motionReduced,
                        onToggle = { basicExpanded = !basicExpanded },
                    )
                }
            }
        }
    }
}

@Composable
fun PlayerAdvancedStatsCard(vm: PlayerDetailViewModel, motionReduced: Boolean) {
    val colors = LiquidTheme.colors
    var advExpanded by remember(vm.dataYear, vm.dataStageType) { mutableStateOf(false) }
    val stageText = if (vm.dataStageType == PlayerDetailViewModel.REG_TYPE) "常规赛" else "季后赛"
    val coreKeys = listOf("tsp", "efgp", "usgp", "ortg", "drtg", "nrtg", "astp", "astTo", "pie")
    val coreFallbackLabels = mapOf(
        "tsp" to "真实命中率", "efgp" to "有效命中率", "usgp" to "回合占有率",
        "ortg" to "进攻效率", "drtg" to "防守效率", "nrtg" to "净效率",
        "astp" to "助攻率", "astTo" to "助攻失误比", "pie" to "比赛贡献值",
    )
    val coreSet = coreKeys.toSet()
    val byName = vm.dataAdvanced.associateBy { it.name }
    val hasData = PlayerTeamExtraLogic.hasValidHupuQuota(vm.dataAdvanced)
    val validCount = vm.dataAdvanced.count { val q = it.quota.trim(); q.isNotEmpty() && q != "-" }
    val extraList = vm.dataAdvanced.filter { it.name !in coreSet && it.quota.isNotBlank() && it.quota.trim() != "-" }

    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(animationSpec = if (motionReduced) snap() else tween(220, easing = FastOutSlowInEasing))
                .glassCard(26.dp)
                .padding(16.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BasicText("进阶数据", style = extTextStyle(colors.text1, 17, 22, FontWeight.SemiBold), modifier = Modifier.weight(1f), maxLines = 1, softWrap = false)
                BasicText("${vm.dataYear - 1}-${vm.dataYear} · $stageText", style = extTextStyle(colors.text3, 11, 13, tnum = true), maxLines = 1, softWrap = false)
            }
            Spacer(Modifier.height(12.dp))

            when {
                vm.dataLoading && !hasData -> ExtStatSkeletonGrid()
                !hasData -> ExtStatEmptyPanel("该赛季该阶段暂无进阶数据", onRetry = { vm.retryDataStats() })
                else -> {
                    ExtThreeColGrid(coreKeys.size) { idx, mod ->
                        val key = coreKeys[idx]
                        val item = byName[key]
                        ExtQuotaCell(
                            value = hupuQuotaText(item?.quota),
                            label = item?.cnName?.takeIf { it.isNotBlank() } ?: coreFallbackLabels[key].orEmpty(),
                            modifier = mod,
                            valueSp = 17,
                            valueLh = 22,
                            labelSp = 11,
                            labelLh = 13,
                            labelColor = colors.text2,
                            vPad = 8.dp,
                            showRankSlot = true,
                            rank = item?.rank,
                        )
                    }
                    if (advExpanded && extraList.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        ExtThreeColGrid(extraList.size) { idx, mod ->
                            val item = extraList[idx]
                            ExtQuotaCell(
                                value = item.quota,
                                label = item.cnName.ifBlank { item.name },
                                modifier = mod,
                                valueSp = 17,
                                valueLh = 22,
                                labelSp = 11,
                                labelLh = 13,
                                vPad = 8.dp,
                                showRankSlot = true,
                                rank = item.rank,
                            )
                        }
                    }
                    if (extraList.isNotEmpty()) {
                        ExtExpandChip(
                            expanded = advExpanded,
                            expandText = "展开全部 $validCount 项进阶数据",
                            collapseText = "收起进阶数据",
                            motionReduced = motionReduced,
                            onToggle = { advExpanded = !advExpanded },
                        )
                    }
                }
            }
        }
        SectionFooter("基础与进阶数据来自虎扑官方统计；进攻/防守/净效率为每百回合口径，未出战阶段显示暂无数据。")
    }
}

@Composable
fun PlayerSeasonGamesPreviewCard(
    vm: PlayerDetailViewModel,
    motionReduced: Boolean,
    onOpenMatch: (MatchDetailRoute) -> Unit,
    onOpenPlayerSeasonGames: (Int, Int) -> Unit,
) {
    val colors = LiquidTheme.colors
    val list = vm.dataGames
    val stageText = if (vm.dataStageType == PlayerDetailViewModel.REG_TYPE) "常规赛" else "季后赛"
    val shortLabel = "${vm.dataYear - 1}-${(vm.dataYear % 100).toString().padStart(2, '0')}"

    Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BasicText("赛季逐场", style = extTextStyle(colors.text1, 17, 22, FontWeight.SemiBold), modifier = Modifier.weight(1f), maxLines = 1, softWrap = false)
            BasicText("$shortLabel · $stageText · 共 ${list.size} 场", style = extTextStyle(colors.text3, 11, 13, tnum = true), maxLines = 1, softWrap = false)
        }
        Spacer(Modifier.height(8.dp))

        when {
            vm.dataGamesLoading && list.isEmpty() -> {
                Column(modifier = Modifier.fillMaxWidth()) {
                    repeat(5) {
                        Row(modifier = Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                            ExtSkeletonBar(34.dp, 12.dp)
                            Spacer(Modifier.width(12.dp))
                            ExtSkeletonBar(72.dp, 13.dp)
                            Spacer(Modifier.weight(1f))
                            ExtSkeletonBar(44.dp, 13.dp)
                            Spacer(Modifier.width(12.dp))
                            ExtSkeletonBar(20.dp, 13.dp)
                        }
                    }
                }
            }
            list.isEmpty() -> ExtStatEmptyPanel("该赛季该阶段暂无逐场记录", onRetry = { vm.retryDataGames() })
            else -> {
                PlayerGameLogTableHeader()
                Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
                val shown = list.take(10)
                val multiTeam = distinctGameLogTeamIds(list).size > 1
                shown.forEachIndexed { idx, g ->
                    PlayerGameLogTableRow(
                        g = g,
                        onClick = if (g.eventId.isNotBlank()) {
                            { onOpenMatch(playerGameLogToMatchRoute(g, vm.detail?.profile)) }
                        } else {
                            null
                        },
                        showDivider = idx < shown.lastIndex,
                        ownTeamLabel = if (multiTeam) gameLogRowOwnTeamLabel(g) else null,
                    )
                }
                if (list.size > 10) {
                    Box(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.Center) {
                        PdChip(
                            text = "查看全部 ${list.size} 场比赛 ›",
                            selected = true,
                            onClick = { onOpenPlayerSeasonGames(vm.dataYear, vm.dataStageType) },
                            motionReduced = motionReduced,
                            visualHeight = 32.dp,
                            fontSizeSp = 12,
                            lineHeightSp = 16,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PlayerCareerMaxCard(vm: PlayerDetailViewModel, motionReduced: Boolean) {
    val colors = LiquidTheme.colors
    var maxExpanded by remember(vm.careerStageType) { mutableStateOf(false) }
    val stageText = if (vm.careerStageType == PlayerDetailViewModel.REG_TYPE) "常规赛" else "季后赛"
    val coreSpecs = listOf("maxPts" to "得分", "maxReb" to "篮板", "maxAsts" to "助攻", "maxStl" to "抢断", "maxBlk" to "盖帽", "maxTpm" to "三分命中")
    val coreNames = coreSpecs.map { it.first }.toSet()
    val byName = vm.careerMaxList.associateBy { it.name }
    val hasData = PlayerTeamExtraLogic.hasValidHupuQuota(vm.careerMaxList)
    val validCount = vm.careerMaxList.count { val q = it.quota.trim(); q.isNotEmpty() && q != "-" }
    val extraList = vm.careerMaxList.filter { it.name !in coreNames && it.quota.isNotBlank() && it.quota.trim() != "-" }

    Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BasicText("生涯最高", style = extTextStyle(colors.text1, 17, 22, FontWeight.SemiBold), modifier = Modifier.weight(1f), maxLines = 1, softWrap = false)
            BasicText(stageText, style = extTextStyle(colors.text3, 11, 13), maxLines = 1, softWrap = false)
        }
        Spacer(Modifier.height(12.dp))

        when {
            vm.careerLoading && !hasData -> ExtStatSkeletonGrid()
            !hasData -> ExtStatEmptyPanel("该阶段暂无生涯最高数据", onRetry = { vm.ensureCareerTabLoaded(force = true) })
            else -> {
                ExtThreeColGrid(coreSpecs.size) { idx, mod ->
                    val (key, label) = coreSpecs[idx]
                    ExtQuotaCell(value = hupuQuotaText(byName[key]?.quota), label = label, modifier = mod)
                }
                if (maxExpanded && extraList.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    ExtThreeColGrid(extraList.size) { idx, mod ->
                        val item = extraList[idx]
                        ExtQuotaCell(
                            value = item.quota,
                            label = item.cnName.ifBlank { item.name },
                            modifier = mod,
                            valueSp = 17,
                            valueLh = 22,
                            labelSp = 11,
                            labelLh = 13,
                            vPad = 8.dp,
                        )
                    }
                }
                if (extraList.isNotEmpty()) {
                    ExtExpandChip(
                        expanded = maxExpanded,
                        expandText = "展开全部 $validCount 项生涯最高",
                        collapseText = "收起生涯最高",
                        motionReduced = motionReduced,
                        onToggle = { maxExpanded = !maxExpanded },
                    )
                }
            }
        }
    }
}

@Composable
fun PlayerCareerTotalCard(vm: PlayerDetailViewModel, motionReduced: Boolean) {
    val colors = LiquidTheme.colors
    var totalExpanded by remember(vm.careerStageType) { mutableStateOf(false) }
    val stageText = if (vm.careerStageType == PlayerDetailViewModel.REG_TYPE) "常规赛" else "季后赛"
    val coreSpecs = listOf(
        "pts" to "总得分", "reb" to "总篮板", "ast" to "总助攻", "stl" to "总抢断", "blk" to "总盖帽",
        "games" to "出场数", "tpm" to "三分命中", "fgm" to "投篮命中", "td" to "三双",
    )
    val coreNames = coreSpecs.map { it.first }.toSet()
    val byName = vm.careerTotalList.associateBy { it.name }
    val hasData = PlayerTeamExtraLogic.hasValidHupuQuota(vm.careerTotalList)
    val validCount = vm.careerTotalList.count { val q = it.quota.trim(); q.isNotEmpty() && q != "-" }
    val extraList = vm.careerTotalList.filter { it.name !in coreNames && it.quota.isNotBlank() && it.quota.trim() != "-" }

    Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BasicText("生涯总数", style = extTextStyle(colors.text1, 17, 22, FontWeight.SemiBold), modifier = Modifier.weight(1f), maxLines = 1, softWrap = false)
            BasicText(stageText, style = extTextStyle(colors.text3, 11, 13), maxLines = 1, softWrap = false)
        }
        Spacer(Modifier.height(12.dp))

        when {
            vm.careerLoading && !hasData -> ExtStatSkeletonGrid()
            !hasData -> ExtStatEmptyPanel("该阶段暂无生涯总数数据", onRetry = { vm.ensureCareerTabLoaded(force = true) })
            else -> {
                ExtThreeColGrid(coreSpecs.size) { idx, mod ->
                    val (key, label) = coreSpecs[idx]
                    ExtQuotaCell(value = PlayerTeamExtraLogic.formatThousands(hupuQuotaText(byName[key]?.quota)), label = label, modifier = mod)
                }
                if (totalExpanded && extraList.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    ExtThreeColGrid(extraList.size) { idx, mod ->
                        val item = extraList[idx]
                        ExtQuotaCell(
                            value = PlayerTeamExtraLogic.formatThousands(item.quota),
                            label = item.cnName.ifBlank { item.name },
                            modifier = mod,
                            valueSp = 17,
                            valueLh = 22,
                            labelSp = 11,
                            labelLh = 13,
                            vPad = 8.dp,
                        )
                    }
                }
                if (extraList.isNotEmpty()) {
                    ExtExpandChip(
                        expanded = totalExpanded,
                        expandText = "展开全部 $validCount 项生涯总数",
                        collapseText = "收起生涯总数",
                        motionReduced = motionReduced,
                        onToggle = { totalExpanded = !totalExpanded },
                    )
                }
            }
        }
    }
}
