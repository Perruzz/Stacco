package io.github.perruzz.stacco.ui.today

import androidx.compose.foundation.layout.heightIn
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.perruzz.stacco.ui.components.fitOneLine
import io.github.perruzz.stacco.R
import io.github.perruzz.stacco.domain.BreakInfo
import io.github.perruzz.stacco.domain.DayRecord
import io.github.perruzz.stacco.domain.DayType
import io.github.perruzz.stacco.domain.StampSlot
import io.github.perruzz.stacco.ui.components.RollingText
import io.github.perruzz.stacco.ui.components.TextAndValue
import io.github.perruzz.stacco.ui.components.bouncyClickable
import io.github.perruzz.stacco.ui.components.wholeWords
import io.github.perruzz.stacco.ui.components.rememberAmbientTime
import io.github.perruzz.stacco.ui.theme.Motion
import io.github.perruzz.stacco.ui.theme.StaccoTheme
import io.github.perruzz.stacco.ui.theme.container
import io.github.perruzz.stacco.ui.theme.tint
import io.github.perruzz.stacco.ui.util.Fmt

/**
 * Vertical timeline of the four stamps. Each row is tappable to edit the time;
 * the next expected stamp gently pulses.
 */
@Composable
fun StampTimeline(
    record: DayRecord,
    next: StampSlot?,
    breakInfo: BreakInfo?,
    worked: Int?,
    onEdit: (StampSlot) -> Unit,
    modifier: Modifier = Modifier,
    showBreak: Boolean = true,
    /** The day as counted (rounded entry/exit), to show when it differs from the stamps. */
    counted: DayRecord? = null,
) {
    // Without a planned break (e.g. many shifts) the timeline is just entry → exit.
    val slots = if (showBreak || record.breakOut != null || record.breakIn != null) {
        StampSlot.entries
    } else {
        listOf(StampSlot.ENTRY, StampSlot.EXIT)
    }
    EqualRows(modifier) {
        slots.forEachIndexed { index, slot ->
            val value = record[slot]
            val countedAt = counted?.get(slot)?.takeIf { value != null && it != value }
                ?.let { stringResource(R.string.stamp_counted, Fmt.timeDay(it)) }
            val stampNote = when (slot) {
                StampSlot.BREAK_IN -> breakInfo?.let { b ->
                    when {
                        b.ongoing && b.actual != null -> stringResource(R.string.stamps_break_live, Fmt.duration(b.actual))
                        !b.assumed && b.actual != null -> stringResource(R.string.stamps_break_actual, Fmt.duration(b.actual))
                        else -> null
                    }
                }
                StampSlot.EXIT -> if (value != null && worked != null) stringResource(R.string.stamps_worked, Fmt.duration(worked)) else null
                else -> null
            }
            val supporting = listOfNotNull(countedAt, stampNote).joinToString(" · ").ifEmpty { null }
            TimelineRow(
                slot = slot,
                minutes = value,
                isNext = slot == next,
                lineAbove = if (index == 0) null else value != null,
                lineBelow = if (index == slots.lastIndex) null else record[slots[index + 1]] != null,
                supporting = supporting,
                onClick = { onEdit(slot) },
            )
        }
    }
}

/**
 * The rows of the timeline, each as tall as the tallest one: a stamp with a line under its name
 * ("break of 24m", a rounded time) would otherwise move its circle away from the others, while
 * here every circle sits at the same distance from the next.
 */
@Composable
private fun EqualRows(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content, modifier) { measurables, constraints ->
        val width = if (constraints.hasBoundedWidth) {
            constraints.maxWidth
        } else {
            measurables.maxOfOrNull { it.maxIntrinsicWidth(Constraints.Infinity) } ?: 0
        }
        val rowHeight = measurables.maxOfOrNull { it.minIntrinsicHeight(width) } ?: 0
        val rows = measurables.map { it.measure(Constraints.fixed(width, rowHeight)) }
        layout(width, rowHeight * rows.size) {
            rows.forEachIndexed { index, row -> row.place(0, index * rowHeight) }
        }
    }
}

