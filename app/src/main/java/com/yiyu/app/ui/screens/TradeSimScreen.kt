package com.yiyu.app.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kyant.shapes.Capsule
import com.yiyu.app.data.AppRepository
import com.yiyu.app.data.PlayerTeamExtraLogic
import com.yiyu.app.data.RuleItem
import com.yiyu.app.data.SwPick
import com.yiyu.app.data.SwTeamAsset
import com.yiyu.app.data.TradeEvalResult
import com.yiyu.app.data.TradeRuleEngine
import com.yiyu.app.data.TradeSimLogic
import com.yiyu.app.poster.TradeSimPosterData
import com.yiyu.app.poster.TradeSimPosterPlayer
import com.yiyu.app.poster.renderTradeSimPoster
import com.yiyu.app.ui.components.AppIcon
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.LiquidDialogButton
import com.yiyu.app.ui.components.LiquidDialogOverlayColor
import com.yiyu.app.ui.components.LiquidDialogPanel
import com.yiyu.app.ui.components.LiquidToastBus
import com.yiyu.app.ui.components.MatchTeamBadge
import com.yiyu.app.ui.components.PosterPreviewDialog
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.components.liquidButtonPress
import com.yiyu.app.ui.components.liquidRowPress
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.TopBarIconButton
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.liquidglass.solidGlassButton
import com.yiyu.app.ui.state.SimpleVmFactory
import com.yiyu.app.ui.state.TradeSimPlayer
import com.yiyu.app.ui.state.TradeSimTeam
import com.yiyu.app.ui.state.TradeSimViewModel

private fun tsText(color: Color, size: Int, lh: Int, weight: FontWeight = FontWeight.Normal): TextStyle =
    TextStyle(
        color = color, fontSize = size.sp, lineHeight = lh.sp,
        fontWeight = weight, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle,
    )

private fun tsMoney(v: Long): String = "$" + PlayerTeamExtraLogic.formatM(v) + "M"

