package io.github.perruzz.stacco.ui.bank

import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import io.github.perruzz.stacco.ui.components.MaxContentWidth
import io.github.perruzz.stacco.ui.components.AdaptiveRow
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.HourglassDisabled
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.perruzz.stacco.R
import io.github.perruzz.stacco.ui.calendar.DaySheet
import io.github.perruzz.stacco.domain.Engine
import io.github.perruzz.stacco.ui.oncall.RecoveryCard
import io.github.perruzz.stacco.domain.AlertPlanner
import io.github.perruzz.stacco.domain.BankLedger
import io.github.perruzz.stacco.domain.BankTrend
import io.github.perruzz.stacco.domain.ExpiryPeriod
import io.github.perruzz.stacco.domain.Movement
import io.github.perruzz.stacco.domain.MovementKind
import io.github.perruzz.stacco.domain.RecoveryLedger
import io.github.perruzz.stacco.domain.VacationCalculator
import io.github.perruzz.stacco.domain.WorkCalendar
import io.github.perruzz.stacco.ui.MainViewModel
import io.github.perruzz.stacco.ui.components.ConfirmDialog
import io.github.perruzz.stacco.ui.components.DurationPickerDialog
import io.github.perruzz.stacco.ui.components.IconBubble
import io.github.perruzz.stacco.ui.components.RollingText
import io.github.perruzz.stacco.ui.components.SectionLabel
import io.github.perruzz.stacco.ui.components.SoftButton
import io.github.perruzz.stacco.ui.components.StaccoCard
import io.github.perruzz.stacco.ui.theme.StaccoTheme
import io.github.perruzz.stacco.ui.theme.deltaColor
import io.github.perruzz.stacco.ui.today.AlertBanner
import io.github.perruzz.stacco.ui.today.Appear
import io.github.perruzz.stacco.ui.util.Fmt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import io.github.perruzz.stacco.domain.BankAlert
import io.github.perruzz.stacco.ui.components.DialogFor
import io.github.perruzz.stacco.ui.components.keepInSightWith
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import io.github.perruzz.stacco.ui.theme.HeroNumber
import io.github.perruzz.stacco.ui.theme.HeroUnit
import io.github.perruzz.stacco.ui.theme.Motion
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import kotlin.math.max
import kotlin.math.min

