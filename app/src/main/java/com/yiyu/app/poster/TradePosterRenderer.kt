package com.yiyu.app.poster

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun drawSwapIcon(canvas: Canvas, cx: Float, cy: Float, pc: PosterColors) {
    canvas.drawCircle(cx, cy, 38f, paint(pc.INNER, 10f, TF_NORMAL))
    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4.5f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = pc.RED.toInt()
    }
    val path = Path().apply {
        moveTo(cx - 18f, cy - 10f)
        lineTo(cx + 18f, cy - 10f)
        moveTo(cx + 9f, cy - 19f)
        lineTo(cx + 18f, cy - 10f)
        lineTo(cx + 9f, cy - 1f)
        moveTo(cx + 18f, cy + 10f)
        lineTo(cx - 18f, cy + 10f)
        moveTo(cx - 9f, cy + 1f)
        lineTo(cx - 18f, cy + 10f)
        lineTo(cx - 9f, cy + 19f)
    }
    canvas.drawPath(path, p)
}

suspend fun renderTradeReportPoster(context: Context, d: TradeReportPosterData, dark: Boolean = false): Bitmap = withContext(Dispatchers.IO) {
    val pc = posterColorsFor(dark)
    val aLines = toTradeAssetLines(d.teamAGets)
    val bLines = toTradeAssetLines(d.teamBGets)
    val measurePaint = paint(pc.SUB, 32f, TF_NORMAL)
    val enLines = wrapPosterByWords(d.rawText, 920f, 3) { measurePaint.measureText(it) }
    val L = computeTradePosterStack(aLines.size, bLines.size, enLines.size)
    val offsets = computeTradePosterOffsets(aLines.size, bLines.size, enLines.size)
    val T = L.boxes[0].top.toFloat()

    val imgMap = loadAllImages(context, listOf(d.teamALogoUrl, d.teamBLogoUrl.takeIf { d.teamBName.isNotBlank() }), emptyList())
    val brandLogo = loadPosterBrandLogo(context)

    val bitmap = Bitmap.createBitmap(1080, L.canvasHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawPosterBaseCard(canvas, PosterBox(36, 36, 1008, canvas.height - 72), pc)

    val kindP = paint(pc.RED, 40f, TF_BOLD)
    fitSize(kindP, d.kindLabel, 420f, 40f, 30f)
    drawCenterY(canvas, d.kindLabel, 80f, T + 32f, kindP, Paint.Align.LEFT)
    val timeP = paint(pc.SUB, 30f, TF_NORMAL)
    drawCenterY(canvas, d.timeText, 1000f, T + 32f, timeP, Paint.Align.RIGHT)

    val headCy = T + offsets.headCyRel
    val logoA = normImgUrl(d.teamALogoUrl)?.let { imgMap[it] }
    drawTeamLogo(canvas, logoA, d.teamAName, cx = 112f, topY = headCy - 32f, boxSize = 64f, pc = pc)
    val namePA = paint(pc.INK, 42f, TF_BOLD)
    fitSize(namePA, d.teamAName, 250f, 42f, 30f)
    drawCenterY(canvas, d.teamAName, 158f, headCy, namePA, Paint.Align.LEFT)
    val nwA = namePA.measureText(d.teamAName)
    val getP1 = paint(pc.SUB, 27f, TF_NORMAL)
    drawCenterY(canvas, "得到", 158f + nwA + 10f, headCy, getP1, Paint.Align.LEFT)

    if (d.teamBName.isNotBlank()) {
        val logoB = normImgUrl(d.teamBLogoUrl)?.let { imgMap[it] }
        drawTeamLogo(canvas, logoB, d.teamBName, cx = 968f, topY = headCy - 32f, boxSize = 64f, pc = pc)
        val namePB = paint(pc.INK, 42f, TF_BOLD)
        fitSize(namePB, d.teamBName, 250f, 42f, 30f)
        drawCenterY(canvas, d.teamBName, 922f, headCy, namePB, Paint.Align.RIGHT)
        val nwB = namePB.measureText(d.teamBName)
        val getP2 = paint(pc.SUB, 27f, TF_NORMAL)
        drawCenterY(canvas, "得到", 922f - nwB - 10f, headCy, getP2, Paint.Align.RIGHT)
    }

    drawSwapIcon(canvas, 540f, headCy, pc)

    val maxRows = maxOf(aLines.size, bLines.size)
    for (i in 0 until maxRows) {
        val cy = T + offsets.firstAssetCyRel + i * offsets.assetStepPx
        aLines.getOrNull(i)?.let { line ->
            val p = if (line.isPick) paint(pc.TEXT2, 34f, TF_NORMAL) else paint(pc.INK, 40f, TF_MEDIUM)
            fitSize(p, line.text, 430f, p.textSize, 28f)
            drawCenterY(canvas, line.text, 80f, cy, p, Paint.Align.LEFT)
        }
        if (d.teamBName.isNotBlank()) {
            bLines.getOrNull(i)?.let { line ->
                val p = if (line.isPick) paint(pc.TEXT2, 34f, TF_NORMAL) else paint(pc.INK, 40f, TF_MEDIUM)
                fitSize(p, line.text, 430f, p.textSize, 28f)
                drawCenterY(canvas, line.text, 1000f, cy, p, Paint.Align.RIGHT)
            }
        }
    }

    drawHair(canvas, 80f, 1000f, T + offsets.hairlineRel, pc.HAIR)

    if (enLines.isNotEmpty()) {
        val ep = paint(pc.SUB, 32f, TF_NORMAL)
        enLines.forEachIndexed { i, line ->
            ep.textSize = 32f
            fitSize(ep, line, 920f, 32f, 24f)
            drawCenterY(canvas, line, 80f, T + offsets.enFirstCyRel + i * offsets.enStepPx, ep, Paint.Align.LEFT)
        }
    }

    val srcP = paint(pc.SUB, 28f, TF_NORMAL)
    drawCenterY(canvas, "信息来自 ESPN · 以球队官方公告为准", 80f, T + offsets.sourceCyRel, srcP, Paint.Align.LEFT)
    drawPosterBrandFooter(canvas, innerLeft = 80, innerWidth = 920, footerY = L.footerY, brandLogo = brandLogo, pc = pc)
    bitmap
}

suspend fun renderShamsPoster(context: Context, d: ShamsPosterData, dark: Boolean = false): Bitmap = withContext(Dispatchers.IO) {
    val pc = posterColorsFor(dark)
    val bodyLines = if (d.bodyText.isNotBlank()) {
        val bp = paint(pc.INK, 42f, TF_NORMAL)
        if (d.isOriginal) {
            wrapPosterByWords(d.bodyText, 856f, 12) { bp.measureText(it) }
        } else {
            wrapShamsMixedText(d.bodyText, 856f, 12) { bp.measureText(it) }
        }
    } else {
        emptyList()
    }
    val enLines = if (!d.isOriginal && d.rawText.isNotBlank()) {
        val ep = paint(pc.SUB, 31f, TF_NORMAL)
        wrapPosterByWords(d.rawText, 856f, 8) { ep.measureText(it) }
    } else {
        emptyList()
    }

    val kinds = ArrayList<String>(3)
    val heights = ArrayList<Int>(3)
    if (d.bodyText.isNotBlank() && bodyLines.isNotEmpty()) {
        kinds.add("body")
        heights.add((bodyLines.size - 1) * 64 + 136)
    }
    if (!d.isOriginal && d.rawText.isNotBlank() && enLines.isNotEmpty()) {
        kinds.add("en")
        heights.add((enLines.size - 1) * 48 + 152)
    }
    kinds.add("note")
    heights.add(52)

    val stack = computePosterStack(left = 80, width = 920, startY = 252, sectionHeights = heights)
    val logos = d.relatedLogoUrls.take(3)
    val imgMap = loadAllImages(context, logos, emptyList())
    val brandLogo = loadPosterBrandLogo(context)

    val bitmap = Bitmap.createBitmap(1080, stack.canvasHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawPosterBaseCard(canvas, PosterBox(36, 36, 1008, canvas.height - 72), pc)

    val pillText = "流言爆料 · Shams"
    val pillTp = paint(pc.PILL_INK, 32f, TF_BOLD)
    val pillW = pillTp.measureText(pillText) + 52f
    drawRound(canvas, 80f, 80f, 80f + pillW, 140f, 30f, paint(pc.PILL, 10f, TF_NORMAL))
    drawCenterY(canvas, pillText, 80f + pillW / 2f, 110f, pillTp, Paint.Align.CENTER)
    drawCenterY(canvas, d.timeText, 1000f, 110f, paint(pc.SUB, 30f, TF_NORMAL), Paint.Align.RIGHT)

    val relCy = 196f
    logos.forEachIndexed { i, url ->
        val leftX = 80f + i * 72f
        val bmp = normImgUrl(url)?.let { imgMap[it] }
        drawTeamLogo(canvas, bmp, "队", cx = leftX + 31f, topY = relCy - 31f, boxSize = 62f, pc = pc)
    }
    val labelX = if (logos.isNotEmpty()) 80f + (logos.size - 1) * 72f + 62f + 16f else 80f
    val relP = paint(pc.INK, 32f, TF_BOLD)
    fitSize(relP, d.relatedLabel, 680f, 32f, 24f)
    drawCenterY(canvas, d.relatedLabel, labelX, relCy, relP, Paint.Align.LEFT)

    kinds.forEachIndexed { idx, kind ->
        val b = stack.boxes[idx]
        when (kind) {
            "body" -> {
                drawRound(canvas, b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(), 36f, paint(pc.INNER, 10f, TF_NORMAL))
                val bp = paint(pc.INK, 42f, TF_NORMAL)
                bodyLines.forEachIndexed { i, line ->
                    bp.textSize = 42f
                    fitSize(bp, line, 856f, 42f, 30f)
                    drawCenterY(canvas, line, b.left + 32f, b.top + 72f + i * 64f, bp, Paint.Align.LEFT)
                }
            }
            "en" -> {
                drawRound(canvas, b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(), 36f, paint(pc.INNER, 10f, TF_NORMAL))
                drawCenterY(canvas, "英文原文", b.left + 32f, b.top + 40f, paint(pc.SUB, 28f, TF_BOLD), Paint.Align.LEFT)
                val ep = paint(pc.SUB, 31f, TF_NORMAL)
                enLines.forEachIndexed { i, line ->
                    ep.textSize = 31f
                    fitSize(ep, line, 856f, 31f, 22f)
                    drawCenterY(canvas, line, b.left + 32f, b.top + 104f + i * 48f, ep, Paint.Align.LEFT)
                }
            }
            else -> {
                val note = (if (d.isOriginal) "" else "机器翻译仅供参考 · ") + "内容来自 Shams Charania（ESPN）"
                val np = paint(pc.SUB, 28f, TF_NORMAL)
                fitSize(np, note, 920f, 28f, 20f)
                drawCenterY(canvas, note, 80f, b.top + 26f, np, Paint.Align.LEFT)
            }
        }
    }

    drawPosterBrandFooter(canvas, innerLeft = 80, innerWidth = 920, footerY = stack.footerY, brandLogo = brandLogo, pc = pc)
    bitmap
}
