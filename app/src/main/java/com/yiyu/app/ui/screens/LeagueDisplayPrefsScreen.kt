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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.shapes.Capsule
import com.yiyu.app.data.LeagueDisplayLogic
import com.yiyu.app.data.LEAGUE_MAIN_PATHS
import com.yiyu.app.data.SettingsStore
import com.yiyu.app.ui.components.AppIcon
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.LiquidToastBus
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.components.liquidButtonPress
import com.yiyu.app.ui.components.liquidRowPress
import com.yiyu.app.ui.liquidglass.AppHapticLogic
import com.yiyu.app.ui.liquidglass.GlassSwitch
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.LocalHapticsEnabled
import com.yiyu.app.ui.liquidglass.LocalMotionReduced
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.liquidglass.solidGlassButton
import com.yiyu.app.ui.state.LeagueTabs

private fun ldStyle(color: Color, sp: Int, lh: Int, weight: FontWeight = FontWeight.Normal): TextStyle =
    TextStyle(
        color = color,
        fontSize = sp.sp,
        fontWeight = weight,
        lineHeight = lh.sp,
        letterSpacing = 0.sp,
        lineHeightStyle = LiquidLineHeightStyle,
    )

private fun leagueLabelOf(path: String): String =
    LeagueTabs.firstOrNull { it.second == path }?.first ?: path

@Composable
private fun ldHairline(startDp: Int = 16) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = startDp.dp)
            .height(0.5.dp)
            .background(LiquidTheme.colors.hairline),
    )
}

@Composable
private fun LDSwitchRow(title: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    val colors = LiquidTheme.colors
    val view = androidx.compose.ui.platform.LocalView.current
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
                onValueChange = { v -> if (hapticsEnabled) view.performHapticFeedback(AppHapticLogic.constantForToggle()); onChecked(v) },
            )
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        BasicText(title, style = ldStyle(colors.text1, 17, 22), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.width(12.dp))
        GlassSwitch(
            checked = checked,
            onCheckedChange = onChecked,
            reduceMotion = LocalMotionReduced.current,
        )
    }
}

