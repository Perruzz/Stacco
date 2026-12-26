package io.github.perruzz.stacco.ui.scene

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.random.Random

/** The little games of the days off, played by who never misses, by who is a little late and by nobody at all. */
class GamesTest {

    private val dt = 1f / 60f

    /** Plays [game] to its end; [hand] is called at every frame. */
    private fun <G : Game> play(game: G, most: Float = 120f, frame: Float = dt, hand: (G) -> Unit = {}): G {
        var t = 0f
        while (!game.over && t < most) {
            hand(game)
            game.step(frame)
            game.news.clear()
            t += frame
        }
        assertTrue("it never ends", game.over)
        return game
    }

    // --- The dolphin ----------------------------------------------------------------------------

    /** The finger goes down and up as in the rhythm of the game, [late] seconds after. */
    private fun dolphin(seed: Int, late: Float = 0f, frame: Float = dt): DolphinGame {
        var down = false
        return play(DolphinGame(Random(seed)), frame = frame) { game ->
            val now = game.clock - late
            val hold = game.rhythm.any { (from, to) -> now >= from && now < to }
            if (hold != down) if (hold) game.press(50f, 50f) else game.release()
            down = hold
        }
    }

    private val DolphinGame.most: Int get() = prizes.sumOf { if (it.kind == DolphinGame.Kind.GOLD) 3 else 1 } + prizes.map { it.leap }.distinct().size * 2

    @Test
    fun `a dolphin that dives in time takes everything on its way`() {
        for (seed in 1..12) {
            val game = dolphin(seed, frame = 1f / 120f)
            assertTrue("seed $seed: ${game.score} of ${game.most}", game.score >= game.most * 0.9f)
            assertTrue("seed $seed: ${game.prizes.size} to take", game.prizes.size in 40..100)
        }
    }

    @Test
    fun `a tenth of a second late it still takes a good part, and asleep nearly nothing`() {
        for (seed in 1..12) {
            val late = dolphin(seed, late = 0.1f)
            assertTrue("seed $seed: late ${late.score} of ${late.most}", late.score >= late.most * 0.5f)
            val asleep = play(DolphinGame(Random(seed)))
            assertTrue("seed $seed: asleep ${asleep.score} of ${asleep.most}", asleep.score <= asleep.most * 0.1f)
        }
    }

    @Test
    fun `no star is on top of another`() {
        for (seed in 1..40) {
            val prizes = DolphinGame(Random(seed)).prizes
            for ((one, next) in prizes.filter { it.kind != DolphinGame.Kind.GOLD }.zipWithNext()) {
                val apart = hypot((next.at - one.at) * DolphinGame.SPEED, next.y - one.y)
                assertTrue("seed $seed at ${one.at}: $apart", apart > 5.5f)
            }
        }
    }

    @Test
    fun `whatever the finger does the dolphin stays in the window`() {
        for (seed in 1..20) {
            val random = Random(seed)
            var down = false
            play(DolphinGame(random)) { game ->
                if (random.nextFloat() < 0.05f) {
                    down = !down
                    if (down) game.press(0f, 0f) else game.release()
                }
                assertTrue("seed $seed at ${game.clock}: ${game.y}", game.y in 0f..95f)
            }
        }
        // Not even with a finger that never lifts.
        play(DolphinGame(Random(1)).also { it.press(0f, 0f) }) { assertTrue("${it.y}", it.y in 50f..95f) }
    }

    // --- The train ------------------------------------------------------------------------------

    /** Goes until the sign is as far as it takes to stop, [error] units too late or too soon. */
    private fun train(seed: Int, error: Float): TrainGame {
        return play(TrainGame(Random(seed))) { game ->
            val away = game.station.sign - game.way
            val waiting = game.speed == 0f && abs(away) < TrainGame.REACH && game.station.travellers.any { !it.aboard }
            if (!waiting && (away < -TrainGame.REACH || away + error > TrainGame.braking(game.speed) + game.speed * dt || game.station.travellers.none { !it.aboard })) game.press(0f, 0f) else game.release()
        }
    }

