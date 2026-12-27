package com.bookverse.contacts.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import com.bookverse.contacts.data.model.ContactPhone
import com.bookverse.contacts.data.repository.InCallBackgroundChange
import com.bookverse.contacts.data.repository.IncomingCallBackgroundChange
import com.bookverse.contacts.domain.call.CallBackgroundPreset
import com.bookverse.contacts.settings.Country

private const val BACKGROUND_UNCHANGED = "unchanged"
private const val BACKGROUND_REMOVE = "remove"
private const val BACKGROUND_REPLACE = "replace"
private const val BACKGROUND_PRESET = "preset"
private const val COUNTRY_FIELD_COUNT = 4

internal data class ContactFormSnapshot(
    val name: String,
    val email: String,
    val company: String,
    val notes: String,
    val phones: List<ContactPhone>,
    val photoUri: String?,
    val birthday: Long?,
    val socialNetworks: List<String>,
    val ringtoneUri: String?,
    val pendingTagIds: Set<Long>,
    val backgroundsChanged: Boolean,
)

internal fun contactFormHasChanges(
    initial: ContactFormSnapshot,
    current: ContactFormSnapshot,
): Boolean = initial.withoutBlankPhones() != current.withoutBlankPhones()

private fun ContactFormSnapshot.withoutBlankPhones(): ContactFormSnapshot =
    copy(phones = phones.filter { it.number.isNotBlank() })

internal val ContactPhonesDraftSaver: Saver<List<ContactPhone>, Any> = Saver<List<ContactPhone>, Any>(
    save = { phones -> ArrayList(phones) },
    restore = { saved -> (saved as? List<*>)?.filterIsInstance<ContactPhone>() },
)

internal val CountryDraftSaver: Saver<Country?, Any> = listSaver<Country?, String>(
    save = { country ->
        if (country == null) {
            emptyList()
        } else {
            listOf(country.name, country.code, country.flag, country.countryCode)
        }
    },
    restore = { saved ->
        if (saved.size < COUNTRY_FIELD_COUNT) {
            null
        } else {
            Country(name = saved[0], code = saved[1], flag = saved[2], countryCode = saved[3])
        }
    },
)

internal val StringListDraftSaver: Saver<List<String>, Any> = listSaver<List<String>, String>(
    save = { values -> values.toList() },
    restore = { saved -> saved.toList() },
)

internal val TagIdsDraftSaver: Saver<Set<Long>, Any> = listSaver<Set<Long>, Long>(
    save = { ids -> ids.toList() },
    restore = { saved -> saved.toSet() },
)

internal val IncomingCallBackgroundChangeSaver: Saver<IncomingCallBackgroundChange, Any> =
    listSaver<IncomingCallBackgroundChange, String>(
    save = { change ->
        when (change) {
            IncomingCallBackgroundChange.Unchanged -> listOf(BACKGROUND_UNCHANGED)
            IncomingCallBackgroundChange.Remove -> listOf(BACKGROUND_REMOVE)
            is IncomingCallBackgroundChange.Replace -> listOf(BACKGROUND_REPLACE, change.sourceUri.toString())
            is IncomingCallBackgroundChange.UsePreset -> listOf(BACKGROUND_PRESET, change.preset.name)
        }
    },
    restore = { saved ->
        when (saved.firstOrNull()) {
            BACKGROUND_REMOVE -> IncomingCallBackgroundChange.Remove
            BACKGROUND_REPLACE ->
                saved.getOrNull(1)?.let { IncomingCallBackgroundChange.Replace(Uri.parse(it)) }
                    ?: IncomingCallBackgroundChange.Unchanged
            BACKGROUND_PRESET ->
                CallBackgroundPreset.entries.firstOrNull { it.name == saved.getOrNull(1) }
                    ?.let(IncomingCallBackgroundChange::UsePreset)
                    ?: IncomingCallBackgroundChange.Unchanged
            else -> IncomingCallBackgroundChange.Unchanged
        }
    },
)

internal val InCallBackgroundChangeSaver: Saver<InCallBackgroundChange, Any> =
    listSaver<InCallBackgroundChange, String>(
    save = { change ->
        when (change) {
            InCallBackgroundChange.Unchanged -> listOf(BACKGROUND_UNCHANGED)
            InCallBackgroundChange.Remove -> listOf(BACKGROUND_REMOVE)
            is InCallBackgroundChange.Replace -> listOf(BACKGROUND_REPLACE, change.sourceUri.toString())
            is InCallBackgroundChange.UsePreset -> listOf(BACKGROUND_PRESET, change.preset.name)
        }
    },
    restore = { saved ->
        when (saved.firstOrNull()) {
            BACKGROUND_REMOVE -> InCallBackgroundChange.Remove
            BACKGROUND_REPLACE ->
                saved.getOrNull(1)?.let { InCallBackgroundChange.Replace(Uri.parse(it)) }
                    ?: InCallBackgroundChange.Unchanged
            BACKGROUND_PRESET ->
                CallBackgroundPreset.entries.firstOrNull { it.name == saved.getOrNull(1) }
                    ?.let(InCallBackgroundChange::UsePreset)
                    ?: InCallBackgroundChange.Unchanged
            else -> InCallBackgroundChange.Unchanged
        }
    },
)

internal fun Context.isActivityChangingConfigurations(): Boolean {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current.isChangingConfigurations
        current = current.baseContext
    }
    return false
}
