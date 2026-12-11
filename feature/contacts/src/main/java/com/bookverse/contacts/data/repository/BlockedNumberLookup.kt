package com.bookverse.contacts.data.repository

import android.content.Context
import android.provider.BlockedNumberContract
import com.bookverse.contacts.domain.contacts.BlockedNumberMatchPolicy

object BlockedNumberLookup {
    fun isBlocked(context: Context, number: String): Boolean = try {
        if (number.isBlank() || !BlockedNumberContract.canCurrentUserBlockNumbers(context)) {
            false
        } else {
            context.contentResolver.query(
                BlockedNumberContract.BlockedNumbers.CONTENT_URI,
                arrayOf(
                    BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER,
                    BlockedNumberContract.BlockedNumbers.COLUMN_E164_NUMBER,
                ),
                null,
                null,
                null,
            )?.use { cursor ->
                var matched = false
                while (!matched && cursor.moveToNext()) {
                    matched = BlockedNumberMatchPolicy.isSameSubscriber(number, cursor.getString(0)) ||
                        BlockedNumberMatchPolicy.isSameSubscriber(number, cursor.getString(1))
                }
                matched
            } ?: false
        }
    } catch (_: SecurityException) {
        false
    } catch (_: UnsupportedOperationException) {
        false
    } catch (_: IllegalArgumentException) {
        false
    } catch (_: IllegalStateException) {
        false
    }
}
