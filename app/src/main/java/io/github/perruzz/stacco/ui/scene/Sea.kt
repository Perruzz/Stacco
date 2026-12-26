package io.github.perruzz.stacco.ui.scene

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import io.github.perruzz.stacco.ui.theme.lighter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * The dolphin: held down it dives, let go the water throws it out, the deeper the higher. The pearls and
 * the stars on its way are where a dolphin that dives and leaps in time would pass: they are left along
 * the path of one that has done it, so that there is always a way to take them all.
 */
internal class DolphinGame(random: Random = Random.Default) : Game() {

    /** Something to take, [at] the second it comes by. */
    class Prize(val at: Float, val y: Float, val kind: Kind, val leap: Int) {
        var taken = false
    }

    enum class Kind { PEARL, STAR, GOLD }

    /** What floats, dives and flies. */
    private class Body {
        var y = AFLOAT
        var v = 0f

        fun move(dt: Float, held: Boolean) {
            val wet = ((y - SURFACE) / 5f).coerceIn(0f, 1f)
            var pull = GRAVITY - BUOYANCY * wet - DRAG * wet * v
            if (held) pull += if (wet > 0f) THRUST * max(wet, 0.35f) else PLUNGE
            if (y > FLOOR) pull -= (y - FLOOR) * 160f + v * 6f
            v += pull * dt
            y += v * dt
        }
    }

    private val body = Body()
    private var held = false
    val y: Float get() = body.y
    val v: Float get() = body.v
    val wet: Boolean get() = body.y > SURFACE

    /** When the finger should go down and up to take them all: for who tries the game. */
    val rhythm: List<Pair<Float, Float>>
    val prizes: List<Prize>
    private val whole: IntArray
    private var first = 0

    override val ring: Float get() = 1f - (clock / SECONDS).coerceIn(0f, 1f)

    init {
        val presses = mutableListOf<Pair<Float, Float>>()
        val found = mutableListOf<Prize>()
        val ghost = Body()
        val dt = 1f / 120f
        var t = 0f
        var leap = 0
        var press = 1.9f
        while (press < SECONDS - 3f) {
            // A few leaps one after the other, then a breath.
            for (n in 0 until 2 + random.nextInt(3)) {
                if (n == 0) while (t < press) { ghost.move(dt, false); t += dt }
                val from = t
                val hold = if (n == 0) 0.44f + random.nextFloat() * 0.12f else 0.24f + random.nextFloat() * 0.18f
                val under = mutableListOf<Pair<Float, Float>>()
                val over = mutableListOf<Pair<Float, Float>>()
                while (t < from + hold) { ghost.move(dt, true); t += dt; if (ghost.y > SURFACE + 5f) under += t to ghost.y }
                while (ghost.y > SURFACE - 1f) { ghost.move(dt, false); t += dt; if (ghost.y > SURFACE + 5f) under += t to ghost.y }
                while (ghost.v < 0f || ghost.y < SURFACE - 8f) { ghost.move(dt, false); t += dt; over += t to ghost.y }
                presses += from to from + hold
                for ((at, y) in spread(under, most = 2, from = 0.3f, to = 0.66f)) found += Prize(at, y, Kind.PEARL, leap)
                val top = over.minOf { it.second }
                val gold = top < SURFACE - 27f && random.nextInt(3) == 0
                for ((at, y) in spread(over, most = 4, from = 0.1f, to = 0.9f)) found += Prize(at, y, Kind.STAR, leap)
                if (gold) over.minBy { it.second }.let { (at, y) -> found += Prize(at, y - 5f, Kind.GOLD, leap) }
                leap++
                if (t > SECONDS - 1.5f) break
            }
            press = t + 1.9f
        }
        rhythm = presses
        prizes = found.filter { it.at < SECONDS - 0.4f }.sortedBy { it.at }
        whole = IntArray(leap) { l -> prizes.count { it.leap == l } }
    }

    /** Up to [most] points along a stretch of the way, evenly and never one on the other. */
    private fun spread(way: List<Pair<Float, Float>>, most: Int, from: Float, to: Float): List<Pair<Float, Float>> {
        if (way.isEmpty()) return emptyList()
        val long = (way.last().first - way.first().first) * SPEED * (to - from)
        val count = (long / APART).toInt().plus(1).coerceIn(1, most)
        return List(count) { i -> way[(way.lastIndex * if (count == 1) (from + to) / 2f else mix(from, to, i / (count - 1f))).toInt()] }
    }

