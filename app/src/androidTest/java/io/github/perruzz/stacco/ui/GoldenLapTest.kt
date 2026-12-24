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
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.perruzz.stacco.ui.components.goldenLap
import io.github.perruzz.stacco.ui.components.goldenTurns
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The golden lap around a day of the calendar, at its real size: a minute, half an hour and two
 * hours more than due must not look the same, as they did when the ring just closed.
 */
@RunWith(AndroidJUnit4::class)
class GoldenLapTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun aMinuteAndAnHourDoNotLookTheSame() {
        var minutes by mutableIntStateOf(0)
        rule.setContent {
            Canvas(Modifier.size(46.dp).background(Color.White).testTag("day")) {
                goldenLap(center, inner = 18.2.dp.toPx(), line = 1.5.dp.toPx(), broad = 2.6.dp.toPx(), turns = goldenTurns(minutes), color = Color.Black)
            }
        }
        fun ink(of: Int): Int {
            minutes = of
            rule.waitForIdle()
            val pixels = rule.onNodeWithTag("day").captureToImage().toPixelMap()
            return (0 until pixels.height).sumOf { y -> (0 until pixels.width).count { x -> pixels[x, y].red < 0.5f } }
        }
        assertEquals("nothing on a day that is even", 0, ink(0))
        assertEquals("nor on a short one", 0, ink(-20))
        val dot = ink(1)
        val dp = rule.density.density
        assertTrue("a minute already shows: $dot px", dot > 3 * dp * dp)
        val steps = listOf(1, 5, 10, 20, 32, 45, 60, 75, 90, 120).map { it to ink(it) }
        for ((a, b) in steps.zipWithNext()) {
            // At least a couple of dp more of line for every step.
            assertTrue("+${a.first} (${a.second} px) and +${b.first} (${b.second} px) look the same", b.second - a.second > 2 * dp * dp)
        }
        assertEquals("after two hours it is full", ink(120), ink(400))
    }
}
