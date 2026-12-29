package com.yiyu.app.ui.screens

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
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
import com.yiyu.app.data.PlayerTeamExtraLogic
import com.yiyu.app.data.parser.EspnParser
import com.yiyu.app.ui.components.AppIcon
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.liquidRowPress
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.liquidglass.solidGlassButton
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

@Composable
internal fun ExtSeasonDropdown(
    selectedYear: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LiquidTheme.colors
    val density = LocalDensity.current
    var menuOpen by remember { mutableStateOf(false) }
    val curYear = remember { EspnParser.nbaSeasonYearFor(System.currentTimeMillis()) }
    val years = remember(curYear) { (0 until 10).map { curYear - it } }

    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) { menuOpen = !menuOpen },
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    "${selectedYear - 1}-$selectedYear",
                    style = extTextStyle(colors.text1, 13, 18, FontWeight.SemiBold, tnum = true),
                    maxLines = 1,
                    softWrap = false,
                )
                Spacer(Modifier.width(4.dp))
                BasicText("▾", style = extTextStyle(colors.text3, 11, 13), maxLines = 1, softWrap = false)
            }
        }
        if (menuOpen) {
            Popup(
                alignment = Alignment.TopStart,
                offset = IntOffset(0, with(density) { 44.dp.roundToPx() }),
                onDismissRequest = { menuOpen = false },
                properties = PopupProperties(focusable = true),
            ) {
                Column(
                    modifier = Modifier
                        .width(196.dp)
                        .shadow(10.dp, RoundedCornerShape(24.dp))
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.l1Bg.copy(alpha = 1f))
                        .border(0.5.dp, colors.edgeRing, RoundedCornerShape(24.dp))
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(8.dp),
                ) {
                    years.forEach { y ->
                        val selected = selectedYear == y
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) colors.innerFill else Color.Transparent)
                                .liquidRowPress(RoundedCornerShape(12.dp), role = Role.Button) {
                                    menuOpen = false
                                    onSelect(y)
                                }
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(modifier = Modifier.width(22.dp), contentAlignment = Alignment.Center) {
                                if (selected) AppIcon(pathData = AppIcons.Check, tint = colors.accentText, size = 15.dp, strokeWidth = 2.4f)
                            }
                            BasicText(
                                "${y - 1}-$y",
                                style = extTextStyle(if (selected) colors.accentText else colors.text1, 14, 20, if (selected) FontWeight.SemiBold else FontWeight.Normal, tnum = true),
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
