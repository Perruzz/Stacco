package io.github.perruzz.stacco.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.layout.onVisibilityChanged
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import io.github.perruzz.stacco.ui.theme.StaccoTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * A badge whose shape keeps slowly morphing (star → hexagon → flower → circle …)
 * like a living pebble. Used for heroes and empty states. It only moves while it is on screen.
 */
@Composable
fun MorphBadge(
    icon: ImageVector?,
    colors: List<Color>,
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
    iconTint: Color = Color.White,
    periodMillis: Int = 2600,
) {
    val shapes = remember {
        listOf(
            RoundedPolygon.star(numVerticesPerRadius = 9, innerRadius = 0.84f, rounding = CornerRounding(0.32f)).normalized(),
            RoundedPolygon(numVertices = 6, rounding = CornerRounding(0.42f)).normalized(),
            RoundedPolygon.star(numVerticesPerRadius = 5, innerRadius = 0.72f, rounding = CornerRounding(0.4f)).normalized(),
            RoundedPolygon.circle(numVertices = 12).normalized(),
            RoundedPolygon.star(numVerticesPerRadius = 4, innerRadius = 0.78f, rounding = CornerRounding(0.5f)).normalized(),
        )
    }
    val morphs = remember { shapes.indices.map { Morph(shapes[it], shapes[(it + 1) % shapes.size]) } }
    val watched = rememberWatchedAmbientTime()
    val androidPath = remember { android.graphics.Path() }
    val matrix = remember { android.graphics.Matrix() }

    Box(
        modifier = modifier
            .size(size)
            .then(watched.modifier)
            .drawBehind {
                val seconds = watched.time.value
                val phase = (seconds * 1000f / periodMillis) % morphs.size
                val index = phase.toInt().coerceIn(0, morphs.lastIndex)
                val local = FastOutSlowInEasing.transform((phase - index).coerceIn(0f, 1f))
                androidPath.rewind()
                morphs[index].toPath(local, androidPath)
                matrix.setScale(this.size.width, this.size.height)
                androidPath.transform(matrix)
                rotate(seconds * 360f / 28f) {
                    drawPath(
                        path = androidPath.asComposePath(),
                        brush = Brush.linearGradient(colors, start = Offset.Zero, end = Offset(this.size.width, this.size.height)),
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(size * 0.42f))
        }
    }
}

/** Drawn again and again, always on the main thread: one path is enough for every leaf. */
private val leafPath: Path by lazy { Path() }

/**
 * Draws the leaf of the Stacco mark, [length] long from [base], pointing [degrees] clockwise from
 * straight up. Its outline is worked out in place: a small path enlarged by the canvas comes out
 * blurred before Android 9.
 */
internal fun DrawScope.drawLeaf(base: Offset, length: Float, degrees: Float, color: Color, width: Float = 1f) {
    if (length <= 0f) return
    val a = degrees * (PI.toFloat() / 180f)
    val cos = cos(a) * length
    val sin = sin(a) * length
    fun x(u: Float, v: Float) = base.x + u * width * cos - v * sin
    fun y(u: Float, v: Float) = base.y + u * width * sin + v * cos
    val path = leafPath
    path.rewind()
    path.moveTo(base.x, base.y)
    path.quadraticTo(x(-0.62f, -0.42f), y(-0.62f, -0.42f), x(0f, -1f), y(0f, -1f))
    path.quadraticTo(x(0.62f, -0.42f), y(0.62f, -0.42f), base.x, base.y)
    path.close()
    drawPath(path, color)
}

private class Falling(
    val vx: Float,
    val vy: Float,
    val fall: Float,
    val sway: Float,
    val pace: Float,
    val turn: Float,
    val spin: Float,
    val flutter: Float,
    val length: Float,
    val color: Color,
    val round: Boolean,
)

private const val LEAVES = 84
private const val LEAVES_SECONDS = 4.6f

/**
 * A burst of leaves thrown in the air that then sail down, each at its own pace, with a few
 * golden dots among them: the leaf of the mark, let go. Changing [trigger] fires a new burst.
 */
@Composable
fun LeafBurst(trigger: Int, modifier: Modifier = Modifier, origin: () -> Offset = { Offset.Unspecified }) {
    if (trigger <= 0) return
    val c = StaccoTheme.colors
    val palette = listOf(c.positive, MaterialTheme.colorScheme.primary, c.office, c.gold, c.travel, c.sun)
    val leaves = remember(trigger) {
        val random = Random(trigger)
        List(LEAVES) {
            val angle = random.nextFloat() * 2f * PI.toFloat()
            val speed = 260f + random.nextFloat() * 620f
            Falling(
                vx = cos(angle) * speed * 0.9f,
                vy = sin(angle) * speed * 0.7f - 620f,
                fall = 150f + random.nextFloat() * 130f,
                sway = 14f + random.nextFloat() * 26f,
                pace = 1.6f + random.nextFloat() * 1.8f,
                turn = random.nextFloat() * 360f,
                spin = (random.nextFloat() - 0.5f) * 240f,
                flutter = 2f + random.nextFloat() * 4f,
                length = 11f + random.nextFloat() * 13f,
                color = palette[random.nextInt(palette.size)],
                round = random.nextInt(6) == 0,
            )
        }
    }
    val clock = remember(trigger) { Animatable(0f) }
    LaunchedEffect(trigger) { clock.animateTo(LEAVES_SECONDS, tween((LEAVES_SECONDS * 1000).toInt(), easing = LinearEasing)) }

    Canvas(modifier.fillMaxSize()) {
        val t = clock.value
        if (t <= 0f || t >= LEAVES_SECONDS) return@Canvas
        val start = origin().takeIf { it.isSpecified } ?: Offset(size.width / 2f, size.height * 0.36f)
        val gone = ((LEAVES_SECONDS - t) / 1.1f).coerceIn(0f, 1f)
        // Air drag: the throw dies out in a moment and leaves them falling at their own speed.
        val thrown = (1f - exp(-3.2f * t)) / 3.2f
        for (leaf in leaves) {
            val swing = sin(leaf.pace * t + leaf.turn) * leaf.sway * (1f - exp(-1.4f * t))
            val x = start.x + (leaf.vx * thrown + swing).dp.toPx()
            val y = start.y + (leaf.vy * thrown + leaf.fall * (t - thrown)).dp.toPx()
            if (y > size.height + 40.dp.toPx() || y < -60.dp.toPx()) continue
            val color = leaf.color.copy(alpha = gone)
            if (leaf.round) {
                drawCircle(color, radius = (leaf.length * 0.22f).dp.toPx(), center = Offset(x, y))
            } else {
                // Seen from the side as it turns over itself.
                val side = 0.25f + 0.75f * abs(cos(leaf.flutter * t + leaf.turn))
                drawLeaf(Offset(x, y), leaf.length.dp.toPx(), leaf.turn + leaf.spin * t + swing, color, width = side)
            }
        }
    }
}

/** A few swings when an element comes on screen, then it rests; [modifier] is what watches for it. */
class Sway internal constructor(val degrees: State<Float>, val modifier: Modifier)

/**
 * A few swings of [amplitude] degrees the first time the element is seen, then it rests: a
 * greeting, not an endless motion that keeps the screen redrawing. Read it in the draw phase.
 */
@Composable
fun rememberSway(amplitude: Float, swingMillis: Int, swings: Int = 4): Sway {
    val tilt = remember { Animatable(0f) }
    var seen by remember { mutableStateOf(false) }
    LaunchedEffect(seen) {
        if (!seen) return@LaunchedEffect
        repeat(swings) { i ->
            tilt.animateTo(if (i % 2 == 0) amplitude else -amplitude, tween(swingMillis, easing = FastOutSlowInEasing))
        }
        tilt.animateTo(0f, tween(swingMillis, easing = FastOutSlowInEasing))
    }
    return Sway(tilt.asState(), Modifier.onVisibilityChanged(minFractionVisible = 0.6f) { if (it) seen = true })
}
