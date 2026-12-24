package io.github.perruzz.stacco.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.perruzz.stacco.R
import io.github.perruzz.stacco.ui.theme.DialFace
import io.github.perruzz.stacco.ui.theme.StaccoTheme
import io.github.perruzz.stacco.ui.util.Fmt
import io.github.perruzz.stacco.ui.util.MINUS
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin

/** Degrees of bezel rotation for one minute. */
private const val DEG_PER_MINUTE = 12f
private const val MIN_OFFSET = -180
private const val MAX_OFFSET = 60
private const val RETURN_AFTER_MS = 10_000

/** The bezel: its width and the distance from the button inside it. */
private val BEZEL_WIDTH = 33.dp
private val BEZEL_GAP = 5.dp

/**
 * The number engraved on the bezel's five-minute mark [index] (0–5, clockwise from "now") while it
 * is turned by [offset] minutes. A turn is thirty minutes, so every mark stands for a value every
 * half hour: the one shown is the nearest, and it changes while the mark is on the far side, at
 * six o'clock.
 */
internal fun bezelNumber(index: Int, offset: Int): Int {
    val base = -5 * index
    return base + 30 * ((offset - base) / 30f).roundToInt()
}

/**
 * The stamp button with a rotating bezel around it, like a diver's watch.
 *
 * The center is a clock showing the time that will be recorded: now, shifted by the bezel.
 * Each detent is one minute (with a haptic click). Left alone for 10 seconds the bezel springs
 * back and the center shows the current time again. Tapping the center records the stamp.
 *
 * On Today it sits inside the day's ring ([inset] is the room the ring takes), and [onTurn] tells
 * how many minutes it is turned by, so the screen can show what stamping then would mean.
 */
