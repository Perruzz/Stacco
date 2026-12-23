package io.github.perruzz.stacco.ui.components

import androidx.compose.ui.graphics.Color
import io.github.perruzz.stacco.ui.util.Fmt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** The numbers engraved on the bezel and the stretches of the ring around it. */
class DialGeometryTest {

    @Test
    fun `the number under the pointer is the minutes the dial is turned by`() {
        for (offset in -180..60 step 5) {
            // The mark that is at 12 o'clock: a turn is thirty minutes, a mark every five.
            val index = Math.floorMod(-offset / 5, 6)
            assertEquals("turned by $offset", offset, bezelNumber(index, offset))
        }
    }

    @Test
    fun `at rest the bezel reads zero at the top, five each way and fifteen below`() {
        assertEquals(listOf(0, -5, -10), (0..2).map { bezelNumber(it, 0) })
        assertEquals(15, abs(bezelNumber(3, 0)))
        assertEquals(listOf(10, 5), (4..5).map { bezelNumber(it, 0) })
    }

    @Test
    fun `a mark changes its number only on the far side`() {
        for (index in 0 until 6) for (offset in -180 until 60) {
            val now = bezelNumber(index, offset)
            // Never more than half a turn from the pointer.
            assertTrue("mark $index at $offset: $now", abs(now - offset) <= 15)
            if (bezelNumber(index, offset + 1) != now) assertTrue(abs(now - offset) >= 14)
        }
    }

    private val sand = Color(0xFFD0954A)
    private val cap = 0.006f

    @Test
    fun `without a break the arc is one`() {
        assertEquals(listOf(Stretch(0f, 0.4f, null)), stretches(0.4f, emptyList(), cap))
    }

    @Test
    fun `a break splits the arc in three with a gap at both ends`() {
        val arcs = stretches(0.9f, listOf(RingSpan(0.45f, 0.51f, sand)), cap)
        assertEquals(listOf(null, sand, null), arcs.map { it.color })
        assertEquals(0f, arcs.first().from)
        assertEquals(0.9f, arcs.last().to)
        // More than two caps between neighbours: they never touch.
        arcs.zipWithNext { a, b -> assertTrue("${a.to} -> ${b.from}", b.from - a.to > 2 * cap) }
        assertTrue(arcs.all { it.to > it.from })
    }

    @Test
    fun `a break under way ends at the head`() {
        val arcs = stretches(0.5f, listOf(RingSpan(0.45f, 0.5f, sand)), cap)
        assertEquals(sand, arcs.last().color)
        assertEquals(0.5f, arcs.last().to)
    }

    @Test
    fun `a break of a minute is not drawn, and one still to come neither`() {
        assertEquals(1, stretches(0.9f, listOf(RingSpan(0.45f, 0.452f, sand)), cap).size)
        assertEquals(1, stretches(0.3f, listOf(RingSpan(0.45f, 0.51f, sand)), cap).size)
    }

    @Test
    fun `the countdown spells its units`() {
        assertEquals("1h 29m 58s", Fmt.countdownUnits(3600 + 29 * 60 + 58))
        assertEquals("1h 05m 08s", Fmt.countdownUnits(-(3600 + 5 * 60 + 8)))
        assertEquals("29m 08s", Fmt.countdownUnits(29 * 60 + 8))
        assertEquals("0m 00s", Fmt.countdownUnits(0))
    }
}
