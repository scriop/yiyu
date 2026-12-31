package com.yiyu.app.poster

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import coil3.BitmapImage
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

data class ThreadPosterDrawSpec(
    val boardName: String,
    val title: String,
    val authorLine: String,
    val timeText: String,
    val bodyText: String,
    val lights: Int,
    val replies: Int,
    val tid: String,
    val imageUrl: String? = null,
    val totalImageCount: Int = 0,
)

private suspend fun loadThreadPosterImageOnce(appContext: Context, u: String): Bitmap? = withTimeoutOrNull(4500L) {
    try {
        val result = SingletonImageLoader.get(appContext).execute(
            ImageRequest.Builder(appContext)
                .data(u)
                .size(1080, 2400)
                .scale(coil3.size.Scale.FIT)
                .allowHardware(false)
                .build(),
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
            val w = image.width.coerceAtMost(1080)
            val h = image.height.coerceAtMost(2400)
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

private suspend fun loadThreadPosterImage(appContext: Context, u: String): Bitmap? {
    val first = loadThreadPosterImageOnce(appContext, u)
    if (first != null) return first
    kotlinx.coroutines.delay(150L)
    return loadThreadPosterImageOnce(appContext, u)
}

suspend fun renderThreadPoster(context: Context, spec: ThreadPosterDrawSpec, dark: Boolean = false): Bitmap = withContext(Dispatchers.IO) {
    val pc = posterColorsFor(dark)
    val appContext = context.applicationContext
    val loadedImg: Bitmap? = if (!spec.imageUrl.isNullOrBlank()) {
        val u = normImgUrl(spec.imageUrl) ?: spec.imageUrl
        try {
            loadThreadPosterImage(appContext, u)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            null
        }
    } else {
        null
    }
    val hasImg = loadedImg != null && loadedImg.width > 0 && loadedImg.height > 0

    val titlePaint = paint(pc.INK, 48f, TF_BOLD)
    val bodyPaint = paint(pc.INK, 34f, TF_NORMAL)
    val tLines = wrapPosterTextFull(spec.title, 920f) { t -> titlePaint.measureText(t) }
    val bodySource = spec.bodyText.ifBlank { "（无文字正文）" }
    val allBodyLines = wrapPosterTextFull(bodySource, (920 - 64).toFloat()) { t -> bodyPaint.measureText(t) }
    val boxSpec = if (hasImg) posterImageBoxSpec(loadedImg.width, loadedImg.height) else null
    val budgetLines = maxBodyLinesWithinBudget(tLines.size.coerceAtLeast(1), boxSpec?.boxH)
    val bLines = if (allBodyLines.size <= budgetLines) {
        allBodyLines
    } else {
        wrapPosterText(bodySource, (920 - 64).toFloat(), budgetLines) { t -> bodyPaint.measureText(t) }
    }
    val L = computeThreadPosterLayout(tLines.size.coerceAtLeast(1), bLines.size.coerceAtLeast(1), boxSpec?.boxH)
    val brandLogo = loadPosterBrandLogo(context)

    val bitmap = Bitmap.createBitmap(1080, L.canvasHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawPosterBaseCard(canvas, PosterBox(36, 36, 1008, canvas.height - 72), pc)

    val boardLabel = shortPosterText(spec.boardName, 8).ifBlank { "虎扑帖子" }
    val pillTp = paint(pc.PILL_INK, 28f, TF_BOLD)
    fitSize(pillTp, boardLabel, 480f, 28f, 22f)
    val pillW = (pillTp.measureText(boardLabel) + 48f).coerceAtMost(520f)
    drawRound(canvas, 80f, 80f, 80f + pillW, 132f, 26f, paint(pc.PILL, 10f, TF_NORMAL))
    drawCenterY(canvas, boardLabel, 80f + pillW / 2f, 106f, pillTp, Paint.Align.CENTER)

    val rightTop = paint(pc.SUB, 28f, TF_NORMAL)
    fitSize(rightTop, "虎扑社区 · 神帖分享", 380f, 28f, 22f)
    drawCenterY(canvas, "虎扑社区 · 神帖分享", 1000f, 106f, rightTop, Paint.Align.RIGHT)

    titlePaint.textSize = 48f
    tLines.forEachIndexed { idx, line ->
        drawCenterY(canvas, line, 80f, L.titleBox.top + 32f + idx * 64f, titlePaint, Paint.Align.LEFT)
    }

    val metaLeftP = paint(pc.SUB, 26f, TF_NORMAL)
    fitSize(metaLeftP, spec.authorLine, 470f, 26f, 20f)
    drawCenterY(canvas, spec.authorLine, 80f, L.metaBox.top + 18f, metaLeftP, Paint.Align.LEFT)
    val metaRightP = paint(pc.SUB, 26f, TF_NORMAL)
    fitSize(metaRightP, spec.timeText, 420f, 26f, 20f)
    drawCenterY(canvas, spec.timeText, 1000f, L.metaBox.top + 18f, metaRightP, Paint.Align.RIGHT)

    drawRound(canvas, L.bodyBox.left.toFloat(), L.bodyBox.top.toFloat(), L.bodyBox.right.toFloat(), L.bodyBox.bottom.toFloat(), 32f, paint(pc.INNER, 10f, TF_NORMAL))
    bodyPaint.textSize = 34f
    bLines.forEachIndexed { idx, line ->
        drawCenterY(canvas, line, 112f, L.bodyBox.top + 32f + 27f + idx * 54f, bodyPaint, Paint.Align.LEFT)
    }

    if (L.imgBox != null && hasImg && boxSpec != null) {
        val dst = RectF(
            L.imgBox.left.toFloat(),
            L.imgBox.top.toFloat(),
            L.imgBox.right.toFloat(),
            L.imgBox.bottom.toFloat(),
        )
        val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val clip = Path().apply { addRoundRect(dst, 28f, 28f, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(clip)
        canvas.drawBitmap(loadedImg, null, dst, imgPaint)
        canvas.restore()

        if (spec.totalImageCount > 1) {
            val countTxt = "共 ${minOf(spec.totalImageCount, 99)} 图 · 查看原帖"
            val cp = paint(0xFFFFFFFFL, 24f, TF_BOLD)
            val cpW = cp.measureText(countTxt) + 36f
            val pR = L.imgBox.right - 20f
            val pB = L.imgBox.bottom - 20f
            val pL = pR - cpW
            val pT = pB - 56f
            drawRound(canvas, pL, pT, pR, pB, 28f, paint(0x9E0F1218L, 10f, TF_NORMAL))
            drawCenterY(canvas, countTxt, (pL + pR) / 2f, (pT + pB) / 2f, cp, Paint.Align.CENTER)
        }
    }

    val interLeftP = paint(pc.TEXT2, 30f, TF_BOLD)
    val interLeftText = "点亮 ${spec.lights}   ·   回复 ${spec.replies}"
    fitSize(interLeftP, interLeftText, 560f, 30f, 22f)
    drawCenterY(canvas, interLeftText, 80f, L.interactTop + 22f, interLeftP, Paint.Align.LEFT)
    val interRightP = paint(pc.SUB, 26f, TF_NORMAL)
    drawCenterY(canvas, "bbs.hupu.com", 1000f, L.interactTop + 22f, interRightP, Paint.Align.RIGHT)

    val srcP = paint(pc.SUB, 25f, TF_NORMAL)
    fitSize(srcP, THREAD_SOURCE_NOTE, 920f, 25f, 20f)
    drawCenterY(canvas, THREAD_SOURCE_NOTE, 80f, L.sourceTop + 18f, srcP, Paint.Align.LEFT)

    drawPosterBrandFooter(canvas, innerLeft = 80, innerWidth = 920, footerY = L.footerY, brandLogo = brandLogo, pc = pc)
    bitmap
}