    @Test
    fun `who brakes in time stops at the sign and leaves nobody behind`() {
        for (seed in 1..10) {
            val game = train(seed, error = 0f)
            assertTrue("seed $seed: ${game.score}", game.score in 28..60)
        }
        val game = TrainGame(Random(3))
        var stopped = false
        while (!stopped) {
            if (game.station.sign - game.way > TrainGame.braking(game.speed) + game.speed * dt) game.press(0f, 0f) else game.release()
            game.step(dt)
            stopped = game.news.any { it.what == What.STOP }
            game.news.clear()
        }
        assertTrue("${game.way - game.station.sign}", abs(game.way - game.station.sign) < TrainGame.SPOT)
    }

    @Test
    fun `stopping far from the sign costs time, not the game`() {
        for (seed in 1..10) {
            val good = train(seed, 0f).score
            val poor = train(seed, 15f).score
            assertTrue("seed $seed: $poor against $good", poor in good / 3 until good)
        }
    }

    @Test
    fun `a train that never stops takes nobody, and one that never leaves neither`() {
        assertEquals(0, play(TrainGame(Random(1)).also { it.press(0f, 0f) }).score)
        assertEquals(0, play(TrainGame(Random(1))).score)
    }

    // --- The cat --------------------------------------------------------------------------------

    /** Touches who has been out for [after] seconds, cactus or not. */
    private fun cats(seed: Int, after: Float, wary: Boolean = true): CatGame {
        return play(CatGame(Random(seed))) { game ->
            val guest = game.guests.firstOrNull { it.met < 0f && it.age >= after && (!wary || it.kind != CatGame.Kind.CACTUS) } ?: return@play
            CatGame.NOOKS[guest.nook].let { game.press(it.x, it.y) }
        }
    }

    @Test
    fun `quick hands pet nearly every cat, slow ones fewer`() {
        for (seed in 1..12) {
            val quick = cats(seed, 0.35f).score
            val slow = cats(seed, 1.1f).score
            assertTrue("seed $seed: quick $quick", quick in 24..70)
            assertTrue("seed $seed: slow $slow, quick $quick", slow in 3 until quick)
        }
    }

    @Test
    fun `a cactus stings, but never below zero`() {
        var stung = false
        for (seed in 1..12) {
            val random = Random(seed)
            val game = CatGame(random)
            while (!game.over) {
                val before = game.score
                val cactus = game.guests.firstOrNull { it.kind == CatGame.Kind.CACTUS && it.met < 0f && it.out > 0.5f }
                cactus?.let { CatGame.NOOKS[it.nook].let { nook -> game.press(nook.x, nook.y) } }
                if (cactus != null && cactus.met >= 0f) {
                    assertEquals(maxOf(0, before - 1), game.score)
                    stung = true
                }
                game.step(dt)
            }
            assertEquals(0, game.score)
        }
        assertTrue("no cactus in twelve games", stung)
    }

    @Test
    fun `the hiding places are apart enough to be told by a finger`() {
        val nooks = CatGame.NOOKS
        for (i in nooks.indices) for (j in 0 until i) {
            val d = hypot(nooks[i].x - nooks[j].x, nooks[i].y - nooks[j].y)
            assertTrue("$i and $j are $d apart", d > 14f)
        }
        // And all inside the window.
        for (nook in nooks) assertTrue(hypot(nook.x - 50f, nook.y - 50f) < 44f)
    }

    // --- The tea --------------------------------------------------------------------------------

    @Test
    fun `a few slow breaths and the tea is ready`() {
        val game = play(BreathGame()) { if (it.breath == 0f) it.press(0f, 0f) else if (it.breath == 1f) it.release() }
        assertTrue(game.done)
        assertEquals(BreathGame.BREATHS, game.score)
        assertTrue("${game.clock} seconds", game.clock in 30f..45f)
        assertEquals(1f, game.ring, 0.001f)
    }

