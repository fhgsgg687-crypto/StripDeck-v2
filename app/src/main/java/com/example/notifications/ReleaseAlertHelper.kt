package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.SavedWorldComic
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object ReleaseAlertHelper {
    const val CHANNEL_ID = "stripdeck_release_alerts"
    const val EXTRA_TITLE = "extra_comic_title"
    const val EXTRA_DATE = "extra_release_date"
    const val EXTRA_COMIC_ID = "extra_comic_id"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Pull List Release Alerts",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Reminders on comic release dates and upcoming Pull List drops"
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun parseReleaseDateTriggerMillis(dateText: String, nowMillis: Long = System.currentTimeMillis()): Long? {
        val clean = dateText.trim()
        if (clean.isBlank()) return null
        val patterns = listOf(
            "yyyy-MM-dd",
            "MMMM d, yyyy",
            "MMM d, yyyy",
            "MMMM d yyyy",
            "MMM d yyyy",
            "MM/dd/yyyy",
            "MMM yyyy",
            "MMMM yyyy"
        )
        for (pattern in patterns) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }.parse(clean)
            }.getOrNull()
            if (parsed != null) {
                val cal = Calendar.getInstance().apply {
                    time = parsed
                    set(Calendar.HOUR_OF_DAY, 9)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                }
                if (cal.timeInMillis > nowMillis) {
                    return cal.timeInMillis
                }
                // Release date already passed or is today -> schedule quick reminder 15s later if requested
                return nowMillis + 15_000L
            }
        }
        return null
    }

    fun scheduleComicReleaseAlert(
        context: Context,
        comicId: String,
        comicTitle: String,
        releaseDate: String
    ): Boolean {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        val triggerMs = parseReleaseDateTriggerMillis(releaseDate)
            ?: (System.currentTimeMillis() + 60_000L)

        val intent = Intent(context, ReleaseAlertReceiver::class.java).apply {
            putExtra(EXTRA_COMIC_ID, comicId)
            putExtra(EXTRA_TITLE, comicTitle)
            putExtra(EXTRA_DATE, releaseDate)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            comicId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        // Use Play-policy-compliant inexact AlarmManager scheduling (never SCHEDULE_EXACT_ALARM)
        alarmManager.set(AlarmManager.RTC_WAKEUP, triggerMs, pi)
        return true
    }

    fun cancelComicReleaseAlert(context: Context, comicId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReleaseAlertReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            comicId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    fun postSingleIssueNotification(
        context: Context,
        comicId: String,
        title: String,
        releaseDate: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            context,
            comicId.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Release Day Alert: $title")
            .setContentText("Scheduled release: $releaseDate • Pull List Reminder")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("$title is tracked for $releaseDate in your StripDeck Pull List.")
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(comicId.hashCode(), notification)
        }
    }

    fun postPullListDigestNotification(
        context: Context,
        savedComics: List<SavedWorldComic>,
        alertEnabledIds: Set<String>
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val prioritized = savedComics.filter { it.id in alertEnabledIds || it.alertEnabled }
            .ifEmpty { savedComics }
            .take(5)

        val summaryText = if (prioritized.isEmpty()) {
            "Add comics to your Pull List or 6M Radar to track release days."
        } else {
            prioritized.joinToString("\n") { "• ${it.title} (${it.yearOrDate})" }
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            context,
            9010,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("StripDeck Pull List (${prioritized.size} Alert${if (prioritized.size == 1) "" else "s"} Active)")
            .setContentText(
                prioritized.firstOrNull()?.let { "${it.title} • ${it.yearOrDate}" }
                    ?: "Release day reminders are active"
            )
            .setStyle(NotificationCompat.BigTextStyle().bigText(summaryText))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(9010, notification)
        }
        return true
    }
}
