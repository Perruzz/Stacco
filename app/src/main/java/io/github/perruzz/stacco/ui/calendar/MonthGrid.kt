package io.github.perruzz.stacco.ui.calendar

import android.content.res.Resources
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangedIgnoreConsumed
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.perruzz.stacco.R
import io.github.perruzz.stacco.domain.DayType
import io.github.perruzz.stacco.domain.StaccoData
import io.github.perruzz.stacco.domain.WorkCalendar
import io.github.perruzz.stacco.ui.LiveDay
import io.github.perruzz.stacco.ui.components.bankLap
import io.github.perruzz.stacco.ui.components.dayLine
import io.github.perruzz.stacco.ui.components.lapTurns
import io.github.perruzz.stacco.ui.components.ringOpening
import io.github.perruzz.stacco.ui.oncall.OnCallBadgeSize
import io.github.perruzz.stacco.ui.oncall.RecoveryIcon
import io.github.perruzz.stacco.ui.theme.Motion
import io.github.perruzz.stacco.ui.theme.StaccoColors
import io.github.perruzz.stacco.ui.theme.StaccoTheme
import io.github.perruzz.stacco.ui.theme.containerOf
import io.github.perruzz.stacco.ui.theme.shiftColorOf
import io.github.perruzz.stacco.ui.theme.shiftContainerOf
import io.github.perruzz.stacco.ui.today.icon
import io.github.perruzz.stacco.ui.util.Fmt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import androidx.compose.animation.Animatable as ColorAnimatable

/** The room between two days of a week, and between two weeks. */
internal val DAY_GAP = 5.dp
internal val WEEK_GAP = 5.dp

/** The circle of a day. */
private val DAY_RING = 36.dp

/** The corner of a day's cell: its frame when picked, its ribbon and its ripple. */
private val DAY_CORNER = 17.dp

/** The lap outside a ring goes past its cell by about two dp: room for it where the pages of the months end. */
internal val LAP_ROOM = 3.dp

/** How faint the days of the months around are. */
private const val FAINT = 0.28f

/** How much a picked day steps back into its frame, with the lap outside its ring. */
private const val PICKED_STEP = 0.17f

/** A day's number in its circle and a line under it, as tall as the fonts make it. */
@Composable
internal fun dayCellHeight(): Dp = DAY_RING + 4.dp + with(LocalDensity.current) { 15.sp.toDp() }

/** The first day on the grid of [month], maybe one of the month before. */
private fun startOf(month: YearMonth, firstDow: DayOfWeek): LocalDate {
    val first = month.atDay(1)
    return first.minusDays(((first.dayOfWeek.value - firstDow.value + 7) % 7).toLong())
}

/** How many weeks [month] is spread over. */
internal fun weeksOf(month: YearMonth, firstDow: DayOfWeek): Int =
    ((month.atDay(1).dayOfWeek.value - firstDow.value + 7) % 7 + month.lengthOfMonth() + 6) / 7

/** From the first to the last day on the grid of [month], those of the months around it included. */
internal fun gridOf(month: YearMonth, firstDow: DayOfWeek): ClosedRange<LocalDate> =
    startOf(month, firstDow).let { it..it.plusDays(weeksOf(month, firstDow) * 7 - 1L) }

/** The days picked on a grid: the same ones are the same, and the months beside it are left alone. */
@Immutable
internal data class Picks(val days: Set<LocalDate>)

// --- What a day shows ---------------------------------------------------------------------------

/** The little pictures of the grid. */
internal enum class DayMark { SMART, TRAVEL, VACATION, SICK, HOLIDAY, RECOVERY }

private fun markOf(type: DayType): DayMark? = when (type) {
    DayType.OFFICE -> null
    DayType.SMART -> DayMark.SMART
    DayType.TRAVEL -> DayMark.TRAVEL
    DayType.VACATION -> DayMark.VACATION
    DayType.SICK -> DayMark.SICK
    DayType.HOLIDAY -> DayMark.HOLIDAY
}

/** Everything a day of the month shows, worked out once: drawing it takes no composition at all. */
@Immutable
internal data class DayLook(
    val date: LocalDate,
    val inMonth: Boolean,
    val isToday: Boolean,
    /** What it is: when it changes the day gives a little jump. */
    val kind: Any?,
    val ink: Color,
    /** The ribbon of a period, and whether it comes from the day before and goes on into the next. */
    val fill: Color,
    val joinsBefore: Boolean,
    val joinsAfter: Boolean,
    /** The disc behind the number. */
    val disc: Color,
    /** How much of the hours due was worked, null when there is no ring to fill; past them, see [lapTurns]. */
    val share: Float?,
    val turns: Float,
    val ring: Color,
    /** Under the number: a few letters, a picture or a dot. */
    val note: String?,
    val noteInk: Color,
    val mark: DayMark?,
    val dot: Color?,
    /** Clear of the lap outside the ring, which comes down to the line under the number on the longest days. */
    val lower: Boolean,
    val onCall: Boolean,
)

