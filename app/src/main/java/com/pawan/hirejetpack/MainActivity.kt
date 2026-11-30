package com.pawan.hirejetpack

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import com.pawan.hirejetpack.data.ThemeRepository
import com.pawan.hirejetpack.presentation.navigation.AppNavigation
import com.pawan.hirejetpack.presentation.ui.theme.HirejetpackTheme

// ============================================================================
// MAIN ACTIVITY ENTRY POINT
// ============================================================================

/**
 * [MainActivity] — entry point of the UI.
 *
 * Cold start optimization:
 * - Uses [installSplashScreen] to handle window transition smoothly from the
 *   OS starting window into Compose with zero blank screen flicker.
 * - Extends [FragmentActivity] for Flutter add-to-app fragment interop.
 */
class MainActivity : FragmentActivity() {
    /**
     * Creates the activity and connects its Compose UI to the saved theme setting.
     *
     * The splash screen is installed before the superclass setup so Android can
     * keep showing it while the first Compose frame is prepared.
     *
     * @param savedInstanceState Previously saved activity state, or `null` on a fresh launch.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        // Must be called before super.onCreate()
        installSplashScreen()

        super.onCreate(savedInstanceState)

        /**
         * KEYWORD: [setContent]
         * Composable bridge function that sets the Activity's root view to a Compose tree
         * replacing traditional XML layout inflation (`setContentView`).
         */
        setContent {
            val isDarkMode by ThemeRepository.isDarkMode.collectAsStateWithLifecycle()
            
            HirejetpackTheme(darkTheme = isDarkMode) {
                AppNavigation()
            }
        }
    }
}









