package io.github.perruzz.stacco.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin

/**
 * The light of one moment of the day: the colours of the sky from the top of the screen down to
 * the horizon, the glow of the sun (or of the moon) and how many stars are out (0–1).
 *
 * The light theme keeps every hour pale enough for dark text and the dark theme deep enough for
 * light text (SkyTest checks every quarter of an hour), so nothing on the sky needs a colour of
 * its own.
 */
@Immutable
data class Sky(val top: Color, val middle: Color, val horizon: Color, val glow: Color, val stars: Float)

private fun mix(a: Sky, b: Sky, t: Float) = Sky(
    top = lerp(a.top, b.top, t),
    middle = lerp(a.middle, b.middle, t),
    horizon = lerp(a.horizon, b.horizon, t),
    glow = lerp(a.glow, b.glow, t),
    stars = a.stars + (b.stars - a.stars) * t,
)

/** How much of its own colour the glow lays over the sky at its brightest point. */
internal fun glowStrength(dark: Boolean): Float = if (dark) 0.11f else 0.95f

/** Bends the sky towards another colour, e.g. the wallpaper's with dynamic colours. */
fun Sky.tinted(with: Color, amount: Float): Sky = copy(
    top = lerp(top, with, amount),
    middle = lerp(middle, with, amount * 0.8f),
    horizon = lerp(horizon, with, amount * 0.5f),
)

/** When the sun rises and sets, in hours of the local clock (7.5 is half past seven). */
@Immutable
data class SunTimes(val sunrise: Float, val sunset: Float) {
    val noon: Float get() = (sunrise + sunset) / 2f

    /** By day from 0 (sunrise) to 1 (sunset); null at night. */
    fun dayFraction(hour: Float): Float? =
        if (hour in sunrise..sunset) (hour - sunrise) / (sunset - sunrise) else null

    /** By night from 0 (sunset) to 1 (sunrise); null by day. */
    fun nightFraction(hour: Float): Float? {
        if (hour in sunrise..sunset) return null
        val since = if (hour > sunset) hour - sunset else hour + 24f - sunset
        return since / (24f - (sunset - sunrise))
    }

    fun isNight(hour: Float): Boolean = hour !in sunrise..sunset
}

/**
 * Sunrise and sunset on [date], close enough to colour a sky: the latitude comes from the time
 * zone (no location is ever asked for), so the seasons are right in both hemispheres and an exit
 * at five is dusk in December and full light in June.
 */
fun sunTimes(date: LocalDate, zone: ZoneId): SunTimes {
    val latitude = Math.toRadians(latitudeOf(zone))
    val declination = Math.toRadians(-23.44 * cos(2 * PI / 365 * (date.dayOfYear + 10)))
    // The sun is up until its upper edge is below the horizon, refraction included.
    val cosHalfDay = (sin(Math.toRadians(-0.833)) - sin(latitude) * sin(declination)) / (cos(latitude) * cos(declination))
    val halfDay = acos(cosHalfDay.coerceIn(-1.0, 1.0)) * 12 / PI
    val summerTime = zone.rules.isDaylightSavings(date.atTime(12, 0).atZone(zone).toInstant())
    val noon = 12.15 + if (summerTime) 1.0 else 0.0
    return SunTimes((noon - halfDay).toFloat(), (noon + halfDay).toFloat())
}

private fun latitudeOf(zone: ZoneId): Double {
    val id = zone.id
    return when {
        SOUTH_TROPICAL.any(id::startsWith) -> -16.0
        SOUTH.any(id::startsWith) -> -34.0
        else -> 43.0
    }
}

private val SOUTH_TROPICAL = listOf(
    "America/Sao_Paulo", "America/Bahia", "America/Fortaleza", "America/Recife", "America/Maceio", "America/Belem",
    "America/Manaus", "America/Cuiaba", "America/Campo_Grande", "America/Porto_Velho", "America/Rio_Branco",
    "America/Araguaina", "America/Santarem", "America/Boa_Vista", "America/Noronha", "America/Lima", "America/La_Paz", "Brazil/",
)
private val SOUTH = listOf(
    "Australia/", "Pacific/Auckland", "Africa/Johannesburg", "America/Argentina", "America/Buenos_Aires",
    "America/Santiago", "America/Montevideo", "America/Asuncion",
)

