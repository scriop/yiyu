package com.yiyu.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yiyu.app.ui.components.LiquidDialogButton
import com.yiyu.app.ui.components.LiquidDialogOverlayColor
import com.yiyu.app.ui.components.LiquidDialogPanel
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.LocalMotionReduced
import kotlinx.coroutines.launch

@Composable
internal fun ShareSheetShell(
    title: String,
    subtitle: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val colors = LiquidTheme.colors
    val reduceMotion = LocalMotionReduced.current
    val enterAnim = remember { Animatable(if (reduceMotion) 1f else 0f) }
    var closing by remember { mutableStateOf(false) }
    val sheetScope = rememberCoroutineScope()
    val latestOnDismiss = rememberUpdatedState(onDismiss)
    val requestClose: () -> Unit = {
        if (!closing) {
            closing = true
            if (reduceMotion) {
                onDismiss()
            } else {
                sheetScope.launch {
                    enterAnim.animateTo(0f, tween(180, easing = FastOutLinearInEasing))
                    latestOnDismiss.value()
                }
            }
        }
    }
    LaunchedEffect(Unit) {
        if (reduceMotion) enterAnim.snapTo(1f)
        else enterAnim.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
    }

    Dialog(
        onDismissRequest = { requestClose() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val travelPx = with(LocalDensity.current) { maxHeight.toPx() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = enterAnim.value }
                    .background(LiquidDialogOverlayColor(colors.isDark))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { requestClose() },
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 20.dp)
                    .fillMaxWidth()
                    .graphicsLayer { translationY = (1f - enterAnim.value) * travelPx },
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
                                text = title,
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
                            Spacer(Modifier.height(10.dp))
                            BasicText(
                                text = subtitle,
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
                            content()
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlayerShareActionSheet(
    subtitle: String,
    onGenerateSeason: () -> Unit,
    onGenerateCareer: () -> Unit,
    onDismiss: () -> Unit,
) {
    ShareSheetShell(title = "分享球员", subtitle = subtitle, onDismiss = onDismiss) {
        LiquidDialogButton(
            text = "生成赛季数据海报",
            primary = true,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                onDismiss()
                onGenerateSeason()
            },
        )
        LiquidDialogButton(
            text = "生成生涯高光名片",
            primary = false,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                onDismiss()
                onGenerateCareer()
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

@Composable
fun TeamShareActionSheet(
    teamName: String,
    onGenerateHeritage: () -> Unit,
    onGenerateSeason: () -> Unit,
    onDismiss: () -> Unit,
) {
    ShareSheetShell(title = "分享球队", subtitle = "$teamName · 选择分享海报样式", onDismiss = onDismiss) {
        LiquidDialogButton(
            text = "生成荣誉殿堂名片",
            primary = true,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                onDismiss()
                onGenerateHeritage()
            },
        )
        LiquidDialogButton(
            text = "生成球队赛季名片",
            primary = false,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                onDismiss()
                onGenerateSeason()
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
