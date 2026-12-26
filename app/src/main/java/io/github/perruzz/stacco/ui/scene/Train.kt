package io.github.perruzz.stacco.ui.scene

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import io.github.perruzz.stacco.ui.theme.darker
import io.github.perruzz.stacco.ui.theme.lighter
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random

/**
 * The train: held it goes, let go it brakes. Who waits at a station runs to the door with the light, so that
 * the closer it stops to the clock the sooner they are all in; and there is a timetable to keep.
 */
internal class TrainGame(private val random: Random = Random.Default) : Game() {

    /** Someone at a station: where they wait, from its sign, and where they have got to. */
    class Traveller(val place: Float, val look: Int) {
        var at = place
        var aboard = false
        var running = false
    }

    class Station(val sign: Float, val travellers: List<Traveller>) {
        /** The train has stood still here, well or not. */
        var served = false
        var passed = false
    }

    /** Where the middle door is along the line, and how fast it goes. */
    var way = 0f
        private set
    var speed = 0f
        private set
    var held = false
        private set
    var station = Station(150f, crowd())
        private set
    /** The one just left, until it is out of sight. */
    var last: Station? = null
        private set
    private var stood = 0f
    private var extra = 0f

    /** The time left, which a stop at the sign makes a little longer. */
    val left: Float get() = (SECONDS + extra - clock).coerceAtLeast(0f)
    override val ring: Float get() = (left / SECONDS).coerceIn(0f, 1f)

    private fun crowd(): List<Traveller> {
        val count = 3 + random.nextInt(3)
        return List(count) { i -> Traveller((i - (count - 1) / 2f) * 6.4f + random.around(1.4f), random.nextInt(5)) }
    }

    override fun press(x: Float, y: Float) {
        held = true
    }

    override fun release() {
        held = false
    }

    override fun advance(dt: Float) {
        val before = speed
        speed = if (held) (speed + GO * dt).coerceAtMost(FAST) else (speed - BRAKE * dt).coerceAtLeast(0f)
        way += speed * dt
        val here = station
        val off = way - here.sign
        if (speed == 0f) {
            if (before > 0f) {
                stood = 0f
                tell(What.STOP)
            }
            stood += dt
            // The doors open a moment after the stop, where there is a platform to open on.
            if (abs(off) < REACH && stood > 0.18f) {
                if (!here.served) {
                    here.served = true
                    if (abs(off) < SPOT) {
                        extra += BONUS
                        tell(What.PERFECT)
                    }
                }
                for (one in here.travellers) board(one, off, dt)
            }
        } else {
            for (one in here.travellers) one.running = false
        }
        if (!here.passed && off > REACH) {
            here.passed = true
            if (here.travellers.none { it.aboard }) tell(What.MISSED)
        }
        if (off > REACH + 14f) {
            last = here
            station = Station(here.sign + 150f + random.nextFloat() * 70f, crowd())
        }
        if (left <= 0f) over = true
    }

    private fun board(one: Traveller, off: Float, dt: Float) {
        if (one.aboard) return
        val away = off - one.at
        one.running = true
        val step = RUN * dt
        if (abs(away) <= step) {
            one.aboard = true
            one.running = false
            score++
            tell(What.POINT, off)
        } else {
            one.at += sign(away) * step
        }
    }

    companion object {
        const val SECONDS = 45f
        const val FAST = 66f
        private const val GO = 36f
        private const val BRAKE = 58f
        private const val RUN = 17f

        /** How far from the clock the train may stand and still have its door on the platform. */
        const val REACH = 34f

        /** Right at the clock. */
        const val SPOT = 2.6f
        private const val BONUS = 1.2f

        /** How far it runs once let go at [speed]. */
        fun braking(speed: Float): Float = speed * speed / (2f * BRAKE)
    }
}

/** A little train: it stands still and the country runs past it. */
internal class TrainToy : Toy() {
    private var light = Glow()
    private var peaks = emptyList<Path>()
    private var snow = emptyList<Path>()
    private var far = Path()
    private var nose = Path()
    private var glass = Path()
    private var stone = Color.White
    private var body = Color.White
    private var pane = Color.White
    private var beam = Glow()
    private val people = listOf(Color(0xFFE58A5B), Color(0xFF6F9BD8), Color(0xFFE3B23C), Color(0xFFB277C9), Color(0xFF5BAE87))
    private val hair = listOf(Color(0xFF4A3527), Color(0xFF2B2B33), Color(0xFFA8693A), Color(0xFFD8B26A), Color(0xFF7A4A3A))

    /** How far the country has gone by, at the pace of the rails, of the trees and of the mountains. */
    private var run = 0f
    private var trees = 2.2f * 9f
    private var hills = 2.2f * 1.1f
    private var hurry = 0f
    private var nudge = 0f
    private var gone = 0f
    private var open = 0f

