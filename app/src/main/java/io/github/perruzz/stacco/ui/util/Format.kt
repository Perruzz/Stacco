package io.github.perruzz.stacco.ui.util

import io.github.perruzz.stacco.spoken
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAccessor
import java.util.Locale
import kotlin.math.abs

const val MINUS = "−"

object Fmt {

    /** The language of the dates: always that of the words around them. */
    private val own: Locale get() = Locale.getDefault().spoken()

    /** "08:30" — minutes may exceed a day, the clock simply wraps. */
    fun time(minutes: Int?): String {
        if (minutes == null) return "--:--"
        val m = Math.floorMod(minutes, 1440)
        return String.format(Locale.ROOT, "%02d:%02d", m / 60, m % 60)
    }

    /** Like [time] but marks projections that fall on the next day: "00:14 +1". */
    fun timeDay(minutes: Int?): String = if (nextDay(minutes)) "${time(minutes)} +1" else time(minutes)

    /** True when a projected time falls on the next day. */
    fun nextDay(minutes: Int?): Boolean = minutes != null && minutes >= 1440

    /** "7h 30m", "45m", "8h"; with [signed] "+1h 05m" / "−45m". */
    fun duration(minutes: Int, signed: Boolean = false): String {
        val sign = when {
            minutes < 0 -> MINUS
            signed && minutes > 0 -> "+"
            else -> ""
        }
        val a = abs(minutes)
        val h = a / 60
        val m = a % 60
        val body = when {
            h == 0 -> "${m}m"
            m == 0 -> "${h}h"
            else -> String.format(Locale.ROOT, "%dh %02dm", h, m)
        }
        return sign + body
    }

    /** Very short signed delta for calendar cells: "+12m", "−1h05", "+2h". */
    fun compact(minutes: Int): String {
        if (minutes == 0) return "\u00B10"
        val sign = if (minutes < 0) MINUS else "+"
        val a = abs(minutes)
        val h = a / 60
        val m = a % 60
        return sign + when {
            h == 0 -> "${m}m"
            m == 0 -> "${h}h"
            else -> String.format(Locale.ROOT, "%dh%02d", h, m)
        }
    }

    /** Shift applied by the stamp dial: "−3 min", "+1 min", "−1h 05m". */
    fun offset(minutes: Int): String = when {
        minutes == 0 -> "0 min"
        abs(minutes) >= 60 -> duration(minutes, signed = true)
        minutes > 0 -> "+$minutes min"
        else -> "$MINUS${-minutes} min"
    }

    /** "2:14:05" or "14:05" for a countdown. */
    fun countdown(totalSeconds: Int): String {
        val s = abs(totalSeconds)
        val h = s / 3600
        val m = (s % 3600) / 60
        val sec = s % 60
        return if (h > 0) {
            String.format(Locale.ROOT, "%d:%02d:%02d", h, m, sec)
        } else {
            String.format(Locale.ROOT, "%02d:%02d", m, sec)
        }
    }

    /** The same countdown with its units, for the big number on the sky: "2h 14m 05s", "14m 05s". */
    fun countdownUnits(totalSeconds: Int): String {
        val s = abs(totalSeconds)
        val h = s / 3600
        val m = (s % 3600) / 60
        return if (h > 0) {
            String.format(Locale.ROOT, "%dh %02dm %02ds", h, m, s % 60)
        } else {
            String.format(Locale.ROOT, "%dm %02ds", m, s % 60)
        }
    }

    fun longDate(date: LocalDate, locale: Locale = own): String =
        longDateInline(date, locale).capitalized(locale)

    /** "martedì 10 novembre": the long date as it reads inside a sentence. */
    fun longDateInline(date: LocalDate, locale: Locale = own): String =
        date.write("EEEE d MMMM", "EEEE, d 'de' MMMM", locale)

    fun longDateYear(date: LocalDate, locale: Locale = own): String =
        date.write("EEEE d MMMM yyyy", "EEEE, d 'de' MMMM 'de' yyyy", locale).capitalized(locale)

    fun shortDate(date: LocalDate, locale: Locale = own): String =
        date.write("EEE d MMM", "EEE, d 'de' MMM", locale).capitalized(locale)

    fun dayMonth(date: LocalDate, locale: Locale = own): String =
        date.write("d MMMM", "d 'de' MMMM", locale)

    fun dayMonthYear(date: LocalDate, locale: Locale = own): String =
        date.write("d MMMM yyyy", "d 'de' MMMM 'de' yyyy", locale)

    fun monthYear(month: YearMonth, locale: Locale = own): String =
        month.write("LLLL yyyy", "LLLL 'de' yyyy", locale).capitalized(locale)

    fun monthName(month: YearMonth, locale: Locale = own): String =
        month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale)

    /**
     * A sentence with a date or a month in it, as Italian says it: "dall'8 novembre" and "l'11 marzo"
     * instead of "dal 8" and "il 11", "ad agosto" instead of "a agosto". The other languages of the
     * app have nothing of the kind.
     */
    fun smooth(text: String, locale: Locale = own): String {
        if (locale.language != "it") return text
        val before = ARTICLE.replace(text) { m ->
            when (val word = m.groupValues[1]) {
                "il" -> "l'"
                "Il" -> "L'"
                else -> "${word}l'"
            }
        }
        return TO_MONTH.replace(before, "ad ")
    }

    /** Before 8 ("otto") and 11 ("undici"): il, al, dal, del, nel, sul. */
    private val ARTICLE = Regex("\\b([Ii]l|[Dd]al|[Aa]l|[Dd]el|[Nn]el|[Ss]ul) (?=(?:8|11)\\b)")
    private val TO_MONTH = Regex("\\ba (?=(?:aprile|agosto)\\b)")

    /** The weekday in three letters: "Lun", "Mon", "Seg". */
    fun weekdayNarrow(dow: DayOfWeek, locale: Locale = own): String =
        dow.getDisplayName(TextStyle.SHORT_STANDALONE, locale).take(3).capitalized(locale)

    /**
     * The weekday in as few letters as tell the seven apart: two in Italian and English ("Lu",
     * "Mo"), three in Portuguese, where Monday and Friday both start with "Se".
     */
    fun weekdayInitials(dow: DayOfWeek, locale: Locale = own): String {
        val twoAreEnough = DayOfWeek.entries.distinctBy { weekdayNarrow(it, locale).take(2) }.size == 7
        return weekdayNarrow(dow, locale).take(if (twoAreEnough) 2 else 3)
    }

    /**
     * A date by [pattern] or, in Portuguese, by the [portuguese] one, with "de" before the month
     * and the year. There the weekday goes without its "-feira", as people say it ("quarta, 23 de
     * dezembro"), and the short names without their full stop ("qua, 23 de dez").
     */
    private fun TemporalAccessor.write(pattern: String, portuguese: String, locale: Locale): String {
        if (locale.language != "pt") return DateTimeFormatter.ofPattern(pattern, locale).format(this)
        return DateTimeFormatter.ofPattern(portuguese, locale).format(this).replace("-feira", "").replace(".", "")
    }

    private fun String.capitalized(locale: Locale) = replaceFirstChar { it.titlecase(locale) }
}

/** For the verb after a duration: "1h expires" but "1h 10m expire". */
fun quantityOf(minutes: Int): Int = if (abs(minutes) == 60 || abs(minutes) == 1) 1 else 2
