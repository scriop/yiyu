package com.yiyu.app.poster

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun drawPsModuleShell(canvas: Canvas, b: PosterBox, pc: PosterColors) {
    drawRound(canvas, b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(), 32f, paint(pc.INNER, 10f, TF_NORMAL))
    val ring = paint(pc.RING, 10f, TF_NORMAL).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    canvas.drawRoundRect(android.graphics.RectF(b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat()), 32f, 32f, ring)
}

private fun drawPsPairRow(
    canvas: Canvas,
    pair: PlayoffSimPosterPair,
    rowTop: Int,
    rowIndex: Int,
    rowCount: Int,
    pc: PosterColors,
    imgMap: Map<String, Bitmap>,
) {
    val leftEdge = 112f
    val rightEdge = 968f
    val cy = rowTop + PLAYOFF_SIM_POSTER_ROW_H / 2f

    fun drawTbd(leftSide: Boolean) {
        val pillW = 124f
        val l = if (leftSide) leftEdge else rightEdge - pillW
        drawRound(canvas, l, cy - 23f, l + pillW, cy + 23f, 23f, paint(pc.PILL, 10f, TF_NORMAL))
        drawCenterY(canvas, "待定", l + pillW / 2f, cy, paint(pc.SUB, 28f, TF_BOLD), Paint.Align.CENTER)
    }

    val ls = pair.left
    if (ls.isTbd) {
        drawTbd(true)
    } else {
        drawCenterY(canvas, ls.seedLabel, leftEdge, cy, paint(pc.SUB, 26f, TF_BOLD), Paint.Align.LEFT)
        drawTeamLogo(canvas, imgMap[normImgUrl(ls.logoUrl)], ls.name, leftEdge + 65f, cy - 21f, 42f, pc)
        val np = paint(pc.INK, 30f, TF_BOLD)
        fitSize(np, ls.name, 244f, 30f, 22f)
        drawCenterY(canvas, ls.name, leftEdge + 96f, cy, np, Paint.Align.LEFT)
    }

    drawPillCentered(canvas, 540f, cy - 21f, 42f, 21f, pc.PILL, pair.label, pc.RED, 25f, 170f)

    val rs = pair.right
    if (rs.isTbd) {
        drawTbd(false)
    } else {
        val np = paint(pc.INK, 30f, TF_BOLD)
        fitSize(np, rs.name, 244f, 30f, 22f)
        drawCenterY(canvas, rs.name, rightEdge - 96f, cy, np, Paint.Align.RIGHT)
        drawTeamLogo(canvas, imgMap[normImgUrl(rs.logoUrl)], rs.name, rightEdge - 65f, cy - 21f, 42f, pc)
        drawCenterY(canvas, rs.seedLabel, rightEdge, cy, paint(pc.SUB, 26f, TF_BOLD), Paint.Align.RIGHT)
    }

    if (rowIndex < rowCount - 1) {
        drawHair(canvas, leftEdge, rightEdge, (rowTop + PLAYOFF_SIM_POSTER_ROW_H - 2).toFloat(), pc.HAIR)
    }
}

