package com.bookverse.contacts.ui.screens.tools

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.test.platform.app.InstrumentationRegistry
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.data.model.ToolsPreset
import com.bookverse.contacts.data.model.ToolsViewMode
import com.bookverse.contacts.settings.AppSettingsStore
import com.bookverse.contacts.ui.theme.ContactsAppTheme
import com.bookverse.contacts.ui.theme.ThemeMode
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger
import com.bookverse.contacts.feature.tools.R as ToolsR

class ToolsOptionsSheetTest {
    @get:Rule val compose = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val settings = AppSettingsViewModel(MemoryStore())
    private val ordered = AtomicInteger()

    @Test
    fun viewAndPresetAreChosenHereAndOrderingOpensApart() {
        compose.setContent {
            ContactsAppTheme(themeMode = ThemeMode.LIGHT) {
                ToolsOptionsSheet(settings, onDismiss = {}, onOpenOrder = { ordered.incrementAndGet() }, onPresetSelected = {})
            }
        }
        compose.onNodeWithText(text(R.string.tools_customize_title)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.tools_menu_visible_title)).assertDoesNotExist()

        click(ToolsR.string.tools_view_grid)
        compose.runOnIdle { assertEquals(ToolsViewMode.GRID, settings.toolsViewMode.value) }

        click(ToolsR.string.tools_preset_everything)
        compose.runOnIdle {
            assertEquals(ToolsPreset.EVERYTHING, settings.toolsOrder.value.matchingPreset())
            assertFalse(settings.toolsOrder.value.toolsMenuHidden)
        }

        click(ToolsR.string.tools_order_title)
        compose.runOnIdle { assertEquals(1, ordered.get()) }
    }

    private fun click(resource: Int) = compose.onNodeWithText(text(resource)).performScrollTo().performClick()
    private fun text(resource: Int) = context.getString(resource)

    private class MemoryStore : AppSettingsStore, DataStore<Preferences> {
        override val data = MutableStateFlow(emptyPreferences())
        override fun dataStore(context: Context): DataStore<Preferences> = this
        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
            transform(data.value).also { data.value = it }
    }
}
