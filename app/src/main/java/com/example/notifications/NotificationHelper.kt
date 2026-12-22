package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.Subject

object NotificationHelper {
    const val CHANNEL_LECTURES = "repro_lectures_reminders_custom"
    const val CHANNEL_MORNING = "repro_morning_summary_custom"

    const val ACTION_MARK_DONE = "com.example.notifications.ACTION_MARK_DONE"
    const val ACTION_SNOOZE = "com.example.notifications.ACTION_SNOOZE"

    const val EXTRA_NOTIF_ID = "extra_notif_id"
    const val EXTRA_LECTURE_ID = "extra_lecture_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_SUBJECT = "extra_subject"
    const val EXTRA_START_LABEL = "extra_start_label"
    const val EXTRA_DURATION_LABEL = "extra_duration_label"
    const val EXTRA_VIDEO_LINK = "extra_video_link"
    const val EXTRA_IS_REVISION = "extra_is_revision"
    const val EXTRA_LEAD_MINS = "extra_lead_mins"
    const val EXTRA_IS_SNOOZED = "extra_is_snoozed"
    const val EXTRA_ACCENT_COLOR = "extra_accent_color"

    const val MORNING_NOTIF_ID = 900_001

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val lectureChannel = NotificationChannel(
            CHANNEL_LECTURES,
            context.getString(R.string.notif_channel_lectures_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_lectures_desc)
            enableVibration(true)
            enableLights(true)
        }

        val morningChannel = NotificationChannel(
            CHANNEL_MORNING,
            context.getString(R.string.notif_channel_morning_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notif_channel_morning_desc)
        }

        nm.createNotificationChannel(lectureChannel)
        nm.createNotificationChannel(morningChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    private fun resolveSubjectColorInt(subject: String, accentInt: Int): Int {
        val subj = Subject.entries.find { it.key.equals(subject, ignoreCase = true) }
        return subj?.hex?.toInt() ?: accentInt
    }

    fun showLectureNotification(
        context: Context,
        notifId: Int,
        lectureId: String?,
        title: String,
        subject: String,
        startLabel: String,
        durationLabel: String,
        videoLink: String,
        isRevision: Boolean,
        leadMins: Int,
        isSnoozed: Boolean = false,
        accentColorInt: Int = 0xFF34D399.toInt()
    ) {
        if (!hasNotificationPermission(context)) return
        createChannels(context)

        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            context,
            notifId,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stripeColor = resolveSubjectColorInt(subject, accentColorInt)
        val badgeText = when {
            isSnoozed -> "مؤجل"
            leadMins > 0 -> "بعد $leadMins د"
            else -> "الآن"
        }
        val subjectLine = when {
            isRevision -> "مراجعة • $subject"
            isSnoozed -> "$subject • تذكير مؤجل"
            else -> "$subject • تذكير محاضرة"
        }
        val metaLine = buildString {
            if (startLabel.isNotBlank()) append("الموعد $startLabel")
            if (startLabel.isNotBlank() && durationLabel.isNotBlank()) append(" • ")
            if (durationLabel.isNotBlank()) append("المدة $durationLabel")
        }.ifBlank { "اضغط لفتح خطة اليوم" }

        // Collapsed custom RemoteViews card
        val collapsedView = RemoteViews(context.packageName, R.layout.notif_custom_lecture).apply {
            setInt(R.id.notif_accent_stripe, "setBackgroundColor", stripeColor)
            setInt(R.id.notif_brand_mark, "setColorFilter", accentColorInt)
            setTextViewText(R.id.notif_subject_chip, subject)
            setTextColor(R.id.notif_subject_chip, stripeColor)
            setTextViewText(R.id.notif_countdown_pill, badgeText)
            setTextViewText(R.id.notif_title, title)
            setTextViewText(R.id.notif_meta, metaLine)
        }

        // Expanded custom RemoteViews card with styled pill action buttons
        val expandedView = RemoteViews(context.packageName, R.layout.notif_custom_lecture_expanded).apply {
            setInt(R.id.notif_accent_stripe, "setBackgroundColor", stripeColor)
            setInt(R.id.notif_brand_mark, "setColorFilter", accentColorInt)
            setTextViewText(R.id.notif_subject_chip, subjectLine)
            setTextColor(R.id.notif_subject_chip, stripeColor)
            setTextViewText(R.id.notif_countdown_pill, badgeText)
            setTextViewText(R.id.notif_title, title)
            setTextViewText(R.id.notif_meta, metaLine)
            setTextColor(R.id.notif_btn_done, accentColorInt)

            if (videoLink.isNotBlank()) {
                val watchIntent = Intent(Intent.ACTION_VIEW, Uri.parse(videoLink)).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                val watchPi = PendingIntent.getActivity(
                    context,
                    notifId + 10_000,
                    watchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                setViewVisibility(R.id.notif_btn_watch, View.VISIBLE)
                setOnClickPendingIntent(R.id.notif_btn_watch, watchPi)
            } else {
                setViewVisibility(R.id.notif_btn_watch, View.GONE)
            }

            val snoozeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                action = ACTION_SNOOZE
                putExtra(EXTRA_NOTIF_ID, notifId)
                putExtra(EXTRA_LECTURE_ID, lectureId.orEmpty())
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_SUBJECT, subject)
                putExtra(EXTRA_START_LABEL, startLabel)
                putExtra(EXTRA_DURATION_LABEL, durationLabel)
                putExtra(EXTRA_VIDEO_LINK, videoLink)
                putExtra(EXTRA_IS_REVISION, isRevision)
                putExtra(EXTRA_ACCENT_COLOR, accentColorInt)
            }
            val snoozePi = PendingIntent.getBroadcast(
                context,
                notifId + 20_000,
                snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            setOnClickPendingIntent(R.id.notif_btn_snooze, snoozePi)

            if (!isRevision && !lectureId.isNullOrBlank()) {
                val doneIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                    action = ACTION_MARK_DONE
                    putExtra(EXTRA_NOTIF_ID, notifId)
                    putExtra(EXTRA_LECTURE_ID, lectureId)
                }
                val donePi = PendingIntent.getBroadcast(
                    context,
                    notifId + 30_000,
                    doneIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                setViewVisibility(R.id.notif_btn_done, View.VISIBLE)
                setOnClickPendingIntent(R.id.notif_btn_done, donePi)
            } else {
                setViewVisibility(R.id.notif_btn_done, View.GONE)
            }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_LECTURES)
            .setSmallIcon(R.drawable.ic_stat_study)
            .setContentTitle("$subject • $badgeText")
            .setContentText(title)
            .setCustomContentView(collapsedView)
            .setCustomBigContentView(expandedView)
            .setCustomHeadsUpContentView(expandedView)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setColor(accentColorInt)
            .setContentIntent(contentPi)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        } catch (_: SecurityException) {
            // Permission revoked right before posting.
        }
    }