@Composable
private fun TimelineRow(
    slot: StampSlot,
    minutes: Int?,
    isNext: Boolean,
    lineAbove: Boolean?,
    lineBelow: Boolean?,
    supporting: String?,
    onClick: () -> Unit,
) {
    val filled = minutes != null
    val c = StaccoTheme.colors
    val scheme = MaterialTheme.colorScheme
    val work = scheme.primary
    val rest = c.lunch
    val pause = slot == StampSlot.BREAK_OUT || slot == StampSlot.BREAK_IN
    val own = if (pause) rest else work
    val idle = c.groove
    val dotColor by animateColorAsState(if (filled) own else own.copy(alpha = 0f), label = "dot")
    val iconColor by animateColorAsState(
        when {
            filled -> if (pause) c.breakFace.ink else scheme.onPrimary
            isNext -> own
            else -> scheme.onSurfaceVariant
        },
        label = "dot-icon",
    )
    val pop = remember { Animatable(1f) }
    LaunchedEffect(filled) {
        if (filled) {
            pop.snapTo(0.6f)
            pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 500f))
        }
    }
    // The line runs down from a stamp to the next one as it is taken.
    val above by animateFloatAsState(if (lineAbove == true) 1f else 0f, tween(420, delayMillis = 60), label = "line-above")
    val below by animateFloatAsState(if (lineBelow == true) 1f else 0f, tween(300), label = "line-below")
    val halo = rememberAmbientTime(isNext)

    // The halo of the next stamp grows past the row: it is drawn around the row, outside the clip
    // that rounds the row's press feedback, so the whole ring stays round at every step.
    Box(
        Modifier
            .fillMaxWidth()
            .drawBehind {
                if (isNext) {
                    val wave = (halo.value / 1.9f) % 1f
                    val scale = 1f + wave * NODE_HALO_GROWTH
                    val stroke = 2.dp.toPx() * scale
                    drawCircle(
                        color = own.copy(alpha = 0.9f * (1f - wave)),
                        radius = (NODE_SIZE / 2).toPx() * scale - stroke / 2f,
                        center = Offset((ROW_PADDING + NODE_COLUMN / 2).toPx(), size.height / 2f),
                        style = Stroke(width = stroke),
                    )
                }
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // A full touch target even when the text is short (47dp at normal size), as tall as
                // the other rows of the timeline (see EqualRows).
                .heightIn(min = 52.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(20.dp))
                .bouncyClickable(pressed = 0.98f, onClick = onClick)
                .padding(horizontal = ROW_PADDING),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(NODE_COLUMN)
                    .fillMaxHeight()
                    .drawBehind {
                        // Each row draws its half of the connectors, from its node to its edge: the
                        // colour of what happened between two stamps, a groove towards the ones still
                        // to come. The two halves always meet at the edge of the rows.
                        val x = size.width / 2f
                        val dotRadius = (NODE_SIZE / 2).toPx()
                        val stroke = 3.dp.toPx()
                        val middle = size.height / 2f
                        if (lineAbove != null) {
                            val color = if (slot == StampSlot.BREAK_IN) rest else work
                            drawLine(idle, Offset(x, 0f), Offset(x, middle - dotRadius), stroke)
                            if (above > 0f) drawLine(color, Offset(x, 0f), Offset(x, (middle - dotRadius) * above), stroke)
                        }
                        if (lineBelow != null) {
                            val color = if (slot == StampSlot.BREAK_OUT) rest else work
                            val top = middle + dotRadius
                            drawLine(idle, Offset(x, top), Offset(x, size.height), stroke)
                            if (below > 0f) drawLine(color, Offset(x, top), Offset(x, top + (size.height - top) * below), stroke)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(NODE_SIZE)
                        .graphicsLayer { scaleX = pop.value; scaleY = pop.value }
                        .background(dotColor, CircleShape)
                        .border(2.dp, if (filled || isNext) own else idle, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(slot.icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(19.dp))
                }
            }
            Spacer(Modifier.width(14.dp))
            TextAndValue(
                Modifier
                    .weight(1f)
                    // Little room above and below: with a line under a name every row grows to its
                    // height (EqualRows), and the timeline stays close to its compact rhythm.
                    .padding(vertical = 8.dp),
                gap = 6.dp,
                value = {
                    RollingText(
                        text = Fmt.time(minutes),
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (filled) scheme.onSurface else scheme.outline.copy(alpha = 0.7f),
                    )
                },
            ) {
                Column {
                    Text(
                        stringResource(slot.label),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (filled || isNext) scheme.onSurface else scheme.onSurfaceVariant,
                        autoSize = wholeWords(MaterialTheme.typography.titleSmall),
                    )
                    if (supporting != null) {
                        Text(
                            supporting,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            autoSize = wholeWords(MaterialTheme.typography.bodySmall),
                        )
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            Icon(
                Icons.Rounded.Edit,
                contentDescription = null,
                tint = scheme.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(8.dp))
        }
    }
}

/** The circle of a stamp, the column it sits in and the row's side padding. */
private val NODE_SIZE = 38.dp
private val NODE_COLUMN = 44.dp
private val ROW_PADDING = 4.dp

/** How much the halo of the next stamp grows (1.45× the circle). */
private const val NODE_HALO_GROWTH = 0.45f

/** Chips to choose what kind of day it is. `null` means "follow the calendar". */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DayTypeSelector(
    selected: DayType?,
    effective: DayType?,
    onSelect: (DayType?) -> Unit,
    modifier: Modifier = Modifier,
    smartBadge: String? = null,
    vacationBadge: String? = null,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DayTypeChip(
            label = stringResource(R.string.type_auto),
            icon = AutoTypeIcon,
            tint = MaterialTheme.colorScheme.primary,
            container = MaterialTheme.colorScheme.surfaceContainerHighest,
            selected = selected == null,
            badge = if (selected == null) stringResource(effective.label) else null,
            onClick = { onSelect(null) },
        )
        DayType.entries.forEach { type ->
            DayTypeChip(
                label = stringResource(type.label),
                icon = type.icon,
                tint = type.tint(),
                container = type.container(),
                selected = selected == type,
                badge = when (type) {
                    DayType.SMART -> smartBadge
                    DayType.VACATION -> vacationBadge
                    else -> null
                },
                onClick = { onSelect(type) },
            )
        }
    }
}

@Composable
private fun DayTypeChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    container: Color,
    selected: Boolean,
    badge: String?,
    onClick: () -> Unit,
) {
    val background by animateColorAsState(if (selected) container else StaccoTheme.colors.groove, label = "chip-bg")
    val borderColor by animateColorAsState(if (selected) tint else tint.copy(alpha = 0f), label = "chip-border")
    val scale by animateFloatAsState(if (selected) 1.03f else 1f, spring(dampingRatio = 0.5f, stiffness = 500f), label = "chip-scale")
    Row(
        modifier = Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(18.dp))
            .background(background)
            .border(1.5.dp, borderColor, RoundedCornerShape(18.dp))
            .bouncyClickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        if (badge != null) {
            Spacer(Modifier.width(6.dp))
            Text(
                badge,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                maxLines = 1,
                softWrap = false,
                autoSize = fitOneLine(MaterialTheme.typography.labelSmall, min = 6.sp),
                modifier = Modifier
                    .background(tint.copy(alpha = 0.14f), CircleShape)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}

/**
 * A day as a bar on a time scale it shares with the others ([from]–[to], in minutes): when it
 * started, the break as a gap in its colour, when it ended. One under the other they show the
 * rhythm of the month at a glance.
 */
@Composable
fun DayBar(record: DayRecord, from: Int, to: Int, color: Color, modifier: Modifier = Modifier, now: Int? = null) {
    val entry = record.entry ?: return
    val end = record.exit ?: now ?: return
    val groove = StaccoTheme.colors.groove
    val lunch = StaccoTheme.colors.lunch
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) { reveal.animateTo(1f, tween(900, easing = Motion.Arrive)) }
    Canvas(modifier.fillMaxWidth().height(8.dp)) {
        val span = (to - from).coerceAtLeast(1)
        fun x(t: Int) = ((t - from).toFloat() / span).coerceIn(0f, 1f) * size.width
        val radius = CornerRadius(size.height / 2f)
        drawRoundRect(groove, cornerRadius = radius)
        val start = x(entry)
        val stop = start + (x(end) - start) * reveal.value
        if (stop - start < size.height) return@Canvas
        drawRoundRect(color, Offset(start, 0f), Size(stop - start, size.height), radius)
        val out = record.breakOut
        val back = record.breakIn ?: if (record.exit == null) now else null
        if (out != null && back != null && back > out) {
            val a = x(out).coerceAtMost(stop)
            val b = x(back).coerceAtMost(stop)
            if (b > a) drawRect(lunch, Offset(a, 0f), Size(b - a, size.height))
        }
    }
}


/** Chips to plan a shift on a day (or a rest day). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShiftSelector(
    shifts: List<io.github.perruzz.stacco.domain.ShiftTemplate>,
    selected: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
    restLabel: String = stringResource(R.string.type_rest),
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        shifts.forEach { shift ->
            ShiftChip(
                code = shift.code,
                label = shift.name,
                sub = "${Fmt.time(shift.start)}–${Fmt.time(shift.end)}",
                color = io.github.perruzz.stacco.ui.theme.shiftColor(shift.color),
                selected = selected == shift.id,
                onClick = { onSelect(shift.id) },
            )
        }
        ShiftChip(
            code = "–",
            label = restLabel,
            sub = null,
            color = MaterialTheme.colorScheme.outline,
            selected = selected == null,
            onClick = { onSelect(null) },
        )
    }
}

@Composable
fun ShiftChip(code: String, label: String, sub: String?, color: Color, selected: Boolean, onClick: () -> Unit) {
    val background by animateColorAsState(if (selected) color.copy(alpha = 0.22f) else StaccoTheme.colors.groove, label = "shift-bg")
    val borderColor by animateColorAsState(if (selected) color else color.copy(alpha = 0f), label = "shift-border")
    val scale by animateFloatAsState(if (selected) 1.05f else 1f, spring(dampingRatio = 0.5f, stiffness = 500f), label = "shift-scale")
    Row(
        modifier = Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(20.dp))
            .background(background)
            .border(1.5.dp, borderColor, RoundedCornerShape(20.dp))
            .bouncyClickable(onClick = onClick)
            .padding(start = 8.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(28.dp)
                .background(color, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            // As large as its circle allows: the name beside it is the one that grows with the fonts.
            val letter = with(LocalDensity.current) { 17.dp.toSp() }
            val style = MaterialTheme.typography.labelLarge
            Text(code, style = style.copy(fontSize = if (style.fontSize.value > letter.value) letter else style.fontSize, lineHeight = TextUnit.Unspecified), color = Color.White)
        }
        Spacer(Modifier.width(8.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            if (sub != null) {
                Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}
