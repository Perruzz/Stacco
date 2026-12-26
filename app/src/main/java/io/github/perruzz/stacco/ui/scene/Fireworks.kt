package io.github.perruzz.stacco.ui.scene

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import io.github.perruzz.stacco.ui.theme.darker
import io.github.perruzz.stacco.ui.theme.lighter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * One rocket for the whole sky: where it bursts it sets off the lanterns it reaches, those set off others,
 * and so on. The art is all in choosing where and when.
 */
internal class ChainGame(private val random: Random = Random.Default) : Game() {

    /** A paper lantern adrift; once reached it is a burst, [lit] seconds old. */
    class Lantern(var x: Float, var y: Float, var vx: Float, var vy: Float, val look: Int, val counts: Boolean) {
        var lit = -1f
        var link = 0
    }

    enum class Stage { ENTER, AIM, CHAIN, REST }

    var stage = Stage.ENTER
        private set

    /** How long it has been going on. */
    var since = 0f
        private set
    var round = 0
        private set
    var caught = 0
        private set
    val goal: Int get() = ROUNDS[round].second
    val lanterns = ArrayList<Lantern>()

    /** Beyond the goal, how much of what was left. */
    val lap: Float get() = if (caught <= goal) 0f else (caught - goal).toFloat() / (ROUNDS[round].first - goal)
    override val ring: Float get() = (caught.toFloat() / goal).coerceAtMost(1f)
    var won = false
        private set

    /** The first sky may be tried twice: one learns how it goes. */
    private var again = false

    init {
        launch()
    }

    private fun launch() {
        caught = 0
        lanterns.clear()
        repeat(ROUNDS[round].first) { i ->
            val a = random.nextFloat() * TURN
            val r = REACH * kotlin.math.sqrt(random.nextFloat())
            val way = random.nextFloat() * TURN
            val pace = 9f + random.nextFloat() * 6f
            lanterns += Lantern(50f + r * cos(a), (46f + r * sin(a)).coerceAtMost(LOW - 2f), pace * cos(way), pace * sin(way), i, counts = true)
        }
        go(Stage.ENTER)
    }

    private fun go(to: Stage) {
        stage = to
        since = 0f
    }

    override fun press(x: Float, y: Float) {
        if (stage != Stage.AIM) return
        lanterns += Lantern(x, y.coerceAtMost(LOW), 0f, 0f, 0, counts = false).also { it.lit = 0f }
        tell(What.BLAST, x, y, 0)
        go(Stage.CHAIN)
    }

    override fun advance(dt: Float) {
        since += dt
        for (one in lanterns) {
            if (one.lit >= 0f) {
                one.lit += dt
                continue
            }
            one.x += one.vx * dt
            one.y += one.vy * dt
            // The sky has an edge, and the hills are at the bottom of it.
            val dx = one.x - 50f
            val dy = one.y - 50f
            val away = hypot(dx, dy)
            if (away > REACH) {
                val nx = dx / away
                val ny = dy / away
                val out = one.vx * nx + one.vy * ny
                if (out > 0f) {
                    one.vx -= 2f * out * nx
                    one.vy -= 2f * out * ny
                }
            }
            if (one.y > LOW && one.vy > 0f) one.vy = -one.vy
        }
        when (stage) {
            Stage.ENTER -> if (since > 0.9f) go(Stage.AIM)
            Stage.AIM -> if (since > PATIENCE) over = true
            Stage.CHAIN -> chain()
            Stage.REST -> if (since > 1.3f) {
                if (caught >= goal) round++
                launch()
            }
        }
        lanterns.removeAll { it.lit > LAST }
    }

    private fun chain() {
        var burning = false
        for (i in lanterns.indices) {
            val one = lanterns[i]
            if (one.lit < 0f) continue
            burning = true
            val r = radius(one.lit) + 1.6f
            for (other in lanterns) {
                if (other.lit >= 0f || hypot(other.x - one.x, other.y - one.y) > r) continue
                other.lit = 0f
                other.link = one.link + 1
                caught++
                score++
                tell(What.BLAST, other.x, other.y, other.link)
                if (caught == goal) tell(What.ROUND, other.x, other.y)
            }
        }
        if (burning) return
        when {
            caught < goal && round == 0 && !again -> {
                again = true
                go(Stage.REST)
            }
            caught < goal -> over = true
            round == ROUNDS.lastIndex -> {
                won = true
                over = true
                tell(What.FINALE)
            }
            else -> go(Stage.REST)
        }
    }

    companion object {
        /** How many lanterns, and how many must go off to go on. */
        val ROUNDS = listOf(9 to 2, 12 to 4, 15 to 7, 18 to 11, 22 to 16)
        const val REACH = 42f
        const val LOW = 74f
        private const val BURST = 12f
        private const val GROWN = 0.4f
        private const val FULL = 1.5f
        const val LAST = 1.85f
        private const val PATIENCE = 25f

        /** How far a burst reaches, [age] seconds after it went off. */
        fun radius(age: Float): Float = when {
            age < GROWN -> BURST * (1f - (1f - age / GROWN) * (1f - age / GROWN))
            age < FULL -> BURST
            else -> BURST * (1f - (age - FULL) / (LAST - FULL)).coerceAtLeast(0f)
        }
    }
}

