package com.yiyu.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yiyu.app.data.distinctGameLogTeamIds
import com.yiyu.app.data.gameLogRowOwnTeamLabel
import com.yiyu.app.data.playerGameLogToMatchRoute
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.TopBarIconButton
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.navigation.MatchDetailRoute
import com.yiyu.app.ui.state.PlayerSeasonGamesViewModel

@Composable
fun PlayerSeasonGamesScreen(
    vm: PlayerSeasonGamesViewModel,
    onBack: () -> Unit,
    motionReduced: Boolean = false,
    onOpenMatch: (MatchDetailRoute) -> Unit = {},
) {
    val colors = LiquidTheme.colors
    SubPageScaffold(
        title = "赛季逐场",
        onBack = onBack,
        rightAction = { bd ->
            TopBarIconButton(
                iconPath = AppIcons.Refresh,
                contentDescription = "刷新逐场",
                onClick = { vm.refresh() },
                backdrop = bd,
            )
        },
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(colors.bgBase),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = pad.calculateTopPadding(),
                bottom = maxOf(28.dp, pad.calculateBottomPadding()),
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "sg_filter") {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    ExtSeasonDropdown(
                        selectedYear = vm.year,
                        onSelect = { vm.selectFilter(it, vm.type) },
                    )
                    Spacer(Modifier.width(10.dp))
                    ExtRegPostSegment(
                        selectedType = vm.type,
                        onSelect = { vm.selectFilter(vm.year, it) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item(key = "sg_list") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassCard(20.dp)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            BasicText("赛季全部逐场", style = extTextStyle(colors.text1, 17, 22, FontWeight.SemiBold), modifier = Modifier.weight(1f), maxLines = 1, softWrap = false)
                            BasicText("共 ${vm.games.size} 场", style = extTextStyle(colors.text3, 11, 13, tnum = true), maxLines = 1, softWrap = false)
                        }
                        Spacer(Modifier.height(4.dp))

                        when {
                            vm.loading && vm.games.isEmpty() -> {
                                repeat(10) {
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
                            vm.games.isEmpty() -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 120.dp)
                                        .padding(vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    BasicText("该赛季该阶段暂无逐场记录", style = extTextStyle(colors.text2, 13, 18), maxLines = 1, softWrap = false)
                                    Spacer(Modifier.height(8.dp))
                                    if (vm.type != 2) {
                                        ExtRetryCapsule(onClick = { vm.selectFilter(vm.year, 2) }, text = "切回常规赛")
                                    } else {
                                        ExtRetryCapsule(onClick = { vm.refresh() })
                                    }
                                }
                            }
                            else -> {
                                PlayerGameLogTableHeader()
                                Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    val multiTeam = distinctGameLogTeamIds(vm.games).size > 1
                                    vm.games.forEachIndexed { idx, g ->
                                        PlayerGameLogTableRow(
                                            g = g,
                                            onClick = if (g.eventId.isNotBlank()) {
                                                { onOpenMatch(playerGameLogToMatchRoute(g, vm.profile)) }
                                            } else {
                                                null
                                            },
                                            showDivider = idx < vm.games.lastIndex,
                                            ownTeamLabel = if (multiTeam) gameLogRowOwnTeamLabel(g) else null,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    SectionFooter("逐场数据来自 ESPN，与概览近期比赛同源。")
                }
            }
        }
    }
}
