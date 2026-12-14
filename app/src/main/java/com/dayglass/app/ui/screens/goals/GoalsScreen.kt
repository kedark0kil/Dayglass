package com.dayglass.app.ui.screens.goals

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dayglass.app.data.local.dao.GoalWithDetails
import com.dayglass.app.data.local.entity.GoalEntity
import com.dayglass.app.data.model.GoalCategory
import com.dayglass.app.data.model.GoalStatus
import com.dayglass.app.data.model.Priority
import com.dayglass.app.ui.screens.components.GoalEditorSheet
import com.dayglass.app.ui.theme.CategoryChip
import com.dayglass.app.ui.theme.DayglassRadii
import com.dayglass.app.ui.theme.DayglassSpacing
import com.dayglass.app.ui.theme.GlassCard
import com.dayglass.app.ui.theme.GlassPill
import com.dayglass.app.ui.theme.LocalDayglassPalette
import com.dayglass.app.ui.theme.PriorityBadge
import java.time.LocalDate

@Composable
fun GoalsScreen(
    viewModel: GoalsViewModel,
    onOpenGoalDetail: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalDayglassPalette.current
    var creatingGoal by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<GoalEntity?>(null) }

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
                Column {
                    Text("Goals", style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
                    Text("Turn long-term ambitions into milestones.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                }
                IconButton(onClick = { creatingGoal = true }) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add goal", tint = palette.accentPurple)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
            ) {
                GoalStatus.entries.forEach { status ->
                    val count = state.allCounts[status] ?: 0
                    GlassPill(
                        text = "${status.displayName} ($count)",
                        selected = state.selectedStatus == status,
                        onClick = { viewModel.selectStatus(status) }
                    )
                }
            }
        }

        if (state.goals.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No ${state.selectedStatus.displayName.lowercase()} goals yet.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textSecondary
                    )
                }
            }
        } else {
            items(state.goals, key = { it.goal.id }) { item ->
                GoalListCard(
                    item = item,
                    dateFormat = { d -> state.preferences.dateFormat.format(d) },
                    onClick = { onOpenGoalDetail(item.goal.id) },
                    onEdit = { editingGoal = item.goal },
                    onDelete = { viewModel.deleteGoal(item.goal) }
                )
            }
        }
    }

    if (creatingGoal || editingGoal != null) {
        GoalEditorSheet(
            existing = editingGoal,
            onDismiss = {
                creatingGoal = false
                editingGoal = null
            },
            onSave = { title, desc, cat, status, priority, start, target, remind ->
                viewModel.saveGoal(
                    existing = editingGoal,
                    title = title,
                    description = desc,
                    category = cat,
                    status = status,
                    priority = priority,
                    startDate = start,
                    targetDate = target,
                    enableDeadlineReminder = remind
                )
            }
        )
    }
}

@Composable
private fun GoalListCard(
    item: GoalWithDetails,
    dateFormat: (LocalDate) -> String,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalDayglassPalette.current
    val goal = item.goal
    val cat = runCatching { GoalCategory.valueOf(goal.category) }.getOrDefault(GoalCategory.OTHER)
    val priority = runCatching { Priority.valueOf(goal.priority) }.getOrDefault(Priority.MEDIUM)
    val doneMilestones = item.milestones.count { it.isCompleted }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(goal.title, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                if (goal.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(goal.description, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary, maxLines = 2)
                }
            }
            Row {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Edit goal", tint = palette.textSecondary)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.Delete, contentDescription = "Delete goal", tint = palette.statusDanger)
                }
            }
        }

        Spacer(modifier = Modifier.height(DayglassSpacing.xs))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CategoryChip(label = cat.displayName, accentColor = palette.accentBlue)
            PriorityBadge(priority)
            goal.targetDateEpochDay?.let { target ->
                CategoryChip(
                    label = "Due ${dateFormat(LocalDate.ofEpochDay(target))}",
                    accentColor = palette.accentTeal
                )
            }
        }

        Spacer(modifier = Modifier.height(DayglassSpacing.sm))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val subtitle = if (item.milestones.isNotEmpty()) {
                "$doneMilestones/${item.milestones.size} milestones"
            } else {
                "${item.tasks.count { it.isCompleted }}/${item.tasks.size} tasks"
            }
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
            Text(
                "${goal.progressPercent}%",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = palette.accentPurple
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { goal.progressPercent / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(DayglassRadii.pill)),
            color = palette.accentPurple,
            trackColor = palette.glassBorder
        )
    }
}
