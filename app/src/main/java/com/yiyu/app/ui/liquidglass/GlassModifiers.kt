package com.yiyu.app.ui.liquidglass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle

internal object GlassSpec {
    val chromeBlurDp: Dp = 14.dp
    val chromeLensHDp: Dp = 10.dp
    val chromeLensADp: Dp = 20.dp

    val buttonRingLight = Color(0xFFC4D0E2)
    val buttonRingDark = Color.White.copy(alpha = 0.20f)

    fun ringColor(dark: Boolean): Color =
        if (dark) Color.White.copy(alpha = 0.16f) else Color(0xFFC4D0E2)

    fun buttonRingColor(dark: Boolean) = if (dark) buttonRingDark else buttonRingLight
}

// iOS 27 Regular - Small 外阴影与外环的非采样等价实现：柔落影 + 实底 + 1dp 外环。
@Composable
fun Modifier.solidGlassButton(shape: Shape = Capsule(), fillColor: Color? = null): Modifier {
    val colors = LiquidTheme.colors
    val dark = colors.isDark
    val bg = fillColor ?: if (dark) Color(0xFF24272D) else Color(0xFFF9FAFD)
    val shadowColor = if (dark) Color.Black else Color(0xFF7384A3)
    return this
        .shadow(
            elevation = 2.dp,
            shape = shape,
            clip = true,
            ambientColor = shadowColor,
            spotColor = shadowColor,
        )
        .background(color = bg, shape = shape)
        .border(width = 1.dp, color = GlassSpec.buttonRingColor(dark), shape = shape)
}

@Composable
fun Modifier.tintedGlassButton(shape: Shape = Capsule()): Modifier {
    val colors = LiquidTheme.colors
    val ring = if (colors.isDark) colors.accent.copy(alpha = 0.42f) else colors.accent.copy(alpha = 0.32f)
    return this
        .clip(shape)
        .background(color = colors.accentSoft, shape = shape)
        .border(width = 1.dp, color = ring, shape = shape)
}

@Composable
fun Modifier.glassCard(cornerRadius: Dp = 26.dp): Modifier {
    val colors = LiquidTheme.colors
    val clipShape = RoundedCornerShape(cornerRadius)
    return this
        .background(color = colors.l1Bg, shape = clipShape)
        .background(brush = colors.l1Sheen, shape = clipShape)
        .border(width = 0.5.dp, color = colors.edgeRing, shape = clipShape)
}

@Composable
fun Modifier.glassCapsule(
    backdrop: Backdrop? = LocalChromeBackdrop.current ?: LocalContentBackdrop.current,
    withLens: Boolean = false,
    surfaceAlphaBoost: Float = 0f,
): Modifier {
    val colors = LiquidTheme.colors
    val shape = remember { Capsule() }
    if (backdrop == null) {
        return this.solidGlassButton(shape)
    }
    val density = LocalDensity.current
    val blurPx = with(density) { GlassSpec.chromeBlurDp.toPx() }
    val lensHPx = with(density) { (if (withLens) GlassSpec.chromeLensHDp * 1.5f else GlassSpec.chromeLensHDp).toPx() }
    val lensAPx = with(density) { GlassSpec.chromeLensADp.toPx() }
    val surface = colors.l2Bg.let {
        if (surfaceAlphaBoost == 0f) it else it.copy(alpha = (it.alpha + surfaceAlphaBoost).coerceAtMost(0.92f))
    }
    val ring = GlassSpec.ringColor(colors.isDark)
    val dark = colors.isDark

    return this
        .drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                blur(blurPx)
                lens(lensHPx, lensAPx, chromaticAberration = false)
            },
            highlight = {
                Highlight.Default.copy(alpha = if (dark) 0.4f else 0.5f)
            },
            shadow = {
                Shadow(radius = 10.dp, alpha = if (dark) 0.25f else 0.12f)
            },
            innerShadow = {
                InnerShadow(radius = 4.dp, alpha = if (dark) 0.12f else 0.08f)
            },
            onDrawSurface = {
                drawRect(color = surface)
            },
        )
        .border(width = 0.5.dp, color = ring, shape = shape)
}

