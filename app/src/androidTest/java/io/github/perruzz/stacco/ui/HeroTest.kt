package io.github.perruzz.stacco.ui

import android.content.res.Configuration
import android.content.res.Resources
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.perruzz.stacco.R
import io.github.perruzz.stacco.domain.DayRecord
import io.github.perruzz.stacco.domain.Engine
import io.github.perruzz.stacco.domain.ExitTarget
import io.github.perruzz.stacco.domain.Profile
import io.github.perruzz.stacco.domain.StaccoData
import io.github.perruzz.stacco.domain.StampSlot
import io.github.perruzz.stacco.domain.TodaySnapshot
import io.github.perruzz.stacco.ui.components.DialogButtons
import io.github.perruzz.stacco.ui.components.DialogFor
import io.github.perruzz.stacco.ui.components.RollingText
import io.github.perruzz.stacco.ui.components.StaccoDialog
import io.github.perruzz.stacco.ui.settings.SettingsPage
import io.github.perruzz.stacco.ui.settings.SettingsPages
import io.github.perruzz.stacco.ui.theme.HeroNumber
import io.github.perruzz.stacco.ui.theme.StaccoTheme
import io.github.perruzz.stacco.ui.theme.SunTimes
import io.github.perruzz.stacco.ui.today.WorkingHero
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.Locale

