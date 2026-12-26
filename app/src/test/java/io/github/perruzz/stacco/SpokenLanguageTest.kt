package io.github.perruzz.stacco

import io.github.perruzz.stacco.domain.Engine
import io.github.perruzz.stacco.ui.util.Fmt
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

/** On a phone in a language Stacco was not translated in, its words are in English: its dates must be too. */
class SpokenLanguageTest {

    private val phone = Locale.getDefault()
    private val day = LocalDate.of(2026, 12, 16)

    @After
    fun restore() = Locale.setDefault(phone)

    private fun on(tag: String) = Locale.setDefault(Locale.forLanguageTag(tag))

    @Test
    fun `the languages of the app are spoken as they are`() {
        for (tag in listOf("it-IT", "it-CH", "en-US", "en-AU", "pt-BR", "pt-PT", "it", "en")) {
            assertEquals(tag, Locale.forLanguageTag(tag).spoken().toLanguageTag())
        }
    }

    @Test
    fun `any other becomes English, with the country of the phone`() {
        assertEquals("en-DE", Locale.forLanguageTag("de-DE").spoken().toLanguageTag())
        assertEquals("en-IT", Locale.forLanguageTag("de-IT").spoken().toLanguageTag())
        assertEquals("en-EG", Locale.forLanguageTag("ar-EG-u-nu-arab").spoken().toLanguageTag())
        assertEquals("en-TW", Locale.forLanguageTag("zh-Hant-TW").spoken().toLanguageTag())
        assertEquals("en", Locale.forLanguageTag("fr").spoken().toLanguageTag())
        assertEquals("en-419", Locale.forLanguageTag("es-419").spoken().toLanguageTag())
    }

    @Test
    fun `dates are in the language of the words around them`() {
        on("de-DE")
        assertEquals("Wednesday 16 December", Fmt.longDate(day))
        assertEquals("December", Fmt.monthName(YearMonth.of(2026, 12)))
        assertEquals("Wed", Fmt.weekdayNarrow(day.dayOfWeek))
        on("ar-EG")
        assertEquals("16 December 2026", Fmt.dayMonthYear(day))
        on("it-IT")
        assertEquals("Mercoledì 16 dicembre", Fmt.longDate(day))
        on("pt-BR")
        assertEquals("Quarta, 16 de dezembro", Fmt.longDate(day))
    }

    @Test
    fun `the week still begins as it does in the country of the phone`() {
        for ((tag, first) in listOf("de-DE" to DayOfWeek.MONDAY, "he-IL" to DayOfWeek.SUNDAY, "ar-EG" to DayOfWeek.SATURDAY, "ja-JP" to DayOfWeek.SUNDAY)) {
            val locale = Locale.forLanguageTag(tag)
            assertEquals(tag, first, Engine.firstDayOfWeek(locale))
            assertEquals(tag, first, Engine.firstDayOfWeek(locale.spoken()))
        }
    }

    /** A new translation goes in all of these places, or its phones would go on reading English. */
    @Test
    fun `the languages are the same wherever they are written`() {
        val listed = Regex("android:name=\"([^\"]+)\"").findAll(File("src/main/res/xml/locales_config.xml").readText()).map { it.groupValues[1] }.toList()
        assertEquals(SPOKEN, listed.map { Locale.forLanguageTag(it).language }.toSet())
        val words = File("src/main/res").list().orEmpty().filter { File("src/main/res/$it/strings.xml").exists() }.map { it.removePrefix("values").removePrefix("-") }.map { it.ifEmpty { "en" } }
        assertEquals(listed.map { it.replace("-", "-r") }.toSet(), words.toSet())
        val packed = Regex("localeFilters \\+= listOf\\(([^)]*)\\)").find(File("build.gradle.kts").readText())?.groupValues?.get(1).orEmpty()
        assertEquals(words.toSet(), Regex("\"([^\"]+)\"").findAll(packed).map { it.groupValues[1] }.toSet())
        assertTrue(words.size >= 3)
    }
}
