package com.yiyu.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object AppIcons {
    private fun circlePath(cx: Float, cy: Float, r: Float): String {
        val l = cx - r
        val d = 2 * r
        return "M$l $cy a$r $r 0 1 0 $d 0 a$r $r 0 1 0 -$d 0 Z"
    }

    private fun rrect(x: Float, y: Float, s: Float, r: Float): String {
        val r0 = x + r
        val r1 = x + s - r
        val b1 = y + s - r
        val b0 = y + s
        val top = y
        val rr = x + s
        return "M$r0 $top H$r1 A$r $r 0 0 1 $rr ${y + r} V$b1 A$r $r 0 0 1 $r1 $b0 H$r0 A$r $r 0 0 1 $x $b1 V${y + r} A$r $r 0 0 1 $r0 $top Z"
    }

    val Home = "M3.5 10.2 12 3.4l8.5 6.8v9.1a1.7 1.7 0 0 1-1.7 1.7H5.2a1.7 1.7 0 0 1-1.7-1.7Z M9.3 21V13.6h5.4V21"
    val Zone = listOf(3.5f to 3.5f, 13.5f to 3.5f, 3.5f to 13.5f, 13.5f to 13.5f)
        .joinToString(" ") { (x, y) -> rrect(x, y, 7f, 2.2f) }
    val Match = "M7 4h10v5.5a5 5 0 0 1-10 0Z M7 6H4v1.5A3.5 3.5 0 0 0 7.5 11M17 6h3v1.5a3.5 3.5 0 0 1-3.5 3.5M12 14.5V19m-4 1.5h8"
    val Person = "${circlePath(12f, 8f, 3.8f)} M4.8 20.2c.8-3.6 3.6-5.4 7.2-5.4s6.4 1.8 7.2 5.4"
    val Search = "${circlePath(10.8f, 10.8f, 6.8f)} M15.6 15.6L20.5 20.5"
    val Plus = "M12 5v14M5 12h14"
    val Share = "M12 15V3.5m0 0L8 7.5m4-4 4 4 M7 10H5.8A1.8 1.8 0 0 0 4 11.8v7.4A1.8 1.8 0 0 0 5.8 21h12.4a1.8 1.8 0 0 0 1.8-1.8v-7.4a1.8 1.8 0 0 0-1.8-1.8H17"
    val Back = "M14.5 5l-7 7 7 7"
    val Chevron = "M9.5 5l7 7-7 7"
    val Close = "M6 6l12 12M18 6L6 18"
    val Chat = "M20.5 11.5a8 8 0 0 1-8.5 8 9 9 0 0 1-3.8-.8L3.5 20l1.4-4.3A8 8 0 1 1 20.5 11.5Z"
    val Light = "M9 18h6m-5 2.5h4 M8.2 14.5a6 6 0 1 1 7.6 0c-.6.5-.8 1.5-.8 2h-6c0-.5-.2-1.5-.8-2Z"
    val Star = "M12 3.6l2.6 5.3 5.8.8-4.2 4.1 1 5.8-5.2-2.8-5.2 2.8 1-5.8-4.2-4.1 5.8-.8Z"
    val Trophy = "M8 4h8v5a4 4 0 0 1-8 0V4ZM8 6H4v2a3 3 0 0 0 3 3M17 6h3v2a3 3 0 0 1-3 3M12 13v4m-4 3h8m-6-3h4v3"
    val Refresh = "M19.5 12a7.5 7.5 0 1 1-2.2-5.3L19.5 9m0-4.5V9H15"
    val Sliders = "M4 7h9m4 0h3M4 17h3m4 0h10 ${circlePath(15f, 7f, 2.2f)} ${circlePath(9f, 17f, 2.2f)}"
    val Info = "${circlePath(12f, 12f, 8.5f)} M12 11v5m0-8.5v.2"
    val Clock = "${circlePath(12f, 12f, 8.5f)} M12 7.5V12l3 2"
    val Shield = "M12 3.5L4.5 6.5v5.6c0 4.6 3.2 7.5 7.5 9 4.3-1.5 7.5-4.4 7.5-9V6.5Z M9 12l2.2 2.2L15.5 10"
    val Check = "M5 12.5l4.5 4.5L19 7.5"
    val Moon = "M19.5 14.5A8 8 0 0 1 9.5 4.5a8.2 8.2 0 1 0 10 10Z"
    val Sparkles = "M12 3l1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8Z M19 16l.8 2.2L22 19l-2.2.8L19 22l-.8-2.2L16 19l2.2-.8Z"
    val Data = "M4 20h16 M7.5 16.5v-5m4.5 5V7m4.5 9.5V4"
    val Filter = "M4 6.5h16M6.8 12h10.4M9.6 17.5h4.8"
    val Calendar = "M7 3.5v3M17 3.5v3M4 8.5h16M6 5h12a2 2 0 0 1 2 2v11a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2Z"
    val Bell = "M18 8a6 6 0 0 0-12 0c0 7-3 8-3 8h18s-3-1-3-8 M10 19.5a2.2 2.2 0 0 0 4 0"
    val Bookmark = "M7 4.5h10a1 1 0 0 1 1 1V20l-6-3.8L6 20V5.5a1 1 0 0 1 1-1z"
    val Swap = "M4 8.5h15.5M16 5l3.5 3.5L16 12 M20 15.5H4.5M8 12l-3.5 3.5L8 19"
}

@Composable
fun AppIcon(
    pathData: String,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    strokeWidth: Float = 1.85f,
) {
    val path = remember(pathData) {
        PathParser().parsePathString(pathData).toPath(Path())
    }
    Canvas(modifier = modifier.size(size)) {
        val s = size.toPx() / 24f
        scale(s, s, pivot = Offset.Zero) {
            drawPath(
                path = path,
                color = tint,
                style = Stroke(
                    width = strokeWidth,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }
    }
}
