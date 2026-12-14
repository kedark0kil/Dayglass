package com.dayglass.app.data.backup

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
import kotlinx.serialization.Serializable

@Serializable
data class DayglassBackup(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val appVersion: String = "1.0.0",
    val exportedAtMillis: Long,
    val goals: List<BackupGoal> = emptyList(),
    val milestones: List<BackupMilestone> = emptyList(),
    val tasks: List<BackupTask> = emptyList(),
    val calendarEvents: List<BackupCalendarEvent> = emptyList(),
    val habits: List<BackupHabit> = emptyList(),
    val habitCompletions: List<BackupHabitCompletion> = emptyList(),
    val ideas: List<BackupIdea> = emptyList(),
    val notes: List<BackupNote> = emptyList(),
    val reminders: List<BackupReminder> = emptyList(),
    val expenses: List<BackupExpense> = emptyList(),
    val accounts: List<BackupAccount> = emptyList(),
    val budgets: List<BackupBudget> = emptyList(),
    val financeCategories: List<BackupFinanceCategory> = emptyList()
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }

    fun summaryText(): String = buildString {
        appendLine("Goals: ${goals.size}")
        appendLine("Milestones: ${milestones.size}")
        appendLine("Tasks: ${tasks.size}")
        appendLine("Calendar Events: ${calendarEvents.size}")
        appendLine("Habits: ${habits.size}")
        appendLine("Habit Check-ins: ${habitCompletions.size}")
        appendLine("Ideas: ${ideas.size}")
        appendLine("Notes: ${notes.size}")
        append("Reminders: ${reminders.size}")
    }
}

@Serializable
data class BackupGoal(
    val id: Long,
    val title: String,
    val description: String = "",
    val category: String = "PERSONAL",
    val status: String = "ACTIVE",
    val priority: String = "MEDIUM",
    val startDateEpochDay: Long,
    val targetDateEpochDay: Long? = null,
    val progressPercent: Int = 0,
    val isManualProgress: Boolean = false,
    val notes: String = "",
    val createdAtMillis: Long,
    val completedAtMillis: Long? = null
) {
    fun toEntity() = GoalEntity(
        id = id, title = title, description = description, category = category,
        status = status, priority = priority, startDateEpochDay = startDateEpochDay,
        targetDateEpochDay = targetDateEpochDay, progressPercent = progressPercent,
        isManualProgress = isManualProgress, notes = notes,
        createdAtMillis = createdAtMillis, completedAtMillis = completedAtMillis
    )
}

@Serializable
data class BackupMilestone(
    val id: Long,
    val goalId: Long,
    val title: String,
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0,
    val completedAtMillis: Long? = null
) {
    fun toEntity() = MilestoneEntity(
        id = id, goalId = goalId, title = title, isCompleted = isCompleted,
        sortOrder = sortOrder, completedAtMillis = completedAtMillis
    )
}

@Serializable
data class BackupTask(
    val id: Long,
    val title: String,
    val description: String = "",
    val scheduledDateEpochDay: Long,
    val scheduledTimeMinutes: Int? = null,
    val priority: String = "MEDIUM",
    val goalId: Long? = null,
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0,
    val createdAtMillis: Long,
    val completedAtMillis: Long? = null
) {
    fun toEntity() = TaskEntity(
        id = id, title = title, description = description,
        scheduledDateEpochDay = scheduledDateEpochDay,
        scheduledTimeMinutes = scheduledTimeMinutes, priority = priority,
        goalId = goalId, isCompleted = isCompleted, sortOrder = sortOrder,
        createdAtMillis = createdAtMillis, completedAtMillis = completedAtMillis
    )
}

@Serializable
data class BackupCalendarEvent(
    val id: Long,
    val title: String,
    val description: String = "",
    val dateEpochDay: Long,
    val startTimeMinutes: Int? = null,
    val endTimeMinutes: Int? = null,
    val category: String = "PERSONAL",
    val priority: String = "MEDIUM",
    val location: String = "",
    val goalId: Long? = null,
    val createdAtMillis: Long
) {
    fun toEntity() = CalendarEventEntity(
        id = id, title = title, description = description, dateEpochDay = dateEpochDay,
        startTimeMinutes = startTimeMinutes, endTimeMinutes = endTimeMinutes,
        category = category, priority = priority, location = location,
        goalId = goalId, createdAtMillis = createdAtMillis
    )
}

