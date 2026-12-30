package com.yiyu.app.poster

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun drawLeaderModuleShell(canvas: Canvas, b: PosterBox, pc: PosterColors) {
    drawRound(canvas, b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(), 32f, paint(pc.INNER, 10f, TF_NORMAL))
    val ring = paint(pc.RING, 10f, TF_NORMAL).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    canvas.drawRoundRect(android.graphics.RectF(b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat()), 32f, 32f, ring)
}

suspend fun renderAthleteLeaderPoster(context: Context, d: AthleteLeaderPosterData, dark: Boolean = false): Bitmap = withContext(Dispatchers.IO) {
    val pc = posterColorsFor(dark)
    val L = computeAthleteLeaderPosterLayout(d.rows.size)
    val imgMap = loadAllImages(context, emptyList(), d.rows.map { it.headshotUrl })
    val brandLogo = loadPosterBrandLogo(context)

    val bitmap = Bitmap.createBitmap(L.canvasWidth, L.canvasHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawPosterBaseCard(canvas, L.card, pc)

    val pillLabel = d.pillLabel.ifBlank { "球员榜" }
    val pillTextPaint = paint(0xFFFFFFFFL, 28f, TF_BOLD)
    fitSize(pillTextPaint, pillLabel, 420f, 28f, 20f)
    val pillW = (pillTextPaint.measureText(pillLabel) + 56f).coerceAtMost(420f)
    drawRound(canvas, 80f, 76f, 80f + pillW, 132f, 28f, paint(pc.RED, 10f, TF_NORMAL))
    drawCenterY(canvas, pillLabel, 80f + pillW / 2f, 104f, pillTextPaint, Paint.Align.CENTER)
    drawCenterY(canvas, d.subtitle, 1000f, 104f, paint(pc.SUB, 28f, TF_MEDIUM), Paint.Align.RIGHT)
    drawCenterY(canvas, "球员单赛季场均榜", 80f, 182f, paint(pc.INK, 40f, TF_BOLD), Paint.Align.LEFT)

    val b = L.listBox
    drawLeaderModuleShell(canvas, b, pc)
    val leftEdge = 112f
    val rightEdge = 968f
    val maxValue = d.rows.maxOfOrNull { it.valueText.removeSuffix("%").trim().toDoubleOrNull() ?: 0.0 } ?: 0.0
    val trackLeft = 478f
    val trackRight = 756f
    val trackW = trackRight - trackLeft
    val valueRightX = 932f

    d.rows.forEachIndexed { i, row ->
        val rowTop = athleteLeaderRowTop(b.top, i)
        val cy = rowTop + LEADER_POSTER_ROW_H / 2f

        if (row.rank in 1..3) {
            canvas.drawCircle(148f, cy, 22f, paint(pc.RED, 10f, TF_BOLD))
            drawCenterY(canvas, row.rank.toString(), 148f, cy, paint(0xFFFFFFFFL, 24f, TF_BOLD), Paint.Align.CENTER)
        } else {
            drawCenterY(canvas, row.rank.toString(), 148f, cy, paint(pc.SUB, 26f, TF_BOLD), Paint.Align.CENTER)
        }

        drawAvatarCrop(canvas, imgMap[normImgUrl(row.headshotUrl)], 214f, cy, 56f, row.nameText, pc)

        val namePaint = paint(pc.INK, 30f, TF_BOLD)
        fitSize(namePaint, row.nameText, 204f, 30f, 16f)
        drawCenterY(canvas, row.nameText, 258f, cy - 16f, namePaint, Paint.Align.LEFT)

        val teamPaint = paint(pc.SUB, 24f, TF_NORMAL)
        fitSize(teamPaint, row.teamText, 204f, 24f, 18f)
        drawCenterY(canvas, row.teamText, 258f, cy + 22f, teamPaint, Paint.Align.LEFT)

        drawRound(canvas, trackLeft, cy - 5f, trackRight, cy + 5f, 5f, paint(pc.TRACK, 10f, TF_NORMAL))
        val frac = athleteLeaderBarFraction(row.valueText, maxValue, d.isPercent)
        if (frac > 0f) {
            drawRound(canvas, trackLeft, cy - 5f, trackLeft + trackW * frac, cy + 5f, 5f, paint(pc.RED, 10f, TF_NORMAL))
        }

        val valuePaint = paint(pc.INK, 36f, TF_BOLD).apply { fontFeatureSettings = "tnum" }
        fitSize(valuePaint, row.valueText, 160f, 36f, 24f)
        drawCenterY(canvas, row.valueText, valueRightX, cy, valuePaint, Paint.Align.RIGHT)

        if (i < d.rows.lastIndex) {
            drawHair(canvas, leftEdge, rightEdge, (rowTop + LEADER_POSTER_ROW_H - 1).toFloat(), pc.HAIR)
        }
    }

    val notePaint = paint(pc.SUB, 25f, TF_NORMAL)
    fitSize(notePaint, d.noteText, 900f, 25f, 20f)
    drawCenterY(canvas, d.noteText, 540f, L.noteBox.top + L.noteBox.height / 2f, notePaint, Paint.Align.CENTER)

    drawPosterBrandFooter(canvas, innerLeft = 80, innerWidth = 920, footerY = L.stack.footerY, brandLogo = brandLogo, pc = pc)
    bitmap
}
