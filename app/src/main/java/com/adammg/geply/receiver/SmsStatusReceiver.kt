package com.adammg.geply.receiver

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.adammg.geply.data.GeplyRepository
import com.adammg.geply.engine.SmsSenderEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsStatusReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val messageId = intent.getStringExtra(SmsSenderEngine.EXTRA_MESSAGE_ID) ?: return

        val repository = GeplyRepository(context.applicationContext)

        val status = when (action) {
            SmsSenderEngine.ACTION_SMS_SENT -> {
                if (resultCode == Activity.RESULT_OK) "Sent" else "Failed to Send"
            }
            SmsSenderEngine.ACTION_SMS_DELIVERED -> {
                if (resultCode == Activity.RESULT_OK) "Delivered" else "Delivery Failed"
            }
            else -> return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                repository.updateSmsStatus(messageId, status)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
