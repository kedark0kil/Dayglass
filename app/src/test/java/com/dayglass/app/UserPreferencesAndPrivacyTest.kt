package com.dayglass.app

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.dayglass.app.data.local.entity.ReminderEntity
import com.dayglass.app.data.model.DateFormatOption
import com.dayglass.app.data.model.ThemeMode
import com.dayglass.app.data.model.WeekStartDay
import com.dayglass.app.data.preferences.UserPreferencesRepository
import com.dayglass.app.notifications.ReminderScheduler
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows

@RunWith(RobolectricTestRunner::class)
class UserPreferencesAndPrivacyTest {

    @Test
    fun appManifestDoesNotRequestInternetPermission() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val permissions = pkgInfo.requestedPermissions?.toList().orEmpty()
        assertFalse(
            "Dayglass must NEVER request INTERNET permission",
            permissions.contains(Manifest.permission.INTERNET)
        )
    }

    @Test
    fun dataStorePersistsThemeAndCalendarPreferences() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsRepo = UserPreferencesRepository(context)

        prefsRepo.setThemeMode(ThemeMode.LIGHT)
        prefsRepo.setWeekStartDay(WeekStartDay.SUNDAY)
        prefsRepo.setDateFormat(DateFormatOption.YYYY_MM_DD)
        prefsRepo.setNotificationsEnabled(false)

        val loaded = prefsRepo.preferencesFlow.first()
        assertEquals(ThemeMode.LIGHT, loaded.themeMode)
        assertEquals(WeekStartDay.SUNDAY, loaded.weekStartDay)
        assertEquals(DateFormatOption.YYYY_MM_DD, loaded.dateFormat)
        assertFalse(loaded.notificationsEnabled)
    }

    @Test
    fun reminderSchedulerSchedulesAndCancelsLocalAlarms() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarmManager = Shadows.shadowOf(alarmManager)

        val reminder = ReminderEntity(
            id = 42L,
            targetType = "TASK",
            targetId = 10L,
            title = "Standup",
            triggerAtMillis = System.currentTimeMillis() + 3_600_000L,
            isEnabled = true
        )

        ReminderScheduler.scheduleReminder(context, reminder, globalNotificationsEnabled = true)
        assertNotNull(shadowAlarmManager.nextScheduledAlarm)

        ReminderScheduler.cancelReminder(context, 42L)
        assertNull(shadowAlarmManager.nextScheduledAlarm)
    }
}
