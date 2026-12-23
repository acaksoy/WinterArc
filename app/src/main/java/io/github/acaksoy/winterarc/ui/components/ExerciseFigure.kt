package io.github.acaksoy.winterarc.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import io.github.acaksoy.winterarc.ui.theme.WaColors

private const val GRID = 48f
private const val HEAD_RADIUS = 3.8f

/** Draws an [ExerciseIcon]: equipment behind in violet, the body in white. */
@Composable
fun ExerciseFigure(icon: ExerciseIcon, modifier: Modifier = Modifier) {
    Spacer(
        modifier.drawWithCache {
            val body = icon.body.toPath()
            val gear = icon.gear.toPath()
            val bodyStroke = Stroke(3.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val gearStroke = Stroke(2.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            onDrawBehind {
                scale(size.width / GRID, size.height / GRID, pivot = Offset.Zero) {
                    drawPath(gear, WaColors.AccentText, style = gearStroke)
                    drawPath(body, WaColors.Text, style = bodyStroke)
                    drawCircle(WaColors.Text, HEAD_RADIUS, Offset(icon.headX, icon.headY))
                    icon.plates.forEach { (x, y, r) -> drawCircle(WaColors.AccentText, r, Offset(x, y), style = gearStroke) }
                }
            }
        },
    )
}

private fun String.toPath(): Path = if (isEmpty()) Path() else PathParser().parsePathString(this).toPath()
