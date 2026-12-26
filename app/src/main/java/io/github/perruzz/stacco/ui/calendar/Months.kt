package io.github.perruzz.stacco.ui.calendar

import androidx.compose.animation.core.spring
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** Ten years of months on either side of the one the calendar is opened on. */
private const val PAGES = 241
private const val CENTER = 120

/** How the calendar goes to another month with its buttons: slowly enough to see it go by. */
private val MonthSpring = spring<Float>(dampingRatio = 1f, stiffness = 170f)

/** The months of the calendar, one a page, counted from the [first] it was opened on. */
@Stable
internal class Months(private val first: YearMonth, val pager: PagerState) {

    fun at(page: Int): YearMonth = first.plusMonths((page - CENTER).toLong())

    fun pageOf(month: YearMonth): Int = (CENTER + first.until(month, ChronoUnit.MONTHS)).coerceIn(0L, PAGES - 1L).toInt()

    /**
     * The month the calendar is going to, from the start: its name and its figures change as the grid
     * sets off, not half way, where the work they take would stop it. Read only by what shows it, so
     * that going to another month does not compose the whole screen again.
     */
    val going: State<YearMonth> = derivedStateOf { at(pager.targetPage) }

    suspend fun goTo(page: Int) = pager.animateScrollToPage(page, animationSpec = MonthSpring)
}

/**
 * The calendar opens on the month of [today] and follows it: left open past midnight on the last of the
 * month it goes on to the next one, unless someone was looking at another or is [busy] with its days.
 */
@Composable
internal fun rememberMonths(today: LocalDate, busy: Boolean): Months {
    // Kept together when the screen is made again: a page means nothing without the month it counts from.
    val first = rememberSaveable { YearMonth.from(today) }
    val pager = rememberPagerState(initialPage = CENTER) { PAGES }
    val months = remember(first, pager) { Months(first, pager) }
    val here = months.pageOf(YearMonth.from(today))
    var known by rememberSaveable { mutableIntStateOf(here) }
    LaunchedEffect(here) {
        val before = known
        known = here
        if (here != before && pager.settledPage == before && !busy) months.goTo(here)
    }
    return months
}
