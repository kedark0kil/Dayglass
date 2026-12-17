package com.dayglass.app.data.backup

import com.dayglass.app.data.local.entity.ExpenseEntity
import com.dayglass.app.data.model.PaymentMethod
import com.dayglass.app.data.model.TransactionType
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object ExpenseCsvManager {

    private const val HEADER = "id,title,amount,type,category,date,account,toAccount,notes"

    private val dateTimeFormatters = listOf(
        DateTimeFormatter.ofPattern("MMM dd, yyyy h:mm a", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("MMM dd, yyyy hh:mm a", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.ENGLISH)
    )

    private val dateOnlyFormatters = listOf(
        DateTimeFormatter.ISO_LOCAL_DATE,
        DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("MM/dd/yyyy", Locale.ENGLISH)
    )

    fun exportToCsv(expenses: List<ExpenseEntity>): String {
        val sb = StringBuilder()
        sb.appendLine(HEADER)
        expenses.forEach { expense ->
            val baseDate = LocalDate.ofEpochDay(expense.dateEpochDay)
            val dateStr = expense.timeMinutes?.let { mins ->
                val t = LocalTime.of((mins / 60).coerceIn(0, 23), (mins % 60).coerceIn(0, 59))
                String.format(Locale.US, "%s %02d:%02d", baseDate.toString(), t.hour, t.minute)
            } ?: baseDate.toString()
            val row = listOf(
                expense.id.toString(),
                escapeCsv(expense.title),
                String.format(Locale.US, "%.2f", expense.amount),
                escapeCsv(expense.transactionType),
                escapeCsv(expense.category),
                dateStr,
                escapeCsv(expense.accountName),
                escapeCsv(expense.toAccountName),
                escapeCsv(expense.notes)
            ).joinToString(",")
            sb.appendLine(row)
        }
        return sb.toString()
    }

    fun parseAndValidateCsv(rawCsv: String): Result<List<ExpenseEntity>> {
        val cleaned = rawCsv.removePrefix("\uFEFF").trim()
        if (cleaned.isBlank()) {
            return Result.failure(IllegalArgumentException("CSV file is empty."))
        }

        val rows = parseCsvRows(cleaned)
        if (rows.isEmpty()) {
            return Result.failure(IllegalArgumentException("CSV file contains no rows."))
        }

        val firstRow = rows.first().map { it.trim().lowercase() }
        val hasHeader = firstRow.contains("amount") ||
            firstRow.contains("title") ||
            firstRow.contains("time") ||
            firstRow.contains("date")

        val dataRows = if (hasHeader) rows.drop(1) else rows
        if (dataRows.isEmpty()) {
            return Result.failure(IllegalArgumentException("CSV file contains no expense entries."))
        }

        val colIndex = if (hasHeader) {
            firstRow.withIndex().associate { it.value to it.index }
        } else {
            emptyMap()
        }

        val now = System.currentTimeMillis()
        val parsed = mutableListOf<ExpenseEntity>()

        dataRows.forEachIndexed { idx, cols ->
            if (cols.all { it.isBlank() }) return@forEachIndexed
            val lineNum = if (hasHeader) idx + 2 else idx + 1

            val rawTitle: String
            val amountStr: String
            val typeStr: String
            val categoryStr: String
            val dateStr: String
            val accountStr: String
            val toAccountCol: String
            val rawNotes: String

            if (hasHeader) {
                rawTitle = cols.getOrNull(colIndex["title"] ?: -1)?.trim().orEmpty()
                amountStr = cols.getOrNull(colIndex["amount"] ?: -1)?.trim().orEmpty()
                typeStr = cols.getOrNull(colIndex["type"] ?: -1)?.trim().orEmpty()
                categoryStr = cols.getOrNull(colIndex["category"] ?: -1)?.trim().orEmpty()
                dateStr = cols.getOrNull(colIndex["date"] ?: colIndex["time"] ?: -1)?.trim().orEmpty()
                accountStr = cols.getOrNull(
                    colIndex["account"] ?: colIndex["paymentmethod"] ?: colIndex["payment_method"] ?: -1
                )?.trim().orEmpty()
                toAccountCol = cols.getOrNull(colIndex["toaccount"] ?: colIndex["to_account"] ?: -1)?.trim().orEmpty()
                rawNotes = cols.getOrNull(colIndex["notes"] ?: -1)?.trim().orEmpty()
            } else {
                val offset = if (cols.size >= 7 && cols[0].trim().toLongOrNull() != null) 1 else 0
                rawTitle = cols.getOrNull(offset)?.trim().orEmpty()
                amountStr = cols.getOrNull(offset + 1)?.trim().orEmpty()
                typeStr = ""
                categoryStr = cols.getOrNull(offset + 2)?.trim().orEmpty()
                dateStr = cols.getOrNull(offset + 3)?.trim().orEmpty()
                accountStr = cols.getOrNull(offset + 4)?.trim().orEmpty()
                toAccountCol = ""
                rawNotes = cols.getOrNull(offset + 5)?.trim().orEmpty()
            }

            val sanitizedAmount = amountStr.replace(",", "")
                .replace("₹", "")
                .replace("$", "")
                .replace("€", "")
                .replace("£", "")
                .trim()
            val amount = sanitizedAmount.toDoubleOrNull()
            if (amount == null || amount <= 0.0) {
                return Result.failure(IllegalArgumentException("Row $lineNum: invalid amount '$amountStr'."))
            }

            val (date, parsedTimeMinutes) = parseFlexibleDateTime(dateStr)
                ?: return Result.failure(
                    IllegalArgumentException("Row $lineNum: invalid date '$dateStr' (expected YYYY-MM-DD or MMM dd, yyyy h:mm a).")
                )

            if (hasHeader && colIndex.containsKey("title") && rawTitle.isBlank()) {
                return Result.failure(IllegalArgumentException("Row $lineNum: title cannot be blank."))
            }

            val txType = if (typeStr.isBlank()) TransactionType.EXPENSE else TransactionType.fromString(typeStr)
            val cleanCat = categoryStr.replace("-", "").trim()
            val preservedCategory = when {
                cleanCat.isNotBlank() -> cleanCat
                txType == TransactionType.TRANSFER -> "Transfer"
                else -> "Other"
            }

            // Parse "HDFC->SBI" transfer account notation
            val (sourceAccount, destAccount) = if (accountStr.contains("->")) {
                val parts = accountStr.split("->", limit = 2)
                parts[0].trim().ifBlank { "Cash" } to parts[1].trim()
            } else {
                accountStr.ifBlank { "Cash" } to toAccountCol
            }

            val payment = mapPaymentMethod(sourceAccount)

            val effectiveTitle = when {
                rawTitle.isNotBlank() -> rawTitle
                rawNotes.isNotBlank() -> rawNotes
                cleanCat.isNotBlank() -> preservedCategory
                txType == TransactionType.TRANSFER && destAccount.isNotBlank() -> "$sourceAccount → $destAccount"
                else -> "${txType.displayName} ($sourceAccount)"
            }

            parsed += ExpenseEntity(
                id = 0,
                title = effectiveTitle,
                amount = amount,
                transactionType = txType.name,
                category = preservedCategory,
                dateEpochDay = date.toEpochDay(),
                timeMinutes = parsedTimeMinutes,
                paymentMethod = payment.name,
                accountName = sourceAccount,
                toAccountName = destAccount,
                notes = rawNotes,
                createdAtMillis = now + idx
            )
        }

        if (parsed.isEmpty()) {
            return Result.failure(IllegalArgumentException("No valid expense rows found in CSV."))
        }
        return Result.success(parsed)
    }

    private fun parseFlexibleDateTime(raw: String): Pair<LocalDate, Int?>? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return LocalDate.now() to null

        for (fmt in dateOnlyFormatters) {
            runCatching { return LocalDate.parse(trimmed, fmt) to null }
        }
        for (fmt in dateTimeFormatters) {
            runCatching {
                val dt = LocalDateTime.parse(trimmed, fmt)
                return dt.toLocalDate() to (dt.hour * 60 + dt.minute)
            }
        }
        return null
    }

    private fun mapPaymentMethod(raw: String): PaymentMethod {
        val t = raw.trim()
        if (t.isBlank()) return PaymentMethod.CARD
        if (t.equals("cash", ignoreCase = true)) return PaymentMethod.CASH
        if (t.contains("upi", ignoreCase = true)) return PaymentMethod.UPI
        if (t.equals("hdfc", ignoreCase = true) || t.equals("sbi", ignoreCase = true) ||
            t.equals("icici", ignoreCase = true) || t.contains("bank", ignoreCase = true)
        ) {
            return PaymentMethod.BANK_TRANSFER
        }
        return PaymentMethod.fromString(t)
    }

    private fun escapeCsv(value: String): String {
        val neutralized = if (value.isNotEmpty() && value[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
            "'$value"
        } else {
            value
        }
        val needsQuotes = neutralized.contains(',') || neutralized.contains('"') || neutralized.contains('\n') || neutralized.contains('\r')
        return if (needsQuotes) {
            "\"${neutralized.replace("\"", "\"\"")}\""
        } else {
            neutralized
        }
    }

    private fun parseCsvRows(input: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var currentRow = mutableListOf<String>()
        val currentField = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < input.length) {
            val ch = input[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < input.length && input[i + 1] == '"') {
                        currentField.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    currentField.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(currentField.toString())
                        currentField.clear()
                    }
                    '\r' -> {
                        if (i + 1 < input.length && input[i + 1] == '\n') i++
                        currentRow.add(currentField.toString())
                        currentField.clear()
                        rows.add(currentRow)
                        currentRow = mutableListOf()
                    }
                    '\n' -> {
                        currentRow.add(currentField.toString())
                        currentField.clear()
                        rows.add(currentRow)
                        currentRow = mutableListOf()
                    }
                    else -> currentField.append(ch)
                }
            }
            i++
        }
        if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentField.toString())
            rows.add(currentRow)
        }
        return rows
    }
}
