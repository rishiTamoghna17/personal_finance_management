package com.tamoghna.myfinance

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Receives only new SMS broadcasts; it never reads the phone's existing inbox. */
class IncomingSmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
                val received = System.currentTimeMillis()
                SmsOutbox.record(context, "received", messages.size.coerceAtLeast(1))
                if (messages.isEmpty()) SmsOutbox.record(context, "empty_pdu")
                messages.groupBy { message ->
                    val rawSender = message.originatingAddress.orEmpty().trim()
                    val displaySender = message.displayOriginatingAddress.orEmpty().trim()
                    when {
                        BANK_SENDER.containsMatchIn(rawSender) -> rawSender
                        BANK_SENDER.containsMatchIn(displaySender) -> displaySender
                        else -> rawSender
                    }
                }.forEach { (sender, parts) ->
                    if (sender.isBlank() || !BANK_SENDER.containsMatchIn(sender.trim())) {
                        SmsOutbox.record(context, "sender_rejected")
                        return@forEach
                    }
                    SmsOutbox.record(context, "allowlisted")
                    // Broadcast PDU order is the multipart order; indexOnIcc is normally -1
                    // for newly received messages and is not a reliable sorting key.
                    val body = parts.joinToString("") { it.messageBody.orEmpty() }
                    if (body.isBlank()) {
                        SmsOutbox.record(context, "empty_body")
                        return@forEach
                    }
                    if (OnDeviceSmsFilter.isSecret(body)) {
                        SmsOutbox.record(context, "filtered")
                        return@forEach
                    }
                    val sent = parts.minOfOrNull { it.timestampMillis } ?: received
                    if (SmsOutbox(context).enqueue(sender, body, sent, received)) {
                        SmsOutbox.record(context, "queued")
                        SmsUploadScheduler.enqueue(context)
                    } else {
                        SmsOutbox.record(context, "duplicate")
                    }
                }
            } catch (_: Exception) {
                // Deliberately omit message text, sender and credentials from logs.
                SmsOutbox.record(context, "queue_errors")
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private val BANK_SENDER = Regex("(?i)-(HDFCBK|HDFCBN|HSBCIN|AXISBK|SBIUPI|SBIPSG|ATMSBI|CBSSBI|SBIINB|ICICIT|SBICRD|MYSBIC)(-[A-Z])?$")
    }
}

internal object SmsUploadScheduler {
    fun enqueue(context: Context) {
        val request = OneTimeWorkRequestBuilder<SmsUploadWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(androidx.work.BackoffPolicy.EXPONENTIAL, 30, java.util.concurrent.TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork("sms-outbox-upload", ExistingWorkPolicy.APPEND_OR_REPLACE, request)
    }
}

