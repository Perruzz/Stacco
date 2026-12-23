package io.github.perruzz.stacco.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import io.github.perruzz.stacco.ui.theme.Sky
import io.github.perruzz.stacco.ui.theme.StaccoTheme
import io.github.perruzz.stacco.ui.theme.SunTimes
import io.github.perruzz.stacco.ui.theme.glowStrength
import io.github.perruzz.stacco.ui.theme.skyAt
import io.github.perruzz.stacco.ui.theme.tinted
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val STARS = 72
private const val STAR_GROUPS = 4

/** The light a stamp gives off: a circle that opens from the dial over the whole sky, then fades. */
class SkyPulse(val center: () -> Offset, val progress: () -> Float, val color: Color)

/**
 * The sky of the hour behind every screen: colours, the glow of the sun or the moon where it
 * would be, mist, stars and, on Today and in the setup, a few hills on the horizon.
 *
 * Everything that changes is read in the draw phase, so the sky never recomposes; its brushes are
 * only made again when its colours change. While it is not [alive] it is not redrawn at all.
 */
@Composable
fun SkyBackground(
    hour: () -> Float,
    sun: SunTimes,
    modifier: Modifier = Modifier,
    /** How far down the sky reaches, as a share of the screen. */
    reach: () -> Float = { 0.6f },
    /** From 0 to 1, how much of the hills shows. */
    hills: () -> Float = { 0f },
    /** Which way the eye looks: a whole number a tab, the glow and the hills slide with it. */
    pan: () -> Float = { 0f },
    alive: Boolean = true,
    pulse: SkyPulse? = null,
) {
    val dark = StaccoTheme.dark
    val tint = StaccoTheme.skyTint
    val paper = MaterialTheme.colorScheme.background
    val meadow = StaccoTheme.colors.office
    val time = rememberAmbientTime(alive)
    val painter = remember(dark, tint, paper, meadow) { SkyPainter(dark, tint, paper, meadow) }
    Spacer(
        modifier
            .fillMaxSize()
            // A layer of its own: a drifting sky does not redraw what is in front of it.
            .graphicsLayer()
            .drawBehind {
                with(painter) { paint(hour(), sun, reach(), hills(), pan(), time.value) }
                pulse?.let { drawPulse(it) }
            },
    )
}

private class SkyPainter(val dark: Boolean, val tint: Color, val paper: Color, val meadow: Color) {

    private var shown: Sky? = null
    private var shownSize = Size.Zero
    private var shownReach = 0f
    private var sky: Brush = Brush.verticalGradient(listOf(paper, paper))
    private var glow: Brush = sky
    private var mist: Brush = sky
    private var far = Path()
    private var near = Path()
    private var farBrush: Brush = sky
    private var nearBrush: Brush = sky

    private val stars: List<List<Offset>> = Random(11).let { r ->
        List(STAR_GROUPS) { List(STARS / STAR_GROUPS) { Offset(r.nextFloat(), r.nextFloat() * r.nextFloat()) } }
    }

    private fun DrawScope.prepare(now: Sky, reach: Float) {
        if (now == shown && size == shownSize && reach == shownReach) return
        val w = size.width
        val h = size.height
        if (size != shownSize) {
            far = hill(w, h * 0.11f, floatArrayOf(0.30f, 0.62f, 0.38f, 0.80f, 0.46f, 0.66f, 0.30f), h)
            near = hill(w, h * 0.10f, floatArrayOf(0.72f, 0.40f, 0.66f, 0.28f, 0.58f, 0.36f, 0.70f), h)
        }
        shown = now
        shownSize = size
        shownReach = reach
        val bottom = h * reach
        sky = Brush.verticalGradient(
            0f to now.top,
            0.44f to now.middle,
            0.74f to now.horizon,
            1f to paper,
            startY = 0f,
            endY = bottom,
        )
        glow = Brush.radialGradient(
            0f to now.glow.copy(alpha = glowStrength(dark)),
            0.32f to now.glow.copy(alpha = glowStrength(dark) * 0.5f),
            1f to now.glow.copy(alpha = 0f),
            center = Offset.Zero,
            radius = w * 0.85f,
        )
        val veil = lerp(now.horizon, if (dark) now.glow else Color.White, if (dark) 0.25f else 0.7f)
        mist = Brush.radialGradient(
            0f to veil.copy(alpha = if (dark) 0.20f else 0.55f),
            1f to veil.copy(alpha = 0f),
            center = Offset.Zero,
            radius = w * 0.62f,
        )
        // The further hill is almost the colour of the air; both sink into the page below them.
        val air = now.horizon
        farBrush = Brush.verticalGradient(
            0f to lerp(air, meadow, if (dark) 0.10f else 0.20f),
            1f to lerp(air, paper, 0.55f),
            startY = 0f,
            endY = h * 0.20f,
        )
        nearBrush = Brush.verticalGradient(
            0f to lerp(air, meadow, if (dark) 0.17f else 0.34f),
            1f to paper,
            startY = 0f,
            endY = h * 0.24f,
        )
    }

