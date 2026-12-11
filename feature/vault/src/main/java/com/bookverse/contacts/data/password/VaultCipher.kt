package com.bookverse.contacts.data.password

import android.content.Context
import com.bookverse.contacts.security.CryptoManager

interface VaultCipher {
    fun isKeyAvailable(): Boolean
    fun encrypt(data: ByteArray?): ByteArray?
    fun decrypt(blob: ByteArray?): ByteArray?
    fun resetKey()
}

internal class KeystoreVaultCipher(private val context: Context) : VaultCipher {
    override fun isKeyAvailable(): Boolean = CryptoManager.isKeyAvailable(context)
    override fun encrypt(data: ByteArray?): ByteArray? = CryptoManager.encrypt(context, data)
    override fun decrypt(blob: ByteArray?): ByteArray? = CryptoManager.decrypt(context, blob)
    override fun resetKey() = CryptoManager.resetKey(context)
}
