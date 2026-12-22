package io.github.perruzz.stacco.domain

import kotlin.math.max
import kotlin.math.min

/**
 * Company rule for the lunch break.
 *
 * @property min what a stamped break counts for at least, however short the day.
 * @property due whether the day loses [min] even when no break was stamped: not on days of up to
 * six hours (see [WorkCalendar.breakRules]).
 */
data class BreakRules(val min: Int, val due: Boolean = true) {
    /** Minutes deducted when no break is stamped. */
    val unstamped: Int get() = if (due) min else 0
}

/**
 * How the break is accounted for.
 *
 * @property actual measured break (live while it is still ongoing), null when not stamped.
 * @property deducted minutes subtracted from the presence time (never less than the minimum).
 * @property assumed true when no break was stamped and the default one is applied.
 * @property shortfall minutes lost because the break was shorter than the minimum.
 */
data class BreakInfo(
    val actual: Int?,
    val deducted: Int,
    val assumed: Boolean,
    val ongoing: Boolean,
    val shortfall: Int,
)

enum class DayPhase { NOT_STARTED, MORNING, ON_BREAK, AFTERNOON, DONE }

enum class DayIssue { MISSING_ENTRY, OUT_OF_ORDER, BREAK_IN_WITHOUT_OUT, BREAK_NOT_CLOSED }

/** Final outcome of a completed day. [delta] goes into the hour bank. */
data class DayResult(val worked: Int, val required: Int, val delta: Int)

/**
 * Everything the "Today" screen needs. All times are minutes since midnight of the day
 * (they may exceed 1440 when a day ends after midnight).
 */
data class DayProjection(
    val phase: DayPhase,
    val required: Int,
    val minimum: Int,
    val breakInfo: BreakInfo,
    /** Exit of a regular day (entry + required + break), or the end of the planned shift. */
    val standardExit: Int?,
    /** Earliest exit allowed by the minimum daily hours (fixed schedule only). */
    val minimumExit: Int?,
    /** Exit that uses the hour bank: earlier with a positive balance, later to recover a negative one. */
    val bankExit: Int?,
    /** Bank minutes consumed at [bankExit] (negative = minutes recovered into the bank). */
    val bankUsage: Int,
    /** Balance before today's work. */
    val bankBefore: Int,
    /** Minutes of presence worked so far (live). */
    val workedSoFar: Int,
    /** While on break: from when the minimum break is over. */
    val earliestReturn: Int?,
    /** Planned shift, if any. */
    val plannedStart: Int?,
    val plannedEnd: Int?,
    val result: DayResult?,
    val issues: Set<DayIssue>,
) {
    val isValid: Boolean get() = issues.isEmpty()
    val isShift: Boolean get() = plannedEnd != null

    fun targetExit(target: ExitTarget): Int? = when (target) {
        ExitTarget.STANDARD -> standardExit
        ExitTarget.BANK -> bankExit ?: standardExit
    }
}

object DayCalculator {

    fun issues(r: DayRecord): Set<DayIssue> {
        val issues = mutableSetOf<DayIssue>()
        if (r.entry == null && (r.breakOut != null || r.breakIn != null || r.exit != null)) {
            issues += DayIssue.MISSING_ENTRY
        }
        val sequence = listOfNotNull(r.entry, r.breakOut, r.breakIn, r.exit)
        if (sequence.zipWithNext().any { (a, b) -> b < a }) issues += DayIssue.OUT_OF_ORDER
        if (r.entry != null && r.exit != null && r.exit <= r.entry) issues += DayIssue.OUT_OF_ORDER
        if (r.breakIn != null && r.breakOut == null) issues += DayIssue.BREAK_IN_WITHOUT_OUT
        if (r.breakOut != null && r.breakIn == null && r.exit != null) issues += DayIssue.BREAK_NOT_CLOSED
        return issues
    }

    /**
     * A stamped break counts for its length, and never for less than the minimum: on a day a permit
     * brings to six hours as on any other. The six-hour rule only concerns a break not stamped.
     *
     * @param required minutes required today (0 on a non-working day: everything is overtime).
     * @param now minutes since midnight, used for an ongoing break. Null for historical days.
     */
    fun breakInfo(r: DayRecord, rules: BreakRules, required: Int, now: Int?): BreakInfo {
        val out = r.breakOut
        val back = r.breakIn
        return when {
            out != null && back != null -> measured(back - out, rules, ongoing = false)
            out != null && r.exit == null -> measured((now ?: out) - out, rules, ongoing = true)
            else -> {
                // No break stamped: the company deducts the minimum break anyway, where one is due.
                // On extra (non-working) days nothing is assumed.
                val assumed = if (required > 0) rules.unstamped else 0
                BreakInfo(actual = null, deducted = assumed, assumed = true, ongoing = false, shortfall = 0)
            }
        }
    }

    private fun measured(rawActual: Int, rules: BreakRules, ongoing: Boolean): BreakInfo {
        val actual = max(0, rawActual)
        return BreakInfo(
            actual = actual,
            deducted = max(actual, rules.min),
            assumed = false,
            ongoing = ongoing,
            shortfall = if (ongoing) 0 else max(0, rules.min - actual),
        )
    }

