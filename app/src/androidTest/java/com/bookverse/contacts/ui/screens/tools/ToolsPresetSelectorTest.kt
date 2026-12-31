package com.bookverse.contacts.ui.screens.tools

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.data.model.ToolsOrderConfig
import com.bookverse.contacts.data.model.ToolsPreset
import com.bookverse.contacts.testing.ComposeTestContent
import com.bookverse.contacts.testing.ComposeTestHostActivity
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.atomic.AtomicReference
import com.bookverse.contacts.feature.tools.R as ToolsR

class ToolsPresetSelectorTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComposeTestHostActivity>()

    @Test
    fun selectingEverythingEmitsThePreset() {
        val selectedPreset = AtomicReference<ToolsPreset>()
        showSelector(onPresetSelected = selectedPreset::set)

        composeRule
            .onNodeWithText(composeRule.activity.getString(ToolsR.string.tools_preset_everything))
            .performClick()

        assertEquals(ToolsPreset.EVERYTHING, selectedPreset.get())
    }

    @Test
    fun compactWidthAtTwoHundredPercentFontKeepsEveryPresetAvailable() {
        composeRule.runOnUiThread {
            ComposeTestContent.show {
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale = 2f),
                ) {
                    MaterialTheme {
                        Box(
                            modifier = androidx.compose.ui.Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                        ) {
                            Box(modifier = androidx.compose.ui.Modifier.width(320.dp)) {
                                ToolsPresetSelector(
                                    toolsOrder = ToolsOrderConfig.default(),
                                    onPresetSelected = {},
                                )
                            }
                        }
                    }
                }
            }
        }

        listOf(
            ToolsR.string.tools_preset_essential_phone,
            ToolsR.string.tools_preset_phone_and_organize,
            ToolsR.string.tools_preset_everything,
        ).forEach { title ->
            composeRule
                .onNodeWithText(composeRule.activity.getString(title))
                .performScrollTo()
                .assertIsDisplayed()
        }
    }

    @Test
    fun aHiddenToolsTabCountsAsEssentialPhoneAndNotAsCustom() {
        composeRule.runOnUiThread {
            ComposeTestContent.show {
                MaterialTheme {
                    ToolsPresetSelector(
                        toolsOrder = ToolsOrderConfig.default().applyPreset(ToolsPreset.EVERYTHING).withMenuHidden(true),
                        onPresetSelected = {},
                    )
                }
            }
        }

        composeRule.onNodeWithText(composeRule.activity.getString(ToolsR.string.tools_preset_essential_phone)).assertIsSelected()
        composeRule.onNodeWithText(composeRule.activity.getString(ToolsR.string.tools_preset_custom)).assertDoesNotExist()
    }

    @Test
    fun customConfigurationShowsSelectedCustomPreset() {
        val customToolsOrder = ToolsOrderConfig.default()
            .applyPreset(ToolsPreset.EVERYTHING)
            .withToolHidden("notes", true)

        composeRule.runOnUiThread {
            ComposeTestContent.show {
                MaterialTheme {
                    ToolsPresetSelector(
                        toolsOrder = customToolsOrder,
                        onPresetSelected = {},
                    )
                }
            }
        }

        composeRule
            .onNodeWithText(composeRule.activity.getString(ToolsR.string.tools_preset_custom))
            .assertIsDisplayed()
    }

    @Test
    fun selectedAndUnselectedPresetTextUseNeutralRoles() {
        val colors = lightColorScheme(onSurface = Color.Black, onPrimaryContainer = Color.Blue)
        composeRule.runOnUiThread {
            ComposeTestContent.show {
                MaterialTheme(colorScheme = colors) {
                    ToolsPresetSelector(
                        toolsOrder = ToolsOrderConfig.default().applyPreset(ToolsPreset.PHONE_AND_ORGANIZE),
                        onPresetSelected = {},
                    )
                }
            }
        }

        listOf(
            ToolsR.string.tools_preset_phone_and_organize to colors.onSurface,
            ToolsR.string.tools_preset_phone_and_organize_description to colors.onSurfaceVariant,
            ToolsR.string.tools_preset_everything to colors.onSurface,
            ToolsR.string.tools_preset_everything_description to colors.onSurfaceVariant,
        ).forEach { (label, expectedColor) ->
            val layouts = mutableListOf<TextLayoutResult>()
            composeRule
                .onNodeWithText(composeRule.activity.getString(label), useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            assertEquals(expectedColor, layouts.single().layoutInput.style.color)
        }
    }

    private fun showSelector(onPresetSelected: (ToolsPreset) -> Unit) {
        composeRule.runOnUiThread {
            ComposeTestContent.show {
                MaterialTheme {
                    ToolsPresetSelector(
                        toolsOrder = ToolsOrderConfig.default(),
                        onPresetSelected = onPresetSelected,
                    )
                }
            }
        }
    }
}