@Composable
fun Modifier.glassRoundedChrome(
    cornerRadius: Dp,
    backdrop: Backdrop?,
): Modifier {
    val colors = LiquidTheme.colors
    val kyShape = remember(cornerRadius) { RoundedRectangle(cornerRadius) }
    val clipShape = RoundedCornerShape(cornerRadius)
    val density = LocalDensity.current
    val blurPx = with(density) { GlassSpec.chromeBlurDp.toPx() }
    val ring = GlassSpec.ringColor(colors.isDark)
    if (backdrop == null) {
        return this.solidGlassButton(clipShape)
    }
    return this.drawBackdrop(
        backdrop = backdrop,
        shape = { kyShape },
        effects = {
            vibrancy()
            blur(blurPx)
        },
        highlight = {
            Highlight.Default.copy(alpha = if (colors.isDark) 0.45f else 0.55f)
        },
        shadow = { Shadow(radius = 12.dp, alpha = if (colors.isDark) 0.26f else 0.11f) },
        innerShadow = {
            InnerShadow(radius = 2.dp, alpha = if (colors.isDark) 0.2f else 0.05f)
        },
        onDrawSurface = { drawRect(color = colors.l2Bg) },
    ).border(width = 0.5.dp, color = ring, shape = clipShape)
}

@Composable
fun Modifier.liquidLensGlass(
    backdrop: Backdrop?,
    fillColor: Color,
    pressProgress: Float = 0f,
    velocity: Float = 0f,
    expandScaleX: Float = 0.10f,
    expandScaleY: Float = 0.18f,
    blurDp: Dp = 4.dp,
): Modifier {
    val colors = LiquidTheme.colors
    val shape = remember { Capsule() }
    val density = LocalDensity.current
    val blurBase = with(density) { blurDp.toPx() }
    val blurStep = with(density) { if (blurDp > 0.dp) 2.dp.toPx() else 0f }
    val lensHBase = with(density) { 8.dp.toPx() }
    val lensHStep = with(density) { 3.dp.toPx() }
    val lensABase = with(density) { 14.dp.toPx() }
    val lensAStep = with(density) { 6.dp.toPx() }
    val shadowRBase = with(density) { 8.dp.toPx() }
    val shadowRStep = with(density) { 8.dp.toPx() }
    val innerRBase = with(density) { 2.dp.toPx() }
    val innerRStep = with(density) { 6.dp.toPx() }
    val dark = colors.isDark
    val motionReduced = LocalMotionReduced.current

    if (backdrop == null) {
        return this
            .graphicsLayer {
                if (motionReduced) return@graphicsLayer
                val vx = (velocity * 0.22f).coerceIn(-0.10f, 0.10f)
                scaleX = (1f + expandScaleX * pressProgress) / (1f - vx)
                scaleY = (1f + expandScaleY * pressProgress) * (1f - vx * 0.5f)
            }
            .background(color = fillColor, shape = shape)
    }
    return this.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            val pc = pressProgress.coerceIn(0f, 1.2f)
            vibrancy()
            if (blurBase + blurStep * pc > 0.01f) blur(blurBase + blurStep * pc)
            lens(lensHBase + lensHStep * pc, lensABase + lensAStep * pc, chromaticAberration = false)
        },
        highlight = {
            val pc = pressProgress.coerceIn(0f, 1.2f)
            Highlight.Default.copy(alpha = ((if (dark) 0.62f else 0.85f) + 0.15f * pc).coerceAtMost(1f))
        },
        shadow = {
            val pc = pressProgress.coerceIn(0f, 1.2f)
            Shadow(radius = with(density) { (shadowRBase + shadowRStep * pc).toDp() }, alpha = (if (dark) 0.28f else 0.12f) + 0.12f * pc)
        },
        innerShadow = {
            val pc = pressProgress.coerceIn(0f, 1.2f)
            InnerShadow(radius = with(density) { (innerRBase + innerRStep * pc).toDp() }, alpha = (if (dark) 0.18f else 0.06f) + 0.08f * pc)
        },
        layerBlock = {
            if (!motionReduced) {
                val vx = (velocity * 0.22f).coerceIn(-0.10f, 0.10f)
                scaleX = (1f + expandScaleX * pressProgress) / (1f - vx)
                scaleY = (1f + expandScaleY * pressProgress) * (1f - vx * 0.5f)
            }
        },
        onDrawSurface = {
            val pc = pressProgress.coerceIn(0f, 1f)
            drawRect(color = fillColor, alpha = (1f - 0.5f * pc).coerceIn(0.35f, 1f))
            if (pc > 0f) drawRect(color = Color.White.copy(alpha = (if (dark) 0.05f else 0.12f) * pc))
        },
    )
}