/** The colours of the grid, gathered once for all of its days. */
@Immutable
internal data class DayInks(val c: StaccoColors, val scheme: ColorScheme, val dark: Boolean)

/**
 * The days on the grid of [month]. One spent at the office is a small ring, as full as the hours that
 * were due, like the big one of Today: what goes past them runs on outside it, a golden turn an hour,
 * and what is missing goes back the other way, in red. Any other kind fills its cell and flows into the
 * next day of the same kind; a working day still to come is an empty ring, a day off just its number.
 */
internal fun looksOf(
    month: YearMonth,
    data: StaccoData,
    calendar: WorkCalendar,
    today: LocalDate,
    live: LiveDay?,
    firstDow: DayOfWeek,
    inks: DayInks,
): List<DayLook> {
    val start = startOf(month, firstDow)
    val dates = List(weeksOf(month, firstDow) * 7) { start.plusDays(it.toLong()) }
    val types = dates.map { calendar.effectiveType(it) }
    val c = inks.c
    val scheme = inks.scheme
    fun deltaInk(minutes: Int) = if (minutes > 0) c.positive else if (minutes < 0) c.negative else scheme.onSurfaceVariant

    // Days of the same kind in a row are one period, drawn as one ribbon.
    fun ribbon(i: Int): DayType? = if (dates[i].month == month.month) types[i].takeIf { it != DayType.OFFICE } else null

    return dates.mapIndexed { i, date ->
        val inMonth = date.month == month.month
        val type = types[i]
        val office = type == DayType.OFFICE
        val record = calendar.record(date)
        val explicitOrWorked = record?.type != null || record?.hasStamps == true
        val result = calendar.result(date)
        val delta = if (office) result?.delta else null
        val isToday = date == today
        val holiday = calendar.holiday(date)
        val shift = calendar.shift(date).takeIf { office }
        val running = live?.takeIf { it.date == date }
        // How much of the hours due was worked: null when there is no ring to fill.
        val share = when {
            !inMonth || !office -> null
            result != null -> if (result.required > 0) (result.worked.toFloat() / result.required).coerceIn(0f, 1f) else 1f
            // At work on a day off nothing is due: closed from the start, it all goes past it.
            running != null -> running.share ?: if (running.extra > 0) 1f else 0f
            else -> 0f
        }
        var note: String? = null
        var noteInk = Color.Unspecified
        var mark: DayMark? = null
        var dot: Color? = null
        when {
            shift != null -> {
                val counts = delta != null && delta != 0
                note = if (counts) Fmt.compact(delta) else shift.code
                noteInk = if (counts) deltaInk(delta) else shiftColorOf(shift.color, inks.dark)
            }
            delta != null -> {
                note = Fmt.compact(delta)
                noteInk = deltaInk(delta)
            }
            type != null && !office -> mark = markOf(type)
            data.onCall.enabled && (record?.recoveryMinutes ?: 0) > 0 && record?.hasStamps != true -> mark = DayMark.RECOVERY
            // Stamps with no result yet: the day under way, or a past one to be fixed.
            record?.hasStamps == true -> dot = if (date < (live?.date ?: today)) c.vacation else c.office
            holiday != null -> mark = DayMark.HOLIDAY
        }
        val kind = ribbon(i)
        val dow = i % 7
        DayLook(
            date = date,
            inMonth = inMonth,
            isToday = isToday,
            kind = shift?.id to type,
            ink = when {
                isToday && inMonth -> scheme.onPrimary
                calendar.isScheduled(date) || explicitOrWorked || holiday != null -> scheme.onSurface
                else -> scheme.onSurfaceVariant.copy(alpha = 0.72f)
            },
            fill = if (!inMonth || office || type == null) Color.Transparent else c.containerOf(type),
            joinsBefore = kind != null && dow > 0 && ribbon(i - 1) == kind,
            joinsAfter = kind != null && dow < 6 && ribbon(i + 1) == kind,
            disc = when {
                !inMonth -> Color.Transparent
                isToday -> scheme.primary
                shift != null -> shiftContainerOf(shift.color, inks.dark)
                office && explicitOrWorked && result == null -> c.officeContainer
                else -> Color.Transparent
            },
            share = share,
            turns = if (share == null) 0f else lapTurns(delta ?: running?.extra ?: 0),
            ring = shift?.let { shiftColorOf(it.color, inks.dark) } ?: c.office,
            note = note,
            noteInk = noteInk,
            mark = mark,
            dot = dot,
            lower = office,
            onCall = inMonth && data.onCall.enabled && record?.onCall == true,
        )
    }
}

// --- What the grids share -----------------------------------------------------------------------

/**
 * The numbers and the few letters of the days, laid out once for every month: going from one to the
 * other there is hardly a text left to measure.
 */
