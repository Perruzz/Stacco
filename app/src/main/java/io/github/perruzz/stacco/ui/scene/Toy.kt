package io.github.perruzz.stacco.ui.scene

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import io.github.perruzz.stacco.ui.theme.Sky
import io.github.perruzz.stacco.ui.theme.StaccoColors
import io.github.perruzz.stacco.ui.theme.darker
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/** The places a day without stamps is spent in. */
enum class Scene { HOME, TRAIN, SEA, TEA, FIREWORKS, SPROUT }

internal fun toyOf(scene: Scene): Toy = when (scene) {
    Scene.HOME -> HomeToy()
    Scene.TRAIN -> TrainToy()
    Scene.SEA -> SeaToy()
    Scene.TEA -> TeaToy()
    Scene.FIREWORKS -> FireworksToy()
    Scene.SPROUT -> SproutToy()
}

/** The colours of a scene in the light of its hour, dimmed at night so that everything belongs to it. */
internal class SceneInk(val c: StaccoColors, val dark: Boolean, val night: Boolean, val sky: Sky) {

    fun lit(color: Color): Color = when {
        dark && night -> lerp(color, sky.middle, 0.52f)
        dark -> lerp(color, sky.middle, 0.30f)
        night -> lerp(color, sky.middle, 0.34f)
        else -> color
    }

    /** For who has the stage: what is played with is seen well at any hour. */
    fun bright(color: Color): Color = lerp(lit(color), color, 0.6f)

    val meadowFar = lit(Color(0xFFA5DDB9))
    val meadow = lit(Color(0xFF66BF8F))
    val meadowNear = lit(Color(0xFF3C9C70))
    val paper = lit(Color(0xFFFFFBF1))
    val wood = lit(Color(0xFF8A6A4E))
    val lamp = Color(0xFFFFD978)
}

/** What the hand should feel, from the lightest. */
internal enum class Feel { HUM, TICK, TAP, GOOD, BAD }

/**
 * A scene behind the glass: it moves by itself, answers to a touch and, when it is held, becomes a little
 * game. Its measures are hundredths of the window. Shapes are made once, at their final size: Android
 * blurs the paths it enlarges before version 9, and made again at every frame they would not be ready for
 * the next one on a fast display.
 */
internal abstract class Toy {
    /** A hundredth of the window in pixels. */
    protected var u = 0f
        private set
    protected lateinit var ink: SceneInk
        private set

    /** Seconds of life. It starts from a moment that looks good on its own, for when nothing moves. */
    protected var time = 2.2f

    /** From 0, at rest, to 1 with the game on: the scene turns into it and back. */
    var stage = 0f
        private set

    /** The game under way, or just over. */
    var game: Game? = null
        private set

    /** How much of what a game of today has left in the scene is seen, from 0 to 1. */
    var trace = 0f

    /** What it has left, when it is not the same for every game: kept until the day is over. */
    open var keepsake = 0

    protected val sparks = Sparks()
    val feels = ArrayDeque<Feel>()

    private var air: Brush = Brush.verticalGradient(listOf(Color.White, Color.White))
    private var glass: Brush = air
    private var window = Path()
    private var heart = Path()
    private var note = Path()
    protected var star = Path()
        private set

    fun fit(u: Float, ink: SceneInk) {
        if (u == this.u && this::ink.isInitialized && ink === this.ink) return
        this.u = u
        this.ink = ink
        // The same sky as the page, a little fuller.
        val strong = if (ink.dark) 0f else 0.32f
        val blue = if (ink.night) Color(0xFF8EA2D6) else Color(0xFF7CCFE0)
        air = Brush.verticalGradient(listOf(lerp(ink.sky.top, blue, strong), lerp(ink.sky.middle, blue, strong * 0.35f), ink.sky.horizon), startY = 0f, endY = 82f * u)
        window = shape { oval(0f, 0f, 100f, 100f) }
        glass = Brush.radialGradient(
            0.82f to Color.Transparent,
            1f to Color(0xFF05251A).copy(alpha = if (ink.dark) 0.42f else 0.13f),
            center = Offset(50f * u, 50f * u),
            radius = 50f * u,
        )
        // A little larger than it is ever drawn.
        heart = Shape(u * HEART).apply {
            moveTo(0f, 5.6f)
            cubicTo(-8.4f, -0.4f, -4.6f, -6.4f, 0f, -2.6f)
            cubicTo(4.6f, -6.4f, 8.4f, -0.4f, 0f, 5.6f)
            close()
        }.path
        star = star(points = 5, outer = 5f, inner = 2.5f)
        note = shape {
            oval(-2.2f, 1.2f, 3.3f, 2.5f)
            moveTo(0.5f, 2.4f)
            lineTo(0.5f, -4.2f)
            lineTo(1.1f, -4.2f)
            cubicTo(1.9f, -2.8f, 4f, -2.6f, 3.2f, 0.3f)
            cubicTo(3.1f, -1.1f, 2f, -1.6f, 1.1f, -1.7f)
            lineTo(1.1f, 2.4f)
            close()
        }
        shapes()
    }

