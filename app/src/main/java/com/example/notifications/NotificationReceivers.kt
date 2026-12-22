package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.ReproPlannerApp
import com.example.data.DateUtils
import com.example.data.SlotType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class LectureAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val notifId = intent.getIntExtra(NotificationHelper.EXTRA_NOTIF_ID, 1001)
        val lectureId = intent.getStringExtra(NotificationHelper.EXTRA_LECTURE_ID).orEmpty().ifBlank { null }
        val title = intent.getStringExtra(NotificationHelper.EXTRA_TITLE) ?: "موعد مذاكرة"
        val subject = intent.getStringExtra(NotificationHelper.EXTRA_SUBJECT) ?: "Reproductive"
        val startLabel = intent.getStringExtra(NotificationHelper.EXTRA_START_LABEL).orEmpty()
        val durationLabel = intent.getStringExtra(NotificationHelper.EXTRA_DURATION_LABEL).orEmpty()
        val videoLink = intent.getStringExtra(NotificationHelper.EXTRA_VIDEO_LINK).orEmpty()
        val isRevision = intent.getBooleanExtra(NotificationHelper.EXTRA_IS_REVISION, false)
        val leadMins = intent.getIntExtra(NotificationHelper.EXTRA_LEAD_MINS, 10)
        val isSnoozed = intent.getBooleanExtra(NotificationHelper.EXTRA_IS_SNOOZED, false)
        val accentInt = intent.getIntExtra(NotificationHelper.EXTRA_ACCENT_COLOR, 0xFF34D399.toInt())

        if (!isRevision && lectureId != null && !isSnoozed) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repo = (context.applicationContext as ReproPlannerApp).repository
                    val lecture = repo.getLectures().find { it.id == lectureId }
                    if (lecture?.isDone != true) {
                        NotificationHelper.showLectureNotification(
                            context = context,
                            notifId = notifId,
                            lectureId = lectureId,
                            title = title,
                            subject = subject,
                            startLabel = startLabel,
                            durationLabel = durationLabel,
                            videoLink = videoLink,
                            isRevision = false,
                            leadMins = leadMins,
                            isSnoozed = false,
                            accentColorInt = accentInt
                        )
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        } else {
            NotificationHelper.showLectureNotification(
                context = context,
                notifId = notifId,
                lectureId = lectureId,
                title = title,
                subject = subject,
                startLabel = startLabel,
                durationLabel = durationLabel,
                videoLink = videoLink,
                isRevision = isRevision,
                leadMins = leadMins,
                isSnoozed = isSnoozed,
                accentColorInt = accentInt
            )
        }
    }
}

class MorningSummaryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as ReproPlannerApp
                val repo = app.repository
                val settings = repo.getSettings()
                if (!settings.morningSummaryEnabled) return@launch

                val accentInt = settings.accentColor.darkPrimaryHex.toInt()
                val schedule = repo.getSchedule()
                val lecturesById = repo.getLectures().associateBy { it.id }
                val today = DateUtils.todayStr()
                val day = schedule.find { it.date == today }

                if (day != null) {
                    if (day.isExamDay) {
                        NotificationHelper.showMorningSummaryNotification(
                            context = context,
                            title = "صباح الخير • يوم الامتحان",
                            body = "بالتوفيق في امتحان موديول Reproductive اليوم!",
                            bigText = "بالتوفيق في امتحان موديول Reproductive اليوم! راجع هدوءك وتوكل على الله.",
                            accentColorInt = accentInt
                        )
                    } else {
                        val activeItems = day.slots.filter { sl ->
                            (sl.type == SlotType.STUDY && (sl.lectureId?.let { lecturesById[it]?.isDone } != true)) ||
                                sl.type == SlotType.REVISION
                        }
                        if (activeItems.isNotEmpty()) {
                            val totalMins = activeItems.sumOf { it.mins }
                            val firstTime = activeItems.firstOrNull()?.startMin?.let { DateUtils.fmtMin(it) }.orEmpty()
                            val summaryLine = "${activeItems.size} مهام اليوم • ${DateUtils.fmtDuration(totalMins)}" +
                                if (firstTime.isNotBlank()) " • البداية $firstTime" else ""
                            val details = buildString {
                                append(summaryLine)
                                append("\n")
                                activeItems.take(4).forEach { sl ->
                                    val t = sl.startMin?.let { DateUtils.fmtMin(it) }.orEmpty()
                                    append("• $t — ${sl.title}\n")
                                }
                            }.trimEnd()
                            NotificationHelper.showMorningSummaryNotification(
                                context = context,
                                title = "خطة مذاكرة اليوم • Reproductive",
                                body = summaryLine,
                                bigText = details,
                                accentColorInt = accentInt
                            )
                        }
                    }
                }

                app.notificationScheduler.scheduleNextMorningSummary(
                    settings.morningSummaryHour,
                    settings.morningSummaryMinute,
                    accentInt
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val notifId = intent.getIntExtra(NotificationHelper.EXTRA_NOTIF_ID, 0)
        when (intent.action) {
            NotificationHelper.ACTION_MARK_DONE -> {
                val lectureId = intent.getStringExtra(NotificationHelper.EXTRA_LECTURE_ID).orEmpty()
                NotificationHelper.cancel(context, notifId)
                if (lectureId.isNotBlank()) {
                    val pendingResult = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val repo = (context.applicationContext as ReproPlannerApp).repository
                            repo.setLectureAllDone(lectureId, true)
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }

            NotificationHelper.ACTION_SNOOZE -> {
                NotificationHelper.cancel(context, notifId)
                val app = context.applicationContext as ReproPlannerApp
                app.notificationScheduler.scheduleSnoozeAlarm(
                    notifId = notifId,
                    lectureId = intent.getStringExtra(NotificationHelper.EXTRA_LECTURE_ID).orEmpty(),
                    title = intent.getStringExtra(NotificationHelper.EXTRA_TITLE) ?: "موعد مذاكرة",
                    subject = intent.getStringExtra(NotificationHelper.EXTRA_SUBJECT) ?: "Reproductive",
                    startLabel = intent.getStringExtra(NotificationHelper.EXTRA_START_LABEL).orEmpty(),
                    durationLabel = intent.getStringExtra(NotificationHelper.EXTRA_DURATION_LABEL).orEmpty(),
                    videoLink = intent.getStringExtra(NotificationHelper.EXTRA_VIDEO_LINK).orEmpty(),
                    isRevision = intent.getBooleanExtra(NotificationHelper.EXTRA_IS_REVISION, false),
                    accentColorInt = intent.getIntExtra(NotificationHelper.EXTRA_ACCENT_COLOR, 0xFF34D399.toInt()),
                    snoozeMinutes = 10
                )
            }
        }
    }
}

class BootRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = (context.applicationContext as ReproPlannerApp).repository
                repo.rescheduleNotificationsNow()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
