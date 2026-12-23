package io.github.perruzz.stacco.ui.today

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import io.github.perruzz.stacco.ui.components.drawLeaf
import io.github.perruzz.stacco.ui.components.rememberWatchedAmbientTime
import io.github.perruzz.stacco.ui.theme.Motion
import io.github.perruzz.stacco.ui.theme.Sky
import io.github.perruzz.stacco.ui.theme.StaccoColors
import io.github.perruzz.stacco.ui.theme.StaccoTheme
import io.github.perruzz.stacco.ui.theme.SunTimes
import io.github.perruzz.stacco.ui.theme.darker
import io.github.perruzz.stacco.ui.theme.lighter
import io.github.perruzz.stacco.ui.theme.skyAt
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The places a day without stamps is spent in. */
enum class Scene { HOME, TRAIN, SEA, TEA, FIREWORKS, SPROUT }

private const val TURN = 2f * PI.toFloat()

/**
 * A porthole on the day, where the dial would be: a small landscape in the light of the hour that
 * moves slowly by itself (on the shared ambient clock, and only while it is on screen).
 *
 * Everything is drawn in a space 100 units wide, clipped to its circle.
 */
@Composable
fun ScenePorthole(scene: Scene, hour: Float, sun: SunTimes, modifier: Modifier = Modifier) {
    val dark = StaccoTheme.dark
    val c = StaccoTheme.colors
    val watched = rememberWatchedAmbientTime()
    val opening = remember(scene) { Animatable(0f) }
    LaunchedEffect(scene) { opening.animateTo(1f, tween(900, easing = Motion.Arrive)) }
    val sky = remember(hour, sun, dark) { skyAt(hour, sun, dark) }
    val night = sun.isNight(hour)
    val circle = remember { Path().apply { addOval(Rect(0f, 0f, 100f, 100f)) } }
    val paint = remember(c, dark, night, sky) { ScenePaint(c, dark, night, sky) }

    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
        // Before Android 9 the canvas enlarges its paths like pictures, blurred: there the scene is
        // an illustration, painted once at its size.
        Spacer(
            modifier.drawWithCache {
                val picture = ImageBitmap(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1))
                CanvasDrawScope().draw(this, layoutDirection, Canvas(picture), size) { porthole(scene, paint, circle, open = 1f, time = 2.2f) }
                onDrawBehind { drawImage(picture) }
            },
        )
        return
    }
    Spacer(
        modifier
            .then(watched.modifier)
            .drawBehind { porthole(scene, paint, circle, opening.value, watched.time.value) },
    )
}

private fun DrawScope.porthole(scene: Scene, paint: ScenePaint, circle: Path, open: Float, time: Float) {
    val side = size.minDimension
    // Thinner around a small window.
    val groove = (side * 0.029f).coerceAtMost(9.dp.toPx())
    drawCircle(paint.c.groove, radius = side / 2f - groove / 2f, style = Stroke(groove))
    val inner = (side - 2f * groove - groove * 0.66f) * (0.86f + 0.14f * open)
    translate((size.width - inner) / 2f, (size.height - inner) / 2f) {
        scale(inner / 100f, Offset.Zero) {
            clipPath(circle) {
                with(paint) {
                    // The picture rises into the window as it opens.
                    backdrop(time)
                    translate(top = (1f - open) * 26f) {
                        when (scene) {
                            Scene.HOME -> home(time)
                            Scene.TRAIN -> train(time)
                            Scene.SEA -> sea(time)
                            Scene.TEA -> tea(time)
                            Scene.FIREWORKS -> fireworks(time)
                            Scene.SPROUT -> sprout(time)
                        }
                    }
                }
                // Glass: a little shade along the rim.
                drawCircle(
                    Brush.radialGradient(0.82f to Color.Transparent, 1f to Color(0xFF05251A).copy(alpha = if (paint.dark) 0.42f else 0.13f), center = Offset(50f, 50f), radius = 50f),
                    radius = 50f,
                    center = Offset(50f, 50f),
                )
            }
        }
    }
}

private class ScenePaint(val c: StaccoColors, val dark: Boolean, val night: Boolean, val sky: Sky) {

