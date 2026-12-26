package io.github.perruzz.stacco.ui.calendar

import android.content.res.Resources
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.perruzz.stacco.R
import io.github.perruzz.stacco.data.replaceFile
import io.github.perruzz.stacco.domain.ActiveDay
import io.github.perruzz.stacco.domain.DayCalculator
import io.github.perruzz.stacco.domain.DayRecord
import io.github.perruzz.stacco.domain.DayResult
import io.github.perruzz.stacco.domain.DayType
import io.github.perruzz.stacco.domain.Engine
import io.github.perruzz.stacco.domain.Holiday
import io.github.perruzz.stacco.domain.OnCall
import io.github.perruzz.stacco.domain.ShiftTemplate
import io.github.perruzz.stacco.domain.SmartPeriod
import io.github.perruzz.stacco.domain.StaccoData
import io.github.perruzz.stacco.domain.WorkCalendar
import io.github.perruzz.stacco.export.MonthCsv
import io.github.perruzz.stacco.ui.LiveDay
import io.github.perruzz.stacco.ui.MainViewModel
import io.github.perruzz.stacco.ui.components.AdaptiveRow
import io.github.perruzz.stacco.ui.components.OneLine
import io.github.perruzz.stacco.ui.components.Pill
import io.github.perruzz.stacco.ui.components.RollingText
import io.github.perruzz.stacco.ui.components.SectionLabel
import io.github.perruzz.stacco.ui.components.StaccoCard
import io.github.perruzz.stacco.ui.components.TextAndValue
import io.github.perruzz.stacco.ui.components.bouncyClickable
import io.github.perruzz.stacco.ui.components.fitOneLine
import io.github.perruzz.stacco.ui.components.inTurn
import io.github.perruzz.stacco.ui.components.lastWhile
import io.github.perruzz.stacco.ui.components.readableWidth
import io.github.perruzz.stacco.ui.oncall.OnCallLegendEntry
import io.github.perruzz.stacco.ui.oncall.OnCallMonthTile
import io.github.perruzz.stacco.ui.theme.Motion
import io.github.perruzz.stacco.ui.theme.StaccoTheme
import io.github.perruzz.stacco.ui.theme.UNJOINED
import io.github.perruzz.stacco.ui.theme.deltaColor
import io.github.perruzz.stacco.ui.theme.shiftColor
import io.github.perruzz.stacco.ui.theme.shiftContainer
import io.github.perruzz.stacco.ui.theme.tint
import io.github.perruzz.stacco.ui.today.Appear
import io.github.perruzz.stacco.ui.today.DayBar
import io.github.perruzz.stacco.ui.today.Hint
import io.github.perruzz.stacco.ui.today.SmartQuota
import io.github.perruzz.stacco.ui.today.icon
import io.github.perruzz.stacco.ui.today.label
import io.github.perruzz.stacco.ui.util.Fmt
import io.github.perruzz.stacco.ui.util.spokenDuration
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import kotlin.math.floor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val PAGES = 241
private const val CENTER = 120

