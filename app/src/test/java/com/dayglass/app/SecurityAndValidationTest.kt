package com.dayglass.app

import com.dayglass.app.data.backup.BackupExpense
import com.dayglass.app.data.backup.BackupManager
import com.dayglass.app.data.backup.DayglassBackup
import com.dayglass.app.data.backup.ExpenseCsvManager
import com.dayglass.app.data.local.DayglassDatabase
import com.dayglass.app.data.local.entity.ExpenseEntity
import com.dayglass.app.notifications.ReminderScheduler
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
class SecurityAndValidationTest {

    @Test
    fun csvExportNeutralizesFormulaPrefixes() {
        val expense = ExpenseEntity(
            id = 1,
            title = "=SUM(1,2)",
            amount = 50.0,
            category = "+Food",
            dateEpochDay = LocalDate.of(2026, 12, 17).toEpochDay(),
            accountName = "@Bank",
            notes = "-note",
            createdAtMillis = 1L
        )
        val csv = ExpenseCsvManager.exportToCsv(listOf(expense))
        val dataLine = csv.lines().drop(1).first { it.isNotBlank() }
        assertTrue("Expected formula neutralization for title, got: $dataLine", dataLine.contains("'=SUM(1,2)"))
        assertTrue("Expected formula neutralization for category, got: $dataLine", dataLine.contains("'+Food"))
        assertTrue("Expected formula neutralization for account, got: $dataLine", dataLine.contains("'@Bank"))
        assertTrue("Expected formula neutralization for notes, got: $dataLine", dataLine.contains("'-note"))
    }

    @Test
    fun backupValidationRejectsDuplicateExpenseIdsAndInvalidTimeMinutes() {
        val context = RuntimeEnvironment.getApplication()
        val manager = BackupManager(DayglassDatabase.getInstance(context))
        val json = Json { encodeDefaults = true }

        val dupBackup = DayglassBackup(
            schemaVersion = DayglassBackup.CURRENT_SCHEMA_VERSION,
            appVersion = "1.5.0",
            exportedAtMillis = 1L,
            expenses = listOf(
                BackupExpense(id = 1, title = "Coffee", amount = 10.0, dateEpochDay = 20000L, createdAtMillis = 1L),
                BackupExpense(id = 1, title = "Tea", amount = 5.0, dateEpochDay = 20000L, createdAtMillis = 2L)
            )
        )
        assertTrue(manager.validateBackup(json.encodeToString(dupBackup)).isFailure)

        val badTimeBackup = DayglassBackup(
            schemaVersion = DayglassBackup.CURRENT_SCHEMA_VERSION,
            appVersion = "1.5.0",
            exportedAtMillis = 1L,
            expenses = listOf(
                BackupExpense(id = 1, title = "Dinner", amount = 20.0, dateEpochDay = 20000L, timeMinutes = 1500, createdAtMillis = 1L)
            )
        )
        assertTrue(manager.validateBackup(json.encodeToString(badTimeBackup)).isFailure)
    }

    @Test
    fun nextDailyTriggerAdvancesWithoutDrift() {
        val zone = ZoneId.systemDefault()
        val base = LocalDate.of(2026, 12, 17).atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
        val firedLate = base + 5 * 60_000L // fired 5 minutes late
        val next = ReminderScheduler.nextDailyTriggerMillis(base, firedLate)
        val nextTime = Instant.ofEpochMilli(next).atZone(zone).toLocalTime()
        assertEquals(9, nextTime.hour)
        assertEquals(0, nextTime.minute)
        assertEquals(LocalDate.of(2026, 12, 18), Instant.ofEpochMilli(next).atZone(zone).toLocalDate())
    }
}