@Composable
fun BankScreen(viewModel: MainViewModel) {
    val dataState by viewModel.data.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val todayDone by viewModel.todayDone.collectAsStateWithLifecycle()
    val data = dataState ?: return
    val ledger = accounts?.ledger ?: BankLedger.EMPTY
    val recovery = accounts?.recovery ?: RecoveryLedger.EMPTY
    val today = LocalDate.now()

    var setting by remember { mutableStateOf(false) }
    var editingVacation by remember { mutableStateOf(false) }
    var settingVacation by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Movement?>(null) }
    var fixing by remember { mutableStateOf<LocalDate?>(null) }
    // Before the working day under way (yesterday's during a night shift): those days are over.
    val toFix = remember(data) { Engine.daysToFix(data, Engine.activeDay(data, LocalDateTime.now()).date) }

    val alerts = remember(ledger, data, todayDone) {
        AlertPlanner.plan(
            balance = ledger.balance,
            today = today,
            todayDone = todayDone,
            calendar = WorkCalendar.from(data),
            work = data.work,
            bank = data.bank,
        )
    }
    val recoveryAlert = remember(recovery, data, todayDone) {
        AlertPlanner.planRecovery(recovery, today, todayDone, WorkCalendar.from(data), data.work, data.bank)
    }
    val movements = remember(ledger) { ledger.movements.asReversed() }
    val grouped = remember(movements) { movements.groupBy { YearMonth.from(it.date) }.toList() }
    val trend = remember(ledger, data.bank.positiveExpiry) { ledger.trend(data.bank.positiveExpiry) }
    // The day under the finger on the chart: the big number shows its balance.
    var looked by remember(trend) { mutableStateOf<Int?>(null) }

    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // On a tablet or in landscape the cards stay within the readable width, centred.
    var listWidth by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val side = with(density) { maxOf(20.dp, (listWidth.toDp() - MaxContentWidth) / 2 + 20.dp) }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { listWidth = it.width },
        contentPadding = PaddingValues(start = side, end = side, top = top + 12.dp, bottom = bottom + 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "balance") {
            Appear(0) { BalanceHero(ledger, trend, looked) }
        }
        item(key = "chart") {
            Appear(1) {
                Column {
                    BalanceChart(trend, periodName(data.bank.positiveExpiry, trend), looked, onLook = { looked = it }, modifier = Modifier.bleed(minOf(side, 20.dp)))
                    Spacer(Modifier.height(18.dp))
                    // Side by side when both fit whole, one under the other with large fonts on a narrow phone.
                    AdaptiveRow {
                        SoftButton(stringResource(R.string.bank_set), Icons.Rounded.EditCalendar, onClick = { setting = true })
                        SoftButton(stringResource(R.string.bank_add), Icons.Rounded.Add, onClick = { adding = true })
                    }
                }
            }
        }
        if (toFix.isNotEmpty()) {
            item(key = "to-fix") {
                Appear(2) { DaysToFixCard(toFix, today, onOpen = { fixing = it }, modifier = Modifier.animateItem()) }
            }
        }
        item(key = "deadlines") {
            Appear(3) {
                StaccoCard {
                    SectionLabel(stringResource(R.string.bank_deadlines))
                    if (alerts.isEmpty()) {
                        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StaccoTheme.colors.gold)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                stringResource(if (ledger.balance == 0) R.string.bank_all_good_zero else R.string.bank_all_good),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    alerts.forEach { alert ->
                        AlertBanner(alert)
                        if (alert is BankAlert.Expiry && alert.maxPerDay > 0) DayDots(needed = alert.daysNeeded, left = alert.officeDaysLeft, modifier = Modifier.padding(top = 12.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        rulesSummary(data.bank.positiveExpiry.name, data.bank.negativeMustBeRecovered),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (data.onCall.enabled) {
            item(key = "recovery") {
                Appear(4) { RecoveryCard(data, recovery, recoveryAlert) }
            }
        }
        item(key = "vacation") {
            Appear(4) {
                VacationCard(data, onSetAvailable = { settingVacation = true }, onAnnual = { editingVacation = true })
            }
        }
        item(key = "movements-title") {
            Appear(5) { SectionLabel(stringResource(R.string.bank_movements), Modifier.padding(top = 8.dp)) }
        }
        if (movements.isEmpty()) {
            item(key = "empty") {
                Appear(6) {
                    Text(
                        stringResource(R.string.bank_no_movements),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                    )
                }
            }
        }
        items(grouped, key = { (month, _) -> "m-$month" }) { (month, list) ->
            MonthMovements(month, list, onDelete = { deleting = it }, modifier = Modifier.animateItem())
        }
    }

    fixing?.let { date ->
        DaySheet(date = date, data = data, viewModel = viewModel, onDismiss = { fixing = null })
    }
    DialogFor(setting) {
        DurationPickerDialog(
            title = stringResource(R.string.bank_set_title),
            subtitle = stringResource(R.string.bank_set_sub),
            initialMinutes = ledger.balance,
            icon = Icons.Rounded.Tune,
            allowNegative = true,
            maxHours = 300,
            onDismiss = { setting = false },
            onConfirm = {
                viewModel.setBalance(it)
                setting = false
            },
        )
    }
    DialogFor(editingVacation) {
        VacationAnnualDialog(
            settings = data.vacation,
            dayMinutes = VacationCalculator.typicalDay(data.work),
            onDismiss = { editingVacation = false },
            onConfirm = { minutes, carry ->
                viewModel.updateData { it.copy(vacation = it.vacation.copy(annualMinutes = minutes, carryOver = carry)) }
                editingVacation = false
            },
        )
    }
    DialogFor(settingVacation) {
        VacationAvailableDialog(
            current = VacationCalculator.balance(data, today).available,
            onDismiss = { settingVacation = false },
            onConfirm = {
                viewModel.setVacationAvailable(it)
                settingVacation = false
            },
        )
    }
    DialogFor(adding) {
        AdjustmentDialog(
            onDismiss = { adding = false },
            onConfirm = { minutes, note ->
                viewModel.addAdjustment(LocalDate.now(), minutes, note)
                adding = false
            },
        )
    }
    DialogFor(deleting) { m ->
        ConfirmDialog(
            title = stringResource(R.string.bank_delete_title),
            text = stringResource(R.string.bank_delete_text, Fmt.duration(m.amount, signed = true)),
            confirmLabel = stringResource(R.string.action_delete),
            icon = Icons.Rounded.DeleteOutline,
            destructive = true,
            onDismiss = { deleting = null },
            onConfirm = {
                m.adjustmentId?.let(viewModel::deleteAdjustment)
                deleting = null
            },
        )
    }
}

@Composable
private fun rulesSummary(expiry: String, negative: Boolean): String {
    val expiryText = when (expiry) {
        "NEVER" -> stringResource(R.string.rules_expiry_never)
        "MONTHLY" -> stringResource(R.string.expiry_monthly)
        "BIMONTHLY" -> stringResource(R.string.expiry_bimonthly)
        "QUARTERLY" -> stringResource(R.string.expiry_quarterly)
        "FOUR_MONTHLY" -> stringResource(R.string.expiry_four_monthly)
        "SEMIANNUAL" -> stringResource(R.string.expiry_semiannual)
        else -> stringResource(R.string.expiry_annual)
    }
    val negativeText = stringResource(if (negative) R.string.rules_negative_monthly else R.string.rules_negative_free)
    return if (expiry == "NEVER") "$expiryText · $negativeText" else stringResource(R.string.rules_expiry, expiryText.lowercase()).replaceFirstChar { it.uppercase() } + " · " + negativeText
}

/** The period of the chart in words: the one its hours expire with. */
@Composable
private fun periodName(expiry: ExpiryPeriod, trend: BankTrend): String = stringResource(
    when (expiry) {
        ExpiryPeriod.MONTHLY -> R.string.bank_period_month
        ExpiryPeriod.BIMONTHLY -> R.string.bank_period_two_months
        ExpiryPeriod.QUARTERLY -> R.string.bank_period_quarter
        ExpiryPeriod.FOUR_MONTHLY -> R.string.bank_period_four_months
        ExpiryPeriod.SEMIANNUAL -> R.string.bank_period_half_year
        ExpiryPeriod.ANNUAL -> R.string.bank_period_year
        ExpiryPeriod.NEVER -> if (trend.days.size >= 365) R.string.bank_period_last_year else R.string.bank_period_all
    },
)

/** The balance in big figures on the sky; with a finger on the chart, that of the day it points at. */
@Composable
internal fun BalanceHero(ledger: BankLedger, trend: BankTrend, looked: Int?) {
    val balance = looked?.let { trend.balances.getOrNull(it) } ?: ledger.balance
    val ink by animateColorAsState(deltaColor(balance), tween(260), label = "balance")
    val day = looked?.let { trend.days.getOrNull(it) }
    Column(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.bank_title), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(10.dp))
        // Not cut to its size, which runs after that of the date: "omenica 4 ottobr" under the finger.
        AnimatedContent(
            day,
            transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(90)) using SizeTransform(clip = false) },
            contentKey = { it != null },
            contentAlignment = Alignment.Center,
            label = "balance-day",
        ) { shown ->
            Text(
                if (shown == null) stringResource(R.string.bank_balance) else Fmt.longDate(shown),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        RollingText(Fmt.duration(balance, signed = true), style = HeroNumber, unitStyle = HeroUnit, unitColor = ink, color = ink, rollIn = true)
        // The line is always there, so that the chart does not move when it has nothing to say.
        val note = when {
            looked != null -> (balance - trend.before(looked)).takeIf { it != 0 }?.let { Fmt.duration(it, signed = true) }
            else -> ledger.todayDelta?.let { stringResource(R.string.bank_today_delta, Fmt.duration(it, signed = true)) }
        }
        Text(note.orEmpty(), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Lets a drawing run past the page margins, to the edges of the screen. */
private fun Modifier.bleed(margin: Dp): Modifier = layout { measurable, constraints ->
    val extra = margin.roundToPx()
    val placeable = measurable.measure(constraints.copy(minWidth = constraints.maxWidth + 2 * extra, maxWidth = constraints.maxWidth + 2 * extra))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-extra, 0) }
}

/**
 * Points the chart is drawn through, whatever its days: a shape can turn into another. As many as the
 * longest period has balances, those of a leap year and the one it opened with.
 */
private const val SAMPLES = 367

/** A trend as heights from 0 (bottom) to 1 (top), with the height of the zero line. */
private class Curve(val heights: FloatArray, val zero: Float)

/** One curve turning into another, as far as [progress] says. */
private class Morph(val from: Curve, val to: Curve) {
    val progress = Animatable(if (from === to) 1f else 0f)

    fun height(i: Int) = from.heights[i] + (to.heights[i] - from.heights[i]) * progress.value
    val zero: Float get() = from.zero + (to.zero - from.zero) * progress.value

    /** The shape on screen now, even halfway between the two. */
    fun now() = Curve(FloatArray(SAMPLES) { height(it) }, zero)
}

private fun curveOf(trend: BankTrend): Curve {
    val values = trend.points
    val high = max(60, values.max())
    val low = min(values.min(), 0).let { if (it == 0) -high / 7 else min(-60, it) }
    fun height(v: Float) = (v - low) / (high - low)
    val heights = FloatArray(SAMPLES) { i ->
        val at = i / (SAMPLES - 1f) * (values.size - 1)
        val a = at.toInt().coerceAtMost(values.size - 2)
        // Flat at every day and curved in between: the line never goes where the balance was not.
        val t = (at - a).let { it * it * (3f - 2f * it) }
        height(values[a] + (values[a + 1] - values[a]) * t)
    }
    return Curve(heights, height(0f))
}

/**
 * The balance day by day over the [period] under way, from one edge of the screen to the other: it
 * sets off from what the period opened with and each day ends a step further on. It draws itself,
 * turns into its new shape when the balance changes, and a finger along it reads each day.
 */
@Composable
internal fun BalanceChart(trend: BankTrend, period: String, looked: Int?, onLook: (Int?) -> Unit, modifier: Modifier = Modifier) {
    if (trend.empty) {
        Text(
            stringResource(R.string.bank_chart_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 40.dp, horizontal = 24.dp),
        )
        return
    }
    val c = StaccoTheme.colors
    val axis = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val ink = MaterialTheme.colorScheme.onSurface
    val haptics = LocalHapticFeedback.current
    // Each new shape starts from the one on screen, with a progress of its own that is at zero from
    // the first frame: with one for all of them, the new shape flashed whole before setting off.
    val last = remember { arrayOfNulls<Morph>(1) }
    val morph = remember(trend) {
        val target = curveOf(trend)
        Snapshot.withoutReadObservation { Morph(last[0]?.now() ?: target, target) }.also { last[0] = it }
    }
    LaunchedEffect(morph) { morph.progress.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = 160f)) }
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) { reveal.animateTo(1f, tween(1400, delayMillis = 120, easing = Motion.Travel)) }
    val touch by animateFloatAsState(if (looked != null) 1f else 0f, tween(180), label = "chart-touch")
    // Where the cursor is, in days: a state, so that the chart draws itself again whenever it moves,
    // and read only while drawing, so that moving it takes nothing more than that.
    val cursor = remember { Animatable(trend.days.lastIndex.toFloat()) }
    val scope = rememberCoroutineScope()
    val look by rememberUpdatedState(onLook)
    val count = trend.days.size
    val main = if (trend.balances.last() < 0) c.negative else c.positive
    val line = remember { Path() }
    val area = remember { Path() }
    // With its year when it is another one: "25 December" may well be tomorrow.
    val from = trend.days.first().let { if (it.year == trend.days.last().year) Fmt.dayMonth(it) else Fmt.dayMonthYear(it) }
    val description = Fmt.smooth(
        stringResource(R.string.a11y_chart, from, Fmt.duration(trend.opening, signed = true), Fmt.duration(trend.balances.last(), signed = true)),
    )

    Column(modifier) {
        Spacer(
            Modifier
                .fillMaxWidth()
                .height(196.dp)
                .semantics { contentDescription = description }
                .pointerInput(count) {
                    val pad = CHART_PAD.toPx()
                    var day = -1
                    var ticked = -1
                    fun read(x: Float) {
                        val step = (size.width - 2 * pad) / count
                        val now = ((x - pad) / step - 1f).roundToInt().coerceIn(0, count - 1)
                        if (now == day) return
                        val landing = day < 0
                        // A tick a day, as long as they are far enough apart to be felt one by one.
                        if (landing) {
                            ticked = now
                        } else if (abs(now - ticked) * step >= 3.dp.toPx()) {
                            haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                            ticked = now
                        }
                        day = now
                        look(now)
                        // It shows up under the finger, then glides from day to day; when the finger
                        // lifts it stays, and fades, on the last one.
                        scope.launch { if (landing) cursor.snapTo(now.toFloat()) else cursor.animateTo(now.toFloat(), CursorSpring) }
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        day = -1
                        // A finger that rests on the chart, or moves along it, reads it; one that
                        // goes up or down scrolls the page.
                        val held = withTimeoutOrNull(140) { awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() } to true }
                        val pointer = when {
                            held == null -> down.id.takeIf { id -> currentEvent.changes.any { it.id == id && it.pressed } }
                            else -> held.first?.id
                        } ?: return@awaitEachGesture
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        read(currentEvent.changes.firstOrNull { it.id == pointer }?.position?.x ?: down.position.x)
                        try {
                            drag(pointer) { change ->
                                read(change.position.x)
                                change.consume()
                            }
                        } finally {
                            look(null)
                        }
                    }
                }
                // The shape is worked out again only when it changes: a line that draws itself and a
                // cursor that moves along it take no more than drawing it.
                .drawWithCache {
                    val pad = CHART_PAD.toPx()
                    val w = size.width - 2 * pad
                    val top = 14.dp.toPx()
                    val h = size.height - top - 6.dp.toPx()
                    fun y(height: Float) = top + h * (1f - height)
                    val ys = FloatArray(SAMPLES) { y(morph.height(it)) }
                    val zeroY = y(morph.zero)
                    line.rewind()
                    for (i in 0 until SAMPLES) {
                        val x = pad + w * i / (SAMPLES - 1)
                        if (i == 0) line.moveTo(x, ys[0]) else line.lineTo(x, ys[i])
                    }
                    area.rewind()
                    area.addPath(line)
                    area.lineTo(size.width - pad, zeroY)
                    area.lineTo(pad, zeroY)
                    area.close()
                    val above = Brush.verticalGradient(listOf(c.positive.copy(alpha = 0.34f), c.positive.copy(alpha = 0.02f)), startY = top, endY = zeroY)
                    val below = Brush.verticalGradient(listOf(c.negative.copy(alpha = 0.02f), c.negative.copy(alpha = 0.34f)), startY = zeroY, endY = size.height)
                    val dashes = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 5.dp.toPx()))

                    fun pointAt(share: Float): Offset {
                        val at = share * (SAMPLES - 1)
                        val a = at.toInt().coerceAtMost(SAMPLES - 2)
                        return Offset(pad + w * share, ys[a] + (ys[a + 1] - ys[a]) * (at - a))
                    }
                    onDrawBehind {
                        drawLine(axis, Offset(0f, zeroY), Offset(size.width, zeroY), strokeWidth = 1.dp.toPx(), pathEffect = dashes)
                        clipRect(right = pad + w * reveal.value) {
                            drawPath(area, above, alpha = 1f - 0.45f * touch)
                            if (zeroY < size.height - 8.dp.toPx()) clipRect(top = zeroY) { drawPath(area, below) }
                            drawPath(line, main.copy(alpha = 1f - 0.4f * touch), style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                        // Today's dot, travelling with the line while it draws itself.
                        val head = pointAt(reveal.value.coerceIn(0f, 1f))
                        drawCircle(main.copy(alpha = 0.22f * (1f - touch)), radius = 10.dp.toPx(), center = head)
                        drawCircle(main.copy(alpha = 1f - 0.5f * touch), radius = 5.dp.toPx(), center = head)
                        if (touch > 0f) {
                            // Within the chart, wherever the spring or a shorter period may take it.
                            val at = pointAt(((cursor.value + 1f) / count).coerceIn(0f, 1f))
                            clipRect(right = at.x) { drawPath(line, main, alpha = touch, style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) }
                            drawLine(ink.copy(alpha = 0.35f * touch), Offset(at.x, 0f), Offset(at.x, size.height), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
                            drawCircle(main.copy(alpha = 0.25f * touch), radius = 15.dp.toPx() * touch, center = at)
                            drawCircle(Color.White.copy(alpha = touch), radius = 7.dp.toPx() * touch, center = at)
                            drawCircle(main.copy(alpha = touch), radius = 4.6.dp.toPx() * touch, center = at)
                        }
                    }
                },
        )
        ChartEnds(from, period, stringResource(R.string.relative_today), Modifier.padding(horizontal = CHART_PAD).padding(top = 4.dp))
    }
}

