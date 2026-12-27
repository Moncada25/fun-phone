package com.bookverse.contacts.ui.screens.calls

import android.content.ContentResolver
import android.net.Uri
import androidx.annotation.RawRes
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.domain.call.IncludedRingtone

@get:RawRes
val IncludedRingtone.soundRes: Int
    get() = when (this) {
        IncludedRingtone.DAWN -> R.raw.ringtone_dawn
        IncludedRingtone.FOREST -> R.raw.ringtone_forest
        IncludedRingtone.CRYSTAL -> R.raw.ringtone_crystal
        IncludedRingtone.NEON -> R.raw.ringtone_neon
        IncludedRingtone.BREEZE -> R.raw.ringtone_breeze
        IncludedRingtone.CLASSIC -> R.raw.ringtone_classic
        IncludedRingtone.PULSE -> R.raw.ringtone_pulse
        IncludedRingtone.FIESTA -> R.raw.ringtone_fiesta
    }

fun IncludedRingtone.playbackUri(packageName: String): Uri = Uri.Builder()
    .scheme(ContentResolver.SCHEME_ANDROID_RESOURCE)
    .authority(packageName)
    .appendPath(soundRes.toString())
    .build()
