package app.inkmaster.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.inkmaster.data.SettingsStore

/**
 * Restores the daily reminder after a reboot or an app update, since the
 * system clears alarms in both cases. Does nothing when reminders are off.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val settings = SettingsStore(context).load()
        val scheduler = ReminderScheduler(context)
        if (settings.remindersEnabled) scheduler.sync(settings) else scheduler.cancel()
    }
}
