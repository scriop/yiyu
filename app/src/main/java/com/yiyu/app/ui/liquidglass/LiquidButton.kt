/*
 * Copyright (c) 2026
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 */

package com.yiyu.app.ui.liquidglass

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

@Composable
fun LiquidButton(
    onClick: () -> Unit,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    isInteractive: Boolean = true,
    tint: Color = Color.Unspecified,
    surfaceColor: Color = Color.Unspecified,
    height: Dp = 44.dp,
    horizontalPadding: Dp = 16.dp,
    content: @Composable RowScope.() -> Unit
) {
    val colors = LiquidTheme.colors
    val interactiveEnabled = isInteractive && !LocalMotionReduced.current
    val effectiveBackdrop = backdrop ?: LocalChromeBackdrop.current ?: LocalContentBackdrop.current
    val animationScope = rememberCoroutineScope()
    val interactiveHighlight = remember(animationScope) {
        InteractiveHighlight(animationScope = animationScope)
    }
    val defaultSurface = colors.l2Bg
    val blurPx = with(androidx.compose.ui.platform.LocalDensity.current) { GlassSpec.chromeBlurDp.toPx() }
    val lensH = with(androidx.compose.ui.platform.LocalDensity.current) { GlassSpec.chromeLensHDp.toPx() }
    val lensA = with(androidx.compose.ui.platform.LocalDensity.current) { GlassSpec.chromeLensADp.toPx() }
    val minPressScale = with(androidx.compose.ui.platform.LocalDensity.current) { 4.dp.toPx() }

    val baseModifier = if (effectiveBackdrop != null) {
        modifier.drawBackdrop(
            backdrop = effectiveBackdrop, shape = { Capsule() },
            effects = {
                vibrancy(); blur(blurPx)
                lens(lensH, lensA, chromaticAberration = false)
            },
            layerBlock = if (interactiveEnabled) {
                {
                    val w = size.width; val h = size.height
                    val p = interactiveHighlight.pressProgress
                    val scale = lerp(1f, 1f + minPressScale / h, p)
                    val maxOff = size.minDimension; val initDeriv = 0.05f; val off = interactiveHighlight.offset
                    translationX = maxOff * tanh(initDeriv * off.x / maxOff)
                    translationY = maxOff * tanh(initDeriv * off.y / maxOff)
                    val maxDrag = minPressScale / h; val angle = atan2(off.y, off.x)
                    scaleX = scale + maxDrag * abs(cos(angle) * off.x / size.maxDimension) * (w / h).fastCoerceAtMost(1f)
                    scaleY = scale + maxDrag * abs(sin(angle) * off.y / size.maxDimension) * (h / w).fastCoerceAtMost(1f)
                }
            } else { null },
            highlight = {
                val p = interactiveHighlight.pressProgress
                Highlight.Default.copy(alpha = 0.35f + 0.35f * p)
            },
            shadow = {
                val p = interactiveHighlight.pressProgress
                Shadow(radius = 10.dp, alpha = (if (colors.isDark) 0.25f else 0.13f) + 0.2f * p)
            },
            innerShadow = {
                val p = interactiveHighlight.pressProgress
                InnerShadow(radius = 4.dp + 8.dp * p, alpha = 0.1f + 0.2f * p)
            },
            onDrawSurface = {
                if (tint.isSpecified) {
                    drawRect(tint, blendMode = BlendMode.Hue)
                    drawRect(tint.copy(alpha = 0.75f))
                }
                drawRect(if (surfaceColor.isSpecified) surfaceColor else defaultSurface)
            }
        ).border(0.5.dp, GlassSpec.ringColor(colors.isDark), Capsule())
    } else {
        modifier.solidGlassButton(Capsule(), surfaceColor.takeIf { it.isSpecified })
    }

    Row(
        modifier = baseModifier
            .clickable(
                interactionSource = null,
                indication = if (interactiveEnabled) null else LocalIndication.current,
                role = Role.Button, onClick = onClick
            )
            .then(
                if (interactiveEnabled) {
                    Modifier.then(interactiveHighlight.modifier).then(interactiveHighlight.gestureModifier)
                } else { Modifier }
            )
            .height(height)
            .then(if (horizontalPadding > 0.dp) Modifier.padding(horizontal = horizontalPadding) else Modifier),
        horizontalArrangement = Arrangement.spacedBy(8f.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically, content = content
    )
}

@Composable
fun LiquidIconButton(
    onClick: () -> Unit,
    backdrop: Backdrop? = LocalChromeBackdrop.current ?: LocalContentBackdrop.current,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    LiquidButton(
        onClick = onClick,
        backdrop = backdrop,
        modifier = modifier
            .size(44.dp)
            .then(if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier),
        horizontalPadding = 0.dp,
        content = { icon() },
    )
}
