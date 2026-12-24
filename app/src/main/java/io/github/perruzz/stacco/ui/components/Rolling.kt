package io.github.perruzz.stacco.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import io.github.perruzz.stacco.ui.theme.Motion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** One character after the other starts rolling, from the right, like the wheels of a counter. */
private const val WHEEL_DELAY_MS = 22L

private class Glyph(val char: Char, val small: Boolean, val place: Int) {
    override fun equals(other: Any?) = other is Glyph && other.char == char && other.small == small && other.place == place
    override fun hashCode() = (char.hashCode() * 2 + if (small) 1 else 0) * 31 + place
}

/** What [Fmt.duration] and the countdowns write: "−1h 26m", "1h 29m 53s", "45m". */
private val Duration = Regex("[+\u2212]?(\\d+h)?( ?\\d+m)?( ?\\d+s)?")

/** The units of a duration from the right, each with a hundred places of its own. */
private const val UNITS = "smh"

/**
 * The place each character of [text] holds, decreasing from left to right: two texts roll into each
 * other place by place. In a duration hours stand with hours and minutes with minutes, whatever
 * comes after them: "1h 29m 53s" becomes "−1h 26m" by losing its seconds, not by turning them into
 * minutes. Anything else is counted from the right, like the wheels of a counter.
 */
internal fun placesOf(text: String): IntArray {
    val places = IntArray(text.length) { text.length - 1 - it }
    if (text.isEmpty() || !Duration.matches(text)) return places
    var unit = 0
    var next = 0
    for (i in text.indices.reversed()) {
        val c = text[i]
        places[i] = when {
            c in UNITS -> {
                unit = UNITS.indexOf(c) * 100
                next = 1
                unit
            }
            c.isDigit() -> unit + next++
            c == ' ' -> unit + 99
            else -> 1_000
        }
    }
    return places
}

/** One wheel of the counter: the character it is leaving, the one it is reaching and how far it is. */
private class Wheel(val place: Int, glyph: Glyph?) {
    /** Where it is going, even while it waits for its turn to start. */
    var goal = glyph
    var from by mutableStateOf<Glyph?>(null)
    var to by mutableStateOf(glyph)
    var upwards by mutableStateOf(true)
    val progress = Animatable(1f)
    var job: Job? = null
}

/** The seconds, small, tick; the big figures roll with some weight. */
private fun turnOf(glyph: Glyph?): AnimationSpec<Float> =
    if (glyph?.small == true) tween(170, easing = Motion.Arrive) else spring(dampingRatio = 0.78f, stiffness = 420f)

/** The wheels, the rightmost first: "9:59" becomes "10:00" with a new wheel on the left. */
private class Counter(glyphs: List<Glyph>) {
    val wheels = mutableStateListOf<Wheel>().apply { glyphs.asReversed().forEach { add(Wheel(it.place, it)) } }

    fun show(glyphs: List<Glyph>, countingDown: Boolean, scope: CoroutineScope) {
        val target = glyphs.associateBy { it.place }
        for (place in target.keys.sorted()) {
            val at = wheels.indexOfFirst { it.place >= place }
            if (at < 0) wheels.add(Wheel(place, null)) else if (wheels[at].place != place) wheels.add(at, Wheel(place, null))
        }
        var turn = 0
        for (wheel in wheels.toList()) {
            val next = target[wheel.place]
            // Already on its way there: left alone. Started over at every change of its neighbours, a
            // wheel stood still half way, on two figures at once, for as long as the dial was turned.
            if (next == wheel.goal) continue
            wheel.goal = next
            wheel.job?.cancel()
            val wait = WHEEL_DELAY_MS * turn++
            wheel.job = scope.launch {
                if (wait > 0) waitTurn(wait)
                if (next != wheel.to) {
                    val old = wheel.to
                    wheel.upwards = (next != null && old != null && next.char > old.char) != countingDown || old == null
                    wheel.from = old
                    wheel.to = next
                    wheel.progress.snapTo(0f)
                }
                wheel.progress.animateTo(1f, turnOf(next))
                // A wheel the text no longer needs goes once it has rolled out.
                if (next == null) wheels.remove(wheel)
            }
        }
    }
}

/**
 * Text whose characters roll like an odometer when they change.
 *
 * With [unitStyle] letters and signs are set smaller beside the digits ("1h 29m"), and so is
 * everything from the character [smallFrom] on (the seconds of a countdown). It never needs more
 * width than it is given: it shrinks instead of being cut.
 *
 * It is a single drawing: a rolling digit redraws this text only, with no recomposition and, as
 * the figures all have the same width, no new layout.
 */
