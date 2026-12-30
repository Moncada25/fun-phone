package com.bookverse.contacts.utils

import android.graphics.Bitmap
import androidx.core.graphics.createBitmap
import com.bookverse.contacts.data.model.Contact
import com.google.gson.GsonBuilder
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.util.EnumMap

internal fun contactQrBitmap(contact: Contact): Bitmap {
    val contactMap = mutableMapOf<String, Any?>()
    contactMap["name"] = contact.name
    contactMap["phones"] = contact.phones
    contactMap["birthday"] = contact.birthday
    contactMap["email"] = contact.email
    contactMap["company"] = contact.company
    contactMap["isFavorite"] = contact.isFavorite
    contactMap["socialMedia"] = contact.socialMedia
    contactMap["remotePhotoUri"] = null
    val gson = GsonBuilder().create()
    val contactJson = ContactUtils.CONTACT_OBJECT + gson.toJson(contactMap)
    val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java)
    hints[EncodeHintType.MARGIN] = 1
    hints[EncodeHintType.ERROR_CORRECTION] = ErrorCorrectionLevel.H
    hints[EncodeHintType.CHARACTER_SET] = "UTF-8"
    val writer = QRCodeWriter()
    val bitMatrix =
        writer.encode(contactJson, BarcodeFormat.QR_CODE, 512, 512, hints)
    val width = bitMatrix.width
    val height = bitMatrix.height
    val pixels = IntArray(width * height)
    for (y in 0 until height) {
        for (x in 0 until width) {
            pixels[y * width + x] =
                if (bitMatrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
        }
    }

    return createBitmap(width, height).apply { setPixels(pixels, 0, width, 0, 0, width, height) }
}