    /** Makes the shapes, for a window of this size in this light. */
    protected abstract fun shapes()

    fun step(dt: Float) {
        time += dt
        val target = if (game != null) 1f else 0f
        stage += (target - stage) * (1f - exp(-dt * 4.6f))
        if (stage < 0.002f && target == 0f) stage = 0f
        move(dt)
        sparks.step(dt)
    }

    protected open fun move(dt: Float) {}

    fun begin(random: Random = Random.Default): Game = play(random).also {
        game = it
        begun(it)
    }

    fun end() {
        game = null
        ended()
    }

    /** The game of this scene. */
    protected abstract fun play(random: Random): Game
    protected open fun begun(game: Game) {}
    protected open fun ended() {}

    /** A touch on the scene at rest. */
    abstract fun poke(x: Float, y: Float)

    /** The scene in front of its sky. */
    protected abstract fun DrawScope.paint()

    /** What is seen through the glass: the picture rises into the window as it opens, with [open] from 0 to 1. */
    fun DrawScope.scene(open: Float) {
        val canvas = drawContext.canvas
        canvas.save()
        canvas.clipPath(window)
        backdrop()
        at(0f, (1f - open) * 26f) { paint() }
        // Glass: a little shade along the rim.
        drawCircle(glass, 50f * u, Offset(50f * u, 50f * u))
        canvas.restore()
    }

    /** What comes out of the window: drops, hearts and petals know no frame. */
    fun DrawScope.above() = drawSparks()

    // --- Drawing in hundredths ------------------------------------------------------------------

    protected fun shape(build: Shape.() -> Unit): Path = Shape(u).apply(build).path

    protected fun star(points: Int, outer: Float, inner: Float): Path = shape {
        for (i in 0 until points * 2) {
            val a = TURN * i / (points * 2) - TURN / 4f
            val r = if (i % 2 == 0) outer else inner
            if (i == 0) moveTo(r * cos(a), r * sin(a)) else lineTo(r * cos(a), r * sin(a))
        }
        close()
    }

    /** A light that fades out from the middle: made once, then drawn anywhere and at any size. */
    protected class Glow(val brush: Brush = Brush.verticalGradient(listOf(Color.White, Color.White)), val r: Float = 1f)

    protected fun glow(color: Color, r: Float, strength: Float = 0.55f) =
        Glow(Brush.radialGradient(listOf(color.copy(alpha = strength), color.copy(alpha = 0f)), center = Offset.Zero, radius = r * u), r)

    protected fun DrawScope.disc(x: Float, y: Float, r: Float, color: Color, alpha: Float = 1f) =
        drawCircle(color, r * u, Offset(x * u, y * u), alpha)

    protected fun DrawScope.halo(x: Float, y: Float, light: Glow, alpha: Float = 1f, r: Float = light.r) =
        at(x, y, 0f, r / light.r) { drawCircle(light.brush, light.r * u, Offset.Zero, alpha.coerceIn(0f, 1f)) }

    protected fun DrawScope.line(x0: Float, y0: Float, x1: Float, y1: Float, width: Float, color: Color, alpha: Float = 1f) =
        drawLine(color, Offset(x0 * u, y0 * u), Offset(x1 * u, y1 * u), width * u, StrokeCap.Round, alpha = alpha)

    protected fun DrawScope.box(x: Float, y: Float, w: Float, h: Float, corner: Float, color: Color, alpha: Float = 1f) =
        drawRoundRect(color, Offset(x * u, y * u), Size(w * u, h * u), CornerRadius(corner * u), alpha = alpha)

    protected fun DrawScope.oval(x: Float, y: Float, w: Float, h: Float, color: Color, alpha: Float = 1f) =
        drawOval(color, Offset(x * u, y * u), Size(w * u, h * u), alpha)

    protected fun pen(width: Float): Stroke = Stroke(width * u, cap = StrokeCap.Round, join = StrokeJoin.Round)

