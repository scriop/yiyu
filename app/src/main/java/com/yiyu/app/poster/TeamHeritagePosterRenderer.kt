package com.yiyu.app.poster

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import com.yiyu.app.data.NbaTeamHistoryFacts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

suspend fun renderTeamHeritagePoster(
    context: Context,
    fact: NbaTeamHistoryFacts.TeamHistoryFact,
    teamName: String,
    divisionLabel: String = "",
    teamLogoUrl: String? = null,
    dark: Boolean = false,
): Bitmap = withContext(Dispatchers.IO) {
    val pc = posterColorsFor(dark)
    val sumCells = buildHeritageSumCells(fact)
    val years = fact.championships.sortedDescending()
    val retired = fact.retiredJerseys.sortedBy { it.number }

    val kinds = ArrayList<String>(3)
    if (sumCells.isNotEmpty()) kinds.add("sum")
    if (years.isNotEmpty()) kinds.add("years")
    if (retired.isNotEmpty()) kinds.add("retired")

    val heights = heritageHeights(sumCells.size, years.size, retired.size)
    val stack = computePosterStack(left = 80, width = 920, startY = 376, sectionHeights = heights)

    val logos = loadAllImages(context, listOf(teamLogoUrl), emptyList())
    val logoBmp = normImgUrl(teamLogoUrl)?.let { logos[it] }
    val brandLogo = loadPosterBrandLogo(context)

    val bitmap = Bitmap.createBitmap(1080, stack.canvasHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawPosterBaseCard(canvas, PosterBox(36, 36, 1008, canvas.height - 72), pc)

    val pillText = "球队荣誉殿堂"
    val pillTp = paint(pc.PILL_INK, 28f, TF_BOLD)
    val pillW = pillTp.measureText(pillText) + 48f
    drawRound(canvas, 80f, 80f, 80f + pillW, 132f, 26f, paint(pc.PILL, 10f, TF_NORMAL))
    drawCenterY(canvas, pillText, 80f + pillW / 2f, 106f, pillTp, Paint.Align.CENTER)
    drawCenterY(canvas, "NBA", 1000f, 106f, paint(pc.SUB, 26f, TF_NORMAL), Paint.Align.RIGHT)

    drawTeamLogo(canvas, logoBmp, teamName, cx = 84f + 78f, topY = 170f, boxSize = 156f, pc = pc)
    val nameP = paint(pc.INK, 54f, TF_BOLD)
    fitSize(nameP, teamName, 560f, 54f, 32f)
    drawCenterY(canvas, teamName, 268f, 214f, nameP, Paint.Align.LEFT)
    val subText = if (divisionLabel.isNotBlank()) "NBA · $divisionLabel" else "NBA"
    val subP = paint(pc.TEXT2, 28f, TF_NORMAL)
    fitSize(subP, subText, 560f, 28f, 20f)
    drawCenterY(canvas, subText, 268f, 272f, subP, Paint.Align.LEFT)

    kinds.forEachIndexed { idx, kind ->
        val b = stack.boxes[idx]
        when (kind) {
            "sum" -> {
                drawRound(canvas, b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(), 36f, paint(pc.INNER, 10f, TF_NORMAL))
                val n = sumCells.size
                if (n > 0) {
                    val colW = (920f - 64f) / n
                    sumCells.forEachIndexed { i, (label, value) ->
                        val cx = b.left + 32f + colW * (i + 0.5f)
                        val vp = paint(if (i == 0) pc.RED else pc.INK, 72f, TF_BOLD)
                        fitSize(vp, value, colW - 20f, 72f, 36f)
                        drawCenterY(canvas, value, cx, b.top + 74f, vp, Paint.Align.CENTER)
                        val lp = paint(pc.SUB, 28f, TF_NORMAL)
                        fitSize(lp, label, colW - 12f, 28f, 20f)
                        drawCenterY(canvas, label, cx, b.top + 146f, lp, Paint.Align.CENTER)
                    }
                }
            }
            "years" -> {
                drawRound(canvas, b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(), 36f, paint(pc.INNER, 10f, TF_NORMAL))
                drawCenterY(canvas, "冠军年份", b.left + 32f, b.top + 44f, paint(pc.INK, 28f, TF_BOLD), Paint.Align.LEFT)
                drawCenterY(canvas, "共 ${years.size} 次", b.right - 32f, b.top + 44f, paint(pc.SUB, 24f, TF_NORMAL), Paint.Align.RIGHT)
                val colW = (920f - 64f) / 5f
                years.forEachIndexed { i, y ->
                    val r = i / 5
                    val c = i % 5
                    val cx = b.left + 32f + colW * (c + 0.5f)
                    val top = b.top + 88f + r * 68f
                    drawRound(canvas, cx - 74f, top, cx + 74f, top + 48f, 24f, paint(pc.PILL, 10f, TF_NORMAL))
                    drawCenterY(canvas, y.toString(), cx, top + 24f, paint(pc.PILL_INK, 25f, TF_BOLD), Paint.Align.CENTER)
                }
            }
            else -> {
                drawRound(canvas, b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(), 36f, paint(pc.INNER, 10f, TF_NORMAL))
                drawCenterY(canvas, "退役球衣", b.left + 32f, b.top + 44f, paint(pc.INK, 28f, TF_BOLD), Paint.Align.LEFT)
                drawCenterY(canvas, "共 ${retired.size} 件", b.right - 32f, b.top + 44f, paint(pc.SUB, 24f, TF_NORMAL), Paint.Align.RIGHT)
                val colW = (920f - 64f) / 4f
                val numTf = Typeface.create(TF_BOLD, Typeface.ITALIC)
                retired.forEachIndexed { i, item ->
                    val r = i / 4
                    val c = i % 4
                    val cx = b.left + 32f + colW * (c + 0.5f)
                    val rowTop = b.top + 88f + r * 112f
                    drawCenterY(canvas, "${item.number}", cx, rowTop + 34f, paint(pc.RED, 36f, numTf), Paint.Align.CENTER)
                    val np = paint(pc.TEXT2, 22f, TF_NORMAL)
                    fitSize(np, item.playerCn, colW - 14f, 22f, 17f)
                    drawCenterY(canvas, item.playerCn, cx, rowTop + 72f, np, Paint.Align.CENTER)
                }
            }
        }
    }

    drawPosterBrandFooter(canvas, innerLeft = 80, innerWidth = 920, footerY = stack.footerY, brandLogo = brandLogo, pc = pc)
    bitmap
}
