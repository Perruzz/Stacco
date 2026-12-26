package io.github.perruzz.stacco.ui.scene

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import io.github.perruzz.stacco.ui.components.drawLeaf
import io.github.perruzz.stacco.ui.theme.darker
import io.github.perruzz.stacco.ui.theme.lighter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * A day off, a meadow and a butterfly: it goes where the finger takes it, and the buds it reaches in time
 * come into bloom, and stay.
 */
internal class ButterflyGame(private val random: Random = Random.Default) : Game() {

    /** A place where a flower may grow: its head, and how long its stem is (0 on a branch). */
    class Spot(val x: Float, val y: Float, val stem: Float)

    class Bud(val spot: Int, val gold: Boolean, val stay: Float) {
        var age = 0f

        /** When the butterfly got here, by its own age. */
        var met = -1f
        val gone: Boolean get() = met >= 0f && age > met + OUT || met < 0f && age > stay + OUT
        val open: Float get() = smooth(0f, IN, age) * (1f - smooth(stay, stay + OUT, age))
    }

    val buds = ArrayList<Bud>()

    /** The spots in bloom, in the order they came. */
    val blooms = ArrayList<Int>()
    var x = 50f
        private set
    var y = 34f
        private set
    var vx = 0f
        private set
    var vy = 0f
        private set
    private var toX = x
    private var toY = y
    private var next = 0.3f
    private var lately = -1

    override val ring: Float get() = 1f - (clock / SECONDS).coerceIn(0f, 1f)

    /** The finger goes anywhere, not over the butterfly: it would hide it. */
    override fun drag(dx: Float, dy: Float) {
        toX += dx * PACE
        toY += dy * PACE
        val away = hypot(toX - 50f, toY - 50f)
        if (away > EDGE) {
            toX = 50f + (toX - 50f) * EDGE / away
            toY = 50f + (toY - 50f) * EDGE / away
        }
    }

    override fun advance(dt: Float) {
        vx += ((toX - x) * PULL * PULL - 2f * PULL * vx) * dt
        vy += ((toY - y) * PULL * PULL - 2f * PULL * vy) * dt
        x += vx * dt
        y += vy * dt
        for (bud in buds) {
            bud.age += dt
            val spot = SPOTS[bud.spot]
            if (bud.met >= 0f || bud.open < 0.35f || hypot(spot.x - x, spot.y - y) > NEAR) continue
            bud.met = bud.age
            score += if (bud.gold) 2 else 1
            if (bud.spot !in blooms) blooms += bud.spot
            tell(if (bud.gold) What.TREAT else What.POINT, spot.x, spot.y, bud.spot)
        }
        buds.removeAll { it.gone }
        val t = clock / SECONDS
        next -= dt
        if (next <= 0f && buds.size < (if (t < 0.2f) 1 else if (t < 0.6f) 2 else 3) && clock < SECONDS - 1f) {
            sprout(t)
            next = mix(0.95f, 0.6f, t)
        }
        if (clock >= SECONDS) over = true
    }

    private fun sprout(t: Float) {
        val free = SPOTS.indices.filter { spot -> spot != lately && buds.none { it.spot == spot } && hypot(SPOTS[spot].x - x, SPOTS[spot].y - y) > 16f }
        val fresh = free.filter { it !in blooms }
        // With the whole meadow in bloom, the flowers that open again are worth more.
        val spot = fresh.ifEmpty { free }.random(random)
        lately = spot
        buds += Bud(spot, gold = spot in blooms || random.nextFloat() < 0.08f, stay = mix(3f, 1.9f, t))
    }

    companion object {
        const val SECONDS = 30f
        const val IN = 0.3f
        const val OUT = 0.35f
        const val NEAR = 7.5f
        private const val PACE = 1.35f
        private const val EDGE = 42f
        private const val PULL = 13f

        /** On two branches from above, among the leaves of the sapling and over the meadow. */
        val SPOTS: List<Spot> = buildList {
            for ((x, y) in listOf(17f to 30f, 25f to 21.5f, 34f to 17f, 83f to 30f, 75f to 21.5f, 66f to 17f)) add(Spot(x, y, 0f))
            for ((x, y) in listOf(35f to 60f, 66f to 53f, 37f to 45f)) add(Spot(x, y, 0f))
            for (x in listOf(15f, 25f, 74f, 85f)) add(Spot(x, hillAt(x, 74f, 66f, 72f) - 5f, 6f))
            for (x in listOf(20f, 31f, 42f, 58f, 69f, 80f)) add(Spot(x, hillAt(x, 88f, 75f, 87f) - 4.5f, 6f))
            for (x in listOf(36f, 50f, 64f)) add(Spot(x, hillAt(x, 95f, 88f, 92f) - 4f, 6f))
        }
    }
}

