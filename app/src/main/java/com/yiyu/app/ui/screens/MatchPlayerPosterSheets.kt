package com.yiyu.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.yiyu.app.data.TeamBoxPlayer
import com.yiyu.app.data.TeamBoxScore
import com.yiyu.app.poster.boxStat
import com.yiyu.app.ui.components.AppIcon
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.LiquidDialogButton
import com.yiyu.app.ui.components.LiquidDialogOverlayColor
import com.yiyu.app.ui.components.LiquidDialogPanel
import com.yiyu.app.ui.components.MatchTeamBadge
import com.yiyu.app.ui.components.liquidButtonPress
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme

private fun pickerStyle(color: Color, size: Int, lh: Int, weight: FontWeight = FontWeight.Normal): TextStyle =
    TextStyle(
        color = color,
        fontSize = size.sp,
        fontWeight = weight,
        lineHeight = lh.sp,
        letterSpacing = 0.sp,
        lineHeightStyle = LiquidLineHeightStyle,
    )

@Composable
fun MatchPlayerPosterPickerDialog(
    boxes: List<TeamBoxScore>,
    onPick: (TeamBoxScore, TeamBoxPlayer) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LiquidTheme.colors
    val activeBoxes = remember(boxes) { boxes.filter { b -> b.players.any { !it.didNotPlay } } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LiquidDialogOverlayColor(colors.isDark))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onDismiss() },
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 20.dp)
                    .fillMaxWidth(),
            ) {
                LiquidDialogPanel(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 560.dp)
                            .padding(horizontal = 14.dp)
                            .padding(bottom = 14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(28.dp)
                                .padding(top = 8.dp),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(percent = 50))
                                    .background(if (colors.isDark) Color(0xFF636366) else Color(0xFFC7C7CC)),
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Column(modifier = Modifier.padding(start = 8.dp, end = 8.dp)) {
                            BasicText(
                                text = "选择球员生成数据海报",
                                style = pickerStyle(colors.text1, 17, 22, FontWeight.SemiBold),
                                maxLines = 1,
                            )
                            Spacer(Modifier.height(4.dp))
                            BasicText(
                                text = "点击球员查看其单场表现海报",
                                style = pickerStyle(colors.text3, 12, 16),
                                maxLines = 1,
                            )
                        }
                        Spacer(Modifier.height(10.dp))

                        if (activeBoxes.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(96.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText("本场暂无球员技术统计数据", style = pickerStyle(colors.text2, 14, 20))
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false)
                                    .heightIn(max = 440.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                activeBoxes.forEachIndexed { bIdx, box ->
                                    item(key = "team_hdr_${box.teamEspnId}_$bIdx", contentType = "hdr") {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 8.dp, top = 8.dp, bottom = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            MatchTeamBadge(logoUrl = box.teamLogoUrl, teamName = box.teamName, size = 20.dp)
                                            Spacer(Modifier.width(6.dp))
                                            BasicText(
                                                text = box.teamName,
                                                style = pickerStyle(colors.text2, 13, 18, FontWeight.SemiBold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            BasicText(
                                                text = if (box.homeAway == "home") "（主队）" else "（客队）",
                                                style = pickerStyle(colors.text3, 12, 16),
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                    val players = box.players.filter { !it.didNotPlay }
                                    items(players, key = { p -> "pl_${box.teamEspnId}_${p.athleteId}_${p.name}" }, contentType = { "player" }) { p ->
                                        val name = p.nameCn?.takeIf { it.isNotBlank() } ?: p.name
                                        val pts = boxStat(box, p, "PTS")
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 54.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .liquidButtonPress { onPick(box, p) }
                                                .padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.innerFill),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                BasicText(
                                                    text = name.trim().firstOrNull()?.toString() ?: "员",
                                                    style = pickerStyle(colors.text3, 12, 16, FontWeight.Medium),
                                                    maxLines = 1,
                                                )
                                                AsyncImage(
                                                    model = p.headshotUrl,
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            BasicText(
                                                text = name,
                                                modifier = Modifier.weight(1f),
                                                style = pickerStyle(colors.text1, 15, 20, FontWeight.Medium),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (p.jersey.isNotBlank()) {
                                                Spacer(Modifier.width(8.dp))
                                                BasicText(
                                                    text = "#${p.jersey}",
                                                    style = pickerStyle(colors.text3, 12, 16),
                                                    maxLines = 1,
                                                )
                                            }
                                            Spacer(Modifier.width(14.dp))
                                            BasicText(
                                                text = if (pts == "—") "—" else "$pts 分",
                                                style = pickerStyle(colors.text2, 13, 18),
                                                maxLines = 1,
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            AppIcon(
                                                pathData = AppIcons.Chevron,
                                                tint = colors.text3,
                                                size = 16.dp,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        LiquidDialogButton(
                            text = "取消",
                            primary = false,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onDismiss,
                        )
                    }
                }
            }
        }
    }
}
