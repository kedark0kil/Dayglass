package com.dayglass.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dayglass.app.data.backup.BackupManager
import com.dayglass.app.data.local.DayglassDatabase
import com.dayglass.app.data.local.entity.CalendarEventEntity
import com.dayglass.app.data.local.entity.GoalEntity
import com.dayglass.app.data.local.entity.HabitEntity
import com.dayglass.app.data.local.entity.IdeaEntity
import com.dayglass.app.data.local.entity.NoteEntity
import com.dayglass.app.data.local.entity.ReminderEntity
import com.dayglass.app.data.local.entity.TaskEntity
import com.dayglass.app.data.repository.DayglassRepository
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class BackupManagerTest {

    private lateinit var db: DayglassDatabase
    private lateinit var repo: DayglassRepository
    private lateinit var backupManager: BackupManager

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, DayglassDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = DayglassRepository(db)
        backupManager = BackupManager(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun exportValidateAndRestoreRoundTripPreservesAllData() = runTest {
        val today = LocalDate.now().toEpochDay()
        val goalId = repo.saveGoal(
            GoalEntity(
                title = "Master Kotlin",
                startDateEpochDay = today,
                createdAtMillis = 100L
            )
        )
        repo.addMilestone(goalId, "Coroutines")
        repo.saveTask(
            TaskEntity(
                title = "Write tests",
                scheduledDateEpochDay = today,
                goalId = goalId,
                createdAtMillis = 101L
            )
        )
        repo.saveEvent(
            CalendarEventEntity(
                title = "Release Day",
                dateEpochDay = today,
                createdAtMillis = 102L
            )
        )
        val habitId = repo.saveHabit(HabitEntity(title = "Hydrate", createdAtMillis = 103L))
        repo.toggleHabitCompletion(habitId, today)
        repo.saveIdea(IdeaEntity(title = "Glass UI", createdAtMillis = 104L, updatedAtMillis = 104L))
        repo.saveNote(NoteEntity(title = "Journal", content = "Productive day", createdAtMillis = 105L, updatedAtMillis = 105L))
        repo.saveReminder(
            ReminderEntity(
                targetType = "HABIT",
                targetId = habitId,
                title = "Hydrate",
                triggerAtMillis = System.currentTimeMillis() + 60_000L
            )
        )

        val json = backupManager.exportToJson("1.0.0")
        val validation = backupManager.validateBackup(json)
        assertTrue(validation.isSuccess)

        // Wipe DB completely
        repo.deleteAllData()
        assertEquals(0, db.goalDao().getAllGoals().size)
        assertEquals(0, db.taskDao().getAllTasks().size)

        // Restore
        backupManager.restoreFromBackup(validation.getOrThrow())

        assertEquals(1, db.goalDao().getAllGoals().size)
        assertEquals(1, db.goalDao().getAllMilestones().size)
        assertEquals(1, db.taskDao().getAllTasks().size)
        assertEquals(1, db.calendarEventDao().getAllEvents().size)
        assertEquals(1, db.habitDao().getAllHabits().size)
        assertEquals(1, db.habitDao().getAllCompletions().size)
        assertEquals(1, db.ideaDao().getAllIdeas().size)
        assertEquals(1, db.noteDao().getAllNotes().size)
        assertEquals(1, db.reminderDao().getAllReminders().size)
    }

    @Test
    fun invalidBackupsAreRejectedSafely() {
        assertTrue(backupManager.validateBackup("").isFailure)
        assertTrue(backupManager.validateBackup("{not valid json").isFailure)
        assertTrue(
            backupManager.validateBackup(
                """{"schemaVersion":99,"exportedAtMillis":123}"""
            ).isFailure
        )
        assertTrue(
            backupManager.validateBackup(
                """{"schemaVersion":1,"exportedAtMillis":123,"milestones":[{"id":1,"goalId":999,"title":"Orphan"}]}"""
            ).isFailure
        )
    }
}
