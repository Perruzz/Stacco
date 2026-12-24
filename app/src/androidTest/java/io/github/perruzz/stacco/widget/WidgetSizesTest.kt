package io.github.perruzz.stacco.widget

import android.content.Context
import android.content.res.Configuration
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceRemoteViews
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.perruzz.stacco.R
import io.github.perruzz.stacco.domain.BankAdjustment
import io.github.perruzz.stacco.domain.AdjustmentKind
import io.github.perruzz.stacco.domain.DayRecord
import io.github.perruzz.stacco.domain.DayType
import io.github.perruzz.stacco.domain.Engine
import io.github.perruzz.stacco.domain.ShiftTemplate
import io.github.perruzz.stacco.domain.StaccoData
import io.github.perruzz.stacco.domain.TodaySnapshot
import io.github.perruzz.stacco.domain.WorkMode
import io.github.perruzz.stacco.domain.WorkSettings
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.Locale

/**
 * The widget as the launcher draws it, from the smallest size it can be given to the largest, at every
 * moment of the day, in the three languages and with large fonts: nothing may be cut.
 */
@OptIn(ExperimentalGlanceRemoteViewsApi::class)
@RunWith(AndroidJUnit4::class)
class WidgetSizesTest {

    private val app: Context = ApplicationProvider.getApplicationContext()
    private val deviceLocale = Locale.getDefault()
    private val day = LocalDate.of(2026, 12, 16)
    private val sizes = listOf(120 to 100, 160 to 110, 172 to 224, 276 to 110, 276 to 224, 380 to 100, 380 to 340).map { (w, h) -> DpSize(w.dp, h.dp) }

    @After
    fun restoreLocale() = Locale.setDefault(deviceLocale)

    private fun hm(h: Int, m: Int = 0) = h * 60 + m

    private fun at(h: Int, m: Int, record: DayRecord?, work: WorkSettings = WorkSettings()): TodaySnapshot = Engine.snapshot(
        StaccoData(
            onboardingDone = true,
            work = work,
            days = if (record == null) emptyMap() else mapOf(day.toString() to record),
            adjustments = listOf(BankAdjustment(1, "2026-12-01", AdjustmentKind.MANUAL, -(hm(12, 48)))),
        ),
        LocalDateTime.of(day, LocalTime.of(h, m)),
    )

    private fun moments(words: Context): Map<String, TodaySnapshot?> {
        val back = DayRecord(entry = hm(8, 37), breakOut = hm(12, 31), breakIn = hm(13, 1))
        val shift = WorkSettings(mode = WorkMode.SHIFTS, shifts = listOf(ShiftTemplate("p", words.getString(R.string.shift_afternoon), hm(14), hm(21))))
        return mapOf(
            "not set up" to null,
            "to start" to at(8, 20, null),
            "morning" to at(10, 12, DayRecord(entry = hm(8, 37))),
            "break" to at(12, 44, DayRecord(entry = hm(8, 37), breakOut = hm(12, 31))),
            "afternoon" to at(15, 37, back),
            "over" to at(19, 40, back.copy(exit = hm(19, 32))),
            "smart" to at(10, 0, DayRecord(type = DayType.SMART)),
            "shift" to at(9, 0, DayRecord(shiftId = "p"), shift),
        )
    }

    private fun texts(view: View): List<TextView> = when (view) {
        is TextView -> listOf(view)
        is ViewGroup -> (0 until view.childCount).flatMap { texts(view.getChildAt(it)) }
        else -> emptyList()
    }

    private fun everySizeFits(language: String, fontScale: Float) {
        val wanted = Locale.forLanguageTag(language)
        Locale.setDefault(wanted)
        val config = Configuration(app.resources.configuration).apply { setLocale(wanted) }
        config.fontScale = fontScale
        val words = app.createConfigurationContext(config)
        val density = app.resources.displayMetrics.density
        val problems = mutableListOf<String>()
        for ((moment, snapshot) in moments(words)) for (size in sizes) {
            val views = runBlocking {
                GlanceRemoteViews().compose(words, size) { GlanceTheme(colors = WidgetColors) { WidgetBody(snapshot, ready = true, context = words) } }.remoteViews
            }
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                val root = FrameLayout(words)
                root.addView(views.apply(words, root))
                fun px(dp: Float) = (dp * density).toInt()
                root.measure(View.MeasureSpec.makeMeasureSpec(px(size.width.value), View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(px(size.height.value), View.MeasureSpec.EXACTLY))
                root.layout(0, 0, root.measuredWidth, root.measuredHeight)
                val shown = texts(root).filter { it.visibility == View.VISIBLE && it.text.isNotEmpty() }
                if (shown.isEmpty()) problems += "$moment, $size: nothing on it"
                for (text in shown) {
                    val lines = text.layout
                    val cut = lines == null || (0 until lines.lineCount).any { lines.getEllipsisCount(it) > 0 } ||
                        lines.height > text.height - text.paddingTop - text.paddingBottom + 1
                    if (cut) problems += "$moment, $size: «${text.text}» is cut (${text.width}x${text.height} px, ${lines?.lineCount} lines)"
                    val place = android.graphics.Rect(0, 0, text.width, text.height).also { root.offsetDescendantRectToMyCoords(text, it) }
                    if (place.top < 0 || place.bottom > root.height || place.left < 0 || place.right > root.width) problems += "$moment, $size: «${text.text}» goes out of the widget ($place)"
                }
            }
        }
        assertTrue(problems.joinToString("\n", prefix = "$language, fonts at $fontScale\n"), problems.isEmpty())
    }

    @Test
    fun nothingIsCutInItalian() = everySizeFits("it", 1f)

    @Test
    fun nothingIsCutInEnglish() = everySizeFits("en", 1f)

    @Test
    fun nothingIsCutInPortuguese() = everySizeFits("pt-BR", 1f)

    @Test
    fun nothingIsCutWithLargeFonts() = listOf("it", "en", "pt-BR").forEach { everySizeFits(it, 1.5f); everySizeFits(it, 2f) }
}
