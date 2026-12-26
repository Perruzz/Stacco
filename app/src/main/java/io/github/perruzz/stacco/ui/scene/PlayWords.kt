package io.github.perruzz.stacco.ui.scene

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.perruzz.stacco.R
import io.github.perruzz.stacco.ui.components.RollingText
import io.github.perruzz.stacco.ui.components.lastWhile
import io.github.perruzz.stacco.ui.theme.StaccoTheme

/**
 * What the page says over the window and, while its game goes on, what the game says instead. The words of
 * the page keep their place: the window must not move under the finger.
 */
@Composable
internal fun PlayWords(play: Play, modifier: Modifier = Modifier, words: @Composable () -> Unit) {
    val away = animateFloatAsState(if (play.playing) 1f else 0f, spring(dampingRatio = 0.9f, stiffness = 260f), label = "words-away")
    Box(modifier, contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .graphicsLayer {
                    alpha = (1f - away.value * 1.6f).coerceIn(0f, 1f)
                    val scale = 1f - 0.05f * away.value
                    scaleX = scale
                    scaleY = scale
                }
                .then(if (play.playing) Modifier.clearAndSetSemantics { } else Modifier),
        ) { words() }
        AnimatedVisibility(
            visible = play.playing,
            enter = fadeIn(tween(360, delayMillis = 120)) + scaleIn(spring(dampingRatio = 0.75f, stiffness = 260f), initialScale = 0.86f),
            exit = fadeOut(tween(180)) + scaleOut(tween(220), targetScale = 0.94f),
            // As tall as it needs to be, over the words it stands for, and clear of the window as it grows.
            modifier = Modifier.matchParentSize().wrapContentHeight(Alignment.CenterVertically, unbounded = true).offset(y = (-10).dp),
        ) {
            if (play.scene == Scene.TEA) Breath(play) else Score(play)
        }
    }
}

/**
 * What the scene does with a finger on it: told once, to who has just touched it. It takes the place of the
 * [words] and not their room, or the window would move.
 */
@Composable
internal fun PlayHint(play: Play, words: @Composable () -> Unit) {
    val asks = play.asks && !play.playing
    val shown = animateFloatAsState(if (asks) 1f else 0f, tween(320), label = "play-hint")
    val there by remember { derivedStateOf { shown.value > 0f } }
    Box(contentAlignment = Alignment.Center) {
        Box(Modifier.graphicsLayer { alpha = 1f - shown.value }.then(if (asks) Modifier.clearAndSetSemantics { } else Modifier)) { words() }
        if (there) {
            Text(
                stringResource(R.string.play_hint),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .matchParentSize()
                    .wrapContentHeight(Alignment.CenterVertically, unbounded = true)
                    .graphicsLayer {
                        alpha = shown.value
                        translationY = (1f - shown.value) * 8.dp.toPx()
                    },
            )
        }
    }
}

