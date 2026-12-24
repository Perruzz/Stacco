package io.github.perruzz.stacco.widget

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * What fits in a widget [width] × [height] with the fonts at [fontScale]: the big value always,
 * as large as the room allows and on one line; the stamp button with its full 48dp touch area;
 * then, as long as there is room, the line above the value, the hour bank and the heading.
 */
internal data class WidgetFit(
    val padding: Dp,
    val gap: Dp,
    val bigSp: Float,
    val label: Boolean,
    val bank: Boolean,
    val header: Boolean,
    /** The button says its whole action ("Start lunch break"), or just the stamp ("Break start"). */
    val longButton: Boolean = true,
    /** The size of the button's text: smaller rather than cut. */
    val buttonSp: Float = BUTTON_SP,
    /** The sizes of the lines above and below the value: smaller rather than cut, too. */
    val labelSp: Float = LINE_SP,
    val bankSp: Float = LINE_SP,
    /** The hour bank by its whole name ("Hour bank +1h 10m"), or its short one ("Bank +1h 10m"). */
    val longBank: Boolean = true,
)

private const val BUTTON_SP = 14f
private const val LINE_SP = 12f

/** Below this, in dp whatever the size of the fonts, a line is too small to be read. */
private const val SMALLEST_DP = 8.5f

/** What an average letter of a line takes, in em: Italian and Portuguese words, figures and signs. */
private const val LETTER_EM = 0.56f

internal const val WIDGET_BUTTON_HEIGHT = 48

/** The day's ring in the heading, in dp. */
internal const val WIDGET_RING = 22

/**
 * [button]: the whole text of the stamp button, null without one; [shortButton]: its short form.
 * [label]: the line above the value, on up to [labelLines] lines; [bank] and [shortBank]: the one below.
 */
internal fun widgetFit(
    width: Dp,
    height: Dp,
    fontScale: Float,
    big: String,
    button: String?,
    shortButton: String? = button,
    label: String = "",
    labelLines: Int = 1,
    bank: String = "",
    shortBank: String = bank,
): WidgetFit {
    val tiny = height < 120.dp
    val compact = tiny || width < 150.dp || height < 160.dp
    val padding = when {
        tiny -> 8f
        compact -> 12f
        else -> 16f
    }
    val gap = if (tiny) 4f else 8f
    val buttonRoom = if (button != null) WIDGET_BUTTON_HEIGHT + gap else 0f
    // About 0.6 em a character and 1.2 em a line.
    val byWidth = (width.value - 2 * padding) / (maxOf(big.length, 4) * 0.6f * fontScale)
    val byHeight = (height.value - 2 * padding - buttonRoom) / (1.2f * fontScale)
    val largest = when {
        tiny -> 22f
        compact -> 28f
        else -> 34f
    }
    // With large fonts it may go below the smallest size of the others: never cut, "Smart working" too.
    val bigSp = minOf(largest, byWidth, byHeight).coerceAtLeast(12f / fontScale)
    var room = height.value - 2 * padding - buttonRoom - bigSp * fontScale * 1.2f
    fun fits(line: Float): Boolean = (room >= line).also { if (it) room -= line }
    val lineRoom = width.value - 2 * padding
    /** As large as it takes for [text] to stay on [lines] lines; the words do not fill them to the end. */
    fun lineSp(text: String, lines: Int = 1): Float {
        val usable = lineRoom * lines * if (lines > 1) 0.8f else 1f
        return minOf(LINE_SP, usable / (maxOf(text.length, 1) * LETTER_EM * fontScale)).coerceAtLeast(SMALLEST_DP / fontScale)
    }
    val labelSp = lineSp(label, labelLines)
    // Its whole name while it reads well, then the short one.
    val longBank = lineSp(bank) * fontScale >= 10.5f || shortBank.length >= bank.length
    val bankSp = lineSp(if (longBank) bank else shortBank)
    val showsLabel = fits(labelSp * fontScale * 1.4f * labelLines)
    val showsBank = fits(bankSp * fontScale * 1.4f)
    val header = fits(maxOf(WIDGET_RING.toFloat(), 18f * fontScale) + 8f)
    // A button's text takes up to about 0.52 em a character (Italian words are wider than
    // "Start lunch break", measured at 0.44 on a Pixel), inside the button's 16dp padding.
    val textRoom = width.value - 2 * padding - 32f
    fun sizeFor(text: String) = textRoom / (maxOf(text.length, 1) * 0.52f * fontScale)
    // The whole action, a little smaller if need be; otherwise the stamp's short name, as small as it takes.
    val longButton = button == null || sizeFor(button) >= 12f
    // Nor taller than the button, whose own margins leave it 28dp.
    val tallest = minOf(BUTTON_SP, 28f / (1.2f * fontScale))
    val buttonSp = when {
        button == null -> BUTTON_SP
        longButton -> minOf(tallest, sizeFor(button))
        else -> minOf(tallest, sizeFor(shortButton ?: button)).coerceAtLeast(SMALLEST_DP / fontScale)
    }
    return WidgetFit(padding.dp, gap.dp, bigSp, showsLabel, showsBank, header, longButton, buttonSp, labelSp, bankSp, longBank)
}
