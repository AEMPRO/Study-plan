package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.plannerDataStore by preferencesDataStore(name = "repro_planner_prefs")

class PreferencesStore(private val context: Context) {

    private object Keys {
        val MODE = stringPreferencesKey("mode")
        val IS_DARK = booleanPreferencesKey("is_dark_mode")
        val THEME_STYLE = stringPreferencesKey("theme_style")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val VIDEO_SPEED = doublePreferencesKey("video_speed")
        val KPI_VISIBLE = booleanPreferencesKey("kpi_visible")
        val REQ_CHECKS = stringPreferencesKey("req_checks_csv")
        val START_DATE = stringPreferencesKey("start_date")
        val EXAM_DATE = stringPreferencesKey("exam_date")
        val NORMAL_START = stringPreferencesKey("normal_start")
        val NORMAL_END = stringPreferencesKey("normal_end")
        val SOUND_MUTED = booleanPreferencesKey("sound_muted")
        val SOUND_PACK = stringPreferencesKey("sound_pack")
        val MUTED_EFFECTS = stringPreferencesKey("muted_effects_csv")
        val EFFECT_PACKS = stringPreferencesKey("effect_packs_json")
        val SUBJECT_QUIZ_SECS = stringPreferencesKey("subject_quiz_secs_json")
        val NOTIF_ENABLED = booleanPreferencesKey("notif_enabled")
        val LEAD_TIME_MIN = intPreferencesKey("lead_time_min")
        val ALSO_AT_START = booleanPreferencesKey("also_at_start")
        val MORNING_ENABLED = booleanPreferencesKey("morning_enabled")
        val MORNING_HOUR = intPreferencesKey("morning_hour")
        val MORNING_MINUTE = intPreferencesKey("morning_minute")
        val SNAPSHOT_JSON = stringPreferencesKey("latest_snapshot_json")
        val SEEDED_MISTAKES = booleanPreferencesKey("seeded_mistakes_v2")
    }

    private fun readSettings(prefs: Preferences): PlannerSettings = PlannerSettings(
        mode = StudyMode.fromKey(prefs[Keys.MODE]),
        isDarkMode = prefs[Keys.IS_DARK] ?: true,
        themeStyle = AppThemeStyle.fromKey(prefs[Keys.THEME_STYLE]),
        accentColor = AccentColorOption.fromKey(prefs[Keys.ACCENT_COLOR]),
        videoSpeed = prefs[Keys.VIDEO_SPEED] ?: 1.0,
        kpiVisible = prefs[Keys.KPI_VISIBLE] ?: true,
        reqChecksCsv = prefs[Keys.REQ_CHECKS] ?: "r1",
        startDate = prefs[Keys.START_DATE] ?: "2026-12-19",
        examDate = prefs[Keys.EXAM_DATE] ?: "2027-01-03",
        normalStart = prefs[Keys.NORMAL_START] ?: "11:00",
        normalEnd = prefs[Keys.NORMAL_END] ?: "21:00",
        soundMuted = prefs[Keys.SOUND_MUTED] ?: false,
        soundPack = SoundPack.fromKey(prefs[Keys.SOUND_PACK]),
        mutedEffectsCsv = prefs[Keys.MUTED_EFFECTS] ?: "",
        effectPacksJson = prefs[Keys.EFFECT_PACKS] ?: "{}",
        subjectQuizSecsJson = prefs[Keys.SUBJECT_QUIZ_SECS] ?: "{}",
        notificationsEnabled = prefs[Keys.NOTIF_ENABLED] ?: true,
        leadTimeMinutes = prefs[Keys.LEAD_TIME_MIN] ?: 10,
        alsoAlertAtStart = prefs[Keys.ALSO_AT_START] ?: false,
        morningSummaryEnabled = prefs[Keys.MORNING_ENABLED] ?: true,
        morningSummaryHour = prefs[Keys.MORNING_HOUR] ?: 8,
        morningSummaryMinute = prefs[Keys.MORNING_MINUTE] ?: 0
    )

    val settingsFlow: Flow<PlannerSettings> = context.plannerDataStore.data.map { readSettings(it) }

    suspend fun getSettings(): PlannerSettings = settingsFlow.first()

    suspend fun hasSeededMistakes(): Boolean =
        context.plannerDataStore.data.first()[Keys.SEEDED_MISTAKES] ?: false

    suspend fun markSeededMistakes() {
        context.plannerDataStore.edit { it[Keys.SEEDED_MISTAKES] = true }
    }

    suspend fun saveSnapshotJson(json: String) {
        context.plannerDataStore.edit { it[Keys.SNAPSHOT_JSON] = json }
    }

    suspend fun getSnapshotJson(): String? =
        context.plannerDataStore.data.first()[Keys.SNAPSHOT_JSON]

    suspend fun update(transform: (PlannerSettings) -> PlannerSettings) {
        context.plannerDataStore.edit { prefs ->
            val next = transform(readSettings(prefs))
            prefs[Keys.MODE] = next.mode.key
            prefs[Keys.IS_DARK] = next.isDarkMode
            prefs[Keys.THEME_STYLE] = next.themeStyle.key
            prefs[Keys.ACCENT_COLOR] = next.accentColor.key
            prefs[Keys.VIDEO_SPEED] = next.videoSpeed
            prefs[Keys.KPI_VISIBLE] = next.kpiVisible
            prefs[Keys.REQ_CHECKS] = next.reqChecksCsv
            prefs[Keys.START_DATE] = next.startDate
            prefs[Keys.EXAM_DATE] = next.examDate
            prefs[Keys.NORMAL_START] = next.normalStart
            prefs[Keys.NORMAL_END] = next.normalEnd
            prefs[Keys.SOUND_MUTED] = next.soundMuted
            prefs[Keys.SOUND_PACK] = next.soundPack.key
            prefs[Keys.MUTED_EFFECTS] = next.mutedEffectsCsv
            prefs[Keys.EFFECT_PACKS] = next.effectPacksJson
            prefs[Keys.SUBJECT_QUIZ_SECS] = next.subjectQuizSecsJson
            prefs[Keys.NOTIF_ENABLED] = next.notificationsEnabled
            prefs[Keys.LEAD_TIME_MIN] = next.leadTimeMinutes
            prefs[Keys.ALSO_AT_START] = next.alsoAlertAtStart
            prefs[Keys.MORNING_ENABLED] = next.morningSummaryEnabled
            prefs[Keys.MORNING_HOUR] = next.morningSummaryHour
            prefs[Keys.MORNING_MINUTE] = next.morningSummaryMinute
            com.example.ui.theme.SplashThemeCache.writeSettings(context, next)
        }
    }
}
