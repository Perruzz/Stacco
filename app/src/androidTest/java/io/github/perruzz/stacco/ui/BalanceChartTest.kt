package io.github.perruzz.stacco.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.perruzz.stacco.domain.BankLedger
import io.github.perruzz.stacco.domain.BankTrend
import io.github.perruzz.stacco.ui.bank.BalanceChart
import io.github.perruzz.stacco.ui.bank.BalanceHero
import io.github.perruzz.stacco.ui.theme.StaccoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import kotlin.math.abs

/**
 * The cursor of the hour bank's chart, as drawn: under the finger wherever it goes, and gone from
 * there once the finger lifts. Places are shares of the width of the chart, from 0 to 1.
 */
@RunWith(AndroidJUnit4::class)
class BalanceChartTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    // The balance is low but on the last day: elsewhere only the cursor's line gets to the top of the chart.
    private val today = LocalDate.of(2026, 12, 16)
    private var trend by mutableStateOf(
        BankTrend(
            opening = 60,
            days = List(DAYS) { today.minusDays(DAYS - 1L - it) },
            balances = List(DAYS) { if (it == DAYS - 1) 600 else 60 + it },
        ),
    )
    private var looked by mutableStateOf<Int?>(null)

    private val chart get() = rule.onNodeWithTag("chart")

    private fun show() {
        rule.setContent {
            StaccoTheme(darkTheme = false) {
                // In a layer of its own, like every card of the screen.
                Box(Modifier.fillMaxWidth().background(Color.White).graphicsLayer {}.testTag("chart")) {
                    BalanceChart(trend, "This month", looked, onLook = { looked = it })
                }
            }
        }
        rule.waitForIdle()
    }

    /** A finger that comes down and rests on the chart: from then on it reads it. */
    private fun rest(x: Float) {
        chart.performTouchInput { down(Offset(width * x, centerY)) }
        rule.mainClock.advanceTimeBy(300)
    }

    private fun move(x: Float) = chart.performTouchInput { moveTo(Offset(width * x, centerY)) }

    /** Where the line of the cursor is, null without one: whatever is drawn along the top of the chart. */
    private fun cursor(): Float? {
        rule.waitForIdle()
        val pixels = chart.captureToImage().toPixelMap()
        val y = with(rule.density) { 3.dp.roundToPx() }
        val line = (0 until pixels.width).filter { pixels[it, y].green < 0.97f }
        return if (line.isEmpty()) null else (line.average().toFloat() + 0.5f) / pixels.width
    }

    /** It stops on the day nearest to the finger, so at most half a day away from it. */
    private fun assertCursorUnder(x: Float) {
        val at = cursor()
        assertNotNull("no cursor with the finger at $x", at)
        assertEquals("the cursor and the finger", x, at!!, 0.5f / DAYS)
    }

    @Test
    fun theCursorFollowsTheFinger() {
        show()
        assertNull(cursor())
        rest(0.2f)
        assertCursorUnder(0.2f)
        // On to the right, a day at a time and more, then back.
        for (x in listOf(0.24f, 0.3f, 0.55f, 0.8f, 0.4f)) {
            move(x)
            assertCursorUnder(x)
        }
    }

    @Test
    fun theCursorGlidesFromADayToAnother() {
        show()
        rest(0.3f)
        assertCursorUnder(0.3f)
        rule.mainClock.autoAdvance = false
        move(0.5f)
        rule.mainClock.advanceTimeBy(48)
        val onItsWay = cursor()!!
        assertTrue("on its way from 0.3 to 0.5: $onItsWay", onItsWay in 0.32f..0.48f)
        rule.mainClock.advanceTimeBy(500)
        assertCursorUnder(0.5f)
    }

    @Test
    fun onceTheFingerLiftsTheCursorFadesOnTheLastDayRead() {
        show()
        rest(0.2f)
        move(0.6f)
        assertCursorUnder(0.6f)
        rule.mainClock.autoAdvance = false
        chart.performTouchInput { up() }
        rule.mainClock.advanceTimeBy(80)
        assertCursorUnder(0.6f)
        rule.mainClock.advanceTimeBy(400)
        assertNull(cursor())
        assertNull(looked)
    }

    @Test
    fun theFirstDayOfAPeriodCanBeReadToo() {
        trend = BankTrend(opening = 0, days = listOf(LocalDate.of(2027, 1, 1)), balances = listOf(12))
        show()
        assertNull(cursor())
        // It is the only one there is: at the end of the line, wherever the finger comes down.
        for (x in listOf(0.2f, 0.7f)) {
            rest(x)
            assertEquals(0, looked)
            assertEquals(1f - with(rule.density) { 20.dp.toPx() } / chart.fetchSemanticsNode().size.width, cursor()!!, 0.01f)
            chart.performTouchInput { up() }
            rule.waitForIdle()
        }
    }

    @Test
    fun aYearIsReadToTheDay() {
        trend = BankTrend(opening = 60, days = List(366) { LocalDate.of(2028, 1, 1).plusDays(it.toLong()) }, balances = List(366) { if (it == 365) 600 else 60 + it % 40 })
        show()
        rest(0.1f)
        val seen = mutableSetOf<Int>()
        for (step in 10..90) {
            move(step / 100f)
            rule.waitForIdle()
            seen += looked!!
        }
        assertEquals("a day for every place of the finger", 81, seen.size)
        assertCursorUnder(0.9f)
    }

    @Test
    fun aNewShapeGrowsOutOfTheOneOnScreen() {
        val longer = BankTrend(
            opening = 0,
            days = List(91) { today.minusDays(90L - it) },
            balances = List(91) { if (it == 90) 600 else (it * 37 % 400) - 120 },
        )
        show()
        fun picture() = chart.captureToImage().toPixelMap().let { p -> IntArray((p.width / 6) * (p.height / 6)) { i -> (p[i % (p.width / 6) * 6, i / (p.width / 6) * 6].green * 255).toInt() } }
        fun between(a: IntArray, b: IntArray) = a.indices.sumOf { abs(a[it] - b[it]) }
        rule.mainClock.autoAdvance = false
        val frames = mutableListOf(picture())
        trend = longer
        repeat(30) {
            rule.mainClock.advanceTimeByFrame()
            frames += picture()
        }
        val steps = frames.zipWithNext { a, b -> between(a, b) }
        val whole = between(frames.first(), frames.last())
        assertTrue("the chart did not change", whole > 0)
        // The new shape used to show whole for a frame, before going back and setting off from the old one.
        assertTrue("a step of ${steps.max()} on a way of $whole: $steps", steps.max() < whole / 3)
    }

    @Test
    fun theDayUnderTheFingerIsNeverCut() {
        var day by mutableStateOf<Int?>(null)
        rule.setContent {
            StaccoTheme(darkTheme = false) { BalanceHero(BankLedger(600, 600, null, emptyList(), trend.days.zip(trend.balances)), trend, day) }
        }
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        for (next in listOf<Int?>(4, null, 12, 20)) {
            day = next
            repeat(12) {
                rule.mainClock.advanceTimeByFrame()
                val texts = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)).fetchSemanticsNodes()
                for (text in texts) {
                    val whole = text.boundsInRoot.width >= text.size.width - 1.5f
                    assertTrue("«${text.config[SemanticsProperties.Text]}» is cut: ${text.boundsInRoot} of ${text.size}", whole)
                }
            }
        }
    }

    private companion object {
        const val DAYS = 31
    }
}
