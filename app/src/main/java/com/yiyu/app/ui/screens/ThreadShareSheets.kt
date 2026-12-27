package com.yiyu.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yiyu.app.data.ThreadDetail
import com.yiyu.app.poster.shortPosterText
import com.yiyu.app.ui.components.LiquidDialogButton
import com.yiyu.app.ui.components.LiquidDialogOverlayColor
import com.yiyu.app.ui.components.LiquidDialogPanel
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme

@Composable
fun ThreadShareActionSheet(
    d: ThreadDetail,
    onGeneratePoster: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LiquidTheme.colors
    val context = LocalContext.current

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
                                text = "分享帖子",
                                style = TextStyle(
                                    color = colors.text1,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 22.sp,
                                    letterSpacing = 0.sp,
                                    lineHeightStyle = LiquidLineHeightStyle,
                                ),
                                maxLines = 1,
                            )
                            Spacer(Modifier.height(8.dp))
                            BasicText(
                                text = shortPosterText(d.title, 26),
                                style = TextStyle(
                                    color = colors.text2,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Normal,
                                    lineHeight = 22.sp,
                                    letterSpacing = 0.sp,
                                    lineHeightStyle = LiquidLineHeightStyle,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.height(24.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            LiquidDialogButton(
                                text = "生成帖子图片卡片",
                                primary = true,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    onDismiss()
                                    onGeneratePoster()
                                },
                            )
                            LiquidDialogButton(
                                text = "发送文字链接",
                                primary = false,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    runCatching {
                                        val send = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, d.title)
                                            putExtra(Intent.EXTRA_TEXT, "${d.title}\nhttps://bbs.hupu.com/${d.tid}.html")
                                        }
                                        context.startActivity(Intent.createChooser(send, "分享帖子"))
                                    }
                                    onDismiss()
                                },
                            )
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
}