/** The nine lights of a day, in order from the night before to the night after. */
private class Lights(
    val night: Sky,
    val blueHour: Sky,
    val dawn: Sky,
    val morning: Sky,
    val noon: Sky,
    val afternoon: Sky,
    val golden: Sky,
    val sunset: Sky,
    val dusk: Sky,
)

private val LightLights = Lights(
    night = Sky(Color(0xFFC6D2EC), Color(0xFFDDE3F3), Color(0xFFEEF1F6), Color(0xFFF7F5FF), 0.55f),
    blueHour = Sky(Color(0xFFBCCDEC), Color(0xFFDAD9F1), Color(0xFFF4E3E9), Color(0xFFFFE6E0), 0.2f),
    dawn = Sky(Color(0xFFC3DAF1), Color(0xFFF7D8D6), Color(0xFFFFE9CF), Color(0xFFFFE2B0), 0f),
    morning = Sky(Color(0xFFB4E0EC), Color(0xFFD5F1E8), Color(0xFFF3F8EA), Color(0xFFFFF5D2), 0f),
    noon = Sky(Color(0xFFA9E3D3), Color(0xFFCFF2E0), Color(0xFFF0F8EE), Color(0xFFFFFBE3), 0f),
    afternoon = Sky(Color(0xFFB3E4D2), Color(0xFFDFF2D2), Color(0xFFFAF4DA), Color(0xFFFFF2C2), 0f),
    golden = Sky(Color(0xFFC6E2D2), Color(0xFFFBE4AE), Color(0xFFFFE9CA), Color(0xFFFFDE94), 0f),
    sunset = Sky(Color(0xFFCECCEC), Color(0xFFFBC9B4), Color(0xFFFFE0BD), Color(0xFFFFCF9B), 0f),
    dusk = Sky(Color(0xFFBFC7EC), Color(0xFFDBCDEB), Color(0xFFF4DDE1), Color(0xFFFFDDE0), 0.25f),
)

private val DarkLights = Lights(
    night = Sky(Color(0xFF050B16), Color(0xFF0A1723), Color(0xFF0D1D1F), Color(0xFF6E83C8), 1f),
    blueHour = Sky(Color(0xFF081327), Color(0xFF172148), Color(0xFF2A2748), Color(0xFFB07FA8), 0.55f),
    dawn = Sky(Color(0xFF101E37), Color(0xFF37284A), Color(0xFF42262D), Color(0xFFF0A36B), 0.12f),
    morning = Sky(Color(0xFF08252E), Color(0xFF08302F), Color(0xFF0B3028), Color(0xFFBFE3B0), 0f),
    noon = Sky(Color(0xFF06292B), Color(0xFF063028), Color(0xFF093020), Color(0xFFCDEBA8), 0f),
    afternoon = Sky(Color(0xFF082B2A), Color(0xFF102E22), Color(0xFF222B15), Color(0xFFE9DB8A), 0f),
    golden = Sky(Color(0xFF13282D), Color(0xFF332917), Color(0xFF392711), Color(0xFFFFC35E), 0f),
    sunset = Sky(Color(0xFF161733), Color(0xFF42243A), Color(0xFF46241E), Color(0xFFFF9C5C), 0.1f),
    dusk = Sky(Color(0xFF0B112B), Color(0xFF211F49), Color(0xFF38284B), Color(0xFFB583B8), 0.55f),
)

/** The sky at [hour] (0–24, anything beyond wraps around the clock). */
fun skyAt(hour: Float, sun: SunTimes, dark: Boolean): Sky {
    val h = ((hour % 24f) + 24f) % 24f
    val l = if (dark) DarkLights else LightLights
    val keys = arrayOf(
        sun.sunrise - 1.6f to l.night,
        sun.sunrise - 0.7f to l.blueHour,
        sun.sunrise + 0.1f to l.dawn,
        sun.sunrise + 1.6f to l.morning,
        sun.noon to l.noon,
        sun.sunset - 2.3f to l.afternoon,
        sun.sunset - 0.7f to l.golden,
        sun.sunset + 0.2f to l.sunset,
        sun.sunset + 0.9f to l.dusk,
        sun.sunset + 1.9f to l.night,
    )
    val next = keys.indexOfFirst { h < it.first }
    if (next <= 0) return l.night
    val (from, a) = keys[next - 1]
    val (to, b) = keys[next]
    return mix(a, b, ((h - from) / (to - from)).coerceIn(0f, 1f))
}