/** How high the hill of [Toy.hill] is at [x]. */
internal fun hillAt(x: Float, left: Float, top: Float, right: Float): Float {
    val rising = x <= 52f
    val xs = if (rising) floatArrayOf(-2f, 28f, 30f, 52f) else floatArrayOf(52f, 74f, 76f, 102f)
    val ys = if (rising) floatArrayOf(left, left, top, top) else floatArrayOf(top, top, right, right)
    fun at(p: FloatArray, t: Float): Float {
        val r = 1f - t
        return r * r * r * p[0] + 3f * r * r * t * p[1] + 3f * r * t * t * p[2] + t * t * t * p[3]
    }
    var from = 0f
    var to = 1f
    repeat(18) {
        val mid = (from + to) / 2f
        if (at(xs, mid) < x) from = mid else to = mid
    }
    return at(ys, from)
}

/** A sapling with the leaves of the mark, on its own hill, while nobody is counting. */
internal class SproutToy : Toy() {
    private var light = Glow()
    private var spotlight = Glow()
    private var lantern = Glow()
    private var far = Path()
    private var middle = Path()
    private var near = Path()
    private var stem = Color.White
    private var leaf = Color.White
    private var young = Color.White
    private var branch = Path()
    private var petals = emptyList<Path>()
    private var tulip = Path()
    private var upper = Path()
    private var lower = Path()
    private val stalk = Path()

    /** The gust that a touch raises, and the butterfly of the days nobody plays with it. */
    private var gust = 0f
    private var gustPhase = 0f
    private var flight = -1f
    private var nextFlight = 7f
    private var flap = 0f
    private var bank = 0f
    private var gone = 0f

    /** The spots in bloom since the last game, a bit each, and those from before this one. */
    private var meadow = 0
    private var before = 0
    override var keepsake: Int
        get() = meadow
        set(value) {
            meadow = value
        }

    override fun shapes() {
        light = glow(sunColor(), 17f * 2.6f)
        spotlight = glow(ink.c.gold, 9f, 0.75f)
        lantern = glow(Color(0xFFE9FF9A), 13f, 0.85f)
        far = hill(74f, 66f, 72f)
        middle = hill(88f, 75f, 87f)
        near = hill(95f, 88f, 92f)
        stem = ink.lit(Color(0xFF2E8B62))
        leaf = ink.lit(Color(0xFF2FA173))
        young = ink.lit(Color(0xFF6CCB97))
        branch = shape {
            moveTo(-4f, 38f)
            cubicTo(8f, 27f, 20f, 20f, 38f, 15.5f)
        }
        petals = listOf(5, 6, 8).map { count ->
            shape {
                for (i in 0 until count) {
                    val a = TURN * i / count
                    val r = 2.2f
                    val s = if (count == 8) 1.3f else 1.7f
                    oval(r * cos(a) - s, r * sin(a) - s, s * 2f, s * 2f)
                }
            }
        }
        tulip = shape {
            moveTo(0f, 2.8f)
            cubicTo(-4f, 2.3f, -3.8f, -2f, -3f, -4f)
            lineTo(-1.4f, -2.1f)
            lineTo(0f, -4.5f)
            lineTo(1.4f, -2.1f)
            lineTo(3f, -4f)
            cubicTo(3.8f, -2f, 4f, 2.3f, 0f, 2.8f)
            close()
        }
        upper = shape {
            moveTo(0.2f, -0.3f)
            cubicTo(1.2f, -4.6f, 5.4f, -6.4f, 6.6f, -4f)
            cubicTo(7.4f, -2f, 4.2f, 0.5f, 0.2f, 0.4f)
            close()
        }
        lower = shape {
            moveTo(0.2f, 0.2f)
            cubicTo(3f, 0.3f, 5.3f, 1.8f, 4.5f, 3.8f)
            cubicTo(3.6f, 5.5f, 1f, 3.4f, 0.2f, 1.2f)
            close()
        }
    }

