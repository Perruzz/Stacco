package io.github.perruzz.stacco.ui.today

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.perruzz.stacco.BuildConfig
import io.github.perruzz.stacco.Links
import io.github.perruzz.stacco.R
import io.github.perruzz.stacco.domain.BankAlert
import io.github.perruzz.stacco.domain.BreakInfo
import io.github.perruzz.stacco.domain.DayFix
import io.github.perruzz.stacco.domain.DayIssue
import io.github.perruzz.stacco.domain.DayPhase
import io.github.perruzz.stacco.domain.DayType
import io.github.perruzz.stacco.domain.Rounding
import io.github.perruzz.stacco.domain.SmartPeriod
import io.github.perruzz.stacco.domain.StaccoData
import io.github.perruzz.stacco.domain.StampSlot
import io.github.perruzz.stacco.domain.TodaySnapshot
import io.github.perruzz.stacco.domain.VacationCalculator
import io.github.perruzz.stacco.domain.WorkCalendar
import io.github.perruzz.stacco.ui.LocalSkyStage
import io.github.perruzz.stacco.ui.MainTab
import io.github.perruzz.stacco.ui.MainViewModel
import io.github.perruzz.stacco.ui.bank.vacationHours
import io.github.perruzz.stacco.ui.calendar.DaySheet
import io.github.perruzz.stacco.ui.components.DayRing
import io.github.perruzz.stacco.ui.components.DialogFor
import io.github.perruzz.stacco.ui.components.IconBubble
import io.github.perruzz.stacco.ui.components.InfoRow
import io.github.perruzz.stacco.ui.components.Pill
import io.github.perruzz.stacco.ui.components.RingHead
import io.github.perruzz.stacco.ui.components.RollingText
import io.github.perruzz.stacco.ui.components.SectionLabel
import io.github.perruzz.stacco.ui.components.StaccoCard
import io.github.perruzz.stacco.ui.components.StaccoDialog
import io.github.perruzz.stacco.ui.components.TimePickerDialog
import io.github.perruzz.stacco.ui.components.bouncyClickable
import io.github.perruzz.stacco.ui.components.drawTrend
import io.github.perruzz.stacco.ui.components.lastWhile
import io.github.perruzz.stacco.ui.components.waitTurn
import io.github.perruzz.stacco.ui.components.readableWidth
import io.github.perruzz.stacco.ui.oncall.OnCallCard
import io.github.perruzz.stacco.ui.oncall.RecoveryReminderCard
import io.github.perruzz.stacco.ui.scene.Scene
import io.github.perruzz.stacco.ui.settings.openUrl
import io.github.perruzz.stacco.ui.theme.CardTitle
import io.github.perruzz.stacco.ui.theme.Motion
import io.github.perruzz.stacco.ui.theme.StaccoTheme
import io.github.perruzz.stacco.ui.theme.SunTimes
import io.github.perruzz.stacco.ui.theme.container
import io.github.perruzz.stacco.ui.theme.deltaColor
import io.github.perruzz.stacco.ui.theme.shiftColor
import io.github.perruzz.stacco.ui.theme.shiftContainer
import io.github.perruzz.stacco.ui.theme.sunTimes
import io.github.perruzz.stacco.ui.util.Fmt
import io.github.perruzz.stacco.ui.util.advice
import androidx.compose.ui.platform.LocalResources
import kotlinx.coroutines.launch
import androidx.compose.ui.layout.Placeable
import kotlin.math.roundToInt
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import io.github.perruzz.stacco.ui.util.quantityOf

