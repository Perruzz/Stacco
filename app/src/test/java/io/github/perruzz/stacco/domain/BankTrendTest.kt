package io.github.perruzz.stacco.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** The days on the chart of the hour bank: those of the period at whose end the positive hours expire. */
class BankTrendTest {

    private val rules = BankSettings(positiveExpiry = ExpiryPeriod.QUARTERLY)

    private fun d(s: String) = LocalDate.parse(s)
    private fun set(date: String, minutes: Int) = BankAdjustment(1, date, AdjustmentKind.SET_BALANCE, minutes)

    private fun trend(
        today: String,
        deltas: List<Pair<LocalDate, Int>>,
        adjustments: List<BankAdjustment> = emptyList(),
        rules: BankSettings = this.rules,
    ): BankTrend = BankCalculator.compute(deltas, adjustments, rules, d(today)).trend(rules.positiveExpiry)

    /** Three hours made in September, then twenty minutes a day in the first days of October. */
    private val autumn = listOf(d("2026-09-10") to 120, d("2026-09-30") to 60, d("2026-10-01") to 20, d("2026-10-02") to 20, d("2026-12-23") to -5)

    @Test
    fun `with hours that expire every quarter it goes from the first of October to today`() {
        val t = trend("2026-12-24", autumn)
        assertEquals(d("2026-10-01"), t.days.first())
        assertEquals(d("2026-12-24"), t.days.last())
        assertEquals(85, t.days.size)
        // The three hours of September expired with it: October sets off from nothing.
        assertEquals(0, t.opening)
        assertEquals(listOf(0, 20, 40, 40), t.points.take(4))
        assertEquals(35, t.balances.last())
    }

    @Test
    fun `on the first of January it starts again from zero`() {
        val eve = trend("2026-12-31", autumn)
        assertEquals(92, eve.days.size)
        assertEquals(35, eve.balances.last())
        val newYear = trend("2027-01-01", autumn)
        assertFalse(newYear.empty)
        assertEquals(listOf(d("2027-01-01")), newYear.days)
        assertEquals(listOf(0, 0), newYear.points)
        assertEquals(listOf(0, 0, 0, 15), trend("2027-01-03", autumn + (d("2027-01-03") to 15)).points)
    }

    @Test
    fun `the first day follows the rule of the company`() {
        val since = mapOf(
            ExpiryPeriod.MONTHLY to "2026-12-01",
            ExpiryPeriod.BIMONTHLY to "2026-11-01",
            ExpiryPeriod.QUARTERLY to "2026-10-01",
            ExpiryPeriod.FOUR_MONTHLY to "2026-09-01",
            ExpiryPeriod.SEMIANNUAL to "2026-07-01",
            ExpiryPeriod.ANNUAL to "2026-01-01",
            // Hours that never expire: the last twelve months.
            ExpiryPeriod.NEVER to "2025-12-25",
        )
        assertEquals(ExpiryPeriod.entries.toSet(), since.keys)
        for ((expiry, first) in since) {
            val t = trend("2026-12-24", listOf(d("2024-03-01") to 30) + autumn, rules = rules.copy(positiveExpiry = expiry))
            assertEquals("$expiry", d(first), t.days.first())
            assertEquals("$expiry", d("2026-12-24"), t.days.last())
            assertEquals("$expiry", if (expiry == ExpiryPeriod.NEVER) 30 else 0, t.opening)
        }
    }

    @Test
    fun `a debt that is carried over is where the new period sets off from`() {
        val owing = listOf(d("2026-09-29") to -45, d("2026-10-01") to 10)
        assertEquals(listOf(-45, -35), trend("2026-10-01", owing, rules = rules.copy(resetNegativeAtMonthEnd = false)).points)
        assertEquals(listOf(-45, -35), trend("2026-10-01", owing, rules = rules.copy(negativeMustBeRecovered = false)).points)
        assertEquals(listOf(0, 10), trend("2026-10-01", owing).points)
    }

    @Test
    fun `whoever starts half way sees their own days, from the balance they had`() {
        val t = trend("2026-12-24", listOf(d("2026-11-14") to 15), listOf(set("2026-11-14", 300)))
        assertEquals(d("2026-11-14"), t.days.first())
        // The five hours were there already: they are not made in a day.
        assertEquals(300, t.opening)
        assertEquals(315, t.balances.first())
        assertEquals(300, t.before(0))
        assertEquals(315, t.before(1))
    }

    @Test
    fun `a balance put right inside the period is a step on its day`() {
        val t = trend("2026-10-04", autumn, listOf(set("2026-10-03", 200)))
        assertEquals(listOf(0, 20, 40, 200, 200), t.points)
    }

    @Test
    fun `a bank opened today has no chart yet`() {
        assertTrue(trend("2026-12-24", emptyList()).empty)
        assertTrue(trend("2026-12-24", emptyList(), listOf(set("2026-12-24", 300))).empty)
        assertTrue(BankTrend.EMPTY.points.isEmpty())
        // The day after there is something to show, whatever day it is.
        assertFalse(trend("2026-12-25", emptyList(), listOf(set("2026-12-24", 300))).empty)
        assertEquals(listOf(0, 0), trend("2027-01-01", emptyList(), listOf(set("2026-12-31", 300))).points)
    }

    @Test
    fun `every day of the year belongs to its period`() {
        for (expiry in ExpiryPeriod.entries) {
            var day = d("2028-01-01")
            while (day.year == 2028) {
                val start = Periods.expiryStart(day, expiry)
                if (expiry == ExpiryPeriod.NEVER) {
                    assertEquals(null, start)
                } else {
                    assertTrue("$expiry $day", !start!!.isAfter(day) && !Periods.expiryEnd(day, expiry)!!.isBefore(day))
                    assertTrue("$expiry: the day before $start", Periods.isExpiryEnd(start.minusDays(1), expiry))
                    assertEquals("$expiry $day", Periods.expiryKey(start, expiry), Periods.expiryKey(day, expiry))
                }
                day = day.plusDays(1)
            }
        }
    }
}
