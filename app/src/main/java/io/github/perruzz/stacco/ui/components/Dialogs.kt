package io.github.perruzz.stacco.ui.components

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.Layout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.perruzz.stacco.R
import io.github.perruzz.stacco.ui.util.Fmt
import java.time.LocalDate
import java.time.LocalTime
import java.time.Month
import kotlin.math.abs

/** Whether the dialog around is on its way in or out: see [DialogFor]. */
private val LocalDialogState = compositionLocalOf<MutableTransitionState<Boolean>?> { null }

/**
 * Shows [content] for as long as there is a [value], and lets it leave with its own animation once
 * there is none: a dialog simply dropped from the composition vanishes from one frame to the next.
 */
@Composable
fun <T : Any> DialogFor(value: T?, content: @Composable (T) -> Unit) {
    val memory = remember { arrayOfNulls<Any>(1) }
    if (value != null) memory[0] = value
    @Suppress("UNCHECKED_CAST")
    val shown = memory[0] as T? ?: return
    key(shown) {
        val state = remember { MutableTransitionState(false) }
        state.targetState = value != null
        if (state.currentState || state.targetState || !state.isIdle) {
            CompositionLocalProvider(LocalDialogState provides state) { content(shown) }
        }
    }
}

@Composable
fun DialogFor(visible: Boolean, content: @Composable () -> Unit) = DialogFor(if (visible) Unit else null) { content() }

/**
 * A card over a veil that darkens the page. It comes up with a spring and goes back down when it
 * is closed (inside a [DialogFor]); on its way out it takes no more taps.
 */
@Composable
fun StaccoDialog(
    onDismiss: () -> Unit,
    /** Under the content and out of its scrolling: always in sight, in landscape and above the keyboard too. */
    buttons: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        // The veil is drawn here, in step with the card, instead of by the window behind it.
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { window?.setDimAmount(0f) }
        val state = LocalDialogState.current ?: remember { MutableTransitionState(false) }.apply { targetState = true }
        val transition = rememberTransition(state, label = "dialog")
        val veil = transition.animateFloat({ if (targetState) tween(260) else tween(180) }, label = "veil") { if (it) 1f else 0f }
        val leaving = !state.targetState
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind { drawRect(Color(0xFF04140E).copy(alpha = 0.46f * veil.value)) }
                .pointerInput(Unit) { detectTapGestures { onDismiss() } }
                .then(if (leaving) Modifier.pointerInput(Unit) { swallowEverything() } else Modifier)
                .safeDrawingPadding(),
            contentAlignment = Alignment.Center,
        ) {
            transition.AnimatedVisibility(
                visible = { it },
                enter = fadeIn(tween(180)) +
                    scaleIn(initialScale = 0.88f, animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f)) +
                    slideInVertically(spring(dampingRatio = 0.8f, stiffness = 420f)) { it / 14 },
                exit = fadeOut(tween(150)) + scaleOut(tween(180), targetScale = 0.93f) + slideOutVertically(tween(180)) { it / 20 },
            ) {
                // A phone in landscape has little height: all of it goes to what the dialog asks.
                val short = shortWindow()
                Surface(
                    shape = RoundedCornerShape(34.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = if (short) 6.dp else 20.dp)
                        .widthIn(max = 440.dp)
                        .fillMaxWidth()
                        // A tap on the card stays on the card.
                        .pointerInput(Unit) { detectTapGestures { } },
                ) {
                    Column {
                        val scroll = rememberScrollState()
                        Column(
                            Modifier
                                .weight(1f, fill = false)
                                .fadingEdges(scroll, MaterialTheme.colorScheme.surfaceContainerHigh)
                                .verticalScroll(scroll)
                                .padding(start = 24.dp, top = if (short) 16.dp else 24.dp, end = 24.dp, bottom = if (buttons == null) 24.dp else 6.dp),
                            content = content,
                        )
                        if (buttons != null) Box(Modifier.padding(start = 24.dp, top = if (short) 8.dp else 14.dp, end = 24.dp, bottom = if (short) 14.dp else 22.dp)) { buttons() }
                    }
                }
            }
        }
    }
}

