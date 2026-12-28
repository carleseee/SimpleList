package com.carlese.simplelist.app.data.security
import androidx.core.content.edit

import android.content.Context
import com.carlese.simplelist.app.R
import com.carlese.simplelist.app.data.model.ShareTarget
import com.carlese.simplelist.app.util.localizedString
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class ObjectKeyUnavailableException : Exception("Object key unavailable on this device")

/**
 * E2EE lifecycle for shared objects (lists, to-do lists, notes):
 * - every object has its own random AES-256-GCM key;
 * - the key is wrapped with the RSA public key of every member device;
 * - the owner also keeps a copy wrapped with their personal vault key, so a
 *   recovery phrase restores private content on a new device.
 */
class ObjectSecurity(
    context: Context,
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val guestUid: String? = null
) {
    private val appContext = context.applicationContext
    private val deviceKeys = DeviceKeyManager(appContext)
    private val keyStore = ObjectKeyStore(appContext)
    private val vaultPrefs = appContext.getSharedPreferences("simplelist_vault", Context.MODE_PRIVATE)
    private val keyMutex = Mutex()
    // Avoids an Android Keystore decrypt for every document on every snapshot emission.
    private val memoryObjectKeys = ConcurrentHashMap<String, ByteArray>()
    private val memoryVaultKeys = ConcurrentHashMap<String, ByteArray>()

    val deviceId: String get() = deviceKeys.deviceId

    private fun msg(id: Int): String = appContext.localizedString(id)

    private fun currentUid(): String? =
        auth.currentUser?.takeIf { !it.isAnonymous }?.uid ?: guestUid

    fun cacheKey(target: ShareTarget, objectId: String): String = "${target.collection}:$objectId"

    private fun vaultKeyKey(uid: String): String = "vault:$uid"

    fun newObjectKey(): ByteArray = ContentCrypto.newObjectKey()

    fun cachedObjectKey(target: ShareTarget, objectId: String): ByteArray? {
        val storageKey = cacheKey(target, objectId)
        memoryObjectKeys[storageKey]?.let { return it }
        val loaded = keyStore.load(storageKey) ?: return null
        memoryObjectKeys[storageKey] = loaded
        return loaded
    }

    fun saveObjectKey(target: ShareTarget, objectId: String, key: ByteArray) {
        val storageKey = cacheKey(target, objectId)
        memoryObjectKeys[storageKey] = key
        keyStore.save(storageKey, key)
    }

    fun clearObjectKey(target: ShareTarget, objectId: String) {
        val storageKey = cacheKey(target, objectId)
        memoryObjectKeys.remove(storageKey)
        keyStore.clear(storageKey)
    }

    fun cachedVaultKey(uid: String): ByteArray? {
        val key = vaultKeyKey(uid)
        memoryVaultKeys[key]?.let { return it }
        val loaded = keyStore.load(key) ?: return null
        memoryVaultKeys[key] = loaded
        return loaded
    }

    fun saveVaultKey(uid: String, key: ByteArray) {
        val keyName = vaultKeyKey(uid)
        memoryVaultKeys[keyName] = key
        keyStore.save(keyName, key)
    }

    fun encryptedFields(key: ByteArray, fields: Map<String, Any?>): Map<String, Any?> {
        val encrypted = ContentCrypto.encrypt(key, fields)
        return mapOf(
            "encPayload" to encrypted.payload,
            "encIv" to encrypted.iv,
            "encVersion" to 1
        )
    }

    fun decryptFields(key: ByteArray, payload: String, iv: String): Map<String, Any?> =
        ContentCrypto.decrypt(key, payload, iv)

    /** Wraps the object key with the owner's personal vault key. */
    fun vaultWrappedFields(vaultKey: ByteArray, objectKey: ByteArray): Map<String, Any?> {
        val wrapped = ContentCrypto.encrypt(vaultKey, mapOf("k" to android.util.Base64.encodeToString(objectKey, android.util.Base64.NO_WRAP)))
        return mapOf(
            "vaultWrappedPayload" to wrapped.payload,
            "vaultWrappedIv" to wrapped.iv
        )
    }

    private fun unwrapVaultWrapped(vaultKey: ByteArray, payload: String, iv: String): ByteArray? =
        runCatching {
            val fields = ContentCrypto.decrypt(vaultKey, payload, iv)
            val encoded = fields.contentString("k") ?: return@runCatching null
            android.util.Base64.decode(encoded, android.util.Base64.NO_WRAP)
        }.getOrNull()

    suspend fun publishDeviceKey() {
        val uid = currentUid() ?: return
        deviceKeys.ensureKeyPair()
        val publicKey = deviceKeys.publicKeyBase64()
        val userRef = db.collection("userKeys").document(uid)
        userRef.set(
            mapOf(
                "userId" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
        userRef.collection("devices").document(deviceId).set(
            mapOf(
                "userId" to uid,
                "deviceId" to deviceId,
                "publicKey" to publicKey,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
    }

    /**
     * Returns the cached object key, trying the current device wrap, the owner vault wrap,
     * or creating a fresh key when the object has no wraps yet. Returns null while waiting
     * for an existing member to wrap the key for this device.
     */
    suspend fun ensureObjectKey(target: ShareTarget, objectId: String): ByteArray? {
        keyStore.load(cacheKey(target, objectId))?.let { return it }
        val uid = currentUid() ?: return null
        val docRef = db.collection(target.collection).document(objectId)
        val docSnap = runCatching { docRef.get().await() }.getOrNull() ?: return null
        if (!docSnap.exists()) return null
        val ownerUid = docSnap.getString("ownerUid").orEmpty()

        val ownWrap = runCatching {
            docRef.collection("keys").document(keyDocId(uid, deviceId)).get().await()
        }.getOrNull()
        if (ownWrap?.exists() == true) {
            val wrapped = ownWrap.getString("wrappedKey") ?: return null
            val key = runCatching { deviceKeys.unwrapKey(wrapped) }.getOrNull()
            if (key != null) {
                saveObjectKey(target, objectId, key)
                return key
            }
        }

        if (ownerUid == uid) {
            val vaultKey = cachedVaultKey(uid)
            val payload = docSnap.getString("vaultWrappedPayload")
            val iv = docSnap.getString("vaultWrappedIv")
            if (vaultKey != null && payload != null && iv != null) {
                val key = unwrapVaultWrapped(vaultKey, payload, iv)
                if (key != null) {
                    saveObjectKey(target, objectId, key)
                    return key
                }
            }
        }

        // Brand-new plaintext object without any key wrap: create one and wrap for members.
        // Never fabricate a new key for an already-encrypted object (it would no longer
        // match its payload): leave it locked instead of writing a useless wrap.
        val hasEncryptedPayload = docSnap.getString("encPayload") != null
        val hasNoWraps = runCatching {
            docRef.collection("keys").limit(1).get().await().isEmpty
        }.getOrNull()
        if (hasNoWraps == true && !hasEncryptedPayload) {
            val key = newObjectKey()
            saveObjectKey(target, objectId, key)
            val members = (docSnap.get("memberUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
            runCatching {
                publishDeviceKey()
                ensureKeyWraps(target, objectId, key, members)
            }
            return key
        }
        return null
    }

    /** Waits until the object key is available on this device. */
    suspend fun awaitObjectKey(
        target: ShareTarget,
        objectId: String,
        timeoutMs: Long = 15_000L
    ): ByteArray {
        keyStore.load(cacheKey(target, objectId))?.let { return it }
        ensureObjectKey(target, objectId)?.let { return it }
        val uid = currentUid() ?: throw ObjectKeyUnavailableException()
        val docRef = db.collection(target.collection).document(objectId)
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            val wrap = runCatching {
                docRef.collection("keys").document(keyDocId(uid, deviceId)).get().await()
            }.getOrNull()
            if (wrap?.exists() == true) {
                val wrapped = wrap.getString("wrappedKey")
                if (wrapped != null) {
                    val key = runCatching { deviceKeys.unwrapKey(wrapped) }.getOrNull()
                    if (key != null) {
                        saveObjectKey(target, objectId, key)
                        return key
                    }
                }
            }
            delay(1000)
        }
        throw ObjectKeyUnavailableException()
    }

    fun keyDocId(uid: String, device: String): String = "${uid}_${device}"

    /** Writes missing key wraps for every published device of every member. */
    suspend fun ensureKeyWraps(
        target: ShareTarget,
        objectId: String,
        objectKey: ByteArray,
        memberUids: List<String>
    ) {
        val keysRef = db.collection(target.collection).document(objectId).collection("keys")
        for (memberUid in memberUids.distinct()) {
            val devices = runCatching {
                db.collection("userKeys").document(memberUid).collection("devices").get().await()
            }.getOrNull() ?: continue
            for (device in devices.documents) {
                val memberDeviceId = device.getString("deviceId") ?: device.id
                val publicKey = device.getString("publicKey") ?: continue
                val docId = keyDocId(memberUid, memberDeviceId)
                val exists = runCatching { keysRef.document(docId).get().await().exists() }.getOrDefault(false)
                if (!exists) {
                    runCatching {
                        val wrapped = deviceKeys.wrapKey(objectKey, publicKey)
                        keysRef.document(docId).set(
                            mapOf(
                                "userId" to memberUid,
                                "deviceId" to memberDeviceId,
                                "wrappedKey" to wrapped,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
        }
    }

    private val vaultBackfillAttempted = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    /**
     * Adds the owner's vault wrap to an existing owned object that predates vault wrapping,
     * so Google Drive recovery can restore its object key on a new device. Best-effort and
     * attempted at most once per object per app session.
     */
    suspend fun backfillVaultWrapIfNeeded(
        target: ShareTarget,
        objectId: String,
        objectKey: ByteArray,
        doc: DocumentSnapshot
    ) {
        val uid = currentUid() ?: return
        if (doc.getString("ownerUid") != uid) return
        if (doc.getString("vaultWrappedPayload") != null) return
        val marker = "${target.collection}:$objectId"
        if (!vaultBackfillAttempted.add(marker)) return
        var vaultKey = cachedVaultKey(uid)
        if (vaultKey == null) {
            runCatching { ensureRecoveryPhrase(uid) }
            vaultKey = cachedVaultKey(uid)
        }
        val key = vaultKey ?: return
        runCatching {
            db.collection(target.collection).document(objectId)
                .update(vaultWrappedFields(key, objectKey))
                .await()
        }
    }

    suspend fun removeMemberKeys(target: ShareTarget, objectId: String, memberUid: String) {
        val keysRef = db.collection(target.collection).document(objectId).collection("keys")
        val all = keysRef.get().await().documents
        val batch = db.batch()
        var pending = 0
        for (doc in all) {
            if (doc.getString("userId") == memberUid) {
                batch.delete(doc.reference)
                pending++
            }
        }
        if (pending > 0) batch.commit().await()
    }

    // --- PERSONAL VAULT & RECOVERY PHRASE ---

    private fun vaultDoc(uid: String) =
        db.collection("users").document(uid).collection("private").document("vault")

    fun cachedRecoveryPhrase(uid: String): String? =
        vaultPrefs.getString("phrase_$uid", null)?.takeIf { it.isNotBlank() }

    private fun storeRecoveryPhrase(uid: String, phrase: String) {
        vaultPrefs.edit { putString("phrase_$uid", phrase) }
    }

    /**
     * Creates the personal vault key if missing and returns a recovery phrase for it.
     * With [regenerate] a fresh phrase is generated; older phrases stop working.
     */
    suspend fun ensureRecoveryPhrase(uid: String, regenerate: Boolean = false): String? =
        keyMutex.withLock {
        val existingKey = cachedVaultKey(uid)
        val ref = vaultDoc(uid)
        val snap = runCatching { ref.get().await() }.getOrNull()
        val vaultExists = snap?.exists() == true

        var vaultKey: ByteArray? = existingKey
        if (vaultKey == null && !vaultExists) {
            val fresh = ContentCrypto.newObjectKey()
            saveVaultKey(uid, fresh)
            vaultKey = cachedVaultKey(uid)
        } else if (vaultKey == null && vaultExists) {
            // The device lost its cached vault key (e.g. a broken local key cache) but still
            // has the recovery phrase: rebuild the vault key from it before giving up.
            val cachedPhrase = cachedRecoveryPhrase(uid)
            if (cachedPhrase != null) {
                restoreVaultWithPhrase(uid, cachedPhrase)
                vaultKey = cachedVaultKey(uid)
            }
        }
        val resolvedKey = vaultKey ?: run {
            // Vault is protected by a phrase this device does not know: recovery required.
            return@withLock null
        }

        if (!regenerate) {
            cachedRecoveryPhrase(uid)?.let { return@withLock it }
        }
        val phrase = RecoveryManager.generatePhrase()
        val wrapped = withContext(Dispatchers.IO) { RecoveryManager.wrap(resolvedKey, phrase) }
        withContext(Dispatchers.IO) {
            ref.set(
                mapOf(
                    "recoverySalt" to wrapped.salt,
                    "recoveryIv" to wrapped.iv,
                    "recoveryWrappedKey" to wrapped.wrappedKey,
                    "recoveryVersion" to 1,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
        }
        storeRecoveryPhrase(uid, phrase)
        phrase
        }

    /** Restores the personal vault key and every owned object key from the recovery phrase. */
    suspend fun restoreVaultWithPhrase(uid: String, phrase: String): Int? {
        val snap = runCatching { vaultDoc(uid).get().await() }.getOrNull() ?: return null
        if (!snap.exists()) return null
        val salt = snap.getString("recoverySalt") ?: return null
        val iv = snap.getString("recoveryIv") ?: return null
        val wrapped = snap.getString("recoveryWrappedKey") ?: return null
        val vaultKey = withContext(Dispatchers.IO) {
            runCatching { RecoveryManager.unwrap(phrase, salt, iv, wrapped) }.getOrNull()
        } ?: return null
        saveVaultKey(uid, vaultKey)
        storeRecoveryPhrase(uid, RecoveryManager.normalizePhrase(phrase))
        runCatching { publishDeviceKey() }

        var restored = 0
        for (target in listOf(ShareTarget.LIST, ShareTarget.TODO, ShareTarget.NOTE)) {
            val docs = runCatching {
                db.collection(target.collection)
                    .whereArrayContains("memberUids", uid)
                    .get()
                    .await()
                    .documents
            }.getOrDefault(emptyList())
            for (doc in docs) {
                if (doc.getString("ownerUid") != uid) continue
                val payload = doc.getString("vaultWrappedPayload") ?: continue
                val wrapIv = doc.getString("vaultWrappedIv") ?: continue
                val objectKey = unwrapVaultWrapped(vaultKey, payload, wrapIv) ?: continue
                saveObjectKey(target, doc.id, objectKey)
                restored++
            }
        }
        return restored
    }

    /** Drops the device copy of a vault key when signing out of an account. */
    fun clearVaultCache(uid: String) {
        memoryVaultKeys.remove(vaultKeyKey(uid))
        keyStore.clear(vaultKeyKey(uid))
        vaultPrefs.edit { remove("phrase_$uid") }
    }
}
