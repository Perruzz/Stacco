package io.github.perruzz.stacco.ui.settings

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.perruzz.stacco.R
import io.github.perruzz.stacco.domain.StaccoData
import io.github.perruzz.stacco.domain.WorkMode
import io.github.perruzz.stacco.domain.WorkSettings
import io.github.perruzz.stacco.ui.LocalSkyStage
import io.github.perruzz.stacco.ui.components.IconBubble
import io.github.perruzz.stacco.ui.components.StaccoCard
import io.github.perruzz.stacco.ui.components.bouncyClickable
import io.github.perruzz.stacco.ui.components.wholeWords
import io.github.perruzz.stacco.ui.theme.CardTitle
import io.github.perruzz.stacco.ui.theme.StaccoTheme
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import io.github.perruzz.stacco.ui.components.waitTurn
import kotlinx.coroutines.launch

/** The index and, one tap away, a page for each subject. */
internal enum class SettingsPage(val title: Int) {
    INDEX(R.string.settings_title),
    WORK(R.string.settings_work),
    RULES(R.string.ob_rules_title),
    BANK(R.string.settings_bank),
    VACATION(R.string.settings_vacation_section),
    SMART(R.string.settings_smart),
    ON_CALL(R.string.settings_on_call_section),
    NOTIFICATIONS(R.string.settings_notifications),
    LOOK(R.string.settings_appearance),
    DATA(R.string.settings_data),
    ABOUT(R.string.settings_about),
}

/** How many pieces of a page move by themselves; the ones after go with the last. */
private const val PIECES = 6

/** How long after the piece above each one sets off. */
private const val PIECE_DELAY_MS = 38L

/**
 * The pieces of a page on their way in or out: its title, then a card after the other. Each is a
 * spring of its own, from 0 (away: a page on the right, the index on the left) to 1 (in place), so
 * the page can be caught at any point and sent back from there.
 */
@Stable
internal class PageMotion(private val side: Int, start: Float) {
    private val pieces = List(PIECES) { Animatable(start, visibilityThreshold = 0.0005f) }

    /** In place, all of it: the page is what the screen shows. */
    val settled: Boolean get() = pieces.all { it.value == 1f && !it.isRunning }

    /** Comes in one piece after the other. */
    suspend fun arrive() = coroutineScope {
        pieces.forEachIndexed { i, piece ->
            launch {
                waitTurn(PIECE_DELAY_MS * i)
                piece.animateTo(1f, spring(dampingRatio = 0.88f, stiffness = 170f, visibilityThreshold = 0.0005f))
            }
        }
    }

    /** Goes away all together, a little faster than it came. */
    suspend fun leave() = coroutineScope {
        for (piece in pieces) launch { piece.animateTo(0f, spring(dampingRatio = 1f, stiffness = 260f, visibilityThreshold = 0.0005f)) }
    }

    /** Where the pieces are now, for [follow] to start from. */
    fun places(): FloatArray = FloatArray(PIECES) { pieces[it].value }

    /** Follows the finger: from the places it had when the gesture began, [share] of the way to [target]. */
    suspend fun follow(from: FloatArray, share: Float, target: Float) {
        pieces.forEachIndexed { i, piece -> piece.snapTo(from[i] + (target - from[i]) * share) }
    }

    /**
     * Puts piece [index] where it is now, on a page [width] wide: a title goes as far as a card. To be
     * read in its layer, so that nothing is composed or laid out again.
     */
    fun GraphicsLayerScope.place(index: Int, width: Int) {
        val shown = pieces[index.coerceAtMost(PIECES - 1)].value
        if (side > 0) {
            translationX = (1f - shown) * width * 0.52f
            alpha = ((shown - 0.2f) / 0.44f).coerceIn(0f, 1f)
        } else {
            // The index is further back: it moves less, and waits for the page to have gone.
            translationX = (shown - 1f) * width * 0.26f
            alpha = ((shown - 0.42f) / 0.5f).coerceIn(0f, 1f)
            scaleX = 0.955f + 0.045f * shown
            scaleY = scaleX
        }
    }
}

/** A page on the screen: the one asked for, and for a moment the one it takes the place of. */
@Stable
private class ShownPage(val page: SettingsPage, start: Float) {
    val motion = PageMotion(if (page == SettingsPage.INDEX) -1 else 1, start)
    var job: Job? = null
}

/**
 * Moves between the index and its pages: a page comes in from the right and goes back there, while
 * the index steps aside on the left. With the back gesture they follow the finger, and stay if the
 * gesture is let go half way. Asked for another page half way, they turn round from where they are.
 */