    fun xOf(prize: Prize): Float = X + (prize.at - clock) * SPEED

    override fun press(x: Float, y: Float) {
        held = true
    }

    override fun release() {
        held = false
    }

    override fun advance(dt: Float) {
        val before = body.y
        body.move(dt, held)
        if ((before > SURFACE) != (body.y > SURFACE) && abs(body.v) > 22f) tell(What.SPLASH, X, SURFACE, body.v.toInt())
        while (first < prizes.size && prizes[first].at < clock - 0.4f) first++
        for (i in first until prizes.size) {
            val prize = prizes[i]
            val x = xOf(prize)
            if (x > X + 7f) break
            if (prize.taken || abs(x - X) > 5.5f || abs(prize.y - body.y) > 7f) continue
            prize.taken = true
            score += if (prize.kind == Kind.GOLD) 3 else 1
            tell(if (prize.kind == Kind.GOLD) What.TREAT else What.POINT, x, prize.y, prize.kind.ordinal)
            if (--whole[prize.leap] == 0) {
                // All of a leap: it takes some timing.
                score += 2
                tell(What.PERFECT, X, body.y, 2)
            }
        }
        if (clock >= SECONDS) over = true
    }

    companion object {
        const val SECONDS = 36f
        const val SURFACE = 56f
        const val X = 34f
        const val SPEED = 37f

        /** The least room between a star and the next. */
        const val APART = 7.5f
        private const val AFLOAT = SURFACE + 1.37f
        private const val FLOOR = 88f
        private const val GRAVITY = 118f
        private const val BUOYANCY = 430f
        private const val THRUST = 500f
        private const val PLUNGE = 150f
        private const val DRAG = 2.5f
    }
}

/** The skin of the sea: touched somewhere, it carries the ripple away on both sides. */
internal class Ripples {
    val height = FloatArray(COUNT)
    private val speed = FloatArray(COUNT)
    private var rest = 0f
    var still = true
        private set

    fun push(x: Float, force: Float, reach: Float = 3f) {
        still = false
        for (i in 0 until COUNT) {
            val d = (i * SPAN / (COUNT - 1) - x) / reach
            if (abs(d) < 2.5f) speed[i] += force * kotlin.math.exp(-d * d)
        }
    }

    fun at(x: Float): Float {
        if (still) return 0f
        val i = (x / SPAN * (COUNT - 1)).coerceIn(0f, COUNT - 1.001f)
        val n = i.toInt()
        return mix(height[n], height[n + 1], i - n)
    }

    fun step(dt: Float) {
        if (still) return
        rest += dt
        while (rest >= TICK) {
            rest -= TICK
            var most = 0f
            for (i in 0 until COUNT) {
                val left = height[if (i > 0) i - 1 else i]
                val right = height[if (i < COUNT - 1) i + 1 else i]
                speed[i] += (PULL * (left + right - 2f * height[i]) - BACK * height[i] - speed[i] * CALM) * TICK
            }
            for (i in 0 until COUNT) {
                height[i] += speed[i] * TICK
                most = max(most, abs(height[i]) + abs(speed[i]) * 0.05f)
            }
            if (most < 0.01f) {
                height.fill(0f)
                speed.fill(0f)
                still = true
                return
            }
        }
    }

    private companion object {
        const val COUNT = 65
        const val SPAN = 100f
        const val TICK = 1f / 240f
        const val PULL = 900f
        const val BACK = 26f
        const val CALM = 2.3f
    }
}

/** The sea, the sun low on it and a sail. Somewhere under there, a dolphin. */
internal class SeaToy : Toy() {
    private var light = Glow()
    private var starlight = Glow()
    private var far: Brush = Brush.verticalGradient(listOf(Color.White, Color.White))
    private var deep: Brush = far
    private var shine = Color.White
    private var hull = Path()
    private var main = Path()
    private var jib = Path()
    private var second = Path()
    private var third = Path()
    private var body = Path()
    private var belly = Path()
    private var fin = Path()
    private var flipper = Path()
    private var tail = Path()
    private var smile = Path()
    private var weed = Path()
    private val skin = Path()
    private var secondInk = Color.White
    private var thirdInk = Color.White
    private var firstInk = Color.White
    private var sand = Path()
    private var starInk = Color.White

    private val water = Ripples()
    private var phase = 0f
    private var way = 0f

