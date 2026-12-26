package io.github.perruzz.stacco.ui.components

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.layout.onVisibilityChanged
import kotlinx.coroutines.delay
import kotlin.coroutines.coroutineContext

/** Ambient motion moves about 20 times a second: a few pixels a step, too slowly to see them. */
private const val AMBIENT_STEP_MS = 50L

/**
 * One heartbeat for everything that moves slowly by itself: the mist and the stars, the sun on the
 * ring, the morphing badges. The scenes of a day off are for looking at, and have a life of their own at
 * every frame (see ui/scene/Porthole.kt).
 *
 * Each of them used to run its own endless animation, at every frame of the display (120 a second
 * on a phone). Sharing a clock that beats 20 times a second, they all move in the same few
 * frames, and with nothing to move ([users] at 0) a still screen is not redrawn at all. The clock
 * stops with the system's animations turned off and with the app in the background.
 */
@Stable
class AmbientClock internal constructor() {
    /** Seconds since the clock was created, not counting the time it stood still. */
    internal val time = mutableFloatStateOf(0f)
    internal var users by mutableIntStateOf(0)
}

private val LocalAmbientClock = staticCompositionLocalOf<AmbientClock?> { null }

/** Runs the heartbeat for [content]. Without it (UI tests, previews) ambient motion stands still. */
@Composable
fun ProvideAmbientClock(content: @Composable () -> Unit) {
    val clock = remember { AmbientClock() }
    val running = clock.users > 0
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        // The time of the wall, not of the frames: these are too far apart for the clock of the
        // animations, which counts a long wait as a late frame (see SteadyClock).
        fun millis() = System.nanoTime() / 1_000_000
        var last = withInfiniteAnimationFrameMillis { millis() }
        while (true) {
            val now = withInfiniteAnimationFrameMillis { millis() }
            // The system's animation speed: 0 when animations are turned off.
            val speed = coroutineContext[MotionDurationScale]?.scaleFactor?.let { if (it > 0f) 1f / it else 0f } ?: 1f
            clock.time.floatValue += ((now - last) * speed / 1000f).coerceAtMost(0.25f)
            last = now
            delay(AMBIENT_STEP_MS)
        }
    }
    CompositionLocalProvider(LocalAmbientClock provides clock, content = content)
}

/**
 * The ambient time in seconds, to be read in the draw phase. While [active] is false it holds its
 * last value and does not keep the clock running.
 */
@Composable
fun rememberAmbientTime(active: Boolean = true): State<Float> {
    val clock = LocalAmbientClock.current
    val still = remember(clock, active) { mutableFloatStateOf(clock?.let { c -> Snapshot.withoutReadObservation { c.time.floatValue } } ?: 0f) }
    if (clock == null) return still
    DisposableEffect(clock, active) {
        if (active) clock.users++
        onDispose { if (active) clock.users-- }
    }
    return if (active) clock.time else still
}

/** Ambient time for something further down a page: it only runs while [Watched.modifier] is on screen. */
@Stable
class Watched internal constructor(val time: State<Float>, val modifier: Modifier)

@Composable
fun rememberWatchedAmbientTime(): Watched {
    var onScreen by remember { mutableStateOf(false) }
    val time = rememberAmbientTime(onScreen)
    return Watched(time, Modifier.onVisibilityChanged(minFractionVisible = 0.01f) { onScreen = it })
}