    fun showMorningSummaryNotification(
        context: Context,
        title: String,
        body: String,
        bigText: String,
        accentColorInt: Int = 0xFF34D399.toInt()
    ) {
        if (!hasNotificationPermission(context)) return
        createChannels(context)

        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            context,
            MORNING_NOTIF_ID,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val customMorning = RemoteViews(context.packageName, R.layout.notif_custom_morning).apply {
            setInt(R.id.notif_morning_stripe, "setBackgroundColor", accentColorInt)
            setInt(R.id.notif_morning_brand_mark, "setColorFilter", accentColorInt)
            setTextViewText(R.id.notif_morning_title, title)
            setTextViewText(R.id.notif_morning_body, bigText)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_MORNING)
            .setSmallIcon(R.drawable.ic_stat_study)
            .setContentTitle(title)
            .setContentText(body)
            .setCustomContentView(customMorning)
            .setCustomBigContentView(customMorning)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setColor(accentColorInt)
            .setContentIntent(contentPi)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(MORNING_NOTIF_ID, notification)
        } catch (_: SecurityException) {
            // Ignored gracefully
        }
    }

    fun showTestNotification(context: Context, accentColorInt: Int = 0xFF34D399.toInt()) {
        showLectureNotification(
            context = context,
            notifId = 888_888,
            lectureId = null,
            title = "Oogenesis + ovarian cycle",
            subject = "Physiology",
            startLabel = "11:00 ص",
            durationLabel = "4س 30د",
            videoLink = "https://www.youtube.com/watch?v=LHEwaWbaBKM&t=42",
            isRevision = false,
            leadMins = 10,
            isSnoozed = false,
            accentColorInt = accentColorInt
        )
    }

    fun cancel(context: Context, notifId: Int) {
        NotificationManagerCompat.from(context).cancel(notifId)
    }
}