    /** The dolphin that shows itself once in a while, or when it is called: from where, since when. */
    private var leapX = 0f
    private var leapAge = -1f
    private var leapSmall = false
    private var nextLeap = 9f
    private var tilt = 0f
    private var gone = 0f

    override fun shapes() {
        val sea = ink.lit(Color(0xFF58B7C8))
        shine = if (ink.night) Color.White else ink.c.sun
        light = glow(sunColor(), 13f * 2.6f)
        starlight = glow(Color.White, 7f, if (ink.dark) 0.4f else 0.85f)
        starInk = Color(0xFFFFB92E)
        far = Brush.verticalGradient(listOf(lerp(sea, ink.sky.horizon, 0.42f), sea), startY = 53f * u, endY = 74f * u)
        firstInk = lerp(sea, Color(0xFF1C7F94), if (ink.dark) 0.25f else 0.22f)
        secondInk = lerp(sea, Color(0xFF14708A), if (ink.dark) 0.45f else 0.42f)
        thirdInk = lerp(sea, Color(0xFF0E5F7A), if (ink.dark) 0.6f else 0.62f)
        deep = Brush.verticalGradient(0f to firstInk.copy(alpha = 0.55f), 0.5f to secondInk.copy(alpha = 0.72f), 1f to thirdInk.copy(alpha = 0.9f), startY = 54f * u, endY = 100f * u)
        second = wave(1.9f, 31f)
        third = wave(2.3f, 37f)
        hull = shape {
            moveTo(22.5f, 63.5f)
            lineTo(45f, 63.5f)
            quadTo(42.5f, 70f, 38f, 70f)
            lineTo(28.5f, 70f)
            quadTo(24.5f, 69f, 22.5f, 63.5f)
            close()
        }
        main = shape {
            moveTo(35.2f, 38f)
            quadTo(46.5f, 50f, 45.6f, 60.6f)
            lineTo(35.2f, 60.6f)
            close()
        }
        jib = shape {
            moveTo(32f, 42f)
            quadTo(25f, 52f, 23.6f, 60.6f)
            lineTo(32f, 60.6f)
            close()
        }
        body = shape {
            moveTo(9.4f, 0.9f)
            cubicTo(8.4f, -0.1f, 7.4f, -0.4f, 6.5f, -0.8f)
            cubicTo(5.5f, -2.7f, 2.6f, -3.5f, 0f, -3.4f)
            cubicTo(-3.6f, -3.2f, -6.4f, -1.7f, -8.8f, -0.4f)
            lineTo(-8.8f, 0.7f)
            cubicTo(-6.2f, 1.8f, -3.4f, 2.9f, 0.2f, 3.1f)
            cubicTo(3.4f, 3.2f, 6.2f, 2.7f, 7.2f, 1.9f)
            cubicTo(8f, 1.8f, 8.9f, 1.5f, 9.4f, 0.9f)
            close()
        }
        belly = shape {
            moveTo(8.6f, 1.3f)
            cubicTo(5.6f, 1.1f, 2.2f, 1.2f, -1f, 1.5f)
            cubicTo(-3.4f, 1.7f, -5.4f, 1.5f, -7f, 1.3f)
            cubicTo(-5f, 2.2f, -3f, 2.9f, 0.2f, 3.1f)
            cubicTo(3.4f, 3.2f, 6.2f, 2.7f, 7.2f, 1.9f)
            cubicTo(7.8f, 1.8f, 8.3f, 1.6f, 8.6f, 1.3f)
            close()
        }
        fin = shape {
            moveTo(0.6f, -3f)
            cubicTo(0.1f, -4.6f, -1.4f, -6f, -3.2f, -6.5f)
            cubicTo(-2.8f, -5.1f, -3f, -3.7f, -3.6f, -2.5f)
            close()
        }
        flipper = shape {
            moveTo(2.8f, 1.6f)
            cubicTo(2f, 3.6f, 0.6f, 5f, -1.4f, 5.7f)
            cubicTo(-1.2f, 4.1f, -0.6f, 2.6f, 0.4f, 1.6f)
            close()
        }
        tail = shape {
            moveTo(0.9f, -0.75f)
            cubicTo(-1f, -0.9f, -2.6f, -2.2f, -4.3f, -3.5f)
            cubicTo(-4.1f, -1.7f, -3.5f, -0.5f, -2.7f, 0.1f)
            cubicTo(-3.5f, 0.8f, -4.1f, 1.9f, -4.2f, 3.6f)
            cubicTo(-2.6f, 2.4f, -1f, 1.2f, 0.9f, 0.95f)
            close()
        }
        smile = shape {
            moveTo(8.5f, 1f)
            quadTo(7f, 1.5f, 5.5f, 0.9f)
        }
        weed = shape {
            moveTo(-1.3f, 1f)
            cubicTo(-2.6f, -4f, 1f, -7f, -0.6f, -13f)
            cubicTo(2.4f, -8f, 0f, -4f, 1.3f, 1f)
            close()
        }
        // The bottom of the sea, as sand lies in a bowl.
        sand = shape {
            moveTo(-2f, 102f)
            var x = -2f
            while (x <= 102f) {
                lineTo(x, seabed(x))
                x += 4f
            }
            lineTo(102f, 102f)
            close()
        }
    }