@Stable
internal class DayFigures(private val measurer: TextMeasurer, density: Density, private val number: TextStyle, private val note: TextStyle) {
    private val numberRoom = with(density) { (DAY_RING - 11.dp).roundToPx() }
    private val numbers = HashMap<Int, TextLayoutResult>()
    private val notes = HashMap<Pair<String, Int>, TextLayoutResult>()

    /** Within its ring, whatever the size of the fonts. */
    fun number(day: Int, today: Boolean): TextLayoutResult = numbers.getOrPut(if (today) -day else day) {
        fit(day.toString(), number.copy(fontWeight = if (today) FontWeight.ExtraBold else FontWeight.Bold), numberRoom, 7.sp)
    }

    /** With large fonts "−1h05" is wider than its cell: it shrinks to fit, never cut. */
    fun note(text: String, room: Int): TextLayoutResult {
        if (notes.size > 400) notes.clear()
        return notes.getOrPut(text to room) { fit(text, note, room, 6.sp) }
    }

    private fun fit(text: String, style: TextStyle, room: Int, min: TextUnit): TextLayoutResult {
        val whole = measurer.measure(text, style, softWrap = false, maxLines = 1)
        if (whole.size.width <= room) return whole
        var size = floor(style.fontSize.value * room / whole.size.width * 4f) / 4f
        while (true) {
            val shrunk = measurer.measure(text, style.copy(fontSize = size.sp), softWrap = false, maxLines = 1)
            if (shrunk.size.width <= room || size <= min.value) return shrunk
            size -= 0.25f
        }
    }
}

@Composable
internal fun rememberDayFigures(): DayFigures {
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val density = LocalDensity.current
    val number = MaterialTheme.typography.titleSmall
    val note = MaterialTheme.typography.labelSmall
    return remember(measurer, density, number, note) {
        DayFigures(measurer, density, number, note.copy(letterSpacing = 0.sp, lineHeight = 14.sp))
    }
}

/** The pictures of the grid, made once for every month. */
@Immutable
internal class DayMarks(private val marks: List<Painter>, val call: Painter, val check: Painter) {
    operator fun get(mark: DayMark): Painter = marks[mark.ordinal]
}

@Composable
internal fun rememberDayMarks(): DayMarks {
    val marks = DayMark.entries.map { mark ->
        rememberVectorPainter(
            when (mark) {
                DayMark.SMART -> DayType.SMART.icon
                DayMark.TRAVEL -> DayType.TRAVEL.icon
                DayMark.VACATION -> DayType.VACATION.icon
                DayMark.SICK -> DayType.SICK.icon
                DayMark.HOLIDAY -> DayType.HOLIDAY.icon
                DayMark.RECOVERY -> RecoveryIcon
            },
        )
    }
    val call = rememberVectorPainter(Icons.Rounded.Call)
    val check = rememberVectorPainter(Icons.Rounded.Check)
    return remember { DayMarks(marks, call, check) }
}

// --- What moves ---------------------------------------------------------------------------------

/**
 * What is moving in a day. It is made the first time something changes there: a month that comes in has
 * none, and its days cost nothing but their drawing.
 */
private class DayMotion(look: DayLook, picked: Boolean) {
    val fill = ColorAnimatable(look.fill)
    val before = Animatable(if (look.joinsBefore) 1f else 0f)
    val after = Animatable(if (look.joinsAfter) 1f else 0f)
    val share = Animatable(look.share ?: 0f)
    val turns = Animatable(look.turns)
    val pick = Animatable(if (picked) 1f else 0f)
    val pop = Animatable(1f)
    val press = Animatable(1f)
    var fingers = 0
}

/** The motion of a month: what changes in its days, one by one, and the touch on them. */
@Stable
private class MonthMotion(private val scope: CoroutineScope, private var looks: List<DayLook>, private var picks: Set<LocalDate>) {
    private val days = mutableStateListOf<DayMotion?>().apply { repeat(looks.size) { add(null) } }

    operator fun get(index: Int): DayMotion? = days[index]

    /** For a day nothing has moved in yet: later its [DayMotion.pick] says it. */
    fun picked(look: DayLook): Boolean = look.date in picks

    private fun moving(index: Int): DayMotion =
        days[index] ?: DayMotion(looks[index], looks[index].date in picks).also { days[index] = it }

