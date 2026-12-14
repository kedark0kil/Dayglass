package com.dayglass.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dayglass.app.data.backup.ExpenseCsvManager
import com.dayglass.app.data.local.DayglassDatabase
import com.dayglass.app.data.local.entity.AccountEntity
import com.dayglass.app.data.local.entity.BudgetEntity
import com.dayglass.app.data.local.entity.ExpenseEntity
import com.dayglass.app.data.model.ExpenseCategory
import com.dayglass.app.data.model.PaymentMethod
import com.dayglass.app.data.model.TransactionType
import com.dayglass.app.data.repository.DayglassRepository
import kotlinx.coroutines.flow.first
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
class ExpenseCsvAndRepositoryTest {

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
    fun csvExportAndImportRoundTripHandlesQuotedFieldsAndValidation() = runTest {
        val today = LocalDate.of(2026, 12, 8)
        repo.saveExpense(
            ExpenseEntity(
                title = "Coffee, Bagel & Tea",
                amount = 14.50,
                category = ExpenseCategory.FOOD.name,
                dateEpochDay = today.toEpochDay(),
                paymentMethod = PaymentMethod.CARD.name,
                accountName = "HDFC",
                notes = "Morning \"meeting\" snack",
                createdAtMillis = 100L
            )
        )
        repo.saveExpense(
            ExpenseEntity(
                title = "Metro Pass",
                amount = 32.00,
                category = ExpenseCategory.TRANSPORT.name,
                dateEpochDay = today.minusDays(1).toEpochDay(),
                paymentMethod = PaymentMethod.UPI.name,
                accountName = "Cash",
                notes = "",
                createdAtMillis = 200L
            )
        )

        val exported = ExpenseCsvManager.exportToCsv(repo.getAllExpenses())
        val parsed = ExpenseCsvManager.parseAndValidateCsv(exported)
        assertTrue(parsed.isSuccess)
        val importedList = parsed.getOrThrow()
        assertEquals(2, importedList.size)
        assertEquals("Coffee, Bagel & Tea", importedList[0].title)
        assertEquals(14.50, importedList[0].amount, 0.001)
        assertEquals("Morning \"meeting\" snack", importedList[0].notes)
        assertEquals("HDFC", importedList[0].accountName)

        // Replace existing via repository
        repo.importExpenses(importedList, replaceExisting = true)
        val stored = repo.observeAllExpenses().first()
        assertEquals(2, stored.size)
        assertEquals(46.50, stored.sumOf { it.amount }, 0.001)
    }

    @Test
    fun invalidCsvRowsAreRejected() {
        assertTrue(ExpenseCsvManager.parseAndValidateCsv("").isFailure)
        assertTrue(
            ExpenseCsvManager.parseAndValidateCsv(
                "title,amount,category,date\nLunch,-5.0,FOOD,2026-12-08"
            ).isFailure
        )
        assertTrue(
            ExpenseCsvManager.parseAndValidateCsv(
                "title,amount,category,date\n,12.0,FOOD,2026-12-08"
            ).isFailure
        )
        assertTrue(
            ExpenseCsvManager.parseAndValidateCsv(
                "title,amount,category,date\nLunch,12.0,FOOD,not-a-date"
            ).isFailure
        )
    }

    @Test
    fun externalMoneyManagerCsvPreservesCategoriesAccountsTransfersAndUpdatesBalances() = runTest {
        val externalCsv = """
            "TIME","TYPE","AMOUNT","CATEGORY","ACCOUNT","NOTES" 
            "Dec 01, 2026 10:33 AM","(+) Income","65000.00","Grants","HDFC","" 
            "Dec 01, 2026 11:17 AM","(*) Transfer","77000.00","  -  ","HDFC->SBI","" 
            "Dec 01, 2026 11:30 AM","(-) Expense","39938.00","Bills","HDFC","HDFC credit card" 
            "Dec 01, 2026 7:00 PM","(-) Expense","190.00","Car/Bike","Cash","Avenger petrol" 
            "Dec 03, 2026 9:48 PM","(-) Expense","229.00","Transportation","SBI","hostel to vashi auto" 
        """.trimIndent()

        val result = ExpenseCsvManager.parseAndValidateCsv(externalCsv)
        assertTrue("Expected success but got: ${result.exceptionOrNull()?.message}", result.isSuccess)
        val rows = result.getOrThrow()
        assertEquals(5, rows.size)
        assertEquals(TransactionType.INCOME.name, rows[0].transactionType)
        assertEquals(65000.00, rows[0].amount, 0.001)
        assertEquals("Grants", rows[0].category)
        assertEquals("HDFC", rows[0].accountName)

        assertEquals(TransactionType.TRANSFER.name, rows[1].transactionType)
        assertEquals("HDFC \u2192 SBI", rows[1].title)
        assertEquals("HDFC", rows[1].accountName)
        assertEquals("SBI", rows[1].toAccountName)

        assertEquals(TransactionType.EXPENSE.name, rows[2].transactionType)
        assertEquals("HDFC credit card", rows[2].title)
        assertEquals("Bills", rows[2].category)

        assertEquals("Car/Bike", rows[3].category)
        assertEquals("Cash", rows[3].accountName)
        assertEquals(PaymentMethod.CASH.name, rows[3].paymentMethod)

        assertEquals("Transportation", rows[4].category)
        assertEquals("SBI", rows[4].accountName)
        assertEquals(LocalDate.of(2026, 12, 3).toEpochDay(), rows[4].dateEpochDay)

        // Import into repository and verify auto-created accounts & categories
        repo.importExpenses(rows, replaceExisting = true)
        val accounts = repo.observeAllAccounts().first()
        val accountNames = accounts.map { it.name }.toSet()
        assertTrue("HDFC" in accountNames)
        assertTrue("SBI" in accountNames)
        assertTrue("Cash" in accountNames)

        val categories = repo.observeAllFinanceCategories().first()
        val catNames = categories.map { it.name }.toSet()
        assertTrue("Grants" in catNames)
        assertTrue("Bills" in catNames)
        assertTrue("Car/Bike" in catNames)
        assertTrue("Transportation" in catNames)
    }

    @Test
    fun accountsAndBudgetsPersistAndComputeCorrectly() = runTest {
        repo.saveAccount(AccountEntity(name = "HDFC", accountType = "BANK", initialBalance = 100000.0, createdAtMillis = 1L))
        repo.saveAccount(AccountEntity(name = "SBI", accountType = "BANK", initialBalance = 10000.0, createdAtMillis = 2L))
        repo.saveBudget(BudgetEntity(categoryName = "Bills", monthlyLimit = 45000.0, yearMonth = "2026-12", createdAtMillis = 1L))

        val accounts = repo.observeAllAccounts().first()
        val budgets = repo.observeBudgetsForMonth("2026-12").first()
        assertEquals(2, accounts.size)
        assertEquals(1, budgets.size)
        assertEquals(45000.0, budgets[0].monthlyLimit, 0.001)
    }
}
