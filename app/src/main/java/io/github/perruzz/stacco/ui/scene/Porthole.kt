package io.github.perruzz.stacco.ui.scene

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.FrameRateCategory
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.layout.onVisibilityChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.preferredFrameRate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.perruzz.stacco.R
import io.github.perruzz.stacco.ui.theme.Motion
import io.github.perruzz.stacco.ui.theme.StaccoColors
import io.github.perruzz.stacco.ui.theme.StaccoTheme
import io.github.perruzz.stacco.ui.theme.SunTimes
import io.github.perruzz.stacco.ui.theme.skyAt
import kotlinx.coroutines.delay
import kotlin.coroutines.coroutineContext
import kotlin.math.hypot

/** How much larger the window gets for its game: as much as there is room for on a phone. */
private const val SWELL = 0.09f

/** Where the glass is inside its frame, in pixels. */
private class Frame(size: Size, density: Density) {
    val side = size.minDimension

    /** Thinner around a small window. */
    val groove = with(density) { (side * 0.029f).coerceAtMost(9.dp.toPx()) }
    val inner = side - 2f * groove - groove * 0.66f
    val left = (size.width - inner) / 2f
    val top = (size.height - inner) / 2f
    val center = Offset(size.width / 2f, size.height / 2f)
    val u = inner / 100f

    fun x(px: Float) = (px - left) / u
    fun y(px: Float) = (px - top) / u
    fun holds(at: Offset) = hypot(at.x - center.x, at.y - center.y) <= side / 2f
}

/**
 * A porthole on the day, where the dial would be: a small landscape in the light of the hour that moves by
 * itself, at every frame of the display and only while it is on screen. With a [play] it can be touched,
 * and hides a game.
 */
@Composable
internal fun ScenePorthole(scene: Scene, hour: Float, sun: SunTimes, modifier: Modifier = Modifier, play: Play? = null) {
    val dark = StaccoTheme.dark
    val c = StaccoTheme.colors
    val sky = remember(hour, sun, dark) { skyAt(hour, sun, dark) }
    val night = sun.isNight(hour)
    val ink = remember(c, dark, night, sky) { SceneInk(c, dark, night, sky) }
    val shown = play ?: remember(scene) { Play(scene, NoBook) }
    val opening = remember(scene) { Animatable(0f) }
    LaunchedEffect(scene) { opening.animateTo(1f, tween(900, easing = Motion.Arrive)) }
    var onScreen by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(shown, onScreen) {
        if (!onScreen) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            try {
                shown.run(haptics)
            } finally {
                // Out of sight a game is not worth going on with.
                shown.stop()
            }
        }
    }
    val said = stringResource(scene.description)
    val accent = scene.accent(c)
    Spacer(
        modifier
            .onVisibilityChanged(minFractionVisible = 0.01f) { onScreen = it }
            .preferredFrameRate(FrameRateCategory.High)
            .graphicsLayer {
                shown.frame
                // Before Android 9 a layer that grows is a picture enlarged: there the window stays as it is.
                val grown = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) 1f else 1f + SWELL * shown.swell
                scaleX = grown
                scaleY = grown
            }
            .then(if (play != null) Modifier.toyTouch(play).semantics { contentDescription = said; role = Role.Image } else Modifier)
            .drawBehind {
                shown.frame
                porthole(shown, ink, accent, opening.value)
            },
    )
}

private object NoBook : PlayBook {
    override fun best(scene: Scene) = 0
    override fun today(scene: Scene): Int? = null
    override fun keep(scene: Scene, score: Int, keepsake: Int) {}
    override val known = true
}

/** The life of a scene: a step at every frame, at the pace the phone gives its animations. */
private suspend fun Play.run(haptics: HapticFeedback) {
    var last = 0L
    while (true) {
        val scale = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
        calm = scale == 0f
        if (calm && !busy) {
            // Animations turned off: a still picture, unless someone plays with it.
            last = 0L
            delay(100)
            wait(0.1f)
            continue
        }
        withInfiniteAnimationFrameNanos { now ->
            val dt = if (last == 0L) 0f else ((now - last) * 1e-9f).coerceIn(0f, 0.05f)
            last = now
            step(if (scale > 0f) dt / scale else dt)
            // One thing at a time for the hand: the strongest.
            toy.feels.maxOrNull()?.let { haptics.performHapticFeedback(it.type) }
            toy.feels.clear()
        }
    }
}

private val Feel.type: HapticFeedbackType
    get() = when (this) {
        Feel.HUM -> HapticFeedbackType.SegmentFrequentTick
        Feel.TICK -> HapticFeedbackType.SegmentTick
        Feel.TAP -> HapticFeedbackType.ContextClick
        Feel.GOOD -> HapticFeedbackType.Confirm
        Feel.BAD -> HapticFeedbackType.Reject
    }

