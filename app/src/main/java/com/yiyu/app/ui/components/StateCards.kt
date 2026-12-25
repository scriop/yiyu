package com.yiyu.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle

@Composable
fun AccentTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LiquidTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(colors.accent, RoundedCornerShape(percent = 50))
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 20.dp)
            .heightIn(min = 44.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = text,
            style = TextStyle(color = androidx.compose.ui.graphics.Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
        )
    }
}

@Composable
fun ErrorRetryCard(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LiquidTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .glassCard(26.dp)
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicText(
            text = message,
            style = TextStyle(color = colors.text2, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
        )
        Spacer(Modifier.height(14.dp))
        AccentTextButton(text = "重试", onClick = onRetry)
    }
}

@Composable
fun FeedSkeletonCard() {
    val colors = LiquidTheme.colors
    val ph = colors.innerFillStrong
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(18.dp)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 76.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Box(Modifier.fillMaxWidth(0.88f).height(15.dp).clip(RoundedCornerShape(4.dp)).background(ph))
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth(0.64f).height(14.dp).clip(RoundedCornerShape(4.dp)).background(ph))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.width(40.dp).height(12.dp).clip(RoundedCornerShape(4.dp)).background(ph))
                Box(Modifier.width(36.dp).height(12.dp).clip(RoundedCornerShape(4.dp)).background(ph))
            }
        }
        Box(Modifier.size(width = 100.dp, height = 76.dp).clip(RoundedCornerShape(10.dp)).background(ph))
    }
}

@Composable
fun MatchSkeletonCard() {
    val colors = LiquidTheme.colors
    val ph = colors.innerFillStrong
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(20.dp)
            .padding(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.width(80.dp).height(26.dp).clip(RoundedCornerShape(8.dp)).background(ph))
            Box(Modifier.width(60.dp).height(24.dp).clip(RoundedCornerShape(8.dp)).background(ph))
            Box(Modifier.width(80.dp).height(26.dp).clip(RoundedCornerShape(8.dp)).background(ph))
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.width(120.dp).height(12.dp).clip(RoundedCornerShape(4.dp)).background(ph))
    }
}
