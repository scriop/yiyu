package com.yiyu.app.poster

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import coil3.BitmapImage
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import com.yiyu.app.R
import com.yiyu.app.data.EspnMatchMapping
import com.yiyu.app.data.splitLoserScore
import com.yiyu.app.data.TeamBrandColors
import com.yiyu.app.ui.components.formatProbPct
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.max
import kotlin.math.min

data class MatchPosterDrawSpec(
    val league: String = "",
    val dateText: String = "",
    val homeName: String = "",
    val awayName: String = "",
    val homeRec: String = "",
    val awayRec: String = "",
    val homeLogoUrl: String? = null,
    val awayLogoUrl: String? = null,
    val midTime: String? = null,
    val scoreText: String = "",
    val isLive: Boolean = false,
    val statusText: String = "",
    val prob: PosterProb? = null,
    val stats: List<PosterStatRow> = emptyList(),
    val injuries: PosterInjurySection? = null,
    val leaders: List<PosterLeaderRow> = emptyList(),
    val seasonStats: List<PosterSeasonMetric> = emptyList(),
    val turningEvents: List<PosterTurningEvent> = emptyList(),
)

internal val TF_BOLD: Typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
internal val TF_MEDIUM: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
internal val TF_NORMAL: Typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)

internal fun paint(hex: Long, sizePx: Float, typeface: Typeface, align: Paint.Align = Paint.Align.LEFT): Paint =
    Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        color = hex.toInt()
        textSize = sizePx
        this.typeface = typeface
        textAlign = align
        style = Paint.Style.FILL
    }

internal fun fitSize(paint: Paint, text: String, maxW: Float, baseSize: Float, minSize: Float = 20f) {
    var s = baseSize
    paint.textSize = s
    while (s > minSize && paint.measureText(text) > maxW) {
        s -= 1f
        paint.textSize = s
    }
    if (s < minSize) paint.textSize = minSize
}

internal fun drawCenterY(canvas: Canvas, text: String, cx: Float, centerY: Float, paint: Paint, align: Paint.Align) {
    if (text.isEmpty()) return
    paint.textAlign = align
    val fm = paint.fontMetrics
    val baseline = centerY - (fm.ascent + fm.descent) / 2f
    canvas.drawText(text, cx, baseline, paint)
}

internal fun drawLoserGrayCentered(
    canvas: Canvas,
    text: String,
    cx: Float,
    centerY: Float,
    inkPaint: Paint,
    subPaint: Paint,
    allowSplit: Boolean = true,
) {
    val p = if (allowSplit) splitLoserScore(text) else null
    if (p == null || p.loser == 0) {
        drawCenterY(canvas, text, cx, centerY, inkPaint, Paint.Align.CENTER)
        return
    }
    val leftP = if (p.loser == 1) subPaint else inkPaint
    val rightP = if (p.loser == 2) subPaint else inkPaint
    val wL = leftP.measureText(p.left)
    val wC = subPaint.measureText(p.sep)
    val wR = rightP.measureText(p.right)
    val startX = cx - (wL + wC + wR) / 2f
    drawCenterY(canvas, p.left, startX, centerY, leftP, Paint.Align.LEFT)
    drawCenterY(canvas, p.sep, startX + wL, centerY, subPaint, Paint.Align.LEFT)
    drawCenterY(canvas, p.right, startX + wL + wC, centerY, rightP, Paint.Align.LEFT)
}

internal fun drawRound(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float, r: Float, fillPaint: Paint) {
    canvas.drawRoundRect(RectF(left, top, right, bottom), r, r, fillPaint)
}

private fun drawModuleShell(canvas: Canvas, b: PosterBox, pc: PosterColors = posterColorsFor(false)) {
    val rect = RectF(b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat())
    drawRound(canvas, rect.left, rect.top, rect.right, rect.bottom, 36f, paint(pc.CARD, 10f, TF_NORMAL))
    val ring = paint(pc.RING, 10f, TF_NORMAL).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    canvas.drawRoundRect(rect, 36f, 36f, ring)
}

internal fun drawHair(canvas: Canvas, x0: Float, x1: Float, y: Float, hex: Long = posterColorsFor(false).ROW_LINE) {
    canvas.drawRect(x0, y, x1, y + 2f, paint(hex, 10f, TF_NORMAL))
}

internal fun drawPillCentered(
    canvas: Canvas,
    cx: Float,
    topY: Float,
    height: Float,
    cornerR: Float,
    fillHex: Long,
    text: String,
    textHex: Long,
    textSize: Float,
    maxW: Float,
) {
    val tp = paint(textHex, textSize, TF_BOLD)
    fitSize(tp, text, maxW - 28f, textSize, 20f)
    val pillW = (tp.measureText(text) + 44f).coerceAtMost(maxW)
    val left = cx - pillW / 2f
    drawRound(canvas, left, topY, left + pillW, topY + height, cornerR, paint(fillHex, 10f, TF_NORMAL))
    drawCenterY(canvas, text, cx, topY + height / 2f, tp, Paint.Align.CENTER)
}

internal fun drawFitBitmap(canvas: Canvas, src: Bitmap?, cx: Float, topY: Float, boxW: Float, boxH: Float, pc: PosterColors = posterColorsFor(false)) {
    if (src != null && src.width > 0 && src.height > 0) {
        val scale = minOf(boxW / src.width, boxH / src.height)
        val dw = src.width * scale
        val dh = src.height * scale
        val dst = RectF(cx - dw / 2f, topY + (boxH - dh) / 2f, cx + dw / 2f, topY + (boxH + dh) / 2f)
        canvas.drawBitmap(src, null, dst, paint(pc.INK, 10f, TF_NORMAL))
    }
}

