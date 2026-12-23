package io.github.perruzz.stacco.ui.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

/** Dates as each language of the app writes them. */
class FormatTest {

    private val italian = Locale.forLanguageTag("it-IT")
    private val english = Locale.forLanguageTag("en-GB")
    private val portuguese = Locale.forLanguageTag("pt-BR")
    private val date = LocalDate.of(2026, 12, 23)

    @Test
    fun `italian and english dates`() {
        assertEquals("Mercoledì 23 dicembre", Fmt.longDate(date, italian))
        assertEquals("mercoledì 23 dicembre", Fmt.longDateInline(date, italian))
        assertEquals("Mercoledì 23 dicembre 2026", Fmt.longDateYear(date, italian))
        assertEquals("Mer 23 dic", Fmt.shortDate(date, italian))
        assertEquals("23 dicembre", Fmt.dayMonth(date, italian))
        assertEquals("23 dicembre 2026", Fmt.dayMonthYear(date, italian))
        assertEquals("Dicembre 2026", Fmt.monthYear(YearMonth.from(date), italian))
        assertEquals("Wednesday 23 December", Fmt.longDate(date, english))
        assertEquals("Wed 23 Dec", Fmt.shortDate(date, english))
        assertEquals("December 2026", Fmt.monthYear(YearMonth.from(date), english))
    }

    @Test
    fun `portuguese dates have their de and lose feira and the full stops`() {
        assertEquals("Quarta, 23 de dezembro", Fmt.longDate(date, portuguese))
        assertEquals("quarta, 23 de dezembro", Fmt.longDateInline(date, portuguese))
        assertEquals("Quarta, 23 de dezembro de 2026", Fmt.longDateYear(date, portuguese))
        assertEquals("Sábado, 26 de dezembro", Fmt.longDate(date.plusDays(3), portuguese))
        assertEquals("Qua, 23 de dez", Fmt.shortDate(date, portuguese))
        assertEquals("23 de dezembro", Fmt.dayMonth(date, portuguese))
        assertEquals("23 de dezembro de 2026", Fmt.dayMonthYear(date, portuguese))
        assertEquals("Dezembro de 2026", Fmt.monthYear(YearMonth.from(date), portuguese))
        assertEquals("dezembro", Fmt.monthName(YearMonth.from(date), portuguese))
    }

    @Test
    fun `the weekday circles tell every day apart`() {
        fun week(locale: Locale) = DayOfWeek.entries.map { Fmt.weekdayInitials(it, locale) }
        assertEquals(listOf("Lu", "Ma", "Me", "Gi", "Ve", "Sa", "Do"), week(italian))
        assertEquals(listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su"), week(english))
        assertEquals(listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom"), week(portuguese))
    }
}
