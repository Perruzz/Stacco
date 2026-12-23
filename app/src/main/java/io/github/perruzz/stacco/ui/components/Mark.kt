package io.github.perruzz.stacco.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import io.github.perruzz.stacco.ui.theme.StaccoTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The Stacco mark: the ring of a day with a gap where a leaf sprouts, and the hand pointing at it.
 * [drawn] goes from 0 to 1 as the ring draws itself with the hand running ahead of it, [leaf] as
 * the leaf comes out; [sway] is how far the wind bends it, in degrees.
 */
@Composable
fun StaccoMark(
    modifier: Modifier = Modifier,
    drawn: () -> Float = { 1f },
    leaf: () -> Float = { 1f },
    sway: () -> Float = { 0f },
    color: Color = MaterialTheme.colorScheme.primary,
    bright: Color = StaccoTheme.colors.office,
    leafColor: Color = StaccoTheme.colors.positive,
) {
    Spacer(
        modifier.drawBehind {
            // The proportions of the launcher icon: a ring of radius 21 and stroke 7 in a square of 54.
            val unit = size.minDimension / 54f
            val r = 21f * unit
            val stroke = 7f * unit
            val c = Offset(size.width / 2f, size.height / 2f)
            val p = drawn().coerceIn(0f, 1f)
            val sweep = GAP_AT * p
            if (p > 0.002f) {
                rotate(-90f, c) {
                    drawArc(
                        Brush.sweepGradient(listOf(color, bright, color), sweepCenter(c)),
                        startAngle = 0f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(c.x - r, c.y - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
            }
            val hand = (sweep - 90f) * (PI.toFloat() / 180f)
            drawLine(color, c, Offset(c.x + 11f * unit * cos(hand), c.y + 11f * unit * sin(hand)), strokeWidth = 5f * unit, cap = StrokeCap.Round)
            drawCircle(color, radius = 3.6f * unit, center = c)
            val grown = leaf()
            if (grown > 0f) {
                val at = pointOn(c, 19f * unit, LEAF_AT)
                drawLeaf(at, 11.5f * unit * grown, -30f + sway(), leafColor)
            }
        },
    )
}

/** Where the ring stops, in degrees from 12 o'clock, and where the leaf grows, as a share of the turn. */
private const val GAP_AT = 300f
private const val LEAF_AT = 0.915f
