package io.github.perruzz.stacco.ui.scene

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.math.exp
import kotlin.math.sin

/**
 * What the little games remember: the best of each, and what has been played today. On the phone and
 * nowhere else, apart from the days and the hours, which they never touch.
 */
internal interface PlayBook {
    fun best(scene: Scene): Int

    /** What the last game of today left in its scene, null without one. */
    fun today(scene: Scene): Int?
    fun keep(scene: Scene, score: Int, keepsake: Int)

    /** Whether a game was ever played: who knows does not need to be told. */
    val known: Boolean
}

internal class SavedPlayBook(context: Context) : PlayBook {
    private val app = context.applicationContext
    private val saved: SharedPreferences by lazy { app.getSharedPreferences("play", Context.MODE_PRIVATE) }

    override fun best(scene: Scene): Int = saved.getInt("best_${scene.name}", 0)

    override fun today(scene: Scene): Int? =
        if (saved.getString("day_${scene.name}", null) == LocalDate.now().toString()) saved.getInt("left_${scene.name}", 0) else null

    override fun keep(scene: Scene, score: Int, keepsake: Int) = saved.edit {
        putInt("best_${scene.name}", maxOf(score, best(scene)))
        putInt("left_${scene.name}", keepsake)
        putString("day_${scene.name}", LocalDate.now().toString())
    }

    override val known: Boolean get() = Scene.entries.any { saved.contains("day_${it.name}") }
}

/**
 * A scene and its hidden game. A touch and the scene answers; held for a moment, the ring around it fills
 * and the game begins, with the finger still down.
 */
@Stable
internal class Play(val scene: Scene, private val book: PlayBook) {
    val toy = toyOf(scene)

    enum class Phase { REST, READY, ON, OVER }

    /** What the scene asks for while its game goes on, when it is not the same all along. */
    enum class Cue { HOW, IN, HOLD_ON, OUT, DONE }

    var phase by mutableStateOf(Phase.REST)
        private set
    var score by mutableIntStateOf(0)
        private set
    var best by mutableIntStateOf(0)
        private set
    var record by mutableStateOf(false)
        private set
    var cue by mutableStateOf(Cue.HOW)
        private set

    /** The round of a game that has some, and what it takes to pass it. */
    var round by mutableIntStateOf(0)
        private set
    var goal by mutableIntStateOf(0)
        private set

    /** After a touch, to who has never held it: and if you hold it? */
    var asks by mutableStateOf(false)
        private set

    val playing: Boolean get() = phase != Phase.REST

    /** Goes up at every frame: what is drawn follows it. */
    var frame by mutableLongStateOf(0L)
        private set

    /** How full the ring is seen, the lap over it, and the light it gives off once a game is over. */
    var ring = 0f
        private set
    var lap = 0f
        private set
    var flash = 0f
        private set

    /** From 0 to 1 and back, twice a second. */
    var beat = 0f
        private set
    private var beating = 0f

    /** How much larger the window is while one plays, from 0 to 1. */
    val swell: Float get() = toy.stage

    private var known = false
    private var pressing = false
    private var held = 0f
    private var ready = 0f
    private var after = 0f
    private var asked = 0f
    private var left = 0f

    /** The animations of the phone are turned off: the scene stands still, and only a game moves it. */
    var calm = false

    /** Whether it has to go on all the same: someone has a finger on it. */
    val busy: Boolean get() = pressing || playing || held > 0f || toy.stage > 0f

    suspend fun recall() {
        val (most, knows, today) = withContext(Dispatchers.IO) { Triple(book.best(scene), book.known, book.today(scene)) }
        best = maxOf(best, most)
        known = known || knows
        // Not over a game already begun.
        if (today == null || playing) return
        left = 1f
        toy.keepsake = today
        toy.trace = 1f
    }

    // --- The finger -----------------------------------------------------------------------------

    fun touch() {
        pressing = true
    }

    /** The page has taken the finger to scroll, or it has gone. */
    fun letGo() {
        pressing = false
    }

    fun tap(x: Float, y: Float) {
        pressing = false
        if (!calm) toy.poke(x, y)
        if (!known) {
            asks = true
            asked = 0f
        }
    }

    fun press(x: Float, y: Float) {
        if (phase == Phase.OVER) {
            // Again: not with the finger that was still playing.
            if (after > 0.9f) begin()
        } else {
            toy.game?.press(x, y)
        }
    }

