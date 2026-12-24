package com.bookverse.contacts.domain.call

enum class CallBackgroundPreset(val colors: List<Long>) {
    BLACK(listOf(0xFF000000, 0xFF000000)),
    AURORA(listOf(0xFF1D2B64, 0xFF5B2A86, 0xFF0F6E7A)),
    SUNSET(listOf(0xFF4A1942, 0xFFB5324B, 0xFFA8451F)),
    OCEAN(listOf(0xFF0B1F3A, 0xFF14508A, 0xFF0E7C86)),
    FOREST(listOf(0xFF0F2A1D, 0xFF1E5B3A, 0xFF3E7C3A)),
    MIDNIGHT(listOf(0xFF0B0B14, 0xFF1B1B3A, 0xFF3A2A5E)),
    EMBER(listOf(0xFF2A0F0F, 0xFF7A1F1F, 0xFFA8451F)),
}

sealed interface CallBackgroundChoice {
    data object None : CallBackgroundChoice

    data class Preset(val preset: CallBackgroundPreset) : CallBackgroundChoice

    data object CustomImage : CallBackgroundChoice

    fun toStoredValue(): String? = when (this) {
        None -> null
        is Preset -> PRESET_PREFIX + preset.name
        CustomImage -> IMAGE_VALUE
    }

    companion object {
        private const val PRESET_PREFIX = "preset:"
        private const val IMAGE_VALUE = "image"

        fun fromStoredValue(stored: String?): CallBackgroundChoice = when {
            stored == IMAGE_VALUE -> CustomImage
            stored != null && stored.startsWith(PRESET_PREFIX) ->
                CallBackgroundPreset.entries
                    .firstOrNull { it.name == stored.removePrefix(PRESET_PREFIX) }
                    ?.let(::Preset)
                    ?: None
            else -> None
        }
    }
}

data class ResolvedCallBackground<T>(
    val image: T?,
    val preset: CallBackgroundPreset?,
)

object CallBackgroundPolicy {
    fun <T> resolve(
        contactImage: T?,
        choice: CallBackgroundChoice,
        globalImage: T?,
    ): ResolvedCallBackground<T> = when {
        contactImage != null -> ResolvedCallBackground(contactImage, null)
        choice is CallBackgroundChoice.Preset -> ResolvedCallBackground(null, choice.preset)
        choice == CallBackgroundChoice.CustomImage && globalImage != null ->
            ResolvedCallBackground(globalImage, null)
        else -> ResolvedCallBackground(null, null)
    }
}