@Composable
fun TodayScreen(viewModel: MainViewModel, onOpenTab: (MainTab) -> Unit) {
    val snapshot by viewModel.today.collectAsStateWithLifecycle()
    val supportDue by viewModel.support.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val s = snapshot ?: return
    var editing by remember { mutableStateOf<StampSlot?>(null) }
    var choosingType by remember { mutableStateOf(false) }
    var fixingExit by remember { mutableStateOf<LocalDate?>(null) }
    var fixingDay by remember { mutableStateOf<LocalDate?>(null) }

    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val sun = remember(s.calendarDate) { sunTimes(s.calendarDate, ZoneId.systemDefault()) }
    val hour = (s.nowMinutes % 1440) / 60f

    val working = s.isOffice || s.record.hasStamps
    // On call: the timer goes first, unless the working day is under way and nothing is running.
    val onCall = s.onCall
    val dayUnderWay = working && s.projection.phase in setOf(DayPhase.MORNING, DayPhase.ON_BREAK, DayPhase.AFTERNOON)
    val onCallFirst = onCall != null && onCall.onDuty && (onCall.running != null || !dayUnderWay)
    // Starting an intervention from the card below the stamps moves it to the top: follow it there
    // instead of leaving the screen on what slid up into its place.
    var wasFirst by remember { mutableStateOf(onCallFirst) }
    LaunchedEffect(onCallFirst) {
        if (onCallFirst && !wasFirst) scroll.animateScrollTo(0, spring(dampingRatio = 0.9f, stiffness = 220f))
        wasFirst = onCallFirst
    }
    // The exit stamped: the day ends on the dial, wherever the page was.
    val stage = if (working) stageOf(s) else null
    var lastStage by remember { mutableStateOf(stage) }
    LaunchedEffect(stage) {
        if (stage == DayStage.DONE && lastStage != null && lastStage != DayStage.DONE) scroll.animateScrollTo(0, spring(dampingRatio = 0.9f, stiffness = 180f))
        lastStage = stage
    }

    // Where the big number ends: scrolled past it, a small one stays in sight at the top.
    var heroEnd by remember { mutableIntStateOf(Int.MAX_VALUE) }
    val pastHero by remember { derivedStateOf { scroll.value > heroEnd } }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .readableWidth()
                .padding(start = 20.dp, end = 20.dp, top = top + 10.dp, bottom = bottom + 124.dp),
        ) {
            // Each piece carries the gap above it: a card that goes takes its own away.
            val under = Modifier.padding(top = GAP)
            var index = 0
            Appear(index++) { Header(s, greets = stage == null || (stage != DayStage.READY && stage != DayStage.DONE), onTypeClick = { choosingType = true }) }

            val toFix = s.dayToFix
            // Keeps the last day while the card animates away after the fix.
            var lastToFix by remember { mutableStateOf(toFix) }
            if (toFix != null) lastToFix = toFix
            Appear(index++, under) {
                AnimatedVisibility(
                    visible = toFix != null,
                    enter = fadeIn(tween(400)) + expandVertically(spring(dampingRatio = 0.8f, stiffness = 300f)),
                    exit = fadeOut(tween(300)) + shrinkVertically(tween(450, delayMillis = 150)),
                ) {
                    lastToFix?.let { (date, kind) ->
                        FixDayCard(
                            date = date,
                            kind = kind,
                            onFix = { if (kind == DayFix.MISSING_EXIT) fixingExit = date else fixingDay = date },
                        )
                    }
                }
            }

            val onCallCard: @Composable (TodaySnapshot) -> Unit = { day ->
                day.onCall?.let { duty ->
                    OnCallCard(
                        state = duty,
                        today = day.calendarDate,
                        onStart = viewModel::startIntervention,
                        onStop = viewModel::stopIntervention,
                        onOpen = { onOpenTab(MainTab.BANK) },
                    )
                }
            }
            Passing(onCallFirst, s, if (onCallFirst) index++ else index, onCallCard)

            // The hero steps back into the sky as the page comes up; not while someone plays in it.
            val stage = LocalSkyStage.current
            val stays = animateFloatAsState(if (stage?.playing == true) 1f else 0f, tween(400), label = "hero-stays")
            Box(
                under
                    .onSizeChanged { heroEnd = (it.height * 0.36f).toInt() }
                    .graphicsLayer {
                        // Kept as a picture once the page moves: fading and shrinking it then takes one
                        // texture a frame, instead of the dial, the ring and the digits painted again.
                        // At rest it is drawn in place, with no buffer and nothing cut at its edges.
                        compositingStrategy = if (scroll.value > 0 && stays.value < 1f) CompositingStrategy.Offscreen else CompositingStrategy.Auto
                        val away = (scroll.value / (size.height * 1.1f)).coerceIn(0f, 1f) * (1f - stays.value)
                        alpha = 1f - away
                        scaleX = 1f - 0.09f * away
                        scaleY = scaleX
                        transformOrigin = TransformOrigin(0.5f, 0.35f)
                    },
            ) {
                val stands = heroOf(s, working)
                AnimatedContent(
                    targetState = stands,
                    // One place makes way for the other, and the page under them glides to its new height.
                    // The new one shows from the start, faintly: its first drawing takes a while, and
                    // half way there it would leave the page empty.
                    transitionSpec = {
                        (fadeIn(tween(420)) + scaleIn(spring(dampingRatio = 0.8f, stiffness = 230f), initialScale = 0.9f)) togetherWith
                            (fadeOut(tween(240, delayMillis = 70)) + scaleOut(tween(320), targetScale = 1.05f)) using SizeTransform(clip = false) { _, _ -> Motion.gentle() }
                    },
                    contentAlignment = Alignment.TopCenter,
                    label = "hero",
                ) { shown ->
                    val day = lastWhile(shown == stands, s)
                    when (shown) {
                        HeroKind.SMART -> SmartHero(day, hour, sun, onOffice = { viewModel.setDayType(day.date, if (day.scheduled) null else DayType.OFFICE) })
                        HeroKind.TRAVEL -> RestingHero(Scene.TRAIN, stringResource(R.string.travel_title), stringResource(R.string.travel_body), hour, sun) {
                            TextButton(onClick = { choosingType = true }) { Text(stringResource(R.string.away_change)) }
                        }
                        HeroKind.VACATION, HeroKind.SICK, HeroKind.HOLIDAY -> AwayHero(day, hour, sun, onChange = { choosingType = true })
                        HeroKind.REST -> RestHero(day, hour, sun, onWork = { viewModel.stampAt(StampSlot.ENTRY, null) })
                        HeroKind.DIAL -> WorkingHero(
                            s = day,
                            sun = sun,
                            onStamp = viewModel::stampAt,
                            onTarget = { target -> viewModel.updateData { it.copy(notifications = it.notifications.copy(exitTarget = target)) } },
                        )
                    }
                }
            }

            Passing(working, s, if (working) index++ else index) { day ->
                StaccoCard {
                    SectionLabel(stringResource(R.string.section_stamps))
                    Spacer(Modifier.height(10.dp))
                    StampTimeline(
                        record = day.record,
                        next = day.nextSlot,
                        breakInfo = if (day.record.entry != null) day.projection.breakInfo else null,
                        worked = day.projection.result?.worked,
                        onEdit = { editing = it },
                        showBreak = day.expectsBreak,
                        counted = Rounding.counted(day.record, day.work.rounding),
                    )
                    val deducted = day.projection.breakInfo.deducted
                    val assumed = day.record.entry != null && day.record.breakOut == null && deducted > 0
                    AnimatedVisibility(assumed) {
                        Hint(
                            icon = Icons.Rounded.LocalCafe,
                            text = stringResource(R.string.stamps_break_assumed, Fmt.duration(lastWhile(assumed, deducted))),
                        )
                    }
                }
            }
            val summed = working && s.record.entry != null
            Passing(summed, s, if (summed) index++ else index) { SumCard(it) }
            val onCallBelow = onCall != null && onCall.onDuty && !onCallFirst
            Passing(onCallBelow, s, if (onCallBelow) index++ else index, onCallCard)
            val reminded = onCall != null && !onCall.onDuty && onCall.alert?.inWindow == true
            Passing(reminded, s, if (reminded) index++ else index) { day ->
                day.onCall?.let { RecoveryReminderCard(it, onOpen = { onOpenTab(MainTab.BANK) }) }
            }
            Appear(index++, under) { BankSummaryCard(s, onOpen = { onOpenTab(MainTab.BANK) }) }
            if (BuildConfig.DONATIONS) Appear(index++, under) {
                AnimatedVisibility(
                    visible = supportDue,
                    enter = fadeIn(tween(500)) + expandVertically(spring(dampingRatio = 0.8f, stiffness = 300f)),
                    exit = fadeOut(tween(300)) + shrinkVertically(tween(450, delayMillis = 150)),
                ) {
                    SupportCard(
                        onOpen = {
                            openUrl(context, Links.DONATE)
                            viewModel.supportOpened()
                        },
                        onLater = viewModel::supportLater,
                        onNever = viewModel::supportNever,
                    )
                }
            }
        }

        MiniClock(
            s = s,
            stage = stage,
            visible = pastHero,
            onClick = { scope.launch { scroll.animateScrollTo(0, spring(dampingRatio = 0.92f, stiffness = 180f)) } },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = top + 6.dp),
        )
    }

    DialogFor(editing) { slot ->
        val current = s.record[slot]
        TimePickerDialog(
            title = stringResource(slot.label),
            initialMinutes = current ?: defaultFor(slot, s),
            icon = slot.icon,
            onDismiss = { editing = null },
            onConfirm = {
                viewModel.setStamp(s.date, slot, it)
                editing = null
            },
            onClear = if (current != null) {
                {
                    viewModel.setStamp(s.date, slot, null)
                    editing = null
                }
            } else {
                null
            },
        )
    }

    fixingDay?.let { date ->
        DaySheet(date = date, data = s.data, viewModel = viewModel, onDismiss = { fixingDay = null })
    }

    DialogFor(fixingExit) { date ->
        TimePickerDialog(
            title = stringResource(R.string.missing_exit_pick, Fmt.longDateInline(date)),
            initialMinutes = remember { suggestedExit(s.data, date) },
            icon = StampSlot.EXIT.icon,
            onDismiss = { fixingExit = null },
            onConfirm = {
                viewModel.setStamp(date, StampSlot.EXIT, it)
                fixingExit = null
            },
        )
    }

    DialogFor(choosingType) {
        StaccoDialog(onDismiss = { choosingType = false }) {
            Text(stringResource(R.string.daytype_dialog_title), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(4.dp))
            Text(Fmt.longDate(s.date), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
            DayTypeSelector(
                selected = s.record.type,
                effective = if (s.record.type == null) s.type else null,
                smartBadge = "${s.smartUsed}/${s.data.smart.allowance}",
                onSelect = {
                    viewModel.setDayType(s.date, it)
                    choosingType = false
                },
            )
        }
    }
}