    /** From what the days showed to what they show now. [landed] is whether they are all there already. */
    fun turn(to: List<DayLook>, picked: Set<LocalDate>, landed: Boolean) {
        if (to === looks && picked == picks) return
        for (i in to.indices) {
            val old = looks[i]
            val new = to[i]
            val was = old.date in picks
            val now = new.date in picked
            if (old == new && was == now) continue
            val day = moving(i)
            if (old.fill != new.fill) scope.launch {
                // It fades in and out in its own colour: from plain "transparent", which is black, a ribbon
                // went through a muddy brown on its way.
                if (day.fill.value.alpha == 0f) day.fill.snapTo(new.fill.copy(alpha = 0f))
                day.fill.animateTo(if (new.fill.alpha == 0f) day.fill.value.copy(alpha = 0f) else new.fill, tween(320))
            }
            if (old.joinsBefore != new.joinsBefore) scope.launch { day.before.animateTo(if (new.joinsBefore) 1f else 0f, spring(dampingRatio = 0.7f, stiffness = 300f)) }
            if (old.joinsAfter != new.joinsAfter) scope.launch { day.after.animateTo(if (new.joinsAfter) 1f else 0f, spring(dampingRatio = 0.7f, stiffness = 300f)) }
            if (old.share != new.share) scope.launch { day.share.animateTo(new.share ?: 0f, spring(dampingRatio = 0.9f, stiffness = 120f)) }
            if (old.turns != new.turns) scope.launch { day.turns.animateTo(new.turns, spring(dampingRatio = 0.9f, stiffness = 120f)) }
            if (was != now) scope.launch { day.pick.animateTo(if (now) 1f else 0f, spring(dampingRatio = 0.55f, stiffness = 500f)) }
            // A little pop when a shift is (re)assigned, a type changes or the day is picked.
            if (landed && (was != now || old.kind != new.kind)) scope.launch {
                day.pop.snapTo(0.82f)
                day.pop.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 520f))
            }
        }
        looks = to
        picks = picked
    }

    /**
     * One ripple for the whole month, under what is drawn and where the finger is, and another to take
     * over while the last one fades: a ripple of its own for each day was a layer each, never used.
     */
    val spots = List(2) { Spot() }
    private var last = 0

    class Spot {
        var day by mutableIntStateOf(0)
        val source = MutableInteractionSource()
    }

    private val held = HashMap<Any, Spot>()

    fun touch(index: Int, interaction: Interaction) {
        val began: Any = when (interaction) {
            is PressInteraction.Release -> interaction.press
            is PressInteraction.Cancel -> interaction.press
            is HoverInteraction.Exit -> interaction.enter
            is FocusInteraction.Unfocus -> interaction.focus
            else -> interaction
        }
        if (began === interaction) {
            last = 1 - last
            held[interaction] = spots[last].also { it.day = index }
        }
        (if (began === interaction) held[began] else held.remove(began))?.source?.tryEmit(interaction)

        val down = when (interaction) {
            is PressInteraction.Press -> 1
            is PressInteraction.Release, is PressInteraction.Cancel -> -1
            else -> return
        }
        val day = moving(index)
        day.fingers = (day.fingers + down).coerceAtLeast(0)
        val pressed = day.fingers > 0
        scope.launch {
            if (pressed) {
                day.press.animateTo(PRESSED, spring(dampingRatio = 0.7f, stiffness = 1400f))
            } else {
                // A quick tap is over before it shows: it goes down all the same, then springs back.
                val seen = PRESSED + (1f - PRESSED) * 0.4f
                if (day.press.value > seen) day.press.animateTo(seen, tween(60))
                day.press.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 560f))
            }
        }
    }

    private companion object {
        const val PRESSED = 0.88f
    }
}

/** The touch on a day, told to its month, which has one ripple for all. */
private class DayTouch(private val index: Int, private val motion: MonthMotion) : MutableInteractionSource {
    override val interactions: Flow<Interaction> = emptyFlow()
    override suspend fun emit(interaction: Interaction) = motion.touch(index, interaction)
    override fun tryEmit(interaction: Interaction): Boolean {
        motion.touch(index, interaction)
        return true
    }
}

/** Where the days are, in pixels: seven to a week, the few pixels left over given to the first ones. */
private class DayPlaces(width: Int, density: Density, cellHeight: Dp) {
    private val room = with(density) { LAP_ROOM.roundToPx() }
    private val gap = with(density) { DAY_GAP.roundToPx() }
    private val step = with(density) { cellHeight.roundToPx() + WEEK_GAP.roundToPx() }
    val height = with(density) { cellHeight.roundToPx() }
    private val widths: IntArray
    private val lefts = IntArray(7)

    init {
        val whole = width - 2 * room - 6 * gap
        val one = (whole / 7f).roundToInt()
        var rest = whole - one * 7
        widths = IntArray(7) {
            val more = rest.sign
            rest -= more
            one + more
        }
        var x = room
        for (dow in 0 until 7) {
            lefts[dow] = x
            x += widths[dow] + gap
        }
    }

    fun left(index: Int) = lefts[index % 7]
    fun width(index: Int) = widths[index % 7]
    fun top(index: Int) = room + index / 7 * step
}

// --- The grid -----------------------------------------------------------------------------------

/**
 * The days of a month. They are drawn, not composed: a cell made of rows, texts, animations and layers
 * of its own, forty-two times over, took the time of two or three frames each time a month came in, just
 * as it was sliding. Here a month is four drawings, one over the other, and of a day only its touch and
 * its words for TalkBack are left. While the rings draw themselves, the rings alone are drawn again.
 */
