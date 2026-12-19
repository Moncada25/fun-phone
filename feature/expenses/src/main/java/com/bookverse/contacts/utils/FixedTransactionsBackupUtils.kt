package com.bookverse.contacts.utils

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import com.bookverse.contacts.data.expenses.ExpenseCsvRow
import com.bookverse.contacts.data.expenses.ExpenseTransaction
import com.bookverse.contacts.data.expenses.ExpenseType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.Date
import java.util.Locale

object FixedTransactionsBackupUtils {

    data class ExportSummary(val count: Int)

    @SuppressLint("ConstantLocale")
    private val readableDateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT)

    suspend fun exportFixedTransactions(
        context: Context,
        transactions: List<ExpenseTransaction>,
        uri: Uri
    ): ExportSummary = withContext(Dispatchers.IO) {
        val fixed = transactions.filter { it.isFixed }
        val transactionsArray = JSONArray()
        fixed.forEach { tx ->
            transactionsArray.put(JSONObject().apply {
                put("type", tx.type.name)
                put("amount", tx.amount)
                put("categoryId", tx.categoryId ?: JSONObject.NULL)
                put("categoryName", tx.categoryName)
                put("categoryColor", tx.categoryColor)
                put("date", tx.date.toString())
                put("note", tx.note ?: JSONObject.NULL)
                put("isFixed", tx.isFixed)
            })
        }

        val root = JSONObject().apply {
            put("type", "fixed_transactions")
            put("version", 1)
            put("generatedAt", readableDateFormat.format(Date()))
            put("transactions", transactionsArray)
        }

        val outputStream = context.contentResolver.openOutputStream(uri, "w")
            ?: context.contentResolver.openOutputStream(uri)
            ?: throw java.io.IOException("Unable to open output stream")

        outputStream.use { stream ->
            stream.write(root.toString(2).toByteArray(Charsets.UTF_8))
        }

        ExportSummary(fixed.size)
    }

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
