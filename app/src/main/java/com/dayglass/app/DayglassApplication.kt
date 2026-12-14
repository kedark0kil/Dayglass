package com.dayglass.app

import android.app.Application
import com.dayglass.app.data.backup.BackupManager
import com.dayglass.app.data.local.DayglassDatabase
import com.dayglass.app.data.preferences.UserPreferencesRepository
import com.dayglass.app.data.repository.DayglassRepository
import com.dayglass.app.notifications.ReminderScheduler

class DayglassApplication : Application() {

    val database: DayglassDatabase by lazy { DayglassDatabase.getInstance(this) }
    val repository: DayglassRepository by lazy { DayglassRepository(database) }
    val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(this) }
    val backupManager: BackupManager by lazy { BackupManager(database) }

    override fun onCreate() {
        super.onCreate()
        ReminderScheduler.ensureNotificationChannel(this)
    }
}
