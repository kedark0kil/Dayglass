package com.dayglass.app.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dayglass.app.data.local.entity.HabitEntity
import com.dayglass.app.data.local.entity.TaskEntity
import com.dayglass.app.data.model.ComingUpFilter
import com.dayglass.app.data.model.Priority
import com.dayglass.app.data.repository.ComingUpItem
import com.dayglass.app.data.repository.ComingUpItemType
import com.dayglass.app.ui.screens.components.HabitEditorSheet
import com.dayglass.app.ui.screens.components.TaskEditorSheet
import com.dayglass.app.ui.theme.CategoryChip
import com.dayglass.app.ui.theme.DayglassRadii
import com.dayglass.app.ui.theme.DayglassSpacing
import com.dayglass.app.ui.theme.GlassCard
import com.dayglass.app.ui.theme.GlassPill
import com.dayglass.app.ui.theme.GlassProgressRing
import com.dayglass.app.ui.theme.LocalDayglassPalette
import com.dayglass.app.ui.theme.PriorityBadge
import com.dayglass.app.ui.util.DateTimeUtils
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenCalendar: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenGoalDetail: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalDayglassPalette.current

    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var creatingTask by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var creatingHabit by remember { mutableStateOf(false) }
    var selectedComingUpItem by remember { mutableStateOf<ComingUpItem?>(null) }

    val today = LocalDate.now()
    val currentHour = LocalTime.now().hour

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = DayglassSpacing.md,
            end = DayglassSpacing.md,
            top = DayglassSpacing.md,
            bottom = 110.dp
        ),
        verticalArrangement = Arrangement.spacedBy(DayglassSpacing.md)
    ) {
        // 1. Header
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = DateTimeUtils.greetingForHour(currentHour),
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = state.preferences.dateFormat.format(today),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.accentBlue
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = DateTimeUtils.motivationalSubtext(
                                state.dailyCompletionPercent,
                                state.tasksForSelectedDate.size + state.habits.size
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(DayglassSpacing.sm))
                    GlassProgressRing(
                        progress = state.dailyCompletionPercent / 100f,
                        size = 64.dp
                    )
                }

                Spacer(modifier = Modifier.height(DayglassSpacing.xs))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    IconButton(onClick = onOpenExpenses) {
                        Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = "Expenses", tint = palette.accentTeal)
                    }
                    IconButton(onClick = onOpenSearch) {
                        Icon(Icons.Outlined.Search, contentDescription = "Search", tint = palette.textSecondary)
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = palette.textSecondary)
                    }
                }
            }
        }

        // 2. Weekly Calendar Strip
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = viewModel::previousWeek, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous week", tint = palette.textSecondary)
                        }
                        val firstDay = state.weekDays.firstOrNull() ?: today
                        Text(
                            text = "${firstDay.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())} ${firstDay.year}",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        IconButton(onClick = viewModel::nextWeek, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Outlined.ChevronRight, contentDescription = "Next week", tint = palette.textSecondary)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (state.selectedDate != today) {
                            TextButton(onClick = viewModel::jumpToToday) {
                                Text("Today", color = palette.accentPurple)
                            }
                        }
                        IconButton(onClick = onOpenCalendar) {
                            Icon(Icons.Outlined.CalendarMonth, contentDescription = "Full calendar", tint = palette.accentBlue)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(DayglassSpacing.xs))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    state.weekDays.forEach { day ->
                        val isSelected = day == state.selectedDate
                        val isToday = day == today
                        val hasIndicator = day.toEpochDay() in state.datesWithIndicators

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(DayglassRadii.md))
                                .background(
                                    when {
                                        isSelected -> palette.accentPurple.copy(alpha = 0.28f)
                                        isToday -> palette.accentBlue.copy(alpha = 0.12f)
                                        else -> androidx.compose.ui.graphics.Color.Transparent
                                    }
                                )
                                .border(
                                    width = if (isSelected || isToday) 1.dp else 0.dp,
                                    color = when {
                                        isSelected -> palette.accentPurple
                                        isToday -> palette.accentBlue.copy(alpha = 0.5f)
                                        else -> androidx.compose.ui.graphics.Color.Transparent
                                    },
                                    shape = RoundedCornerShape(DayglassRadii.md)
                                )
                                .clickable { viewModel.selectDate(day) }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(2),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = day.dayOfMonth.toString(),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                color = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (hasIndicator) palette.accentTeal
                                        else androidx.compose.ui.graphics.Color.Transparent
                                    )
                            )
                        }
                    }
                }
            }
        }

        // 3. Section A: Today's Schedule
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val label = if (state.selectedDate == today) {
                        "Today's Schedule"
                    } else {
                        "Schedule · ${state.preferences.dateFormat.format(state.selectedDate)}"
                    }
                    Text(label, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                    IconButton(onClick = { creatingTask = true }) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add task", tint = palette.accentPurple)
                    }
                }

                if (state.tasksForSelectedDate.isEmpty()) {
                    Text(
                        text = "No tasks scheduled for this day. Tap + to add one.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(vertical = DayglassSpacing.sm)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)) {
                        state.tasksForSelectedDate.forEachIndexed { idx, task ->
                            TaskScheduleRow(
                                task = task,
                                goalTitle = task.goalId?.let { state.goalTitlesById[it] },
                                canMoveUp = idx > 0,
                                canMoveDown = idx < state.tasksForSelectedDate.lastIndex,
                                onToggle = { viewModel.toggleTask(task) },
                                onEdit = { editingTask = task },
                                onDelete = { viewModel.deleteTask(task) },
                                onMoveUp = { viewModel.moveTaskUp(idx, state.tasksForSelectedDate) },
                                onMoveDown = { viewModel.moveTaskDown(idx, state.tasksForSelectedDate) }
                            )
                        }
                    }
                }
            }
        }

        // 4. Section B: Progress Tracker
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Progress Tracker", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(DayglassSpacing.sm))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.sm)
                ) {
                    StatTile(
                        title = "Daily",
                        value = "${state.dailyCompletionPercent}%",
                        progress = state.dailyCompletionPercent / 100f,
                        accent = palette.accentPurple,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        title = "Weekly",
                        value = "${state.weeklyCompletionPercent}%",
                        progress = state.weeklyCompletionPercent / 100f,
                        accent = palette.accentBlue,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(DayglassSpacing.sm))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.sm)
                ) {
                    StatCountTile(
                        title = "Active Goals",
                        count = state.activeGoalsCount.toString(),
                        accent = palette.accentTeal,
                        modifier = Modifier.weight(1f)
                    )
                    StatCountTile(
                        title = "Completed Goals",
                        count = state.completedGoalsCount.toString(),
                        accent = palette.statusSuccess,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 5. Section C: Coming Up
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Coming Up", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(DayglassSpacing.xs))

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
                ) {
                    ComingUpFilter.entries.forEach { filter ->
                        GlassPill(
                            text = filter.displayName,
                            selected = state.comingUpFilter == filter,
                            onClick = { viewModel.setComingUpFilter(filter) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(DayglassSpacing.sm))

                if (state.comingUpItems.isEmpty()) {
                    Text(
                        text = "Nothing upcoming in ${state.comingUpFilter.displayName.lowercase()}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)) {
                        state.comingUpItems.forEach { item ->
                            ComingUpRow(
                                item = item,
                                dateText = state.preferences.dateFormat.format(LocalDate.ofEpochDay(item.dateEpochDay)),
                                onClick = {
                                    if (item.type == ComingUpItemType.GOAL_DEADLINE && item.linkedGoalId != null) {
                                        onOpenGoalDetail(item.linkedGoalId)
                                    } else {
                                        selectedComingUpItem = item
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // Expenses Summary Card
        item {
            val currencyFmt = remember { java.text.NumberFormat.getCurrencyInstance() }
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = onOpenExpenses
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Expenses", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                        Text(
                            "This month: ${currencyFmt.format(state.monthlyExpensesTotal)} · Today: ${currencyFmt.format(state.todayExpensesTotal)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                    CategoryChip(label = "CSV & Tracker", accentColor = palette.accentTeal)
                }
            }
        }

        // 6. Section D: Habits
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Daily Habits", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                    IconButton(onClick = { creatingHabit = true }) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add habit", tint = palette.accentTeal)
                    }
                }

                if (state.habits.isEmpty()) {
                    Text(
                        text = "Build daily consistency—add a habit like Reading, Exercise, or Meditation.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(vertical = DayglassSpacing.xs)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)) {
                        state.habits.forEach { item ->
                            HabitRow(
                                item = item,
                                onToggle = { viewModel.toggleHabit(item.habit.id) },
                                onEdit = { editingHabit = item.habit },
                                onDelete = { viewModel.deleteHabit(item.habit) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (creatingTask || editingTask != null) {
        TaskEditorSheet(
            existing = editingTask,
            initialDate = state.selectedDate,
            goals = state.allGoals,
            initialReminderEnabled = editingTask?.id in state.taskIdsWithReminders,
            onDismiss = {
                creatingTask = false
                editingTask = null
            },
            onSave = { title, desc, date, mins, priority, goalId, remind ->
                viewModel.saveTask(editingTask, title, desc, date, mins, priority, goalId, remind)
            }
        )
    }

    if (creatingHabit || editingHabit != null) {
        HabitEditorSheet(
            existing = editingHabit,
            onDismiss = {
                creatingHabit = false
                editingHabit = null
            },
            onSave = { title, desc, cat, targetDays, remMins ->
                viewModel.saveHabit(editingHabit, title, desc, cat, targetDays, remMins)
            }
        )
    }

    selectedComingUpItem?.let { item ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { selectedComingUpItem = null },
            title = { Text(item.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Type: ${item.type.name.lowercase().replace('_', ' ')}")
                    Text("Date: ${state.preferences.dateFormat.format(LocalDate.ofEpochDay(item.dateEpochDay))}")
                    Text("Time: ${DateTimeUtils.formatTimeMinutes(item.timeMinutes)}")
                    Text("Category: ${item.categoryLabel}")
                    Text("Priority: ${item.priority.displayName}")
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedComingUpItem = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun TaskScheduleRow(
    task: TaskEntity,
    goalTitle: String?,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    val palette = LocalDayglassPalette.current
    val priority = runCatching { Priority.valueOf(task.priority) }.getOrDefault(Priority.MEDIUM)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DayglassRadii.md))
            .background(palette.glassHighlight)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = task.isCompleted,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(checkedColor = palette.accentPurple)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (task.isCompleted) palette.textMuted else palette.textPrimary,
                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (task.description.isNotBlank()) {
                Text(
                    text = task.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = DateTimeUtils.formatTimeMinutes(task.scheduledTimeMinutes),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accentBlue
                )
                PriorityBadge(priority)
                if (!goalTitle.isNullOrBlank()) {
                    CategoryChip(label = goalTitle, accentColor = palette.accentPurple)
                }
            }
        }
        Row {
            if (canMoveUp) {
                IconButton(onClick = onMoveUp, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up", tint = palette.textMuted, modifier = Modifier.size(16.dp))
                }
            }
            if (canMoveDown) {
                IconButton(onClick = onMoveDown, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down", tint = palette.textMuted, modifier = Modifier.size(16.dp))
                }
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Outlined.Edit, contentDescription = "Edit", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = palette.statusDanger, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun StatTile(
    title: String,
    value: String,
    progress: Float,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalDayglassPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(DayglassRadii.md))
            .background(palette.glassHighlight)
            .padding(DayglassSpacing.sm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = palette.textPrimary)
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(DayglassRadii.pill)),
            color = accent,
            trackColor = palette.glassBorder
        )
    }
}

@Composable
private fun StatCountTile(
    title: String,
    count: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalDayglassPalette.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(DayglassRadii.md))
            .background(palette.glassHighlight)
            .padding(DayglassSpacing.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
        Text(count, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = accent)
    }
}

@Composable
private fun ComingUpRow(
    item: ComingUpItem,
    dateText: String,
    onClick: () -> Unit
) {
    val palette = LocalDayglassPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DayglassRadii.md))
            .background(palette.glassHighlight)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyLarge,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "$dateText · ${DateTimeUtils.formatTimeMinutes(item.timeMinutes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
                CategoryChip(label = item.categoryLabel, accentColor = palette.accentBlue)
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        PriorityBadge(item.priority)
    }
}

@Composable
private fun HabitRow(
    item: HabitDashboardItem,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalDayglassPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DayglassRadii.md))
            .background(palette.glassHighlight)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = item.isCompletedOnSelectedDate,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(checkedColor = palette.accentTeal)
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = item.habit.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textPrimary
                )
                if (item.currentStreak > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.LocalFireDepartment,
                            contentDescription = "Streak",
                            tint = palette.statusWarning,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${item.currentStreak}d",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.statusWarning
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                item.weekHistory.forEach { done ->
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (done) palette.accentTeal else palette.glassBorder)
                    )
                }
            }
        }
        IconButton(onClick = onEdit, modifier = Modifier.size(30.dp)) {
            Icon(Icons.Outlined.Edit, contentDescription = "Edit habit", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
            Icon(Icons.Outlined.Delete, contentDescription = "Delete habit", tint = palette.statusDanger, modifier = Modifier.size(16.dp))
        }
    }
}