/** A phone in landscape: little height, all of it for what has to be read. */
@Composable
internal fun shortWindow(): Boolean = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() } < 480.dp

/** For a field low in a page: with the keyboard up it stays in sight with some room [below], not against the edge. */
@Composable
internal fun Modifier.keepInSightWith(below: Dp): Modifier {
    val view = remember { BringIntoViewRequester() }
    var focused by remember { mutableStateOf(false) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val keyboard = WindowInsets.ime.getBottom(density)
    LaunchedEffect(focused, keyboard, size) {
        if (focused && keyboard > 0) view.bringIntoView(Rect(0f, 0f, size.width.toFloat(), size.height + with(density) { below.toPx() }))
    }
    return this
        .bringIntoViewRequester(view)
        .onSizeChanged { size = it }
        .onFocusChanged { focused = it.isFocused }
}

/** What scrolls out of a dialog fades into [color] at its edges, instead of being cut there. */
private fun Modifier.fadingEdges(scroll: ScrollState, color: Color): Modifier = drawWithContent {
    drawContent()
    val edge = 22.dp.toPx()
    val clear = color.copy(alpha = 0f)
    val above = (scroll.value / edge).coerceIn(0f, 1f)
    if (above > 0f) drawRect(Brush.verticalGradient(listOf(color, clear), endY = edge), size = Size(size.width, edge), alpha = above)
    val below = ((scroll.maxValue - scroll.value) / edge).coerceIn(0f, 1f)
    if (below > 0f) {
        val from = size.height - edge
        drawRect(Brush.verticalGradient(listOf(clear, color), startY = from, endY = size.height), Offset(0f, from), Size(size.width, edge), alpha = below)
    }
}

private suspend fun PointerInputScope.swallowEverything() {
    awaitPointerEventScope {
        while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
    }
}

@Composable
internal fun DialogHeader(title: String, icon: ImageVector?, tint: Color, subtitle: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            IconBubble(icon, tint = tint, container = tint.copy(alpha = 0.16f), size = 44.dp)
            Spacer(Modifier.width(14.dp))
        }
        Column {
            Text(title, style = MaterialTheme.typography.headlineSmall)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
internal fun DialogButtons(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    confirmLabel: String = stringResource(R.string.action_confirm),
    destructive: Boolean = false,
    onExtra: (() -> Unit)? = null,
    extraLabel: String? = null,
    extraDestructive: Boolean = true,
    extraEnabled: Boolean = true,
    confirmEnabled: Boolean = true,
) {
    val extra = if (onExtra != null && extraLabel != null) onExtra to extraLabel else null
    Layout(
        content = {
            extra?.let { (action, label) ->
                TextButton(onClick = action, enabled = extraEnabled) {
                    Text(label, color = if (extraDestructive && extraEnabled) MaterialTheme.colorScheme.error else Color.Unspecified)
                }
            }
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
            Button(
                onClick = onConfirm,
                enabled = confirmEnabled,
                colors = if (destructive) {
                    ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError)
                } else {
                    ButtonDefaults.buttonColors()
                },
            ) { Text(confirmLabel) }
        },
        modifier = Modifier.fillMaxWidth(),
    ) { measurables, constraints ->
        // One row when everything fits (the extra action on the left); otherwise the extra action
        // above Cancel and Confirm; with very large fonts one button per line. Never a squeezed
        // "C-o-n-f-e-r-m-a".
        val width = constraints.maxWidth
        val gap = 8.dp.roundToPx()
        val lineGap = 4.dp.roundToPx()
        val buttons = measurables.map { it.measure(Constraints(maxWidth = width)) }
        val extraButton = if (extra != null) buttons.first() else null
        val (cancel, confirm) = buttons.takeLast(2)
        val pair = cancel.width + gap + confirm.width
        val lines: List<List<Placeable>> = when {
            (extraButton?.let { it.width + gap } ?: 0) + pair <= width -> listOf(buttons)
            pair <= width -> listOfNotNull(extraButton?.let { listOf(it) }, listOf(cancel, confirm))
            else -> buttons.map { listOf(it) }
        }
        val heights = lines.map { line -> line.maxOf { it.height } }
        val height = heights.sum() + lineGap * (lines.size - 1)
        layout(width, height) {
            var y = 0
            lines.forEachIndexed { index, line ->
                val lineHeight = heights[index]
                // The extra action starts the line it is on; everything else ends at the right.
                var x = width - (line.filter { it !== extraButton }.sumOf { it.width } + gap * (line.count { it !== extraButton } - 1))
                for (button in line) {
                    if (button === extraButton) {
                        button.place(0, y + (lineHeight - button.height) / 2)
                    } else {
                        button.place(x, y + (lineHeight - button.height) / 2)
                        x += button.width + gap
                    }
                }
                y += lineHeight + lineGap
            }
        }
    }
}

/** Wheel time picker in a dialog, with quick "now" and ±5 minutes shortcuts. */
@Composable
fun TimePickerDialog(
    title: String,
    initialMinutes: Int?,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
    icon: ImageVector? = null,
    tint: Color = MaterialTheme.colorScheme.primary,
    subtitle: String? = null,
    onClear: (() -> Unit)? = null,
) {
    val now = LocalTime.now()
    val start = initialMinutes?.let { Math.floorMod(it, 1440) } ?: (now.hour * 60 + now.minute)
    var hour by remember { mutableIntStateOf(start / 60) }
    var minute by remember { mutableIntStateOf(start % 60) }

    fun shift(delta: Int) {
        val total = Math.floorMod(hour * 60 + minute + delta, 1440)
        hour = total / 60
        minute = total % 60
    }

    StaccoDialog(
        onDismiss,
        buttons = {
            DialogButtons(
                onDismiss = onDismiss,
                onConfirm = { onConfirm(hour * 60 + minute) },
                onExtra = onClear,
                extraLabel = if (onClear != null) stringResource(R.string.action_remove) else null,
            )
        },
    ) {
        DialogHeader(title, icon, tint, subtitle)
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            WheelPicker(count = 24, value = hour, onValueChange = { hour = it })
            Text(":", style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(horizontal = 6.dp))
            WheelPicker(count = 60, value = minute, onValueChange = { minute = it })
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            Pill("${MINUS_SIGN}5m", onClick = { shift(-5) })
            Pill(
                stringResource(R.string.action_now),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                onClick = {
                    val n = LocalTime.now()
                    hour = n.hour
                    minute = n.minute
                },
            )
            Pill("+5m", onClick = { shift(5) })
        }
    }
}