    @Test
    fun `who breathes in again a little early has breathed all the same, who pants has not`() {
        val early = play(BreathGame()) { if (it.breath < 0.25f) it.press(0f, 0f) else if (it.breath > 0.95f) it.release() }
        assertTrue(early.done)
        var since = 0f
        val panting = BreathGame()
        while (since < 30f) {
            if (since % 1f < 0.5f) panting.press(0f, 0f) else panting.release()
            panting.step(dt)
            since += dt
        }
        assertEquals(0, panting.score)
    }

    @Test
    fun `a cup nobody breathes over goes back to wait`() {
        val game = play(BreathGame())
        assertFalse(game.done)
        assertTrue(game.clock > 10f)
    }

    // --- The lanterns ---------------------------------------------------------------------------

    private fun lanterns(seed: Int, thinking: Boolean): ChainGame {
        val random = Random(seed)
        return play(ChainGame(random), most = 200f) { game ->
            if (game.stage != ChainGame.Stage.AIM || game.since < 0.4f) return@play
            if (!thinking) return@play game.press(50f + random.around(28f), 44f + random.around(22f))
            // Where the most are about to be, with others near them.
            val then = game.lanterns.map { it.x + it.vx * 0.6f to it.y + it.vy * 0.6f }
            val (x, y) = (18..82 step 6).flatMap { x -> (14..74 step 6).map { x.toFloat() to it.toFloat() } }
                .filter { (x, y) -> hypot(x - 50f, y - 50f) < 44f }
                .maxBy { (x, y) -> then.filter { hypot(it.first - x, it.second - y) < 16f }.sumOf { a -> 1.0 + 0.35 * then.count { b -> a != b && hypot(a.first - b.first, a.second - b.second) < 16f } } }
            game.press(x, y)
        }
    }

    @Test
    fun `who chooses where goes further than who does not`() {
        val chosen = (1..60).map { lanterns(it, thinking = true) }
        val random = (1..60).map { lanterns(it, thinking = false) }
        val median = { games: List<ChainGame> -> games.map { it.score }.sorted()[games.size / 2] }
        assertTrue("${median(chosen)} against ${median(random)}", median(chosen) > 2 * median(random))
        // The first skies are for everyone who looks, the last one is not for all.
        assertTrue("past the first: ${chosen.count { it.round > 0 || it.won }}", chosen.count { it.round > 0 || it.won } >= 55)
        assertTrue("to the end: ${chosen.count { it.won }}", chosen.count { it.won } in 6..45)
    }

    @Test
    fun `there is one rocket for each sky`() {
        val game = ChainGame(Random(4))
        game.press(50f, 40f)
        assertEquals("not before the lanterns are up", 0, game.lanterns.count { !it.counts })
        while (game.stage != ChainGame.Stage.AIM) game.step(dt)
        game.press(50f, 40f)
        game.press(30f, 40f)
        assertEquals(1, game.lanterns.count { !it.counts })
    }

    @Test
    fun `the first sky has a second chance, the others have not`() {
        // Nothing in reach: a rocket where there is no lantern.
        fun miss(game: ChainGame) {
            while (game.stage != ChainGame.Stage.AIM) game.step(dt)
            val (x, y) = (14..86 step 4).flatMap { x -> (12..74 step 4).map { x.toFloat() to it.toFloat() } }
                .maxBy { (x, y) -> game.lanterns.minOf { hypot(it.x + it.vx * 0.8f - x, it.y + it.vy * 0.8f - y) } }
            game.press(x, y)
            while (!game.over && game.stage == ChainGame.Stage.CHAIN) game.step(dt)
        }
        var tried = 0
        for (seed in 1..30) {
            val game = ChainGame(Random(seed))
            miss(game)
            if (game.caught >= game.goal) continue
            assertFalse("seed $seed: over at once", game.over)
            miss(game)
            if (game.round == 0 && game.caught < game.goal) {
                assertTrue("seed $seed: a third chance", game.over)
                tried++
            }
        }
        assertTrue("never missed twice", tried > 0)
    }

