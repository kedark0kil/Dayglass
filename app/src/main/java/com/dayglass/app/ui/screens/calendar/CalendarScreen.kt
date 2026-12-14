package com.dayglass.app.ui.screens.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dayglass.app.data.local.entity.CalendarEventEntity
import com.dayglass.app.data.local.entity.TaskEntity
import com.dayglass.app.data.model.Priority
import com.dayglass.app.ui.screens.components.EventEditorSheet
import com.dayglass.app.ui.screens.components.TaskEditorSheet
import com.dayglass.app.ui.theme.CategoryChip
import com.dayglass.app.ui.theme.DayglassRadii
import com.dayglass.app.ui.theme.DayglassSpacing
import com.dayglass.app.ui.theme.GlassCard
import com.dayglass.app.ui.theme.GlassPill
import com.dayglass.app.ui.theme.LocalDayglassPalette
import com.dayglass.app.ui.theme.PriorityBadge
import com.dayglass.app.ui.util.DateTimeUtils
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel,
    onOpenGoalDetail: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalDayglassPalette.current
    val today = LocalDate.now()

    var creatingTask by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var creatingEvent by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<CalendarEventEntity?>(null) }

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
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Calendar", style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
                if (state.selectedDate != today) {
                    TextButton(onClick = viewModel::jumpToToday) {
                        Text("Today", color = palette.accentPurple)
                    }
                }
            }
        }

        // View mode switcher + navigation
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
                ) {
                    CalendarViewMode.entries.forEach { mode ->
                        GlassPill(
                            text = mode.displayName,
                            selected = state.viewMode == mode,
                            onClick = { viewModel.setViewMode(mode) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(DayglassSpacing.sm))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = viewModel::previousPeriod) {
                        Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous", tint = palette.textPrimary)
                    }
                    val headerText = when (state.viewMode) {
                        CalendarViewMode.MONTHLY ->
                            "${state.focusedMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${state.focusedMonth.year}"
                        CalendarViewMode.WEEKLY -> {
                            val first = state.weekDays.firstOrNull() ?: state.selectedDate
                            val last = state.weekDays.lastOrNull() ?: state.selectedDate
                            "${state.preferences.dateFormat.format(first)} – ${state.preferences.dateFormat.format(last)}"
                        }
                        CalendarViewMode.DAILY -> state.preferences.dateFormat.format(state.selectedDate)
                    }
                    Text(headerText, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    IconButton(onClick = viewModel::nextPeriod) {
                        Icon(Icons.Outlined.ChevronRight, contentDescription = "Next", tint = palette.textPrimary)
                    }
                }

                if (state.viewMode == CalendarViewMode.MONTHLY) {
                    Spacer(modifier = Modifier.height(DayglassSpacing.xs))
                    MonthlyGrid(
                        focusedMonth = state.focusedMonth,
                        selectedDate = state.selectedDate,
                        today = today,
                        weekStart = state.preferences.weekStartDay.dayOfWeek,
                        indicators = state.dayIndicators,
                        onSelectDate = viewModel::selectDate
                    )
                } else if (state.viewMode == CalendarViewMode.WEEKLY) {
                    Spacer(modifier = Modifier.height(DayglassSpacing.xs))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        state.weekDays.forEach { day ->
                            val isSelected = day == state.selectedDate
                            val ind = state.dayIndicators[day.toEpochDay()]
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(DayglassRadii.md))
                                    .background(if (isSelected) palette.accentPurple.copy(alpha = 0.28f) else Color.Transparent)
                                    .clickable { viewModel.selectDate(day) }
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(2),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted
                                )
                                Text(
                                    day.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.textPrimary
                                )
                                IndicatorDotsRow(ind)
                            }
                        }
                    }
                }
            }
        }

        // Agenda actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.sm)
            ) {
                OutlinedButton(
                    onClick = { creatingTask = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" Add Task")
                }
                OutlinedButton(
                    onClick = { creatingEvent = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" Add Event")
                }
            }
        }

        // Selected Date Agenda
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Agenda · ${state.preferences.dateFormat.format(state.selectedDate)}",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(DayglassSpacing.sm))

                val hasAnything = state.eventsForSelectedDate.isNotEmpty() ||
                    state.tasksForSelectedDate.isNotEmpty() ||
                    state.deadlinesForSelectedDate.isNotEmpty() ||
                    state.habits.isNotEmpty()

                if (!hasAnything) {
                    Text(
                        "No entries for this date.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)) {
                        state.eventsForSelectedDate.forEach { event ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(DayglassRadii.md))
                                    .background(palette.accentBlue.copy(alpha = 0.14f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(event.title, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
                                    val timeStr = DateTimeUtils.formatTimeMinutes(event.startTimeMinutes)
                                    val loc = if (event.location.isNotBlank()) " · ${event.location}" else ""
                                    Text("$timeStr$loc", style = MaterialTheme.typography.labelMedium, color = palette.accentBlue)
                                }
                                IconButton(onClick = { editingEvent = event }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit event", tint = palette.textSecondary)
                                }
                                IconButton(onClick = { viewModel.deleteEvent(event) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete event", tint = palette.statusDanger)
                                }
                            }
                        }

                        state.deadlinesForSelectedDate.forEach { goal ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(DayglassRadii.md))
                                    .background(palette.accentTeal.copy(alpha = 0.14f))
                                    .clickable { onOpenGoalDetail(goal.id) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Goal Deadline: ${goal.title}", style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
                                    Text("${goal.progressPercent}% complete", style = MaterialTheme.typography.labelMedium, color = palette.accentTeal)
                                }
                                CategoryChip(label = "Deadline", accentColor = palette.accentTeal)
                            }
                        }

                        state.tasksForSelectedDate.forEach { task ->
                            val prio = runCatching { Priority.valueOf(task.priority) }.getOrDefault(Priority.MEDIUM)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(DayglassRadii.md))
                                    .background(palette.glassHighlight)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = task.isCompleted, onCheckedChange = { viewModel.toggleTask(task) })
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        task.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (task.isCompleted) palette.textMuted else palette.textPrimary,
                                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(DateTimeUtils.formatTimeMinutes(task.scheduledTimeMinutes), style = MaterialTheme.typography.labelSmall, color = palette.accentBlue)
                                        PriorityBadge(prio)
                                    }
                                }
                                IconButton(onClick = { editingTask = task }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit task", tint = palette.textSecondary)
                                }
                                IconButton(onClick = { viewModel.deleteTask(task) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete task", tint = palette.statusDanger)
                                }
                            }
                        }

                        if (state.habits.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Habits", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                            state.habits.forEach { habit ->
                                val done = habit.id in state.completedHabitIdsOnDate
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(DayglassRadii.md))
                                        .background(palette.glassHighlight)
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(checked = done, onCheckedChange = { viewModel.toggleHabit(habit.id) })
                                    Text(habit.title, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                                }
                            }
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
            onSave = { title, desc, date, mins, prio, goalId, remind ->
                viewModel.saveTask(editingTask, title, desc, date, mins, prio, goalId, remind)
            }
        )
    }

    if (creatingEvent || editingEvent != null) {
        EventEditorSheet(
            existing = editingEvent,
            initialDate = state.selectedDate,
            goals = state.allGoals,
            onDismiss = {
                creatingEvent = false
                editingEvent = null
            },
            onSave = { title, desc, date, start, end, cat, prio, loc, goalId, remind ->
                viewModel.saveEvent(editingEvent, title, desc, date, start, end, cat, prio, loc, goalId, remind)
            }
        )
    }
}

