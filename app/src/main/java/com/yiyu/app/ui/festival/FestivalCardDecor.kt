package com.yiyu.app.ui.festival

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yiyu.app.data.FestivalTheme
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

private const val TAU_D = PI * 2.0
private val TAU_F = TAU_D.toFloat()
private const val LOOP_MS = 4000L

private fun mulberry32(seed: Int): () -> Double {
    var a = seed
    return {
        a += 0x6D2B79F5
        var t = a
        t = (t xor (t ushr 15)) * (t or 1)
        t = (t + ((t xor (t ushr 7)) * (t or 61))) xor t
        ((t xor (t ushr 14)).toLong() and 0xFFFFFFFFL).toDouble() / 4294967296.0
    }
}

internal class FestParticle(
    val fx: Float,
    val fy: Float,
    val r: Float,
    val amp: Float,
    val phase: Float,
    val cycles: Int,
    val swayMul: Int,
    val colIdx: Int,
    val rot: Float,
    val alpha: Float,
    val maxR: Float,
)

private fun buildParticles(seed: Int, themeKey: String): List<FestParticle> {
    val rnd = mulberry32(seed * 977 + themeKey.length * 31)
    return List(26) {
        FestParticle(
            fx = rnd().toFloat(),
            fy = rnd().toFloat(),
            r = (1.1 + rnd() * 1.5).toFloat(),
            amp = (4.0 + rnd() * 7.0).toFloat(),
            phase = (rnd() * TAU_D).toFloat(),
            cycles = if (rnd() > 0.7) 2 else 1,
            swayMul = if (rnd() > 0.5) 1 else 2,
            colIdx = (rnd() * 3).toInt().coerceIn(0, 2),
            rot = (rnd() * TAU_D).toFloat(),
            alpha = (0.25 + rnd() * 0.35).toFloat(),
            maxR = (20.0 + rnd() * 9.0).toFloat(),
        )
    }
}

private data class TopConfetti(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val angle: Float,
    val colorIdx: Int,
)

private object FestArt {
    private fun p(d: String): Path = PathParser().parsePathString(d).toPath(Path())

    val santaBody = p("M8,25 C9,12 22,3 38,6 C32,11 30,18 33,25 Z")
    val santaShade = p("M22,10 C27,9 33,8 38,6 C32,11 30,18 33,25 L24,25 C24,18 23,14 22,10 Z")
    val santaBrush = Brush.verticalGradient(listOf(Color(0xFFFF5A4E), Color(0xFFD42224)), startY = 3f, endY = 25f)
    val santaBodyStroke = Stroke(width = 1f)
    val ringBorderGray = Color(0xFFD5DCE8)
    val stroke12 = Stroke(width = 1.2f)
    val stroke1 = Stroke(width = 1f)
    val stroke09 = Stroke(width = 0.9f)
    val stroke09Round = Stroke(width = 0.9f, cap = StrokeCap.Round)
    val stroke17 = Stroke(width = 1.7f)

    val phatCone = p("M5,26 L17,3 Q18.5,0.5 20,3 L28,26 Z")
    val phatBrush = Brush.verticalGradient(listOf(Color(0xFFF8DC8A), Color(0xFFE0AC3A)), startY = 0f, endY = 26f)
    val phatStripe1 = p("M0,14 L32,6 L32,11 L0,19 Z")
    val phatStripe2 = p("M0,22 L32,14 L32,18 L0,26 Z")
    val blueStripe = Color(0xFF2F7CF6)
    val coneRim = Color(0xFFB9871E).copy(alpha = 0.6f)

    val pumpkinStem = p("M10,4 C10,1.5 13,1.5 13.5,3 L12,5.5")
    val pumpkinEyeL = p("M6.8,9.5 L9,12 L5.5,12 Z")
    val pumpkinEyeR = p("M15.2,9.5 L16.5,12 L13,12 Z")
    val pumpkinMouth = p("M6.5,14 L8.5,15.6 L10,14.5 L11.8,15.6 L14.5,14 L14,16.6 L8,16.6 Z")
    val stemStroke = Stroke(width = 0.8f)

    val stroke13Brown = Stroke(width = 1.3f)
    val stroke09Brown = Stroke(width = 0.9f)
    val mooncakeDash = PathEffect.dashPathEffect(floatArrayOf(2.2f, 1.3f), 0f)
    val dashStroke = Stroke(width = 1.2f, pathEffect = mooncakeDash)

    val snowFill = p("M0,0 L360,0 L360,4 C342,4 338,10 320,9 C300,8 296,5 274,6 C252,7 248,11 228,10 C208,9 204,6 182,7 C160,8 156,11 136,10 C114,9 110,5 90,6 C68,7 62,10 42,9 C22,8 14,6 0,7 Z")
    val snowStrokePath = p("M0,7 C14,6 22,8 42,9 C62,10 68,7 90,6 C110,5 114,9 136,10 C156,11 160,8 182,7 C204,6 208,9 228,10 C248,11 252,7 274,6 C296,5 300,8 320,9 C338,10 342,4 360,4")
    val snowStroke1 = Stroke(width = 1f)

