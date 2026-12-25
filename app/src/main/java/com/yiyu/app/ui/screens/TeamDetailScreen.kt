package com.yiyu.app.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import coil3.compose.AsyncImage
import com.yiyu.app.data.EspnEvent
import com.yiyu.app.data.EspnMatchMapping
import com.yiyu.app.data.TeamDirectory
import com.yiyu.app.ui.components.AppIcon
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.ErrorRetryCard
import com.yiyu.app.ui.components.MatchTeamBadge
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.liquidglass.LargeSegmentedControl
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.LocalContentBackdrop
import com.yiyu.app.ui.liquidglass.TopBarIconButton
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.liquidglass.solidGlassButton
import com.kyant.shapes.Capsule
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private fun isEspnFinal(statusName: String): Boolean =
    statusName.startsWith("STATUS_FINAL") || statusName == "STATUS_FULL_TIME"

private fun formatBjMdHm(ms: Long): String {
    val sdf = SimpleDateFormat("M月d日 HH:mm", Locale.CHINA)
    sdf.timeZone = TimeZone.getTimeZone("Asia/Shanghai")
    return sdf.format(Date(ms))
}

private fun teamDisplayCn(name: String, key: String?): String =
    TeamDirectory.cnNameForKey(key)
        ?: TeamDirectory.cnNameForEnglish(name, "basketball/nba")
        ?: name.ifBlank { "—" }

private fun positionCn(abbr: String, name: String): String =
    com.yiyu.app.data.EspnMatchMapping.playerPositionCn(abbr).ifBlank { name.ifBlank { abbr.ifBlank { "位置" } } }

private fun posSortRank(abbr: String): Int = when (abbr.uppercase(Locale.ROOT)) {
    "C" -> 0
    "F", "PF", "SF" -> 1
    "G", "PG", "SG" -> 2
    else -> 3
}