@Composable
internal fun MonthGrid(
    month: YearMonth,
    data: StaccoData,
    calendar: WorkCalendar,
    today: LocalDate,
    live: LiveDay?,
    firstDow: DayOfWeek,
    picks: Picks,
    figures: DayFigures,
    marks: DayMarks,
    /** As the screen opens the days land one after the other; later a month comes in with all of them. */
    lands: Boolean,
    /** The month in front, whose rings draw themselves, and one out of sight, where they start over. */
    facing: () -> Boolean,
    gone: () -> Boolean,
    clickLabel: String?,
    onDayClick: (LocalDate) -> Unit,
    onRangeStart: (LocalDate) -> Unit,
    onRangeExtend: (LocalDate) -> Unit,
    onRangeEnd: () -> Unit,
    isRanging: () -> Boolean,
) {
    val start = remember(month, firstDow) { startOf(month, firstDow) }
    val inks = DayInks(StaccoTheme.colors, MaterialTheme.colorScheme, StaccoTheme.dark)
    // Only the month of the day under way follows the clock.
    val here = live?.takeIf { ChronoUnit.DAYS.between(start, it.date) in 0 until 42 }
    val reference = live?.date ?: today
    val looks = remember(month, data, calendar, today, here, reference, firstDow, inks) {
        looksOf(month, data, calendar, today, here ?: live, firstDow, inks)
    }

    // One wave for the whole month: every day follows it a little after the one before. The rings
    // draw themselves behind it, slowly enough to be seen closing and, some, going past.
    val wave = remember(month) { Animatable(if (lands) 0f else 1f) }
    val round = remember(month) { Animatable(0f) }
    LaunchedEffect(month) { if (wave.value < 1f) wave.animateTo(1f, tween(780, easing = LinearEasing)) }
    LaunchedEffect(month) {
        snapshotFlow { if (facing()) 1 else if (gone()) -1 else 0 }.collectLatest { now ->
            if (now > 0) round.animateTo(1f, tween(1700, delayMillis = 120, easing = LinearEasing)) else if (now < 0) round.snapTo(0f)
        }
    }

    val scope = rememberCoroutineScope()
    val motion = remember(month, looks.size) { MonthMotion(scope, looks, picks.days) }
    val density = LocalDensity.current
    val cellHeight = dayCellHeight()
    val paint = remember(month, motion, density, cellHeight, figures, marks) { MonthPaint(motion, density, cellHeight, figures, marks, wave, round) }
    SideEffect {
        motion.turn(looks, picks.days, landed = wave.value == 1f)
        paint.show(looks, inks)
    }

    val click by rememberUpdatedState(onDayClick)
    val startRange by rememberUpdatedState(onRangeStart)
    val extendRange by rememberUpdatedState(onRangeExtend)
    val endRange by rememberUpdatedState(onRangeEnd)
    val ranging by rememberUpdatedState(isRanging)
    val haptics = LocalHapticFeedback.current
    val selectLabel = stringResource(R.string.a11y_select_days)
    val words = rememberDayWords(looks, data, calendar, today, reference, still = { !gone() && facing() })

    Layout(
        content = {
            // Bottom to top: the ribbons of the periods, the touch, the discs, the rings, the numbers.
            Spacer(Modifier.graphicsLayer().drawBehind { with(paint) { ribbons() } })
            for (spot in motion.spots) RippleSpot(spot, motion, paint)
            Spacer(Modifier.graphicsLayer().drawBehind { with(paint) { discs() } })
            Spacer(Modifier.graphicsLayer().drawBehind { with(paint) { rings() } })
            Spacer(Modifier.graphicsLayer().drawBehind { with(paint) { numbers() } })
            looks.forEachIndexed { i, look ->
                // The faded days of the months around have neither touch nor words, or TalkBack would stop on
                // each to say nothing.
                if (look.inMonth) DayTarget(
                    touch = remember(motion, i) { DayTouch(i, motion) },
                    said = words?.get(i) ?: look.date.dayOfMonth.toString(),
                    picked = look.date in picks.days,
                    clickLabel = clickLabel,
                    selectLabel = selectLabel,
                    onLongClick = { startRange(look.date) },
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                        click(look.date)
                    },
                )
            }
        },
        modifier = Modifier.pointerInput(start, cellHeight) {
            // Press and hold a day, then drag across the others to pick them all.
            val gapX = DAY_GAP.toPx()
            val rowStep = (cellHeight + WEEK_GAP).toPx()
            val room = LAP_ROOM.toPx()
            val weeks = looks.size / 7
            fun dayAt(p: Offset): LocalDate {
                val cell = (size.width - 2 * room - 6 * gapX) / 7f
                val col = ((p.x - room) / (cell + gapX)).toInt().coerceIn(0, 6)
                // Under the last week there are no days: a finger that went on down picked some of the next month, out of sight.
                val row = ((p.y - room) / rowStep).toInt().coerceIn(0, weeks - 1)
                return start.plusDays((row * 7 + col).toLong())
            }
            // The long press itself is handled by the day (so that letting go is not also a tap);
            // from then on the finger picks every day it crosses, until it is lifted.
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                do {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull() ?: break
                    // After its long press the day consumes the moves: read them anyway.
                    if (ranging() && change.pressed && change.positionChangedIgnoreConsumed()) {
                        change.consume()
                        extendRange(dayAt(change.position))
                    }
                } while (event.changes.any { it.pressed })
                if (ranging()) endRange()
            }
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val places = paint.placesFor(width)
        val height = places.top(looks.lastIndex) + places.height
        val whole = Constraints.fixed(width, height)
        // The four drawings and, among them, the two ripples.
        val layers = List(LAYERS) { measurables[it].measure(whole) }
        val inMonth = looks.indices.filter { looks[it].inMonth }
        val days = inMonth.mapIndexed { n, i -> measurables[LAYERS + n].measure(Constraints.fixed(places.width(i), places.height)) }
        layout(width, height) {
            layers.forEach { it.place(0, 0) }
            days.forEachIndexed { n, day -> day.place(places.left(inMonth[n]), places.top(inMonth[n])) }
        }
    }
}