    val bracketPath = p("M1.5,12 L1.5,6 Q1.5,1.5 6,1.5 L17,1.5")
    val bracketStroke = Stroke(width = 1.5f, cap = StrokeCap.Round)

    val batStar1 = p("M23,1 L23.8,4.2 L27,5 L23.8,5.8 L23,9 L22.2,5.8 L19,5 L22.2,4.2 Z")
    val batStar2 = p("M65,1 L65.8,4.2 L69,5 L65.8,5.8 L65,9 L64.2,5.8 L61,5 L64.2,4.2 Z")
    val batTopBody = p("M44,4 L42.6,1 L41.6,3.2 C37.5,0.6 32.5,2.2 28.5,0.4 C30,5.2 33.5,8.5 38,8 L39.5,10 L41.6,9.2 L44,11 L46.4,9.2 L48.5,10 L50,8 C54.5,8.5 58,5.2 59.5,0.4 C55.5,2.2 50.5,0.6 46.4,3.2 L45.4,1 Z")
    val moonMoonStroke = Stroke(width = 0.8f)

    val moonCloud1 = p("M4,10.5 Q7,7.5 10,10.5 Q12,8.8 13.5,10.5 L13.5,12 L4,12 Z")
    val moonCloud2 = p("M18.5,11 Q21,8.5 24,10.5 Q26.5,8.5 29,10.5 L29,12.5 L18.5,12.5 Z")

    val chipXmasTree = p("M8,1 L12,6 L9.5,6 L13,10.5 L3,10.5 L6.5,6 L4,6 Z")
    val chipNyCone = p("M2,13 L9,4 L13,8 L4,15 Z")
    val chipNyStripes = p("M3,12 L5.2,12.2 M5.5,9.5 L7.8,9.8 M8,6.5 L10.5,6.8")
    val chipNySparks = p("M11,0.5 L11.8,1.5 M14.5,1.5 L13.5,2.5")
    val chipMaCloud = p("M1.5,12.5 Q4,10 6.5,12 Q8.5,10.2 10.5,12 Q12.5,10.5 14.5,12.5 L14.5,14.5 L1.5,14.5 Z")
    val chipConeStroke = Stroke(width = 0.7f, cap = StrokeCap.Round)
    val chipBlueStripe = Stroke(width = 1.1f)
    val chipGoldLine = Stroke(width = 1.2f, cap = StrokeCap.Round)
    val chipStarStroke = Stroke(width = 0.8f)

    val nyTopConfetti: List<TopConfetti> by lazy {
        val rnd = mulberry32(2027)
        List(40) { i ->
            val x = (6.0 + rnd() * 348.0).toFloat()
            val y = (0.6 + rnd() * 5.2).toFloat()
            val w = (2.2 + rnd() * 1.8).toFloat()
            val h = (1.4 + rnd() * 1.2).toFloat()
            val a = (rnd() * 90.0).toFloat()
            TopConfetti(x, y, w, h, a, i % 4)
        }
    }

    val nyTopCols = listOf(Color(0xFFE6B84C), Color(0xFF3B8BFF), Color(0xFFF04444), Color(0xFFF3CF7A))
}

private inline fun DrawScope.inViewBox(vw: Float, vh: Float, targetW: Float, targetH: Float, block: DrawScope.() -> Unit) {
    val s = min(targetW / vw, targetH / vh)
    val dx = (targetW - vw * s) / 2f
    val dy = (targetH - vh * s) / 2f
    withTransform({
        translate(dx, dy)
        scale(s, s, pivot = Offset.Zero)
    }) {
        block()
    }
}

private fun DrawScope.drawPumpkinArt(scaleFactorIn22: Float = 1f) {
    withTransform({
        if (scaleFactorIn22 != 1f) scale(scaleFactorIn22, scaleFactorIn22, pivot = Offset.Zero)
    }) {
        drawPath(FestArt.pumpkinStem, Color(0xFF4D9B47))
        drawPath(FestArt.pumpkinStem, Color(0xFF35732F), style = FestArt.stemStroke)
        drawOval(Color(0xFFE87119), topLeft = Offset(2.0f, 5.5f), size = Size(11f, 13f))
        drawOval(Color(0xFFE87119), topLeft = Offset(9.0f, 5.5f), size = Size(11f, 13f))
        drawOval(Color(0xFFFF9230), topLeft = Offset(6.0f, 5.0f), size = Size(10f, 14f))
        drawPath(FestArt.pumpkinEyeL, Color(0xFFFFE066))
        drawPath(FestArt.pumpkinEyeR, Color(0xFFFFE066))
        drawPath(FestArt.pumpkinMouth, Color(0xFFFFE066))
    }
}

private fun DrawScope.drawMiniFireworkArt(cx: Float, cy: Float, rIn: Float, rOut: Float, gold: Color, red: Color) {
    for (i in 0 until 10) {
        val a = (i / 10.0) * TAU_D - PI / 2.0
        drawLine(
            color = if (i % 2 == 0) gold else red,
            start = Offset((cx + cos(a) * rIn).toFloat(), (cy + sin(a) * rIn).toFloat()),
            end = Offset((cx + cos(a) * rOut).toFloat(), (cy + sin(a) * rOut).toFloat()),
            strokeWidth = 1.3f,
            cap = StrokeCap.Round,
        )
    }
    drawCircle(red, radius = 1.3f, center = Offset(cx, cy))
}

