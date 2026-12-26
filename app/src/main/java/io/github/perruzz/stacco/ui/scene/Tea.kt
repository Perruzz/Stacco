package io.github.perruzz.stacco.ui.scene

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import io.github.perruzz.stacco.ui.theme.darker
import io.github.perruzz.stacco.ui.theme.lighter
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * The tea is too hot, and there is no hurry: held down one breathes in, let go one breathes out over it.
 * A few slow breaths and it is ready. Nothing to win and nothing to lose, on a day like this.
 */
internal class BreathGame : Game() {
    /** How full the lungs are, from 0 to 1. */
    var breath = 0f
        private set
    var held = false
        private set

    /** This breath went deep enough to be one. */
    private var deep = false
    private var idle = 0f

    val done: Boolean get() = score >= BREATHS

    override val ring: Float
        get() = ((score + if (deep && !held) 1f - breath * 0.5f else breath * 0.5f) / BREATHS).coerceIn(0f, 1f)

    override fun press(x: Float, y: Float) {
        held = true
        // Who breathes in again a moment early has breathed out all the same.
        if (deep && breath < 0.3f) count()
    }

    override fun release() {
        held = false
    }

    private fun count() {
        deep = false
        score++
        tell(What.BREATH)
        if (done) over = true
    }

    override fun advance(dt: Float) {
        if (held) {
            idle = 0f
            val before = breath
            breath = (breath + dt / IN).coerceAtMost(1f)
            if (breath >= DEEP) deep = true
            if (breath == 1f) {
                if (before < 1f) tell(What.FULL)
            } else if ((before * 4f).toInt() != (breath * 4f).toInt()) {
                tell(What.TICK)
            }
        } else if (breath > 0f) {
            breath = (breath - dt / OUT).coerceAtLeast(0f)
            if (breath == 0f && deep) count()
        } else {
            idle += dt
            if (idle > PATIENCE) over = true
        }
    }

    companion object {
        const val BREATHS = 4
        const val IN = 4f
        const val OUT = 5.5f
        const val DEEP = 0.8f

        /** Nobody is breathing any more: the cup goes back to waiting. */
        const val PATIENCE = 15f
    }
}

/** Something hot, and nothing else to do. */
internal class TeaToy : Toy() {
    private var table = Color.White
    private var mugInk = Color.White
    private var tea = Color.White
    private var mug = Path()
    private var vapour: Brush = Brush.verticalGradient(listOf(Color.White, Color.White))
    private var warmth = Glow()
    private val steam = List(3) { Path() }

    private class Cube(val x: Float, val turn: Float) {
        var age = 0f
        var in_ = false
    }

    private val cubes = ArrayList<Cube>()
    private var ripple = 1f
    private var beat = 0f
    private var wind = 0f
    private var heat = 1f

    override fun shapes() {
        table = ink.lit(Color(0xFFE3BCA6))
        mugInk = ink.lit(Color(0xFFCB6A80))
        tea = ink.lit(Color(0xFF9A5A2C))
        val white = Color.White
        vapour = Brush.verticalGradient(0f to white.copy(alpha = 0f), 0.45f to white.copy(alpha = if (ink.dark) 0.32f else 0.95f), 1f to white.copy(alpha = 0f), startY = 21f * u, endY = 43.5f * u)
        warmth = glow(ink.c.sick.lighter(0.35f), 44f, if (ink.dark) 0.34f else 0.5f)
        mug = shape {
            moveTo(33f, 47f)
            lineTo(65f, 47f)
            lineTo(65f, 67f)
            quadTo(65f, 78f, 54f, 78f)
            lineTo(44f, 78f)
            quadTo(33f, 78f, 33f, 67f)
            close()
        }
    }

    override fun play(random: Random) = BreathGame()

    override fun begun(game: Game) {
        cubes.clear()
        heat = 1f
    }

    override fun poke(x: Float, y: Float) {
        feels += Feel.TICK
        if (y > 44f && x in 31f..76f) {
            beat = 1f
            hearts(49f, 55f, 3, Color(0xFFEE6C7E))
        } else if (cubes.size < 4) {
            cubes += Cube(x.coerceIn(41f, 57f), Random.around(160f))
        }
    }

    override fun move(dt: Float) {
        beat *= exp(-dt * 2.6f)
        if (ripple < 1f) ripple = (ripple + dt * 1.5f).coerceAtMost(1f)
        for (cube in cubes) {
            cube.age += dt
            if (!cube.in_ && cube.age >= FALL) {
                cube.in_ = true
                ripple = 0f
                beat = 0.8f
                feels += Feel.TICK
                repeat(8) {
                    sparks.add(Sparks.Kind.DOT, cube.x, 45.5f, Random.around(15f), -15f - Random.nextFloat() * 17f, 0.6f, 0.55f + Random.nextFloat() * 0.5f, tea.lighter(0.15f), fall = 88f)
                }
            }
        }
        cubes.removeAll { it.in_ }
        val game = game as? BreathGame
        val blowing = game != null && !game.held && game.breath > 0f && !game.over
        wind += ((if (blowing) 1f else 0f) - wind) * (1f - exp(-dt * 2.4f))
        val warm = if (game == null) 1f else 1f - 0.8f * game.score / BreathGame.BREATHS
        heat += (warm - heat) * (1f - exp(-dt * 1.2f))
        for (n in game?.news.orEmpty()) when (n.what) {
            What.TICK -> feels += Feel.TICK
            What.FULL -> feels += Feel.TAP
            What.BREATH -> {
                feels += if (game?.done == true) Feel.GOOD else Feel.TICK
                hearts(49f, 46f, if (game?.done == true) 9 else 2, Color(0xFFEE6C7E))
            }
            else -> {}
        }
    }