private const val LAYERS = 6

/** The ripple of the day under the finger, cut to its cell. */
@Composable
private fun RippleSpot(spot: MonthMotion.Spot, motion: MonthMotion, paint: MonthPaint) {
    Layout(
        content = {
            Box(
                Modifier
                    .graphicsLayer {
                        val scale = motion[spot.day]?.press?.value ?: 1f
                        scaleX = scale
                        scaleY = scale
                        shape = RoundedCornerShape(DAY_CORNER)
                        clip = true
                    }
                    .indication(spot.source, ripple()),
            )
        },
    ) { measurables, constraints ->
        val places = paint.placesFor(constraints.maxWidth)
        val at = spot.day
        val ripple = measurables.single().measure(Constraints.fixed(places.width(at), places.height))
        layout(constraints.maxWidth, constraints.maxHeight) { ripple.place(places.left(at), places.top(at)) }
    }
}

/** What is left of a day once it is drawn: something to touch, with its words for TalkBack ("16 +10m" says nothing). */
@Composable
private fun DayTarget(
    touch: MutableInteractionSource,
    said: String,
    picked: Boolean,
    clickLabel: String?,
    selectLabel: String,
    onLongClick: () -> Unit,
    onClick: () -> Unit,
) {
    Spacer(
        Modifier
            .combinedClickable(
                interactionSource = touch,
                indication = null,
                hapticFeedbackEnabled = false,
                onClickLabel = clickLabel,
                onLongClickLabel = selectLabel,
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .clearAndSetSemantics {
                contentDescription = said
                if (picked) selected = true
            },
    )
}

/**
 * What TalkBack says of the days, written away from the main thread once the month has come to rest:
 * thirty dates in full and all they show were a good part of the time it took a month to come in.
 */
@Composable
private fun rememberDayWords(
    looks: List<DayLook>,
    data: StaccoData,
    calendar: WorkCalendar,
    today: LocalDate,
    reference: LocalDate,
    still: () -> Boolean,
): List<String>? {
    val resources = LocalResources.current
    var words by remember(looks.first().date) { mutableStateOf<List<String>?>(null) }
    LaunchedEffect(looks, resources) {
        snapshotFlow(still).first { it }
        words = withContext(Dispatchers.Default) {
            looks.map { look -> if (look.inMonth) wordsFor(resources, look.date, data, calendar, today, reference) else "" }
        }
    }
    return words
}

private fun wordsFor(resources: Resources, date: LocalDate, data: StaccoData, calendar: WorkCalendar, today: LocalDate, reference: LocalDate): String {
    val type = calendar.effectiveType(date)
    return cellDescription(
        resources = resources,
        date = date,
        today = today,
        record = calendar.record(date),
        type = type,
        shift = calendar.shift(date).takeIf { type == DayType.OFFICE },
        holiday = calendar.holiday(date),
        delta = calendar.delta(date),
        onCallOn = data.onCall.enabled,
        calendar = calendar,
        past = date < reference,
    )
}

// --- The drawing --------------------------------------------------------------------------------

private class MonthPaint(
    private val motion: MonthMotion,
    private val density: Density,
    private val cellHeight: Dp,
    private val texts: DayFigures,
    private val marks: DayMarks,
    private val wave: Animatable<Float, *>,
    private val round: Animatable<Float, *>,
) {
    private var looks by mutableStateOf(emptyList<DayLook>())
    private var inks by mutableStateOf<DayInks?>(null)
    private var places: DayPlaces? = null
    private var placesWidth = -1
    private val ribbon = Path()

    fun show(looks: List<DayLook>, inks: DayInks) {
        this.looks = looks
        this.inks = inks
    }

    fun placesFor(width: Int): DayPlaces =
        places?.takeIf { placesWidth == width } ?: DayPlaces(width, density, cellHeight).also {
            places = it
            placesWidth = width
        }

    /** How much of a day has landed. */
    private fun landed(index: Int): Float {
        val now = wave.value
        return if (now >= 1f) 1f else (now * 1.9f - index / 42f * 0.9f).coerceIn(0f, 1f)
    }

    /** How much of its ring has been drawn. */
    private fun drawn(index: Int): Float {
        val now = round.value
        return if (now >= 1f) 1f else Motion.Travel.transform((now * 1.6f - index / 42f * 0.6f).coerceIn(0f, 1f))
    }

    /** Draws each of the [wanted] days at its place: [draw] gets its size, how opaque it is and what moves in it. */
    private inline fun DrawScope.eachDay(inside: Boolean, wanted: (DayLook) -> Boolean, draw: (Int, DayLook, Float, Float, Float, DayMotion?) -> Unit) {
        val places = placesFor(size.width.roundToInt())
        val canvas = drawContext.canvas
        val h = places.height.toFloat()
        for (i in looks.indices) {
            val look = looks[i]
            if (!wanted(look)) continue
            val v = landed(i)
            if (v <= 0f) continue
            val day = motion[i]
            val w = places.width(i).toFloat()
            var scale = 1f
            // Out and back a little: the days land like drops.
            if (v < 1f) scale = (0.55f + 0.45f * v) * (1f + 0.16f * sin(v * PI.toFloat()) * v)
            if (day != null) {
                scale *= day.pop.value * day.press.value
                if (inside) scale *= 1f - PICKED_STEP * day.pick.value
            } else if (inside && motion.picked(look)) {
                scale *= 1f - PICKED_STEP
            }
            canvas.save()
            canvas.translate(places.left(i).toFloat(), places.top(i).toFloat())
            if (scale != 1f) {
                canvas.translate(w / 2f, h / 2f)
                canvas.scale(scale, scale)
                canvas.translate(-w / 2f, -h / 2f)
            }
            draw(i, look, w, h, (if (look.inMonth) 1f else FAINT) * minOf(1f, v * 1.6f), day)
            canvas.restore()
        }
    }

    /** The periods, and the frame of the days picked. */
    fun DrawScope.ribbons() {
        val primary = inks?.scheme?.primary ?: return
        val corner = DAY_CORNER.toPx()
        val half = DAY_GAP.toPx() / 2f + 0.5f
        eachDay(inside = false, wanted = { true }) { _, look, w, h, alpha, day ->
            val color = day?.fill?.value ?: look.fill
            if (color.alpha > 0f) {
                val before = day?.before?.value ?: if (look.joinsBefore) 1f else 0f
                val after = day?.after?.value ?: if (look.joinsAfter) 1f else 0f
                val left = CornerRadius(corner * (1f - before.coerceIn(0f, 1f)))
                val right = CornerRadius(corner * (1f - after.coerceIn(0f, 1f)))
                ribbon.rewind()
                ribbon.addRoundRect(RoundRect(-half * before, 0f, w + half * after, h, left, right, right, left))
                drawPath(ribbon, color, alpha = alpha)
            }
            val p = day?.pick?.value?.coerceIn(0f, 1f) ?: if (motion.picked(look)) 1f else 0f
            if (p > 0f) {
                val edge = 2.dp.toPx()
                val cell = Size(w, h)
                drawRoundRect(primary.copy(alpha = 0.12f * p), size = cell, cornerRadius = CornerRadius(corner))
                drawRoundRect(primary.copy(alpha = p), Offset(edge / 2f, edge / 2f), Size(w - edge, h - edge), CornerRadius(corner - edge / 2f), Stroke(edge))
            }
        }
    }

    private fun DrawScope.ringStroke() = 2.6.dp.toPx()
    private fun DrawScope.ringRadius() = DAY_RING.toPx() / 2f - ringStroke() / 2f - 0.5.dp.toPx()
    private fun DrawScope.ringCenter(width: Float) = Offset(width / 2f, DAY_RING.toPx() / 2f + 1.dp.toPx())

    fun DrawScope.discs() {
        val groove = inks?.c?.groove ?: return
        val stroke = ringStroke()
        val r = ringRadius()
        val line = Stroke(stroke)
        eachDay(inside = true, wanted = { it.share != null || it.disc.alpha > 0f }) { _, look, w, _, alpha, _ ->
            val at = ringCenter(w)
            if (look.disc.alpha > 0f) drawCircle(look.disc, radius = r - (if (look.isToday && look.share != null) stroke * 1.25f else 0f), center = at, alpha = alpha)
            if (look.share != null) drawCircle(groove, radius = r, center = at, alpha = alpha, style = line)
        }
    }

    fun DrawScope.rings() {
        val c = inks?.c ?: return
        val stroke = ringStroke()
        val r = ringRadius()
        val line = Stroke(stroke, cap = StrokeCap.Round)
        val opening = ringOpening(r, stroke)
        val inner = r + stroke / 2f + 0.7.dp.toPx()
        val thin = 1.5.dp.toPx()
        val broad = 2.6.dp.toPx()
        eachDay(inside = true, wanted = { it.share != null }) { i, look, w, _, alpha, day ->
            val at = ringCenter(w)
            val going = dayLine(day?.share?.value ?: look.share ?: 0f, day?.turns?.value ?: look.turns, drawn(i), opening)
            if (going.ring > 0.004f) {
                drawArc(
                    look.ring,
                    startAngle = -90f,
                    sweepAngle = 360f * going.ring,
                    useCenter = false,
                    topLeft = Offset(at.x - r, at.y - r),
                    size = Size(r * 2, r * 2),
                    alpha = alpha,
                    style = line,
                )
            }
            bankLap(at, inner = inner, line = thin, broad = broad, turns = going.lap, gained = c.gold.fade(alpha), missing = c.negative.fade(alpha))
        }
    }

    private fun Color.fade(alpha: Float): Color = if (alpha == 1f) this else copy(alpha = this.alpha * alpha)

    /** The numbers and what is under them, the badges of the days on call and of those picked. */
    fun DrawScope.numbers() {
        val inks = inks ?: return
        val c = inks.c
        val ring = DAY_RING.roundToPx()
        val above = 1.dp.roundToPx()
        eachDay(inside = true, wanted = { true }) { _, look, w, _, alpha, _ ->
            val number = texts.number(look.date.dayOfMonth, look.isToday)
            drawText(number, look.ink, Offset(middle(w, number.size.width), above + middle(ring.toFloat(), number.size.height)), alpha)
            val under = above + ring + if (look.lower) 1.5.dp.roundToPx() else 0
            val note = look.note
            val mark = look.mark
            val dot = look.dot
            when {
                note != null -> {
                    val text = texts.note(note, w.roundToInt())
                    drawText(text, look.noteInk, Offset(middle(w, text.size.width), under.toFloat()), alpha)
                }
                mark != null -> {
                    val side = 14.dp.roundToPx()
                    picture(marks[mark], middle(w, side), under.toFloat(), side, inkOf(mark, c), alpha)
                }
                dot != null -> {
                    val side = 6.dp.roundToPx()
                    drawCircle(dot, radius = side / 2f, center = Offset(middle(w, side) + side / 2f, under + 3.dp.roundToPx() + side / 2f), alpha = alpha)
                }
            }
            // On call: a dot on the shoulder of the day, clear of its number and of the cell's corner.
            if (look.onCall) {
                val side = OnCallBadgeSize.roundToPx()
                badge(marks.call, 5.dp.roundToPx().toFloat(), 3.dp.roundToPx().toFloat(), side, 7.dp.roundToPx(), c.onCall, c.onCallContainer, alpha)
            }
        }
        // On the corner of the frame, clear of the number and over the ribbon of the next day.
        val scheme = inks.scheme
        eachDay(inside = false, wanted = { true }) { _, look, w, _, alpha, day ->
            val p = day?.pick?.value ?: if (motion.picked(look)) 1f else 0f
            if (p > 0.01f) {
                val side = 16.dp.roundToPx()
                val room = LAP_ROOM.roundToPx()
                val x = w - side + room
                val y = -room.toFloat()
                // A day picked in the month beside is as picked as the others, faint as it is.
                scale(p, Offset(x + side / 2f, y + side / 2f)) {
                    badge(marks.check, x, y, side, 12.dp.roundToPx(), scheme.primary, scheme.onPrimary, if (look.inMonth) alpha else alpha / FAINT)
                }
            }
        }
    }

    private fun inkOf(mark: DayMark, c: StaccoColors): Color = when (mark) {
        DayMark.SMART -> c.smart
        DayMark.TRAVEL -> c.travel
        DayMark.VACATION -> c.vacation
        DayMark.SICK -> c.sick
        DayMark.HOLIDAY -> c.holiday
        DayMark.RECOVERY -> c.onCall
    }

    private fun middle(room: Float, taken: Int): Float = ((room - taken) / 2f).roundToInt().toFloat()

    private fun DrawScope.picture(painter: Painter, x: Float, y: Float, side: Int, tint: Color, alpha: Float) {
        translate(x, y) { with(painter) { draw(Size(side.toFloat(), side.toFloat()), alpha, ColorFilter.tint(tint)) } }
    }

    private fun DrawScope.badge(painter: Painter, x: Float, y: Float, side: Int, inner: Int, color: Color, ink: Color, alpha: Float) {
        drawCircle(color, radius = side / 2f, center = Offset(x + side / 2f, y + side / 2f), alpha = alpha)
        picture(painter, x + (side - inner) / 2, y + (side - inner) / 2, inner, ink, alpha)
    }
}
