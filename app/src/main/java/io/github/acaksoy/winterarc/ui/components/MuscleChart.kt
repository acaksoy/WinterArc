package io.github.acaksoy.winterarc.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import io.github.acaksoy.winterarc.domain.MuscleBalance
import io.github.acaksoy.winterarc.domain.MuscleGroup
import io.github.acaksoy.winterarc.ui.theme.WaColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val Dim = WaColors.Muted.copy(alpha = 0.5f)

/** "Muscles trained: Arms 9 sets, Shoulders 4.5 sets, …" for screen readers. */
private fun describe(values: Map<MuscleGroup, Double>): String {
    val trained = values.filterValues { it > 0 }.entries.sortedByDescending { it.value }
    if (trained.isEmpty()) return "No muscles trained yet"
    return "Muscles trained: " + trained.joinToString { "${it.key.label} ${MuscleBalance.format(it.value)} sets" }
}

/**
 * Radar of sets per muscle group. The shape is scaled to the biggest group, so it shows the
 * balance; the bars next to it give the numbers.
 */
@Composable
fun RadarChart(values: Map<MuscleGroup, Double>, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.bodySmall
    val axes = MuscleGroup.entries
    val max = values.values.maxOrNull()?.takeIf { it > 0 } ?: 0.0
    Canvas(
        modifier
            .fillMaxWidth()
            .height(232.dp)
            .semantics { contentDescription = describe(values) },
    ) {
        val labelRoom = 30.dp.toPx()
        val radius = min(size.width / 2 - 64.dp.toPx(), size.height / 2 - labelRoom)
        val center = Offset(size.width / 2, size.height / 2)
        fun point(i: Int, r: Float): Offset {
            val a = -PI / 2 + i * 2 * PI / axes.size
            return Offset(center.x + r * cos(a).toFloat(), center.y + r * sin(a).toFloat())
        }

        for (ring in 1..3) {
            val p = Path()
            axes.indices.forEach { i -> point(i, radius * ring / 3).let { if (i == 0) p.moveTo(it.x, it.y) else p.lineTo(it.x, it.y) } }
            p.close()
            drawPath(p, WaColors.Hairline, style = Stroke(1.dp.toPx()))
        }
        axes.indices.forEach { i -> drawLine(WaColors.Hairline, center, point(i, radius), 1.dp.toPx()) }

        if (max > 0) {
            val shape = Path()
            axes.forEachIndexed { i, g ->
                val pt = point(i, (radius * ((values[g] ?: 0.0) / max)).toFloat())
                if (i == 0) shape.moveTo(pt.x, pt.y) else shape.lineTo(pt.x, pt.y)
            }
            shape.close()
            drawPath(shape, WaColors.Accent.copy(alpha = 0.28f))
            drawPath(shape, WaColors.AccentText, style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
            axes.forEachIndexed { i, g ->
                val v = values[g] ?: 0.0
                if (v > 0) drawCircle(WaColors.AccentText, 3.dp.toPx(), point(i, (radius * (v / max)).toFloat()))
            }
        }

        axes.forEachIndexed { i, g ->
            val v = values[g] ?: 0.0
            val layout = measurer.measure(g.label, labelStyle.copy(color = if (v > 0) WaColors.Muted else Dim))
            val a = -PI / 2 + i * 2 * PI / axes.size
            val anchor = point(i, radius + 10.dp.toPx())
            val cx = cos(a)
            val x = when {
                abs(cx) < 0.2 -> anchor.x - layout.size.width / 2
                cx > 0 -> anchor.x
                else -> anchor.x - layout.size.width
            }
            val y = anchor.y - layout.size.height / 2 + (sin(a) * layout.size.height / 2).toFloat()
            drawText(layout, topLeft = Offset(x, y))
        }
    }
}

/** Sets per muscle group as bars, most first. Untrained groups stay listed, dimmed. */
@Composable
fun MuscleBars(values: Map<MuscleGroup, Double>, modifier: Modifier = Modifier) {
    val max = values.values.maxOrNull()?.takeIf { it > 0 } ?: 1.0
    val tabular = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum")
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        values.entries.sortedByDescending { it.value }.forEach { (group, v) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(group.label, style = MaterialTheme.typography.bodySmall, color = if (v > 0) WaColors.Muted else Dim, modifier = Modifier.width(88.dp))
                Box(Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(WaColors.Raised)) {
                    if (v > 0) {
                        Box(Modifier.fillMaxWidth((v / max).toFloat()).height(6.dp).clip(RoundedCornerShape(3.dp)).background(WaColors.Accent))
                    }
                }
                Text(
                    MuscleBalance.format(v),
                    style = tabular,
                    color = if (v > 0) WaColors.Text else Dim,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(36.dp),
                )
            }
        }
    }
}

/** "Muscles trained" card: radar plus bars, for one plan or a plan being edited. */
@Composable
fun MusclesTrainedCard(values: Map<MuscleGroup, Double>, modifier: Modifier = Modifier) {
    WaCard(modifier) {
        Text("Muscles trained", style = MaterialTheme.typography.titleMedium)
        Text("Sets per muscle · helper muscles count half", style = MaterialTheme.typography.bodySmall, color = WaColors.Muted)
        if (values.values.all { it == 0.0 }) {
            Text(
                "None of these exercises has muscles set yet",
                style = MaterialTheme.typography.bodyMedium,
                color = WaColors.Muted,
                modifier = Modifier.padding(top = 12.dp),
            )
        } else {
            RadarChart(values, Modifier.padding(top = 8.dp))
            MuscleBars(values, Modifier.padding(top = 8.dp))
        }
    }
}
