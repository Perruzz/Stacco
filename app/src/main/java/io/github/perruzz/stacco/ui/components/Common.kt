package io.github.perruzz.stacco.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.perruzz.stacco.ui.theme.CardTitle
import io.github.perruzz.stacco.ui.theme.StaccoTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

// --- Touch --------------------------------------------------------------------------------------

/** Squishy press feedback: everything tappable in Stacco gives a little under the finger. */
fun Modifier.pressScale(interaction: InteractionSource, pressed: Float = 0.94f): Modifier =
    this then PressScaleElement(interaction, pressed)

private data class PressScaleElement(val source: InteractionSource, val pressed: Float) : ModifierNodeElement<PressScaleNode>() {
    override fun create() = PressScaleNode(source, pressed)
    override fun update(node: PressScaleNode) = node.update(source, pressed)
    override fun InspectorInfo.inspectableProperties() {
        name = "pressScale"
    }
}

/** Follows the presses of [source] on its own layer: no recomposition and no layout while it moves. */
private class PressScaleNode(private var source: InteractionSource, private var pressed: Float) : Modifier.Node(), LayoutModifierNode {
    private val scale = Animatable(1f)
    private var job: Job? = null

    override fun onAttach() = observe()

    fun update(source: InteractionSource, pressed: Float) {
        this.pressed = pressed
        if (source == this.source) return
        this.source = source
        if (isAttached) observe()
    }

    private fun observe() {
        job?.cancel()
        job = coroutineScope.launch {
            var fingers = 0
            source.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> fingers++
                    is PressInteraction.Release, is PressInteraction.Cancel -> fingers = (fingers - 1).coerceAtLeast(0)
                    else -> return@collect
                }
                val down = fingers > 0
                launch {
                    if (down) {
                        scale.animateTo(pressed, spring(dampingRatio = 0.7f, stiffness = 1400f))
                    } else {
                        // A quick tap is over before it shows: it goes down all the same, then springs back.
                        val shown = pressed + (1f - pressed) * 0.4f
                        if (scale.value > shown) scale.animateTo(shown, tween(60))
                        scale.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 560f))
                    }
                }
            }
        }
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                scaleX = scale.value
                scaleY = scale.value
            }
        }
    }
}

/**
 * Clickable with squish + haptic tick. [role] and [onClickLabel] tell TalkBack what the element is
 * and what a double tap does.
 */
fun Modifier.bouncyClickable(
    enabled: Boolean = true,
    haptic: Boolean = true,
    pressed: Float = 0.95f,
    role: Role? = null,
    onClickLabel: String? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    this
        .pressScale(interaction, pressed)
        .clickable(
            interactionSource = interaction,
            indication = ripple(),
            enabled = enabled,
            onClickLabel = onClickLabel,
            role = role,
        ) {
            if (haptic) haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
            onClick()
        }
}

// --- Surfaces -----------------------------------------------------------------------------------

/**
 * A pane of frosted glass over the sky: a veil of white with a lit upper edge. The light of the
 * hour comes through it.
 */
@Composable
fun StaccoCard(
    modifier: Modifier = Modifier,
    color: Color = StaccoTheme.colors.card,
    shape: Shape = MaterialTheme.shapes.large,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    border: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val edge = StaccoTheme.colors.cardEdge
    Surface(
        modifier = if (onClick != null) modifier.clip(shape).bouncyClickable(pressed = 0.98f, onClick = onClick) else modifier,
        shape = shape,
        color = color,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = if (border) BorderStroke(1.dp, remember(edge) { Brush.verticalGradient(listOf(edge, edge.copy(alpha = edge.alpha * 0.25f))) }) else null,
    ) {
        Column(Modifier.padding(contentPadding), content = content)
    }
}

/** The widest a screen's content gets: on a tablet or in landscape the cards stay readable. */
val MaxContentWidth = 720.dp

/** Centres a scrolling screen's content within [MaxContentWidth]; it still scrolls from anywhere. */
fun Modifier.readableWidth(): Modifier =
    fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = MaxContentWidth)

