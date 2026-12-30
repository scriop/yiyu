package com.yiyu.app.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yiyu.app.data.BracketSlot
import com.yiyu.app.data.ConferenceBracket
import com.yiyu.app.data.MatchPair
import com.yiyu.app.data.PlayoffBracketLogic
import com.yiyu.app.data.SettingsStore
import com.yiyu.app.poster.PlayoffSimPosterConf
import com.yiyu.app.poster.PlayoffSimPosterData
import com.yiyu.app.poster.PlayoffSimPosterPair
import com.yiyu.app.poster.PlayoffSimPosterSlot
import com.yiyu.app.poster.renderPlayoffSimPoster
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.ErrorRetryCard
import com.yiyu.app.ui.components.LiquidToastBus
import com.yiyu.app.ui.components.MatchTeamBadge
import com.yiyu.app.ui.components.PosterPreviewDialog
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.components.liquidRowPress
import com.yiyu.app.ui.components.pullToRefresh
import com.yiyu.app.ui.liquidglass.GlassSwitch
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.TopBarIconButton
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.navigation.TeamDetailRoute
import com.yiyu.app.ui.state.PlayoffSimViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.CancellationException

private fun psText(
    color: Color,
    sp: Float,
    lh: Int,
    weight: FontWeight = FontWeight.Normal,
    align: TextAlign = TextAlign.Left,
): TextStyle = TextStyle(
    color = color,
    fontSize = sp.sp,
    fontWeight = weight,
    lineHeight = lh.sp,
    letterSpacing = 0.sp,
    textAlign = align,
    lineHeightStyle = LiquidLineHeightStyle,
)

private fun BracketSlot.toPosterSlot(): PlayoffSimPosterSlot = PlayoffSimPosterSlot(
    seedLabel = if (isTbd) "" else seed.toString(),
    name = nameCn,
    logoUrl = logoUrl,
    isTbd = isTbd,
)

private fun MatchPair.toPosterPair(): PlayoffSimPosterPair = PlayoffSimPosterPair(
    label = label,
    left = left.toPosterSlot(),
    right = right.toPosterSlot(),
)

private fun ConferenceBracket.toPosterConf(): PlayoffSimPosterConf = PlayoffSimPosterConf(
    title = title,
    playInRows = playInPairs.map { it.toPosterPair() },
    roundRows = firstRoundPairs.map { it.toPosterPair() },
)

