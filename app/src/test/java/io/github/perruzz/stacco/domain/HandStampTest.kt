package io.github.perruzz.stacco.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Stamps typed in by hand: which day a clock time belongs to, and what a new entry does to the others. */
class HandStampTest {

    private fun hm(h: Int, m: Int = 0) = h * 60 + m
    private val night = ShiftTemplate(id = "n", name = "Night", start = hm(22), end = hm(6))
    private val morning = ShiftTemplate(id = "m", name = "Morning", start = hm(7), end = hm(14))

    private fun DayRecord.set(slot: StampSlot, minutes: Int?, shift: ShiftTemplate? = null) = Engine.withStamp(this, slot, minutes, shift)

    @Test
    fun `an entry typed wrong and then put right does not leave the exit on the next day`() {
        val wrong = DayRecord().set(StampSlot.ENTRY, hm(18)).set(StampSlot.EXIT, hm(17))
        assertEquals(1440 + hm(17), wrong.exit)
        val right = wrong.set(StampSlot.ENTRY, hm(8))
        assertEquals(DayRecord(entry = hm(8), exit = hm(17)), right)
        // The break with it.
        val whole = DayRecord(entry = hm(18), breakOut = 1440 + hm(12), breakIn = 1440 + hm(12, 30), exit = 1440 + hm(17)).set(StampSlot.ENTRY, hm(8, 30))
        assertEquals(DayRecord(entry = hm(8, 30), breakOut = hm(12), breakIn = hm(12, 30), exit = hm(17)), whole)
    }

    @Test
    fun `an entry typed after the exit is still pointed out`() {
        val day = DayRecord(entry = hm(8), exit = hm(17)).set(StampSlot.ENTRY, hm(18))
        assertEquals(hm(17), day.exit)
        assertTrue(DayIssue.OUT_OF_ORDER in DayCalculator.issues(day))
    }

    @Test
    fun `the exit of a night stays on the next morning when the entry is corrected`() {
        val day = DayRecord(shiftId = "n", entry = hm(21, 58), exit = 1440 + hm(6, 5))
        assertEquals(1440 + hm(6, 5), day.set(StampSlot.ENTRY, hm(22, 10), night).exit)
        assertEquals(1440 + hm(6, 5), day.set(StampSlot.ENTRY, hm(21, 40)).exit)
    }

    @Test
    fun `an entry after midnight belongs to the night it was planned for`() {
        val late = DayRecord(shiftId = "n").set(StampSlot.ENTRY, hm(0, 40), night)
        assertEquals(1440 + hm(0, 40), late.entry)
        assertEquals(1440 + hm(6), late.set(StampSlot.EXIT, hm(6), night).exit)
        assertEquals(hm(21, 30), DayRecord().set(StampSlot.ENTRY, hm(21, 30), night).entry)
        // A shift within its day has no small hours of its own.
        assertEquals(hm(0, 40), DayRecord().set(StampSlot.ENTRY, hm(0, 40), morning).entry)
        assertEquals(hm(7, 5), DayRecord().set(StampSlot.ENTRY, hm(7, 5), morning).entry)
    }

    @Test
    fun `on a night shift the exit may be entered first`() {
        val day = DayRecord(shiftId = "n").set(StampSlot.EXIT, hm(6), night).set(StampSlot.ENTRY, hm(22), night)
        assertEquals(hm(22) to 1440 + hm(6), day.entry to day.exit)
    }

    @Test
    fun `taking a stamp away leaves the others alone`() {
        val day = DayRecord(entry = hm(22), exit = 1440 + hm(6))
        assertEquals(day.copy(entry = null), day.set(StampSlot.ENTRY, null))
        assertEquals(day.copy(exit = null), day.set(StampSlot.EXIT, null))
    }

    @Test
    fun `every other stamp goes as it did`() {
        val day = DayRecord(entry = hm(22))
        assertEquals(1440 + hm(0, 15), day.set(StampSlot.BREAK_OUT, hm(0, 15)).breakOut)
        assertEquals(hm(23, 15), day.set(StampSlot.BREAK_OUT, hm(23, 15)).breakOut)
    }
}
