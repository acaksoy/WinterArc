package io.github.acaksoy.winterarc.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import io.github.acaksoy.winterarc.ui.theme.WaColors
import kotlin.math.sin

fun auraColor(setNumber: Int): Color = when (setNumber) {
    1 -> WaColors.AuraGreen
    2 -> WaColors.AuraBlue
    else -> WaColors.AuraRed
}

private class Wisp(val x: Float, val width: Float, val height: Float, val speed: Float, val phase: Float)

private val wisps = listOf(
    Wisp(x = 0.24f, width = 0.15f, height = 0.62f, speed = 5.3f, phase = 0.0f),
    Wisp(x = 0.42f, width = 0.17f, height = 0.92f, speed = 4.1f, phase = 1.7f),
    Wisp(x = 0.59f, width = 0.16f, height = 0.78f, speed = 6.2f, phase = 3.1f),
    Wisp(x = 0.76f, width = 0.13f, height = 0.55f, speed = 4.7f, phase = 4.4f),
)

/**
 * Smouldering "chakra" under a checked set's number: a soft glow with a few flickering, swaying
 * wisps of fire. Green for set 1, blue for set 2, red for 3+. Holds still when animations are off.
 */
@Composable
fun SetAura(setNumber: Int, modifier: Modifier = Modifier) {
    val still = rememberReduceMotion()
    val time by produceState(0.6f, still) {
        if (still) return@produceState
        var start = -1L
        while (true) {
            androidx.compose.runtime.withFrameNanos { now ->
                if (start < 0) start = now
                value = 0.6f + (now - start) / 1_000_000_000f
            }
        }
    }
    val color = auraColor(setNumber)
    Canvas(modifier.size(30.dp, 16.dp).clearAndSetSemantics {}) { drawAura(color, time) }
}

private fun DrawScope.drawAura(color: Color, t: Float) {
    val w = size.width
    val h = size.height
    val base = h * 0.88f

    // Soft glow pooled at the base, breathing slowly. Kept inside the 30x16 box.
    val glowAlpha = 0.30f + 0.08f * sin(t * 2.3f)
    drawOval(
        brush = Brush.radialGradient(
            listOf(color.copy(alpha = glowAlpha), color.copy(alpha = glowAlpha * 0.4f), color.copy(alpha = 0f)),
            center = Offset(w / 2, base),
            radius = w * 0.5f,
        ),
        topLeft = Offset(0f, h * 0.45f),
        size = Size(w, h * 0.55f),
    )

    val hot = lerp(color, Color.White, 0.45f)
    wisps.forEach { wisp ->
        val flicker = 0.75f + 0.18f * sin(t * wisp.speed + wisp.phase) + 0.07f * sin(t * 13.7f + wisp.phase * 2)
        val flameH = h * wisp.height * flicker
        val flameW = w * wisp.width
        val sway = sin(t * 1.9f + wisp.phase) * w * 0.06f
        val cx = w * wisp.x
        val top = base - flameH
        drawPath(
            flame(cx, base, flameW, flameH, sway),
            Brush.verticalGradient(
                0f to color.copy(alpha = 0f),
                0.45f to color.copy(alpha = 0.35f),
                0.85f to color.copy(alpha = 0.6f),
                1f to color.copy(alpha = 0.35f),
                startY = top,
                endY = base,
            ),
            blendMode = BlendMode.Plus,
        )
        // Dim hot core low in the flame.
        drawPath(
            flame(cx + sway * 0.15f, base, flameW * 0.38f, flameH * 0.45f, sway * 0.4f),
            Brush.verticalGradient(
                0f to hot.copy(alpha = 0f),
                1f to hot.copy(alpha = 0.4f),
                startY = base - flameH * 0.45f,
                endY = base,
            ),
            blendMode = BlendMode.Plus,
        )
    }
}

/** Thin flame: rounded base narrowing to a sharp tip bent sideways by [sway]. */
private fun flame(cx: Float, base: Float, width: Float, height: Float, sway: Float) = Path().apply {
    val half = width / 2
    val tipX = cx + sway
    val tipY = base - height
    moveTo(cx - half, base)
    cubicTo(cx - half, base - height * 0.35f, tipX - half * 0.15f, tipY + height * 0.35f, tipX, tipY)
    cubicTo(tipX + half * 0.15f, tipY + height * 0.35f, cx + half, base - height * 0.35f, cx + half, base)
    quadraticTo(cx, base + half * 0.6f, cx - half, base)
    close()
}
