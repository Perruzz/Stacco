package io.github.perruzz.stacco

/** External links used by the app. */
object Links {
    /** Donations go straight to the author's Buy Me a Coffee page. Not in the Google Play build: see app/build.gradle.kts. */
    const val DONATE = "https://buymeacoffee.com/peruzz"
    const val GITHUB = "https://github.com/Perruzz/Stacco"
    const val RELEASES = "https://github.com/Perruzz/Stacco/releases/latest"

    /**
     * What "Source code on GitHub" opens. The front page of the project asks for a coffee too, and Google Play
     * does not allow links to pages that lead to a payment outside of it: its build opens the folder of the app.
     */
    val SOURCE = if (BuildConfig.DONATIONS) GITHUB else "$GITHUB/tree/main/app"

    /** The privacy policy, the page given to Google Play. It is in Italian first, in English further down. */
    fun privacy(language: String) = "$GITHUB/blob/main/docs/privacy.md" + if (language == "it") "" else "#stacco--privacy-policy"
}