    fun drag(dx: Float, dy: Float) {
        if (phase != Phase.OVER) toy.game?.drag(dx, dy)
    }

    fun release() {
        pressing = false
        toy.game?.release()
    }

    // --- The game -------------------------------------------------------------------------------

    fun begin() {
        val game = toy.begin()
        // The finger that began it is already playing. From here on it is the game's: stopped with the finger
        // still down, it does not begin again.
        if (pressing) game.press(50f, 50f)
        pressing = false
        known = true
        phase = Phase.READY
        ready = READY
        score = 0
        record = false
        asks = false
        held = 0f
        cue = Cue.HOW
        round = 0
        goal = (game as? ChainGame)?.goal ?: 0
        toy.feels += Feel.GOOD
    }

    fun stop() {
        if (!playing) return
        if (toy.game != null) toy.end()
        phase = Phase.REST
    }

    private fun finish(game: Game) {
        val nothing = game is BreathGame && !game.done || game is ChainGame && game.stage == ChainGame.Stage.AIM
        if (nothing) return stop()
        after = 0f
        flash = 1f
        phase = Phase.OVER
        cue = Cue.DONE
        // A breath is not a race, and the first try is a best one only if it was not a poor one.
        record = game !is BreathGame && score > best && (best > 0 || score >= 5)
        best = maxOf(best, score)
        known = true
        left = 1f
        toy.feels += Feel.GOOD
        book.keep(scene, score, toy.keepsake)
    }

    /** Time that goes by with nothing moving. */
    fun wait(dt: Float) {
        if (!asks) return
        asked += dt
        if (asked > ASKS) asks = false
    }

    fun step(dt: Float) {
        if (phase == Phase.REST) {
            held = if (pressing) held + dt / HOLD else (held - dt * 5f).coerceAtLeast(0f)
            if (held >= 1f) begin()
        }
        wait(dt)
        val game = toy.game
        if (phase == Phase.READY) {
            ready -= dt
            if (ready <= 0f) phase = Phase.ON
        } else if (phase == Phase.ON && game != null) {
            game.step(dt)
        }
        toy.step(dt)
        if (game != null) {
            if (score != game.score) score = game.score
            if (game is BreathGame) cue = cueOf(game)
            if (game is ChainGame && round != game.round) {
                round = game.round
                goal = game.goal
            }
            game.news.clear()
            if (phase == Phase.ON && game.over) finish(game)
        }
        if (phase == Phase.OVER) {
            after += dt
            if (after > LINGER && toy.game != null) toy.end()
            if (after > STAY) phase = Phase.REST
        }
        // What the game has left shows once the scene is back to itself.
        if (toy.game == null && toy.trace < left) toy.trace = (toy.trace + dt * 0.8f).coerceAtMost(left)

        flash = (flash - dt / 1.1f).coerceAtLeast(0f)
        beating += dt
        beat = 0.5f + 0.5f * sin(beating * 2f * TURN)
        val to = when {
            phase == Phase.REST -> held.coerceAtMost(1f).let { it * it * (3f - 2f * it) }
            phase == Phase.OVER || game == null -> 0f
            phase == Phase.READY -> if (game is ChainGame || game is BreathGame) 0f else 1f
            else -> game.ring
        }
        // It follows the finger at once, and the game softly.
        ring += (to - ring) * (1f - exp(-dt * if (phase == Phase.REST) 30f else 11f))
        lap += (((game as? ChainGame)?.lap ?: 0f) - lap) * (1f - exp(-dt * 9f))
        frame++
    }

    private fun cueOf(game: BreathGame): Cue = when {
        game.over -> Cue.DONE
        game.held -> if (game.breath < 1f) Cue.IN else Cue.HOLD_ON
        game.breath > 0f -> Cue.OUT
        else -> Cue.HOW
    }

    companion object {
        /** How long to hold it, in seconds. */
        const val HOLD = 0.55f

        /** From the start of a game to when its time begins to run. */
        const val READY = 1f

        /** How long the scene of a game stays after it is over, and its result. */
        const val LINGER = 1.6f
        const val STAY = 6f
        private const val ASKS = 4f
    }
}

@Composable
internal fun rememberPlay(scene: Scene): Play {
    val context = LocalContext.current
    val play = remember(scene) { Play(scene, SavedPlayBook(context)) }
    LaunchedEffect(play) { play.recall() }
    return play
}
