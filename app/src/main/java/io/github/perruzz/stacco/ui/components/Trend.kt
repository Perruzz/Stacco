package io.github.perruzz.stacco.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min

/**
 * The balance over a few days as one smooth stroke, revealed from the left up to [drawn] (0–1),
 * with a dot on the last day. No axis: it only says which way the balance is going.
 */
internal fun DrawScope.drawTrend(values: List<Int>, color: Color, drawn: Float) {
    if (values.size < 2 || drawn <= 0f) return
    val pad = 5.dp.toPx()
    val low = min(values.min(), 0)
    val high = max(values.max(), low + 30)
    fun at(i: Int) = Offset(
        pad + (size.width - 2 * pad) * i / (values.size - 1),
        size.height - pad - (size.height - 2 * pad) * (values[i] - low) / (high - low).toFloat(),
    )
    val line = smoothLine(values.indices.map(::at))
    val area = Path().apply {
        addPath(line)
        lineTo(at(values.lastIndex).x, size.height)
        lineTo(at(0).x, size.height)
        close()
    }
    val end = size.width * drawn
    clipRect(right = end) {
        drawPath(area, Brush.verticalGradient(listOf(color.copy(alpha = 0.24f), color.copy(alpha = 0f))))
        drawPath(line, color, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    if (drawn > 0.97f) {
        val last = at(values.lastIndex)
        drawCircle(color.copy(alpha = 0.22f), radius = 5.dp.toPx(), center = last)
        drawCircle(color, radius = 2.8.dp.toPx(), center = last)
    }
}

/** A line through [points] that never overshoots them: flat at every point, curved in between. */
internal fun smoothLine(points: List<Offset>): Path = Path().apply {
    points.forEachIndexed { i, p ->
        if (i == 0) {
            moveTo(p.x, p.y)
        } else {
            val before = points[i - 1]
            val mid = (before.x + p.x) / 2f
            cubicTo(mid, before.y, mid, p.y, p.x, p.y)
        }
    }
}
