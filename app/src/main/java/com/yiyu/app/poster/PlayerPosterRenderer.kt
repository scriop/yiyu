package com.yiyu.app.poster

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import com.yiyu.app.data.PlayerTeamExtraLogic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

internal suspend fun loadPlayerPosterImages(
    context: Context,
    urls: List<String?>,
    reqSize: Int = 400,
): Map<String, Bitmap> {
    val appContext = context.applicationContext
    val normUrls = urls.mapNotNull { normImgUrl(it) }.distinct()
    if (normUrls.isEmpty()) return emptyMap()
    return coroutineScope {
        normUrls.map { u -> async { u to loadOneImage(appContext, u, reqSize) } }
            .awaitAll()
            .mapNotNull { (u, b) -> if (b != null) u to b else null }
            .toMap()
    }
}

private fun drawPlayerLeftPill(canvas: Canvas, left: Float, top: Float, height: Float, text: String, pc: PosterColors) {
    val tp = paint(pc.PILL_INK, 28f, TF_BOLD)
    fitSize(tp, text, 360f, 28f, 22f)
    val pillW = tp.measureText(text) + 48f
    drawRound(canvas, left, top, left + pillW, top + height, height / 2f, paint(pc.PILL, 10f, TF_NORMAL))
    drawCenterY(canvas, text, left + pillW / 2f, top + height / 2f, tp, Paint.Align.CENTER)
}

private fun drawPlayerMainThree(
    canvas: Canvas,
    b: PosterBox,
    labels: List<String>,
    values: List<String>,
    valueSize: Float,
    valueCenterY: Float,
    pc: PosterColors,
) {
    drawRound(canvas, b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(), 36f, paint(pc.INNER, 10f, TF_NORMAL))
    val cw = (b.width - 64f) / 3f
    labels.forEachIndexed { i, label ->
        val cx = b.left + 32f + cw * (i + 0.5f)
        val lp = paint(pc.TEXT2, 30f, TF_NORMAL)
        fitSize(lp, label, cw - 12f, 30f, 22f)
        drawCenterY(canvas, label, cx, b.top + 50f, lp, Paint.Align.CENTER)
        val vp = paint(if (i == 0) pc.RED else pc.INK, valueSize, TF_BOLD)
        val v = values.getOrElse(i) { "—" }
        fitSize(vp, v, cw - 16f, valueSize, 36f)
        drawCenterY(canvas, v, cx, b.top + valueCenterY, vp, Paint.Align.CENTER)
    }
}

private fun drawPlayerDetailTwoRows(
    canvas: Canvas,
    b: PosterBox,
    hasDefRow: Boolean,
    r1: List<Pair<String, String>>,
    r2: List<Pair<String, String>>,
    bottomText: String,
    pc: PosterColors,
) {
    drawRound(canvas, b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(), 36f, paint(pc.INNER, 10f, TF_NORMAL))
    val cw = (b.width - 64f) / 3f
    val r1Top = b.top + 20f
    val firstRow = if (r1.isNotEmpty()) r1 else r2
    val secondRow = if (r1.isNotEmpty() && hasDefRow) r2 else emptyList()

    fun drawRow(rowTop: Float, items: List<Pair<String, String>>) {
        items.take(3).forEachIndexed { i, (label, value) ->
            val cx = b.left + 32f + cw * (i + 0.5f)
            val lp = paint(pc.TEXT2, 26f, TF_NORMAL)
            fitSize(lp, label, cw - 12f, 26f, 20f)
            drawCenterY(canvas, label, cx, rowTop + 26f, lp, Paint.Align.CENTER)
            val vp = paint(pc.INK, 36f, TF_BOLD)
            fitSize(vp, value, cw - 16f, 36f, 22f)
            drawCenterY(canvas, value, cx, rowTop + 68f, vp, Paint.Align.CENTER)
        }
    }

    if (firstRow.isNotEmpty()) drawRow(r1Top, firstRow)
    if (secondRow.isNotEmpty()) drawRow(r1Top + 96f + 24f, secondRow)
    val lineY = (if (hasDefRow) r1Top + 96f + 24f + 96f + 8f else r1Top + 96f + 8f) - 2f
    drawHair(canvas, b.left + 32f, b.right - 32f, lineY, pc.ROW_LINE)
    val bp = paint(pc.TEXT2, 25f, TF_NORMAL)
    fitSize(bp, bottomText, b.width - 64f, 25f, 20f)
    drawCenterY(canvas, bottomText, b.left + b.width / 2f, lineY + 2f + 22f, bp, Paint.Align.CENTER)
}