    override fun play(random: Random) = ButterflyGame(random)

    override fun begun(game: Game) {
        flight = -1f
        gone = 0f
        before = if (trace > 0f) meadow else 0
        meadow = 0
    }

    override fun ended() {
        nextFlight = 5f
        // What has bloomed stays where it is.
        if (meadow != 0) trace = 1f
    }

    override fun poke(x: Float, y: Float) {
        feels += Feel.TICK
        gust = 1f
        // Seeds let go by the wind
        repeat(9) {
            sparks.add(Sparks.Kind.PUFF, x + Random.around(3f), y + Random.around(3f), 9f + Random.nextFloat() * 20f, -9f - Random.nextFloat() * 14f, 1.4f + Random.nextFloat() * 0.8f, 0.7f, Color.White, fall = 5f, drag = 0.7f)
        }
        if (flight < 0f) flight = 0f
    }

    override fun move(dt: Float) {
        gust *= exp(-dt * 1.1f)
        gustPhase += dt * (0.8f + 7f * gust)
        if (flight >= 0f) {
            flight += dt / FLIGHT
            if (flight >= 1f) flight = -1f
        } else if (game == null) {
            nextFlight -= dt
            if (nextFlight <= 0f) {
                flight = 0f
                nextFlight = 11f + 6f * abs(sin(time))
            }
        }
        val game = game as? ButterflyGame
        val busy = if (game != null) (hypot(game.vx, game.vy) / 60f).coerceAtMost(1f) else if (flight >= 0f) 0.4f else 0f
        flap += dt * mix(if (flight >= 0f || game != null) 19f else 2.2f, 34f, busy)
        if (game == null) return
        bank += ((game.vx * 0.55f).coerceIn(-34f, 34f) - bank) * (1f - exp(-dt * 11f))
        if (game.over) gone += dt
        meadow = game.blooms.fold(0) { all, spot -> all or (1 shl spot) }
        for (n in game.news) when (n.what) {
            What.POINT -> {
                burst(n.x, n.y, 9, listOf(tone(n.count), Color.White, ink.c.sun), speed = 26f, size = 0.8f, fall = 8f)
                feels += Feel.TAP
            }
            What.TREAT -> {
                burst(n.x, n.y, 13, listOf(ink.c.gold, Color.White, ink.c.sun), speed = 38f, size = 1.1f, fall = 18f, kind = Sparks.Kind.STAR)
                feels += Feel.GOOD
            }
            else -> {}
        }
        // Pollen behind it
        if (!game.over && hypot(game.vx, game.vy) > 26f && Random.nextFloat() < dt * 34f) {
            sparks.add(Sparks.Kind.DOT, game.x + Random.around(1.5f), game.y + 1.5f, Random.around(3f), 4f, 0.7f, 0.55f, if (ink.night) Color(0xFFE9FF9A) else ink.c.gold, fall = 10f)
        }
    }

    private fun tone(spot: Int): Color = TONES[(spot * 5 + 2) % TONES.size]

