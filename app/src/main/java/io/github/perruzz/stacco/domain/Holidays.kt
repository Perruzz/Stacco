package io.github.perruzz.stacco.domain

import kotlinx.serialization.Serializable
import java.time.LocalDate

enum class Holiday {
    // Italy (New Year, Labour Day and Christmas are Brazil's too)
    NEW_YEAR, EPIPHANY, EASTER, EASTER_MONDAY, LIBERATION, LABOUR, REPUBLIC,
    ASSUMPTION, ST_FRANCIS, ALL_SAINTS, IMMACULATE, CHRISTMAS, ST_STEPHEN,

    // Brazil
    CARNIVAL, GOOD_FRIDAY, TIRADENTES, CORPUS_CHRISTI, INDEPENDENCE,
    APARECIDA, ALL_SOULS, PROCLAMATION, BLACK_AWARENESS,

    /** The local patron saint's day, when the user set one. */
    PATRON,
}

/** The countries whose national holidays Stacco knows; [region] is the one of a language, as in "pt-BR". */
@Serializable
enum class HolidayCountry(private val region: String) {
    ITALY("IT"), BRAZIL("BR");

    companion object {
        /**
         * The country the setup starts from: the first one known among the [regions] of the phone's
         * languages (a phone in English with Brazilian Portuguese as second language is in Brazil).
         */
        fun guess(regions: List<String>): HolidayCountry =
            regions.firstNotNullOfOrNull { region -> entries.find { it.region == region } } ?: ITALY
    }
}

/** Italian national public holidays (including Easter Monday and, since 2026, 4 October). */
object ItalianHolidays {

    fun holiday(date: LocalDate): Holiday? {
        val m = date.monthValue
        val d = date.dayOfMonth
        val fixed = when {
            m == 1 && d == 1 -> Holiday.NEW_YEAR
            m == 1 && d == 6 -> Holiday.EPIPHANY
            m == 4 && d == 25 -> Holiday.LIBERATION
            m == 5 && d == 1 -> Holiday.LABOUR
            m == 6 && d == 2 -> Holiday.REPUBLIC
            m == 8 && d == 15 -> Holiday.ASSUMPTION
            m == 10 && d == 4 && date.year >= 2026 -> Holiday.ST_FRANCIS
            m == 11 && d == 1 -> Holiday.ALL_SAINTS
            m == 12 && d == 8 -> Holiday.IMMACULATE
            m == 12 && d == 25 -> Holiday.CHRISTMAS
            m == 12 && d == 26 -> Holiday.ST_STEPHEN
            else -> null
        }
        if (fixed != null) return fixed
        val easter = easterSunday(date.year)
        return when (date) {
            easter -> Holiday.EASTER
            easter.plusDays(1) -> Holiday.EASTER_MONDAY
            else -> null
        }
    }
}

/**
 * Brazilian national holidays, the ones the government lists every year (Good Friday is on that
 * list too). Carnival and Corpus Christi are not: by law they are "pontos facultativos", days that
 * each company may or may not give off, so they only count when asked for.
 */
object BrazilianHolidays {

    fun holiday(date: LocalDate, optionalDays: Boolean = false): Holiday? {
        val m = date.monthValue
        val d = date.dayOfMonth
        val fixed = when {
            m == 1 && d == 1 -> Holiday.NEW_YEAR
            m == 4 && d == 21 -> Holiday.TIRADENTES
            m == 5 && d == 1 -> Holiday.LABOUR
            m == 9 && d == 7 -> Holiday.INDEPENDENCE
            m == 10 && d == 12 -> Holiday.APARECIDA
            m == 11 && d == 2 -> Holiday.ALL_SOULS
            m == 11 && d == 15 -> Holiday.PROCLAMATION
            // National since 2024 (law 14.759/2023); before, only some states and towns kept it.
            m == 11 && d == 20 && date.year >= 2024 -> Holiday.BLACK_AWARENESS
            m == 12 && d == 25 -> Holiday.CHRISTMAS
            else -> null
        }
        if (fixed != null) return fixed
        val easter = easterSunday(date.year)
        return when {
            date == easter.minusDays(2) -> Holiday.GOOD_FRIDAY
            !optionalDays -> null
            // Monday and Tuesday; Ash Wednesday is a working day from 2 pm.
            date == easter.minusDays(48) || date == easter.minusDays(47) -> Holiday.CARNIVAL
            date == easter.plusDays(60) -> Holiday.CORPUS_CHRISTI
            else -> null
        }
    }
}

/** Anonymous Gregorian algorithm (Meeus/Jones/Butcher). */
fun easterSunday(year: Int): LocalDate {
    val a = year % 19
    val b = year / 100
    val c = year % 100
    val d = b / 4
    val e = b % 4
    val f = (b + 8) / 25
    val g = (b - f + 1) / 3
    val h = (19 * a + b - d - g + 15) % 30
    val i = c / 4
    val k = c % 4
    val l = (32 + 2 * e + 2 * i - h - k) % 7
    val m = (a + 11 * h + 22 * l) / 451
    val month = (h + l - 7 * m + 114) / 31
    val day = ((h + l - 7 * m + 114) % 31) + 1
    return LocalDate.of(year, month, day)
}
