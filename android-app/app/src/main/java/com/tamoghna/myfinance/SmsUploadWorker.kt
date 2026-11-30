package com.tamoghna.myfinance

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class SmsUploadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val credentials = BridgeCredentials(applicationContext)
        if (!credentials.hasToken() || !credentials.hasSmsHmacSecret()) return Result.failure()
        val outbox = SmsOutbox(applicationContext)
        return try {
            while (true) {
                val next = outbox.next() ?: break
                BridgeApi(credentials).ingestSms(next.second)
                outbox.markSent(next.first)
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

