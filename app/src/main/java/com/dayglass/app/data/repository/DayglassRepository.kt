package com.dayglass.app.data.repository

import androidx.room.withTransaction
import com.dayglass.app.data.local.DayglassDatabase
import com.dayglass.app.data.local.dao.GoalWithDetails
import com.dayglass.app.data.local.entity.CalendarEventEntity
import com.dayglass.app.data.local.entity.GoalEntity
import com.dayglass.app.data.local.entity.HabitCompletionEntity
import com.dayglass.app.data.local.entity.HabitEntity
import com.dayglass.app.data.local.entity.IdeaEntity
import com.dayglass.app.data.local.entity.MilestoneEntity
import com.dayglass.app.data.local.entity.NoteEntity
import com.dayglass.app.data.local.entity.ReminderEntity
import com.dayglass.app.data.local.entity.AccountEntity
import com.dayglass.app.data.local.entity.BudgetEntity
import com.dayglass.app.data.local.entity.ExpenseEntity
import com.dayglass.app.data.local.entity.FinanceCategoryEntity
import com.dayglass.app.data.local.entity.TaskEntity
import com.dayglass.app.data.model.GoalCategory
import com.dayglass.app.data.model.GoalStatus
import com.dayglass.app.data.model.Priority
import com.dayglass.app.data.model.ReminderTargetType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class ComingUpItemType {
    TASK, EVENT, GOAL_DEADLINE, REMINDER
}

data class ComingUpItem(
    val id: Long,
    val type: ComingUpItemType,
    val title: String,
    val dateEpochDay: Long,
    val timeMinutes: Int?,
    val categoryLabel: String,
    val priority: Priority,
    val linkedGoalId: Long? = null
)

data class SearchResults(
    val goals: List<GoalEntity> = emptyList(),
    val tasks: List<TaskEntity> = emptyList(),
    val events: List<CalendarEventEntity> = emptyList(),
    val ideas: List<IdeaEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList()
) {
    val isEmpty: Boolean
        get() = goals.isEmpty() && tasks.isEmpty() && events.isEmpty() && ideas.isEmpty() && notes.isEmpty() && expenses.isEmpty()
}

class DayglassRepository(private val database: DayglassDatabase) {

    private val goalDao = database.goalDao()
    private val taskDao = database.taskDao()
    private val eventDao = database.calendarEventDao()
    private val habitDao = database.habitDao()
    private val ideaDao = database.ideaDao()
    private val noteDao = database.noteDao()
    private val reminderDao = database.reminderDao()
    private val expenseDao = database.expenseDao()

    // --- Goals & Milestones ---
    fun observeAllGoalsWithDetails(): Flow<List<GoalWithDetails>> =
        goalDao.observeAllGoalsWithDetails()

    fun observeGoalWithDetails(goalId: Long): Flow<GoalWithDetails?> =
        goalDao.observeGoalWithDetails(goalId)

    suspend fun getGoalWithDetails(goalId: Long): GoalWithDetails? =
        goalDao.getGoalWithDetails(goalId)

    suspend fun saveGoal(goal: GoalEntity): Long = goalDao.insertGoal(goal)

    suspend fun updateGoal(goal: GoalEntity) = goalDao.updateGoal(goal)

    suspend fun deleteGoal(goal: GoalEntity) {
        reminderDao.deleteReminderForTarget(ReminderTargetType.GOAL.name, goal.id)
        goalDao.deleteGoal(goal)
    }

    suspend fun setGoalStatus(goal: GoalEntity, newStatus: GoalStatus) {
        val now = System.currentTimeMillis()
        val updated = when (newStatus) {
            GoalStatus.COMPLETED -> goal.copy(
                status = newStatus.name,
                progressPercent = 100,
                completedAtMillis = goal.completedAtMillis ?: now
            )
            else -> goal.copy(
                status = newStatus.name,
                completedAtMillis = if (newStatus != GoalStatus.COMPLETED) null else goal.completedAtMillis
            )
        }
        goalDao.updateGoal(updated)
    }

