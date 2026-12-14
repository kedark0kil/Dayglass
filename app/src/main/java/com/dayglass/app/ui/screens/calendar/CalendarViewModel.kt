package com.dayglass.app.ui.screens.calendar

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dayglass.app.data.local.entity.CalendarEventEntity
import com.dayglass.app.data.local.entity.GoalEntity
import com.dayglass.app.data.local.entity.HabitEntity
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
import com.dayglass.app.ui.util.DateTimeUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId

enum class CalendarViewMode(val displayName: String) {
    MONTHLY("Month"),
    WEEKLY("Week"),
    DAILY("Agenda")
}

data class DayIndicatorSummary(
    val hasTasks: Boolean = false,
    val hasEvents: Boolean = false,
    val hasDeadlines: Boolean = false
)

data class CalendarUiState(
    val viewMode: CalendarViewMode = CalendarViewMode.MONTHLY,
    val selectedDate: LocalDate = LocalDate.now(),
    val focusedMonth: YearMonth = YearMonth.now(),
    val weekDays: List<LocalDate> = emptyList(),
    val dayIndicators: Map<Long, DayIndicatorSummary> = emptyMap(),
    val tasksForSelectedDate: List<TaskEntity> = emptyList(),
    val eventsForSelectedDate: List<CalendarEventEntity> = emptyList(),
    val deadlinesForSelectedDate: List<GoalEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val completedHabitIdsOnDate: Set<Long> = emptySet(),
    val allGoals: List<GoalEntity> = emptyList(),
    val taskIdsWithReminders: Set<Long> = emptySet(),
    val preferences: UserPreferences = UserPreferences()
)

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModel(
    private val app: Application,
    private val repository: DayglassRepository,
    private val preferencesRepository: UserPreferencesRepository
) : AndroidViewModel(app) {

    private val viewMode = MutableStateFlow(CalendarViewMode.MONTHLY)
    private val selectedDate = MutableStateFlow(LocalDate.now())
    private val focusedMonth = MutableStateFlow(YearMonth.now())

    private val rangeTasksFlow = focusedMonth.flatMapLatest { ym ->
        val start = ym.atDay(1).minusDays(7).toEpochDay()
        val end = ym.atEndOfMonth().plusDays(7).toEpochDay()
        repository.observeTasksInRange(start, end)
    }

    private val rangeEventsFlow = focusedMonth.flatMapLatest { ym ->
        val start = ym.atDay(1).minusDays(7).toEpochDay()
        val end = ym.atEndOfMonth().plusDays(7).toEpochDay()
        repository.observeEventsInRange(start, end)
    }

    private val dayCompletionsFlow = selectedDate.flatMapLatest { date ->
        val epoch = date.toEpochDay()
        repository.observeCompletionsInRange(epoch, epoch)
    }

    val uiState: StateFlow<CalendarUiState> = combine(
        viewMode,
        selectedDate,
        focusedMonth,
        rangeTasksFlow,
        rangeEventsFlow,
        repository.observeAllGoalsWithDetails(),
        repository.observeActiveHabits(),
        dayCompletionsFlow,
        preferencesRepository.preferencesFlow,
        repository.observeAllReminders()
    ) { values ->
        val mode = values[0] as CalendarViewMode
        val selDate = values[1] as LocalDate
        val ym = values[2] as YearMonth
        @Suppress("UNCHECKED_CAST")
        val tasks = values[3] as List<TaskEntity>
        @Suppress("UNCHECKED_CAST")
        val events = values[4] as List<CalendarEventEntity>
        @Suppress("UNCHECKED_CAST")
        val goalsWithDetails = values[5] as List<com.dayglass.app.data.local.dao.GoalWithDetails>
        @Suppress("UNCHECKED_CAST")
        val habits = values[6] as List<HabitEntity>
        @Suppress("UNCHECKED_CAST")
        val completions = values[7] as List<com.dayglass.app.data.local.entity.HabitCompletionEntity>
        val prefs = values[8] as UserPreferences
        @Suppress("UNCHECKED_CAST")
        val allReminders = values[9] as List<ReminderEntity>

        val goals = goalsWithDetails.map { it.goal }
        val activeGoals = goals.filter { it.status == GoalStatus.ACTIVE.name || it.status == GoalStatus.UPCOMING.name }

        val indicators = mutableMapOf<Long, DayIndicatorSummary>()
        tasks.forEach { t ->
            val cur = indicators[t.scheduledDateEpochDay] ?: DayIndicatorSummary()
            indicators[t.scheduledDateEpochDay] = cur.copy(hasTasks = true)
        }
        events.forEach { e ->
            val cur = indicators[e.dateEpochDay] ?: DayIndicatorSummary()
            indicators[e.dateEpochDay] = cur.copy(hasEvents = true)
        }
        activeGoals.forEach { g ->
            g.targetDateEpochDay?.let { d ->
                val cur = indicators[d] ?: DayIndicatorSummary()
                indicators[d] = cur.copy(hasDeadlines = true)
            }
        }

        val selEpoch = selDate.toEpochDay()
        val weekStart = DateTimeUtils.startOfWeek(selDate, prefs.weekStartDay.dayOfWeek)

        CalendarUiState(
            viewMode = mode,
            selectedDate = selDate,
            focusedMonth = ym,
            weekDays = DateTimeUtils.weekDays(weekStart),
            dayIndicators = indicators,
            tasksForSelectedDate = tasks.filter { it.scheduledDateEpochDay == selEpoch },
            eventsForSelectedDate = events.filter { it.dateEpochDay == selEpoch },
            deadlinesForSelectedDate = activeGoals.filter { it.targetDateEpochDay == selEpoch },
            habits = habits,
            completedHabitIdsOnDate = completions.map { it.habitId }.toSet(),
            allGoals = goals,
            taskIdsWithReminders = allReminders.filter { it.isEnabled && it.targetType == ReminderTargetType.TASK.name }.map { it.targetId }.toSet(),
            preferences = prefs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CalendarUiState()
    )

    fun setViewMode(mode: CalendarViewMode) {
        viewMode.value = mode
    }

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
        focusedMonth.value = YearMonth.from(date)
    }

    fun previousPeriod() {
        when (viewMode.value) {
            CalendarViewMode.MONTHLY -> focusedMonth.value = focusedMonth.value.minusMonths(1)
            CalendarViewMode.WEEKLY -> selectDate(selectedDate.value.minusWeeks(1))
            CalendarViewMode.DAILY -> selectDate(selectedDate.value.minusDays(1))
        }
    }

    fun nextPeriod() {
        when (viewMode.value) {
            CalendarViewMode.MONTHLY -> focusedMonth.value = focusedMonth.value.plusMonths(1)
            CalendarViewMode.WEEKLY -> selectDate(selectedDate.value.plusWeeks(1))
            CalendarViewMode.DAILY -> selectDate(selectedDate.value.plusDays(1))
        }
    }

    fun jumpToToday() {
        val today = LocalDate.now()
        selectedDate.value = today
        focusedMonth.value = YearMonth.from(today)
    }

    fun toggleTask(task: TaskEntity) {
        viewModelScope.launch { repository.toggleTaskCompleted(task) }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            val rem = repository.getReminderForTarget(ReminderTargetType.TASK, task.id)
            if (rem != null) ReminderScheduler.cancelReminder(app, rem.id)
            repository.deleteTask(task)
        }
    }

    fun toggleHabit(habitId: Long) {
        viewModelScope.launch {
            repository.toggleHabitCompletion(habitId, selectedDate.value.toEpochDay())
        }
    }

    fun saveTask(
        existing: TaskEntity? = null,
        title: String,
        description: String,
        date: LocalDate,
        timeMinutes: Int?,
        priority: Priority,
        goalId: Long?,
        enableReminder: Boolean
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val task = existing?.copy(
                title = title.trim(),
                description = description.trim(),
                scheduledDateEpochDay = date.toEpochDay(),
                scheduledTimeMinutes = timeMinutes,
                priority = priority.name,
                goalId = goalId
            ) ?: TaskEntity(
                title = title.trim(),
                description = description.trim(),
                scheduledDateEpochDay = date.toEpochDay(),
                scheduledTimeMinutes = timeMinutes,
                priority = priority.name,
                goalId = goalId,
                createdAtMillis = System.currentTimeMillis()
            )
            val savedId = repository.saveTask(task)
            val effectiveId = if (existing != null && existing.id > 0) existing.id else savedId
            if (enableReminder) {
                val prefs = preferencesRepository.preferencesFlow.first()
                val old = repository.getReminderForTarget(ReminderTargetType.TASK, effectiveId)
                val mins = timeMinutes ?: (prefs.defaultReminderHour * 60 + prefs.defaultReminderMinute)
                val triggerMillis = date.atTime(LocalTime.of(mins / 60, mins % 60))
                    .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                val rem = ReminderEntity(
                    id = old?.id ?: 0L,
                    targetType = ReminderTargetType.TASK.name,
                    targetId = effectiveId,
                    title = title.trim(),
                    message = description.ifBlank { "Task due" },
                    triggerAtMillis = triggerMillis
                )
                val remId = repository.saveReminder(rem)
                val finalId = if (old != null && old.id > 0) old.id else remId
                ReminderScheduler.scheduleReminder(app, rem.copy(id = finalId), prefs.notificationsEnabled)
            } else if (existing != null) {
                val old = repository.getReminderForTarget(ReminderTargetType.TASK, effectiveId)
                if (old != null) ReminderScheduler.cancelReminder(app, old.id)
                repository.deleteReminderForTarget(ReminderTargetType.TASK, effectiveId)
            }
        }
    }

    fun saveEvent(
        existing: CalendarEventEntity? = null,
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
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val event = existing?.copy(
                title = title.trim(),
                description = description.trim(),
                dateEpochDay = date.toEpochDay(),
                startTimeMinutes = startTimeMinutes,
                endTimeMinutes = endTimeMinutes,
                category = category.name,
                priority = priority.name,
                location = location.trim(),
                goalId = goalId
            ) ?: CalendarEventEntity(
                title = title.trim(),
                description = description.trim(),
                dateEpochDay = date.toEpochDay(),
                startTimeMinutes = startTimeMinutes,
                endTimeMinutes = endTimeMinutes,
                category = category.name,
                priority = priority.name,
                location = location.trim(),
                goalId = goalId,
                createdAtMillis = System.currentTimeMillis()
            )
            val savedId = repository.saveEvent(event)
            val effectiveId = if (existing != null && existing.id > 0) existing.id else savedId
            if (enableReminder) {
                val prefs = preferencesRepository.preferencesFlow.first()
                val mins = startTimeMinutes ?: (prefs.defaultReminderHour * 60 + prefs.defaultReminderMinute)
                val triggerMillis = date.atTime(LocalTime.of(mins / 60, mins % 60))
                    .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                val rem = ReminderEntity(
                    targetType = ReminderTargetType.EVENT.name,
                    targetId = effectiveId,
                    title = title.trim(),
                    message = location.ifBlank { "Scheduled event" },
                    triggerAtMillis = triggerMillis
                )
                val remId = repository.saveReminder(rem)
                ReminderScheduler.scheduleReminder(app, rem.copy(id = remId), prefs.notificationsEnabled)
            }
        }
    }

    fun deleteEvent(event: CalendarEventEntity) {
        viewModelScope.launch {
            val rem = repository.getReminderForTarget(ReminderTargetType.EVENT, event.id)
            if (rem != null) ReminderScheduler.cancelReminder(app, rem.id)
            repository.deleteEvent(event)
        }
    }
}