@Composable
fun TeamDetailScreen(
    vm: com.yiyu.app.ui.state.TeamDetailViewModel,
    onBack: () -> Unit,
    onOpenPlayer: (String) -> Unit = {},
) {
    val colors = LiquidTheme.colors
    val now = System.currentTimeMillis()

    SubPageScaffold(
        title = vm.nameCn.ifBlank { "球队详情" },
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
            item(key = "td_header", contentType = "header") {
                Column(
                    modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MatchTeamBadge(logoUrl = vm.logoUrl, teamName = vm.nameCn, size = 52.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            BasicText(
                                text = vm.nameCn.ifBlank { "NBA 球队" },
                                style = detailTextStyle(colors.text1, 20, FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(3.dp))
                            val st = vm.standing
                            val sub = if (st != null) "${st.groupLabel}第 ${st.rank} · ${st.wins}胜${st.losses}负" else "NBA 球队"
                            BasicText(
                                text = sub,
                                style = detailTextStyle(colors.text2, 13),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    val wl = vm.schedule
                        .filter { isEspnFinal(it.statusName) && it.startTimeMs <= now && it.homeScore != null && it.awayScore != null }
                        .sortedByDescending { it.startTimeMs }
                        .take(5)
                        .asReversed()
                        .map { e ->
                            val hs = e.homeScore ?: 0
                            val as_ = e.awayScore ?: 0
                            val own = if (e.homeTeamId == vm.espnTeamId) hs else as_
                            val opp = if (e.homeTeamId == vm.espnTeamId) as_ else hs
                            own >= opp
                        }
                    if (wl.isNotEmpty()) {
                        Row(
                            modifier = Modifier.padding(top = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            wl.forEach { win ->
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(if (win) colors.accent else colors.innerFill),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText(
                                        text = if (win) "W" else "L",
                                        style = detailTextStyle(if (win) Color.White else colors.text2, 11, FontWeight.Bold, TextAlign.Center),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "td_form", contentType = "form") {
                val st = vm.standing
                if (st != null) {
                    val rows = buildList<Pair<String, String>> {
                        EspnMatchMapping.formatBasketballRecord(st.lastTenRecord)?.let { add("近10场" to it) }
                        EspnMatchMapping.formatBasketballRecord(st.homeRecord)?.let { add("主场战绩" to it) }
                        EspnMatchMapping.formatBasketballRecord(st.awayRecord)?.let { add("客场战绩" to it) }
                        st.avgPointsForText?.takeIf { it.isNotBlank() }?.let { add("场均得分" to it) }
                        st.avgPointsAgainstText?.takeIf { it.isNotBlank() }?.let { add("场均失分" to it) }
                    }
                    if (rows.isNotEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(14.dp),
                        ) {
                            BasicText(
                                "赛季状态",
                                style = TextStyle(color = colors.text1, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                            )
                            Spacer(Modifier.height(8.dp))
                            rows.forEachIndexed { idx, (k, v) ->
                                if (idx > 0) Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    BasicText(
                                        k,
                                        style = TextStyle(color = colors.text3, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                    )
                                    BasicText(
                                        v,
                                        style = TextStyle(color = colors.text1, fontSize = 14.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.End, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "td_seg", contentType = "seg") {
                LargeSegmentedControl(
                    options = listOf("赛程战绩", "阵容名单"),
                    selectedIndex = vm.selectedTab,
                    onSelected = { vm.selectTab(it) },
                    backdrop = LocalContentBackdrop.current,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (vm.selectedTab == 0) {
                val recent = vm.schedule.filter {
                    isEspnFinal(it.statusName) || it.statusName.contains("IN_PROGRESS") || it.startTimeMs <= now
                }.sortedByDescending { it.startTimeMs }.take(10)
                val future = vm.schedule.filter {
                    !(isEspnFinal(it.statusName) || it.statusName.contains("IN_PROGRESS") || it.startTimeMs <= now) && it.startTimeMs > now
                }.sortedBy { it.startTimeMs }.take(10)

                if (vm.schedule.isEmpty()) {
                    item(key = "ts_empty", contentType = "empty") {
                        if (vm.loading) {
                            SimpleMessageCard("正在加载球队赛程…")
                        } else {
                            ErrorRetryCard(message = "暂无赛程数据", onRetry = { vm.refresh() })
                        }
                    }
                } else {
                    if (recent.isNotEmpty()) {
                        item(key = "ts_recent_cap", contentType = "caption") {
                            GroupCaption("近期比赛")
                        }
                        item(key = "ts_recent_card", contentType = "schedule_card") {
                            TeamScheduleGroupCard(rows = recent, teamEspnId = vm.espnTeamId, showWinLoss = true)
                        }
                    }
                    if (future.isNotEmpty()) {
                        item(key = "ts_future_cap", contentType = "caption") {
                            GroupCaption("未来赛程")
                        }
                        item(key = "ts_future_card", contentType = "schedule_card") {
                            TeamScheduleGroupCard(rows = future, teamEspnId = vm.espnTeamId)
                        }
                    }
                }
            } else {
                if (vm.roster.isEmpty()) {
                    item(key = "tr_empty", contentType = "empty") {
                        if (vm.loading) {
                            SimpleMessageCard("正在加载阵容名单…")
                        } else {
                            ErrorRetryCard(message = "暂无阵容数据", onRetry = { vm.refresh() })
                        }
                    }
                } else {
                    item(key = "tr_roster_card", contentType = "roster_card") {
                        val sorted = remember(vm.roster) {
                            vm.roster.sortedWith(
                                compareBy({ posSortRank(it.positionAbbr) }, { it.jersey.toIntOrNull() ?: 999 }, { it.nameEn }),
                            )
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(vertical = 6.dp),
                        ) {
                            sorted.forEachIndexed { idx, p ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(58.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(enabled = p.athleteId.isNotBlank(), role = Role.Button) {
                                            if (p.athleteId.isNotBlank()) onOpenPlayer(p.athleteId)
                                        }
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.innerFill),
                                    ) {
                                        AsyncImage(
                                            model = p.headshotUrl,
                                            contentDescription = null,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop,
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    BasicText(
                                        text = p.jersey.ifBlank { "—" },
                                        style = detailTextStyle(colors.text2, 13, tnum = true),
                                        modifier = Modifier.width(24.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        BasicText(
                                            text = vm.playerDisplayName(p.nameEn),
                                            style = detailTextStyle(colors.text1, 15, FontWeight.Medium),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val sub = listOf(
                                            positionCn(p.positionAbbr, p.positionName),
                                            p.heightText,
                                        ).filter { it.isNotBlank() }.joinToString(" · ")
                                        BasicText(
                                            text = sub,
                                            style = detailTextStyle(colors.text3, 11),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    AppIcon(
                                        pathData = AppIcons.Chevron,
                                        tint = colors.text3.copy(alpha = 0.6f),
                                        size = 16.dp,
                                    )
                                }
                                if (idx < sorted.lastIndex) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(start = 90.dp)
                                            .height(0.5.dp)
                                            .background(if (colors.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.10f)),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SimpleMessageCard(text: String) {
    val colors = LiquidTheme.colors
    Box(
        modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, style = detailTextStyle(colors.text2, 13), maxLines = 1)
    }
}

@Composable
private fun TeamScheduleGroupCard(
    rows: List<EspnEvent>,
    teamEspnId: String,
    showWinLoss: Boolean = false,
) {
    val colors = LiquidTheme.colors
    Column(
        modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        rows.forEachIndexed { idx, e ->
            val isFinal = isEspnFinal(e.statusName)
            val isLive = e.statusName.contains("IN_PROGRESS") || e.statusName == "STATUS_LIVE"
            val homeCn = teamDisplayCn(e.homeName, e.homeKey)
            val awayCn = teamDisplayCn(e.awayName, e.awayKey)

            Row(
                modifier = Modifier.fillMaxWidth().height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = formatBjMdHm(e.startTimeMs),
                    style = detailTextStyle(colors.text3, 11, tnum = true),
                    modifier = Modifier.width(94.dp),
                    maxLines = 1,
                    softWrap = false,
                )
                BasicText(
                    text = "$homeCn vs $awayCn",
                    style = detailTextStyle(colors.text1, 13, FontWeight.Medium),
                    modifier = Modifier.weight(1f).padding(start = 4.dp, end = 6.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val ownScore = if (e.homeTeamId == teamEspnId) e.homeScore else e.awayScore
                val oppScore = if (e.homeTeamId == teamEspnId) e.awayScore else e.homeScore
                Box(modifier = Modifier.width(26.dp), contentAlignment = Alignment.Center) {
                    if (showWinLoss && isFinal && ownScore != null && oppScore != null) {
                        val win = ownScore > oppScore
                        BasicText(
                            text = if (win) "W" else "L",
                            style = detailTextStyle(if (win) Color(0xFF2E9E5B) else colors.accent, 12, FontWeight.Bold),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
                Box(modifier = Modifier.width(76.dp), contentAlignment = Alignment.CenterEnd) {
                    if (isFinal || isLive) {
                        BasicText(
                            text = "${e.homeScore ?: 0} : ${e.awayScore ?: 0}",
                            style = detailTextStyle(if (isLive) colors.accent else colors.text1, 13, FontWeight.Bold, tnum = true),
                            maxLines = 1,
                            softWrap = false,
                        )
                    } else {
                        BasicText(
                            text = "未开始",
                            style = detailTextStyle(colors.text3, 11),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
            if (idx < rows.lastIndex) {
                Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
            }
        }
    }
}