    suspend fun addMilestone(goalId: Long, title: String): Long {
        val existing = goalDao.getMilestonesForGoal(goalId)
        val id = goalDao.insertMilestone(
            MilestoneEntity(
                goalId = goalId,
                title = title.trim(),
                sortOrder = existing.size
            )
        )
        recalculateGoalProgress(goalId)
        return id
    }

    suspend fun toggleMilestone(milestone: MilestoneEntity) {
        val now = System.currentTimeMillis()
        val completed = !milestone.isCompleted
        goalDao.updateMilestone(
            milestone.copy(
                isCompleted = completed,
                completedAtMillis = if (completed) now else null
            )
        )
        recalculateGoalProgress(milestone.goalId)
    }

    suspend fun deleteMilestone(milestone: MilestoneEntity) {
        goalDao.deleteMilestone(milestone)
        recalculateGoalProgress(milestone.goalId)
    }

    suspend fun recalculateGoalProgress(goalId: Long) {
        val details = goalDao.getGoalWithDetails(goalId) ?: return
        if (details.goal.isManualProgress) return

        val calculated = when {
            details.milestones.isNotEmpty() -> {
                val done = details.milestones.count { it.isCompleted }
                (done * 100) / details.milestones.size
            }
            details.tasks.isNotEmpty() -> {
                val done = details.tasks.count { it.isCompleted }
                (done * 100) / details.tasks.size
            }
            else -> details.goal.progressPercent
        }
        goalDao.updateGoal(details.goal.copy(progressPercent = calculated.coerceIn(0, 100)))
    }

    // --- Tasks ---
    fun observeTasksForDate(epochDay: Long): Flow<List<TaskEntity>> =
        taskDao.observeTasksForDate(epochDay)

    fun observeTasksInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<TaskEntity>> =
        taskDao.observeTasksInRange(startEpochDay, endEpochDay)

    fun observeAllTasks(): Flow<List<TaskEntity>> = taskDao.observeAllTasks()

    suspend fun saveTask(task: TaskEntity): Long {
        val id = taskDao.insertTask(task)
        task.goalId?.let { recalculateGoalProgress(it) }
        return id
    }

    suspend fun toggleTaskCompleted(task: TaskEntity) {
        val completed = !task.isCompleted
        val now = System.currentTimeMillis()
        taskDao.updateTask(
            task.copy(
                isCompleted = completed,
                completedAtMillis = if (completed) now else null
            )
        )
        task.goalId?.let { recalculateGoalProgress(it) }
    }

    suspend fun deleteTask(task: TaskEntity) {
        reminderDao.deleteReminderForTarget(ReminderTargetType.TASK.name, task.id)
        taskDao.deleteTask(task)
        task.goalId?.let { recalculateGoalProgress(it) }
    }

    suspend fun swapTaskOrder(first: TaskEntity, second: TaskEntity) {
        database.withTransaction {
            val firstOrder = first.sortOrder
            val secondOrder = second.sortOrder
            val normalizedFirst = if (firstOrder == secondOrder) 0 else firstOrder
            val normalizedSecond = if (firstOrder == secondOrder) 1 else secondOrder
            taskDao.updateTask(first.copy(sortOrder = normalizedSecond))
            taskDao.updateTask(second.copy(sortOrder = normalizedFirst))
        }
    }

    // --- Calendar Events ---
    fun observeEventsForDate(epochDay: Long): Flow<List<CalendarEventEntity>> =
        eventDao.observeEventsForDate(epochDay)

    fun observeEventsInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<CalendarEventEntity>> =
        eventDao.observeEventsInRange(startEpochDay, endEpochDay)

    suspend fun saveEvent(event: CalendarEventEntity): Long = eventDao.insertEvent(event)

