package com.yiyu.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme

fun LiquidDialogOverlayColor(dark: Boolean): Color =
    if (dark) Color(0xFF121212).copy(alpha = 0.56f) else Color(0xFF29293A).copy(alpha = 0.23f)

@Composable
fun LiquidDialogPanel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LiquidTheme.colors
    val shape = RoundedCornerShape(34.dp)
    val bg = if (colors.isDark) Color(0xF21A1D22) else Color(0xF5FFFFFF)
    Column(
        modifier = modifier
            .clip(shape)
            .background(bg, shape)
            .border(0.5.dp, colors.edgeRing, shape),
        content = content,
    )
}

@Composable
fun LiquidDialogButton(
    text: String,
    primary: Boolean,
    destructive: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LiquidTheme.colors
    val bg = when {
        primary -> colors.accentFill
        else -> if (colors.isDark) Color(0xFF767680).copy(alpha = 0.24f) else Color(0xFF767680).copy(alpha = 0.12f)
    }
    val fg = when {
        primary -> Color.White
        destructive -> colors.accentText
        else -> colors.text1
    }
    val weight = when {
        primary -> FontWeight.SemiBold
        else -> FontWeight.Medium
    }
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(bg)
            .liquidButtonPress(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = text,
            style = TextStyle(
                color = fg,
                fontSize = 17.sp,
                fontWeight = weight,
                lineHeight = 22.sp,
                textAlign = TextAlign.Center,
                letterSpacing = 0.sp,
                lineHeightStyle = LiquidLineHeightStyle,
            ),
            maxLines = 1,
            softWrap = false,
        )
    }
}
