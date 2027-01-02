package com.bookverse.contacts.ui.screens.history

import android.content.Context
import android.provider.CallLog
import com.bookverse.contacts.data.model.RecentType
import com.bookverse.contacts.service.PhoneAccountDirectory
import com.bookverse.contacts.utils.PermissionUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AndroidCallLogSource(context: Context) : CallLogSource {
    private val appContext = context.applicationContext

    override fun canRead(): Boolean = PermissionUtils.hasCallLogPermission(appContext)

    override suspend fun page(limit: Int, olderThan: Long?): List<CallLogEntry> = withContext(Dispatchers.IO) {
        val queryUri = CallLog.Calls.CONTENT_URI.buildUpon()
            .appendQueryParameter(CallLog.Calls.LIMIT_PARAM_KEY, limit.toString())
            .build()
        val selection = olderThan?.let { "${CallLog.Calls.DATE} < ?" }
        val selectionArgs = olderThan?.let { arrayOf(it.toString()) }
        val simLabels = PhoneAccountDirectory.simLabels(appContext)
        val entries = mutableListOf<CallLogEntry>()
        appContext.contentResolver.query(
            queryUri,
            PROJECTION,
            selection,
            selectionArgs,
            "${CallLog.Calls.DATE} DESC",
        )?.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(CallLog.Calls._ID)
            val numberIndex = cursor.getColumnIndexOrThrow(CallLog.Calls.NUMBER)
            val dateIndex = cursor.getColumnIndexOrThrow(CallLog.Calls.DATE)
            val durationIndex = cursor.getColumnIndexOrThrow(CallLog.Calls.DURATION)
            val typeIndex = cursor.getColumnIndexOrThrow(CallLog.Calls.TYPE)
            val blockReasonIndex = cursor.getColumnIndexOrThrow(CallLog.Calls.BLOCK_REASON)
            val accountComponentIndex = cursor.getColumnIndexOrThrow(CallLog.Calls.PHONE_ACCOUNT_COMPONENT_NAME)
            val accountIdIndex = cursor.getColumnIndexOrThrow(CallLog.Calls.PHONE_ACCOUNT_ID)
            while (cursor.moveToNext()) {
                entries += CallLogEntry(
                    id = cursor.getLong(idIndex),
                    number = cursor.getString(numberIndex),
                    date = cursor.getLong(dateIndex),
                    duration = cursor.getLong(durationIndex),
                    type = recentTypeForCallLogType(cursor.getInt(typeIndex)),
                    systemReason = systemScreeningReason(cursor.getInt(blockReasonIndex)),
                    simLabel = PhoneAccountDirectory
                        .accountId(cursor.getString(accountComponentIndex), cursor.getString(accountIdIndex))
                        ?.let(simLabels::get),
                )
            }
        }
        entries
    }

    override suspend fun delete(ids: List<Long>) {
        withContext(Dispatchers.IO) {
            ids.forEach { id ->
                appContext.contentResolver.delete(CallLog.Calls.CONTENT_URI, "_id=?", arrayOf(id.toString()))
            }
        }
    }

    private companion object {
        val PROJECTION = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.NUMBER,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION,
            CallLog.Calls.TYPE,
            CallLog.Calls.BLOCK_REASON,
            CallLog.Calls.PHONE_ACCOUNT_COMPONENT_NAME,
            CallLog.Calls.PHONE_ACCOUNT_ID,
        )
    }
}

internal fun recentTypeForCallLogType(type: Int): RecentType = when (type) {
    CallLog.Calls.INCOMING_TYPE -> RecentType.CALL_RECEIVED
    CallLog.Calls.OUTGOING_TYPE -> RecentType.CALL_SENT
    CallLog.Calls.MISSED_TYPE -> RecentType.CALL_MISSED
    CallLog.Calls.REJECTED_TYPE -> RecentType.CALL_REJECTED
    CallLog.Calls.BLOCKED_TYPE -> RecentType.CALL_BLOCKED
    else -> RecentType.CALL_UNKNOWN
}
