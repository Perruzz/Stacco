package io.github.perruzz.stacco.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.perruzz.stacco.R
import io.github.perruzz.stacco.domain.DayType
import io.github.perruzz.stacco.domain.StampSlot
import io.github.perruzz.stacco.ui.bank.BankScreen
import io.github.perruzz.stacco.ui.bank.vacationHours
import io.github.perruzz.stacco.ui.calendar.CalendarScreen
import io.github.perruzz.stacco.ui.components.LeafBurst
import io.github.perruzz.stacco.ui.components.ProvideAmbientClock
import io.github.perruzz.stacco.ui.components.SkyBackground
import io.github.perruzz.stacco.ui.components.SkyPulse
import io.github.perruzz.stacco.ui.oncall.OnCallIcon
import io.github.perruzz.stacco.ui.settings.SettingsScreen
import io.github.perruzz.stacco.ui.theme.Motion
import io.github.perruzz.stacco.ui.theme.StaccoTheme
import io.github.perruzz.stacco.ui.theme.SunTimes
import io.github.perruzz.stacco.ui.theme.skyAt
import io.github.perruzz.stacco.ui.theme.sunTimes
import io.github.perruzz.stacco.ui.theme.tinted
import io.github.perruzz.stacco.ui.today.AutoTypeIcon
import io.github.perruzz.stacco.ui.today.TodayScreen
import io.github.perruzz.stacco.ui.today.icon
import io.github.perruzz.stacco.ui.today.label
import io.github.perruzz.stacco.ui.today.stampedMessage
import io.github.perruzz.stacco.ui.util.Fmt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.ZoneId

data class ToastData(
    val id: Long,
    val icon: ImageVector,
    val message: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
)

@Stable
class ToastState {
    var current by mutableStateOf<ToastData?>(null)
        internal set

    fun show(icon: ImageVector, message: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
        current = ToastData(System.nanoTime(), icon, message, actionLabel, onAction)
    }

    fun dismiss() {
        current = null
    }
}

/** How much further along the landscape a page of the settings is, in tabs. */
private const val PAGE_PAN = 0.7f

/** How many hours of light go by while the app opens. */
private const val INTRO_HOURS = 5f