@Composable
fun TradeSimScreen(repo: AppRepository, onBack: () -> Unit) {
    val vm: TradeSimViewModel = viewModel(key = "trade_sim_main", factory = SimpleVmFactory { TradeSimViewModel(repo) })
    val colors = LiquidTheme.colors
    val context = LocalContext.current
    val settings by repo.settingsStore.settings.collectAsStateWithLifecycle()

    var pickerLeft by remember { mutableStateOf<Boolean?>(null) }
    var posterData by remember { mutableStateOf<TradeSimPosterData?>(null) }
    var posterBmp by remember { mutableStateOf<Bitmap?>(null) }
    var posterLoading by remember { mutableStateOf(false) }
    var posterErr by remember { mutableStateOf(false) }
    var posterTick by remember { mutableIntStateOf(0) }
    var calibrateLeft by remember { mutableStateOf<Boolean?>(null) }
    var customPickSide by remember { mutableStateOf<Boolean?>(null) }
    var showHoursDialog by remember { mutableStateOf(false) }

    val eval = remember(
        vm.leftAsset, vm.rightAsset, vm.leftEntries, vm.rightEntries,
        vm.leftSel, vm.rightSel, vm.leftPickSel, vm.rightPickSel,
        vm.leftPickSel, vm.prePayrollOverrideA, vm.prePayrollOverrideB, vm.leftPicks, vm.rightPicks,
    ) {
        val la = vm.leftAsset
        val ra = vm.rightAsset
        if (la == null || ra == null) null else {
            TradeRuleEngine.evaluateTrade(
                left = la, right = ra, leftPlayers = la.players, leftSel = vm.leftSel,
                rightPlayers = ra.players, rightSel = vm.rightSel,
                leftPicksOut = vm.leftPicks.filter { it.key in vm.leftPickSel },
                rightPicksOut = vm.rightPicks.filter { it.key in vm.rightPickSel },
                prePayrollOverrideA = vm.prePayrollOverrideA, prePayrollOverrideB = vm.prePayrollOverrideB, nowMs = System.currentTimeMillis(),
            )
        }
    }

    LaunchedEffect(posterData, posterTick) {
        val d = posterData ?: return@LaunchedEffect
        posterLoading = true
        posterErr = false
        try {
            posterBmp = renderTradeSimPoster(context, d, dark = colors.isDark)
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (_: Exception) {
            posterErr = true
        }
        posterLoading = false
    }

    SubPageScaffold(
        title = "交易模拟",
        onBack = onBack,
        rightAction = { bd ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                TopBarIconButton(
                    iconPath = AppIcons.Share,
                    contentDescription = "分享模拟方案",
                    onClick = {
                        if (vm.leftId.isBlank() || vm.rightId.isBlank()) {
                            LiquidToastBus.show("请先选择左右两支球队")
                        } else if (vm.leftSel.isEmpty() && vm.rightSel.isEmpty() && vm.leftPickSel.isEmpty() && vm.rightPickSel.isEmpty()) {
                            LiquidToastBus.show("请先勾选要模拟的筹码")
                        } else {
                            posterBmp = null
                            posterTick++
                            posterData = buildSimPosterData(vm, eval)
                        }
                    },
                    backdrop = bd,
                )
                TopBarIconButton(
                    iconPath = AppIcons.Refresh,
                    contentDescription = "刷新资产台账",
                    onClick = { vm.refreshAssets() },
                    backdrop = bd,
                )
            }
        },
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "ts_rule_overview", contentType = "rule") { RuleOverviewCard(eval = eval, emptyBadge = if (vm.leftId.isBlank() || vm.rightId.isBlank()) "请选择左右两支球队" else "台账加载中…") }
            item(key = "ts_team_cap_card", contentType = "cap") {
                TeamCapCard(
                    leftName = vm.leftName, leftLogo = vm.leftLogo, leftAsset = vm.leftAsset,
                    leftHasTeam = vm.leftId.isNotBlank(),
                    rightName = vm.rightName, rightLogo = vm.rightLogo, rightAsset = vm.rightAsset,
                    rightHasTeam = vm.rightId.isNotBlank(),
                    postA = eval?.postA, postB = eval?.postB,
                    onPickTeam = { side -> pickerLeft = side },
                    onCalibrate = { side -> calibrateLeft = side },
                )
            }
            item(key = "ts_player_picks", contentType = "players") {
                PlayerSelectCard(vm = vm, onPickTeam = { side -> pickerLeft = side })
            }
            item(key = "ts_draft_picks_card", contentType = "picks") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SidePicksCard(
                        senderName = vm.leftName, receiverName = if (vm.rightId.isBlank()) "对方球队" else vm.rightName,
                        picks = vm.leftPicks, selected = vm.leftPickSel,
                        onToggle = { k -> vm.togglePick(true, k) },
                        onAddCustom = { if (vm.leftId.isBlank()) LiquidToastBus.show("请先选择左侧球队") else customPickSide = true },
                    )
                    SidePicksCard(
                        senderName = vm.rightName, receiverName = if (vm.leftId.isBlank()) "对方球队" else vm.leftName,
                        picks = vm.rightPicks, selected = vm.rightPickSel,
                        onToggle = { k -> vm.togglePick(false, k) },
                        onAddCustom = { if (vm.rightId.isBlank()) LiquidToastBus.show("请先选择右侧球队") else customPickSide = false },
                    )
                }
            }
            item(key = "ts_refresh_setting_row", contentType = "refresh") {
                RefreshSettingRow(hours = settings.tradeAssetRefreshHours, onClick = { showHoursDialog = true })
            }
            item(key = "ts_unmodeled_card", contentType = "unmodeled") { UnmodeledRulesCard() }
        }
    }

    DialogBodies(repo = repo, vm = vm, pickerLeft = pickerLeft, onPicker = { pickerLeft = it },
        calibrateLeft = calibrateLeft, onCalibrate = { calibrateLeft = it },
        customPickSide = customPickSide, onCustom = { customPickSide = it },
        showHours = showHoursDialog, onHours = { showHoursDialog = it })

    if (posterData != null) {
        PosterPreviewDialog(
            title = "交易模拟海报",
            bitmap = posterBmp,
            loading = posterLoading,
            error = posterErr,
            fileNameHint = "交易模拟_${vm.leftName}_${vm.rightName}",
            onRetry = { posterBmp = null; posterTick++ },
            onDismiss = { posterData = null; posterBmp = null },
        )
    }
}

