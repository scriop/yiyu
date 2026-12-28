package com.yiyu.app.poster

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class TeamSeasonPosterDrawSpec(
    val teamName: String,
    val leagueTag: String,
    val logoUrl: String?,
    val recordText: String,
    val cells: List<TeamSeasonCell>,
    val lastFive: List<String>,
    val seasonTag: String = "赛季球队档案",
    val scoreRank: Int? = null,
    val paRank: Int? = null,
    val divisionLabel: String = "",
    val leaders: List<TeamPosterLeader> = emptyList(),
    val lastFiveDetail: List<TeamPosterGame> = emptyList(),
)

private fun drawTeamLeftPill(canvas: Canvas, left: Float, top: Float, height: Float, text: String, pc: PosterColors) {
    val tp = paint(pc.PILL_INK, 28f, TF_BOLD)
    fitSize(tp, text, 420f, 28f, 22f)
    val pillW = tp.measureText(text) + 48f
    drawRound(canvas, left, top, left + pillW, top + height, height / 2f, paint(pc.PILL, 10f, TF_NORMAL))
    drawCenterY(canvas, text, left + pillW / 2f, top + height / 2f, tp, Paint.Align.CENTER)
}

suspend fun renderTeamSeasonPoster(context: Context, spec: TeamSeasonPosterDrawSpec, dark: Boolean = false): Bitmap = withContext(Dispatchers.IO) {
    val pc = posterColorsFor(dark)
    val logoUrls = listOf(spec.logoUrl) + spec.lastFiveDetail.take(5).map { it.oppLogoUrl }
    val avatarUrls = spec.leaders.take(3).map { it.headshotUrl }
    val imgMap = loadAllImages(context, logoUrls, avatarUrls)
    val logoBmp = normImgUrl(spec.logoUrl)?.let { imgMap[it] }
    val brandLogo = loadPosterBrandLogo(context)

    val L = computeTeamSeasonPosterLayout(spec.cells.size, spec.lastFiveDetail.size, spec.leaders.size)
    val bmp = Bitmap.createBitmap(L.canvasWidth, L.canvasHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawPosterBaseCard(canvas, L.card, pc)

    drawTeamLeftPill(canvas, left = L.topBox.left.toFloat(), top = L.topBox.top.toFloat(), height = 52f, text = "球队赛季名片", pc = pc)
    val topRightText = spec.leagueTag.ifBlank { spec.seasonTag }.ifBlank { "NBA 常规赛" }
    val trP = paint(pc.SUB, 26f, TF_NORMAL)
    fitSize(trP, topRightText, 480f, 26f, 20f)
    drawCenterY(canvas, topRightText, (L.innerLeft + L.innerWidth).toFloat(), L.topBox.top + 26f, trP, Paint.Align.RIGHT)

    val hy = L.headBox.top.toFloat()
    drawTeamLogo(canvas, logoBmp, spec.teamName, 166f, hy + 8f, 164f, pc)
    val nameP = paint(pc.INK, 58f, TF_BOLD)
    fitSize(nameP, spec.teamName, 680f, 58f, 34f)
    drawCenterY(canvas, spec.teamName, 288f, hy + 52f, nameP, Paint.Align.LEFT)

    val recP = paint(pc.PILL_INK, 26f, TF_BOLD)
    fitSize(recP, spec.recordText, 520f, 26f, 20f)
    val recPillW = recP.measureText(spec.recordText) + 52f
    drawRound(canvas, 288f, hy + 100f, 288f + recPillW, hy + 152f, 26f, paint(pc.PILL, 10f, TF_NORMAL))
    drawCenterY(canvas, spec.recordText, 288f + recPillW / 2f, hy + 126f, recP, Paint.Align.CENTER)

    if (spec.divisionLabel.isNotBlank()) {
        val dx = 288f + recPillW + 22f
        val maxW = 1000f - dx
        if (maxW > 60f) {
            val divP = paint(pc.SUB, 25f, TF_NORMAL)
            fitSize(divP, spec.divisionLabel, maxW, 25f, 20f)
            drawCenterY(canvas, spec.divisionLabel, dx, hy + 126f, divP, Paint.Align.LEFT)
        }
    }

    L.gridBox?.let { b ->
        drawRound(canvas, b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(), 36f, paint(pc.INNER, 10f, TF_NORMAL))
        val rows = (spec.cells.size + 2) / 3
        val cw = (b.width - 64f) / 3f
        spec.cells.forEachIndexed { idx, cell ->
            val r = idx / 3
            val col = idx % 3
            val cx = b.left + 32f + cw * (col + 0.5f)
            val rTop = b.top + 20f + r * 164f
            val lp = paint(pc.SUB, 26f, TF_NORMAL)
            fitSize(lp, cell.label, cw - 16f, 26f, 20f)
            drawCenterY(canvas, cell.label, cx, rTop + 26f, lp, Paint.Align.CENTER)
            val vp = paint(pc.INK, 52f, TF_BOLD)
            vp.fontFeatureSettings = "tnum"
            fitSize(vp, cell.valueText, cw - 16f, 52f, 34f)
            drawCenterY(canvas, cell.valueText, cx, rTop + 84f, vp, Paint.Align.CENTER)

            if (cell.label == "场均得分" && spec.scoreRank != null) {
                val rp = paint(pc.RED, 23f, TF_BOLD)
                val txt = "联盟第 ${spec.scoreRank}"
                fitSize(rp, txt, cw - 16f, 23f, 18f)
                drawCenterY(canvas, txt, cx, rTop + 124f, rp, Paint.Align.CENTER)
            } else if (cell.label == "场均失分" && spec.paRank != null) {
                val rp = paint(pc.SUB, 23f, TF_NORMAL)
                val txt = "联盟第 ${spec.paRank}"
                fitSize(rp, txt, cw - 16f, 23f, 18f)
                drawCenterY(canvas, txt, cx, rTop + 124f, rp, Paint.Align.CENTER)
            }
        }
        if (rows >= 2) {
            drawHair(canvas, b.left + 32f, b.right - 32f, b.top + 168f, pc.ROW_LINE)
        }
    }

    L.leadersBox?.takeIf { spec.leaders.isNotEmpty() }?.let { b ->
        drawRound(canvas, b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(), 36f, paint(pc.INNER, 10f, TF_NORMAL))
        drawCenterY(canvas, "赛季数据王", b.left + 32f, b.top + 40f, paint(pc.INK, 28f, TF_BOLD), Paint.Align.LEFT)
        drawCenterY(canvas, "常规赛场均", b.right - 32f, b.top + 40f, paint(pc.SUB, 23f, TF_NORMAL), Paint.Align.RIGHT)
        val cw = (b.width - 64f) / 3f
        spec.leaders.take(3).forEach { item ->
            val slot = when (item.label) {
                "得分" -> 0
                "篮板" -> 1
                else -> 2
            }
            val cx = b.left + 32f + cw * (slot + 0.5f)
            val lp = paint(pc.SUB, 23f, TF_NORMAL)
            fitSize(lp, item.label, cw - 16f, 23f, 18f)
            drawCenterY(canvas, item.label, cx, b.top + 86f, lp, Paint.Align.CENTER)

            val headshotBmp = normImgUrl(item.headshotUrl)?.let { imgMap[it] }
            drawAvatarCrop(canvas, headshotBmp, cx = cx, cy = b.top + 148f, d = 80f, fallbackName = item.name, pc = pc)

            val vp = paint(pc.INK, 38f, TF_BOLD)
            vp.fontFeatureSettings = "tnum"
            fitSize(vp, item.valueText, cw - 16f, 38f, 28f)
            drawCenterY(canvas, item.valueText, cx, b.top + 222f, vp, Paint.Align.CENTER)

            val np = paint(pc.TEXT2, 25f, TF_NORMAL)
            fitSize(np, item.name, cw - 20f, 25f, 20f)
            drawCenterY(canvas, item.name, cx, b.top + 266f, np, Paint.Align.CENTER)
        }
    }

    L.wlBox?.takeIf { spec.lastFiveDetail.isNotEmpty() }?.let { b ->
        val games = spec.lastFiveDetail.take(5)
        drawRound(canvas, b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(), 36f, paint(pc.INNER, 10f, TF_NORMAL))
        drawCenterY(canvas, "近 5 场", b.left + 32f, b.top + 40f, paint(pc.INK, 28f, TF_BOLD), Paint.Align.LEFT)
        drawCenterY(canvas, teamLastFiveSummary(games), b.right - 32f, b.top + 40f, paint(pc.SUB, 24f, TF_NORMAL), Paint.Align.RIGHT)

        val cw = (b.width - 64f) / 5f
        games.forEachIndexed { i, g ->
            val cx = b.left + 32f + cw * (i + 0.5f)
            val rp = paint(
                when (g.result) {
                    "W" -> pc.GREEN_DOT
                    "L" -> pc.RED
                    else -> pc.SUB
                },
                28f,
                TF_BOLD,
            )
            drawCenterY(canvas, g.result, cx, b.top + 82f, rp, Paint.Align.CENTER)

            val sp = paint(pc.INK, 26f, TF_BOLD)
            sp.fontFeatureSettings = "tnum"
            fitSize(sp, g.scoreText, cw - 12f, 26f, 20f)
            val subSp = paint(pc.SUB, sp.textSize, TF_BOLD)
            subSp.fontFeatureSettings = "tnum"
            drawLoserGrayCentered(canvas, g.scoreText, cx, b.top + 130f, sp, subSp)

            val cy = b.top + 180f
            val side = if (g.isHome) "主" else "客"
            val sideP = paint(pc.SUB, 20f, TF_NORMAL)
            val sw = sideP.measureText(side)
            val np = paint(pc.TEXT2, 22f, TF_NORMAL)
            fitSize(np, g.oppName, 96f, 22f, 18f)
            val nw = np.measureText(g.oppName)
            val groupW = sw + 8f + 26f + 8f + nw
            val gx = cx - groupW / 2f
            drawCenterY(canvas, side, gx, cy, sideP, Paint.Align.LEFT)
            val oppLogo = normImgUrl(g.oppLogoUrl)?.let { imgMap[it] }
            drawTeamLogo(canvas, oppLogo, g.oppName, gx + sw + 8f + 13f, cy - 13f, 26f, pc)
            drawCenterY(canvas, g.oppName, gx + sw + 42f, cy, np, Paint.Align.LEFT)
        }
    }

    drawPosterBrandFooter(canvas, 80, 920, L.footerY, brandLogo, pc)
    bmp
}
