package io.github.perruzz.stacco.ui.today

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.perruzz.stacco.R
import io.github.perruzz.stacco.domain.DayPhase
import io.github.perruzz.stacco.domain.Engine
import io.github.perruzz.stacco.domain.ExitTarget
import io.github.perruzz.stacco.domain.StampSlot
import io.github.perruzz.stacco.domain.TodaySnapshot
import io.github.perruzz.stacco.domain.WhatIf
import io.github.perruzz.stacco.ui.Landing
import io.github.perruzz.stacco.ui.LocalSkyStage
import io.github.perruzz.stacco.ui.components.DayRing
import io.github.perruzz.stacco.ui.components.LAP_TURNS
import io.github.perruzz.stacco.ui.components.Pill
import io.github.perruzz.stacco.ui.components.RingHead
import io.github.perruzz.stacco.ui.components.RingMarker
import io.github.perruzz.stacco.ui.components.RingSpan
import io.github.perruzz.stacco.ui.components.RollingText
import io.github.perruzz.stacco.ui.components.Segments
import io.github.perruzz.stacco.ui.components.StampDial
import io.github.perruzz.stacco.ui.components.lapTurns
import io.github.perruzz.stacco.ui.components.lastWhile
import io.github.perruzz.stacco.ui.components.waitTurn
import io.github.perruzz.stacco.ui.scene.Play
import io.github.perruzz.stacco.ui.scene.PlayActions
import io.github.perruzz.stacco.ui.scene.PlayHint
import io.github.perruzz.stacco.ui.scene.PlayWords
import io.github.perruzz.stacco.ui.scene.Scene
import io.github.perruzz.stacco.ui.scene.ScenePorthole
import io.github.perruzz.stacco.ui.scene.accent
import io.github.perruzz.stacco.ui.scene.rememberPlay
import io.github.perruzz.stacco.ui.theme.HeroNumber
import io.github.perruzz.stacco.ui.theme.HeroUnit
import io.github.perruzz.stacco.ui.theme.Motion
import io.github.perruzz.stacco.ui.theme.StaccoTheme
import io.github.perruzz.stacco.ui.theme.SunTimes
import io.github.perruzz.stacco.ui.theme.deltaColor
import io.github.perruzz.stacco.ui.util.Fmt

/** Where a working day stands. */
internal enum class DayStage { READY, WORKING, BREAK, OVERTIME, EXTRA, DONE }

internal fun stageOf(s: TodaySnapshot): DayStage {
    val p = s.projection
    val exit = s.targetExit
    return when {
        p.phase == DayPhase.NOT_STARTED -> DayStage.READY
        p.phase == DayPhase.DONE -> DayStage.DONE
        p.phase == DayPhase.ON_BREAK -> DayStage.BREAK
        // A day off worked all the same: nothing is due, so there is no exit to wait for.
        p.required <= 0 -> DayStage.EXTRA
        exit != null && s.nowMinutes >= exit -> DayStage.OVERTIME
        else -> DayStage.WORKING
    }
}

/** The day as the ring shows it: shares of the turn from the entry to the exit. */
internal data class RingDay(
    val progress: Float,
    val breakSpan: Pair<Float, Float>?,
    /** The other exit (with the hour bank, or the standard one), when it comes first. */
    val marker: Float?,
    /** Time past the exit in turns outside the ring, an hour each; below zero what a finished day is short of. */
    val lap: Float,
)

internal fun ringOf(s: TodaySnapshot, stage: DayStage): RingDay {
    val empty = RingDay(0f, null, null, 0f)
    val entry = s.record.entry ?: return empty
    val p = s.projection
    // Once the day is over the ring measures what was due, whatever exit was aimed at.
    val end = (if (stage == DayStage.DONE) p.standardExit else s.targetExit) ?: return empty
    val result = p.result
    // In after the end of the shift: there is no way from the entry to the exit to walk.
    if (end <= entry && p.required > 0) {
        return if (result == null) empty else empty.copy(progress = (result.worked.toFloat() / result.required).coerceIn(0f, 1f), lap = lapTurns(result.delta))
    }
    val now = s.record.exit?.times(60) ?: s.nowSeconds
    // On a day off nothing is due: the ring is closed from the start and every minute goes past it.
    val length = ((end - entry) * 60f).coerceAtLeast(1f)
    fun share(seconds: Int) = ((seconds - entry * 60) / length)
    val out = s.record.breakOut
    val back = s.record.breakIn
    val span = if (out != null && out * 60 < now) {
        share(out * 60).coerceIn(0f, 1f) to (if (back != null && back * 60 <= now) share(back * 60) else share(now)).coerceIn(0f, 1f)
    } else {
        null
    }
    val other = if (s.data.notifications.exitTarget == ExitTarget.STANDARD) p.bankExit else p.standardExit
    return RingDay(
        // A finished day closes the ring when it closes the bank's account, as on the calendar: the
        // rounding of the stamps and a shift begun early make the exit alone say something else.
        progress = (if (result != null) 1f + minOf(0, result.delta) * 60f / length else share(now)).coerceIn(0f, 1f),
        breakSpan = span?.takeIf { it.second > it.first },
        marker = other?.takeIf { stage != DayStage.DONE && it in (entry + 1) until end }?.let { share(it * 60) },
        lap = when {
            result != null -> lapTurns(result.delta)
            s.recovering -> 0f
            else -> ((now - end * 60) / 3600f).coerceIn(0f, LAP_TURNS)
        },
    )
}

