package com.bookverse.contacts.data.expenses

import com.bookverse.contacts.utils.FixedTransactionsBackupUtils

object ExpenseImportReader {
    val MIME_TYPES = arrayOf(
        ExpenseCsv.MIME_TYPE,
        "text/comma-separated-values",
        "application/csv",
        "application/json",
        "text/plain",
        "application/octet-stream",
    )

    fun read(text: String): List<ExpenseCsvRow> {
        val content = text.removePrefix(ExpenseCsv.BYTE_ORDER_MARK)
        return if (content.trimStart().startsWith('{')) {
            FixedTransactionsBackupUtils.readFixedTransactions(content)
        } else {
            ExpenseCsv.read(text)
        }
    }
}
