package com.bookverse.contacts.data.repository

import android.Manifest
import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.telephony.PhoneNumberUtils
import android.telephony.TelephonyManager
import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactAccount
import com.bookverse.contacts.data.model.ContactPhone
import com.bookverse.contacts.diagnostics.DiagnosticEvent
import com.bookverse.contacts.diagnostics.DiagnosticLog
import com.bookverse.contacts.domain.call.ContactRingtone
import com.bookverse.contacts.domain.call.ResolvedCallBackground
import com.bookverse.contacts.domain.contacts.BlockedNumberMatchPolicy
import com.bookverse.contacts.domain.contacts.ContactAccountPolicy
import com.bookverse.contacts.domain.contacts.ContactSyncAdapter
import com.bookverse.contacts.domain.contacts.ContactsReadPolicy
import com.bookverse.contacts.utils.ContactUtils
import com.bookverse.contacts.utils.ImageProcessor
import com.bookverse.contacts.utils.PermissionUtils
import contacts.core.entities.PhoneEntity
import contacts.core.Contacts
import contacts.core.ContactsFields
import contacts.core.Fields
import contacts.core.Insert
import contacts.core.`in`
import contacts.core.asc
import contacts.core.equalTo
import contacts.core.entities.BlockedNumber
import contacts.core.entities.EmailEntity
import contacts.core.entities.EventEntity
import contacts.core.entities.NewBlockedNumber
import contacts.core.entities.Phone
import contacts.core.util.addEmail
import contacts.core.util.addEvent
import contacts.core.util.addPhone
import contacts.core.util.addWebsite
import contacts.core.util.contacts
import contacts.core.util.emails
import contacts.core.util.events
import contacts.core.util.noteList
import contacts.core.util.organizations
import contacts.core.util.phones
import contacts.core.util.setAccount
import contacts.core.util.setName
import contacts.core.util.setNote
import contacts.core.util.setOptions
import contacts.core.util.setOrganization
import contacts.core.util.sipAddresses
import contacts.core.util.websiteList
import com.bookverse.contacts.data.sim.SimContactDirectory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import com.bookverse.contacts.core.ui.R as CoreUiR
import contacts.core.entities.Contact as ContactsCoreContact
import java.util.Locale

private const val MIN_DIGIT_MATCH = 7

