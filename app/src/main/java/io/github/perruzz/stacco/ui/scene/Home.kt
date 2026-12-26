package io.github.perruzz.stacco.ui.scene

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.lerp
import io.github.perruzz.stacco.ui.theme.darker
import io.github.perruzz.stacco.ui.theme.lighter
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Working from home there is always a cat around. It peeks out here and there, always for less, and wants to
 * be petted; among the leaves there is a cactus too, better left alone.
 */
internal class CatGame(private val random: Random = Random.Default) : Game() {

    enum class Kind { CAT, GOLD, CACTUS }

    class Guest(val nook: Int, val kind: Kind, val look: Int, val stay: Float) {
        var age = 0f

        /** When it was touched, by its own age. */
        var met = -1f
        val gone: Boolean get() = age >= (if (met >= 0f) met + LINGER else stay) + OUT

        /** How much of it is out of its nook. */
        val out: Float
            get() {
                val leaves = if (met >= 0f) met + LINGER else stay
                return smooth(0f, IN, age) * (1f - smooth(leaves, leaves + OUT, age))
            }
    }

    val guests = ArrayList<Guest>()
    private var next = 0.35f
    private var streak = 0
    private var lately = -1

    override val ring: Float get() = 1f - (clock / SECONDS).coerceIn(0f, 1f)

    override fun advance(dt: Float) {
        val t = clock / SECONDS
        for (guest in guests) {
            val before = guest.out
            guest.age += dt
            // Nobody petted it in time.
            if (guest.kind != Kind.CACTUS && guest.met < 0f && before > 0f && guest.gone) streak = 0
        }
        guests.removeAll { it.gone }
        next -= dt
        val most = if (t < 0.22f) 1 else if (t < 0.62f) 2 else 3
        if (next <= 0f && guests.size < most && clock < SECONDS - 0.8f) {
            come(t)
            next = mix(0.72f, 0.34f, t) * (0.75f + random.nextFloat() * 0.5f)
        }
        if (clock >= SECONDS) over = true
    }

    private fun come(t: Float) {
        val free = NOOKS.indices.filter { nook -> nook != lately && guests.none { it.nook == nook } }
        val nook = free[random.nextInt(free.size)]
        lately = nook
        val stay = mix(1.7f, 0.92f, t)
        val kind = when {
            streak >= 6 -> Kind.GOLD.also { streak = 0 }
            clock > 5f && guests.none { it.kind == Kind.CACTUS } && random.nextFloat() < 0.24f -> Kind.CACTUS
            else -> Kind.CAT
        }
        guests += Guest(nook, kind, random.nextInt(COATS), if (kind == Kind.GOLD) stay * 0.8f else stay)
    }

    override fun press(x: Float, y: Float) {
        val guest = guests.filter { it.met < 0f && it.out > 0.25f }
            .minByOrNull { hypot(NOOKS[it.nook].x - x, NOOKS[it.nook].y - y) } ?: return
        val nook = NOOKS[guest.nook]
        if (hypot(nook.x - x, nook.y - y) > REACH) return
        guest.met = guest.age
        when (guest.kind) {
            Kind.CACTUS -> {
                score = (score - 1).coerceAtLeast(0)
                streak = 0
                tell(What.OUCH, nook.x, nook.y)
            }
            Kind.GOLD -> {
                score += 3
                tell(What.TREAT, nook.x, nook.y)
            }
            Kind.CAT -> {
                score++
                streak++
                tell(What.POINT, nook.x, nook.y)
            }
        }
    }

    /** Where someone may peek out: the middle of the head once it is out, and how far down it hides. */
    class Nook(val x: Float, val y: Float, val deep: Float, val size: Float, val tilt: Float = 0f)

