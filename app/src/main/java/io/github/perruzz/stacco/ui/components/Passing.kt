package io.github.perruzz.stacco.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.MotionDurationScale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlin.coroutines.coroutineContext

private class Kept<T>(var value: T)

/**
 * [value] for as long as it is [current], then the last one it was. What an animation takes away stays on
 * the screen for a moment after the data it spoke of has changed: an exit taken back would read "check
 * the times" as it goes, a timer just stopped would read zero.
 */
@Composable
internal fun <T> lastWhile(current: Boolean, value: T): T {
    val kept = remember { Kept(value) }
    if (current) kept.value = value
    return kept.value
}

/**
 * Waits for one's turn in a row of movements. With the animations of the phone turned off there is no
 * row, and nothing is late.
 */
internal suspend fun waitTurn(millis: Long) {
    if (coroutineContext[MotionDurationScale]?.scaleFactor != 0f) delay(millis)
}

/**
 * What [value] was, until a few [frames] after it has changed. When a whole page follows something that
 * moves, each part of it takes its turn: all in the same frame they would be late, and what moves would
 * stop for them.
 */
@Composable
internal fun <T> inTurn(value: State<T>, frames: Int): T {
    // Not read here, or the change itself would already compose this part once for nothing.
    var shown by remember(value) { mutableStateOf(Snapshot.withoutReadObservation { value.value }) }
    LaunchedEffect(value) {
        snapshotFlow { value.value }.collectLatest { now ->
            repeat(frames) { withFrameNanos { } }
            shown = now
        }
    }
    return shown
}