    private fun seabed(x: Float): Float = 20f + kotlin.math.sqrt(72.5f * 72.5f - (x - 50f) * (x - 50f))

    /** A wave [height] tall, a crest every [length]: longer than the window by one, to slide without end. */
    private fun wave(height: Float, length: Float): Path = shape {
        var x = -2f
        moveTo(x, height * sin(x / length * TURN))
        while (x < 104f + length) {
            x += 1.5f
            lineTo(x, height * sin(x / length * TURN))
        }
        lineTo(x, 60f)
        lineTo(-2f, 60f)
        close()
    }

    private fun DrawScope.slide(wave: Path, y: Float, length: Float, phase: Float, color: Color) {
        val turns = phase / TURN
        val on = (turns - kotlin.math.floor(turns)) * length
        at(-on, y) { drawPath(wave, color) }
    }

    override fun play(random: Random) = DolphinGame(random)

    override fun begun(game: Game) {
        leapAge = -1f
        gone = 0f
        tilt = 0f
    }

    override fun ended() {
        nextLeap = 4f
    }

    override fun poke(x: Float, y: Float) {
        if (leapAge < 0f) leap(x.coerceIn(28f, 72f), small = false)
        if (y > 60f) {
            water.push(x, -26f)
            feels += Feel.TICK
        }
    }

    private fun leap(x: Float, small: Boolean) {
        leapX = x
        leapAge = 0f
        leapSmall = small
    }

    override fun move(dt: Float) {
        phase += dt * (0.55f + 5.4f * stage)
        way += dt * DolphinGame.SPEED * stage
        water.step(dt)
        if (leapAge >= 0f) {
            val before = leapAge
            leapAge += dt
            val edge = if (leapSmall) 5f else 10f
            if (before < 0.05f && leapAge >= 0.05f) splash(leapX - edge, 60f, if (leapSmall) 4 else 9, if (leapSmall) 14f else 30f)
            if (before < LEAP - 0.06f && leapAge >= LEAP - 0.06f) {
                splash(leapX + edge, 60f, if (leapSmall) 4 else 11, if (leapSmall) 14f else 34f)
                if (!leapSmall) feels += Feel.TICK
            }
            if (leapAge > LEAP) leapAge = -1f
        } else if (game == null) {
            nextLeap -= dt
            if (nextLeap <= 0f) {
                // Far away and small, until someone has played with it: then it comes by the boat.
                leap(if (trace > 0f) 54f + 16f * sin(time) else 72f, small = trace <= 0f)
                nextLeap = (if (trace > 0f) 8f else 15f) + 6f * abs(sin(time * 1.7f))
            }
        }
        val game = game as? DolphinGame ?: return
        val aim = (atan2(game.v, 62f) * 180f / PI.toFloat()).coerceIn(-62f, 62f)
        tilt += (aim - tilt) * (1f - kotlin.math.exp(-dt * 13f))
        if (game.over) gone += dt
        for (n in game.news) when (n.what) {
            What.SPLASH -> {
                splash(n.x, n.y, 6 + abs(n.count) / 9, 16f + abs(n.count) * 0.32f)
                water.push(n.x, -n.count * 0.42f, 4f)
                if (n.count > 60) feels += Feel.TICK
            }
            What.POINT -> {
                val color = if (n.count == 0) Color(0xFFFFF4EA) else ink.c.gold
                burst(n.x, n.y, 7, listOf(color, Color.White), speed = 24f, size = 0.75f, fall = 0f)
                feels += Feel.TICK
            }
            What.TREAT -> {
                burst(n.x, n.y, 14, listOf(ink.c.gold, Color.White, ink.c.sun), speed = 38f, size = 1.1f, fall = 20f, kind = Sparks.Kind.STAR)
                feels += Feel.TAP
            }
            What.PERFECT -> {
                burst(n.x, n.y, 12, listOf(ink.c.gold, ink.c.sun), speed = 46f, size = 1f, fall = 30f)
                feels += Feel.GOOD
            }
            else -> {}
        }
    }

