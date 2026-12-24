package com.bookverse.contacts.settings

import android.content.Context
import android.provider.Settings

object SystemDialTones {
    fun areEnabled(context: Context): Boolean =
        Settings.System.getInt(context.contentResolver, Settings.System.DTMF_TONE_WHEN_DIALING, 1) == 1
}
