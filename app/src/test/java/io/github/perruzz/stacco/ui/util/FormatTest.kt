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

    @Test
    fun `italian joins its articles to eight and eleven`() {
        fun day(d: Int) = Fmt.dayMonthYear(LocalDate.of(2026, 11, d), italian)
        assertEquals("Orario attuale dall'8 novembre 2026", Fmt.smooth("Orario attuale dal ${day(8)}", italian))
        assertEquals("Fino all'11 novembre 2026", Fmt.smooth("Fino al ${day(11)}", italian))
        assertEquals("Ogni anno l'8 novembre", Fmt.smooth("Ogni anno il 8 novembre", italian))
        assertEquals("Dall'11 novembre 2026 · attuale", Fmt.smooth("Dal ${day(11)} · attuale", italian))
        assertEquals("Banca ore al 08/12/2026", Fmt.smooth("Banca ore al 08/12/2026", italian))
        // Every other day stays as it is, 18 and 1 included.
        for (d in listOf(1, 7, 18, 28)) assertEquals("dal ${day(d)}", Fmt.smooth("dal ${day(d)}", italian))
    }

    @Test
    fun `italian says ad agosto and ad aprile, but a ottobre`() {
        fun month(m: Int) = Fmt.smooth("3 di 10 giorni di smart a ${Fmt.monthName(YearMonth.of(2026, m), italian)}", italian)
        assertEquals("3 di 10 giorni di smart ad agosto", month(8))
        assertEquals("3 di 10 giorni di smart ad aprile", month(4))
        assertEquals("3 di 10 giorni di smart a ottobre", month(10))
        assertEquals("3 di 10 giorni di smart a dicembre", month(12))
        // Not in the other languages: "dal 8", "a agosto" are not theirs to change.
        assertEquals("a agosto dal 8", Fmt.smooth("a agosto dal 8", portuguese))
        assertEquals("a agosto dal 8", Fmt.smooth("a agosto dal 8", english))
    }

    @Test
    fun `one hour expires, an hour and ten minutes expire`() {
        assertEquals(listOf(1, 1, 1), listOf(60, 1, -60).map(::quantityOf))
        assertEquals(listOf(2, 2, 2, 2), listOf(0, 2, 61, 120).map(::quantityOf))
    }
}
