package io.github.perruzz.stacco.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** The line of a day: along its ring, then outside it for what the hour bank gets or loses. */
class DayLineTest {

    /** The opening of a ring of the calendar. */
    private val open = ringOpening(radius = 16.2f, stroke = 2.6f)

    /** A day of eight hours that ended [minutes] past them, or short of them. */
    private fun day(minutes: Int, drawn: Float = 1f) = dayLine(share = minOf(1f, 1f + minutes / 480f), turns = lapTurns(minutes), drawn = drawn, open = open)

    @Test
    fun `a minute short is enough to keep the ring open`() {
        assertEquals(1f, day(0).ring)
        assertEquals(0f, day(0).lap)
        assertEquals(1f, day(1).ring)
        // One minute of 480 is less than a degree, and the ends of the line are nine wide.
        assertEquals(1f - open, day(-1).ring, 0.0001f)
        assertTrue("an opening of ${open * 360f} degrees", open * 360f in 14f..20f)
    }

    @Test
    fun `a long gap is as wide as what is missing`() {
        assertEquals(0.875f, day(-60).ring, 0.0001f)
        assertEquals(0.5f, day(-240).ring, 0.0001f)
    }

    @Test
    fun `minutes more and minutes less go as far, one way and the other`() {
        for (minutes in listOf(1, 2, 10, 32, 60, 95, 120, 400)) {
            assertTrue(day(minutes).lap > 0f)
            assertEquals("$minutes", day(minutes).lap, -day(-minutes).lap, 0.0001f)
        }
    }

    @Test
    fun `it draws the ring first and only then what is outside it`() {
        for (minutes in listOf(-90, -2, 2, 90)) {
            val whole = day(minutes)
            var last = 0f
            for (step in 0..100) {
                val now = day(minutes, step / 100f)
                val length = now.ring + abs(now.lap)
                assertTrue("$minutes at $step%: from $last to $length", length >= last)
                if (now.lap != 0f) assertEquals("$minutes at $step%", whole.ring, now.ring, 0.0001f)
                last = length
            }
            assertEquals(whole.ring + abs(whole.lap), last, 0.0001f)
        }
    }

    @Test
    fun `it spills over from a closed ring only`() {
        assertEquals(0f, dayLine(share = 0.9f, turns = 0.5f, drawn = 1f, open = open).lap)
        assertEquals(0.5f, dayLine(share = 1f, turns = 0.5f, drawn = 1f, open = open).lap, 0.0001f)
    }

    @Test
    fun `a day put right by hand opens little by little`() {
        // From even to two minutes short, as the springs take it there.
        val steps = (0..40).map { i -> (i / 40f).let { dayLine(share = 1f - it * 2f / 480f, turns = -it * 2f / 60f, drawn = 1f, open = open).ring } }
        for ((a, b) in steps.zipWithNext()) assertTrue("from $a to $b", a >= b && a - b < open / 8f)
    }
}
