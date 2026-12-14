package com.dayglass.app.ui.screens.settings

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dayglass.app.BuildConfig
import com.dayglass.app.data.model.DateFormatOption
import com.dayglass.app.data.model.ThemeMode
import com.dayglass.app.data.model.WeekStartDay
import com.dayglass.app.notifications.ReminderScheduler
import com.dayglass.app.ui.theme.DayglassSpacing
import com.dayglass.app.ui.theme.GlassCard
import com.dayglass.app.ui.theme.GlassPill
import com.dayglass.app.ui.theme.LocalDayglassPalette
import java.time.LocalDate

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalDayglassPalette.current
    val context = LocalContext.current

    var showDeleteAllDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { viewModel.exportBackupToUri(it) }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.validateBackupFromUri(it) }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.setNotificationsEnabled(granted)
    }

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val pickedUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            if (pickedUri != null) {
                val title = runCatching {
                    RingtoneManager.getRingtone(context, pickedUri)?.getTitle(context)
                }.getOrNull()?.takeIf { it.isNotBlank() } ?: "System Tune"
                viewModel.setReminderTone(pickedUri.toString(), title)
            }
        }
    }

    val audioFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            var fileName = "Custom Audio"
            runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) fileName = c.getString(idx) ?: fileName
                    }
                }
            }
            viewModel.setReminderTone(uri.toString(), fileName)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = DayglassSpacing.md,
            end = DayglassSpacing.md,
            top = DayglassSpacing.md,
            bottom = 48.dp
        ),
        verticalArrangement = Arrangement.spacedBy(DayglassSpacing.md)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                }
                Text("Settings", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
            }
        }

        state.statusMessage?.let { msg ->
            item {
                Snackbar(action = { TextButton(onClick = viewModel::clearMessages) { Text("OK") } }) {
                    Text(msg)
                }
            }
        }

        state.errorMessage?.let { err ->
            item {
                Snackbar(
                    containerColor = palette.statusDanger,
                    action = { TextButton(onClick = viewModel::clearMessages) { Text("Dismiss") } }
                ) {
                    Text(err)
                }
            }
        }

        // Appearance
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Appearance", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(DayglassSpacing.xs))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        GlassPill(
                            text = mode.displayName,
                            selected = state.preferences.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) }
                        )
                    }
                }
            }
        }

        // Notifications
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Notifications & Reminders", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(DayglassSpacing.xs))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Local reminders", style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
                        Text("Scheduled strictly on-device", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                    }
                    Switch(
                        checked = state.preferences.notificationsEnabled,
                        onCheckedChange = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !ReminderScheduler.hasNotificationPermission(context)
                            ) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                viewModel.setNotificationsEnabled(enable)
                            }
                        }
                    )
                }
                Spacer(modifier = Modifier.height(DayglassSpacing.sm))
                Text(
                    text = "Reminder tune: ${state.preferences.reminderToneName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
                Spacer(modifier = Modifier.height(DayglassSpacing.xs))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
                ) {
                    OutlinedButton(
                        onClick = {
                            val existing = state.preferences.reminderToneUri?.let { Uri.parse(it) }
                                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                            val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                putExtra(
                                    RingtoneManager.EXTRA_RINGTONE_TYPE,
                                    RingtoneManager.TYPE_ALARM or RingtoneManager.TYPE_RINGTONE or RingtoneManager.TYPE_NOTIFICATION
                                )
                                putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Select Reminder Tune")
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existing)
                            }
                            ringtonePickerLauncher.launch(intent)
                        }
                    ) {
                        Text("System Tune")
                    }
                    OutlinedButton(
                        onClick = { audioFileLauncher.launch(arrayOf("audio/*")) }
                    ) {
                        Text("Audio File")
                    }
                    if (state.preferences.reminderToneUri != null) {
                        TextButton(onClick = { viewModel.setReminderTone(null, "Default Alarm") }) {
                            Text("Reset")
                        }
                    }
                }
            }
        }

        // Calendar & Dates
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Calendar & Formatting", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(DayglassSpacing.xs))

                Text("Week starts on", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)) {
                    WeekStartDay.entries.forEach { day ->
                        GlassPill(
                            text = day.displayName,
                            selected = state.preferences.weekStartDay == day,
                            onClick = { viewModel.setWeekStartDay(day) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(DayglassSpacing.sm))
                Text("Date format", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
                ) {
                    DateFormatOption.entries.forEach { fmt ->
                        GlassPill(
                            text = fmt.displayName,
                            selected = state.preferences.dateFormat == fmt,
                            onClick = { viewModel.setDateFormat(fmt) }
                        )
                    }
                }
            }
        }

        // Local Backup & Restore
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Local Backup & Restore", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Export or restore a local JSON file. Nothing is uploaded to any server.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
                Spacer(modifier = Modifier.height(DayglassSpacing.sm))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.sm)
                ) {
                    Button(
                        onClick = { exportLauncher.launch("dayglass-backup-${LocalDate.now()}.json") },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accentPurple)
                    ) {
                        Text("Export JSON")
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Restore JSON")
                    }
                }
            }
        }

        // Data Management
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Data Management", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Permanently erase all goals, tasks, events, habits, ideas, notes, and reminders from this device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
                Spacer(modifier = Modifier.height(DayglassSpacing.sm))
                Button(
                    onClick = { showDeleteAllDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.statusDanger)
                ) {
                    Text("Delete All Data")
                }
            }
        }

        // App Info & Privacy
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("About Dayglass", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Version ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                Text(
                    "Privacy guarantee: 100% offline. No internet permission, no cloud sync, no analytics.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.accentTeal
                )
            }
        }
    }

    state.pendingRestoreBackup?.let { backup ->
        AlertDialog(
            onDismissRequest = viewModel::dismissRestoreDialog,
            title = { Text("Confirm Backup Restore") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("This will replace all current local data with the backup contents:")
                    Text(backup.summaryText(), style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                Button(
                    onClick = viewModel::confirmRestoreBackup,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accentPurple)
                ) {
                    Text("Replace & Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissRestoreDialog) { Text("Cancel") }
            }
        )
    }

    if (showDeleteAllDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            title = { Text("Delete All Data?") },
            text = { Text("This action cannot be undone. Export a JSON backup first if you want to keep your records.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteAllData()
                        showDeleteAllDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.statusDanger)
                ) {
                    Text("Delete Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllDialog = false }) { Text("Cancel") }
            }
        )
    }
}
