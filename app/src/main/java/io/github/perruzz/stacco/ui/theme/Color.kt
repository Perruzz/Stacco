package io.github.perruzz.stacco.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Emerald on paper by day, mint on ink by night: green is the colour of rest. The light around it
// comes from the sky (see Sky.kt), which changes with the hour.

val LightColors = lightColorScheme(
    primary = Color(0xFF0E6E50),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFB4F1D3),
    onPrimaryContainer = Color(0xFF002117),
    inversePrimary = Color(0xFF7FDDB2),
    secondary = Color(0xFF4A6358),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD0EADC),
    onSecondaryContainer = Color(0xFF0A2018),
    tertiary = Color(0xFF2F6577),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFBDE8F7),
    onTertiaryContainer = Color(0xFF001F27),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF6F9F4),
    onBackground = Color(0xFF15201A),
    surface = Color(0xFFF6F9F4),
    onSurface = Color(0xFF15201A),
    surfaceVariant = Color(0xFFDCE6DF),
    onSurfaceVariant = Color(0xFF424E47),
    surfaceTint = Color(0xFF0E6E50),
    inverseSurface = Color(0xFF1E2923),
    inverseOnSurface = Color(0xFFEEF4EF),
    outline = Color(0xFF6E7A73),
    outlineVariant = Color(0xFFC2CDC5),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFF6F9F4),
    surfaceDim = Color(0xFFD6DCD6),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1F5F0),
    surfaceContainer = Color(0xFFEBF1EC),
    surfaceContainerHigh = Color(0xFFE5ECE6),
    surfaceContainerHighest = Color(0xFFDEE6E0),
)

val DarkColors = darkColorScheme(
    primary = Color(0xFF7FDDB2),
    onPrimary = Color(0xFF003826),
    primaryContainer = Color(0xFF0B5540),
    onPrimaryContainer = Color(0xFFB4F1D3),
    inversePrimary = Color(0xFF0E6E50),
    secondary = Color(0xFFB1CCBE),
    onSecondary = Color(0xFF1D352B),
    secondaryContainer = Color(0xFF2F463B),
    onSecondaryContainer = Color(0xFFD0EADC),
    tertiary = Color(0xFF9CD0E3),
    onTertiary = Color(0xFF033541),
    tertiaryContainer = Color(0xFF1E4C5B),
    onTertiaryContainer = Color(0xFFBDE8F7),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0A110E),
    onBackground = Color(0xFFE4EBE6),
    surface = Color(0xFF0A110E),
    onSurface = Color(0xFFE4EBE6),
    surfaceVariant = Color(0xFF3C4741),
    onSurfaceVariant = Color(0xFFB9C5BE),
    surfaceTint = Color(0xFF7FDDB2),
    inverseSurface = Color(0xFFE4EBE6),
    inverseOnSurface = Color(0xFF1E2923),
    outline = Color(0xFF87938C),
    outlineVariant = Color(0xFF3A4540),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF303B35),
    surfaceDim = Color(0xFF0A110E),
    surfaceContainerLowest = Color(0xFF060B09),
    surfaceContainerLow = Color(0xFF121A16),
    surfaceContainer = Color(0xFF17201B),
    surfaceContainerHigh = Color(0xFF202A25),
    surfaceContainerHighest = Color(0xFF2A3530),
)

/** The face of the stamp button: its gradient, from the lit side to the one in shade, and the ink on it. */
@Immutable
data class DialFace(val lit: Color, val shade: Color, val ink: Color)

/** Semantic colours that Material does not provide. */
@Immutable
data class StaccoColors(
    val positive: Color,
    val negative: Color,
    val office: Color,
    val officeContainer: Color,
    val smart: Color,
    val smartContainer: Color,
    val travel: Color,
    val travelContainer: Color,
    val vacation: Color,
    val vacationContainer: Color,
    val sick: Color,
    val sickContainer: Color,
    val holiday: Color,
    val holidayContainer: Color,
    /** On-call duty: its calendar badge, timer and recovery hours. */
    val onCall: Color,
    val onCallContainer: Color,
    val lunch: Color,
    /** The same sand, as dark as it takes to be read when a number is written in it. */
    val lunchInk: Color,
    val gold: Color,
    /** The disc that walks along the day's ring: the sun by day, the moon by night. */
    val sun: Color,
    val moon: Color,
    /** Cards are panes of frosted glass over the sky: a veil and a lit upper edge. */
    val card: Color,
    val cardEdge: Color,
    /** The groove a value runs in: ring, bars, segmented controls. */
    val groove: Color,
    /** Stamp button faces: at work, on a break, when it is time to go. */
    val workFace: DialFace,
    val breakFace: DialFace,
    val goFace: DialFace,
)