    override fun shapes() {
        light = glow(sunColor(), 6.5f * 2.6f)
        beam = glow(ink.lamp, 9f, 0.7f)
        far = hill(65f, 60f, 66f)
        stone = ink.lit(Color(0xFFB9CFDD))
        body = ink.lit(ink.c.travel).let { if (ink.dark) it else it.lighter(0.08f) }
        pane = if (ink.night || ink.dark) ink.lamp else Color(0xFFE9F8FF)
        peaks = HEIGHTS.map { h ->
            shape {
                moveTo(-17f, 66f)
                lineTo(0f, 66f - h)
                lineTo(17f, 66f)
                close()
            }
        }
        snow = HEIGHTS.map { h ->
            shape {
                moveTo(-4.6f, 66f - h * 0.73f)
                lineTo(0f, 66f - h)
                lineTo(4.6f, 66f - h * 0.73f)
                lineTo(1.6f, 66f - h * 0.66f)
                lineTo(-1.2f, 66f - h * 0.76f)
                close()
            }
        }
        nose = shape {
            moveTo(54f, 59.4f)
            quadTo(54f, 56f, 57.4f, 56f)
            lineTo(73f, 56f)
            cubicTo(82f, 56f, 88f, 64f, 88f, 69f)
            quadTo(88f, 72f, 85f, 72f)
            lineTo(57f, 72f)
            quadTo(54f, 72f, 54f, 69f)
            close()
        }
        glass = shape {
            moveTo(70.4f, 59f)
            lineTo(74.5f, 59f)
            quadTo(79.6f, 59.6f, 82f, 64f)
            lineTo(70.4f, 64f)
            close()
        }
    }

    override fun play(random: Random) = TrainGame(random)

    override fun begun(game: Game) {
        open = 0f
        gone = 0f
    }

    override fun poke(x: Float, y: Float) {
        // A whistle, and for a moment it is in a hurry.
        hurry = 1f
        nudge = 1f
        feels += Feel.TICK
        repeat(5) { i ->
            sparks.add(Sparks.Kind.PUFF, 79f, 54.5f, -13f - 3f * i, -12f - 3.5f * i, 1f + 0.1f * i, 2.4f + 0.35f * i, ink.bright(Color.White), drag = 1.1f, late = 0.07f * i)
        }
        val tunes = listOf(ink.c.gold, ink.bright(Color(0xFFE58A5B)), ink.bright(Color(0xFF6F9BD8)))
        repeat(3) { i -> sparks.add(Sparks.Kind.NOTE, 70f - 9f * i, 51f, -5f - 2f * i, -13f - 2f * i, 1.5f, 1f, tunes[i], drag = 0.5f, late = 0.12f + 0.16f * i) }
    }

    override fun move(dt: Float) {
        hurry *= exp(-dt * 1.5f)
        nudge *= exp(-dt * 4f)
        val game = game as? TrainGame
        if (game?.over == true) gone += dt
        val doors = if (game != null && game.speed == 0f && game.station.served && !game.over) 1f else 0f
        open += (doors - open) * (1f - exp(-dt * 16f))
        val rest = 26f * (1f + 1.3f * hurry)
        val pace = if (game == null) rest else mix(rest, game.speed, stage)
        // The joints of the rails, under the finger that makes it go
        if (game != null && !game.over && ((run + pace * dt) / JOINT).toInt() != (run / JOINT).toInt()) feels += Feel.HUM
        run += pace * dt
        trees += pace * dt * 9f / 26f
        hills += pace * dt * 1.1f / 26f
        for (n in game?.news.orEmpty()) when (n.what) {
            What.POINT -> {
                val x = view(TrainGame.X_DOOR + n.x)
                burst(x, 66f, 5, listOf(ink.c.gold, Color.White), speed = 17f, size = 0.7f, fall = 0f)
                feels += Feel.TICK
            }
            What.PERFECT -> {
                burst(view(TrainGame.X_DOOR), 58f, 14, listOf(ink.c.gold, Color.White, ink.c.sun), speed = 34f, size = 1f, fall = 26f, kind = Sparks.Kind.STAR)
                feels += Feel.GOOD
            }
            What.STOP -> feels += Feel.TICK
            What.MISSED -> feels += Feel.BAD
            else -> {}
        }
    }

    /** Where a point of the line is seen, once the train has stepped back to show what is ahead of it. */
    private fun view(x: Float): Float = mix(x, LEFT + (x - LEFT) * ZOOM, stage)

