package io.github.perruzz.stacco.ui.calendar

import io.github.perruzz.stacco.ui.components.readableWidth
import androidx.compose.ui.semantics.heading
import io.github.perruzz.stacco.ui.util.spokenDuration
import io.github.perruzz.stacco.domain.ShiftTemplate
import io.github.perruzz.stacco.domain.Holiday
import io.github.perruzz.stacco.domain.DayRecord
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.platform.LocalResources
import android.content.res.Resources
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Animatable as ColorAnimatable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangedIgnoreConsumed
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.perruzz.stacco.R
import io.github.perruzz.stacco.domain.DayCalculator
import io.github.perruzz.stacco.domain.DayType
import io.github.perruzz.stacco.domain.Engine
import io.github.perruzz.stacco.domain.SmartPeriod
import io.github.perruzz.stacco.domain.StaccoData
import io.github.perruzz.stacco.domain.WorkCalendar
import io.github.perruzz.stacco.domain.parsedDays
import io.github.perruzz.stacco.export.MonthCsv
import io.github.perruzz.stacco.domain.OnCall
import io.github.perruzz.stacco.ui.oncall.OnCallBadge
import io.github.perruzz.stacco.ui.oncall.OnCallLegendEntry
import io.github.perruzz.stacco.ui.oncall.OnCallMonthTile
import io.github.perruzz.stacco.ui.oncall.RecoveryIcon
import io.github.perruzz.stacco.ui.LiveDay
import io.github.perruzz.stacco.ui.MainViewModel
import io.github.perruzz.stacco.ui.components.RollingText
import io.github.perruzz.stacco.ui.components.SectionLabel
import io.github.perruzz.stacco.ui.components.StaccoCard
import io.github.perruzz.stacco.ui.components.TextAndValue
import io.github.perruzz.stacco.ui.components.bankLap
import io.github.perruzz.stacco.ui.components.bouncyClickable
import io.github.perruzz.stacco.ui.components.dayLine
import io.github.perruzz.stacco.ui.components.fitOneLine
import io.github.perruzz.stacco.ui.components.lapTurns
import io.github.perruzz.stacco.ui.components.pressScale
import io.github.perruzz.stacco.ui.components.ringOpening
import io.github.perruzz.stacco.ui.theme.StaccoTheme
import io.github.perruzz.stacco.ui.theme.container
import io.github.perruzz.stacco.ui.theme.deltaColor
import io.github.perruzz.stacco.ui.theme.shiftColor
import io.github.perruzz.stacco.ui.theme.shiftContainer
import io.github.perruzz.stacco.ui.theme.tint
import io.github.perruzz.stacco.ui.today.Appear
import io.github.perruzz.stacco.ui.today.Hint
import io.github.perruzz.stacco.ui.today.SmartQuota
import io.github.perruzz.stacco.ui.today.icon
import io.github.perruzz.stacco.ui.today.label
import io.github.perruzz.stacco.ui.util.Fmt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import io.github.perruzz.stacco.ui.components.AdaptiveRow
import io.github.perruzz.stacco.ui.components.Pill
import io.github.perruzz.stacco.ui.theme.Motion
import io.github.perruzz.stacco.ui.today.DayBar
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import io.github.perruzz.stacco.ui.components.lastWhile
import io.github.perruzz.stacco.data.replaceFile
import io.github.perruzz.stacco.ui.theme.UNJOINED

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
    // sets off, not half way, where the work they take would stop it.
    val month = baseMonth.plusMonths((pager.targetPage - CENTER).toLong())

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
            Appear(0) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AnimatedContent(
                            targetState = month,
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
                        FilledTonalIconButton(onClick = { scope.launch { pager.animateScrollToPage(pager.targetPage - 1, animationSpec = MonthSpring) } }, colors = glass) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = stringResource(R.string.calendar_prev))
                        }
                        FilledTonalIconButton(onClick = { scope.launch { pager.animateScrollToPage(pager.targetPage + 1, animationSpec = MonthSpring) } }, colors = glass) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = stringResource(R.string.calendar_next))
                        }
                    }
                    AnimatedVisibility(month != baseMonth, enter = fadeIn() + expandVertically(Motion.gentle()), exit = fadeOut() + shrinkVertically(Motion.gentle())) {
                        Pill(
                            text = stringResource(R.string.calendar_back_today),
                            icon = Icons.Rounded.Today,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            onClick = { scope.launch { pager.animateScrollToPage(CENTER, animationSpec = MonthSpring) } },
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }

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
                    // Once the screen has settled the months on either side are made ready: composed only as
                    // they come in, they took the time of their own arrival and the grid stood empty for it.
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
                            lands = aside == 0,
                            facing = page == pager.currentPage,
                            gone = page != pager.settledPage,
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
                    exporting = month
                    exportLauncher.launch("stacco-$month.csv")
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

/** The month as the title of the screen, its year beside it. */
@Composable
private fun MonthTitle(month: YearMonth) {
    Row(Modifier.semantics(mergeDescendants = true) { heading() }) {
        Text(
            Fmt.monthName(month).replaceFirstChar { it.titlecase(LocalConfiguration.current.locales[0]) },
            style = MaterialTheme.typography.displaySmall,
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = MaterialTheme.typography.displaySmall.fontSize),
            modifier = Modifier.alignByBaseline().weight(1f, fill = false),
        )
        Spacer(Modifier.width(8.dp))
        Text(month.year.toString(), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, modifier = Modifier.alignByBaseline())
    }
}

