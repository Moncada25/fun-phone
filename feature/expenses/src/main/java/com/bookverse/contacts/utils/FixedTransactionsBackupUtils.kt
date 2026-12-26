package com.bookverse.contacts.utils

import com.bookverse.contacts.data.expenses.ExpenseCsvRow
import com.bookverse.contacts.data.expenses.ExpenseType
import org.json.JSONException
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeParseException

object FixedTransactionsBackupUtils {
    fun readFixedTransactions(json: String): List<ExpenseCsvRow> {
        if (json.isBlank()) throw IllegalArgumentException("Import file is empty")
        val root = try {
            JSONObject(json)
        } catch (_: JSONException) {
            throw IllegalArgumentException("Invalid file format")
        }
        if (root.optString("type") != "fixed_transactions") {
            throw IllegalArgumentException("Invalid file format")
        }
        val transactionsArray = root.optJSONArray("transactions")
            ?: throw IllegalArgumentException("No transactions found in file")

        val rows = mutableListOf<ExpenseCsvRow>()
        for (i in 0 until transactionsArray.length()) {
            val obj = transactionsArray.optJSONObject(i) ?: continue
            val type = ExpenseType.entries.firstOrNull { it.name == obj.optString("type") } ?: continue
            val amount = obj.optDouble("amount", 0.0)
            if (amount <= 0.0 || amount.isNaN() || amount.isInfinite()) continue
            val date = try {
                LocalDate.parse(obj.optString("date", ""))
            } catch (_: DateTimeParseException) {
                LocalDate.now()
            }
            rows += ExpenseCsvRow(
                date = date,
                type = type,
                amount = amount,
                category = obj.optString("categoryName", "").trim(),
                note = if (obj.isNull("note")) null else obj.optString("note").takeIf { it.isNotBlank() },
                isFixed = true,
            )
        }
        if (rows.isEmpty()) throw IllegalArgumentException("No valid transactions found in file")
        return rows
    }
}