@Composable
fun CalendarScreen(viewModel: MainViewModel) {
    val dataState by viewModel.data.collectAsStateWithLifecycle()
    val data = dataState ?: return
    val today by viewModel.currentDate.collectAsStateWithLifecycle()
    val live by viewModel.liveDay.collectAsStateWithLifecycle()
    val baseMonth = remember { YearMonth.now() }
    val calendar = remember(data) { WorkCalendar.from(data) }
    val firstDow = remember { Engine.firstDayOfWeek() }
    val pager = rememberPagerState(initialPage = CENTER) { PAGES }
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf<LocalDate?>(null) }
    // Shift planning: when a shift (or rest) is picked, tapping days assigns it.
    var painting by remember { mutableStateOf(false) }
    var paintShift by remember { mutableStateOf<String?>(null) }
    // Many days at once: press and drag across them (or tap them after "select"), then pick a type.
    var selecting by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf(emptySet<LocalDate>()) }
    var dragAnchor by remember { mutableStateOf<LocalDate?>(null) }
    var dragBase by remember { mutableStateOf(emptySet<LocalDate>()) }
    var dragRemoving by remember { mutableStateOf(false) }
    // Month export: the month is remembered while the system file picker is open.
    val context = LocalContext.current
    var exporting by remember { mutableStateOf<YearMonth?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        val target = exporting
        exporting = null
        if (uri != null && target != null) {
            scope.launch {
                val csv = MonthCsv.build(data, target, csvLabels(context))
                val ok = withContext(Dispatchers.IO) { context.contentResolver.replaceFile(uri, csv) }
                viewModel.notify(if (ok) R.string.export_month_done else R.string.backup_error)
            }
        }
    }
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    // The month the calendar is going to, from the start: its name and its figures change as the grid
    // sets off, not half way, where the work they take would stop it. Read only by what shows it, so
    // that going to another month does not compose the whole screen again.
    val month = remember { derivedStateOf { baseMonth.plusMonths((pager.targetPage - CENTER).toLong()) } }
    fun goTo(page: Int) {
        scope.launch { pager.animateScrollToPage(page, animationSpec = MonthSpring) }
    }
    val figures = rememberDayFigures()
    val marks = rememberDayMarks()

    fun endSelection() {
        selecting = false
        picked = emptySet()
        dragAnchor = null
    }
    // Back ends what is going on first: only then does it leave the calendar.
    BackHandler(enabled = selecting) { endSelection() }
    BackHandler(enabled = painting) { painting = false }

    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // Room to scroll the calendar above the selection bar.
    val barSpace by animateDpAsState(if (selecting) 230.dp else 0.dp, spring(dampingRatio = 0.85f, stiffness = 300f), label = "bar-space")

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .readableWidth()
                .padding(start = 20.dp, end = 20.dp, top = top + 12.dp, bottom = bottom + 120.dp + barSpace),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Appear(0) { MonthHead(month, baseMonth, onPrevious = { goTo(pager.targetPage - 1) }, onNext = { goTo(pager.targetPage + 1) }, onToday = { goTo(CENTER) }) }

            if (calendar.isShiftMode && data.work.shifts.isEmpty()) {
                Appear(1) { Hint(icon = Icons.Rounded.Info, text = stringResource(R.string.calendar_no_shifts)) }
            }
            if (calendar.isShiftMode && data.work.shifts.isNotEmpty()) {
                Appear(1) {
                    ShiftPlanner(
                        data = data,
                        painting = painting,
                        selected = paintShift,
                        onPick = { id ->
                            if (painting && paintShift == id) {
                                painting = false
                            } else {
                                endSelection()
                                painting = true
                                paintShift = id
                            }
                        },
                    )
                }
            }

            Appear(1) {
                StaccoCard(contentPadding = PaddingValues(horizontal = 10.dp - LAP_ROOM, vertical = 16.dp)) {
                    WeekdayHeader(firstDow)
                    Spacer(Modifier.height(8.dp - LAP_ROOM))
                    // Once the screen has settled the months on either side are made ready, so that the first of
                    // them is there as soon as the finger moves.
                    var aside by remember { mutableIntStateOf(0) }
                    LaunchedEffect(Unit) {
                        delay(1_100)
                        aside = 1
                    }
                    val cell = dayCellHeight()
                    HorizontalPager(
                        state = pager,
                        beyondViewportPageCount = aside,
                        modifier = Modifier.fillMaxWidth().asTallAs(pager) { page ->
                            val weeks = weeksOf(baseMonth.plusMonths((page - CENTER).toLong()), firstDow)
                            LAP_ROOM + cell * weeks + WEEK_GAP * (weeks - 1)
                        },
                        verticalAlignment = Alignment.Top,
                        pageSpacing = 14.dp - LAP_ROOM * 2,
                    ) { page ->
                        val pageMonth = baseMonth.plusMonths((page - CENTER).toLong())
                        MonthGrid(
                            month = pageMonth,
                            data = data,
                            calendar = calendar,
                            today = today,
                            live = live,
                            firstDow = firstDow,
                            picks = Picks(picked.filterTo(mutableSetOf()) { YearMonth.from(it) == pageMonth }),
                            figures = figures,
                            marks = marks,
                            lands = aside == 0,
                            facing = { page == pager.currentPage },
                            gone = { page != pager.settledPage },
                            clickLabel = if (selecting || painting) null else stringResource(R.string.a11y_day_open),
                            onDayClick = { date ->
                                when {
                                    selecting -> {
                                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.SegmentTick)
                                        picked = if (date in picked) picked - date else picked + date
                                    }
                                    painting -> {
                                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.SegmentTick)
                                        val current = data.days[date.toString()]?.shiftId
                                        viewModel.setShift(date, if (current == paintShift) null else paintShift)
                                    }
                                    else -> selected = date
                                }
                            },
                            onRangeStart = { date ->
                                painting = false
                                selecting = true
                                dragAnchor = date
                                dragBase = picked
                                dragRemoving = date in picked
                                picked = if (dragRemoving) picked - date else picked + date
                                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                            },
                            onRangeExtend = { date ->
                                dragAnchor?.let { anchor ->
                                    val range = datesBetween(anchor, date)
                                    val next = if (dragRemoving) dragBase - range else dragBase + range
                                    if (next != picked) {
                                        picked = next
                                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.SegmentTick)
                                    }
                                }
                            },
                            onRangeEnd = { dragAnchor = null },
                            isRanging = { dragAnchor != null },
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.padding(horizontal = 8.dp + LAP_ROOM)) {
                        if (calendar.isShiftMode) ShiftCounts(month, data, calendar) else MonthMix(month, data, calendar)
                    }
                    AnimatedVisibility(!selecting, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                        Box(Modifier.fillMaxWidth().padding(top = 12.dp), contentAlignment = Alignment.Center) {
                            Pill(
                                text = stringResource(R.string.select_days),
                                icon = Icons.Rounded.EditCalendar,
                                color = StaccoTheme.colors.groove,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                onClick = {
                                    painting = false
                                    selecting = true
                                },
                            )
                        }
                    }
                }
            }

            Appear(2) {
                MonthSummary(month, data, calendar, onExport = {
                    exporting = month.value
                    exportLauncher.launch("stacco-${month.value}.csv")
                })
            }
            Appear(3) { OfficeDaysList(month, data, calendar, live, onOpen = { selected = it }) }
        }

        AnimatedVisibility(
            visible = selecting,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 12.dp, end = 12.dp, bottom = bottom + 96.dp),
            enter = slideInVertically(spring(dampingRatio = 0.8f, stiffness = 380f)) { it } + fadeIn(),
            exit = slideOutVertically(tween(260)) { it } + fadeOut(tween(200)),
        ) {
            SelectionBar(
                data = data,
                // The days are let go as the bar leaves: it goes with the ones it had.
                picked = lastWhile(selecting, picked),
                onApply = { type ->
                    viewModel.setDayTypes(picked, type)
                    endSelection()
                },
                onOnCall = if (data.onCall.enabled) {
                    { on ->
                        viewModel.setOnCallDays(picked, on)
                        endSelection()
                    }
                } else {
                    null
                },
                onClose = { endSelection() },
            )
        }
    }

    selected?.let { date ->
        DaySheet(date = date, data = data, viewModel = viewModel, onDismiss = { selected = null })
    }
}

