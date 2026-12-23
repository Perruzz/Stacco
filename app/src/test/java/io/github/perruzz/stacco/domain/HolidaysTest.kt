package io.github.perruzz.stacco.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** The holidays of Brazil, and the country choice that decides which ones are days off. */
class HolidaysTest {

    private fun d(s: String) = LocalDate.parse(s)

    /** Every holiday of [year] as "04-21" to its name. */
    private fun yearOf(year: Int, optionalDays: Boolean): Map<String, Holiday> =
        generateSequence(LocalDate.of(year, 1, 1)) { it.plusDays(1) }
            .takeWhile { it.year == year }
            .mapNotNull { date -> BrazilianHolidays.holiday(date, optionalDays)?.let { date.toString().drop(5) to it } }
            .toMap()

    /** The ten national holidays of 2026, from the calendar of the Brazilian government (Portaria MGI 11.460/2025). */
    private val national2026 = mapOf(
        "01-01" to Holiday.NEW_YEAR,
        "04-03" to Holiday.GOOD_FRIDAY,
        "04-21" to Holiday.TIRADENTES,
        "05-01" to Holiday.LABOUR,
        "09-07" to Holiday.INDEPENDENCE,
        "10-12" to Holiday.APARECIDA,
        "11-02" to Holiday.ALL_SOULS,
        "11-15" to Holiday.PROCLAMATION,
        "11-20" to Holiday.BLACK_AWARENESS,
        "12-25" to Holiday.CHRISTMAS,
    )

    @Test
    fun `the national holidays of Brazil are the ones the government lists`() {
        assertEquals(national2026, yearOf(2026, optionalDays = false))
    }

    @Test
    fun `carnival and corpus christi only count when asked for`() {
        val optional = mapOf("02-16" to Holiday.CARNIVAL, "02-17" to Holiday.CARNIVAL, "06-04" to Holiday.CORPUS_CHRISTI)
        assertEquals((national2026 + optional).toSortedMap(), yearOf(2026, optionalDays = true).toSortedMap())
    }

    @Test
    fun `the days that follow Easter move with it`() {
        assertEquals(Holiday.CARNIVAL, BrazilianHolidays.holiday(d("2027-02-08"), optionalDays = true))
        assertEquals(Holiday.CARNIVAL, BrazilianHolidays.holiday(d("2027-02-09"), optionalDays = true))
        // Ash Wednesday is a working day from the afternoon on.
        assertNull(BrazilianHolidays.holiday(d("2027-02-10"), optionalDays = true))
        assertEquals(Holiday.GOOD_FRIDAY, BrazilianHolidays.holiday(d("2027-03-26")))
        assertEquals(Holiday.CORPUS_CHRISTI, BrazilianHolidays.holiday(d("2027-05-27"), optionalDays = true))
        // Easter is a Sunday like the others, and its Monday is worked.
        assertNull(BrazilianHolidays.holiday(d("2027-03-28"), optionalDays = true))
        assertNull(BrazilianHolidays.holiday(d("2027-03-29"), optionalDays = true))
        // A leap year: Easter on 31 March 2024.
        assertEquals(Holiday.CARNIVAL, BrazilianHolidays.holiday(d("2024-02-13"), optionalDays = true))
        assertEquals(Holiday.CORPUS_CHRISTI, BrazilianHolidays.holiday(d("2024-05-30"), optionalDays = true))
    }

    @Test
    fun `black awareness day is a national holiday since 2024`() {
        assertNull(BrazilianHolidays.holiday(d("2023-11-20")))
        assertEquals(Holiday.BLACK_AWARENESS, BrazilianHolidays.holiday(d("2024-11-20")))
    }

    @Test
    fun `the country decides which days are off`() {
        val italy = WorkCalendar(WorkSettings(), emptyMap())
        val brazil = WorkCalendar(WorkSettings(holidayCountry = HolidayCountry.BRAZIL), emptyMap())
        // Friday 20 November and Tuesday 8 December 2026.
        assertTrue(italy.isScheduled(d("2026-11-20")))
        assertFalse(brazil.isScheduled(d("2026-11-20")))
        assertEquals(DayType.HOLIDAY, brazil.effectiveType(d("2026-11-20")))
        assertEquals(0, brazil.required(d("2026-11-20")))
        assertFalse(italy.isScheduled(d("2026-12-08")))
        assertTrue(brazil.isScheduled(d("2026-12-08")))
        assertEquals(480, brazil.required(d("2026-12-08")))
        // The optional days belong to Brazil alone.
        val optional = WorkSettings(optionalHolidays = true)
        assertTrue(WorkCalendar(optional, emptyMap()).isScheduled(d("2026-02-17")))
        assertFalse(WorkCalendar(optional.copy(holidayCountry = HolidayCountry.BRAZIL), emptyMap()).isScheduled(d("2026-02-17")))
        assertTrue(brazil.isScheduled(d("2026-02-17")))
    }

    @Test
    fun `without national holidays only the town's own is left`() {
        // São Paulo: 25 January, the anniversary of the city (Monday in 2027).
        val work = WorkSettings(nationalHolidays = false, holidayCountry = HolidayCountry.BRAZIL, optionalHolidays = true, patronDay = 125)
        val calendar = WorkCalendar(work, emptyMap())
        assertEquals(Holiday.PATRON, calendar.holiday(d("2027-01-25")))
        assertNull(calendar.holiday(d("2026-11-20")))
        assertNull(calendar.holiday(d("2026-02-17")))
        assertEquals(Holiday.BLACK_AWARENESS, WorkCalendar(work.copy(nationalHolidays = true), emptyMap()).holiday(d("2026-11-20")))
    }

    @Test
    fun `the setup starts from the country of the phone`() {
        assertEquals(HolidayCountry.BRAZIL, HolidayCountry.guess(listOf("BR")))
        assertEquals(HolidayCountry.ITALY, HolidayCountry.guess(listOf("IT", "BR")))
        // A phone in English, or Stacco in a language without a region: the next language tells.
        assertEquals(HolidayCountry.BRAZIL, HolidayCountry.guess(listOf("US", "BR")))
        assertEquals(HolidayCountry.BRAZIL, HolidayCountry.guess(listOf("", "BR")))
        // A country Stacco does not know: Italy, as always.
        assertEquals(HolidayCountry.ITALY, HolidayCountry.guess(listOf("PT")))
        assertEquals(HolidayCountry.ITALY, HolidayCountry.guess(emptyList()))
    }
}