@Composable
fun StampDial(
    actionLabel: String,
    icon: ImageVector,
    nowSeconds: Int,
    /** Records the stamp; false if it was not taken (the second tap of a double one). */
    onStamp: (minutes: Int) -> Boolean,
    modifier: Modifier = Modifier,
    nowLabel: String = "",
    face: DialFace = StaccoTheme.colors.workFace,
    pastColor: Color = Color(0xFFE9B35A),
    size: Dp = 268.dp,
    inset: Dp = 0.dp,
    /** Gently asks to be pressed: before the first stamp and once it is time to go. */
    inviting: Boolean = false,
    onTurn: (offset: Int) -> Unit = {},
    describe: (Int) -> String = { Fmt.offset(it) },
) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val rotation = remember { Animatable(0f) }
    val spin = remember { Animatable(0f) }
    val burst = remember { Animatable(0f) }
    val countdown = remember { Animatable(0f) }
    var dragging by remember { mutableStateOf(false) }
    var returning by remember { mutableStateOf(false) }
    // Only the user's own turns click: the bezel going back home by itself stays silent.
    var userTurning by remember { mutableStateOf(false) }
    var lastTouch by remember { mutableLongStateOf(0L) }
    var lastAngle by remember { mutableFloatStateOf(0f) }
    // Where the finger has turned the bezel to: [rotation] gets there a moment later, too late for a
    // finger that lifts right after its last move.
    val finger = remember { floatArrayOf(0f) }
    val currentStamp by rememberUpdatedState(onStamp)
    val currentTurn by rememberUpdatedState(onTurn)

    // Only a new minute recomposes the dial: the bezel itself turns in the draw phase.
    val offset by remember { derivedStateOf { (rotation.value / DEG_PER_MINUTE).roundToInt() } }
    val nowMinutes = nowSeconds / 60
    val stampMinutes = nowMinutes + offset

    // A click for every minute that passes under the pointer.
    LaunchedEffect(Unit) {
        snapshotFlow { (rotation.value / DEG_PER_MINUTE).roundToInt() }
            .drop(1)
            .collect { turned ->
                if (userTurning) haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                currentTurn(turned)
            }
    }

    /**
     * Turns the bezel back exactly to "now". It runs in [scope], not in the countdown effect below:
     * that effect restarts as soon as the offset reads 0 (less than half a detent away), and
     * running the animation there cancelled it a few degrees short of home.
     */
    fun returnHome(stiffness: Float = 140f) {
        returning = true
        userTurning = false
        scope.launch {
            try {
                // Damped enough not to overshoot past the previous minute.
                rotation.animateTo(0f, spring(dampingRatio = 0.9f, stiffness = stiffness))
            } finally {
                returning = false
            }
        }
    }

    /** Snaps to the nearest detent once the finger lifts. */
    fun settle() {
        dragging = false
        lastTouch = System.nanoTime()
        val settled = ((finger[0] / DEG_PER_MINUTE).roundToInt().coerceIn(MIN_OFFSET, MAX_OFFSET)) * DEG_PER_MINUTE
        finger[0] = settled
        scope.launch { rotation.animateTo(settled, spring(dampingRatio = 0.6f, stiffness = 420f)) }
    }

    // Left alone, the bezel goes back to "now" after 10 seconds.
    LaunchedEffect(lastTouch, dragging, offset == 0) {
        countdown.snapTo(0f)
        if (dragging || offset == 0 || returning) return@LaunchedEffect
        countdown.animateTo(1f, tween(RETURN_AFTER_MS, easing = LinearEasing))
        countdown.snapTo(0f)
        returnHome()
    }

    fun turnTo(minutes: Int) {
        returning = false
        userTurning = true
        lastTouch = System.nanoTime()
        finger[0] = minutes.coerceIn(MIN_OFFSET, MAX_OFFSET) * DEG_PER_MINUTE
        val target = finger[0]
        scope.launch { rotation.animateTo(target, spring(dampingRatio = 0.7f, stiffness = 500f)) }
    }

    /** From where the last tap is taking it, not from where it has got to: of a few quick taps none is lost. */
    fun nudge(minutes: Int) {
        val from = if (rotation.isRunning && !returning) finger[0] else rotation.value
        turnTo((from / DEG_PER_MINUTE).roundToInt() + minutes)
    }

    val c = StaccoTheme.colors
    val dark = StaccoTheme.dark
    val scheme = MaterialTheme.colorScheme
    val accent by animateColorAsState(face.lit, tween(500), label = "dial-accent")
    val shade by animateColorAsState(face.shade, tween(500), label = "dial-shade")
    val ink by animateColorAsState(face.ink, tween(500), label = "dial-ink")
    val dragGlow by animateFloatAsState(if (dragging) 1f else 0f, tween(300), label = "dial-glow")
    val markColor by animateColorAsState(if (offset < 0) pastColor else if (dark) scheme.primary else accent, label = "dial-arc")
    val time = rememberAmbientTime(inviting && !dragging)

    val bezel = remember(dark, scheme) {
        if (dark) {
            BezelColors(Color(0xFF212C27), Color(0xFF121A16), Color.White.copy(alpha = 0.13f), scheme.onSurfaceVariant)
        } else {
            BezelColors(Color(0xFFFFFFFF), Color(0xFFE6EEE8), Color.White, scheme.onSurfaceVariant)
        }
    }
    val measurer = rememberTextMeasurer(cacheSize = 32)
    val engraving = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, letterSpacing = 0.sp)

    // With TalkBack the dial is a slider: swiping up or down moves the time by a minute.
    val dialLabel = stringResource(R.string.a11y_dial)
    val adjustLabel = stringResource(R.string.a11y_dial_adjust)
    val state = listOf(Fmt.time(stampMinutes), if (offset == 0) nowLabel else describe(offset)).filter { it.isNotEmpty() }.joinToString(", ")
    Box(
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = dialLabel
                stateDescription = state
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = offset.toFloat(),
                    range = MIN_OFFSET.toFloat()..MAX_OFFSET.toFloat(),
                    steps = MAX_OFFSET - MIN_OFFSET - 1,
                )
                setProgress(label = adjustLabel) { value ->
                    turnTo(value.roundToInt())
                    true
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    val center = Offset(this.size.width / 2f, this.size.height / 2f)
                    // The bezel, the ring and a little around them; the corners of the square are not the dial.
                    val reach = minOf(this.size.width, this.size.height) / 2f + 4.dp.toPx()
                    fun angleOf(p: Offset) = (atan2(p.y - center.y, p.x - center.x) * 180f / PI.toFloat())
                    fun turnTo(position: Offset) {
                        val angle = angleOf(position)
                        var delta = angle - lastAngle
                        if (delta > 180f) delta -= 360f
                        if (delta < -180f) delta += 360f
                        lastAngle = angle
                        val min = MIN_OFFSET * DEG_PER_MINUTE
                        val max = MAX_OFFSET * DEG_PER_MINUTE
                        val current = finger[0]
                        // Rubber band beyond the limits.
                        val resisted = if ((current <= min && delta < 0) || (current >= max && delta > 0)) delta * 0.25f else delta
                        finger[0] = current + resisted
                        scope.launch { rotation.snapTo(finger[0]) }
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val fromCenter = down.position - center
                        val distance = fromCenter.getDistance()
                        if (distance > reach || distance == 0f) return@awaitEachGesture
                        // The bezel turns when the finger goes around it; a swipe across the dial
                        // (up or down over its top or bottom) is left to the page, which scrolls.
                        val radial = fromCenter / distance
                        val start = awaitTouchSlopOrCancellation(down.id) { change, _ ->
                            val moved = change.position - down.position
                            val across = abs(moved.x * radial.x + moved.y * radial.y)
                            val around = abs(moved.y * radial.x - moved.x * radial.y)
                            if (around >= across) change.consume()
                        } ?: return@awaitEachGesture
                        dragging = true
                        returning = false
                        userTurning = true
                        lastAngle = angleOf(down.position)
                        finger[0] = rotation.value
                        scope.launch { rotation.stop() }
                        turnTo(start.position)
                        drag(start.id) { change ->
                            turnTo(change.position)
                            change.consume()
                        }
                        settle()
                    }
                },
        ) {
            val outer = this.size.minDimension / 2f - inset.toPx() - 2.dp.toPx()
            val width = BEZEL_WIDTH.toPx()
            val inner = outer - width
            val angle = rotation.value + spin.value

            // The wave that asks to be pressed, over and over.
            if (inviting && !dragging) {
                val wave = (time.value / 2.8f) % 1f
                drawCircle(
                    accent.copy(alpha = 0.34f * (1f - wave) * (1f - wave)),
                    radius = outer + 26.dp.toPx() * wave,
                    style = Stroke(width = 7.dp.toPx() * (1f - wave) + 1f),
                )
            }

            drawBezel(center, outer, width, bezel, if (dark) 0.45f else 0.13f)
            if (dragGlow > 0f) {
                drawCircle(
                    Brush.radialGradient(
                        0.80f to accent.copy(alpha = 0f),
                        0.90f to accent.copy(alpha = 0.40f * dragGlow),
                        1f to accent.copy(alpha = 0f),
                        center = center,
                        radius = outer + 15.dp.toPx(),
                    ),
                    radius = outer + 15.dp.toPx(),
                )
            }

            rotate(angle, center) {
                drawTicks(center, outer, bezel.ink)
                for (index in 0 until 6) {
                    val number = bezelNumber(index, offset)
                    rotate(index * 60f, center) {
                        if (number == 0) {
                            drawCircle(markColor, radius = 4.6.dp.toPx(), center = Offset(center.x, center.y - outer + width * 0.62f))
                        } else {
                            val text = measurer.measure("${if (number < 0) MINUS else "+"}${abs(number)}", engraving)
                            drawText(
                                text,
                                bezel.ink.copy(alpha = 0.82f),
                                Offset(center.x - text.size.width / 2f, center.y - outer + width * 0.62f - text.size.height / 2f),
                            )
                        }
                    }
                }
            }

            // How far from "now": an arc from the zero mark to the pointer.
            val sweep = rotation.value.coerceIn(-359f, 359f)
            if (abs(sweep) > 0.5f) {
                val r = inner + 1.5.dp.toPx()
                drawArc(
                    color = markColor,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(center.x - r, center.y - r),
                    size = Size(r * 2, r * 2),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            // Countdown before the bezel goes back home, along its outer edge.
            if (countdown.value > 0f) {
                val r = outer - 1.dp.toPx()
                drawArc(
                    color = markColor.copy(alpha = 0.65f),
                    startAngle = -90f,
                    sweepAngle = 360f * (1f - countdown.value),
                    useCenter = false,
                    topLeft = Offset(center.x - r, center.y - r),
                    size = Size(r * 2, r * 2),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            // Ripple after a stamp
            if (burst.value > 0f && burst.value < 1f) {
                drawCircle(
                    color = accent.copy(alpha = 0.5f * (1f - burst.value)),
                    radius = inner * (0.9f + 0.75f * burst.value),
                    style = Stroke(width = 10.dp.toPx() * (1f - burst.value)),
                )
            }

            // The fixed pointer at 12 o'clock, a beak of the button.
            drawBeak(center, inner - BEZEL_GAP.toPx(), accent)
        }

        // The stamp button in the middle
        val interaction = remember { MutableInteractionSource() }
        val buttonSize = size - (inset + 2.dp + BEZEL_WIDTH + BEZEL_GAP) * 2
        val second = nowSeconds % 60
        Box(
            modifier = Modifier
                .size(buttonSize)
                .pressScale(interaction, 0.93f)
                .clip(CircleShape)
                .drawBehind {
                    drawRect(Brush.linearGradient(listOf(accent, shade), start = Offset(size.toPx() * 0.12f, 0f), end = Offset(this.size.width * 0.8f, this.size.height)))
                    // Light falling on it from the upper left.
                    drawCircle(
                        Brush.radialGradient(
                            listOf(Color.White.copy(alpha = 0.26f), Color.White.copy(alpha = 0f)),
                            center = Offset(this.size.width * 0.30f, this.size.height * 0.16f),
                            radius = this.size.width * 0.62f,
                        ),
                    )
                    // The seconds run along the rim.
                    val r = this.size.minDimension / 2f - 7.dp.toPx()
                    drawCircle(ink.copy(alpha = 0.13f), radius = r, style = Stroke(1.5.dp.toPx()))
                    if (offset == 0) {
                        drawArc(
                            ink.copy(alpha = 0.45f),
                            startAngle = -90f,
                            sweepAngle = second * 6f,
                            useCenter = false,
                            topLeft = Offset(center.x - r, center.y - r),
                            size = Size(r * 2, r * 2),
                            style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round),
                        )
                        drawCircle(ink.copy(alpha = 0.95f), radius = 2.6.dp.toPx(), center = pointOn(center, r, second / 60f))
                    }
                }
                .clickable(interactionSource = interaction, indication = ripple(color = Color.White)) {
                    if (!currentStamp(stampMinutes)) return@clickable
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    scope.launch {
                        burst.snapTo(0f)
                        burst.animateTo(1f, tween(750, easing = FastOutSlowInEasing))
                        burst.snapTo(0f)
                    }
                    scope.launch {
                        spin.animateTo(-360f, tween(1000, easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)))
                        spin.snapTo(0f)
                    }
                    returnHome(stiffness = 200f)
                },
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp))
                Spacer(Modifier.height(4.dp))
                Text(
                    actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = ink,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    autoSize = fitOneLine(MaterialTheme.typography.labelLarge),
                    modifier = Modifier.padding(horizontal = 14.dp),
                )
                RollingText(
                    Fmt.time(stampMinutes),
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 40.sp, lineHeight = 46.sp),
                    color = ink,
                )
                AnimatedContent(
                    targetState = offset,
                    // The minutes change in place: the chip itself changes only between before, now and after.
                    contentKey = { it.sign },
                    transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.8f)) togetherWith (fadeOut() + scaleOut(targetScale = 0.8f)) using SizeTransform(clip = false) },
                    contentAlignment = Alignment.Center,
                    label = "dial-chip",
                ) { turned ->
                    val label = if (turned == 0) nowLabel else describe(turned)
                    if (label.isNotEmpty()) {
                        val past = turned < 0
                        Text(
                            label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (past) Color(0xFF2B1D07) else ink,
                            maxLines = 1,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .background(if (past) pastColor else ink.copy(alpha = if (turned > 0) 0.28f else 0.16f), CircleShape)
                                .padding(horizontal = 10.dp, vertical = 2.dp),
                        )
                    } else {
                        Spacer(Modifier.height(4.dp))
                    }
                }
            }
        }

        // Fine adjustment, also handy with TalkBack
        val soft = IconButtonDefaults.filledTonalIconButtonColors(containerColor = c.card, contentColor = scheme.onSurface)
        FilledTonalIconButton(
            onClick = { nudge(-1) },
            colors = soft,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .minimumInteractiveComponentSize()
                .size(42.dp),
        ) { Icon(Icons.Rounded.Remove, contentDescription = describe(-1), modifier = Modifier.size(20.dp)) }
        FilledTonalIconButton(
            onClick = { nudge(1) },
            colors = soft,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .minimumInteractiveComponentSize()
                .size(42.dp),
        ) { Icon(Icons.Rounded.Add, contentDescription = describe(1), modifier = Modifier.size(20.dp)) }
    }
}

