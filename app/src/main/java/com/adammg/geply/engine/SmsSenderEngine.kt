package com.adammg.geply.engine

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.telephony.SmsManager
import android.telephony.SubscriptionManager
import androidx.core.content.ContextCompat

object SmsSenderEngine {

    const val ACTION_SMS_SENT = "com.adammg.geply.SMS_SENT"
    const val ACTION_SMS_DELIVERED = "com.adammg.geply.SMS_DELIVERED"
    const val EXTRA_MESSAGE_ID = "extra_message_id"

    fun sendSms(
        context: Context,
        destinationAddress: String,
        messageText: String,
        messageId: String,
        preferredSimSlot: Int = 1
    ): Result<String> {
        return try {
            val smsManager = getSmsManagerForSlot(context, preferredSimSlot)

            val sentIntent = Intent(ACTION_SMS_SENT).apply {
                putExtra(EXTRA_MESSAGE_ID, messageId)
            }
            val sentPI = PendingIntent.getBroadcast(
                context,
                messageId.hashCode(),
                sentIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val deliveredIntent = Intent(ACTION_SMS_DELIVERED).apply {
                putExtra(EXTRA_MESSAGE_ID, messageId)
            }
            val deliveredPI = PendingIntent.getBroadcast(
                context,
                messageId.hashCode() + 1,
                deliveredIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val parts = smsManager.divideMessage(messageText)

            if (parts.size > 1) {
                val sentPIs = ArrayList<PendingIntent>().apply { repeat(parts.size) { add(sentPI) } }
                val deliveredPIs = ArrayList<PendingIntent>().apply { repeat(parts.size) { add(deliveredPI) } }
                smsManager.sendMultipartTextMessage(destinationAddress, null, parts, sentPIs, deliveredPIs)
            } else {
                smsManager.sendTextMessage(destinationAddress, null, messageText, sentPI, deliveredPI)
            }

            Result.success(messageId)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    private fun getSmsManagerForSlot(context: Context, preferredSlot: Int): SmsManager {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val defaultSmsManager = context.getSystemService(SmsManager::class.java)
            val subManager = context.getSystemService(SubscriptionManager::class.java)
            if (subManager != null) {
                try {
                    val activeSubs = if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_PHONE_STATE) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                        subManager.activeSubscriptionInfoList
                    } else null

                    if (!activeSubs.isNullOrEmpty()) {
                        val subInfo = activeSubs.firstOrNull { it.simSlotIndex + 1 == preferredSlot } ?: activeSubs.first()
                        return defaultSmsManager.createForSubscriptionId(subInfo.subscriptionId)
                    }
                } catch (e: Exception) {
                    // Fallback to default
                }
            }
            return defaultSmsManager
        } else {
            @Suppress("DEPRECATION")
            return SmsManager.getDefault()
        }
    }
}
