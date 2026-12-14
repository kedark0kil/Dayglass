package com.dayglass.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.dayglass.app.data.local.entity.AccountEntity
import com.dayglass.app.data.local.entity.BudgetEntity
import com.dayglass.app.data.local.entity.ExpenseEntity
import com.dayglass.app.data.local.entity.FinanceCategoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {
    // --- Expenses / Records ---
    @Query("SELECT * FROM expenses ORDER BY dateEpochDay DESC, COALESCE(timeMinutes, -1) DESC, createdAtMillis DESC")
    fun observeAllExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay ORDER BY dateEpochDay DESC, COALESCE(timeMinutes, -1) DESC, createdAtMillis DESC")
    fun observeExpensesInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY dateEpochDay DESC, COALESCE(timeMinutes, -1) DESC, createdAtMillis DESC")
    suspend fun getAllExpenses(): List<ExpenseEntity>

    @Query("SELECT * FROM expenses WHERE title LIKE '%' || :query || '%' OR notes LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' OR accountName LIKE '%' || :query || '%'")
    suspend fun searchExpenses(query: String): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpenses(expenses: List<ExpenseEntity>)

    @Update
    suspend fun updateExpense(expense: ExpenseEntity)

    @Delete
    suspend fun deleteExpense(expense: ExpenseEntity)

    @Query("DELETE FROM expenses")
    suspend fun deleteAllExpenses()

    // --- Accounts ---
    @Query("SELECT * FROM accounts ORDER BY name ASC")
    fun observeAllAccounts(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts ORDER BY name ASC")
    suspend fun getAllAccounts(): List<AccountEntity>

    @Query("SELECT COUNT(*) FROM accounts")
    suspend fun getAccountCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAccountIgnore(account: AccountEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: AccountEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccounts(accounts: List<AccountEntity>)

    @Delete
    suspend fun deleteAccount(account: AccountEntity)

    @Query("DELETE FROM accounts")
    suspend fun deleteAllAccounts()

    // --- Budgets ---
    @Query("SELECT * FROM budgets WHERE yearMonth = :yearMonth ORDER BY categoryName ASC")
    fun observeBudgetsForMonth(yearMonth: String): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets ORDER BY yearMonth DESC, categoryName ASC")
    suspend fun getAllBudgets(): List<BudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudget(budget: BudgetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudgets(budgets: List<BudgetEntity>)

    @Delete
    suspend fun deleteBudget(budget: BudgetEntity)

    @Query("DELETE FROM budgets")
    suspend fun deleteAllBudgets()

    // --- Finance Categories ---
    @Query("SELECT * FROM finance_categories ORDER BY transactionType ASC, name ASC")
    fun observeAllCategories(): Flow<List<FinanceCategoryEntity>>

    @Query("SELECT * FROM finance_categories ORDER BY transactionType ASC, name ASC")
    suspend fun getAllCategories(): List<FinanceCategoryEntity>

    @Query("SELECT COUNT(*) FROM finance_categories")
    suspend fun getCategoryCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategoryIgnore(category: FinanceCategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: FinanceCategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<FinanceCategoryEntity>)

    @Delete
    suspend fun deleteCategory(category: FinanceCategoryEntity)

    @Query("DELETE FROM finance_categories")
    suspend fun deleteAllCategories()
}
