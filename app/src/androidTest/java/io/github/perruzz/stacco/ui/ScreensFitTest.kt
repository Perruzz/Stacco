package io.github.perruzz.stacco.ui

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.perruzz.stacco.BuildConfig
import io.github.perruzz.stacco.R
import io.github.perruzz.stacco.data.StaccoRepository
import io.github.perruzz.stacco.data.day
import io.github.perruzz.stacco.domain.AdjustmentKind
import io.github.perruzz.stacco.domain.BankAdjustment
import io.github.perruzz.stacco.domain.DayRecord
import io.github.perruzz.stacco.domain.DayType
import io.github.perruzz.stacco.domain.Intervention
import io.github.perruzz.stacco.domain.OnCallSettings
import io.github.perruzz.stacco.domain.Profile
import io.github.perruzz.stacco.domain.RoundingSettings
import io.github.perruzz.stacco.domain.Schedule
import io.github.perruzz.stacco.domain.SchedulePeriod
import io.github.perruzz.stacco.domain.ShiftTemplate
import io.github.perruzz.stacco.domain.SmartPeriod
import io.github.perruzz.stacco.domain.SmartSettings
import io.github.perruzz.stacco.domain.StaccoData
import io.github.perruzz.stacco.domain.SupportPrompt
import io.github.perruzz.stacco.domain.VacationSettings
import io.github.perruzz.stacco.domain.WorkMode
import io.github.perruzz.stacco.domain.WorkSettings
import io.github.perruzz.stacco.stacco
import io.github.perruzz.stacco.ui.settings.SettingsPage
import io.github.perruzz.stacco.ui.theme.StaccoTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

/**
 * The whole app on a narrow phone (360dp) with the largest fonts, full of long names, long notes and
 * days of every kind: no text of a tab or of a page of the settings may be cut, and nothing that can be
 * tapped may be without a name. The app's own data is replaced and put back afterwards (on an emulator:
 * never run on a phone in use).
 */