/** The points, big, and under them how it goes or what they are. */
@Composable
private fun Score(play: Play) {
    val over = play.phase == Play.Phase.OVER
    // Until the first point it says what to do.
    val line = when {
        over && play.score == 0 -> Line(4, stringResource(R.string.play_nothing))
        over && play.record -> Line(0, stringResource(R.string.play_record_new))
        over -> Line(1, stringResource(R.string.play_record, play.best))
        play.scene == Scene.FIREWORKS -> Line(10 + play.round, stringResource(if (play.round == 0) R.string.play_fireworks_how else R.string.play_fireworks_goal, play.goal))
        play.score == 0 -> Line(2, stringResource(play.scene.how))
        else -> Line(3, pluralStringResource(play.scene.points, play.score))
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        RollingText(play.score.toString(), style = MaterialTheme.typography.displayMedium, color = if (over && play.record) StaccoTheme.colors.lunchInk else MaterialTheme.colorScheme.onSurface)
        Says(line, if (over && play.record) StaccoTheme.colors.lunchInk else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** With the tea there are no points: the page breathes along. */
@Composable
private fun Breath(play: Play) {
    val (title, body) = when (play.cue) {
        Play.Cue.HOW -> R.string.play_tea_how to R.string.play_tea_how_body
        Play.Cue.IN -> R.string.play_tea_in to R.string.play_tea_in_body
        Play.Cue.HOLD_ON -> R.string.play_tea_full to R.string.play_tea_full_body
        Play.Cue.OUT -> R.string.play_tea_out to R.string.play_tea_out_body
        Play.Cue.DONE -> R.string.play_tea_done to R.string.play_tea_done_body
    }
    AnimatedContent(
        targetState = title to body,
        transitionSpec = {
            (fadeIn(tween(420, delayMillis = 80)) + scaleIn(tween(520), initialScale = 0.94f)) togetherWith fadeOut(tween(220)) using SizeTransform(clip = false)
        },
        contentAlignment = Alignment.Center,
        label = "breath",
    ) { (big, small) ->
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(big), style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(small), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 380.dp))
        }
    }
}

private data class Line(val kind: Int, val text: String)

@Composable
private fun Says(line: Line, color: Color) {
    AnimatedContent(
        targetState = line,
        contentKey = { it.kind },
        transitionSpec = {
            (fadeIn(tween(260, delayMillis = 60)) + slideInVertically(tween(320)) { it / 2 }) togetherWith fadeOut(tween(120)) using SizeTransform(clip = false)
        },
        contentAlignment = Alignment.Center,
        label = "play-line",
    ) { shown ->
        // On two lines, two of the same length: not a word alone under the others.
        Text(shown.text, style = MaterialTheme.typography.titleMedium.copy(lineBreak = LineBreak.Heading), color = color, textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 380.dp))
    }
}

/**
 * What is under the window: the buttons of the page or, with a game on, the one to stop it and to play
 * again. Back stops it too.
 */
@Composable
internal fun PlayActions(play: Play, modifier: Modifier = Modifier, actions: @Composable () -> Unit) {
    BackHandler(enabled = play.playing) { play.stop() }
    val away = animateFloatAsState(if (play.playing) 0f else 1f, tween(260), label = "actions-away")
    Box(modifier, contentAlignment = Alignment.TopCenter) {
        Box(Modifier.graphicsLayer { alpha = away.value }.then(if (play.playing) Modifier.clearAndSetSemantics { } else Modifier)) { actions() }
        if (play.playing) Shield()
        AnimatedVisibility(play.playing, enter = fadeIn(tween(300, delayMillis = 300)), exit = fadeOut(tween(140))) {
            val again = lastWhile(play.playing, play.phase == Play.Phase.OVER)
            TextButton(onClick = { if (again) play.begin() else play.stop() }) {
                Text(stringResource(if (again) R.string.play_again else R.string.play_stop))
            }
        }
    }
}

/** The buttons of the page are out of sight, and out of reach. */
@Composable
private fun BoxScope.Shield() = Spacer(
    Modifier.matchParentSize().pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) awaitPointerEvent().changes.forEach { it.consume() }
        }
    },
)

private val Scene.how: Int
    get() = when (this) {
        Scene.HOME -> R.string.play_home_how
        Scene.TRAIN -> R.string.play_train_how
        Scene.SEA -> R.string.play_sea_how
        Scene.TEA -> R.string.play_tea_how
        Scene.FIREWORKS -> R.string.play_fireworks_how
        Scene.SPROUT -> R.string.play_sprout_how
    }

private val Scene.points: Int
    get() = when (this) {
        Scene.HOME -> R.plurals.play_home_points
        Scene.TRAIN -> R.plurals.play_train_points
        Scene.SEA -> R.plurals.play_sea_points
        Scene.FIREWORKS, Scene.TEA -> R.plurals.play_fireworks_points
        Scene.SPROUT -> R.plurals.play_sprout_points
    }