    override fun DrawScope.paint() {
        sun(28f, 27f, 6.5f, light)
        // Mountains, slowly
        val m = -(hills % 60f)
        val white = Color.White.copy(alpha = if (ink.dark) 0.5f else 0.9f)
        val edge = pen(2f)
        for (k in 0..2) for (i in HEIGHTS.indices) at(m + k * 60f + PLACES[i], 0f) {
            drawPath(peaks[i], stone)
            drawPath(peaks[i], stone, style = edge)
            drawPath(snow[i], white)
        }
        drawPath(far, ink.meadowFar)

        val zoom = mix(1f, ZOOM, stage)
        val game = game as? TrainGame
        // Trees go by behind the train
        at(LEFT, RAIL, 0f, zoom) {
            at(-LEFT, -RAIL) {
                val t = -(trees % 44f)
                for (k in 0..4) tree(t + k * 44f, 74f, 0.62f, 0f, ink.meadow)
            }
        }
        drawRect(ink.meadow, Offset(-2f * u, 71f * u), Size(104f * u, 32f * u))
        drawRect(ink.meadowNear, Offset(-2f * u, mix(78f, 77f, stage) * u), Size(104f * u, 26f * u))
        at(LEFT, RAIL, 0f, zoom) {
            at(-LEFT, -RAIL) {
                // The line
                val sleepers = -(run % 7f)
                val wood = ink.wood.copy(alpha = 0.75f)
                for (k in 0 until (if (stage > 0f) 25 else 16)) box(sleepers + k * 7f, 75.6f, 3.4f, 1.7f, 0.7f, wood)
                line(-2f, 75.2f, 168f, 75.2f, 1.1f, ink.lit(Color(0xFF6E7A78)))
                game?.let { boards(it) }
                train(game)
                game?.let { station(it) }
            }
        }
    }

    private fun DrawScope.train(game: TrainGame?) {
        val hop = 0.35f * sin(time * 7f) * (if (game == null) 1f else mix(1f, (game.speed / 40f).coerceAtMost(1f), stage)) - 1.3f * nudge * abs(sin(nudge * 9f))
        // Braking it leans forward a little, and back as it sets off.
        at(130f * gone * gone, hop) {
            for (x in CARS) {
                box(x, 56f, 19.4f, 16f, 3.4f, body)
                drawRect(Color.White, Offset(x * u, 66f * u), Size(19.4f * u, 1.6f * u), 0.55f)
                for (w in 0..2) window(x + 2.3f + w * 5.3f, (x.toInt() + w))
            }
            drawPath(nose, body)
            drawRect(Color.White, Offset(54f * u, 66f * u), Size(32.8f * u, 1.6f * u), 0.55f)
            for (w in 0..1) window(56.4f + w * 5.3f, w + 7)
            drawPath(glass, pane)
            if (stage > 0f) {
                // The door, with the light that has to meet the clock: its two halves slide apart.
                val x = TrainGame.X_DOOR
                box(x - 3.2f, 58f, 6.4f, 14f, 0.8f, body.darker(0.42f), stage)
                if (open > 0.02f) box(x - 2.8f, 58.6f, 5.6f, 13.4f, 0.5f, ink.lamp, stage * open)
                for (side in -1..1 step 2) {
                    val at = x + side * (1.45f + 2.3f * open)
                    box(at - 1.35f, 58.4f, 2.7f, 13.4f, 0.5f, body.darker(0.2f), stage)
                    box(at - 0.85f, 59.6f, 1.7f, 6f, 0.4f, pane, stage)
                }
                halo(TrainGame.X_DOOR, 55.4f, beam, stage * 0.9f, r = 6.5f)
                box(TrainGame.X_DOOR - 2.4f, 54f, 4.8f, 2f, 1f, ink.c.gold, stage)
            }
            if (ink.night || ink.dark || stage > 0f) halo(88f, 68.5f, beam, if (ink.night || ink.dark) 0.9f else 0.5f * stage)
            for (x in WHEELS) {
                disc(x, 72.8f, 2.3f, ink.lit(Color(0xFF3A4543)))
                disc(x, 72.8f, 0.9f, ink.lit(Color(0xFFB9C4C1)))
            }
        }
    }

    /** A window and, when someone has travelled today, who sits at it. */
    private fun DrawScope.window(x: Float, seat: Int) {
        box(x, 59.2f, 4.1f, 4.9f, 1f, pane)
        if (trace <= 0f || seat % 3 == 1) return
        val who = seat % people.size
        val nod = 0.12f * sin(time * 1.9f + seat)
        disc(x + 2.05f, 61.5f + nod, 0.95f, ink.lit(SKIN), trace)
        box(x + 0.75f, 62.4f + nod, 2.6f, 1.7f, 0.6f, ink.lit(people[who]), trace)
    }