@RunWith(AndroidJUnit4::class)
class ScreensFitTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val app: Application = ApplicationProvider.getApplicationContext()
    private val repository: StaccoRepository get() = app.stacco.repository
    private val deviceLocale = Locale.getDefault()
    private lateinit var saved: StaccoData
    private lateinit var words: Context
    private val today = LocalDate.now()

    @Before
    fun keepTheData() = runBlocking { saved = repository.current() }

    @After
    fun putTheDataBack() = runBlocking {
        Locale.setDefault(deviceLocale)
        repository.update { saved }
        Unit
    }

    private fun hm(h: Int, m: Int = 0) = h * 60 + m
    private fun at(days: Long) = today.plusDays(days).toString()

    /** Fixed hours, with everything switched on. */
    private fun fixed() = StaccoData(
        onboardingDone = true,
        profile = Profile("Massimiliano Bartolomeo"),
        work = WorkSettings(workDays = (1..7).toSet(), patronDay = 1207, rounding = RoundingSettings(15, toleranceMinutes = 5), dailyByDay = mapOf(5 to 240)),
        smart = SmartSettings(1, SmartPeriod.MONTH),
        onCall = OnCallSettings(enabled = true),
        vacation = VacationSettings(annualMinutes = 9600, adjustments = mapOf("${today.year}" to -1440)),
        days = buildMap {
            // Under way, three hours in: whatever the time of the test.
            put(at(0), DayRecord(entry = (LocalTime.now().let { it.hour * 60 + it.minute } - 200).coerceAtLeast(0), onCall = true))
            put(at(-1), DayRecord(entry = hm(8, 30), breakOut = hm(12, 30), breakIn = hm(13), exit = hm(17, 32), note = "Riunione con il cliente", onCall = true, interventions = listOf(Intervention(1, hm(21, 40), hm(22, 12)))))
            put(at(-2), DayRecord(entry = hm(8, 30), breakOut = hm(12, 30), exit = hm(17)))
            put(at(-3), DayRecord(entry = hm(8, 30)))
            put(at(-4), DayRecord(entry = hm(8, 30), breakOut = hm(12, 30), breakIn = hm(12, 41), exit = hm(20, 47), leaveMinutes = 90, recoveryMinutes = 30))
            DayType.entries.forEachIndexed { i, type -> put(at(-5L - i), DayRecord(type = type)) }
            for (back in 12L..60L) put(at(-back), DayRecord(entry = hm(8, 30), breakOut = hm(12, 30), breakIn = hm(13), exit = hm(16, 40) + (back * 7 % 70).toInt()))
            for (ahead in 3L..8L) put(at(ahead), DayRecord(type = DayType.VACATION))
        },
        adjustments = listOf(BankAdjustment(5, at(-1), AdjustmentKind.MANUAL, -725, "Straordinario approvato dal responsabile")),
        scheduleHistory = listOf(SchedulePeriod(at(-40), Schedule(dailyMinutes = 432, dailyByDay = mapOf(5 to 240)))),
        support = SupportPrompt(dismissed = true),
    )

    private fun shifts(): StaccoData {
        val shifts = listOf(
            ShiftTemplate("m", words.getString(R.string.shift_morning), hm(7), hm(14), color = 0),
            ShiftTemplate("p", words.getString(R.string.shift_afternoon), hm(14), hm(21), color = 1),
            ShiftTemplate("n", words.getString(R.string.shift_night), hm(21), hm(7), breakMinutes = 30, color = 2),
        )
        return StaccoData(
            onboardingDone = true,
            work = WorkSettings(mode = WorkMode.SHIFTS, shifts = shifts, nationalHolidays = false),
            days = (-20..20).associate { i ->
                val shift = shifts[Math.floorMod(i / 2, 3)]
                val worked = i < -1
                at(i.toLong()) to DayRecord(shiftId = shift.id, entry = if (worked) shift.start - 3 else null, exit = if (worked) shift.endAbsolute + Math.floorMod(i, 5) * 21 else null)
            },
            support = SupportPrompt(dismissed = true),
        )
    }

    private fun show(language: String, data: () -> StaccoData) {
        val wanted = Locale.forLanguageTag(language)
        Locale.setDefault(wanted)
        val config = Configuration(rule.activity.resources.configuration).apply {
            setLocale(wanted)
            screenWidthDp = 360
            fontScale = 2f
        }
        words = rule.activity.createConfigurationContext(config)
        runBlocking { repository.update { data() } }
        val viewModel = MainViewModel(app)
        rule.setContent {
            CompositionLocalProvider(
                LocalContext provides words,
                LocalConfiguration provides config,
                LocalDensity provides Density(LocalDensity.current.density, 2f),
                LocalActivityResultRegistryOwner provides rule.activity,
                LocalOnBackPressedDispatcherOwner provides rule.activity,
            ) {
                StaccoTheme(darkTheme = false) { Box(Modifier.width(360.dp).fillMaxHeight()) { MainShell(viewModel) } }
            }
        }
        rule.waitUntil(5_000) { rule.onAllNodes(tab(R.string.tab_today)).fetchSemanticsNodes().isNotEmpty() }
    }

    private val problems = linkedSetOf<String>()

    private fun look(where: String) {
        rule.waitForIdle()
        problems += rule.cutTexts(where, 360.dp)
        for (node in rule.onAllNodes(hasClickAction()).fetchSemanticsNodes()) {
            val name = node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + node.config.getOrNull(SemanticsProperties.Text).orEmpty()
            if (name.isEmpty() && node.children.isEmpty()) problems += "$where: something to tap with no name at ${node.boundsInRoot}"
        }
    }

    private fun tab(id: Int) = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab) and
        (hasContentDescription(words.getString(id)) or hasText(words.getString(id)))

    private fun tap(what: SemanticsMatcher) {
        rule.onAllNodes(what)[0].performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
    }

    private fun lookAround(who: String) {
        look("$who, today")
        for (id in listOf(R.string.tab_calendar, R.string.tab_bank, R.string.tab_settings)) {
            tap(tab(id))
            look("$who, ${words.getString(id)}")
        }
        for (page in SettingsPage.entries - SettingsPage.INDEX) {
            tap(hasText(words.getString(page.title)) and hasClickAction())
            look("$who, ${words.getString(page.title)}")
            rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
            rule.waitForIdle()
        }
        assertTrue(problems.joinToString("\n", prefix = "\n"), problems.isEmpty())
    }

    @Test
    fun everyScreenFitsInItalian() {
        show("it") { fixed() }
        lookAround("it")
    }

    @Test
    fun everyScreenFitsInEnglish() {
        show("en") { fixed() }
        lookAround("en")
    }

    @Test
    fun everyScreenFitsInPortuguese() {
        show("pt-BR") { fixed() }
        lookAround("pt-BR")
    }

    @Test
    fun everyScreenFitsWithShifts() {
        show("it") { shifts() }
        lookAround("shifts")
    }

    /** Google Play forbids leading people to a payment outside of it: only the GitHub build asks for a coffee. */
    @Test
    fun onlyTheGitHubBuildAsksForACoffee() {
        show("it") { fixed() }
        tap(tab(R.string.tab_settings))
        val cards = rule.onAllNodes(hasText(words.getString(R.string.donate_title))).fetchSemanticsNodes().size
        assertEquals(if (BuildConfig.GITHUB_UPDATES) 1 else 0, cards)
        assertEquals(BuildConfig.GITHUB_UPDATES, BuildConfig.DONATIONS)
    }

    /** The dial of the next stamp comes up under the finger: tapped twice, the entry used to start the break too. */
    @Test
    fun aDoubleTapOnTheDialIsOneStamp() = runBlocking {
        repository.update { StaccoData(onboardingDone = true, work = WorkSettings(workDays = (1..7).toSet(), nationalHolidays = false)) }
        val viewModel = MainViewModel(app)
        val (first, second) = rule.runOnUiThread<Pair<Boolean, Boolean>> { viewModel.stampAt() to viewModel.stampAt() }
        assertTrue("the first tap", first)
        assertFalse("the second one", second)
        rule.waitUntil(5_000) { runBlocking { repository.current().days.isNotEmpty() } }
        val (date, record) = repository.current().days.entries.single()
        assertTrue(record.entry != null && record.breakOut == null)
        // Taken back, the dial can be used at once.
        rule.runOnUiThread { viewModel.undoStamp(LocalDate.parse(date), DayRecord.EMPTY) }
        rule.waitUntil(5_000) { runBlocking { repository.current().day(LocalDate.parse(date)).entry == null } }
        assertEquals(true, rule.runOnUiThread<Boolean> { viewModel.stampAt() })
    }
}