/** Where a forgotten exit most likely was: the planned end, or entry + hours + break. */
private fun suggestedExit(data: StaccoData, date: LocalDate): Int? {
    val record = data.days[date.toString()] ?: return null
    val entry = record.entry ?: return null
    val calendar = WorkCalendar.from(data)
    calendar.plannedEnd(date)?.let { return it }
    val out = record.breakOut
    val back = record.breakIn
    val rules = calendar.breakRules(date)
    val pause = when {
        out != null && back != null -> maxOf(back - out, rules.min)
        out != null -> rules.min
        else -> rules.unstamped
    }
    return entry + calendar.required(date) + pause
}

/** A sensible starting point for the time picker of an empty slot. */
private fun defaultFor(slot: StampSlot, s: TodaySnapshot): Int? = when (slot) {
    StampSlot.ENTRY -> s.projection.plannedStart
    StampSlot.BREAK_IN -> s.record.breakOut?.let { it + s.projection.breakInfo.deducted.coerceAtLeast(1) }
    StampSlot.EXIT -> s.targetExit
    else -> null
}

/** The room between a piece of Today and the next. */
private val GAP = 14.dp

/** What Today opens on: the dial, or the place to be on a day without stamps. */
private enum class HeroKind { DIAL, SMART, TRAVEL, VACATION, SICK, HOLIDAY, REST }