@Composable
internal fun SettingsPages(page: SettingsPage, onBack: () -> Unit, content: @Composable PageMotion.(SettingsPage) -> Unit) {
    val shown = remember { mutableStateListOf(ShownPage(page, 1f)) }
    val scope = rememberCoroutineScope()
    val sky = LocalSkyStage.current

    /** The page [wanted] on its way in and the others on their way out, from wherever they are. */
    fun show(wanted: SettingsPage) {
        val known = shown.any { it.page == wanted }
        if (!known) shown += ShownPage(wanted, 0f)
        for (each in shown) {
            each.job?.cancel()
            each.job = scope.launch {
                // A new page is composed in the next frame, a long one: the motion starts after it,
                // or the time it takes would be cut from the beginning.
                if (!known) withFrameNanos { }
                if (each.page == wanted) {
                    each.motion.arrive()
                } else {
                    each.motion.leave()
                    shown -= each
                }
            }
        }
    }
    LaunchedEffect(page) {
        sky?.depth = if (page == SettingsPage.INDEX) 0f else 1f
        show(page)
    }
    DisposableEffect(Unit) { onDispose { sky?.depth = 0f } }

    PredictiveBackHandler(enabled = page != SettingsPage.INDEX) { progress ->
        val index = shown.find { it.page == SettingsPage.INDEX } ?: ShownPage(SettingsPage.INDEX, 0f)
        val moving = shown.toList().associateWith { it.motion.places() } + (index to index.motion.places())
        try {
            progress.collect { event ->
                for (each in moving.keys) each.job?.cancel()
                if (index !in shown) shown += index
                for ((each, from) in moving) each.motion.follow(from, event.progress, target = if (each === index) 1f else 0f)
                sky?.depth = 1f - event.progress
            }
            onBack()
        } catch (e: CancellationException) {
            // Let go half way: back to the page.
            sky?.depth = 1f
            show(page)
            throw e
        }
    }

    Box {
        for (each in shown) {
            key(each.page) {
                // The page asked for lies over the others: it takes the touches, even on its way in.
                Box(Modifier.zIndex(if (each.page == page) 1f else 0f)) { each.motion.content(each.page) }
            }
        }
    }
}

/** The pieces of a page one under the other, like a Column, each moving as its [PageMotion] says. */
@Composable
internal fun PageMotion.PageColumn(modifier: Modifier = Modifier, spacing: Dp = 14.dp, content: @Composable () -> Unit) {
    Layout(content, modifier) { measurables, constraints ->
        val gap = spacing.roundToPx()
        val room = constraints.copy(minWidth = 0, minHeight = 0, maxHeight = Constraints.Infinity)
        val pieces = measurables.map { it.measure(room) }
        val width = (pieces.maxOfOrNull { it.width } ?: 0).coerceIn(constraints.minWidth, constraints.maxWidth)
        val height = (pieces.sumOf { it.height } + gap * (pieces.size - 1)).coerceAtLeast(constraints.minHeight)
        layout(width, height) {
            var y = 0
            pieces.forEachIndexed { i, piece ->
                piece.placeWithLayer(0, y) { place(i, width) }
                y += piece.height + gap
            }
        }
    }
}

/** The title of the index, or the way back and the title of a page. */
@Composable
internal fun PageTitle(page: SettingsPage, onBack: () -> Unit) {
    if (page == SettingsPage.INDEX) {
        Text(
            stringResource(page.title),
            style = MaterialTheme.typography.displaySmall,
            modifier = Modifier
                .padding(top = 2.dp, bottom = 4.dp)
                .semantics { heading() },
        )
        return
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 4.dp)) {
        FilledTonalIconButton(
            onClick = onBack,
            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = StaccoTheme.colors.card, contentColor = MaterialTheme.colorScheme.onSurface),
        ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back)) }
        Spacer(Modifier.width(12.dp))
        Text(stringResource(page.title), style = MaterialTheme.typography.headlineMedium, autoSize = wholeWords(MaterialTheme.typography.headlineMedium), modifier = Modifier.semantics { heading() })
    }
}

/** Who uses the app and how they work, in a line. */
@Composable
internal fun ProfileCard(data: StaccoData, work: WorkSettings, onEdit: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val name = data.profile.name.trim()
    StaccoCard(onClick = onEdit, contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(58.dp)
                    .background(Brush.linearGradient(listOf(StaccoTheme.colors.workFace.lit, StaccoTheme.colors.workFace.shade)), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(name.take(1).uppercase().ifEmpty { "S" }, style = MaterialTheme.typography.headlineMedium, color = StaccoTheme.colors.workFace.ink)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(name.ifEmpty { stringResource(R.string.settings_name) }, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis, autoSize = wholeWords(MaterialTheme.typography.titleLarge))
                Text(
                    stringResource(if (work.mode == WorkMode.SHIFTS) R.string.mode_shifts else R.string.mode_fixed) +
                        if (name.isEmpty()) " · " + stringResource(R.string.settings_name_empty).lowercase() else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
            }
            Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.settings_name), tint = scheme.onSurfaceVariant.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
internal fun IndexCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    StaccoCard(contentPadding = PaddingValues(horizontal = 10.dp, vertical = 16.dp)) {
        Text(title, style = CardTitle, modifier = Modifier.padding(start = 10.dp, bottom = 6.dp).semantics { heading() })
        content()
    }
}

/** A subject of the settings with what it is set to now: most questions end here, without opening it. */
@Composable
internal fun IndexRow(page: SettingsPage, icon: ImageVector, tint: Color, summary: String, onOpen: (SettingsPage) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(20.dp))
            .bouncyClickable(pressed = 0.98f) { onOpen(page) }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBubble(icon, tint = tint, container = tint.copy(alpha = 0.14f), size = 42.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(page.title), style = MaterialTheme.typography.titleMedium, autoSize = wholeWords(MaterialTheme.typography.titleMedium))
            Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            Icons.AutoMirrored.Rounded.ArrowForwardIos,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.size(14.dp),
        )
    }
}