/**
 * Items of the same width side by side, as many per line as the widest one allows: three tiles in
 * a row on a phone, two and one (or one per line) with large fonts on a narrow screen. A plain row
 * of weighted items would cut the longest label ("Set balan…", "Pianific…") instead.
 */
@Composable
fun AdaptiveRow(
    modifier: Modifier = Modifier,
    spacing: Dp = 10.dp,
    content: @Composable () -> Unit,
) {
    Layout(content = content, modifier = modifier.fillMaxWidth()) { measurables, constraints ->
        val width = constraints.maxWidth
        val gap = spacing.roundToPx()
        if (measurables.isEmpty()) return@Layout layout(width, 0) {}
        val widest = measurables.maxOf { it.maxIntrinsicWidth(Constraints.Infinity) }
        val columns = ((width + gap) / (widest + gap)).coerceIn(1, measurables.size)
        val cell = ((width - gap * (columns - 1)) / columns).coerceAtLeast(0)
        // Items of a line share its height, like the cells of a table (each measured once).
        val rows = measurables.chunked(columns)
        val lines = rows.map { row -> row.maxOf { it.maxIntrinsicHeight(cell) } }
        val remeasured = rows.mapIndexed { r, row -> row.map { it.measure(Constraints.fixed(cell, lines[r])) } }
        val height = lines.sum() + gap * (lines.size - 1)
        layout(width, height) {
            var y = 0
            remeasured.forEachIndexed { r, row ->
                row.forEachIndexed { i, placeable -> placeable.place(i * (cell + gap), y) }
                y += lines[r] + gap
            }
        }
    }
}

/**
 * A text and what goes with it at the end of the line (a time, a number): side by side as long as
 * the longest word of the text stays whole, one under the other with large fonts on a narrow
 * screen, where the text was squeezed into a column of letters.
 *
 * @param oneLine the text does not wrap ("08:30 → 17:00"): it takes all of it to stay beside.
 */
@Composable
fun TextAndValue(modifier: Modifier = Modifier, gap: Dp = 8.dp, oneLine: Boolean = false, value: @Composable () -> Unit, text: @Composable () -> Unit) {
    Layout(
        content = {
            Box { text() }
            Box { value() }
        },
        modifier = modifier.fillMaxWidth(),
        measurePolicy = remember(gap, oneLine) { BesideOrUnder(gap, oneLine) },
    )
}

private class BesideOrUnder(private val gap: Dp, private val oneLine: Boolean) : MeasurePolicy {

