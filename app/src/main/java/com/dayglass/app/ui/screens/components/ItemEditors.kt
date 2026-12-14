package com.dayglass.app.ui.screens.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dayglass.app.data.local.entity.CalendarEventEntity
import com.dayglass.app.data.local.entity.GoalEntity
import com.dayglass.app.data.local.entity.HabitEntity
import com.dayglass.app.data.local.entity.IdeaEntity
import com.dayglass.app.data.local.entity.NoteEntity
import com.dayglass.app.data.local.entity.TaskEntity
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.dayglass.app.data.local.entity.ExpenseEntity
import com.dayglass.app.data.model.ExpenseCategory
import com.dayglass.app.data.model.GoalCategory
import com.dayglass.app.data.model.PaymentMethod
import com.dayglass.app.data.model.TransactionType
import com.dayglass.app.data.model.GoalStatus
import com.dayglass.app.data.model.IdeaCategory
import com.dayglass.app.data.model.Priority
import com.dayglass.app.notifications.ReminderScheduler
import com.dayglass.app.ui.theme.DayglassSpacing
import com.dayglass.app.ui.theme.GlassPill
import com.dayglass.app.ui.theme.LocalDayglassPalette
import com.dayglass.app.ui.util.DateTimeUtils
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorSheet(
    existing: TaskEntity? = null,
    initialDate: LocalDate = LocalDate.now(),
    goals: List<GoalEntity>,
    initialReminderEnabled: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        description: String,
        date: LocalDate,
        timeMinutes: Int?,
        priority: Priority,
        goalId: Long?,
        enableReminder: Boolean
    ) -> Unit
) {
    val palette = LocalDayglassPalette.current
    val context = LocalContext.current
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var date by remember {
        mutableStateOf(
            existing?.let { LocalDate.ofEpochDay(it.scheduledDateEpochDay) } ?: initialDate
        )
    }
    var timeMinutes by remember { mutableStateOf(existing?.scheduledTimeMinutes) }
    var priority by remember {
        mutableStateOf(
            existing?.let { runCatching { Priority.valueOf(it.priority) }.getOrNull() }
                ?: Priority.MEDIUM
        )
    }
    var selectedGoalId by remember(existing?.id) { mutableStateOf(existing?.goalId) }
    var enableReminder by remember(existing?.id, initialReminderEnabled) { mutableStateOf(initialReminderEnabled) }
    var reminderPermissionDenied by remember { mutableStateOf(false) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        enableReminder = granted
        reminderPermissionDenied = !granted
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.glassSurfaceElevated
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DayglassSpacing.lg, vertical = DayglassSpacing.sm)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(DayglassSpacing.sm)
        ) {
            Text(
                text = if (existing == null) "New Task" else "Edit Task",
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Task title *") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description (optional)") },
                maxLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Date: $date")
                }
                OutlinedButton(
                    onClick = { showTimePicker = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Time: ${DateTimeUtils.formatTimeMinutes(timeMinutes)}")
                }
            }
            if (timeMinutes != null) {
                TextButton(onClick = { timeMinutes = null }) {
                    Text("Clear time (Anytime)")
                }
            }

            Text("Priority", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)) {
                Priority.entries.forEach { p ->
                    GlassPill(
                        text = p.displayName,
                        selected = priority == p,
                        onClick = { priority = p }
                    )
                }
            }

            if (goals.isNotEmpty()) {
                Text("Link to Goal", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
                ) {
                    GlassPill(
                        text = "None",
                        selected = selectedGoalId == null,
                        onClick = { selectedGoalId = null }
                    )
                    goals.forEach { g ->
                        GlassPill(
                            text = g.title,
                            selected = selectedGoalId == g.id,
                            onClick = { selectedGoalId = g.id }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Remind me", style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
                    if (enableReminder) {
                        val timeHint = timeMinutes?.let { DateTimeUtils.formatTimeMinutes(it) } ?: "default reminder time"
                        Text(
                            "Alert on $date at $timeHint",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.accentTeal
                        )
                    } else if (reminderPermissionDenied) {
                        Text(
                            "Allow notifications in Android Settings to enable reminders",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.statusWarning
                        )
                    }
                }
                Switch(
                    checked = enableReminder,
                    onCheckedChange = { want ->
                        if (want && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !ReminderScheduler.hasNotificationPermission(context)
                        ) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            reminderPermissionDenied = false
                            enableReminder = want
                        }
                    }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = DayglassSpacing.sm),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Button(
                    onClick = {
                        onSave(title, description, date, timeMinutes, priority, selectedGoalId, enableReminder)
                        onDismiss()
                    },
                    enabled = title.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accentPurple)
                ) {
                    Text("Save Task")
                }
            }
            Spacer(modifier = Modifier.height(DayglassSpacing.md))
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showTimePicker) {
        val initHour = (timeMinutes ?: 540) / 60
        val initMin = (timeMinutes ?: 540) % 60
        val tpState = rememberTimePickerState(initialHour = initHour, initialMinute = initMin)
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    timeMinutes = tpState.hour * 60 + tpState.minute
                    showTimePicker = false
                }) { Text("Set") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            },
            text = { TimePicker(state = tpState) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalEditorSheet(
    existing: GoalEntity? = null,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        description: String,
        category: GoalCategory,
        status: GoalStatus,
        priority: Priority,
        startDate: LocalDate,
        targetDate: LocalDate?,
        enableReminder: Boolean
    ) -> Unit
) {
    val palette = LocalDayglassPalette.current
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var category by remember {
        mutableStateOf(
            existing?.let { runCatching { GoalCategory.valueOf(it.category) }.getOrNull() }
                ?: GoalCategory.PERSONAL
        )
    }
    var status by remember {
        mutableStateOf(
            existing?.let { runCatching { GoalStatus.valueOf(it.status) }.getOrNull() }
                ?: GoalStatus.ACTIVE
        )
    }
    var priority by remember {
        mutableStateOf(
            existing?.let { runCatching { Priority.valueOf(it.priority) }.getOrNull() }
                ?: Priority.MEDIUM
        )
    }
    var startDate by remember {
        mutableStateOf(
            existing?.let { LocalDate.ofEpochDay(it.startDateEpochDay) } ?: LocalDate.now()
        )
    }
    var targetDate by remember {
        mutableStateOf(existing?.targetDateEpochDay?.let { LocalDate.ofEpochDay(it) })
    }
    var enableReminder by remember { mutableStateOf(false) }
    var pickingTargetDate by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.glassSurfaceElevated
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DayglassSpacing.lg, vertical = DayglassSpacing.sm)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(DayglassSpacing.sm)
        ) {
            Text(
                text = if (existing == null) "New Goal" else "Edit Goal",
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Goal title *") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description / Why it matters") },
                maxLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )

            Text("Category", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
            ) {
                GoalCategory.entries.forEach { c ->
                    GlassPill(
                        text = c.displayName,
                        selected = category == c,
                        onClick = { category = c }
                    )
                }
            }

            Text("Status", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
            ) {
                GoalStatus.entries.forEach { s ->
                    GlassPill(
                        text = s.displayName,
                        selected = status == s,
                        onClick = { status = s }
                    )
                }
            }

            Text("Priority", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)) {
                Priority.entries.forEach { p ->
                    GlassPill(
                        text = p.displayName,
                        selected = priority == p,
                        onClick = { priority = p }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = { pickingTargetDate = true }) {
                    Text(targetDate?.let { "Target: $it" } ?: "Set target date")
                }
                if (targetDate != null) {
                    TextButton(onClick = { targetDate = null }) { Text("Clear") }
                }
            }

            if (targetDate != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Deadline reminder", style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
                    Switch(checked = enableReminder, onCheckedChange = { enableReminder = it })
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = DayglassSpacing.sm),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Button(
                    onClick = {
                        onSave(title, description, category, status, priority, startDate, targetDate, enableReminder)
                        onDismiss()
                    },
                    enabled = title.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accentPurple)
                ) {
                    Text("Save Goal")
                }
            }
            Spacer(modifier = Modifier.height(DayglassSpacing.md))
        }
    }

    if (pickingTargetDate) {
        val initDate = targetDate ?: LocalDate.now().plusMonths(1)
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = initDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { pickingTargetDate = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        targetDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    pickingTargetDate = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { pickingTargetDate = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventEditorSheet(
    existing: CalendarEventEntity? = null,
    initialDate: LocalDate = LocalDate.now(),
    goals: List<GoalEntity>,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        description: String,
        date: LocalDate,
        startTimeMinutes: Int?,
        endTimeMinutes: Int?,
        category: GoalCategory,
        priority: Priority,
        location: String,
        goalId: Long?,
        enableReminder: Boolean
    ) -> Unit
) {
    val palette = LocalDayglassPalette.current
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var location by remember { mutableStateOf(existing?.location.orEmpty()) }
    var date by remember {
        mutableStateOf(existing?.let { LocalDate.ofEpochDay(it.dateEpochDay) } ?: initialDate)
    }
    var startMins by remember { mutableStateOf(existing?.startTimeMinutes ?: 600) }
    var endMins by remember { mutableStateOf(existing?.endTimeMinutes ?: 660) }
    var category by remember {
        mutableStateOf(
            existing?.let { runCatching { GoalCategory.valueOf(it.category) }.getOrNull() }
                ?: GoalCategory.PERSONAL
        )
    }
    var priority by remember {
        mutableStateOf(
            existing?.let { runCatching { Priority.valueOf(it.priority) }.getOrNull() }
                ?: Priority.MEDIUM
        )
    }
    var selectedGoalId by remember { mutableStateOf(existing?.goalId) }
    var enableReminder by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showStartTimePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.glassSurfaceElevated
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DayglassSpacing.lg, vertical = DayglassSpacing.sm)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(DayglassSpacing.sm)
        ) {
            Text(
                text = if (existing == null) "New Event" else "Edit Event",
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Event title *") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Details (optional)") },
                maxLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("Location (optional)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
            ) {
                OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.weight(1f)) {
                    Text("Date: $date")
                }
                OutlinedButton(onClick = { showStartTimePicker = true }, modifier = Modifier.weight(1f)) {
                    Text("Start: ${DateTimeUtils.formatTimeMinutes(startMins)}")
                }
            }
            Text("Category", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
            ) {
                GoalCategory.entries.forEach { c ->
                    GlassPill(text = c.displayName, selected = category == c, onClick = { category = c })
                }
            }
            Text("Priority", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)) {
                Priority.entries.forEach { p ->
                    GlassPill(text = p.displayName, selected = priority == p, onClick = { priority = p })
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Remind me", style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
                Switch(checked = enableReminder, onCheckedChange = { enableReminder = it })
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = DayglassSpacing.sm),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Button(
                    onClick = {
                        onSave(title, description, date, startMins, endMins, category, priority, location, selectedGoalId, enableReminder)
                        onDismiss()
                    },
                    enabled = title.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accentBlue)
                ) {
                    Text("Save Event")
                }
            }
            Spacer(modifier = Modifier.height(DayglassSpacing.md))
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = pickerState) }
    }

    if (showStartTimePicker) {
        val tpState = rememberTimePickerState(initialHour = startMins / 60, initialMinute = startMins % 60)
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showStartTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    startMins = tpState.hour * 60 + tpState.minute
                    endMins = (startMins + 60).coerceAtMost(1439)
                    showStartTimePicker = false
                }) { Text("Set") }
            },
            dismissButton = { TextButton(onClick = { showStartTimePicker = false }) { Text("Cancel") } },
            text = { TimePicker(state = tpState) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitEditorSheet(
    existing: HabitEntity? = null,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        description: String,
        category: GoalCategory,
        targetDaysPerWeek: Int,
        reminderTimeMinutes: Int?
    ) -> Unit
) {
    val palette = LocalDayglassPalette.current
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var category by remember {
        mutableStateOf(
            existing?.let { runCatching { GoalCategory.valueOf(it.category) }.getOrNull() }
                ?: GoalCategory.HEALTH_AND_FITNESS
        )
    }
    val context = LocalContext.current
    var targetDays by remember { mutableIntStateOf(existing?.targetDaysPerWeek ?: 7) }
    var enableDailyReminder by remember { mutableStateOf(existing?.reminderTimeMinutes != null) }
    var reminderMinutes by remember { mutableIntStateOf(existing?.reminderTimeMinutes ?: 480) }
    var showHabitTimePicker by remember { mutableStateOf(false) }

    val habitPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        enableDailyReminder = granted
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.glassSurfaceElevated
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DayglassSpacing.lg, vertical = DayglassSpacing.sm)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(DayglassSpacing.sm)
        ) {
            Text(
                text = if (existing == null) "New Habit" else "Edit Habit",
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Habit name (e.g., Reading, Exercise) *") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Notes (optional)") },
                maxLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )
            Text("Target days per week: $targetDays", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)) {
                listOf(3, 5, 6, 7).forEach { d ->
                    GlassPill(text = "${d}d", selected = targetDays == d, onClick = { targetDays = d })
                }
            }
            Text("Category", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
            ) {
                GoalCategory.entries.forEach { c ->
                    GlassPill(text = c.displayName, selected = category == c, onClick = { category = c })
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Daily reminder (${DateTimeUtils.formatTimeMinutes(reminderMinutes)})",
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textPrimary
                )
                Switch(
                    checked = enableDailyReminder,
                    onCheckedChange = { want ->
                        if (want && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !ReminderScheduler.hasNotificationPermission(context)
                        ) {
                            habitPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            enableDailyReminder = want
                        }
                    }
                )
            }
            if (enableDailyReminder) {
                OutlinedButton(
                    onClick = { showHabitTimePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Set reminder time: ${DateTimeUtils.formatTimeMinutes(reminderMinutes)}")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = DayglassSpacing.sm),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Button(
                    onClick = {
                        onSave(title, description, category, targetDays, if (enableDailyReminder) reminderMinutes else null)
                        onDismiss()
                    },
                    enabled = title.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accentTeal)
                ) {
                    Text("Save Habit")
                }
            }
            Spacer(modifier = Modifier.height(DayglassSpacing.md))
        }
    }

    if (showHabitTimePicker) {
        val tpState = rememberTimePickerState(
            initialHour = reminderMinutes / 60,
            initialMinute = reminderMinutes % 60
        )
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showHabitTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    reminderMinutes = tpState.hour * 60 + tpState.minute
                    showHabitTimePicker = false
                }) { Text("Set") }
            },
            dismissButton = {
                TextButton(onClick = { showHabitTimePicker = false }) { Text("Cancel") }
            },
            text = { TimePicker(state = tpState) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IdeaEditorSheet(
    existing: IdeaEntity? = null,
    goals: List<GoalEntity>,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        description: String,
        category: IdeaCategory,
        tags: String,
        goalId: Long?,
        isFavorite: Boolean
    ) -> Unit
) {
    val palette = LocalDayglassPalette.current
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var tags by remember { mutableStateOf(existing?.tags.orEmpty()) }
    var category by remember {
        mutableStateOf(
            existing?.let { runCatching { IdeaCategory.valueOf(it.category) }.getOrNull() }
                ?: IdeaCategory.MISCELLANEOUS
        )
    }
    var selectedGoalId by remember { mutableStateOf(existing?.goalId) }
    var isFavorite by remember { mutableStateOf(existing?.isFavorite ?: false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.glassSurfaceElevated
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DayglassSpacing.lg, vertical = DayglassSpacing.sm)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(DayglassSpacing.sm)
        ) {
            Text(
                text = if (existing == null) "Capture Idea" else "Edit Idea",
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Idea title *") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                minLines = 3,
                maxLines = 5,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = tags,
                onValueChange = { tags = it },
                label = { Text("Tags (comma-separated)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )
            Text("Category", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
            ) {
                IdeaCategory.entries.forEach { c ->
                    GlassPill(text = c.displayName, selected = category == c, onClick = { category = c })
                }
            }
            if (goals.isNotEmpty()) {
                Text("Link to Goal", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
                ) {
                    GlassPill(text = "None", selected = selectedGoalId == null, onClick = { selectedGoalId = null })
                    goals.forEach { g ->
                        GlassPill(text = g.title, selected = selectedGoalId == g.id, onClick = { selectedGoalId = g.id })
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = isFavorite, onCheckedChange = { isFavorite = it })
                Text("Mark as favourite", style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = DayglassSpacing.sm),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Button(
                    onClick = {
                        onSave(title, description, category, tags, selectedGoalId, isFavorite)
                        onDismiss()
                    },
                    enabled = title.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accentPurple)
                ) {
                    Text("Save Idea")
                }
            }
            Spacer(modifier = Modifier.height(DayglassSpacing.md))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorSheet(
    existing: NoteEntity? = null,
    goals: List<GoalEntity>,
    onDismiss: () -> Unit,
    onSave: (title: String, content: String, goalId: Long?, isPinned: Boolean) -> Unit
) {
    val palette = LocalDayglassPalette.current
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var content by remember { mutableStateOf(existing?.content.orEmpty()) }
    var selectedGoalId by remember { mutableStateOf(existing?.goalId) }
    var isPinned by remember { mutableStateOf(existing?.isPinned ?: false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.glassSurfaceElevated
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DayglassSpacing.lg, vertical = DayglassSpacing.sm)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(DayglassSpacing.sm)
        ) {
            Text(
                text = if (existing == null) "Quick Note" else "Edit Note",
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Note title *") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text("Write your note...") },
                minLines = 4,
                maxLines = 8,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = isPinned, onCheckedChange = { isPinned = it })
                Text("Pin note", style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = DayglassSpacing.sm),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Button(
                    onClick = {
                        onSave(title, content, selectedGoalId, isPinned)
                        onDismiss()
                    },
                    enabled = title.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accentPurple)
                ) {
                    Text("Save Note")
                }
            }
            Spacer(modifier = Modifier.height(DayglassSpacing.md))
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseEditorSheet(
    existing: ExpenseEntity? = null,
    initialDate: LocalDate = LocalDate.now(),
    goals: List<GoalEntity>,
    accountNames: List<String> = listOf("Cash", "Bank"),
    categoryNames: List<String> = ExpenseCategory.entries.map { it.displayName },
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        amount: Double,
        transactionType: TransactionType,
        categoryName: String,
        date: LocalDate,
        timeMinutes: Int?,
        accountName: String,
        toAccountName: String,
        notes: String,
        goalId: Long?
    ) -> Unit
) {
    val palette = LocalDayglassPalette.current
    val effectiveAccounts = remember(accountNames, existing) {
        (accountNames + listOfNotNull(existing?.accountName, existing?.toAccountName?.takeIf { it.isNotBlank() }))
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .ifEmpty { listOf("Cash", "Bank") }
    }
    val effectiveCategories = remember(categoryNames, existing) {
        (categoryNames + listOfNotNull(existing?.category?.takeIf { !it.equals("Transfer", ignoreCase = true) }))
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .ifEmpty { ExpenseCategory.entries.map { it.displayName } }
    }

    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var amountText by remember { mutableStateOf(existing?.amount?.toString().orEmpty()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
    var date by remember {
        mutableStateOf(existing?.let { LocalDate.ofEpochDay(it.dateEpochDay) } ?: initialDate)
    }
    var txType by remember {
        mutableStateOf(
            existing?.let { runCatching { TransactionType.valueOf(it.transactionType) }.getOrNull() }
                ?: TransactionType.EXPENSE
        )
    }
    var categoryName by remember {
        mutableStateOf(
            existing?.category?.takeIf { it.isNotBlank() }
                ?: effectiveCategories.firstOrNull()
                ?: "Other"
        )
    }
    var accountName by remember {
        mutableStateOf(
            existing?.accountName?.takeIf { it.isNotBlank() }
                ?: effectiveAccounts.firstOrNull()
                ?: "Cash"
        )
    }
    var toAccountName by remember {
        mutableStateOf(
            existing?.toAccountName?.takeIf { it.isNotBlank() }
                ?: effectiveAccounts.firstOrNull { !it.equals(accountName, ignoreCase = true) }
                ?: effectiveAccounts.firstOrNull()
                ?: "Bank"
        )
    }
    var timeMinutes by remember {
        mutableStateOf(
            existing?.timeMinutes ?: run {
                val now = LocalTime.now()
                now.hour * 60 + now.minute
            }
        )
    }
    var selectedGoalId by remember { mutableStateOf(existing?.goalId) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val parsedAmount = amountText.toDoubleOrNull()
    val validTransfer = txType != TransactionType.TRANSFER || !accountName.equals(toAccountName, ignoreCase = true)
    val isValid = title.isNotBlank() && parsedAmount != null && parsedAmount > 0.0 && validTransfer

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.glassSurfaceElevated
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DayglassSpacing.lg, vertical = DayglassSpacing.sm)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(DayglassSpacing.sm)
        ) {
            Text(
                text = if (existing == null) "Log Record" else "Edit Record",
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title / Description *") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Amount *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)) {
                OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.weight(1f)) {
                    Text("Date: $date")
                }
                OutlinedButton(onClick = { showTimePicker = true }, modifier = Modifier.weight(1f)) {
                    Text("Time: ${DateTimeUtils.formatTimeMinutes(timeMinutes)}")
                }
            }
            Text("Type", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)) {
                TransactionType.entries.forEach { t ->
                    GlassPill(text = t.displayName, selected = txType == t, onClick = { txType = t })
                }
            }
            Text(
                text = if (txType == TransactionType.TRANSFER) "From Account" else "Account",
                style = MaterialTheme.typography.labelLarge,
                color = palette.textSecondary
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
            ) {
                effectiveAccounts.forEach { acc ->
                    GlassPill(text = acc, selected = accountName == acc, onClick = { accountName = acc })
                }
            }
            if (txType == TransactionType.TRANSFER) {
                Text("To Account", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
                ) {
                    effectiveAccounts.forEach { acc ->
                        GlassPill(text = acc, selected = toAccountName == acc, onClick = { toAccountName = acc })
                    }
                }
            } else {
                Text("Category", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
                ) {
                    effectiveCategories.forEach { c ->
                        GlassPill(text = c, selected = categoryName.equals(c, ignoreCase = true), onClick = { categoryName = c })
                    }
                }
            }
            if (goals.isNotEmpty()) {
                Text("Link to Goal", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
                ) {
                    GlassPill(text = "None", selected = selectedGoalId == null, onClick = { selectedGoalId = null })
                    goals.forEach { g ->
                        GlassPill(text = g.title, selected = selectedGoalId == g.id, onClick = { selectedGoalId = g.id })
                    }
                }
            }
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                maxLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = DayglassSpacing.sm),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Button(
                    onClick = {
                        parsedAmount?.let { amt ->
                            val finalCat = if (txType == TransactionType.TRANSFER) "Transfer" else categoryName
                            val finalTo = if (txType == TransactionType.TRANSFER) toAccountName else ""
                            onSave(title, amt, txType, finalCat, date, timeMinutes, accountName, finalTo, notes, selectedGoalId)
                            onDismiss()
                        }
                    },
                    enabled = isValid,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accentPurple)
                ) {
                    Text("Save Record")
                }
            }
            Spacer(modifier = Modifier.height(DayglassSpacing.md))
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = pickerState) }
    }

    if (showTimePicker) {
        val initHour = ((timeMinutes ?: 9 * 60) / 60).coerceIn(0, 23)
        val initMinute = ((timeMinutes ?: 0) % 60).coerceIn(0, 59)
        val timeState = rememberTimePickerState(initialHour = initHour, initialMinute = initMinute)
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    timeMinutes = timeState.hour * 60 + timeState.minute
                    showTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text("Cancel") } },
            text = { TimePicker(state = timeState) }
        )
    }
}
