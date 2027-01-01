package com.yiyu.app.poster

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import com.yiyu.app.data.TradeHubLogic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

suspend fun renderTeamTradeSummaryPoster(
    context: Context,
    d: TeamTradeSummaryPosterData,
    dark: Boolean = false,
): Bitmap = withContext(Dispatchers.IO) {
    val pc = posterColorsFor(dark)
    val appContext = context.applicationContext
    val logoUrls = ArrayList<String?>()
    logoUrls.add(d.teamLogoUrl)
    for (t in d.trades) {
        logoUrls.add(t.aLogo)
        logoUrls.add(t.bLogo)
    }
    val logosMap = loadAllImages(appContext, logoUrls, emptyList())
    val brandLogo = loadPosterBrandLogo(appContext)
    fun logoOf(url: String?): Bitmap? = normImgUrl(url)?.let { logosMap[it] }

    val bodyPaint = paint(pc.INK, 32f, TF_NORMAL)
    val wrappedRumors: List<List<String>> = d.rumors.map { r ->
        val lines = if (r.isTranslated) {
            wrapShamsMixedText(r.text, 856f, 3) { s -> bodyPaint.measureText(s) }
        } else {
            wrapPosterByWords(r.text, 856f, 3) { s -> bodyPaint.measureText(s) }
        }
        lines.filter { it.isNotBlank() }.ifEmpty { listOf(" ") }
    }
    val rumorLineCounts = wrappedRumors.map { it.size }
    val tradePairs = d.trades.map { t -> teamTradeAssetLines(t.aGets) to teamTradeAssetLines(t.bGets) }
    val tradeItemHeights = tradePairs.map { (a, b) -> teamTradeItemHeight(maxOf(a.size, b.size)) }
    val hasOverflow = d.tradeCount > d.trades.size

    val L = computeTeamTradeSummaryLayout(tradeItemHeights, hasOverflow, rumorLineCounts)
    val bitmap = Bitmap.createBitmap(1080, L.canvasHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawPosterBaseCard(canvas, PosterBox(36, 36, 1008, L.cardBottom - 36), pc)

    fun drawInnerShell(b: PosterBox) {
        drawRound(canvas, b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(), 36f, paint(pc.INNER, 10f, TF_NORMAL))
    }

    run {
        val b = L.headBox
        drawInnerShell(b)
        drawTeamLogo(canvas, logoOf(d.teamLogoUrl), d.teamCn, cx = b.left + 76f, topY = b.top + 24f, boxSize = 88f, pc = pc)
        val tx = b.left + 172f
        val title = "${d.teamCn} · 交易汇总"
        val tp = paint(pc.INK, 44f, TF_BOLD)
        fitSize(tp, title, 560f, 44f, 32f)
        drawCenterY(canvas, title, tx, b.top + 92f, tp, Paint.Align.LEFT)
        drawCenterY(canvas, "交易达成与 Shams 爆料摘要", tx, b.top + 140f, paint(pc.SUB, 25f, TF_NORMAL), Paint.Align.LEFT)
        if (d.daysLeft != null) {
            drawCenterY(
                canvas,
                TradeHubLogic.tradeDeadlineLabel(d.daysLeft),
                b.right - 32f,
                b.top + 44f,
                paint(pc.RED, 28f, TF_BOLD),
                Paint.Align.RIGHT,
            )
        }
    }

    run {
        val b = L.statsBox
        drawInnerShell(b)
        val cw = (920f - 64f) / 3f
        val x0 = b.left + 32f
        val triples = listOf(
            Triple(d.tradeCount.toString(), "笔", "交易达成"),
            Triple(d.shamsCount.toString(), "条", "Shams 爆料"),
            Triple(d.officialCount.toString(), "条", "官方变动"),
        )
        triples.forEachIndexed { i, (num, unit, label) ->
            val cx = x0 + cw * (i + 0.5f)
            val numP = paint(if (i == 0) pc.RED else pc.INK, 50f, TF_BOLD)
            val unitP = paint(pc.SUB, 26f, TF_MEDIUM)
            val nw = numP.measureText(num)
            val uw = unitP.measureText(unit)
            val sx = cx - (nw + 6f + uw) / 2f
            drawCenterY(canvas, num, sx, b.top + 62f, numP, Paint.Align.LEFT)
            drawCenterY(canvas, unit, sx + nw + 6f, b.top + 68f, unitP, Paint.Align.LEFT)
            drawCenterY(canvas, label, cx, b.top + 122f, paint(pc.SUB, 25f, TF_NORMAL), Paint.Align.CENTER)
        }
    }

    L.tradesBox?.let { b ->
        drawInnerShell(b)
        val leftX = b.left + 32f
        val rightX = b.right - 32f
        val midCx = 540f
        drawCenterY(canvas, "交易达成明细", leftX, b.top + 44f, paint(pc.INK, 28f, TF_BOLD), Paint.Align.LEFT)
        drawCenterY(canvas, "最多列 4 笔", rightX, b.top + 44f, paint(pc.SUB, 22f, TF_NORMAL), Paint.Align.RIGHT)

        var runningTop = b.top + 84
        tradePairs.forEachIndexed { idx, (aLines, bLines) ->
            val t = d.trades[idx]
            val itemTop = runningTop.toFloat()
            val curH = tradeItemHeights[idx].toFloat()
            drawCenterY(canvas, t.dateLabel, leftX, itemTop + 22f, paint(pc.SUB, 24f, TF_NORMAL), Paint.Align.LEFT)
            drawCenterY(canvas, "交易达成", rightX, itemTop + 22f, paint(pc.RED, 24f, TF_BOLD), Paint.Align.RIGHT)

            drawTeamLogo(canvas, logoOf(t.aLogo), t.aCn, cx = leftX + 28f, topY = itemTop + 48f, boxSize = 56f, pc = pc)
            drawTeamLogo(canvas, logoOf(t.bLogo), t.bCn, cx = rightX - 28f, topY = itemTop + 48f, boxSize = 56f, pc = pc)

            val nameLP = paint(pc.INK, 32f, TF_BOLD)
            fitSize(nameLP, t.aCn, 250f, 32f, 22f)
            drawCenterY(canvas, t.aCn, leftX + 68f, itemTop + 76f, nameLP, Paint.Align.LEFT)
            val unitLP = paint(pc.SUB, 23f, TF_NORMAL)
            drawCenterY(canvas, "得到", leftX + 68f + nameLP.measureText(t.aCn) + 8f, itemTop + 80f, unitLP, Paint.Align.LEFT)

            val nameRP = paint(pc.INK, 32f, TF_BOLD)
            fitSize(nameRP, t.bCn, 250f, 32f, 22f)
            val unitRP = paint(pc.SUB, 23f, TF_NORMAL)
            val unitRW = unitRP.measureText("得到")
            drawCenterY(canvas, "得到", rightX - 68f - unitRW, itemTop + 80f, unitRP, Paint.Align.LEFT)
            drawCenterY(canvas, t.bCn, rightX - 68f - unitRW - 8f, itemTop + 76f, nameRP, Paint.Align.RIGHT)

            canvas.drawCircle(midCx, itemTop + 76f, 26f, paint(pc.CARD, 10f, TF_NORMAL))
            val arrowP = paint(pc.RED, 10f, TF_NORMAL).apply {
                style = Paint.Style.STROKE
                strokeWidth = 4f
                strokeCap = Paint.Cap.ROUND
            }
            val path = Path().apply {
                moveTo(midCx - 11f, itemTop + 69f)
                lineTo(midCx + 11f, itemTop + 69f)
                moveTo(midCx + 5f, itemTop + 63f)
                lineTo(midCx + 11f, itemTop + 69f)
                lineTo(midCx + 5f, itemTop + 75f)
                moveTo(midCx + 11f, itemTop + 83f)
                lineTo(midCx - 11f, itemTop + 83f)
                moveTo(midCx - 5f, itemTop + 77f)
                lineTo(midCx - 11f, itemTop + 83f)
                lineTo(midCx - 5f, itemTop + 89f)
            }
            canvas.drawPath(path, arrowP)

            val lineCount = maxOf(aLines.size, bLines.size)
            for (i in 0 until lineCount) {
                val cy = itemTop + 138f + i * 50f
                aLines.getOrNull(i)?.let { txt -> drawAssetText(canvas, txt, leftX, cy, Paint.Align.LEFT, pc.INK, pc.SUB) }
                bLines.getOrNull(i)?.let { txt -> drawAssetText(canvas, txt, rightX, cy, Paint.Align.RIGHT, pc.INK, pc.SUB) }
            }

            if (idx < tradePairs.size - 1) {
                drawHair(canvas, leftX, rightX, itemTop + curH + 10f, pc.ROW_LINE)
            }
            runningTop = itemTop.toInt() + curH.toInt() + 20
        }

        if (hasOverflow) {
            val lastItemBottom = b.top + 84f + tradeItemHeights.sum() + (tradeItemHeights.size - 1) * 20f
            drawCenterY(
                canvas,
                "其余 ${d.tradeCount - d.trades.size} 笔交易见 App 内列表",
                540f,
                lastItemBottom + 18f,
                paint(pc.SUB, 24f, TF_NORMAL),
                Paint.Align.CENTER,
            )
        }
    }

    L.rumorsBox?.let { b ->
        drawInnerShell(b)
        drawCenterY(canvas, "相关流言与爆料", b.left + 32f, b.top + 40f, paint(pc.INK, 28f, TF_BOLD), Paint.Align.LEFT)
        drawCenterY(canvas, "Shams Charania · 最多列 3 条", b.right - 32f, b.top + 40f, paint(pc.SUB, 22f, TF_NORMAL), Paint.Align.RIGHT)
        var cursorY = b.top + 76
        val lineP = paint(pc.INK, 32f, TF_NORMAL)
        val dotP = paint(pc.RED, 10f, TF_NORMAL)
        for (lines in wrappedRumors) {
            canvas.drawCircle(b.left + 38f, cursorY + 23f, 6f, dotP)
            lines.forEachIndexed { i, line ->
                drawCenterY(canvas, line, b.left + 56f, cursorY + i * 46f + 23f, lineP, Paint.Align.LEFT)
            }
            cursorY += lines.size * 46 + 24
        }
    }

    val noteText = if (d.anyTranslated) {
        "机器翻译仅供参考 · 信息以球队官方公告为准 · 三方交易仅展示主双方筹码"
    } else {
        "信息以球队官方公告为准 · 三方交易仅展示主双方筹码"
    }
    val noteP = paint(pc.SUB, 24f, TF_NORMAL)
    fitSize(noteP, noteText, 920f, 24f, 20f)
    drawCenterY(canvas, noteText, 540f, L.footerY - 28f, noteP, Paint.Align.CENTER)
    drawPosterBrandFooter(canvas, 80, 920, L.footerY, brandLogo, pc)
    bitmap
}

private fun drawAssetText(
    canvas: Canvas,
    text: String,
    x: Float,
    centerY: Float,
    align: Paint.Align,
    inkHex: Long,
    subHex: Long,
) {
    val isPickOrCash = text.contains("签") || text.contains("选秀") || text.contains("互换") || text.contains("现金")
    val p = if (isPickOrCash) paint(subHex, 30f, TF_NORMAL, align) else paint(inkHex, 32f, TF_MEDIUM, align)
    fitSize(p, text, 340f, if (isPickOrCash) 30f else 32f, 22f)
    drawCenterY(canvas, text, x, centerY, p, align)
}