private fun DrawScope.drawBracketPair(color: Color, targetW: Float) {
    val scale = 13f / 14f
    withTransform({ translate(4f, 1f); scale(scale, scale, pivot = Offset.Zero) }) {
        drawPath(FestArt.bracketPath, color, style = FestArt.bracketStroke)
    }
    withTransform({
        translate(targetW - 4f, 1f)
        scale(-scale, scale, pivot = Offset.Zero)
    }) {
        drawPath(FestArt.bracketPath, color, style = FestArt.bracketStroke)
    }
}

@Composable
fun FestivalBadgeOrnament(theme: FestivalTheme, isHome: Boolean, modifier: Modifier = Modifier) {
    val fuPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
            color = android.graphics.Color.parseColor("#FBE3A6")
        }
    }
    when (theme) {
        FestivalTheme.XMAS -> {
            Box(
                modifier = modifier
                    .offset(x = if (isHome) (-7).dp else 11.dp, y = (-11).dp)
                    .size(width = 28.dp, height = 23.dp)
                    .then(if (!isHome) Modifier.graphicsLayer { scaleX = -1f } else Modifier)
                    .graphicsLayer { rotationZ = -18f },
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    inViewBox(44f, 36f, size.width, size.height) {
                        drawPath(FestArt.santaBody, FestArt.santaBrush)
                        drawPath(FestArt.santaBody, Color(0xFFB81D1D), style = FestArt.santaBodyStroke)
                        drawPath(FestArt.santaShade, Color(0xFF8F1414).copy(alpha = 0.28f))
                        drawRoundRect(Color.White, topLeft = Offset(4f, 23f), size = Size(32f, 9f), cornerRadius = CornerRadius(4.5f, 4.5f))
                        drawRoundRect(FestArt.ringBorderGray, topLeft = Offset(4f, 23f), size = Size(32f, 9f), cornerRadius = CornerRadius(4.5f, 4.5f), style = FestArt.stroke12)
                        drawCircle(Color.White, radius = 5f, center = Offset(38f, 6f))
                        drawCircle(FestArt.ringBorderGray, radius = 5f, center = Offset(38f, 6f), style = FestArt.stroke12)
                    }
                }
            }
        }
        FestivalTheme.NY -> {
            Box(
                modifier = modifier
                    .offset(x = if (isHome) (-6).dp else 12.dp, y = (-10).dp)
                    .size(width = 26.dp, height = 28.dp)
                    .then(if (!isHome) Modifier.graphicsLayer { scaleX = -1f } else Modifier)
                    .graphicsLayer { rotationZ = -18f },
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    inViewBox(32f, 35f, size.width, size.height) {
                        drawPath(FestArt.phatCone, FestArt.phatBrush)
                        clipPath(FestArt.phatCone) {
                            drawPath(FestArt.phatStripe1, FestArt.blueStripe)
                            drawPath(FestArt.phatStripe2, FestArt.blueStripe.copy(alpha = 0.9f))
                        }
                        drawPath(FestArt.phatCone, FestArt.coneRim, style = FestArt.stroke09Round)
                        drawRoundRect(Color.White, topLeft = Offset(3f, 24.5f), size = Size(27f, 6.5f), cornerRadius = CornerRadius(3.2f, 3.2f))
                        drawRoundRect(FestArt.ringBorderGray, topLeft = Offset(3f, 24.5f), size = Size(27f, 6.5f), cornerRadius = CornerRadius(3.2f, 3.2f), style = FestArt.stroke1)
                        drawCircle(Color.White, radius = 3.8f, center = Offset(18.5f, 3.2f))
                        drawCircle(FestArt.ringBorderGray, radius = 3.8f, center = Offset(18.5f, 3.2f), style = FestArt.stroke1)
                    }
                }
            }
        }
        FestivalTheme.SPRING -> {
            Box(modifier = modifier.offset(x = if (isHome) 20.dp else (-3).dp, y = 18.dp).size(15.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    val s = min(size.width / 20f, size.height / 20f)
                    val dx = (size.width - 20f * s) / 2f
                    val dy = (size.height - 20f * s) / 2f
                    withTransform({ translate(dx, dy); scale(s, s, pivot = Offset.Zero) }) {
                        drawCircle(Color(0xFFD9232E), radius = 9f, center = Offset(10f, 10f))
                        drawCircle(Color(0xFFF0C464), radius = 9f, center = Offset(10f, 10f), style = FestArt.stroke17)
                    }
                    fuPaint.textSize = 9.6f * s
                    drawContext.canvas.nativeCanvas.drawText("福", size.width / 2f, dy + 13.6f * s, fuPaint)
                }
            }
        }
        FestivalTheme.HALLOWEEN -> {
            Box(modifier = modifier.offset(x = if (isHome) 19.dp else (-3).dp, y = 17.dp).size(16.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    inViewBox(22f, 22f, size.width, size.height) { drawPumpkinArt() }
                }
            }
        }
        FestivalTheme.MID_AUTUMN -> {
            Box(modifier = modifier.offset(x = if (isHome) 19.dp else (-3).dp, y = 17.dp).size(16.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    inViewBox(22f, 22f, size.width, size.height) {
                        drawCircle(Color(0xFFE7AC47), radius = 9.4f, center = Offset(11f, 11f))
                        drawCircle(Color(0xFFB9781B), radius = 9.4f, center = Offset(11f, 11f), style = FestArt.stroke13Brown)
                        drawCircle(Color(0xFFB9781B), radius = 6.8f, center = Offset(11f, 11f), style = FestArt.dashStroke)
                        drawCircle(Color(0xFFF6CE75), radius = 3.4f, center = Offset(11f, 11f))
                        drawCircle(Color(0xFFB9781B), radius = 3.4f, center = Offset(11f, 11f), style = FestArt.stroke09Brown)
                        drawCircle(Color(0xFFB9781B), radius = 1.1f, center = Offset(11f, 11f))
                    }
                }
            }
        }
    }
}