private fun drawPsConfModule(
    canvas: Canvas,
    b: PosterBox,
    conf: PlayoffSimPosterConf,
    includePlayIn: Boolean,
    pc: PosterColors,
    imgMap: Map<String, Bitmap>,
) {
    drawPsModuleShell(canvas, b, pc)
    val bTop = b.top
    val leftX = 112f
    val rightX = 968f

    drawCenterY(canvas, conf.title, leftX, (bTop + 50).toFloat(), paint(pc.INK, 36f, TF_BOLD), Paint.Align.LEFT)
    val headTag = if (includePlayIn) "1–6 直通 · 7–10 附加赛" else "常规赛排名配对"
    drawCenterY(canvas, headTag, rightX, (bTop + 50).toFloat(), paint(pc.SUB, 25f, TF_NORMAL), Paint.Align.RIGHT)
    drawHair(canvas, leftX, rightX, (bTop + 88).toFloat(), pc.HAIR)

    if (includePlayIn) {
        drawCenterY(canvas, "附加赛（第 7–10 名）", leftX, (bTop + PLAYOFF_CONF_HEAD_H + 34).toFloat(), paint(pc.TEXT2, 27f, TF_BOLD), Paint.Align.LEFT)
        drawCenterY(canvas, "7/8 胜者直通 · 负者与 9/10 胜者争第 8 席", rightX, (bTop + PLAYOFF_CONF_HEAD_H + 34).toFloat(), paint(pc.SUB, 23f, TF_NORMAL), Paint.Align.RIGHT)
        conf.playInRows.take(2).forEachIndexed { i, pair ->
            drawPsPairRow(canvas, pair, playoffConfPlayInRowTop(bTop, i), i, 2, pc, imgMap)
        }
    }

    val roundTop = playoffConfRoundSectionTop(bTop, includePlayIn)
    drawCenterY(canvas, "首轮模拟对阵", leftX, (roundTop + 36).toFloat(), paint(pc.INK, 30f, TF_BOLD), Paint.Align.LEFT)
    val roundNote = if (includePlayIn) "7、8 号种子按真实结果填入" else "按常规赛排名直接配对"
    drawCenterY(canvas, roundNote, rightX, (roundTop + 36).toFloat(), paint(pc.SUB, 24f, TF_NORMAL), Paint.Align.RIGHT)
    drawHair(canvas, leftX, rightX, (roundTop + PLAYOFF_ROUND_HEADER_H - 6).toFloat(), pc.HAIR)

    conf.roundRows.take(4).forEachIndexed { i, pair ->
        drawPsPairRow(canvas, pair, playoffConfRoundRowTop(bTop, includePlayIn, i), i, 4, pc, imgMap)
    }
}

suspend fun renderPlayoffSimPoster(context: Context, d: PlayoffSimPosterData, dark: Boolean = false): Bitmap = withContext(Dispatchers.IO) {
    val pc = posterColorsFor(dark)
    val appContext = context.applicationContext
    val L = computePlayoffSimPosterLayout(d.includePlayIn)

    val allRows = d.east.playInRows + d.east.roundRows + d.west.playInRows + d.west.roundRows
    val logoUrls = allRows.flatMap { listOf(it.left.logoUrl, it.right.logoUrl) }.filterNotNull()
    val normUrls = logoUrls.mapNotNull { normImgUrl(it) }.distinct()
    val mergedLogos = HashMap<String, Bitmap>()
    for (pass in 0 until 3) {
        if (mergedLogos.size >= normUrls.size) break
        val missing = normUrls.filter { it !in mergedLogos }
        mergedLogos.putAll(loadAllImages(context, missing, emptyList()))
    }
    val imgMap: Map<String, Bitmap> = mergedLogos
    val brandLogo = loadPosterBrandLogo(context)

    val bitmap = Bitmap.createBitmap(L.canvasWidth, L.canvasHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawPosterBaseCard(canvas, L.card, pc)

    val pillLabel = "季后赛模拟对阵"
    val pillTextPaint = paint(0xFFFFFFFFL, 28f, TF_BOLD)
    val pillW = pillTextPaint.measureText(pillLabel) + 56f
    drawRound(canvas, 80f, 76f, 80f + pillW, 132f, 28f, paint(pc.RED, 10f, TF_NORMAL))
    drawCenterY(canvas, pillLabel, 80f + pillW / 2f, 104f, pillTextPaint, Paint.Align.CENTER)
    drawCenterY(canvas, d.dateText, 1000f, 104f, paint(pc.SUB, 28f, TF_MEDIUM), Paint.Align.RIGHT)

    val ruleText = if (d.includePlayIn) {
        "规则：7/8 胜者直通，负者与 9/10 胜者争第 8 席。未决出种子显示待定。"
    } else {
        "按当前常规赛排名配对（未计入附加赛）"
    }
    val rulePaint = paint(pc.INK, 27f, TF_MEDIUM)
    fitSize(rulePaint, ruleText, 900f, 27f, 22f)
    drawCenterY(canvas, ruleText, 80f, 186f, rulePaint, Paint.Align.LEFT)
    drawCenterY(canvas, "首轮半区顺序：1-8 · 4-5 · 3-6 · 2-7 · 仅供观赛推演参考", 80f, 228f, paint(pc.SUB, 25f, TF_NORMAL), Paint.Align.LEFT)

    drawPsConfModule(canvas, L.eastBox, d.east, d.includePlayIn, pc, imgMap)
    drawPsConfModule(canvas, L.westBox, d.west, d.includePlayIn, pc, imgMap)

    drawPosterBrandFooter(canvas, innerLeft = 80, innerWidth = 920, footerY = L.stack.footerY, brandLogo = brandLogo, pc = pc)
    bitmap
}
