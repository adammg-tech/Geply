package com.adammg.geply.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.adammg.geply.data.GeplyRepository
import com.adammg.geply.data.SmsLogMessage
import com.adammg.geply.engine.SmsCommandDispatcher
import com.adammg.geply.util.PhoneNumberUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.*

class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED) {
            return
        }

        if (action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        val senderRaw = messages[0].originatingAddress ?: return
        val fullBody = messages.joinToString("") { it.messageBody ?: "" }.trim()

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = GeplyRepository(context.applicationContext)
                val normalizedSender = PhoneNumberUtils.normalize(senderRaw)
                val allContacts = repository.getAllContactsSync()
                val matchingContact = allContacts.firstOrNull { contact ->
                    contact.phoneNumbers.any { num -> PhoneNumberUtils.isSameNumber(num, normalizedSender) }
                }
                val contactName = matchingContact?.displayName ?: "Unknown ($senderRaw)"

                // Log incoming SMS command
                repository.addSmsLog(
                    SmsLogMessage(
                        id = UUID.randomUUID().toString(),
                        contactName = contactName,
                        phoneNumber = senderRaw,
                        command = fullBody.take(30),
                        replyText = fullBody,
                        status = "Received",
                        timestamp = System.currentTimeMillis(),
                        isIncoming = true
                    )
                )

                // Dispatch command
                SmsCommandDispatcher.handleIncomingSms(context, senderRaw, fullBody)
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
