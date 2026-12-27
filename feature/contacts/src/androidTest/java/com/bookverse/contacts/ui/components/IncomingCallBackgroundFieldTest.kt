package com.bookverse.contacts.ui.components

import android.net.Uri
import android.view.KeyEvent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.bookverse.contacts.domain.call.CallBackgroundPreset
import com.bookverse.contacts.domain.call.ResolvedCallBackground
import com.bookverse.contacts.feature.contacts.R
import com.bookverse.contacts.ui.screens.calls.IncomingCallPreview
import com.bookverse.contacts.ui.screens.calls.callBackgroundOptionTag
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger
import com.bookverse.contacts.core.ui.R as CoreUiR

class IncomingCallBackgroundFieldTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun emptyFieldExplainsPurposeAndInvokesSelection() {
        val clicks = AtomicInteger(0)
        showField(onClick = { clicks.incrementAndGet() })

        composeRule.onNodeWithText(text(R.string.incoming_call_background_title))
            .assertIsDisplayed()
            .assertHasClickAction()
            .performClick()
        composeRule.onNodeWithText(text(R.string.incoming_call_background_not_configured))
            .assertIsDisplayed()

        assertEquals(1, clicks.get())
    }

    @Test
    fun configuredFieldRemainsUsableAtTwoHundredPercentFontScale() {
        showField(
            background = ResolvedCallBackground(Uri.parse("file:///does-not-need-to-load-for-status.img"), null),
            fontScale = 2f,
        )

        composeRule.onNodeWithText(text(R.string.incoming_call_background_title))
            .assertIsDisplayed()
            .assertHasClickAction()
        composeRule.onNodeWithText(text(R.string.incoming_call_background_configured))
            .assertIsDisplayed()
    }

    @Test
    fun includedBackgroundIsNamedInTheField() {
        showField(background = ResolvedCallBackground(null, CallBackgroundPreset.SUNSET))

        composeRule.onNodeWithText(text(CoreUiR.string.call_background_sunset)).assertIsDisplayed()
    }

    @Test
    fun includedBackgroundsOpenFromTheirOwnOptionAndCloseAfterChoosingOne() {
        val dismissals = AtomicInteger(0)
        var picked: CallBackgroundPreset? = null
        composeRule.setContent {
            MaterialTheme {
                IncomingCallBackgroundSelector(
                    onDismiss = { dismissals.incrementAndGet() },
                    onPreviewBackground = {},
                    onBackgroundSelected = {},
                    selectedPreset = CallBackgroundPreset.OCEAN,
                    onPresetSelected = { picked = it },
                    onDeleteBackground = {},
                    hasExistingBackground = true,
                )
            }
        }

        composeRule.onNodeWithTag(callBackgroundOptionTag(CallBackgroundPreset.OCEAN.name)).assertDoesNotExist()
        composeRule.onNodeWithText(text(R.string.call_background_app_presets)).performClick()
        composeRule.onNodeWithTag(callBackgroundOptionTag(CallBackgroundPreset.OCEAN.name))
            .performScrollTo()
            .assertIsSelected()
        CallBackgroundPreset.entries.forEach { preset ->
            composeRule.onNodeWithTag(callBackgroundOptionTag(preset.name)).performScrollTo().assertIsDisplayed()
        }
        composeRule.onNodeWithTag(callBackgroundOptionTag(CallBackgroundPreset.CONTOUR.name)).performClick()

        composeRule.runOnIdle {
            assertEquals(CallBackgroundPreset.CONTOUR, picked)
            assertEquals(1, dismissals.get())
        }
    }

    @Test
    fun backReturnsFromTheIncludedBackgroundsToTheOptions() {
        val dismissals = AtomicInteger(0)
        composeRule.setContent {
            MaterialTheme {
                IncomingCallBackgroundSelector(
                    onDismiss = { dismissals.incrementAndGet() },
                    onPreviewBackground = {},
                    onBackgroundSelected = {},
                    selectedPreset = null,
                    onPresetSelected = {},
                    onDeleteBackground = null,
                    hasExistingBackground = false,
                )
            }
        }

        composeRule.onNodeWithText(text(R.string.call_background_app_presets)).performClick()
        composeRule.onNodeWithContentDescription(text(CoreUiR.string.back)).performClick()
        composeRule.onNodeWithText(text(R.string.choose_from_gallery)).assertIsDisplayed()

        composeRule.onNodeWithText(text(R.string.call_background_app_presets)).performClick()
        composeRule.onNodeWithTag(callBackgroundOptionTag(CallBackgroundPreset.BLACK.name)).assertIsDisplayed()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        composeRule.onNodeWithText(text(R.string.choose_from_gallery)).assertIsDisplayed()

        composeRule.runOnIdle { assertEquals(0, dismissals.get()) }
    }

    @Test
    fun previewShowsTheContactIdentityAndConfiguredCallActions() {
        composeRule.setContent {
            MaterialTheme {
                Box(
                    modifier = Modifier
                        .width(360.dp)
                        .height(720.dp),
                ) {
                    IncomingCallPreview(
                        displayName = "Ada Lovelace",
                        phoneLabel = "Mobile · 555 0100",
                        photoUri = null,
                        backgroundUri = Uri.parse("file:///does-not-need-to-load.img"),
                        callAnswerStyle = "buttons",
                    )
                }
            }
        }

        composeRule.onNodeWithText("Ada Lovelace").assertIsDisplayed()
        composeRule.onNodeWithText("Mobile · 555 0100").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(text(CoreUiR.string.answer))
            .assertIsDisplayed()
            .assertHasClickAction()
        composeRule.onNodeWithContentDescription(text(CoreUiR.string.reject))
            .assertIsDisplayed()
            .assertHasClickAction()
    }

    private fun showField(
        background: ResolvedCallBackground<Uri>? = null,
        fontScale: Float = 1f,
        onClick: () -> Unit = {},
    ) {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScale),
            ) {
                MaterialTheme {
                    Box(
                        modifier = Modifier
                            .width(320.dp)
                            .height(280.dp),
                    ) {
                        IncomingCallBackgroundField(
                            background = background,
                            isLoading = false,
                            onClick = onClick,
                        )
                    }
                }
            }
        }
    }

    private fun text(resourceId: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(resourceId)
}
