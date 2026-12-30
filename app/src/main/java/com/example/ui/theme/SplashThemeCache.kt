package com.example.ui.theme

import android.content.Context
import com.example.data.AccentColorOption
import com.example.data.AppThemeStyle
import com.example.data.PlannerSettings
import com.example.data.SoundPack

/**
 * Lightweight synchronous mirror of visual theme & sound preferences
 * so Screen 1 (system splash / window background) and Screen 2 (animated SplashScreen) render
 * with the exact active theme & sound pack from frame 0 before async DataStore emits.
 */
object SplashThemeCache {
    private const val PREFS_NAME = "splash_theme_cache"
    private const val KEY_IS_DARK = "is_dark_mode"
    private const val KEY_THEME_STYLE = "theme_style"
    private const val KEY_ACCENT_COLOR = "accent_color"
    private const val KEY_SOUND_MUTED = "sound_muted"
    private const val KEY_SOUND_PACK = "sound_pack"
    private const val KEY_MUTED_EFFECTS = "muted_effects_csv"
    private const val KEY_EFFECT_PACKS = "effect_packs_json"

    fun readSettings(context: Context): PlannerSettings {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return PlannerSettings(
            isDarkMode = sp.getBoolean(KEY_IS_DARK, true),
            themeStyle = AppThemeStyle.fromKey(sp.getString(KEY_THEME_STYLE, null)),
            accentColor = AccentColorOption.fromKey(sp.getString(KEY_ACCENT_COLOR, null)),
            soundMuted = sp.getBoolean(KEY_SOUND_MUTED, false),
            soundPack = SoundPack.fromKey(sp.getString(KEY_SOUND_PACK, null)),
            mutedEffectsCsv = sp.getString(KEY_MUTED_EFFECTS, "").orEmpty(),
            effectPacksJson = sp.getString(KEY_EFFECT_PACKS, "{}").orEmpty()
        )
    }

    fun writeSettings(context: Context, settings: PlannerSettings) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_IS_DARK, settings.isDarkMode)
            .putString(KEY_THEME_STYLE, settings.themeStyle.key)
            .putString(KEY_ACCENT_COLOR, settings.accentColor.key)
            .putBoolean(KEY_SOUND_MUTED, settings.soundMuted)
            .putString(KEY_SOUND_PACK, settings.soundPack.key)
            .putString(KEY_MUTED_EFFECTS, settings.mutedEffectsCsv)
            .putString(KEY_EFFECT_PACKS, settings.effectPacksJson)
            .apply()
    }
}