    /** Colours of the ground and of things, dimmed at night so that they belong to the same light. */
    private fun lit(color: Color): Color = when {
        dark && night -> lerp(color, sky.middle, 0.52f)
        dark -> lerp(color, sky.middle, 0.30f)
        night -> lerp(color, sky.middle, 0.34f)
        else -> color
    }

    private val meadowFar = lit(Color(0xFFA5DDB9))
    private val meadow = lit(Color(0xFF66BF8F))
    private val meadowNear = lit(Color(0xFF3C9C70))
    private val paper = lit(Color(0xFFFFFBF1))
    private val wood = lit(Color(0xFF8A6A4E))
    private val lamp = Color(0xFFFFD978)

    fun DrawScope.backdrop(time: Float) {
        // The same sky as the page, a little fuller.
        val strong = if (dark) 0f else 0.32f
        val blue = if (night) Color(0xFF8EA2D6) else Color(0xFF7CCFE0)
        drawRect(
            Brush.verticalGradient(listOf(lerp(sky.top, blue, strong), lerp(sky.middle, blue, strong * 0.35f), sky.horizon), startY = 0f, endY = 82f),
            size = Size(100f, 100f),
        )
        if (night) {
            for (i in 0 until 16) {
                val x = (i * 37 % 97) + 1.5f
                val y = (i * 23 % 43) + 4f
                drawCircle(Color.White.copy(alpha = 0.35f + 0.4f * (0.5f + 0.5f * sin(time * 1.3f + i))), radius = 0.45f + 0.2f * (i % 3), center = Offset(x, y))
            }
        }
    }