    /** A soft ridge [height] tall through the given points (0 = its top), filled down to the page. */
    private fun hill(w: Float, height: Float, at: FloatArray, below: Float) = Path().apply {
        // Wider than the screen on both sides, to slide without showing its ends.
        val from = -w * 0.5f
        val step = w * 2f / (at.size - 1)
        moveTo(from, at[0] * height)
        for (i in 1 until at.size) {
            val x0 = from + (i - 1) * step
            val x1 = from + i * step
            val mid = (x0 + x1) / 2f
            cubicTo(mid, at[i - 1] * height, mid, at[i] * height, x1, at[i] * height)
        }
        lineTo(from + w * 2f, below)
        lineTo(from, below)
        close()
    }

    fun DrawScope.paint(hour: Float, sun: SunTimes, reach: Float, hills: Float, pan: Float, time: Float) {
        val now = skyAt(hour, sun, dark).let { if (tint.isSpecified) it.tinted(tint, 0.55f) else it }
        prepare(now, reach)
        val w = size.width
        val h = size.height
        val bottom = h * reach
        drawRect(paper)
        drawRect(sky, size = Size(w, bottom))

        if (now.stars > 0.01f) {
            val area = Size(w * 1.3f, bottom * 0.78f)
            stars.forEachIndexed { group, unit ->
                // Each group brightens and fades in its own time.
                val twinkle = 0.55f + 0.45f * sin(time * (0.5f + 0.17f * group) + group * 1.9f)
                val points = unit.map { Offset(it.x * area.width - w * 0.15f - pan * w * 0.05f, it.y * area.height + 8.dp.toPx()) }
                drawPoints(
                    points,
                    PointMode.Points,
                    (if (dark) Color.White else now.glow).copy(alpha = now.stars * twinkle * (if (dark) 0.85f else 0.9f)),
                    strokeWidth = (1.3f + 0.5f * (group % 3)).dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }

        // The sun goes from left to right and highest at noon; the moon does the same by night.
        val day = sun.dayFraction(hour.mod(24f))
        val f = day ?: sun.nightFraction(hour.mod(24f)) ?: 0.5f
        val x = w * (0.10f + 0.80f * f) - pan * w * 0.16f
        val y = bottom * (0.66f - 0.56f * sin(PI.toFloat() * f))
        translate(x, y) { drawCircle(glow, radius = w * 0.85f, center = Offset.Zero) }

        // Two banks of mist that come and go.
        val drift = time * 2f * PI.toFloat() / 46f
        translate(w * (0.18f + 0.16f * cos(drift)) - pan * w * 0.10f, bottom * (0.34f + 0.05f * sin(drift * 2f))) {
            drawCircle(mist, radius = w * 0.62f, center = Offset.Zero)
        }
        translate(w * (0.86f + 0.13f * sin(drift)) - pan * w * 0.10f, bottom * (0.62f + 0.05f * cos(drift))) {
            drawCircle(mist, radius = w * 0.62f, center = Offset.Zero)
        }

        if (hills > 0.01f) {
            val base = bottom * 0.80f + (1f - hills) * h * 0.06f
            translate(-pan * w * 0.05f, base - h * 0.055f) { drawPath(far, farBrush, alpha = hills) }
            translate(-pan * w * 0.09f, base) { drawPath(near, nearBrush, alpha = hills) }
        }
    }
}

private fun DrawScope.drawPulse(pulse: SkyPulse) {
    val p = pulse.progress()
    val center = pulse.center()
    if (p <= 0f || p >= 1f || !center.isSpecified) return
    val radius = size.maxDimension * (0.20f + 1.15f * p)
    drawCircle(
        brush = Brush.radialGradient(
            0f to pulse.color.copy(alpha = 0f),
            0.42f to pulse.color.copy(alpha = 0.08f * (1f - p)),
            0.70f to pulse.color.copy(alpha = 0.50f * (1f - p)),
            0.84f to pulse.color.copy(alpha = 0.26f * (1f - p)),
            1f to pulse.color.copy(alpha = 0f),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}
