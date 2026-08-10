package co.ke.emun

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.os.Bundle
import android.view.View
import android.view.animation.AccelerateInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.animation.doOnEnd
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import co.ke.emun.app.navigation.EmunNavHost
import co.ke.emun.app.theme.EmunTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        // Must be called before super.onCreate() — see
        // https://developer.android.com/develop/ui/views/launch/splash-screen.
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Hold the splash for a minimum branded dwell time rather than only
        // "until the first frame is ready" (which, on a fast device, can be
        // fast enough that the mark never actually registers with the user).
        var keepSplashOnScreen = true
        splashScreen.setKeepOnScreenCondition { keepSplashOnScreen }
        lifecycleScope.launch {
            delay(SPLASH_MIN_DURATION_MS)
            keepSplashOnScreen = false
        }

        // Creative custom exit: the mark eases forward and fades, rather than
        // the platform default instant cut — a small "stepping through the
        // door" motion instead of a hard swap.
        splashScreen.setOnExitAnimationListener { splashScreenView ->
            val zoomAndFade = ObjectAnimator.ofPropertyValuesHolder(
                splashScreenView.iconView,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.15f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.15f),
                PropertyValuesHolder.ofFloat(View.ALPHA, 1f, 0f),
            ).apply {
                interpolator = AccelerateInterpolator()
                duration = SPLASH_EXIT_DURATION_MS
                doOnEnd { splashScreenView.remove() }
            }
            zoomAndFade.start()
        }

        setContent {
            EmunTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    EmunNavHost()
                }
            }
        }
    }

    private companion object {
        const val SPLASH_MIN_DURATION_MS = 400L
        const val SPLASH_EXIT_DURATION_MS = 350L
    }
}
