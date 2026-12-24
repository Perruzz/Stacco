package io.github.perruzz.stacco.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.perruzz.stacco.ui.components.DayRing
import io.github.perruzz.stacco.ui.components.RingHead
import io.github.perruzz.stacco.ui.components.bankLap
import io.github.perruzz.stacco.ui.components.lapTurns
import io.github.perruzz.stacco.ui.theme.StaccoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The lap around a day of the calendar, at its real size: a minute, half an hour and two hours more
 * than due must not look the same, nor as many less, as they did when the ring just closed.
 */
@RunWith(AndroidJUnit4::class)
class BankLapTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var minutes by mutableIntStateOf(0)

    /** The day of [of] minutes more, or less, in black and red on white. */
    private fun pixels(of: Int): PixelMap {
        minutes = of
        rule.waitForIdle()
        return rule.onNodeWithTag("day").captureToImage().toPixelMap()
    }

    private fun PixelMap.count(ink: (Color) -> Boolean, within: (Int) -> Boolean = { true }) =
        (0 until height).sumOf { y -> (0 until width).count { x -> within(x) && ink(this[x, y]) } }

    @Test
    fun aMinuteAndAnHourDoNotLookTheSame() {
        rule.setContent {
            Canvas(Modifier.size(46.dp).background(Color.White).testTag("day")) {
                bankLap(center, inner = 18.2.dp.toPx(), line = 1.5.dp.toPx(), broad = 2.6.dp.toPx(), turns = lapTurns(minutes), gained = Color.Black, missing = Color.Red)
            }
        }
        val black = { c: Color -> c.red < 0.5f }
        val red = { c: Color -> c.red > 0.5f && c.green < 0.5f }
        assertEquals("nothing on a day that is even", 0, pixels(0).let { it.count(black) + it.count(red) })
        val dp = rule.density.density
        for ((sign, ink, other) in listOf(Triple(1, black, red), Triple(-1, red, black))) {
            val dot = pixels(sign).count(ink)
            assertTrue("a minute already shows: $dot px", dot > 3 * dp * dp)
            assertEquals("in its own colour", 0, pixels(sign * 20).count(other))
            val steps = listOf(1, 2, 5, 10, 20, 32, 45, 60, 75, 90, 120).map { it * sign to pixels(it * sign).count(ink) }
            for ((a, b) in steps.zipWithNext()) {
                // Some more of line for every step, and a couple of dp of it from five minutes on.
                assertTrue("${a.first} (${a.second} px) and ${b.first} (${b.second} px) look the same", b.second - a.second > (if (b.first * sign > 5) 2f else 0.4f) * dp * dp)
            }
            assertEquals("after two hours it is full", pixels(120 * sign).count(ink), pixels(400 * sign).count(ink))
        }
        // One way and the other from twelve o'clock, but for the round end that begins there.
        val cap = 2 * dp
        pixels(20).let { p -> assertEquals("minutes more go to the right", 0, p.count(black) { it < p.width / 2f - cap }) }
        pixels(-20).let { p -> assertEquals("minutes less go to the left", 0, p.count(red) { it > p.width / 2f + cap }) }
    }

    @Test
    fun aRingAMinuteShortIsNotClosed() {
        rule.setContent {
            StaccoTheme(darkTheme = false) {
                // The ring of the day's sheet, on a day of eight hours.
                DayRing(
                    progress = minOf(1f, 1f + minutes / 480f),
                    lap = lapTurns(minutes),
                    colors = listOf(Color.Black, Color.Black),
                    trackColor = Color.White,
                    thickness = 5.dp,
                    inset = 7.dp,
                    flowing = false,
                    head = RingHead.NONE,
                    modifier = Modifier.size(70.dp).background(Color.White).testTag("day"),
                ) {}
            }
        }
        /** The widest stretch of the ring with nothing in it, in degrees. */
        fun gap(of: Int): Int {
            val p = pixels(of)
            val radius = with(rule.density) { 28.dp.toPx() }
            val open = (-180 until 180).map { degree ->
                val a = (degree - 90) * PI / 180
                p[(p.width / 2f + radius * cos(a)).roundToInt(), (p.height / 2f + radius * sin(a)).roundToInt()].red > 0.5f
            }
            var widest = 0
            var run = 0
            for (o in open) {
                run = if (o) run + 1 else 0
                widest = maxOf(widest, run)
            }
            return widest
        }
        assertEquals("a day that is even is closed", 0, gap(0))
        assertEquals("and so is a longer one", 0, gap(20))
        assertTrue("a minute short leaves it open by ${gap(-1)} degrees", gap(-1) >= 6)
        assertTrue("an hour short leaves it open by ${gap(-60)} degrees", gap(-60) in 30..45)
    }
}
