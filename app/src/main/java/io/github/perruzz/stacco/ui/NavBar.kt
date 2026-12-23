package io.github.perruzz.stacco.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.perruzz.stacco.R
import io.github.perruzz.stacco.ui.components.bouncyClickable
import io.github.perruzz.stacco.ui.components.pointOn
import io.github.perruzz.stacco.ui.components.rememberStretch
import io.github.perruzz.stacco.ui.theme.StaccoTheme
import kotlin.math.floor

enum class MainTab(val icon: ImageVector, val outline: ImageVector, val label: Int) {
    TODAY(Icons.Rounded.WbTwilight, Icons.Outlined.WbTwilight, R.string.tab_today),
    CALENDAR(Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, R.string.tab_calendar),
    BANK(Icons.Rounded.Savings, Icons.Outlined.Savings, R.string.tab_bank),
    SETTINGS(Icons.Rounded.Tune, Icons.Outlined.Tune, R.string.tab_settings),
}

/**
 * The floating navigation bar. One drop of colour lies under the open tab and flows to the next
 * one, its front edge ahead of the back one; the tab it reaches opens up to show its name. The
 * first tab's icon is the day itself: a small ring filled as much as the working day ([dayShare]).
 */
@Composable
internal fun StaccoNavBar(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
    dayShare: Float? = null,
) {
    val tabs = MainTab.entries
    val drop = MaterialTheme.colorScheme.primaryContainer
    val (start, end) = rememberStretch(selected.ordinal)
    // Where each tab begins and ends, written as they are placed and read as the drop is drawn.
    val lefts = remember { List(tabs.size) { mutableFloatStateOf(0f) } }
    val rights = remember { List(tabs.size) { mutableFloatStateOf(0f) } }
    fun between(edges: List<androidx.compose.runtime.State<Float>>, at: Float): Float {
        val a = floor(at).toInt().coerceIn(0, edges.lastIndex)
        val b = (a + 1).coerceAtMost(edges.lastIndex)
        // A spring going past the last tab goes on in a straight line.
        return edges[a].value + (edges[b].value - edges[a].value) * (at - a).coerceIn(0f, 1f)
    }
    // The longest name decides how much room the closed tabs leave it: with large fonts on a narrow
    // phone they step closer (48dp, still a full touch target) so that every name is whole.
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelLarge
    val names = tabs.map { stringResource(it.label) }
    val widest = with(LocalDensity.current) { remember(names, style, density, fontScale) { names.maxOf { measurer.measure(it, style, maxLines = 1).size.width }.toDp() } }
    Surface(
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = 12.dp, start = 12.dp, end = 12.dp),
        shape = CircleShape,
        color = if (StaccoTheme.dark) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 5.dp,
    ) {
        Layout(
            content = {
                tabs.forEach { tab -> NavItem(tab, tab == selected, dayShare.takeIf { tab == MainTab.TODAY }, onClick = { onSelect(tab) }) }
            },
            modifier = Modifier
                .padding(6.dp)
                .selectableGroup()
                .drawBehind {
                    val left = between(lefts, start())
                    val right = between(rights, end() - 1f)
                    drawRoundRect(drop, topLeft = Offset(left, 0f), size = Size((right - left).coerceAtLeast(size.height), size.height), cornerRadius = CornerRadius(size.height / 2f))
                },
        ) { measurables, constraints ->
            val open = NAV_ITEM + NAV_GAP + widest + NAV_END
            val small = (if (open + NAV_ITEM * (measurables.size - 1) > constraints.maxWidth.toDp()) NAV_ITEM_TIGHT else NAV_ITEM).roundToPx()
            // Whatever is left goes to the open tab: at worst its name is shortened, no tab leaves the bar.
            val room = (constraints.maxWidth - small * (measurables.size - 1)).coerceAtLeast(small)
            val items = measurables.map { it.measure(Constraints(minWidth = small, maxWidth = room)) }
            layout(items.sumOf { it.width }, items.maxOf { it.height }) {
                var x = 0
                items.forEachIndexed { i, item ->
                    item.place(x, 0)
                    lefts[i].floatValue = x.toFloat()
                    rights[i].floatValue = (x + item.width).toFloat()
                    x += item.width
                }
            }
        }
    }
}

