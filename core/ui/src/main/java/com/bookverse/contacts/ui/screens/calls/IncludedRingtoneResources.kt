package com.bookverse.contacts.ui.screens.calls

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.annotation.RawRes
import androidx.annotation.StringRes
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.domain.call.IncludedRingtone
import com.bookverse.contacts.domain.call.PlaylistRingtone
import com.bookverse.contacts.settings.OwnRingtoneStore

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

fun PlaylistRingtone.playbackUri(context: Context): Uri = when (this) {
    is PlaylistRingtone.Included -> ringtone.playbackUri(context.packageName)
    is PlaylistRingtone.Own -> OwnRingtoneStore(context).uri(this)
}

@get:StringRes
val IncludedRingtone.labelRes: Int
    get() = when (this) {
        IncludedRingtone.DAWN -> R.string.contact_ringtone_dawn
        IncludedRingtone.FOREST -> R.string.contact_ringtone_forest
        IncludedRingtone.CRYSTAL -> R.string.contact_ringtone_crystal
        IncludedRingtone.NEON -> R.string.contact_ringtone_neon
        IncludedRingtone.BREEZE -> R.string.contact_ringtone_breeze
        IncludedRingtone.CLASSIC -> R.string.contact_ringtone_classic
        IncludedRingtone.PULSE -> R.string.contact_ringtone_pulse
        IncludedRingtone.FIESTA -> R.string.contact_ringtone_fiesta
    }

@get:StringRes
val IncludedRingtone.descriptionRes: Int
    get() = when (this) {
        IncludedRingtone.DAWN -> R.string.contact_ringtone_dawn_description
        IncludedRingtone.FOREST -> R.string.contact_ringtone_forest_description
        IncludedRingtone.CRYSTAL -> R.string.contact_ringtone_crystal_description
        IncludedRingtone.NEON -> R.string.contact_ringtone_neon_description
        IncludedRingtone.BREEZE -> R.string.contact_ringtone_breeze_description
        IncludedRingtone.CLASSIC -> R.string.contact_ringtone_classic_description
        IncludedRingtone.PULSE -> R.string.contact_ringtone_pulse_description
        IncludedRingtone.FIESTA -> R.string.contact_ringtone_fiesta_description
    }
