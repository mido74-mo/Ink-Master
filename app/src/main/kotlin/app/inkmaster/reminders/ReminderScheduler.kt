package app.inkmaster.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import app.inkmaster.data.AppSettings

/**
 * Schedules one inexact local alarm for the next reminder. Uses
 * setAndAllowWhileIdle so reminders still arrive in Doze, at the cost of the
 * system possibly delaying them by a few minutes. No exact-alarm permission.
 */
class ReminderScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    private fun reminderIntent(flags: Int): PendingIntent? =
        PendingIntent.getBroadcast(
            appContext,
            REQUEST_CODE,
            Intent(appContext, ReminderReceiver::class.java).setAction(ACTION_REMINDER),
            flags
        )

    /** Applies [settings] immediately: schedules when enabled, cancels when disabled. */
    fun sync(settings: AppSettings) {
        if (!settings.remindersEnabled) {
            cancel()
        } else {
            scheduleNext(settings.reminderHour, settings.reminderMinute, System.currentTimeMillis())
        }
    }

    fun cancel() {
        val manager = alarmManager ?: return
        val existing = reminderIntent(PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
        if (existing != null) {
            runCatching { manager.cancel(existing) }
            existing.cancel()
        }
    }

    fun scheduleNext(hour: Int, minute: Int, fromMillis: Long) {
        val manager = alarmManager ?: return
        val triggerAt = ReminderTime.nextTriggerMillis(fromMillis, hour, minute)
        val intent = reminderIntent(PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE) ?: return
        runCatching {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, intent)
        }
    }

    companion object {
        const val ACTION_REMINDER = "app.inkmaster.action.REMINDER"
        const val REQUEST_CODE = 4101
    }
}
