package com.bookverse.contacts.service

import android.Manifest
import android.content.Context
import android.provider.CallLog
import com.bookverse.contacts.domain.call.PastCall
import com.bookverse.contacts.domain.contacts.BlockedNumberMatchPolicy
import com.bookverse.contacts.utils.PermissionUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal fun interface CallerHistorySource {
    suspend fun callsWith(number: String): List<PastCall>?
}

internal class CallLogCallerHistory(context: Context) : CallerHistorySource {
    private val appContext = context.applicationContext

    override suspend fun callsWith(number: String): List<PastCall>? = withContext(Dispatchers.IO) {
        if (!PermissionUtils.hasPermission(appContext, Manifest.permission.READ_CALL_LOG)) return@withContext null
        try {
            appContext.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                arrayOf(CallLog.Calls.NUMBER, CallLog.Calls.TYPE, CallLog.Calls.DATE),
                null,
                null,
                null,
            )?.use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        if (!BlockedNumberMatchPolicy.isSameSubscriber(number, cursor.getString(0))) continue
                        add(
                            PastCall(
                                outgoing = cursor.getInt(1) == CallLog.Calls.OUTGOING_TYPE,
                                startedAtMillis = cursor.getLong(2),
                            ),
                        )
                    }
                }
            }
        } catch (_: SecurityException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: IllegalStateException) {
            null
        }
    }
}