@Composable
fun MainShell(viewModel: MainViewModel) {
    var tab by rememberSaveable { mutableStateOf(MainTab.TODAY) }
    BackHandler(enabled = tab != MainTab.TODAY) { tab = MainTab.TODAY }
    val toast = remember { ToastState() }
    val sky = remember { SkyStage() }
    var leaves by remember { mutableIntStateOf(0) }
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val c = StaccoTheme.colors
    val dayShare by viewModel.dayShare.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.Stamped -> {
                    toast.show(
                        icon = event.slot.icon,
                        message = resources.getString(event.slot.stampedMessage, Fmt.time(event.minutes)),
                        actionLabel = resources.getString(R.string.action_undo),
                        onAction = { viewModel.undoStamp(event.date, event.previous) },
                    )
                    scope.launch {
                        sky.light(
                            when (event.slot) {
                                StampSlot.BREAK_OUT -> c.lunch
                                StampSlot.EXIT -> c.gold
                                else -> c.sun
                            },
                        )
                    }
                    if (event.slot == StampSlot.EXIT) leaves++
                }
                // The dial has turned into the day's result: a word only when it is not in sight. The
                // toast of the exit, with its undo, stays up.
                is UiEvent.DayCompleted -> if (tab != MainTab.TODAY) {
                    toast.show(
                        icon = Icons.Rounded.CheckCircle,
                        message = resources.getString(R.string.toast_day_done, Fmt.duration(event.worked), Fmt.duration(event.delta, signed = true)),
                    )
                }
                is UiEvent.Info -> toast.show(Icons.Rounded.CheckCircle, resources.getString(event.message))
                is UiEvent.DaysMarked -> {
                    val type = event.type
                    val base = if (type == null) {
                        resources.getQuantityString(R.plurals.days_reset, event.count, event.count)
                    } else {
                        resources.getQuantityString(R.plurals.days_marked, event.count, resources.getString(type.label), event.count)
                    }
                    val touchedVacation = type == DayType.VACATION || event.previous.values.any { it?.type == DayType.VACATION }
                    val left = event.vacationLeft
                    toast.show(
                        icon = type?.icon ?: AutoTypeIcon,
                        message = if (touchedVacation && left != null) {
                            resources.getString(R.string.days_marked_vacation_left, base, vacationHours(left))
                        } else {
                            base
                        },
                        actionLabel = resources.getString(R.string.action_undo),
                        onAction = { viewModel.restoreDays(event.previous) },
                    )
                }
                is UiEvent.OnCallMarked -> toast.show(
                    icon = OnCallIcon,
                    message = resources.getQuantityString(if (event.on) R.plurals.on_call_marked else R.plurals.on_call_unmarked, event.count, event.count),
                    actionLabel = resources.getString(R.string.action_undo),
                    onAction = { viewModel.restoreDays(event.previous) },
                )
                is UiEvent.InterventionStopped -> {
                    val id = event.id
                    toast.show(
                        icon = OnCallIcon,
                        message = resources.getString(R.string.intervention_done_toast, Fmt.duration(event.real), Fmt.duration(event.credited)),
                        actionLabel = if (id != null) resources.getString(R.string.action_undo) else null,
                        onAction = if (id != null) ({ viewModel.resumeIntervention(event.date, id) }) else null,
                    )
                }
            }
        }
    }

    ProvideAmbientClock {
        CompositionLocalProvider(LocalSkyStage provides sky) {
            Box(Modifier.fillMaxSize()) {
                val minutes by viewModel.clockMinutes.collectAsStateWithLifecycle()
                val date by viewModel.currentDate.collectAsStateWithLifecycle()
                val sun = remember(date) { sunTimes(date, ZoneId.systemDefault()) }
                val hour = minutes / 60f
                ShellSky(hour, sun, tab, sky)
                AnimatedContent(
                    targetState = tab,
                    // In landscape the navigation buttons (Android 8–9, three-button navigation) and the
                    // camera cutout sit on a side: the screens keep clear of them, the background does not.
                    modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                    transitionSpec = {
                        val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                        (fadeIn(tween(300, delayMillis = 60)) + slideInHorizontally(spring(dampingRatio = 0.86f, stiffness = 340f)) { dir * it / 6 }) togetherWith
                            (fadeOut(tween(130)) + slideOutHorizontally(tween(240, easing = Motion.Arrive)) { -dir * it / 9 })
                    },
                    label = "tabs",
                ) { current ->
                    when (current) {
                        MainTab.TODAY -> TodayScreen(viewModel, onOpenTab = { tab = it })
                        MainTab.CALENDAR -> CalendarScreen(viewModel)
                        MainTab.BANK -> BankScreen(viewModel)
                        MainTab.SETTINGS -> SettingsScreen(viewModel)
                    }
                }
                StatusBarScrim(hour, sun, Modifier.align(Alignment.TopCenter))
                LeafBurst(trigger = leaves, origin = { sky.center })
                // With a game on, the bar goes down and leaves it the whole screen.
                val away = animateFloatAsState(if (sky.playing) 1f else 0f, spring(dampingRatio = 0.9f, stiffness = 240f), label = "bar-away")
                BottomScrim(Modifier.align(Alignment.BottomCenter).graphicsLayer { alpha = (1f - away.value).coerceIn(0f, 1f) })
                ToastHost(
                    state = toast,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 90.dp, start = 16.dp, end = 16.dp),
                )
                StaccoNavBar(
                    selected = tab,
                    onSelect = { tab = it },
                    dayShare = dayShare,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .graphicsLayer { translationY = away.value * size.height * 1.5f },
                )
            }
        }
    }
}

/**
 * The sky behind the four tabs: one landscape, seen a little further along at each of them. As the
 * app opens, the last hours of light go by in a moment.
 */
@Composable
private fun ShellSky(hour: Float, sun: SunTimes, tab: MainTab, sky: SkyStage) {
    var opened by rememberSaveable { mutableStateOf(false) }
    val intro = remember { Animatable(if (opened) 1f else 0f) }
    LaunchedEffect(Unit) {
        intro.animateTo(1f, tween(1900, easing = Motion.Travel))
        opened = true
    }
    val today = tab == MainTab.TODAY
    val pan = animateFloatAsState(tab.ordinal + sky.depth * PAGE_PAN, spring(dampingRatio = 0.95f, stiffness = 90f), label = "sky-pan")
    val reach = animateFloatAsState(if (today) 0.86f else 0.58f, spring(dampingRatio = 1f, stiffness = 120f), label = "sky-reach")
    val hills = animateFloatAsState(if (today) 1f else 0f, spring(dampingRatio = 1f, stiffness = 120f), label = "sky-hills")
    val turn = animateFloatAsState(sky.turn, spring(dampingRatio = 0.95f, stiffness = 120f), label = "sky-turn")
    SkyBackground(
        hour = { hour - (1f - intro.value) * INTRO_HOURS + turn.value },
        sun = sun,
        reach = { reach.value },
        hills = { hills.value },
        pan = { pan.value },
        alive = today,
        pulse = SkyPulse(center = { sky.center }, progress = { sky.pulse.value }, color = sky.pulseColor),
    )
}