class ContactRepository(
    private val context: Context,
    private val simContacts: SimContactDirectory? = null,
) {
    private val contactPhotoStore = ContactPhotoStore(context)
    private val incomingCallBackgroundStore = IncomingCallBackgroundStore(context)
    private val inCallBackgroundStore = InCallBackgroundStore(context)

    private companion object {
        val storedMediaMaintenance = Mutex()
    }

    suspend fun getAccounts(): List<ContactAccount> = withContext(Dispatchers.IO) {
        val contactAccounts = queryWritableAccounts(Contacts(context))
        DiagnosticLog.debug(DiagnosticEvent.CONTACT_ACCOUNTS_LOADED)
        contactAccounts
    }

    private fun queryWritableAccounts(api: Contacts): List<ContactAccount> {
        val systemAccounts = ContactsReadPolicy.readIfGranted(
            isGranted = PermissionUtils.hasPermission(context, Manifest.permission.GET_ACCOUNTS),
        ) {
            api.accounts().query().find()
        }.map(ContactAccount::fromAccount)
        val providerAccounts = if (api.permissions.canQuery()) {
            queryProviderAccounts(ContactsContract.Settings.CONTENT_URI, selection = null) +
                queryProviderAccounts(
                    ContactsContract.RawContacts.CONTENT_URI,
                    selection = "${ContactsContract.RawContacts.DELETED} = 0",
                )
        } else {
            emptyList()
        }
        return ContactAccountPolicy.writableAccounts(
            systemAccounts = systemAccounts,
            providerAccounts = providerAccounts,
            contactSyncAdapters = queryContactSyncAdapters(),
        )
    }

    private fun queryProviderAccounts(uri: Uri, selection: String?): List<ContactAccount> = runCatching {
        val projection = arrayOf(
            ContactsContract.RawContacts.ACCOUNT_NAME,
            ContactsContract.RawContacts.ACCOUNT_TYPE,
        )
        context.contentResolver.query(uri, projection, selection, null, null)?.use { cursor ->
            val accounts = linkedSetOf<ContactAccount>()
            while (cursor.moveToNext()) {
                val name = cursor.getString(0)
                val type = cursor.getString(1)
                if (!name.isNullOrBlank() && !type.isNullOrBlank()) {
                    accounts += ContactAccount(name = name, type = type)
                }
            }
            accounts.toList()
        }.orEmpty()
    }.getOrElse { error ->
        if (error is CancellationException) throw error
        emptyList()
    }

    private fun queryContactSyncAdapters(): List<ContactSyncAdapter> = runCatching {
        ContentResolver.getSyncAdapterTypes()
            .filter { it.authority == ContactsContract.AUTHORITY }
            .map { ContactSyncAdapter(it.accountType, it.supportsUploading()) }
    }.getOrElse { emptyList() }

    suspend fun getContacts(): List<Contact> = loadListContacts(favoritesOnly = false)

    suspend fun getFavoriteContacts(): List<Contact> = loadListContacts(favoritesOnly = true)

    suspend fun getContactsForBackup(): List<Contact> =
        loadListContacts(favoritesOnly = false, includeWithoutNumber = true)

    private suspend fun loadListContacts(
        favoritesOnly: Boolean,
        includeWithoutNumber: Boolean = false,
    ): List<Contact> = withContext(Dispatchers.IO) {
        val contactsApi = Contacts(context)
        val canReadContacts = PermissionUtils.hasPermission(context, Manifest.permission.READ_CONTACTS)
        val allContactsRaw = ContactsReadPolicy.readIfGranted(canReadContacts) {
            contactsApi.query()
                .include(CONTACT_LIST_FIELDS)
                .apply { if (favoritesOnly) where(Fields.Contact.Options.Starred equalTo true) }
                .orderBy(ContactsFields.DisplayNamePrimary.asc(ignoreCase = true))
                .find()
        }
        val blockedNumbers = contactsApi.queryBlockedNumbersIfSupported()
            .mapNotNull { (it.normalizedNumber ?: it.number)?.takeIf(String::isNotBlank) }

        DiagnosticLog.debug(DiagnosticEvent.CONTACTS_LOADED)
        DiagnosticLog.debug(DiagnosticEvent.CONTACT_BLOCKED_NUMBERS_LOADED)

        val resolvePhoto = contactPhotoStore.contactPhotoResolver()
        val unknownName = context.getString(CoreUiR.string.unknown)
        val mappedContacts = allContactsRaw.mapNotNull { rawContact ->
            runCatching {
                rawContact.toAppContact(
                    unknownName = unknownName,
                    resolvedPhotoUri = resolvePhoto(rawContact.lookupKey, rawContact.photoUri),
                ).let { contact ->
                    contact.copy(isBlocked = isContactBlocked(contact, blockedNumbers))
                }
            }.getOrNull()
        }.filter { includeWithoutNumber || it.phones.any { phone -> phone.number.isNotEmpty() } }
        mappedContacts
    }

    suspend fun reconcileStoredMedia(): Boolean = withContext(Dispatchers.IO) {
        if (!PermissionUtils.hasPermission(context, Manifest.permission.READ_CONTACTS)) {
            return@withContext false
        }
        storedMediaMaintenance.withLock {
            val activeLookupKeys = queryActiveLookupKeys()
            if (activeLookupKeys.isNullOrEmpty()) return@withLock false
            val nowMillis = System.currentTimeMillis()
            contactPhotoStore.reconcileContacts(activeLookupKeys, nowMillis)
            incomingCallBackgroundStore.reconcile(activeLookupKeys, nowMillis)
            inCallBackgroundStore.reconcile(activeLookupKeys, nowMillis)
            true
        }
    }

    private fun queryActiveLookupKeys(): Set<String>? = try {
        context.contentResolver.query(
            ContactsContract.Contacts.CONTENT_URI,
            arrayOf(ContactsContract.Contacts.LOOKUP_KEY),
            null,
            null,
            null,
        )?.use { cursor ->
            val lookupKeys = HashSet<String>(cursor.count.coerceAtLeast(0))
            while (cursor.moveToNext()) {
                cursor.getString(0)?.takeIf(String::isNotBlank)?.let(lookupKeys::add)
            }
            lookupKeys
        }
    } catch (_: SecurityException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    } catch (_: IllegalStateException) {
        null
    }

    suspend fun moveStoredMedia(oldLookupKey: String?, newLookupKey: String?): Boolean =
        withContext(Dispatchers.IO) {
            if (oldLookupKey.isNullOrBlank() || newLookupKey.isNullOrBlank()) {
                return@withContext false
            }
            if (oldLookupKey == newLookupKey) return@withContext true
            storedMediaMaintenance.withLock {
                val photoMoved = contactPhotoStore.renameContactPhoto(oldLookupKey, newLookupKey)
                val incomingMoved = incomingCallBackgroundStore.rename(oldLookupKey, newLookupKey)
                val inCallMoved = inCallBackgroundStore.rename(oldLookupKey, newLookupKey)
                photoMoved && incomingMoved && inCallMoved
            }
        }

    suspend fun findContactByPhoneNumber(phoneNumber: String): Contact? = withContext(Dispatchers.IO) {
        val number = phoneNumber.trim()
        if (number.isEmpty()) return@withContext null
        if (!PermissionUtils.hasPermission(context, Manifest.permission.READ_CONTACTS)) {
            return@withContext null
        }
        try {
            queryPhoneLookup(number)
                ?: querySavedNumbers(number)
                ?: simContacts?.let { findContactByPhoneNumber(it.contacts(), number) }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
    }

    private fun queryPhoneLookup(number: String): Contact? {
        val lookupUri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(number),
        )
        return context.contentResolver.query(
            lookupUri,
            arrayOf(
                ContactsContract.PhoneLookup.CONTACT_ID,
                ContactsContract.PhoneLookup.DISPLAY_NAME,
                ContactsContract.PhoneLookup.LOOKUP_KEY,
                ContactsContract.PhoneLookup.PHOTO_URI,
                ContactsContract.PhoneLookup.NUMBER,
                ContactsContract.PhoneLookup.TYPE,
                ContactsContract.PhoneLookup.CUSTOM_RINGTONE,
            ),
            null,
            null,
            null,
        )?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            targetedContact(
                contactId = cursor.getLong(0),
                displayName = cursor.getString(1),
                lookupKey = cursor.getString(2),
                providerPhotoUri = cursor.getString(3),
                number = cursor.getString(4)?.takeIf(String::isNotBlank) ?: number,
                phoneType = savedPhoneType(cursor.getInt(5)),
                ringtone = cursor.getString(6),
            )
        }
    }

    private fun querySavedNumbers(number: String): Contact? {
        val isSpecialCode = number.contains("*") || number.contains("#")
        val compactNumber = number.replace(" ", "")
        return context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
                ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Phone.TYPE,
                ContactsContract.CommonDataKinds.Phone.CUSTOM_RINGTONE,
            ),
            null,
            null,
            null,
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val savedNumber = cursor.getString(4) ?: continue
                val matches = if (isSpecialCode) {
                    savedNumber.replace(" ", "") == compactNumber
                } else {
                    BlockedNumberMatchPolicy.isSameSubscriber(number, savedNumber)
                }
                if (matches) {
                    return@use targetedContact(
                        contactId = cursor.getLong(0),
                        displayName = cursor.getString(1),
                        lookupKey = cursor.getString(2),
                        providerPhotoUri = cursor.getString(3),
                        number = savedNumber,
                        phoneType = savedPhoneType(cursor.getInt(5)),
                        ringtone = cursor.getString(6),
                    )
                }
            }
            null
        }
    }

    private fun targetedContact(
        contactId: Long,
        displayName: String?,
        lookupKey: String?,
        providerPhotoUri: String?,
        number: String,
        phoneType: PhoneEntity.Type,
        ringtone: String?,
    ): Contact = Contact(
        id = contactId.toString(),
        name = displayName?.takeIf(String::isNotBlank) ?: context.getString(CoreUiR.string.unknown),
        phones = listOf(ContactPhone(number, phoneType)),
        photoUri = contactPhotoStore.resolveContactPhoto(
            lookupKey = lookupKey,
            providerUri = providerPhotoUri?.takeIf(String::isNotBlank)?.let(Uri::parse),
        ),
        ringtone = ringtone?.let(Uri::parse),
    )

    private fun savedPhoneType(providerType: Int): PhoneEntity.Type = when (providerType) {
        ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE -> PhoneEntity.Type.MOBILE
        ContactsContract.CommonDataKinds.Phone.TYPE_WORK -> PhoneEntity.Type.WORK
        ContactsContract.CommonDataKinds.Phone.TYPE_HOME -> PhoneEntity.Type.HOME
        ContactsContract.CommonDataKinds.Phone.TYPE_MAIN -> PhoneEntity.Type.MAIN
        else -> PhoneEntity.Type.OTHER
    }

    suspend fun setFavorite(contactId: String, isFavorite: Boolean): ContactOptionResult =
        updateContactOption(contactId) {
            put(ContactsContract.Contacts.STARRED, if (isFavorite) 1 else 0)
        }

    suspend fun setRingtone(contactId: String, ringtone: ContactRingtone): ContactOptionResult =
        updateContactOption(contactId) {
            put(ContactsContract.Contacts.CUSTOM_RINGTONE, ringtone.toStoredValue())
        }

    private suspend fun updateContactOption(
        contactId: String,
        fillValues: ContentValues.() -> Unit,
    ): ContactOptionResult = withContext(Dispatchers.IO) {
        val providerId = contactId.toLongOrNull() ?: return@withContext ContactOptionResult.NOT_FOUND
        val updatedRows = runCatching {
            context.contentResolver.update(
                ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, providerId),
                ContentValues().apply(fillValues),
                null,
                null,
            )
        }.getOrNull()
        when (updatedRows) {
            null -> ContactOptionResult.FAILED
            0 -> ContactOptionResult.NOT_FOUND
            else -> ContactOptionResult.SAVED
        }
    }

    suspend fun blockContact(contact: Contact): Boolean = withContext(Dispatchers.IO) {
        val candidates = contact.blockCandidates()
        if (candidates.isEmpty()) {
            DiagnosticLog.warning(DiagnosticEvent.CONTACT_BLOCK_SKIPPED_NO_NUMBER)
            return@withContext false
        }

        val contactsApi = Contacts(context)
        val existing = contactsApi.queryBlockedNumbersIfSupported()
        val existingNormalized =
            existing.mapNotNull { normalizeForComparison(it.normalizedNumber ?: it.number) }
                .toMutableSet()

        var allSuccessful = true
        var actionPerformed = false

        candidates.forEach { candidate ->
            val normalizedCandidate =
                candidate.normalized ?: normalizeForComparison(candidate.original)
            if (normalizedCandidate != null && existingNormalized.contains(normalizedCandidate)) {
                return@forEach
            }

            val result = contactsApi
                .blockedNumbers()
                .insert()
                .blockedNumbers(listOf(NewBlockedNumber(number = candidate.original)))
                .commit()

            if (result.isSuccessful) {
                actionPerformed = true
                normalizedCandidate?.let { existingNormalized.add(it) }
            } else {
                allSuccessful = false
            }
        }

        allSuccessful && (actionPerformed || candidates.all { candidate ->
            val normalizedCandidate =
                candidate.normalized ?: normalizeForComparison(candidate.original)
            normalizedCandidate != null && existingNormalized.contains(normalizedCandidate)
        })
    }

    suspend fun unblockContact(contact: Contact): Boolean = withContext(Dispatchers.IO) {
        val candidates = contact.blockCandidates()
        if (candidates.isEmpty()) {
            DiagnosticLog.warning(DiagnosticEvent.CONTACT_UNBLOCK_SKIPPED_NO_NUMBER)
            return@withContext false
        }

        val contactsApi = Contacts(context)
        val existing = contactsApi.queryBlockedNumbersIfSupported()

        fun registerKey(
            map: MutableMap<String, BlockedNumber>,
            key: String?,
            entry: BlockedNumber
        ) {
            if (!key.isNullOrBlank() && !map.containsKey(key)) {
                map[key] = entry
            }
        }

        val existingByKey = mutableMapOf<String, BlockedNumber>()
        existing.forEach { blocked ->
            val normalized = normalizeForComparison(blocked.normalizedNumber ?: blocked.number)
            val digits = digitsOnly(normalized) ?: digitsOnly(blocked.normalizedNumber)
            ?: digitsOnly(blocked.number)
            registerKey(existingByKey, normalized, blocked)
            registerKey(existingByKey, digits, blocked)
            digits?.let {
                if (it.length > 10) registerKey(existingByKey, it.takeLast(10), blocked)
                if (it.length > 7) registerKey(existingByKey, it.takeLast(7), blocked)
            }
        }

        fun candidateKeys(candidate: BlockCandidate): List<String> {
            val normalizedCandidate =
                candidate.normalized ?: normalizeForComparison(candidate.original)
            val digitsCandidate = digitsOnly(normalizedCandidate) ?: digitsOnly(candidate.original)
            val keys = mutableListOf<String>()
            normalizedCandidate?.let { keys.add(it) }
            digitsCandidate?.let { keys.add(it) }
            digitsCandidate?.let {
                if (it.length > 10) keys.add(it.takeLast(10))
                if (it.length > 7) keys.add(it.takeLast(7))
            }
            return keys
        }

        val toRemove = candidates.mapNotNull { candidate ->
            candidateKeys(candidate).firstNotNullOfOrNull { key -> existingByKey[key] }
        }.distinctBy { it.id }

        if (toRemove.isEmpty()) {
            DiagnosticLog.warning(DiagnosticEvent.CONTACT_UNBLOCK_MATCH_MISSING)
            return@withContext false
        }

        val deleteResult = contactsApi
            .blockedNumbers()
            .delete()
            .blockedNumbers(toRemove)
            .commit()

        deleteResult.isSuccessful
    }

    suspend fun deleteContact(contactIds: List<Long>): Boolean = withContext(Dispatchers.IO) {
        val contactsApi = Contacts(context)
        val lookupKeys = runCatching {
            contactsApi.query()
                .where { Contact.Id `in` contactIds }
                .find()
                .map { it.lookupKey }
        }.getOrElse { emptyList() }
        val deleteResult = contactsApi.delete()
            .contactsWithId(contactIds)
            .commit()
        if (deleteResult.isSuccessful) {
            lookupKeys.forEach { lookupKey ->
                contactPhotoStore.removeContactPhoto(lookupKey)
                incomingCallBackgroundStore.remove(lookupKey)
                inCallBackgroundStore.remove(lookupKey)
            }
        }
        deleteResult.isSuccessful
    }

    suspend fun insertContact(
        contact: Contact,
        account: ContactAccount,
        favorite: Boolean?,
        additionalEmails: List<String> = emptyList(),
    ): Boolean = withContext(Dispatchers.IO) {
        val api = Contacts(context)
        commitNewContact(api, contact, writableAccountFor(api, account), favorite, additionalEmails)
            .isSuccessful
    }

    suspend fun insertContactWithPhoto(
        contact: Contact,
        account: ContactAccount,
        favorite: Boolean?,
        additionalEmails: List<String>,
        photoUri: Uri?,
    ): ContactInsertResult = withContext(Dispatchers.IO) {
        val api = Contacts(context)
        val preparedPhoto = photoUri?.let { uri ->
            ImageProcessor.prepareContactPhoto(context, uri).getOrNull()
        }
        val target = writableAccountFor(api, account)
        val result = commitNewContact(api, contact, target, favorite, additionalEmails)
        if (!result.isSuccessful) return@withContext ContactInsertResult.FAILED
        if (photoUri == null) return@withContext ContactInsertResult.INSERTED
        val inserted = result.contacts(api).firstOrNull()
        val photoSaved = preparedPhoto != null && inserted != null &&
            ContactPhotoWriter(context).write(inserted, api, preparedPhoto)
        if (photoSaved) ContactInsertResult.INSERTED else ContactInsertResult.INSERTED_WITHOUT_PHOTO
    }

    private fun commitNewContact(
        api: Contacts,
        contact: Contact,
        account: ContactAccount,
        favorite: Boolean?,
        additionalEmails: List<String>,
    ): Insert.Result = api.insert()
        .validateAccounts(false)
        .rawContact {
            setName {
                displayName = contact.name
            }

            account.toAccount()?.let(::setAccount)

            contact.phones.forEach { phone ->
                addPhone {
                    number = phone.number
                    type = phone.type
                }
            }

            (listOfNotNull(contact.email) + additionalEmails)
                .filter(String::isNotBlank)
                .distinct()
                .forEach { emailAddress ->
                    addEmail {
                        address = emailAddress
                        type = EmailEntity.Type.WORK
                    }
                }

            if (!contact.company.isNullOrBlank()) {
                setOrganization {
                    company = contact.company
                }
            }

            if (!contact.notes.isNullOrBlank()) {
                setNote {
                    note = contact.notes
                }
            }

            val contactBirthday = contact.birthday
            if (contactBirthday != null) {
                addEvent {
                    type = EventEntity.Type.BIRTHDAY
                    date = ContactUtils.longToEventDate(contactBirthday)
                }
            }

            contact.socialMedia.forEach { socialNetwork ->
                addWebsite {
                    url = socialNetwork
                }
            }

            setOptions {
                if (favorite != null) {
                    starred = favorite
                }
                customRingtone = contact.ringtone
            }
        }.commit()

    suspend fun getEmailAddresses(contactIds: List<Long>): Map<String, List<String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                Contacts(context).query()
                    .where { Contact.Id `in` contactIds }
                    .find()
                    .associate { contact ->
                        contact.id.toString() to contact.emails()
                            .mapNotNull { email -> email.address?.takeIf(String::isNotBlank) }
                            .distinct()
                            .toList()
                    }
            }.getOrElse { emptyMap() }
        }

    suspend fun getSipAddresses(contactId: String): List<String> =
        withContext(Dispatchers.IO) {
            val id = contactId.toLongOrNull() ?: return@withContext emptyList()
            try {
                Contacts(context).query()
                    .where { Contact.Id equalTo id }
                    .find()
                    .flatMap { contact ->
                        contact.sipAddresses()
                            .mapNotNull { entry -> entry.sipAddress?.trim()?.takeIf(String::isNotEmpty) }
                            .toList()
                    }
                    .distinct()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                emptyList()
            }
        }

    suspend fun findExistingContactIds(contactIds: List<Long>): Set<Long> =
        withContext(Dispatchers.IO) {
            runCatching {
                Contacts(context).query()
                    .where { Contact.Id `in` contactIds }
                    .find()
                    .map { it.id }
                    .toSet()
            }.getOrElse { contactIds.toSet() }
        }

    suspend fun resolveWritableAccount(preferred: List<ContactAccount>): ContactAccount =
        withContext(Dispatchers.IO) {
            resolveWritableAccount(Contacts(context), preferred)
        }

    private suspend fun writableAccountFor(api: Contacts, account: ContactAccount): ContactAccount =
        if (account.isLocal) account else resolveWritableAccount(api, listOf(account))

    private suspend fun resolveWritableAccount(
        api: Contacts,
        preferred: List<ContactAccount>,
    ): ContactAccount {
        if (preferred.all { it.isLocal }) return ContactAccount.LOCAL_ACCOUNT
        val writable = try {
            queryWritableAccounts(api)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            listOf(ContactAccount.LOCAL_ACCOUNT)
        }
        return ContactAccountPolicy.resolveWritable(preferred, writable)
    }

    suspend fun getIncomingCallBackground(contactId: String): ResolvedCallBackground<Uri>? =
        withContext(Dispatchers.IO) {
            try {
                val lookupKey = findLookupKey(contactId) ?: return@withContext null
                incomingCallBackgroundStore.resolve(lookupKey)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                null
            }
        }

    suspend fun updateIncomingCallBackground(
        contactId: String,
        change: IncomingCallBackgroundChange,
    ): IncomingCallBackgroundUpdateResult = withContext(Dispatchers.IO) {
        if (change == IncomingCallBackgroundChange.Unchanged) {
            return@withContext IncomingCallBackgroundUpdateResult.Success
        }
        val lookupKey = findLookupKey(contactId)
            ?: return@withContext IncomingCallBackgroundUpdateResult.ContactUnavailable
        try {
            when (change) {
                IncomingCallBackgroundChange.Unchanged ->
                    IncomingCallBackgroundUpdateResult.Success

                IncomingCallBackgroundChange.Remove -> {
                    if (incomingCallBackgroundStore.remove(lookupKey)) {
                        IncomingCallBackgroundUpdateResult.Success
                    } else {
                        IncomingCallBackgroundUpdateResult.StorageFailure
                    }
                }

                is IncomingCallBackgroundChange.Replace ->
                    incomingCallBackgroundStore.replace(lookupKey, change.sourceUri)

                is IncomingCallBackgroundChange.UsePreset ->
                    incomingCallBackgroundStore.replace(lookupKey, change.preset)
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            IncomingCallBackgroundUpdateResult.StorageFailure
        }
    }

    suspend fun getInCallBackground(contactId: String): ResolvedCallBackground<Uri>? =
        withContext(Dispatchers.IO) {
            try {
                val lookupKey = findLookupKey(contactId) ?: return@withContext null
                inCallBackgroundStore.resolve(lookupKey)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                null
            }
        }

    suspend fun updateInCallBackground(
        contactId: String,
        change: InCallBackgroundChange,
    ): InCallBackgroundUpdateResult = withContext(Dispatchers.IO) {
        if (change == InCallBackgroundChange.Unchanged) {
            return@withContext InCallBackgroundUpdateResult.Success
        }
        val lookupKey = findLookupKey(contactId)
            ?: return@withContext InCallBackgroundUpdateResult.ContactUnavailable
        try {
            when (change) {
                InCallBackgroundChange.Unchanged ->
                    InCallBackgroundUpdateResult.Success

                InCallBackgroundChange.Remove -> {
                    if (inCallBackgroundStore.remove(lookupKey)) {
                        InCallBackgroundUpdateResult.Success
                    } else {
                        InCallBackgroundUpdateResult.StorageFailure
                    }
                }

                is InCallBackgroundChange.Replace ->
                    inCallBackgroundStore.replace(lookupKey, change.sourceUri)

                is InCallBackgroundChange.UsePreset ->
                    inCallBackgroundStore.replace(lookupKey, change.preset)
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            InCallBackgroundUpdateResult.StorageFailure
        }
    }

    private fun findLookupKey(contactId: String): String? {
        if (contactId.isBlank()) return null
        return Contacts(context).query()
            .where { Contact.Id equalTo contactId }
            .find()
            .firstOrNull()
            ?.lookupKey
    }

    suspend fun findContactByPhoneNumber(contacts: List<Contact>, phoneNumber: String): Contact? =
        withContext(Dispatchers.IO) {
            val trimmedNumber = phoneNumber.trim()
            if (trimmedNumber.isEmpty()) return@withContext null

            if (trimmedNumber.contains("*") || trimmedNumber.contains("#")) {
                val cleanedSearchNumber = trimmedNumber.replace(" ", "")
                return@withContext contacts.find { contact ->
                    contact.phones.any { phone ->
                        val cleanedContactNumber = phone.number.replace(" ", "")
                        cleanedContactNumber == cleanedSearchNumber
                    }
                }
            } else {
                val normalizedSearchNumber = normalizeForComparison(trimmedNumber)
                val digitsSearchNumber =
                    digitsOnly(normalizedSearchNumber) ?: digitsOnly(trimmedNumber)

                return@withContext contacts.find { contact ->
                    contact.phones.any { phone ->
                        val normalizedContactNumber = normalizeForComparison(phone.number)
                        val digitsContactNumber =
                            digitsOnly(normalizedContactNumber) ?: digitsOnly(phone.number)

                        val normalizedMatches = if (
                            normalizedSearchNumber != null && normalizedContactNumber != null
                        ) {
                            areNumbersEquivalent(
                                normalizedSearchNumber,
                                normalizedContactNumber
                            )
                        } else {
                            false
                        }

                        val digitsMatches = if (
                            digitsSearchNumber != null && digitsContactNumber != null
                        ) {
                            when {
                                digitsContactNumber == digitsSearchNumber -> true
                                digitsSearchNumber.length >= MIN_DIGIT_MATCH &&
                                        digitsContactNumber.length >= MIN_DIGIT_MATCH -> {
                                    digitsContactNumber.endsWith(digitsSearchNumber) ||
                                            digitsSearchNumber.endsWith(digitsContactNumber)
                                }

                                else -> false
                            }
                        } else {
                            false
                        }

                        normalizedMatches || digitsMatches
                    }
                }
            }
        }

    suspend fun getBlockedNumberInfos(contacts: List<Contact>): List<BlockedNumberInfo> =
        withContext(Dispatchers.IO) {
            val contactsApi = Contacts(context)
            val blockedEntries = contactsApi.queryBlockedNumbersIfSupported()
            if (blockedEntries.isEmpty()) return@withContext emptyList()

            val contactByNormalized = mutableMapOf<String, Contact>()
            val contactByDigits = mutableMapOf<String, Contact>()
            contacts.forEach { contact ->
                contact.phones.forEach { phone ->
                    val normalized = normalizeForComparison(phone.number)
                    normalized?.let { contactByNormalized.putIfAbsent(it, contact) }

                    val digitsOnly = digitsOnly(normalized) ?: digitsOnly(phone.number)
                    if (!digitsOnly.isNullOrEmpty()) {
                        contactByDigits.putIfAbsent(digitsOnly, contact)
                        if (digitsOnly.length > 10) {
                            contactByDigits.putIfAbsent(digitsOnly.takeLast(10), contact)
                        }
                        if (digitsOnly.length > 7) {
                            contactByDigits.putIfAbsent(digitsOnly.takeLast(7), contact)
                        }
                    }
                }
            }

            blockedEntries.map { entry ->
                val normalized = normalizeForComparison(entry.normalizedNumber ?: entry.number)
                val display = entry.number ?: entry.normalizedNumber ?: normalized ?: ""
                val digitsOnly = digitsOnly(normalized) ?: digitsOnly(entry.normalizedNumber)
                ?: digitsOnly(entry.number)
                val associatedContact = normalized?.let { contactByNormalized[it] }
                    ?: digitsOnly?.let { digits ->
                        contactByDigits[digits]
                            ?: if (digits.length > 10) contactByDigits[digits.takeLast(10)] else null
                    }
                val entryId = entry.id

                BlockedNumberInfo(
                    id = entryId,
                    displayNumber = display.ifBlank { normalized ?: "" },
                    normalizedNumber = normalized,
                    contact = associatedContact
                )
            }.sortedWith(
                compareBy(
                    { it.contact?.name ?: it.displayNumber },
                    { it.displayNumber }
                ))
        }

    suspend fun blockNumber(number: String): Boolean =
        withContext(Dispatchers.IO) {
            val contactsApi = Contacts(context)
            val alreadyBlocked = contactsApi.queryBlockedNumbersIfSupported().any { entry ->
                BlockedNumberMatchPolicy.isSameSubscriber(number, entry.number) ||
                    BlockedNumberMatchPolicy.isSameSubscriber(number, entry.normalizedNumber)
            }
            if (alreadyBlocked) return@withContext true

            contactsApi
                .blockedNumbers()
                .insert()
                .blockedNumbers(listOf(NewBlockedNumber(number = number)))
                .commit()
                .isSuccessful
        }

    suspend fun unblockNumber(number: String): Boolean =
        withContext(Dispatchers.IO) {
            val contactsApi = Contacts(context)
            val blockedEntries = contactsApi.queryBlockedNumbersIfSupported()
            if (blockedEntries.isEmpty()) return@withContext false

            val toRemove = blockedEntries.filter { entry ->
                entry.number == number ||
                    BlockedNumberMatchPolicy.isSameSubscriber(number, entry.normalizedNumber ?: entry.number)
            }

            if (toRemove.isEmpty()) return@withContext false

            contactsApi
                .blockedNumbers()
                .delete()
                .blockedNumbers(toRemove)
                .commit()
                .isSuccessful
        }

    private fun areNumbersEquivalent(first: String, second: String): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val defaultIso = resolveDefaultCountryIso()
            try {
                if (PhoneNumberUtils.areSamePhoneNumber(first, second, defaultIso)) {
                    return true
                }
            } catch (_: Throwable) {
                DiagnosticLog.warning(DiagnosticEvent.CONTACT_PHONE_COMPARE_FAILED)
            }
        } else {
            @Suppress("DEPRECATION")
            if (PhoneNumberUtils.compare(first, second)) return true
        }
        return first == second || first.trimStart('+') == second.trimStart('+')
    }

    private fun resolveDefaultCountryIso(): String {
        val telephonyManager =
            context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        val simIso = telephonyManager?.simCountryIso?.takeIf { it.isNotBlank() }
        val networkIso = telephonyManager?.networkCountryIso?.takeIf { it.isNotBlank() }
        val localeIso = context.resources.configuration.locales.takeIf { it.size() > 0 }
            ?.get(0)
            ?.country
            ?.takeIf { it.isNotBlank() }
        val fallbackIso = Locale.getDefault().country.takeIf { it.isNotBlank() }

        return listOfNotNull(simIso, networkIso, localeIso, fallbackIso)
            .firstOrNull()
            ?.uppercase(Locale.US)
            ?: Locale.US.country
    }

    private fun buildComparisonKeys(rawNumber: String?): Set<String> {
        val normalized = normalizeForComparison(rawNumber)
        return BlockedNumberMatchPolicy.keys(rawNumber, normalized)
    }
}

