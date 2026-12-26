package io.github.perruzz.stacco

import android.annotation.SuppressLint
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/** The languages Stacco is written in: those of res/xml/locales_config.xml. */
internal val SPOKEN = setOf("en", "it", "pt")

/**
 * The language Stacco speaks on a phone set to this one. Where it has not been translated its words are in
 * English, and so must be its dates, or it reads "Dezember summary"; in Arabic they were also laid out from
 * right to left. The country stays that of the phone.
 */
fun Locale.spoken(): Locale = when {
    language in SPOKEN -> this
    else -> runCatching { Locale.Builder().setLanguage("en").setRegion(country).build() }.getOrDefault(Locale.ENGLISH)
}

/** The first of the phone's languages that Stacco speaks; with none of them, see [Locale.spoken]. */
internal fun LocaleList.spoken(): Locale = all().firstOrNull { it.language in SPOKEN } ?: get(0).spoken()

private fun LocaleList.all(): List<Locale> = List(size()) { get(it) }

/**
 * What the activity changes of the phone's settings so that all of it speaks one language; null, as nearly
 * always, when the phone's first one is already a language of Stacco.
 */
internal fun Context.spokenOverride(): Configuration? {
    val phone = resources.configuration.locales
    val spoken = phone.spoken()
    if (spoken == phone[0]) return null
    return Configuration().apply {
        // Left as the phone has it: a new configuration asks for a size of its own.
        fontScale = 0f
        setLocales(LocaleList(*(listOf(spoken) + phone.all()).distinct().toTypedArray()))
    }
}

/**
 * A context that speaks the language chosen for Stacco.
 *
 * Android 13+ applies the per-app language to activities only: the application context, receivers,
 * workers, the widget and the Quick Settings tile may still use the phone's language (e.g. an
 * English phone with Stacco set to Italian). Everything shown outside the app goes through this.
 * In a language Stacco does not know it is English, dates included: see [spoken].
 */
@SuppressLint("AppBundleLocaleChanges") // Distributed as a plain APK: every language is always installed.
fun Context.localized(): Context {
    val chosen = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        null
    } else {
        runCatching { getSystemService(LocaleManager::class.java)?.applicationLocales }.getOrNull()?.takeUnless { it.isEmpty }
    }
    val wanted = (chosen ?: resources.configuration.locales).spoken()
    if (wanted == resources.configuration.locales[0]) return this
    return createConfigurationContext(Configuration(resources.configuration).apply { setLocale(wanted) })
}