    private fun DrawScope.disc(x: Float, y: Float, r: Float) {
        val color = if (night) (if (dark) Color(0xFFE6EBFF) else Color.White) else c.sun
        drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.55f), color.copy(alpha = 0f)), center = Offset(x, y), radius = r * 2.6f), radius = r * 2.6f, center = Offset(x, y))
        drawCircle(color, radius = r, center = Offset(x, y))
        if (!night) drawCircle(Color.White.copy(alpha = 0.35f), radius = r * 0.72f, center = Offset(x - r * 0.12f, y - r * 0.14f))
    }

    private fun DrawScope.hill(left: Float, top: Float, right: Float, color: Color) {
        drawPath(
            Path().apply {
                moveTo(-2f, left)
                cubicTo(28f, left, 30f, top, 52f, top)
                cubicTo(74f, top, 76f, right, 102f, right)
                lineTo(102f, 102f)
                lineTo(-2f, 102f)
                close()
            },
            color,
        )
    }

    private fun DrawScope.tree(x: Float, y: Float, s: Float, sway: Float, color: Color) {
        drawRoundRect(wood, Offset(x - 0.9f * s, y - 10f * s), Size(1.8f * s, 11f * s), CornerRadius(0.8f * s))
        drawCircle(color.darker(0.10f), radius = 5.6f * s, center = Offset(x - 3.6f * s + sway * 0.6f, y - 11.5f * s))
        drawCircle(color.darker(0.05f), radius = 5.2f * s, center = Offset(x + 3.8f * s + sway * 0.7f, y - 12f * s))
        drawCircle(color, radius = 6.8f * s, center = Offset(x + sway, y - 16f * s))
        drawCircle(Color.White.copy(alpha = 0.12f), radius = 3.6f * s, center = Offset(x - 1.6f * s + sway, y - 18f * s))
    }

    /** A house with someone in: the lamp is lit and the chimney smokes. */
    fun DrawScope.home(time: Float) {
        disc(76f, 26f, 6.5f)
        hill(64f, 57f, 62f, meadowFar)
        val sway = sin(time * 0.9f) * 0.7f
        tree(17f, 74f, 0.86f, sway, meadow)
        hill(71f, 66f, 72f, meadow)
        // Smoke
        for (i in 0 until 4) {
            val t = (time / 4.4f + i / 4f) % 1f
            drawCircle(
                Color.White.copy(alpha = (if (dark) 0.34f else 0.8f) * (1f - t) * minOf(1f, t * 6f)),
                radius = 1.5f + 3.1f * t,
                center = Offset(61.5f + 9f * t * t + 1.2f * sin(t * 7f), 32f - 20f * t),
            )
        }
        val roof = lit(Color(0xFF3F7DAE))
        drawRoundRect(lit(Color(0xFFB98B6B)), Offset(59f, 32f), Size(5f, 13f), CornerRadius(0.8f))
        drawRoundRect(paper, Offset(34f, 46f), Size(32f, 26f), CornerRadius(1.6f))
        val gable = Path().apply {
            moveTo(30f, 48f)
            lineTo(50f, 31.5f)
            lineTo(70f, 48f)
            close()
        }
        drawPath(gable, roof)
        drawPath(gable, roof, style = Stroke(3f, join = StrokeJoin.Round))
        // Windows and door
        val glow = 0.88f + 0.12f * sin(time * 2.1f)
        for (x in listOf(38f, 55.5f)) {
            val at = Offset(x + 3.3f, 57f)
            drawCircle(Brush.radialGradient(listOf(lamp.copy(alpha = (if (night || dark) 0.6f else 0.3f) * glow), lamp.copy(alpha = 0f)), center = at, radius = 10f), radius = 10f, center = at)
            drawRoundRect(lamp.copy(alpha = glow), Offset(x, 53.4f), Size(6.6f, 7.2f), CornerRadius(1.2f))
            drawLine(paper, Offset(x + 3.3f, 53.4f), Offset(x + 3.3f, 60.6f), strokeWidth = 0.7f)
        }
        drawRoundRect(roof.darker(0.14f), Offset(46.6f, 60f), Size(6.8f, 12.4f), CornerRadius(3.2f))
        drawRect(roof.darker(0.14f), Offset(46.6f, 66f), Size(6.8f, 6.4f))
        drawCircle(lamp, radius = 0.6f, center = Offset(51.8f, 67f))
        tree(82f, 78f, 1.02f, -sway, meadowNear)
        hill(83f, 77f, 86f, meadowNear)
        // The path to the door
        drawPath(
            Path().apply {
                moveTo(47f, 72f)
                lineTo(53f, 72f)
                cubicTo(54f, 82f, 62f, 90f, 66f, 102f)
                lineTo(42f, 102f)
                cubicTo(47f, 90f, 46f, 82f, 47f, 72f)
                close()
            },
            paper.copy(alpha = 0.55f),
        )
    }

    /** A little train: it stands still and the country runs past it. */
    fun DrawScope.train(time: Float) {
        disc(28f, 27f, 6.5f)
        // Mountains, slowly
        val m = -(time * 1.1f) % 60f
        val stone = lit(Color(0xFFB9CFDD))
        for (k in 0..2) {
            for ((x, h) in listOf(0f to 21f, 21f to 30f, 41f to 18f)) {
                val at = m + k * 60f + x
                val peak = Path().apply {
                    moveTo(at - 17f, 66f)
                    lineTo(at, 66f - h)
                    lineTo(at + 17f, 66f)
                    close()
                }
                drawPath(peak, stone)
                drawPath(peak, stone, style = Stroke(2f, join = StrokeJoin.Round))
                drawPath(
                    Path().apply {
                        moveTo(at - 4.6f, 66f - h * 0.73f)
                        lineTo(at, 66f - h)
                        lineTo(at + 4.6f, 66f - h * 0.73f)
                        lineTo(at + 1.6f, 66f - h * 0.66f)
                        lineTo(at - 1.2f, 66f - h * 0.76f)
                        close()
                    },
                    Color.White.copy(alpha = if (dark) 0.5f else 0.9f),
                )
            }
        }
        hill(65f, 60f, 66f, meadowFar)
        // Trees go by behind the train
        val t = -(time * 9f) % 44f
        for (k in 0..3) tree(t + k * 44f, 74f, 0.62f, 0f, meadow)
        drawRect(meadow, Offset(-2f, 71f), Size(104f, 32f))
        // The line
        val sleepers = -(time * 26f) % 7f
        drawRect(meadowNear, Offset(-2f, 78f), Size(104f, 26f))
        for (k in 0..15) drawRoundRect(wood.copy(alpha = 0.75f), Offset(sleepers + k * 7f, 75.6f), Size(3.4f, 1.7f), CornerRadius(0.7f))
        drawLine(lit(Color(0xFF6E7A78)), Offset(-2f, 75.2f), Offset(102f, 75.2f), strokeWidth = 1.1f)
        // The train
        val body = lit(c.travel).let { if (dark) it else it.lighter(0.08f) }
        val pane = if (night || dark) lamp else Color(0xFFE9F8FF)
        translate(top = 0.35f * sin(time * 7f)) {
            for (x in listOf(13f, 33.5f)) {
                drawRoundRect(body, Offset(x, 56f), Size(19.4f, 16f), CornerRadius(3.4f))
                drawRect(Color.White.copy(alpha = 0.55f), Offset(x, 66f), Size(19.4f, 1.6f))
                for (w in 0..2) drawRoundRect(pane, Offset(x + 2.3f + w * 5.3f, 59.2f), Size(4.1f, 4.9f), CornerRadius(1f))
            }
            val nose = Path().apply {
                moveTo(54f, 59.4f)
                quadraticTo(54f, 56f, 57.4f, 56f)
                lineTo(73f, 56f)
                cubicTo(82f, 56f, 88f, 64f, 88f, 69f)
                quadraticTo(88f, 72f, 85f, 72f)
                lineTo(57f, 72f)
                quadraticTo(54f, 72f, 54f, 69f)
                close()
            }
            drawPath(nose, body)
            drawRect(Color.White.copy(alpha = 0.55f), Offset(54f, 66f), Size(32.8f, 1.6f))
            for (w in 0..1) drawRoundRect(pane, Offset(56.4f + w * 5.3f, 59.2f), Size(4.1f, 4.9f), CornerRadius(1f))
            drawPath(
                Path().apply {
                    moveTo(70.4f, 59f)
                    lineTo(74.5f, 59f)
                    quadraticTo(79.6f, 59.6f, 82f, 64f)
                    lineTo(70.4f, 64f)
                    close()
                },
                pane,
            )
            for (x in listOf(17.4f, 28.4f, 38f, 49f, 59f, 78f)) {
                drawCircle(lit(Color(0xFF3A4543)), radius = 2.3f, center = Offset(x, 72.8f))
                drawCircle(lit(Color(0xFFB9C4C1)), radius = 0.9f, center = Offset(x, 72.8f))
            }
        }
    }

    /** The sea, the sun low on it and a sail. */
    fun DrawScope.sea(time: Float) {
        val water = lit(Color(0xFF58B7C8))
        disc(58f, if (night) 34f else 47f, if (night) 7f else 13f)
        drawRect(Brush.verticalGradient(listOf(lerp(water, sky.horizon, 0.42f), water), startY = 53f, endY = 74f), Offset(-2f, 53f), Size(104f, 50f))
        // The light on the water
        val shine = if (night) Color.White else c.sun
        for (i in 0 until 6) {
            val y = 55.5f + i * 3.1f
            val w = (12f - i * 1.1f) * (0.7f + 0.3f * sin(time * 1.7f + i * 1.3f))
            drawLine(shine.copy(alpha = 0.75f - i * 0.09f), Offset(58f - w, y), Offset(58f + w, y), strokeWidth = 1.25f, cap = StrokeCap.Round)
        }
        // The boat, on the second wave
        val lift = sin(time * 1.25f)
        wave(66f, 1.5f, 26f, time * 0.55f, lerp(water, Color(0xFF1C7F94), if (dark) 0.25f else 0.22f))
        translate(left = 1.4f * sin(time * 0.3f), top = 0.9f * lift) {
            rotate(3.2f * cos(time * 1.25f), Offset(33f, 66f)) {
                val hull = Path().apply {
                    moveTo(22.5f, 63.5f)
                    lineTo(45f, 63.5f)
                    quadraticTo(42.5f, 70f, 38f, 70f)
                    lineTo(28.5f, 70f)
                    quadraticTo(24.5f, 69f, 22.5f, 63.5f)
                    close()
                }
                drawLine(wood, Offset(33.6f, 63.5f), Offset(33.6f, 36.5f), strokeWidth = 1.1f, cap = StrokeCap.Round)
                drawPath(
                    Path().apply {
                        moveTo(35.2f, 38f)
                        quadraticTo(46.5f, 50f, 45.6f, 60.6f)
                        lineTo(35.2f, 60.6f)
                        close()
                    },
                    paper,
                )
                drawPath(
                    Path().apply {
                        moveTo(32f, 42f)
                        quadraticTo(25f, 52f, 23.6f, 60.6f)
                        lineTo(32f, 60.6f)
                        close()
                    },
                    lit(c.vacation).lighter(0.18f),
                )
                drawPath(hull, lit(Color(0xFFB4533C)))
                drawLine(paper, Offset(23.6f, 65.6f), Offset(44f, 65.6f), strokeWidth = 0.9f)
            }
        }
        wave(74f, 1.9f, 31f, -time * 0.7f, lerp(water, Color(0xFF14708A), if (dark) 0.45f else 0.42f))
        wave(85f, 2.3f, 37f, time * 0.85f, lerp(water, Color(0xFF0E5F7A), if (dark) 0.6f else 0.62f))
    }

    private fun DrawScope.wave(y: Float, height: Float, length: Float, phase: Float, color: Color) {
        val path = Path()
        path.moveTo(-2f, y + height * sin(-2f / length * TURN + phase))
        var x = 0f
        while (x <= 102f) {
            path.lineTo(x, y + height * sin(x / length * TURN + phase))
            x += 2f
        }
        path.lineTo(102f, 102f)
        path.lineTo(-2f, 102f)
        path.close()
        drawPath(path, color)
    }

    /** Something hot, and nothing else to do. */
    fun DrawScope.tea(time: Float) {
        // A round window of light behind the mug
        drawCircle(Color.White.copy(alpha = if (dark) 0.07f else 0.45f), radius = 31f, center = Offset(50f, 48f))
        val table = lit(Color(0xFFE3BCA6))
        drawRect(table, Offset(-2f, 75f), Size(104f, 28f))
        drawRect(table.darker(0.08f), Offset(-2f, 75f), Size(104f, 1.6f))
        // Steam
        for (i in 0..2) {
            val x = 41f + i * 7.5f
            val path = Path()
            for (k in 0..14) {
                val u = k / 14f
                val y = 43f - 21f * u
                val dx = 2.7f * sin(u * 5.2f - time * 1.5f + i * 1.4f) * (0.35f + u)
                if (k == 0) path.moveTo(x + dx, y) else path.lineTo(x + dx, y)
            }
            drawPath(
                path,
                Brush.verticalGradient(0f to Color.White.copy(alpha = 0f), 0.45f to Color.White.copy(alpha = if (dark) 0.32f else 0.95f), 1f to Color.White.copy(alpha = 0f), startY = 21f, endY = 43.5f),
                style = Stroke(2.3f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
        val mug = lit(Color(0xFFCB6A80))
        drawArc(mug.darker(0.06f), -80f, 160f, false, Offset(59f, 53f), Size(15f, 15f), style = Stroke(3.6f, cap = StrokeCap.Round))
        drawOval(Color(0xFF062016).copy(alpha = 0.12f), Offset(31f, 75.4f), Size(38f, 4.6f))
        drawPath(
            Path().apply {
                moveTo(33f, 47f)
                lineTo(65f, 47f)
                lineTo(65f, 67f)
                quadraticTo(65f, 78f, 54f, 78f)
                lineTo(44f, 78f)
                quadraticTo(33f, 78f, 33f, 67f)
                close()
            },
            mug,
        )
        drawOval(mug.lighter(0.22f), Offset(33f, 44f), Size(32f, 6.4f))
        drawOval(lit(Color(0xFF9A5A2C)), Offset(35f, 45f), Size(28f, 4.6f))
        // A heart that beats, slowly
        val beat = 1f + 0.06f * sin(time * 2.6f)
        translate(49f, 63f) {
            scale(beat, Offset.Zero) {
                drawPath(
                    Path().apply {
                        moveTo(0f, 5.6f)
                        cubicTo(-8.4f, -0.4f, -4.6f, -6.4f, 0f, -2.6f)
                        cubicTo(4.6f, -6.4f, 8.4f, -0.4f, 0f, 5.6f)
                        close()
                    },
                    paper,
                )
            }
        }
    }

    /** Flags across the sky and fireworks over the hills. */
    fun DrawScope.fireworks(time: Float) {
        val colors = listOf(c.gold, lit(c.holiday).lighter(0.1f), lit(c.sick), lit(c.positive))
        val shows = listOf(Triple(33f, 47f, 17f), Triple(67f, 40f, 20f), Triple(50f, 60f, 13f))
        shows.forEachIndexed { i, (x, y, reach) ->
            val t = (time / 3.4f + i * 0.36f) % 1f
            val grown = 1f - (1f - t) * (1f - t) * (1f - t)
            val fade = (1f - t) * (if (t < 0.08f) t / 0.08f else 1f)
            val rays = 14
            for (k in 0 until rays) {
                val a = TURN * k / rays + i
                val r2 = reach * grown * (if (k % 2 == 0) 1f else 0.72f)
                val r1 = r2 * (0.45f + 0.4f * t)
                val drop = 5f * t * t
                val from = Offset(x + r1 * cos(a), y + r1 * sin(a) + drop)
                val to = Offset(x + r2 * cos(a), y + r2 * sin(a) + drop)
                drawLine(colors[(i + k % 2) % colors.size].copy(alpha = fade), from, to, strokeWidth = 1.5f, cap = StrokeCap.Round)
                drawCircle(colors[(i + 1) % colors.size].copy(alpha = fade), radius = 0.9f, center = to)
            }
        }
        // Flags on a string
        val string = lit(Color(0xFF7E8B86))
        fun sag(x: Float) = 15f + 9f * sin(PI.toFloat() * x / 100f)
        val line = Path().apply {
            moveTo(-2f, sag(0f))
            var x = 0f
            while (x <= 102f) {
                lineTo(x, sag(x.coerceAtMost(100f)))
                x += 4f
            }
        }
        drawPath(line, string.copy(alpha = 0.7f), style = Stroke(0.7f))
        for (i in 0 until 9) {
            val x = 6f + i * 11f
            val y = sag(x)
            val wind = 1.3f * sin(time * 1.6f + i * 0.8f)
            drawPath(
                Path().apply {
                    moveTo(x - 3.4f, y)
                    lineTo(x + 3.4f, y)
                    lineTo(x + wind, y + 7.4f)
                    close()
                },
                colors[i % colors.size],
            )
        }
        hill(80f, 73f, 79f, meadow)
        hill(90f, 83f, 88f, meadowNear)
    }

    /** A sapling with the leaves of the mark, on its own hill, while nobody is counting. */
    fun DrawScope.sprout(time: Float) {
        disc(50f, 42f, 17f)
        hill(74f, 66f, 72f, meadowFar)
        val wind = sin(time * 0.8f)
        val stem = lit(Color(0xFF2E8B62))
        val leaf = lit(Color(0xFF2FA173))
        val young = lit(Color(0xFF6CCB97))
        fun x(u: Float) = 50f + (1.2f * sin(u * 3f) + 3.4f * wind * u * u)
        fun y(u: Float) = 78f - 41f * u
        val path = Path().apply {
            moveTo(x(0f), y(0f))
            for (k in 1..12) lineTo(x(k / 12f), y(k / 12f))
        }
        drawPath(path, stem, style = Stroke(2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        for ((u, side, len) in listOf(Triple(0.34f, -1f, 15f), Triple(0.50f, 1f, 17f), Triple(0.70f, -1f, 14f), Triple(0.84f, 1f, 11.5f))) {
            drawLeaf(Offset(x(u), y(u)), len, side * (58f - 8f * u) + 5f * sin(time * 0.8f + u * 4f), if (side < 0) leaf else young, width = 1.12f)
        }
        drawLeaf(Offset(x(1f), y(1f) + 1f), 15f, 7f * wind, leaf, width = 1.12f)
        // Seeds in the air
        for (i in 0 until 5) {
            val t = (time / 11f + i * 0.21f) % 1f
            val sx = -4f + 108f * t
            val sy = 30f + 9f * i + 4f * sin(t * 9f + i)
            drawCircle(Color.White.copy(alpha = (if (dark) 0.5f else 0.95f) * sin(PI.toFloat() * t)), radius = 0.8f, center = Offset(sx, sy))
        }
        hill(88f, 75f, 87f, meadow)
        hill(95f, 88f, 92f, meadowNear)
    }
}
