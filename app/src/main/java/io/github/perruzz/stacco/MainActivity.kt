package io.github.perruzz.stacco

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.animation.PathInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.core.animation.doOnEnd
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.splashscreen.SplashScreenViewProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.perruzz.stacco.domain.ThemeMode
import io.github.perruzz.stacco.ui.Landing
import io.github.perruzz.stacco.ui.MainViewModel
import io.github.perruzz.stacco.ui.StaccoRoot
import io.github.perruzz.stacco.ui.steadyRecomposer

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        base.spokenOverride()?.let(::applyOverrideConfiguration)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)

        splash.setKeepOnScreenCondition { viewModel.data.value == null }
        splash.setOnExitAnimationListener(::landSplash)

        // Only on a fresh start: a recreated activity (e.g. rotation) gets the same intent again.
        if (savedInstanceState == null) handleShortcut(intent)

        setContent(parent = steadyRecomposer(window.decorView, lifecycle)) {
            val data by viewModel.data.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val dark = when (data?.appearance?.theme ?: ThemeMode.SYSTEM) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            DisposableEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                    navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                )
                onDispose {}
            }
            data?.let { StaccoRoot(data = it, viewModel = viewModel, systemDark = systemDark) }
        }
    }

    /**
     * The mark on the splash screen does not vanish: it grows and settles on the ring of the first
     * screen, which takes over from it, while the light of the hour comes up behind.
     */
    private fun landSplash(provider: SplashScreenViewProvider) {
        val view = provider.view
        val icon: View? = runCatching { provider.iconView }.getOrNull()
        val ring = Landing.ring
        val set = AnimatorSet()
        val veil = view.background?.mutate()
        val fade = ValueAnimator.ofInt(255, 0).apply {
            duration = 380
            addUpdateListener { veil?.alpha = it.animatedValue as Int }
        }
        if (icon != null && icon.width > 0) {
            val place = IntArray(2).also(icon::getLocationInWindow)
            // The drawing is 288dp wide whatever the size of its view, which the system may keep smaller.
            val markRadius = 288f * resources.displayMetrics.density * MARK_RADIUS
            val scale = if (ring != null) (ring.radius / markRadius).coerceIn(0.5f, 4f) else 1.35f
            val dx = if (ring != null) ring.center.x - (place[0] + icon.width / 2f) else 0f
            val dy = if (ring != null) ring.center.y - (place[1] + icon.height / 2f) else 0f
            val move = listOf(
                ObjectAnimator.ofFloat(icon, View.SCALE_X, 1f, scale),
                ObjectAnimator.ofFloat(icon, View.SCALE_Y, 1f, scale),
                ObjectAnimator.ofFloat(icon, View.TRANSLATION_X, 0f, dx),
                ObjectAnimator.ofFloat(icon, View.TRANSLATION_Y, 0f, dy),
            ).onEach {
                it.duration = 560
                it.interpolator = PathInterpolator(0.3f, 0f, 0.1f, 1f)
            }
            val leave = ObjectAnimator.ofFloat(icon, View.ALPHA, 1f, 0f).apply {
                startDelay = 230
                duration = 330
            }
            set.playTogether(listOf(fade, leave) + move)
        } else {
            set.play(ObjectAnimator.ofFloat(view, View.ALPHA, 1f, 0f).apply { duration = 380 })
        }
        set.doOnEnd { provider.remove() }
        set.start()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShortcut(intent)
    }

    /** Launcher shortcut "Stamp now". */
    private fun handleShortcut(intent: Intent?) {
        if (intent?.action == ACTION_STAMP) {
            viewModel.stampNow()
            intent.action = null
        }
    }

    companion object {
        const val ACTION_STAMP = "io.github.perruzz.stacco.action.STAMP"
        const val EXTRA_TAB = "tab"

        /** The radius of the mark's ring, as a share of the splash icon (21 in a drawing of 108). */
        private const val MARK_RADIUS = 21f / 108f
    }
}