/** Content scrolls under a soft fade in the colour of the sky instead of colliding with the status bar icons. */
@Composable
private fun StatusBarScrim(hour: Float, sun: SunTimes, modifier: Modifier = Modifier) {
    val dark = StaccoTheme.dark
    val tint = StaccoTheme.skyTint
    val color = remember(hour, sun, dark, tint) { skyAt(hour, sun, dark).let { if (tint.isSpecified) it.tinted(tint, 0.55f) else it }.top }
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val shown = remember { Animatable(0f) }
    // Not while the light of the opening goes by: the colour is that of its end.
    LaunchedEffect(Unit) { shown.animateTo(1f, tween(500, delayMillis = 1500)) }
    Box(
        modifier
            .fillMaxWidth()
            .height(top + 14.dp)
            .graphicsLayer { alpha = shown.value }
            .background(
                Brush.verticalGradient(
                    0f to color.copy(alpha = 0.92f),
                    0.62f to color.copy(alpha = 0.72f),
                    1f to color.copy(alpha = 0f),
                ),
            ),
    )
}

/** The page fades out behind the navigation bar, instead of showing through around it. */
@Composable
private fun BottomScrim(modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.background
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Box(
        modifier
            .fillMaxWidth()
            .height(bottom + 112.dp)
            .background(
                Brush.verticalGradient(
                    0f to color.copy(alpha = 0f),
                    0.45f to color.copy(alpha = 0.72f),
                    0.8f to color.copy(alpha = 0.96f),
                    1f to color,
                ),
            ),
    )
}

private const val TOAST_MILLIS = 4_200L

@Composable
private fun ToastHost(state: ToastState, modifier: Modifier = Modifier) {
    val current = state.current
    // With TalkBack and similar services on, the system may ask for longer (and an action
    // like "Undo" must stay reachable): the same rule as Material snackbars.
    val accessibility = LocalAccessibilityManager.current
    LaunchedEffect(current?.id) {
        if (current != null) {
            val millis = accessibility?.calculateRecommendedTimeoutMillis(
                TOAST_MILLIS,
                containsIcons = true,
                containsText = true,
                containsControls = current.actionLabel != null,
            ) ?: TOAST_MILLIS
            delay(millis)
            if (state.current?.id == current.id) state.dismiss()
        }
    }
    AnimatedContent(
        targetState = current,
        contentKey = { it?.id },
        transitionSpec = {
            // It grows out of the navigation bar and goes back into it.
            val origin = TransformOrigin(0.5f, 1f)
            (scaleIn(spring(dampingRatio = 0.66f, stiffness = 420f), initialScale = 0.55f, transformOrigin = origin) +
                slideInVertically(spring(dampingRatio = 0.74f, stiffness = 420f)) { it } + fadeIn(tween(140))) togetherWith
                (scaleOut(tween(220), targetScale = 0.7f, transformOrigin = origin) + slideOutVertically(tween(220)) { it / 2 } + fadeOut(tween(170))) using
                SizeTransform(clip = false)
        },
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier,
        label = "toast",
    ) { data ->
        if (data != null) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                shadowElevation = 6.dp,
                // Read out as it appears, without moving the TalkBack focus away.
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            ) {
                Row(
                    Modifier.padding(start = 10.dp, end = if (data.actionLabel != null) 6.dp else 20.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val accent = MaterialTheme.colorScheme.inversePrimary
                    Box(Modifier.size(36.dp).background(accent.copy(alpha = 0.18f), CircleShape), contentAlignment = Alignment.Center) {
                        Icon(data.icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        data.message,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(vertical = 8.dp),
                    )
                    if (data.actionLabel != null && data.onAction != null) {
                        TextButton(onClick = { data.onAction.invoke(); state.dismiss() }) {
                            Text(data.actionLabel, color = accent)
                        }
                    }
                }
            }
        } else {
            Spacer(Modifier.size(0.dp))
        }
    }
}
