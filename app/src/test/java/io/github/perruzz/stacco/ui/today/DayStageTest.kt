package io.github.perruzz.stacco.ui.today

import io.github.perruzz.stacco.domain.DayRecord
import io.github.perruzz.stacco.domain.Engine
import io.github.perruzz.stacco.domain.RoundingDirection
import io.github.perruzz.stacco.domain.RoundingSettings
import io.github.perruzz.stacco.domain.ShiftTemplate
import io.github.perruzz.stacco.domain.StaccoData
import io.github.perruzz.stacco.domain.TodaySnapshot
import io.github.perruzz.stacco.domain.WorkMode
import io.github.perruzz.stacco.domain.WorkSettings
import io.github.perruzz.stacco.ui.components.lapTurns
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
        val s = at(9, 30, morning, saturday)
        assertEquals(DayStage.EXTRA, stageOf(s))
        // Nothing is due: the ring is closed from the start and every minute goes past it.
        assertEquals(1f, ringOf(s, DayStage.EXTRA).progress)
        assertEquals(1.5f, ringOf(s, DayStage.EXTRA).lap, 0.001f)
        assertEquals(90, s.extraMinutes)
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
    fun `the lap goes on for two hours, then it is full`() {
        fun lap(h: Int, m: Int) = at(h, m, afternoon).let { ringOf(it, stageOf(it)).lap }
        assertEquals(1f, lap(17, 30), 0.001f)
        assertEquals(1.5f, lap(18, 0), 0.001f)
        assertEquals(2f, lap(18, 30), 0.001f)
        assertEquals(2f, lap(20, 0), 0.001f)
    }

    @Test
    fun `a finished day goes past the ring by what it brings to the bank`() {
        val s = at(18, 0, afternoon.copy(exit = hm(17, 2)))
        val ring = ringOf(s, stageOf(s))
        assertEquals(1f, ring.progress)
        assertEquals(32 / 60f, ring.lap, 0.001f)
        assertEquals(32, s.extraMinutes)
    }

    private fun shiftDay(h: Int, m: Int, record: DayRecord, work: WorkSettings.() -> WorkSettings = { this }): TodaySnapshot {
        val shift = ShiftTemplate(id = "m", name = "Morning", start = hm(7, 0), end = hm(14, 0))
        val data = StaccoData(
            onboardingDone = true,
            work = WorkSettings(mode = WorkMode.SHIFTS, shifts = listOf(shift)).work(),
            days = mapOf(wednesday.toString() to record.copy(shiftId = "m")),
        )
        return Engine.snapshot(data, LocalDateTime.of(wednesday, LocalTime.of(h, m)))
    }

    @Test
    fun `a shift begun early and left on time shows the minutes the bank got`() {
        val s = shiftDay(15, 0, DayRecord(entry = hm(6, 50), exit = hm(14, 0)))
        val ring = ringOf(s, stageOf(s))
        assertEquals(10, s.projection.result!!.delta)
        assertEquals(1f, ring.progress)
        assertEquals(10 / 60f, ring.lap, 0.001f)
        // Left ten minutes before its end, but the hours were all there: the ring closes.
        val even = shiftDay(15, 0, DayRecord(entry = hm(6, 50), exit = hm(13, 50)))
        assertEquals(1f, ringOf(even, stageOf(even)).progress)
        assertEquals(0f, ringOf(even, stageOf(even)).lap)
    }

    @Test
    fun `in after the end of the shift the ring says the hours, not the clock`() {
        val s = shiftDay(17, 0, DayRecord(entry = hm(15, 0), exit = hm(15, 42)))
        assertEquals(0.1f, ringOf(s, stageOf(s)).progress, 0.001f)
        assertEquals(-2f, ringOf(s, stageOf(s)).lap)
    }

    private fun rounded(exit: Int, tolerance: Int = 0): TodaySnapshot {
        val rounding = RoundingSettings(stepMinutes = 15, entry = RoundingDirection.UP, exit = RoundingDirection.DOWN, toleranceMinutes = tolerance)
        val data = StaccoData(onboardingDone = true, work = WorkSettings(rounding = rounding), days = mapOf(wednesday.toString() to afternoon.copy(exit = exit)))
        return Engine.snapshot(data, LocalDateTime.of(wednesday, LocalTime.of(18, 0)))
    }

    @Test
    fun `with rounded stamps the ring follows the counted times`() {
        // Out at 16:44 counts as 16:30: nothing past the ring, though the clock says fourteen minutes.
        rounded(hm(16, 44)).let { s ->
            assertEquals(1f, ringOf(s, stageOf(s)).progress)
            assertEquals(0f, ringOf(s, stageOf(s)).lap)
        }
        // Out at 16:26 with five minutes of tolerance is 16:30: the day is whole, and so is the ring.
        rounded(hm(16, 26), tolerance = 5).let { s ->
            assertEquals(0, s.projection.result!!.delta)
            assertEquals(1f, ringOf(s, stageOf(s)).progress)
        }
    }

    @Test
    fun `with recovery hours nothing goes past the ring`() {
        val live = at(17, 0, afternoon.copy(recoveryMinutes = 30))
        assertEquals(DayStage.OVERTIME, stageOf(live))
        assertEquals(0f, ringOf(live, stageOf(live)).lap)
        assertEquals(0, live.extraMinutes)
        val done = at(18, 0, afternoon.copy(recoveryMinutes = 30, exit = hm(17, 0)))
        assertEquals(0f, ringOf(done, stageOf(done)).lap)
        assertEquals(1f, ringOf(done, stageOf(done)).progress)
    }

    @Test
    fun `leaving now is worth the minutes past the hours due, break and permit included`() {
        assertEquals(0, at(16, 29, afternoon).extraMinutes)
        assertEquals(0, at(16, 30, afternoon).extraMinutes)
        assertEquals(12, at(16, 42, afternoon).extraMinutes)
        // No break stamped: the minimum one is taken away all the same.
        assertEquals(12, at(16, 42, morning).extraMinutes)
        assertEquals(132, at(16, 42, afternoon.copy(leaveMinutes = 120)).extraMinutes)
        assertEquals(0, at(9, 0, DayRecord()).extraMinutes)
    }

    @Test
    fun `an hour is a turn, one way or the other`() {
        assertEquals(0f, lapTurns(0))
        assertEquals(1 / 60f, lapTurns(1), 0.0001f)
        assertEquals(-1 / 60f, lapTurns(-1), 0.0001f)
        assertEquals(1f, lapTurns(60))
        assertEquals(-1.5f, lapTurns(-90))
        assertEquals(2f, lapTurns(300))
        assertEquals(-2f, lapTurns(-300))
    }

    @Test
    fun `a day left early stays open, and says by how much`() {
        val s = at(18, 0, afternoon.copy(exit = hm(15, 39)))
        val ring = ringOf(s, stageOf(s))
        assertEquals(459 / 510f, ring.progress, 0.001f)
        assertEquals(-51 / 60f, ring.lap, 0.001f)
    }

    @Test
    fun `nothing is missing until the day is over`() {
        for (s in listOf(at(9, 0, morning), at(12, 10, lunch), at(16, 28, afternoon))) assertEquals(0f, ringOf(s, stageOf(s)).lap)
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
