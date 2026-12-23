package io.github.perruzz.stacco.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

/** The sky behind the app: text readable on it at any hour of the year, and the right light at the right time. */
class SkyTest {

    private val rome = ZoneId.of("Europe/Rome")
    private val days = listOf(LocalDate.of(2026, 6, 21), LocalDate.of(2026, 9, 23), LocalDate.of(2026, 12, 21), LocalDate.of(2026, 3, 29))

    private fun contrast(a: Color, b: Color): Float {
        val (light, dark) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (light + 0.05f) / (dark + 0.05f)
    }

    /** Every colour text can sit on at [hour]: each part of the sky, under the glow or not, bare or through a card. */
    private fun grounds(hour: Float, date: LocalDate, dark: Boolean): List<Color> {
        val sky = skyAt(hour, sunTimes(date, rome), dark)
        val card = (if (dark) DarkStaccoColors else LightStaccoColors).card
        val bare = listOf(sky.top, sky.middle, sky.horizon)
        val lit = bare.map { sky.glow.copy(alpha = glowStrength(dark)).compositeOver(it) }
        return bare + lit + (bare + lit).map { card.compositeOver(it) }
    }

    private fun worst(ink: Color, dark: Boolean): Pair<Float, String> = days.flatMap { date ->
        (0 until 96).flatMap { quarter ->
            val hour = quarter / 4f
            grounds(hour, date, dark).map { contrast(ink, it) to "$date $hour on ${it.red},${it.green},${it.blue}" }
        }
    }.minBy { it.first }

    @Test
    fun `text can be read on the sky at any hour, in both themes`() {
        for (dark in listOf(false, true)) {
            val scheme = if (dark) DarkColors else LightColors
            val theme = if (dark) "dark" else "light"
            val (body, where) = worst(scheme.onSurface, dark)
            assertTrue("$theme, main text: $body at $where", body >= 7f)
            val (small, there) = worst(scheme.onSurfaceVariant, dark)
            assertTrue("$theme, small text: $small at $there", small >= 4.5f)
        }
    }

    @Test
    fun `the seasons are right`() {
        // Rome, from the almanac: 7:31-16:40 on 16 December, 5:35-20:49 on 21 June (summer time).
        val winter = sunTimes(LocalDate.of(2026, 12, 16), rome)
        assertEquals(7.52f, winter.sunrise, 0.35f)
        assertEquals(16.67f, winter.sunset, 0.35f)
        val summer = sunTimes(LocalDate.of(2026, 6, 21), rome)
        assertEquals(5.58f, summer.sunrise, 0.35f)
        assertEquals(20.82f, summer.sunset, 0.35f)
        // An exit at 17:07 is after dark in December and in full light in June.
        assertTrue(winter.isNight(17.12f))
        assertTrue(!summer.isNight(17.12f))
    }

    @Test
    fun `south of the equator December is summer`() {
        val saoPaulo = ZoneId.of("America/Sao_Paulo")
        val december = sunTimes(LocalDate.of(2026, 12, 21), saoPaulo)
        val june = sunTimes(LocalDate.of(2026, 6, 21), saoPaulo)
        assertTrue(december.sunset - december.sunrise > june.sunset - june.sunrise)
    }

    @Test
    fun `the light changes without jumps, midnight included`() {
        for (dark in listOf(false, true)) for (date in days) {
            val sun = sunTimes(date, rome)
            val minutes = (0..1440).map { skyAt(it / 60f, sun, dark) }
            for ((a, b) in minutes.zipWithNext()) {
                for ((x, y) in listOf(a.top to b.top, a.middle to b.middle, a.horizon to b.horizon, a.glow to b.glow)) {
                    val step = maxOf(abs(x.red - y.red), abs(x.green - y.green), abs(x.blue - y.blue))
                    assertTrue("a step of $step in a minute on $date", step < 0.03f)
                }
            }
            assertEquals(minutes.first(), minutes.last())
        }
    }

    @Test
    fun `any hour is a time of the day`() {
        val sun = sunTimes(LocalDate.of(2026, 12, 16), rome)
        // A night shift counts its minutes past 24 hours; the opening starts from the hours before.
        assertEquals(skyAt(2.5f, sun, true), skyAt(26.5f, sun, true))
        assertEquals(skyAt(22f, sun, true), skyAt(-2f, sun, true))
    }

    @Test
    fun `the sun goes from sunrise to sunset and the moon does the rest`() {
        val sun = SunTimes(6f, 18f)
        assertEquals(0f, sun.dayFraction(6f)!!, 0.001f)
        assertEquals(0.5f, sun.dayFraction(12f)!!, 0.001f)
        assertNull(sun.dayFraction(20f))
        assertNull(sun.nightFraction(12f))
        assertEquals(0.5f, sun.nightFraction(0f)!!, 0.001f)
        assertEquals(0.25f, sun.nightFraction(21f)!!, 0.001f)
        assertEquals(0.75f, sun.nightFraction(3f)!!, 0.001f)
    }
}
