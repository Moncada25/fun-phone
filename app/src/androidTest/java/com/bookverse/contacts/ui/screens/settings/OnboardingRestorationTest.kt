package com.bookverse.contacts.ui.screens.settings

import android.accessibilityservice.AccessibilityService
import android.app.role.RoleManager
import android.os.Build
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import java.util.concurrent.atomic.AtomicReference
import com.bookverse.contacts.utils.PermissionUtils
import androidx.activity.ComponentActivity
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.bookverse.contacts.ui.theme.ContactsAppTheme
import com.bookverse.contacts.data.model.ToolsPreset
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.bookverse.contacts.ui.theme.DarkModeStyle
import com.bookverse.contacts.ui.theme.ThemeMode
import org.junit.Rule
import org.junit.Test
import com.bookverse.contacts.feature.settings.R as SettingsR

class OnboardingRestorationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun savedStateRestoresSetupAndBackReturnsToWelcome() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent {
            ContactsAppTheme(themeMode = ThemeMode.DARK, darkModeStyle = DarkModeStyle.AMOLED) {
                OnboardingFlowScreen(onFinish = { _, _ -> }, settingsViewModel = remember { AppSettingsViewModel() })
            }
        }
        composeRule.onNodeWithText(composeRule.activity.getString(SettingsR.string.onboarding_get_started))
            .performScrollTo().performClick()
        restoration.emulateSavedInstanceStateRestore()
        composeRule.onNodeWithText(composeRule.activity.getString(SettingsR.string.onboarding_step_count, 2, 2)).assertIsDisplayed()
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.onNodeWithText(composeRule.activity.getString(SettingsR.string.onboarding_welcome_title)).assertIsDisplayed()
    }
    @Test
    fun toolsSavesEveryToolAndItsTabBeforeEntering() {
        val finished = AtomicReference<Pair<Boolean, Boolean>>()
        val settings = AppSettingsViewModel()
        composeRule.setContent {
            ContactsAppTheme(themeMode = ThemeMode.DARK, darkModeStyle = DarkModeStyle.AMOLED) {
                OnboardingFlowScreen(
                    onFinish = { limited, review ->
                        assertEquals("extras", settings.startupScreen.value)
                        assertEquals(ToolsPreset.EVERYTHING, settings.toolsOrder.value.matchingPreset())
                        finished.set(limited to review)
                    },
                    settingsViewModel = settings,
                )
            }
        }
        composeRule.onNodeWithText(composeRule.activity.getString(SettingsR.string.onboarding_purpose_tools))
            .performScrollTo().performClick()
        composeRule.onNodeWithText(composeRule.activity.getString(SettingsR.string.onboarding_enter))
            .performScrollTo().performClick()
        assertEquals(false, finished.get().second)
    }

    @Test
    fun cancelingAndroidRoleDialogReturnsToSetupAndCanFinishInLimitedMode() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
        assumeTrue(!PermissionUtils.isDefaultDialer(composeRule.activity))
        assumeTrue(composeRule.activity.getSystemService(RoleManager::class.java).isRoleAvailable(RoleManager.ROLE_DIALER))
        val finished = AtomicReference<Pair<Boolean, Boolean>>()
        composeRule.setContent {
            ContactsAppTheme(themeMode = ThemeMode.DARK, darkModeStyle = DarkModeStyle.AMOLED) {
                OnboardingFlowScreen(onFinish = { limited, review -> finished.set(limited to review) }, settingsViewModel = remember { AppSettingsViewModel() })
            }
        }
        composeRule.onNodeWithText(composeRule.activity.getString(SettingsR.string.onboarding_get_started))
            .performScrollTo().performClick()
        composeRule.onNodeWithText(composeRule.activity.getString(SettingsR.string.onboarding_allow_default))
            .performScrollTo().performClick()
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        composeRule.waitUntil(timeoutMillis = 5_000) {
            automation.rootInActiveWindow?.packageName?.toString()?.contains("permissioncontroller") == true
        }
        automation.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(androidx.compose.ui.test.hasText(composeRule.activity.getString(SettingsR.string.onboarding_retry)))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(composeRule.activity.getString(SettingsR.string.onboarding_continue_later))
            .performScrollTo().performClick()
        assertEquals(true to false, finished.get())
    }

}
