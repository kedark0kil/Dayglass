package com.dayglass.app.ui.screens.expenses

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dayglass.app.data.backup.ExpenseCsvManager
import com.dayglass.app.data.local.entity.AccountEntity
import com.dayglass.app.data.local.entity.BudgetEntity
import com.dayglass.app.data.local.entity.ExpenseEntity
import com.dayglass.app.data.local.entity.FinanceCategoryEntity
import com.dayglass.app.data.local.entity.GoalEntity
import com.dayglass.app.data.model.PaymentMethod
import com.dayglass.app.data.model.TransactionType
import com.dayglass.app.data.preferences.UserPreferences
import com.dayglass.app.data.preferences.UserPreferencesRepository
import com.dayglass.app.data.repository.DayglassRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

enum class FinanceTab(val displayName: String) {
    RECORDS("Records"),
    ANALYSIS("Analysis"),
    BUDGETS("Budgets"),
    ACCOUNTS("Accounts"),
    CATEGORIES("Categories")
}

data class ExpenseCategorySummary(
    val categoryName: String,
    val totalAmount: Double,
    val ratio: Float,
    val colorHex: Long,
    val transactionCount: Int
)

data class BudgetWithProgress(
    val budget: BudgetEntity,
    val spent: Double,
    val remaining: Double,
    val ratio: Float
)

data class AccountWithBalance(
    val account: AccountEntity,
    val currentBalance: Double,
    val totalInflow: Double,
    val totalOutflow: Double
)

data class CategoryWithStats(
    val category: FinanceCategoryEntity,
    val monthTotal: Double,
    val monthCount: Int
)