    /** Draws with the origin at a point, turned and scaled around it (never enlarged, see the class). */
    protected inline fun DrawScope.at(x: Float, y: Float, degrees: Float = 0f, sx: Float = 1f, sy: Float = sx, draw: DrawScope.() -> Unit) {
        val canvas = drawContext.canvas
        canvas.save()
        canvas.translate(x * unit, y * unit)
        if (degrees != 0f) canvas.rotate(degrees)
        if (sx != 1f || sy != 1f) canvas.scale(sx, sy)
        draw()
        canvas.restore()
    }

    /** Draws only what falls in a frame. */
    protected inline fun DrawScope.within(left: Float, top: Float, right: Float, bottom: Float, draw: DrawScope.() -> Unit) {
        val canvas = drawContext.canvas
        canvas.save()
        canvas.clipRect(left * unit, top * unit, right * unit, bottom * unit)
        draw()
        canvas.restore()
    }

    /** [u], for what is inlined elsewhere. */
    @PublishedApi internal val unit: Float get() = u

    // --- What the scenes share ------------------------------------------------------------------

    private fun DrawScope.backdrop() {
        drawRect(air, size = Size(100f * u, 100f * u))
        if (ink.night) stars(1f)
    }

    protected fun DrawScope.stars(alpha: Float) {
        for (i in 0 until 16) {
            val x = (i * 37 % 97) + 1.5f
            val y = (i * 23 % 43) + 4f
            disc(x, y, 0.45f + 0.2f * (i % 3), Color.White, alpha * (0.35f + 0.4f * (0.5f + 0.5f * sin(time * 1.3f + i))))
        }
    }

    protected fun sunColor(): Color = if (ink.night) (if (ink.dark) Color(0xFFE6EBFF) else Color.White) else ink.c.sun

    /** The sun or, at night, the moon, in its own [light]. */
    protected fun DrawScope.sun(x: Float, y: Float, r: Float, light: Glow) {
        halo(x, y, light, r = r * 2.6f)
        disc(x, y, r, sunColor())
        if (!ink.night) disc(x - r * 0.12f, y - r * 0.14f, r * 0.72f, Color.White, 0.35f)
    }

    /** A soft hill, from [left] over [top] to [right], filled to the bottom. */
    protected fun hill(left: Float, top: Float, right: Float): Path = shape {
        moveTo(-2f, left)
        cubicTo(28f, left, 30f, top, 52f, top)
        cubicTo(74f, top, 76f, right, 102f, right)
        lineTo(102f, 102f)
        lineTo(-2f, 102f)
        close()
    }

    protected fun DrawScope.tree(x: Float, y: Float, s: Float, sway: Float, color: Color) {
        box(x - 0.9f * s, y - 10f * s, 1.8f * s, 11f * s, 0.8f * s, ink.wood)
        disc(x - 3.6f * s + sway * 0.6f, y - 11.5f * s, 5.6f * s, color.darker(0.10f))
        disc(x + 3.8f * s + sway * 0.7f, y - 12f * s, 5.2f * s, color.darker(0.05f))
        disc(x + sway, y - 16f * s, 6.8f * s, color)
        disc(x - 1.6f * s + sway, y - 18f * s, 3.6f * s, Color.White, 0.12f)
    }

    /** A heart, [size] times the one on the mug. */
    protected fun DrawScope.heart(x: Float, y: Float, size: Float, color: Color, alpha: Float = 1f, degrees: Float = 0f) =
        at(x, y, degrees, size / HEART) { drawPath(heart, color, alpha) }

    /** A star, [size] out of five hundredths from the middle to its points. */
    protected fun DrawScope.star(x: Float, y: Float, size: Float, color: Color, alpha: Float = 1f, degrees: Float = 0f) =
        at(x, y, degrees, size / 5f) { drawPath(star, color, alpha) }

    protected fun DrawScope.drawSparks() = sparks.each { s ->
        val left = 1f - s.age / s.life
        val alpha = (left * 1.7f).coerceAtMost(1f) * (s.age / 0.05f).coerceAtMost(1f)
        when (s.kind) {
            Sparks.Kind.DOT -> disc(s.x, s.y, s.size * (0.4f + 0.6f * left), s.color, alpha)
            Sparks.Kind.PUFF -> disc(s.x, s.y, s.size * (0.5f + 0.9f * (1f - left)), s.color, alpha * 0.8f)
            Sparks.Kind.HEART -> heart(s.x, s.y, s.size / 5.6f * grown(s), s.color, alpha, 14f * sin(s.age * 5f + s.turn))
            Sparks.Kind.STAR -> star(s.x, s.y, s.size * grown(s), s.color, alpha, s.turn + s.spin * s.age)
            Sparks.Kind.NOTE -> at(s.x + 1.2f * sin(s.age * 5f + s.turn), s.y, 16f * sin(s.age * 4f + s.turn), grown(s)) { drawPath(note, s.color, alpha) }
        }
    }

