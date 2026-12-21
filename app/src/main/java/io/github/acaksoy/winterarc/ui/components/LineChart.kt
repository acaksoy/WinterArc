package io.github.acaksoy.winterarc.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import io.github.acaksoy.winterarc.domain.ChartPoint
import io.github.acaksoy.winterarc.ui.theme.WaColors

/** Minimal lime line chart: three grid lines, straight segments, a dot on the latest point. */
@Composable
fun LineChart(points: List<ChartPoint>, start: Long, end: Long, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val grid = 3
        repeat(grid) { i ->
            val y = size.height * (i + 1) / (grid + 1)
            drawLine(WaColors.Hairline, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
        }
        if (points.isEmpty()) return@Canvas
        val minV = points.minOf { it.value }
        val maxV = points.maxOf { it.value }
        val pad = if (maxV == minV) maxOf(1f, maxV * 0.1f) else (maxV - minV) * 0.15f
        val lo = minV - pad
        val hi = maxV + pad
        val span = (end - start).coerceAtLeast(1)
        val inset = 8.dp.toPx()
        fun x(t: Long) = if (points.size == 1 && start == end) size.width / 2
            else inset + (size.width - 2 * inset) * ((t - start).toFloat() / span)
        fun y(v: Float) = size.height - size.height * ((v - lo) / (hi - lo))

        val path = Path()
        points.forEachIndexed { i, p -> if (i == 0) path.moveTo(x(p.time), y(p.value)) else path.lineTo(x(p.time), y(p.value)) }
        drawPath(path, WaColors.AccentText, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        val last = points.last()
        drawCircle(WaColors.AccentText, radius = 5.dp.toPx(), center = Offset(x(last.time), y(last.value)))
    }
}