private const val MINUS_SIGN = "−"

/** Day + month picker for a yearly date (e.g. a patron saint's day), as month * 100 + day. */
@Composable
fun DayOfYearPickerDialog(
    title: String,
    initial: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
    icon: ImageVector? = null,
    tint: Color = MaterialTheme.colorScheme.primary,
    subtitle: String? = null,
    onClear: (() -> Unit)? = null,
) {
    var month by remember { mutableIntStateOf(if (initial > 0) (initial / 100).coerceIn(1, 12) else 1) }
    var day by remember { mutableIntStateOf(if (initial > 0) (initial % 100).coerceIn(1, 31) else 1) }
    val maxDay = Month.of(month).maxLength()
    val shown = day.coerceAtMost(maxDay)
    val locale = LocalConfiguration.current.locales[0]

    StaccoDialog(
        onDismiss,
        buttons = {
            DialogButtons(
                onDismiss = onDismiss,
                onConfirm = { onConfirm(month * 100 + shown) },
                onExtra = onClear,
                extraLabel = if (onClear != null) stringResource(R.string.action_remove) else null,
            )
        },
    ) {
        DialogHeader(title, icon, tint, subtitle)
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            // Re-created when the month has a different length, so the drum always fits it.
            key(maxDay) {
                WheelPicker(count = maxDay, value = shown - 1, onValueChange = { day = it + 1 }, width = 76.dp, label = { (it + 1).toString() })
            }
            Spacer(Modifier.width(8.dp))
            WheelPicker(
                count = 12,
                value = month - 1,
                onValueChange = {
                    month = it + 1
                    day = day.coerceAtMost(Month.of(month).maxLength())
                },
                width = 180.dp,
                textStyle = MaterialTheme.typography.headlineSmall,
                label = { index ->
                    Month.of(index + 1).getDisplayName(java.time.format.TextStyle.FULL_STANDALONE, locale)
                        .replaceFirstChar { it.titlecase(locale) }
                },
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            Fmt.smooth(stringResource(R.string.patron_every_year, Fmt.dayMonth(LocalDate.of(2024, month, shown), locale)), locale),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Hours + minutes picker, optionally signed (for the hour bank). */
@Composable
fun DurationPickerDialog(
    title: String,
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
    icon: ImageVector? = null,
    tint: Color = MaterialTheme.colorScheme.primary,
    subtitle: String? = null,
    maxHours: Int = 23,
    allowNegative: Boolean = false,
    extraContent: (@Composable ColumnScope.(Int) -> Unit)? = null,
) {
    var negative by remember { mutableStateOf(initialMinutes < 0) }
    val start = abs(initialMinutes)
    var hours by remember { mutableIntStateOf((start / 60).coerceAtMost(maxHours)) }
    var minutes by remember { mutableIntStateOf(start % 60) }
    val value = (hours * 60 + minutes) * if (negative) -1 else 1

    StaccoDialog(onDismiss, buttons = { DialogButtons(onDismiss = onDismiss, onConfirm = { onConfirm(value) }) }) {
        DialogHeader(title, icon, tint, subtitle)
        Spacer(Modifier.height(16.dp))
        if (allowNegative) {
            Segments(options = listOf(false, true), selected = negative, onSelect = { negative = it }) {
                stringResource(if (it) R.string.bank_negative else R.string.bank_positive)
            }
            Spacer(Modifier.height(12.dp))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            WheelPicker(
                count = maxHours + 1,
                value = hours,
                onValueChange = { hours = it },
                loop = false,
                label = { "${it}h" },
                width = 100.dp,
            )
            Spacer(Modifier.width(10.dp))
            WheelPicker(
                count = 60,
                value = minutes,
                onValueChange = { minutes = it },
                label = { String.format(java.util.Locale.ROOT, "%02dm", it) },
                width = 100.dp,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = Fmt.duration(value, signed = allowNegative),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        extraContent?.invoke(this, value)
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    icon: ImageVector? = null,
    destructive: Boolean = false,
) {
    StaccoDialog(onDismiss, buttons = { DialogButtons(onDismiss = onDismiss, onConfirm = onConfirm, confirmLabel = confirmLabel, destructive = destructive) }) {
        DialogHeader(
            title = title,
            icon = icon,
            tint = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(12.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun TextInputDialog(
    title: String,
    initial: String,
    label: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    icon: ImageVector? = null,
    singleLine: Boolean = true,
) {
    var text by remember { mutableStateOf(initial) }
    StaccoDialog(onDismiss, buttons = { DialogButtons(onDismiss = onDismiss, onConfirm = { onConfirm(text.trim()) }, confirmLabel = stringResource(R.string.action_save)) }) {
        DialogHeader(title, icon, MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = text,
            onValueChange = { text = it.take(if (singleLine) 40 else 280) },
            label = { Text(label) },
            singleLine = singleLine,
            minLines = if (singleLine) 1 else 3,
            shape = RoundedCornerShape(18.dp),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** A tonal action button used inside cards. */
@Composable
fun SoftButton(text: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 13.dp),
    ) {
        androidx.compose.material3.Icon(icon, contentDescription = null, modifier = Modifier.padding(end = 6.dp).size(20.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
    }
}