private fun heroOf(s: TodaySnapshot, working: Boolean): HeroKind = when {
    s.isSmart -> HeroKind.SMART
    s.isTravel -> HeroKind.TRAVEL
    s.isAway -> when (s.type) {
        DayType.VACATION -> HeroKind.VACATION
        DayType.SICK -> HeroKind.SICK
        else -> HeroKind.HOLIDAY
    }
    working -> HeroKind.DIAL
    else -> HeroKind.REST
}

/**
 * A card of Today that comes and goes with the day. Its room opens and closes with it, the gap above
 * included, and as it goes it still says what it said.
 */
@Composable
private fun Passing(visible: Boolean, s: TodaySnapshot, index: Int, content: @Composable (TodaySnapshot) -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(Motion.gentle(), clip = false),
        exit = fadeOut(tween(200)) + shrinkVertically(Motion.gentle(), clip = false),
    ) {
        val day = lastWhile(visible, s)
        Appear(index, Modifier.padding(top = GAP)) { content(day) }
    }
}

/** Staggered entrance for the cards of a screen. */
@Composable
fun Appear(index: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        waitTurn(45L * index)
        progress.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = 200f))
    }
    Box(
        modifier.graphicsLayer {
            alpha = progress.value.coerceIn(0f, 1f)
            translationY = (1f - progress.value) * 44.dp.toPx()
            val scale = 0.965f + 0.035f * progress.value
            scaleX = scale
            scaleY = scale
        },
    ) { content() }
}

