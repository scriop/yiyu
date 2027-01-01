package com.yiyu.app.poster

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

suspend fun renderTradeSimPoster(context: Context, d: TradeSimPosterData, dark: Boolean = false): Bitmap = withContext(Dispatchers.IO) {
    val pc = posterColorsFor(dark)
    val appContext = context.applicationContext
    val allPlayers = (d.leftGets + d.rightGets).filter { it.kind != "pick" }
    val imgMap = loadAllImages(
        appContext,
        listOf(d.leftLogoUrl, d.rightLogoUrl),
        allPlayers.map { it.headshotUrl },
    )
    val leftLogo = imgMap[normImgUrl(d.leftLogoUrl)]
    val rightLogo = imgMap[normImgUrl(d.rightLogoUrl)]
    val brandLogo = loadPosterBrandLogo(context)

    val L = computeTradeSimPosterLayout(d.leftGets.size, d.rightGets.size, d.failReasons.size)
    val bmp = Bitmap.createBitmap(L.canvasWidth, L.canvasHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawPosterBaseCard(canvas, L.card, pc)

    run {
        val b = L.headBox
        drawCenterY(canvas, "交易模拟", (b.left + 32).toFloat(), (b.top + 44).toFloat(), paint(pc.INK, 34f, TF_BOLD), Paint.Align.LEFT)
        val vColor = when {
            !d.verdictPassed -> pc.RED
            d.verdictWarn -> 0xFFC98A00L
            else -> 0xFF1E7A44L
        }
        val vp = paint(vColor, 23f, TF_BOLD)
        val pillW = vp.measureText(d.verdictText) + 48f
        val pillR = (b.right - 32).toFloat()
        val pillL = pillR - pillW
        val pillCy = b.top + 44f
        drawRound(canvas, pillL, pillCy - 24f, pillR, pillCy + 24f, 24f, paint(pc.INNER, 10f, TF_NORMAL))
        if (!d.verdictPassed) {
            val strokeP = paint(pc.RED, 20f, TF_NORMAL).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }
            canvas.drawRoundRect(android.graphics.RectF(pillL, pillCy - 24f, pillR, pillCy + 24f), 24f, 24f, strokeP)
        }
        drawCenterY(canvas, d.verdictText, (pillL + pillR) / 2f, pillCy, vp, Paint.Align.CENTER)

        val hy = b.top + 92f
        val xL = (b.left + 32).toFloat()
        val xR = (b.right - 32).toFloat()
        drawTeamLogo(canvas, leftLogo, d.leftTeamName, xL + 44f, hy, 88f, pc)
        val lp = paint(pc.INK, 40f, TF_BOLD)
        fitSize(lp, d.leftTeamName, 300f, 40f, 28f)
        drawCenterY(canvas, d.leftTeamName, xL + 108f, hy + 44f, lp, Paint.Align.LEFT)

        drawTeamLogo(canvas, rightLogo, d.rightTeamName, xR - 44f, hy, 88f, pc)
        val rp = paint(pc.INK, 40f, TF_BOLD)
        fitSize(rp, d.rightTeamName, 300f, 40f, 28f)
        drawCenterY(canvas, d.rightTeamName, xR - 108f, hy + 44f, rp, Paint.Align.RIGHT)

        val midX = (b.left + b.width / 2).toFloat()
        val midY = hy + 44f
        canvas.drawCircle(midX, midY, 40f, paint(pc.INNER, 10f, TF_NORMAL))
        val arrowP = paint(pc.RED, 10f, TF_BOLD).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val path1 = Path().apply {
            moveTo(midX - 18f, midY - 8f)
            lineTo(midX + 18f, midY - 8f)
            lineTo(midX + 9f, midY - 17f)
            moveTo(midX + 18f, midY - 8f)
            lineTo(midX + 9f, midY + 1f)
        }
        val path2 = Path().apply {
            moveTo(midX + 18f, midY + 10f)
            lineTo(midX - 18f, midY + 10f)
            lineTo(midX - 9f, midY + 1f)
            moveTo(midX - 18f, midY + 10f)
            lineTo(midX - 9f, midY + 19f)
        }
        canvas.drawPath(path1, arrowP)
        canvas.drawPath(path2, arrowP)
    }

    run {
        val b = L.chipsBox
        drawRound(canvas, b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(), 36f, paint(pc.INNER, 10f, TF_NORMAL))
        val midX = b.left + b.width / 2
        val leftColL = (b.left + 32).toFloat()
        val leftColR = (midX - 24).toFloat()
        val rightColL = (midX + 24).toFloat()
        val rightColR = (b.right - 32).toFloat()
        drawCenterY(canvas, "${d.leftTeamName} 得到", leftColL, (b.top + 48).toFloat(), paint(pc.INK, 30f, TF_BOLD), Paint.Align.LEFT)
        drawCenterY(canvas, "${d.rightTeamName} 得到", rightColR, (b.top + 48).toFloat(), paint(pc.INK, 30f, TF_BOLD), Paint.Align.RIGHT)
        drawHair(canvas, leftColL, rightColR, (b.top + 82).toFloat(), pc.ROW_LINE)

        val maxRows = maxOf(d.leftGets.size, d.rightGets.size).coerceAtLeast(1)
        for (i in 0 until maxRows) {
            val cy = (b.top + 136 + i * 104).toFloat()
            if (i > 0) drawHair(canvas, leftColL, rightColR, cy - 52f, pc.ROW_LINE)
            val lp = d.leftGets.getOrNull(i)
            if (lp != null) {
                if (lp.kind == "pick") {
                    drawRound(canvas, leftColL, cy - 46f, leftColR, cy + 46f, 20f, paint(pc.PILL, 10f, TF_NORMAL))
                    val np = paint(pc.INK, 27f, TF_MEDIUM)
                    fitSize(np, lp.name, 240f, 27f, 20f)
                    drawCenterY(canvas, lp.name, leftColL + 18f, cy - 16f, np, Paint.Align.LEFT)
                    drawCenterY(canvas, lp.badge, (leftColR - 18f), cy - 16f, paint(pc.RED, 21f, TF_BOLD), Paint.Align.RIGHT)
                    val sp = paint(pc.SUB, 21f, TF_NORMAL)
                    fitSize(sp, lp.salaryText, leftColR - leftColL - 36f, 21f, 16f)
                    drawCenterY(canvas, lp.salaryText, leftColL + 18f, cy + 22f, sp, Paint.Align.LEFT)
                } else {
                    val bmp = imgMap[normImgUrl(lp.headshotUrl)]
                    drawAvatarCrop(canvas, bmp, leftColL + 30f, cy, 60f, lp.name, pc)
                    val np = paint(pc.INK, 28f, TF_MEDIUM)
                    fitSize(np, lp.name, 220f, 28f, 20f)
                    drawCenterY(canvas, lp.name, leftColL + 74f, cy - 16f, np, Paint.Align.LEFT)
                    drawCenterY(canvas, lp.salaryText, leftColL + 74f, cy + 22f, paint(pc.SUB, 23f, TF_NORMAL), Paint.Align.LEFT)
                }
            }
            val rp = d.rightGets.getOrNull(i)
            if (rp != null) {
                if (rp.kind == "pick") {
                    drawRound(canvas, rightColL, cy - 46f, rightColR, cy + 46f, 20f, paint(pc.PILL, 10f, TF_NORMAL))
                    val np = paint(pc.INK, 27f, TF_MEDIUM)
                    fitSize(np, rp.name, 240f, 27f, 20f)
                    drawCenterY(canvas, rp.name, rightColR - 18f, cy - 16f, np, Paint.Align.RIGHT)
                    drawCenterY(canvas, rp.badge, rightColL + 18f, cy - 16f, paint(pc.RED, 21f, TF_BOLD), Paint.Align.LEFT)
                    val sp = paint(pc.SUB, 21f, TF_NORMAL)
                    fitSize(sp, rp.salaryText, rightColR - rightColL - 36f, 21f, 16f)
                    drawCenterY(canvas, rp.salaryText, rightColR - 18f, cy + 22f, sp, Paint.Align.RIGHT)
                } else {
                    val bmp = imgMap[normImgUrl(rp.headshotUrl)]
                    drawAvatarCrop(canvas, bmp, rightColR - 30f, cy, 60f, rp.name, pc)
                    val np = paint(pc.INK, 28f, TF_MEDIUM)
                    fitSize(np, rp.name, 220f, 28f, 20f)
                    drawCenterY(canvas, rp.name, rightColR - 74f, cy - 16f, np, Paint.Align.RIGHT)
                    drawCenterY(canvas, rp.salaryText, rightColR - 74f, cy + 22f, paint(pc.SUB, 23f, TF_NORMAL), Paint.Align.RIGHT)
                }
            }
        }
    }

    run {
        val b = L.netBox
        drawRound(canvas, b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(), 36f, paint(pc.INNER, 10f, TF_NORMAL))
        val xL = (b.left + 32).toFloat()
        val xR = (b.right - 32).toFloat()
        drawCenterY(canvas, "两队薪资净变动", xL, (b.top + 48).toFloat(), paint(pc.INK, 30f, TF_BOLD), Paint.Align.LEFT)
        drawCenterY(canvas, "正值增加支出 · 负值减少支出", xR, (b.top + 48).toFloat(), paint(pc.SUB, 21f, TF_NORMAL), Paint.Align.RIGHT)

        drawCenterY(canvas, "${d.leftTeamName} 净变动", xL, (b.top + 104).toFloat(), paint(pc.SUB, 24f, TF_NORMAL), Paint.Align.LEFT)
        drawCenterY(canvas, d.leftNetText, xL, (b.top + 156).toFloat(), paint(if (d.leftNetPositive) pc.RED else pc.GREEN_DOT, 44f, TF_BOLD), Paint.Align.LEFT)
        drawCenterY(canvas, d.leftSentText, xL, (b.top + 210).toFloat(), paint(pc.TEXT2, 23f, TF_NORMAL), Paint.Align.LEFT)
        drawCenterY(canvas, d.leftGetText, xL, (b.top + 242).toFloat(), paint(pc.TEXT2, 23f, TF_NORMAL), Paint.Align.LEFT)

        drawCenterY(canvas, "${d.rightTeamName} 净变动", xR, (b.top + 104).toFloat(), paint(pc.SUB, 24f, TF_NORMAL), Paint.Align.RIGHT)
        drawCenterY(canvas, d.rightNetText, xR, (b.top + 156).toFloat(), paint(if (d.rightNetPositive) pc.RED else pc.GREEN_DOT, 44f, TF_BOLD), Paint.Align.RIGHT)
        drawCenterY(canvas, d.rightSentText, xR, (b.top + 210).toFloat(), paint(pc.TEXT2, 23f, TF_NORMAL), Paint.Align.RIGHT)
        drawCenterY(canvas, d.rightGetText, xR, (b.top + 242).toFloat(), paint(pc.TEXT2, 23f, TF_NORMAL), Paint.Align.RIGHT)

        drawHair(canvas, xL, xR, (b.top + 274).toFloat(), pc.ROW_LINE)
        if (d.failReasons.isNotEmpty()) {
            drawCenterY(canvas, "未通过原因", xL, (b.top + 316).toFloat(), paint(pc.RED, 25f, TF_BOLD), Paint.Align.LEFT)
            for (i in d.failReasons.indices) {
                val fp = paint(pc.RED, 24f, TF_MEDIUM)
                fitSize(fp, d.failReasons[i], (b.width - 64).toFloat(), 24f, 17f)
                drawCenterY(canvas, d.failReasons[i], xL, (b.top + 356 + i * 58).toFloat(), fp, Paint.Align.LEFT)
            }
        } else {
            val baseNote = if (d.noteText.isBlank()) "球迷娱乐模拟 · 非官方交易 · 基于公开薪资快照估算" else d.noteText
            val np = paint(pc.SUB, 23f, TF_NORMAL)
            fitSize(np, baseNote, (b.width - 64).toFloat(), 23f, 19f)
            drawCenterY(canvas, baseNote, xL, (b.top + 326).toFloat(), np, Paint.Align.LEFT)
            if (d.taxLineText.isNotBlank()) {
                val tp = paint(pc.SUB, 20f, TF_NORMAL)
                fitSize(tp, d.taxLineText, (b.width - 64).toFloat(), 20f, 16f)
                drawCenterY(canvas, d.taxLineText, xL, (b.top + 356).toFloat(), tp, Paint.Align.LEFT)
            }
        }
    }

    drawPosterBrandFooter(canvas, 80, 920, L.footerY, brandLogo, pc)
    bmp
}
