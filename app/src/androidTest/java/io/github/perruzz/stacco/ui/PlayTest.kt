package io.github.perruzz.stacco.ui

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.perruzz.stacco.R
import io.github.perruzz.stacco.ui.scene.Play
import io.github.perruzz.stacco.ui.scene.PlayBook
import io.github.perruzz.stacco.ui.scene.SavedPlayBook
import io.github.perruzz.stacco.ui.scene.Scene
import io.github.perruzz.stacco.ui.theme.StaccoTheme
import io.github.perruzz.stacco.ui.theme.SunTimes
import io.github.perruzz.stacco.ui.today.RestingHero
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The scenes of the days off under a finger: a touch, a swipe that scrolls the page, a hold that begins a game. */
@RunWith(AndroidJUnit4::class)
class PlayTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val res get() = rule.activity.resources
    private val prefs get() = rule.activity.getSharedPreferences("play", Context.MODE_PRIVATE)
    private val saved = HashMap<String, Any?>()
    private val scroll = ScrollState(0)
    private val hint get() = res.getString(R.string.play_hint)
    private val enough get() = res.getString(R.string.play_stop)

    /** What was played on this device is put back afterwards. */
    @Before
    fun forgetTheGames() {
        saved.putAll(prefs.all)
        prefs.edit().clear().commit()
    }

    @After
    fun putThemBack() {
        prefs.edit().clear().apply {
            for ((key, value) in saved) if (value is Int) putInt(key, value) else if (value is String) putString(key, value)
        }.commit()
    }

    private fun show(scene: Scene, width: Dp = 380.dp, body: String = "Niente da timbrare") {
        // The life of a scene never ends: here the test says how much time goes by.
        rule.mainClock.autoAdvance = false
        rule.setContent {
            StaccoTheme(darkTheme = false) {
                Box(Modifier.width(width)) {
                    Column(Modifier.verticalScroll(scroll)) {
                        RestingHero(scene, "Oggi riposi", body, hour = 11f, sun = SunTimes(7f, 17f)) {
                            TextButton(onClick = {}) { Text("Cambia") }
                        }
                        Spacer(Modifier.height(1200.dp))
                    }
                }
            }
        }
        rule.mainClock.advanceTimeBy(1_500)
    }

    private fun window(scene: Scene) = rule.onNodeWithContentDescription(
        res.getString(
            when (scene) {
                Scene.HOME -> R.string.a11y_scene_home
                Scene.TRAIN -> R.string.a11y_scene_train
                Scene.SEA -> R.string.a11y_scene_sea
                Scene.TEA -> R.string.a11y_scene_tea
                Scene.FIREWORKS -> R.string.a11y_scene_fireworks
                Scene.SPROUT -> R.string.a11y_scene_sprout
            },
        ),
    )

    /** Holds the window until its game begins, and lets go. */
    private fun hold(scene: Scene) {
        window(scene).performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy((Play.HOLD * 1000).toLong() + 100)
        window(scene).performTouchInput { up() }
        rule.mainClock.advanceTimeBy(700)
    }

    private fun shows(text: String) = rule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun aTouchIsAnsweredAndAsksWhatHappensHoldingIt() {
        show(Scene.TEA, body = "Pensa solo a rimetterti, che qui non c'è niente da timbrare e la banca ore non si muove di un minuto")
        assertFalse(shows(hint))
        val place = window(Scene.TEA).fetchSemanticsNode().boundsInRoot
        window(Scene.TEA).performTouchInput { down(center); up() }
        rule.mainClock.advanceTimeBy(600)
        rule.onNodeWithText(hint).assertIsDisplayed()
        // One line for two: the window stays where it was, and so it does as its game begins.
        assertEquals(place.top, window(Scene.TEA).fetchSemanticsNode().boundsInRoot.top, 0.5f)
        // It is said once, and the words of the page come back.
        rule.mainClock.advanceTimeBy(5_000)
        assertFalse(shows(hint))
        rule.onNode(hasText("Pensa solo", substring = true)).assertIsDisplayed()
        assertFalse(shows(enough))
        hold(Scene.TEA)
        val grown = window(Scene.TEA).fetchSemanticsNode().boundsInRoot
        assertEquals(place.center.y, grown.center.y, 1f)
    }

    @Test
    fun holdingItBeginsTheGameOfEveryScene() {
        for (scene in listOf(Scene.SPROUT)) {
            show(scene)
            hold(scene)
            rule.onNodeWithText(enough).assertIsDisplayed()
            rule.onNodeWithText("0").assertIsDisplayed()
            rule.onNodeWithText(res.getString(R.string.play_sprout_how)).assertIsDisplayed()
            // The words of the page are not read under those of the game.
            assertFalse(shows("Oggi riposi"))
        }
    }

    @Test
    fun aShortHoldIsNotAGame() {
        show(Scene.HOME)
        window(Scene.HOME).performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(300)
        window(Scene.HOME).performTouchInput { up() }
        rule.mainClock.advanceTimeBy(1_500)
        assertFalse(shows(enough))
        rule.onNodeWithText("Oggi riposi").assertIsDisplayed()
    }

    @Test
    fun backAndTheButtonStopTheGame() {
        show(Scene.SEA)
        hold(Scene.SEA)
        assertTrue(shows(enough))
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.mainClock.advanceTimeBy(1_500)
        assertFalse(shows(enough))
        assertFalse("back closed the page too", rule.activity.isFinishing)
        rule.onNodeWithText("Oggi riposi").assertIsDisplayed()
        hold(Scene.SEA)
        rule.onNodeWithText(enough).performClick()
        rule.mainClock.advanceTimeBy(1_500)
        assertFalse(shows(enough))
        // Stopped half way it is no game: nothing is kept of it.
        assertTrue(prefs.all.isEmpty())
    }

    @Test
    fun backWithTheFingerStillDownDoesNotBeginAgain() {
        show(Scene.TRAIN)
        window(Scene.TRAIN).performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(1_500)
        assertTrue(shows(enough))
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.mainClock.advanceTimeBy(2_500)
        assertFalse(shows(enough))
        window(Scene.TRAIN).performTouchInput { up() }
        rule.mainClock.advanceTimeBy(1_000)
        assertFalse(shows(enough))
        // Who has held it once is not asked any more.
        window(Scene.TRAIN).performTouchInput { down(center); up() }
        rule.mainClock.advanceTimeBy(600)
        assertFalse(shows(hint))
    }

    @Test
    fun aSwipeOverTheWindowScrollsThePageButNotTheGame() {
        show(Scene.TRAIN)
        fun swipe() {
            window(Scene.TRAIN).performTouchInput {
                down(center)
                repeat(10) { moveBy(Offset(0f, -40f), delayMillis = 16) }
                up()
            }
            rule.mainClock.advanceTimeBy(800)
        }
        swipe()
        val after = scroll.value
        assertTrue("the page did not scroll", after > 100)
        assertFalse(shows(enough))
        rule.runOnIdle { }
        rule.runOnUiThread { scroll.dispatchRawDelta(-10_000f) }
        rule.mainClock.advanceTimeBy(200)
        assertEquals(0, scroll.value)
        hold(Scene.TRAIN)
        swipe()
        assertEquals("the page went away under the game", 0, scroll.value)
        assertTrue(shows(enough))
    }

    @Test
    fun whenTheTimeIsOverItSaysHowItWentAndKeepsIt() {
        show(Scene.SPROUT)
        hold(Scene.SPROUT)
        // All around the window, wherever the buds are.
        repeat(70) { i ->
            window(Scene.SPROUT).performTouchInput {
                if (i == 0) down(center)
                val side = if (i % 4 < 2) 1f else -1f
                repeat(6) { moveBy(Offset(side * 36f, if (i % 2 == 0) 34f else -34f), delayMillis = 16) }
            }
            rule.mainClock.advanceTimeBy(400)
        }
        window(Scene.SPROUT).performTouchInput { up() }
        rule.mainClock.advanceTimeBy(6_000)
        val best = prefs.getInt("best_SPROUT", -1)
        assertTrue("nothing kept: ${prefs.all}", best >= 0)
        assertNotNull(prefs.getString("day_SPROUT", null))
        // Then the page is itself again.
        rule.mainClock.advanceTimeBy(8_000)
        rule.onNodeWithText("Oggi riposi").assertIsDisplayed()
        // Who has played knows how it works.
        window(Scene.SPROUT).performTouchInput { down(center); up() }
        rule.mainClock.advanceTimeBy(600)
        assertFalse(shows(hint))
    }

    /** Animations turned off: the picture is still and the question goes away all the same; a game can be played. */
    @Test
    fun withTheAnimationsOffTheSceneIsStillUntilSomeonePlays() {
        val play = Play(Scene.HOME, SavedPlayBook(rule.activity))
        play.calm = true
        play.tap(50f, 50f)
        assertTrue(play.asks)
        assertFalse("something moves", play.busy)
        repeat(50) { play.wait(0.1f) }
        assertFalse(play.asks)
        play.touch()
        assertTrue(play.busy)
        repeat(80) { play.step(1f / 60f) }
        assertTrue(play.playing)
        play.letGo()
        play.stop()
        repeat(200) { play.step(1f / 60f) }
        assertFalse(play.busy)
    }

    @Test
    fun theBookRemembersTheBestAndOnlyTheLastOfToday() {
        val book: PlayBook = SavedPlayBook(rule.activity)
        assertFalse(book.known)
        assertNull(book.today(Scene.HOME))
        book.keep(Scene.HOME, 12, 7)
        book.keep(Scene.HOME, 5, 3)
        assertEquals(12, book.best(Scene.HOME))
        assertEquals(3, book.today(Scene.HOME))
        assertEquals(0, book.best(Scene.SEA))
        assertTrue(book.known)
        prefs.edit().putString("day_HOME", "2020-01-01").commit()
        assertNull("yesterday's game", book.today(Scene.HOME))
        assertEquals(12, book.best(Scene.HOME))
    }

    /** The picture of every scene, at rest and with its game on, small and large: nothing is empty. */
    @Test
    fun everySceneIsDrawnAtRestAndInItsGame() {
        rule.mainClock.autoAdvance = false
        val shown = androidx.compose.runtime.mutableStateOf(Scene.HOME)
        rule.setContent {
            StaccoTheme(darkTheme = false) {
                androidx.compose.runtime.key(shown.value) {
                    RestingHero(shown.value, "Titolo", "Testo", hour = 11f, sun = SunTimes(7f, 17f)) { }
                }
            }
        }
        for (scene in Scene.entries) {
            rule.runOnUiThread { shown.value = scene }
            rule.mainClock.advanceTimeBy(1_500)
            val rest = colours(scene)
            hold(scene)
            rule.mainClock.advanceTimeBy(1_600)
            val game = colours(scene)
            assertTrue("$scene at rest: $rest colours", rest > 40)
            assertTrue("$scene in its game: $game colours", game > 40)
            rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
            rule.mainClock.advanceTimeBy(1_500)
        }
    }

    private fun colours(scene: Scene): Int {
        val picture = window(scene).captureToImage().asAndroidBitmap()
        val seen = HashSet<Int>()
        for (x in 0 until picture.width step 9) for (y in 0 until picture.height step 9) seen += picture.getPixel(x, y)
        return seen.size
    }
}