/** The date and, while the big number has the stage, a greeting; on the right the kind of day. */
@Composable
private fun Header(s: TodaySnapshot, greets: Boolean, onTypeClick: () -> Unit) {
    val name = s.data.profile.name.trim()
    val greeting = stringResource(greetingFor(s.nowMinutes / 60))
    HeaderLayout {
        Column {
            Text(
                stringResource(R.string.today_date, Fmt.longDate(s.calendarDate)),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AnimatedVisibility(greets, enter = fadeIn() + expandVertically(Motion.gentle()), exit = fadeOut(tween(120)) + shrinkVertically(Motion.gentle())) {
                Text(
                    if (name.isEmpty()) greeting else stringResource(R.string.greeting_with_name, greeting, name),
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        }
        val type = s.type
        val shift = s.shift
        if (shift != null && type == DayType.OFFICE) {
            Pill(
                text = shift.name,
                icon = Icons.Rounded.Schedule,
                color = shiftContainer(shift.color),
                contentColor = MaterialTheme.colorScheme.onSurface,
                onClick = onTypeClick,
            )
        } else {
            Pill(
                text = stringResource(type.label),
                icon = type.icon,
                color = if (type == DayType.OFFICE) StaccoTheme.colors.card else type.container(),
                contentColor = MaterialTheme.colorScheme.onSurface,
                onClick = onTypeClick,
            )
        }
    }
}

/**
 * The greeting and the day type side by side, the type pill under the greeting when they do not
 * fit whole: with large fonts on a narrow phone "afternoon," stays one word (no ", Giulia" alone).
 */
@Composable
private fun HeaderLayout(content: @Composable () -> Unit) {
    Layout(content = content, modifier = Modifier.fillMaxWidth()) { measurables, constraints ->
        val width = constraints.maxWidth
        val gap = 12.dp.roundToPx()
        val (greeting, pill) = measurables
        val pillP = pill.measure(Constraints(maxWidth = width))
        val room = width - pillP.width - gap
        if (room >= greeting.minIntrinsicWidth(Constraints.Infinity)) {
            val greetingP = greeting.measure(Constraints(maxWidth = room))
            val height = maxOf(greetingP.height, pillP.height)
            layout(width, height) {
                greetingP.place(0, (height - greetingP.height) / 2)
                pillP.place(width - pillP.width, (height - pillP.height) / 2)
            }
        } else {
            val greetingP = greeting.measure(Constraints(maxWidth = width))
            val below = 8.dp.roundToPx()
            layout(width, greetingP.height + below + pillP.height) {
                greetingP.place(0, 0)
                pillP.place(0, greetingP.height + below)
            }
        }
    }
}

/** The day in a pill at the top once its big number has scrolled away: a tap goes back up to it. */
@Composable
private fun MiniClock(s: TodaySnapshot, stage: DayStage?, visible: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shown = visible && stage != null && stage != DayStage.READY && stage != DayStage.DONE
    AnimatedVisibility(
        visible = shown,
        modifier = modifier,
        enter = slideInVertically(spring(dampingRatio = 0.72f, stiffness = 420f)) { -it * 2 } + fadeIn(tween(160)),
        exit = slideOutVertically(tween(240)) { -it * 2 } + fadeOut(tween(200)),
    ) {
        val c = StaccoTheme.colors
        val (day, current) = lastWhile(shown, s to (stage ?: DayStage.WORKING))
        val ring = ringOf(day, current)
        val exit = day.targetExit
        val scheme = MaterialTheme.colorScheme
        Row(
            Modifier
                .shadow(6.dp, CircleShape)
                .background(if (StaccoTheme.dark) scheme.surfaceContainerHighest else scheme.surfaceContainerLowest)
                .bouncyClickable(onClick = onClick)
                .padding(start = 8.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DayRing(
                progress = ring.progress,
                colors = listOf(scheme.primary, if (current == DayStage.BREAK) c.lunch else c.sun),
                trackColor = c.groove,
                thickness = 4.dp,
                inset = 4.dp,
                flowing = false,
                head = RingHead.NONE,
                modifier = Modifier.size(30.dp),
            ) {}
            Spacer(Modifier.width(10.dp))
            val number = when (current) {
                DayStage.BREAK -> Fmt.duration((day.nowMinutes - (day.record.breakOut ?: day.nowMinutes)).coerceAtLeast(0))
                DayStage.OVERTIME -> "+" + Fmt.duration((day.nowMinutes - (exit ?: day.nowMinutes)).coerceAtLeast(0))
                DayStage.EXTRA -> Fmt.duration(day.projection.workedSoFar)
                // Whole minutes left, counting the one under way: it reads 1m until the exit.
                else -> Fmt.duration((day.secondsTo(exit ?: day.nowMinutes) + 59).coerceAtLeast(0) / 60)
            }
            RollingText(number, style = MaterialTheme.typography.titleLarge, color = scheme.onSurface)
            if (exit != null && current != DayStage.EXTRA) {
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.hero_at, Fmt.timeDay(exit)), style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
            }
        }
    }
}

/** A gentle nudge about a day the bank skips: exit never stamped, or stamps that do not add up. */
@Composable
private fun FixDayCard(date: LocalDate, kind: DayFix, onFix: () -> Unit) {
    val missingExit = kind == DayFix.MISSING_EXIT
    val c = StaccoTheme.colors
    StaccoCard(color = c.vacationContainer.copy(alpha = 0.72f)) {
        Row(verticalAlignment = Alignment.Top) {
            IconBubble(
                if (missingExit) StampSlot.EXIT.icon else Icons.Rounded.Warning,
                tint = c.vacation,
                container = c.vacation.copy(alpha = 0.16f),
                size = 44.dp,
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(if (missingExit) R.string.missing_exit_title else R.string.fix_day_title, Fmt.longDateInline(date)),
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(if (missingExit) R.string.missing_exit_body else R.string.fix_day_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                FilledTonalButton(
                    onClick = onFix,
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = c.vacation.copy(alpha = 0.2f), contentColor = MaterialTheme.colorScheme.onSurface),
                ) {
                    Text(stringResource(if (missingExit) R.string.missing_exit_action else R.string.fix_day_action))
                }
            }
        }
    }
}

// --- The sum of the day -------------------------------------------------------------------------

/** How the exit comes out, written as the sum it is, and the other exits the rules allow. */
@Composable
private fun SumCard(s: TodaySnapshot) {
    val p = s.projection
    val b = p.breakInfo
    val c = StaccoTheme.colors
    val scheme = MaterialTheme.colorScheme
    StaccoCard {
        SectionLabel(stringResource(R.string.sum_title))
        Spacer(Modifier.height(12.dp))

        if (!p.isValid) {
            Hint(
                icon = Icons.Rounded.Warning,
                text = stringResource(
                    if (DayIssue.BREAK_NOT_CLOSED in p.issues) R.string.calc_issue_break else R.string.calc_issue_order,
                ),
                color = scheme.error,
            )
            return@StaccoCard
        }

        if (p.required == 0) {
            Hint(icon = Icons.Rounded.Info, text = stringResource(R.string.calc_extra_day))
            return@StaccoCard
        }

        val entry = s.record.entry ?: return@StaccoCard
        if (p.isShift) {
            val shift = s.shift
            val end = p.plannedEnd ?: 0
            InfoRow(
                icon = Icons.Rounded.Flag,
                iconTint = shift?.let { shiftColor(it.color) } ?: scheme.primary,
                title = stringResource(R.string.calc_shift_end),
                value = Fmt.timeDay(end),
                emphasized = true,
                supporting = shift?.let { stringResource(R.string.calc_shift_sub, it.name, Fmt.time(it.start), Fmt.duration(p.required)) },
            )
            val projected = (end - entry - b.deducted) - p.required
            InfoRow(
                icon = Icons.Rounded.Savings,
                iconTint = deltaColor(projected),
                title = stringResource(R.string.calc_shift_delta),
                value = Fmt.duration(projected, signed = true),
                valueColor = deltaColor(projected),
                supporting = stringResource(R.string.calc_shift_delta_sub, Fmt.time(entry)),
            )
            if (b.deducted > 0 || !b.assumed) {
                InfoRow(
                    icon = Icons.Rounded.Restaurant,
                    iconTint = c.lunch,
                    title = stringResource(R.string.calc_break),
                    value = Fmt.duration(b.deducted),
                    supporting = breakSupport(b),
                )
            }
            return@StaccoCard
        }

        // The entry as the company counts it: with the rounding on, the sum adds up from there.
        val counted = Rounding.counted(s.record, s.work.rounding).entry ?: entry
        val withBreak = b.deducted > 0 || !b.assumed
        SumLine {
            Term(Fmt.time(counted), stringResource(R.string.sum_entry), scheme.onSurface)
            Operator("+")
            Term(Fmt.duration(p.required), stringResource(R.string.sum_work), scheme.primary)
            if (withBreak) {
                Operator("+")
                Term(Fmt.duration(b.deducted), stringResource(R.string.sum_break), c.lunchInk)
            }
            Operator("=")
            Term(Fmt.timeDay(p.standardExit), stringResource(R.string.sum_exit), scheme.onSurface, strong = true)
        }
        if (withBreak) {
            Spacer(Modifier.height(10.dp))
            Text(breakSupport(b), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        }

        val bankBefore = p.bankBefore
        val bankExit = p.bankExit
        val standard = p.standardExit
        if (bankExit != null && standard != null) {
            when {
                bankBefore > 0 && bankExit < standard -> {
                    val flex = p.required - p.minimum
                    val capped = p.bankUsage >= flex && bankBefore > flex
                    Spacer(Modifier.height(6.dp))
                    InfoRow(
                        icon = Icons.Rounded.Savings,
                        iconTint = c.positive,
                        title = stringResource(R.string.calc_bank_early),
                        value = Fmt.timeDay(bankExit),
                        valueColor = c.positive,
                        supporting = stringResource(
                            R.string.calc_bank_early_sub,
                            Fmt.duration(p.bankUsage),
                            Fmt.duration(bankBefore - p.bankUsage),
                        ) + if (capped) stringResource(R.string.calc_bank_capped, Fmt.duration(flex)) else "",
                    )
                }
                bankBefore > 0 -> Hint(icon = Icons.Rounded.Info, text = stringResource(R.string.calc_bank_no_flex))
                bankBefore < 0 -> {
                    val plan = s.alerts.filterIsInstance<BankAlert.Negative>().firstOrNull()
                    Spacer(Modifier.height(6.dp))
                    InfoRow(
                        icon = Icons.AutoMirrored.Rounded.TrendingUp,
                        iconTint = c.negative,
                        title = stringResource(R.string.calc_bank_recover),
                        value = Fmt.timeDay(bankExit),
                        valueColor = c.negative,
                        supporting = if (plan != null && plan.officeDaysLeft > 1) {
                            stringResource(R.string.calc_bank_recover_plan, Fmt.duration(-bankBefore), Fmt.duration(plan.perDay))
                        } else {
                            stringResource(R.string.calc_bank_recover_sub, Fmt.duration(-bankBefore))
                        },
                    )
                }
                else -> Unit
            }
        }
        val minimumExit = p.minimumExit
        if (p.minimum < p.required && minimumExit != null && minimumExit != bankExit) {
            InfoRow(
                icon = Icons.Rounded.HourglassBottom,
                iconTint = scheme.tertiary,
                title = stringResource(R.string.calc_minimum),
                value = Fmt.timeDay(minimumExit),
                supporting = stringResource(R.string.calc_minimum_sub, Fmt.duration(p.minimum)),
            )
        }
    }
}

/**
 * The sum of the day, a term after the other: evenly spaced on one line or, with large fonts, on as
 * many as it takes, each sign with the number after it and the result at the end of its line.
 */
@Composable
private fun SumLine(content: @Composable () -> Unit) {
    Layout(content, Modifier.fillMaxWidth()) { measurables, constraints ->
        val width = constraints.maxWidth
        val parts = measurables.map { it.measure(Constraints(maxWidth = width)) }
        val near = 8.dp.roundToPx()
        val taken = parts.sumOf { it.width }
        if (taken + near * (parts.size - 1) <= width) {
            val height = parts.maxOf { it.height }
            return@Layout layout(width, height) {
                val free = (width - taken).toFloat() / (parts.size - 1)
                var x = 0f
                for (part in parts) {
                    part.place(x.roundToInt(), (height - part.height) / 2)
                    x += part.width + free
                }
            }
        }
        // A number, then each sign with its own.
        val groups = listOf(parts.take(1)) + parts.drop(1).chunked(2)
        fun widthOf(group: List<Placeable>) = group.sumOf { it.width } + near * (group.size - 1)
        val lines = mutableListOf(mutableListOf(groups.first()))
        for (group in groups.drop(1)) {
            val line = lines.last()
            if (line.sumOf { widthOf(it) + near } + widthOf(group) <= width) line += group else lines += mutableListOf(group)
        }
        val heights = lines.map { line -> line.maxOf { group -> group.maxOf { it.height } } }
        layout(width, heights.sum() + near * (lines.size - 1)) {
            var y = 0
            lines.forEachIndexed { l, line ->
                var x = 0
                for (group in line) {
                    if (group === groups.last()) x = width - widthOf(group)
                    for (part in group) {
                        part.place(x, y + (heights[l] - part.height) / 2)
                        x += part.width + near
                    }
                }
                y += heights[l] + near
            }
        }
    }
}

/** A number of the sum with its name under it. */
@Composable
private fun Term(value: String, name: String, color: Color, strong: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        RollingText(value, style = if (strong) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineSmall, color = color)
        Text(name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
private fun Operator(sign: String) =
    Text(sign, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(bottom = 16.dp))

@Composable
private fun breakSupport(b: BreakInfo): String = when {
    b.ongoing -> stringResource(R.string.calc_break_ongoing, Fmt.duration(b.actual ?: 0))
    b.assumed -> stringResource(R.string.calc_break_assumed)
    b.shortfall > 0 -> stringResource(R.string.calc_break_short, Fmt.duration(b.actual ?: 0), Fmt.duration(b.deducted))
    else -> stringResource(R.string.calc_break_ok)
}

@Composable
fun Hint(icon: ImageVector, text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(color.copy(alpha = 0.08f))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

// --- The hour bank at a glance ------------------------------------------------------------------

@Composable
private fun BankSummaryCard(s: TodaySnapshot, onOpen: () -> Unit) {
    val ledger = s.ledger
    StaccoCard(onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.bank_card_title), style = CardTitle)
                RollingText(
                    Fmt.duration(ledger.balance, signed = true),
                    style = MaterialTheme.typography.displaySmall,
                    unitStyle = MaterialTheme.typography.headlineSmall,
                    color = deltaColor(ledger.balance),
                )
                ledger.todayDelta?.let { delta ->
                    Text(stringResource(R.string.bank_card_today, Fmt.duration(delta, signed = true)), style = MaterialTheme.typography.labelLarge, color = deltaColor(delta))
                }
            }
            // The chart of the hour bank, in small: the same days.
            val expiry = s.data.bank.positiveExpiry
            val line = remember(ledger, expiry) { ledger.trend(expiry).points }
            if (line.size >= 3) Sparkline(line, deltaColor(ledger.balance), Modifier.width(108.dp).height(52.dp))
            Spacer(Modifier.width(12.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), modifier = Modifier.size(15.dp))
        }
        s.alerts.forEach { alert -> AlertBanner(alert) }
    }
}

/** The balance over its period in one stroke. */
@Composable
private fun Sparkline(values: List<Int>, color: Color, modifier: Modifier = Modifier) {
    val drawn = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        waitTurn(350)
        drawn.animateTo(1f, tween(1100, easing = Motion.Arrive))
    }
    Canvas(modifier) { drawTrend(values, color, drawn.value) }
}

@Composable
fun AlertBanner(alert: BankAlert, modifier: Modifier = Modifier) {
    val c = StaccoTheme.colors
    when (alert) {
        is BankAlert.Expiry -> {
            val urgent = alert.inWindow || alert.atRisk
            val color = if (urgent) c.vacation else MaterialTheme.colorScheme.primary
            AlertRow(
                icon = Icons.Rounded.HourglassBottom,
                color = color,
                title = pluralStringResource(R.plurals.alert_expiry, quantityOf(alert.balance), Fmt.duration(alert.balance), Fmt.dayMonth(alert.expiry)),
                body = alert.advice(LocalResources.current),
                modifier = modifier,
            )
        }
        is BankAlert.Negative -> AlertRow(
            icon = Icons.Rounded.Warning,
            color = c.negative,
            title = stringResource(R.string.alert_negative, Fmt.duration(-alert.balance), Fmt.dayMonth(alert.monthEnd)),
            body = alert.advice(LocalResources.current),
            modifier = modifier,
        )
    }
}

@Composable
internal fun AlertRow(icon: ImageVector, color: Color, title: String, body: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(color.copy(alpha = 0.10f))
            .padding(14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// --- Days without stamps ------------------------------------------------------------------------

@Composable
private fun SmartHero(s: TodaySnapshot, hour: Float, sun: SunTimes, onOffice: () -> Unit) {
    RestingHero(Scene.HOME, stringResource(R.string.smart_title), stringResource(R.string.smart_body), hour, sun) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            StaccoCard(contentPadding = PaddingValues(18.dp)) {
                SmartQuota(used = s.smartUsed, allowance = s.data.smart.allowance, period = s.data.smart.period, month = YearMonth.from(s.date))
            }
            Spacer(Modifier.height(6.dp))
            TextButton(onClick = onOffice) {
                Icon(DayType.OFFICE.icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.smart_switch))
            }
        }
    }
}

@Composable
private fun AwayHero(s: TodaySnapshot, hour: Float, sun: SunTimes, onChange: () -> Unit) {
    val type = s.type ?: DayType.HOLIDAY
    val (title, body) = when (type) {
        DayType.VACATION -> stringResource(R.string.away_vacation_title) to stringResource(R.string.away_vacation_body)
        DayType.SICK -> stringResource(R.string.away_sick_title) to stringResource(R.string.away_sick_body)
        else -> stringResource(R.string.away_holiday_title) to (
            s.holiday?.let { stringResource(R.string.away_holiday_named, stringResource(it.label)) }
                ?: stringResource(R.string.away_holiday_body)
            )
    }
    val scene = when (type) {
        DayType.VACATION -> Scene.SEA
        DayType.SICK -> Scene.TEA
        else -> Scene.FIREWORKS
    }
    RestingHero(scene, title, body, hour, sun) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (type == DayType.VACATION && s.data.vacation.tracked) {
                val left = remember(s.data, s.date) { VacationCalculator.balance(s.data, s.date).available }
                Pill(
                    stringResource(R.string.away_vacation_left, vacationHours(left)),
                    icon = DayType.VACATION.icon,
                    color = type.container(),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(6.dp))
            }
            TextButton(onClick = onChange) { Text(stringResource(R.string.away_change)) }
        }
    }
}