/** The days picked in a month: the same ones are the same, and the months beside it are left alone. */
@Immutable
private data class Picks(val days: Set<LocalDate>)

/** How the calendar goes to another month with its buttons: slowly enough to see it go by. */
private val MonthSpring = spring<Float>(dampingRatio = 1f, stiffness = 170f)

/** The room between two days of a week, and between two weeks. */
private val DAY_GAP = 5.dp
private val WEEK_GAP = 5.dp

/** The circle of a day. */
private val DAY_RING = 36.dp

/** The corner of a day's cell: its frame when picked, its ribbon and its ripple. */
private val DAY_CORNER = 17.dp

/** The lap outside a ring goes past its cell by about two dp: room for it where the pages of the months end. */
private val LAP_ROOM = 3.dp

/** A day's number in its circle and a line under it, as tall as the fonts make it. */
@Composable
private fun dayCellHeight(): Dp = DAY_RING + 4.dp + with(LocalDensity.current) { 15.sp.toDp() }

/** How many weeks [month] is spread over. */
private fun weeksOf(month: YearMonth, firstDow: DayOfWeek): Int =
    ((month.atDay(1).dayOfWeek.value - firstDow.value + 7) % 7 + month.lengthOfMonth() + 6) / 7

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

@Composable
private fun MonthGrid(
    month: YearMonth,
    data: StaccoData,
    calendar: WorkCalendar,
    today: LocalDate,
    live: LiveDay?,
    firstDow: DayOfWeek,
    picks: Picks,
    /** As the screen opens the days land one after the other; later a month comes in with all of them. */
    lands: Boolean,
    /** The month in front, whose rings draw themselves, and one out of sight, where they start over. */
    facing: Boolean,
    gone: Boolean,
    clickLabel: String?,
    onDayClick: (LocalDate) -> Unit,
    onRangeStart: (LocalDate) -> Unit,
    onRangeExtend: (LocalDate) -> Unit,
    onRangeEnd: () -> Unit,
    isRanging: () -> Boolean,
) {
    val first = month.atDay(1)
    val start = first.minusDays(((first.dayOfWeek.value - firstDow.value + 7) % 7).toLong())
    val extendRange by rememberUpdatedState(onRangeExtend)
    val endRange by rememberUpdatedState(onRangeEnd)
    val ranging by rememberUpdatedState(isRanging)
    val cellHeight = dayCellHeight()
    // One wave for the whole month: every day follows it a little after the one before. The rings
    // draw themselves behind it, slowly enough to be seen closing and, some, going past.
    val wave = remember(month) { Animatable(if (lands) 0f else 1f) }
    LaunchedEffect(month) { wave.animateTo(1f, tween(780, easing = LinearEasing)) }
    val round = remember(month) { Animatable(0f) }
    LaunchedEffect(month, facing, gone) {
        if (facing) round.animateTo(1f, tween(1700, delayMillis = 120, easing = LinearEasing)) else if (gone) round.snapTo(0f)
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(WEEK_GAP),
        modifier = Modifier.pointerInput(start, cellHeight) {
            // Press and hold a day, then drag across the others to pick them all.
            val gapX = DAY_GAP.toPx()
            val rowStep = (cellHeight + WEEK_GAP).toPx()
            val room = LAP_ROOM.toPx()
            fun dayAt(p: Offset): LocalDate {
                val cell = (size.width - 2 * room - 6 * gapX) / 7f
                val col = ((p.x - room) / (cell + gapX)).toInt().coerceIn(0, 6)
                val row = ((p.y - room) / rowStep).toInt().coerceIn(0, 5)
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
        }.padding(start = LAP_ROOM, end = LAP_ROOM, top = LAP_ROOM),
    ) {
        repeat(weeksOf(month, firstDow)) { week ->
            val dates = List(7) { start.plusDays((week * 7 + it).toLong()) }
            // Days of the same kind in a row are one period, drawn as one ribbon.
            val ribbons = dates.map { date -> if (date.month == month.month) calendar.effectiveType(date).takeIf { it != DayType.OFFICE } else null }
            Row(horizontalArrangement = Arrangement.spacedBy(DAY_GAP), modifier = Modifier.height(cellHeight)) {
                dates.forEachIndexed { dow, date ->
                    val index = week * 7 + dow
                    val kind = ribbons[dow]
                    DayCell(
                        date = date,
                        inMonth = date.month == month.month,
                        data = data,
                        calendar = calendar,
                        today = today,
                        // Only the day under way follows the clock: the others are not composed again with it.
                        live = live?.takeIf { it.date == date },
                        past = date < (live?.date ?: today),
                        shown = { ((wave.value * 1.9f - index / 42f * 0.9f)).coerceIn(0f, 1f) },
                        drawn = { Motion.Travel.transform((round.value * 1.6f - index / 42f * 0.6f).coerceIn(0f, 1f)) },
                        picked = date in picks.days,
                        joinsBefore = kind != null && dow > 0 && ribbons[dow - 1] == kind,
                        joinsAfter = kind != null && dow < 6 && ribbons[dow + 1] == kind,
                        clickLabel = clickLabel,
                        onClick = { onDayClick(date) },
                        onLongClick = { onRangeStart(date) },
                        // The check of a picked day goes a little over the next one's ribbon.
                        modifier = Modifier.weight(1f).fillMaxHeight().zIndex(if (date in picks.days) 1f else 0f),
                    )
                }
            }
        }
    }
}

/**
 * A day of the month. One spent at the office is a small ring, as full as the hours that were due,
 * like the big one of Today: what goes past them runs on outside it, a golden turn an hour, and what
 * is missing goes back the other way, in red. Any other kind fills its cell and flows into the next
 * day of the same kind; a working day still to come is an empty ring, a day off just its number.
 */
@Composable
private fun DayCell(
    date: LocalDate,
    inMonth: Boolean,
    data: StaccoData,
    calendar: WorkCalendar,
    today: LocalDate,
    live: LiveDay?,
    /** Before the day under way: without an exit it is one to fix. */
    past: Boolean,
    /** How much of the cell has landed, and how much of its ring has been drawn. */
    shown: () -> Float,
    drawn: () -> Float,
    picked: Boolean,
    joinsBefore: Boolean,
    joinsAfter: Boolean,
    clickLabel: String?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val resources = LocalResources.current
    val selectLabel = stringResource(R.string.a11y_select_days)
    val clickHaptics = LocalHapticFeedback.current
    val c = StaccoTheme.colors
    val scheme = MaterialTheme.colorScheme
    val record = data.days[date.toString()]
    val type = calendar.effectiveType(date)
    val explicitOrWorked = record?.type != null || record?.hasStamps == true
    val delta = calendar.delta(date)
    val result = calendar.result(date)
    val isToday = date == today
    val scheduled = calendar.isScheduled(date)
    val holiday = calendar.holiday(date)
    val shift = calendar.shift(date).takeIf { type == DayType.OFFICE }
    val office = type == DayType.OFFICE

    val fill = when {
        !inMonth || office || type == null -> Color.Transparent
        else -> type.container()
    }
    val ringColor = shift?.let { shiftColor(it.color) } ?: c.office
    // How much of the hours due was worked: null when there is no ring to fill.
    val share = when {
        !inMonth || !office -> null
        result != null -> if (result.required > 0) (result.worked.toFloat() / result.required).coerceIn(0f, 1f) else 1f
        // At work on a day off nothing is due: closed from the start, it all goes past it.
        live != null -> live.share ?: if (live.extra > 0) 1f else 0f
        else -> 0f
    }
    val turns = if (share == null) 0f else lapTurns(delta ?: live?.extra ?: 0)
    val disc = when {
        !inMonth -> Color.Transparent
        isToday -> scheme.primary
        shift != null -> shiftContainer(shift.color)
        office && explicitOrWorked && result == null -> c.officeContainer
        else -> Color.Transparent
    }

    // A little pop when a shift is (re)assigned, a type changes or the day is picked.
    val pop = remember(date) { Animatable(1f) }
    LaunchedEffect(shift?.id, type, picked) {
        if (shown() >= 0.99f) {
            pop.snapTo(0.82f)
            pop.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 520f))
        }
    }
    // It fades in and out in its own colour: from plain "transparent", which is black, a ribbon went
    // through a muddy brown on its way.
    val cellColor = remember(date) { ColorAnimatable(fill) }
    LaunchedEffect(fill) {
        if (fill == cellColor.targetValue) return@LaunchedEffect
        if (cellColor.value.alpha == 0f) cellColor.snapTo(fill.copy(alpha = 0f))
        cellColor.animateTo(if (fill.alpha == 0f) cellColor.value.copy(alpha = 0f) else fill, tween(320))
    }
    val before = animateFloatAsState(if (joinsBefore) 1f else 0f, spring(dampingRatio = 0.7f, stiffness = 300f), label = "cell-before")
    val after = animateFloatAsState(if (joinsAfter) 1f else 0f, spring(dampingRatio = 0.7f, stiffness = 300f), label = "cell-after")
    val filled = animateFloatAsState(share ?: 0f, spring(dampingRatio = 0.9f, stiffness = 120f), label = "cell-share")
    val beyond = animateFloatAsState(turns, spring(dampingRatio = 0.9f, stiffness = 120f), label = "cell-lap")
    val pick = animateFloatAsState(if (picked) 1f else 0f, spring(dampingRatio = 0.55f, stiffness = 500f), label = "cell-pick")
    val checked by remember { derivedStateOf { pick.value > 0.01f } }
    val primary = scheme.primary
    val ribbon = remember { Path() }

    Box(
        modifier
            .graphicsLayer {
                val v = shown()
                alpha = (if (inMonth) 1f else 0.28f) * minOf(1f, v * 1.6f)
                // Out and back a little: the days land like drops.
                val landed = 1f + 0.16f * sin(v * PI.toFloat()) * v
                scaleX = (0.55f + 0.45f * v) * landed * pop.value
                scaleY = scaleX
            }
            .pressScale(interaction, 0.88f)
            .drawBehind {
                val color = cellColor.value
                if (color.alpha > 0f) {
                    val half = DAY_GAP.toPx() / 2f + 0.5f
                    val corner = DAY_CORNER.toPx()
                    val left = CornerRadius(corner * (1f - before.value.coerceIn(0f, 1f)))
                    val right = CornerRadius(corner * (1f - after.value.coerceIn(0f, 1f)))
                    ribbon.reset()
                    ribbon.addRoundRect(RoundRect(-half * before.value, 0f, size.width + half * after.value, size.height, left, right, right, left))
                    drawPath(ribbon, color)
                }
                val p = pick.value.coerceIn(0f, 1f)
                if (p > 0f) {
                    val edge = 2.dp.toPx()
                    val corner = CornerRadius(DAY_CORNER.toPx())
                    drawRoundRect(primary.copy(alpha = 0.12f * p), cornerRadius = corner)
                    drawRoundRect(primary.copy(alpha = p), Offset(edge / 2f, edge / 2f), Size(size.width - edge, size.height - edge), CornerRadius(corner.x - edge / 2f), Stroke(edge))
                }
            },
    ) {
        // The touch and what TalkBack says, under what is drawn: only the ripple is cut to the cell. The
        // faded days of the months around have neither, or TalkBack would stop on each to say nothing.
        if (inMonth) Box(
            Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(DAY_CORNER))
                .combinedClickable(
                    interactionSource = interaction,
                    indication = ripple(),
                    hapticFeedbackEnabled = false,
                    onClickLabel = clickLabel,
                    onLongClickLabel = selectLabel,
                    onLongClick = onLongClick,
                    onClick = {
                        clickHaptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                        onClick()
                    },
                )
                // TalkBack reads the whole day, not "16 +10m".
                .clearAndSetSemantics {
                    contentDescription = cellDescription(resources, date, today, record, type, shift, holiday, delta, data.onCall.enabled, calendar, past)
                    if (picked) selected = true
                },
        )
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    // Picked, the day steps back into its frame, with the lap outside its ring.
                    scaleX = 1f - 0.17f * pick.value
                    scaleY = scaleX
                }
                .drawBehind {
                    val ring = DAY_RING.toPx()
                    val at = Offset(size.width / 2f, ring / 2f + 1.dp.toPx())
                    val stroke = 2.6.dp.toPx()
                    val r = ring / 2f - stroke / 2f - 0.5.dp.toPx()
                    if (disc.alpha > 0f) drawCircle(disc, radius = r - (if (isToday && share != null) stroke * 1.25f else 0f), center = at)
                    if (share != null) {
                        drawCircle(c.groove, radius = r, center = at, style = Stroke(stroke))
                        val day = dayLine(filled.value, beyond.value, drawn(), ringOpening(r, stroke))
                        if (day.ring > 0.004f) {
                            drawArc(
                                ringColor,
                                startAngle = -90f,
                                sweepAngle = 360f * day.ring,
                                useCenter = false,
                                topLeft = Offset(at.x - r, at.y - r),
                                size = Size(r * 2, r * 2),
                                style = Stroke(stroke, cap = StrokeCap.Round),
                            )
                        }
                        bankLap(at, inner = r + stroke / 2f + 0.7.dp.toPx(), line = 1.5.dp.toPx(), broad = 2.6.dp.toPx(), turns = day.lap, gained = c.gold, missing = c.negative)
                    }
                }
                .clearAndSetSemantics { },
        ) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.padding(top = 1.dp).height(DAY_RING), contentAlignment = Alignment.Center) {
                    Text(
                        text = date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Bold,
                        color = when {
                            isToday && inMonth -> scheme.onPrimary
                            scheduled || explicitOrWorked || holiday != null -> scheme.onSurface
                            else -> scheme.onSurfaceVariant.copy(alpha = 0.72f)
                        },
                        // Within its ring, whatever the size of the fonts.
                        maxLines = 1,
                        softWrap = false,
                        autoSize = fitOneLine(MaterialTheme.typography.titleSmall, min = 7.sp),
                        modifier = Modifier.widthIn(max = DAY_RING - 11.dp),
                    )
                }
                // Clear of the lap outside the ring, which comes down to it on the longest days.
                if (office) Spacer(Modifier.height(1.5.dp))
                val note = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp, lineHeight = 14.sp)
                // With large fonts "−1h05" is wider than its cell: it shrinks to fit, never cut.
                val fit = fitOneLine(note, min = 6.sp)
                when {
                    shift != null -> Text(
                        if (delta != null && delta != 0) Fmt.compact(delta) else shift.code,
                        style = note,
                        color = if (delta != null && delta != 0) deltaColor(delta) else shiftColor(shift.color),
                        maxLines = 1,
                        softWrap = false,
                        autoSize = fit,
                    )
                    delta != null -> Text(Fmt.compact(delta), style = note, color = deltaColor(delta), maxLines = 1, softWrap = false, autoSize = fit)
                    type != null && !office -> Icon(type.icon, contentDescription = null, tint = type.tint(), modifier = Modifier.size(14.dp))
                    data.onCall.enabled && (record?.recoveryMinutes ?: 0) > 0 && record?.hasStamps != true ->
                        Icon(RecoveryIcon, contentDescription = null, tint = c.onCall, modifier = Modifier.size(14.dp))
                    // Stamps with no result yet: the day under way, or a past one to be fixed.
                    record?.hasStamps == true -> Box(
                        Modifier
                            .padding(top = 3.dp)
                            .size(6.dp)
                            .background(if (past) c.vacation else c.office, CircleShape),
                    )
                    holiday != null -> Icon(DayType.HOLIDAY.icon, contentDescription = null, tint = DayType.HOLIDAY.tint(), modifier = Modifier.size(14.dp))
                }
            }
            // On call: a dot on the shoulder of the day, clear of its number and of the cell's corner.
            if (inMonth && data.onCall.enabled && record?.onCall == true) OnCallBadge(Modifier.padding(start = 5.dp, top = 3.dp))
        }
        if (checked) {
            // On the corner of the frame, clear of the number.
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = LAP_ROOM, y = -LAP_ROOM)
                    .size(16.dp)
                    .graphicsLayer {
                        scaleX = pick.value
                        scaleY = pick.value
                    }
                    .background(primary, CircleShape)
                    .clearAndSetSemantics { },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = scheme.onPrimary, modifier = Modifier.size(12.dp))
            }
        }
    }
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
private fun MonthMix(month: YearMonth, data: StaccoData, calendar: WorkCalendar) {
    val days = remember(data) { data.parsedDays() }
    val counts = remember(data, month) {
        val inMonth = days.filterKeys { YearMonth.from(it) == month }
        listOf(
            DayType.OFFICE to inMonth.count { (date, record) -> calendar.effectiveType(date) == DayType.OFFICE && record.hasStamps },
            DayType.SMART to inMonth.count { it.value.type == DayType.SMART },
            DayType.TRAVEL to inMonth.count { it.value.type == DayType.TRAVEL },
            DayType.VACATION to inMonth.count { it.value.type == DayType.VACATION },
            DayType.SICK to inMonth.count { it.value.type == DayType.SICK },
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
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            counts.filter { (type, n) -> n > 0 || type == DayType.OFFICE }.forEach { (type, n) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(9.dp).background(type.tint(), CircleShape))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(type.shortLabel), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    Spacer(Modifier.width(5.dp))
                    RollingText(n.toString(), style = MaterialTheme.typography.titleSmall)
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

/** The month in numbers: what it brought to the hour bank, the hours worked and the remote days. */
@Composable
private fun MonthSummary(month: YearMonth, data: StaccoData, calendar: WorkCalendar, onExport: () -> Unit) {
    val days = remember(data) { data.parsedDays() }
    val inMonth = days.filterKeys { YearMonth.from(it) == month }
    val smart = inMonth.count { it.value.type == DayType.SMART }
    val bank = inMonth.keys.sumOf { calendar.delta(it) ?: 0 }
    val worked = inMonth.entries.sumOf { (date, _) ->
        if (calendar.effectiveType(date) == DayType.OFFICE) calendar.result(date)?.worked ?: 0 else 0
    }
    val planned = inMonth.keys.sumOf { calendar.required(it) }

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

@Composable
private fun OfficeDaysList(month: YearMonth, data: StaccoData, calendar: WorkCalendar, live: LiveDay?, onOpen: (LocalDate) -> Unit) {
    val days = remember(data) { data.parsedDays() }
    val entries = days.filter { (date, record) -> YearMonth.from(date) == month && record.hasStamps }
        .toSortedMap()
    if (entries.isEmpty()) return
    // The day in progress, whose bar grows with it: a night shift may still be running from yesterday.
    val active = remember(data, live) { Engine.activeDay(data, LocalDateTime.now()) }
    val activeDate = active.date
    // One scale for all the days, from a little before the first entry to a little after the last exit.
    val from = entries.values.minOf { it.entry ?: 540 } - 30
    val to = maxOf(entries.entries.maxOf { (date, r) -> r.exit ?: if (date == activeDate) active.minutes else r.lastStamp ?: 0 }, from + 540) + 30
    StaccoCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 20.dp)) {
        SectionLabel(stringResource(R.string.calendar_office_list), Modifier.padding(horizontal = 6.dp))
        Spacer(Modifier.height(8.dp))
        entries.forEach { (date, record) ->
            val required = calendar.required(date)
            val rules = calendar.breakRules(date)
            val result = calendar.result(date)
            val b = DayCalculator.breakInfo(record, rules, required, null)
            val shift = calendar.shift(date)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .bouncyClickable(pressed = 0.98f) { onOpen(date) }
                    .padding(vertical = 10.dp, horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.widthIn(min = 38.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(Fmt.weekdayNarrow(date.dayOfWeek), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.titleLarge)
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
                    DayBar(record, from, to, color = shift?.let { shiftColor(it.color) } ?: StaccoTheme.colors.office, now = active.minutes.takeIf { date == activeDate })
                    val breakText = if (shift != null && b.deducted == 0) {
                        stringResource(R.string.calendar_shift_line, shift.name)
                    } else if (record.breakOut == null && record.breakIn == null && b.deducted == 0) {
                        null // no break due on the day (up to 6h) and none stamped
                    } else if (record.breakOut == null && record.breakIn == null) {
                        stringResource(R.string.calendar_break_assumed, Fmt.duration(b.deducted))
                    } else {
                        stringResource(R.string.calendar_break, Fmt.time(record.breakOut), Fmt.time(record.breakIn))
                    }
                    if (breakText != null) {
                        Text(breakText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 5.dp))
                    }
                    // What is missing goes under the times: beside them it squeezed "08:40" apart.
                    when {
                        result != null -> {}
                        record.exit == null && date < activeDate ->
                            Text(stringResource(R.string.calendar_missing_exit), style = MaterialTheme.typography.labelMedium, color = StaccoTheme.colors.vacation)
                        date < activeDate && DayCalculator.issues(record).isNotEmpty() ->
                            Text(stringResource(R.string.calendar_fix), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                        else ->
                            Text(stringResource(R.string.calendar_incomplete), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
                    }
                }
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
private fun ShiftCounts(month: YearMonth, data: StaccoData, calendar: WorkCalendar) {
    val days = remember(data) { data.parsedDays() }
    val counts = data.work.shifts.map { shift ->
        shift to days.count { (date, record) -> YearMonth.from(date) == month && record.shiftId == shift.id && calendar.effectiveType(date) == DayType.OFFICE }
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