    @Test
    fun `the lanterns stay in the sky`() {
        val game = ChainGame(Random(9))
        repeat(1200) {
            game.step(dt)
            for (one in game.lanterns) assertTrue("${one.x}, ${one.y}", hypot(one.x - 50f, one.y - 50f) < 46f && one.y < 78f)
        }
    }

    // --- The butterfly --------------------------------------------------------------------------

    /** Goes to the nearest open bud with a finger that makes [speed] hundredths of the window a second. */
    private fun butterfly(seed: Int, speed: Float): ButterflyGame {
        return play(ButterflyGame(Random(seed))) { game ->
            val bud = game.buds.filter { it.met < 0f && it.age > 0.25f }.minByOrNull { ButterflyGame.SPOTS[it.spot].let { s -> hypot(s.x - game.x, s.y - game.y) } } ?: return@play
            val spot = ButterflyGame.SPOTS[bud.spot]
            val away = hypot(spot.x - game.x, spot.y - game.y)
            val step = min(away, speed * dt)
            if (away > 0.5f) game.drag((spot.x - game.x) / away * step, (spot.y - game.y) / away * step)
        }
    }

    @Test
    fun `a lively finger brings the meadow into bloom, a lazy one less`() {
        for (seed in 1..12) {
            val lively = butterfly(seed, 90f).score
            val lazy = butterfly(seed, 26f).score
            assertTrue("seed $seed: lively $lively", lively in 25..75)
            assertTrue("seed $seed: lazy $lazy, lively $lively", lazy in 5 until lively)
        }
    }

    @Test
    fun `the butterfly and its flowers are always in the window`() {
        for (spot in ButterflyGame.SPOTS) assertTrue("${spot.x}, ${spot.y}", hypot(spot.x - 50f, spot.y - 50f) < 45f)
        val random = Random(2)
        play(ButterflyGame(random)) { game ->
            game.drag(random.around(30f), random.around(30f))
            assertTrue("${game.x}, ${game.y}", hypot(game.x - 50f, game.y - 50f) < 49f)
        }
        // Every flower can be reached.
        for (spot in ButterflyGame.SPOTS) assertTrue(hypot(spot.x - 50f, spot.y - 50f) < 42f + ButterflyGame.NEAR - 1f)
    }

    // --- All of them ----------------------------------------------------------------------------

    @Test
    fun `a late frame changes nothing that matters`() {
        // Half the frames, each twice as long: the same game.
        val one = DolphinGame(Random(5))
        val two = DolphinGame(Random(5))
        repeat(600) { i ->
            if (i % 60 == 0) { one.press(0f, 0f); two.press(0f, 0f) }
            if (i % 60 == 24) { one.release(); two.release() }
            one.step(dt)
            if (i % 2 == 1) two.step(dt * 2f)
        }
        assertEquals(one.y, two.y, 2.5f)
        assertEquals(one.score, two.score)
    }

    @Test
    fun `the ring of a game goes from full to empty as its time goes by`() {
        for (game in listOf(DolphinGame(Random(1)), TrainGame(Random(1)), CatGame(Random(1)), ButterflyGame(Random(1)))) {
            assertEquals(1f, game.ring, 0.01f)
            var last = 1f
            while (!game.over) {
                game.step(dt)
                assertTrue(game.ring <= last + 0.0001f)
                last = game.ring
            }
            assertEquals(0f, game.ring, 0.01f)
            assertTrue("${game.javaClass.simpleName} lasts ${game.clock}", game.clock in 25f..50f)
        }
    }
}
