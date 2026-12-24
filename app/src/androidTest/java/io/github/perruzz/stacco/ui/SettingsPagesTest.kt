package io.github.perruzz.stacco.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.perruzz.stacco.ui.settings.PageColumn
import io.github.perruzz.stacco.ui.settings.SettingsPage
import io.github.perruzz.stacco.ui.settings.SettingsPages
import io.github.perruzz.stacco.ui.theme.StaccoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The way the pages of the settings come and go: slowly enough to be seen, and never stuck. */
@RunWith(AndroidJUnit4::class)
class SettingsPagesTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var page by mutableStateOf(SettingsPage.INDEX)
    private val tapped = mutableListOf<SettingsPage>()

    @Before
    fun show() {
        rule.setContent {
            StaccoTheme(darkTheme = false) {
                SettingsPages(page, onBack = { page = SettingsPage.INDEX }) { shown ->
                    PageColumn(Modifier.fillMaxSize()) {
                        Text("${shown.name} title", Modifier.clickable { tapped += shown })
                        Text("${shown.name} card")
                    }
                }
            }
        }
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
    }

    private fun left(text: String) = rule.onNodeWithText(text).getUnclippedBoundsInRoot().left

    /** Where [text] is at every frame of the next [millis], as dp from the left. */
    private fun film(text: String, millis: Int): List<Float> = List(millis / 16) {
        rule.mainClock.advanceTimeByFrame()
        left(text).value
    }

    @Test
    fun aPageComesInSlowlyEnoughToBeSeen() {
        page = SettingsPage.BANK
        // The frame that composes it, and the one its motion starts from.
        repeat(3) { rule.mainClock.advanceTimeByFrame() }
        val path = film("BANK title", 640)
        val moving = path.zipWithNext().count { (a, b) -> a - b > 0.5f }
        assertTrue("seen moving in $moving frames: $path", moving >= 15)
        assertTrue("it starts away on the right: $path", path.first() > 60f)
        assertEquals("and ends in its place", 0f, path.last(), 1f)
        // The card follows its title a little later.
        page = SettingsPage.INDEX
        rule.mainClock.advanceTimeBy(2_000)
        page = SettingsPage.SMART
        rule.mainClock.advanceTimeBy(160)
        assertTrue("${left("SMART card")} after ${left("SMART title")}", left("SMART card") > left("SMART title") + 5.dp)
        rule.mainClock.advanceTimeBy(2_000)
        rule.onNodeWithText("INDEX title").assertDoesNotExist()
    }

    @Test
    fun theIndexComesBackAsSlowly() {
        page = SettingsPage.BANK
        rule.mainClock.advanceTimeBy(2_000)
        page = SettingsPage.INDEX
        repeat(3) { rule.mainClock.advanceTimeByFrame() }
        val path = film("INDEX title", 640)
        val moving = path.zipWithNext().count { (a, b) -> b - a > 0.25f }
        assertTrue("seen moving in $moving frames: $path", moving >= 14)
        assertTrue("it comes from the left: $path", path.first() < -30f)
        rule.mainClock.advanceTimeBy(2_000)
        rule.onNodeWithText("BANK title").assertDoesNotExist()
    }

    @Test
    fun openedAndClosedInAHurryItEndsWhereItWasAsked() {
        val taps = listOf(SettingsPage.BANK, SettingsPage.INDEX, SettingsPage.SMART, SettingsPage.INDEX, SettingsPage.BANK, SettingsPage.INDEX, SettingsPage.LOOK)
        for (pause in listOf(0L, 16L, 50L, 130L, 300L)) {
            for (tap in taps) {
                page = tap
                rule.mainClock.advanceTimeBy(pause)
            }
            // The page asked for takes the touches while it is still on its way.
            rule.mainClock.advanceTimeBy(120)
            tapped.clear()
            rule.onNodeWithText("LOOK title").performClick()
            rule.mainClock.advanceTimeByFrame()
            assertEquals("after pauses of $pause ms", listOf(SettingsPage.LOOK), tapped)
            rule.mainClock.advanceTimeBy(2_500)
            rule.onNodeWithText("LOOK title").assertIsDisplayed()
            assertEquals(0f, left("LOOK title").value, 0.5f)
            for (gone in listOf("INDEX", "BANK", "SMART")) rule.onNodeWithText("$gone title").assertDoesNotExist()
            page = SettingsPage.INDEX
            rule.mainClock.advanceTimeBy(2_500)
            rule.onNodeWithText("INDEX title").assertIsDisplayed()
            rule.onNodeWithText("LOOK title").assertDoesNotExist()
        }
    }

    @Test
    fun turnedRoundHalfWayAPageGoesBackFromWhereItIs() {
        page = SettingsPage.BANK
        rule.mainClock.advanceTimeBy(180)
        val there = left("BANK title")
        assertTrue("$there", there > 5.dp && there < 180.dp)
        page = SettingsPage.INDEX
        rule.mainClock.advanceTimeByFrame()
        rule.mainClock.advanceTimeByFrame()
        // Its spring still carries it in for a moment: no jump.
        assertEquals(there.value, left("BANK title").value, 40f)
        rule.mainClock.advanceTimeBy(2_000)
        rule.onNodeWithText("BANK title").assertDoesNotExist()
    }
}
