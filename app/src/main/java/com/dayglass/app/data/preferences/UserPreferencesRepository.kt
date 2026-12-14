package com.dayglass.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dayglass.app.data.model.DateFormatOption
import com.dayglass.app.data.model.ThemeMode
import com.dayglass.app.data.model.UiStyle
import com.dayglass.app.data.model.WeekStartDay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "dayglass_preferences")

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val uiStyle: UiStyle = UiStyle.NEUMORPHISM,
    val notificationsEnabled: Boolean = true,
    val defaultReminderHour: Int = 9,
    val defaultReminderMinute: Int = 0,
    val weekStartDay: WeekStartDay = WeekStartDay.MONDAY,
    val dateFormat: DateFormatOption = DateFormatOption.MMM_D_YYYY,
    val reminderToneUri: String? = null,
    val reminderToneName: String = "Default Alarm"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val UI_STYLE = stringPreferencesKey("ui_style")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val DEFAULT_REMINDER_HOUR = intPreferencesKey("default_reminder_hour")
        val DEFAULT_REMINDER_MINUTE = intPreferencesKey("default_reminder_minute")
        val WEEK_START_DAY = stringPreferencesKey("week_start_day")
        val DATE_FORMAT = stringPreferencesKey("date_format")
        val REMINDER_TONE_URI = stringPreferencesKey("reminder_tone_uri")
        val REMINDER_TONE_NAME = stringPreferencesKey("reminder_tone_name")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.DARK,
            uiStyle = prefs[Keys.UI_STYLE]?.let { runCatching { UiStyle.valueOf(it) }.getOrNull() }
                ?: UiStyle.NEUMORPHISM,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            defaultReminderHour = prefs[Keys.DEFAULT_REMINDER_HOUR] ?: 9,
            defaultReminderMinute = prefs[Keys.DEFAULT_REMINDER_MINUTE] ?: 0,
            weekStartDay = prefs[Keys.WEEK_START_DAY]?.let { runCatching { WeekStartDay.valueOf(it) }.getOrNull() }
                ?: WeekStartDay.MONDAY,
            dateFormat = prefs[Keys.DATE_FORMAT]?.let { runCatching { DateFormatOption.valueOf(it) }.getOrNull() }
                ?: DateFormatOption.MMM_D_YYYY,
            reminderToneUri = prefs[Keys.REMINDER_TONE_URI],
            reminderToneName = prefs[Keys.REMINDER_TONE_NAME] ?: "Default Alarm"
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setUiStyle(style: UiStyle) {
        context.dataStore.edit { it[Keys.UI_STYLE] = style.name }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setDefaultReminderTime(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.DEFAULT_REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[Keys.DEFAULT_REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setWeekStartDay(day: WeekStartDay) {
        context.dataStore.edit { it[Keys.WEEK_START_DAY] = day.name }
    }

    suspend fun setDateFormat(format: DateFormatOption) {
        context.dataStore.edit { it[Keys.DATE_FORMAT] = format.name }
    }

    suspend fun setReminderTone(uri: String?, name: String) {
        context.dataStore.edit {
            if (uri.isNullOrBlank()) {
                it.remove(Keys.REMINDER_TONE_URI)
                it[Keys.REMINDER_TONE_NAME] = "Default Alarm"
            } else {
                it[Keys.REMINDER_TONE_URI] = uri
                it[Keys.REMINDER_TONE_NAME] = name.ifBlank { "Custom Tune" }
            }
        }
    }
}
