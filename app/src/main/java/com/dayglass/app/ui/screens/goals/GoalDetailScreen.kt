package com.dayglass.app.ui.screens.goals

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dayglass.app.data.model.GoalCategory
import com.dayglass.app.data.model.GoalStatus
import com.dayglass.app.data.model.Priority
import com.dayglass.app.ui.theme.CategoryChip
import com.dayglass.app.ui.theme.DayglassRadii
import com.dayglass.app.ui.theme.DayglassSpacing
import com.dayglass.app.ui.theme.GlassCard
import com.dayglass.app.ui.theme.GlassPill
import com.dayglass.app.ui.theme.GlassProgressRing
import com.dayglass.app.ui.theme.LocalDayglassPalette
import com.dayglass.app.ui.theme.PriorityBadge
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun GoalDetailScreen(
    goalId: Long,
    viewModel: GoalsViewModel,
    onBack: () -> Unit
) {
    val detail by viewModel.observeGoalDetail(goalId).collectAsStateWithLifecycle(initialValue = null)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalDayglassPalette.current

    val item = detail
    if (item == null) {
        Column(
            modifier = Modifier.fillMaxSize().padding(DayglassSpacing.lg),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Goal not found", color = palette.textSecondary)
            Spacer(modifier = Modifier.height(8.dp))
            Button(onClick = onBack) { Text("Go back") }
        }
        return
    }

    val goal = item.goal
    val cat = runCatching { GoalCategory.valueOf(goal.category) }.getOrDefault(GoalCategory.OTHER)
    val priority = runCatching { Priority.valueOf(goal.priority) }.getOrDefault(Priority.MEDIUM)
    val status = runCatching { GoalStatus.valueOf(goal.status) }.getOrDefault(GoalStatus.ACTIVE)

    var newMilestoneTitle by remember { mutableStateOf("") }
    var newTaskTitle by remember { mutableStateOf("") }
    var notesDraft by remember(goal.id, goal.notes) { mutableStateOf(goal.notes) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                }
                Text("Goal Details", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            }
        }

        // Summary card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(goal.title, style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                        if (goal.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(goal.description, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CategoryChip(label = cat.displayName, accentColor = palette.accentBlue)
                            PriorityBadge(priority)
                        }
                    }
                    GlassProgressRing(progress = goal.progressPercent / 100f, size = 68.dp)
                }

                Spacer(modifier = Modifier.height(DayglassSpacing.sm))
                val createdDate = Instant.ofEpochMilli(goal.createdAtMillis).atZone(ZoneId.systemDefault()).toLocalDate()
                Text(
                    "Started: ${state.preferences.dateFormat.format(LocalDate.ofEpochDay(goal.startDateEpochDay))} · Created: ${state.preferences.dateFormat.format(createdDate)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textMuted
                )
                goal.targetDateEpochDay?.let { target ->
                    Text(
                        "Target completion: ${state.preferences.dateFormat.format(LocalDate.ofEpochDay(target))}",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accentTeal
                    )
                }
                goal.completedAtMillis?.let { doneMs ->
                    val doneDate = Instant.ofEpochMilli(doneMs).atZone(ZoneId.systemDefault()).toLocalDate()
                    Text(
                        "Completed on: ${state.preferences.dateFormat.format(doneDate)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.statusSuccess
                    )
                }

                Spacer(modifier = Modifier.height(DayglassSpacing.sm))
                Text("Status", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
                ) {
                    GoalStatus.entries.forEach { st ->
                        GlassPill(
                            text = st.displayName,
                            selected = status == st,
                            onClick = { viewModel.setGoalStatus(goal, st) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(DayglassSpacing.sm))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Manual progress override", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                    Switch(
                        checked = goal.isManualProgress,
                        onCheckedChange = { manual ->
                            viewModel.updateManualProgress(goal, goal.progressPercent, manual)
                        }
                    )
                }
                if (goal.isManualProgress) {
                    Slider(
                        value = goal.progressPercent.toFloat(),
                        onValueChange = { v -> viewModel.updateManualProgress(goal, v.toInt(), true) },
                        valueRange = 0f..100f
                    )
                }
            }
        }

        // Milestones
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Milestones", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(DayglassSpacing.xs))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newMilestoneTitle,
                        onValueChange = { newMilestoneTitle = it },
                        label = { Text("Add milestone") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (newMilestoneTitle.isNotBlank()) {
                                viewModel.addMilestone(goal.id, newMilestoneTitle)
                                newMilestoneTitle = ""
                            }
                        }
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add milestone", tint = palette.accentPurple)
                    }
                }

                Spacer(modifier = Modifier.height(DayglassSpacing.xs))
                if (item.milestones.isEmpty()) {
                    Text("Break this goal into smaller milestones.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        item.milestones.sortedBy { it.sortOrder }.forEach { m ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(DayglassRadii.md))
                                    .background(palette.glassHighlight)
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = m.isCompleted, onCheckedChange = { viewModel.toggleMilestone(m) })
                                Text(
                                    text = m.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (m.isCompleted) palette.textMuted else palette.textPrimary,
                                    textDecoration = if (m.isCompleted) TextDecoration.LineThrough else null,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { viewModel.deleteMilestone(m) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete milestone", tint = palette.statusDanger)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Associated Tasks
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Associated Tasks", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(DayglassSpacing.xs))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newTaskTitle,
                        onValueChange = { newTaskTitle = it },
                        label = { Text("Add task for today") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (newTaskTitle.isNotBlank()) {
                                viewModel.addTaskToGoal(goal.id, newTaskTitle, LocalDate.now(), Priority.MEDIUM)
                                newTaskTitle = ""
                            }
                        }
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add task", tint = palette.accentBlue)
                    }
                }

                Spacer(modifier = Modifier.height(DayglassSpacing.xs))
                if (item.tasks.isEmpty()) {
                    Text("No tasks linked to this goal yet.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        item.tasks.forEach { t ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(DayglassRadii.md))
                                    .background(palette.glassHighlight)
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = t.isCompleted, onCheckedChange = { viewModel.toggleGoalTask(t) })
                                Text(
                                    text = t.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (t.isCompleted) palette.textMuted else palette.textPrimary,
                                    textDecoration = if (t.isCompleted) TextDecoration.LineThrough else null,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Notes
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Goal Notes", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(DayglassSpacing.xs))
                OutlinedTextField(
                    value = notesDraft,
                    onValueChange = { notesDraft = it },
                    label = { Text("Reflections, links, or details") },
                    minLines = 3,
                    maxLines = 6,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(DayglassSpacing.xs))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Button(onClick = { viewModel.updateGoalNotes(goal, notesDraft) }) {
                        Text("Save Notes")
                    }
                }
            }
        }
    }
}
