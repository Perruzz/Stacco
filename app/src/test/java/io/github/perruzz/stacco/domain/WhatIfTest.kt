package io.github.perruzz.stacco.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** What the dial says while it turns: it must match, to the minute, what the stamp then does. */
class WhatIfTest {

    private val day = LocalDate.of(2026, 12, 16) // a Wednesday

    private fun hm(h: Int, m: Int) = h * 60 + m

    private fun at(h: Int, m: Int, record: DayRecord = DayRecord.EMPTY, work: WorkSettings = WorkSettings(), target: ExitTarget = ExitTarget.STANDARD, date: LocalDate = day): TodaySnapshot {
        val data = StaccoData(
            onboardingDone = true,
            work = work,
            notifications = NotificationSettings(exitTarget = target),
            days = if (record == DayRecord.EMPTY) emptyMap() else mapOf(day.toString() to record),
        )
        return Engine.snapshot(data, LocalDateTime.of(date, LocalTime.of(h, m)))
    }

    /** The day once [slot] is really stamped at [minutes]. */
    private fun stamped(s: TodaySnapshot, slot: StampSlot, minutes: Int): TodaySnapshot {
        val record = s.record.with(slot, minutes)
        val data = s.data.copy(days = s.data.days + (s.date.toString() to record))
        return Engine.snapshot(data, LocalDateTime.of(s.calendarDate, LocalTime.of(s.nowMinutes % 1440 / 60, s.nowMinutes % 60)))
    }

    @Test
    fun `the entry gives the exit`() {
        val s = at(8, 41)
        val w = Engine.whatIf(s, StampSlot.ENTRY, hm(8, 33))
        assertEquals(hm(17, 3), w.exit)
        assertNull(w.delta)
        assertNull(w.returnFrom)
        assertEquals(stamped(s, StampSlot.ENTRY, hm(8, 33)).targetExit, w.exit)
    }

    @Test
    fun `the start of a break gives when it can end`() {
        val s = at(12, 31, DayRecord(entry = hm(8, 37)))
        assertEquals(hm(12, 55), Engine.whatIf(s, StampSlot.BREAK_OUT, hm(12, 25)).returnFrom)
        // Without a minimum break there is nothing to wait for.
        val free = at(12, 31, DayRecord(entry = hm(8, 37)), WorkSettings(minBreakMinutes = 0))
        assertNull(Engine.whatIf(free, StampSlot.BREAK_OUT, hm(12, 25)).returnFrom)
    }

    @Test
    fun `the end of a break moves the exit only past the minimum`() {
        val s = at(12, 47, DayRecord(entry = hm(8, 37), breakOut = hm(12, 31)))
        assertEquals(hm(17, 7), Engine.whatIf(s, StampSlot.BREAK_IN, hm(12, 50)).exit)
        assertEquals(hm(17, 7), Engine.whatIf(s, StampSlot.BREAK_IN, hm(13, 1)).exit)
        assertEquals(hm(17, 8), Engine.whatIf(s, StampSlot.BREAK_IN, hm(13, 2)).exit)
    }

    @Test
    fun `the exit gives what goes to the bank`() {
        val record = DayRecord(entry = hm(8, 37), breakOut = hm(12, 31), breakIn = hm(13, 1))
        val s = at(16, 50, record)
        assertEquals(-27, Engine.whatIf(s, StampSlot.EXIT, hm(16, 40)).delta)
        assertEquals(0, Engine.whatIf(s, StampSlot.EXIT, hm(17, 7)).delta)
        assertEquals(13, Engine.whatIf(s, StampSlot.EXIT, hm(17, 20)).delta)
        assertNull(Engine.whatIf(s, StampSlot.EXIT, hm(16, 40)).exit)
        // The same number the bank gets from the real stamp.
        for (minute in hm(15, 0)..hm(18, 30) step 7) {
            assertEquals("at $minute", stamped(s, StampSlot.EXIT, minute).projection.result?.delta, Engine.whatIf(s, StampSlot.EXIT, minute).delta)
        }
    }

    @Test
    fun `rounding, permits and the chosen target count as in the real day`() {
        val quarter = WorkSettings(rounding = RoundingSettings(stepMinutes = 15))
        // In at 8:33, counted from 8:45.
        assertEquals(hm(17, 15), Engine.whatIf(at(8, 41, work = quarter), StampSlot.ENTRY, hm(8, 33)).exit)
        // Two hours of permit: six to work, and no break is taken off unless it is stamped.
        val permit = at(8, 41, DayRecord(leaveMinutes = 120))
        assertEquals(hm(14, 30), Engine.whatIf(permit, StampSlot.ENTRY, hm(8, 30)).exit)
        // Aiming at the exit with the hour bank: an empty bank gives the standard one.
        assertEquals(hm(17, 0), Engine.whatIf(at(8, 41, target = ExitTarget.BANK), StampSlot.ENTRY, hm(8, 30)).exit)
    }

    @Test
    fun `an extra day has no exit to announce`() {
        val saturday = LocalDate.of(2026, 12, 19)
        val s = at(9, 0, date = saturday)
        assertNull(Engine.whatIf(s, StampSlot.ENTRY, hm(8, 50)).exit)
    }

    @Test
    fun `a night shift ends the next morning`() {
        val night = ShiftTemplate("n", "Night", hm(21, 0), hm(7, 0))
        val work = WorkSettings(mode = WorkMode.SHIFTS, shifts = listOf(night))
        val s = at(2, 30, DayRecord(shiftId = "n", entry = hm(20, 58)), work, date = day.plusDays(1))
        assertEquals(day, s.date)
        // The dial counts the minutes of the working day: 6:50 of the morning after is 30:50.
        val w = Engine.whatIf(s, StampSlot.EXIT, hm(30, 50))
        assertEquals(hm(30, 50), w.minutes)
        assertEquals(-8, w.delta)
    }

    @Test
    fun `asking changes nothing`() {
        val s = at(16, 50, DayRecord(entry = hm(8, 37)))
        val before = s.data
        Engine.whatIf(s, StampSlot.EXIT, hm(16, 40))
        assertEquals(before, s.data)
        assertNull(s.data.days.getValue(day.toString()).exit)
    }
}