@Serializable
data class BackupHabit(
    val id: Long,
    val title: String,
    val description: String = "",
    val category: String = "PERSONAL",
    val targetDaysPerWeek: Int = 7,
    val reminderTimeMinutes: Int? = null,
    val isArchived: Boolean = false,
    val createdAtMillis: Long
) {
    fun toEntity() = HabitEntity(
        id = id, title = title, description = description, category = category,
        targetDaysPerWeek = targetDaysPerWeek, reminderTimeMinutes = reminderTimeMinutes,
        isArchived = isArchived, createdAtMillis = createdAtMillis
    )
}

@Serializable
data class BackupHabitCompletion(
    val id: Long,
    val habitId: Long,
    val dateEpochDay: Long,
    val completedAtMillis: Long
) {
    fun toEntity() = HabitCompletionEntity(
        id = id, habitId = habitId, dateEpochDay = dateEpochDay,
        completedAtMillis = completedAtMillis
    )
}

@Serializable
data class BackupIdea(
    val id: Long,
    val title: String,
    val description: String = "",
    val category: String = "MISCELLANEOUS",
    val tags: String = "",
    val goalId: Long? = null,
    val isFavorite: Boolean = false,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toEntity() = IdeaEntity(
        id = id, title = title, description = description, category = category,
        tags = tags, goalId = goalId, isFavorite = isFavorite,
        createdAtMillis = createdAtMillis, updatedAtMillis = updatedAtMillis
    )
}

@Serializable
data class BackupNote(
    val id: Long,
    val title: String,
    val content: String = "",
    val goalId: Long? = null,
    val isPinned: Boolean = false,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toEntity() = NoteEntity(
        id = id, title = title, content = content, goalId = goalId,
        isPinned = isPinned, createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}

@Serializable
data class BackupReminder(
    val id: Long,
    val targetType: String,
    val targetId: Long,
    val title: String,
    val message: String = "",
    val triggerAtMillis: Long,
    val isDailyRecurring: Boolean = false,
    val isEnabled: Boolean = true
) {
    fun toEntity() = ReminderEntity(
        id = id, targetType = targetType, targetId = targetId, title = title,
        message = message, triggerAtMillis = triggerAtMillis,
        isDailyRecurring = isDailyRecurring, isEnabled = isEnabled
    )
}


@Serializable
data class BackupExpense(
    val id: Long,
    val title: String,
    val amount: Double,
    val transactionType: String = "EXPENSE",
    val category: String = "OTHER",
    val dateEpochDay: Long,
    val timeMinutes: Int? = null,
    val paymentMethod: String = "CARD",
    val accountName: String = "Cash",
    val toAccountName: String = "",
    val notes: String = "",
    val goalId: Long? = null,
    val createdAtMillis: Long
) {
    fun toEntity() = ExpenseEntity(
        id = id, title = title, amount = amount, transactionType = transactionType, category = category,
        dateEpochDay = dateEpochDay, timeMinutes = timeMinutes, paymentMethod = paymentMethod, accountName = accountName, toAccountName = toAccountName,
        notes = notes, goalId = goalId, createdAtMillis = createdAtMillis
    )
}


@Serializable
data class BackupAccount(
    val id: Long,
    val name: String,
    val accountType: String = "BANK",
    val initialBalance: Double = 0.0,
    val createdAtMillis: Long
) {
    fun toEntity() = AccountEntity(
        id = id, name = name, accountType = accountType,
        initialBalance = initialBalance, createdAtMillis = createdAtMillis
    )
}

@Serializable
data class BackupBudget(
    val id: Long,
    val categoryName: String,
    val monthlyLimit: Double,
    val yearMonth: String,
    val createdAtMillis: Long
) {
    fun toEntity() = BudgetEntity(
        id = id, categoryName = categoryName, monthlyLimit = monthlyLimit,
        yearMonth = yearMonth, createdAtMillis = createdAtMillis
    )
}

@Serializable
data class BackupFinanceCategory(
    val id: Long,
    val name: String,
    val transactionType: String = "EXPENSE",
    val colorHex: Long = 0xFF8B7CFF,
    val createdAtMillis: Long
) {
    fun toEntity() = FinanceCategoryEntity(
        id = id, name = name, transactionType = transactionType,
        colorHex = colorHex, createdAtMillis = createdAtMillis
    )
}