suspend fun renderPlayerSinglePoster(context: Context, d: PlayerSinglePosterData, dark: Boolean = false): Bitmap = withContext(Dispatchers.IO) {
    val pc = posterColorsFor(dark)
    val avatars = loadPlayerPosterImages(context, listOf(d.avatarUrl), reqSize = 400)
    val logos = loadPlayerPosterImages(context, listOf(d.homeLogoUrl, d.awayLogoUrl), reqSize = 300)
    val brandLogo = loadPosterBrandLogo(context)
    val detailH = computePlayerDetailBoxHeight(d.hasDefRow)
    val stack = computePosterStack(left = 80, width = 920, startY = 388, sectionHeights = listOf(168, 216, detailH))
    val innerL = 80f
    val headTop = 172f
    val bitmap = Bitmap.createBitmap(1080, stack.canvasHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawPosterBaseCard(canvas, PosterBox(36, 36, 1008, canvas.height - 72), pc)

    drawPlayerLeftPill(canvas, left = 80f, top = 80f, height = 52f, text = "单场表现", pc = pc)
    val rightTop = paint(pc.SUB, 28f, TF_NORMAL)
    drawCenterY(canvas, "球员数据分享", 1000f, 106f, rightTop, Paint.Align.RIGHT)

    val avatarBmp = normImgUrl(d.avatarUrl)?.let { avatars[it] }
    drawAvatarCrop(canvas, avatarBmp, cx = innerL + 88f, cy = headTop + 88f, d = 176f, fallbackName = d.name, pc = pc)

    val nameP = paint(pc.INK, 52f, TF_BOLD)
    fitSize(nameP, d.name, 680f, 52f, 30f)
    drawCenterY(canvas, d.name, 304f, headTop + 62f, nameP, Paint.Align.LEFT)

    val subP = paint(pc.TEXT2, 30f, TF_NORMAL)
    fitSize(subP, d.subLine, 680f, 30f, 22f)
    drawCenterY(canvas, d.subLine, 304f, headTop + 128f, subP, Paint.Align.LEFT)

    val homeLogoBmp = normImgUrl(d.homeLogoUrl)?.let { logos[it] }
    val awayLogoBmp = normImgUrl(d.awayLogoUrl)?.let { logos[it] }

    val b = stack.boxes[0]
    drawRound(canvas, b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(), 36f, paint(pc.INNER, 10f, TF_NORMAL))

    fun drawTeamGroup(cx: Float, name: String, logoBmp: Bitmap?, isPlayerSide: Boolean, sideLabel: String) {
        val np = paint(pc.INK, 32f, TF_BOLD)
        fitSize(np, name, 160f, 32f, 24f)
        val nw = np.measureText(name)
        val groupW = 78f + nw
        val gx = cx - groupW / 2f
        drawTeamLogo(canvas, logoBmp, name, cx = gx + 32f, topY = b.top + 34f, boxSize = 64f, pc = pc)
        drawCenterY(canvas, name, gx + 78f, b.top + 66f, np, Paint.Align.LEFT)

        val labelCy = b.top + 122f
        if (isPlayerSide && d.playerResultText != null) {
            val sideP = paint(pc.SUB, 24f, TF_NORMAL)
            val resText = " · " + d.playerResultText
            val resP = paint(if (d.playerResultText == "胜") pc.RED else pc.TEXT2, 24f, TF_BOLD)
            val w1 = sideP.measureText(sideLabel)
            val w2 = resP.measureText(resText)
            val sx = cx - (w1 + w2) / 2f
            drawCenterY(canvas, sideLabel, sx, labelCy, sideP, Paint.Align.LEFT)
            drawCenterY(canvas, resText, sx + w1, labelCy, resP, Paint.Align.LEFT)
        } else {
            drawCenterY(canvas, sideLabel, cx, labelCy, paint(pc.SUB, 24f, TF_NORMAL), Paint.Align.CENTER)
        }
    }

    drawTeamGroup(b.left + 182f, d.homeName, homeLogoBmp, d.playerIsHome, "主队")
    drawTeamGroup(b.right - 182f, d.awayName, awayLogoBmp, !d.playerIsHome, "客队")

    val cx = b.left + b.width / 2f
    val scoreSize = if (d.isPre) 54f else 58f
    val scoreP = paint(if (d.isPre) pc.SUB else pc.INK, scoreSize, TF_BOLD)
    scoreP.fontFeatureSettings = "tnum"
    fitSize(scoreP, d.centerText, 256f, scoreSize, 40f)
    val subScoreP = paint(pc.SUB, scoreP.textSize, TF_BOLD)
    subScoreP.fontFeatureSettings = "tnum"
    drawLoserGrayCentered(canvas, d.centerText, cx, b.top + 62f, scoreP, subScoreP, allowSplit = !d.isPre)

    if (d.isLive) {
        val stp = paint(pc.RED, 24f, TF_BOLD)
        fitSize(stp, d.statusText, 200f, 24f, 20f)
        val textW = stp.measureText(d.statusText)
        val totalW = 14f + 10f + textW
        val startX = cx - totalW / 2f
        canvas.drawCircle(startX + 7f, b.top + 122f, 7f, paint(pc.RED_DOT, 10f, TF_NORMAL))
        drawCenterY(canvas, d.statusText, startX + 24f, b.top + 122f, stp, Paint.Align.LEFT)
    } else {
        val stp = paint(pc.SUB, 24f, TF_NORMAL)
        fitSize(stp, d.statusText, 240f, 24f, 20f)
        drawCenterY(canvas, d.statusText, cx, b.top + 122f, stp, Paint.Align.CENTER)
    }

    drawPlayerMainThree(
        canvas = canvas,
        b = stack.boxes[1],
        labels = listOf("得分", "篮板", "助攻"),
        values = listOf(d.pts, d.reb, d.ast),
        valueSize = 84f,
        valueCenterY = 132f,
        pc = pc,
    )

    val shootRow = listOf("投篮" to d.fg, "三分" to d.tp, "罚球" to d.ft)
    val defRow = listOf("抢断" to d.stl, "盖帽" to d.blk, "失误" to d.tov)
    drawPlayerDetailTwoRows(
        canvas = canvas,
        b = stack.boxes[2],
        hasDefRow = d.hasDefRow,
        r1 = if (d.hasDefRow) defRow else shootRow,
        r2 = if (d.hasDefRow) shootRow else emptyList(),
        bottomText = d.bottomText,
        pc = pc,
    )

    drawPosterBrandFooter(canvas, innerLeft = 80, innerWidth = 920, footerY = stack.footerY, brandLogo = brandLogo, pc = pc)
    bitmap
}

suspend fun renderPlayerSeasonPoster(
    context: Context,
    d: PlayerSeasonPosterData,
    dark: Boolean = false,
    heat: PlayerTeamExtraLogic.ShootHeatmapData? = null,
): Bitmap = withContext(Dispatchers.IO) {
    val pc = posterColorsFor(dark)
    val avatars = loadPlayerPosterImages(context, listOf(d.avatarUrl), reqSize = 400)
    val logos = loadPlayerPosterImages(context, listOf(d.logoUrl), reqSize = 300)
    val brandLogo = loadPosterBrandLogo(context)
    val hasHeat = hasValidShareHeat(heat)
    val stack = computePosterStack(left = 80, width = 920, startY = 392, sectionHeights = buildPlayerSeasonHeights(d.hasDefRow, hasHeat))
    val innerL = 80f
    val headTop = 172f
    val bitmap = Bitmap.createBitmap(1080, stack.canvasHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawPosterBaseCard(canvas, PosterBox(36, 36, 1008, canvas.height - 72), pc)

    drawPlayerLeftPill(canvas, left = 80f, top = 80f, height = 52f, text = "场均数据", pc = pc)
    val seasonText = d.seasonLabel.ifBlank { "赛季场均" }
    val rightTop = paint(pc.SUB, 26f, TF_NORMAL)
    fitSize(rightTop, seasonText, 420f, 26f, 20f)
    drawCenterY(canvas, seasonText, 1000f, 106f, rightTop, Paint.Align.RIGHT)

    val avatarBmp = normImgUrl(d.avatarUrl)?.let { avatars[it] }
    drawAvatarCrop(canvas, avatarBmp, cx = innerL + 98f, cy = headTop + 92f, d = 176f, fallbackName = d.name, pc = pc)
    val logoBmp = normImgUrl(d.logoUrl)?.let { logos[it] }
    drawTeamLogo(canvas, logoBmp, d.name, cx = 944f, topY = headTop + 48f, boxSize = 88f, pc = pc)

    val tx = innerL + 232f
    val textMaxW = 564f
    val nameP = paint(pc.INK, 54f, TF_BOLD)
    fitSize(nameP, d.name, textMaxW, 54f, 30f)
    drawCenterY(canvas, d.name, tx, headTop + 58f, nameP, Paint.Align.LEFT)

    val subP = paint(pc.TEXT2, 30f, TF_NORMAL)
    fitSize(subP, d.subLine, textMaxW, 30f, 22f)
    drawCenterY(canvas, d.subLine, tx, headTop + 126f, subP, Paint.Align.LEFT)

    drawPlayerMainThree(
        canvas = canvas,
        b = stack.boxes[0],
        labels = listOf("场均得分", "场均篮板", "场均助攻"),
        values = listOf(d.ppg, d.rpg, d.apg),
        valueSize = 72f,
        valueCenterY = 130f,
        pc = pc,
    )

    val shootRow = listOf("投篮命中率" to d.fg, "三分命中率" to d.tp, "罚球命中率" to d.ft)
    val defRow = listOf("场均抢断" to d.stl, "场均盖帽" to d.blk, "场均失误" to d.tov)
    drawPlayerDetailTwoRows(
        canvas = canvas,
        b = stack.boxes[1],
        hasDefRow = d.hasDefRow,
        r1 = if (d.hasDefRow) defRow else shootRow,
        r2 = if (d.hasDefRow) shootRow else emptyList(),
        bottomText = d.infoLine,
        pc = pc,
    )

    if (hasHeat && heat != null) {
        val hb = stack.boxes[2]
        val boxLeft = hb.left.toFloat()
        val boxTop = hb.top.toFloat()
        val boxRight = hb.right.toFloat()
        val boxBottom = hb.bottom.toFloat()
        val hbCx = (hb.left + hb.right) / 2f
        drawRound(canvas, boxLeft, boxTop, boxRight, boxBottom, 36f, paint(pc.INNER, 10f, TF_NORMAL))
        drawCenterY(canvas, "投篮热区", hb.left + 32f, hb.top + 44f, paint(pc.INK, 26f, TF_BOLD), Paint.Align.LEFT)

        val areaL = hb.left + 24f
        val areaT = boxTop + 78f
        val areaW = 872f
        val areaH = 716f
        val heatPaths = PlayerTeamExtraLogic.parseAllHeatPaths().map { cmds ->
            Path().apply {
                cmds.forEach { c ->
                    val a = c.args
                    when (c.op) {
                        'm' -> moveTo(a[0], a[1])
                        'l' -> lineTo(a[0], a[1])
                        'q' -> quadTo(a[0], a[1], a[2], a[3])
                        'c' -> {
                            addCircle(a[0], a[1], a[2], Path.Direction.CW)
                            close()
                        }
                    }
                }
            }
        }
        val zoneFillP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val divStrokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = Color.WHITE
        }
        val lineStrokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = Color.WHITE
        }
        val outerStrokeP = Paint(lineStrokeP).apply { strokeWidth = 6.5f }
        val bgFillP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pc.INNER.toInt() }

        fun polyLinePath(pts: List<Pair<Float, Float>>): Path = Path().apply {
            if (pts.isNotEmpty()) {
                moveTo(pts[0].first, pts[0].second)
                for (k in 1 until pts.size) lineTo(pts[k].first, pts[k].second)
            }
        }

        canvas.save()
        canvas.clipRect(areaL, areaT, areaL + areaW, areaT + areaH)
        canvas.translate(areaL, areaT)
        canvas.scale(areaW / 750f, areaW / 750f)

        canvas.drawRect(0f, 0f, 750f, 616f, bgFillP)
        for (i in 0 until 14) {
            val zone = heat.zoneAt(i) ?: continue
            zoneFillP.color = PlayerTeamExtraLogic.heatLevelColorArgb(zone.level, dark, zone.color).toInt()
            canvas.drawPath(heatPaths[i], zoneFillP)
        }
        PlayerTeamExtraLogic.HEAT_ZONE_DIVIDERS.forEach { poly ->
            if (poly.size >= 2) canvas.drawPath(polyLinePath(poly), divStrokeP)
        }
        canvas.drawRect(3.5f, 3f, 3.5f + 742f, 3f + 610.5f, outerStrokeP)
        canvas.drawLine(254.5f, 0f, 254.5f, 278f, lineStrokeP)
        canvas.drawLine(495f, 0f, 495f, 278f, lineStrokeP)
        canvas.drawLine(254.5f, 278f, 495f, 278f, lineStrokeP)
        canvas.drawPath(polyLinePath(PlayerTeamExtraLogic.arcPoints(375f, 278f, 93.5f, 0f, 180f)), lineStrokeP)
        canvas.drawPath(polyLinePath(PlayerTeamExtraLogic.arcPoints(375f, 81f, 58.5f, 25f, 155f)), lineStrokeP)
        canvas.drawCircle(375f, 81f, 21.5f, lineStrokeP)
        canvas.drawLine(322f, 54.5f, 429f, 54.5f, lineStrokeP)
        canvas.drawLine(65.5f, 0f, 65.5f, 113f, lineStrokeP)
        canvas.drawLine(683.5f, 0f, 683.5f, 113f, lineStrokeP)
        canvas.drawPath(polyLinePath(PlayerTeamExtraLogic.arcPoints(374.5f, 103.35f, 309.0f, 181.79f, -1.79f)), lineStrokeP)
        canvas.drawPath(polyLinePath(PlayerTeamExtraLogic.arcPoints(375f, 613f, 95.43f, 180f, 360f)), lineStrokeP)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
            color = Color.rgb(0x24, 0x26, 0x2B)
        }
        for (i in 0 until 14) {
            val zone = heat.zoneAt(i) ?: continue
            if (zone.fgs.isBlank() && zone.fgp.isBlank()) continue
            val lp = PlayerTeamExtraLogic.HEAT_LABELS[i]
            labelPaint.textSize = lp.fontPx
            val tw = labelPaint.measureText(zone.fgp)
            if ((i == 9 || i == 13) && tw > 48f && tw > 0f) {
                labelPaint.textSize = labelPaint.textSize * (48f / tw)
            }
            canvas.drawText(zone.fgp, lp.x, lp.y, labelPaint)
            canvas.drawText("${zone.fgm}/${zone.fgs}", lp.x, lp.y + 24f, labelPaint)
        }
        canvas.restore()

        val legendItems = listOf("1" to "高于平均水平", "2" to "处于平均水平", "3" to "低于平均水平")
        val legTp = paint(pc.INK, 24f, TF_BOLD)
        val itemWs = legendItems.map { (_, label) -> 26f + 10f + legTp.measureText(label) }
        val totalLegW = itemWs.sum() + 24f * (legendItems.size - 1)
        var legX = hbCx - totalLegW / 2f
        val cyL = boxTop + 834f
        legendItems.forEachIndexed { idx, (level, label) ->
            drawRound(canvas, legX, cyL - 13f, legX + 26f, cyL + 13f, 6f, paint(PlayerTeamExtraLogic.heatLevelColorArgb(level, dark), 10f, TF_NORMAL))
            drawCenterY(canvas, label, legX + 36f, cyL, legTp, Paint.Align.LEFT)
            legX += itemWs[idx] + 24f
        }

        val noteText = "上方命中率 · 下方命中数/出手数" + (if (heat.lastUpdate.isNotBlank()) " · 更新于 ${PlayerTeamExtraLogic.formatHeatLastUpdate(heat.lastUpdate)}" else "")
        val noteP = paint(pc.SUB, 22f, TF_NORMAL)
        fitSize(noteP, noteText, 850f, 22f, 18f)
        drawCenterY(canvas, noteText, hbCx, boxTop + 888f, noteP, Paint.Align.CENTER)
    }

    drawPosterBrandFooter(canvas, innerLeft = 80, innerWidth = 920, footerY = stack.footerY, brandLogo = brandLogo, pc = pc)
    bitmap
}