@Composable
fun PlayoffSimScreen(
    vm: PlayoffSimViewModel,
    settingsStore: SettingsStore,
    onBack: () -> Unit,
    onOpenTeam: (TeamDetailRoute) -> Unit = {},
) {
    val colors = LiquidTheme.colors
    val context = LocalContext.current
    val ui by vm.ui.collectAsStateWithLifecycle()
    val settings by settingsStore.settings.collectAsStateWithLifecycle()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    var showPoster by remember { mutableStateOf(false) }
    var posterTick by remember { mutableIntStateOf(0) }
    var pBmp by remember { mutableStateOf<Bitmap?>(null) }
    var pLoading by remember { mutableStateOf(false) }
    var pErr by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.ensureLoaded() }

    val eastBracket = remember(ui.rows, ui.includePlayIn) {
        PlayoffBracketLogic.buildConferenceBracket(ui.rows, true, ui.includePlayIn)
    }
    val westBracket = remember(ui.rows, ui.includePlayIn) {
        PlayoffBracketLogic.buildConferenceBracket(ui.rows, false, ui.includePlayIn)
    }

    val onClickShare: () -> Unit = {
        if (eastBracket == null || westBracket == null) {
            LiquidToastBus.show("排名数据尚未加载完成")
        } else {
            showPoster = true
            posterTick++
        }
    }

    LaunchedEffect(showPoster, posterTick, ui.includePlayIn, ui.rows) {
        if (!showPoster) return@LaunchedEffect
        val e = PlayoffBracketLogic.buildConferenceBracket(ui.rows, true, ui.includePlayIn)
        val w = PlayoffBracketLogic.buildConferenceBracket(ui.rows, false, ui.includePlayIn)
        if (e == null || w == null) {
            pLoading = false
            pErr = true
            return@LaunchedEffect
        }
        pLoading = true
        pErr = false
        try {
            val dateText = SimpleDateFormat("M月d日", Locale.CHINA).apply {
                timeZone = TimeZone.getTimeZone("Asia/Shanghai")
            }.format(Date())
            val data = PlayoffSimPosterData(
                dateText = dateText,
                includePlayIn = ui.includePlayIn,
                east = e.toPosterConf(),
                west = w.toPosterConf(),
            )
            pBmp = renderPlayoffSimPoster(context, data, dark = colors.isDark)
            pLoading = false
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            pErr = true
            pLoading = false
        }
    }

    SubPageScaffold(
        title = "季后赛模拟对阵",
        onBack = onBack,
        rightAction = { bd ->
            TopBarIconButton(
                iconPath = AppIcons.Share,
                contentDescription = "分享模拟对阵图",
                onClick = { onClickShare() },
                backdrop = bd,
            )
        },
    ) { pad ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .pullToRefresh(
                    isRefreshing = ui.loading && ui.rows.isNotEmpty(),
                    onRefresh = { vm.refresh(true) },
                    indicatorTopPadding = statusTop + 76.dp,
                ),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "ps_switch", contentType = "switch") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassCard(20.dp)
                        .padding(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicText("计入附加赛", modifier = Modifier.weight(1f), style = psText(colors.text1, 15f, 20, FontWeight.Medium))
                        GlassSwitch(
                            checked = ui.includePlayIn,
                            onCheckedChange = { vm.setIncludePlayIn(it) },
                            reduceMotion = settings.motionReduced,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    BasicText(
                        text = if (ui.includePlayIn) {
                            "7、8 号种子以附加赛真实结果为准，未决出前显示待定"
                        } else {
                            "未计入附加赛 · 首轮按当前常规赛排名直接配对"
                        },
                        style = psText(colors.text3, 11.5f, 16),
                    )
                }
            }

            when {
                ui.rows.isEmpty() && ui.error != null -> {
                    item(key = "ps_error", contentType = "error") {
                        ErrorRetryCard(message = ui.error ?: "排名加载失败，请重试", onRetry = { vm.refresh(true) })
                    }
                }
                ui.rows.isEmpty() -> {
                    item(key = "ps_skeleton", contentType = "skeleton") {
                        PlayoffSimSkeleton()
                    }
                }
                else -> {
                    item(key = "ps_east", contentType = "bracket_conf") {
                        val b = eastBracket
                        if (b != null) {
                            PlayoffConfCard(b = b, onOpenTeam = onOpenTeam)
                        }
                    }
                    item(key = "ps_west", contentType = "bracket_conf") {
                        val b = westBracket
                        if (b != null) {
                            PlayoffConfCard(b = b, onOpenTeam = onOpenTeam)
                        }
                    }
                    item(key = "ps_footer", contentType = "footer") {
                        SectionFooter("首轮按季后赛种子席位配对：4-5、3-6 为直通球队；1-8、2-7 中的对手位为第 8、第 7 号种子，附加赛真实结果产生前显示待定。")
                    }
                }
            }
        }
    }

    if (showPoster) {
        PosterPreviewDialog(
            title = "模拟对阵海报",
            bitmap = pBmp,
            loading = pLoading,
            error = pErr,
            fileNameHint = "季后赛模拟对阵",
            onRetry = { posterTick++ },
            onDismiss = { showPoster = false },
        )
    }
}