    /** Three, two and one stripe before a station, as along the real ones. */
    private fun DrawScope.boards(game: TrainGame) {
        for (n in 1..3) {
            // At full speed, the last one at the door is the moment to brake.
            val x = TrainGame.X_DOOR + game.station.sign - game.way - TrainGame.braking(TrainGame.FAST) - 26f * (n - 1)
            if (x < -6f || x > 170f) continue
            box(x - 0.5f, 63f, 1f, 12f, 0.4f, ink.lit(Color(0xFF7C8783)), stage)
            box(x - 2.4f, 53f, 4.8f, 11f, 1f, ink.paper, stage)
            for (k in 0 until n) line(x - 1.4f, 61.6f - k * 3.2f, x + 1.4f, 59.8f - k * 3.2f, 1.1f, ink.lit(Color(0xFFD4553F)), stage)
        }
    }

    private fun DrawScope.station(game: TrainGame) {
        game.last?.let { platform(game, it) }
        platform(game, game.station)
    }

    private fun DrawScope.platform(game: TrainGame, station: TrainGame.Station) {
        val x = TrainGame.X_DOOR + station.sign - game.way
        if (x < -60f || x > 210f) return
        val slab = ink.lit(Color(0xFFD9D2C4))
        val reach = TrainGame.REACH
        // The clock over the roof of the train: the light on the door has to meet it.
        box(x - 0.6f, 46f, 1.2f, 30f, 0.5f, ink.lit(Color(0xFF7C8783)), stage)
        disc(x, 44.5f, 5f, ink.lit(Color(0xFF3F7DAE)), stage)
        disc(x, 44.5f, 3.7f, ink.paper, stage)
        line(x, 44.5f, x, 42.1f, 0.7f, ink.lit(Color(0xFF3A4543)), stage)
        line(x, 44.5f, x + 1.7f, 45.3f, 0.7f, ink.lit(Color(0xFF3A4543)), stage)
        box(x - reach, 74.4f, reach * 2f, 9f, 1.4f, slab, stage)
        box(x - reach, 74.4f, reach * 2f, 1.7f, 0.8f, slab.lighter(0.35f), stage)
        box(x - 3.4f, 74.4f, 6.8f, 1.7f, 0.8f, ink.c.gold, stage)
        for (one in station.travellers) if (!one.aboard) traveller(x + one.at, one, station.passed)
    }

    private fun DrawScope.traveller(x: Float, one: TrainGame.Traveller, left: Boolean) {
        val step = if (one.running) sin(time * 26f + one.place) else 0f
        val hop = if (one.running) abs(step) * 0.9f else if (left) 0.9f * abs(sin(time * 9f + one.place)) else 0.18f * sin(time * 2.4f + one.place)
        val coat = ink.bright(people[one.look])
        val feet = 74.8f
        at(x, feet - hop) {
            line(-0.9f, -2.4f, -0.9f + 1.1f * step, 0f, 1.1f, coat.darker(0.35f), stage)
            line(0.9f, -2.4f, 0.9f - 1.1f * step, 0f, 1.1f, coat.darker(0.35f), stage)
            box(-2.1f, -7.6f, 4.2f, 5.8f, 1.8f, coat, stage)
            // Left behind, they wave.
            if (left) line(1.7f, -6.6f, 3.6f + 0.8f * sin(time * 12f + one.place), -10f, 0.95f, coat, stage)
            disc(0f, -9.6f, 2f, ink.bright(SKIN), stage)
            disc(0f, -10.5f, 1.75f, ink.bright(hair[(one.look * 3 + 1) % hair.size]), stage)
            disc(0f, -9.3f, 1.5f, ink.bright(SKIN), stage)
            if (one.look % 2 == 0) {
                box(2.4f, -3.4f, 3f, 3.4f, 0.6f, ink.lit(Color(0xFF9A6B45)), stage)
                line(3.2f, -3.6f, 4.6f, -3.6f, 0.6f, ink.lit(Color(0xFF6E4A2E)), stage)
            }
        }
    }

    private companion object {
        val HEIGHTS = floatArrayOf(21f, 30f, 18f).toList()
        val PLACES = floatArrayOf(0f, 21f, 41f)
        val CARS = floatArrayOf(13f, 33.5f)
        val WHEELS = floatArrayOf(17.4f, 28.4f, 38f, 49f, 59f, 78f)
        val SKIN = Color(0xFFF1C9A5)

        /** The camera steps back towards this point of the rails, by so much. */
        const val LEFT = 4f
        const val RAIL = 75.2f
        const val ZOOM = 0.7f

        /** From a joint of the rails to the next. */
        const val JOINT = 28f
    }
}

/** Where the middle door is in the drawing of the train. */
internal val TrainGame.Companion.X_DOOR: Float get() = 43.2f
