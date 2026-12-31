package com.bookverse.contacts.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import androidx.activity.result.ActivityResultLauncher
import androidx.core.content.FileProvider
import com.bookverse.contacts.data.password.PasswordCredential
import com.bookverse.contacts.data.password.PasswordFolder
import com.bookverse.contacts.domain.passwords.Totp
import com.bookverse.contacts.domain.passwords.PasswordVaultFile
import com.bookverse.contacts.domain.passwords.SharedCredentialFiles
import com.bookverse.contacts.domain.passwords.imports.ExternalPasswordFile
import com.bookverse.contacts.domain.passwords.imports.ImportCandidate
import com.bookverse.contacts.domain.passwords.imports.OmittedEntry
import com.bookverse.contacts.domain.passwords.imports.OmittedReason
import com.bookverse.contacts.domain.passwords.imports.ParsedPasswordFile
import com.bookverse.contacts.domain.passwords.imports.PasswordFileException
import com.bookverse.contacts.domain.passwords.imports.PasswordFileProblem
import com.bookverse.contacts.domain.passwords.imports.PasswordFileSource
import com.bookverse.contacts.feature.vault.R
import com.bookverse.contacts.security.CryptoManager
import com.google.gson.GsonBuilder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.json.JSONTokener
import java.io.FileOutputStream
import java.util.UUID

object PasswordJsonUtils {
    private val gson = GsonBuilder().registerTypeAdapter(Uri::class.java, UriAdapter()).create()

    fun passwordCredentialToMap(c: PasswordCredential): Map<String, Any?> {
        return mapOf(
            "name" to c.name,
            "username" to c.username,
            "password" to c.password,
            "note" to c.note,
            "updatedAt" to c.updatedAt,
            "createdAt" to c.createdAt,
            "url" to c.url,
        )
    }

    fun buildPasswordsBackupJson(
        credentials: List<PasswordCredential>,
        folders: List<PasswordFolder>,
    ): String {
        val payload = mapOf(
            "type" to "passwords",
            "version" to 2,
            "folders" to folders.map { folder ->
                mapOf(
                    "id" to folder.id,
                    "name" to folder.name,
                    "description" to folder.description,
                    "colorHex" to folder.colorHex,
                    "createdAt" to folder.createdAt,
                )
            },
            "credentials" to credentials.filterNot { it.isDeleted }.map { credential ->
                passwordCredentialToMap(credential) +
                    ("folderId" to credential.folderId) +
                    ("totp" to credential.totp)
            },
        )
        return gson.toJson(payload)
    }

    fun onShareFinished(context: Context) {
        ShareCacheFiles.schedulePurge(context)
    }

