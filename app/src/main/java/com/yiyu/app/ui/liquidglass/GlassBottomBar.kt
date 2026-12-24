package com.yiyu.app.ui.liquidglass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import com.yiyu.app.ui.components.AppIcon
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle

data class BottomTabSpec(val label: String, val iconPath: String)

@Composable
fun GlassBottomBar(
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    tabs: List<BottomTabSpec>,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalChromeBackdrop.current,
    reduceMotion: Boolean = false,
    position: (() -> Float)? = null,
) {
    val colors = LiquidTheme.colors
    val density = LocalDensity.current
    val capsuleShape = remember { Capsule() }
    val lensState = rememberLiquidLensBarState(
        selectedIndex = selectedIndex,
        count = tabs.size,
        reduceMotion = reduceMotion,
        position = position,
    )
    val tabsBackdrop = rememberLayerBackdrop()
    val emptyBackdrop = rememberLayerBackdrop()
    val lensBackdrop = rememberCombinedBackdrop(backdrop ?: emptyBackdrop, tabsBackdrop)

    val barBlurPx = with(density) { 14.dp.toPx() }
    val barLensHPx = with(density) { 20.dp.toPx() }
    val barLensAPx = with(density) { 24.dp.toPx() }
    val tabBlurPx = with(density) { 8.dp.toPx() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(62.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        val wPx = constraints.maxWidth.toFloat()
        val padPx = with(density) { 4.dp.toPx() }
        val itemWPx = (wPx - 2f * padPx) / tabs.size.coerceAtLeast(1)
        val lensH = 54.dp

        Row(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (backdrop != null) {
                        Modifier.drawBackdrop(
                            backdrop = backdrop,
                            shape = { capsuleShape },
                            effects = {
                                vibrancy()
                                blur(barBlurPx)
                                lens(barLensHPx, barLensAPx, chromaticAberration = false)
                            },
                            layerBlock = {
                                val bs = 1f + 0.025f * lensState.pressProgress
                                scaleX = bs
                                scaleY = bs
                            },
                            highlight = {
                                Highlight.Default.copy(alpha = if (colors.isDark) 0.42f else 0.62f)
                            },
                            shadow = {
                                Shadow(radius = 16.dp, alpha = if (colors.isDark) 0.30f else 0.10f)
                            },
                            innerShadow = {
                                InnerShadow(radius = 2.dp, alpha = if (colors.isDark) 0.16f else 0.05f)
                            },
                            onDrawSurface = { drawRect(color = colors.l2Bg) },
                        )
                    } else {
                        Modifier.background(color = colors.l2Bg, shape = capsuleShape)
                    },
                )
                .height(62.dp)
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                val selected = index == lensState.localIndex
                val tint by animateColorAsState(
                    targetValue = if (selected) colors.accent else colors.tabLabel,
                    animationSpec = tween(150),
                    label = "tabTint",
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .semantics {
                            role = Role.Tab
                            this.selected = selected
                            onClick { onSelected(index); true }
                        },
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AppIcon(
                        pathData = tab.iconPath,
                        tint = tint,
                        size = 23.dp,
                        strokeWidth = 1.85f,
                    )
                    BasicText(
                        text = tab.label,
                        style = TextStyle(
                            color = tint,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 13.sp,
                            letterSpacing = 0.sp,
                            lineHeightStyle = LiquidLineHeightStyle,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .clearAndSetSemantics {}
                .alpha(0f)
                .layerBackdrop(tabsBackdrop)
                .then(
                    if (backdrop != null) {
                        Modifier.drawBackdrop(
                            backdrop = backdrop,
                            shape = { capsuleShape },
                            effects = {
                                vibrancy()
                                blur(tabBlurPx)
                            },
                            onDrawSurface = { drawRect(color = colors.l2Bg) },
                        )
                    } else {
                        Modifier.background(color = colors.l2Bg, shape = capsuleShape)
                    },
                )
                .height(lensH)
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                val iconTint = if (index == lensState.localIndex) colors.accent else colors.tabLabel
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AppIcon(
                        pathData = tab.iconPath,
                        tint = iconTint,
                        size = 23.dp,
                        strokeWidth = 1.85f,
                    )
                    BasicText(
                        text = tab.label,
                        style = TextStyle(
                            color = iconTint,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 13.sp,
                            letterSpacing = 0.sp,
                            lineHeightStyle = LiquidLineHeightStyle,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }

        Box(
            Modifier
                .align(Alignment.CenterStart)
                .padding(horizontal = 4.dp)
                .graphicsLayer {
                    translationX = lensState.currentVisualPos(position) * itemWPx
                }
                .drawBackdrop(
                    backdrop = lensBackdrop,
                    shape = { capsuleShape },
                    effects = {
                        val pc = lensState.pressProgress.coerceIn(0f, 1.2f)
                        lens(6.dp.toPx() * pc, 8.dp.toPx() * pc, chromaticAberration = false)
                    },
                    highlight = {
                        val pc = lensState.pressProgress.coerceIn(0f, 1f)
                        Highlight.Default.copy(alpha = (if (colors.isDark) 0.45f else 0.55f) + 0.45f * pc)
                    },
                    shadow = {
                        val pc = lensState.pressProgress.coerceIn(0f, 1f)
                        Shadow(radius = (4f + 8f * pc).dp, alpha = 0.10f + 0.12f * pc)
                    },
                    innerShadow = {
                        val pc = lensState.pressProgress.coerceIn(0f, 1f)
                        InnerShadow(radius = (8.dp * pc), alpha = 0.12f * pc)
                    },
                    layerBlock = {
                        val p = lensState.pressProgress
                        val s = 1f + 0.17f * p
                        scaleX = s
                        scaleY = s
                        val vx = (lensState.dragVelocity * 0.22f).coerceIn(-0.12f, 0.12f)
                        scaleX /= 1f - vx
                        scaleY *= 1f - vx * 0.5f
                    },
                    onDrawSurface = {
                        val pc = lensState.pressProgress.coerceIn(0f, 1f)
                        drawRect(
                            color = if (colors.isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f),
                            alpha = 1f - pc * 0.5f,
                        )
                    },
                )
                .height(lensH)
                .fillMaxWidth(1f / tabs.size.coerceAtLeast(1)),
        )

        Box(
            Modifier
                .matchParentSize()
                .liquidLensDrag(
                    state = lensState,
                    itemWidthPx = itemWPx,
                    padInsetPx = padPx,
                    count = tabs.size,
                    selectedIndex = selectedIndex,
                    positionProvider = position,
                    onCommit = onSelected,
                ),
        )
    }
}
