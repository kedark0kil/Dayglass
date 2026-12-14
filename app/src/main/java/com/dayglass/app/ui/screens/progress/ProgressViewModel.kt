package com.dayglass.app.ui.screens.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dayglass.app.data.local.entity.HabitEntity
import com.dayglass.app.data.model.GoalCategory
import com.dayglass.app.data.model.GoalStatus
import com.dayglass.app.data.preferences.UserPreferencesRepository
import com.dayglass.app.data.repository.DayglassRepository
import com.dayglass.app.ui.util.DateTimeUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

enum class ProgressPeriod(val displayName: String) {
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

data class ChartBarPoint(
    val label: String,
    val completed: Int,
    val total: Int
) {
    val ratio: Float get() = if (total > 0) completed.toFloat() / total.toFloat() else 0f
}

data class HabitInsight(
    val habit: HabitEntity,
    val currentStreak: Int,
    val bestStreak: Int,
    val consistencyPercent: Int
)

data class CategoryBreakdown(
    val category: GoalCategory,
    val activeCount: Int,
    val completedCount: Int,
    val averageProgress: Int
)

data class ProgressUiState(
    val period: ProgressPeriod = ProgressPeriod.WEEKLY,
    val dailyCompletionRate: Int = 0,
    val weeklyCompletionRate: Int = 0,
    val monthlyCompletionRate: Int = 0,
    val goalsCompleted: Int = 0,
    val goalsActive: Int = 0,
    val tasksCompletedTotal: Int = 0,
    val tasksTotal: Int = 0,
    val habitConsistencyPercent: Int = 0,
    val chartPoints: List<ChartBarPoint> = emptyList(),
    val habitInsights: List<HabitInsight> = emptyList(),
    val categoryBreakdowns: List<CategoryBreakdown> = emptyList()
)

class ProgressViewModel(
    private val repository: DayglassRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val period = MutableStateFlow(ProgressPeriod.WEEKLY)

    val uiState: StateFlow<ProgressUiState> = combine(
        period,
        repository.observeAllTasks(),
        repository.observeAllGoalsWithDetails(),
        repository.observeActiveHabits(),
        repository.observeAllCompletions(),
        preferencesRepository.preferencesFlow
    ) { values ->
        val selectedPeriod = values[0] as ProgressPeriod
        @Suppress("UNCHECKED_CAST")
        val allTasks = values[1] as List<com.dayglass.app.data.local.entity.TaskEntity>
        @Suppress("UNCHECKED_CAST")
        val goalsWithDetails = values[2] as List<com.dayglass.app.data.local.dao.GoalWithDetails>
        @Suppress("UNCHECKED_CAST")
        val habits = values[3] as List<HabitEntity>
        @Suppress("UNCHECKED_CAST")
        val completions = values[4] as List<com.dayglass.app.data.local.entity.HabitCompletionEntity>
        val prefs = values[5] as com.dayglass.app.data.preferences.UserPreferences

        val today = LocalDate.now()
        val todayEpoch = today.toEpochDay()
        val weekStart = DateTimeUtils.startOfWeek(today, prefs.weekStartDay.dayOfWeek)
        val weekDays = DateTimeUtils.weekDays(weekStart)
        val weekEpochs = weekDays.map { it.toEpochDay() }.toSet()

        val ym = YearMonth.from(today)
        val monthStartEpoch = ym.atDay(1).toEpochDay()
        val monthEndEpoch = ym.atEndOfMonth().toEpochDay()

        fun completionRate(tasksSubset: List<com.dayglass.app.data.local.entity.TaskEntity>, dayCount: Int, habitDoneCount: Int): Int {
            val total = tasksSubset.size + habits.size * dayCount
            if (total == 0) return 0
            val done = tasksSubset.count { it.isCompleted } + habitDoneCount
            return ((done * 100) / total).coerceIn(0, 100)
        }

        val dailyRate = completionRate(
            allTasks.filter { it.scheduledDateEpochDay == todayEpoch },
            1,
            completions.count { it.dateEpochDay == todayEpoch }
        )

        val weeklyRate = completionRate(
            allTasks.filter { it.scheduledDateEpochDay in weekEpochs },
            7,
            completions.count { it.dateEpochDay in weekEpochs }
        )

        val monthDaysCount = ym.lengthOfMonth()
        val monthlyRate = completionRate(
            allTasks.filter { it.scheduledDateEpochDay in monthStartEpoch..monthEndEpoch },
            monthDaysCount,
            completions.count { it.dateEpochDay in monthStartEpoch..monthEndEpoch }
        )

        val goals = goalsWithDetails.map { it.goal }
        val goalsCompleted = goals.count { it.status == GoalStatus.COMPLETED.name }
        val goalsActive = goals.count { it.status == GoalStatus.ACTIVE.name }

        val periodDays = if (selectedPeriod == ProgressPeriod.WEEKLY) 7 else monthDaysCount
        val periodStart = if (selectedPeriod == ProgressPeriod.WEEKLY) weekStart.toEpochDay() else monthStartEpoch
        val periodEnd = if (selectedPeriod == ProgressPeriod.WEEKLY) weekDays.last().toEpochDay() else monthEndEpoch

        val completionsByHabit = completions.groupBy { it.habitId }
            .mapValues { (_, list) -> list.map { it.dateEpochDay }.toSet() }

        val habitInsights = habits.map { habit ->
            val days = completionsByHabit[habit.id].orEmpty()
            val doneInPeriod = days.count { it in periodStart..periodEnd }
            val consistency = if (periodDays > 0) ((doneInPeriod * 100) / periodDays).coerceIn(0, 100) else 0
            HabitInsight(
                habit = habit,
                currentStreak = repository.calculateCurrentStreak(days, todayEpoch),
                bestStreak = repository.calculateBestStreak(days),
                consistencyPercent = consistency
            )
        }

        val overallHabitConsistency = if (habitInsights.isNotEmpty()) {
            habitInsights.map { it.consistencyPercent }.average().toInt()
        } else 0

        val chartPoints = if (selectedPeriod == ProgressPeriod.WEEKLY) {
            weekDays.map { day ->
                val ep = day.toEpochDay()
                val dayTasks = allTasks.filter { it.scheduledDateEpochDay == ep }
                val dayHabitsDone = completions.count { it.dateEpochDay == ep }
                ChartBarPoint(
                    label = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3),
                    completed = dayTasks.count { it.isCompleted } + dayHabitsDone,
                    total = dayTasks.size + habits.size
                )
            }
        } else {
            // 4-5 week buckets of current month
            val buckets = (1..monthDaysCount).chunked(7)
            buckets.mapIndexed { idx, daysOfMonth ->
                val startEp = ym.atDay(daysOfMonth.first()).toEpochDay()
                val endEp = ym.atDay(daysOfMonth.last()).toEpochDay()
                val bucketTasks = allTasks.filter { it.scheduledDateEpochDay in startEp..endEp }
                val bucketHabits = completions.count { it.dateEpochDay in startEp..endEp }
                ChartBarPoint(
                    label = "W${idx + 1}",
                    completed = bucketTasks.count { it.isCompleted } + bucketHabits,
                    total = bucketTasks.size + (habits.size * daysOfMonth.size)
                )
            }
        }

        val categoryBreakdowns = GoalCategory.entries.mapNotNull { cat ->
            val catGoals = goals.filter { it.category == cat.name && it.status != GoalStatus.ARCHIVED.name }
            if (catGoals.isEmpty()) null else {
                CategoryBreakdown(
                    category = cat,
                    activeCount = catGoals.count { it.status == GoalStatus.ACTIVE.name },
                    completedCount = catGoals.count { it.status == GoalStatus.COMPLETED.name },
                    averageProgress = catGoals.map { it.progressPercent }.average().toInt()
                )
            }
        }

        ProgressUiState(
            period = selectedPeriod,
            dailyCompletionRate = dailyRate,
            weeklyCompletionRate = weeklyRate,
            monthlyCompletionRate = monthlyRate,
            goalsCompleted = goalsCompleted,
            goalsActive = goalsActive,
            tasksCompletedTotal = allTasks.count { it.isCompleted },
            tasksTotal = allTasks.size,
            habitConsistencyPercent = overallHabitConsistency,
            chartPoints = chartPoints,
            habitInsights = habitInsights,
            categoryBreakdowns = categoryBreakdowns
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ProgressUiState()
    )

    fun setPeriod(p: ProgressPeriod) {
        period.value = p
    }
}