/**
 * The first and the last day of the chart with its [period] between them, in the middle of the
 * screen; with large fonts, when they leave it no room there, on a line of its own.
 */
@Composable
private fun ChartEnds(from: String, period: String, to: String, modifier: Modifier = Modifier) {
    val style = MaterialTheme.typography.labelMedium
    val scheme = MaterialTheme.colorScheme
    Layout(
        content = {
            Text(from, style = style, color = scheme.onSurfaceVariant)
            Text(period, style = style, color = scheme.onSurface, textAlign = TextAlign.Center)
            Text(to, style = style, color = scheme.onSurfaceVariant)
        },
        modifier = modifier.fillMaxWidth(),
    ) { parts, constraints ->
        val width = constraints.maxWidth
        val (first, name, last) = parts.map { it.measure(Constraints(maxWidth = width)) }
        val middle = (width - name.width) / 2
        val room = 12.dp.roundToPx()
        val beside = middle >= maxOf(first.width, last.width) + room
        val under = if (beside) 0 else maxOf(first.height, last.height)
        layout(width, maxOf(first.height, last.height, under + name.height)) {
            first.place(0, 0)
            last.place(width - last.width, 0)
            name.place(middle, under)
        }
    }
}

private val CHART_PAD = 20.dp

/** Stiffer than [Motion.snappy], which leaves the cursor two days behind a finger going at a normal pace. */
private val CursorSpring = spring<Float>(dampingRatio = 0.9f, stiffness = 2500f)

