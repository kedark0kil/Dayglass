package com.dayglass.app.data.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter

enum class GoalCategory(val displayName: String) {
    CAREER("Career"),
    LEARNING("Learning"),
    PERSONAL("Personal"),
    HEALTH_AND_FITNESS("Health & Fitness"),
    FINANCE("Finance"),
    BUSINESS("Business"),
    OTHER("Other")
}

enum class GoalStatus(val displayName: String) {
    ACTIVE("Active"),
    UPCOMING("Upcoming"),
    COMPLETED("Completed"),
    ARCHIVED("Archived")
}

enum class Priority(val displayName: String, val weight: Int) {
    HIGH("High", 3),
    MEDIUM("Medium", 2),
    LOW("Low", 1)
}

enum class IdeaCategory(val displayName: String) {
    BUSINESS_IDEAS("Business ideas"),
    TECHNICAL_IDEAS("Technical ideas"),
    PERSONAL_IDEAS("Personal ideas"),
    LEARNING("Learning"),
    PROJECTS("Projects"),
    MISCELLANEOUS("Miscellaneous")
}

enum class TransactionType(val displayName: String) {
    EXPENSE("Expense"),
    INCOME("Income"),
    TRANSFER("Transfer");

    companion object {
        fun fromString(raw: String): TransactionType {
            val v = raw.trim().lowercase()
            return when {
                v.contains("income") || v.startsWith("(+)") -> INCOME
                v.contains("transfer") || v.startsWith("(*)") -> TRANSFER
                else -> EXPENSE
            }
        }
    }
}

enum class ExpenseCategory(val displayName: String) {
    FOOD("Food & Dining"),
    TRANSPORT("Transport"),
    BILLS("Bills & Utilities"),
    SHOPPING("Shopping"),
    HEALTH("Health"),
    ENTERTAINMENT("Entertainment"),
    EDUCATION("Education"),
    OTHER("Other");

    companion object {
        fun fromString(raw: String): ExpenseCategory {
            val t = raw.trim()
            val normalized = t.uppercase().replace(" ", "_").replace("&", "AND")
            entries.firstOrNull {
                it.name == normalized || it.displayName.equals(t, ignoreCase = true)
            }?.let { return it }

            return when (t.lowercase()) {
                "food", "dining", "groceries" -> FOOD
                "transportation", "car/bike", "travel", "fuel", "commute" -> TRANSPORT
                "bills", "utilities", "rent", "recharge" -> BILLS
                "medical", "healthcare" -> HEALTH
                "movies", "games" -> ENTERTAINMENT
                "books", "courses" -> EDUCATION
                else -> OTHER
            }
        }
    }
}

enum class PaymentMethod(val displayName: String) {
    CASH("Cash"),
    CARD("Card"),
    UPI("UPI"),
    BANK_TRANSFER("Bank Transfer"),
    OTHER("Other");

    companion object {
        fun fromString(raw: String): PaymentMethod {
            val normalized = raw.trim().uppercase().replace(" ", "_")
            return entries.firstOrNull {
                it.name == normalized || it.displayName.equals(raw.trim(), ignoreCase = true)
            } ?: OTHER
        }
    }
}

enum class ReminderTargetType {
    TASK,
    EVENT,
    GOAL,
    HABIT
}

enum class ThemeMode(val displayName: String) {
    SYSTEM("System default"),
    DARK("Dark"),
    LIGHT("Light")
}

enum class UiStyle(val displayName: String) {
    NEUMORPHISM("Neumorphism"),
    LIQUID_GLASS("Liquid Glass")
}

enum class WeekStartDay(val displayName: String, val dayOfWeek: DayOfWeek) {
    MONDAY("Monday", DayOfWeek.MONDAY),
    SUNDAY("Sunday", DayOfWeek.SUNDAY)
}

enum class DateFormatOption(val displayName: String, val pattern: String) {
    MMM_D_YYYY("Dec 8, 2026", "MMM d, yyyy"),
    DD_MM_YYYY("08/12/2026", "dd/MM/yyyy"),
    YYYY_MM_DD("2026-12-08", "yyyy-MM-dd");

    fun format(date: LocalDate): String = date.format(DateTimeFormatter.ofPattern(pattern))
}

enum class ComingUpFilter(val displayName: String) {
    TODAY("Today"),
    TOMORROW("Tomorrow"),
    THIS_WEEK("This week"),
    LATER("Later")
}