    /** The width the text cannot do without, to have the value beside it. */
    private fun needed(text: IntrinsicMeasurable): Int =
        if (oneLine) text.maxIntrinsicWidth(Constraints.Infinity) else text.minIntrinsicWidth(Constraints.Infinity)

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val (textPart, valuePart) = measurables
        val width = constraints.maxWidth
        val end = valuePart.measure(Constraints(maxWidth = width))
        val room = width - end.width - gap.roundToPx()
        if (room >= needed(textPart)) {
            val start = textPart.measure(Constraints(maxWidth = room))
            val height = maxOf(start.height, end.height)
            return layout(width, height) {
                start.place(0, (height - start.height) / 2)
                end.place(width - end.width, (height - end.height) / 2)
            }
        }
        val start = textPart.measure(Constraints(maxWidth = width))
        return layout(width, start.height + end.height) {
            start.place(0, 0)
            end.place(width - end.width, start.height)
        }
    }

    // Asked only how tall it would be (the rows of the timeline are as tall as the tallest), it answers
    // as it is laid out: left to the default, the value took the whole width and always went under.
    private fun Density.heightAt(measurables: List<IntrinsicMeasurable>, width: Int): Int {
        val (textPart, valuePart) = measurables
        val end = valuePart.maxIntrinsicWidth(Constraints.Infinity).coerceAtMost(width)
        val room = width - end - gap.roundToPx()
        return if (room >= needed(textPart)) {
            maxOf(textPart.minIntrinsicHeight(room), valuePart.minIntrinsicHeight(end))
        } else {
            textPart.minIntrinsicHeight(width) + valuePart.minIntrinsicHeight(width)
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int = heightAt(measurables, width)

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int = heightAt(measurables, width)
}

/** The title of a card, with something small beside it (a switch between ranges, a button). */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, trailing: (@Composable RowScope.() -> Unit)? = null) {
    val label = @Composable {
        Text(
            text = text,
            style = CardTitle,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
    }
    if (trailing == null) {
        Box(modifier.fillMaxWidth()) { label() }
        return
    }
    // The label keeps at least its longest word whole (no "Reperibilit/à" with large fonts on a
    // narrow phone); what follows gets the rest and wraps in it, a button keeps its size.
    Layout(
        content = {
            label()
            Row(verticalAlignment = Alignment.CenterVertically, content = trailing)
        },
        modifier = modifier.fillMaxWidth(),
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val gap = 12.dp.roundToPx()
        val (labelPart, trailingPart) = measurables
        val longestWord = labelPart.minIntrinsicWidth(constraints.maxHeight)
        // Not even what follows has room for its own words ("Sei / reperibil / e oggi"): it goes below.
        if (width - longestWord - gap < trailingPart.minIntrinsicWidth(constraints.maxHeight)) {
            val before = labelPart.measure(Constraints(maxWidth = width))
            val below = trailingPart.measure(Constraints(maxWidth = width))
            val space = 4.dp.roundToPx()
            return@Layout layout(width, before.height + space + below.height) {
                before.place(0, 0)
                below.place(0, before.height + space)
            }
        }
        val after = trailingPart.measure(Constraints(maxWidth = (width - longestWord - gap).coerceAtLeast(0)))
        val before = labelPart.measure(Constraints(maxWidth = (width - after.width - gap).coerceAtLeast(0)))
        val height = maxOf(before.height, after.height)
        layout(width, height) {
            before.place(0, (height - before.height) / 2)
            after.place(width - after.width, (height - after.height) / 2)
        }
    }
}

// --- Small pieces -------------------------------------------------------------------------------

/** An icon on a soft, rounded tile of its own colour. */
@Composable
fun IconBubble(
    icon: ImageVector,
    tint: Color,
    container: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
) {
    Box(
        modifier
            .size(size)
            .background(container, RoundedCornerShape(size * 0.36f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.54f))
    }
}

@Composable
fun Pill(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    icon: ImageVector? = null,
    style: TextStyle = MaterialTheme.typography.labelLarge,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(color)
            .then(if (onClick != null) Modifier.bouncyClickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = style, color = contentColor, maxLines = 1, softWrap = false, autoSize = fitOneLine(style))
    }
}

/** Label on the left, value on the right; optional supporting line. */
@Composable
fun InfoRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    emphasized: Boolean = false,
) {
    Row(modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconBubble(icon, tint = iconTint, container = iconTint.copy(alpha = 0.14f), size = 38.dp)
        Spacer(Modifier.width(14.dp))
        TextAndValue(
            Modifier.weight(1f),
            value = {
                RollingText(
                    text = value,
                    style = if (emphasized) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
                    color = valueColor,
                )
            },
        ) {
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, autoSize = wholeWords(MaterialTheme.typography.titleSmall))
                if (supporting != null) {
                    Text(supporting, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun BigPillButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.primary,
    content: Color = MaterialTheme.colorScheme.onPrimary,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    Surface(
        modifier = modifier.pressScale(interaction, 0.95f),
        shape = RoundedCornerShape(28.dp),
        color = if (enabled) container else MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = if (enabled) content else MaterialTheme.colorScheme.onSurfaceVariant,
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            onClick()
        },
        enabled = enabled,
        interactionSource = interaction,
    ) {
        Row(
            Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f, fill = false))
        }
    }
}
