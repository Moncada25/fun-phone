package com.bookverse.contacts.ui.screens.calls

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.bookverse.contacts.domain.call.CallBackgroundGroup
import com.bookverse.contacts.domain.call.CallBackgroundPreset
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CallBackgroundArtworkTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun colorsAreDrawnAcrossTheCallScreen() = assertDrawn(CallBackgroundGroup.COLOR)

    @Test
    fun scenesAreDrawnAcrossTheCallScreen() = assertDrawn(CallBackgroundGroup.SCENE)

    private fun assertDrawn(group: CallBackgroundGroup) {
        val presets = CallBackgroundPreset.entries.filter { it.group == group && it != CallBackgroundPreset.BLACK }
        var preset by mutableStateOf(presets.first())
        rule.setContent {
            CallBackgroundArtwork(preset = preset, modifier = Modifier.fillMaxSize().testTag(ARTWORK_TAG))
        }

        presets.forEach { current ->
            rule.runOnIdle { preset = current }
            val pixels = rule.onNodeWithTag(ARTWORK_TAG).captureToImage().toPixelMap()
            assertTrue("$current was drawn blank", pixels.luminances().distinct().size > 1)
        }
    }

    private fun PixelMap.luminances(): List<Float> =
        (0 until SAMPLES).map { step -> this[width / 2, step * height / SAMPLES].luminance() }

    private companion object {
        const val ARTWORK_TAG = "call_background_artwork"
        const val SAMPLES = 20
    }
}
