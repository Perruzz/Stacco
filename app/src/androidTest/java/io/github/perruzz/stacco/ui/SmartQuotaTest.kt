package io.github.perruzz.stacco.ui

import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.perruzz.stacco.domain.SmartPeriod
import io.github.perruzz.stacco.ui.theme.StaccoTheme
import io.github.perruzz.stacco.ui.today.SmartQuota
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.YearMonth
import java.util.Locale

/** With one remote day allowed, or left, the words follow: "1 giorno", not "1 giorni". */
@RunWith(AndroidJUnit4::class)
class SmartQuotaTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val deviceLocale = Locale.getDefault()

    @After
    fun restoreLocale() = Locale.setDefault(deviceLocale)

    @Test
    fun oneRemoteDayIsSingularInEveryLanguage() {
        var language by mutableStateOf("it")
        rule.setContent {
            val config = Configuration(rule.activity.resources.configuration).apply { setLocale(Locale.forLanguageTag(language)) }
            CompositionLocalProvider(LocalContext provides rule.activity.createConfigurationContext(config), LocalConfiguration provides config) {
                StaccoTheme(darkTheme = false) {
                    Column {
                        SmartQuota(used = 1, allowance = 1, period = SmartPeriod.WEEK, month = YearMonth.of(2026, 12))
                        SmartQuota(used = 4, allowance = 5, period = SmartPeriod.WEEK, month = YearMonth.of(2026, 12))
                    }
                }
            }
        }
        listOf(
            "it" to listOf("1 di 1 giorno di smart questa settimana", "0 rimasti", "4 di 5 giorni di smart questa settimana", "1 rimasto"),
            "en" to listOf("1 of 1 remote day this week", "0 left", "4 of 5 remote days this week", "1 left"),
            "pt-BR" to listOf("1 de 1 dia de home office nesta semana", "4 de 5 dias de home office nesta semana", "resta 1"),
        ).forEach { (tag, texts) ->
            language = tag
            rule.waitForIdle()
            texts.forEach { rule.onNodeWithText(it).assertExists("$tag: $it") }
        }
    }
}