private class BezelColors(val light: Color, val dim: Color, val edge: Color, val ink: Color)

/** The bezel's body: a matte ring lit from above, with a soft shadow under it. */
private fun DrawScope.drawBezel(c: Offset, outer: Float, width: Float, colors: BezelColors, shadow: Float) {
    val drop = 9.dp.toPx()
    val spread = outer + 22.dp.toPx()
    drawCircle(
        Brush.radialGradient(
            0.55f to Color(0xFF06281C).copy(alpha = shadow),
            (outer / spread) to Color(0xFF06281C).copy(alpha = shadow * 0.7f),
            1f to Color.Transparent,
            center = Offset(c.x, c.y + drop),
            radius = spread,
        ),
        radius = spread,
        center = Offset(c.x, c.y + drop),
    )
    drawCircle(
        Brush.linearGradient(listOf(colors.light, colors.dim), start = Offset(c.x - outer * 0.5f, c.y - outer), end = Offset(c.x + outer * 0.5f, c.y + outer)),
        radius = outer,
        center = c,
    )
    drawCircle(
        Brush.verticalGradient(listOf(colors.edge, colors.edge.copy(alpha = 0f)), startY = c.y - outer, endY = c.y + outer * 0.6f),
        radius = outer - 0.5.dp.toPx(),
        center = c,
        style = Stroke(1.dp.toPx()),
    )
    // The step down to the button.
    drawCircle(
        Brush.verticalGradient(listOf(Color(0xFF06281C).copy(alpha = shadow * 0.9f), Color.Transparent), startY = c.y - outer + width, endY = c.y + outer),
        radius = outer - width,
        center = c,
    )
}

