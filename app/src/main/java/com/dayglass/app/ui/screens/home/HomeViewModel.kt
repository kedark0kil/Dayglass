package com.dayglass.app.ui.screens.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dayglass.app.data.local.entity.CalendarEventEntity
import com.dayglass.app.data.local.entity.ExpenseEntity
import com.dayglass.app.data.local.entity.GoalEntity
import com.dayglass.app.data.local.entity.HabitEntity
import com.dayglass.app.data.local.entity.IdeaEntity
import com.dayglass.app.data.local.entity.NoteEntity
import com.dayglass.app.data.local.entity.ReminderEntity
import com.dayglass.app.data.local.entity.TaskEntity
import com.dayglass.app.data.model.ComingUpFilter
import com.dayglass.app.data.model.ExpenseCategory
import com.dayglass.app.data.model.GoalCategory
import com.dayglass.app.data.model.PaymentMethod
import com.dayglass.app.data.model.TransactionType
import com.dayglass.app.data.model.GoalStatus
import com.dayglass.app.data.model.IdeaCategory
import com.dayglass.app.data.model.Priority
import com.dayglass.app.data.model.ReminderTargetType
import com.dayglass.app.data.preferences.UserPreferences
import com.dayglass.app.data.preferences.UserPreferencesRepository
import com.dayglass.app.data.repository.ComingUpItem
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
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

data class HabitDashboardItem(
    val habit: HabitEntity,
    val isCompletedOnSelectedDate: Boolean,
    val currentStreak: Int,
    val weekHistory: List<Boolean>
)