/** What the screen says above the dial. */
private sealed interface Says {
    /** Words: a greeting before the day starts and once it is over. */
    data class Words(val title: String, val sub: String?) : Says

    /** A number with its line above and below; [kind] tells one thing said from another. */
    data class Number(
        val kind: Any,
        val label: String,
        val number: String,
        val sub: String?,
        val smallFrom: Int = Int.MAX_VALUE,
        val countingDown: Boolean = false,
        val color: Color = Color.Unspecified,
    ) : Says
}

/** The seconds, set smaller than the rest of a countdown. */
private fun secondsOf(countdown: String) = countdown.lastIndexOf(' ') + 1

@Composable
private fun sayFor(s: TodaySnapshot, stage: DayStage, whatIf: WhatIf?): Says {
    val p = s.projection
    val exit = s.targetExit
    if (whatIf != null) {
        val at = Fmt.time(whatIf.minutes)
        when {
            whatIf.delta != null -> return Says.Number(
                kind = StampSlot.EXIT,
                label = stringResource(R.string.preview_exit, at),
                number = Fmt.duration(whatIf.delta, signed = true),
                sub = stringResource(R.string.preview_exit_bank),
                color = deltaColor(whatIf.delta),
            )
            whatIf.returnFrom != null -> return Says.Number(StampSlot.BREAK_OUT, stringResource(R.string.preview_break_out, at), Fmt.time(whatIf.returnFrom), null)
            whatIf.exit != null -> return Says.Number(
                kind = whatIf.slot,
                label = stringResource(if (whatIf.slot == StampSlot.ENTRY) R.string.preview_entry else R.string.preview_break_in, at),
                number = Fmt.timeDay(whatIf.exit),
                sub = null,
            )
        }
    }
    val name = s.data.profile.name.trim()
    @Composable
    fun toName(words: Int) = stringResource(words).let { if (name.isEmpty()) it else stringResource(R.string.greeting_with_name, it, name) }
    return when (stage) {
        DayStage.READY -> Says.Words(toName(greetingFor(s.nowMinutes / 60)), readyLine(s))
        DayStage.WORKING -> {
            val left = Fmt.countdownUnits(s.secondsTo(exit ?: s.nowMinutes))
            Says.Number(
                kind = stage,
                label = stringResource(if (p.isShift) R.string.hero_shift_left else R.string.hero_left),
                number = left,
                sub = stringResource(R.string.hero_at, Fmt.timeDay(exit)),
                smallFrom = secondsOf(left),
                countingDown = true,
            )
        }
        DayStage.BREAK -> {
            val since = Fmt.countdownUnits(s.nowSeconds - (s.record.breakOut ?: s.nowMinutes) * 60)
            val from = p.earliestReturn
            Says.Number(
                kind = stage,
                label = stringResource(R.string.hero_break),
                number = since,
                sub = if (from != null && s.nowMinutes < from) {
                    stringResource(R.string.hero_return_from, Fmt.time(from))
                } else {
                    exit?.let { stringResource(R.string.hero_return_now, Fmt.timeDay(it)) }
                },
                smallFrom = secondsOf(since),
            )
        }
        DayStage.OVERTIME -> {
            val over = "+" + Fmt.countdownUnits(-s.secondsTo(exit ?: s.nowMinutes))
            Says.Number(
                kind = stage,
                label = stringResource(R.string.hero_overtime),
                number = over,
                sub = stringResource(R.string.hero_overtime_since, Fmt.time(exit)),
                smallFrom = secondsOf(over),
            )
        }
        DayStage.EXTRA -> {
            val pause = p.breakInfo.deducted * 60
            val worked = Fmt.countdownUnits((s.nowSeconds - (s.record.entry ?: 0) * 60 - pause).coerceAtLeast(0))
            Says.Number(stage, stringResource(R.string.hero_extra), worked, stringResource(R.string.hero_extra_sub), smallFrom = secondsOf(worked))
        }
        DayStage.DONE -> {
            val left = s.record.exit ?: s.nowMinutes
            val farewell = when (Math.floorMod(left, 1440) / 60) {
                in 5..15 -> R.string.farewell_day
                in 16..21 -> R.string.farewell_evening
                else -> R.string.farewell_night
            }
            Says.Words(toName(farewell), stringResource(R.string.farewell_since, Fmt.time(left)))
        }
    }
}

