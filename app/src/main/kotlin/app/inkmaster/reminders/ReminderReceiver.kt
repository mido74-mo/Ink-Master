package app.inkmaster.reminders

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import app.inkmaster.MainActivity
import app.inkmaster.R
import app.inkmaster.data.SettingsStore

/**
 * Receives the daily reminder alarm, posts a local notification when the user
 * allowed notifications, and schedules the following day's alarm.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ReminderScheduler.ACTION_REMINDER) return
        val settings = SettingsStore(context).load()
        val scheduler = ReminderScheduler(context)
        if (!settings.remindersEnabled) {
            scheduler.cancel()
            return
        }
        notifyIfAllowed(context)
        // Schedule relative to now + a small guard so the same past trigger
        // time can never be scheduled again.
        scheduler.scheduleNext(
            settings.reminderHour,
            settings.reminderMinute,
            System.currentTimeMillis() + GUARD_MILLIS
        )
    }

    private fun notifyIfAllowed(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Practice reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "A daily reminder to review due characters."
        }
        manager.createNotificationChannel(channel)
        val allowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!allowed) return
        runCatching {
            manager.notify(NOTIFICATION_ID, buildNotification(context))
        }
    }

    private fun buildNotification(context: Context): Notification {
        val open = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context,
            0,
            open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_ink)
            .setContentTitle("Time to practice")
            .setContentText("Review your due characters in Ink Master.")
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_REMINDER)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "ink_reminders"
        const val NOTIFICATION_ID = 1001
        private const val GUARD_MILLIS = 60_000L
    }
}