@Composable
private fun PlayoffSimSkeleton() {
    val colors = LiquidTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        listOf("东部联盟", "西部联盟").forEach { label ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassCard(20.dp)
                    .padding(14.dp),
            ) {
                BasicText(label, style = psText(colors.text1, 15f, 20, FontWeight.SemiBold))
                Spacer(Modifier.height(12.dp))
                repeat(6) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .background(colors.innerFill, RoundedCornerShape(10.dp)),
                    )
                    if (it < 5) Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun PlayoffConfCard(
    b: ConferenceBracket,
    onOpenTeam: (TeamDetailRoute) -> Unit,
) {
    val colors = LiquidTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(20.dp)
            .padding(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(b.title, modifier = Modifier.weight(1f), style = psText(colors.text1, 15f, 20, FontWeight.SemiBold))
            BasicText(
                text = if (b.includePlayIn) "1–6 直通 · 7–10 附加赛" else "常规赛排名配对",
                style = psText(colors.text3, 11f, 15),
                maxLines = 1,
                softWrap = false,
            )
        }

        if (b.includePlayIn && b.playInPairs.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.innerFill)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                BasicText("附加赛（第 7–10 名）", style = psText(colors.text2, 11f, 15, FontWeight.SemiBold))
                Spacer(Modifier.height(2.dp))
                b.playInPairs.forEach { pair ->
                    BracketPairRow(
                        pair = pair,
                        onOpenTeam = onOpenTeam,
                    )
                }
                BasicText("7/8 胜者直通；负者与 9/10 胜者争夺第 8 席位", style = psText(colors.text3, 10.5f, 14))
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText("首轮模拟对阵", style = psText(colors.text2, 11.5f, 16, FontWeight.SemiBold))
            if (b.includePlayIn) {
                Spacer(Modifier.width(8.dp))
                BasicText("7、8 号位待真实结果", style = psText(colors.text3, 10.5f, 14))
            }
        }
        Spacer(Modifier.height(4.dp))
        b.firstRoundPairs.forEach { pair ->
            BracketPairRow(
                pair = pair,
                onOpenTeam = onOpenTeam,
            )
        }
    }
}

@Composable
private fun BracketPairRow(
    pair: MatchPair,
    onOpenTeam: (TeamDetailRoute) -> Unit,
) {
    val colors = LiquidTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            val ls = pair.left
            if (ls.isTbd) {
                TbdPill()
            } else {
                Row(
                    modifier = Modifier
                        .wrapContentWidth()
                        .heightIn(min = 44.dp)
                        .then(
                            if (ls.espnTeamId.isNotBlank()) {
                                Modifier.liquidRowPress(RoundedCornerShape(10.dp), role = Role.Button) {
                                    onOpenTeam(TeamDetailRoute(ls.espnTeamId, ls.nameCn, ls.logoUrl))
                                }
                            } else Modifier,
                        )
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        ls.seed.toString(),
                        modifier = Modifier.width(16.dp),
                        style = psText(colors.text3, 11f, 15, align = TextAlign.Center),
                        maxLines = 1,
                        softWrap = false,
                    )
                    BasicText(
                        ls.nameCn,
                        modifier = Modifier.widthIn(max = 96.dp),
                        style = psText(colors.text1, 13f, 18, FontWeight.Medium),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    MatchTeamBadge(logoUrl = ls.logoUrl, teamName = ls.nameCn, size = 22.dp)
                }
            }
        }

        Box(
            modifier = Modifier.width(58.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.accentSoft)
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(pair.label, style = psText(colors.accentText, 10.5f, 14, FontWeight.Medium), maxLines = 1, softWrap = false)
            }
        }

        Box(
            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
            contentAlignment = Alignment.CenterEnd,
        ) {
            val rs = pair.right
            if (rs.isTbd) {
                TbdPill()
            } else {
                Row(
                    modifier = Modifier
                        .wrapContentWidth()
                        .heightIn(min = 44.dp)
                        .then(
                            if (rs.espnTeamId.isNotBlank()) {
                                Modifier.liquidRowPress(RoundedCornerShape(10.dp), role = Role.Button) {
                                    onOpenTeam(TeamDetailRoute(rs.espnTeamId, rs.nameCn, rs.logoUrl))
                                }
                            } else Modifier,
                        )
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MatchTeamBadge(logoUrl = rs.logoUrl, teamName = rs.nameCn, size = 22.dp)
                    BasicText(
                        rs.nameCn,
                        modifier = Modifier.widthIn(max = 96.dp),
                        style = psText(colors.text1, 13f, 18, FontWeight.Medium),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    BasicText(
                        rs.seed.toString(),
                        modifier = Modifier.width(16.dp),
                        style = psText(colors.text3, 11f, 15, align = TextAlign.End),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun TbdPill() {
    val colors = LiquidTheme.colors
    Box(
        modifier = Modifier.heightIn(min = 44.dp).widthIn(min = 54.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .height(26.dp)
                .widthIn(min = 54.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(colors.innerFill)
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            BasicText("待定", style = psText(colors.text3, 12f, 16, FontWeight.SemiBold), maxLines = 1, softWrap = false)
        }
    }
}