    /** It comes out with a little jump. */
    private fun grown(s: Sparks.Spark): Float = (s.age / 0.14f).coerceAtMost(1f)

    protected fun hearts(x: Float, y: Float, count: Int, color: Color, random: Random = Random.Default) = repeat(count) {
        sparks.add(Sparks.Kind.HEART, x + random.around(2.4f), y, random.around(9f), -13f - random.nextFloat() * 9f, 0.9f + random.nextFloat() * 0.5f, 1.7f + random.nextFloat() * 1.1f, color, drag = 0.8f)
    }

    protected fun burst(x: Float, y: Float, count: Int, colors: List<Color>, speed: Float = 34f, size: Float = 0.9f, fall: Float = 40f, kind: Sparks.Kind = Sparks.Kind.DOT, random: Random = Random.Default) = repeat(count) { i ->
        val a = TURN * (i + random.nextFloat() * 0.7f) / count
        val v = speed * (0.55f + random.nextFloat() * 0.6f)
        sparks.add(kind, x, y, v * cos(a), v * sin(a), 0.55f + random.nextFloat() * 0.45f, size * (0.7f + random.nextFloat() * 0.6f), colors[i % colors.size], fall = fall, drag = 2.2f, spin = random.around(260f))
    }
}

private const val HEART = 1.3f

/** A number from -[reach] to [reach]. */
internal fun Random.around(reach: Float): Float = (nextFloat() * 2f - 1f) * reach

/** An outline given in hundredths of the window. */
internal class Shape(private val u: Float) {
    val path = Path()
    fun moveTo(x: Float, y: Float) = path.moveTo(x * u, y * u)
    fun lineTo(x: Float, y: Float) = path.lineTo(x * u, y * u)
    fun quadTo(x1: Float, y1: Float, x2: Float, y2: Float) = path.quadraticTo(x1 * u, y1 * u, x2 * u, y2 * u)
    fun cubicTo(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) = path.cubicTo(x1 * u, y1 * u, x2 * u, y2 * u, x3 * u, y3 * u)
    fun oval(x: Float, y: Float, w: Float, h: Float) = path.addOval(Rect(x * u, y * u, (x + w) * u, (y + h) * u))
    fun close() = path.close()
}

/** Small things that fly and fade: drops, hearts, petals. Always the same few, used over and over. */
internal class Sparks {
    enum class Kind { DOT, PUFF, HEART, STAR, NOTE }

    class Spark {
        var on = false
        var kind = Kind.DOT
        var x = 0f
        var y = 0f
        var vx = 0f
        var vy = 0f
        var fall = 0f
        var drag = 0f
        var age = 0f
        var life = 1f
        var size = 1f
        var turn = 0f
        var spin = 0f
        var color = Color.White
    }

    private val all = Array(120) { Spark() }
    private var next = 0
    var count = 0
        private set

    fun add(kind: Kind, x: Float, y: Float, vx: Float, vy: Float, life: Float, size: Float, color: Color, fall: Float = 0f, drag: Float = 0f, spin: Float = 0f, late: Float = 0f) {
        val s = all[next]
        next = (next + 1) % all.size
        if (!s.on) count++
        s.on = true
        s.kind = kind
        s.x = x
        s.y = y
        s.vx = vx
        s.vy = vy
        s.life = life
        s.size = size
        s.color = color
        s.fall = fall
        s.drag = drag
        s.spin = spin
        s.turn = (next * 47) % 360f
        s.age = -late
    }

    fun step(dt: Float) {
        if (count == 0) return
        for (s in all) {
            if (!s.on) continue
            s.age += dt
            if (s.age < 0f) continue
            if (s.age >= s.life) {
                s.on = false
                count--
                continue
            }
            if (s.drag > 0f) {
                val keep = exp(-s.drag * dt)
                s.vx *= keep
                s.vy *= keep
            }
            s.vy += s.fall * dt
            s.x += s.vx * dt
            s.y += s.vy * dt
        }
    }

    inline fun each(draw: (Spark) -> Unit) {
        if (count == 0) return
        for (s in all) if (s.on && s.age >= 0f) draw(s)
    }

    fun clear() {
        for (s in all) s.on = false
        count = 0
    }
}