/** Engraved ticks: one every half minute, longer on the minute; the five minutes have their numbers. */
private fun DrawScope.drawTicks(c: Offset, outer: Float, ink: Color) {
    val edge = outer - 4.dp.toPx()
    fun ring(from: Int, step: Int, length: Float): List<Offset> = buildList(240 / step) {
        for (i in from until 60 step step) {
            val a = (i * 6f - 90f) * (PI.toFloat() / 180f)
            val x = cos(a)
            val y = sin(a)
            add(Offset(c.x + edge * x, c.y + edge * y))
            add(Offset(c.x + (edge - length) * x, c.y + (edge - length) * y))
        }
    }
    drawPoints(ring(1, 2, 3.5.dp.toPx()), PointMode.Lines, ink.copy(alpha = 0.26f), strokeWidth = 1.dp.toPx(), cap = StrokeCap.Round)
    drawPoints(ring(0, 2, 6.dp.toPx()), PointMode.Lines, ink.copy(alpha = 0.52f), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
}

private fun DrawScope.drawBeak(c: Offset, r: Float, color: Color) {
    val half = 9.dp.toPx()
    val base = c.y - r + 4.dp.toPx()
    val path = Path().apply {
        moveTo(c.x - half, base)
        lineTo(c.x, c.y - r - 6.dp.toPx())
        lineTo(c.x + half, base)
        close()
    }
    drawPath(path, color)
    drawPath(path, color, style = Stroke(width = 3.dp.toPx(), join = StrokeJoin.Round))
}
