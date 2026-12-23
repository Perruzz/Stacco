package io.github.perruzz.stacco.ui.settings

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.perruzz.stacco.R
import io.github.perruzz.stacco.domain.StaccoData
import io.github.perruzz.stacco.domain.WorkMode
import io.github.perruzz.stacco.domain.WorkSettings
import io.github.perruzz.stacco.ui.components.IconBubble
import io.github.perruzz.stacco.ui.components.StaccoCard
import io.github.perruzz.stacco.ui.components.bouncyClickable
import io.github.perruzz.stacco.ui.theme.CardTitle
import io.github.perruzz.stacco.ui.theme.Motion
import io.github.perruzz.stacco.ui.theme.StaccoTheme
import kotlin.coroutines.cancellation.CancellationException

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

/**
 * Moves between the index and its pages: a page comes in from the right and goes back there. With
 * the back gesture the page follows the finger, and stays if the gesture is let go half way.
 */
@Composable
internal fun SettingsPages(page: SettingsPage, onBack: () -> Unit, content: @Composable (SettingsPage) -> Unit) {
    val seek = remember { SeekableTransitionState(page) }
    var dragging by remember { mutableStateOf(false) }
    PredictiveBackHandler(enabled = page != SettingsPage.INDEX) { progress ->
        try {
            progress.collect { event ->
                dragging = true
                seek.seekTo(event.progress, SettingsPage.INDEX)
            }
            onBack()
        } catch (e: CancellationException) {
            throw e
        } finally {
            dragging = false
        }
    }
    // To the page asked for, or back to it from a gesture let go.
    LaunchedEffect(page, dragging) {
        if (!dragging) seek.animateTo(page, spring(dampingRatio = 0.9f, stiffness = 420f))
    }
    rememberTransition(seek, label = "settings-page").AnimatedContent(
        transitionSpec = {
            val deeper = initialState == SettingsPage.INDEX
            if (deeper) {
                (slideInHorizontally(Motion.gentle()) { it / 3 } + fadeIn(tween(240, delayMillis = 40))) togetherWith
                    (slideOutHorizontally(tween(260)) { -it / 9 } + scaleOut(tween(260), targetScale = 0.965f) + fadeOut(tween(160)))
            } else {
                (slideInHorizontally(Motion.gentle()) { -it / 9 } + scaleIn(tween(260), initialScale = 0.965f) + fadeIn(tween(240, delayMillis = 40))) togetherWith
                    (slideOutHorizontally(tween(260)) { it / 3 } + fadeOut(tween(170)))
            }
        },
    ) { shown -> content(shown) }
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
        Text(stringResource(page.title), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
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
                Text(name.ifEmpty { stringResource(R.string.settings_name) }, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
            Text(stringResource(page.title), style = MaterialTheme.typography.titleMedium)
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
