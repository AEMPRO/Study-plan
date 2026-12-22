package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.DateUtils
import com.example.data.DaySchedule
import com.example.data.Lecture
import com.example.data.PlannerSettings
import com.example.data.SlotType
import java.util.Calendar

class NotificationScheduler(private val context: Context) {

    private val alarmManager: AlarmManager
        get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private val registryPrefs
        get() = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val alarmLock = Any()

    fun canScheduleExact(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun rescheduleAll(
        schedule: List<DaySchedule>,
        lectures: List<Lecture>,
        settings: PlannerSettings
    ) = synchronized(alarmLock) {
        cancelAllRegistered()
        if (!settings.notificationsEnabled && !settings.morningSummaryEnabled) return@synchronized

        val now = System.currentTimeMillis()
        val registeredIds = mutableSetOf<String>()
        val lecById = lectures.associateBy { it.id }
        val accentInt = settings.accentColor.darkPrimaryHex.toInt()

        if (settings.notificationsEnabled) {
            val leadOffsets = buildList {
                add(settings.leadTimeMinutes.coerceAtLeast(0))
                if (settings.alsoAlertAtStart && settings.leadTimeMinutes > 0) {
                    add(0)
                }
            }.distinct()

            var scheduledCount = 0
            for (day in schedule) {
                if (day.isExamDay) continue
                for (slot in day.slots) {
                    if (slot.type != SlotType.STUDY && slot.type != SlotType.REVISION) continue
                    val startMin = slot.startMin ?: continue
                    val lecture = slot.lectureId?.let { lecById[it] }
                    if (slot.type == SlotType.STUDY && lecture?.isDone == true) continue

                    val isRevision = slot.type == SlotType.REVISION
                    val subjectLabel = slot.subject?.label ?: if (isRevision) "Revision" else "Study"
                    val startLabel = DateUtils.fmtMin(startMin)
                    val durationLabel = DateUtils.fmtDuration(slot.mins)
                    val videoLink = lecture?.link.orEmpty()

                    for (lead in leadOffsets) {
                        if (scheduledCount >= MAX_SCHEDULED_ALARMS) break
                        val triggerMillis = DateUtils.epochMillisFor(day.date, startMin) - (lead * 60_000L)
                        if (triggerMillis <= now + 5_000L) continue

                        val requestCode = stableRequestCode("${day.date}_${slot.orderIndex}_${slot.lectureId}_$lead")
                        val intent = Intent(context, LectureAlarmReceiver::class.java).apply {
                            putExtra(NotificationHelper.EXTRA_NOTIF_ID, requestCode)
                            putExtra(NotificationHelper.EXTRA_LECTURE_ID, slot.lectureId.orEmpty())
                            putExtra(NotificationHelper.EXTRA_TITLE, slot.title)
                            putExtra(NotificationHelper.EXTRA_SUBJECT, subjectLabel)
                            putExtra(NotificationHelper.EXTRA_START_LABEL, startLabel)
                            putExtra(NotificationHelper.EXTRA_DURATION_LABEL, durationLabel)
                            putExtra(NotificationHelper.EXTRA_VIDEO_LINK, videoLink)
                            putExtra(NotificationHelper.EXTRA_IS_REVISION, isRevision)
                            putExtra(NotificationHelper.EXTRA_LEAD_MINS, lead)
                            putExtra(NotificationHelper.EXTRA_IS_SNOOZED, false)
                            putExtra(NotificationHelper.EXTRA_ACCENT_COLOR, accentInt)
                        }
                        val pi = PendingIntent.getBroadcast(
                            context,
                            requestCode,
                            intent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        scheduleSingleAlarm(triggerMillis, pi)
                        registeredIds.add("L:$requestCode")
                        scheduledCount++
                    }
                }
            }
        }

        if (settings.morningSummaryEnabled) {
            scheduleNextMorningSummary(settings.morningSummaryHour, settings.morningSummaryMinute, accentInt)
            registeredIds.add("M:$MORNING_REQUEST_CODE")
        }

        registryPrefs.edit().putStringSet(KEY_IDS, registeredIds).apply()
    }

    fun scheduleNextMorningSummary(
        hour: Int,
        minute: Int,
        accentColorInt: Int = 0xFF34D399.toInt()
    ) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis() + 5_000L) {
                add(Calendar.DAY_OF_MONTH, 1)
            }
        }
        val intent = Intent(context, MorningSummaryReceiver::class.java).apply {
            putExtra(NotificationHelper.EXTRA_ACCENT_COLOR, accentColorInt)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            MORNING_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleSingleAlarm(cal.timeInMillis, pi)
    }

