package com.yiyu.app.ui.liquidglass

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.core.view.WindowCompat
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.yiyu.app.R
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class AccentPreset(val label: String, val color: Color, val hexLong: Long)

val AccentPresets = listOf(
    AccentPreset("珊瑚红", Color(0xFFF04444), 0xFFF04444L),
    AccentPreset("苹果蓝", Color(0xFF0A84FF), 0xFF0A84FFL),
    AccentPreset("极光紫", Color(0xFF7D4DFF), 0xFF7D4DFFL),
    AccentPreset("翡翠绿", Color(0xFF00A67D), 0xFF00A67DL),
    AccentPreset("琥珀橙", Color(0xFFE68A00), 0xFFE68A00L),
)

val GlassLookLevels = listOf("超清", "清透", "默认", "柔润", "全着色")

data class LiquidGlassColors(
    val isDark: Boolean,
    val accent: Color,
    val accentText: Color,
    val accentSoft: Color,
    val accentBorder: Color,
    val bgBase: Color,
    val text1: Color,
    val text2: Color,
    val text3: Color,
    val tabLabel: Color,
    val l1Bg: Color,
    val l2Bg: Color,
    val l3Fill: Color,
    val segTrack: Color,
    val segLensFill: Color,
    val innerFill: Color,
    val innerFillStrong: Color,
    val hairline: Color,
    val rimHi: Color,
    val edgeRing: Color,
    val bottomShade: Color,
    val topScrim: Color,
    val gold: Color,
    val awayBlue: Color,
    val drawBarGrey: Color,
    val badgeRed: Color,
    val cardBlurDp: Dp,
    val glassLevel: Int,
    val accentFill: Color = accent,
) {
    val l1Sheen: Brush
        get() = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isDark) 0.05f else 0.16f),
                Color.White.copy(alpha = 0.02f),
                Color.White.copy(alpha = if (isDark) 0.04f else 0.06f),
            ),
        )
}

fun buildLiquidColors(dark: Boolean, accentIndex: Int, glassLevel: Int): LiquidGlassColors {
    val accent = AccentPresets.getOrElse(accentIndex) { AccentPresets[0] }.color
    val accentText = Color(AccentTextColors.forAccent(dark, accentIndex))
    val accentFill = Color(AccentFillColors.forAccent(accentIndex))
    val level = glassLevel.coerceIn(0, 4)
    val l1AlphaLight = floatArrayOf(0.80f, 0.88f, 0.96f, 0.98f, 1.0f)[level]
    val l1AlphaDark = floatArrayOf(0.52f, 0.66f, 0.80f, 0.90f, 0.97f)[level]
    val l1Blurs = floatArrayOf(0f, 0f, 0f, 0f, 0f)
    val l2AlphaLight = floatArrayOf(0.62f, 0.70f, 0.78f, 0.88f, 0.95f)[level]
    val l2AlphaDark = floatArrayOf(0.45f, 0.52f, 0.60f, 0.70f, 0.80f)[level]

    return if (!dark) {
        LiquidGlassColors(
            isDark = false,
            accent = accent,
            accentText = accentText,
            accentSoft = accent.copy(alpha = 0.13f),
            accentBorder = accent.copy(alpha = 0.26f),
            bgBase = Color(0xFFF2F2F7),
            text1 = Color(0xFF10141F),
            text2 = Color(0xFF5A6069),
            text3 = Color(0xFF616975),
            tabLabel = Color(0xFF1A1A1A),
            l1Bg = Color.White.copy(alpha = l1AlphaLight),
            l2Bg = Color.White.copy(alpha = l2AlphaLight),
            l3Fill = Color(0xFF787880).copy(alpha = 0.16f),
            segTrack = Color(118, 118, 128).copy(alpha = 0.10f),
            segLensFill = Color.White.copy(alpha = 0.88f),
            innerFill = Color(0xFFF4F6F9),
            innerFillStrong = Color(0xFFEFF2F7),
            hairline = Color(0xFFE8ECF1),
            rimHi = Color.White.copy(alpha = 0.96f),
            edgeRing = Color(0xFFCFD8E4),
            bottomShade = Color(20, 28, 50).copy(alpha = 0.07f),
            topScrim = Color(0xFFF2F2F7),
            gold = Color(0xFFC98A00),
            awayBlue = Color(0xFF0A84FF),
            drawBarGrey = Color(120, 128, 150).copy(alpha = 0.35f),
            badgeRed = Color(0xFFFF3B30),
            cardBlurDp = l1Blurs[level].dp,
            glassLevel = level,
            accentFill = accentFill,
        )
    } else {
        LiquidGlassColors(
            isDark = true,
            accent = accent,
            accentText = accentText,
            accentSoft = accent.copy(alpha = 0.16f),
            accentBorder = accent.copy(alpha = 0.30f),
            bgBase = Color(0xFF111418),
            text1 = Color(0xFFF4F6FC),
            text2 = Color(0xFFA6ACB6),
            text3 = Color(0xFF8A929E),
            tabLabel = Color(0xFFEDEDED),
            l1Bg = Color(0xFF1A1D22).copy(alpha = l1AlphaDark),
            l2Bg = Color(0xFF1A1D22).copy(alpha = l2AlphaDark),
            l3Fill = Color(0xFF787880).copy(alpha = 0.32f),
            segTrack = Color(118, 118, 128).copy(alpha = 0.22f),
            segLensFill = Color.White.copy(alpha = 0.24f),
            innerFill = Color(0xFF24272D),
            innerFillStrong = Color(0xFF2C3037),
            hairline = Color(0xFF2B3036),
            rimHi = Color.White.copy(alpha = 0.26f),
            edgeRing = Color(0xFF2A2F37),
            bottomShade = Color.Black.copy(alpha = 0.45f),
            topScrim = Color(0xFF111418),
            gold = Color(0xFFE6B450),
            awayBlue = Color(0xFF0A84FF),
            drawBarGrey = Color(120, 128, 150).copy(alpha = 0.45f),
            badgeRed = Color(0xFFFF3B30),
            cardBlurDp = l1Blurs[level].dp,
            glassLevel = level,
            accentFill = accentFill,
        )
    }
}

val LocalLiquidColors = staticCompositionLocalOf { buildLiquidColors(false, 0, 2) }
val LocalContentBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }
val LocalChromeBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }
val LocalMotionReduced = staticCompositionLocalOf { false }
val LocalHapticsEnabled = staticCompositionLocalOf { true }

object LiquidTheme {
    val colors: LiquidGlassColors
        @Composable get() = LocalLiquidColors.current
}

val LiquidLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
    mode = LineHeightStyle.Mode.Minimum,
)

@Composable
fun LiquidGlassTheme(
    themeMode: String,
    accentIndex: Int,
    glassLevel: Int,
    motionReduced: Boolean = false,
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }
    val colors = buildLiquidColors(dark, accentIndex, glassLevel)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            val window = activity.window ?: return@SideEffect
            window.setBackgroundDrawableResource(if (dark) R.color.window_bg_dark else R.color.window_bg_light)
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
            if (Build.VERSION.SDK_INT >= 29) {
                window.isNavigationBarContrastEnforced = false
                window.isStatusBarContrastEnforced = false
            }
        }
    }
    CompositionLocalProvider(
        LocalLiquidColors provides colors,
        LocalMotionReduced provides motionReduced,
        LocalHapticsEnabled provides hapticsEnabled,
        content = content,
    )
}
