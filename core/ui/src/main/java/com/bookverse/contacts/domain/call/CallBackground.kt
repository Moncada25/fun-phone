package com.bookverse.contacts.domain.call

enum class CallBackgroundGroup { COLOR, SCENE }

enum class CallBackgroundPreset(val group: CallBackgroundGroup) {
    BLACK(CallBackgroundGroup.COLOR),
    AURORA(CallBackgroundGroup.COLOR),
    SUNSET(CallBackgroundGroup.COLOR),
    OCEAN(CallBackgroundGroup.COLOR),
    FOREST(CallBackgroundGroup.COLOR),
    MIDNIGHT(CallBackgroundGroup.COLOR),
    EMBER(CallBackgroundGroup.COLOR),
    GRAPHITE(CallBackgroundGroup.COLOR),
    STEEL(CallBackgroundGroup.COLOR),
    PLUM(CallBackgroundGroup.COLOR),
    BRONZE(CallBackgroundGroup.COLOR),
    ROSE(CallBackgroundGroup.COLOR),
    LAGOON(CallBackgroundGroup.COLOR),
    DUNES(CallBackgroundGroup.SCENE),
    PEAKS(CallBackgroundGroup.SCENE),
    STARRY(CallBackgroundGroup.SCENE),
    WAVES(CallBackgroundGroup.SCENE),
    CONTOUR(CallBackgroundGroup.SCENE),
    ;

    val art: CallBackgroundArt by lazy { callBackgroundArt(this) }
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

data class ContactCallBackgrounds<T>(val incoming: T?, val inCall: T?)

object CallBackgroundPolicy {
    fun <T> forWholeCall(incoming: T?, inCall: T?): ContactCallBackgrounds<T> =
        ContactCallBackgrounds(incoming = incoming ?: inCall, inCall = inCall ?: incoming)

    fun <T> resolve(
        contactBackground: ResolvedCallBackground<T>?,
        choice: CallBackgroundChoice,
        globalImage: T?,
    ): ResolvedCallBackground<T> = when {
        contactBackground != null -> contactBackground
        choice is CallBackgroundChoice.Preset -> ResolvedCallBackground(null, choice.preset)
        choice == CallBackgroundChoice.CustomImage && globalImage != null ->
            ResolvedCallBackground(globalImage, null)
        else -> ResolvedCallBackground(null, null)
    }
}