@Composable
private fun DialogBodies(
    repo: AppRepository,
    vm: TradeSimViewModel,
    pickerLeft: Boolean?,
    onPicker: (Boolean?) -> Unit,
    calibrateLeft: Boolean?,
    onCalibrate: (Boolean?) -> Unit,
    customPickSide: Boolean?,
    onCustom: (Boolean?) -> Unit,
    showHours: Boolean,
    onHours: (Boolean) -> Unit,
) {
    val sidePick = pickerLeft
    if (sidePick != null) {
        SimDialogShell(title = "选择球队", onDismiss = { onPicker(null) }) {
            LazyColumn(modifier = Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                items(items = vm.teams, key = { it.espnTeamId }) { t ->
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
                            .liquidRowPress(shape = RoundedCornerShape(0.dp), role = Role.Button) { vm.selectTeam(sidePick, t); onPicker(null) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MatchTeamBadge(logoUrl = t.logoUrl, teamName = t.nameCn, size = 28.dp)
                        Spacer(Modifier.width(10.dp))
                        BasicText(t.nameCn, style = tsText(LiquidTheme.colors.text1, 14, 20, FontWeight.Medium), modifier = Modifier.weight(1f))
                        if ((if (sidePick) vm.leftId else vm.rightId) == t.espnTeamId) {
                            AppIcon(pathData = AppIcons.Check, tint = LiquidTheme.colors.accentText, size = 16.dp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            LiquidDialogButton(text = "取消", primary = false, onClick = { onPicker(null) }, modifier = Modifier.fillMaxWidth())
        }
    }
    OtherDialogs(repo, vm, calibrateLeft, onCalibrate, customPickSide, onCustom, showHours, onHours)
}

@Composable
private fun SimDialogShell(title: String, onDismiss: () -> Unit, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val colors = LiquidTheme.colors
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(
            modifier = Modifier.fillMaxSize().background(LiquidDialogOverlayColor(colors.isDark))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        ) {
            LiquidDialogPanel(
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 24.dp).widthIn(max = 340.dp).fillMaxWidth()
                    .heightIn(max = 680.dp)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    BasicText(title, style = tsText(colors.text1, 17, 22, FontWeight.SemiBold))
                    Spacer(Modifier.height(10.dp))
                    content()
                }
            }
        }
    }
}

@Composable
private fun OtherDialogs(
    repo: AppRepository,
    vm: TradeSimViewModel,
    calSide: Boolean?,
    onCal: (Boolean?) -> Unit,
    customSide: Boolean?,
    onCustom: (Boolean?) -> Unit,
    showHours: Boolean,
    onHours: (Boolean) -> Unit,
) {
    if (calSide != null) {
        SimCalibrateDialog(vm, calSide, onCal)
    }
    if (customSide != null) {
        SimCustomPickDialog(vm, customSide, onCustom)
    }
    if (showHours) {
        SimHoursDialog(repo, vm, onHours)
    }
}

@Composable
private fun SimCalibrateDialog(vm: TradeSimViewModel, left: Boolean, onDismiss: (Boolean?) -> Unit) {
    val colors = LiquidTheme.colors
    val asset = if (left) vm.leftAsset else vm.rightAsset
    val autoVal = asset?.basePayroll ?: 0L
    val initVal = if (left) vm.prePayrollOverrideA else vm.prePayrollOverrideB
    var text by remember { mutableStateOf(PlayerTeamExtraLogic.formatM(initVal ?: autoVal)) }
    SimDialogShell(title = "校准总薪资基数", onDismiss = { onDismiss(null) }) {
        BasicText("当前自动汇总基数 ${tsMoney(autoVal)}，输入单位为百万美元（如 198.72）。", style = tsText(colors.text2, 12, 17))
        Spacer(Modifier.height(10.dp))
        Box(modifier = Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(14.dp)).background(colors.innerFill).padding(horizontal = 12.dp), contentAlignment = Alignment.CenterStart) {
            BasicTextField(
                value = text,
                onValueChange = { v -> text = v.filter { it.isDigit() || it == '.' }.take(10) },
                singleLine = true,
                textStyle = tsText(colors.text1, 15, 20, FontWeight.SemiBold),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LiquidDialogButton(text = "恢复自动", primary = false, onClick = { vm.setPrePayrollOverride(left, null); onDismiss(null) }, modifier = Modifier.weight(1f))
            LiquidDialogButton(text = "保存", primary = true, onClick = {
                val mVal = text.toDoubleOrNull()
                val lVal = if (mVal != null && mVal > 0.0) (mVal * 1_000_000.0).toLong() else null
                vm.setPrePayrollOverride(left, lVal)
                onDismiss(null)
            }, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun SimCustomPickDialog(vm: TradeSimViewModel, left: Boolean, onDismiss: (Boolean?) -> Unit) {
    val colors = LiquidTheme.colors
    var year by remember { mutableIntStateOf(vm.curYear) }
    var round by remember { mutableIntStateOf(1) }
    var isSwap by remember { mutableStateOf(false) }
    val defaultOrigin = if (left) vm.leftId else vm.rightId
    var originId by remember { mutableStateOf(defaultOrigin) }
    var prot by remember { mutableStateOf("无保护") }
    var originOpen by remember { mutableStateOf(false) }
    val originLabel = vm.teams.firstOrNull { it.espnTeamId == originId }?.nameCn ?: originId

    SimDialogShell(title = "自定义补充选秀权", onDismiss = { onDismiss(null) }) {
        BasicText("选秀年份", style = tsText(colors.text2, 12, 16))
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            (vm.curYear..(vm.curYear + 6)).forEach { y ->
                val active = y == year
                Box(
                    modifier = Modifier.weight(1f).heightIn(min = 40.dp).clip(Capsule())
                        .then(if (active) Modifier.solidGlassButton(Capsule()) else Modifier.background(colors.innerFill))
                        .clickable(role = Role.Button, onClick = { year = y }),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(y.toString(), style = tsText(if (active) colors.accentText else colors.text2, 11, 14, FontWeight.Medium), maxLines = 1, softWrap = false)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        OptRow(title = "轮次", options = listOf(false to "首轮", true to "次轮"), selectedVal = round != 1) { isSecond -> round = if (isSecond) 2 else 1 }
        Spacer(Modifier.height(8.dp))
        OptRow(title = "类型", options = listOf(false to "选秀权", true to "互换权"), selectedVal = isSwap) { v -> isSwap = v }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(12.dp)).background(colors.innerFill)
                .clickable(role = Role.Button, onClick = { originOpen = !originOpen }).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText("签源球队：$originLabel", style = tsText(colors.text1, 13, 18, FontWeight.Medium), modifier = Modifier.weight(1f))
            BasicText(if (originOpen) "收起" else "选择", style = tsText(colors.accentText, 12, 16))
        }
        if (originOpen) {
            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 160.dp)) {
                items(items = vm.teams, key = { it.espnTeamId }) { t ->
                    Box(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 38.dp).liquidRowPress(RoundedCornerShape(8.dp), role = Role.Button) { originId = t.espnTeamId; originOpen = false },
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        BasicText(t.nameCn + if (t.espnTeamId == (if (left) vm.leftId else vm.rightId)) "（本队）" else "", style = tsText(colors.text1, 13, 18))
                    }
                }
            }
        }
        if (!isSwap) {
            Spacer(Modifier.height(10.dp))
            BasicText("保护条件", style = tsText(colors.text2, 12, 16))
            Spacer(Modifier.height(6.dp))
            listOf(listOf("无保护", "前4保护", "前8保护"), listOf("前10保护", "前14保护", "乐透保护")).forEach { rowLabels ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    rowLabels.forEach { label ->
                        val sel = prot == label
                        Box(
                            modifier = Modifier.weight(1f).height(34.dp).clip(Capsule())
                                .then(if (sel) Modifier.solidGlassButton(Capsule()) else Modifier.background(colors.innerFill))
                                .clickable(role = Role.Button, onClick = { prot = label }),
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText(label, style = tsText(if (sel) colors.accentText else colors.text1, 11, 15, FontWeight.Medium), maxLines = 1)
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LiquidDialogButton(text = "取消", primary = false, onClick = { onDismiss(null) }, modifier = Modifier.weight(1f))
            LiquidDialogButton(text = "添加", primary = true, onClick = {
                vm.addCustomPick(left, year, round, isSwap, originId, if (isSwap) "无保护" else prot)
                onDismiss(null)
            }, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun OptRow(title: String, options: List<Pair<Boolean, String>>, selectedVal: Boolean, onPick: (Boolean) -> Unit) {
    val colors = LiquidTheme.colors
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        BasicText(title, style = tsText(colors.text2, 12, 16), modifier = Modifier.width(48.dp))
        options.forEach { (v, label) ->
            val sel = v == selectedVal
            Box(
                modifier = Modifier.weight(1f).height(34.dp).clip(Capsule())
                    .then(if (sel) Modifier.solidGlassButton(Capsule()) else Modifier.background(colors.innerFill))
                    .clickable(role = Role.Button, onClick = { onPick(v) }),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(label, style = tsText(if (sel) colors.accentText else colors.text1, 12, 16))
            }
        }
    }
}

@Composable
private fun SimHoursDialog(repo: AppRepository, vm: TradeSimViewModel, onDismiss: (Boolean) -> Unit) {
    val colors = LiquidTheme.colors
    val settings by repo.settingsStore.settings.collectAsStateWithLifecycle()
    val cur = settings.tradeAssetRefreshHours
    val opts = listOf(
        Triple(0, "每次进入", "先显缓存再拉新替换"),
        Triple(6, "每 6 小时", "交易截止日密集期推荐"),
        Triple(12, "每 12 小时（默认）", "兼顾新鲜度与省流省电"),
        Triple(24, "每 24 小时", "每天最多自动拉取一次"),
    )
    SimDialogShell(title = "薪资与选秀资产更新频率", onDismiss = { onDismiss(false) }) {
        BasicText("指本地缓存有效间隔，只在打开交易模拟或换队时检查，不会在后台定时唤醒联网。", style = tsText(colors.text2, 12, 18))
        Spacer(Modifier.height(8.dp))
        opts.forEach { opt ->
            val h = opt.first
            val title = opt.second
            val sub = opt.third
            val sel = cur == h
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(14.dp))
                    .selectable(selected = sel, role = Role.RadioButton, onClick = {
                        repo.settingsStore.setTradeAssetRefreshHours(h)
                        vm.refreshAssets()
                        onDismiss(false)
                    })
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.width(24.dp), contentAlignment = Alignment.Center) {
                    if (sel) AppIcon(pathData = AppIcons.Check, tint = colors.accentText, size = 18.dp, strokeWidth = 2.2f)
                }
                Column(modifier = Modifier.weight(1f)) {
                    BasicText(title, style = tsText(if (sel) colors.accentText else colors.text1, 14, 20, FontWeight.Medium))
                    BasicText(sub, style = tsText(colors.text3, 11, 16))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        LiquidDialogButton(text = "关闭", primary = false, onClick = { onDismiss(false) }, modifier = Modifier.fillMaxWidth())
    }
}

private fun pickPosterItem(p: SwPick, senderName: String): TradeSimPosterPlayer {
    val roundTxt = if (p.round == 1) "首轮" else "次轮"
    return TradeSimPosterPlayer(
        name = "${p.year} $roundTxt",
        salaryText = "$senderName · ${p.conditionTag}",
        headshotUrl = null,
        kind = "pick",
        badge = if (p.conditionTag == "含互换") "互换" else roundTxt,
    )
}

private fun buildSimPosterData(vm: TradeSimViewModel, eval: TradeEvalResult?): TradeSimPosterData {
    val leftGetsList = vm.rightEntries.filter { it.id in vm.rightSel }
    val rightGetsList = vm.leftEntries.filter { it.id in vm.leftSel }
    val leftPicksPoster = vm.rightPicks.filter { it.key in vm.rightPickSel }.map { p -> pickPosterItem(p, vm.rightName) }
    val rightPicksPoster = vm.leftPicks.filter { it.key in vm.leftPickSel }.map { p -> pickPosterItem(p, vm.leftName) }
    val sentA = vm.leftEntries.filter { it.id in vm.leftSel }.sumOf { it.salary ?: 0L }
    val sentB = vm.rightEntries.filter { it.id in vm.rightSel }.sumOf { it.salary ?: 0L }
    val netA = eval?.netA ?: (sentB - sentA)
    val netB = eval?.netB ?: (sentA - sentB)
    val bad = eval?.badCount ?: 0
    val warn = eval?.warnCount ?: 0
    val verdict = when {
        eval == null -> "规则校验中"
        bad > 0 -> "未通过 · ${bad} 项受阻"
        warn > 0 -> "通过 · ${warn} 项提示"
        else -> "规则校验通过"
    }
    return TradeSimPosterData(
        leftTeamName = vm.leftName,
        leftLogoUrl = vm.leftLogo,
        rightTeamName = vm.rightName,
        rightLogoUrl = vm.rightLogo,
        leftGets = leftGetsList.map { TradeSimPosterPlayer(name = it.name, salaryText = tsMoney(it.salary ?: 0L)) } + leftPicksPoster,
        rightGets = rightGetsList.map { TradeSimPosterPlayer(name = it.name, salaryText = tsMoney(it.salary ?: 0L)) } + rightPicksPoster,
        leftSentText = "送出 ${tsMoney(sentA)}",
        leftGetText = "得到 ${tsMoney(sentB)}",
        leftNetText = TradeSimLogic.signedMoneyM(netA),
        leftNetPositive = netA > 0L,
        rightSentText = "送出 ${tsMoney(sentB)}",
        rightGetText = "得到 ${tsMoney(sentA)}",
        rightNetText = TradeSimLogic.signedMoneyM(netB),
        rightNetPositive = netB > 0L,
        taxLineText = "帽线 " + tsMoney(vm.leftAsset?.capLine ?: TradeRuleEngine.SALARY_CAP) + " · 税线 " + tsMoney(vm.leftAsset?.taxLine ?: TradeRuleEngine.TAX_LINE),
        noteText = "球迷娱乐模拟 · 非官方交易 · 基于公开薪资快照估算",
        verdictText = verdict,
        verdictPassed = bad == 0,
        verdictWarn = bad == 0 && warn > 0,
        failReasons = eval?.failReasonsForPoster.orEmpty(),
    )
}

@Composable
private fun RuleOverviewCard(eval: TradeEvalResult?, emptyBadge: String) {
    val colors = LiquidTheme.colors
    var showAllRules by rememberSaveable { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(14.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            BasicText("交易规则校验", style = tsText(colors.text1, 16, 21, FontWeight.SemiBold))
            val badgeBg: Color
            val badgeFg: Color
            val badgeText: String
            when {
                eval == null -> {
                    badgeBg = colors.innerFill; badgeFg = colors.text2; badgeText = emptyBadge
                }
                eval.badCount > 0 -> {
                    badgeBg = colors.accentSoft; badgeFg = colors.accentText; badgeText = "未通过 · ${eval.badCount} 项受阻"
                }
                eval.warnCount > 0 -> {
                    badgeBg = colors.gold.copy(alpha = 0.16f); badgeFg = colors.gold; badgeText = "${eval.warnCount} 项提示"
                }
                else -> {
                    badgeBg = Color(0xFF2E9E5B).copy(alpha = 0.14f); badgeFg = Color(0xFF2E9E5B); badgeText = "规则校验通过"
                }
            }
            Box(modifier = Modifier.clip(Capsule()).background(badgeBg).padding(horizontal = 10.dp, vertical = 4.dp)) {
                BasicText(badgeText, style = tsText(badgeFg, 12, 16, FontWeight.SemiBold))
            }
        }
        Spacer(Modifier.height(8.dp))
        if (eval == null) {
            Box(modifier = Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(12.dp)).background(colors.innerFill))
        } else {
            val ordered = eval.items.sortedByDescending { it.level }
            val showList = if (showAllRules) ordered else ordered.take(3)
            showList.forEachIndexed { idx, item ->
                if (idx > 0) Box(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).height(0.5.dp).background(colors.hairline))
                RuleRow(item = item)
            }
            Box(
                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(role = Role.Button, onClick = { showAllRules = !showAllRules }),
                contentAlignment = Alignment.Center,
            ) {
                Box(modifier = Modifier.height(32.dp).solidGlassButton(Capsule()).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                    BasicText(if (showAllRules) "收起规则明细" else "展开全部 8 项规则明细", style = tsText(colors.accentText, 12, 16, FontWeight.Medium))
                }
            }
        }
    }
}

@Composable
private fun RuleRow(item: RuleItem) {
    val colors = LiquidTheme.colors
    val dotBg = when (item.level) {
        2 -> colors.accentFill
        1 -> colors.gold
        else -> Color(0xFF2E9E5B)
    }
    val mark = if (item.level == 2) "×" else if (item.level == 1) "!" else "✓"
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Box(modifier = Modifier.size(20.dp).clip(CircleShape).background(dotBg), contentAlignment = Alignment.Center) {
            BasicText(mark, style = tsText(Color.White, 11, 13, FontWeight.Bold))
        }
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            BasicText(item.title, style = tsText(if (item.level == 2) colors.accentText else colors.text1, 13, 18, FontWeight.SemiBold))
            Spacer(Modifier.height(2.dp))
            BasicText(item.detail, style = tsText(colors.text2, 11, 16))
        }
    }
}

@Composable
private fun TeamCapCard(
    leftName: String,
    leftLogo: String?,
    leftAsset: SwTeamAsset?,
    rightName: String,
    rightLogo: String?,
    rightAsset: SwTeamAsset?,
    postA: Long?,
    postB: Long?,
    leftHasTeam: Boolean,
    rightHasTeam: Boolean,
    onPickTeam: (Boolean) -> Unit,
    onCalibrate: (Boolean) -> Unit,
) {
    val colors = LiquidTheme.colors
    Column(modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(14.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            CapTeamCol(
                hasTeam = leftHasTeam, name = if (leftHasTeam) leftName else "选择球队", logo = leftLogo, asset = leftAsset, postPay = postA,
                modifier = Modifier.weight(1f),
                onPick = { onPickTeam(true) }, onCal = { onCalibrate(true) },
            )
            Spacer(Modifier.width(12.dp))
            CapTeamCol(
                hasTeam = rightHasTeam, name = if (rightHasTeam) rightName else "选择球队", logo = rightLogo, asset = rightAsset, postPay = postB,
                modifier = Modifier.weight(1f),
                onPick = { onPickTeam(false) }, onCal = { onCalibrate(false) },
            )
        }
        Spacer(Modifier.height(8.dp))
        BasicText("点球队位选择或更换球队；点基数胶囊可校准薪资基数。", style = tsText(colors.text3, 10, 15))
    }
}

@Composable
private fun CapTeamCol(hasTeam: Boolean, modifier: Modifier, name: String, logo: String?, asset: SwTeamAsset?, postPay: Long?, onPick: () -> Unit, onCal: () -> Unit) {
    val colors = LiquidTheme.colors
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().liquidRowPress(RoundedCornerShape(10.dp), role = Role.Button, onClick = onPick),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (hasTeam) {
                MatchTeamBadge(logoUrl = logo, teamName = name, size = 28.dp)
            } else {
                Box(modifier = Modifier.size(28.dp).clip(CircleShape).background(colors.innerFill), contentAlignment = Alignment.Center) {
                    BasicText("+", style = tsText(colors.text2, 16, 20, FontWeight.SemiBold))
                }
            }
            Spacer(Modifier.width(6.dp))
            BasicText(if (hasTeam) name else "选择球队", style = tsText(if (hasTeam) colors.text1 else colors.accentText, 14, 20, FontWeight.SemiBold), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(6.dp))
        val overHard = asset != null && postPay != null && asset.hardCapLevel > 0 && postPay > hardLimitOf(asset)
        BasicText(if (!hasTeam) "选队后加载台账" else if (postPay != null) "交易后约 ${tsMoney(postPay)}" else "交易后计算中…", style = tsText(if (!hasTeam) colors.text3 else if (overHard) colors.accentText else colors.text1, 14, 20, FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(6.dp))
        val hcLv = asset?.hardCapLevel ?: 0
        val hcText = if (hcLv == 1) "硬帽:一土" else if (hcLv == 2) "硬帽:二土" else "硬帽:无"
        Box(modifier = Modifier.clip(Capsule()).background(if (hcLv > 0) colors.accentSoft else colors.innerFill).padding(horizontal = 8.dp, vertical = 4.dp)) {
            BasicText(hcText, style = tsText(if (hcLv > 0) colors.accentText else colors.text2, 11, 15))
        }
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier.heightIn(min = 30.dp).clip(Capsule()).background(colors.innerFill)
                .clickable(role = Role.Button, onClick = { if (hasTeam) onCal() else onPick() }).padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            BasicText(if (asset != null) "基数 " + tsMoney(asset.basePayroll) else "基数 —", style = tsText(colors.text2, 11, 15))
        }
    }
}

private fun hardLimitOf(a: SwTeamAsset): Long = if (a.hardCapLevel == 1) a.firstApron else a.secondApron

@Composable
private fun PlayerSelectCard(vm: TradeSimViewModel, onPickTeam: (Boolean) -> Unit) {
    val colors = LiquidTheme.colors
    Column(modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(14.dp)) {
        BasicText("选择送出球员", style = tsText(colors.text1, 15, 20, FontWeight.SemiBold))
        BasicText("标准合同名单（双向合同未混入）· 点行勾选送出", style = tsText(colors.text3, 11, 16))
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            SimPlayerCol(
                modifier = Modifier.weight(1f), teamName = if (vm.leftId.isBlank()) "左侧筹码" else vm.leftName, targetName = if (vm.rightId.isBlank()) "对方" else vm.rightName,
                players = vm.leftEntries, selected = vm.leftSel, loading = vm.leftLoading, hasTeam = vm.leftId.isNotBlank(),
                onPickTeam = { onPickTeam(true) }, onToggle = { id -> vm.togglePlayer(true, id) },
            )
            SimPlayerCol(
                modifier = Modifier.weight(1f), teamName = if (vm.rightId.isBlank()) "右侧筹码" else vm.rightName, targetName = if (vm.leftId.isBlank()) "对方" else vm.leftName,
                players = vm.rightEntries, selected = vm.rightSel, loading = vm.rightLoading, hasTeam = vm.rightId.isNotBlank(),
                onPickTeam = { onPickTeam(false) }, onToggle = { id -> vm.togglePlayer(false, id) },
            )
        }
    }
}

@Composable
private fun SimPlayerCol(modifier: Modifier, teamName: String, targetName: String, players: List<TradeSimPlayer>, selected: Set<String>, loading: Boolean, hasTeam: Boolean, onPickTeam: () -> Unit, onToggle: (String) -> Unit) {
    val colors = LiquidTheme.colors
    val headTitle = if (hasTeam) "${teamName.take(4)} 送出" else teamName
    Column(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BasicText(if (teamName.isNotBlank() && hasTeam) "${teamName.take(4)} 送出" else headTitle, style = tsText(colors.text1, 12, 16, FontWeight.SemiBold), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicText(if (targetName.isNotBlank()) "归${targetName.take(4)}" else "归对方", style = tsText(colors.text3, 10, 14))
        }
        BasicText("已选 ${selected.size} 人", style = tsText(colors.text3, 11, 15))
        Spacer(Modifier.height(4.dp))
        if (players.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().height(100.dp).clip(RoundedCornerShape(12.dp)).background(colors.innerFill)
                    .then(if (!hasTeam) Modifier.clickable(role = Role.Button, onClick = onPickTeam) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(if (!hasTeam) "点击选择球队" else if (loading) "台账加载中…" else "暂无名单", style = tsText(if (!hasTeam) colors.accentText else colors.text3, 12, 16))
            }
        } else {
            players.forEach { p ->
                val sel = p.id in selected
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).liquidRowPress(RoundedCornerShape(10.dp), role = Role.Button) { onToggle(p.id) }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SimCheckCircle(sel)
                    Spacer(Modifier.width(6.dp))
                    Box(modifier = Modifier.size(28.dp).clip(CircleShape).background(colors.innerFill), contentAlignment = Alignment.Center) {
                        BasicText(p.name.take(1), style = tsText(colors.text2, 11, 14, FontWeight.SemiBold))
                    }
                    Spacer(Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        BasicText(p.name, style = tsText(colors.text1, 13, 18, FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        BasicText(if (p.salary != null) tsMoney(p.salary) else "待定", style = tsText(colors.text2, 11, 16))
                    }
                }
            }
        }
    }
}

@Composable
private fun SimCheckCircle(sel: Boolean) {
    val colors = LiquidTheme.colors
    Box(
        modifier = Modifier.size(20.dp).clip(CircleShape).background(if (sel) colors.accentFill else Color.Transparent)
            .border(if (sel) 0.dp else 1.5.dp, if (sel) colors.accentFill else colors.text3, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (sel) AppIcon(pathData = AppIcons.Check, tint = Color.White, size = 12.dp, strokeWidth = 2.2f)
    }
}

@Composable
private fun SidePicksCard(senderName: String, receiverName: String, picks: List<SwPick>, selected: Set<String>, onToggle: (String) -> Unit, onAddCustom: () -> Unit) {
    val colors = LiquidTheme.colors
    Column(modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(14.dp)) {
        BasicText(if (senderName.isBlank()) "选秀权筹码" else "$senderName 送出的选秀权", style = tsText(colors.text1, 15, 20, FontWeight.SemiBold))
        BasicText(if (senderName.isBlank()) "选择球队后显示可交易选秀权" else "归$receiverName 得到 · 已剔除欠出签 · 已选 ${selected.size} 枚", style = tsText(colors.text3, 11, 16))
        Spacer(Modifier.height(6.dp))
        if (picks.isEmpty()) {
            BasicText("台账未加载或暂无可交易选秀权，可手动补充", style = tsText(colors.text3, 12, 16), modifier = Modifier.padding(vertical = 10.dp))
        } else {
            picks.forEachIndexed { idx, pk ->
                if (idx > 0) Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).liquidRowPress(RoundedCornerShape(10.dp), role = Role.Button) { onToggle(pk.key) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SimCheckCircle(pk.key in selected)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        BasicText("${pk.year} " + (if (pk.round == 1) "首轮" else "次轮"), style = tsText(colors.text1, 13, 18, FontWeight.Medium))
                        val srcTag = if (pk.isOwnOrigin) "本队" else "原${pk.originShortCn}"
                        BasicText("$srcTag · ${pk.conditionTag}".take(20), style = tsText(colors.text2, 11, 16), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (pk.hasSwap) {
                        Spacer(Modifier.width(6.dp))
                        BasicText("互换", style = tsText(colors.accentText, 11, 15))
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(modifier = Modifier.heightIn(min = 44.dp).fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
            Box(modifier = Modifier.height(32.dp).solidGlassButton(Capsule()).clickable(role = Role.Button, onClick = onAddCustom).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                BasicText("+ 自定义补充选秀权", style = tsText(colors.accentText, 12, 16, FontWeight.Medium))
            }
        }
    }
}

@Composable
private fun RefreshSettingRow(hours: Int, onClick: () -> Unit) {
    val colors = LiquidTheme.colors
    val label = when (hours) {
        0 -> "每次进入"
        6 -> "每 6 小时"
        24 -> "每 24 小时"
        else -> "每 12 小时"
    }
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).glassCard(20.dp)
            .liquidRowPress(RoundedCornerShape(20.dp), role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            BasicText("薪资与选秀资产更新", style = tsText(colors.text1, 15, 20, FontWeight.Medium))
            Spacer(Modifier.height(2.dp))
            BasicText("仅前台按需同步，不在后台定时唤醒", style = tsText(colors.text3, 12, 16))
        }
        Spacer(Modifier.width(8.dp))
        BasicText(label, style = tsText(colors.text2, 14, 20))
        Spacer(Modifier.width(6.dp))
        AppIcon(pathData = AppIcons.Chevron, tint = colors.text3, size = 15.dp, strokeWidth = 2f)
    }
}

@Composable
private fun UnmodeledRulesCard() {
    val colors = LiquidTheme.colors
    var showSpec by rememberSaveable { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(role = Role.Button, onClick = { showSpec = !showSpec }),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            BasicText("校验口径与未建模项说明", style = tsText(colors.text1, 15, 20, FontWeight.SemiBold), modifier = Modifier.weight(1f))
            BasicText(if (showSpec) "收起" else "展开说明", style = tsText(colors.accentText, 13, 18, FontWeight.Medium))
        }
        if (showSpec) {
            Spacer(Modifier.height(6.dp))
            BasicText(
                "已建模：三档薪资匹配、帽下空间与一土/二土 100% 限制、二土禁聚合、既有硬帽线、标准合同 14–15 人人数、截止日与 Stepien 连续首轮提示。TPE 余量仅供参考暂未自动抵扣；未校验：条件签实际归属交割、奢侈税实缴税额、按日折算薪资、BYC 与毒药条款均值、交易保证金、交易否决权同意、近期签约/续约冻结期与 2 个月内聚合限制。规则参考 2023 年 NBA 劳资协议与 Fanspo 公开规则手册，结果仅供娱乐。",
                style = tsText(colors.text2, 11, 17),
            )
        }
    }
}