    override fun DrawScope.paint() {
        sun(50f, 42f, 17f, light)
        drawPath(far, ink.meadowFar)
        if (stage > 0f) branches()
        meadow(9, 13)
        val wind = sin(time * 0.8f) + 1.7f * gust * sin(gustPhase * 1.6f)
        fun x(t: Float) = 50f + (1.2f * sin(t * 3f) + 3.4f * wind * t * t)
        fun y(t: Float) = 78f - 41f * t
        stalk.rewind()
        stalk.moveTo(x(0f) * u, y(0f) * u)
        for (k in 1..12) stalk.lineTo(x(k / 12f) * u, y(k / 12f) * u)
        drawPath(stalk, stem, style = pen(2.1f))
        for (i in LEAVES.indices) {
            val (t, side, long) = LEAVES[i]
            val turn = side * (58f - 8f * t) + 5f * sin(time * 0.8f + t * 4f) + 9f * gust * sin(gustPhase * 2.3f + i)
            drawLeaf(Offset(x(t) * u, y(t) * u), long * u, turn, if (side < 0) leaf else young, width = 1.12f)
        }
        drawLeaf(Offset(x(1f) * u, (y(1f) + 1f) * u), 15f * u, 7f * wind, leaf, width = 1.12f)
        meadow(0, 9)
        // Seeds in the air
        for (i in 0 until 5) {
            val t = (time / 11f + i * 0.21f) % 1f
            disc(-4f + 108f * t, 30f + 9f * i + 4f * sin(t * 9f + i), 0.8f, Color.White, (if (ink.dark) 0.5f else 0.95f) * sin(PI.toFloat() * t))
        }
        drawPath(middle, ink.meadow)
        meadow(13, 19)
        drawPath(near, ink.meadowNear)
        meadow(19, ButterflyGame.SPOTS.size)
        // On the tip of the highest leaf, when it is not about.
        val perch = 7f * wind * PI.toFloat() / 180f
        flier(x(1f) + 15f * sin(perch), y(1f) + 1f - 15f * cos(perch))
    }

    /** Two flowering branches that come in from above for the game. */
    private fun DrawScope.branches() {
        val bark = ink.wood
        val away = (1f - stage) * 26f
        for (side in 0..1) at(if (side == 0) -away else 100f + away, -away, 0f, if (side == 0) 1f else -1f, 1f) {
            drawPath(branch, bark, style = pen(1.7f))
            for (i in 0 until 7) {
                val t = 0.12f + i * 0.14f
                val r = 1f - t
                val bx = r * r * r * -4f + 3f * r * r * t * 8f + 3f * r * t * t * 20f + t * t * t * 38f
                val by = r * r * r * 38f + 3f * r * r * t * 27f + 3f * r * t * t * 20f + t * t * t * 15.5f
                drawLeaf(Offset(bx * u, by * u), 6.4f * u, (if (i % 2 == 0) 28f else 152f) + 5f * sin(time * 1.2f + i), if (i % 2 == 0) leaf else young, width = 1.05f)
            }
        }
    }

    /** The flowers of the spots from [from] to [to]: those in bloom and those about to be. */
    private fun DrawScope.meadow(from: Int, to: Int) {
        val game = game as? ButterflyGame
        if (game != null) {
            planted(before, from, to, trace * (1f - stage))
            planted(meadow, from, to, 1f)
            for (bud in game.buds) if (bud.spot in from until to) {
                val met = bud.met >= 0f
                if (met) {
                    // It opens with a little jump.
                    val t = ((bud.age - bud.met) / ButterflyGame.OUT).coerceIn(0f, 1f)
                    halo(ButterflyGame.SPOTS[bud.spot].x, ButterflyGame.SPOTS[bud.spot].y, spotlight, 1f - t, r = 9f + 6f * t)
                } else {
                    flower(bud.spot, bud.open, bloom = 0f, gold = bud.gold, alpha = 1f)
                }
            }
        } else {
            planted(meadow, from, to, trace)
        }
    }

    private fun DrawScope.planted(spots: Int, from: Int, to: Int, alpha: Float) {
        if (spots == 0 || alpha <= 0f) return
        for (spot in from until to) if (spots and (1 shl spot) != 0) flower(spot, 1f, bloom = 1f, gold = false, alpha = alpha)
    }

