package com.bookverse.contacts.domain.call

import org.junit.Assert.assertEquals
import org.junit.Test

class CallBackgroundPolicyTest {
    private val preset = CallBackgroundChoice.Preset(CallBackgroundPreset.OCEAN)

    @Test
    fun contactBackgroundAlwaysWins() {
        val contactBackgrounds = listOf(
            ResolvedCallBackground("contact", null),
            ResolvedCallBackground<String>(null, CallBackgroundPreset.SUNSET),
        )

        contactBackgrounds.forEach { contact ->
            assertEquals(contact, CallBackgroundPolicy.resolve(contact, preset, "global"))
            assertEquals(contact, CallBackgroundPolicy.resolve(contact, CallBackgroundChoice.CustomImage, "global"))
            assertEquals(contact, CallBackgroundPolicy.resolve(contact, CallBackgroundChoice.None, null))
        }
    }

    @Test
    fun aSingleContactBackgroundCoversTheWholeCall() {
        assertEquals(
            ContactCallBackgrounds("incoming", "incoming"),
            CallBackgroundPolicy.forWholeCall(incoming = "incoming", inCall = null),
        )
        assertEquals(
            ContactCallBackgrounds("inCall", "inCall"),
            CallBackgroundPolicy.forWholeCall(incoming = null, inCall = "inCall"),
        )
        assertEquals(
            ContactCallBackgrounds("incoming", "inCall"),
            CallBackgroundPolicy.forWholeCall(incoming = "incoming", inCall = "inCall"),
        )
        assertEquals(
            ContactCallBackgrounds<String>(null, null),
            CallBackgroundPolicy.forWholeCall<String>(incoming = null, inCall = null),
        )
    }

    @Test
    fun globalChoiceCoversCallersWithoutTheirOwnBackground() {
        assertEquals(
            ResolvedCallBackground<String>(null, CallBackgroundPreset.OCEAN),
            CallBackgroundPolicy.resolve(null, preset, "global"),
        )
        assertEquals(
            ResolvedCallBackground("global", null),
            CallBackgroundPolicy.resolve(null, CallBackgroundChoice.CustomImage, "global"),
        )
    }

    @Test
    fun missingGlobalImageOrNoChoiceFallsBackToTheThemeBackdrop() {
        val none = ResolvedCallBackground<String>(null, null)

        assertEquals(none, CallBackgroundPolicy.resolve(null, CallBackgroundChoice.CustomImage, null))
        assertEquals(none, CallBackgroundPolicy.resolve(null, CallBackgroundChoice.None, "global"))
    }

    @Test
    fun storedValuesRoundTripAndUnknownOnesMeanNone() {
        val choices = CallBackgroundPreset.entries.map(CallBackgroundChoice::Preset) +
            CallBackgroundChoice.CustomImage + CallBackgroundChoice.None

        choices.forEach { choice ->
            assertEquals(choice, CallBackgroundChoice.fromStoredValue(choice.toStoredValue()))
        }
        assertEquals(CallBackgroundChoice.None, CallBackgroundChoice.fromStoredValue("preset:GONE"))
        assertEquals(CallBackgroundChoice.None, CallBackgroundChoice.fromStoredValue("whatever"))
    }
}