@Composable
fun LeagueDisplayPrefsScreen(
    settingsStore: SettingsStore,
    onBack: () -> Unit,
) {
    val colors = LiquidTheme.colors
    val settings by settingsStore.settings.collectAsStateWithLifecycle()
    var defaultPickerOpen by remember { mutableStateOf(false) }

    val allPaths = LEAGUE_MAIN_PATHS
    val visiblePaths = LeagueDisplayLogic.parseLeagueOrderAndVisible(settings.leagueVisiblePaths, allPaths)
    val orderedPaths = remember(visiblePaths, allPaths) { visiblePaths + allPaths.filter { it !in visiblePaths } }
    val currentDefault = LeagueDisplayLogic.resolveLeagueDefaultPath(settings.leagueDefaultPath, visiblePaths)

    SubPageScaffold(
        title = "联赛显示",
        onBack = onBack,
        rightAction = { _ ->
            Box(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .widthIn(min = 84.dp)
                    .liquidButtonPress(onClick = {
                        settingsStore.resetLeagueDisplay()
                        LiquidToastBus.show("已恢复默认联赛显示")
                    })
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                BasicText(
                    text = "恢复默认",
                    style = ldStyle(colors.accentText, 15, 20, FontWeight.Medium),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        },
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "ld_group_main", contentType = "group") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    GroupCaption("联赛显示（顶栏与比赛列表同步）")
                    Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp)) {
                        orderedPaths.forEachIndexed { idx, path ->
                            val visible = path in visiblePaths
                            Row(
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .liquidRowPress(RoundedCornerShape(0.dp), role = Role.Button) {
                                            val ok = settingsStore.toggleLeagueVisiblePath(path)
                                            if (!ok) LiquidToastBus.show("至少保留 1 个联赛")
                                        }
                                        .padding(start = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(if (visible) colors.accentFill else Color.Transparent)
                                            .border(if (visible) 0.dp else 1.5.dp, if (visible) colors.accentFill else colors.text3, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (visible) {
                                            AppIcon(pathData = AppIcons.Check, tint = Color.White, size = 14.dp, strokeWidth = 2.4f)
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    BasicText(
                                        text = leagueLabelOf(path),
                                        style = ldStyle(colors.text1, 17, 22),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                if (visible && path == currentDefault) {
                                    BasicText(
                                        text = "默认",
                                        style = ldStyle(colors.text3, 12, 16),
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                    Spacer(Modifier.width(4.dp))
                                }

                                if (visible) {
                                    val vIdx = visiblePaths.indexOf(path)
                                    val canUp = vIdx > 0
                                    val canDown = vIdx >= 0 && vIdx < visiblePaths.lastIndex
                                    Box(
                                        modifier = Modifier
                                            .width(36.dp)
                                            .height(44.dp)
                                            .clickable(
                                                enabled = canUp,
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                role = Role.Button,
                                            ) { settingsStore.moveLeagueVisiblePath(path, -1) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        BasicText("↑", style = ldStyle(if (canUp) colors.text1 else colors.text3.copy(alpha = 0.35f), 16, 20, FontWeight.Medium))
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(36.dp)
                                            .height(44.dp)
                                            .clickable(
                                                enabled = canDown,
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                role = Role.Button,
                                            ) { settingsStore.moveLeagueVisiblePath(path, 1) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        BasicText("↓", style = ldStyle(if (canDown) colors.text1 else colors.text3.copy(alpha = 0.35f), 16, 20, FontWeight.Medium))
                                    }
                                } else {
                                    Spacer(Modifier.width(72.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                            }
                            if (idx < orderedPaths.lastIndex) ldHairline(startDp = 44)
                        }
                    }
                    SectionFooter("勾选同时作用于数据页顶栏胶囊和比赛列表；至少保留 1 个联赛。")
                }
            }

            item(key = "ld_group_default", contentType = "group") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    GroupCaption("数据页默认联赛")
                    Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .liquidRowPress(RoundedCornerShape(0.dp), role = Role.Button) { defaultPickerOpen = true }
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicText("启动数据页时选中", style = ldStyle(colors.text1, 17, 22), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.width(8.dp))
                            BasicText(leagueLabelOf(currentDefault), style = ldStyle(colors.text2, 17, 22), maxLines = 1, softWrap = false)
                            Spacer(Modifier.width(6.dp))
                            AppIcon(pathData = AppIcons.Chevron, tint = colors.text3, size = 16.dp, strokeWidth = 2f)
                        }
                    }
                    SectionFooter("切底栏再回数据页保持当前浏览联赛；冷启动进入数据页选中此项。")
                }
            }

            item(key = "ld_group_other", contentType = "group") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    GroupCaption("比赛页其它赛事显示")
                    Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp)) {
                        LDSwitchRow("CBA 比赛", settings.showCbaMatches) { settingsStore.setShowCbaMatches(it) }
                        ldHairline()
                        LDSwitchRow("其它赛事", settings.showOtherLeagueMatches) { settingsStore.setShowOtherLeagueMatches(it) }
                    }
                    SectionFooter("其它赛事指电竞、中超等未单独列出的联赛；两项只作用于比赛列表。")
                }
            }
        }
    }

    if (defaultPickerOpen) {
        Dialog(
            onDismissRequest = { defaultPickerOpen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x3B000000))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { defaultPickerOpen = false },
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                        .clip(RoundedCornerShape(34.dp))
                        .background(colors.bgBase)
                        .border(0.5.dp, colors.edgeRing, RoundedCornerShape(34.dp))
                        .padding(top = 12.dp, bottom = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(5.dp)
                            .clip(Capsule())
                            .background(colors.text3.copy(alpha = 0.4f)),
                    )
                    BasicText(
                        text = "默认启动联赛",
                        style = ldStyle(colors.text1, 17, 22, FontWeight.SemiBold),
                        modifier = Modifier.padding(top = 14.dp),
                        maxLines = 1,
                    )
                    BasicText(
                        text = "仅列出当前已勾选的联赛",
                        style = ldStyle(colors.text3, 12, 16),
                        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
                        maxLines = 1,
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .glassCard(26.dp),
                    ) {
                        visiblePaths.forEachIndexed { idx, p ->
                            val selected = p == currentDefault
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .liquidRowPress(RoundedCornerShape(0.dp), role = Role.RadioButton) {
                                        settingsStore.setLeagueDefaultPath(p)
                                        defaultPickerOpen = false
                                    }
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BasicText(leagueLabelOf(p), style = ldStyle(colors.text1, 17, 22), modifier = Modifier.weight(1f), maxLines = 1)
                                if (selected) {
                                    AppIcon(pathData = AppIcons.Check, tint = colors.accentText, size = 18.dp, strokeWidth = 2.4f)
                                }
                            }
                            if (idx < visiblePaths.lastIndex) ldHairline()
                        }
                    }
                    Box(
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(48.dp)
                            .solidGlassButton(Capsule())
                            .liquidButtonPress(onClick = { defaultPickerOpen = false }),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText("取消", style = ldStyle(colors.text1, 16, 20, FontWeight.Medium), maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}
