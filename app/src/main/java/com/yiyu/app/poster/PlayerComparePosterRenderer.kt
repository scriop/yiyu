package com.yiyu.app.poster

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import com.yiyu.app.data.comparePosterMetricStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

private fun drawCompareModuleShell(canvas: Canvas, b: PosterBox, pc: PosterColors) {
    drawRound(canvas, b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(), 36f, paint(pc.CARD, 10f, TF_NORMAL))
    val ring = paint(pc.RING, 10f, TF_NORMAL).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    canvas.drawRoundRect(android.graphics.RectF(b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat()), 36f, 36f, ring)
}

private fun hexColorStringForPc(argb: Long): String = java.lang.Long.toHexString(argb)

suspend fun renderPlayerComparePoster(context: Context, d: PlayerComparePosterData, dark: Boolean = false): Bitmap = withContext(Dispatchers.IO) {
    val pc = posterColorsFor(dark)
    val appContext = context.applicationContext
    val L = computePlayerComparePosterLayout(d.metrics.size)
    val brandA = comparePosterHexLong(d.brandAHex, pc.BRAND_INK)
    val brandB = comparePosterHexLong(d.brandBHex, pc.RED)

    val imgs = coroutineScope {
        val a = async { d.leftHeadshotUrl?.let { loadOneImage(appContext, it, 256) } }
        val b = async { d.rightHeadshotUrl?.let { loadOneImage(appContext, it, 256) } }
        val la = async { d.leftLogoUrl?.let { loadOneImage(appContext, it, 128) } }
        val lb = async { d.rightLogoUrl?.let { loadOneImage(appContext, it, 128) } }
        listOf(a.await(), b.await(), la.await(), lb.await())
    }
    val bmpA = imgs[0]
    val bmpB = imgs[1]
    val logoA = imgs[2]
    val logoB = imgs[3]
    val brandLogo = loadPosterBrandLogo(context)

    val bitmap = Bitmap.createBitmap(L.canvasWidth, L.canvasHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawPosterBaseCard(canvas, L.card, pc)

    val topPillLabel = "球员横向对比"
    val topPillMeasure = paint(pc.PILL_INK, 28f, TF_BOLD)
    fitSize(topPillMeasure, topPillLabel, 252f, 28f, 20f)
    val topPillW = (topPillMeasure.measureText(topPillLabel) + 44f).coerceAtMost(280f)
    drawPillCentered(canvas, 80f + topPillW / 2f, 88f, 48f, 24f, pc.PILL, topPillLabel, pc.PILL_INK, 28f, 280f)
    val fp = paint(pc.SUB, 28f, TF_NORMAL)
    fitSize(fp, d.filterLabel, 560f, 28f, 22f)
    drawCenterY(canvas, d.filterLabel, 1000f, 112f, fp, Paint.Align.RIGHT)

    val headTop = 176f
    val headH = 290f
    drawRound(canvas, 80f, headTop, 510f, headTop + headH, 32f, paint(pc.INNER, 10f, TF_NORMAL))
    drawRound(canvas, 570f, headTop, 1000f, headTop + headH, 32f, paint(pc.INNER, 10f, TF_NORMAL))

    drawAvatarCrop(canvas, bmpA, 295f, headTop + 96f, 132f, d.leftName, pc)
    drawAvatarCrop(canvas, bmpB, 785f, headTop + 96f, 132f, d.rightName, pc)

    val namePA = paint(pc.INK, 40f, TF_BOLD)
    fitSize(namePA, d.leftName, 380f, 40f, 26f)
    drawCenterY(canvas, d.leftName, 295f, headTop + 196f, namePA, Paint.Align.CENTER)
    val namePB = paint(pc.INK, 40f, TF_BOLD)
    fitSize(namePB, d.rightName, 380f, 40f, 26f)
    drawCenterY(canvas, d.rightName, 785f, headTop + 196f, namePB, Paint.Align.CENTER)

    fun drawTeamLine(name: String, logo: Bitmap?, cx: Float, cy: Float) {
        val tp = paint(pc.SUB, 26f, TF_NORMAL)
        fitSize(tp, name, 260f, 26f, 20f)
        val tw = tp.measureText(name)
        val total = if (logo != null) 36f + 10f + tw else tw
        val startX = cx - total / 2f
        if (logo != null) {
            val dst = android.graphics.RectF(startX, cy - 18f, startX + 36f, cy + 18f)
            canvas.drawBitmap(logo, null, dst, paint(pc.INNER, 10f, TF_NORMAL))
        }
        drawCenterY(canvas, name, if (logo != null) startX + 46f else startX, cy, tp, Paint.Align.LEFT)
    }
    drawTeamLine(d.leftTeamName, logoA, 295f, headTop + 244f)
    drawTeamLine(d.rightTeamName, logoB, 785f, headTop + 244f)

    drawRound(canvas, 295f - 60f, headTop + headH - 20f, 295f + 60f, headTop + headH - 10f, 5f, paint(brandA, 10f, TF_NORMAL))
    drawRound(canvas, 785f - 60f, headTop + headH - 20f, 785f + 60f, headTop + headH - 10f, 5f, paint(brandB, 10f, TF_NORMAL))

    canvas.drawCircle(540f, headTop + 96f, 44f, paint(pc.CARD, 10f, TF_NORMAL))
    val vsRing = paint(pc.RING, 10f, TF_NORMAL).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
    }
    canvas.drawCircle(540f, headTop + 96f, 44f, vsRing)
    drawCenterY(canvas, "VS", 540f, headTop + 96f, paint(pc.RED, 30f, TF_BOLD), Paint.Align.CENTER)

    val mb = L.metricBox
    drawCompareModuleShell(canvas, mb, pc)
    val mTop = mb.top.toFloat()
    drawCenterY(canvas, "基础数据对比", 112f, mTop + 62f, paint(pc.INK, 36f, TF_BOLD), Paint.Align.LEFT)
    drawCenterY(canvas, d.stageLabel, 968f, mTop + 62f, paint(pc.SUB, 26f, TF_NORMAL), Paint.Align.RIGHT)

    drawRound(canvas, 112f, mTop + 114f, 130f, mTop + 132f, 4f, paint(brandA, 10f, TF_NORMAL))
    drawCenterY(canvas, d.leftTeamName, 140f, mTop + 123f, paint(pc.TEXT2, 26f, TF_NORMAL), Paint.Align.LEFT)
    drawCenterY(canvas, d.rightTeamName, 940f, mTop + 123f, paint(pc.TEXT2, 26f, TF_NORMAL), Paint.Align.RIGHT)
    drawRound(canvas, 950f, mTop + 114f, 968f, mTop + 132f, 4f, paint(brandB, 10f, TF_NORMAL))

    val neutralHex = hexColorStringForPc(pc.INK)
    val mutedHex = hexColorStringForPc(pc.SUB)
    d.metrics.forEachIndexed { i, row ->
        val rowTop = mTop + 160f + i * COMPARE_POSTER_ROW_STEP
        val cy = rowTop + 34f
        val (lc, rc) = comparePosterMetricStyle(row.winner, d.brandAHex, d.brandBHex, neutralHex, mutedHex)
        val lp = paint(lc, 38f, if (row.winner == 1) TF_BOLD else TF_NORMAL)
        fitSize(lp, row.leftText, 280f, 38f, 26f)
        drawCenterY(canvas, row.leftText, 112f, cy, lp, Paint.Align.LEFT)
        drawCenterY(canvas, row.label, 540f, cy, paint(pc.SUB, 28f, TF_NORMAL), Paint.Align.CENTER)
        val rp = paint(rc, 38f, if (row.winner == 2) TF_BOLD else TF_NORMAL)
        fitSize(rp, row.rightText, 280f, 38f, 26f)
        drawCenterY(canvas, row.rightText, 968f, cy, rp, Paint.Align.RIGHT)

        val by = rowTop + 68f
        drawRound(canvas, 112f, by, 492f, by + 12f, 6f, paint(pc.TRACK, 10f, TF_NORMAL))
        drawRound(canvas, 588f, by, 968f, by + 12f, 6f, paint(pc.TRACK, 10f, TF_NORMAL))
        val lw = (380f * row.leftFillPct.coerceIn(0f, 100f) / 100f)
        val rw = (380f * row.rightFillPct.coerceIn(0f, 100f) / 100f)
        if (lw > 1f) drawRound(canvas, 112f, by, 112f + lw, by + 12f, 6f, paint(brandA, 10f, TF_NORMAL))
        if (rw > 1f) drawRound(canvas, 968f - rw, by, 968f, by + 12f, 6f, paint(brandB, 10f, TF_NORMAL))
        if (i < d.metrics.lastIndex) drawHair(canvas, 112f, 968f, rowTop + 104f, pc.HAIR)
    }
    drawCenterY(canvas, "比例条：命中率按 0~100% 刻度，其余按两者较高值归一", 540f, mTop + mb.height - 32f, paint(pc.SUB, 24f, TF_NORMAL), Paint.Align.CENTER)

    val sb = L.salaryBox
    drawCompareModuleShell(canvas, sb, pc)
    val sTop = sb.top.toFloat()
    drawCenterY(canvas, "合同薪资参考", 112f, sTop + 58f, paint(pc.INK, 36f, TF_BOLD), Paint.Align.LEFT)
    drawCenterY(canvas, d.salaryLabel, 968f, sTop + 58f, paint(pc.SUB, 26f, TF_NORMAL), Paint.Align.RIGHT)

    val saP = paint(brandA, 52f, TF_BOLD)
    fitSize(saP, d.salaryA, 360f, 52f, 34f)
    drawCenterY(canvas, d.salaryA, 112f, sTop + 134f, saP, Paint.Align.LEFT)
    val sbP = paint(brandB, 52f, TF_BOLD)
    fitSize(sbP, d.salaryB, 360f, 52f, 34f)
    drawCenterY(canvas, d.salaryB, 968f, sTop + 134f, sbP, Paint.Align.RIGHT)

    drawCenterY(canvas, d.salarySubA, 112f, sTop + 190f, paint(pc.SUB, 26f, TF_NORMAL), Paint.Align.LEFT)
    drawCenterY(canvas, d.salarySubB, 968f, sTop + 190f, paint(pc.SUB, 26f, TF_NORMAL), Paint.Align.RIGHT)

    drawPosterBrandFooter(canvas, innerLeft = 80, innerWidth = 920, footerY = L.stack.footerY, brandLogo = brandLogo, pc = pc)
    bitmap
}
