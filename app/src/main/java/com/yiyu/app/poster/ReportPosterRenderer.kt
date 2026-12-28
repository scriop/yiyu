package com.yiyu.app.poster

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

suspend fun renderReportPoster(
    context: Context,
    rows: List<ReportRowItem>,
    dateLabel: String,
    totalCandidateCount: Int,
    dark: Boolean = false,
): Bitmap = withContext(Dispatchers.IO) {
    val pc = posterColorsFor(dark)
    val safeRows = rows.take(12)
    val imgMap = loadAllImages(
        context,
        safeRows.flatMap { listOf(it.homeLogoUrl, it.awayLogoUrl) },
        emptyList(),
    )
    val brandLogo = loadPosterBrandLogo(context)

    val listH = 32 + safeRows.size * 116
    val H = computeReportPosterHeight(safeRows.size)
    val stack = computePosterStack(left = 80, width = 920, startY = 220, sectionHeights = listOf(listH))
    val bmp = Bitmap.createBitmap(1080, H, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)

    drawPosterBaseCard(canvas, PosterBox(36, 36, 1008, H - 72), pc)

    drawCenterY(canvas, "精选战报", 80f, 106f, paint(pc.INK, 40f, TF_BOLD), Paint.Align.LEFT)
    val dp = paint(pc.SUB, 28f, TF_NORMAL)
    fitSize(dp, dateLabel, 640f, 28f, 20f)
    drawCenterY(canvas, dateLabel, 1000f, 106f, dp, Paint.Align.RIGHT)

    val multiLeague = safeRows.map { it.leagueShort }.toSet().size > 1
    val subText = if (multiLeague) {
        "自选 ${safeRows.size} 场 · 跨联赛精选（候选 $totalCandidateCount 场）"
    } else {
        "自选 ${safeRows.size} 场 · 一域赛程精选"
    }
    val subP = paint(pc.SUB, 26f, TF_NORMAL)
    fitSize(subP, subText, 920f, 26f, 20f)
    drawCenterY(canvas, subText, 80f, 172f, subP, Paint.Align.LEFT)

    val listY = 220f
    drawRound(canvas, 80f, listY, 1000f, listY + listH, 36f, paint(pc.INNER, 10f, TF_NORMAL))

    safeRows.forEachIndexed { i, row ->
        val cy = listY + 16f + i * 116f + 58f
        if (i > 0) drawHair(canvas, 104f, 976f, cy - 58f, pc.ROW_LINE)

        drawTeamLogo(canvas, imgMap[normImgUrl(row.homeLogoUrl)], row.homeName, 134f, cy - 26f, 52f, pc)
        drawTeamLogo(canvas, imgMap[normImgUrl(row.awayLogoUrl)], row.awayName, 946f, cy - 26f, 52f, pc)

        val hp = paint(pc.INK, 33f, TF_BOLD)
        fitSize(hp, row.homeName, 205f, 33f, 22f)
        drawCenterY(canvas, row.homeName, 174f, cy, hp, Paint.Align.LEFT)

        val ap = paint(pc.INK, 33f, TF_BOLD)
        fitSize(ap, row.awayName, 205f, 33f, 22f)
        drawCenterY(canvas, row.awayName, 906f, cy, ap, Paint.Align.RIGHT)

        val statusLine = if (multiLeague) "${row.leagueShort} · ${row.statusText}" else row.statusText
        val stp = paint(if (row.isLive) pc.RED else pc.SUB, 22f, if (row.isLive) TF_BOLD else TF_NORMAL)
        fitSize(stp, statusLine, 220f, 22f, 16f)
        drawCenterY(canvas, statusLine, 540f, cy - 28f, stp, Paint.Align.CENTER)

        val cp = paint(pc.INK, 40f, TF_BOLD)
        cp.fontFeatureSettings = "tnum"
        fitSize(cp, row.centerText, 220f, 40f, 26f)
        val subCp = paint(pc.SUB, cp.textSize, TF_BOLD)
        subCp.fontFeatureSettings = "tnum"
        drawLoserGrayCentered(canvas, row.centerText, 540f, cy + 14f, cp, subCp, allowSplit = row.isScore)
    }

    drawPosterBrandFooter(canvas, 80, 920, stack.footerY, brandLogo, pc)
    bmp
}
