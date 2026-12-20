package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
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
        val START_DATE = stringPreferencesKey("start_date")
        val EXAM_DATE = stringPreferencesKey("exam_date")
        val NORMAL_START = stringPreferencesKey("normal_start")
        val NORMAL_END = stringPreferencesKey("normal_end")
        val SOUND_MUTED = booleanPreferencesKey("sound_muted")
        val NOTIF_ENABLED = booleanPreferencesKey("notif_enabled")
        val LEAD_TIME_MIN = intPreferencesKey("lead_time_min")
        val ALSO_AT_START = booleanPreferencesKey("also_at_start")
        val MORNING_ENABLED = booleanPreferencesKey("morning_enabled")
        val MORNING_HOUR = intPreferencesKey("morning_hour")
        val MORNING_MINUTE = intPreferencesKey("morning_minute")
    }

    val settingsFlow: Flow<PlannerSettings> = context.plannerDataStore.data.map { prefs ->
        PlannerSettings(
            mode = StudyMode.fromKey(prefs[Keys.MODE]),
            startDate = prefs[Keys.START_DATE] ?: "2026-12-19",
            examDate = prefs[Keys.EXAM_DATE] ?: "2027-01-03",
            normalStart = prefs[Keys.NORMAL_START] ?: "11:00",
            normalEnd = prefs[Keys.NORMAL_END] ?: "21:00",
            soundMuted = prefs[Keys.SOUND_MUTED] ?: false,
            notificationsEnabled = prefs[Keys.NOTIF_ENABLED] ?: true,
            leadTimeMinutes = prefs[Keys.LEAD_TIME_MIN] ?: 10,
            alsoAlertAtStart = prefs[Keys.ALSO_AT_START] ?: false,
            morningSummaryEnabled = prefs[Keys.MORNING_ENABLED] ?: true,
            morningSummaryHour = prefs[Keys.MORNING_HOUR] ?: 8,
            morningSummaryMinute = prefs[Keys.MORNING_MINUTE] ?: 0
        )
    }

    suspend fun getSettings(): PlannerSettings = settingsFlow.first()

    suspend fun update(transform: (PlannerSettings) -> PlannerSettings) {
        context.plannerDataStore.edit { prefs ->
            val current = PlannerSettings(
                mode = StudyMode.fromKey(prefs[Keys.MODE]),
                startDate = prefs[Keys.START_DATE] ?: "2026-12-19",
                examDate = prefs[Keys.EXAM_DATE] ?: "2027-01-03",
                normalStart = prefs[Keys.NORMAL_START] ?: "11:00",
                normalEnd = prefs[Keys.NORMAL_END] ?: "21:00",
                soundMuted = prefs[Keys.SOUND_MUTED] ?: false,
                notificationsEnabled = prefs[Keys.NOTIF_ENABLED] ?: true,
                leadTimeMinutes = prefs[Keys.LEAD_TIME_MIN] ?: 10,
                alsoAlertAtStart = prefs[Keys.ALSO_AT_START] ?: false,
                morningSummaryEnabled = prefs[Keys.MORNING_ENABLED] ?: true,
                morningSummaryHour = prefs[Keys.MORNING_HOUR] ?: 8,
                morningSummaryMinute = prefs[Keys.MORNING_MINUTE] ?: 0
            )
            val next = transform(current)
            prefs[Keys.MODE] = next.mode.key
            prefs[Keys.START_DATE] = next.startDate
            prefs[Keys.EXAM_DATE] = next.examDate
            prefs[Keys.NORMAL_START] = next.normalStart
            prefs[Keys.NORMAL_END] = next.normalEnd
            prefs[Keys.SOUND_MUTED] = next.soundMuted
            prefs[Keys.NOTIF_ENABLED] = next.notificationsEnabled
            prefs[Keys.LEAD_TIME_MIN] = next.leadTimeMinutes
            prefs[Keys.ALSO_AT_START] = next.alsoAlertAtStart
            prefs[Keys.MORNING_ENABLED] = next.morningSummaryEnabled
            prefs[Keys.MORNING_HOUR] = next.morningSummaryHour
            prefs[Keys.MORNING_MINUTE] = next.morningSummaryMinute
        }
    }
}
