package com.dayglass.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dayglass.app.data.local.DayglassDatabase
import com.dayglass.app.data.local.entity.CalendarEventEntity
import com.dayglass.app.data.local.entity.GoalEntity
import com.dayglass.app.data.local.entity.HabitEntity
import com.dayglass.app.data.local.entity.IdeaEntity
import com.dayglass.app.data.local.entity.NoteEntity
import com.dayglass.app.data.local.entity.ReminderEntity
import com.dayglass.app.data.local.entity.TaskEntity
import com.dayglass.app.data.model.GoalCategory
import com.dayglass.app.data.model.GoalStatus
import com.dayglass.app.data.model.IdeaCategory
import com.dayglass.app.data.model.Priority
import com.dayglass.app.data.model.ReminderTargetType
import com.dayglass.app.data.repository.ComingUpItemType
import com.dayglass.app.data.repository.DayglassRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class DayglassDatabaseAndRepositoryTest {

    private lateinit var db: DayglassDatabase
    private lateinit var repo: DayglassRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, DayglassDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = DayglassRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun goalMilestonesCalculateProgressAutomatically() = runTest {
        val today = LocalDate.now()
        val goalId = repo.saveGoal(
            GoalEntity(
                title = "Become a DevOps Lead",
                category = GoalCategory.CAREER.name,
                status = GoalStatus.ACTIVE.name,
                priority = Priority.HIGH.name,
                startDateEpochDay = today.toEpochDay(),
                targetDateEpochDay = today.plusDays(90).toEpochDay(),
                createdAtMillis = System.currentTimeMillis()
            )
        )

        val m1 = repo.addMilestone(goalId, "Improve Terraform skills")
        val m2 = repo.addMilestone(goalId, "Complete AWS certification")

        var details = repo.getGoalWithDetails(goalId)!!
        assertEquals(0, details.goal.progressPercent)
        assertEquals(2, details.milestones.size)

        repo.toggleMilestone(details.milestones.first { it.id == m1 })
        details = repo.getGoalWithDetails(goalId)!!
        assertEquals(50, details.goal.progressPercent)

        repo.toggleMilestone(details.milestones.first { it.id == m2 })
        details = repo.getGoalWithDetails(goalId)!!
        assertEquals(100, details.goal.progressPercent)
    }

    @Test
    fun comingUpExcludesOverdueItemsAndSortsChronologically() = runTest {
        val today = LocalDate.now()
        val todayEpoch = today.toEpochDay()
        val nowMins = 12 * 60 // 12:00 PM

        // Overdue yesterday task (must NOT appear)
        repo.saveTask(
            TaskEntity(
                title = "Overdue yesterday",
                scheduledDateEpochDay = today.minusDays(1).toEpochDay(),
                scheduledTimeMinutes = 9 * 60,
                createdAtMillis = 1L
            )
        )
        // Earlier today task (must NOT appear)
        repo.saveTask(
            TaskEntity(
                title = "Earlier today",
                scheduledDateEpochDay = todayEpoch,
                scheduledTimeMinutes = 9 * 60,
                createdAtMillis = 2L
            )
        )
        // Later today task (MUST appear)
        repo.saveTask(
            TaskEntity(
                title = "Afternoon review",
                scheduledDateEpochDay = todayEpoch,
                scheduledTimeMinutes = 15 * 60,
                createdAtMillis = 3L
            )
        )
        // Tomorrow event (MUST appear)
        repo.saveEvent(
            CalendarEventEntity(
                title = "Team Sync",
                dateEpochDay = today.plusDays(1).toEpochDay(),
                startTimeMinutes = 10 * 60,
                createdAtMillis = 4L
            )
        )
        // Completed today task (must NOT appear)
        repo.saveTask(
            TaskEntity(
                title = "Already done",
                scheduledDateEpochDay = todayEpoch,
                scheduledTimeMinutes = 16 * 60,
                isCompleted = true,
                createdAtMillis = 5L
            )
        )

        val comingUp = repo.observeComingUpItems(todayEpoch, nowMins, System.currentTimeMillis()).first()
        assertEquals(2, comingUp.size)
        assertEquals("Afternoon review", comingUp[0].title)
        assertEquals(ComingUpItemType.TASK, comingUp[0].type)
        assertEquals("Team Sync", comingUp[1].title)
        assertEquals(ComingUpItemType.EVENT, comingUp[1].type)
    }

    @Test
    fun habitCompletionsAndStreaksAreCalculatedCorrectly() = runTest {
        val today = LocalDate.now()
        val todayEpoch = today.toEpochDay()
        val habitId = repo.saveHabit(
            HabitEntity(
                title = "Reading",
                category = GoalCategory.LEARNING.name,
                createdAtMillis = System.currentTimeMillis()
            )
        )

        // 3-day streak ending today
        repo.toggleHabitCompletion(habitId, todayEpoch - 2)
        repo.toggleHabitCompletion(habitId, todayEpoch - 1)
        repo.toggleHabitCompletion(habitId, todayEpoch)

        val completions = repo.observeAllCompletions().first()
            .filter { it.habitId == habitId }
            .map { it.dateEpochDay }
            .toSet()

        assertEquals(3, repo.calculateCurrentStreak(completions, todayEpoch))
        assertEquals(3, repo.calculateBestStreak(completions))

        // Uncheck today -> streak still 2 (yesterday is intact)
        repo.toggleHabitCompletion(habitId, todayEpoch)
        val afterUncheck = repo.observeAllCompletions().first()
            .filter { it.habitId == habitId }
            .map { it.dateEpochDay }
            .toSet()
        assertEquals(2, repo.calculateCurrentStreak(afterUncheck, todayEpoch))
    }

    @Test
    fun ideasCanBeConvertedToTaskAndGoalAndSearchedOffline() = runTest {
        val now = System.currentTimeMillis()
        val ideaId = repo.saveIdea(
            IdeaEntity(
                title = "Build local-first backup",
                description = "Use JSON export via SAF",
                category = IdeaCategory.TECHNICAL_IDEAS.name,
                tags = "privacy,android",
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        repo.saveNote(
            NoteEntity(
                title = "Architecture Note",
                content = "Single module MVVM with Room",
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )

        val idea = db.ideaDao().getIdeaById(ideaId)!!
        val taskId = repo.convertIdeaToTask(idea)
        val goalId = repo.convertIdeaToGoal(idea)
        assertNotNull(db.taskDao().getTaskById(taskId))
        assertNotNull(repo.getGoalWithDetails(goalId))

        val search = repo.searchAll("backup")
        assertFalse(search.isEmpty)
        assertEquals(1, search.ideas.size)
        assertEquals(1, search.tasks.size)
        assertEquals(1, search.goals.size)

        repo.deleteAllData()
        assertTrue(repo.searchAll("backup").isEmpty)
    }

    @Test
    fun comingUpDeduplicatesLinkedRemindersForTasksAndEvents() = runTest {
        val today = LocalDate.now()
        val futureDate = today.plusDays(2)
        val taskId = repo.saveTask(
            TaskEntity(
                title = "Train to Home",
                scheduledDateEpochDay = futureDate.toEpochDay(),
                scheduledTimeMinutes = 21 * 60,
                priority = Priority.HIGH.name,
                createdAtMillis = System.currentTimeMillis()
            )
        )
        repo.saveReminder(
            ReminderEntity(
                targetType = ReminderTargetType.TASK.name,
                targetId = taskId,
                title = "Train to Home",
                message = "Task scheduled in Dayglass",
                triggerAtMillis = System.currentTimeMillis() + 86_400_000L,
                isDailyRecurring = false,
                isEnabled = true
            )
        )

        val comingUp = repo.observeComingUpItems(
            todayEpochDay = today.toEpochDay(),
            currentTimeMinutes = 12 * 60,
            currentMillis = System.currentTimeMillis()
        ).first()

        assertEquals(1, comingUp.size)
        assertEquals("Train to Home", comingUp[0].title)
        assertEquals(ComingUpItemType.TASK, comingUp[0].type)
    }
}
