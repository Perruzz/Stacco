package io.github.perruzz.stacco.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import io.github.perruzz.stacco.ui.theme.Motion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** What Today and the sky behind it have to tell each other: where the dial is and the light of a stamp. */
@Stable
class SkyStage(private val scope: CoroutineScope) {
    /** The day's ring on the screen, in the coordinates of the window. */
    var ring by mutableStateOf(Rect.Zero)
    val center: Offset get() = if (ring == Rect.Zero) Offset.Unspecified else ring.center

    /** Hours the dial is turned by: the light behind it moves along. */
    var turn by mutableFloatStateOf(0f)

    /** From 0 to 1, how far into a page of the settings: the landscape goes on a little with it. */
    var depth by mutableFloatStateOf(0f)

    /** Someone plays with the scene of a day off: whatever is around it makes room. */
    var playing by mutableStateOf(false)

    internal val pulse = Animatable(0f)
    internal var pulseColor by mutableStateOf(Color.White)

    /** A stamp lights up the sky, from the dial outwards. The light goes all the way, whatever becomes of who asked for it. */
    fun light(color: Color) {
        scope.launch {
            pulseColor = color
            pulse.snapTo(0.001f)
            pulse.animateTo(1f, tween(1250, easing = Motion.Arrive))
            pulse.snapTo(0f)
        }
    }
}

val LocalSkyStage = staticCompositionLocalOf<SkyStage?> { null }

/**
 * Where the first screen draws its ring, in pixels of the window: the mark of the splash screen
 * flies there and turns into it (see MainActivity).
 */
object Landing {
    class Ring(val center: Offset, val radius: Float)

    var ring: Ring? = null
}