@Composable
private fun RestHero(s: TodaySnapshot, hour: Float, sun: SunTimes, onWork: () -> Unit) {
    RestingHero(
        Scene.SPROUT,
        stringResource(R.string.rest_title),
        stringResource(R.string.rest_body, s.date.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, LocalConfiguration.current.locales[0])),
        hour,
        sun,
    ) {
        TextButton(onClick = onWork) {
            Icon(StampSlot.ENTRY.icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.rest_work))
        }
    }
}

/** The remote days of the period, one dot each: the used ones filled, those beyond the limit in red. */
@Composable
fun SmartQuota(used: Int, allowance: Int, period: SmartPeriod, month: YearMonth, modifier: Modifier = Modifier) {
    val c = StaccoTheme.colors
    val over = used > allowance
    val left = (allowance - used).coerceAtLeast(0)
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (period == SmartPeriod.MONTH) {
                    Fmt.smooth(pluralStringResource(R.plurals.smart_quota_month, allowance, used, allowance, Fmt.monthName(month)))
                } else {
                    pluralStringResource(R.plurals.smart_quota_week, allowance, used, allowance)
                },
                style = MaterialTheme.typography.labelLarge,
                color = if (over) c.negative else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                pluralStringResource(R.plurals.smart_left, left, left),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(10.dp))
        val total = maxOf(used, allowance)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (i in 0 until total) {
                val color = when {
                    i >= allowance -> c.negative
                    i < used -> c.smart
                    else -> c.smart.copy(alpha = 0.22f)
                }
                QuotaDot(i, color)
            }
        }
    }
}

@Composable
private fun QuotaDot(index: Int, color: Color) {
    val shown by androidx.compose.animation.animateColorAsState(color, tween(300), label = "quota")
    val pop = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        waitTurn(160L + 28L * index)
        pop.animateTo(1f, Motion.bouncy())
    }
    Box(
        Modifier
            .size(width = 18.dp, height = 12.dp)
            .graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            }
            .background(shown, RoundedCornerShape(6.dp)),
    )
}