internal fun drawTeamLogo(canvas: Canvas, src: Bitmap?, name: String, cx: Float, topY: Float, boxSize: Float, pc: PosterColors = posterColorsFor(false)) {
    if (src != null && src.width > 0 && src.height > 0) {
        drawFitBitmap(canvas, src, cx, topY, boxSize, boxSize)
    } else {
        val cy = topY + boxSize / 2f
        canvas.drawCircle(cx, cy, boxSize / 2f, paint(pc.PILL, 50f, TF_NORMAL))
        val ch = name.trim().firstOrNull()?.toString() ?: "队"
        val tp = paint(pc.SUB, 50f, TF_MEDIUM)
        fitSize(tp, ch, boxSize - 32f, 50f, 30f)
        drawCenterY(canvas, ch, cx, cy, tp, Paint.Align.CENTER)
    }
}

internal fun drawAvatarCrop(canvas: Canvas, bmp: Bitmap?, cx: Float, cy: Float, d: Float, fallbackName: String?, pc: PosterColors = posterColorsFor(false)) {
    val r = d / 2f
    canvas.drawCircle(cx, cy, r, paint(pc.INNER, 10f, TF_NORMAL))
    if (bmp != null && bmp.width > 0 && bmp.height > 0) {
        val scale = max(d / bmp.width, d / bmp.height)
        val dw = bmp.width * scale
        val dh = bmp.height * scale
        val dst = RectF(cx - dw / 2f, cy - dh / 2f, cx + dw / 2f, cy + dh / 2f)
        val clip = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(clip)
        canvas.drawBitmap(bmp, null, dst, paint(pc.INK, 10f, TF_NORMAL))
        canvas.restore()
    } else if (!fallbackName.isNullOrBlank()) {
        val ch = fallbackName.trim().take(1)
        val tp = paint(pc.SUB, 26f, TF_MEDIUM)
        fitSize(tp, ch, d - 14f, 26f, 16f)
        drawCenterY(canvas, ch, cx, cy, tp, Paint.Align.CENTER)
    }
}

private fun drawHatchRect(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float, r: Float, colorHex: Long) {
    if (right <= left || bottom <= top) return
    val h = bottom - top
    val clip = Path().apply { addRoundRect(RectF(left, top, right, bottom), r, r, Path.Direction.CW) }
    val lp = paint(colorHex, 10f, TF_NORMAL).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }
    canvas.save()
    canvas.clipPath(clip)
    var x = left - h
    while (x < right + h) {
        canvas.drawLine(x, bottom, x + h, top, lp)
        x += 14f
    }
    canvas.restore()
}

private fun drawSolidRoundClip(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float, r: Float, colorHex: Long, clipLeft: Float, clipRight: Float) {
    if (right <= left) return
    val outer = Path().apply { addRoundRect(RectF(left, top, right, bottom), r, r, Path.Direction.CW) }
    canvas.save()
    canvas.clipPath(outer)
    canvas.drawRect(clipLeft, top, clipRight, bottom, paint(colorHex, 10f, TF_NORMAL))
    canvas.restore()
}

internal fun normImgUrl(raw: String?): String? {
    val s = raw?.trim().orEmpty()
    if (s.isEmpty()) return null
    return when {
        s.startsWith("http://") -> "https://" + s.removePrefix("http://")
        s.startsWith("https://") -> s
        else -> null
    }
}

internal suspend fun loadOneImage(appContext: Context, u: String, reqSize: Int = 300): Bitmap? = withTimeoutOrNull(5000L) {
    try {
        val result = SingletonImageLoader.get(appContext).execute(
            ImageRequest.Builder(appContext).data(u).size(reqSize).allowHardware(false).build(),
        )
        if (result !is SuccessResult) return@withTimeoutOrNull null
        val image = result.image
        if (image is BitmapImage) {
            val b = image.bitmap
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                if (b.config == Bitmap.Config.HARDWARE) b.copy(Bitmap.Config.ARGB_8888, false) else b
            } else {
                b
            }
        } else if (image.width > 0 && image.height > 0) {
            val w = image.width.coerceAtMost(512)
            val h = image.height.coerceAtMost(512)
            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val c = Canvas(out)
            c.scale(w.toFloat() / image.width, h.toFloat() / image.height)
            image.draw(c)
            out
        } else {
            null
        }
    } catch (ce: CancellationException) {
        throw ce
    } catch (_: Exception) {
        null
    }
}

internal suspend fun loadAllImages(context: Context, logoUrls: List<String?>, avatarUrls: List<String?>): Map<String, Bitmap> {
    val appContext = context.applicationContext
    val logos = logoUrls.mapNotNull { normImgUrl(it) }.distinct()
    val avatars = avatarUrls.mapNotNull { normImgUrl(it) }.distinct()
    if (logos.isEmpty() && avatars.isEmpty()) return emptyMap()
    val merged = LinkedHashMap<String, Bitmap>()
    val deadline = System.currentTimeMillis() + 22_000L
    for (pass in 0 until 3) {
        val remL = logos.filter { it !in merged }
        val remA = avatars.filter { it !in merged }
        if (remL.isEmpty() && remA.isEmpty()) break
        if (pass > 0 && System.currentTimeMillis() >= deadline) break
        if (pass > 0) kotlinx.coroutines.delay(150L)
        val sem = kotlinx.coroutines.sync.Semaphore(5)
        val pairs = coroutineScope {
            val jobs = mutableListOf<kotlinx.coroutines.Deferred<Pair<String, Bitmap?>>>()
            remL.forEach { u ->
                jobs.add(async {
                    sem.acquire()
                    try { u to loadOneImage(appContext, u, 300) } finally { sem.release() }
                })
            }
            remA.forEach { u ->
                jobs.add(async {
                    sem.acquire()
                    try { u to loadOneImage(appContext, u, 128) } finally { sem.release() }
                })
            }
            jobs.awaitAll()
        }
        for ((u, b) in pairs) {
            if (b != null && u !in merged) merged[u] = b
        }
    }
    return merged
}