@Composable
fun FestivalGroupChip(theme: FestivalTheme, modifier: Modifier = Modifier) {
    val dark = LiquidTheme.colors.isDark
    val (bg, fg) = when (theme) {
        FestivalTheme.XMAS -> if (dark) Pair(Color(0xFF2EB472).copy(alpha = 0.16f), Color(0xFF55D696)) else Pair(Color(0xFF1E8E5A).copy(alpha = 0.10f), Color(0xFF177347))
        FestivalTheme.SPRING -> if (dark) Pair(Color(0xFFEB3A3E).copy(alpha = 0.18f), Color(0xFFFF7373)) else Pair(Color(0xFFD9232E).copy(alpha = 0.09f), Color(0xFFD9232E))
        FestivalTheme.NY -> if (dark) Pair(Color(0xFFE6B450).copy(alpha = 0.16f), Color(0xFFE6B450)) else Pair(Color(0xFFC98A00).copy(alpha = 0.11f), Color(0xFF9E6B00))
        FestivalTheme.HALLOWEEN -> if (dark) Pair(Color(0xFF7B4AE2).copy(alpha = 0.20f), Color(0xFFB99BFF)) else Pair(Color(0xFF7B4AE2).copy(alpha = 0.10f), Color(0xFF6D3FD1))
        FestivalTheme.MID_AUTUMN -> if (dark) Pair(Color(0xFF5A80DC).copy(alpha = 0.18f), Color(0xFFA9C2F8)) else Pair(Color(0xFF3B5BA9).copy(alpha = 0.10f), Color(0xFF35539C))
    }

    Row(
        modifier = modifier
            .height(21.dp)
            .background(bg, RoundedCornerShape(percent = 50))
            .padding(start = 6.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Canvas(Modifier.size(13.dp)) {
            val s = size.minDimension / 16f
            withTransform({ scale(s, s, pivot = Offset.Zero) }) {
                when (theme) {
                    FestivalTheme.XMAS -> {
                        drawPath(FestArt.chipXmasTree, Color(0xFF2BA36B))
                        drawRoundRect(Color(0xFF9B5A2E), topLeft = Offset(7f, 10.5f), size = Size(2f, 3f), cornerRadius = CornerRadius(0.5f, 0.5f))
                        drawCircle(Color(0xFFFF5B52), radius = 1f, center = Offset(8f, 3.2f))
                    }
                    FestivalTheme.SPRING -> {
                        for (i in 0 until 10) {
                            val a = (i / 10.0) * TAU_D - PI / 2.0
                            drawLine(
                                color = if (i % 2 == 0) Color(0xFFD9A441) else Color(0xFFE5342D),
                                start = Offset((8f + cos(a) * 1.5f).toFloat(), (8f + sin(a) * 1.5f).toFloat()),
                                end = Offset((8f + cos(a) * 6.5f).toFloat(), (8f + sin(a) * 6.5f).toFloat()),
                                strokeWidth = 1.3f,
                                cap = StrokeCap.Round,
                            )
                        }
                        drawCircle(Color(0xFFE5342D), radius = 1.4f, center = Offset(8f, 8f))
                    }
                    FestivalTheme.NY -> {
                        drawPath(FestArt.chipNyCone, Color(0xFFE6B84C))
                        drawPath(FestArt.chipNyCone, Color(0xFFB9871E), style = FestArt.chipConeStroke)
                        drawPath(FestArt.chipNyStripes, Color(0xFF2F7CF6), style = FestArt.chipBlueStripe)
                        drawCircle(Color(0xFFF04444), radius = 1.1f, center = Offset(12f, 2.5f))
                        drawCircle(Color(0xFF2F7CF6), radius = 1f, center = Offset(14f, 5f))
                        drawPath(FestArt.chipNySparks, Color(0xFFE6B84C), style = FestArt.chipGoldLine)
                    }
                    FestivalTheme.HALLOWEEN -> {
                        drawPumpkinArt(scaleFactorIn22 = 0.727f)
                    }
                    FestivalTheme.MID_AUTUMN -> {
                        drawCircle(Color(0xFFF2C86B), radius = 4.6f, center = Offset(8.5f, 7f))
                        drawCircle(Color(0xFFC98A00), radius = 4.6f, center = Offset(8.5f, 7f), style = FestArt.chipStarStroke)
                        drawPath(FestArt.chipMaCloud, Color(0xFF9BB4E8).copy(alpha = 0.85f))
                    }
                }
            }
        }
        BasicText(
            text = theme.label,
            style = TextStyle(
                color = fg,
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

@Composable
fun FestivalWashLayer(theme: FestivalTheme, modifier: Modifier = Modifier) {
    val dark = LiquidTheme.colors.isDark
    val k = if (dark) 1.5f else 1f
    val washColor = when (theme) {
        FestivalTheme.XMAS -> Color(30, 142, 90).copy(alpha = 0.05f * k)
        FestivalTheme.SPRING -> Color(217, 35, 46).copy(alpha = 0.06f * k)
        FestivalTheme.NY -> Color(59, 139, 255).copy(alpha = 0.045f * k)
        FestivalTheme.HALLOWEEN -> Color(123, 74, 226).copy(alpha = 0.07f * k)
        FestivalTheme.MID_AUTUMN -> Color(59, 91, 169).copy(alpha = 0.055f * k)
    }
    Canvas(modifier.fillMaxSize()) {
        val radius = max(size.width * 1.2f, size.height * 0.75f)
        val brush = Brush.radialGradient(
            colorStops = arrayOf(0f to washColor, 0.68f to Color.Transparent, 1f to Color.Transparent),
            center = Offset(size.width * 0.5f, 0f),
            radius = radius,
        )
        drawRoundRect(brush = brush, cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()))
    }
}

@Composable
fun FestivalRingLayer(theme: FestivalTheme, modifier: Modifier = Modifier) {
    val stops: List<Pair<Float, Color>> = when (theme) {
        FestivalTheme.XMAS -> listOf(
            0f to Color(0xFFE3302E).copy(alpha = 0.45f),
            0.34f to Color.White.copy(alpha = 0.65f),
            0.72f to Color(0xFF1E8E5A).copy(alpha = 0.42f),
            1f to Color(0xFFE8B94E).copy(alpha = 0.48f),
        )
        FestivalTheme.SPRING -> listOf(
            0f to Color(0xFFD9232E).copy(alpha = 0.62f),
            0.5f to Color(0xFFE6B84C).copy(alpha = 0.68f),
            1f to Color(0xFFD9232E).copy(alpha = 0.45f),
        )
        FestivalTheme.NY -> listOf(
            0f to Color(0xFFE6B84C).copy(alpha = 0.62f),
            0.48f to Color(0xFF3B8BFF).copy(alpha = 0.48f),
            1f to Color(0xFFF04444).copy(alpha = 0.38f),
        )
        FestivalTheme.HALLOWEEN -> listOf(
            0f to Color(0xFFF28222).copy(alpha = 0.62f),
            0.55f to Color(0xFF7B4AE2).copy(alpha = 0.50f),
            1f to Color(0xFFF28222).copy(alpha = 0.42f),
        )
        FestivalTheme.MID_AUTUMN -> listOf(
            0f to Color(0xFF3B5BA9).copy(alpha = 0.50f),
            0.5f to Color(0xFFE6C46A).copy(alpha = 0.68f),
            1f to Color(0xFF3B5BA9).copy(alpha = 0.42f),
        )
    }
    Canvas(modifier.fillMaxSize()) {
        val inset = 1.dp.toPx() * 0.5f
        val sw = size.width - inset * 2f
        val sh = size.height - inset * 2f
        if (sw <= 0f || sh <= 0f) return@Canvas
        val brush = Brush.linearGradient(
            colorStops = stops.toTypedArray(),
            start = Offset(0f, sh * 0.08f),
            end = Offset(sw, sh * 0.92f),
        )
        drawRoundRect(
            brush = brush,
            topLeft = Offset(inset, inset),
            size = Size(sw, sh),
            cornerRadius = CornerRadius(19.5.dp.toPx(), 19.5.dp.toPx()),
            style = Stroke(width = 1.dp.toPx()),
        )
    }
}

@Composable
fun FestivalTopCornice(theme: FestivalTheme, modifier: Modifier = Modifier) {
    val dark = LiquidTheme.colors.isDark
    Canvas(modifier.fillMaxWidth().height(13.dp)) {
        val W = size.width
        when (theme) {
            FestivalTheme.XMAS -> {
                val sx = W / 360f
                val sy = 12.dp.toPx() / 12f
                val fillC = if (dark) Color(230, 240, 252, 240) else Color.White
                val strokeC = if (dark) Color(160, 195, 235).copy(alpha = 0.32f) else Color(150, 182, 222).copy(alpha = 0.42f)
                withTransform({ scale(sx, sy, pivot = Offset.Zero) }) {
                    drawPath(FestArt.snowFill, fillC)
                    drawPath(FestArt.snowStrokePath, strokeC, style = FestArt.snowStroke1)
                }
            }
            FestivalTheme.SPRING -> {
                drawBracketPair(Color(0xFFD9A441), W)
                val boxW = 24.dp.toPx()
                val boxH = 13.dp.toPx()
                withTransform({ translate((W - boxW) / 2f, 0f) }) {
                    withTransform({ scale(boxW / 28f, boxH / 15f, pivot = Offset.Zero) }) {
                        drawMiniFireworkArt(14f, 8f, 1.6f, 6.4f, Color(0xFFE6B84C), Color(0xFFE5342D))
                    }
                }
            }
            FestivalTheme.NY -> {
                val sx = W / 360f
                val sy = 7.dp.toPx() / 7f
                for (c in FestArt.nyTopConfetti) {
                    withTransform({
                        translate(c.x * sx, c.y * sy)
                        rotate(c.angle, pivot = Offset.Zero)
                    }) {
                        drawRect(
                            color = FestArt.nyTopCols[c.colorIdx],
                            topLeft = Offset(-c.w * sx / 2f, -c.h * sy / 2f),
                            size = Size(c.w * sx, c.h * sy),
                            alpha = 0.78f,
                        )
                    }
                }
            }
            FestivalTheme.HALLOWEEN -> {
                drawBracketPair(Color(0xFF8B5CF6), W)
                val boxW = 88.dp.toPx()
                val boxH = 13.dp.toPx()
                withTransform({ translate((W - boxW) / 2f, 0f) }) {
                    withTransform({ scale(boxW / 88f, boxH / 14f, pivot = Offset.Zero) }) {
                        drawPath(FestArt.batStar1, Color(0xFF9B7BF5).copy(alpha = 0.65f))
                        drawPath(FestArt.batStar2, Color(0xFF9B7BF5).copy(alpha = 0.65f))
                        drawPath(FestArt.batTopBody, (if (dark) Color(0xFFB79CFF) else Color(0xFF6B46C8)).copy(alpha = 0.88f))
                    }
                }
            }
            FestivalTheme.MID_AUTUMN -> {
                val boxW = 32.dp.toPx()
                val boxH = 13.dp.toPx()
                withTransform({ translate((W - boxW) / 2f, 0f) }) {
                    withTransform({ scale(boxW / 32f, boxH / 14f, pivot = Offset.Zero) }) {
                        drawCircle(Color(0xFFF4D27A).copy(alpha = 0.25f), radius = 6.5f, center = Offset(16f, 6.5f))
                        drawCircle(Color(0xFFF4D27A), radius = 4.6f, center = Offset(16f, 6.5f))
                        drawCircle(Color(0xFFD9A441), radius = 4.6f, center = Offset(16f, 6.5f), style = FestArt.moonMoonStroke)
                        drawPath(FestArt.moonCloud1, Color(0xFFC8D6F2).copy(alpha = 0.85f))
                        drawPath(FestArt.moonCloud2, Color(0xFFDCE6F8).copy(alpha = 0.9f))
                    }
                }
            }
        }
    }
}

@Composable
fun rememberFestivalClock(motionReduced: Boolean): State<Float> {
    val phase = remember { mutableFloatStateOf(0.24f) }
    LaunchedEffect(motionReduced) {
        if (motionReduced) {
            phase.floatValue = 0.24f
            return@LaunchedEffect
        }
        var startMs = -1L
        while (true) {
            val now = withFrameMillis { it }
            if (startMs < 0L) startMs = now
            phase.floatValue = (((now - startMs) % LOOP_MS) + LOOP_MS) % LOOP_MS / LOOP_MS.toFloat()
        }
    }
    return phase
}

@Composable
internal fun rememberFestParticles(seed: Int, theme: FestivalTheme?): List<FestParticle> =
    remember(seed, theme) {
        if (theme == null) emptyList() else buildParticles(seed, theme.key)
    }

@Composable
internal fun FestivalUnderParticleLayer(
    theme: FestivalTheme,
    clock: State<Float>,
    items: List<FestParticle>,
    densityPx: Float,
    modifier: Modifier = Modifier,
) {
    val dark = LiquidTheme.colors.isDark
    Canvas(modifier.fillMaxSize()) {
        drawUnderParticles(theme, clock.value, items, dark, densityPx)
    }
}

private fun DrawScope.drawUnderParticles(
    theme: FestivalTheme,
    u: Float,
    items: List<FestParticle>,
    dark: Boolean,
    d: Float,
) {
    val W = size.width
    val H = size.height
    when (theme) {
        FestivalTheme.XMAS -> {
            val stroke1 = Stroke(width = 1f * d)
            val snowLineColor = if (dark) Color(230, 242, 255).copy(alpha = 0.6f) else Color(118, 165, 226).copy(alpha = 0.62f)
            for (f in items) {
                val prog = ((f.fy + u * f.cycles) % 1f + 1f) % 1f
                val y = prog * (H + 12f * d) - 6f * d
                val x = f.fx * W + sin(u * TAU_F * f.swayMul + f.phase) * f.amp * d
                when {
                    dark -> drawCircle(Color.White.copy(alpha = (f.alpha + 0.15f).coerceAtMost(1f)), radius = f.r * d, center = Offset(x, y))
                    f.colIdx == 1 -> drawCircle(Color(125, 178, 242).copy(alpha = (f.alpha + 0.14f).coerceAtMost(1f)), radius = f.r * d, center = Offset(x, y))
                    else -> {
                        drawCircle(Color.White.copy(alpha = 0.95f), radius = (f.r + 0.4f) * d, center = Offset(x, y))
                        drawCircle(Color(125, 168, 224).copy(alpha = (f.alpha + 0.2f).coerceAtMost(1f)), radius = (f.r + 0.4f) * d, center = Offset(x, y), style = stroke1)
                    }
                }
                if (f.colIdx == 2) {
                    for (k in 0..2) {
                        val a = (k * PI / 3.0 + u * TAU_D).toFloat()
                        drawLine(
                            color = snowLineColor,
                            start = Offset(x - cos(a) * 4.4f * d, y - sin(a) * 4.4f * d),
                            end = Offset(x + cos(a) * 4.4f * d, y + sin(a) * 4.2f * d),
                            strokeWidth = 0.9f * d,
                        )
                    }
                }
            }
        }
        FestivalTheme.SPRING -> {
            val moteColor = Color(220, 168, 52).copy(alpha = if (dark) 0.4f else 0.28f)
            for (i in 0 until 12) {
                val f = items[i]
                val prog = ((f.fy - u * f.cycles + 10f) % 1f + 1f) % 1f
                val y = prog * (H + 12f * d) - 6f * d
                val x = f.fx * W + sin(u * TAU_F * f.swayMul + f.phase) * 5f * d
                drawCircle(moteColor, radius = f.r * 0.85f * d, center = Offset(x, y))
            }
        }
        FestivalTheme.HALLOWEEN -> {
            for (i in 0 until 14) {
                val f = items[i]
                val prog = ((f.fy - u * f.cycles + 10f) % 1f + 1f) % 1f
                val y = prog * (H + 12f * d) - 6f * d
                val x = f.fx * W + sin(u * TAU_F * f.swayMul + f.phase) * 6f * d
                val c = if (f.colIdx == 0) {
                    Color(150, 105, 240).copy(alpha = if (dark) 0.5f else 0.35f)
                } else {
                    Color(242, 130, 34).copy(alpha = if (dark) 0.5f else 0.38f)
                }
                drawCircle(c, radius = f.r * d, center = Offset(x, y))
            }
        }
        else -> Unit
    }
}

@Composable
internal fun FestivalOverParticleLayer(
    theme: FestivalTheme,
    clock: State<Float>,
    items: List<FestParticle>,
    densityPx: Float,
    modifier: Modifier = Modifier,
) {
    val colors = LiquidTheme.colors
    val dark = colors.isDark
    val accent = colors.accent
    val gold = colors.gold
    val blue = colors.awayBlue
    val path = remember { Path() }

    Canvas(modifier.fillMaxSize()) {
        val u = clock.value
        val d = densityPx
        val W = size.width
        val H = size.height
        val sparkColors = listOf(gold, accent, Color(0xFFFF7E5A))

        when (theme) {
            FestivalTheme.SPRING -> {
                val spots = arrayOf(
                    arrayOf(0.09f to 0.20f, 0.91f to 0.22f),
                    arrayOf(0.90f to 0.15f, 0.10f to 0.18f),
                    arrayOf(0.23f to 0.09f, 0.77f to 0.10f),
                )
                for (s in 0 until 3) {
                    val phase = ((u * 2f + s * 0.333f) % 1f + 1f) % 1f
                    val dur = 0.62f
                    if (phase > dur) continue
                    val prog = phase / dur
                    val ease = (1.0 - (1.0 - prog).pow(2.5)).toFloat()
                    val rawIdx = floor((u * 2f + s * 0.333f).toDouble()).toInt() % 2
                    val idx = if (rawIdx < 0) 0 else rawIdx
                    val pos = spots[s][idx]
                    val cx = pos.first * W
                    val cy = pos.second * H
                    val R = (items[s * 5].maxR * 0.72f + 5f) * d * ease
                    val alpha = (1f - prog) * (if (prog < 0.08f) prog / 0.08f else 1f)

                    drawCircle(
                        color = Color(0xFFF3C35A).copy(alpha = alpha * (if (dark) 0.42f else 0.32f)),
                        radius = R * 0.88f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1f * d),
                    )

                    for (k in 0 until 16) {
                        val a = (k / 16.0 * TAU_D + s * 0.4).toFloat()
                        val a2 = a + (PI / 16.0).toFloat()
                        drawLine(
                            color = sparkColors[(k + s + 1) % 3].copy(alpha = alpha * (if (dark) 0.5f else 0.4f)),
                            start = Offset(cx + cos(a2) * R * 0.3f, cy + sin(a2) * R * 0.3f),
                            end = Offset(cx + cos(a2) * R * 0.68f, cy + sin(a2) * R * 0.68f),
                            strokeWidth = 1f * d,
                            cap = StrokeCap.Round,
                        )
                        val mainC = sparkColors[(k + s) % 3]
                        drawLine(
                            color = mainC.copy(alpha = alpha * (if (dark) 0.8f else 0.66f)),
                            start = Offset(cx + cos(a) * R * 0.34f, cy + sin(a) * R * 0.34f),
                            end = Offset(cx + cos(a) * R, cy + sin(a) * R),
                            strokeWidth = 1.3f * d,
                            cap = StrokeCap.Round,
                        )
                        drawCircle(
                            color = mainC.copy(alpha = (alpha * (if (dark) 0.9f else 0.8f)).coerceAtMost(1f)),
                            radius = 1.4f * d,
                            center = Offset(cx + cos(a) * (R + 1.2f * d), cy + sin(a) * (R + 1.2f * d)),
                        )
                    }
                    if (prog < 0.25f) {
                        drawCircle(
                            color = Color(0xFFFFD977).copy(alpha = (1f - prog / 0.25f) * 0.4f),
                            radius = R * 0.42f,
                            center = Offset(cx, cy),
                        )
                    }
                }
            }
            FestivalTheme.NY -> {
                val nyCols = listOf(gold, blue, accent)
                for (i in 0 until 18) {
                    val f = items[i]
                    val prog = ((f.fy + u * f.cycles) % 1f + 1f) % 1f
                    val y = prog * (H + 10f * d) - 5f * d
                    val x = f.fx * W + sin(u * TAU_F * f.swayMul + f.phase) * f.amp * d
                    if (i % 5 == 0) {
                        drawStar4(
                            path = path,
                            x = x,
                            y = y,
                            r = 3.2f * d,
                            color = if (dark) Color(248, 210, 120).copy(alpha = 0.65f) else Color(214, 160, 40).copy(alpha = 0.6f),
                        )
                    } else {
                        val angleRad = f.rot + u * TAU_F * 2f
                        val sc = 0.45f + 0.55f * abs(cos(angleRad))
                        withTransform({
                            translate(x, y)
                            rotate(angleRad * 180f / PI.toFloat(), pivot = Offset.Zero)
                            scale(1f, sc, pivot = Offset.Zero)
                        }) {
                            drawRect(
                                color = nyCols[f.colIdx % 3],
                                topLeft = Offset(-2.6f * d, -1.6f * d),
                                size = Size(5.2f * d, 3.2f * d),
                                alpha = 0.68f,
                            )
                        }
                    }
                }
            }
            FestivalTheme.HALLOWEEN -> {
                for (b in 0 until 2) {
                    val bx = ((((u + b * 0.53f) % 1f + 1f) % 1f) * (W + 40f * d)) - 20f * d
                    val by = (18f + b * 14f + sin(u * TAU_F * 3f + b * 2f) * 4f) * d
                    val flap = sin(u * TAU_F * 14f + b * 1.7f) * 2.2f * d
                    val batColor = if (dark) Color(0xFFC4B0FF) else Color(0xFF6B46C8)
                    withTransform({ translate(bx, by) }) {
                        path.reset()
                        path.moveTo(0f, 0f)
                        path.quadraticTo(-3f * d, -3f * d - flap, -6f * d, -1.5f * d - flap)
                        path.quadraticTo(-4.5f * d, 1.5f * d, -2f * d, 1.6f * d)
                        path.lineTo(0f, 2.6f * d)
                        path.lineTo(2f * d, 1.6f * d)
                        path.quadraticTo(4.5f * d, 1.5f * d, 6f * d, -1.5f * d - flap)
                        path.quadraticTo(3f * d, -3f * d - flap, 0f, 0f)
                        path.close()
                        drawPath(path, batColor, alpha = if (dark) 0.42f else 0.32f)
                    }
                }
            }
            FestivalTheme.MID_AUTUMN -> {
                for (i in 0 until 15) {
                    val f = items[i]
                    val prog = ((f.fy + u * f.cycles) % 1f + 1f) % 1f
                    val y = prog * (H + 10f * d) - 5f * d
                    val x = f.fx * W + sin(u * TAU_F * f.swayMul + f.phase) * (f.amp + 4f) * d + ((u * 18f) % 20f) * d
                    val deg = (sin(u * TAU_F * 2f + f.phase) * 0.9f + f.rot) * 180f / PI.toFloat()
                    val rx = f.r * 1.5f * d
                    val ry = f.r * 0.72f * d
                    val col = if (i % 3 == 0) Color(0xFFDDA132) else Color(0xFFEBC36A)
                    withTransform({
                        translate(x, y)
                        rotate(deg, pivot = Offset.Zero)
                    }) {
                        drawOval(color = col, topLeft = Offset(-rx, -ry), size = Size(rx * 2f, ry * 2f), alpha = if (dark) 0.55f else 0.52f)
                    }
                }
            }
            else -> Unit
        }
    }
}

private fun DrawScope.drawStar4(path: Path, x: Float, y: Float, r: Float, color: Color) {
    val s = r * 0.28f
    path.reset()
    path.moveTo(x, y - r)
    path.quadraticTo(x + s * 0.4f, y - s * 0.4f, x + r, y)
    path.quadraticTo(x + s * 0.4f, y + s * 0.4f, x, y + r)
    path.quadraticTo(x + s * 0.4f, y + s * 0.4f, x - r, y)
    path.quadraticTo(x - s * 0.4f, y - s * 0.4f, x, y - r)
    path.close()
    drawPath(path, color)
}
