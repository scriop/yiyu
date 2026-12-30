package com.yiyu.app.poster

import com.yiyu.app.data.ContentBlock
import kotlin.math.roundToInt

private val NO_LINE_START_PUNCT = "，。！？；：、）】》”’…,.!?;:".toSet()

const val THREAD_SOURCE_NOTE = "内容来自虎扑社区，版权归原作者所有 · 非官方客户端"

data class PosterImageBoxSpec(val boxH: Int, val drawW: Int, val drawH: Int)

data class ThreadPosterLayout(
    val topBox: PosterBox,
    val titleBox: PosterBox,
    val metaBox: PosterBox,
    val bodyBox: PosterBox,
    val imgBox: PosterBox?,
    val interactTop: Int,
    val sourceTop: Int,
    val footerY: Int,
    val cardBottom: Int,
    val canvasHeight: Int,
)

private fun wrapAllPosterLines(text: String, maxW: Float, measure: (String) -> Float): List<String> {
    val out = ArrayList<String>()
    val paras = text.replace("\r", "").split('\n')
    for (para in paras) {
        var cur = StringBuilder()
        var i = 0
        while (i < para.length) {
            val ch = para[i]
            if (cur.isNotEmpty() && measure(cur.toString() + ch) > maxW) {
                if (ch in NO_LINE_START_PUNCT) {
                    cur.append(ch)
                    out.add(cur.toString())
                    cur = StringBuilder()
                    i++
                } else {
                    out.add(cur.toString())
                    cur = StringBuilder()
                }
            } else {
                cur.append(ch)
                i++
            }
        }
        if (cur.isNotEmpty()) out.add(cur.toString())
    }
    return out.filter { it.isNotEmpty() }
}

fun wrapPosterText(text: String, maxW: Float, maxLines: Int, measure: (String) -> Float): List<String> {
    if (maxLines <= 0) return emptyList()
    val full = wrapAllPosterLines(text, maxW, measure)
    if (full.size <= maxLines) return full.filter { it.isNotEmpty() }
    val kept = full.take(maxLines).toMutableList()
    var last = kept.last().trimEnd('…')
    while (last.isNotEmpty() && measure("$last…") > maxW) {
        last = last.dropLast(1)
    }
    kept[kept.lastIndex] = last + "…"
    return kept.filter { it.isNotEmpty() }
}

fun posterPlainBody(blocks: List<ContentBlock>): String {
    val raw = blocks.filterIsInstance<ContentBlock.Text>()
        .map { it.text }
        .filter { it.isNotBlank() }
        .joinToString(" ")
    return raw
        .replace(Regex("<[^>]+>"), "")
        .replace(Regex("\\s+"), " ")
        .trim()
}

fun posterImageUrls(blocks: List<ContentBlock>): List<String> {
    return blocks.filterIsInstance<ContentBlock.Image>()
        .map { it.url.trim() }
        .filter { it.isNotBlank() }
        .distinct()
}

fun posterImageBoxSpec(imgW: Int, imgH: Int): PosterImageBoxSpec {
    if (imgW <= 0 || imgH <= 0) return PosterImageBoxSpec(boxH = 120, drawW = 0, drawH = 0)
    val dw = 920
    val dh = (imgH * 920.0 / imgW).roundToInt().coerceAtLeast(1)
    return PosterImageBoxSpec(boxH = dh, drawW = dw, drawH = dh)
}

fun computeThreadPosterLayout(titleLines: Int, bodyLines: Int, imageBoxH: Int?): ThreadPosterLayout {
    val innerL = 80
    val innerW = 920
    val topBox = PosterBox(innerL, 80, innerW, 52)
    val titleBox = PosterBox(innerL, topBox.bottom + 32, innerW, titleLines * 64)
    val metaBox = PosterBox(innerL, titleBox.bottom + 24, innerW, 36)
    val bodyH = 32 + bodyLines * 54 + 28
    val bodyBox = PosterBox(innerL, metaBox.bottom + 28, innerW, bodyH)
    val imgBox = if (imageBoxH != null && imageBoxH > 0) {
        PosterBox(innerL, bodyBox.bottom + 28, innerW, imageBoxH)
    } else {
        null
    }
    val contentBottom = imgBox?.bottom ?: bodyBox.bottom
    val interactTop = contentBottom + 32
    val sourceTop = interactTop + 44 + 24
    val footerY = sourceTop + 36 + 28
    val cardBottom = footerY + 76 + 28
    val canvasHeight = cardBottom + 36
    return ThreadPosterLayout(
        topBox = topBox,
        titleBox = titleBox,
        metaBox = metaBox,
        bodyBox = bodyBox,
        imgBox = imgBox,
        interactTop = interactTop,
        sourceTop = sourceTop,
        footerY = footerY,
        cardBottom = cardBottom,
        canvasHeight = canvasHeight,
    )
}

// shortcut: 防极端超长文图导致离屏Bitmap OOM的高度上限，常规帖子文本全量不截
const val THREAD_POSTER_MAX_CANVAS_H: Int = 8000

fun wrapPosterTextFull(text: String, maxW: Float, measure: (String) -> Float): List<String> =
    wrapAllPosterLines(text, maxW, measure).filter { it.isNotEmpty() }.ifEmpty {
        listOf(text.trim().ifBlank { "（无文字正文）" })
    }

fun posterPlainBodyFull(blocks: List<ContentBlock>): String {
    val tagRe = Regex("<[^>]+>")
    val hSpaceRe = Regex("[ \\t\\u3000]+")
    return blocks.filterIsInstance<ContentBlock.Text>()
        .map { it.text.replace(tagRe, "").replace(hSpaceRe, " ").trim() }
        .filter { it.isNotEmpty() }
        .joinToString("\n")
}

fun maxBodyLinesWithinBudget(titleLines: Int, imageBoxH: Int?, maxCanvasHeight: Int = THREAD_POSTER_MAX_CANVAS_H): Int {
    val h1 = computeThreadPosterLayout(titleLines, 1, imageBoxH).canvasHeight
    val h2 = computeThreadPosterLayout(titleLines, 2, imageBoxH).canvasHeight
    val step = (h2 - h1).coerceAtLeast(1)
    return ((maxCanvasHeight - (h1 - step)) / step).coerceAtLeast(1)
}
