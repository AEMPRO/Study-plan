package com.example.ui.theme

import android.content.Context
import com.example.data.AccentColorOption
import com.example.data.AppThemeStyle
import com.example.data.PlannerSettings

/**
 * Lightweight synchronous mirror of visual theme preferences (dark mode, theme style, accent color)
 * so Screen 1 (system splash / window background) and Screen 2 (animated SplashScreen) render
 * with the exact active theme from frame 0 before async DataStore emits.
 */
object SplashThemeCache {
    private const val PREFS_NAME = "splash_theme_cache"
    private const val KEY_IS_DARK = "is_dark_mode"
    private const val KEY_THEME_STYLE = "theme_style"
    private const val KEY_ACCENT_COLOR = "accent_color"

    fun readSettings(context: Context): PlannerSettings {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return PlannerSettings(
            isDarkMode = sp.getBoolean(KEY_IS_DARK, true),
            themeStyle = AppThemeStyle.fromKey(sp.getString(KEY_THEME_STYLE, null)),
            accentColor = AccentColorOption.fromKey(sp.getString(KEY_ACCENT_COLOR, null))
        )
    }

    fun writeSettings(context: Context, settings: PlannerSettings) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_IS_DARK, settings.isDarkMode)
            .putString(KEY_THEME_STYLE, settings.themeStyle.key)
            .putString(KEY_ACCENT_COLOR, settings.accentColor.key)
            .apply()
    }
}