enum class ContactOptionResult {
    SAVED,
    NOT_FOUND,
    FAILED,
}

enum class ContactInsertResult {
    INSERTED,
    INSERTED_WITHOUT_PHOTO,
    FAILED,
}

internal fun ContactsCoreContact.toAppContact(
    unknownName: String,
    resolvedPhotoUri: Uri? = photoUri,
): Contact {
    val idStr = id.toString()
    val name = displayNamePrimary ?: unknownName
    val accounts = rawContacts.map { ContactAccount.fromAccount(it.account) }
    val birthday = events().firstOrNull { it.type == EventEntity.Type.BIRTHDAY }?.date
    val phonesFiltered = getPhonesFiltered(phones().toList())
    val email = emails().firstOrNull()?.address
    val company = organizations().firstOrNull()?.company
    val notes = noteList().firstOrNull()?.note
    val isFavorite = options?.starred ?: false
    val ringtone = options?.customRingtone
    val contact = Contact(
        id = idStr,
        name = name,
        accounts = accounts,
        birthday = birthday?.let { ContactUtils.eventDateToLong(it) },
        phones = phonesFiltered,
        photoUri = resolvedPhotoUri,
        remotePhotoUri = null,
        email = email,
        company = company,
        notes = notes,
        socialMedia = websiteList().filter { it.url != null }.map { it.url!! },
        isFavorite = isFavorite,
        ringtone = ringtone
    )

    DiagnosticLog.debug(DiagnosticEvent.CONTACT_LOOKUP_COMPLETED)

    return contact
}

