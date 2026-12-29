package com.yiyu.app.poster

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

suspend fun renderCareerHighlightPoster(context: Context, d: CareerHighlightPosterData, dark: Boolean = false): Bitmap = withContext(Dispatchers.IO) {
    val pc = posterColorsFor(dark)
    val avatars = loadPlayerPosterImages(context, listOf(d.avatarUrl), reqSize = 400)
    val logos = loadPlayerPosterImages(context, listOf(d.logoUrl), reqSize = 300)
    val brandLogo = loadPosterBrandLogo(context)
    val honors = d.honors.take(4)
    val stack = computePosterStack(left = 80, width = 920, startY = 392, sectionHeights = careerHighlightHeights(honors.size))

    val bitmap = Bitmap.createBitmap(1080, stack.canvasHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawPosterBaseCard(canvas, PosterBox(36, 36, 1008, canvas.height - 72), pc)

    val pillText = "生涯高光"
    val pillTp = paint(pc.PILL_INK, 28f, TF_BOLD)
    val pillW = pillTp.measureText(pillText) + 48f
    drawRound(canvas, 80f, 80f, 80f + pillW, 132f, 26f, paint(pc.PILL, 10f, TF_NORMAL))
    drawCenterY(canvas, pillText, 80f + pillW / 2f, 106f, pillTp, Paint.Align.CENTER)
    val stageP = paint(pc.SUB, 26f, TF_NORMAL)
    fitSize(stageP, d.stageLabel, 420f, 26f, 20f)
    drawCenterY(canvas, d.stageLabel, 1000f, 106f, stageP, Paint.Align.RIGHT)

    val avatarBmp = normImgUrl(d.avatarUrl)?.let { avatars[it] }
    drawAvatarCrop(canvas, avatarBmp, cx = 178f, cy = 264f, d = 176f, fallbackName = d.name, pc = pc)
    val logoBmp = normImgUrl(d.logoUrl)?.let { logos[it] }
    drawTeamLogo(canvas, logoBmp, d.name, cx = 944f, topY = 220f, boxSize = 88f, pc = pc)

    val nameP = paint(pc.INK, 54f, TF_BOLD)
    fitSize(nameP, d.name, 564f, 54f, 30f)
    drawCenterY(canvas, d.name, 312f, 230f, nameP, Paint.Align.LEFT)
    val subP = paint(pc.TEXT2, 30f, TF_NORMAL)
    fitSize(subP, d.subLine, 564f, 30f, 22f)
    drawCenterY(canvas, d.subLine, 312f, 298f, subP, Paint.Align.LEFT)

    val b0 = stack.boxes[0]
    drawRound(canvas, b0.left.toFloat(), b0.top.toFloat(), b0.right.toFloat(), b0.bottom.toFloat(), 36f, paint(pc.INNER, 10f, TF_NORMAL))
    val labels0 = listOf("生涯总得分", "生涯总篮板", "生涯总助攻")
    val colW0 = (920f - 64f) / 3f
    labels0.forEachIndexed { i, label ->
        val cx = b0.left + 32f + colW0 * (i + 0.5f)
        val lp = paint(pc.SUB, 30f, TF_NORMAL)
        fitSize(lp, label, colW0 - 12f, 30f, 22f)
        drawCenterY(canvas, label, cx, b0.top + 46f, lp, Paint.Align.CENTER)
        val vp = paint(if (i == 0) pc.RED else pc.INK, 54f, TF_BOLD)
        val v = d.totalValues.getOrElse(i) { "—" }
        fitSize(vp, v, colW0 - 16f, 54f, 32f)
        drawCenterY(canvas, v, cx, b0.top + 126f, vp, Paint.Align.CENTER)
    }

    val b1 = stack.boxes[1]
    drawRound(canvas, b1.left.toFloat(), b1.top.toFloat(), b1.right.toFloat(), b1.bottom.toFloat(), 36f, paint(pc.INNER, 10f, TF_NORMAL))
    drawCenterY(canvas, "生涯最高（单场）", b1.left + 32f, b1.top + 44f, paint(pc.INK, 28f, TF_BOLD), Paint.Align.LEFT)
    val labels1 = listOf("得分", "篮板", "助攻", "抢断", "盖帽", "三分命中")
    val colW1 = (920f - 64f) / 3f
    labels1.forEachIndexed { i, label ->
        val r = i / 3
        val c = i % 3
        val cx = b1.left + 32f + colW1 * (c + 0.5f)
        val cy = b1.top + 126f + r * 136f
        val vp = paint(pc.INK, 44f, TF_BOLD)
        val v = d.maxValues.getOrElse(i) { "—" }
        fitSize(vp, v, colW1 - 16f, 44f, 28f)
        drawCenterY(canvas, v, cx, cy, vp, Paint.Align.CENTER)
        drawCenterY(canvas, label, cx, cy + 42f, paint(pc.SUB, 24f, TF_NORMAL), Paint.Align.CENTER)
    }

    if (honors.isNotEmpty() && stack.boxes.size > 2) {
        val b2 = stack.boxes[2]
        drawRound(canvas, b2.left.toFloat(), b2.top.toFloat(), b2.right.toFloat(), b2.bottom.toFloat(), 36f, paint(pc.INNER, 10f, TF_NORMAL))
        drawCenterY(canvas, "代表荣誉", b2.left + 32f, b2.top + 44f, paint(pc.INK, 28f, TF_BOLD), Paint.Align.LEFT)
        honors.forEachIndexed { i, h ->
            val cy = b2.top + 108f + i * 64f
            if (i > 0) {
                canvas.drawRect(b2.left + 32f, cy - 32f, b2.right - 32f, cy - 32f + 1.5f, paint(pc.ROW_LINE, 10f, TF_NORMAL))
            }
            val np = paint(pc.INK, 28f, TF_MEDIUM)
            fitSize(np, h.name, 230f, 28f, 20f)
            drawCenterY(canvas, h.name, b2.left + 32f, cy, np, Paint.Align.LEFT)
            val yp = paint(pc.SUB, 24f, TF_NORMAL)
            fitSize(yp, h.years, 530f, 24f, 18f)
            drawCenterY(canvas, h.years, b2.left + 272f, cy, yp, Paint.Align.LEFT)
            drawCenterY(canvas, h.countText, b2.right - 32f, cy, paint(pc.RED, 28f, TF_BOLD), Paint.Align.RIGHT)
        }
    }

    drawPosterBrandFooter(canvas, innerLeft = 80, innerWidth = 920, footerY = stack.footerY, brandLogo = brandLogo, pc = pc)
    bitmap
}
