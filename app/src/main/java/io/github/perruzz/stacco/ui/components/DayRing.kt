package io.github.perruzz.stacco.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.perruzz.stacco.ui.theme.Motion
import io.github.perruzz.stacco.ui.theme.StaccoTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** A moment marked on the ring's track, e.g. when the hour bank would let you go. */
data class RingMarker(val fraction: Float, val color: Color)

/** A stretch of the ring in a colour of its own (the break), as shares of the turn. */
data class RingSpan(val from: Float, val to: Float, val color: Color)

/** What walks at the head of the ring. */
enum class RingHead { SUN, MOON, DOT, NONE }

/** Share of the turn over which a closed ring goes from its last color back to its first, before 12 o'clock. */
internal const val RING_BLEND = 0.035f

/**
 * Where to put the center of a sweep gradient drawn around [center]. The renderer can work out the
 * angle of the pixels lying exactly on the gradient's axis wrongly. When the center falls on a
 * pixel's center (Today's ring is 735 px wide at 420 dpi), the column through it took the color of
 * the opposite side: a hairline at 12 and at 6 o'clock. Layouts sit on whole pixels, so a center is
 * on a pixel's center or corner. A quarter of a pixel away, no pixel lies on an axis, and the
 * angle moves by a hair.
 */
internal fun sweepCenter(center: Offset): Offset = Offset(center.x + 0.25f, center.y + 0.25f)

/**
 * The colors of the progress arc as stops of a sweep gradient that starts at 12 o'clock: [first]
 * at the start, [last] from the head on ([progress], a share of the turn).
 *
 * A sweep gradient jumps from its end back to its start at 12 o'clock, exactly where the arc
 * starts. The round cap of the start, which reaches [cap] back before 12 o'clock, used to take the
 * head's color (a half-moon of another color, or another opacity during the break), and a closed
 * ring showed a straight seam. So the colors are back to [first] before 12 o'clock:
 * - while the ring is open, in the gap between the head and the start, where nothing is drawn;
 * - once it closes, over a [blend] of the turn just before 12 o'clock, so a full ring has no seam.
 *   The head, in its last stretch, already takes on that blend: closing the ring is seamless too. A
 *   ring that stays open has none: its end would take the colour of its start.
 */
internal fun ringStops(first: Color, last: Color, progress: Float, cap: Float, blend: Float = RING_BLEND): Array<Pair<Float, Color>> {
    val back = (1f - cap).coerceIn(0.5f, 1f)
    val fade = (back - blend).coerceAtLeast(0.05f)
    val head = progress.coerceIn(0.05f, fade)
    val rampFrom = (progress + cap).coerceIn(head, fade)
    return listOf(0f to first, head to last, rampFrom to last, back to first, 1f to first)
        .distinctBy { it.first }
        .toTypedArray()
}

/** The room between the edge of the ring and the middle of its stroke, in strokes. */
private const val RING_INSET = 1.2f

/**
 * The working day as a ring: it fills clockwise from the entry to the exit, the break in its own
 * colour, and the sun walks at its head. Past the exit a thin golden lap counts the extra time; on a
 * day that ended short of its hours a red one, the other way round, counts what is missing.
 *
 * The motion of a still ring (the sun breathing, a gleam that runs along the arc while [flowing])
 * runs on the shared ambient clock.
 */