/** The office days left before the hours expire, one dot each: the filled ones are those it takes to use them. */
@Composable
private fun DayDots(needed: Int, left: Int, modifier: Modifier = Modifier) {
    val c = StaccoTheme.colors
    val risk = needed > left
    val total = left.coerceAtMost(31)
    if (total <= 0) return
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (i in 0 until total) {
            val used = i < needed
            Box(
                Modifier
                    .size(width = 18.dp, height = 12.dp)
                    .background(if (used) (if (risk) c.vacation else MaterialTheme.colorScheme.primary) else c.groove, RoundedCornerShape(6.dp)),
            )
        }
    }
}

/** A month of the hour bank: every movement with its date, the total of the month beside its name. */
@Composable
private fun MonthMovements(month: YearMonth, movements: List<Movement>, onDelete: (Movement) -> Unit, modifier: Modifier = Modifier) {
    StaccoCard(modifier, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp)) {
        val sum = remember(movements) { movements.sumOf { it.amount } }
        SectionLabel(Fmt.monthYear(month), Modifier.padding(horizontal = 4.dp)) {
            Text(Fmt.duration(sum, signed = true), style = MaterialTheme.typography.titleMedium, color = deltaColor(sum))
        }
        Spacer(Modifier.height(6.dp))
        movements.forEach { movement ->
            MovementRow(movement, onDelete = if (movement.adjustmentId != null) ({ onDelete(movement) }) else null)
        }
    }
}