    override fun DrawScope.paint() {
        val game = game as? BreathGame
        val breath = game?.breath?.let { it * it * (3f - 2f * it) } ?: 0f
        // A round window of light behind the mug, which breathes along
        val light = if (ink.dark) 0.07f else 0.45f
        if (stage > 0f) {
            halo(50f, 48f, warmth, stage * (0.25f + 0.75f * breath))
            drawCircle(Color.White, 41f * u, Offset(50f * u, 48f * u), stage * (if (ink.dark) 0.22f else 0.6f), Stroke(0.7f * u))
        }
        disc(50f, 48f, mix(31f, 25f + 16f * breath, stage), Color.White, light * (1f + 0.35f * stage * breath))
        drawRect(table, Offset(-2f * u, 75f * u), Size(104f * u, 28f * u))
        drawRect(table.darker(0.08f), Offset(-2f * u, 75f * u), Size(104f * u, 1.6f * u))
        // Steam: blown away as one breathes out, thinner as the tea cools
        val pen = Stroke(2.3f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        for (i in 0..2) {
            val x = 41f + i * 7.5f
            val path = steam[i]
            path.rewind()
            for (k in 0..14) {
                val t = k / 14f
                val y = 43f - 21f * t
                val dx = 2.7f * sin(t * 5.2f - time * 1.5f + i * 1.4f) * (0.35f + t) + wind * 15f * t * t + 1.4f * wind * sin(time * 9f + k * 0.7f) * t
                if (k == 0) path.moveTo((x + dx) * u, y * u) else path.lineTo((x + dx) * u, y * u)
            }
            drawPath(path, vapour, alpha = heat * (1f - 0.35f * wind), style = pen)
        }
        for (cube in cubes) if (!cube.in_) sugar(cube)
        drawArc(mugInk.darker(0.06f), -80f, 160f, false, Offset(59f * u, 53f * u), Size(15f * u, 15f * u), style = Stroke(3.6f * u, cap = StrokeCap.Round))
        oval(31f, 75.4f, 38f, 4.6f, Color(0xFF062016), 0.12f)
        if (trace > 0f) biscuits()
        drawPath(mug, mugInk)
        oval(33f, 44f, 32f, 6.4f, mugInk.lighter(0.22f))
        oval(35f, 45f, 28f, 4.6f, lerp(tea, tea.lighter(0.16f), 1f - heat))
        if (ripple < 1f) {
            val w = 26f * ripple
            drawOval(Color.White, Offset((49f - w / 2f) * u, (47.3f - w * 0.08f) * u), Size(w * u, w * 0.16f * u), 0.55f * (1f - ripple), Stroke(0.6f * u))
        }
        // A heart that beats, slowly; with someone breathing, along with them
        val pulse = (1f + 0.06f * sin(time * 2.6f)) * (1f - stage) + stage * (0.94f + 0.14f * breath) + 0.16f * beat * sin(beat * 12f)
        // The heart is made at its largest, and made smaller here.
        heart(49f, 63f, pulse, ink.paper)
    }

    private fun DrawScope.sugar(cube: Cube) {
        val t = cube.age / FALL
        val y = mix(-6f, 45f, t * t)
        at(cube.x, y, cube.turn * (1f - t) + 12f) {
            box(-2.2f, -2.2f, 4.4f, 4.4f, 0.8f, ink.bright(Color(0xFFFFFFFF)))
            box(-2.2f, 0.9f, 4.4f, 1.3f, 0.6f, ink.bright(Color(0xFFDDE5EA)))
        }
    }

    /** Someone has left two biscuits beside the cup. */
    private fun DrawScope.biscuits() {
        val dough = ink.lit(Color(0xFFD99A52))
        val chips = ink.lit(Color(0xFF6B4023))
        for (i in 0..1) {
            val x = 78f - 7f * i
            val y = 81.5f - 2.4f * i
            oval(x - 6f, y - 1.6f, 12f, 5.6f, dough.darker(0.18f), trace)
            oval(x - 6f, y - 2.6f, 12f, 5.4f, dough, trace)
            for (k in 0 until 5) {
                val a = TURN * k / 5f + i
                oval(x + 3.4f * cos(a) - 0.7f, y + 1.35f * sin(a) - 0.45f, 1.4f, 0.8f, chips, trace)
            }
        }
    }

    private companion object {
        /** How long a lump of sugar takes to fall. */
        const val FALL = 0.55f
    }
}
