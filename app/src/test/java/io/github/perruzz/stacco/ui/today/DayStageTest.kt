package io.github.perruzz.stacco.ui.today

import io.github.perruzz.stacco.domain.DayRecord
import io.github.perruzz.stacco.domain.Engine
import io.github.perruzz.stacco.domain.StaccoData
import io.github.perruzz.stacco.domain.TodaySnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Where the day stands: what the ring draws and the words that go with it. */
class DayStageTest {

    private val wednesday = LocalDate.of(2026, 12, 16)

    private fun hm(h: Int, m: Int) = h * 60 + m

    private fun at(h: Int, m: Int, record: DayRecord, date: LocalDate = wednesday): TodaySnapshot =
        Engine.snapshot(StaccoData(onboardingDone = true, days = mapOf(date.toString() to record)), LocalDateTime.of(date, LocalTime.of(h, m)))

    private val morning = DayRecord(entry = hm(8, 0))
    private val lunch = morning.copy(breakOut = hm(12, 0))
    private val afternoon = lunch.copy(breakIn = hm(12, 30))

    @Test
    fun `a day goes from ready to done`() {
        assertEquals(DayStage.READY, stageOf(at(7, 50, DayRecord(note = "x"))))
        assertEquals(DayStage.WORKING, stageOf(at(10, 0, morning)))
        assertEquals(DayStage.BREAK, stageOf(at(12, 10, lunch)))
        assertEquals(DayStage.WORKING, stageOf(at(16, 29, afternoon)))
        assertEquals(DayStage.OVERTIME, stageOf(at(16, 30, afternoon)))
        assertEquals(DayStage.DONE, stageOf(at(17, 0, afternoon.copy(exit = hm(16, 30)))))
    }

    @Test
    fun `a Saturday worked all the same is extra, not overtime`() {
        val saturday = LocalDate.of(2026, 12, 19)
        val s = at(11, 0, morning, saturday)
        assertEquals(DayStage.EXTRA, stageOf(s))
        assertEquals(0f, ringOf(s, DayStage.EXTRA).progress)
        assertNull(momentOf(s))
    }

    @Test
    fun `the ring goes from the entry to the exit, the break in its place`() {
        // 8:00-16:30, eight and a half hours: 14:21 is three quarters of them past the entry, less a minute.
        val s = at(14, 22, afternoon)
        val ring = ringOf(s, stageOf(s))
        assertEquals(382 / 510f, ring.progress, 0.001f)
        val (from, to) = ring.breakSpan!!
        assertEquals(240 / 510f, from, 0.001f)
        assertEquals(270 / 510f, to, 0.001f)
        assertEquals(0f, ring.lap)
    }

    @Test
    fun `on a break its stretch ends at the head of the ring`() {
        val s = at(12, 10, lunch)
        val ring = ringOf(s, stageOf(s))
        assertEquals(ring.progress, ring.breakSpan!!.second, 0.0001f)
    }

    @Test
    fun `past the exit the ring is closed and a second lap counts the hour`() {
        val s = at(16, 45, afternoon)
        val ring = ringOf(s, stageOf(s))
        assertEquals(1f, ring.progress)
        assertEquals(0.25f, ring.lap, 0.001f)
    }

    @Test
    fun `a day left early stays open`() {
        val s = at(18, 0, afternoon.copy(exit = hm(15, 39)))
        val ring = ringOf(s, stageOf(s))
        assertEquals(459 / 510f, ring.progress, 0.001f)
        assertEquals(0f, ring.lap)
    }

    @Test
    fun `there is a word at the turning points and silence in between`() {
        assertEquals(Moment.START, momentOf(at(8, 5, morning)))
        assertNull(momentOf(at(9, 30, morning)))
        assertEquals(Moment.HALFWAY, momentOf(at(11, 55, morning)))
        assertEquals(Moment.LUNCH, momentOf(at(12, 10, lunch)))
        assertEquals(Moment.BREAK, momentOf(at(10, 10, DayRecord(entry = hm(8, 0), breakOut = hm(10, 0)))))
        assertEquals(Moment.BACK, momentOf(at(12, 35, afternoon)))
        assertNull(momentOf(at(14, 30, afternoon)))
        assertEquals(Moment.LAST_HOUR, momentOf(at(15, 45, afternoon)))
        assertEquals(Moment.LAST_MINUTES, momentOf(at(16, 22, afternoon)))
        assertEquals(Moment.OVERTIME, momentOf(at(16, 40, afternoon)))
        assertNull(momentOf(at(17, 0, afternoon.copy(exit = hm(16, 30)))))
    }

    @Test
    fun `the last hour of a Friday knows what comes next`() {
        val friday = LocalDate.of(2026, 12, 18)
        assertEquals(Moment.LAST_HOUR_WEEKEND, momentOf(at(15, 45, afternoon, friday)))
        assertNotNull(momentOf(at(16, 40, afternoon, friday)))
    }

    @Test
    fun `extra time adds nothing on a day of recovery, and nothing is said about it`() {
        val s = at(16, 40, afternoon.copy(recoveryMinutes = 30))
        assertNull(momentOf(s))
    }
}
