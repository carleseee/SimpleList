package com.carlese.simplelist.app.data.backup

import org.json.JSONObject

data class RecoveryBackupData(
    val uid: String,
    val recoveryPhrase: String
)

/**
 * Private Drive app-data payload: { version, uid, updatedAt, recoveryPhrase }.
 */
object RecoveryBackupPayload {
    private const val VERSION = 1

    fun encode(
        uid: String,
        recoveryPhrase: String,
        updatedAt: Long = System.currentTimeMillis()
    ): String = JSONObject().apply {
        put("version", VERSION)
        put("uid", uid)
        put("updatedAt", updatedAt)
        put("recoveryPhrase", recoveryPhrase)
    }.toString()

    fun decode(raw: String?): RecoveryBackupData? {
        if (raw.isNullOrBlank()) return null
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val uid = json.optString("uid").takeIf { it.isNotBlank() } ?: return null
        val phrase = json.optString("recoveryPhrase").takeIf { it.isNotBlank() } ?: return null
        return RecoveryBackupData(uid = uid, recoveryPhrase = phrase)
    }
}
