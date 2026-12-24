package com.yiyu.app.ui.screens

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.yiyu.app.data.NbaPlayerGameLogItem
import com.yiyu.app.data.NbaPlayerSeasonAverages
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.ErrorRetryCard
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.TopBarIconButton
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.components.pressScaleFeedback
import com.yiyu.app.ui.liquidglass.solidGlassButton
import com.yiyu.app.ui.liquidglass.tintedGlassButton
import com.yiyu.app.ui.state.PlayerDetailViewModel
import com.kyant.shapes.Capsule

internal fun detailTextStyle(
    color: Color,
    sizeSp: Int,
    weight: FontWeight = FontWeight.Normal,
    align: TextAlign = TextAlign.Start,
    tnum: Boolean = false,
): TextStyle {
    val lh = when (sizeSp) {
        11 -> 13
        12 -> 16
        13 -> 18
        15 -> 20
        17 -> 22
        20 -> 25
        22 -> 28
        else -> sizeSp + 4
    }
    return TextStyle(
        color = color,
        fontSize = sizeSp.sp,
        fontWeight = weight,
        textAlign = align,
        fontFeatureSettings = if (tnum) "tnum" else null,
        lineHeight = lh.sp,
        letterSpacing = 0.sp,
        lineHeightStyle = LiquidLineHeightStyle,
    )
}

private fun pctDisplay(v: String?): String {
    val s = v?.trim().orEmpty()
    if (s.isEmpty() || s == "—") return "—"
    return s.removeSuffix("%") + "%"
}