@Composable
fun DayRing(
    progress: Float,
    colors: List<Color>,
    trackColor: Color,
    modifier: Modifier = Modifier,
    thickness: Dp = 16.dp,
    /** Distance of the stroke from the edge: room for the sun and its glow. */
    inset: Dp = thickness * RING_INSET,
    flowing: Boolean = true,
    glowColor: Color = colors.last(),
    markers: List<RingMarker> = emptyList(),
    spans: List<RingSpan> = emptyList(),
    head: RingHead = RingHead.DOT,
    /** What the day brings to the hour bank, or takes from it, in turns outside the ring (see [bankLap]). */
    lap: Float = 0f,
    /** From 0 to 1, the leaf of the Stacco mark sprouting on the closed ring. */
    leaf: () -> Float = { 0f },
    content: @Composable BoxScope.() -> Unit,
) {
    // Entrance: the sun walks from the start of the day to now the first time the ring is shown.
    val intro = remember { Animatable(0f) }
    LaunchedEffect(Unit) { intro.animateTo(1f, tween(1500, easing = Motion.Travel)) }
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 60f),
        label = "ring-progress",
    )
    val beyond by animateFloatAsState(lap.coerceIn(-LAP_TURNS, LAP_TURNS), spring(dampingRatio = 0.9f, stiffness = 60f), label = "ring-lap")
    val time = rememberAmbientTime(active = head != RingHead.NONE || flowing)
    val c = StaccoTheme.colors
    val leafColor = c.positive

    Box(
        modifier = modifier.drawBehind {
            val stroke = thickness.toPx()
            val radius = min(size.width, size.height) / 2f - inset.toPx()
            val center = Offset(size.width / 2f, size.height / 2f)
            val day = dayLine(animated, beyond, intro.value, ringOpening(radius, stroke))
            val p = day.ring

            drawCircle(trackColor, radius = radius, center = center, style = Stroke(width = stroke))

            for (marker in markers) {
                if (marker.fraction !in 0.01f..0.99f) continue
                val at = pointOn(center, radius, marker.fraction)
                drawCircle(marker.color, radius = stroke * 0.30f, center = at)
                drawCircle(marker.color.copy(alpha = 0.35f), radius = stroke * 0.62f, center = at, style = Stroke(width = stroke * 0.14f))
            }

            if (p <= 0.0005f) return@drawBehind

            // How far, as a share of the turn, the round cap of the start reaches back before 12 o'clock.
            val cap = asin(((stroke / 2f + 1f) / radius).coerceAtMost(1f)) / (2f * PI.toFloat())
            // At the very beginning of the day a tiny arc looks like a blot: only its head shows.
            if (p > 0.004f) {
                val brush = if (colors.size > 1) {
                    val blend = RING_BLEND * (1f - shortBy(beyond))
                    Brush.sweepGradient(colorStops = ringStops(colors.first(), colors.last(), p, cap, blend), center = sweepCenter(center))
                } else {
                    null
                }
                val solid = colors.first()
                rotate(-90f, center) {
                    for ((from, to, color) in stretches(p, spans, cap)) {
                        when {
                            color != null -> ringArc(center, radius, from, to, stroke, color = color)
                            brush != null -> ringArc(center, radius, from, to, stroke, brush = brush)
                            else -> ringArc(center, radius, from, to, stroke, color = solid)
                        }
                    }
                    if (flowing) gleam(center, radius, stroke, p, time.value)
                }
            }

            bankLap(center, radius + stroke * 0.78f, line = stroke * 0.34f, broad = stroke * 0.58f, turns = day.lap, gained = c.gold, missing = c.negative)

            leaf().let { grown -> if (grown > 0f) sprout(center, radius, stroke, grown, leafColor) }

            val at = pointOn(center, radius, p)
            when (head) {
                RingHead.SUN -> sun(at, stroke, c.sun, time.value)
                RingHead.MOON -> moon(at, stroke, c.moon, time.value)
                RingHead.DOT -> dot(at, stroke, glowColor, time.value)
                RingHead.NONE -> {}
            }
        },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** How far the lap outside a ring goes: two turns, two hours. */
internal const val LAP_TURNS = 2f

/**
 * What a day does to the hour bank in turns outside its ring, an hour a turn, on Today as on the
 * calendar: above zero what it brings, below zero what it takes.
 */
internal fun lapTurns(minutes: Int): Float = (minutes / 60f).coerceIn(-LAP_TURNS, LAP_TURNS)

/**
 * What a day brings to the hour bank, or takes from it, outside its ring and an hour a turn. Past
 * the hours due the closed ring spills over into a golden line that goes on round it; short of them
 * the ring stays open, and from where it should have closed what is missing goes back, in red. The
 * second hour goes over the first and makes it broader; after two hours it stays as it is, and the
 * number beside it says the rest.
 *
 * @param inner where the line begins, going outwards from the [center].
 * @param line how thick it is in the first hour, [broad] in the second.
 * @param turns see [lapTurns].
 */
internal fun DrawScope.bankLap(center: Offset, inner: Float, line: Float, broad: Float, turns: Float, gained: Color, missing: Color) {
    val length = abs(turns)
    if (length <= 0.002f) return
    val color = if (turns > 0f) gained else missing
    fun lap(share: Float, thick: Float) {
        val radius = inner + thick / 2f
        // A closed lap has no ends: its round caps would thicken the point where they meet.
        if (share >= 1f) {
            drawCircle(color, radius = radius, center = center, style = Stroke(thick))
        } else if (share > 0f) {
            val back = if (turns > 0f) 0f else share
            rotate(-90f, center) { ringArc(center, radius, -back, share - back, thick, color = color) }
        }
    }
    lap(length.coerceAtMost(1f), line)
    lap((length - 1f).coerceAtMost(1f), broad)
}

/**
 * The least a ring stays open on a day short of its hours, as a share of the turn: a gap of a few
 * minutes is narrower than the round ends of the arc, which used to close it. Wide enough for them
 * and for as much again to be seen through.
 */
internal fun ringOpening(radius: Float, stroke: Float): Float = stroke * 1.8f / (2f * PI.toFloat() * radius)

/** Whether a day is short of its hours, by its [turns]: from 0 to 1 over the first minute, so that nothing jumps when one is put right by hand. */
private fun shortBy(turns: Float): Float = (-turns * 60f).coerceIn(0f, 1f)

/** How far the line of a day goes: along its [ring], as a share of the turn, and outside it, in turns ([lap]). */
internal class DayLine(val ring: Float, val lap: Float)

/**
 * One line for a day, [share] of its ring, and for what it does to the hour bank, [turns] outside it
 * (see [lapTurns]). As much of it as is [drawn], from 0 to 1, goes round the ring first and only then
 * outside it. A ring short of its hours stays [open] at least so much, even for a minute.
 */
internal fun dayLine(share: Float, turns: Float, drawn: Float, open: Float): DayLine {
    val end = min(share, 1f - open * shortBy(turns))
    val run = (end + abs(turns)) * drawn
    val ring = min(run, end)
    // It spills over from a closed ring only: on the way from a short day to a long one the two never
    // run side by side.
    val closed = if (turns > 0f) ((share - 0.97f) / 0.03f).coerceIn(0f, 1f) else 1f
    return DayLine(ring, (run - ring) * closed * if (turns < 0f) -1f else 1f)
}

/** The point [fraction] of the turn after 12 o'clock. */
internal fun pointOn(center: Offset, radius: Float, fraction: Float): Offset {
    val a = (2.0 * PI * fraction - PI / 2.0).toFloat()
    return Offset(center.x + radius * cos(a), center.y + radius * sin(a))
}

/** A piece of the arc, from and to as shares of the turn; [color] null for the ring's own colours. */
internal data class Stretch(val from: Float, val to: Float, val color: Color?)

/**
 * The arc up to [p] cut into its stretches: what lies in one of the [spans] in its colour, the
 * rest in the ring's own. Each end steps back by a little more than its round cap ([cap], a share
 * of the turn), so neighbours show a thin gap between them.
 */
internal fun stretches(p: Float, spans: List<RingSpan>, cap: Float): List<Stretch> {
    val step = cap * 1.2f
    val out = mutableListOf<Stretch>()
    var from = 0f
    for (span in spans.sortedBy { it.from }) {
        if (span.from >= p) break
        // Shorter than its own caps it would be a blot that pushes the others apart: left out.
        if (span.to - span.from < 2f * step) continue
        if (span.from - step > from) out += Stretch(from, span.from - step, null)
        val open = span.to >= p
        val start = span.from + step
        val end = if (open) p else span.to - step
        if (end > start) out += Stretch(start, end, span.color)
        from = span.to + step
        if (open) return out
    }
    if (p > from) out += Stretch(from, p, null)
    return out
}

private fun DrawScope.ringArc(center: Offset, radius: Float, from: Float, to: Float, stroke: Float, color: Color = Color.Unspecified, brush: Brush? = null) {
    val start = from * 360f
    val sweep = ((to - from) * 360f).coerceAtLeast(0.01f)
    val topLeft = Offset(center.x - radius, center.y - radius)
    val size = Size(radius * 2f, radius * 2f)
    val style = Stroke(width = stroke, cap = StrokeCap.Round)
    if (brush != null) {
        drawArc(brush, start, sweep, useCenter = false, topLeft = topLeft, size = size, style = style)
    } else {
        drawArc(color, start, sweep, useCenter = false, topLeft = topLeft, size = size, style = style)
    }
}

/** A soft light that runs along the arc towards its head, once every seven seconds. */
private fun DrawScope.gleam(center: Offset, radius: Float, stroke: Float, p: Float, time: Float) {
    val run = (time / 7f) % 1f
    val at = p * (run * 1.25f - 0.12f)
    if (at <= 0f || at >= p) return
    val angle = (2.0 * PI * at).toFloat()
    val spot = Offset(center.x + radius * cos(angle), center.y + radius * sin(angle))
    val strength = sin(PI.toFloat() * (at / p)).coerceIn(0f, 1f)
    val half = min(0.055f, p / 3f)
    drawArc(
        brush = Brush.radialGradient(
            listOf(Color.White.copy(alpha = 0.5f * strength), Color.White.copy(alpha = 0f)),
            center = spot,
            radius = stroke * 4.2f,
        ),
        startAngle = (at - half) * 360f,
        sweepAngle = half * 2f * 360f,
        useCenter = false,
        topLeft = Offset(center.x - radius, center.y - radius),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(width = stroke * 0.92f, cap = StrokeCap.Round),
    )
}

private fun DrawScope.halo(at: Offset, radius: Float, color: Color, alpha: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            0f to color.copy(alpha = alpha),
            0.45f to color.copy(alpha = alpha * 0.45f),
            1f to color.copy(alpha = 0f),
            center = at,
            radius = radius,
        ),
        radius = radius,
        center = at,
    )
}

