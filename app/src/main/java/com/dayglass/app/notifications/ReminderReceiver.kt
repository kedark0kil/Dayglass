package com.dayglass.app.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.dayglass.app.MainActivity
import com.dayglass.app.R
import com.dayglass.app.data.local.DayglassDatabase
import com.dayglass.app.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_DISMISS = "com.dayglass.app.ACTION_DISMISS_REMINDER"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getLongExtra(ReminderScheduler.EXTRA_REMINDER_ID, -1L)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (intent.action == ACTION_DISMISS) {
            AlarmSoundPlayer.stop()
            if (reminderId > 0) {
                manager.cancel(reminderId.toInt())
            }
            return
        }

        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "Dayglass Alarm"
        val message = intent.getStringExtra(ReminderScheduler.EXTRA_MESSAGE).orEmpty()
        val isDaily = intent.getBooleanExtra(ReminderScheduler.EXTRA_IS_DAILY, false)
        val targetType = intent.getStringExtra(ReminderScheduler.EXTRA_TARGET_TYPE).orEmpty()
        val targetId = intent.getLongExtra(ReminderScheduler.EXTRA_TARGET_ID, -1L)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferencesRepository(context).preferencesFlow.first()

                if (ReminderScheduler.hasNotificationPermission(context)) {
                    ReminderScheduler.ensureNotificationChannel(context)
                    val openAppIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                    val contentIntent = PendingIntent.getActivity(
                        context,
                        reminderId.toInt(),
                        openAppIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    val dismissIntent = Intent(context, ReminderReceiver::class.java).apply {
                        action = ACTION_DISMISS
                        putExtra(ReminderScheduler.EXTRA_REMINDER_ID, reminderId)
                    }
                    val dismissPendingIntent = PendingIntent.getBroadcast(
                        context,
                        (reminderId.toInt() + 100_000),
                        dismissIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_launcher_foreground)
                        .setContentTitle(title)
                        .setContentText(message.ifBlank { "Scheduled in Dayglass" })
                        .setPriority(NotificationCompat.PRIORITY_MAX)
                        .setCategory(NotificationCompat.CATEGORY_ALARM)
                        .setVibrate(longArrayOf(0, 500, 250, 500, 250, 500))
                        .setAutoCancel(true)
                        .setContentIntent(contentIntent)
                        .setDeleteIntent(dismissPendingIntent)
                        .addAction(0, "Dismiss", dismissPendingIntent)
                        .build()

                    manager.notify(reminderId.toInt(), notification)
                    AlarmSoundPlayer.play(context, prefs.reminderToneUri)
                }

                if (isDaily && reminderId > 0) {
                    val db = DayglassDatabase.getInstance(context)
                    val reminder = db.reminderDao().getReminderForTarget(targetType, targetId)
                    if (reminder != null && reminder.isEnabled && prefs.notificationsEnabled) {
                        val nextTrigger = ReminderScheduler.nextDailyTriggerMillis(
                            reminder.triggerAtMillis,
                            System.currentTimeMillis()
                        )
                        val nextDay = reminder.copy(triggerAtMillis = nextTrigger)
                        db.reminderDao().updateReminder(nextDay)
                        ReminderScheduler.scheduleReminder(context, nextDay, true)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
