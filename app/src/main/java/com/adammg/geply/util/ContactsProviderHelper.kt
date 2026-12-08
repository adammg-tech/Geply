package com.adammg.geply.util

import android.content.Context
import android.provider.ContactsContract
import com.adammg.geply.data.DeviceContact

object ContactsProviderHelper {

    fun loadDeviceContacts(context: Context): List<DeviceContact> {
        val contactMap = mutableMapOf<String, MutableDeviceContactBuilder>()

        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.PHOTO_URI
        )

        try {
            val cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )

            cursor?.use { c ->
                val lookupIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY)
                val nameIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numberIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val photoIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)

                while (c.moveToNext()) {
                    val lookupKey = c.getString(lookupIdx) ?: continue
                    val name = c.getString(nameIdx) ?: "Unknown Contact"
                    val rawNumber = c.getString(numberIdx) ?: ""
                    val photoUri = c.getString(photoIdx)

                    if (rawNumber.isBlank()) continue

                    val builder = contactMap.getOrPut(lookupKey) {
                        MutableDeviceContactBuilder(
                            lookupKey = lookupKey,
                            displayName = name,
                            photoUri = photoUri
                        )
                    }
                    if (!builder.phoneNumbers.contains(rawNumber)) {
                        builder.phoneNumbers.add(rawNumber)
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return contactMap.values.map { builder ->
            DeviceContact(
                lookupKey = builder.lookupKey,
                displayName = builder.displayName,
                phoneNumbers = builder.phoneNumbers.toList(),
                photoUri = builder.photoUri
            )
        }
    }

    private data class MutableDeviceContactBuilder(
        val lookupKey: String,
        val displayName: String,
        val photoUri: String?,
        val phoneNumbers: MutableList<String> = mutableListOf()
    )
}