/** The colour of a scene around its window: that of its kind of day, livelier than what is made to be read. */
internal fun Scene.accent(c: StaccoColors): Color = when (this) {
    Scene.HOME -> lerp(c.smart, Color.White, 0.16f)
    Scene.TRAIN -> lerp(c.travel, Color(0xFFB6D64A), 0.4f)
    Scene.SEA -> lerp(c.vacation, Color(0xFFFFB92E), 0.75f)
    Scene.TEA -> lerp(c.sick, Color.White, 0.16f)
    Scene.FIREWORKS -> lerp(c.holiday, Color.White, 0.16f)
    Scene.SPROUT -> lerp(c.positive, Color(0xFF3FBF87), 0.5f)
}

private val Scene.description: Int
    get() = when (this) {
        Scene.HOME -> R.string.a11y_scene_home
        Scene.TRAIN -> R.string.a11y_scene_train
        Scene.SEA -> R.string.a11y_scene_sea
        Scene.TEA -> R.string.a11y_scene_tea
        Scene.FIREWORKS -> R.string.a11y_scene_fireworks
        Scene.SPROUT -> R.string.a11y_scene_sprout
    }

/**
 * At rest a swipe over the window scrolls the page as anywhere else: only a finger that stays, or goes at
 * once, is for the scene. With a game on every finger inside it is for the game.
 */
private fun Modifier.toyTouch(play: Play): Modifier = pointerInput(play) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val frame = Frame(Size(size.width.toFloat(), size.height.toFloat()), this)
        if (!frame.holds(down.position)) return@awaitEachGesture
        var mine = play.playing
        if (mine) {
            down.consume()
            play.press(frame.x(down.position.x), frame.y(down.position.y))
        } else {
            play.touch()
        }
        do {
            val event = awaitPointerEvent()
            if (!mine && play.playing) mine = true
            if (mine) {
                for (change in event.changes) {
                    if (change.changedToDownIgnoreConsumed()) {
                        if (frame.holds(change.position)) play.press(frame.x(change.position.x), frame.y(change.position.y))
                    } else if (change.id == down.id) {
                        val moved = change.positionChangeIgnoreConsumed()
                        if (moved != Offset.Zero) play.drag(moved.x / frame.u, moved.y / frame.u)
                    }
                    change.consume()
                }
            } else if (awaitPointerEvent(PointerEventPass.Final).changes.any { it.isConsumed }) {
                // The page has taken it, to scroll.
                play.letGo()
                return@awaitEachGesture
            }
        } while (event.changes.any { it.pressed })
        if (mine) play.release() else play.tap(frame.x(down.position.x), frame.y(down.position.y))
    }
}

private fun DrawScope.porthole(play: Play, ink: SceneInk, accent: Color, open: Float) {
    val frame = Frame(size, this)
    if (frame.inner <= 0f) return
    val toy = play.toy
    toy.fit(frame.u, ink)
    val radius = frame.side / 2f - frame.groove / 2f
    drawCircle(ink.c.groove, radius, frame.center, style = Stroke(frame.groove))
    ring(play, frame, radius, accent, ink.c)

    val canvas = drawContext.canvas
    val scale = 0.86f + 0.14f * open
    canvas.save()
    canvas.translate(frame.center.x, frame.center.y)
    if (scale != 1f) canvas.scale(scale, scale)
    canvas.translate(-frame.inner / 2f, -frame.inner / 2f)
    with(toy) {
        scene(open)
        above()
    }
    canvas.restore()
}

/** Around the glass: it fills while the finger holds, then it is the clock of the game, or its goal. */
private fun DrawScope.ring(play: Play, frame: Frame, radius: Float, accent: Color, c: StaccoColors) {
    val topLeft = Offset(frame.center.x - radius, frame.center.y - radius)
    val whole = Size(radius * 2f, radius * 2f)
    val flash = play.flash
    if (flash > 0f) {
        // A game over: the ring lets go of its light.
        val out = 1f - flash
        val color = if (play.record) c.gold else accent
        drawCircle(color, radius * (1f + 0.13f * out), frame.center, flash * 0.8f, Stroke(frame.groove * (0.3f + 0.9f * flash)))
    }
    val ring = play.ring
    if (ring <= 0.003f) return
    // The last seconds call for attention.
    val clock = play.phase == Play.Phase.ON && play.scene.timed
    val hurry = if (clock) (1f - ring / 0.17f).coerceIn(0f, 1f) else 0f
    val color = lerp(accent, c.negative, hurry * (0.55f + 0.45f * play.beat))
    drawArc(color, -90f, 360f * ring, useCenter = false, topLeft, whole, style = Stroke(frame.groove * (1f + 0.25f * hurry * play.beat), cap = StrokeCap.Round))
    if (play.lap > 0.003f) drawArc(c.gold, -90f, 360f * play.lap, useCenter = false, topLeft, whole, style = Stroke(frame.groove * 0.55f, cap = StrokeCap.Round))
}

/** Whether the ring of its game is time that goes by. */
private val Scene.timed: Boolean get() = this != Scene.TEA && this != Scene.FIREWORKS
