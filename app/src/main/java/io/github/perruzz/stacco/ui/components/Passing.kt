package io.github.perruzz.stacco.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.MotionDurationScale
import kotlinx.coroutines.delay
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