internal fun loadPosterBrandLogo(context: Context): Bitmap? =
    runCatching { BitmapFactory.decodeResource(context.applicationContext.resources, R.drawable.ic_brand_logo) }.getOrNull()

internal fun drawPosterBaseCard(canvas: Canvas, card: PosterBox, pc: PosterColors = posterColorsFor(false)) {
    canvas.drawColor(pc.BG.toInt())
    val cardR = RectF(card.left.toFloat(), card.top.toFloat(), card.right.toFloat(), card.bottom.toFloat())
    canvas.drawRoundRect(cardR, 56f, 56f, paint(pc.CARD, 10f, TF_NORMAL))
    val strokeP = paint(pc.RING, 10f, TF_NORMAL).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    canvas.drawRoundRect(cardR, 56f, 56f, strokeP)
}

internal fun drawPosterBrandFooter(canvas: Canvas, innerLeft: Int, innerWidth: Int, footerY: Int, brandLogo: Bitmap?, pc: PosterColors = posterColorsFor(false)) {
    val fy = footerY.toFloat()
    canvas.drawRect(innerLeft.toFloat(), fy, (innerLeft + innerWidth).toFloat(), fy + 2f, paint(pc.HAIR, 10f, TF_NORMAL))
    if (brandLogo != null) {
        val dst = RectF(innerLeft.toFloat(), fy + 24f, (innerLeft + 44).toFloat(), fy + 68f)
        val clip = Path().apply { addRoundRect(dst, 10f, 10f, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(clip)
        canvas.drawBitmap(brandLogo, null, dst, paint(pc.CARD, 10f, TF_NORMAL))
        canvas.restore()
    }
    drawCenterY(canvas, "一域 OneField", (innerLeft + 60).toFloat(), fy + 46f, paint(pc.BRAND_INK, 30f, TF_BOLD), Paint.Align.LEFT)
    drawCenterY(canvas, "不止于比赛", (innerLeft + innerWidth).toFloat(), fy + 46f, paint(pc.SUB, 26f, TF_NORMAL), Paint.Align.RIGHT)
}

suspend fun renderMatchPoster(context: Context, spec: MatchPosterDrawSpec, dark: Boolean = false): Bitmap = withContext(Dispatchers.IO) {
    val pc = posterColorsFor(dark)
    val appContext = context.applicationContext
    val leaderAvatarUrls = spec.leaders.flatMap { listOfNotNull(it.home?.headshotUrl, it.away?.headshotUrl) }
    val injAvatarUrls = spec.injuries?.let { it.homeRows + it.awayRows }.orEmpty().mapNotNull { it.headshotUrl }
    val imgMap = loadAllImages(appContext, listOf(spec.homeLogoUrl, spec.awayLogoUrl), leaderAvatarUrls + injAvatarUrls)
    val homeLogo = imgMap[normImgUrl(spec.homeLogoUrl)]
    val awayLogo = imgMap[normImgUrl(spec.awayLogoUrl)]
    val brandLogo: Bitmap? = loadPosterBrandLogo(context)

    val L = computeMatchPosterLayout(
        hasProb = spec.prob != null,
        statCount = spec.stats.size,
        injHomeCount = spec.injuries?.homeRows?.size ?: 0,
        injAwayCount = spec.injuries?.awayRows?.size ?: 0,
        leaderCount = spec.leaders.size,
        teamCount = spec.seasonStats.size,
        turnCount = spec.turningEvents.size,
    )
    val bmp = Bitmap.createBitmap(L.canvasWidth, L.canvasHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)

    drawPosterBaseCard(canvas, L.card, pc)

    // topBox: league pill + date
    run {
        val b = L.topBox
        val lp = paint(pc.PILL_INK, 28f, TF_BOLD)
        val rawW = lp.measureText(spec.league) + 48f
        val pillW = minOf(rawW, L.innerWidth * 0.55f)
        fitSize(lp, spec.league, pillW - 28f, 28f, 20f)
        drawRound(canvas, b.left.toFloat(), b.top.toFloat(), b.left + pillW, (b.top + b.height).toFloat(), 26f, paint(pc.PILL, 10f, TF_NORMAL))
        drawCenterY(canvas, spec.league, b.left + pillW / 2f, b.top + 26f, lp, Paint.Align.CENTER)
        val dp = paint(pc.SUB, 28f, TF_NORMAL, Paint.Align.RIGHT)
        fitSize(dp, spec.dateText, (L.innerWidth - pillW - 24f).coerceAtLeast(120f), 28f, 20f)
        drawCenterY(canvas, spec.dateText, (L.innerLeft + L.innerWidth).toFloat(), b.top + 26f, dp, Paint.Align.RIGHT)
    }

    // matchBox
    run {
        val my = L.matchBox.top.toFloat()
        val leftCx = (L.innerLeft + 110).toFloat()
        val rightCx = (L.innerLeft + L.innerWidth - 110).toFloat()
        drawTeamLogo(canvas, homeLogo, spec.homeName, leftCx, my, 150f, pc)
        drawTeamLogo(canvas, awayLogo, spec.awayName, rightCx, my, 150f, pc)

        val hNameSize = if (spec.homeName.trim().length > 4) 38f else 44f
        val aNameSize = if (spec.awayName.trim().length > 4) 38f else 44f
        val hnP = paint(pc.INK, hNameSize, TF_BOLD)
        fitSize(hnP, spec.homeName, 220f, hNameSize, 24f)
        drawCenterY(canvas, spec.homeName, leftCx, my + 180f, hnP, Paint.Align.CENTER)
        val anP = paint(pc.INK, aNameSize, TF_BOLD)
        fitSize(anP, spec.awayName, 220f, aNameSize, 24f)
        drawCenterY(canvas, spec.awayName, rightCx, my + 180f, anP, Paint.Align.CENTER)

        val hrP = paint(pc.SUB, 28f, TF_NORMAL)
        fitSize(hrP, spec.homeRec, 210f, 28f, 20f)
        drawCenterY(canvas, spec.homeRec, leftCx, my + 236f, hrP, Paint.Align.CENTER)
        val arP = paint(pc.SUB, 28f, TF_NORMAL)
        fitSize(arP, spec.awayRec, 210f, 28f, 20f)
        drawCenterY(canvas, spec.awayRec, rightCx, my + 236f, arP, Paint.Align.CENTER)

        val cx = (L.innerLeft + L.innerWidth / 2).toFloat()
        val mt = spec.midTime
        if (!mt.isNullOrBlank()) {
            val tp = paint(pc.INK, 94f, TF_BOLD)
            tp.fontFeatureSettings = "tnum"
            drawCenterY(canvas, mt, cx, my + 82f, tp, Paint.Align.CENTER)
            drawPillCentered(canvas, cx, my + 146f, 46f, 23f, pc.PILL, spec.statusText, pc.TEXT2, 26f, 430f)
        } else {
            val scoreSize = if (spec.scoreText.length > 6) 76f else 88f
            val sp = paint(pc.INK, scoreSize, TF_BOLD)
            sp.fontFeatureSettings = "tnum"
            val subP = paint(pc.SUB, scoreSize, TF_BOLD)
            subP.fontFeatureSettings = "tnum"
            drawLoserGrayCentered(canvas, spec.scoreText, cx, my + 82f, sp, subP)
            if (spec.isLive) {
                val stp = paint(pc.RED, 28f, TF_BOLD)
                fitSize(stp, spec.statusText, 340f, 28f, 20f)
                val textW = stp.measureText(spec.statusText)
                val gap = 12f
                val totalW = 14f + gap + textW
                val leftStart = cx - totalW / 2f
                canvas.drawCircle(leftStart + 7f, my + 169f, 7f, paint(pc.RED_DOT, 14f, TF_NORMAL))
                drawCenterY(canvas, spec.statusText, leftStart + 14f + gap, my + 169f, stp, Paint.Align.LEFT)
            } else {
                drawPillCentered(canvas, cx, my + 146f, 46f, 23f, pc.PILL, spec.statusText, pc.TEXT2, 26f, 430f)
            }
        }
    }

    // probBox (赛前胜率)
    L.probBox?.let { b ->
        val prob = spec.prob
        if (prob != null) {
            drawRound(canvas, b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(), 36f, paint(pc.INNER, 10f, TF_NORMAL))
            drawCenterY(canvas, prob.title, (b.left + 32).toFloat(), (b.top + 43).toFloat(), paint(pc.TEXT2, 28f, TF_MEDIUM), Paint.Align.LEFT)
            drawCenterY(canvas, "仅供参考", (b.right - 32).toFloat(), (b.top + 43).toFloat(), paint(pc.SUB, 26f, TF_NORMAL), Paint.Align.RIGHT)

            drawCenterY(canvas, formatProbPct(prob.homePct) + "%", (b.left + 32).toFloat(), (b.top + 124).toFloat(), paint(pc.RED, 78f, TF_BOLD), Paint.Align.LEFT)
            drawCenterY(canvas, formatProbPct(prob.awayPct) + "%", (b.right - 32).toFloat(), (b.top + 124).toFloat(), paint(pc.INK, 78f, TF_BOLD), Paint.Align.RIGHT)

            val barLeft = (b.left + 32).toFloat()
            val barTop = (b.top + 186).toFloat()
            val barW = (b.width - 64).toFloat()
            drawRound(canvas, barLeft, barTop, barLeft + barW, barTop + 20f, 10f, paint(pc.TRACK, 10f, TF_NORMAL))
            val frac = prob.frac.coerceIn(0f, 1f)
            if (frac > 0f) {
                val fw = (barW * frac).coerceAtLeast(4f)
                drawRound(canvas, barLeft, barTop, barLeft + fw, barTop + 20f, 10f, paint(pc.RED, 10f, TF_NORMAL))
            }
        }
    }

    // teamBox (球队对比 · 赛季场均数据 — 对齐 SeasonTeamStatsCompareCard，位于伤停名单上方)
    L.teamBox?.let { b ->
        if (spec.seasonStats.isNotEmpty()) {
            drawModuleShell(canvas, b, pc)
            val xL = (b.left + 36).toFloat()
            val xR = (b.right - 36).toFloat()
            val barW = (b.width - 72).toFloat()
            val cxMid = (b.left + b.width / 2).toFloat()

            val brandPair = TeamBrandColors.comparisonColors(spec.homeName, spec.awayName, dark)
            val hatchColor = android.graphics.Color.parseColor(brandPair.first).toLong() and 0xFFFFFFFFL
            val solidColor = android.graphics.Color.parseColor(brandPair.second).toLong() and 0xFFFFFFFFL

            drawCenterY(canvas, "球队对比", xL, (b.top + 48).toFloat(), paint(pc.INK, 40f, TF_BOLD), Paint.Align.LEFT)
            drawCenterY(canvas, "赛季场均数据", xL, (b.top + 88).toFloat(), paint(pc.SUB, 24f, TF_NORMAL), Paint.Align.LEFT)
            drawHair(canvas, xL, xR, (b.top + 118).toFloat(), pc.ROW_LINE)

            val teamRowY = (b.top + 154).toFloat()
            drawFitBitmap(canvas, homeLogo, xL + 22f, teamRowY - 22f, 44f, 44f)
            drawHatchRect(canvas, xL + 54f, teamRowY - 12f, xL + 78f, teamRowY + 12f, 5f, hatchColor)
            val thp1 = paint(pc.TEXT2, 26f, TF_MEDIUM)
            fitSize(thp1, spec.homeName, 230f, 26f, 20f)
            drawCenterY(canvas, spec.homeName, xL + 90f, teamRowY, thp1, Paint.Align.LEFT)

            val thp2 = paint(pc.TEXT2, 26f, TF_MEDIUM)
            fitSize(thp2, spec.awayName, 230f, 26f, 20f)
            val awayLogoL = xR - 44f
            val awaySquareR = awayLogoL - 12f
            val awaySquareL = awaySquareR - 24f
            val awayNameRight = awaySquareL - 12f
            drawCenterY(canvas, spec.awayName, awayNameRight, teamRowY, thp2, Paint.Align.RIGHT)
            drawRound(canvas, awaySquareL, teamRowY - 12f, awaySquareR, teamRowY + 12f, 5f, paint(solidColor, 10f, TF_NORMAL))
            drawFitBitmap(canvas, awayLogo, awayLogoL + 22f, teamRowY - 22f, 44f, 44f)

            spec.seasonStats.forEachIndexed { i, m ->
                val ry = (b.top + 188 + i * 112).toFloat()
                val valY = ry + 26f

                val hp = paint(hatchColor, 40f, TF_BOLD)
                hp.fontFeatureSettings = "tnum"
                fitSize(hp, m.homeText, 220f, 40f, 26f)
                drawCenterY(canvas, m.homeText, xL, valY, hp, Paint.Align.LEFT)

                val lpLbl = paint(pc.TEXT2, 28f, TF_MEDIUM)
                fitSize(lpLbl, m.label, 170f, 28f, 22f)
                drawCenterY(canvas, m.label, cxMid, valY, lpLbl, Paint.Align.CENTER)

                val ap = paint(solidColor, 40f, TF_BOLD)
                ap.fontFeatureSettings = "tnum"
                fitSize(ap, m.awayText, 220f, 40f, 26f)
                drawCenterY(canvas, m.awayText, xR, valY, ap, Paint.Align.RIGHT)

                val barTop = ry + 54f
                val barH = 22f
                val r = barH / 2f
                val gapPx = 20f
                if (m.isPct) {
                    val halfW = ((barW - gapPx).coerceAtLeast(0f)) / 2f
                    drawRound(canvas, xL, barTop, xL + halfW, barTop + barH, r, paint(pc.TRACK, 10f, TF_NORMAL))
                    val lw = halfW * m.leftFill.coerceIn(0f, 1f)
                    if (lw > 0f) drawHatchRect(canvas, xL, barTop, xL + lw, barTop + barH, r, hatchColor)
                    val rx = xL + halfW + gapPx
                    drawRound(canvas, rx, barTop, xL + barW, barTop + barH, r, paint(pc.TRACK, 10f, TF_NORMAL))
                    val rw = halfW * m.rightFill.coerceIn(0f, 1f)
                    if (rw > 0f) drawRound(canvas, rx + halfW - rw, barTop, rx + halfW, barTop + barH, r, paint(solidColor, 10f, TF_NORMAL))
                } else {
                    val segs = EspnMatchMapping.splitBarSegments(barW, gapPx, m.shareLeft)
                    val leftEnd = xL + segs.first
                    val rightStart = xL + segs.second
                    val rightEnd = xL + barW
                    if (leftEnd > xL) drawHatchRect(canvas, xL, barTop, leftEnd, barTop + barH, r, hatchColor)
                    if (rightStart < rightEnd) drawRound(canvas, rightStart, barTop, rightEnd, barTop + barH, r, paint(solidColor, 10f, TF_NORMAL))
                }
            }

            val lastBarBottom = b.top + 188 + (spec.seasonStats.size - 1) * 112 + 54 + 22
            val noteP = paint(pc.SUB, 23f, TF_NORMAL)
            val noteStr = "场均失分越低越好；命中率按 100% 刻度显示，其余按双方数值比例划分"
            fitSize(noteP, noteStr, barW, 23f, 18f)
            drawCenterY(canvas, noteStr, xL, (lastBarBottom + 30).toFloat(), noteP, Paint.Align.LEFT)
        }
    }

    // turnBox (本场转折点)
    L.turnBox?.let { b ->
        if (spec.turningEvents.isNotEmpty()) {
            drawRound(canvas, b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(), 36f, paint(pc.INNER, 10f, TF_NORMAL))
            val xL = (b.left + 32).toFloat()
            val xR = (b.right - 32).toFloat()
            drawCenterY(canvas, "本场转折点", xL, (b.top + 46).toFloat(), paint(pc.INK, 32f, TF_BOLD), Paint.Align.LEFT)
            drawCenterY(canvas, "主胜概率", xR, (b.top + 46).toFloat(), paint(pc.SUB, 24f, TF_NORMAL), Paint.Align.RIGHT)
            spec.turningEvents.forEachIndexed { i, ev ->
                val rowTop = b.top + 88 + i * 92
                val cy = (rowTop + 46).toFloat()
                if (i > 0) drawHair(canvas, xL, xR, rowTop.toFloat(), pc.ROW_LINE)
                val tagPaint = paint(pc.RED, 24f, TF_BOLD)
                fitSize(tagPaint, ev.timeTag, 170f, 24f, 20f)
                val pillW = (tagPaint.measureText(ev.timeTag) + 36f).coerceIn(120f, 200f)
                drawRound(canvas, xL, cy - 23f, xL + pillW, cy + 23f, 23f, paint(pc.PILL, 10f, TF_NORMAL))
                drawCenterY(canvas, ev.timeTag, xL + pillW / 2f, cy, tagPaint, Paint.Align.CENTER)

                val wpPaint = paint(pc.SUB, 28f, TF_BOLD, Paint.Align.RIGHT)
                fitSize(wpPaint, "${ev.homeWpBefore}%→${ev.homeWpAfter}%", 260f, 28f, 22f)
                drawCenterY(canvas, "${ev.homeWpBefore}%→${ev.homeWpAfter}%", xR, cy, wpPaint, Paint.Align.RIGHT)

                val descPaint = paint(pc.INK, 28f, TF_MEDIUM, Paint.Align.LEFT)
                val descStart = xL + pillW + 22f
                val descMaxW = (xR - wpPaint.measureText("${ev.homeWpBefore}%→${ev.homeWpAfter}%") - 24f - descStart).coerceAtLeast(80f)
                fitSize(descPaint, ev.desc, descMaxW, 28f, 26f)
                drawCenterY(canvas, ev.desc, descStart, cy, descPaint, Paint.Align.LEFT)
            }
        }
    }

    // leaderBox (场次数据王 — 保持 LeadersCompareShell 行间 hairline 原样式)
    L.leaderBox?.let { b ->
        if (spec.leaders.isNotEmpty()) {
            drawModuleShell(canvas, b, pc)
            val xL = (b.left + 36).toFloat()
            val xR = (b.right - 36).toFloat()
            drawCenterY(canvas, "场次数据王", xL, (b.top + 48).toFloat(), paint(pc.INK, 40f, TF_BOLD), Paint.Align.LEFT)

            val teamRowY = (b.top + 102).toFloat()
            drawFitBitmap(canvas, homeLogo, xL + 26f, teamRowY - 26f, 52f, 52f)
            val hnp = paint(pc.INK, 32f, TF_BOLD)
            fitSize(hnp, spec.homeName, 280f, 32f, 22f)
            drawCenterY(canvas, spec.homeName, xL + 64f, teamRowY, hnp, Paint.Align.LEFT)
            val anp = paint(pc.INK, 32f, TF_BOLD)
            fitSize(anp, spec.awayName, 280f, 32f, 22f)
            drawCenterY(canvas, spec.awayName, xR - 64f, teamRowY, anp, Paint.Align.RIGHT)
            drawFitBitmap(canvas, awayLogo, xR - 26f, teamRowY - 26f, 52f, 52f)

            drawHair(canvas, xL, xR, (b.top + 144).toFloat(), pc.ROW_LINE)

            spec.leaders.forEachIndexed { i, row ->
                val ry = (b.top + 168 + i * 178).toFloat()
                if (i > 0) drawHair(canvas, xL, xR, ry - 14f, pc.ROW_LINE)
                val mainY = ry + 30f
                val nameY = ry + 88f
                val subY = ry + 136f

                drawAvatarCrop(canvas, imgMap[normImgUrl(row.home?.headshotUrl)], xL + 32f, mainY, 64f, row.home?.name, pc)
                val vp1 = paint(pc.INK, 42f, TF_BOLD)
                vp1.fontFeatureSettings = "tnum"
                fitSize(vp1, row.home?.valueText ?: "—", 180f, 42f, 24f)
                drawCenterY(canvas, row.home?.valueText ?: "—", xL + 80f, mainY, vp1, Paint.Align.LEFT)

                drawCenterY(canvas, row.label, (b.left + b.width / 2).toFloat(), mainY, paint(pc.TEXT2, 30f, TF_MEDIUM), Paint.Align.CENTER)

                val vp2 = paint(pc.INK, 42f, TF_BOLD)
                vp2.fontFeatureSettings = "tnum"
                fitSize(vp2, row.away?.valueText ?: "—", 180f, 42f, 24f)
                drawCenterY(canvas, row.away?.valueText ?: "—", xR - 80f, mainY, vp2, Paint.Align.RIGHT)
                drawAvatarCrop(canvas, imgMap[normImgUrl(row.away?.headshotUrl)], xR - 32f, mainY, 64f, row.away?.name, pc)

                val np1 = paint(if (row.home != null) pc.INK else pc.SUB, 27f, TF_MEDIUM)
                val hTag = row.home?.statusTag
                val nameMax1 = if (!hTag.isNullOrBlank()) 245f else 330f
                fitSize(np1, row.home?.name ?: "暂无", nameMax1, 27f, 19f)
                drawCenterY(canvas, row.home?.name ?: "暂无", xL, nameY, np1, Paint.Align.LEFT)
                if (!hTag.isNullOrBlank()) {
                    val nw = np1.measureText(row.home?.name ?: "")
                    val tp = paint(pc.injuryDotColor(hTag), 23f, TF_BOLD)
                    fitSize(tp, hTag, 72f, 23f, 17f)
                    drawCenterY(canvas, hTag, (xL + nw + 10f).coerceAtMost(xL + 322f), nameY, tp, Paint.Align.LEFT)
                }

                val np2 = paint(if (row.away != null) pc.INK else pc.SUB, 27f, TF_MEDIUM)
                fitSize(np2, row.away?.name ?: "暂无", 330f, 27f, 19f)
                drawCenterY(canvas, row.away?.name ?: "暂无", xR, nameY, np2, Paint.Align.RIGHT)

                val hs = row.home?.subText.orEmpty()
                if (hs.isNotEmpty()) {
                    val sp1 = paint(pc.SUB, 23f, TF_NORMAL)
                    fitSize(sp1, hs, 330f, 23f, 17f)
                    drawCenterY(canvas, hs, xL, subY, sp1, Paint.Align.LEFT)
                }
                val asub = row.away?.subText.orEmpty()
                if (asub.isNotEmpty()) {
                    val sp2 = paint(pc.SUB, 23f, TF_NORMAL)
                    fitSize(sp2, asub, 330f, 23f, 17f)
                    drawCenterY(canvas, asub, xR, subY, sp2, Paint.Align.RIGHT)
                }
            }
        }
    }

    // statBox (两队数据对比 — 对齐 TeamStatsCompareCard)
    L.statBox?.let { b ->
        if (spec.stats.isNotEmpty()) {
            drawModuleShell(canvas, b, pc)
            val xL = (b.left + 36).toFloat()
            val xR = (b.right - 36).toFloat()
            val barW = (b.width - 72).toFloat()
            val cxMid = (b.left + b.width / 2).toFloat()

            val brandPair = TeamBrandColors.comparisonColors(spec.homeName, spec.awayName, dark)
            val hatchColor = android.graphics.Color.parseColor(brandPair.first).toLong() and 0xFFFFFFFFL
            val solidColor = android.graphics.Color.parseColor(brandPair.second).toLong() and 0xFFFFFFFFL

            drawCenterY(canvas, "两队数据对比", xL, (b.top + 48).toFloat(), paint(pc.INK, 40f, TF_BOLD), Paint.Align.LEFT)

            // team header row with HatchSwatch / solid swatch + team badges
            val teamRowY = (b.top + 102).toFloat()
            drawFitBitmap(canvas, homeLogo, xL + 26f, teamRowY - 26f, 52f, 52f)
            drawHatchRect(canvas, xL + 62f, teamRowY - 13f, xL + 88f, teamRowY + 13f, 6f, hatchColor)
            val thp1 = paint(pc.TEXT2, 27f, TF_MEDIUM)
            fitSize(thp1, spec.homeName, 230f, 27f, 20f)
            drawCenterY(canvas, spec.homeName, xL + 100f, teamRowY, thp1, Paint.Align.LEFT)

            val thp2 = paint(pc.TEXT2, 27f, TF_MEDIUM)
            fitSize(thp2, spec.awayName, 230f, 27f, 20f)
            val awNameW = thp2.measureText(spec.awayName).coerceAtMost(230f)
            val awayLogoL = xR - 52f
            val awaySquareR = awayLogoL - 12f
            val awaySquareL = awaySquareR - 26f
            val awayNameRight = awaySquareL - 12f
            drawCenterY(canvas, spec.awayName, awayNameRight, teamRowY, thp2, Paint.Align.RIGHT)
            drawRound(canvas, awaySquareL, teamRowY - 13f, awaySquareR, teamRowY + 13f, 6f, paint(solidColor, 10f, TF_NORMAL))
            drawFitBitmap(canvas, awayLogo, awayLogoL + 26f, teamRowY - 26f, 52f, 52f)
            drawHair(canvas, xL, xR, (b.top + 144).toFloat(), pc.ROW_LINE)

            spec.stats.forEachIndexed { i, row ->
                val iy = (b.top + 162 + i * 118).toFloat()
                val valY = iy + 28f

                // home value + (detail)
                val hp = paint(pc.INK, 42f, TF_BOLD)
                hp.fontFeatureSettings = "tnum"
                fitSize(hp, row.homeText, 180f, 42f, 26f)
                drawCenterY(canvas, row.homeText, xL, valY, hp, Paint.Align.LEFT)
                var hRight = xL + hp.measureText(row.homeText)
                if (!row.homeDetail.isNullOrBlank()) {
                    val dp1 = paint(pc.SUB, 28f, TF_NORMAL)
                    fitSize(dp1, "(${row.homeDetail})", 104f, 28f, 20f)
                    drawCenterY(canvas, "(${row.homeDetail})", hRight + 10f, valY, dp1, Paint.Align.LEFT)
                    hRight += 10f + dp1.measureText("(${row.homeDetail})")
                }

                val lpLbl = paint(pc.TEXT2, 30f, TF_MEDIUM)
                fitSize(lpLbl, row.label, 170f, 30f, 22f)
                drawCenterY(canvas, row.label, cxMid, valY, lpLbl, Paint.Align.CENTER)

                val ap = paint(pc.INK, 42f, TF_BOLD)
                ap.fontFeatureSettings = "tnum"
                fitSize(ap, row.awayText, 180f, 42f, 26f)
                drawCenterY(canvas, row.awayText, xR, valY, ap, Paint.Align.RIGHT)
                if (!row.awayDetail.isNullOrBlank()) {
                    val dp2 = paint(pc.SUB, 28f, TF_NORMAL)
                    fitSize(dp2, "(${row.awayDetail})", 104f, 28f, 20f)
                    val awTextW = ap.measureText(row.awayText)
                    drawCenterY(canvas, "(${row.awayDetail})", xR - awTextW - 10f, valY, dp2, Paint.Align.RIGHT)
                }

                // bar canvas identical logic to TeamStatsCompareCard
                val barTop = iy + 62f
                val barH = 22f
                val r = barH / 2f
                val gapPx = 20f
                if (row.isPct) {
                    val halfW = ((barW - gapPx).coerceAtLeast(0f)) / 2f
                    drawRound(canvas, xL, barTop, xL + halfW, barTop + barH, r, paint(pc.TRACK, 10f, TF_NORMAL))
                    val lw = halfW * row.leftFill.coerceIn(0f, 1f)
                    if (lw > 0f) {
                        drawHatchRect(canvas, xL, barTop, xL + lw, barTop + barH, r, hatchColor)
                    }
                    val rx = xL + halfW + gapPx
                    drawRound(canvas, rx, barTop, xL + barW, barTop + barH, r, paint(pc.TRACK, 10f, TF_NORMAL))
                    val rw = halfW * row.rightFill.coerceIn(0f, 1f)
                    if (rw > 0f) {
                        drawRound(canvas, rx + halfW - rw, barTop, rx + halfW, barTop + barH, r, paint(solidColor, 10f, TF_NORMAL))
                    }
                } else {
                    val segs = EspnMatchMapping.splitBarSegments(barW, gapPx, row.shareLeft)
                    val leftEnd = xL + segs.first
                    val rightStart = xL + segs.second
                    val rightEnd = xL + barW
                    if (leftEnd > xL) {
                        drawHatchRect(canvas, xL, barTop, leftEnd, barTop + barH, r, hatchColor)
                    }
                    if (rightStart < rightEnd) {
                        drawRound(canvas, rightStart, barTop, rightEnd, barTop + barH, r, paint(solidColor, 10f, TF_NORMAL))
                    }
                }
            }

            val lastBarBottom = b.top + 162 + (spec.stats.size - 1) * 118 + 62 + 22
            val noteP = paint(pc.SUB, 24f, TF_NORMAL)
            fitSize(noteP, "命中率按 100% 刻度显示，其余指标按两者数值比例绘制", barW, 24f, 19f)
            drawCenterY(canvas, "命中率按 100% 刻度显示，其余指标按两者数值比例绘制", xL, (lastBarBottom + 34).toFloat(), noteP, Paint.Align.LEFT)
        }
    }

    // injBox (伤停名单 — 对齐 InjuriesInsightCard)
    L.injBox?.let { b ->
        val inj = spec.injuries
        if (inj != null) {
            drawModuleShell(canvas, b, pc)
            val xL = (b.left + 34).toFloat()
            val xR = (b.right - 34).toFloat()
            drawCenterY(canvas, "伤停名单", xL, (b.top + 52).toFloat(), paint(pc.INK, 44f, TF_BOLD), Paint.Align.LEFT)
            drawHair(canvas, xL, xR, (b.top + 96).toFloat(), pc.ROW_LINE)

            val groups = listOfNotNull(
                if (inj.homeRows.isNotEmpty()) Triple(true, spec.homeName, inj.homeRows) else null,
                if (inj.awayRows.isNotEmpty()) Triple(false, spec.awayName, inj.awayRows) else null,
            )
            var cursorY = (b.top + 96).toFloat()
            groups.forEachIndexed { gIdx, group ->
                if (gIdx > 0) {
                    cursorY += 22f
                    drawHair(canvas, xL, xR, cursorY, pc.ROW_LINE)
                }
                val groupTop = cursorY
                val logo = if (group.first) homeLogo else awayLogo
                val teamName = group.second
                drawFitBitmap(canvas, logo, xL + 24f, groupTop + 8f, 48f, 48f)
                val gtp = paint(pc.INK, 30f, TF_BOLD)
                fitSize(gtp, teamName, 500f, 30f, 22f)
                drawCenterY(canvas, teamName, xL + 60f, groupTop + 32f, gtp, Paint.Align.LEFT)

                val nameX = xL + 76f
                val statusX = xL + 430f
                val colP = paint(pc.SUB, 24f, TF_MEDIUM)
                drawCenterY(canvas, "姓名", nameX, groupTop + 80f, colP, Paint.Align.LEFT)
                drawCenterY(canvas, "状态", statusX, groupTop + 80f, colP, Paint.Align.LEFT)
                drawCenterY(canvas, "预计回归", xR, groupTop + 80f, colP, Paint.Align.RIGHT)

                val chHairY = groupTop + 102f
                drawHair(canvas, xL, xR, chHairY, pc.ROW_LINE)

                val rows = group.third
                rows.forEachIndexed { idx, entry ->
                    val ry = chHairY + idx * 108f
                    val rcY = ry + 54f
                    if (idx % 2 == 1) {
                        drawRound(canvas, xL - 10f, ry + 3f, xR + 10f, ry + 105f, 10f, paint(pc.INNER, 10f, TF_NORMAL))
                    }
                    drawAvatarCrop(canvas, imgMap[normImgUrl(entry.headshotUrl)], xL + 27f, rcY, 54f, entry.name, pc)

                    val np = paint(pc.INK, 27f, TF_BOLD)
                    fitSize(np, entry.name, 240f, 27f, 20f)
                    drawCenterY(canvas, entry.name, nameX, rcY - 17f, np, Paint.Align.LEFT)
                    if (entry.positionAbbr.isNotBlank()) {
                        drawCenterY(canvas, entry.positionAbbr, nameX, rcY + 21f, paint(pc.SUB, 21f, TF_NORMAL), Paint.Align.LEFT)
                    }

                    canvas.drawCircle(statusX + 7f, rcY - 17f, 7f, paint(pc.injuryDotColor(entry.statusCn), 14f, TF_NORMAL))
                    val stp = paint(pc.INK, 27f, TF_MEDIUM)
                    fitSize(stp, entry.statusCn, 170f, 27f, 20f)
                    drawCenterY(canvas, entry.statusCn, statusX + 22f, rcY - 17f, stp, Paint.Align.LEFT)
                    if (entry.detailText.isNotBlank()) {
                        val dp = paint(pc.SUB, 22f, TF_NORMAL)
                        fitSize(dp, entry.detailText, 250f, 22f, 17f)
                        drawCenterY(canvas, entry.detailText, statusX, rcY + 21f, dp, Paint.Align.LEFT)
                    }

                    val rp = paint(pc.TEXT2, 27f, TF_NORMAL)
                    fitSize(rp, entry.returnText, 155f, 27f, 20f)
                    drawCenterY(canvas, entry.returnText, xR, rcY, rp, Paint.Align.RIGHT)
                }
                cursorY = chHairY + rows.size * 108f
            }

            drawCenterY(canvas, "临场状态可能变动，仅供参考", xL, cursorY + 35f, paint(pc.SUB, 26f, TF_NORMAL), Paint.Align.LEFT)
        }
    }

    drawPosterBrandFooter(canvas, L.innerLeft, L.innerWidth, L.footerY, brandLogo, pc)

    bmp
}