@Composable
fun PlayerDetailScreen(
    vm: PlayerDetailViewModel,
    onBack: () -> Unit,
    motionReduced: Boolean = false,
) {
    val colors = LiquidTheme.colors
    val d = vm.detail

    SubPageScaffold(
        title = "球员详情",
        onBack = onBack,
        rightAction = { bd ->
            TopBarIconButton(
                iconPath = AppIcons.Refresh,
                contentDescription = "刷新数据",
                onClick = { vm.refresh() },
                backdrop = bd,
            )
        },
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "pd_header", contentType = "header") {
                val p = d?.profile
                when {
                    p != null -> {
                        Row(
                            modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.innerFill),
                            ) {
                                AsyncImage(
                                    model = p.headshotUrl,
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                BasicText(
                                    text = vm.displayName(p.nameEn),
                                    style = detailTextStyle(colors.text1, 20, FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                BasicText(
                                    text = p.teamNameCn.ifBlank { "NBA" },
                                    style = detailTextStyle(colors.text2, 13),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val info = listOf(
                                    p.jersey.takeIf { it.isNotBlank() }?.let { "#$it" },
                                    com.yiyu.app.data.EspnMatchMapping.playerPositionCn(p.position).takeIf { it.isNotBlank() },
                                    p.heightText.takeIf { it.isNotBlank() },
                                    p.weightText.takeIf { it.isNotBlank() },
                                ).filterNotNull().joinToString(" · ")
                                if (info.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    BasicText(
                                        text = info,
                                        style = detailTextStyle(colors.text3, 12),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                    vm.loading -> {
                        Box(
                            modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText("正在加载球员资料…", style = detailTextStyle(colors.text2, 13))
                        }
                    }
                    else -> {
                        ErrorRetryCard(message = vm.error ?: "球员资料加载失败", onRetry = { vm.refresh() })
                    }
                }
            }

            if (d != null) {
                item(key = "pd_avg", contentType = "averages") {
                    PlayerAveragesCard(
                        av = d.averages,
                        onRetry = { vm.refresh() },
                        motionReduced = motionReduced,
                    )
                }

                item(key = "pd_recent", contentType = "recent") {
                    PlayerRecentCard(games = d.recentGames, motionReduced = motionReduced)
                }

                item(key = "pd_recent_note", contentType = "note") {
                    SectionFooter("数据来自 ESPN 常规赛统计与逐场记录；中文名来自虎扑公开资料。")
                }
            }
        }
    }
}

@Composable
private fun PlayerAveragesCard(av: NbaPlayerSeasonAverages, onRetry: () -> Unit, motionReduced: Boolean = false) {
    val colors = LiquidTheme.colors
    Column(
        modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText("赛季场均", style = detailTextStyle(colors.text1, 15, FontWeight.Bold), maxLines = 1)
            val rightText = listOf(
                av.seasonLabel.takeIf { it.isNotBlank() },
                "出场 ${av.stats["gamesPlayed"] ?: "—"} 场",
                "ESPN",
            ).filterNotNull().joinToString(" · ")
            BasicText(
                rightText,
                modifier = Modifier.weight(1f).padding(start = 8.dp),
                style = detailTextStyle(colors.text3, 11, align = TextAlign.End),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (av.stats.isEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText("暂无本赛季场均数据", style = detailTextStyle(colors.text2, 13), maxLines = 1)
                Box(
                    modifier = Modifier
                        .pressScaleFeedback(targetScale = 0.90f, enabled = !motionReduced)
                        .tintedGlassButton(Capsule())
                        .clickable(role = Role.Button, onClick = onRetry)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText("重试", style = detailTextStyle(colors.accent, 12, FontWeight.SemiBold))
                }
            }
            return@Column
        }

        val cols = listOf(
            Triple("avgPoints", "得分", true),
            Triple("avgRebounds", "篮板", false),
            Triple("avgAssists", "助攻", false),
            Triple("avgSteals", "抢断", false),
            Triple("avgBlocks", "盖帽", false),
        )
        Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
            for ((key, label, isPrimary) in cols) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    BasicText(
                        text = av.stats[key] ?: "—",
                        style = detailTextStyle(if (isPrimary) colors.accent else colors.text1, 17, FontWeight.Bold, TextAlign.Center, tnum = true),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    BasicText(label, style = detailTextStyle(colors.text3, 11, align = TextAlign.Center), maxLines = 1)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            BasicText("投篮 ${pctDisplay(av.stats["fieldGoalPct"])}", style = detailTextStyle(colors.text2, 12), maxLines = 1)
            BasicText("三分 ${pctDisplay(av.stats["threePointFieldGoalPct"])}", style = detailTextStyle(colors.text2, 12), maxLines = 1)
            BasicText("罚球 ${pctDisplay(av.stats["freeThrowPct"])}", style = detailTextStyle(colors.text2, 12), maxLines = 1)
        }
    }
}

@Composable
private fun PlayerRecentCard(games: List<NbaPlayerGameLogItem>, motionReduced: Boolean = false) {
    val colors = LiquidTheme.colors
    var metric by rememberSaveable { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText("近 10 场表现", style = detailTextStyle(colors.text1, 15, FontWeight.Bold), maxLines = 1)
                BasicText("ESPN", style = detailTextStyle(colors.text3, 11), maxLines = 1)
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val labels = listOf("得分", "篮板", "助攻")
                labels.forEachIndexed { idx, label ->
                    val selected = metric == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .pressScaleFeedback(targetScale = 0.90f, enabled = !motionReduced)
                            .then(
                                if (selected) Modifier.tintedGlassButton(Capsule())
                                else Modifier.solidGlassButton(Capsule(), fillColor = colors.innerFill),
                            )
                            .clickable(role = Role.Button) { metric = idx }
                            .height(30.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = label,
                            style = detailTextStyle(if (selected) colors.accent else colors.text2, 12, FontWeight.SemiBold, TextAlign.Center),
                            maxLines = 1,
                        )
                    }
                }
            }

            val series = games.take(10).reversed()
            val values = series.map { g ->
                when (metric) {
                    0 -> g.pts
                    1 -> g.reb
                    else -> g.ast
                }.toFloat()
            }

            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.innerFill)
                    .padding(horizontal = 18.dp, vertical = 18.dp),
            ) {
                val path = remember { Path() }
                val labelPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val topPadPx = 24.dp.toPx()
                    val bottomPadPx = 10.dp.toPx()
                    val usableH = (size.height - topPadPx - bottomPadPx).coerceAtLeast(1f)
                    for (gy in listOf(topPadPx, topPadPx + usableH / 2f, topPadPx + usableH)) {
                        drawLine(
                            color = colors.hairline,
                            start = Offset(0f, gy),
                            end = Offset(size.width, gy),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }
                    if (values.isNotEmpty()) {
                        val minV = values.minOrNull() ?: 0f
                        val maxV = values.maxOrNull() ?: 0f
                        val lo: Float
                        val hi: Float
                        if (maxV - minV < 1f) {
                            lo = 0f
                            hi = maxOf(10f, maxV * 1.2f)
                        } else {
                            lo = minV
                            hi = maxV
                        }
                        val span = (hi - lo).coerceAtLeast(0.001f)
                        fun xAt(i: Int): Float =
                            if (values.size <= 1) size.width / 2f else size.width * i / (values.size - 1)
                        fun yAt(v: Float): Float =
                            topPadPx + (1f - ((v - lo) / span).coerceIn(0f, 1f)) * usableH

                        if (values.size >= 2) {
                            path.reset()
                            path.moveTo(xAt(0), yAt(values[0]))
                            for (i in 1 until values.size) {
                                path.lineTo(xAt(i), yAt(values[i]))
                            }
                            drawPath(
                                path = path,
                                color = colors.accent,
                                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                            )
                        }
                        for (i in values.indices) {
                            drawCircle(
                                color = colors.accent,
                                radius = 3.5.dp.toPx(),
                                center = Offset(xAt(i), yAt(values[i])),
                            )
                        }
                        val maxIdx = values.indices.maxByOrNull { values[it] } ?: 0
                        labelPaint.apply {
                            color = colors.accent.toArgb()
                            textSize = 11.sp.toPx()
                            textAlign = Paint.Align.CENTER
                            isFakeBoldText = true
                        }
                        val px = xAt(maxIdx).coerceIn(18.dp.toPx(), (size.width - 18.dp.toPx()).coerceAtLeast(18.dp.toPx()))
                        val py = (yAt(values[maxIdx]) - 10.dp.toPx()).coerceAtLeast(labelPaint.textSize)
                        drawContext.canvas.nativeCanvas.drawText("${values[maxIdx].toInt()}", px, py, labelPaint)
                    }
                }
            }

            when {
                values.isEmpty() -> {
                    Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
                        BasicText("暂无逐场数据", style = detailTextStyle(colors.text3, 11))
                    }
                }
                values.size < 2 -> {
                    BasicText("样本不足 2 场", style = detailTextStyle(colors.text3, 11), modifier = Modifier.padding(top = 6.dp))
                }
                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        BasicText(series.first().dateLabel.ifBlank { "—" }, style = detailTextStyle(colors.text3, 11))
                        BasicText(series.last().dateLabel.ifBlank { "—" }, style = detailTextStyle(colors.text3, 11))
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            PlayerGameLogTable(games = games.take(10))
        }
    }
}