data class HomeUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val weekDays: List<LocalDate> = emptyList(),
    val datesWithIndicators: Set<Long> = emptySet(),
    val tasksForSelectedDate: List<TaskEntity> = emptyList(),
    val eventsForSelectedDate: List<CalendarEventEntity> = emptyList(),
    val goalTitlesById: Map<Long, String> = emptyMap(),
    val allGoals: List<GoalEntity> = emptyList(),
    val dailyCompletionPercent: Int = 0,
    val weeklyCompletionPercent: Int = 0,
    val activeGoalsCount: Int = 0,
    val completedGoalsCount: Int = 0,
    val comingUpFilter: ComingUpFilter = ComingUpFilter.TODAY,
    val comingUpItems: List<ComingUpItem> = emptyList(),
    val habits: List<HabitDashboardItem> = emptyList(),
    val monthlyExpensesTotal: Double = 0.0,
    val todayExpensesTotal: Double = 0.0,
    val taskIdsWithReminders: Set<Long> = emptySet(),
    val preferences: UserPreferences = UserPreferences()
)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val app: Application,
    private val repository: DayglassRepository,
    private val preferencesRepository: UserPreferencesRepository
) : AndroidViewModel(app) {

    private val selectedDate = MutableStateFlow(LocalDate.now())
    private val weekAnchorDate = MutableStateFlow(LocalDate.now())
    private val comingUpFilter = MutableStateFlow(ComingUpFilter.TODAY)

    private val tasksForSelectedFlow = selectedDate.flatMapLatest { date ->
        repository.observeTasksForDate(date.toEpochDay())
    }

    private val eventsForSelectedFlow = selectedDate.flatMapLatest { date ->
        repository.observeEventsForDate(date.toEpochDay())
    }

    private val weekRangeFlow = combine(
        weekAnchorDate,
        preferencesRepository.preferencesFlow
    ) { anchor, prefs ->
        val start = DateTimeUtils.startOfWeek(anchor, prefs.weekStartDay.dayOfWeek)
        DateTimeUtils.weekDays(start)
    }

    private val weekTasksFlow = weekRangeFlow.flatMapLatest { days ->
        repository.observeTasksInRange(days.first().toEpochDay(), days.last().toEpochDay())
    }

    private val weekEventsFlow = weekRangeFlow.flatMapLatest { days ->
        repository.observeEventsInRange(days.first().toEpochDay(), days.last().toEpochDay())
    }

    private val comingUpFlow = combine(
        selectedDate,
        comingUpFilter
    ) { _, filter -> filter }.flatMapLatest { _ ->
        val now = LocalDateTime.now()
        val todayEpoch = now.toLocalDate().toEpochDay()
        val nowMins = now.hour * 60 + now.minute
        val nowMillis = System.currentTimeMillis()
        repository.observeComingUpItems(todayEpoch, nowMins, nowMillis)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        selectedDate,
        weekRangeFlow,
        tasksForSelectedFlow,
        eventsForSelectedFlow,
        weekTasksFlow,
        weekEventsFlow,
        repository.observeAllGoalsWithDetails(),
        repository.observeActiveHabits(),
        repository.observeAllCompletions(),
        comingUpFlow,
        comingUpFilter,
        preferencesRepository.preferencesFlow,
        repository.observeAllExpenses(),
        repository.observeAllReminders()
    ) { values ->
        val selDate = values[0] as LocalDate
        @Suppress("UNCHECKED_CAST")
        val weekDays = values[1] as List<LocalDate>
        @Suppress("UNCHECKED_CAST")
        val dayTasks = values[2] as List<TaskEntity>
        @Suppress("UNCHECKED_CAST")
        val dayEvents = values[3] as List<CalendarEventEntity>
        @Suppress("UNCHECKED_CAST")
        val weekTasks = values[4] as List<TaskEntity>
        @Suppress("UNCHECKED_CAST")
        val weekEvents = values[5] as List<CalendarEventEntity>
        @Suppress("UNCHECKED_CAST")
        val goalsWithDetails = values[6] as List<com.dayglass.app.data.local.dao.GoalWithDetails>
        @Suppress("UNCHECKED_CAST")
        val habits = values[7] as List<HabitEntity>
        @Suppress("UNCHECKED_CAST")
        val allCompletions = values[8] as List<com.dayglass.app.data.local.entity.HabitCompletionEntity>
        @Suppress("UNCHECKED_CAST")
        val allComingUp = values[9] as List<ComingUpItem>
        val filter = values[10] as ComingUpFilter
        val prefs = values[11] as UserPreferences
        @Suppress("UNCHECKED_CAST")
        val allExpenses = values[12] as List<ExpenseEntity>
        @Suppress("UNCHECKED_CAST")
        val allReminders = values[13] as List<ReminderEntity>

        val goals = goalsWithDetails.map { it.goal }
        val goalTitles = goals.associate { it.id to it.title }
        val activeGoals = goals.count { it.status == GoalStatus.ACTIVE.name }
        val completedGoals = goals.count { it.status == GoalStatus.COMPLETED.name }

        val selEpoch = selDate.toEpochDay()
        val today = LocalDate.now()
        val todayEpoch = today.toEpochDay()

        val completionsByHabit = allCompletions.groupBy { it.habitId }
            .mapValues { (_, list) -> list.map { it.dateEpochDay }.toSet() }

        val habitItems = habits.map { habit ->
            val daysSet = completionsByHabit[habit.id].orEmpty()
            HabitDashboardItem(
                habit = habit,
                isCompletedOnSelectedDate = selEpoch in daysSet,
                currentStreak = repository.calculateCurrentStreak(daysSet, todayEpoch),
                weekHistory = weekDays.map { it.toEpochDay() in daysSet }
            )
        }

        // Daily completion combines tasks + habits for selected date
        val totalDailyUnits = dayTasks.size + habits.size
        val completedDailyUnits = dayTasks.count { it.isCompleted } +
            habitItems.count { it.isCompletedOnSelectedDate }
        val dailyPercent = if (totalDailyUnits > 0) {
            (completedDailyUnits * 100) / totalDailyUnits
        } else 0

        // Weekly completion
        val weekTotalTasks = weekTasks.size
        val weekDoneTasks = weekTasks.count { it.isCompleted }
        val weekHabitTarget = habits.size * 7
        val weekEpochSet = weekDays.map { it.toEpochDay() }.toSet()
        val weekHabitDone = allCompletions.count { it.dateEpochDay in weekEpochSet }
        val weekTotalUnits = weekTotalTasks + weekHabitTarget
        val weekPercent = if (weekTotalUnits > 0) {
            ((weekDoneTasks + weekHabitDone) * 100) / weekTotalUnits
        } else 0

        val indicators = buildSet {
            weekTasks.forEach { add(it.scheduledDateEpochDay) }
            weekEvents.forEach { add(it.dateEpochDay) }
            goals.forEach { g -> g.targetDateEpochDay?.let { add(it) } }
        }

        val filteredComingUp = allComingUp.filter { item ->
            when (filter) {
                ComingUpFilter.TODAY -> item.dateEpochDay == todayEpoch
                ComingUpFilter.TOMORROW -> item.dateEpochDay == todayEpoch + 1
                ComingUpFilter.THIS_WEEK -> item.dateEpochDay in todayEpoch..(todayEpoch + 6)
                ComingUpFilter.LATER -> item.dateEpochDay > todayEpoch + 6
            }
        }

        HomeUiState(
            selectedDate = selDate,
            weekDays = weekDays,
            datesWithIndicators = indicators,
            tasksForSelectedDate = dayTasks,
            eventsForSelectedDate = dayEvents,
            goalTitlesById = goalTitles,
            allGoals = goals,
            dailyCompletionPercent = dailyPercent.coerceIn(0, 100),
            weeklyCompletionPercent = weekPercent.coerceIn(0, 100),
            activeGoalsCount = activeGoals,
            completedGoalsCount = completedGoals,
            comingUpFilter = filter,
            comingUpItems = filteredComingUp,
            habits = habitItems,
            monthlyExpensesTotal = run {
                val ym = java.time.YearMonth.from(today)
                val startEp = ym.atDay(1).toEpochDay()
                val endEp = ym.atEndOfMonth().toEpochDay()
                allExpenses.filter { it.dateEpochDay in startEp..endEp && it.transactionType == TransactionType.EXPENSE.name }.sumOf { it.amount }
            },
            todayExpensesTotal = allExpenses.filter { it.dateEpochDay == todayEpoch && it.transactionType == TransactionType.EXPENSE.name }.sumOf { it.amount },
            taskIdsWithReminders = allReminders.filter { it.isEnabled && it.targetType == ReminderTargetType.TASK.name }.map { it.targetId }.toSet(),
            preferences = prefs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
        weekAnchorDate.value = date
    }

    fun previousWeek() {
        weekAnchorDate.value = weekAnchorDate.value.minusWeeks(1)
    }

    fun nextWeek() {
        weekAnchorDate.value = weekAnchorDate.value.plusWeeks(1)
    }

    fun jumpToToday() {
        val today = LocalDate.now()
        selectedDate.value = today
        weekAnchorDate.value = today
    }

    fun setComingUpFilter(filter: ComingUpFilter) {
        comingUpFilter.value = filter
    }

    fun toggleTask(task: TaskEntity) {
        viewModelScope.launch { repository.toggleTaskCompleted(task) }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            val reminder = repository.getReminderForTarget(ReminderTargetType.TASK, task.id)
            if (reminder != null) ReminderScheduler.cancelReminder(app, reminder.id)
            repository.deleteTask(task)
        }
    }

    fun moveTaskUp(index: Int, tasks: List<TaskEntity>) {
        if (index <= 0 || index >= tasks.size) return
        viewModelScope.launch { repository.swapTaskOrder(tasks[index], tasks[index - 1]) }
    }

    fun moveTaskDown(index: Int, tasks: List<TaskEntity>) {
        if (index < 0 || index >= tasks.lastIndex) return
        viewModelScope.launch { repository.swapTaskOrder(tasks[index], tasks[index + 1]) }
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
            val now = System.currentTimeMillis()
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
                createdAtMillis = now
            )
            val savedId = repository.saveTask(task)
            val effectiveId = if (existing != null && existing.id > 0) existing.id else savedId
            if (enableReminder) {
                val prefs = preferencesRepository.preferencesFlow.first()
                val old = repository.getReminderForTarget(ReminderTargetType.TASK, effectiveId)
                val mins = timeMinutes ?: (prefs.defaultReminderHour * 60 + prefs.defaultReminderMinute)
                val triggerMillis = date.atTime(LocalTime.of(mins / 60, mins % 60))
                    .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                val reminder = ReminderEntity(
                    id = old?.id ?: 0L,
                    targetType = ReminderTargetType.TASK.name,
                    targetId = effectiveId,
                    title = title.trim(),
                    message = description.trim().ifBlank { "Task scheduled in Dayglass" },
                    triggerAtMillis = triggerMillis,
                    isDailyRecurring = false,
                    isEnabled = true
                )
                val remId = repository.saveReminder(reminder)
                val finalId = if (old != null && old.id > 0) old.id else remId
                ReminderScheduler.scheduleReminder(app, reminder.copy(id = finalId), prefs.notificationsEnabled)
            } else if (existing != null) {
                val old = repository.getReminderForTarget(ReminderTargetType.TASK, effectiveId)
                if (old != null) ReminderScheduler.cancelReminder(app, old.id)
                repository.deleteReminderForTarget(ReminderTargetType.TASK, effectiveId)
            }
        }
    }

    fun toggleHabit(habitId: Long) {
        viewModelScope.launch {
            repository.toggleHabitCompletion(habitId, selectedDate.value.toEpochDay())
        }
    }

    fun saveHabit(
        existing: HabitEntity? = null,
        title: String,
        description: String,
        category: GoalCategory,
        targetDaysPerWeek: Int,
        reminderTimeMinutes: Int?
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val habit = existing?.copy(
                title = title.trim(),
                description = description.trim(),
                category = category.name,
                targetDaysPerWeek = targetDaysPerWeek.coerceIn(1, 7),
                reminderTimeMinutes = reminderTimeMinutes
            ) ?: HabitEntity(
                title = title.trim(),
                description = description.trim(),
                category = category.name,
                targetDaysPerWeek = targetDaysPerWeek.coerceIn(1, 7),
                reminderTimeMinutes = reminderTimeMinutes,
                createdAtMillis = System.currentTimeMillis()
            )
            val savedId = repository.saveHabit(habit)
            val effectiveId = if (existing != null && existing.id > 0) existing.id else savedId
            if (reminderTimeMinutes != null) {
                val prefs = preferencesRepository.preferencesFlow.first()
                val old = repository.getReminderForTarget(ReminderTargetType.HABIT, effectiveId)
                val triggerMillis = LocalDate.now()
                    .atTime(LocalTime.of(reminderTimeMinutes / 60, reminderTimeMinutes % 60))
                    .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                val reminder = ReminderEntity(
                    id = old?.id ?: 0L,
                    targetType = ReminderTargetType.HABIT.name,
                    targetId = effectiveId,
                    title = "Habit: ${title.trim()}",
                    message = "Time for your daily habit",
                    triggerAtMillis = triggerMillis,
                    isDailyRecurring = true,
                    isEnabled = true
                )
                val remId = repository.saveReminder(reminder)
                val finalId = if (old != null && old.id > 0) old.id else remId
                ReminderScheduler.scheduleReminder(app, reminder.copy(id = finalId), prefs.notificationsEnabled)
            } else if (existing != null) {
                val old = repository.getReminderForTarget(ReminderTargetType.HABIT, effectiveId)
                if (old != null) ReminderScheduler.cancelReminder(app, old.id)
                repository.deleteReminderForTarget(ReminderTargetType.HABIT, effectiveId)
            }
        }
    }

    fun deleteHabit(habit: HabitEntity) {
        viewModelScope.launch {
            val old = repository.getReminderForTarget(ReminderTargetType.HABIT, habit.id)
            if (old != null) ReminderScheduler.cancelReminder(app, old.id)
            repository.deleteHabit(habit)
        }
    }

    fun saveGoal(
        title: String,
        description: String,
        category: GoalCategory,
        priority: Priority,
        targetDate: LocalDate?
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.saveGoal(
                GoalEntity(
                    title = title.trim(),
                    description = description.trim(),
                    category = category.name,
                    status = GoalStatus.ACTIVE.name,
                    priority = priority.name,
                    startDateEpochDay = LocalDate.now().toEpochDay(),
                    targetDateEpochDay = targetDate?.toEpochDay(),
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun saveEvent(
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
            val eventId = repository.saveEvent(
                CalendarEventEntity(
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
            )
            if (enableReminder) {
                val prefs = preferencesRepository.preferencesFlow.first()
                val mins = startTimeMinutes ?: (prefs.defaultReminderHour * 60 + prefs.defaultReminderMinute)
                val triggerMillis = date.atTime(LocalTime.of(mins / 60, mins % 60))
                    .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                val reminder = ReminderEntity(
                    targetType = ReminderTargetType.EVENT.name,
                    targetId = eventId,
                    title = title.trim(),
                    message = location.ifBlank { "Upcoming event" },
                    triggerAtMillis = triggerMillis,
                    isDailyRecurring = false,
                    isEnabled = true
                )
                val remId = repository.saveReminder(reminder)
                ReminderScheduler.scheduleReminder(app, reminder.copy(id = remId), prefs.notificationsEnabled)
            }
        }
    }

    fun saveIdea(title: String, description: String, category: IdeaCategory, tags: String) {
        if (title.isBlank()) return
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            repository.saveIdea(
                IdeaEntity(
                    title = title.trim(),
                    description = description.trim(),
                    category = category.name,
                    tags = tags.trim(),
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
        }
    }

    fun saveExpense(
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
    ) {
        if (title.isBlank() || amount <= 0.0) return
        viewModelScope.launch {
            val cleanAcc = accountName.trim().ifBlank { "Cash" }
            val cleanToAcc = if (transactionType == TransactionType.TRANSFER) toAccountName.trim() else ""
            val cleanCat = if (transactionType == TransactionType.TRANSFER) "Transfer" else categoryName.trim().ifBlank { "Other" }
            val payment = if (cleanAcc.equals("Cash", ignoreCase = true)) PaymentMethod.CASH else PaymentMethod.BANK_TRANSFER
            repository.saveExpense(
                ExpenseEntity(
                    title = title.trim(),
                    amount = amount,
                    transactionType = transactionType.name,
                    category = cleanCat,
                    dateEpochDay = date.toEpochDay(),
                    timeMinutes = timeMinutes,
                    paymentMethod = payment.name,
                    accountName = cleanAcc,
                    toAccountName = cleanToAcc,
                    notes = notes.trim(),
                    goalId = goalId,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun saveNote(title: String, content: String) {
        if (title.isBlank()) return
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            repository.saveNote(
                NoteEntity(
                    title = title.trim(),
                    content = content.trim(),
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
        }
    }
}
