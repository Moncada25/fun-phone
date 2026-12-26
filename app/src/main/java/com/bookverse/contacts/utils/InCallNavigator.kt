package com.bookverse.contacts.utils

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import com.bookverse.contacts.MainActivity
import com.bookverse.contacts.ui.navigation.isCallSurfaceRequestFresh

object InCallNavigator {
    @Volatile
    private var requestedAtElapsedMs: Long? = null

    fun open(context: Context, number: String) {
        if (!AppVisibility.isForeground && context !is MainActivity) return
        requestedAtElapsedMs = SystemClock.elapsedRealtime()
        val intent = Intent(context, MainActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        intent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        intent.putExtra("open_incall", true)
        intent.putExtra("incall_number", number)
        context.startActivity(intent)
    }

    fun wasRequestedRecently(): Boolean =
        isCallSurfaceRequestFresh(requestedAtElapsedMs, SystemClock.elapsedRealtime())
}