    suspend fun deleteEvent(event: CalendarEventEntity) {
        reminderDao.deleteReminderForTarget(ReminderTargetType.EVENT.name, event.id)
        eventDao.deleteEvent(event)
    }

    // --- Coming Up (strictly non-overdue) ---
    fun observeComingUpItems(
        todayEpochDay: Long,
        currentTimeMinutes: Int,
        currentMillis: Long
    ): Flow<List<ComingUpItem>> {
        return combine(
            taskDao.observeUpcomingIncompleteTasks(todayEpochDay),
            eventDao.observeUpcomingEvents(todayEpochDay),
            goalDao.observeUpcomingGoalDeadlines(todayEpochDay),
            reminderDao.observeUpcomingReminders(currentMillis)
        ) { tasks, events, goals, reminders ->
            val items = mutableListOf<ComingUpItem>()
            val includedTaskIds = mutableSetOf<Long>()
            val includedEventIds = mutableSetOf<Long>()
            val includedGoalIds = mutableSetOf<Long>()

            tasks.forEach { task ->
                val isOverdueToday = task.scheduledDateEpochDay == todayEpochDay &&
                    task.scheduledTimeMinutes != null &&
                    task.scheduledTimeMinutes < currentTimeMinutes
                if (!isOverdueToday) {
                    includedTaskIds += task.id
                    items += ComingUpItem(
                        id = task.id,
                        type = ComingUpItemType.TASK,
                        title = task.title,
                        dateEpochDay = task.scheduledDateEpochDay,
                        timeMinutes = task.scheduledTimeMinutes,
                        categoryLabel = "Task",
                        priority = runCatching { Priority.valueOf(task.priority) }.getOrDefault(Priority.MEDIUM),
                        linkedGoalId = task.goalId
                    )
                }
            }

            events.forEach { event ->
                val isPastToday = event.dateEpochDay == todayEpochDay &&
                    event.startTimeMinutes != null &&
                    event.startTimeMinutes < currentTimeMinutes
                if (!isPastToday) {
                    includedEventIds += event.id
                    val cat = runCatching { GoalCategory.valueOf(event.category).displayName }
                        .getOrDefault("Event")
                    items += ComingUpItem(
                        id = event.id,
                        type = ComingUpItemType.EVENT,
                        title = event.title,
                        dateEpochDay = event.dateEpochDay,
                        timeMinutes = event.startTimeMinutes,
                        categoryLabel = cat,
                        priority = runCatching { Priority.valueOf(event.priority) }.getOrDefault(Priority.MEDIUM),
                        linkedGoalId = event.goalId
                    )
                }
            }

            goals.forEach { goal ->
                val targetDay = goal.targetDateEpochDay ?: return@forEach
                includedGoalIds += goal.id
                val cat = runCatching { GoalCategory.valueOf(goal.category).displayName }
                    .getOrDefault("Goal")
                items += ComingUpItem(
                    id = goal.id,
                    type = ComingUpItemType.GOAL_DEADLINE,
                    title = "${goal.title} (Deadline)",
                    dateEpochDay = targetDay,
                    timeMinutes = null,
                    categoryLabel = cat,
                    priority = runCatching { Priority.valueOf(goal.priority) }.getOrDefault(Priority.MEDIUM),
                    linkedGoalId = goal.id
                )
            }

            reminders.forEach { reminder ->
                val isDuplicateLinkedReminder =
                    (reminder.targetType == ReminderTargetType.TASK.name && reminder.targetId in includedTaskIds) ||
                    (reminder.targetType == ReminderTargetType.EVENT.name && reminder.targetId in includedEventIds) ||
                    (reminder.targetType == ReminderTargetType.GOAL.name && reminder.targetId in includedGoalIds)
                if (isDuplicateLinkedReminder) return@forEach

                val zoned = Instant.ofEpochMilli(reminder.triggerAtMillis)
                    .atZone(ZoneId.systemDefault())
                val day = zoned.toLocalDate().toEpochDay()
                val mins = zoned.hour * 60 + zoned.minute
                items += ComingUpItem(
                    id = reminder.id,
                    type = ComingUpItemType.REMINDER,
                    title = reminder.title,
                    dateEpochDay = day,
                    timeMinutes = mins,
                    categoryLabel = "Reminder",
                    priority = Priority.MEDIUM,
                    linkedGoalId = if (reminder.targetType == ReminderTargetType.GOAL.name) reminder.targetId else null
                )
            }

            items.sortedWith(
                compareBy<ComingUpItem> { it.dateEpochDay }
                    .thenBy { it.timeMinutes == null }
                    .thenBy { it.timeMinutes ?: Int.MAX_VALUE }
            )
        }
    }

