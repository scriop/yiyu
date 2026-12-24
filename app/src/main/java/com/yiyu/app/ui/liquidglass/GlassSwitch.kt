package com.yiyu.app.ui.liquidglass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val frac by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 420f),
        label = "switch",
    )
    val colors = LiquidTheme.colors
    val trackColor = if (checked) colors.accent else Color(120, 128, 150).copy(alpha = 0.28f)

    Box(
        modifier = modifier
            .size(width = 50.dp, height = 30.dp)
            .clickable(
                interactionSource = null,
                indication = null,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) },
            )
            .background(color = trackColor, shape = RoundedCornerShape(percent = 50)),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(x = (2.dp.toPx() + frac * 20.dp.toPx()).toInt(), y = 0)
                }
                .size(26.dp)
                .shadow(elevation = 3.dp, shape = CircleShape)
                .background(color = Color.White, shape = CircleShape),
        )
    }
}
