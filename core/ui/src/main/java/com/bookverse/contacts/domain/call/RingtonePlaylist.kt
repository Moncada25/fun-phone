package com.bookverse.contacts.domain.call

import androidx.compose.runtime.Immutable
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlin.random.Random

@Immutable
sealed interface PlaylistRingtone {
    val key: String

    data class Included(val ringtone: IncludedRingtone) : PlaylistRingtone {
        override val key: String = "included:${ringtone.name}"
    }

    data class Own(val id: String, val name: String) : PlaylistRingtone {
        override val key: String = "own:$id"
    }
}

@Immutable
data class RingtonePlaylist(
    val included: Set<IncludedRingtone> = IncludedRingtone.entries.toSet(),
    val own: List<PlaylistRingtone.Own> = emptyList(),
) {
    val ringtones: List<PlaylistRingtone>
        get() = IncludedRingtone.entries.filter(included::contains).map(PlaylistRingtone::Included) + own
}

@Immutable
data class CallRingtoneSettings(
    val random: Boolean = false,
    val fixed: ContactRingtone = ContactRingtone.Default,
    val playlist: RingtonePlaylist = RingtonePlaylist(),
)

data class CallRingtone(
    val chosen: ContactRingtone = ContactRingtone.Default,
    val random: PlaylistRingtone? = null,
)

object RingtonePlaylistPolicy {
    const val MAX_OWN_RINGTONES = 20

    private const val ID_FIELD = "id"
    private const val NAME_FIELD = "name"
    private val validId = Regex("[A-Za-z0-9-]+")

    fun forCall(
        settings: CallRingtoneSettings,
        contactRingtone: ContactRingtone,
        lastPlayedKey: String?,
        random: Random = Random.Default,
    ): CallRingtone = when {
        contactRingtone != ContactRingtone.Default -> CallRingtone(contactRingtone)
        settings.random -> CallRingtone(random = next(settings.playlist, lastPlayedKey, random))
        else -> CallRingtone(settings.fixed)
    }

    private fun next(playlist: RingtonePlaylist, lastPlayedKey: String?, random: Random): PlaylistRingtone? {
        val ringtones = playlist.ringtones
        return ringtones.filter { it.key != lastPlayedKey }.ifEmpty { ringtones }.randomOrNull(random)
    }

    fun remainingSlots(own: List<PlaylistRingtone.Own>): Int = (MAX_OWN_RINGTONES - own.size).coerceAtLeast(0)

    fun nameFromFile(fileName: String?): String? =
        fileName?.trim()?.let { it.substringBeforeLast('.').ifBlank { it } }?.takeIf(String::isNotBlank)

    fun encodeIncluded(included: Set<IncludedRingtone>): Set<String> = included.map { it.name }.toSet()

    fun decodeIncluded(stored: Set<String>?): Set<IncludedRingtone> =
        if (stored == null) {
            IncludedRingtone.entries.toSet()
        } else {
            IncludedRingtone.entries.filter { it.name in stored }.toSet()
        }

    fun encodeOwn(own: List<PlaylistRingtone.Own>): String = JsonArray().apply {
        own.forEach { ringtone ->
            add(
                JsonObject().apply {
                    addProperty(ID_FIELD, ringtone.id)
                    addProperty(NAME_FIELD, ringtone.name)
                },
            )
        }
    }.toString()

    fun decodeOwn(stored: String?): List<PlaylistRingtone.Own> {
        if (stored.isNullOrBlank()) return emptyList()
        return runCatching {
            JsonParser.parseString(stored).asJsonArray.mapNotNull { element ->
                runCatching {
                    val ringtone = element.asJsonObject
                    PlaylistRingtone.Own(ringtone[ID_FIELD].asString, ringtone[NAME_FIELD].asString)
                }.getOrNull()?.takeIf { validId.matches(it.id) }
            }
        }.getOrDefault(emptyList()).distinctBy { it.id }.take(MAX_OWN_RINGTONES)
    }
}
