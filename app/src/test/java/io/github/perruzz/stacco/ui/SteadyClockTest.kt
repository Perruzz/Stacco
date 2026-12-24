package io.github.perruzz.stacco.ui

import androidx.compose.runtime.MonotonicFrameClock
import org.junit.Assert.assertEquals
import org.junit.Test

/** The time the animations go by: a frame that comes late does not eat the ones after it. */
class SteadyClockTest {

    private val frames = object : MonotonicFrameClock {
        override suspend fun <R> withFrameNanos(onFrame: (frameTimeNanos: Long) -> R): R = onFrame(0L)
    }
    private val clock = SteadyClock(frames)
    private fun ms(value: Long) = value * 1_000_000

    @Test
    fun `on time it goes with the frames`() {
        val start = clock.at(ms(5_000))
        // 120 and 60 frames a second, one frame skipped, and twice in the same frame.
        assertEquals(ms(8), clock.at(ms(5_008)) - start)
        assertEquals(ms(24), clock.at(ms(5_024)) - start)
        assertEquals(ms(57), clock.at(ms(5_057)) - start)
        assertEquals(ms(57), clock.at(ms(5_057)) - start)
    }

    @Test
    fun `a late frame counts as one and the rest of the movement is still to come`() {
        val start = clock.at(ms(5_000))
        // The page under a dialog that closes takes 170 ms to be composed: of its 180 ms, 34 are gone.
        assertEquals(LONGEST_STEP_NANOS, clock.at(ms(5_170)) - start)
        assertEquals(LONGEST_STEP_NANOS + ms(16), clock.at(ms(5_186)) - start)
    }

    @Test
    fun `it never goes back`() {
        val start = clock.at(ms(5_000))
        assertEquals(start, clock.at(ms(4_000)))
    }
}