    // --- Habits ---
    fun observeActiveHabits(): Flow<List<HabitEntity>> = habitDao.observeActiveHabits()

    fun observeCompletionsInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<HabitCompletionEntity>> =
        habitDao.observeCompletionsInRange(startEpochDay, endEpochDay)

    fun observeAllCompletions(): Flow<List<HabitCompletionEntity>> = habitDao.observeAllCompletions()

    suspend fun saveHabit(habit: HabitEntity): Long = habitDao.insertHabit(habit)

    suspend fun deleteHabit(habit: HabitEntity) {
        reminderDao.deleteReminderForTarget(ReminderTargetType.HABIT.name, habit.id)
        habitDao.deleteHabit(habit)
    }

    suspend fun toggleHabitCompletion(habitId: Long, epochDay: Long) {
        val existing = habitDao.getCompletion(habitId, epochDay)
        if (existing != null) {
            habitDao.deleteCompletion(habitId, epochDay)
        } else {
            habitDao.insertCompletion(
                HabitCompletionEntity(
                    habitId = habitId,
                    dateEpochDay = epochDay,
                    completedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun calculateCurrentStreak(completedDays: Set<Long>, todayEpochDay: Long): Int {
        if (completedDays.isEmpty()) return 0
        var cursor = if (todayEpochDay in completedDays) {
            todayEpochDay
        } else if ((todayEpochDay - 1) in completedDays) {
            todayEpochDay - 1
        } else {
            return 0
        }
        var streak = 0
        while (cursor in completedDays) {
            streak++
            cursor--
        }
        return streak
    }

    fun calculateBestStreak(completedDays: Set<Long>): Int {
        if (completedDays.isEmpty()) return 0
        val sorted = completedDays.sorted()
        var best = 1
        var current = 1
        for (i in 1 until sorted.size) {
            if (sorted[i] == sorted[i - 1] + 1) {
                current++
                if (current > best) best = current
            } else {
                current = 1
            }
        }
        return best
    }

    // --- Ideas & Notes ---
    fun observeAllIdeas(): Flow<List<IdeaEntity>> = ideaDao.observeAllIdeas()

    suspend fun saveIdea(idea: IdeaEntity): Long = ideaDao.insertIdea(idea)

    suspend fun toggleIdeaFavorite(idea: IdeaEntity) {
        ideaDao.updateIdea(
            idea.copy(
                isFavorite = !idea.isFavorite,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteIdea(idea: IdeaEntity) = ideaDao.deleteIdea(idea)

    suspend fun convertIdeaToTask(idea: IdeaEntity, scheduledDate: LocalDate = LocalDate.now()): Long {
        return taskDao.insertTask(
            TaskEntity(
                title = idea.title,
                description = idea.description,
                scheduledDateEpochDay = scheduledDate.toEpochDay(),
                goalId = idea.goalId,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun convertIdeaToGoal(idea: IdeaEntity): Long {
        return goalDao.insertGoal(
            GoalEntity(
                title = idea.title,
                description = idea.description,
                category = GoalCategory.PERSONAL.name,
                status = GoalStatus.ACTIVE.name,
                startDateEpochDay = LocalDate.now().toEpochDay(),
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    fun observeAllNotes(): Flow<List<NoteEntity>> = noteDao.observeAllNotes()

    suspend fun saveNote(note: NoteEntity): Long = noteDao.insertNote(note)

    suspend fun deleteNote(note: NoteEntity) = noteDao.deleteNote(note)

    // --- Reminders ---
    fun observeAllReminders(): Flow<List<ReminderEntity>> = reminderDao.observeAllReminders()

    suspend fun getAllEnabledReminders(): List<ReminderEntity> = reminderDao.getAllEnabledReminders()

    suspend fun getReminderForTarget(type: ReminderTargetType, targetId: Long): ReminderEntity? =
        reminderDao.getReminderForTarget(type.name, targetId)

    suspend fun saveReminder(reminder: ReminderEntity): Long {
        // Ensure one reminder per target
        reminderDao.deleteReminderForTarget(reminder.targetType, reminder.targetId)
        return reminderDao.insertReminder(reminder)
    }

    suspend fun deleteReminderForTarget(type: ReminderTargetType, targetId: Long) {
        reminderDao.deleteReminderForTarget(type.name, targetId)
    }

    // --- Expenses ---
    fun observeAllExpenses(): Flow<List<ExpenseEntity>> = expenseDao.observeAllExpenses()

    fun observeExpensesInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<ExpenseEntity>> =
        expenseDao.observeExpensesInRange(startEpochDay, endEpochDay)

    suspend fun getAllExpenses(): List<ExpenseEntity> = expenseDao.getAllExpenses()

    suspend fun saveExpense(expense: ExpenseEntity): Long = expenseDao.insertExpense(expense)

    suspend fun deleteExpense(expense: ExpenseEntity) = expenseDao.deleteExpense(expense)

    suspend fun importExpenses(expenses: List<ExpenseEntity>, replaceExisting: Boolean) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            if (replaceExisting) {
                expenseDao.deleteAllExpenses()
            expenseDao.deleteAllBudgets()
            expenseDao.deleteAllAccounts()
            expenseDao.deleteAllCategories()
            }
            expenseDao.insertExpenses(expenses)

            // Auto-create any accounts & categories referenced in the imported CSV
            val accountNames = expenses.flatMap { listOf(it.accountName, it.toAccountName) }
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
            accountNames.forEach { name ->
                val type = if (name.equals("Cash", ignoreCase = true)) "CASH" else "BANK"
                expenseDao.insertAccountIgnore(
                    AccountEntity(name = name, accountType = type, initialBalance = 0.0, createdAtMillis = now)
                )
            }

            expenses.filter { it.transactionType != "TRANSFER" && it.category.isNotBlank() }
                .distinctBy { it.category to it.transactionType }
                .forEachIndexed { idx, ex ->
                    val colors = listOf(0xFF8B7CFFL, 0xFF5CA9FFL, 0xFF4FD1C5L, 0xFFFBBF24L, 0xFFF87171L, 0xFF34D399L)
                    expenseDao.insertCategoryIgnore(
                        FinanceCategoryEntity(
                            name = ex.category,
                            transactionType = ex.transactionType,
                            colorHex = colors[idx % colors.size],
                            createdAtMillis = now
                        )
                    )
                }
        }
    }

    // --- Accounts ---
    fun observeAllAccounts(): Flow<List<AccountEntity>> = expenseDao.observeAllAccounts()

    suspend fun saveAccount(account: AccountEntity): Long = expenseDao.insertAccount(account)

    suspend fun deleteAccount(account: AccountEntity) = expenseDao.deleteAccount(account)

    // --- Budgets ---
    fun observeBudgetsForMonth(yearMonth: String): Flow<List<BudgetEntity>> =
        expenseDao.observeBudgetsForMonth(yearMonth)

    suspend fun saveBudget(budget: BudgetEntity): Long = expenseDao.insertBudget(budget)

    suspend fun deleteBudget(budget: BudgetEntity) = expenseDao.deleteBudget(budget)

    // --- Finance Categories ---
    fun observeAllFinanceCategories(): Flow<List<FinanceCategoryEntity>> =
        expenseDao.observeAllCategories()

    suspend fun saveFinanceCategory(category: FinanceCategoryEntity): Long =
        expenseDao.insertCategory(category)

    suspend fun deleteFinanceCategory(category: FinanceCategoryEntity) =
        expenseDao.deleteCategory(category)

    suspend fun ensureDefaultFinanceSetup() {
        val now = System.currentTimeMillis()
        if (expenseDao.getAccountCount() == 0) {
            expenseDao.insertAccountIgnore(AccountEntity(name = "Cash", accountType = "CASH", createdAtMillis = now))
            expenseDao.insertAccountIgnore(AccountEntity(name = "Bank", accountType = "BANK", createdAtMillis = now))
            expenseDao.insertAccountIgnore(AccountEntity(name = "Card", accountType = "CARD", createdAtMillis = now))
        }
        if (expenseDao.getCategoryCount() == 0) {
            val defaults = listOf(
                FinanceCategoryEntity(name = "Food", transactionType = "EXPENSE", colorHex = 0xFF8B7CFF, createdAtMillis = now),
                FinanceCategoryEntity(name = "Transportation", transactionType = "EXPENSE", colorHex = 0xFF5CA9FF, createdAtMillis = now),
                FinanceCategoryEntity(name = "Bills", transactionType = "EXPENSE", colorHex = 0xFFF87171, createdAtMillis = now),
                FinanceCategoryEntity(name = "Shopping", transactionType = "EXPENSE", colorHex = 0xFFFBBF24, createdAtMillis = now),
                FinanceCategoryEntity(name = "Health", transactionType = "EXPENSE", colorHex = 0xFF4FD1C5, createdAtMillis = now),
                FinanceCategoryEntity(name = "Entertainment", transactionType = "EXPENSE", colorHex = 0xFFA78BFA, createdAtMillis = now),
                FinanceCategoryEntity(name = "Education", transactionType = "EXPENSE", colorHex = 0xFF38BDF8, createdAtMillis = now),
                FinanceCategoryEntity(name = "Other", transactionType = "EXPENSE", colorHex = 0xFF9CA3B8, createdAtMillis = now),
                FinanceCategoryEntity(name = "Salary", transactionType = "INCOME", colorHex = 0xFF34D399, createdAtMillis = now),
                FinanceCategoryEntity(name = "Grants", transactionType = "INCOME", colorHex = 0xFF4FD1C5, createdAtMillis = now),
                FinanceCategoryEntity(name = "Other Income", transactionType = "INCOME", colorHex = 0xFF60A5FA, createdAtMillis = now)
            )
            defaults.forEach { expenseDao.insertCategoryIgnore(it) }
        }
    }

    // --- Search ---
    suspend fun searchAll(query: String): SearchResults {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return SearchResults()
        return SearchResults(
            goals = goalDao.searchGoals(trimmed),
            tasks = taskDao.searchTasks(trimmed),
            events = eventDao.searchEvents(trimmed),
            ideas = ideaDao.searchIdeas(trimmed),
            notes = noteDao.searchNotes(trimmed),
            expenses = expenseDao.searchExpenses(trimmed)
        )
    }

    // --- Data Management ---
    suspend fun deleteAllData() {
        database.withTransaction {
            reminderDao.deleteAllReminders()
            habitDao.deleteAllCompletions()
            habitDao.deleteAllHabits()
            goalDao.deleteAllMilestones()
            taskDao.deleteAllTasks()
            eventDao.deleteAllEvents()
            ideaDao.deleteAllIdeas()
            noteDao.deleteAllNotes()
            expenseDao.deleteAllExpenses()
            expenseDao.deleteAllBudgets()
            expenseDao.deleteAllAccounts()
            expenseDao.deleteAllCategories()
            goalDao.deleteAllGoals()
        }
    }
}