@Composable
private fun PlayerGameLogTable(games: List<NbaPlayerGameLogItem>) {
    val colors = LiquidTheme.colors
    val wDate = 46.dp
    val wRes = 30.dp
    val wPts = 36.dp
    val wReb = 34.dp
    val wAst = 34.dp

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().height(30.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText("日期", style = detailTextStyle(colors.text3, 11), modifier = Modifier.width(wDate), maxLines = 1)
            BasicText("对手", style = detailTextStyle(colors.text3, 11), modifier = Modifier.weight(1f), maxLines = 1)
            BasicText("结果", style = detailTextStyle(colors.text3, 11, align = TextAlign.Center), modifier = Modifier.width(wRes), maxLines = 1)
            BasicText("得分", style = detailTextStyle(colors.text3, 11, align = TextAlign.End), modifier = Modifier.width(wPts), maxLines = 1)
            BasicText("篮板", style = detailTextStyle(colors.text3, 11, align = TextAlign.End), modifier = Modifier.width(wReb), maxLines = 1)
            BasicText("助攻", style = detailTextStyle(colors.text3, 11, align = TextAlign.End), modifier = Modifier.width(wAst), maxLines = 1)
        }
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))

        games.forEachIndexed { idx, g ->
            Row(modifier = Modifier.fillMaxWidth().height(34.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicText(g.dateLabel.ifBlank { "—" }, style = detailTextStyle(colors.text3, 11, tnum = true), modifier = Modifier.width(wDate), maxLines = 1)
                BasicText(
                    text = "${if (g.isHome) "vs" else "@"} ${g.opponentNameCn}".trim(),
                    style = detailTextStyle(colors.text1, 12),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                BasicText(
                    text = g.resultTag.ifBlank { "—" },
                    style = detailTextStyle(if (g.resultTag == "胜") colors.accent else colors.text3, 12, align = TextAlign.Center),
                    modifier = Modifier.width(wRes),
                    maxLines = 1,
                )
                BasicText(g.pts.toString(), style = detailTextStyle(colors.text1, 12, FontWeight.SemiBold, TextAlign.End, tnum = true), modifier = Modifier.width(wPts), maxLines = 1)
                BasicText(g.reb.toString(), style = detailTextStyle(colors.text2, 12, align = TextAlign.End, tnum = true), modifier = Modifier.width(wReb), maxLines = 1)
                BasicText(g.ast.toString(), style = detailTextStyle(colors.text2, 12, align = TextAlign.End, tnum = true), modifier = Modifier.width(wAst), maxLines = 1)
            }
            if (idx < games.lastIndex) {
                Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
            }
        }
    }
}