    suspend fun sharePasswordCredential(
        context: Context,
        credential: PasswordCredential,
        shareLauncher: ActivityResultLauncher<Intent>? = null,
    ): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val json = gson.toJson(passwordCredentialToMap(credential))
                SharedCredentialFiles.purgeStale(context.cacheDir, System.currentTimeMillis())
                ShareCacheFiles.purgeStale(context.cacheDir, System.currentTimeMillis())
                val file = ShareCacheFiles.newFile(
                    context.cacheDir,
                    "${SharedCredentialFiles.PREFIX}${UUID.randomUUID()}${SharedCredentialFiles.SUFFIX}",
                )
                FileOutputStream(file).use { it.write(json.toByteArray()) }
                val uri =
                    FileProvider.getUriForFile(context, context.packageName + ".provider", file)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/json"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                withContext(Dispatchers.Main) {
                    val chooser = Intent.createChooser(
                        intent,
                        context.getString(R.string.password_share_chooser)
                    )
                    if (shareLauncher != null) {
                        shareLauncher.launch(chooser)
                    } else {
                        context.startActivity(chooser)
                        ShareCacheFiles.schedulePurge(context)
                    }
                }
                true
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                false
            }
        }

    suspend fun exportPasswords(
        context: Context,
        credentials: List<PasswordCredential>,
        folders: List<PasswordFolder>,
        uri: Uri,
    ): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val json = buildPasswordsBackupJson(credentials, folders)
                val output = context.contentResolver.openOutputStream(uri, "wt")
                    ?: throw IllegalStateException("No output stream")
                output.use { it.write(json.toByteArray()) }
                true
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                false
            }
        }

    suspend fun exportEncryptedPasswords(
        context: Context,
        credentials: List<PasswordCredential>,
        folders: List<PasswordFolder>,
        uri: Uri,
        passphrase: CharArray,
    ): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val json = buildPasswordsBackupJson(credentials, folders)
                val output = context.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("No output stream")
                output.use { PasswordVaultFile.write(it, passphrase, json) }
                true
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                false
            }
        }

    suspend fun inspectBackup(context: Context, uri: Uri): PasswordVaultFile.Content =
        withContext(Dispatchers.IO) {
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("No input stream")
            input.use { PasswordVaultFile.inspect(it) }
        }

    suspend fun readEncryptedBackup(context: Context, uri: Uri, passphrase: CharArray): String =
        withContext(Dispatchers.IO) {
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("No input stream")
            input.use { PasswordVaultFile.readJson(it, passphrase) }
        }

    /** Compatibility overload for callers that only have the legacy credential list. */
    suspend fun exportPasswords(
        context: Context,
        credentials: List<PasswordCredential>,
        uri: Uri,
    ): Boolean = exportPasswords(context, credentials, emptyList(), uri)

    suspend fun readPasswordFile(context: Context, text: String): ParsedPasswordFile =
        withContext(Dispatchers.IO) {
            ExternalPasswordFile.parse(text, System.currentTimeMillis()) ?: readFunPhoneJson(context, text)
        }

    private fun readFunPhoneJson(context: Context, json: String): ParsedPasswordFile {
        val root = try {
            JSONTokener(json).nextValue()
        } catch (_: JSONException) {
            null
        }
        val credentials = when (root) {
            is JSONArray -> root
            is JSONObject -> root.optJSONArray("credentials")
            else -> null
        } ?: throw PasswordFileException(PasswordFileProblem.UNKNOWN_FORMAT)
        val folders = (root as? JSONObject)?.optJSONArray("folders").objects().mapNotNull { item ->
            val name = item.optString("name").trim()
            val id = item.optLong("id", -1L)
            if (id < 0 || name.isBlank()) return@mapNotNull null
            PasswordFolder(
                id = id,
                name = name,
                description = item.optNullableString("description"),
                colorHex = item.optString("colorHex", "#90CAF9"),
                createdAt = item.optLong("createdAt", System.currentTimeMillis()),
            )
        }
        val folderNames = folders.associate { it.id to it.name }
        val (named, unnamed) = credentials.objects().partition { it.optString("name").isNotBlank() }
        return ParsedPasswordFile(
            source = PasswordFileSource.FUN_PHONE,
            candidates = named.map { item ->
                ImportCandidate(
                    credential = credentialFrom(context, item),
                    folderName = item.takeUnless { it.isNull("folderId") }?.let { folderNames[it.optLong("folderId")] },
                )
            },
            omitted = unnamed.map { OmittedEntry(it.optString("username"), OmittedReason.INCOMPLETE) },
            folders = folders,
        )
    }

    private fun credentialFrom(context: Context, item: JSONObject): PasswordCredential {
        val updatedAt = item.optLong("updatedAt", System.currentTimeMillis())
        return PasswordCredential(
            name = item.optString("name").trim(),
            username = item.optString("username"),
            password = readableSecret(context, item.optString("password")),
            note = item.optNullableString("note"),
            updatedAt = updatedAt,
            createdAt = item.optLong("createdAt", updatedAt),
            url = item.optNullableString("url"),
            totp = item.optNullableString("totp")?.let(Totp::parse)?.let(Totp::toUri),
        )
    }

    private fun readableSecret(context: Context, stored: String): String {
        if (stored.isEmpty()) return ""
        return try {
            CryptoManager.decrypt(context, Base64.decode(stored, Base64.NO_WRAP))
                ?.toString(Charsets.UTF_8) ?: stored
        } catch (_: Exception) {
            stored
        }
    }

    private fun JSONArray?.objects(): List<JSONObject> =
        if (this == null) emptyList() else (0 until length()).mapNotNull(::optJSONObject)

    private fun JSONObject.optNullableString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key).takeIf { it.isNotEmpty() }
    }
}