@Composable
private fun MovementRow(movement: Movement, onDelete: (() -> Unit)?) {
    val c = StaccoTheme.colors
    val scheme = MaterialTheme.colorScheme
    val date = Fmt.shortDate(movement.date)
    // A day is known by its date; anything else by what it is.
    val (icon, tint, title) = when (movement.kind) {
        MovementKind.DAY -> Triple(null, deltaColor(movement.amount), date)
        MovementKind.MANUAL -> Triple(Icons.Rounded.Tune, scheme.tertiary, movement.note.ifBlank { stringResource(R.string.movement_manual) })
        MovementKind.SET_BALANCE -> Triple(Icons.Rounded.EditCalendar, scheme.primary, stringResource(R.string.movement_set, Fmt.duration(movement.balanceAfter, signed = true)))
        MovementKind.EXPIRY -> Triple(Icons.Rounded.HourglassDisabled, c.vacation, stringResource(R.string.movement_expiry))
        MovementKind.NEGATIVE_RESET -> Triple(Icons.AutoMirrored.Rounded.Undo, c.negative, stringResource(R.string.movement_negative_reset))
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            IconBubble(icon, tint = tint, container = tint.copy(alpha = 0.14f), size = 34.dp)
        } else {
            DeltaBar(movement.amount, tint)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val first = if (movement.kind == MovementKind.DAY) stringResource(R.string.movement_day) else date
            Text(
                stringResource(R.string.movement_meta, first, Fmt.duration(movement.balanceAfter, signed = true)),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
        }
        if (movement.kind != MovementKind.SET_BALANCE || movement.amount != 0) {
            Spacer(Modifier.width(8.dp))
            Text(Fmt.duration(movement.amount, signed = true), style = MaterialTheme.typography.titleMedium, color = deltaColor(movement.amount))
        }
        if (onDelete != null) {
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.action_delete), tint = scheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/** How much a day gave (up, from the middle) or took (down): an hour fills its half. */
@Composable
private fun DeltaBar(minutes: Int, color: Color) {
    val groove = StaccoTheme.colors.groove
    Canvas(Modifier.size(34.dp)) {
        val w = 8.dp.toPx()
        val x = (size.width - w) / 2f
        val radius = CornerRadius(w / 2f)
        drawRoundRect(groove, Offset(x, 0f), Size(w, size.height), radius)
        val middle = size.height / 2f
        val length = (minutes.coerceIn(-60, 60) / 60f) * (middle - w / 2f)
        val top = min(middle, middle - length) - w / 2f
        drawRoundRect(color, Offset(x, top), Size(w, abs(length) + w), radius)
    }
}

@Composable
private fun AdjustmentDialog(onDismiss: () -> Unit, onConfirm: (Int, String) -> Unit) {
    var note by remember { mutableStateOf("") }
    DurationPickerDialog(
        title = stringResource(R.string.bank_add_title),
        subtitle = stringResource(R.string.bank_add_sub),
        initialMinutes = 30,
        icon = Icons.Rounded.Add,
        allowNegative = true,
        maxHours = 48,
        onDismiss = onDismiss,
        onConfirm = { onConfirm(it, note) },
        extraContent = {
            Spacer(Modifier.height(12.dp))
            androidx.compose.material3.OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(60) },
                label = { Text(stringResource(R.string.bank_add_note)) },
                placeholder = { Text(stringResource(R.string.bank_add_note_hint), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth().keepInSightWith(below = 14.dp),
            )
        },
    )
}
