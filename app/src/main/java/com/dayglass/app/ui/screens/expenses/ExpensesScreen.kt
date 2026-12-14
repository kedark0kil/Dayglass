package com.dayglass.app.ui.screens.expenses

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dayglass.app.data.local.entity.AccountEntity
import com.dayglass.app.data.local.entity.BudgetEntity
import com.dayglass.app.data.local.entity.ExpenseEntity
import com.dayglass.app.data.model.TransactionType
import com.dayglass.app.ui.screens.components.ExpenseEditorSheet
import com.dayglass.app.ui.theme.CategoryChip
import com.dayglass.app.ui.theme.DayglassRadii
import com.dayglass.app.ui.theme.DayglassSpacing
import com.dayglass.app.ui.theme.GlassCard
import com.dayglass.app.ui.theme.GlassPill
import com.dayglass.app.ui.theme.LocalDayglassPalette
import com.dayglass.app.ui.util.DateTimeUtils
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun ExpensesScreen(
    viewModel: ExpensesViewModel,
    onBack: (() -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalDayglassPalette.current
    val currencyFmt = remember { NumberFormat.getCurrencyInstance() }

    var creatingRecord by remember { mutableStateOf(false) }
    var editingRecord by remember { mutableStateOf<ExpenseEntity?>(null) }
    var creatingBudget by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<BudgetEntity?>(null) }
    var creatingAccount by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var creatingCategory by remember { mutableStateOf(false) }
    var categoryTabType by remember { mutableStateOf(TransactionType.EXPENSE) }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> uri?.let { viewModel.exportCsvToUri(it) } }

    val importCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { viewModel.validateCsvFromUri(it) } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = DayglassSpacing.md,
            end = DayglassSpacing.md,
            top = DayglassSpacing.md,
            bottom = 88.dp
        ),
        verticalArrangement = Arrangement.spacedBy(DayglassSpacing.md)
    ) {
        // Top Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                        }
                    }
                    Text("Money & Expenses", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                }
                IconButton(
                    onClick = {
                        when (state.activeTab) {
                            FinanceTab.BUDGETS -> creatingBudget = true
                            FinanceTab.ACCOUNTS -> creatingAccount = true
                            FinanceTab.CATEGORIES -> creatingCategory = true
                            else -> creatingRecord = true
                        }
                    }
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add", tint = palette.accentPurple)
                }
            }
        }

        state.statusMessage?.let { msg ->
            item {
                Snackbar(action = { TextButton(onClick = viewModel::clearMessages) { Text("OK") } }) {
                    Text(msg)
                }
            }
        }

        state.errorMessage?.let { err ->
            item {
                Snackbar(
                    containerColor = palette.statusDanger,
                    action = { TextButton(onClick = viewModel::clearMessages) { Text("Dismiss") } }
                ) {
                    Text(err)
                }
            }
        }

        // MyMoney 5-Tab Bar
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
            ) {
                FinanceTab.entries.forEach { tab ->
                    GlassPill(
                        text = tab.displayName,
                        selected = state.activeTab == tab,
                        onClick = { viewModel.setTab(tab) }
                    )
                }
            }
        }

        // Month Header & Summary Card (shown on Records, Analysis, Budgets)
        if (state.activeTab == FinanceTab.RECORDS || state.activeTab == FinanceTab.ANALYSIS || state.activeTab == FinanceTab.BUDGETS) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = viewModel::previousMonth) {
                            Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous month", tint = palette.textPrimary)
                        }
                        Text(
                            text = "${state.focusedMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${state.focusedMonth.year}",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.textPrimary
                        )
                        IconButton(onClick = viewModel::nextMonth) {
                            Icon(Icons.Outlined.ChevronRight, contentDescription = "Next month", tint = palette.textPrimary)
                        }
                    }

                    Spacer(modifier = Modifier.height(DayglassSpacing.xs))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
                    ) {
                        SummaryMetricTile("Expense", currencyFmt.format(state.totalThisMonth), palette.statusDanger, Modifier.weight(1f))
                        SummaryMetricTile("Income", currencyFmt.format(state.totalIncomeThisMonth), palette.statusSuccess, Modifier.weight(1f))
                        SummaryMetricTile(
                            "Total",
                            currencyFmt.format(state.netFlowThisMonth),
                            if (state.netFlowThisMonth >= 0) palette.accentTeal else palette.statusWarning,
                            Modifier.weight(1f)
                        )
                    }

                    if (state.activeTab == FinanceTab.RECORDS) {
                        Spacer(modifier = Modifier.height(DayglassSpacing.sm))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.sm)
                        ) {
                            Button(
                                onClick = { exportCsvLauncher.launch("dayglass-expenses-${LocalDate.now()}.csv") },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accentPurple)
                            ) {
                                Text("Export CSV")
                            }
                            OutlinedButton(
                                onClick = { importCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "*/*")) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Import CSV")
                            }
                        }
                    }
                }
            }
        }

        // TAB 1: RECORDS
        if (state.activeTab == FinanceTab.RECORDS) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
                    ) {
                        GlassPill(text = "All", selected = state.selectedType == null, onClick = { viewModel.selectType(null) })
                        TransactionType.entries.forEach { t ->
                            GlassPill(text = t.displayName, selected = state.selectedType == t, onClick = { viewModel.selectType(t) })
                        }
                    }
                    val uniqueCats = state.expenses.map { it.category }.distinct().sorted()
                    if (uniqueCats.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
                        ) {
                            uniqueCats.forEach { catName ->
                                GlassPill(
                                    text = catName,
                                    selected = state.selectedCategoryName == catName,
                                    onClick = { viewModel.selectCategoryName(catName) },
                                    accentColor = palette.accentBlue
                                )
                            }
                        }
                    }
                }
            }

            if (state.groupedExpenses.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "No records for this period. Tap + to add one or Import CSV.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                }
            } else {
                state.groupedExpenses.forEach { (epochDay, dayItems) ->
                    val dateLabel = state.preferences.dateFormat.format(LocalDate.ofEpochDay(epochDay))
                    item(key = "hdr_$epochDay") {
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.accentBlue,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    items(dayItems, key = { it.id }) { expense ->
                        val txType = runCatching { TransactionType.valueOf(expense.transactionType) }.getOrDefault(TransactionType.EXPENSE)
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(expense.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    val accountDisplay = if (txType == TransactionType.TRANSFER && expense.toAccountName.isNotBlank()) {
                                        "${expense.accountName} → ${expense.toAccountName}"
                                    } else {
                                        expense.accountName
                                    }
                                    val timePrefix = expense.timeMinutes?.let { "${DateTimeUtils.formatTimeMinutes(it)} · " } ?: ""
                                    Text("$timePrefix$accountDisplay", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                                    if (expense.notes.isNotBlank() && expense.notes != expense.title) {
                                        Text(expense.notes, style = MaterialTheme.typography.bodyMedium, color = palette.textMuted, maxLines = 1)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    CategoryChip(
                                        label = expense.category,
                                        accentColor = when (txType) {
                                            TransactionType.INCOME -> palette.statusSuccess
                                            TransactionType.TRANSFER -> palette.accentBlue
                                            TransactionType.EXPENSE -> palette.accentPurple
                                        }
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    val prefix = when (txType) {
                                        TransactionType.INCOME -> "+"
                                        TransactionType.EXPENSE -> "-"
                                        TransactionType.TRANSFER -> "↔ "
                                    }
                                    val amtColor = when (txType) {
                                        TransactionType.INCOME -> palette.statusSuccess
                                        TransactionType.EXPENSE -> palette.statusDanger
                                        TransactionType.TRANSFER -> palette.accentBlue
                                    }
                                    Text(
                                        "$prefix${currencyFmt.format(expense.amount)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = amtColor
                                    )
                                    Row {
                                        IconButton(onClick = { editingRecord = expense }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "Edit", tint = palette.textSecondary)
                                        }
                                        IconButton(onClick = { viewModel.deleteExpense(expense) }) {
                                            Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = palette.statusDanger)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // TAB 2: ANALYSIS
        if (state.activeTab == FinanceTab.ANALYSIS) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Expense Overview", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                    Spacer(modifier = Modifier.height(DayglassSpacing.sm))

                    if (state.expenseCategorySummaries.isEmpty()) {
                        Text("No expenses recorded this month.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                    } else {
                        DonutChartSection(
                            summaries = state.expenseCategorySummaries,
                            totalAmount = currencyFmt.format(state.totalThisMonth)
                        )
                        Spacer(modifier = Modifier.height(DayglassSpacing.md))
                        Column(verticalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)) {
                            state.expenseCategorySummaries.forEach { s ->
                                val barColor = Color(s.colorHex)
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${s.categoryName} (${s.transactionCount})", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                                        Text(
                                            "${currencyFmt.format(s.totalAmount)} · ${(s.ratio * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = barColor
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { s.ratio },
                                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(DayglassRadii.pill)),
                                        color = barColor,
                                        trackColor = palette.glassBorder
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (state.incomeCategorySummaries.isNotEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Income Breakdown", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                        Spacer(modifier = Modifier.height(DayglassSpacing.sm))
                        Column(verticalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)) {
                            state.incomeCategorySummaries.forEach { s ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${s.categoryName} (${s.transactionCount})", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                                    Text(currencyFmt.format(s.totalAmount), style = MaterialTheme.typography.labelLarge, color = palette.statusSuccess)
                                }
                            }
                        }
                    }
                }
            }
        }

        // TAB 3: BUDGETS
        if (state.activeTab == FinanceTab.BUDGETS) {
            item {
                Button(
                    onClick = { creatingBudget = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accentPurple)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Text(" Set Monthly Budget")
                }
            }

            if (state.budgets.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "No budgets set for this month. Tap 'Set Monthly Budget' to track spending limits.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                }
            } else {
                items(state.budgets, key = { it.budget.id }) { item ->
                    val statusColor = when {
                        item.ratio >= 1f -> palette.statusDanger
                        item.ratio >= 0.75f -> palette.statusWarning
                        else -> palette.statusSuccess
                    }
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.budget.categoryName, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Text(
                                    "Spent ${currencyFmt.format(item.spent)} of ${currencyFmt.format(item.budget.monthlyLimit)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary
                                )
                            }
                            Row {
                                IconButton(onClick = { editingBudget = item.budget }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit budget", tint = palette.textSecondary)
                                }
                                IconButton(onClick = { viewModel.deleteBudget(item.budget) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete budget", tint = palette.statusDanger)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { item.ratio.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(DayglassRadii.pill)),
                            color = statusColor,
                            trackColor = palette.glassBorder
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val remText = if (item.remaining >= 0) {
                            "Remaining: ${currencyFmt.format(item.remaining)} (${(item.ratio * 100).toInt()}% used)"
                        } else {
                            "Over budget by ${currencyFmt.format(-item.remaining)} (${(item.ratio * 100).toInt()}%)"
                        }
                        Text(remText, style = MaterialTheme.typography.labelMedium, color = statusColor)
                    }
                }
            }
        }

        // TAB 4: ACCOUNTS
        if (state.activeTab == FinanceTab.ACCOUNTS) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                    Text("All Accounts Balance", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                    Text(
                        currencyFmt.format(state.totalAccountsBalance),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (state.totalAccountsBalance >= 0) palette.accentTeal else palette.statusDanger
                    )
                    Spacer(modifier = Modifier.height(DayglassSpacing.xs))
                    Button(
                        onClick = { creatingAccount = true },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accentPurple)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Text(" Add Account")
                    }
                }
            }

            items(state.accounts, key = { it.account.id }) { accItem ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.sm),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.AccountBalance, contentDescription = null, tint = palette.accentBlue)
                            Column {
                                Text(accItem.account.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Text(
                                    "${accItem.account.accountType} · In: ${currencyFmt.format(accItem.totalInflow)} · Out: ${currencyFmt.format(accItem.totalOutflow)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                currencyFmt.format(accItem.currentBalance),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (accItem.currentBalance >= 0) palette.statusSuccess else palette.statusDanger
                            )
                            Row {
                                IconButton(onClick = { editingAccount = accItem.account }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit account", tint = palette.textSecondary)
                                }
                                IconButton(onClick = { viewModel.deleteAccount(accItem.account) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete account", tint = palette.statusDanger)
                                }
                            }
                        }
                    }
                }
            }
        }

        // TAB 5: CATEGORIES
        if (state.activeTab == FinanceTab.CATEGORIES) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)) {
                        GlassPill(
                            text = "Expense",
                            selected = categoryTabType == TransactionType.EXPENSE,
                            onClick = { categoryTabType = TransactionType.EXPENSE }
                        )
                        GlassPill(
                            text = "Income",
                            selected = categoryTabType == TransactionType.INCOME,
                            onClick = { categoryTabType = TransactionType.INCOME }
                        )
                    }
                    OutlinedButton(onClick = { creatingCategory = true }) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(" Add")
                    }
                }
            }

            val filteredCats = state.categories.filter { it.category.transactionType == categoryTabType.name }
            items(filteredCats, key = { it.category.id }) { catItem ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color(catItem.category.colorHex))
                            )
                            Column {
                                Text(catItem.category.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Text(
                                    "${catItem.monthCount} records · ${currencyFmt.format(catItem.monthTotal)} this month",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        IconButton(onClick = { viewModel.deleteCategory(catItem.category) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete category", tint = palette.statusDanger)
                        }
                    }
                }
            }
        }
    }

    // Record Editor
    if (creatingRecord || editingRecord != null) {
        ExpenseEditorSheet(
            existing = editingRecord,
            goals = state.allGoals,
            accountNames = state.accounts.map { it.account.name },
            categoryNames = state.categories.map { it.category.name }.distinct(),
            onDismiss = {
                creatingRecord = false
                editingRecord = null
            },
            onSave = { title, amt, txType, catName, date, timeMins, acc, toAcc, notes, goalId ->
                viewModel.saveExpense(editingRecord, title, amt, txType, catName, date, timeMins, acc, toAcc, notes, goalId)
            }
        )
    }

    // Budget Dialog
    if (creatingBudget || editingBudget != null) {
        val availableBudgetCats = listOf("Overall") + state.categories
            .filter { it.category.transactionType == TransactionType.EXPENSE.name }
            .map { it.category.name }
            .distinct()
        var chosenCat by remember(editingBudget) { mutableStateOf(editingBudget?.categoryName ?: "Overall") }
        var limitText by remember(editingBudget) { mutableStateOf(editingBudget?.monthlyLimit?.toString().orEmpty()) }
        val parsedLimit = limitText.toDoubleOrNull()

        AlertDialog(
            onDismissRequest = { creatingBudget = false; editingBudget = null },
            title = { Text(if (editingBudget == null) "Set Monthly Budget" else "Edit Budget") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Category", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        availableBudgetCats.forEach { c ->
                            GlassPill(text = c, selected = chosenCat == c, onClick = { chosenCat = c })
                        }
                    }
                    OutlinedTextField(
                        value = limitText,
                        onValueChange = { limitText = it },
                        label = { Text("Monthly limit") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        parsedLimit?.let { lim ->
                            viewModel.saveBudget(editingBudget, chosenCat, lim)
                            creatingBudget = false
                            editingBudget = null
                        }
                    },
                    enabled = parsedLimit != null && parsedLimit > 0.0
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { creatingBudget = false; editingBudget = null }) { Text("Cancel") }
            }
        )
    }

    // Account Dialog
    if (creatingAccount || editingAccount != null) {
        var accName by remember(editingAccount) { mutableStateOf(editingAccount?.name.orEmpty()) }
        var accType by remember(editingAccount) { mutableStateOf(editingAccount?.accountType ?: "BANK") }
        var initBalText by remember(editingAccount) { mutableStateOf(editingAccount?.initialBalance?.toString() ?: "0.0") }

        AlertDialog(
            onDismissRequest = { creatingAccount = false; editingAccount = null },
            title = { Text(if (editingAccount == null) "Add Account" else "Edit Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = accName,
                        onValueChange = { accName = it },
                        label = { Text("Account name (e.g., HDFC, Cash)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("BANK", "CASH", "CARD", "UPI", "WALLET").forEach { t ->
                            GlassPill(text = t, selected = accType == t, onClick = { accType = t })
                        }
                    }
                    OutlinedTextField(
                        value = initBalText,
                        onValueChange = { initBalText = it },
                        label = { Text("Opening balance") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveAccount(editingAccount, accName, accType, initBalText.toDoubleOrNull() ?: 0.0)
                        creatingAccount = false
                        editingAccount = null
                    },
                    enabled = accName.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { creatingAccount = false; editingAccount = null }) { Text("Cancel") }
            }
        )
    }

    // Category Dialog
    if (creatingCategory) {
        var catName by remember { mutableStateOf("") }
        val colors = listOf(0xFF8B7CFFL, 0xFF5CA9FFL, 0xFF4FD1C5L, 0xFFFBBF24L, 0xFFF87171L, 0xFF34D399L)
        var pickedColor by remember { mutableLongStateOf(colors.first()) }

        AlertDialog(
            onDismissRequest = { creatingCategory = false },
            title = { Text("New ${categoryTabType.displayName} Category") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = catName,
                        onValueChange = { catName = it },
                        label = { Text("Category name") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        colors.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .padding(2.dp)
                            ) {
                                IconButton(onClick = { pickedColor = hex }, modifier = Modifier.fillMaxSize()) {}
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveCategory(catName, categoryTabType, pickedColor)
                        creatingCategory = false
                    },
                    enabled = catName.isNotBlank()
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { creatingCategory = false }) { Text("Cancel") }
            }
        )
    }

    // CSV Import Confirmation Dialog
    state.pendingCsvImport?.let { rows ->
        AlertDialog(
            onDismissRequest = viewModel::dismissCsvImportDialog,
            title = { Text("Import ${rows.size} Records from CSV?") },
            text = {
                Text("Accounts and categories from the CSV will be created automatically. Choose Append or Replace All.")
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { viewModel.confirmCsvImport(replaceExisting = false) }) {
                        Text("Append")
                    }
                    Button(
                        onClick = { viewModel.confirmCsvImport(replaceExisting = true) },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accentPurple)
                    ) {
                        Text("Replace All")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissCsvImportDialog) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SummaryMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalDayglassPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(DayglassRadii.md))
            .background(palette.glassHighlight)
            .padding(vertical = 8.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
        Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = accent, maxLines = 1)
    }
}

@Composable
private fun DonutChartSection(
    summaries: List<ExpenseCategorySummary>,
    totalAmount: String
) {
    val palette = LocalDayglassPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.md)
    ) {
        Box(modifier = Modifier.size(136.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                var startAngle = -90f
                val stroke = Stroke(width = 24.dp.toPx(), cap = StrokeCap.Butt)
                summaries.forEach { s ->
                    val sweep = (s.ratio * 360f).coerceAtLeast(2f)
                    drawArc(
                        color = Color(s.colorHex),
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = stroke
                    )
                    startAngle += sweep
                }
            }
            Text(
                text = totalAmount,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            summaries.take(5).forEach { s ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(s.colorHex)))
                    Text(
                        "${s.categoryName} (${(s.ratio * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary
                    )
                }
            }
        }
    }
}