private val NAV_ITEM = 58.dp
private val NAV_ITEM_TIGHT = 48.dp
private val NAV_GAP = 7.dp
private val NAV_END = 3.dp
private val NAV_ICON = 24.dp

@Composable
private fun NavItem(tab: MainTab, selected: Boolean, share: Float?, onClick: () -> Unit) {
    val name = stringResource(tab.label)
    val scheme = MaterialTheme.colorScheme
    val ink by animateColorAsState(if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant, label = "nav-ink")
    val open = animateFloatAsState(if (selected) 1f else 0f, spring(dampingRatio = 0.8f, stiffness = 420f), label = "nav-open")
    val bounce = remember { Animatable(1f) }
    LaunchedEffect(selected) {
        if (selected) {
            bounce.animateTo(0.82f, spring(stiffness = 1600f))
            bounce.animateTo(1f, spring(dampingRatio = 0.36f, stiffness = 460f))
        }
    }
    Layout(
        content = {
            Box(
                Modifier
                    .size(NAV_ICON)
                    .graphicsLayer {
                        scaleX = bounce.value
                        scaleY = bounce.value
                    }
                    // Once open the name is written beside it: said once, not twice.
                    .then(if (selected) Modifier else Modifier.semantics { contentDescription = name }),
                contentAlignment = Alignment.Center,
            ) {
                if (share != null) {
                    DayIcon(share, ink)
                } else {
                    Icon(tab.outline, contentDescription = null, tint = ink, modifier = Modifier.graphicsLayer { alpha = 1f - open.value.coerceIn(0f, 1f) })
                    Icon(tab.icon, contentDescription = null, tint = ink, modifier = Modifier.graphicsLayer { alpha = open.value.coerceIn(0f, 1f) })
                }
            }
            Text(
                name,
                style = MaterialTheme.typography.labelLarge,
                color = ink,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                // A hair smaller rather than "Impostazi…", with the largest fonts on the narrowest phones.
                autoSize = if (LocalDensity.current.fontScale > 1.3f) TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = MaterialTheme.typography.labelLarge.fontSize) else null,
                modifier = if (selected) Modifier else Modifier.clearAndSetSemantics { },
            )
        },
        modifier = Modifier
            .clip(CircleShape)
            .bouncyClickable(pressed = 0.9f, role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected },
    ) { (icon, label), constraints ->
        // The width of a closed tab comes from the bar.
        val small = constraints.minWidth
        val side = (small - NAV_ICON.roundToPx()) / 2
        val gap = NAV_GAP.roundToPx()
        val after = side + NAV_END.roundToPx()
        val iconP = icon.measure(Constraints())
        val labelP = label.measure(Constraints(maxWidth = (constraints.maxWidth - side - iconP.width - gap - after).coerceAtLeast(0)))
        val full = side + iconP.width + gap + labelP.width + after
        val width = (small + (full - small) * open.value).toInt().coerceAtLeast(small)
        val height = 50.dp.roundToPx()
        layout(width, height) {
            iconP.place(side, (height - iconP.height) / 2)
            labelP.placeWithLayer(side + iconP.width + gap, (height - labelP.height) / 2) {
                alpha = ((open.value - 0.35f) / 0.65f).coerceIn(0f, 1f)
            }
        }
    }
}

/** The working day so far, as an icon. */
@Composable
private fun DayIcon(share: Float, ink: Color) {
    val shown by animateFloatAsState(share, spring(dampingRatio = 0.9f, stiffness = 80f), label = "nav-day")
    val sun = StaccoTheme.colors.sun
    Canvas(Modifier.size(NAV_ICON)) {
        val stroke = 3.dp.toPx()
        val r = size.minDimension / 2f - stroke * 0.9f
        drawCircle(ink.copy(alpha = 0.22f), radius = r, style = Stroke(stroke))
        drawArc(
            ink,
            startAngle = -90f,
            sweepAngle = 360f * shown,
            useCenter = false,
            topLeft = Offset(center.x - r, center.y - r),
            size = Size(r * 2, r * 2),
            style = Stroke(stroke, cap = StrokeCap.Round),
        )
        if (shown < 0.995f) {
            val at = pointOn(center, r, shown)
            drawCircle(sun, radius = stroke * 0.95f, center = at)
        }
    }
}