/** Flags across the sky and fireworks over the hills. */
internal class FireworksToy : Toy() {
    private var colors = emptyList<Color>()
    private var far = Path()
    private var near = Path()
    private var line = Path()
    private var flag = Path()
    private var night: Brush = Brush.verticalGradient(listOf(Color.White, Color.White))
    private var warm = Glow()
    private var blaze = Glow()
    private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = android.graphics.Paint.Cap.ROUND
        style = android.graphics.Paint.Style.STROKE
    }
    private val even = FloatArray(RAYS / 2 * 4)
    private val odd = FloatArray(RAYS / 2 * 4)
    private val tips = FloatArray(RAYS * 2)

    private class Shot(val x: Float, val y: Float, val reach: Float, val look: Int, val turn: Float) {
        var age = 0f
    }

    private val shots = ArrayList<Shot>()
    private var fired = 0
    private var finale = 0f

    override fun shapes() {
        colors = listOf(ink.c.gold, ink.lit(ink.c.holiday).lighter(0.1f), ink.lit(ink.c.sick), ink.lit(ink.c.positive))
        far = hill(80f, 73f, 79f)
        near = hill(90f, 83f, 88f)
        night = Brush.verticalGradient(listOf(Color(0xFF0C1433), Color(0xFF26224F), Color(0xFF553457)), startY = 0f, endY = 84f * u)
        warm = glow(Color(0xFFFFB457), 7.5f, 0.6f)
        blaze = glow(Color.White, 12f, 0.5f)
        line = shape {
            moveTo(-2f, sag(0f))
            var x = 0f
            while (x <= 102f) {
                lineTo(x, sag(x.coerceAtMost(100f)))
                x += 4f
            }
        }
        flag = shape {
            moveTo(-3.4f, 0f)
            lineTo(3.4f, 0f)
            lineTo(0f, 7.4f)
            close()
        }
    }

    private fun sag(x: Float) = 15f + 9f * sin(PI.toFloat() * x / 100f)

    override fun play(random: Random) = ChainGame(random)

    override fun begun(game: Game) {
        finale = 0f
    }

    override fun poke(x: Float, y: Float) {
        shoot(x, y.coerceAtMost(76f), 15f + 4f * (fired % 2))
        feels += Feel.TAP
    }

    private fun shoot(x: Float, y: Float, reach: Float) {
        if (shots.size > 9) shots.removeAt(0)
        shots += Shot(x, y, reach, fired, fired * 0.7f)
        fired++
        burst(x, y, 9, listOf(colors[fired % colors.size], Color.White), speed = reach * 3.1f, size = 0.75f, fall = 26f)
    }

    override fun move(dt: Float) {
        for (shot in shots) shot.age += dt
        shots.removeAll { it.age > SHOW }
        val game = game as? ChainGame ?: return
        for (n in game.news) when (n.what) {
            What.BLAST -> {
                burst(n.x, n.y, 7, listOf(lantern(n.count), Color.White), speed = 32f, size = 0.7f, fall = 22f)
                feels += if (n.count == 0) Feel.TAP else Feel.TICK
            }
            What.ROUND -> feels += Feel.GOOD
            What.FINALE -> finale = 2.6f
            else -> {}
        }
        if (finale > 0f) {
            val before = (finale * 6f).toInt()
            finale -= dt
            if ((finale * 6f).toInt() != before) {
                shoot(20f + Random.nextFloat() * 60f, 18f + Random.nextFloat() * 42f, 15f + Random.nextFloat() * 7f)
                feels += Feel.TICK
            }
        }
    }

    private fun lantern(look: Int): Color = LANTERNS[look % LANTERNS.size]

    override fun DrawScope.paint() {
        if (stage > 0f) {
            // Night falls for who plays, whatever the hour.
            drawRect(night, size = Size(100f * u, 100f * u), alpha = stage)
            stars(stage)
        }
        if (stage < 1f) for (i in SHOWS.indices) {
            val show = SHOWS[i]
            rays(show[0], show[1], show[2], (time / 3.4f + i * 0.36f) % 1f, i.toFloat(), i, 1f - stage)
        }
        for (shot in shots) rays(shot.x, shot.y, shot.reach, shot.age / SHOW, shot.turn, shot.look, 1f)
        val game = game as? ChainGame
        if (game != null) lanterns(game) else if (trace > 0f) adrift()
        // Flags on a string
        val dim = 1f - 0.45f * stage
        drawPath(line, ink.lit(Color(0xFF7E8B86)), 0.7f * dim, Stroke(0.7f * u))
        for (i in 0 until 9) {
            val x = 6f + i * 11f
            val wind = 1.3f * sin(time * 1.6f + i * 0.8f)
            // Held by its upper edge, the point goes where the wind blows.
            at(x, sag(x)) {
                drawContext.canvas.skew(wind / 7.4f, 0f)
                drawPath(flag, colors[i % colors.size], dim)
            }
        }
        drawPath(far, lerp(ink.meadow, Color(0xFF1B3B40), 0.86f * stage))
        drawPath(near, lerp(ink.meadowNear, Color(0xFF10272E), 0.9f * stage))
    }

    /** A burst [t] of the way through its life. */
    private fun DrawScope.rays(x: Float, y: Float, reach: Float, t: Float, turn: Float, look: Int, strength: Float, colors: List<Color> = this@FireworksToy.colors) {
        if (t !in 0f..1f) return
        val left = 1f - t
        val grown = 1f - left * left * left
        val fade = left * (if (t < 0.08f) t / 0.08f else 1f) * strength
        val drop = 5f * t * t
        for (k in 0 until RAYS) {
            val a = TURN * k / RAYS + turn
            val r2 = reach * grown * (if (k % 2 == 0) 1f else 0.72f)
            val r1 = r2 * (0.45f + 0.4f * t)
            val c = cos(a)
            val s = sin(a)
            val to = if (k % 2 == 0) even else odd
            val at = k / 2 * 4
            to[at] = (x + r1 * c) * u
            to[at + 1] = (y + r1 * s + drop) * u
            to[at + 2] = (x + r2 * c) * u
            to[at + 3] = (y + r2 * s + drop) * u
            tips[k * 2] = to[at + 2]
            tips[k * 2 + 1] = to[at + 3]
        }
        // All the rays of a colour at once.
        val canvas = drawContext.canvas.nativeCanvas
        paint.strokeWidth = 1.5f * u
        paint.color = colors[look % colors.size].copy(alpha = fade).toArgb()
        canvas.drawLines(even, paint)
        paint.color = colors[(look + 1) % colors.size].copy(alpha = fade).toArgb()
        canvas.drawLines(odd, paint)
        paint.strokeWidth = 1.8f * u
        canvas.drawPoints(tips, paint)
    }

    private fun DrawScope.lanterns(game: ChainGame) {
        val enter = if (game.stage == ChainGame.Stage.ENTER) smooth(0f, 0.9f, game.since) else 1f
        for (one in game.lanterns) {
            val color = lantern(one.look)
            if (one.lit >= 0f) {
                val r = ChainGame.radius(one.lit)
                val fade = (1f - one.lit / ChainGame.LAST).coerceIn(0f, 1f)
                // Within its light it sets off the others.
                disc(one.x, one.y, r, color, 0.13f + 0.17f * fade)
                drawCircle(color, r * u, Offset(one.x * u, one.y * u), 0.25f + 0.6f * fade, Stroke(0.6f * u))
                halo(one.x, one.y, blaze, (1f - one.lit * 3.2f).coerceAtLeast(0f))
                rays(one.x, one.y, 15f, one.lit / ChainGame.LAST, one.look * 0.9f, one.look, 1f, LANTERNS)
            } else {
                paper(one.x, one.y + (1f - enter) * 46f, color, enter * stage)
            }
        }
    }

    private fun DrawScope.paper(x: Float, y: Float, color: Color, alpha: Float) {
        val sway = 6f * sin(time * 1.5f + x * 0.2f)
        halo(x, y, warm, alpha * (0.75f + 0.25f * sin(time * 5f + x)))
        at(x, y, sway) {
            box(-1.75f, -2.3f, 3.5f, 4.2f, 1.2f, color, alpha)
            box(-1.1f, -1.5f, 2.2f, 3f, 0.9f, color.lighter(0.45f), alpha)
            box(-1.1f, 1.7f, 2.2f, 0.7f, 0.3f, color.darker(0.3f), alpha)
        }
    }

    /** The lanterns of who has played today go on drifting over the hills. */
    private fun DrawScope.adrift() {
        for (i in 0 until 5) {
            val t = (time / 46f + i * 0.2f) % 1f
            paper(-6f + 112f * t, 58f - 17f * sin(t * 3f + i) + 3f * sin(time * 0.6f + i), lantern(i), trace * (1f - stage))
        }
    }

    private companion object {
        const val RAYS = 14
        const val SHOW = 1.5f
        val SHOWS = listOf(floatArrayOf(33f, 47f, 17f), floatArrayOf(67f, 40f, 20f), floatArrayOf(50f, 60f, 13f))
        val LANTERNS = listOf(Color(0xFFFFC04D), Color(0xFFFF8E6B), Color(0xFFF67FA8), Color(0xFFB79BFF), Color(0xFF7CC8FF), Color(0xFF7FE0B4))
    }
}