@Composable
fun RollingText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleLarge,
    color: Color = MaterialTheme.colorScheme.onSurface,
    countingDown: Boolean = false,
    unitStyle: TextStyle? = null,
    unitColor: Color = color,
    smallFrom: Int = Int.MAX_VALUE,
    /** Rolls in from zero the first time it is shown. */
    rollIn: Boolean = false,
) {
    val measurer = rememberTextMeasurer(cacheSize = 40)
    val scope = rememberCoroutineScope()
    val glyphs = remember(text, unitStyle != null, smallFrom) {
        val places = placesOf(text)
        text.mapIndexed { i, c -> Glyph(c, small = i >= smallFrom || (unitStyle != null && !c.isDigit() && c != ':'), places[i]) }
    }
    val counter = remember { Counter(if (rollIn) glyphs.map { Glyph(if (it.char.isDigit()) '0' else it.char, it.small, it.place) } else glyphs) }
    LaunchedEffect(glyphs) { counter.show(glyphs, countingDown, scope) }

    val face = Face(measurer, style, unitStyle ?: style)
    Spacer(
        modifier
            // TalkBack reads the value whole ("08:02"), not one rolling digit after the other.
            .clearAndSetSemantics { this.text = AnnotatedString(text) }
            .layout { measurable, constraints ->
                var width = 0f
                for (wheel in counter.wheels) width += face.widthOf(wheel)
                val shrink = if (constraints.hasBoundedWidth && width > constraints.maxWidth) constraints.maxWidth / width else 1f
                val w = (width * shrink).roundToInt().coerceAtLeast(constraints.minWidth)
                val h = (face.height * shrink).roundToInt().coerceAtLeast(constraints.minHeight)
                val baseline = (face.baseline * shrink).roundToInt()
                val placeable = measurable.measure(Constraints.fixed(w, h))
                layout(w, h, mapOf(FirstBaseline to baseline, LastBaseline to baseline)) { placeable.place(0, 0) }
            }
            .drawBehind {
                var total = 0f
                for (wheel in counter.wheels) total += face.widthOf(wheel)
                val shrink = if (total > size.width + 0.5f) size.width / total else 1f
                scale(shrink, pivot = Offset.Zero) {
                    var x = 0f
                    for (index in counter.wheels.indices.reversed()) {
                        val wheel = counter.wheels[index]
                        val p = wheel.progress.value
                        val turn = if (wheel.upwards) 0.42f else -0.42f
                        val slot = face.widthOf(wheel)
                        if (p < 1f) {
                            wheel.from?.let { glyph ->
                                val old = face[glyph]
                                val ink = if (glyph.small) unitColor else color
                                val alpha = (1f - p * 1.6f).coerceIn(0f, 1f)
                                if (alpha > 0f) {
                                    drawText(old, ink, Offset(x + (slot - old.size.width) / 2f, face.topOf(old) - old.size.height * turn * p), alpha)
                                }
                            }
                        }
                        wheel.to?.let { glyph ->
                            val new = face[glyph]
                            val ink = if (glyph.small) unitColor else color
                            val alpha = if (p >= 1f) 1f else (p * 1.25f).coerceIn(0f, 1f)
                            if (glyph.char != ' ' && alpha > 0f) {
                                drawText(new, ink, Offset(x + (slot - new.size.width) / 2f, face.topOf(new) + new.size.height * turn * (1f - p)), alpha)
                            }
                        }
                        x += slot
                    }
                }
            },
    )
}

/** The measured characters of a counter, digits and units on the same baseline. */
private class Face(private val measurer: TextMeasurer, private val style: TextStyle, private val unit: TextStyle) {
    private val digit = measure(Glyph('0', false, 0))
    private val letter = if (unit != style) measure(Glyph('0', true, 0)) else digit
    val baseline = maxOf(digit.firstBaseline, letter.firstBaseline)
    val height = baseline + maxOf(digit.size.height - digit.firstBaseline, letter.size.height - letter.firstBaseline)

    private fun measure(glyph: Glyph): TextLayoutResult =
        measurer.measure(glyph.char.toString(), if (glyph.small) unit else style, softWrap = false, maxLines = 1)

    operator fun get(glyph: Glyph): TextLayoutResult = measure(glyph)

    fun topOf(layout: TextLayoutResult): Float = baseline - layout.firstBaseline

    private fun width(glyph: Glyph?): Float = when {
        glyph == null -> 0f
        // Between a unit and the next number: a little air, set by the smaller of the two.
        glyph.char == ' ' && glyph.small -> this[glyph].size.width * 1.15f
        else -> this[glyph].size.width.toFloat()
    }

    /** Reads the wheel's progress only when it matters: digits all have the same width. */
    fun widthOf(wheel: Wheel): Float {
        val to = width(wheel.to)
        val from = wheel.from ?: return if (wheel.to == null) 0f else if (wheel.progress.value >= 1f) to else to * wheel.progress.value.coerceIn(0f, 1f)
        val start = width(from)
        if (start == to) return to
        return start + (to - start) * wheel.progress.value.coerceIn(0f, 1f)
    }
}
