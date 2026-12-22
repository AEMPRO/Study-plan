package com.example

import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.toArgb
import com.example.ui.theme.AppIconManager
import com.example.ui.theme.SplashThemeCache
import com.example.ui.theme.buildAppPalette

/**
 * Thin launcher entry activity so each accent color owns a genuine <activity> manifest entry
 * with its own android:theme (required by Android 12+ System Splash Screen, since Android
 * ignores android:theme on <activity-alias>). Hands off immediately to MainActivity with zero
 * visual transition so Screen 1 flows seamlessly into Screen 2.
 */
open class BaseLauncherSplashActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val cached = SplashThemeCache.readSettings(this)
        setTheme(AppIconManager.themeResFor(cached.accentColor))
        super.onCreate(savedInstanceState)

        val palette = buildAppPalette(
            style = cached.themeStyle,
            accent = cached.accentColor,
            isDark = cached.isDarkMode
        )
        window.setBackgroundDrawable(ColorDrawable(palette.ground.toArgb()))
        val barStyle = if (cached.isDarkMode) {
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)

        val mainIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NO_ANIMATION or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        }
        startActivity(mainIntent)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
        finish()
    }
}

class LauncherTealActivity : BaseLauncherSplashActivity()
class LauncherOrangeActivity : BaseLauncherSplashActivity()
class LauncherLimeActivity : BaseLauncherSplashActivity()
class LauncherBlueActivity : BaseLauncherSplashActivity()
class LauncherVioletActivity : BaseLauncherSplashActivity()
class LauncherDeepPurpleActivity : BaseLauncherSplashActivity()
class LauncherPinkActivity : BaseLauncherSplashActivity()
class LauncherRedActivity : BaseLauncherSplashActivity()
