package io.github.perruzz.stacco.ui.components

import io.github.perruzz.stacco.ui.util.Fmt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Which character of a number rolls into which when it changes. */
class RollingPlacesTest {

    /** The characters of [a] and [b] that hold the same place, as "ab" pairs from the left. */
    private fun meet(a: String, b: String): List<String> {
        val there = placesOf(b).withIndex().associate { (i, place) -> place to b[i] }
        return placesOf(a).withIndex().mapNotNull { (i, place) -> there[place]?.let { "${a[i]}$it" } }
    }

    @Test
    fun `hours stand with hours and minutes with minutes`() {
        // The countdown turning into what an exit now would mean.
        assertEquals(listOf("11", "hh", "  ", "22", "96", "mm"), meet("1h 29m 53s", "\u22121h 26m"))
        assertEquals(listOf("21", "hh", "  ", "00", "95", "mm"), meet("12h 09m", "1h 05m"))
        // A lone "45m" and "1h": nothing in common, one goes and the other comes.
        assertEquals(emptyList<String>(), meet("45m", "1h"))
        assertEquals(listOf("+\u2212", "31", "22", "mm"), meet("+32m", "\u221212m"))
    }

    @Test
    fun `anything else is a counter, from the right`() {
        assertEquals(listOf("90", ":0", "5:", "90").size, meet("9:59", "10:00").size)
        assertEquals(listOf("88", "22"), meet("82", "82"))
        assertEquals(listOf("90"), meet("9", "10"))
        assertEquals(listOf("11", "55", "::", "33", "78"), meet("15:37", "15:38"))
        // Words with the same letters as the units are words all the same.
        assertEquals(listOf(4, 3, 2, 1, 0), placesOf("3 smh").toList())
    }

    @Test
    fun `places always go down from left to right`() {
        val texts = (-700..700 step 7).flatMap { listOf(Fmt.duration(it), Fmt.duration(it, signed = true), Fmt.time(it), Fmt.compact(it), Fmt.offset(it)) } +
            (0..90_000 step 977).flatMap { listOf(Fmt.countdownUnits(it), "+" + Fmt.countdownUnits(it)) } + listOf("", "\u2014", "3 giorni", "120h", "300h 59m")
        for (text in texts) {
            val places = placesOf(text)
            assertEquals(text.length, places.size)
            assertTrue("\"$text\" ${places.toList()}", places.toList().zipWithNext().all { (a, b) -> a > b })
        }
    }
}
