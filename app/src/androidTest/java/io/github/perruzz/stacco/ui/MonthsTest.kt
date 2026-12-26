package io.github.perruzz.stacco.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.perruzz.stacco.ui.calendar.Months
import io.github.perruzz.stacco.ui.calendar.rememberMonths
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.YearMonth

/** The calendar left open past midnight on the last of the month, and made again half way. */
@RunWith(AndroidJUnit4::class)
class MonthsTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val december = YearMonth.of(2026, 12)
    private val january = YearMonth.of(2027, 1)
    private var today by mutableStateOf(LocalDate.of(2026, 12, 31))
    private var busy by mutableStateOf(false)
    private lateinit var months: Months

    private val restoration by lazy { StateRestorationTester(rule) }

    private fun show() = restoration.setContent {
        months = rememberMonths(today, busy)
        HorizontalPager(months.pager, Modifier.fillMaxWidth().height(40.dp)) { Text("${months.at(it)}") }
    }

    private val shown: YearMonth get() = rule.runOnIdle { months.at(months.pager.settledPage) }

    private fun goTo(month: YearMonth) {
        rule.runOnIdle { CoroutineScope(Dispatchers.Main).launch { months.pager.scrollToPage(months.pageOf(month)) } }
        rule.waitForIdle()
    }

    @Test
    fun theMonthOfTodayComesWithItsFirstDay() {
        show()
        assertEquals(december, shown)
        today = LocalDate.of(2027, 1, 1)
        assertEquals(january, shown)
        // And the way back to today leads there.
        goTo(YearMonth.of(2026, 8))
        assertEquals(january, months.at(months.pageOf(YearMonth.from(today))))
    }

    @Test
    fun whoLooksAtAnotherMonthOrPicksDaysIsLeftThere() {
        show()
        goTo(YearMonth.of(2026, 10))
        today = LocalDate.of(2027, 1, 1)
        assertEquals(YearMonth.of(2026, 10), shown)
        goTo(january)
        busy = true
        today = LocalDate.of(2027, 2, 1)
        assertEquals(january, shown)
    }

    @Test
    fun madeAgainItStaysOnItsMonth() {
        show()
        goTo(YearMonth.of(2026, 11))
        restoration.emulateSavedInstanceStateRestore()
        assertEquals(YearMonth.of(2026, 11), shown)
        // Put away in December, brought back in January.
        goTo(december)
        rule.mainClock.autoAdvance = false
        today = LocalDate.of(2027, 1, 1)
        restoration.emulateSavedInstanceStateRestore()
        rule.mainClock.autoAdvance = true
        assertEquals(january, shown)
    }
}
