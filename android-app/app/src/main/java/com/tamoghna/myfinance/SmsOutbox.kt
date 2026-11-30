package com.tamoghna.myfinance

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Persists only filtered SMS, encrypted per row with a non-exportable Android Keystore key. */
internal class SmsOutbox(context: Context) : SQLiteOpenHelper(context, "sms_outbox.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE outbox (fingerprint TEXT PRIMARY KEY, payload BLOB NOT NULL, queued_at INTEGER NOT NULL, sent INTEGER NOT NULL DEFAULT 0)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    @Synchronized
    fun enqueue(sender: String, text: String, sentStamp: Long, receivedStamp: Long): Boolean {
        val fingerprint = sha256("$sender\u001f$sentStamp\u001f$text")
        val json = JSONObject().put("from", sender).put("text", text).put("sentStamp", sentStamp).put("receivedStamp", receivedStamp)
        val values = android.content.ContentValues().apply {
            put("fingerprint", fingerprint)
            put("payload", encrypt(json.toString().toByteArray(Charsets.UTF_8)))
            put("queued_at", System.currentTimeMillis())
        }
        val id = writableDatabase.insertWithOnConflict("outbox", null, values, SQLiteDatabase.CONFLICT_IGNORE)
        return if (id >= 0) true else {
            writableDatabase.execSQL("DELETE FROM outbox WHERE queued_at < ?", arrayOf(System.currentTimeMillis() - DEDUPE_RETENTION_MS))
            false
        }
    }

    @Synchronized
    fun next(): Pair<String, JSONObject>? = readableDatabase.rawQuery(
        "SELECT fingerprint,payload FROM outbox WHERE sent=0 ORDER BY queued_at LIMIT 1", null,
    ).use { cursor ->
        if (!cursor.moveToFirst()) null
        else cursor.getString(0) to JSONObject(String(decrypt(cursor.getBlob(1)), Charsets.UTF_8))
    }

    @Synchronized
    fun markSent(fingerprint: String) {
        writableDatabase.execSQL("UPDATE outbox SET sent=1, payload=x'' WHERE fingerprint=?", arrayOf(fingerprint))
        writableDatabase.execSQL("DELETE FROM outbox WHERE queued_at < ?", arrayOf(System.currentTimeMillis() - DEDUPE_RETENTION_MS))
    }

    @Synchronized
    fun pendingCount(): Int = readableDatabase.rawQuery("SELECT COUNT(*) FROM outbox WHERE sent=0", null).use {
        if (it.moveToFirst()) it.getInt(0) else 0
    }

    companion object {
        private const val KEY_ALIAS = "my-finance-sms-outbox"
        private const val DIAGNOSTICS_PREFS = "sms_filter_counts"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val IV_BYTES = 12
        private const val TAG_BITS = 128
        private const val DEDUPE_RETENTION_MS = 30L * 24 * 60 * 60 * 1000

        @Synchronized
        fun record(context: Context, event: String, amount: Int = 1) {
            val prefs = context.getSharedPreferences(DIAGNOSTICS_PREFS, Context.MODE_PRIVATE)
            val today = java.time.LocalDate.now().toString()
            val editor = prefs.edit()
            if (prefs.getString("day", "") != today) {
                editor.clear().putString("day", today)
            }
            val key = "count_$event"
            editor.putInt(key, (if (prefs.getString("day", "") == today) prefs.getInt(key, 0) else 0) + amount)
                .commit()
        }

        private fun todayCount(context: Context, key: String): Int {
            val prefs = context.getSharedPreferences(DIAGNOSTICS_PREFS, Context.MODE_PRIVATE)
            return if (prefs.getString("day", "") == java.time.LocalDate.now().toString()) prefs.getInt(key, 0) else 0
        }

        fun receivedToday(context: Context): Int = todayCount(context, "count_received")
        fun allowlistedToday(context: Context): Int = todayCount(context, "count_allowlisted")
        fun rejectedToday(context: Context): Int = todayCount(context, "count_sender_rejected")
        fun emptyToday(context: Context): Int = todayCount(context, "count_empty_body") + todayCount(context, "count_empty_pdu")
        fun queuedToday(context: Context): Int = todayCount(context, "count_queued")
        fun duplicatesToday(context: Context): Int = todayCount(context, "count_duplicate")

        fun filteredToday(context: Context): Int {
            return todayCount(context, "count_filtered")
        }

        fun queueErrorsToday(context: Context): Int {
            return todayCount(context, "count_queue_errors")
        }
    }

    private fun encrypt(clear: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, key()) }
        return cipher.iv + cipher.doFinal(clear)
    }

    private fun decrypt(packed: ByteArray): ByteArray {
        require(packed.size > IV_BYTES)
        return Cipher.getInstance(TRANSFORMATION).run {
            init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, packed, 0, IV_BYTES))
            doFinal(packed.copyOfRange(IV_BYTES, packed.size))
        }
    }

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true).build())
        }.generateKey()
    }

    private fun sha256(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

}