    companion object {
        const val SECONDS = 30f
        const val REACH = 12.5f
        const val COATS = 4
        const val IN = 0.2f
        const val OUT = 0.16f

        /** How long it stays to be petted. */
        const val LINGER = 0.42f

        /** Behind the left tree, over the roof on both sides, behind the right tree, at the two windows, behind the hill. */
        val NOOKS = listOf(
            Nook(17.5f, 52.5f, 13f, 0.92f, -8f),
            Nook(38f, 36.8f, 13f, 1f, -14f),
            Nook(66.5f, 40f, 13f, 0.96f, 18f),
            Nook(82.5f, 48.6f, 14f, 0.94f, 8f),
            Nook(41.3f, 57f, 9f, 0.62f),
            Nook(58.8f, 57f, 9f, 0.62f),
            Nook(27f, 77f, 13f, 1f, -6f),
            Nook(75f, 80f, 13f, 1f, 7f),
        )
        const val WINDOWS_FROM = 4
        const val HILL_FROM = 6
    }
}

/** A house with someone in: the lamp is lit and the chimney smokes. */
internal class HomeToy : Toy() {
    private var light = Glow()
    private var lamplight = Glow()
    private var goldLight = Glow()
    private var far = Path()
    private var middle = Path()
    private var near = Path()
    private var gable = Path()
    private var lane = Path()
    private var head = Path()
    private var ears = Path()
    private var inner = Path()
    private var happy = Path()
    private var mouth = Path()
    private var stripes = Path()
    private var loaf = Path()
    private var curl = Path()
    private var asleep = Path()
    private var dream = Path()
    private var spines = Path()
    private var roof = Color.White

    private class Coat(val fur: Color, val mark: Color, val eye: Color)

    private val coats = listOf(
        Coat(Color(0xFFF2A65A), Color(0xFFCF7B2E), Color(0xFF3B5B3A)),
        Coat(Color(0xFF4A4C59), Color(0xFF32343F), Color(0xFFF1C84B)),
        Coat(Color(0xFFC9CDD6), Color(0xFF9BA1B0), Color(0xFF4B7DA8)),
        Coat(Color(0xFFFFEFD9), Color(0xFFE2B98C), Color(0xFF5B8A5A)),
    )
    private val gold = Coat(Color(0xFFFFD25E), Color(0xFFE9A92B), Color(0xFF7A4B12))

    /** Someone who comes to see who is touching: it can be petted too. */
    private var visitor: CatGame.Guest? = null
    private var nextVisit = 11f
    private var lamps = 1f
    private var shake = 0f
    private var visits = 0

    /** How long someone will go on purring, and when the hand feels it next. */
    private var purr = 0f
    private var purring = 0f