    private fun splash(x: Float, y: Float, count: Int, strength: Float) {
        val drop = lerp(firstInk, Color.White, 0.62f)
        repeat(count) {
            val side = Random.around(1f)
            sparks.add(Sparks.Kind.DOT, x + side * 2f, y - 0.5f, side * strength * 0.55f, -strength * (0.5f + Random.nextFloat() * 0.9f), 0.5f + Random.nextFloat() * 0.45f, 0.5f + Random.nextFloat() * 0.6f, drop, fall = 105f)
        }
        water.push(x, strength * 0.3f)
    }

    private fun surface(x: Float): Float = mix(66f, DolphinGame.SURFACE, stage) + mix(1.5f, 1f, stage) * sin(x / 26f * TURN + phase) + water.at(x)

    override fun DrawScope.paint() {
        val s = stage
        // It steps aside for the game.
        sun(mix(58f, 73f, s), if (ink.night) mix(34f, 20f, s) else mix(47f, 22f, s), mix(if (ink.night) 7f else 13f, 6f, s), light)
        if (s > 0f) clouds(s)
        drawRect(far, Offset(-2f * u, 53f * u), Size(104f * u, 50f * u))
        // The light on the water
        for (i in 0 until 6) {
            val y = 55.5f + i * 3.1f
            val w = (12f - i * 1.1f) * (0.7f + 0.3f * sin(time * 1.7f + i * 1.3f))
            val x = mix(58f, 73f, s)
            line(x - w, y, x + w, y, 1.25f, shine, (0.75f - i * 0.09f) * (1f - 0.8f * s))
        }
        if (leapAge >= 0f && leapSmall) leaper()
        // The first wave, which feels what falls in it; in the game it is all of the sea.
        skin.rewind()
        var x = -2f
        skin.moveTo(x * u, surface(x) * u)
        while (x < 102f) {
            x += 1.6f
            skin.lineTo(x * u, surface(x) * u)
        }
        skin.lineTo(102f * u, 102f * u)
        skin.lineTo(-2f * u, 102f * u)
        skin.close()

        if (leapAge >= 0f && !leapSmall) leaper()
        val game = game as? DolphinGame
        if (s > 0.01f) {
            game?.let { dolphin(it) }
        }
        if (s < 1f) drawPath(skin, firstInk, alpha = 1f - s)
        if (s > 0f) {
            drawPath(skin, deep, alpha = s)
            bottom(s)
        }
        game?.let { prizes(it) }
        if (s < 0.97f) boat(s)
        slide(second, 74f + 36f * s, 31f, -time * 0.7f, secondInk)
        slide(third, 85f + 36f * s, 37f, time * 0.85f, thirdInk)
    }

    private fun DrawScope.boat(s: Float) {
        val lift = sin(time * 1.25f)
        val ripple = water.at(33f)
        val slope = (water.at(38f) - water.at(28f)) * 3f
        at(1.4f * sin(time * 0.3f) - 78f * s * s, 0.9f * lift + ripple * 0.8f) {
            at(33f, 66f, 3.2f * cos(time * 1.25f) + slope) {
                at(-33f, -66f) {
                    line(33.6f, 63.5f, 33.6f, 36.5f, 1.1f, ink.wood)
                    drawPath(main, ink.paper)
                    drawPath(jib, ink.lit(ink.c.vacation).lighter(0.18f))
                    drawPath(hull, ink.lit(Color(0xFFB4533C)))
                    line(23.6f, 65.6f, 44f, 65.6f, 0.9f, ink.paper)
                }
            }
        }
    }

    private fun DrawScope.clouds(s: Float) {
        val color = if (ink.night) Color(0xFFB9C4E6) else Color.White
        for (i in 0 until 3) {
            val run = 150f
            val x = (((i * 53f - way * (0.10f + 0.03f * i)) % run) + run) % run - 20f
            val y = 14f + 11f * i
            val a = s * (if (ink.dark) 0.16f else 0.62f)
            box(x - 7f, y, 15f, 3.6f, 1.8f, color, a)
            box(x - 3f, y - 2.4f, 8f, 4.4f, 2.2f, color, a)
        }
    }

