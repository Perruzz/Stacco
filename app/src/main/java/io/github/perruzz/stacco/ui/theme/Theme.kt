package io.github.perruzz.stacco.ui.theme

import android.os.Build
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.perruzz.stacco.domain.DayType

val StaccoShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(30.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

/** The wallpaper's colour the sky leans towards with dynamic colours; unspecified without them. */
private val LocalSkyTint = staticCompositionLocalOf { Color.Unspecified }

@Composable
fun StaccoTheme(
    darkTheme: Boolean,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val dynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val scheme = when {
        dynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        darkTheme -> DarkColors
        else -> LightColors
    }
    val base = if (darkTheme) DarkStaccoColors else LightStaccoColors
    // The stamp button follows the wallpaper too; breaks and "time to go" keep their own colours.
    val extra = if (dynamic) {
        base.copy(workFace = DialFace(lit = scheme.primary, shade = scheme.primary.darker(0.22f), ink = scheme.onPrimary))
    } else {
        base
    }
    CompositionLocalProvider(
        LocalStaccoColors provides extra,
        LocalDarkTheme provides darkTheme,
        LocalSkyTint provides if (dynamic) scheme.primaryContainer else Color.Unspecified,
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = StaccoTypography,
            shapes = StaccoShapes,
        ) {
            // Text drawn outside of a Surface must follow the theme too (the default is black).
            CompositionLocalProvider(LocalContentColor provides scheme.onBackground, content = content)
        }
    }
}

private val LocalDarkTheme = staticCompositionLocalOf { false }

object StaccoTheme {
    val colors: StaccoColors
        @Composable @ReadOnlyComposable get() = LocalStaccoColors.current

    /** Whether the light or the dark palette is in use. */
    val dark: Boolean
        @Composable @ReadOnlyComposable get() = LocalDarkTheme.current

    val skyTint: Color
        @Composable @ReadOnlyComposable get() = LocalSkyTint.current
}

fun Color.darker(amount: Float): Color = Color(red * (1f - amount), green * (1f - amount), blue * (1f - amount), alpha)

fun Color.lighter(amount: Float): Color =
    Color(red + (1f - red) * amount, green + (1f - green) * amount, blue + (1f - blue) * amount, alpha)

@Composable
@ReadOnlyComposable
fun shiftColor(index: Int): Color = shiftColorOf(index, StaccoTheme.dark)

@Composable
@ReadOnlyComposable
fun shiftContainer(index: Int): Color = shiftContainerOf(index, StaccoTheme.dark)

/** [shiftColor] outside a composition. */
internal fun shiftColorOf(index: Int, dark: Boolean): Color {
    val palette = if (dark) ShiftColorsDark else ShiftColorsLight
    return palette[Math.floorMod(index, palette.size)]
}

internal fun shiftContainerOf(index: Int, dark: Boolean): Color = shiftColorOf(index, dark).copy(alpha = if (dark) 0.24f else 0.18f)

/** The colour a day of [type] fills its place with, outside a composition. */
internal fun StaccoColors.containerOf(type: DayType): Color = when (type) {
    DayType.OFFICE -> officeContainer
    DayType.SMART -> smartContainer
    DayType.TRAVEL -> travelContainer
    DayType.VACATION -> vacationContainer
    DayType.SICK -> sickContainer
    DayType.HOLIDAY -> holidayContainer
}

/**
 * How things move in Stacco. Whatever changes place or size runs on springs, so it can be caught
 * and turned around at any moment; whatever fades or draws itself runs on a curve.
 */
object Motion {
    /** Things that settle: cards, pages, bars. */
    fun <T> gentle(): SpringSpec<T> = spring(dampingRatio = 0.86f, stiffness = 320f)

    /** Things that pop: badges, checks, the sun. */
    fun <T> bouncy(): SpringSpec<T> = spring(dampingRatio = 0.52f, stiffness = 420f)

    /** Things that follow the finger: thumbs, indicators. */
    fun <T> snappy(): SpringSpec<T> = spring(dampingRatio = 0.82f, stiffness = 700f)

    /** Things with weight: the day's ring, the sky. */
    fun <T> slow(): SpringSpec<T> = spring(dampingRatio = 0.92f, stiffness = 70f)

    /** Starts at once and takes its time to arrive: things that draw themselves. */
    val Arrive: Easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

    /** Leaves and arrives softly: long journeys, such as the sun along the ring. */
    val Travel: Easing = CubicBezierEasing(0.6f, 0f, 0.16f, 1f)
}

@Composable
@ReadOnlyComposable
fun DayType?.tint(): Color {
    val c = StaccoTheme.colors
    return when (this) {
        DayType.OFFICE -> c.office
        DayType.SMART -> c.smart
        DayType.TRAVEL -> c.travel
        DayType.VACATION -> c.vacation
        DayType.SICK -> c.sick
        DayType.HOLIDAY -> c.holiday
        null -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}

@Composable
@ReadOnlyComposable
fun DayType?.container(): Color =
    if (this == null) MaterialTheme.colorScheme.surfaceContainerHigh else StaccoTheme.colors.containerOf(this)

@Composable
@ReadOnlyComposable
fun deltaColor(minutes: Int): Color = when {
    minutes > 0 -> StaccoTheme.colors.positive
    minutes < 0 -> StaccoTheme.colors.negative
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}
