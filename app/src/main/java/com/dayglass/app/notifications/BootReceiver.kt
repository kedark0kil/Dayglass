package com.dayglass.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dayglass.app.data.local.DayglassDatabase
import com.dayglass.app.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED
        ) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferencesRepository(context).preferencesFlow.first()
                val reminders = DayglassDatabase.getInstance(context)
                    .reminderDao()
                    .getAllEnabledReminders()
                ReminderScheduler.rescheduleAll(context, reminders, prefs.notificationsEnabled)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