    override fun shapes() {
        light = glow(sunColor(), 6.5f * 2.6f)
        lamplight = glow(ink.lamp, 10f, if (ink.night || ink.dark) 0.6f else 0.3f)
        goldLight = glow(ink.c.gold, 11f, 0.7f)
        far = hill(64f, 57f, 62f)
        middle = hill(71f, 66f, 72f)
        near = hill(83f, 77f, 86f)
        roof = ink.lit(Color(0xFF3F7DAE))
        gable = shape {
            moveTo(30f, 48f)
            lineTo(50f, 31.5f)
            lineTo(70f, 48f)
            close()
        }
        lane = shape {
            moveTo(47f, 72f)
            lineTo(53f, 72f)
            cubicTo(54f, 82f, 62f, 90f, 66f, 102f)
            lineTo(42f, 102f)
            cubicTo(47f, 90f, 46f, 82f, 47f, 72f)
            close()
        }
        head = shape {
            moveTo(-5.7f, 0.5f)
            cubicTo(-5.9f, -3f, -3.7f, -4.9f, 0f, -4.9f)
            cubicTo(3.7f, -4.9f, 5.9f, -3f, 5.7f, 0.5f)
            cubicTo(5.5f, 3.7f, 3.3f, 5.1f, 0f, 5.1f)
            cubicTo(-3.3f, 5.1f, -5.5f, 3.7f, -5.7f, 0.5f)
            close()
        }
        ears = shape {
            for (side in PAIR) {
                moveTo(5.4f * side, -0.8f)
                lineTo(5.3f * side, -6.7f)
                quadTo(5.1f * side, -7.6f, 4.3f * side, -7.1f)
                lineTo(0.8f * side, -4.4f)
                close()
            }
        }
        inner = shape {
            for (side in PAIR) {
                moveTo(4.7f * side, -3.1f)
                lineTo(4.6f * side, -5.9f)
                lineTo(2.3f * side, -4.3f)
                close()
            }
        }
        happy = shape {
            for (side in PAIR) {
                moveTo(2.35f * side - 1.05f, 0.2f)
                quadTo(2.35f * side, -1.5f, 2.35f * side + 1.05f, 0.2f)
            }
        }
        mouth = shape {
            moveTo(-1.35f, 2.35f)
            quadTo(-0.7f, 3.15f, 0f, 2.25f)
            quadTo(0.7f, 3.15f, 1.35f, 2.35f)
        }
        stripes = shape {
            moveTo(0f, -4.7f)
            lineTo(0f, -2.9f)
            moveTo(-1.8f, -4.4f)
            lineTo(-1.4f, -3f)
            moveTo(1.8f, -4.4f)
            lineTo(1.4f, -3f)
        }
        loaf = shape {
            moveTo(-6.4f, 0f)
            cubicTo(-7f, -3.4f, -3.6f, -5.4f, 0.4f, -5f)
            cubicTo(4.8f, -4.6f, 6.8f, -2.4f, 6.2f, 0f)
            cubicTo(5f, 1f, -5.4f, 1f, -6.4f, 0f)
            close()
        }
        // The tail, all the way round to the paws
        curl = shape {
            moveTo(-6.3f, -1.4f)
            cubicTo(-6.6f, 1.4f, -2.4f, 1.1f, 1.6f, 0.4f)
        }
        asleep = shape {
            for (side in PAIR) {
                moveTo(2.35f * side - 1.05f, -0.7f)
                quadTo(2.35f * side, 0.9f, 2.35f * side + 1.05f, -0.7f)
            }
        }
        dream = shape {
            moveTo(-1.1f, -1.3f)
            lineTo(1.1f, -1.3f)
            lineTo(-1.1f, 1.3f)
            lineTo(1.1f, 1.3f)
        }
        spines = shape {
            for ((x, y) in listOf(-1.4f to -5f, 1.3f to -4f, -1.2f to -1.8f, 1.4f to -0.6f, 0f to -6.6f, 0.2f to -2.9f)) {
                moveTo(x - 0.5f, y - 0.35f)
                lineTo(x + 0.5f, y + 0.35f)
                moveTo(x + 0.5f, y - 0.35f)
                lineTo(x - 0.5f, y + 0.35f)
            }
        }
    }

    override fun play(random: Random) = CatGame(random)

    override fun begun(game: Game) {
        visitor = null
        shake = 0f
    }

    override fun ended() {
        nextVisit = 7f
    }

    override fun poke(x: Float, y: Float) {
        val here = visitor
        if (here != null && here.met < 0f && here.out > 0.2f) {
            val nook = CatGame.NOOKS[here.nook]
            if (hypot(nook.x - x, nook.y - y) < CatGame.REACH + 2f) {
                here.met = here.age
                hearts(nook.x, nook.y - 5f, 5, HEART)
                feels += Feel.TAP
                purr = 0.7f
                return
            }
        }
        feels += Feel.TICK
        lamps = 0f
        puff(5)
        if (here == null) {
            val nook = CatGame.NOOKS.indices.minBy { hypot(CatGame.NOOKS[it].x - x, CatGame.NOOKS[it].y - y) }
            visitor = CatGame.Guest(nook, CatGame.Kind.CAT, visits++ % CatGame.COATS, 1.5f)
        }
    }

    /** From the chimney, a heart among the smoke. */
    private fun puff(count: Int) = repeat(count) { i ->
        val heart = i == 0
        sparks.add(
            if (heart) Sparks.Kind.HEART else Sparks.Kind.PUFF, 61.5f, 31f, 1.5f + Random.around(3f), -10f - 2.5f * i, 1.5f, if (heart) 3f else 1.7f,
            if (heart) HEART else Color.White, drag = 0.5f, late = 0.07f * i,
        )
    }

