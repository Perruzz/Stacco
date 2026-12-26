package io.github.perruzz.stacco.ui.scene

import kotlin.math.PI
import kotlin.math.min

internal const val TURN = 2f * PI.toFloat()

/** The longest step a game takes at once: a late frame is made of several. */
private const val STEP = 1f / 120f

/**
 * One of the little games behind the scenes of the days off. It counts in seconds and in hundredths of the
 * window, from the top left, and draws nothing: what happens in it can be tried without a screen.
 */
internal abstract class Game {
    /** Seconds played. */
    var clock = 0f
        private set

    var score = 0
        protected set

    var over = false
        protected set

    /** How much of the ring around the window is full, from 0 to 1. */
    abstract val ring: Float

    /** What has happened since the last look, for who draws it. */
    val news = ArrayList<News>()

    protected fun tell(what: What, x: Float = 0f, y: Float = 0f, count: Int = 1) {
        news += News(what, x, y, count)
    }

    fun step(dt: Float) {
        var left = dt
        while (left > 0f && !over) {
            val step = min(left, STEP)
            clock += step
            left -= step
            advance(step)
        }
    }

    protected abstract fun advance(dt: Float)

    /** A finger comes down at a point, moves and goes. */
    open fun press(x: Float, y: Float) {}
    open fun drag(dx: Float, dy: Float) {}
    open fun release() {}
}

/** Something that happened in a game, where, and how much of it. */
internal class News(val what: What, val x: Float, val y: Float, val count: Int)

internal enum class What {
    /** A point, a good one, one that took some skill. */
    POINT, TREAT, PERFECT,

    /** Something to touch lightly, something that went wrong. */
    TICK, OUCH,

    /** In and out of the water, a train that stops, a wave goodbye. */
    SPLASH, STOP, MISSED,

    /** A lantern that goes off, a round won, the great finale. */
    BLAST, ROUND, FINALE,

    /** A breath taken all the way in, and one let go. */
    FULL, BREATH,
}

/** From [a] to [b] as [t] goes from 0 to 1. */
internal fun mix(a: Float, b: Float, t: Float): Float = a + (b - a) * t

/** 0 until [from], 1 from [to] on, softly in between. */
internal fun smooth(from: Float, to: Float, x: Float): Float {
    val t = ((x - from) / (to - from)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}
