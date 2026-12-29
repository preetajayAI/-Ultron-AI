package com.ultron.ai.action

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.ultron.ai.MainActivity
import com.ultron.ai.R
import com.ultron.ai.data.Reminder
import com.ultron.ai.data.UltronDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private const val CHANNEL = "reminders"

object ReminderScheduler {
    fun canNotify(context: Context) = NotificationManagerCompat.from(context).areNotificationsEnabled()

    private fun pending(context: Context, reminder: Reminder): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
            .putExtra("id", reminder.id)
            .putExtra("text", reminder.text)
        return PendingIntent.getBroadcast(
            context, reminder.id.toInt(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** Returns true if the alarm is exact, false if Android may delay it. */
    fun schedule(context: Context, reminder: Reminder): Boolean {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val exact = Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()
        val operation = pending(context, reminder)
        if (exact) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.triggerAt, operation)
        else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.triggerAt, operation)
        return exact
    }

    fun cancel(context: Context, reminder: Reminder) {
        context.getSystemService(AlarmManager::class.java).cancel(pending(context, reminder))
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra("id", 0)
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Reminders", NotificationManager.IMPORTANCE_HIGH))
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_mic)
            .setContentTitle("ULTRON reminder")
            .setContentText(intent.getStringExtra("text"))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            manager.notify(id.toInt(), notification)
        } catch (e: SecurityException) {
            return
        }
        val done = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                UltronDatabase.get(context).dao().deleteReminder(id)
            } finally {
                done.finish()
            }
        }
    }
}

/** Alarms are lost on reboot, so schedule them again. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val done = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                UltronDatabase.get(context).dao().allReminders().forEach {
                    ReminderScheduler.schedule(context, it)
                }
            } finally {
                done.finish()
            }
        }
    }
}
