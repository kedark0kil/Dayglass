package com.dayglass.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("dateEpochDay"), Index("goalId")]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Double,
    val transactionType: String = "EXPENSE",
    val category: String = "Other",
    val dateEpochDay: Long,
    val timeMinutes: Int? = null,
    val paymentMethod: String = "CARD",
    val accountName: String = "Cash",
    val toAccountName: String = "",
    val notes: String = "",
    val goalId: Long? = null,
    val createdAtMillis: Long
)

@Entity(
    tableName = "accounts",
    indices = [Index(value = ["name"], unique = true)]
)
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val accountType: String = "BANK", // CASH, BANK, CARD, UPI, WALLET
    val initialBalance: Double = 0.0,
    val createdAtMillis: Long
)

@Entity(
    tableName = "budgets",
    indices = [Index(value = ["categoryName", "yearMonth"], unique = true)]
)
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryName: String,
    val monthlyLimit: Double,
    val yearMonth: String, // e.g., "2026-12"
    val createdAtMillis: Long
)

@Entity(
    tableName = "finance_categories",
    indices = [Index(value = ["name", "transactionType"], unique = true)]
)
data class FinanceCategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val transactionType: String = "EXPENSE", // EXPENSE or INCOME
    val colorHex: Long = 0xFF8B7CFF,
    val createdAtMillis: Long
)