    override fun move(dt: Float) {
        lamps += (1f - lamps) * (1f - exp(-dt * 3.4f))
        shake *= exp(-dt * 6f)
        if (purr > 0f) {
            purr -= dt
            purring -= dt
            if (purring <= 0f) {
                purring = 0.05f
                feels += Feel.HUM
            }
        }
        visitor?.let {
            it.age += dt
            if (it.gone) visitor = null
        }
        if (game == null && visitor == null) {
            nextVisit -= dt
            if (nextVisit <= 0f) {
                // Now and then a pair of ears at the window.
                visitor = CatGame.Guest(4 + visits % 2, CatGame.Kind.CAT, visits++ % CatGame.COATS, 1.9f)
                nextVisit = 13f + 7f * abs(sin(time))
            }
        }
        for (n in game?.news.orEmpty()) when (n.what) {
            What.POINT -> {
                hearts(n.x, n.y - 5f, 4, HEART)
                feels += Feel.TAP
                purr = 0.4f
            }
            What.TREAT -> {
                hearts(n.x, n.y - 5f, 5, ink.c.gold)
                burst(n.x, n.y, 12, listOf(ink.c.gold, Color.White, ink.c.sun), speed = 40f, size = 1.2f, fall = 26f, kind = Sparks.Kind.STAR)
                feels += Feel.GOOD
            }
            What.OUCH -> {
                shake = 1f
                burst(n.x, n.y - 3f, 9, listOf(Color(0xFF7DB26A), Color(0xFFE7F3DD)), speed = 30f, size = 0.8f, fall = 60f)
                feels += Feel.BAD
            }
            else -> {}
        }
    }

    override fun DrawScope.paint() {
        val sway = sin(time * 0.9f) * 0.7f
        val tremble = shake * 1.6f * sin(time * 70f)
        at(tremble, 0f) {
            sun(76f, 26f, 6.5f, light)
            drawPath(far, ink.meadowFar)
            nook(0)
            tree(17f, 74f, 0.86f, sway + rustle(0), ink.meadow)
            drawPath(middle, ink.meadow)
            // Smoke
            for (i in 0 until 4) {
                val t = (time / 4.4f + i / 4f) % 1f
                disc(61.5f + 9f * t * t + 1.2f * sin(t * 7f), 32f - 20f * t, 1.5f + 3.1f * t, Color.White, (if (ink.dark) 0.34f else 0.8f) * (1f - t) * minOf(1f, t * 6f) * (1f - stage))
            }
            // Nothing of who hides behind the roof is seen under its eaves.
            within(0f, 0f, 100f, 48.6f) {
                nook(1)
                nook(2)
            }
            house()
            nook(3)
            tree(82f, 78f, 1.02f, -sway + rustle(3), ink.meadowNear)
            nook(6)
            nook(7)
            drawPath(near, ink.meadowNear)
            // The path to the door
            drawPath(lane, ink.paper, 0.55f)
            if (trace > 0f && stage < 1f) sleeper(trace * (1f - stage))
        }
    }

    /** The leaves move when someone is behind them. */
    private fun rustle(nook: Int): Float {
        val guest = guestAt(nook) ?: return 0f
        val moving = guest.out
        return if (moving > 0f && moving < 1f) 0.9f * sin(time * 38f) else 0f
    }

