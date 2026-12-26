package io.github.perruzz.stacco.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.perruzz.stacco.R
import io.github.perruzz.stacco.domain.DayRecord
import io.github.perruzz.stacco.domain.DayType
import io.github.perruzz.stacco.domain.StaccoData
import io.github.perruzz.stacco.domain.WorkCalendar
import io.github.perruzz.stacco.ui.calendar.DayInks
import io.github.perruzz.stacco.ui.calendar.MonthGrid
import io.github.perruzz.stacco.ui.calendar.Picks
import io.github.perruzz.stacco.ui.calendar.looksOf
import io.github.perruzz.stacco.ui.calendar.rememberDayFigures
import io.github.perruzz.stacco.ui.calendar.rememberDayMarks
import io.github.perruzz.stacco.ui.theme.LightColors
import io.github.perruzz.stacco.ui.theme.LightStaccoColors
import io.github.perruzz.stacco.ui.theme.StaccoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/** The days of a month, which are drawn and not composed: they still have to be touched, held, read and to move. */
@RunWith(AndroidJUnit4::class)
class MonthGridTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val res get() = rule.activity.resources
    private val december = YearMonth.of(2026, 12)
    private val today = LocalDate.of(2026, 12, 16)
    private fun hm(h: Int, m: Int = 0) = h * 60 + m
    private fun office(extra: Int) = DayRecord(entry = hm(8, 30), breakOut = hm(12, 30), breakIn = hm(13), exit = hm(17) + extra)

    private val month = StaccoData(
        onboardingDone = true,
        days = mapOf(
            "2026-12-01" to office(0),
            "2026-12-02" to office(32),
            "2026-12-03" to office(-20),
            "2026-12-21" to DayRecord(type = DayType.VACATION),
            "2026-12-22" to DayRecord(type = DayType.VACATION),
        ),
    )

    private var data by mutableStateOf(month)
    private var picked by mutableStateOf(emptySet<LocalDate>())
    private var facing by mutableStateOf(true)
    private var settled by mutableStateOf(true)
    private var opened: LocalDate? = null
    private var held: LocalDate? = null
    private var ranging = false
    private var reached: LocalDate? = null

    private fun show() = rule.setContent {
        StaccoTheme(darkTheme = false) {
            Box(Modifier.width(360.dp).testTag("month")) {
                MonthGrid(
                    month = december,
                    data = data,
                    calendar = remember(data) { WorkCalendar.from(data) },
                    today = today,
                    live = null,
                    firstDow = DayOfWeek.MONDAY,
                    picks = Picks(picked),
                    figures = rememberDayFigures(),
                    marks = rememberDayMarks(),
                    lands = false,
                    facing = { facing },
                    gone = { !settled },
                    clickLabel = "apri",
                    onDayClick = { opened = it },
                    onRangeStart = { held = it; ranging = true; picked = setOf(it) },
                    onRangeExtend = { reached = it },
                    onRangeEnd = { ranging = false },
                    isRanging = { ranging },
                )
            }
        }
    }

    private fun day(n: Int) = rule.onNode(SemanticsMatcher("day $n") { node ->
        node.config.getOrNull(SemanticsActions.OnClick) != null &&
            node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().any { said -> Regex("\\b$n\\b").find(said) != null && !Regex("\\d+ (minut|or[ae]|hour)").containsMatchIn(said.substringBefore(",")) }
    })

    @Test
    fun aDayIsTouchedWhereItIsDrawn() {
        show()
        day(16).performClick()
        assertEquals(today, opened)
        day(31).performClick()
        assertEquals(LocalDate.of(2026, 12, 31), opened)
        // Only the days of the month can be touched, one node each.
        assertEquals(31, rule.onAllNodes(hasClickAction()).fetchSemanticsNodes().size)
    }

    @Test
    fun aDayHeldAndDraggedPicksTheOthers() {
        show()
        val from = day(9).fetchSemanticsNode().boundsInRoot.center
        val to = day(17).fetchSemanticsNode().boundsInRoot.center
        rule.onNodeWithTag("month").performTouchInput {
            down(from)
            advanceEventTime(700)
            moveBy(Offset(1f, 1f))
        }
        rule.waitForIdle()
        assertEquals(LocalDate.of(2026, 12, 9), held)
        rule.onNodeWithTag("month").performTouchInput {
            moveTo(to)
            up()
        }
        rule.waitForIdle()
        assertEquals(LocalDate.of(2026, 12, 17), reached)
        assertFalse(ranging)
        assertNull("letting go is not a touch too", opened)
        rule.onNode(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true)).assertExists()
    }

    /** Below the last week there is nothing to pick: the days after it are out of sight. */
    @Test
    fun aFingerThatGoesOnUnderTheGridStopsAtItsLastDay() {
        show()
        val from = day(30).fetchSemanticsNode().boundsInRoot
        rule.onNodeWithTag("month").performTouchInput {
            down(from.center)
            advanceEventTime(700)
            moveBy(Offset(1f, 1f))
        }
        rule.waitForIdle()
        rule.onNodeWithTag("month").performTouchInput {
            moveTo(Offset(width - 5f, from.bottom + from.height * 1.6f))
            up()
        }
        rule.waitForIdle()
        assertEquals(LocalDate.of(2027, 1, 3), reached)
    }

    @Test
    fun talkBackReadsTheWholeDayOnceTheMonthIsStill() {
        show()
        rule.waitUntil(5_000) { rule.onAllNodes(hasContentDescription(res.getString(R.string.type_vacation), substring = true)).fetchSemanticsNodes().size == 2 }
        val minutes = res.getQuantityString(R.plurals.a11y_minutes, 32, 32)
        rule.onNode(hasContentDescription(minutes, substring = true)).assertExists()
        rule.onNode(hasContentDescription(res.getString(R.string.relative_today), substring = true)).assertExists()
    }

    /** How much of the ring of [n] is drawn, by the points of its circle in the colour of a day at the office. */
    private fun drawn(n: Int): Int {
        val picture = rule.onNodeWithTag("month").captureToImage().asAndroidBitmap()
        val cell = day(n).fetchSemanticsNode().boundsInRoot
        val origin = rule.onNodeWithTag("month").fetchSemanticsNode().boundsInRoot
        val ink = LightStaccoColors.office.toArgb()
        var count = 0
        for (x in cell.left.toInt() until cell.right.toInt()) for (y in cell.top.toInt() until cell.bottom.toInt()) {
            val c = picture.getPixel((x - origin.left).toInt().coerceIn(0, picture.width - 1), (y - origin.top).toInt().coerceIn(0, picture.height - 1))
            if (c == ink) count++
        }
        return count
    }

    /** Coming to rest, the month used to draw its rings all over again: they stopped, then set off a second time. */
    @Test
    fun theRingsDoNotStartAgainWhenTheMonthComesToRest() {
        rule.mainClock.autoAdvance = false
        facing = false
        settled = false
        show()
        rule.mainClock.advanceTimeBy(500)
        assertEquals("out of sight they wait", 0, drawn(1))
        // Half way through the swipe it is the one in front, and later it comes to rest.
        facing = true
        rule.mainClock.advanceTimeBy(700)
        val before = drawn(1)
        settled = true
        rule.mainClock.advanceTimeBy(100)
        val after = drawn(1)
        assertTrue("stopped at $before, then $after", after > before)
        // The whole of it takes a second and eight tenths from when it came in front, not from its rest.
        rule.mainClock.advanceTimeBy(1_100)
        val end = drawn(1)
        rule.mainClock.advanceTimeBy(1_500)
        assertEquals(drawn(1), end)
        // Gone and back, it draws them again.
        facing = false
        settled = false
        rule.mainClock.advanceTimeBy(100)
        assertEquals(0, drawn(1))
    }

    @Test
    fun aDayThatChangesMovesFromWhatItWas() {
        show()
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        val x = day(23).fetchSemanticsNode().boundsInRoot
        val origin = rule.onNodeWithTag("month").fetchSemanticsNode().boundsInRoot
        fun colour() = rule.onNodeWithTag("month").captureToImage().asAndroidBitmap().getPixel((x.left - origin.left + 12).toInt(), (x.center.y - origin.top).toInt())
        val none = colour()
        data = month.copy(days = month.days + ("2026-12-23" to DayRecord(type = DayType.VACATION)))
        rule.mainClock.advanceTimeBy(100)
        val half = colour()
        rule.mainClock.advanceTimeBy(1_500)
        val whole = colour()
        assertEquals(LightStaccoColors.vacationContainer.toArgb(), whole)
        assertTrue("it jumped to its new colour", half != whole && half != none)
    }

    @Test
    fun theLooksSayWhatTheDaysAre() {
        val looks = looksOf(december, month, WorkCalendar.from(month), today, null, DayOfWeek.MONDAY, DayInks(LightStaccoColors, LightColors, dark = false)).associateBy { it.date.dayOfMonth to it.inMonth }
        assertEquals(35, looks.size)
        val even = looks.getValue(1 to true)
        assertEquals(1f, even.share)
        assertEquals(0f, even.turns, 0f)
        assertEquals("±0", even.note)
        val long = looks.getValue(2 to true)
        assertEquals(32 / 60f, long.turns, 0.001f)
        assertEquals("+32m", long.note)
        assertTrue(looks.getValue(3 to true).turns < 0f)
        // Two days of vacation are one ribbon.
        val first = looks.getValue(21 to true)
        val second = looks.getValue(22 to true)
        assertTrue(first.joinsAfter && !first.joinsBefore && second.joinsBefore && !second.joinsAfter)
        assertNull(first.share)
        // Christmas, a weekend and a day still to come.
        assertNotNull(looks.getValue(25 to true).mark)
        assertTrue(looks.getValue(19 to true).let { it.share == null && it.fill == Color.Transparent && it.mark == null })
        assertEquals(0f, looks.getValue(30 to true).share)
        assertTrue(looks.getValue(16 to true).isToday)
        // The end of November, faded.
        assertFalse(looks.getValue(30 to false).inMonth)
    }
}