@Composable
private fun MonthlyGrid(
    focusedMonth: java.time.YearMonth,
    selectedDate: LocalDate,
    today: LocalDate,
    weekStart: DayOfWeek,
    indicators: Map<Long, DayIndicatorSummary>,
    onSelectDate: (LocalDate) -> Unit
) {
    val palette = LocalDayglassPalette.current
    val firstOfMonth = focusedMonth.atDay(1)
    val gridStart = DateTimeUtils.startOfWeek(firstOfMonth, weekStart)
    val days = (0L until 42L).map { gridStart.plusDays(it) }
    val dayHeaders = (0L..6L).map { gridStart.plusDays(it).dayOfWeek }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            dayHeaders.forEach { dow ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        dow.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(2),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
            }
        }

        days.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { day ->
                    val inMonth = day.month == focusedMonth.month
                    val isSelected = day == selectedDate
                    val isToday = day == today
                    val ind = indicators[day.toEpochDay()]

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .padding(2.dp)
                            .clip(RoundedCornerShape(DayglassRadii.sm))
                            .background(
                                when {
                                    isSelected -> palette.accentPurple.copy(alpha = 0.30f)
                                    isToday -> palette.accentBlue.copy(alpha = 0.14f)
                                    else -> Color.Transparent
                                }
                            )
                            .border(
                                width = if (isSelected || isToday) 1.dp else 0.dp,
                                color = if (isSelected) palette.accentPurple else if (isToday) palette.accentBlue.copy(alpha = 0.5f) else Color.Transparent,
                                shape = RoundedCornerShape(DayglassRadii.sm)
                            )
                            .clickable { onSelectDate(day) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = day.dayOfMonth.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                            color = if (inMonth) palette.textPrimary else palette.textMuted.copy(alpha = 0.5f)
                        )
                        IndicatorDotsRow(ind)
                    }
                }
            }
        }
    }
}

@Composable
private fun IndicatorDotsRow(ind: DayIndicatorSummary?) {
    val palette = LocalDayglassPalette.current
    Row(
        modifier = Modifier.height(6.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (ind?.hasTasks == true) {
            Box(Modifier.size(4.dp).clip(CircleShape).background(palette.accentPurple))
        }
        if (ind?.hasEvents == true) {
            Box(Modifier.size(4.dp).clip(CircleShape).background(palette.accentBlue))
        }
        if (ind?.hasDeadlines == true) {
            Box(Modifier.size(4.dp).clip(CircleShape).background(palette.accentTeal))
        }
    }
}