@Composable
private fun WeekdayHeader(firstDow: DayOfWeek) {
    Row(Modifier.fillMaxWidth().padding(horizontal = LAP_ROOM)) {
        repeat(7) { i ->
            val dow = firstDow.plus(i.toLong())
            Text(
                Fmt.weekdayNarrow(dow),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                autoSize = fitOneLine(MaterialTheme.typography.labelMedium, min = 6.sp),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** The name of the month and the way to the others. */
@Composable
private fun MonthHead(month: State<YearMonth>, thisMonth: YearMonth, onPrevious: () -> Unit, onNext: () -> Unit, onToday: () -> Unit) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AnimatedContent(
                targetState = month.value,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(Motion.gentle()) { dir * it / 3 } + fadeIn(tween(240, delayMillis = 40))) togetherWith
                        (slideOutHorizontally(tween(220)) { -dir * it / 4 } + fadeOut(tween(140))) using SizeTransform(clip = false)
                },
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier.weight(1f),
                label = "month",
            ) { m -> MonthTitle(m) }
            val glass = IconButtonDefaults.filledTonalIconButtonColors(containerColor = StaccoTheme.colors.card, contentColor = MaterialTheme.colorScheme.onSurface)
            FilledTonalIconButton(onClick = onPrevious, colors = glass) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = stringResource(R.string.calendar_prev))
            }
            FilledTonalIconButton(onClick = onNext, colors = glass) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = stringResource(R.string.calendar_next))
            }
        }
        AnimatedVisibility(month.value != thisMonth, enter = fadeIn() + expandVertically(Motion.gentle()), exit = fadeOut() + shrinkVertically(Motion.gentle())) {
            Pill(
                text = stringResource(R.string.calendar_back_today),
                icon = Icons.Rounded.Today,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                onClick = onToday,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

/** The month as the title of the screen, its year beside it. */
@Composable
private fun MonthTitle(month: YearMonth) {
    Row(Modifier.semantics(mergeDescendants = true) { heading() }) {
        Text(
            Fmt.monthName(month).replaceFirstChar { it.titlecase(LocalConfiguration.current.locales[0]) },
            style = MaterialTheme.typography.displaySmall,
            maxLines = 1,
            softWrap = false,
            autoSize = OneLine(max = MaterialTheme.typography.displaySmall.fontSize, min = 11.sp),
            modifier = Modifier.alignByBaseline().weight(1f, fill = false),
        )
        Spacer(Modifier.width(8.dp))
        Text(month.year.toString(), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, modifier = Modifier.alignByBaseline())
    }
}

/** How the calendar goes to another month with its buttons: slowly enough to see it go by. */
private val MonthSpring = spring<Float>(dampingRatio = 1f, stiffness = 170f)

/**
 * As tall as the page in front and, between two pages, as far as it has gone from the height of one
 * to that of the other: the months waiting on either side, taller or shorter, do not count.
 */
private fun Modifier.asTallAs(pager: PagerState, height: (page: Int) -> Dp): Modifier = clipToBounds().layout { measurable, constraints ->
    val pages = measurable.measure(constraints)
    val at = pager.currentPage + pager.currentPageOffsetFraction
    val from = floor(at).toInt()
    val tall = lerp(height(from), height(from + 1), at - from).roundToPx()
    layout(pages.width, tall) { pages.place(0, 0) }
}

/** What TalkBack says for a day of the month: the date and everything its cell shows. */
internal fun cellDescription(
    resources: Resources,
    date: LocalDate,
    today: LocalDate,
    record: DayRecord?,
    type: DayType?,
    shift: ShiftTemplate?,
    holiday: Holiday?,
    delta: Int?,
    onCallOn: Boolean,
    calendar: WorkCalendar,
    /** Before the day under way, which past midnight may still be yesterday. */
    past: Boolean = date.isBefore(today),
): String = buildList {
    add(if (date.year == today.year) Fmt.longDate(date) else Fmt.longDateYear(date))
    add(if (shift != null && type == DayType.OFFICE) shift.name else resources.getString(type.label))
    holiday?.let { add(resources.getString(it.label)) }
    delta?.let { add(resources.getString(R.string.a11y_day_bank, spokenDuration(resources, it, signed = true))) }
    if (record?.entry != null && record.exit == null && past) add(resources.getString(R.string.calendar_missing_exit))
    if (onCallOn) {
        if (record?.onCall == true) add(resources.getString(R.string.a11y_day_on_call))
        val recovery = OnCall.recoveryHeld(calendar, date)
        if (recovery > 0) add("${resources.getString(R.string.day_recovery)} ${spokenDuration(resources, recovery)}")
    }
    if (date == today) add(resources.getString(R.string.relative_today))
}.joinToString(", ")

/**
 * What the month is made of: one bar split by kind of day, and under it what each colour is and
 * how many there are. It is also the legend of the calendar above.
 */
@Composable
private fun MonthMix(going: State<YearMonth>, data: StaccoData, calendar: WorkCalendar) {
    val month = inTurn(going, frames = 1)
    val counts = remember(data, month) {
        val inMonth = calendar.recorded(month)
        fun of(type: DayType) = type to inMonth.count { (_, record) -> record.type == type }
        listOf(
            DayType.OFFICE to inMonth.count { (date, record) -> calendar.effectiveType(date) == DayType.OFFICE && record.hasStamps },
            of(DayType.SMART),
            of(DayType.TRAVEL),
            of(DayType.VACATION),
            of(DayType.SICK),
            DayType.HOLIDAY to (1..month.lengthOfMonth()).count { calendar.effectiveType(month.atDay(it)) == DayType.HOLIDAY },
        )
    }
    val colors = DayType.entries.associateWith { it.tint() }
    val groove = StaccoTheme.colors.groove
    val total = counts.sumOf { it.second }
    val shares = counts.map { (type, n) ->
        type to animateFloatAsState(if (total > 0) n.toFloat() / total else 0f, spring(dampingRatio = 0.85f, stiffness = 130f), label = "mix-$type")
    }
    Column {
        Canvas(Modifier.fillMaxWidth().height(10.dp)) {
            val radius = CornerRadius(size.height / 2f)
            if (total == 0) {
                drawRoundRect(groove, cornerRadius = radius)
                return@Canvas
            }
            val gap = 3.dp.toPx()
            val visible = shares.filter { it.second.value > 0.002f }
            val room = size.width - gap * (visible.size - 1)
            var x = 0f
            for ((type, share) in visible) {
                val w = room * share.value
                drawRoundRect(colors.getValue(type), Offset(x, 0f), Size(w.coerceAtLeast(size.height * 0.6f), size.height), radius)
                x += w + gap
            }
        }
        Spacer(Modifier.height(10.dp))
        FlowRow(
            // A line more or less from a month to the next: what is under it glides instead of jumping.
            Modifier.fillMaxWidth().animateContentSize(Motion.gentle()),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            counts.filter { (type, n) -> n > 0 || type == DayType.OFFICE }.forEach { (type, n) ->
                key(type) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(9.dp).background(type.tint(), CircleShape))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(type.shortLabel), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        Spacer(Modifier.width(5.dp))
                        RollingText(n.toString(), style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
            if (data.onCall.enabled) OnCallLegendEntry()
        }
    }
}

private val DayType.shortLabel: Int
    get() = when (this) {
        DayType.OFFICE -> R.string.type_office_short
        DayType.SMART -> R.string.type_smart_short
        DayType.TRAVEL -> R.string.type_travel_short
        DayType.VACATION -> R.string.type_vacation
        DayType.SICK -> R.string.type_sick
        DayType.HOLIDAY -> R.string.type_holiday_short
    }

/** The days worked from home in a month, and its minutes: brought to the hour bank, worked, planned. */
private data class MonthTotals(val smart: Int, val bank: Int, val worked: Int, val planned: Int) {
    companion object {
        fun of(calendar: WorkCalendar, month: YearMonth): MonthTotals {
            val days = calendar.recorded(month)
            val results = days.mapNotNull { (date, _) -> if (calendar.effectiveType(date) == DayType.OFFICE) calendar.result(date) else null }
            return MonthTotals(
                smart = days.count { (_, record) -> record.type == DayType.SMART },
                bank = results.sumOf { it.delta },
                worked = results.sumOf { it.worked },
                planned = days.sumOf { (date, _) -> calendar.required(date) },
            )
        }
    }
}

/** The month in numbers: what it brought to the hour bank, the hours worked and the remote days. */
@Composable
private fun MonthSummary(going: State<YearMonth>, data: StaccoData, calendar: WorkCalendar, onExport: () -> Unit) {
    val month = inTurn(going, frames = 2)
    val (smart, bank, worked, planned) = remember(data, month) { MonthTotals.of(calendar, month) }

    StaccoCard {
        val exportDescription = stringResource(R.string.export_month_desc)
        SectionLabel(stringResource(R.string.calendar_summary, Fmt.monthName(month))) {
            FilledTonalButton(
                onClick = onExport,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(36.dp)
                    .semantics { contentDescription = exportDescription },
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.export_month), style = MaterialTheme.typography.labelLarge)
            }
        }
        Spacer(Modifier.height(14.dp))
        AdaptiveRow {
            BigStat(stringResource(R.string.calendar_bank_month), Fmt.duration(bank, signed = true), deltaColor(bank))
            BigStat(stringResource(R.string.calendar_worked_hours), Fmt.duration(worked), MaterialTheme.colorScheme.onSurface)
            if (calendar.isShiftMode) BigStat(stringResource(R.string.calendar_planned_hours), Fmt.duration(planned), MaterialTheme.colorScheme.tertiary)
        }
        if (data.onCall.enabled) {
            val duty = remember(data, month) { OnCall.month(data, month) }
            Spacer(Modifier.height(14.dp))
            OnCallMonthTile(days = duty.days, credited = duty.credited)
        }
        if (calendar.isShiftMode && data.smart.allowance == 0) {
            // Shift workers usually have no remote days: nothing to show.
        } else if (data.smart.period == SmartPeriod.MONTH && data.smart.allowance > 0) {
            Spacer(Modifier.height(18.dp))
            SmartQuota(used = smart, allowance = data.smart.allowance, period = SmartPeriod.MONTH, month = month)
        } else if (data.smart.period == SmartPeriod.WEEK) {
            Spacer(Modifier.height(12.dp))
            Text(
                pluralStringResource(R.plurals.calendar_smart_week_rule, data.smart.allowance, data.smart.allowance),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** A number and its name, with nothing around. */
@Composable
private fun BigStat(label: String, value: String, color: Color) {
    Column {
        RollingText(value, style = MaterialTheme.typography.headlineLarge, unitStyle = MaterialTheme.typography.titleLarge, unitColor = color.copy(alpha = 0.75f), color = color)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A day at the office as its line in the list tells it. */
@Immutable
private data class OfficeDay(
    val date: LocalDate,
    val record: DayRecord,
    val result: DayResult?,
    /** Minutes of break taken away from the day. */
    val pause: Int,
    val shift: ShiftTemplate?,
    /** One scale for all the days of the month. */
    val from: Int,
    val to: Int,
    /** The minutes of now on the day under way, whose bar grows with it. */
    val now: Int?,
    val flaw: Int?,
)

private fun officeDays(month: YearMonth, calendar: WorkCalendar, active: ActiveDay): List<OfficeDay> {
    val days = calendar.recorded(month).filter { (_, record) -> record.hasStamps }
    if (days.isEmpty()) return emptyList()
    // From a little before the first entry to a little after the last exit.
    val from = days.minOf { (_, r) -> r.entry ?: 540 } - 30
    val to = maxOf(days.maxOf { (date, r) -> r.exit ?: if (date == active.date) active.minutes else r.lastStamp ?: 0 }, from + 540) + 30
    return days.map { (date, record) ->
        val result = calendar.result(date)
        OfficeDay(
            date = date,
            record = record,
            result = result,
            pause = DayCalculator.breakInfo(record, calendar.breakRules(date), calendar.required(date), null).deducted,
            shift = calendar.shift(date),
            from = from,
            to = to,
            now = active.minutes.takeIf { date == active.date },
            flaw = when {
                result != null -> null
                record.exit == null && date < active.date -> R.string.calendar_missing_exit
                date < active.date && DayCalculator.issues(record).isNotEmpty() -> R.string.calendar_fix
                else -> R.string.calendar_incomplete
            },
        )
    }
}

/**
 * The days at the office, one under the other. As the screen opens and from a month to the next each line
 * comes in its own frame, from the first down: there are twenty of them, mostly out of sight, and all
 * together they held the grid still just as it set off.
 */
@Composable
private fun OfficeDaysList(going: State<YearMonth>, data: StaccoData, calendar: WorkCalendar, live: LiveDay?, onOpen: (LocalDate) -> Unit) {
    val month = inTurn(going, frames = 3)
    // The day in progress: a night shift may still be running from yesterday.
    val active = remember(data, live) { Engine.activeDay(data, LocalDateTime.now()) }
    val days = remember(month, calendar, active) { officeDays(month, calendar, active) }
    val lines = remember { mutableStateListOf<MutableState<OfficeDay>>().apply { days.take(2).forEach { add(mutableStateOf(it)) } } }
    var shown by remember { mutableStateOf<YearMonth?>(null) }
    LaunchedEffect(days) {
        // A day put right in the month in front changes at once.
        val sameMonth = shown == month && lines.size >= days.size - 1
        shown = month
        for (i in 0 until maxOf(days.size, lines.size)) {
            if (!sameMonth) withFrameNanos { }
            val day = days.getOrNull(i)
            when {
                day == null -> lines.removeAt(lines.lastIndex)
                i < lines.size -> lines[i].value = day
                else -> lines.add(mutableStateOf(day))
            }
        }
    }
    if (lines.isEmpty()) return
    StaccoCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 20.dp)) {
        SectionLabel(stringResource(R.string.calendar_office_list), Modifier.padding(horizontal = 6.dp))
        Spacer(Modifier.height(8.dp))
        lines.forEach { line -> OfficeDayLine(line, onOpen) }
    }
}

@Composable
private fun OfficeDayLine(line: State<OfficeDay>, onOpen: (LocalDate) -> Unit) {
    val day = line.value
    val record = day.record
    val result = day.result
    val shift = day.shift
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .bouncyClickable(pressed = 0.98f) { onOpen(line.value.date) }
            .padding(vertical = 10.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.widthIn(min = 38.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(Fmt.weekdayNarrow(day.date.dayOfWeek), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(day.date.dayOfMonth.toString(), style = MaterialTheme.typography.titleLarge)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            TextAndValue(
                oneLine = true,
                value = {
                    if (result != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(Fmt.duration(result.worked), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                Fmt.compact(result.delta),
                                style = MaterialTheme.typography.labelMedium,
                                color = deltaColor(result.delta),
                                modifier = Modifier
                                    .background(deltaColor(result.delta).copy(alpha = 0.12f), CircleShape)
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                },
            ) {
                val times = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = UNJOINED)
                Text("${Fmt.time(record.entry)} → ${Fmt.timeDay(record.exit)}", style = times, maxLines = 1, softWrap = false, autoSize = fitOneLine(times))
            }
            Spacer(Modifier.height(7.dp))
            DayBar(record, day.from, day.to, color = shift?.let { shiftColor(it.color) } ?: StaccoTheme.colors.office, now = day.now)
            val breakText = if (shift != null && day.pause == 0) {
                stringResource(R.string.calendar_shift_line, shift.name)
            } else if (record.breakOut == null && record.breakIn == null && day.pause == 0) {
                null // no break due on the day (up to 6h) and none stamped
            } else if (record.breakOut == null && record.breakIn == null) {
                stringResource(R.string.calendar_break_assumed, Fmt.duration(day.pause))
            } else {
                stringResource(R.string.calendar_break, Fmt.time(record.breakOut), Fmt.time(record.breakIn))
            }
            if (breakText != null) {
                Text(breakText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 5.dp))
            }
            // What is missing goes under the times: beside them it squeezed "08:40" apart.
            day.flaw?.let { flaw ->
                val color = when (flaw) {
                    R.string.calendar_missing_exit -> StaccoTheme.colors.vacation
                    R.string.calendar_fix -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.outline
                }
                Text(stringResource(flaw), style = MaterialTheme.typography.labelMedium, color = color)
            }
        }
    }
}

/** Pick a shift, then tap the days of the month to plan it. */
@Composable
private fun ShiftPlanner(data: StaccoData, painting: Boolean, selected: String?, onPick: (String?) -> Unit) {
    val color by animateColorAsState(if (painting) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f) else StaccoTheme.colors.card, label = "planner")
    StaccoCard(color = color) {
        SectionLabel(stringResource(R.string.calendar_plan_title))
        Spacer(Modifier.height(4.dp))
        AnimatedContent(targetState = painting, transitionSpec = { fadeIn(tween(260, delayMillis = 90)) togetherWith fadeOut(tween(120)) using SizeTransform(clip = false) }, label = "plan-hint") { active ->
            Text(
                stringResource(if (active) R.string.calendar_plan_active else R.string.calendar_plan_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(10.dp))
        io.github.perruzz.stacco.ui.today.ShiftSelector(
            shifts = data.work.shifts,
            selected = if (painting) selected else "__none__",
            onSelect = onPick,
        )
    }
}

/** How many of each shift in the month: also the legend of its colours. */
@Composable
private fun ShiftCounts(going: State<YearMonth>, data: StaccoData, calendar: WorkCalendar) {
    val month = inTurn(going, frames = 1)
    val counts = remember(data, month) {
        val planned = calendar.recorded(month).filter { (date, _) -> calendar.effectiveType(date) == DayType.OFFICE }
        data.work.shifts.map { shift -> shift to planned.count { (_, record) -> record.shiftId == shift.id } }
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        counts.forEach { (shift, count) ->
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(shiftContainer(shift.color))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(shift.name, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.width(8.dp))
                RollingText(count.toString(), style = MaterialTheme.typography.titleMedium, color = shiftColor(shift.color))
            }
        }
        if (data.onCall.enabled) OnCallLegendEntry()
    }
}