val LightStaccoColors = StaccoColors(
    positive = Color(0xFF0F7C52),
    negative = Color(0xFFBF3F36),
    office = Color(0xFF1C8A63),
    officeContainer = Color(0xFFCDEFDB),
    smart = Color(0xFF33709F),
    smartContainer = Color(0xFFD5E7F8),
    travel = Color(0xFF647E10),
    travelContainer = Color(0xFFE6F1C0),
    vacation = Color(0xFFA8691A),
    vacationContainer = Color(0xFFFBE4C1),
    sick = Color(0xFFAE4F63),
    sickContainer = Color(0xFFF8DCE2),
    holiday = Color(0xFF6E5BAA),
    holidayContainer = Color(0xFFE7E1F9),
    onCall = Color(0xFF0E7584),
    onCallContainer = Color(0xFFCDEEF2),
    lunch = Color(0xFFD0954A),
    lunchInk = Color(0xFF966018),
    gold = Color(0xFFEDB53A),
    sun = Color(0xFFFFC443),
    moon = Color(0xFF8E9DD6),
    card = Color(0xD1FFFFFF),
    cardEdge = Color(0xF2FFFFFF),
    groove = Color(0x1F2B4A3C),
    workFace = DialFace(Color(0xFF1C8562), Color(0xFF0A5640), Color(0xFFFFFFFF)),
    breakFace = DialFace(Color(0xFFEBBB78), Color(0xFFCE914A), Color(0xFF2B1D07)),
    goFace = DialFace(Color(0xFFFFD672), Color(0xFFF2AC33), Color(0xFF3A2600)),
)

val DarkStaccoColors = StaccoColors(
    positive = Color(0xFF7FDDA9),
    negative = Color(0xFFFF9A8F),
    office = Color(0xFF74D3A4),
    officeContainer = Color(0xFF1B4A37),
    smart = Color(0xFF9CC9F0),
    smartContainer = Color(0xFF1D3B56),
    travel = Color(0xFFC6DD7A),
    travelContainer = Color(0xFF3B4A10),
    vacation = Color(0xFFF5C27A),
    vacationContainer = Color(0xFF523A12),
    sick = Color(0xFFF2A9B8),
    sickContainer = Color(0xFF55232F),
    holiday = Color(0xFFC6BAF5),
    holidayContainer = Color(0xFF393062),
    onCall = Color(0xFF7FD4E2),
    onCallContainer = Color(0xFF13434B),
    lunch = Color(0xFFE7BE83),
    lunchInk = Color(0xFFE7BE83),
    gold = Color(0xFFF5C957),
    sun = Color(0xFFFFD36B),
    moon = Color(0xFFE3E9FF),
    card = Color(0x12FFFFFF),
    cardEdge = Color(0x24FFFFFF),
    groove = Color(0x1CFFFFFF),
    workFace = DialFace(Color(0xFF17835F), Color(0xFF094E39), Color(0xFFFFFFFF)),
    breakFace = DialFace(Color(0xFF936021), Color(0xFF643C10), Color(0xFFFFEBCB)),
    goFace = DialFace(Color(0xFFFFD672), Color(0xFFE79E28), Color(0xFF3A2600)),
)

val LocalStaccoColors = staticCompositionLocalOf { LightStaccoColors }

/** Colours a shift can take (light, dark). Index is stored in [io.github.perruzz.stacco.domain.ShiftTemplate.color]. */
val ShiftColorsLight = listOf(
    Color(0xFFC98A1C), // sunrise amber
    Color(0xFFD0603C), // afternoon coral
    Color(0xFF4A5AA8), // night indigo
    Color(0xFF2A8460), // green
    Color(0xFF13879A), // teal
    Color(0xFFB4566A), // rose
)
val ShiftColorsDark = listOf(
    Color(0xFFF3C46B),
    Color(0xFFFFA387),
    Color(0xFFAEB9FF),
    Color(0xFF7FD3A6),
    Color(0xFF7FD4E2),
    Color(0xFFF1A7B6),
)
