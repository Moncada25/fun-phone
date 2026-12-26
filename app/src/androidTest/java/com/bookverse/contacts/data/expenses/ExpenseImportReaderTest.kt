package com.bookverse.contacts.data.expenses

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ExpenseImportReaderTest {
    private val rent = ExpenseCsvRow(
        date = LocalDate.of(2026, 9, 1),
        type = ExpenseType.EXPENSE,
        amount = 950.5,
        category = "Home",
        note = "Rent",
        isFixed = true,
    )

    @Test
    fun recurringBackupsFromEarlierVersionsAreStillReadable() {
        assertEquals(listOf(rent), ExpenseImportReader.read(BACKUP))
        assertEquals(listOf(rent), ExpenseImportReader.read(ExpenseCsv.BYTE_ORDER_MARK + "\n" + BACKUP))
    }

    @Test
    fun csvFilesKeepTheRecurringFlag() {
        val csv = "Date,Type,Amount,Currency,Category,Note,Recurring\r\n" +
            "2026-09-01,EXPENSE,950.5,USD,Home,Rent,true\r\n" +
            "2026-09-02,INCOME,20,USD,Gift,,false\r\n"

        val rows = ExpenseImportReader.read(csv)

        assertEquals(rent, rows.first())
        assertEquals(listOf(true, false), rows.map { it.isFixed })
    }

    @Test
    fun otherJsonFilesAreRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            ExpenseImportReader.read("""{"type":"notes","transactions":[]}""")
        }
        assertThrows(IllegalArgumentException::class.java) {
            ExpenseImportReader.read("{not json")
        }
    }

    private companion object {
        const val BACKUP = """{
          "type": "fixed_transactions",
          "version": 1,
          "generatedAt": "2026-09-10 08:00:00",
          "transactions": [
            {
              "type": "EXPENSE",
              "amount": 950.5,
              "categoryId": 4,
              "categoryName": "Home",
              "categoryColor": "#FF7043",
              "date": "2026-09-01",
              "note": "Rent",
              "isFixed": true
            }
          ]
        }"""
    }
}
