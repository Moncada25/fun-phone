package com.bookverse.contacts.ui.screens.contacts

import android.Manifest
import android.content.ContentProviderOperation
import android.content.ContentUris
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModelProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.bookverse.contacts.App
import com.bookverse.contacts.ui.theme.ContactsAppTheme
import com.bookverse.contacts.ui.theme.ThemeMode
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.bookverse.contacts.ui.viewmodel.ContactImportViewModel
import com.bookverse.contacts.ui.viewmodel.ContactTagViewModel
import com.bookverse.contacts.ui.viewmodel.ContactsViewModel
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import com.bookverse.contacts.feature.contacts.R as ContactsR

class ContactListSearchRestorationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun returningToAFilteredListKeepsTheQueryInTheSearchField() {
        assumeTrue("Synthetic provider contact runs only on an emulator", isEmulator())
        grantContactPermissions()
        val query = "Restore${System.currentTimeMillis().toString().takeLast(8)}"
        val name = "FunPhoneTest $query"
        val rawContact = insertContact(name)
        try {
            val app = composeRule.activity.application as App
            val contactsViewModel = ViewModelProvider(
                composeRule.activity,
                app.container.contactsViewModelFactory,
            )[ContactsViewModel::class.java]
            val tagViewModel = ViewModelProvider(
                composeRule.activity,
                app.container.contactTagViewModelFactory,
            )[ContactTagViewModel::class.java]
            val importViewModel = ViewModelProvider(
                composeRule.activity,
                app.container.contactImportViewModelFactory,
            )[ContactImportViewModel::class.java]
            contactsViewModel.loadContacts()
            composeRule.waitUntil(timeoutMillis = 15_000) {
                contactsViewModel.contacts.value.any { it.name == name }
            }
            val settingsViewModel = AppSettingsViewModel()
            val restoration = StateRestorationTester(composeRule)
            restoration.setContent {
                ContactsAppTheme(themeMode = ThemeMode.LIGHT) {
                    ContactListScreen(
                        contactsViewModel = contactsViewModel,
                        contactTagViewModel = tagViewModel,
                        contactImportViewModel = importViewModel,
                        onContactClick = {},
                        appSettingsViewModel = settingsViewModel,
                        onCreateContact = {},
                    )
                }
            }

            val searchLabel = composeRule.activity.getString(ContactsR.string.search_contacts)
            composeRule.onNode(hasText(searchLabel) or hasContentDescription(searchLabel)).performClick()
            composeRule.onNode(hasSetTextAction()).performTextInput(query)
            composeRule.waitUntil(timeoutMillis = 10_000) {
                composeRule.onAllNodes(hasText(name)).fetchSemanticsNodes().isNotEmpty()
            }

            restoration.emulateSavedInstanceStateRestore()

            composeRule.onNode(hasSetTextAction())
                .assertTextContains(query)
                .assertIsNotFocused()
            composeRule.onNodeWithText(name).assertIsDisplayed()
        } finally {
            composeRule.activity.contentResolver.delete(rawContact, null, null)
        }
    }

    private fun insertContact(name: String): Uri {
        val operations = arrayListOf(
            ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                .build(),
            ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                .withValue(
                    ContactsContract.Data.MIMETYPE,
                    ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE,
                )
                .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, name)
                .build(),
            ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                .withValue(
                    ContactsContract.Data.MIMETYPE,
                    ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE,
                )
                .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, "5550101003")
                .build(),
        )
        val results = composeRule.activity.contentResolver
            .applyBatch(ContactsContract.AUTHORITY, operations)
        return requireNotNull(results.first().uri).let {
            ContentUris.withAppendedId(ContactsContract.RawContacts.CONTENT_URI, ContentUris.parseId(it))
        }
    }

    private fun grantContactPermissions() {
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val packageName = composeRule.activity.packageName
        automation.grantRuntimePermission(packageName, Manifest.permission.READ_CONTACTS)
        automation.grantRuntimePermission(packageName, Manifest.permission.WRITE_CONTACTS)
        automation.grantRuntimePermission(packageName, Manifest.permission.GET_ACCOUNTS)
    }

    private fun isEmulator(): Boolean =
        Build.FINGERPRINT.startsWith("generic") ||
            Build.FINGERPRINT.contains("emulator") ||
            Build.MODEL.contains("sdk_gphone")
}
