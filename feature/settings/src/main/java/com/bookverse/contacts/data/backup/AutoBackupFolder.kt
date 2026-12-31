package com.bookverse.contacts.data.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import com.bookverse.contacts.domain.backup.BackupArchive
import com.bookverse.contacts.domain.backup.StoredBackup
import java.io.IOException

class AutoBackupFolder(context: Context, private val treeUri: Uri) {
    private val resolver = context.applicationContext.contentResolver
    private val rootId: String get() = DocumentsContract.getTreeDocumentId(treeUri)
    private val rootUri: Uri get() = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootId)

    fun isWritable(): Boolean = try {
        resolver.persistedUriPermissions.any {
            it.uri == treeUri && it.isReadPermission && it.isWritePermission
        } && readRoot { true } == true
    } catch (_: RuntimeException) {
        false
    }

    fun displayName(): String? = try {
        readRoot { it }
    } catch (_: RuntimeException) {
        null
    }

    fun create(name: String): Uri =
        DocumentsContract.createDocument(resolver, rootUri, BackupArchive.MIME_TYPE, name)
            ?: throw IOException("Unable to create the backup file")

    fun list(): List<StoredBackup> {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, rootId)
        val columns = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME)
        return resolver.query(children, columns, null, null, null)?.use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(StoredBackup(cursor.getString(0), cursor.getString(1).orEmpty()))
            }
        }.orEmpty()
    }

    fun delete(backup: StoredBackup) {
        delete(DocumentsContract.buildDocumentUriUsingTree(treeUri, backup.id))
    }

    fun delete(document: Uri) {
        runCatching { DocumentsContract.deleteDocument(resolver, document) }
    }

    fun keepAccess() {
        resolver.takePersistableUriPermission(treeUri, ACCESS_FLAGS)
    }

    fun releaseAccess() {
        runCatching { resolver.releasePersistableUriPermission(treeUri, ACCESS_FLAGS) }
    }

    private fun <T> readRoot(transform: (String) -> T): T? =
        resolver.query(rootUri, arrayOf(Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) transform(cursor.getString(0).orEmpty()) else null
        }

    private companion object {
        const val ACCESS_FLAGS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    }
}
