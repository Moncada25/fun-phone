package com.bookverse.contacts.domain.call

import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CallBackgroundPolicyTest {
    private val preset = CallBackgroundChoice.Preset(CallBackgroundPreset.OCEAN)

    @Test
    fun contactBackgroundAlwaysWins() {
        assertEquals(
            ResolvedCallBackground("contact", null),
            CallBackgroundPolicy.resolve("contact", preset, "global"),
        )
        assertEquals(
            ResolvedCallBackground("contact", null),
            CallBackgroundPolicy.resolve("contact", CallBackgroundChoice.CustomImage, "global"),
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

    @Test
    fun blackPresetIsPureBlack() {
        assertEquals(setOf(0xFF000000), CallBackgroundPreset.BLACK.colors.toSet())
    }

    @Test
    fun everyPresetColorKeepsWhiteTextReadable() {
        CallBackgroundPreset.entries.forEach { preset ->
            preset.colors.forEach { color ->
                val contrast = 1.05 / (luminance(color) + 0.05)
                assertTrue("$preset ${color.toString(16)} has contrast $contrast", contrast >= 4.5)
            }
        }
    }

    private fun luminance(argb: Long): Double {
        fun channel(shift: Int): Double {
            val value = ((argb shr shift) and 0xFF) / 255.0
            return if (value <= 0.03928) value / 12.92 else ((value + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }
}
