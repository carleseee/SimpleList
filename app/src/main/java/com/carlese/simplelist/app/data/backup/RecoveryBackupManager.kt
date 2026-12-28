package com.carlese.simplelist.app.data.backup

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.carlese.simplelist.app.data.security.ObjectSecurity
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

sealed interface RecoverySyncOutcome {
    /** Number of objects restored (restore) or 1 when a phrase was backed up. */
    data class Success(val count: Int) : RecoverySyncOutcome
    data object NoData : RecoverySyncOutcome
    data class NeedsConsent(val pendingIntent: PendingIntent) : RecoverySyncOutcome
    data class Failed(val message: String) : RecoverySyncOutcome
}

/**
 * Keeps the personal recovery phrase in the user's private Google Drive app-data folder,
 * so reinstalling the app can restore the vault key and all owned content keys.
 */
class RecoveryBackupManager(
    context: Context,
    private val security: ObjectSecurity,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private val appContext = context.applicationContext
    private val mutex = Mutex()

    @Volatile
    private var accessToken: String? = null

    suspend fun completeConsent(data: Intent?): Boolean {
        val token = DriveRecoveryClient.extractTokenFromIntent(appContext, data).getOrNull()
            ?: return false
        accessToken = token
        return true
    }

    suspend fun restore(): RecoverySyncOutcome = mutex.withLock {
        val uid = auth.currentUser?.takeIf { !it.isAnonymous }?.uid
            ?: return@withLock RecoverySyncOutcome.Failed("Utente non autenticato.")
        when (val outcome = authorize()) {
            is DriveAuthOutcome.NeedsConsent -> RecoverySyncOutcome.NeedsConsent(outcome.pendingIntent)
            is DriveAuthOutcome.Error -> RecoverySyncOutcome.Failed(outcome.message)
            is DriveAuthOutcome.Authorized -> {
                runCatching { restoreWithToken(outcome.accessToken, uid) }.getOrElse { error ->
                    if (error is DriveUnauthorizedException) {
                        DriveRecoveryClient.clearCachedToken(appContext, outcome.accessToken)
                        accessToken = null
                        when (val retry = authorize()) {
                            is DriveAuthOutcome.Authorized ->
                                runCatching { restoreWithToken(retry.accessToken, uid) }
                                    .getOrElse { RecoverySyncOutcome.Failed(it.localizedMessage ?: "Drive error") }
                            is DriveAuthOutcome.NeedsConsent -> RecoverySyncOutcome.NeedsConsent(retry.pendingIntent)
                            is DriveAuthOutcome.Error -> RecoverySyncOutcome.Failed(retry.message)
                        }
                    } else {
                        RecoverySyncOutcome.Failed(error.localizedMessage ?: "Drive error")
                    }
                }
            }
        }
    }

    suspend fun backup(): RecoverySyncOutcome = mutex.withLock {
        val uid = auth.currentUser?.takeIf { !it.isAnonymous }?.uid
            ?: return@withLock RecoverySyncOutcome.Failed("Utente non autenticato.")
        when (val outcome = authorize()) {
            is DriveAuthOutcome.NeedsConsent -> RecoverySyncOutcome.NeedsConsent(outcome.pendingIntent)
            is DriveAuthOutcome.Error -> RecoverySyncOutcome.Failed(outcome.message)
            is DriveAuthOutcome.Authorized -> {
                runCatching { backupWithToken(outcome.accessToken, uid) }.getOrElse { error ->
                    if (error is DriveUnauthorizedException) {
                        DriveRecoveryClient.clearCachedToken(appContext, outcome.accessToken)
                        accessToken = null
                        when (val retry = authorize()) {
                            is DriveAuthOutcome.Authorized ->
                                runCatching { backupWithToken(retry.accessToken, uid) }
                                    .getOrElse { RecoverySyncOutcome.Failed(it.localizedMessage ?: "Drive error") }
                            is DriveAuthOutcome.NeedsConsent -> RecoverySyncOutcome.NeedsConsent(retry.pendingIntent)
                            is DriveAuthOutcome.Error -> RecoverySyncOutcome.Failed(retry.message)
                        }
                    } else {
                        RecoverySyncOutcome.Failed(error.localizedMessage ?: "Drive error")
                    }
                }
            }
        }
    }

    private suspend fun authorize(): DriveAuthOutcome {
        accessToken?.let { return DriveAuthOutcome.Authorized(it) }
        val outcome = DriveRecoveryClient.authorizeSilently(appContext)
        if (outcome is DriveAuthOutcome.Authorized) accessToken = outcome.accessToken
        return outcome
    }

    private suspend fun restoreWithToken(token: String, uid: String): RecoverySyncOutcome {
        val file = DriveRecoveryClient.read(token) ?: return RecoverySyncOutcome.NoData
        val payload = RecoveryBackupPayload.decode(file.content) ?: return RecoverySyncOutcome.NoData
        if (payload.uid != uid) {
            return RecoverySyncOutcome.Failed("Backup di un altro account Google.")
        }
        val restored = security.restoreVaultWithPhrase(uid, payload.recoveryPhrase)
            ?: return RecoverySyncOutcome.Failed("Frase di recupero non valida.")
        return RecoverySyncOutcome.Success(restored)
    }

    private suspend fun backupWithToken(token: String, uid: String): RecoverySyncOutcome {
        val phrase = security.ensureRecoveryPhrase(uid)
            ?: return RecoverySyncOutcome.Failed("Recupero richiesto su questo dispositivo.")
        val file = DriveRecoveryClient.read(token)
        val existing = file?.let { RecoveryBackupPayload.decode(it.content) }
        if (existing != null && existing.uid != uid) {
            return RecoverySyncOutcome.Failed("Backup di un altro account Google.")
        }
        if (existing?.recoveryPhrase == phrase) {
            return RecoverySyncOutcome.Success(0)
        }
        val payload = RecoveryBackupPayload.encode(uid, phrase)
        withContext(Dispatchers.IO) {
            DriveRecoveryClient.write(token, file?.id, payload)
        }
        return RecoverySyncOutcome.Success(1)
    }
}
