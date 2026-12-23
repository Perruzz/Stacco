package io.github.perruzz.stacco.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.takeOrElse
import io.github.perruzz.stacco.ui.theme.StaccoTheme

/** The two ends of something sliding between slots: the leading one runs ahead, the other follows. */
@Composable
internal fun rememberStretch(index: Int): Pair<() -> Float, () -> Float> {
    // Which way it is going, remembered from the last change.
    val memory = remember { intArrayOf(index, index) }
    if (memory[1] != index) {
        memory[0] = memory[1]
        memory[1] = index
    }
    val forward = memory[1] >= memory[0]
    val ahead = spring<Float>(dampingRatio = 0.78f, stiffness = 900f)
    val behind = spring<Float>(dampingRatio = 0.82f, stiffness = 340f)
    val start = animateFloatAsState(index.toFloat(), if (forward) behind else ahead, label = "stretch-start")
    val end = animateFloatAsState(index + 1f, if (forward) ahead else behind, label = "stretch-end")
    return Pair({ start.value }, { end.value })
}

/**
 * A few exclusive choices in a groove, with a thumb that slides under the chosen one and
 * stretches on its way. Labels are never cut: with large fonts they go on two lines.
 */
@Composable
fun <T> Segments(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.labelLarge,
    thumb: Color = MaterialTheme.colorScheme.primaryContainer,
    onThumb: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    label: @Composable (T) -> String,
) {
    val haptics = LocalHapticFeedback.current
    val groove = StaccoTheme.colors.groove
    val index = options.indexOf(selected)
    val (start, end) = rememberStretch(index.coerceAtLeast(0))
    Row(
        modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .selectableGroup()
            .drawBehind {
                drawRoundRect(groove, cornerRadius = CornerRadius(20.dp.toPx()))
                if (index < 0) return@drawBehind
                val cell = size.width / options.size
                val inset = 4.dp.toPx()
                val left = start() * cell + inset
                val right = end() * cell - inset
                drawRoundRect(
                    thumb,
                    topLeft = Offset(left, inset),
                    size = Size((right - left).coerceAtLeast(0f), size.height - 2 * inset),
                    cornerRadius = CornerRadius(16.dp.toPx()),
                )
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEach { option ->
            val chosen = option == selected
            val ink by animateColorAsState(if (chosen) onThumb else MaterialTheme.colorScheme.onSurfaceVariant, label = "segment-ink")
            val interaction = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = 48.dp)
                    .pressScale(interaction, 0.92f)
                    .selectable(selected = chosen, interactionSource = interaction, indication = null, role = Role.RadioButton) {
                        if (!chosen) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onSelect(option)
                    }
                    // Little on the sides: five choices with large fonts on a narrow phone need all the room.
                    .padding(horizontal = 3.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                SegmentLabel(label(option), style, ink)
            }
        }
    }
}

/**
 * For a text that has to stay on its line whatever the size of the fonts: it shrinks down to
 * [min] when it must. None at the normal size, where measuring again would be work for nothing.
 */
@Composable
internal fun fitOneLine(style: TextStyle, min: TextUnit = 9.sp): TextAutoSize? =
    if (LocalDensity.current.fontScale > 1.05f) TextAutoSize.StepBased(minFontSize = min, maxFontSize = style.fontSize.takeOrElse { 14.sp }) else null

/**
 * A segment or button label that is never cut with very large fonts: several words go on two
 * centred lines, a single word ("Quarter") stays whole and shrinks a little only if it must.
 */
@Composable
fun SegmentLabel(text: String, style: TextStyle = LocalTextStyle.current, color: Color = Color.Unspecified) {
    val singleWord = text.trim().none { it.isWhitespace() }
    Text(
        text,
        style = style,
        color = color,
        textAlign = TextAlign.Center,
        maxLines = if (singleWord) 1 else 2,
        softWrap = !singleWord,
        autoSize = if (singleWord) TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = style.fontSize.takeOrElse { 14.sp }) else null,
    )
}
