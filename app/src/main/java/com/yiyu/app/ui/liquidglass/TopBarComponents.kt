package com.yiyu.app.ui.liquidglass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawPlainBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.isRenderEffectSupported
import com.kyant.shapes.Capsule
import com.yiyu.app.ui.components.AppIcon
import kotlin.math.roundToInt
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle

@Composable
fun TopBarIconButton(
    iconPath: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalChromeBackdrop.current ?: LocalContentBackdrop.current,
) {
    LiquidIconButton(
        onClick = onClick,
        backdrop = backdrop,
        modifier = modifier,
        contentDescription = contentDescription,
        icon = {
            AppIcon(
                pathData = iconPath,
                tint = LiquidTheme.colors.text1,
                size = 20.dp,
                strokeWidth = 1.9f,
            )
        },
    )
}

@Composable
fun GlassTitlePill(
    title: String,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalChromeBackdrop.current ?: LocalContentBackdrop.current,
    onClick: (() -> Unit)? = null,
) {
    val colors = LiquidTheme.colors
    Box(
        modifier = modifier
            .height(44.dp)
            .glassCapsule(backdrop = backdrop)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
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
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun GlassCapsuleIconGroup(
    icons: List<Triple<String, String, () -> Unit>>,
    modifier: Modifier = Modifier,
) {
    val colors = LiquidTheme.colors
    Row(
        modifier = modifier
            .height(44.dp)
            .glassCapsule(backdrop = LocalChromeBackdrop.current ?: LocalContentBackdrop.current)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for ((path, label, action) in icons) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 10.dp)
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        role = Role.Button,
                        onClick = action,
                    )
                    .height(36.dp),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(pathData = path, tint = colors.text1, size = 20.dp, strokeWidth = 1.85f)
            }
        }
    }
}

val LocalTopBarBackdrop = staticCompositionLocalOf<Backdrop?> { null }

@Composable
fun TopSoftScrim(
    solidBelowStatusBar: Dp,
    fadeBelowStatusBar: Dp,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
    recordTo: LayerBackdrop? = null,
) {
    val bg = LiquidTheme.colors.bgBase
    val density = LocalDensity.current
    val topInsetPx = WindowInsets.statusBars.getTop(density)
    val solidPx = topInsetPx + with(density) { solidBelowStatusBar.toPx() }
    val fadePx = (topInsetPx + with(density) { fadeBelowStatusBar.toPx() }).coerceAtLeast(solidPx + 1f)
    val stop = (solidPx / fadePx).coerceIn(0f, 0.999f)
    val midStop = (stop + (1f - stop) * 0.45f).coerceIn(stop, 0.999f)
    val totalDp = with(density) { fadePx.toDp() }
    val blurEnabled = backdrop != null && isRenderEffectSupported()
    val blurPx = with(density) { 12.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(totalDp)
            .then(if (recordTo != null && blurEnabled) Modifier.layerBackdrop(recordTo) else Modifier),
    ) {
        val sourceBackdrop = backdrop
        if (blurEnabled && sourceBackdrop != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalDp)
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0f to Color.White,
                                    stop to Color.White,
                                    1f to Color.Transparent,
                                ),
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                    .drawPlainBackdrop(
                        backdrop = sourceBackdrop,
                        shape = { RectangleShape },
                        effects = {
                            vibrancy()
                            blur(blurPx)
                        },
                    ),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalDp)
                .background(
                    brush = Brush.verticalGradient(
                        colorStops = if (blurEnabled) {
                            arrayOf(
                                0f to bg.copy(alpha = 0.94f),
                                stop to bg.copy(alpha = 0.88f),
                                midStop to bg.copy(alpha = 0.55f),
                                1f to bg.copy(alpha = 0f),
                            )
                        } else {
                            arrayOf(
                                0f to bg,
                                stop to bg,
                                1f to bg.copy(alpha = 0f),
                            )
                        },
                    ),
                ),
        )
    }
}

@Composable
fun UnifiedTopChrome(
    backdrop: Backdrop?,
    solidBelowStatusBar: Dp = 56.dp,
    fadeBelowStatusBar: Dp = 76.dp,
    modifier: Modifier = Modifier,
    content: @Composable (topBarBackdrop: LayerBackdrop?) -> Unit,
) {
    val topBarBackdrop = rememberLayerBackdrop()
    val blurSupported = backdrop != null && isRenderEffectSupported()
    Box(modifier = modifier.fillMaxWidth()) {
        TopSoftScrim(
            solidBelowStatusBar = solidBelowStatusBar,
            fadeBelowStatusBar = fadeBelowStatusBar,
            backdrop = backdrop,
            recordTo = if (blurSupported) topBarBackdrop else null,
        )
        CompositionLocalProvider(
            LocalTopBarBackdrop provides (if (blurSupported) topBarBackdrop else null),
        ) {
            content(if (blurSupported) topBarBackdrop else null)
        }
    }
}