/** The sun of the working day: a warm disc with short rays that turn slowly. */
private fun DrawScope.sun(at: Offset, stroke: Float, color: Color, time: Float) {
    val breath = 0.5f + 0.5f * sin(time * 1.5f)
    halo(at, stroke * (2.7f + 0.35f * breath), color, 0.75f)
    val disc = stroke * 0.86f
    val rays = 8
    for (i in 0 until rays) {
        val a = (2f * PI.toFloat() * i / rays) + time * 0.35f
        val long = if (i % 2 == 0) 1.62f else 1.46f
        drawLine(
            color,
            Offset(at.x + disc * 1.26f * cos(a), at.y + disc * 1.26f * sin(a)),
            Offset(at.x + disc * long * cos(a), at.y + disc * long * sin(a)),
            strokeWidth = stroke * 0.20f,
            cap = StrokeCap.Round,
        )
    }
    drawCircle(color, radius = disc, center = at)
    drawCircle(Color.White.copy(alpha = 0.55f), radius = disc * 0.62f, center = Offset(at.x - disc * 0.10f, at.y - disc * 0.12f))
}

/** The last crescent drawn and its radius: made at its own size, as a path enlarged by the canvas blurs before Android 9. */
private class Crescent(val radius: Float) {
    val path: Path = Path().apply {
        op(
            Path().apply { addOval(Rect(Offset.Zero, radius)) },
            Path().apply { addOval(Rect(Offset(0.46f * radius, -0.26f * radius), 0.86f * radius)) },
            PathOperation.Difference,
        )
    }
}

private var crescent: Crescent? = null

/** By night it is a crescent, lit from the lower left. */
private fun DrawScope.moon(at: Offset, stroke: Float, color: Color, time: Float) {
    halo(at, stroke * (2.65f + 0.15f * sin(time * 1.1f)), color, 0.55f)
    val radius = stroke * 1.05f
    val shape = crescent?.takeIf { it.radius == radius } ?: Crescent(radius).also { crescent = it }
    translate(at.x, at.y) { drawPath(shape.path, color) }
}

private fun DrawScope.dot(at: Offset, stroke: Float, color: Color, time: Float) {
    halo(at, stroke * (1.6f + 0.35f * sin(time * 2.4f)), color, 0.55f)
    drawCircle(Color.White.copy(alpha = 0.92f), radius = stroke * 0.26f, center = at)
}

/** The leaf of the mark growing out of the closed ring, at about eleven. */
private fun DrawScope.sprout(center: Offset, radius: Float, stroke: Float, grown: Float, color: Color) {
    val at = pointOn(center, radius, 0.915f)
    drawLeaf(at, stroke * 3.6f * grown, -30f + 14f * (1f - grown), color)
}