private val CONTACT_LIST_FIELDS = listOf(
    Fields.Contact.LookupKey,
    Fields.Contact.DisplayNamePrimary,
    Fields.Contact.PhotoUri,
    Fields.Contact.Options.Starred,
    Fields.Contact.Options.CustomRingtone,
    Fields.Phone.Type,
    Fields.Phone.Label,
    Fields.Phone.Number,
    Fields.Phone.NormalizedNumber,
    Fields.Email.Address,
    Fields.Event.Type,
    Fields.Event.Date,
    Fields.Organization.Company,
    Fields.Note.Note,
    Fields.Website.Url,
)

private fun getPhonesFiltered(phones: List<Phone>): List<ContactPhone> {
    val distinctPhones = phones
        .filter { it.number != null }
        .map { phone ->
            val cleanNumber = phone.number!!.replace(" ", "")
            val cleanNormalized = phone.normalizedNumber?.replace(" ", "")

            val numberWithoutCountryCode =
                if (cleanNumber.startsWith("+") && cleanNumber.length > 3) {
                    cleanNumber.substring(3)
                } else cleanNumber

            val normalizedWithoutCountryCode =
                if (cleanNormalized != null && cleanNormalized.startsWith("+") && cleanNormalized.length > 3) {
                    cleanNormalized.substring(3)
                } else cleanNormalized

            Triple(
                cleanNumber,
                numberWithoutCountryCode,
                normalizedWithoutCountryCode
            ) to phone.type
        }
        .distinctBy {
            setOf(it.first.second, it.first.third).filterNotNull()
        }

    return distinctPhones.map {
        ContactPhone(it.first.first, it.second)
    }
}