@Composable
fun liquidBottomBarBottomPadding(): Dp {
    val density = LocalDensity.current
    return with(density) {
        val navBottomDp = WindowInsets.navigationBars.getBottom(this).toDp()
        val cutBottomDp = WindowInsets.displayCutout.getBottom(this).toDp()
        val reserved = maxOf(navBottomDp, cutBottomDp)
        if (reserved >= 30.dp) reserved + 12.dp else maxOf(20.dp, reserved)
    }
}

@Composable
fun BottomSoftScrim(
    solidAboveNavBar: Dp = 0.dp,
    fadeHeight: Dp = 40.dp,
    modifier: Modifier = Modifier,
) {
    val colors = LiquidTheme.colors
    val bg = colors.bgBase
    val totalDp = liquidBottomBarBottomPadding() + solidAboveNavBar + fadeHeight
    val peak = if (colors.isDark) 0.50f else 0.58f
    // 柔和过渡延伸到小白条前并在最底端透明，让小白条直接融在底色/内容上而不隔实色带
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(totalDp)
            .background(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0f to bg.copy(alpha = 0f),
                        0.42f to bg.copy(alpha = peak * 0.65f),
                        0.72f to bg.copy(alpha = peak),
                        1f to bg.copy(alpha = 0f),
                    ),
                ),
            ),
    )
}

internal fun Modifier.scheme1TrackCapsule(isDark: Boolean): Modifier {
    val trackBg = if (isDark) Color(0x38767680) else Color(0x24767680)
    val trackRing = if (isDark) Color(0x29FFFFFF) else Color(0x8CC4D0E2)
    return this
        .shadow(2.dp, Capsule(), ambientColor = Color(0x1F232A36), spotColor = Color(0x24232A36))
        .clip(Capsule())
        .background(trackBg, Capsule())
        .border(1.dp, trackRing, Capsule())
}

internal fun Modifier.scheme1Thumb(shape: Shape, isDark: Boolean, shadowDp: Dp): Modifier {
    val bg = if (isDark) Color(0xFF3C3C42) else Color(0xFFF9FAFD)
    val ring = if (isDark) Color(0x24FFFFFF) else Color(0xE6D5DCE6)
    return this
        .shadow(shadowDp, shape, ambientColor = Color(0x1A232A36), spotColor = Color(0x1F232A36))
        .clip(shape)
        .background(bg, shape)
        .border(1.dp, ring, shape)
}

@Composable
fun GlassChannelBar(
    items: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalChromeBackdrop.current ?: LocalContentBackdrop.current,
    reduceMotion: Boolean = LocalMotionReduced.current,
) {
    val colors = LiquidTheme.colors
    val density = LocalDensity.current
    val count = items.size.coerceAtLeast(1)
    val targetIdx = selectedIndex.coerceIn(0, count - 1)
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val slotAnim = remember { Animatable(targetIdx.toFloat(), Float.VectorConverter) }

    LaunchedEffect(selectedIndex, items.size, reduceMotion) {
        if (items.isEmpty()) return@LaunchedEffect
        if (reduceMotion) {
            slotAnim.snapTo(targetIdx.toFloat())
        } else {
            slotAnim.snapTo(slotAnim.value.coerceIn(0f, (count - 1).toFloat()))
            slotAnim.animateTo(targetIdx.toFloat(), tween(260, easing = FastOutSlowInEasing))
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp),
    ) {
        Box(
            Modifier
                .matchParentSize()
                .scheme1TrackCapsule(colors.isDark),
        )
        if (items.isNotEmpty()) {
            val trackW = maxWidth - 8.dp
            val slotW = trackW / count

            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .offset {
                        IntOffset(
                            with(density) { (4.dp + slotW * slotAnim.value).toPx() }.roundToInt(),
                            0,
                        )
                    }
                    .width(slotW)
                    .height(36.dp)
                    .scheme1Thumb(Capsule(), colors.isDark, shadowDp = 3.dp),
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(0.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEachIndexed { i, label ->
                    val active = i == targetIdx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .semantics(mergeDescendants = true) {
                                this.selected = active
                            }
                            .clip(Capsule())
                            .clickable(role = Role.Tab, onClick = { if (AppHapticLogic.shouldPlay(hapticsEnabled, i != targetIdx)) view.performHapticFeedback(AppHapticLogic.constantForSelection()); onSelected(i) }),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = label,
                            style = TextStyle(
                                color = if (active) colors.accentText else colors.text2,
                                fontSize = 14.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                lineHeight = 20.sp,
                                letterSpacing = 0.sp,
                                lineHeightStyle = LiquidLineHeightStyle,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MainTabHeaderBar(
    title: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    val colors = LiquidTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp)
            .height(56.dp),
    ) {
        BasicText(
            text = title,
            modifier = Modifier.align(Alignment.CenterStart),
            style = TextStyle(
                color = colors.text1,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 30.sp,
                letterSpacing = 0.sp,
                lineHeightStyle = LiquidLineHeightStyle,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (action != null) {
            Box(
                modifier = Modifier.align(Alignment.CenterEnd),
                contentAlignment = Alignment.Center,
            ) {
                action()
            }
        }
    }
}