    private fun DrawScope.flower(index: Int, open: Float, bloom: Float, gold: Boolean, alpha: Float) {
        // Those on the branches come and go with them.
        val away = if (index < BRANCHED) (1f - stage) * 26f else 0f
        if (open <= 0.01f || away > 25f) return
        val spot = ButterflyGame.SPOTS[index]
        val sway = 0.5f * sin(time * 1.4f + index) + gust * sin(gustPhase * 2f + index)
        val rise = (1f - open) * (spot.stem + 3f)
        val color = if (gold) ink.c.gold else ink.bright(tone(index))
        if (spot.stem > 0f) line(spot.x, spot.y + spot.stem + 1f, spot.x + sway, spot.y + rise, 0.8f, stem, alpha)
        val x = spot.x + sway - if (index < BRANCHED / 2) away else -away
        val y = spot.y - away + if (spot.stem > 0f) rise else 0f
        if (bloom > 0f) {
            if (index % 4 == 3 && spot.stem > 0f) {
                at(x, y, sway * 4f) { drawPath(tulip, color, alpha) }
            } else {
                at(x, y, index * 40f + sway * 6f) { drawPath(petals[index % petals.size], color, alpha) }
                disc(x, y, 1.55f, if (color == ink.c.sun) ink.bright(Color(0xFF9A5B1E)) else ink.bright(Color(0xFFFFD45C)), alpha)
            }
        } else {
            // A bud that glows, and calls
            val pulse = 0.72f + 0.28f * sin(time * 8f + index)
            halo(x, y, spotlight, alpha * open * pulse)
            disc(x, y, (if (gold) 3.3f else 2.9f) * open, color, alpha)
            disc(x - 0.7f, y - 0.8f, 1.1f * open, color.lighter(0.5f), alpha)
        }
    }

    /** The butterfly, or the firefly at night: held by a finger, on a flight of its own, or at rest on its leaf. */
    private fun DrawScope.flier(perchX: Float, perchY: Float) {
        val game = game as? ButterflyGame
        var x = perchX
        var y = perchY
        var turn = 0f
        var beat = 0.5f + 0.5f * sin(flap)
        if (game != null) {
            val s = smooth(0f, 0.75f, stage)
            x = mix(perchX, game.x, s)
            y = mix(perchY, game.y, s) + 0.7f * sin(time * 5f) - 34f * gone * gone
            turn = bank
        } else if (flight >= 0f) {
            // Around the plant and back to its leaf.
            val a = TURN * smooth(0f, 1f, flight)
            val out = sin(PI.toFloat() * flight)
            x += 29f * sin(a)
            y += 19f * (1f - cos(a)) + 2.4f * out * sin(a * 5f)
            turn = 26f * cos(a) * out
        } else {
            beat = 0.25f + 0.55f * (0.5f + 0.5f * sin(flap))
        }
        if (ink.night) {
            halo(x, y + 1.4f, lantern, 0.7f + 0.3f * sin(time * 4f))
            at(x, y, turn) {
                for (side in listOf(-1f, 1f)) at(0f, 0f, side * (24f + 30f * beat)) { oval(-1f, -5.4f, 2f, 5.4f, Color.White, 0.42f) }
                oval(-1.1f, -2.2f, 2.2f, 3.6f, Color(0xFF3B3340))
                oval(-1.1f, 0.4f, 2.2f, 2.9f, Color(0xFFEFFF8F))
            }
            return
        }
        val wing = ink.bright(Color(0xFFF39A3C))
        val wide = 0.18f + 0.82f * beat
        at(x, y, turn) {
            for (side in listOf(-1f, 1f)) at(0f, 0f, 0f, side * wide, 1f) {
                drawPath(lower, lerp(wing, Color(0xFFF7C04A), 0.5f))
                drawPath(upper, wing)
                drawPath(upper, wing.darker(0.45f), style = pen(0.45f))
                disc(5f, -3.7f, 0.7f, Color.White, 0.9f)
                disc(3.2f, 2.6f, 0.75f, wing.darker(0.35f))
            }
            box(-0.5f, -2.4f, 1f, 5.2f, 0.5f, Color(0xFF3B2A26))
            line(-0.2f, -2.2f, -1.6f, -4.4f, 0.3f, Color(0xFF3B2A26))
            line(0.2f, -2.2f, 1.6f, -4.4f, 0.3f, Color(0xFF3B2A26))
        }
    }

    private companion object {
        /** The spots on the two branches, the first ones. */
        const val BRANCHED = 6

        /** How long the butterfly is away on its own. */
        const val FLIGHT = 4.2f
        val LEAVES = listOf(Triple(0.34f, -1f, 15f), Triple(0.50f, 1f, 17f), Triple(0.70f, -1f, 14f), Triple(0.84f, 1f, 11.5f))
        val TONES = listOf(Color(0xFFFF8FA3), Color(0xFFFFFFFF), Color(0xFFB79BFF), Color(0xFFFF7A59), Color(0xFFFFC443), Color(0xFF7CC8FF), Color(0xFFF26D9C))
    }
}