private fun isContactBlocked(contact: Contact, blockedNumbers: List<String>): Boolean =
    contact.phones.any { phone ->
        blockedNumbers.any { blocked -> BlockedNumberMatchPolicy.isSameSubscriber(phone.number, blocked) }
    }

private data class BlockCandidate(
    val original: String,
    val normalized: String?
)

private fun Contact.blockCandidates(): List<BlockCandidate> {
    return phones.mapNotNull { phone ->
        val raw = phone.number.trim()
        if (raw.isEmpty()) return@mapNotNull null
        val sanitized = sanitizeNumberForBlocking(raw) ?: return@mapNotNull null
        val normalized = normalizeForComparison(raw)
        BlockCandidate(
            original = sanitized,
            normalized = normalized
        )
    }.distinctBy { it.normalized ?: it.original }
}

private fun sanitizeNumberForBlocking(number: String): String? {
    val cleaned = number.replace("[^0-9+]".toRegex(), "")
    return cleaned.takeIf { it.isNotBlank() }
}

private fun normalizeForComparison(number: String?): String? {
    if (number.isNullOrBlank()) return null
    return PhoneNumberUtils.normalizeNumber(number)?.takeIf { it.isNotBlank() }
}


private fun digitsOnly(value: String?): String? {
    if (value.isNullOrBlank()) return null
    val digits = value.filter { it.isDigit() }
    return digits.takeIf { it.isNotBlank() }
}

private fun Contacts.queryBlockedNumbersIfSupported(): List<BlockedNumber> {
    return blockedNumbers().query().find()
}
