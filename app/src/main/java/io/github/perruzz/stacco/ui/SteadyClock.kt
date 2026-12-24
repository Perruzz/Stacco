package io.github.perruzz.stacco.ui

import android.view.View
import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.runtime.Recomposer
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.AndroidUiDispatcher
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import androidx.lifecycle.Lifecycle

/** The longest step an animation takes from a frame to the next: two frames at 60 a second. */
internal const val LONGEST_STEP_NANOS = 34_000_000L

/**
 * The clock of the animations, which waits for a frame that is late. An animation moves by the time gone
 * by since its last frame: if what comes in under it takes a tenth of a second to be composed, a card that
 * leaves in two tenths finds itself half gone at once, and one a little slower is not seen leaving at
 * all. Here a late frame counts as one: the movement holds, then takes all of its steps.
 */
internal class SteadyClock(private val frames: MonotonicFrameClock) : MonotonicFrameClock {
    private var seen = 0L
    private var time = 0L

    override suspend fun <R> withFrameNanos(onFrame: (frameTimeNanos: Long) -> R): R = frames.withFrameNanos { now ->
        onFrame(at(now))
    }

    /** The time the animations read in the frame of [now]. */
    internal fun at(now: Long): Long {
        time += (now - seen).coerceIn(0L, LONGEST_STEP_NANOS)
        seen = now
        return time
    }
}

/** What composes the window of [root], its dialogs and its sheets, with the animations on a [SteadyClock]. */
@OptIn(ExperimentalComposeUiApi::class)
internal fun steadyRecomposer(root: View, lifecycle: Lifecycle): Recomposer {
    val main = AndroidUiDispatcher.Main
    val frames = main[MonotonicFrameClock] ?: return root.createLifecycleAwareWindowRecomposer(lifecycle = lifecycle)
    return root.createLifecycleAwareWindowRecomposer(main + SteadyClock(frames), lifecycle)
}