data class ExpensesUiState(
    val activeTab: FinanceTab = FinanceTab.RECORDS,
    val focusedMonth: YearMonth = YearMonth.now(),
    val selectedType: TransactionType? = null,
    val selectedCategoryName: String? = null,
    val expenses: List<ExpenseEntity> = emptyList(),
    val groupedExpenses: Map<Long, List<ExpenseEntity>> = emptyMap(),
    val totalThisMonth: Double = 0.0,
    val totalIncomeThisMonth: Double = 0.0,
    val netFlowThisMonth: Double = 0.0,
    val totalToday: Double = 0.0,
    val expenseCategorySummaries: List<ExpenseCategorySummary> = emptyList(),
    val incomeCategorySummaries: List<ExpenseCategorySummary> = emptyList(),
    val budgets: List<BudgetWithProgress> = emptyList(),
    val accounts: List<AccountWithBalance> = emptyList(),
    val totalAccountsBalance: Double = 0.0,
    val categories: List<CategoryWithStats> = emptyList(),
    val allGoals: List<GoalEntity> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val pendingCsvImport: List<ExpenseEntity>? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class ExpensesViewModel(
    private val app: Application,
    private val repository: DayglassRepository,
    private val preferencesRepository: UserPreferencesRepository
) : AndroidViewModel(app) {

    private val activeTab = MutableStateFlow(FinanceTab.RECORDS)
    private val focusedMonth = MutableStateFlow(YearMonth.now())
    private val selectedType = MutableStateFlow<TransactionType?>(null)
    private val selectedCategoryName = MutableStateFlow<String?>(null)
    private val pendingCsvImport = MutableStateFlow<List<ExpenseEntity>?>(null)
    private val statusMessage = MutableStateFlow<String?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            repository.ensureDefaultFinanceSetup()
        }
    }

    private val budgetsForMonthFlow = focusedMonth.flatMapLatest { ym ->
        repository.observeBudgetsForMonth(ym.toString())
    }

    val uiState: StateFlow<ExpensesUiState> = combine(
        activeTab,
        focusedMonth,
        selectedType,
        selectedCategoryName,
        repository.observeAllExpenses(),
        repository.observeAllAccounts(),
        budgetsForMonthFlow,
        repository.observeAllFinanceCategories(),
        repository.observeAllGoalsWithDetails(),
        preferencesRepository.preferencesFlow,
        pendingCsvImport,
        statusMessage,
        errorMessage
    ) { values ->
        val tab = values[0] as FinanceTab
        val ym = values[1] as YearMonth
        val typeFilter = values[2] as TransactionType?
        val catFilter = values[3] as String?
        @Suppress("UNCHECKED_CAST")
        val allExpenses = values[4] as List<ExpenseEntity>
        @Suppress("UNCHECKED_CAST")
        val rawAccounts = values[5] as List<AccountEntity>
        @Suppress("UNCHECKED_CAST")
        val rawBudgets = values[6] as List<BudgetEntity>
        @Suppress("UNCHECKED_CAST")
        val rawCategories = values[7] as List<FinanceCategoryEntity>
        @Suppress("UNCHECKED_CAST")
        val goalsWithDetails = values[8] as List<com.dayglass.app.data.local.dao.GoalWithDetails>
        val prefs = values[9] as UserPreferences
        @Suppress("UNCHECKED_CAST")
        val pendingImport = values[10] as List<ExpenseEntity>?
        val status = values[11] as String?
        val error = values[12] as String?

        val startEpoch = ym.atDay(1).toEpochDay()
        val endEpoch = ym.atEndOfMonth().toEpochDay()
        val todayEpoch = LocalDate.now().toEpochDay()

        val monthEntries = allExpenses.filter { it.dateEpochDay in startEpoch..endEpoch }
        val monthExpenseOnly = monthEntries.filter { it.transactionType == TransactionType.EXPENSE.name }
        val monthIncomeOnly = monthEntries.filter { it.transactionType == TransactionType.INCOME.name }

        val totalMonthExpenses = monthExpenseOnly.sumOf { it.amount }
        val totalMonthIncome = monthIncomeOnly.sumOf { it.amount }
        val totalToday = allExpenses
            .filter { it.dateEpochDay == todayEpoch && it.transactionType == TransactionType.EXPENSE.name }
            .sumOf { it.amount }

        val colorMap = rawCategories.associate { it.name.lowercase() to it.colorHex }
        val defaultPaletteColors = listOf(0xFF8B7CFFL, 0xFF5CA9FFL, 0xFF4FD1C5L, 0xFFFBBF24L, 0xFFF87171L, 0xFF34D399L)

        fun buildSummaries(entries: List<ExpenseEntity>, total: Double): List<ExpenseCategorySummary> {
            if (total <= 0.0) return emptyList()
            return entries.groupBy { it.category.trim().lowercase() }
                .entries
                .sortedByDescending { it.value.sumOf { e -> e.amount } }
                .mapIndexed { idx, (catKey, list) ->
                    val catName = list.first().category.trim().ifBlank { catKey }
                    val sum = list.sumOf { it.amount }
                    ExpenseCategorySummary(
                        categoryName = catName,
                        totalAmount = sum,
                        ratio = (sum / total).toFloat().coerceIn(0f, 1f),
                        colorHex = colorMap[catName.lowercase()] ?: defaultPaletteColors[idx % defaultPaletteColors.size],
                        transactionCount = list.size
                    )
                }
        }

        val expenseSummaries = buildSummaries(monthExpenseOnly, totalMonthExpenses)
        val incomeSummaries = buildSummaries(monthIncomeOnly, totalMonthIncome)

        val budgetsWithProgress = rawBudgets.map { b ->
            val spent = if (b.categoryName.equals("Overall", ignoreCase = true)) {
                totalMonthExpenses
            } else {
                monthExpenseOnly
                    .filter { it.category.equals(b.categoryName, ignoreCase = true) }
                    .sumOf { it.amount }
            }
            val limit = b.monthlyLimit.coerceAtLeast(0.01)
            BudgetWithProgress(
                budget = b,
                spent = spent,
                remaining = b.monthlyLimit - spent,
                ratio = (spent / limit).toFloat().coerceAtLeast(0f)
            )
        }

        val accountsWithBalance = rawAccounts.map { acc ->
            var inflow = 0.0
            var outflow = 0.0
            allExpenses.forEach { tx ->
                when (tx.transactionType) {
                    TransactionType.INCOME.name -> {
                        if (tx.accountName.equals(acc.name, ignoreCase = true)) inflow += tx.amount
                    }
                    TransactionType.EXPENSE.name -> {
                        if (tx.accountName.equals(acc.name, ignoreCase = true)) outflow += tx.amount
                    }
                    TransactionType.TRANSFER.name -> {
                        if (tx.accountName.equals(acc.name, ignoreCase = true)) outflow += tx.amount
                        if (tx.toAccountName.equals(acc.name, ignoreCase = true)) inflow += tx.amount
                    }
                }
            }
            AccountWithBalance(
                account = acc,
                currentBalance = acc.initialBalance + inflow - outflow,
                totalInflow = inflow,
                totalOutflow = outflow
            )
        }

        val categoriesWithStats = rawCategories.map { cat ->
            val matching = monthEntries.filter {
                it.transactionType == cat.transactionType &&
                    it.category.equals(cat.name, ignoreCase = true)
            }
            CategoryWithStats(
                category = cat,
                monthTotal = matching.sumOf { it.amount },
                monthCount = matching.size
            )
        }

        val filtered = monthEntries.filter { entry ->
            val matchesType = typeFilter == null || entry.transactionType == typeFilter.name
            val matchesCat = catFilter == null || entry.category.equals(catFilter, ignoreCase = true)
            matchesType && matchesCat
        }

        ExpensesUiState(
            activeTab = tab,
            focusedMonth = ym,
            selectedType = typeFilter,
            selectedCategoryName = catFilter,
            expenses = filtered,
            groupedExpenses = filtered.groupBy { it.dateEpochDay },
            totalThisMonth = totalMonthExpenses,
            totalIncomeThisMonth = totalMonthIncome,
            netFlowThisMonth = totalMonthIncome - totalMonthExpenses,
            totalToday = totalToday,
            expenseCategorySummaries = expenseSummaries,
            incomeCategorySummaries = incomeSummaries,
            budgets = budgetsWithProgress,
            accounts = accountsWithBalance,
            totalAccountsBalance = accountsWithBalance.sumOf { it.currentBalance },
            categories = categoriesWithStats,
            allGoals = goalsWithDetails.map { it.goal },
            preferences = prefs,
            pendingCsvImport = pendingImport,
            statusMessage = status,
            errorMessage = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ExpensesUiState()
    )

    fun setTab(tab: FinanceTab) {
        activeTab.value = tab
    }

    fun previousMonth() {
        focusedMonth.value = focusedMonth.value.minusMonths(1)
    }

    fun nextMonth() {
        focusedMonth.value = focusedMonth.value.plusMonths(1)
    }

    fun selectType(type: TransactionType?) {
        selectedType.value = type
    }

    fun selectCategoryName(name: String?) {
        selectedCategoryName.value = if (selectedCategoryName.value == name) null else name
    }

    fun clearMessages() {
        statusMessage.value = null
        errorMessage.value = null
    }

    fun saveExpense(
        existing: ExpenseEntity? = null,
        title: String,
        amount: Double,
        transactionType: TransactionType,
        categoryName: String,
        date: LocalDate,
        timeMinutes: Int?,
        accountName: String,
        toAccountName: String,
        notes: String,
        goalId: Long?
    ) {
        if (title.isBlank() || amount <= 0.0) return
        viewModelScope.launch {
            val cleanAcc = accountName.trim().ifBlank { "Cash" }
            val cleanToAcc = if (transactionType == TransactionType.TRANSFER) toAccountName.trim() else ""
            val cleanCat = if (transactionType == TransactionType.TRANSFER) "Transfer" else categoryName.trim().ifBlank { "Other" }
            val payment = if (cleanAcc.equals("Cash", ignoreCase = true)) PaymentMethod.CASH else PaymentMethod.BANK_TRANSFER

            val entity = existing?.copy(
                title = title.trim(),
                amount = amount,
                transactionType = transactionType.name,
                category = cleanCat,
                dateEpochDay = date.toEpochDay(),
                timeMinutes = timeMinutes,
                paymentMethod = payment.name,
                accountName = cleanAcc,
                toAccountName = cleanToAcc,
                notes = notes.trim(),
                goalId = goalId
            ) ?: ExpenseEntity(
                title = title.trim(),
                amount = amount,
                transactionType = transactionType.name,
                category = cleanCat,
                dateEpochDay = date.toEpochDay(),
                timeMinutes = timeMinutes,
                paymentMethod = payment.name,
                accountName = cleanAcc,
                toAccountName = cleanToAcc,
                notes = notes.trim(),
                goalId = goalId,
                createdAtMillis = System.currentTimeMillis()
            )
            repository.saveExpense(entity)
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch { repository.deleteExpense(expense) }
    }

    // --- Budgets ---
    fun saveBudget(existing: BudgetEntity? = null, categoryName: String, monthlyLimit: Double) {
        if (categoryName.isBlank() || monthlyLimit <= 0.0) return
        viewModelScope.launch {
            val entity = existing?.copy(
                categoryName = categoryName.trim(),
                monthlyLimit = monthlyLimit
            ) ?: BudgetEntity(
                categoryName = categoryName.trim(),
                monthlyLimit = monthlyLimit,
                yearMonth = focusedMonth.value.toString(),
                createdAtMillis = System.currentTimeMillis()
            )
            repository.saveBudget(entity)
        }
    }

    fun deleteBudget(budget: BudgetEntity) {
        viewModelScope.launch { repository.deleteBudget(budget) }
    }

    // --- Accounts ---
    fun saveAccount(existing: AccountEntity? = null, name: String, accountType: String, initialBalance: Double) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val entity = existing?.copy(
                name = name.trim(),
                accountType = accountType,
                initialBalance = initialBalance
            ) ?: AccountEntity(
                name = name.trim(),
                accountType = accountType,
                initialBalance = initialBalance,
                createdAtMillis = System.currentTimeMillis()
            )
            repository.saveAccount(entity)
        }
    }

    fun deleteAccount(account: AccountEntity) {
        viewModelScope.launch { repository.deleteAccount(account) }
    }

    // --- Categories ---
    fun saveCategory(name: String, transactionType: TransactionType, colorHex: Long) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.saveFinanceCategory(
                FinanceCategoryEntity(
                    name = name.trim(),
                    transactionType = transactionType.name,
                    colorHex = colorHex,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun deleteCategory(category: FinanceCategoryEntity) {
        viewModelScope.launch { repository.deleteFinanceCategory(category) }
    }

    // --- CSV Export & Import ---
    fun exportCsvToUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val all = withContext(Dispatchers.IO) { repository.getAllExpenses() }
                val csv = ExpenseCsvManager.exportToCsv(all)
                withContext(Dispatchers.IO) {
                    app.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open destination file.")
                }
                statusMessage.value = "Exported ${all.size} records to CSV."
            } catch (e: Exception) {
                errorMessage.value = "CSV export failed: ${e.message ?: "Unknown error"}"
            }
        }
    }

    fun validateCsvFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val raw = withContext(Dispatchers.IO) {
                    app.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("Unable to read selected CSV file.")
                }
                val parsed = ExpenseCsvManager.parseAndValidateCsv(raw)
                parsed.onSuccess { list ->
                    pendingCsvImport.value = list
                }.onFailure { err ->
                    errorMessage.value = err.message ?: "Invalid CSV file."
                }
            } catch (e: Exception) {
                errorMessage.value = "CSV import failed: ${e.message ?: "Unknown error"}"
            }
        }
    }

    fun confirmCsvImport(replaceExisting: Boolean) {
        val list = pendingCsvImport.value ?: return
        pendingCsvImport.value = null
        viewModelScope.launch {
            try {
                repository.importExpenses(list, replaceExisting)
                statusMessage.value = "Imported ${list.size} records from CSV."
            } catch (e: Exception) {
                errorMessage.value = "Failed to save imported records: ${e.message ?: "Unknown error"}"
            }
        }
    }

    fun dismissCsvImportDialog() {
        pendingCsvImport.value = null
    }
}