internal fun greetingFor(hour: Int): Int = when (Math.floorMod(hour, 24)) {
    in 5..11 -> R.string.greeting_morning
    in 12..17 -> R.string.greeting_afternoon
    in 18..22 -> R.string.greeting_evening
    else -> R.string.greeting_night
}

/** Under the greeting: the shift of the day and when it starts, or the exit of who clocks in now. */
@Composable
private fun readyLine(s: TodaySnapshot): String {
    val p = s.projection
    val start = p.plannedStart
    val end = p.plannedEnd
    val shift = s.shift
    if (shift != null && start != null && end != null) {
        val state = when {
            s.nowMinutes < start -> stringResource(R.string.ready_shift_in, Fmt.duration(start - s.nowMinutes))
            s.nowMinutes < end -> stringResource(R.string.ready_shift_running, Fmt.duration(end - s.nowMinutes))
            else -> stringResource(R.string.ready_shift_over)
        }
        return "${stringResource(R.string.ready_shift, shift.name)} · ${Fmt.time(start)} → ${Fmt.timeDay(end)}\n$state"
    }
    // The same calculation as the stamp: a permit, a short day and the rounding included.
    val exit = remember(s.data, s.date, s.nowMinutes) { Engine.whatIf(s, StampSlot.ENTRY, s.nowMinutes).exit }
    return if (exit != null) stringResource(R.string.hero_preview, Fmt.timeDay(exit)) else stringResource(R.string.hero_extra_sub)
}

/**
 * The top of Today on a working day: what matters now in big figures on the sky and, under it,
 * the one instrument of the app. Its ring is the day, with the sun walking from the entry to the
 * exit; inside, the dial that stamps. Turning the dial shows what a stamp at that time would mean.
 */
@Composable
internal fun WorkingHero(
    s: TodaySnapshot,
    sun: SunTimes,
    onStamp: (StampSlot, Int) -> Boolean,
    onTarget: (ExitTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    val stage = stageOf(s)
    val slot = s.nextSlot
    var turned by remember(slot) { mutableIntStateOf(0) }
    val whatIf = if (slot != null && turned != 0) {
        remember(s.data, s.date, slot, s.nowMinutes + turned) { Engine.whatIf(s, slot, s.nowMinutes + turned) }
    } else {
        null
    }
    val says = sayFor(s, stage, whatIf)
    val sky = LocalSkyStage.current
    LaunchedEffect(turned) { sky?.turn = turned / 60f }
    DisposableEffect(Unit) { onDispose { sky?.turn = 0f } }

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val beside = maxWidth >= 600.dp
        val dial = (if (beside) maxWidth * 0.46f else maxWidth).coerceAtMost(336.dp)
        val words = @Composable { mod: Modifier -> HeroWords(says, mod) }
        val instrument = @Composable {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Instrument(s, stage, sun, dial, onStamp, onTurn = { turned = it })
                Caption(s)
                Alternative(s, onStamp)
            }
        }
        if (beside) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    words(Modifier)
                    Targets(s, stage, onTarget)
                }
                Spacer(Modifier.width(20.dp))
                instrument()
            }
        } else {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                // Room for the tallest thing it says, so that the dial never moves under the finger.
                words(Modifier.heightIn(min = 156.dp))
                Spacer(Modifier.height(10.dp))
                instrument()
                Targets(s, stage, onTarget)
            }
        }
    }
}

