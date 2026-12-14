package com.dayglass.app

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import com.dayglass.app.data.local.DayglassDatabase
import com.dayglass.app.data.model.GoalCategory
import com.dayglass.app.data.model.Priority
import com.dayglass.app.data.model.ReminderTargetType
import com.dayglass.app.data.preferences.UserPreferencesRepository
import com.dayglass.app.data.repository.DayglassRepository
import com.dayglass.app.ui.screens.home.HomeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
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

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class HomeViewModelReminderTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var app: Application
    private lateinit var db: DayglassDatabase
    private lateinit var repo: DayglassRepository
    private lateinit var prefsRepo: UserPreferencesRepository

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        app = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(app, DayglassDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = DayglassRepository(db)
        prefsRepo = UserPreferencesRepository(app)
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    @Test
    fun editingTaskToEnableReminderPersistsAndUpdatesTaskIdsWithReminders() = runTest(testDispatcher) {
        val vm = HomeViewModel(app, repo, prefsRepo)
        val futureDate = LocalDate.now().plusDays(2)

        vm.uiState.test {
            awaitItem()

            // 1. Create task without reminder
            vm.saveTask(
                existing = null,
                title = "Train to Home",
                description = "Devgiri",
                date = futureDate,
                timeMinutes = 21 * 60,
                priority = Priority.LOW,
                goalId = null,
                enableReminder = false
            )
            advanceUntilIdle(); kotlinx.coroutines.withContext(Dispatchers.Default) { kotlinx.coroutines.delay(300) }

            val tasks = repo.observeTasksForDate(futureDate.toEpochDay()).first()
            assertEquals(1, tasks.size)
            val savedTask = tasks[0]
            assertFalse(savedTask.id in vm.uiState.value.taskIdsWithReminders)

            // 2. Edit task to enable reminder
            vm.saveTask(
                existing = savedTask,
                title = "Train to Home",
                description = "Devgiri",
                date = futureDate,
                timeMinutes = 21 * 60,
                priority = Priority.LOW,
                goalId = null,
                enableReminder = true
            )
            advanceUntilIdle(); kotlinx.coroutines.withContext(Dispatchers.Default) { kotlinx.coroutines.delay(300) }

            val reminder = repo.getReminderForTarget(ReminderTargetType.TASK, savedTask.id)
            assertNotNull("Expected reminder to be saved in Room", reminder)
            assertTrue("Expected taskIdsWithReminders to include ${savedTask.id}", savedTask.id in vm.uiState.value.taskIdsWithReminders)

            // 3. Edit task to disable reminder
            vm.saveTask(
                existing = savedTask,
                title = "Train to Home",
                description = "Devgiri",
                date = futureDate,
                timeMinutes = 21 * 60,
                priority = Priority.LOW,
                goalId = null,
                enableReminder = false
            )
            advanceUntilIdle(); kotlinx.coroutines.withContext(Dispatchers.Default) { kotlinx.coroutines.delay(300) }

            assertFalse(savedTask.id in vm.uiState.value.taskIdsWithReminders)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun savingHabitWithCustomReminderTimePersistsExactMinutes() = runTest(testDispatcher) {
        val vm = HomeViewModel(app, repo, prefsRepo)
        val customMinutes = 21 * 60 + 30 // 9:30 PM

        vm.saveHabit(
            existing = null,
            title = "Evening Reading",
            description = "",
            category = GoalCategory.LEARNING,
            targetDaysPerWeek = 7,
            reminderTimeMinutes = customMinutes
        )
        advanceUntilIdle(); kotlinx.coroutines.withContext(Dispatchers.Default) { kotlinx.coroutines.delay(300) }

        val habits = repo.observeActiveHabits().first()
        assertEquals(1, habits.size)
        assertEquals(customMinutes, habits[0].reminderTimeMinutes)
        val reminder = repo.getReminderForTarget(ReminderTargetType.HABIT, habits[0].id)
        assertNotNull(reminder)
        assertTrue(reminder!!.isDailyRecurring)
    }
}
