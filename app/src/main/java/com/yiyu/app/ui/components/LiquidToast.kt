package com.yiyu.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.glassCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow

object LiquidToastBus {
    val current = MutableStateFlow<String?>(null)

    fun show(msg: String) {
        if (msg.isNotBlank()) current.value = msg
    }
}

@Composable
fun LiquidToastHost(modifier: Modifier = Modifier) {
    val msg by LiquidToastBus.current.collectAsState()
    LaunchedEffect(msg) {
        val currentMsg = msg ?: return@LaunchedEffect
        delay(2200)
        if (LiquidToastBus.current.value == currentMsg) LiquidToastBus.current.value = null
    }
    val colors = LiquidTheme.colors
    val shape = RoundedCornerShape(20.dp)
    val bg = if (colors.isDark) androidx.compose.ui.graphics.Color(0xFF262A33) else androidx.compose.ui.graphics.Color(0xFFFFFFFF)
    Box(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(bottom = 24.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visible = msg != null,
            enter = fadeIn(tween(180)) + slideInVertically(tween(180)) { it / 3 },
            exit = fadeOut(tween(160)),
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .clip(shape)
                    .background(bg, shape)
                    .border(0.5.dp, colors.edgeRing, shape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { },
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = msg.orEmpty(),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    style = TextStyle(
                        color = LiquidTheme.colors.text1,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        textAlign = TextAlign.Center,
                        letterSpacing = 0.sp,
                        lineHeightStyle = LiquidLineHeightStyle,
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
