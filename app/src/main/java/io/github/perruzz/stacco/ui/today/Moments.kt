package io.github.perruzz.stacco.ui.today

import io.github.perruzz.stacco.R
import io.github.perruzz.stacco.domain.DayPhase
import io.github.perruzz.stacco.domain.TodaySnapshot
import io.github.perruzz.stacco.domain.WorkCalendar
import java.time.DayOfWeek

/** A few words under the dial at the turning points of a working day, and silence in between. */
enum class Moment(val text: Int) {
    START(R.string.moment_start),
    LUNCH(R.string.moment_lunch),
    BREAK(R.string.moment_break),
    BACK(R.string.moment_back),
    HALFWAY(R.string.moment_half),
    LAST_HOUR(R.string.moment_last_hour),
    LAST_HOUR_WEEKEND(R.string.moment_last_hour_weekend),
    LAST_MINUTES(R.string.moment_last_minutes),
    OVERTIME(R.string.moment_overtime),
}

/** The moment [s] is in, if it is worth a word. */
fun momentOf(s: TodaySnapshot): Moment? {
    val p = s.projection
    if (!p.isValid || p.required <= 0) return null
    val entry = s.record.entry ?: return null
    val exit = s.targetExit ?: return null
    val now = s.nowMinutes
    return when (p.phase) {
        DayPhase.NOT_STARTED, DayPhase.DONE -> null
        DayPhase.ON_BREAK -> if ((s.record.breakOut ?: now) in 11 * 60 + 30..15 * 60) Moment.LUNCH else Moment.BREAK
        else -> {
            val left = exit - now
            val back = s.record.breakIn
            when {
                // With on-call recovery hours staying longer adds nothing to the bank.
                left <= 0 -> Moment.OVERTIME.takeIf { s.record.recoveryMinutes == 0 }
                left <= 10 -> Moment.LAST_MINUTES
                left <= 60 -> if (weekendNext(s)) Moment.LAST_HOUR_WEEKEND else Moment.LAST_HOUR
                now - entry < 20 -> Moment.START
                back != null && now - back in 0 until 15 -> Moment.BACK
                // The middle of the work, not of the time spent there.
                p.workedSoFar in p.required / 2 - 10..p.required / 2 + 10 -> Moment.HALFWAY
                else -> null
            }
        }
    }
}

private fun weekendNext(s: TodaySnapshot): Boolean {
    if (s.isShiftMode || s.date.dayOfWeek != DayOfWeek.FRIDAY) return false
    val calendar = WorkCalendar.from(s.data)
    return !calendar.isScheduled(s.date.plusDays(1)) && !calendar.isScheduled(s.date.plusDays(2))
}