    private fun DrawScope.house() {
        box(59f, 32f, 5f, 13f, 0.8f, ink.lit(Color(0xFFB98B6B)))
        box(34f, 46f, 32f, 26f, 1.6f, ink.paper)
        drawPath(gable, roof)
        drawPath(gable, roof, style = Stroke(3f * u, join = StrokeJoin.Round))
        // Windows and door
        val shine = (0.88f + 0.12f * sin(time * 2.1f)) * (0.35f + 0.65f * lamps)
        for (i in 0..1) {
            val x = if (i == 0) 38f else 55.5f
            halo(x + 3.3f, 57f, lamplight, shine)
            box(x, 53.4f, 6.6f, 7.2f, 1.2f, lerp(ink.paper.darker(0.25f), ink.lamp, shine))
            val guest = guestAt(4 + i)
            if (guest != null) {
                within(x - 0.4f, 45f, x + 7f, 60.6f) { nook(4 + i) }
                // The paws on the sill
                val up = guest.out
                if (guest.kind != CatGame.Kind.CACTUS) for (side in PAIR) oval(x + 3.3f + side * 2f - 1f, 61.5f - 1.7f * up, 2f, 1.7f * up, ink.bright(coatOf(guest).fur))
            } else {
                line(x + 3.3f, 53.4f, x + 3.3f, 60.6f, 0.7f, ink.paper)
            }
        }
        val door = roof.darker(0.14f)
        box(46.6f, 60f, 6.8f, 12.4f, 3.2f, door)
        drawRect(door, Offset(46.6f * u, 66f * u), Size(6.8f * u, 6.4f * u))
        disc(51.8f, 67f, 0.6f, ink.lamp)
    }

    private fun guestAt(nook: Int): CatGame.Guest? = visitor?.takeIf { it.nook == nook } ?: (game as? CatGame)?.guests?.firstOrNull { it.nook == nook }

    private fun coatOf(guest: CatGame.Guest): Coat = if (guest.kind == CatGame.Kind.GOLD) gold else coats[guest.look]

    /** Who is peeking out of a nook, if there is anyone. */
    private fun DrawScope.nook(index: Int) {
        val guest = guestAt(index) ?: return
        val place = CatGame.NOOKS[index]
        val out = guest.out
        if (out <= 0f) return
        // Out with a little jump, and a wriggle when it is petted.
        val jump = if (guest.age < 0.42f && guest.met < 0f) 1.1f * sin((guest.age / 0.42f) * TURN / 2f) else 0f
        val petted = if (guest.met >= 0f) guest.age - guest.met else -1f
        val lean = if (petted >= 0f && guest.kind != CatGame.Kind.CACTUS) 9f * sin(petted * 30f) * (1f - petted / 0.6f).coerceAtLeast(0f) else 0f
        at(place.x, place.y + place.deep * (1f - out) - jump, place.tilt + lean, place.size) {
            when (guest.kind) {
                CatGame.Kind.CACTUS -> cactus()
                CatGame.Kind.GOLD -> {
                    halo(0f, 0f, goldLight, out)
                    cat(gold, petted >= 0f, tabby = false)
                }
                CatGame.Kind.CAT -> cat(coats[guest.look], petted >= 0f, tabby = guest.look == 0 || guest.look == 2)
            }
        }
    }

    private fun DrawScope.cat(coat: Coat, content: Boolean, tabby: Boolean) {
        val fur = ink.bright(coat.fur)
        val mark = ink.bright(coat.mark)
        val dark = Color(0xFF2A2430)
        drawPath(ears, fur)
        drawPath(inner, Color(0xFFF0A3A6))
        // The neck, down to where it hides
        box(-4f, 1f, 8f, 12f, 3f, fur)
        drawPath(head, fur)
        if (tabby) drawPath(stripes, mark, style = pen(0.8f))
        val soft = fur.lighter(0.45f)
        disc(-1.15f, 2.3f, 1.5f, soft)
        disc(1.15f, 2.3f, 1.5f, soft)
        if (content) {
            drawPath(happy, dark, style = pen(0.62f))
            disc(-3.9f, 1.9f, 0.95f, Color(0xFFF58F98), 0.6f)
            disc(3.9f, 1.9f, 0.95f, Color(0xFFF58F98), 0.6f)
        } else {
            val blink = if ((time * 0.7f) % 1f > 0.95f) 0.12f else 1f
            for (side in PAIR) {
                oval(side * 2.35f - 1.2f, -0.35f - 1.4f * blink, 2.4f, 2.8f * blink, ink.bright(coat.eye).lighter(if (coat.fur == coats[1].fur) 0.1f else 0.35f))
                oval(side * 2.35f - 0.62f, -0.35f - 1.15f * blink, 1.24f, 2.3f * blink, dark)
                if (blink == 1f) disc(side * 2.35f + 0.3f, -0.95f, 0.36f, Color.White)
            }
        }
        oval(-0.75f, 1.15f, 1.5f, 1.05f, Color(0xFFE77F88))
        drawPath(mouth, dark, style = pen(0.36f))
        val whisker = if (coat.fur == coats[1].fur) Color.White else dark
        for (side in PAIR) {
            line(side * 3.4f, 2f, side * 7f, 1.4f, 0.24f, whisker, 0.55f)
            line(side * 3.4f, 2.7f, side * 6.8f, 3.2f, 0.24f, whisker, 0.55f)
        }
    }

