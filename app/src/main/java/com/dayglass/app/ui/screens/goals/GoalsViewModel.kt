package com.dayglass.app.ui.screens.goals

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dayglass.app.data.local.dao.GoalWithDetails
import com.dayglass.app.data.local.entity.GoalEntity
import com.dayglass.app.data.local.entity.MilestoneEntity
import com.dayglass.app.data.local.entity.ReminderEntity
import com.dayglass.app.data.local.entity.TaskEntity
import com.dayglass.app.data.model.GoalCategory
import com.dayglass.app.data.model.GoalStatus
import com.dayglass.app.data.model.Priority
import com.dayglass.app.data.model.ReminderTargetType
import com.dayglass.app.data.preferences.UserPreferences
import com.dayglass.app.data.preferences.UserPreferencesRepository
import com.dayglass.app.data.repository.DayglassRepository
import com.dayglass.app.notifications.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

data class GoalsUiState(
    val selectedStatus: GoalStatus = GoalStatus.ACTIVE,
    val goals: List<GoalWithDetails> = emptyList(),
    val allCounts: Map<GoalStatus, Int> = emptyMap(),
    val preferences: UserPreferences = UserPreferences()
)

class GoalsViewModel(
    private val app: Application,
    private val repository: DayglassRepository,
    private val preferencesRepository: UserPreferencesRepository
) : AndroidViewModel(app) {

    private val selectedStatus = MutableStateFlow(GoalStatus.ACTIVE)

    val uiState: StateFlow<GoalsUiState> = combine(
        selectedStatus,
        repository.observeAllGoalsWithDetails(),
        preferencesRepository.preferencesFlow
    ) { status, allGoals, prefs ->
        val counts = GoalStatus.entries.associateWith { st ->
            allGoals.count { it.goal.status == st.name }
        }
        val filtered = allGoals.filter { it.goal.status == status.name }
        GoalsUiState(
            selectedStatus = status,
            goals = filtered,
            allCounts = counts,
            preferences = prefs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = GoalsUiState()
    )

    fun selectStatus(status: GoalStatus) {
        selectedStatus.value = status
    }

    fun observeGoalDetail(goalId: Long): Flow<GoalWithDetails?> =
        repository.observeGoalWithDetails(goalId)

    fun saveGoal(
        existing: GoalEntity? = null,
        title: String,
        description: String,
        category: GoalCategory,
        status: GoalStatus,
        priority: Priority,
        startDate: LocalDate,
        targetDate: LocalDate?,
        notes: String = existing?.notes.orEmpty(),
        enableDeadlineReminder: Boolean = false
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val goal = existing?.copy(
                title = title.trim(),
                description = description.trim(),
                category = category.name,
                status = status.name,
                priority = priority.name,
                startDateEpochDay = startDate.toEpochDay(),
                targetDateEpochDay = targetDate?.toEpochDay(),
                notes = notes.trim(),
                completedAtMillis = if (status == GoalStatus.COMPLETED) existing.completedAtMillis ?: now else null
            ) ?: GoalEntity(
                title = title.trim(),
                description = description.trim(),
                category = category.name,
                status = status.name,
                priority = priority.name,
                startDateEpochDay = startDate.toEpochDay(),
                targetDateEpochDay = targetDate?.toEpochDay(),
                notes = notes.trim(),
                createdAtMillis = now,
                completedAtMillis = if (status == GoalStatus.COMPLETED) now else null
            )
            val savedId = repository.saveGoal(goal)
            val effectiveId = if (existing != null && existing.id > 0) existing.id else savedId

            if (enableDeadlineReminder && targetDate != null) {
                val prefs = preferencesRepository.preferencesFlow.first()
                val triggerMillis = targetDate
                    .atTime(LocalTime.of(prefs.defaultReminderHour, prefs.defaultReminderMinute))
                    .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                val reminder = ReminderEntity(
                    targetType = ReminderTargetType.GOAL.name,
                    targetId = effectiveId,
                    title = "Goal deadline: ${title.trim()}",
                    message = "Target date reached",
                    triggerAtMillis = triggerMillis,
                    isDailyRecurring = false,
                    isEnabled = true
                )
                val remId = repository.saveReminder(reminder)
                ReminderScheduler.scheduleReminder(app, reminder.copy(id = remId), prefs.notificationsEnabled)
            }
        }
    }

    fun setGoalStatus(goal: GoalEntity, status: GoalStatus) {
        viewModelScope.launch { repository.setGoalStatus(goal, status) }
    }

    fun deleteGoal(goal: GoalEntity) {
        viewModelScope.launch {
            val rem = repository.getReminderForTarget(ReminderTargetType.GOAL, goal.id)
            if (rem != null) ReminderScheduler.cancelReminder(app, rem.id)
            repository.deleteGoal(goal)
        }
    }

    fun updateManualProgress(goal: GoalEntity, percent: Int, isManual: Boolean) {
        viewModelScope.launch {
            repository.updateGoal(
                goal.copy(
                    isManualProgress = isManual,
                    progressPercent = percent.coerceIn(0, 100)
                )
            )
            if (!isManual) {
                repository.recalculateGoalProgress(goal.id)
            }
        }
    }

    fun updateGoalNotes(goal: GoalEntity, notes: String) {
        viewModelScope.launch {
            repository.updateGoal(goal.copy(notes = notes))
        }
    }

    fun addMilestone(goalId: Long, title: String) {
        if (title.isBlank()) return
        viewModelScope.launch { repository.addMilestone(goalId, title) }
    }

    fun toggleMilestone(milestone: MilestoneEntity) {
        viewModelScope.launch { repository.toggleMilestone(milestone) }
    }

    fun deleteMilestone(milestone: MilestoneEntity) {
        viewModelScope.launch { repository.deleteMilestone(milestone) }
    }

    fun addTaskToGoal(goalId: Long, title: String, date: LocalDate, priority: Priority) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.saveTask(
                TaskEntity(
                    title = title.trim(),
                    scheduledDateEpochDay = date.toEpochDay(),
                    priority = priority.name,
                    goalId = goalId,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun toggleGoalTask(task: TaskEntity) {
        viewModelScope.launch { repository.toggleTaskCompleted(task) }
    }
}