/** The one instrument of Today and the way its screens and dialogs come and go. */
@RunWith(AndroidJUnit4::class)
class HeroTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val deviceLocale = Locale.getDefault()
    private val day = LocalDate.of(2026, 12, 16)
    private val sun = SunTimes(7.5f, 16.7f)
    private lateinit var res: Resources

    @After
    fun restoreLocale() = Locale.setDefault(deviceLocale)

    private fun hm(h: Int, m: Int) = h * 60 + m

    private fun at(h: Int, m: Int, record: DayRecord): TodaySnapshot =
        Engine.snapshot(StaccoData(onboardingDone = true, profile = Profile("Giulia"), days = mapOf(day.toString() to record)), LocalDateTime.of(day, LocalTime.of(h, m)))

    private val worked = DayRecord(entry = hm(8, 37), breakOut = hm(12, 31), breakIn = hm(13, 1))

    private fun show(snapshot: () -> TodaySnapshot, language: String = "it", width: Dp = 411.dp, fontScale: Float = 1f, onStamp: (StampSlot, Int) -> Boolean = { _, _ -> true }, onTarget: (ExitTarget) -> Unit = {}) {
        val wanted = Locale.forLanguageTag(language)
        Locale.setDefault(wanted)
        val config = Configuration(rule.activity.resources.configuration).apply { setLocale(wanted) }
        val localized = rule.activity.createConfigurationContext(config)
        res = localized.resources
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalContext provides localized, LocalConfiguration provides config, LocalDensity provides Density(density.density, fontScale)) {
                StaccoTheme(darkTheme = false) {
                    Column(Modifier.width(width).verticalScroll(rememberScrollState())) { WorkingHero(snapshot(), sun, onStamp, onTarget) }
                }
            }
        }
    }

    private fun dial() = rule.onNode(hasContentDescription(res.getString(R.string.a11y_dial)))

    @Test
    fun turningTheDialSaysWhatAStampAtThatTimeWouldMean() {
        var stamp: Pair<StampSlot, Int>? = null
        show({ at(16, 50, worked) }, onStamp = { slot, minutes -> stamp = slot to minutes; true })
        rule.onNodeWithText(res.getString(R.string.hero_left)).assertIsDisplayed()
        rule.mainClock.autoAdvance = false
        dial().performSemanticsAction(SemanticsActions.SetProgress) { it(-10f) }
        rule.mainClock.advanceTimeBy(1_500)
        // Out at 16:40: twenty-seven minutes short of 17:07.
        rule.onNodeWithText(res.getString(R.string.preview_exit, "16:40")).assertExists()
        rule.onNodeWithText("−27m").assertExists()
        // Tapping the center stamps exactly that.
        rule.onNode(hasText(res.getString(R.string.stamp_exit))).performClick()
        rule.mainClock.advanceTimeBy(100)
        assertEquals(StampSlot.EXIT to hm(16, 40), stamp)
    }

    @Test
    fun ofAFewQuickTapsNoneIsLost() {
        show({ at(15, 37, worked) })
        rule.mainClock.autoAdvance = false
        // Closer to each other than the time the dial takes to turn by a minute.
        repeat(6) {
            rule.onNode(hasContentDescription("+1 min")).performSemanticsAction(SemanticsActions.OnClick)
            rule.mainClock.advanceTimeBy(32)
        }
        rule.mainClock.advanceTimeBy(1_000)
        rule.onNodeWithText("+6 min").assertExists()
        repeat(2) {
            rule.onNode(hasContentDescription("−1 min")).performSemanticsAction(SemanticsActions.OnClick)
            rule.mainClock.advanceTimeBy(32)
        }
        rule.mainClock.advanceTimeBy(1_000)
        rule.onNodeWithText("+4 min").assertExists()
    }

    @Test
    fun leftAloneTheDialGoesBackToNow() {
        show({ at(16, 50, worked) })
        rule.mainClock.autoAdvance = false
        dial().performSemanticsAction(SemanticsActions.SetProgress) { it(-10f) }
        rule.mainClock.advanceTimeBy(1_500)
        rule.onNodeWithText("−27m").assertExists()
        rule.mainClock.advanceTimeBy(12_500)
        rule.onNodeWithText("−27m").assertDoesNotExist()
        rule.onNodeWithText(res.getString(R.string.hero_left)).assertExists()
    }

    @Test
    fun theDialMakesWayForTheResultOfTheDay() {
        var s by mutableStateOf(at(17, 30, worked))
        show({ s })
        dial().assertExists()
        s = at(17, 30, worked.copy(exit = hm(17, 30)))
        rule.waitForIdle()
        dial().assertDoesNotExist()
        rule.onNodeWithText("8h 23m").assertExists()
        rule.onNodeWithText(res.getString(R.string.hero_delta, "+23m")).assertExists()
        rule.onNodeWithText(res.getString(R.string.greeting_with_name, res.getString(R.string.farewell_evening), "Giulia")).assertExists()
    }

    @Test
    fun anExitTakenBackLeavesSayingWhatItSaid() {
        val closed = at(17, 30, worked.copy(exit = hm(17, 30)))
        var s by mutableStateOf(closed)
        show({ s })
        rule.mainClock.autoAdvance = false
        s = at(17, 30, worked)
        // While the result of the day fades away: with no exit it would ask to check the times.
        repeat(20) {
            rule.mainClock.advanceTimeByFrame()
            rule.onNodeWithText(res.getString(R.string.calc_issue_order_short)).assertDoesNotExist()
            if (it < 8) rule.onNodeWithText(res.getString(R.string.hero_delta, "+23m")).assertExists()
        }
        rule.mainClock.advanceTimeBy(2_000)
        rule.onNodeWithText(res.getString(R.string.hero_delta, "+23m")).assertDoesNotExist()
        dial().assertExists()
    }

    @Test
    fun anEntryTakenBackLeavesTheExitsWithTheirTimes() {
        val balance = mapOf("2026-12-14" to DayRecord(entry = hm(8, 0), breakOut = hm(12, 0), breakIn = hm(12, 30), exit = hm(18, 0)))
        fun day(record: DayRecord?) = Engine.snapshot(
            StaccoData(onboardingDone = true, days = if (record == null) balance else balance + (day.toString() to record)),
            LocalDateTime.of(day, LocalTime.of(8, 37)),
        )
        var s by mutableStateOf(day(DayRecord(entry = hm(8, 37))))
        show({ s })
        val standard = res.getString(R.string.target_standard)
        rule.onNodeWithText("$standard · 17:07").assertExists()
        rule.mainClock.autoAdvance = false
        s = day(null)
        repeat(8) {
            rule.mainClock.advanceTimeByFrame()
            rule.onNodeWithText("$standard · 17:07").assertExists()
        }
        rule.mainClock.advanceTimeBy(2_000)
        rule.onNode(hasText(standard, substring = true)).assertDoesNotExist()
    }

    private fun everyStageFits(language: String) {
        val stages = listOf(
            "ready" to at(8, 41, DayRecord(note = "x")),
            "working" to at(15, 37, worked),
            "break" to at(12, 47, DayRecord(entry = hm(8, 37), breakOut = hm(12, 31))),
            "long break" to at(13, 20, DayRecord(entry = hm(8, 37), breakOut = hm(12, 31))),
            "last hour" to at(16, 20, worked),
            "overtime" to at(20, 45, worked),
            "done" to at(17, 40, worked.copy(exit = hm(17, 30))),
        )
        var s by mutableStateOf(stages.first().second)
        show({ s }, language, width = 360.dp, fontScale = 1.5f)
        val problems = mutableListOf<String>()
        for ((name, snapshot) in stages) {
            s = snapshot
            rule.waitForIdle()
            problems += rule.cutTexts("$language, $name", 360.dp)
        }
        assertTrue(problems.joinToString("\n", prefix = "\n"), problems.isEmpty())
    }

    @Test
    fun everyStageFitsANarrowPhoneWithLargeFontsInItalian() = everyStageFits("it")

    @Test
    fun everyStageFitsANarrowPhoneWithLargeFontsInEnglish() = everyStageFits("en")

    @Test
    fun everyStageFitsANarrowPhoneWithLargeFontsInPortuguese() = everyStageFits("pt-BR")

    @Test
    fun aRollingNumberShrinksInsteadOfRunningOut() {
        rule.setContent {
            StaccoTheme(darkTheme = false) { Box(Modifier.width(140.dp)) { RollingText("12h 48m 36s", Modifier.testTag("number"), style = HeroNumber) } }
        }
        val bounds = rule.onNodeWithTag("number").getUnclippedBoundsInRoot()
        assertTrue("${bounds.right - bounds.left}", bounds.right - bounds.left <= 140.5.dp)
    }

    @Test
    fun aDialogLeavesWithItsOwnAnimationAndThenIsGone() {
        var open by mutableStateOf<String?>("first")
        rule.setContent {
            StaccoTheme(darkTheme = false) {
                DialogFor(open) { value -> StaccoDialog(onDismiss = { open = null }) { Text(value) } }
            }
        }
        rule.onNodeWithText("first").assertIsDisplayed()
        rule.mainClock.autoAdvance = false
        open = null
        rule.mainClock.advanceTimeBy(64)
        // On its way out it still says what it said.
        rule.onNodeWithText("first").assertExists()
        rule.mainClock.advanceTimeBy(1_000)
        rule.onNodeWithText("first").assertDoesNotExist()
        rule.mainClock.autoAdvance = true
        open = "second"
        rule.onNodeWithText("second").assertIsDisplayed()
    }

    @Test
    fun theButtonsOfATallDialogStayInSight() {
        rule.setContent {
            StaccoTheme(darkTheme = false) {
                StaccoDialog(onDismiss = {}, buttons = { DialogButtons(onDismiss = {}, onConfirm = {}) }) { repeat(60) { Text("Riga $it") } }
            }
        }
        rule.onNodeWithText("Riga 0").assertIsDisplayed()
        rule.onNodeWithText("Riga 59").assertIsNotDisplayed()
        rule.onNodeWithText(rule.activity.getString(R.string.action_cancel)).assertIsDisplayed()
        rule.onNodeWithText(rule.activity.getString(R.string.action_confirm)).assertIsDisplayed()
    }

    @Test
    fun backClosesAPageOfTheSettings() {
        var page by mutableStateOf(SettingsPage.INDEX)
        rule.setContent {
            StaccoTheme(darkTheme = false) { SettingsPages(page, onBack = { page = SettingsPage.INDEX }) { shown -> Text(shown.name) } }
        }
        rule.onNodeWithText("INDEX").assertIsDisplayed()
        page = SettingsPage.BANK
        rule.onNodeWithText("BANK").assertIsDisplayed()
        rule.onNodeWithText("INDEX").assertDoesNotExist()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.onNodeWithText("INDEX").assertIsDisplayed()
        assertEquals(SettingsPage.INDEX, page)
    }

    @Test
    fun theExitToAimAtIsChosenUnderTheDial() {
        val balance = StaccoData(
            onboardingDone = true,
            days = mapOf(day.toString() to worked, "2026-12-14" to DayRecord(entry = hm(8, 0), breakOut = hm(12, 0), breakIn = hm(12, 30), exit = hm(18, 0))),
        )
        var chosen: ExitTarget? = null
        show({ Engine.snapshot(balance, LocalDateTime.of(day, LocalTime.of(15, 37))) }, onTarget = { chosen = it })
        rule.onNode(hasText(res.getString(R.string.target_standard), substring = true)).assertIsSelected()
        rule.onNode(hasText(res.getString(R.string.target_bank), substring = true)).performClick()
        assertEquals(ExitTarget.BANK, chosen)
    }
}