    /**
     * Result of a completed day, or null if the day is incomplete or inconsistent.
     * [clockShift] is how far the clocks moved during the day (daylight saving, see
     * [WorkCalendar.result]): the stamps are clock times, the worked time is real time.
     * [recovering] says whether on-call recovery hours count on the day ([OnCall.recoveryHeld]).
     */
    fun result(
        r: DayRecord,
        rules: BreakRules,
        required: Int,
        clockShift: Int = 0,
        recovering: Boolean = r.recoveryMinutes > 0,
    ): DayResult? {
        val entry = r.entry ?: return null
        val exit = r.exit ?: return null
        if (issues(r).isNotEmpty()) return null
        val b = breakInfo(r, rules, required, now = null)
        val worked = max(0, exit - entry - b.deducted - clockShift)
        // A permit only shortens the day: the time worked beyond what is left goes to the bank as on
        // any other day (8h with 2h of permit, 6h03 worked: +3m). With on-call recovery hours the day
        // can only cost hours, never add them: that recovery was not needed.
        val delta = if (recovering) min(0, worked - required) else worked - required
        return DayResult(worked = worked, required = required, delta = delta)
    }

    /** Presence minutes worked up to [t] (break excluded). */
    fun workedAt(r: DayRecord, t: Int): Int {
        val entry = r.entry ?: return 0
        val end = r.exit?.let { min(t, it) } ?: t
        if (end <= entry) return 0
        val out = r.breakOut
        val back = r.breakIn
        return when {
            out == null || end <= out -> end - entry
            back == null || end <= back -> max(0, out - entry)
            else -> max(0, out - entry) + (end - back)
        }
    }

    fun phase(r: DayRecord, now: Int): DayPhase {
        val out = r.breakOut
        val back = r.breakIn
        return when {
            r.entry == null -> DayPhase.NOT_STARTED
            r.exit != null -> DayPhase.DONE
            out != null && back == null -> if (now >= out) DayPhase.ON_BREAK else DayPhase.MORNING
            back != null -> if (now >= back) DayPhase.AFTERNOON else DayPhase.ON_BREAK
            else -> DayPhase.MORNING
        }
    }

    /**
     * @param plannedStart / [plannedEnd] the planned shift (shift mode). With a shift the target exit
     * is simply the end of the shift (earlier by a permit or recovery hours) and the hour bank cannot
     * shorten the day.
     * @param covered whether a permit or recovery hours count on the day ([WorkCalendar.covered]):
     * either one brings the end of a shift forward.
     * @param recovering whether on-call recovery hours do ([OnCall.recoveryHeld]): see [result].
     * @param clockShift how far the clocks move between two times of the day ([clockShift]): on the
     * nights the clocks change, the time worked and the exits follow the real time, as the result does.
     */
    fun project(
        r: DayRecord,
        rules: BreakRules,
        required: Int,
        minimum: Int,
        bankBefore: Int,
        now: Int,
        plannedStart: Int? = null,
        plannedEnd: Int? = null,
        covered: Boolean = r.coveredMinutes > 0,
        recovering: Boolean = r.recoveryMinutes > 0,
        clockShift: (from: Int, to: Int) -> Int = { _, _ -> 0 },
    ): DayProjection {
        val issues = issues(r)
        val b = breakInfo(r, rules, required, now)
        val phase = phase(r, now)
        val entry = r.entry
        val out = r.breakOut
        val earliestReturn = if (phase == DayPhase.ON_BREAK && out != null && r.breakIn == null && rules.min > 0) {
            out + rules.min
        } else {
            null
        }

        if (entry == null) {
            return DayProjection(
                phase = DayPhase.NOT_STARTED, required = required, minimum = minimum, breakInfo = b,
                standardExit = plannedEnd, minimumExit = null, bankExit = null, bankUsage = 0,
                bankBefore = bankBefore, workedSoFar = 0, earliestReturn = null,
                plannedStart = plannedStart, plannedEnd = plannedEnd, result = null, issues = issues,
            )
        }

        // The clock time at which [worked] minutes of work are done: an hour later (or earlier)
        // across the night the clocks go forward (or back).
        fun exitAfter(worked: Int): Int = (entry + b.deducted + worked).let { it + clockShift(entry, it) }

        val standardExit: Int
        val minimumExit: Int?
        val bankExit: Int?
        val bankUsage: Int
        if (plannedEnd != null) {
            // A permit or recovery hours shorten the shift: at its end, or at its start when the
            // entry comes later.
            standardExit = if (covered) min(plannedEnd, exitAfter(required)) else plannedEnd
            minimumExit = null
            bankExit = null
            bankUsage = 0
        } else {
            standardExit = exitAfter(required)
            minimumExit = exitAfter(minimum)
            // Worked minutes that bring the bank back to zero, never below the daily minimum.
            // With on-call recovery hours staying longer adds nothing, so never past the standard exit.
            val breakEven = max(minimum, required - bankBefore)
            val bankTargetWorked = if (recovering) min(breakEven, required) else breakEven
            bankExit = exitAfter(bankTargetWorked)
            bankUsage = required - bankTargetWorked
        }
        val end = r.exit?.let { min(now, it) } ?: now
        val worked = workedAt(r, now).let { if (end > entry) max(0, it - clockShift(entry, end)) else it }

        return DayProjection(
            phase = phase,
            required = required,
            minimum = minimum,
            breakInfo = b,
            standardExit = standardExit,
            minimumExit = minimumExit,
            bankExit = bankExit,
            bankUsage = bankUsage,
            bankBefore = bankBefore,
            workedSoFar = worked,
            earliestReturn = earliestReturn,
            plannedStart = plannedStart,
            plannedEnd = plannedEnd,
            result = if (phase == DayPhase.DONE) result(r, rules, required, clockShift(entry, r.exit ?: now), recovering) else null,
            issues = issues,
        )
    }

    /** Exit time if the user clocked in right now (for the empty state preview). */
    fun previewExit(now: Int, required: Int, rules: BreakRules): Int =
        now + required + if (required > 0) rules.unstamped else 0
}
