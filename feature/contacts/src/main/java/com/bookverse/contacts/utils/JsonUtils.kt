package com.bookverse.contacts.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.ActivityResultLauncher
import androidx.core.content.FileProvider
import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactAccount
import com.bookverse.contacts.diagnostics.DiagnosticEvent
import com.bookverse.contacts.diagnostics.DiagnosticLog
import com.bookverse.contacts.data.repository.ContactRepository
import com.bookverse.contacts.domain.contacts.ContactJsonImportPlanner
import com.bookverse.contacts.feature.contacts.R
import com.google.gson.GsonBuilder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.FileOutputStream
import java.util.UUID

object JsonUtils {
    private val gson = GsonBuilder().registerTypeAdapter(Uri::class.java, UriAdapter()).create()

    private suspend fun buildContactsJson(contacts: List<Contact>): String = withContext(Dispatchers.IO) {
        val contactsToExport = mutableListOf<Map<String, Any?>>()
        for (contact in contacts) {
            val contactMap = mutableMapOf<String, Any?>()
            contactMap["name"] = contact.name
            contactMap["phones"] = contact.phones
            contactMap["birthday"] = contact.birthday
            contactMap["email"] = contact.email
            contactMap["company"] = contact.company
            contactMap["isFavorite"] = contact.isFavorite
            contactMap["socialMedia"] = contact.socialMedia
            contactsToExport.add(contactMap)
        }
        gson.toJson(contactsToExport)
    }

    suspend fun shareContactsAsJson(
        context: Context,
        contacts: List<Contact>,
        shareJsonLauncher: ActivityResultLauncher<Intent>,
    ) {
        val jsonFile = withContext(Dispatchers.IO) {
            val jsonString = buildContactsJson(contacts)
            ShareCacheFiles.newFile(context.cacheDir, "contacts_${UUID.randomUUID()}.json").also { file ->
                FileOutputStream(file).use { it.write(jsonString.toByteArray()) }
            }
        }
        withContext(Dispatchers.Main) {
            val uri =
                FileProvider.getUriForFile(context, context.packageName + ".provider", jsonFile)
            val shareIntent = Intent().apply {
                action = Intent.ACTION_SEND
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            shareJsonLauncher.launch(
                Intent.createChooser(
                    shareIntent,
                    context.getString(R.string.json_share_chooser)
                )
            )
        }
    }

    fun onShareFinished(context: Context) {
        ShareCacheFiles.schedulePurge(context)
    }

    suspend fun importContactsFromJson(
        jsonUri: Uri,
        context: Context,
        existing: List<Contact>,
        account: ContactAccount,
        contactRepository: ContactRepository,
    ): Int? = withContext(Dispatchers.IO) {
        try {
            val jsonString =
                context.contentResolver.openInputStream(jsonUri)?.bufferedReader()?.use { it.readText() }
            if (jsonString.isNullOrBlank()) return@withContext 0
            val plan = ContactJsonImportPlanner.plan(jsonString, existing, account)
            var contactsImported = 0
            for (contact in plan.toImport) {
                ensureActive()
                val inserted = try {
                    contactRepository.insertContact(contact, account, contact.isFavorite)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    false
                }
                if (inserted) contactsImported++
            }
            contactsImported
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            DiagnosticLog.error(DiagnosticEvent.CONTACT_JSON_IMPORT_FAILED)
            null
        }
    }

    suspend fun saveContactsAsJson(
        context: Context,
        contacts: List<Contact>,
        uri: Uri,
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val jsonString = buildContactsJson(contacts)
            val stream = context.contentResolver.openOutputStream(uri) ?: return@withContext false
            stream.use { it.write(jsonString.toByteArray()) }
            true
        } catch (_: Exception) {
            false
        }
    }
}