@Composable
private fun HeroWords(says: Says, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        AnimatedContent(
            targetState = says,
            contentKey = { it is Says.Words },
            transitionSpec = {
                (fadeIn(tween(420, delayMillis = 90)) + scaleIn(spring(dampingRatio = 0.8f, stiffness = 260f), initialScale = 0.9f)) togetherWith
                    (fadeOut(tween(170)) + scaleOut(tween(220), targetScale = 1.06f)) using SizeTransform(clip = false)
            },
            contentAlignment = Alignment.Center,
            label = "hero-says",
        ) { shown ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                when (shown) {
                    is Says.Words -> {
                        Text(
                            shown.title,
                            style = MaterialTheme.typography.headlineLarge,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.semantics { heading() },
                        )
                        if (shown.sub != null) {
                            Spacer(Modifier.height(8.dp))
                            Text(shown.sub, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        }
                    }
                    is Says.Number -> {
                        val ink by animateColorAsState(if (shown.color == Color.Unspecified) scheme.onSurface else shown.color, tween(260), label = "hero-ink")
                        Line(shown.kind, shown.label, MaterialTheme.typography.titleMedium)
                        RollingText(
                            shown.number,
                            style = HeroNumber,
                            unitStyle = HeroUnit,
                            unitColor = if (shown.color == Color.Unspecified) scheme.onSurfaceVariant else ink,
                            color = ink,
                            smallFrom = shown.smallFrom,
                            countingDown = shown.countingDown,
                            rollIn = true,
                        )
                        Line(shown.kind, shown.sub.orEmpty(), MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}

/** A line of the hero: it only moves when it says something else, not when its time ticks. */
@Composable
private fun Line(kind: Any, text: String, style: androidx.compose.ui.text.TextStyle) {
    AnimatedContent(
        targetState = kind to text,
        contentKey = { it.first },
        transitionSpec = {
            (fadeIn(tween(260, delayMillis = 60)) + slideInVertically(tween(320)) { it / 2 }) togetherWith fadeOut(tween(120)) using SizeTransform(clip = false)
        },
        contentAlignment = Alignment.Center,
        label = "hero-line",
    ) { (_, shown) ->
        Text(shown, style = style, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
private fun Instrument(s: TodaySnapshot, stage: DayStage, sun: SunTimes, size: Dp, onStamp: (StampSlot, Int) -> Boolean, onTurn: (Int) -> Unit) {
    val c = StaccoTheme.colors
    val dark = StaccoTheme.dark
    val sky = LocalSkyStage.current
    val ring = ringOf(s, stage)
    val night = sun.isNight((s.nowMinutes % 1440) / 60f)
    // Not with stamps that do not add up: that day is still to be put right.
    val closed = stage == DayStage.DONE && ring.progress >= 0.999f && s.projection.result != null
    val leaf = remember { Animatable(if (closed) 1f else 0f) }
    LaunchedEffect(closed) {
        if (closed) {
            // The ring closes first, then the leaf comes out of it.
            if (leaf.value < 1f) waitTurn(700)
            leaf.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 170f))
        } else {
            leaf.animateTo(0f, tween(200))
        }
    }
    // The trail of light behind the sun: it gets brighter towards it.
    val trail = when (stage) {
        DayStage.OVERTIME -> listOf(if (dark) Color(0xFF2AA67B) else Color(0xFF17805C), c.gold)
        else -> if (dark) listOf(Color(0xFF1E8F69), Color(0xFF8FEDC4)) else listOf(Color(0xFF0E6E50), Color(0xFF4CC595))
    }
    // It turns to gold, and back, in the time the sun takes to get there.
    val tail by animateColorAsState(trail.first(), tween(700), label = "trail-start")
    val tip by animateColorAsState(trail.last(), tween(700), label = "trail-end")
    val inset = with(LocalDensity.current) { 15.dp.toPx() }
    DayRing(
        progress = ring.progress,
        colors = listOf(tail, tip),
        trackColor = c.groove,
        thickness = 10.dp,
        inset = 15.dp,
        flowing = stage == DayStage.WORKING || stage == DayStage.OVERTIME,
        glowColor = if (stage == DayStage.BREAK) c.lunch else c.sun,
        markers = ring.marker?.let { listOf(RingMarker(it, c.gold)) }.orEmpty(),
        spans = ring.breakSpan?.let { (from, to) -> listOf(RingSpan(from, to, c.lunch)) }.orEmpty(),
        head = when (stage) {
            DayStage.READY, DayStage.EXTRA, DayStage.DONE -> RingHead.NONE
            DayStage.BREAK -> RingHead.DOT
            else -> if (night) RingHead.MOON else RingHead.SUN
        },
        lap = ring.lap,
        leaf = { leaf.value },
        modifier = Modifier
            .size(size)
            .onGloballyPositioned { place ->
                val box = place.boundsInRoot()
                sky?.ring = box
                Landing.ring = Landing.Ring(box.center, radius = box.width / 2f - inset)
            },
    ) {
        AnimatedContent(
            targetState = s.nextSlot,
            transitionSpec = {
                if (targetState == null || initialState == null) {
                    // The bezel comes off when the day is over, and back on if the exit is undone.
                    (fadeIn(tween(500, delayMillis = 260)) + scaleIn(spring(dampingRatio = 0.7f, stiffness = 160f), initialScale = 0.72f)) togetherWith
                        (fadeOut(tween(380)) + scaleOut(tween(520, easing = Motion.Travel), targetScale = 1.12f))
                } else {
                    fadeIn(tween(300, delayMillis = 220)) togetherWith fadeOut(tween(300, delayMillis = 220))
                }
            },
            contentAlignment = Alignment.Center,
            label = "dial-slot",
        ) { slot ->
            val current = slot == s.nextSlot
            val then = lastWhile(current, stage)
            if (slot == null) {
                DoneCenter(lastWhile(current, s), Modifier.size(size))
            } else {
                val lunch = slot == StampSlot.BREAK_OUT || slot == StampSlot.BREAK_IN
                StampDial(
                    actionLabel = stringResource(slot.action),
                    icon = slot.icon,
                    nowSeconds = s.nowSeconds,
                    nowLabel = stringResource(R.string.dial_now),
                    face = when {
                        lunch -> c.breakFace
                        then == DayStage.OVERTIME -> c.goFace
                        else -> c.workFace
                    },
                    size = size,
                    inset = 27.dp,
                    inviting = then == DayStage.READY || then == DayStage.OVERTIME,
                    onTurn = onTurn,
                    onStamp = { minutes -> onStamp(slot, minutes) },
                )
            }
        }
    }
}

/** Inside the closed ring: what was worked and what it brought. */
@Composable
private fun DoneCenter(s: TodaySnapshot, modifier: Modifier = Modifier) {
    val result = s.projection.result
    Column(modifier.padding(48.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(stringResource(R.string.hero_done), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (result != null) {
            RollingText(Fmt.duration(result.worked), style = HeroNumber.copy(fontSize = 64.sp, lineHeight = 70.sp), unitStyle = HeroUnit, unitColor = MaterialTheme.colorScheme.onSurfaceVariant, rollIn = true)
            Spacer(Modifier.height(6.dp))
            Pill(
                text = stringResource(R.string.hero_delta, Fmt.duration(result.delta, signed = true)),
                color = deltaColor(result.delta).copy(alpha = 0.15f),
                contentColor = deltaColor(result.delta),
            )
        } else {
            Spacer(Modifier.height(10.dp))
            Pill(
                text = stringResource(R.string.calc_issue_order_short),
                icon = Icons.Rounded.Warning,
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}

/** Under the dial: how it works, for who is new to it, then a word at the day's turning points. */
@Composable
private fun Caption(s: TodaySnapshot) {
    val newcomer = remember(s.data) { s.data.days.values.count { it.hasStamps } < 6 }
    val text = when {
        s.nextSlot == null -> null
        newcomer -> stringResource(R.string.dial_hint)
        else -> momentOf(s)?.let { stringResource(it.text) }
    }
    AnimatedVisibility(text != null, enter = fadeIn(tween(400)) + expandVertically(Motion.gentle()), exit = fadeOut(tween(160)) + shrinkVertically(Motion.gentle())) {
        AnimatedContent(
            lastWhile(text != null, text).orEmpty(),
            transitionSpec = { fadeIn(tween(300, delayMillis = 80)) togetherWith fadeOut(tween(120)) using SizeTransform(clip = false) },
            contentAlignment = Alignment.TopCenter,
            label = "caption",
        ) { shown ->
            Text(
                shown,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(top = 12.dp)
                    .widthIn(max = 340.dp),
            )
        }
    }
}

/** The stamp of the other path: out without a break, or a break when none was planned. */
@Composable
private fun Alternative(s: TodaySnapshot, onStamp: (StampSlot, Int) -> Boolean) {
    val alternative = s.alternativeSlot
    AnimatedVisibility(alternative != null, enter = fadeIn() + expandVertically(Motion.gentle()), exit = fadeOut() + shrinkVertically(Motion.gentle())) {
        val alt = lastWhile(alternative != null, alternative) ?: StampSlot.EXIT
        TextButton(onClick = { if (alt == alternative) onStamp(alt, s.nowMinutes) }, modifier = Modifier.padding(top = 4.dp)) {
            Icon(alt.icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(if (alt == StampSlot.EXIT) R.string.stamp_skip_break else R.string.stamp_break_out))
        }
    }
}

/** Which exit the countdown aims at: the standard one or the one the hour bank allows. */
@Composable
private fun Targets(s: TodaySnapshot, stage: DayStage, onTarget: (ExitTarget) -> Unit) {
    val bank = s.projection.bankExit
    val standard = s.projection.standardExit
    val visible = stage in setOf(DayStage.WORKING, DayStage.BREAK, DayStage.OVERTIME) && bank != null && standard != null && bank != standard
    AnimatedVisibility(visible, enter = fadeIn() + expandVertically(Motion.gentle()), exit = fadeOut() + shrinkVertically(Motion.gentle())) {
        val (standardAt, bankAt) = lastWhile(visible, standard to bank)
        val early = (bankAt ?: 0) < (standardAt ?: 0)
        Segments(
            options = listOf(ExitTarget.STANDARD, ExitTarget.BANK),
            selected = s.data.notifications.exitTarget,
            onSelect = onTarget,
            modifier = Modifier
                .padding(top = 16.dp)
                .widthIn(max = 420.dp),
        ) { target ->
            when (target) {
                ExitTarget.STANDARD -> "${stringResource(R.string.target_standard)} · ${Fmt.timeDay(standardAt)}"
                ExitTarget.BANK -> "${stringResource(if (early) R.string.target_bank else R.string.target_recover)} · ${Fmt.timeDay(bankAt)}"
            }
        }
    }
}

/**
 * The top of Today on a day without stamps: a place to be, instead of an instrument. And, for who holds a
 * finger on it, to play in.
 */
@Composable
internal fun RestingHero(scene: Scene, title: String, body: String, hour: Float, sun: SunTimes, modifier: Modifier = Modifier, actions: @Composable () -> Unit) {
    val sky = LocalSkyStage.current
    val play = rememberPlay(scene)
    val light = scene.accent(StaccoTheme.colors).let { if (StaccoTheme.dark) it else lerp(it, Color.White, 0.5f) }
    val gold = StaccoTheme.colors.gold
    LaunchedEffect(play.phase) {
        // The light of the window goes over the whole page as a game begins, and when it was the best one.
        if (play.phase == Play.Phase.READY) sky?.light(light) else if (play.phase == Play.Phase.OVER && play.record) sky?.light(gold)
    }
    DisposableEffect(play.playing) {
        sky?.playing = play.playing
        onDispose { sky?.playing = false }
    }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val beside = maxWidth >= 600.dp
        val size = (if (beside) maxWidth * 0.44f else maxWidth * 0.86f).coerceAtMost(312.dp)
        val words = @Composable { mod: Modifier ->
            PlayWords(play, mod) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(title, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
                    Spacer(Modifier.height(8.dp))
                    PlayHint(play) {
                        Text(body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 380.dp))
                    }
                }
            }
        }
        // All of it in sight, with some room around, wherever the page was.
        val view = remember { BringIntoViewRequester() }
        val below = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val room = with(LocalDensity.current) { size.toPx().let { side -> Rect(-side * 0.08f, -side * 0.08f, side * 1.08f, side * 1.08f + below.toPx()) } }
        LaunchedEffect(play.playing) { if (play.playing) view.bringIntoView(room) }
        val porthole = @Composable {
            ScenePorthole(
                scene,
                hour,
                sun,
                Modifier.size(size).bringIntoViewRequester(view).onGloballyPositioned { place ->
                    val box = place.boundsInRoot()
                    sky?.ring = box
                    Landing.ring = Landing.Ring(box.center, radius = box.width / 2f)
                },
                play,
            )
        }
        if (beside) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    words(Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    PlayActions(play, Modifier.fillMaxWidth(), actions)
                }
                Spacer(Modifier.width(20.dp))
                porthole()
            }
        } else {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                words(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 22.dp))
                porthole()
                Spacer(Modifier.height(14.dp))
                PlayActions(play, Modifier.fillMaxWidth(), actions)
            }
        }
    }
}