    fun scheduleSnoozeAlarm(
        notifId: Int,
        lectureId: String,
        title: String,
        subject: String,
        startLabel: String,
        durationLabel: String,
        videoLink: String,
        isRevision: Boolean,
        accentColorInt: Int = 0xFF34D399.toInt(),
        snoozeMinutes: Int = 10
    ) {
        val triggerMillis = System.currentTimeMillis() + snoozeMinutes * 60_000L
        val requestCode = 500_000 + ((notifId and 0x7FFFFFFF) % 200_000)
        val intent = Intent(context, LectureAlarmReceiver::class.java).apply {
            putExtra(NotificationHelper.EXTRA_NOTIF_ID, notifId)
            putExtra(NotificationHelper.EXTRA_LECTURE_ID, lectureId)
            putExtra(NotificationHelper.EXTRA_TITLE, title)
            putExtra(NotificationHelper.EXTRA_SUBJECT, subject)
            putExtra(NotificationHelper.EXTRA_START_LABEL, startLabel)
            putExtra(NotificationHelper.EXTRA_DURATION_LABEL, durationLabel)
            putExtra(NotificationHelper.EXTRA_VIDEO_LINK, videoLink)
            putExtra(NotificationHelper.EXTRA_IS_REVISION, isRevision)
            putExtra(NotificationHelper.EXTRA_LEAD_MINS, 0)
            putExtra(NotificationHelper.EXTRA_IS_SNOOZED, true)
            putExtra(NotificationHelper.EXTRA_ACCENT_COLOR, accentColorInt)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleSingleAlarm(triggerMillis, pi)
    }

    private fun scheduleSingleAlarm(triggerMillis: Long, pendingIntent: PendingIntent) {
        try {
            if (canScheduleExact()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerMillis,
                pendingIntent
            )
        }
    }

    private fun cancelAllRegistered() {
        val existing = registryPrefs.getStringSet(KEY_IDS, emptySet()).orEmpty()
        for (entry in existing) {
            if (entry.startsWith("L:")) {
                val rc = entry.removePrefix("L:").toIntOrNull() ?: continue
                val pi = PendingIntent.getBroadcast(
                    context,
                    rc,
                    Intent(context, LectureAlarmReceiver::class.java),
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )
                if (pi != null) {
                    alarmManager.cancel(pi)
                    pi.cancel()
                }
            } else if (entry.startsWith("M:")) {
                val pi = PendingIntent.getBroadcast(
                    context,
                    MORNING_REQUEST_CODE,
                    Intent(context, MorningSummaryReceiver::class.java),
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )
                if (pi != null) {
                    alarmManager.cancel(pi)
                    pi.cancel()
                }
            }
        }
        registryPrefs.edit().remove(KEY_IDS).apply()
    }

    private fun stableRequestCode(seed: String): Int {
        val raw = (seed.hashCode() and 0x7FFFFFFF) % 400_000
        return raw + 1_000
    }

    companion object {
        private const val PREFS_NAME = "repro_alarm_registry"
        private const val KEY_IDS = "registered_alarm_ids"
        private const val MORNING_REQUEST_CODE = 777_001
        private const val MAX_SCHEDULED_ALARMS = 120
    }
}