    private fun DrawScope.cactus() {
        val green = ink.bright(Color(0xFF5FA463))
        val shade = green.darker(0.16f)
        box(-6.2f, -2.6f, 4.4f, 2.6f, 1.3f, shade)
        box(-6.2f, -5.6f, 2.6f, 5.4f, 1.3f, shade)
        box(1.8f, -0.8f, 4.4f, 2.6f, 1.3f, shade)
        box(3.6f, -4.2f, 2.6f, 6f, 1.3f, shade)
        box(-3f, -8f, 6f, 21f, 3f, green)
        drawPath(spines, Color(0xFFEFF7E8), style = pen(0.34f))
        for (i in 0 until 5) {
            val a = TURN * i / 5f
            disc(0.8f * kotlin.math.cos(a), -8.4f + 0.8f * sin(a), 0.85f, Color(0xFFF2799A))
        }
        disc(0f, -8.4f, 0.6f, Color(0xFFFFE08A))
    }

    /** After so many cuddles it sleeps on the grass, until the day is over. */
    private fun DrawScope.sleeper(alpha: Float) {
        val fur = ink.bright(coats[0].fur)
        val mark = ink.bright(coats[0].mark)
        val breath = 0.95f + 0.05f * sin(time * 1.7f)
        at(28f, 86f, -4f) {
            oval(-7f, -0.9f, 14.5f, 2.2f, Color(0xFF06281C), 0.16f * alpha)
            at(0f, 0f, 0f, 1f, breath) {
                drawPath(loaf, fur, alpha)
                for (i in 0..2) line(-3.4f + 2.1f * i, -4.7f + 0.15f * i, -2.9f + 2.1f * i, -3f, 0.8f, mark, alpha)
            }
            drawPath(curl, mark, alpha, style = pen(1.8f))
            at(4.4f, -2.3f + 0.25f * sin(time * 1.7f), 8f, 0.66f) {
                drawPath(ears, fur, alpha)
                drawPath(inner, Color(0xFFF0A3A6), alpha)
                drawPath(head, fur, alpha)
                drawPath(stripes, mark, alpha, style = pen(0.9f))
                disc(-1.15f, 2.3f, 1.5f, fur.lighter(0.45f), alpha)
                disc(1.15f, 2.3f, 1.5f, fur.lighter(0.45f), alpha)
                drawPath(asleep, Color(0xFF2A2430), alpha, style = pen(0.7f))
                oval(-0.75f, 1.15f, 1.5f, 1.05f, Color(0xFFE77F88), alpha)
            }
            // It dreams
            for (i in 0..1) {
                val t = (time / 3.4f + i * 0.5f) % 1f
                at(8.5f + 3.5f * t + 0.7f * sin(t * 9f), -7.5f - 8f * t, 10f * sin(t * 5f), 0.55f + 0.45f * t) {
                    drawPath(dream, ink.paper, alpha * sin(t * TURN / 2f), style = pen(0.75f))
                }
            }
        }
    }

    private companion object {
        val HEART = Color(0xFFEE6C7E)
        val PAIR = floatArrayOf(-1f, 1f)
    }
}
