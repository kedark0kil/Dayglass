package com.dayglass.app.ui.screens.settings

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dayglass.app.BuildConfig
import com.dayglass.app.data.backup.BackupManager
import com.dayglass.app.data.backup.DayglassBackup
import com.dayglass.app.data.model.DateFormatOption
import com.dayglass.app.data.model.ThemeMode
import com.dayglass.app.data.model.UiStyle
import com.dayglass.app.data.model.WeekStartDay
import com.dayglass.app.data.preferences.UserPreferences
import com.dayglass.app.data.preferences.UserPreferencesRepository
import com.dayglass.app.data.repository.DayglassRepository
import com.dayglass.app.notifications.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val pendingRestoreBackup: DayglassBackup? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

class SettingsViewModel(
    private val app: Application,
    private val repository: DayglassRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val backupManager: BackupManager
) : AndroidViewModel(app) {

    private val pendingRestoreBackup = MutableStateFlow<DayglassBackup?>(null)
    private val statusMessage = MutableStateFlow<String?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.preferencesFlow,
        pendingRestoreBackup,
        statusMessage,
        errorMessage
    ) { prefs, pending, status, err ->
        SettingsUiState(
            preferences = prefs,
            pendingRestoreBackup = pending,
            statusMessage = status,
            errorMessage = err
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState()
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setUiStyle(style: UiStyle) {
        viewModelScope.launch { preferencesRepository.setUiStyle(style) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setNotificationsEnabled(enabled)
            val reminders = repository.getAllEnabledReminders()
            ReminderScheduler.rescheduleAll(app, reminders, enabled)
        }
    }

    fun setDefaultReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch { preferencesRepository.setDefaultReminderTime(hour, minute) }
    }

    fun setWeekStartDay(day: WeekStartDay) {
        viewModelScope.launch { preferencesRepository.setWeekStartDay(day) }
    }

    fun setDateFormat(format: DateFormatOption) {
        viewModelScope.launch { preferencesRepository.setDateFormat(format) }
    }

    fun setReminderTone(uri: String?, name: String) {
        viewModelScope.launch {
            preferencesRepository.setReminderTone(uri, name)
            statusMessage.value = if (uri == null) "Reminder tune reset to Default Alarm." else "Reminder tune set to $name."
        }
    }

    fun clearMessages() {
        statusMessage.value = null
        errorMessage.value = null
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val json = withContext(Dispatchers.IO) {
                    backupManager.exportToJson(BuildConfig.VERSION_NAME)
                }
                withContext(Dispatchers.IO) {
                    app.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open destination file.")
                }
                statusMessage.value = "Backup exported successfully."
            } catch (e: Exception) {
                errorMessage.value = "Export failed: ${e.message ?: "Unknown error"}"
            }
        }
    }

    fun validateBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val content = withContext(Dispatchers.IO) {
                    app.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("Unable to read selected file.")
                }
                val result = backupManager.validateBackup(content)
                result.onSuccess { backup ->
                    pendingRestoreBackup.value = backup
                }.onFailure { err ->
                    errorMessage.value = err.message ?: "Invalid backup file."
                }
            } catch (e: Exception) {
                errorMessage.value = "Import failed: ${e.message ?: "Unknown error"}"
            }
        }
    }

    fun confirmRestoreBackup() {
        val backup = pendingRestoreBackup.value ?: return
        pendingRestoreBackup.value = null
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    backupManager.restoreFromBackup(backup)
                }
                val reminders = repository.getAllEnabledReminders()
                ReminderScheduler.rescheduleAll(app, reminders, uiState.value.preferences.notificationsEnabled)
                statusMessage.value = "Backup restored successfully."
            } catch (e: Exception) {
                errorMessage.value = "Restore failed: ${e.message ?: "Unknown error"}"
            }
        }
    }

    fun dismissRestoreDialog() {
        pendingRestoreBackup.value = null
    }

    fun deleteAllData() {
        viewModelScope.launch {
            val reminders = repository.getAllEnabledReminders()
            reminders.forEach { ReminderScheduler.cancelReminder(app, it.id) }
            repository.deleteAllData()
            statusMessage.value = "All local data has been deleted."
        }
    }
}
