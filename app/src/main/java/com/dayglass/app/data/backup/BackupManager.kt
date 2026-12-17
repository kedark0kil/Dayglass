package com.dayglass.app.data.backup

import androidx.room.withTransaction
import com.dayglass.app.data.local.DayglassDatabase
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class BackupManager(private val database: DayglassDatabase) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun exportToJson(appVersion: String = "1.0.0"): String {
        val goals = database.goalDao().getAllGoals().map {
            BackupGoal(
                id = it.id, title = it.title, description = it.description,
                category = it.category, status = it.status, priority = it.priority,
                startDateEpochDay = it.startDateEpochDay, targetDateEpochDay = it.targetDateEpochDay,
                progressPercent = it.progressPercent, isManualProgress = it.isManualProgress,
                notes = it.notes, createdAtMillis = it.createdAtMillis, completedAtMillis = it.completedAtMillis
            )
        }
        val milestones = database.goalDao().getAllMilestones().map {
            BackupMilestone(
                id = it.id, goalId = it.goalId, title = it.title,
                isCompleted = it.isCompleted, sortOrder = it.sortOrder,
                completedAtMillis = it.completedAtMillis
            )
        }
        val tasks = database.taskDao().getAllTasks().map {
            BackupTask(
                id = it.id, title = it.title, description = it.description,
                scheduledDateEpochDay = it.scheduledDateEpochDay,
                scheduledTimeMinutes = it.scheduledTimeMinutes, priority = it.priority,
                goalId = it.goalId, isCompleted = it.isCompleted, sortOrder = it.sortOrder,
                createdAtMillis = it.createdAtMillis, completedAtMillis = it.completedAtMillis
            )
        }
        val events = database.calendarEventDao().getAllEvents().map {
            BackupCalendarEvent(
                id = it.id, title = it.title, description = it.description,
                dateEpochDay = it.dateEpochDay, startTimeMinutes = it.startTimeMinutes,
                endTimeMinutes = it.endTimeMinutes, category = it.category,
                priority = it.priority, location = it.location, goalId = it.goalId,
                createdAtMillis = it.createdAtMillis
            )
        }
        val habits = database.habitDao().getAllHabits().map {
            BackupHabit(
                id = it.id, title = it.title, description = it.description,
                category = it.category, targetDaysPerWeek = it.targetDaysPerWeek,
                reminderTimeMinutes = it.reminderTimeMinutes, isArchived = it.isArchived,
                createdAtMillis = it.createdAtMillis
            )
        }
        val habitCompletions = database.habitDao().getAllCompletions().map {
            BackupHabitCompletion(
                id = it.id, habitId = it.habitId, dateEpochDay = it.dateEpochDay,
                completedAtMillis = it.completedAtMillis
            )
        }
        val ideas = database.ideaDao().getAllIdeas().map {
            BackupIdea(
                id = it.id, title = it.title, description = it.description,
                category = it.category, tags = it.tags, goalId = it.goalId,
                isFavorite = it.isFavorite, createdAtMillis = it.createdAtMillis,
                updatedAtMillis = it.updatedAtMillis
            )
        }
        val notes = database.noteDao().getAllNotes().map {
            BackupNote(
                id = it.id, title = it.title, content = it.content,
                goalId = it.goalId, isPinned = it.isPinned,
                createdAtMillis = it.createdAtMillis, updatedAtMillis = it.updatedAtMillis
            )
        }
        val expenses = database.expenseDao().getAllExpenses().map {
            BackupExpense(
                id = it.id, title = it.title, amount = it.amount,
                transactionType = it.transactionType, category = it.category, dateEpochDay = it.dateEpochDay, timeMinutes = it.timeMinutes,
                paymentMethod = it.paymentMethod, accountName = it.accountName, toAccountName = it.toAccountName, notes = it.notes,
                goalId = it.goalId, createdAtMillis = it.createdAtMillis
            )
        }
        val accounts = database.expenseDao().getAllAccounts().map {
            BackupAccount(
                id = it.id, name = it.name, accountType = it.accountType,
                initialBalance = it.initialBalance, createdAtMillis = it.createdAtMillis
            )
        }
        val budgets = database.expenseDao().getAllBudgets().map {
            BackupBudget(
                id = it.id, categoryName = it.categoryName, monthlyLimit = it.monthlyLimit,
                yearMonth = it.yearMonth, createdAtMillis = it.createdAtMillis
            )
        }
        val financeCategories = database.expenseDao().getAllCategories().map {
            BackupFinanceCategory(
                id = it.id, name = it.name, transactionType = it.transactionType,
                colorHex = it.colorHex, createdAtMillis = it.createdAtMillis
            )
        }
        val reminders = database.reminderDao().getAllReminders().map {
            BackupReminder(
                id = it.id, targetType = it.targetType, targetId = it.targetId,
                title = it.title, message = it.message, triggerAtMillis = it.triggerAtMillis,
                isDailyRecurring = it.isDailyRecurring, isEnabled = it.isEnabled
            )
        }

        val backup = DayglassBackup(
            schemaVersion = DayglassBackup.CURRENT_SCHEMA_VERSION,
            appVersion = appVersion,
            exportedAtMillis = System.currentTimeMillis(),
            goals = goals,
            milestones = milestones,
            tasks = tasks,
            calendarEvents = events,
            habits = habits,
            habitCompletions = habitCompletions,
            ideas = ideas,
            notes = notes,
            reminders = reminders,
            expenses = expenses,
            accounts = accounts,
            budgets = budgets,
            financeCategories = financeCategories
        )
        return json.encodeToString(backup)
    }

    fun validateBackup(rawJson: String): Result<DayglassBackup> {
        if (rawJson.isBlank()) {
            return Result.failure(IllegalArgumentException("Backup file is empty."))
        }
        val parsed = try {
            json.decodeFromString<DayglassBackup>(rawJson)
        } catch (e: Exception) {
            return Result.failure(IllegalArgumentException("Invalid Dayglass backup format: ${e.message}"))
        }

        if (parsed.schemaVersion != DayglassBackup.CURRENT_SCHEMA_VERSION) {
            return Result.failure(
                IllegalArgumentException("Unsupported backup schema version: ${parsed.schemaVersion}")
            )
        }
        if (parsed.goals.any { it.title.isBlank() } ||
            parsed.tasks.any { it.title.isBlank() } ||
            parsed.calendarEvents.any { it.title.isBlank() } ||
            parsed.habits.any { it.title.isBlank() } ||
            parsed.ideas.any { it.title.isBlank() } ||
            parsed.notes.any { it.title.isBlank() } ||
            parsed.expenses.any { it.title.isBlank() }
        ) {
            return Result.failure(IllegalArgumentException("Backup contains items with blank titles."))
        }
        if (parsed.expenses.any { !it.amount.isFinite() || it.amount <= 0.0 }) {
            return Result.failure(IllegalArgumentException("Backup contains expenses with invalid amounts."))
        }
        if (parsed.expenses.any { it.timeMinutes != null && it.timeMinutes !in 0..1439 }) {
            return Result.failure(IllegalArgumentException("Backup contains expenses with invalid time values."))
        }
        if (parsed.budgets.any { !it.monthlyLimit.isFinite() || it.monthlyLimit <= 0.0 }) {
            return Result.failure(IllegalArgumentException("Backup contains budgets with invalid monthly limits."))
        }
        if (parsed.accounts.any { !it.initialBalance.isFinite() }) {
            return Result.failure(IllegalArgumentException("Backup contains accounts with invalid balances."))
        }

        val goalIds = parsed.goals.map { it.id }.toSet()
        if (goalIds.size != parsed.goals.size) {
            return Result.failure(IllegalArgumentException("Backup contains duplicate goal IDs."))
        }
        if (parsed.milestones.any { it.goalId !in goalIds }) {
            return Result.failure(IllegalArgumentException("Backup contains milestones referencing missing goals."))
        }

        val habitIds = parsed.habits.map { it.id }.toSet()
        if (habitIds.size != parsed.habits.size) {
            return Result.failure(IllegalArgumentException("Backup contains duplicate habit IDs."))
        }
        if (parsed.habitCompletions.any { it.habitId !in habitIds }) {
            return Result.failure(IllegalArgumentException("Backup contains habit check-ins referencing missing habits."))
        }

        if (parsed.tasks.map { it.id }.toSet().size != parsed.tasks.size ||
            parsed.calendarEvents.map { it.id }.toSet().size != parsed.calendarEvents.size ||
            parsed.ideas.map { it.id }.toSet().size != parsed.ideas.size ||
            parsed.notes.map { it.id }.toSet().size != parsed.notes.size ||
            parsed.expenses.map { it.id }.toSet().size != parsed.expenses.size ||
            parsed.accounts.map { it.id }.toSet().size != parsed.accounts.size ||
            parsed.budgets.map { it.id }.toSet().size != parsed.budgets.size ||
            parsed.financeCategories.map { it.id }.toSet().size != parsed.financeCategories.size ||
            parsed.reminders.map { it.id }.toSet().size != parsed.reminders.size
        ) {
            return Result.failure(IllegalArgumentException("Backup contains duplicate record IDs."))
        }

        return Result.success(parsed)
    }

    suspend fun restoreFromBackup(backup: DayglassBackup) {
        val goalIds = backup.goals.map { it.id }.toSet()
        database.withTransaction {
            // Clear all tables in child-first order
            database.reminderDao().deleteAllReminders()
            database.expenseDao().deleteAllExpenses()
            database.expenseDao().deleteAllBudgets()
            database.expenseDao().deleteAllAccounts()
            database.expenseDao().deleteAllCategories()
            database.habitDao().deleteAllCompletions()
            database.habitDao().deleteAllHabits()
            database.goalDao().deleteAllMilestones()
            database.taskDao().deleteAllTasks()
            database.calendarEventDao().deleteAllEvents()
            database.ideaDao().deleteAllIdeas()
            database.noteDao().deleteAllNotes()
            database.goalDao().deleteAllGoals()

            // Insert in parent-first order
            database.goalDao().insertGoals(backup.goals.map { it.toEntity() })
            database.goalDao().insertMilestones(backup.milestones.map { it.toEntity() })
            database.taskDao().insertTasks(backup.tasks.map {
                val entity = it.toEntity()
                if (entity.goalId != null && entity.goalId !in goalIds) entity.copy(goalId = null) else entity
            })
            database.calendarEventDao().insertEvents(backup.calendarEvents.map {
                val entity = it.toEntity()
                if (entity.goalId != null && entity.goalId !in goalIds) entity.copy(goalId = null) else entity
            })
            database.habitDao().insertHabits(backup.habits.map { it.toEntity() })
            database.habitDao().insertCompletions(backup.habitCompletions.map { it.toEntity() })
            database.ideaDao().insertIdeas(backup.ideas.map {
                val entity = it.toEntity()
                if (entity.goalId != null && entity.goalId !in goalIds) entity.copy(goalId = null) else entity
            })
            database.noteDao().insertNotes(backup.notes.map {
                val entity = it.toEntity()
                if (entity.goalId != null && entity.goalId !in goalIds) entity.copy(goalId = null) else entity
            })
            database.reminderDao().insertReminders(backup.reminders.map { it.toEntity() })
            database.expenseDao().insertAccounts(backup.accounts.map { it.toEntity() })
            database.expenseDao().insertBudgets(backup.budgets.map { it.toEntity() })
            database.expenseDao().insertCategories(backup.financeCategories.map { it.toEntity() })
            database.expenseDao().insertExpenses(backup.expenses.map {
                val entity = it.toEntity()
                if (entity.goalId != null && entity.goalId !in goalIds) entity.copy(goalId = null) else entity
            })
        }
    }
}