    private fun DrawScope.bottom(s: Float) {
        val sink = 16f * (1f - s)
        val green = ink.lit(Color(0xFF2F8F74))
        for (i in 0 until 6) {
            val run = 138f
            val x = (((i * 23f + (i * i * 7) % 11 - way) % run) + run) % run - 18f
            val y = seabed(x.coerceIn(0f, 100f)) + sink
            at(x + 2.6f, y, 9f * sin(time * 1.1f + i) + 11f, 0.66f) { drawPath(weed, green, 0.7f * s) }
            at(x, y, 7f * sin(time * 1.3f + i * 1.9f) - 6f, 0.7f + 0.1f * (i % 4)) { drawPath(weed, green, 0.9f * s) }
        }
        at(0f, sink) { drawPath(sand, ink.lit(Color(0xFFE9D3A2)), s) }
        for (i in 0 until 7) {
            val t = (time * 0.16f + i * 0.143f) % 1f
            val run = 120f
            val x = (((i * 17f - way * 0.9f) % run) + run) % run - 10f
            disc(x + sin(time * 2f + i), 94f - 35f * t, 0.45f + 0.35f * (i % 3), Color.White, 0.45f * s * (1f - t))
        }
    }

    private fun DrawScope.prizes(game: DolphinGame) {
        val edge = pen(0.55f)
        for (prize in game.prizes) {
            if (prize.taken) continue
            val x = game.xOf(prize)
            if (x < -8f) continue
            if (x > 108f) break
            val y = prize.y + 0.6f * sin(time * 3f + prize.at * 5f)
            if (prize.kind == DolphinGame.Kind.PEARL) {
                halo(x, y, starlight, stage * 0.35f, r = 5f)
                disc(x, y, 2.2f, ink.bright(Color(0xFFFFEFE2)), stage)
                disc(x - 0.6f, y - 0.65f, 0.8f, Color.White, stage)
            } else {
                val gold = prize.kind == DolphinGame.Kind.GOLD
                val size = if (gold) 4.7f + 0.3f * sin(time * 6f) else 3.4f
                halo(x, y, starlight, stage, r = if (gold) 9f else 6.4f)
                val turn = if (gold) time * 70f else 14f * sin(time * 2f + prize.at)
                at(x, y, turn, size / 5f) {
                    drawPath(star, if (gold) Color(0xFFFF9D2E) else starInk, stage)
                    drawPath(star, Color.White, 0.9f * stage, style = edge)
                }
            }
        }
    }

    private fun DrawScope.dolphin(game: DolphinGame) {
        // It comes in from the left as the sea opens, and leaves the other way once it is over.
        val x = DolphinGame.X - 52f * (1f - smooth(0f, 0.9f, stage)) + 120f * gone * gone
        figure(x, game.y, tilt, 1f)
    }

    /** The leap of a dolphin nobody holds. */
    private fun DrawScope.leaper() {
        val t = (leapAge / LEAP).coerceIn(0f, 1f)
        val size = if (leapSmall) 0.42f else 0.9f
        val reach = if (leapSmall) 6f else 14f
        val height = if (leapSmall) 8f else 23f
        val base = if (leapSmall) 58.5f else 70f
        val x = leapX + reach * (2f * t - 1f)
        val y = base - height * 4f * t * (1f - t) - if (leapSmall) 0f else 1f
        if (leapSmall) {
            // Out of a flat sea, and back into it.
            within(0f, 0f, 100f, 58.5f) { figure(x, y + 2f, (2f * t - 1f) * 56f, size) }
        } else {
            figure(x, y, (2f * t - 1f) * 56f, size)
        }
    }

    private fun DrawScope.figure(x: Float, y: Float, degrees: Float, size: Float) {
        val skin = ink.bright(Color(0xFF5E86AE))
        val shade = ink.bright(Color(0xFF47698F))
        at(x, y, degrees, size) {
            at(-8.4f, 0.1f, 13f * sin(time * 11f)) { drawPath(tail, shade) }
            drawPath(fin, shade)
            drawPath(body, skin)
            drawPath(belly, ink.bright(Color(0xFFE3EEF5)))
            drawPath(flipper, shade)
            disc(5.3f, -0.5f, 0.5f, Color(0xFF1B2733))
            disc(5.45f, -0.68f, 0.17f, Color.White)
            drawPath(smile, shade, style = pen(0.35f))
        }
    }

    private companion object {
        /** How long a leap lasts. */
        const val LEAP = 1.15f
    }
}
