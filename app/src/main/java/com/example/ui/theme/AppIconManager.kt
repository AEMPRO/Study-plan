package com.example.ui.theme

import android.app.UiModeManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.R
import com.example.data.AccentColorOption
import com.example.data.PlannerSettings

object AppIconManager {

    private const val PREFS_NAME = "launcher_icon_sync"
    private const val KEY_PENDING_ACCENT = "pending_accent"

    @Volatile
    private var suppressNextBackgroundSync: Boolean = false

    fun suppressNextBackgroundSync() {
        suppressNextBackgroundSync = true
    }

    fun clearBackgroundSyncSuppression() {
        suppressNextBackgroundSync = false
    }

    private fun launcherClassFor(accent: AccentColorOption): String = when (accent) {
        AccentColorOption.TEAL -> "com.example.LauncherTealActivity"
        AccentColorOption.ORANGE -> "com.example.LauncherOrangeActivity"
        AccentColorOption.LIME -> "com.example.LauncherLimeActivity"
        AccentColorOption.BLUE -> "com.example.LauncherBlueActivity"
        AccentColorOption.VIOLET -> "com.example.LauncherVioletActivity"
        AccentColorOption.DEEP_PURPLE -> "com.example.LauncherDeepPurpleActivity"
        AccentColorOption.PINK -> "com.example.LauncherPinkActivity"
        AccentColorOption.RED -> "com.example.LauncherRedActivity"
    }

    fun themeResFor(accent: AccentColorOption): Int = when (accent) {
        AccentColorOption.TEAL -> R.style.Theme_MyApplication_Teal
        AccentColorOption.ORANGE -> R.style.Theme_MyApplication_Orange
        AccentColorOption.LIME -> R.style.Theme_MyApplication_Lime
        AccentColorOption.BLUE -> R.style.Theme_MyApplication_Blue
        AccentColorOption.VIOLET -> R.style.Theme_MyApplication_Violet
        AccentColorOption.DEEP_PURPLE -> R.style.Theme_MyApplication_DeepPurple
        AccentColorOption.PINK -> R.style.Theme_MyApplication_Pink
        AccentColorOption.RED -> R.style.Theme_MyApplication_Red
    }

    /**
     * Records the chosen accent color so it is applied when the app goes to background.
     * Disabling the currently active launcher component while in the foreground causes Android
     * to force-kill the running task; deferring until background prevents any unexpected exit.
     */
    fun markLauncherIconPending(context: Context, accent: AccentColorOption) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PENDING_ACCENT, accent.key)
            .apply()
    }

    fun flushPendingLauncherIcon(context: Context) {
        if (suppressNextBackgroundSync) {
            suppressNextBackgroundSync = false
            return
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val pendingKey = prefs.getString(KEY_PENDING_ACCENT, null) ?: return
        val accent = AccentColorOption.fromKey(pendingKey)
        prefs.edit().remove(KEY_PENDING_ACCENT).apply()
        applyLauncherIconNow(context.applicationContext, accent)
    }

    private fun applyLauncherIconNow(context: Context, accent: AccentColorOption) {
        val pm = context.packageManager
        val targetClass = launcherClassFor(accent)
        val targetComponent = ComponentName(context, targetClass)

        // Enable target launcher FIRST so the app always keeps a valid MAIN/LAUNCHER entry.
        if (pm.getComponentEnabledSetting(targetComponent) != PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
            runCatching {
                pm.setComponentEnabledSetting(
                    targetComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
        }

        // Disable the remaining color entries afterwards.
        AccentColorOption.entries.forEach { option ->
            val cls = launcherClassFor(option)
            if (cls != targetClass) {
                val component = ComponentName(context, cls)
                if (pm.getComponentEnabledSetting(component) != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                    runCatching {
                        pm.setComponentEnabledSetting(
                            component,
                            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                            PackageManager.DONT_KILL_APP
                        )
                    }
                }
            }
        }
    }

    /**
     * Persists the app's Day/Night mode with Android 12+ UiModeManager so Screen 1 (system splash)
     * adapts automatically on cold launches as well.
     */
    fun applyNightMode(context: Context, isDarkMode: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val um = context.getSystemService(UiModeManager::class.java) ?: return@runCatching
                val desired = if (isDarkMode) UiModeManager.MODE_NIGHT_YES else UiModeManager.MODE_NIGHT_NO
                um.setApplicationNightMode(desired)
            }
        }
    }

    fun applySystemTheme(context: Context, settings: PlannerSettings) {
        SplashThemeCache.writeSettings(context, settings)
        markLauncherIconPending(context, settings.accentColor)
        applyNightMode(context, settings.isDarkMode)
    }
}
