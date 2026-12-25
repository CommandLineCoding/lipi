package `in`.commandlinecoding.lipi.ui.components

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * Makes the clock and icons in the status and navigation bars light for as long as the screen is shown, for screens that are dark
 * in both themes (camera, adjust corners). When the last such screen leaves, the icons go back to what the app theme needs.
 *
 * Screens overlap while one replaces the other (Adjust is composed before the Camera leaves), so this counts the screens
 * that want light icons instead of saving and restoring the previous look, which would restore a stale value.
 */
@Composable
fun LightSystemBarIcons() {
    val view = LocalView.current
    val lightTheme = MaterialTheme.colorScheme.background.luminance() > 0.5f
    DisposableEffect(view, lightTheme) {
        val window = (view.context as? Activity)?.window
        if (window == null) return@DisposableEffect onDispose { }
        val controller = WindowCompat.getInsetsController(window, view)
        lightIconScreens++
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
        onDispose {
            lightIconScreens--
            if (lightIconScreens == 0) {
                controller.isAppearanceLightStatusBars = lightTheme
                controller.isAppearanceLightNavigationBars = lightTheme
            }
        }
    }
}

/** How many screens that want light system bar icons are composed. Only touched on the main thread. */
private var lightIconScreens = 0
