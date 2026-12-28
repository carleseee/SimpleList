package com.carlese.simplelist.app.data.repository

import android.content.Context
import com.carlese.simplelist.app.R
import com.carlese.simplelist.app.data.firebase.OperationType
import com.carlese.simplelist.app.data.firebase.handleFirestoreError
import com.carlese.simplelist.app.data.model.AttachmentDraft
import com.carlese.simplelist.app.data.model.ListItem
import com.carlese.simplelist.app.data.model.MAX_NOTE_ATTACHMENT_BYTES
import com.carlese.simplelist.app.data.model.MAX_NOTE_ATTACHMENTS
import com.carlese.simplelist.app.data.model.NOTE_ATTACHMENT_CHUNK_BYTES
import com.carlese.simplelist.app.data.model.NOTE_ATTACHMENT_MAX_CHUNKS
import com.carlese.simplelist.app.data.model.Note
import com.carlese.simplelist.app.data.model.NoteAttachment
import com.carlese.simplelist.app.data.model.NoteAttachmentMeta
import com.carlese.simplelist.app.data.security.noteEncryptedFields
import com.carlese.simplelist.app.data.model.PublicProfile
import com.carlese.simplelist.app.data.model.ShareTarget
import com.carlese.simplelist.app.data.model.SharedMember
import com.carlese.simplelist.app.data.model.SharedImport
import com.carlese.simplelist.app.data.model.SharedImportCodec
import com.carlese.simplelist.app.data.model.SharedImportItem
import com.carlese.simplelist.app.data.model.SimpleList
import com.carlese.simplelist.app.data.model.TodoList
import com.carlese.simplelist.app.data.model.TodoStep
import com.carlese.simplelist.app.data.model.TodoTask
import com.carlese.simplelist.app.data.model.UserProfile
import com.carlese.simplelist.app.data.security.ObjectSecurity
import com.carlese.simplelist.app.data.security.contentLong
import com.carlese.simplelist.app.data.security.contentString
import com.carlese.simplelist.app.data.security.decryptContent
import com.carlese.simplelist.app.util.listItemOrder
import com.carlese.simplelist.app.util.todoTaskOrder
import com.carlese.simplelist.app.util.localizedString
import com.carlese.simplelist.app.util.TextUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.security.MessageDigest
import kotlin.coroutines.cancellation.CancellationException

/**
 * Single data gateway for Lists, To-Do lists and Notes.
 * Guest sessions are served from [GuestStore]; signed-in sessions use encrypted Firestore.
 */
class SimpleListRepository(
    private val db: FirebaseFirestore,
    val security: ObjectSecurity,
    private val context: Context,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val guestUid: String? = null
) {
    private val isGuest: Boolean get() = guestUid != null

    private fun msg(id: Int, vararg args: Any): String = context.localizedString(id, *args)

    private fun currentUid(): String? =
        auth.currentUser?.takeIf { !it.isAnonymous }?.uid ?: guestUid

    private suspend fun requireUserId(): String {
        val uid = currentUid()
        if (!uid.isNullOrBlank()) return uid
        return withTimeoutOrNull(10_000L) {
            auth.authStateFlow().filterNotNull().first().uid
        } ?: throw IllegalStateException(msg(R.string.error_google_sign_in_required))
    }

    private fun <T> Flow<T>.retryTransientPermissionDenied(maxAttempts: Long = 5): Flow<T> =
        retryWhen { cause, attempt ->
            val denied = generateSequence(cause) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .any { it.code == FirebaseFirestoreException.Code.PERMISSION_DENIED }
            if (denied && attempt < maxAttempts && currentUid() != null) {
                delay(300L * (attempt + 1))
                true
            } else {
                false
            }
        }

    private fun emailHash(email: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(TextUtils.normalizeEmail(email).toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    // --- PROFILE & DIRECTORY ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        if (isGuest) GuestStore.profile else flow {
            val uid = requireUserId()
            emitAll(
                db.collection("users").document(uid).snapshots()
                    .map { snap ->
                        if (snap.exists()) {
                            snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        } else null
                    }
                    .retryTransientPermissionDenied()
            )
        }

    suspend fun ensureUserProfile(
        uid: String,
        displayName: String,
        email: String?,
        photoUrl: String?
    ): Result<Unit> {
        if (isGuest) return Result.success(Unit)
        val cleanName = displayName.trim().ifBlank { "Utente" }.take(80)
        return try {
            requireUserId()
            val userRef = db.collection("users").document(uid)
            val userExists = userRef.get().await().exists()
            val userDoc = mutableMapOf<String, Any?>(
                "userId" to uid,
                "displayName" to cleanName,
                "email" to email,
                "photoUrl" to photoUrl,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!userExists) userDoc["createdAt"] = FieldValue.serverTimestamp()
            userRef.set(userDoc, SetOptions.merge()).await()
            db.collection("publicProfiles").document(uid).set(
                mapOf(
                    "displayName" to cleanName,
                    "photoUrl" to photoUrl,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            if (!email.isNullOrBlank()) {
                db.collection("userDirectory").document(emailHash(email)).set(
                    mapOf("uid" to uid, "updatedAt" to FieldValue.serverTimestamp()),
                    SetOptions.merge()
                ).await()
            }
            runCatching { security.publishDeviceKey() }
            runCatching { security.ensureRecoveryPhrase(uid) }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun loadMembers(ownerUid: String, memberUids: List<String>): List<SharedMember> {
        if (isGuest) return listOf(SharedMember(GuestStore.UID, msg(R.string.guest_badge), isOwner = true))
        return memberUids.distinct().map { uid ->
            val profile = runCatching {
                db.collection("publicProfiles").document(uid).get().await()
            }.getOrNull()
            val name = profile?.getString("displayName")?.takeIf { it.isNotBlank() }
                ?: if (uid == ownerUid) msg(R.string.share_owner) else uid.take(8)
            SharedMember(
                uid = uid,
                displayName = name,
                photoUrl = profile?.getString("photoUrl"),
                isOwner = uid == ownerUid
            )
        }.sortedBy { if (it.isOwner) 0 else 1 }
    }

    // --- SHARING ---

    suspend fun leaveShare(target: ShareTarget, objectId: String): Result<Unit> {
        if (isGuest) return Result.failure(IllegalStateException(msg(R.string.error_guest_share_unavailable)))
        return try {
            val uid = requireUserId()
            val docRef = db.collection(target.collection).document(objectId)
            val doc = docRef.get().await()
            val ownerUid = doc.getString("ownerUid").orEmpty()
            if (ownerUid == uid) {
                return Result.failure(IllegalStateException(msg(R.string.share_error_owner_leave)))
            }
            val members = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
            docRef.update(
                mapOf(
                    "memberUids" to members.filterNot { it == uid },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            runCatching { security.removeMemberKeys(target, objectId, uid) }
            security.clearObjectKey(target, objectId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "${target.collection}/$objectId")
            Result.failure(e)
        }
    }

    /** Removes another participant from an object owned by the current user. */
    suspend fun removeParticipant(target: ShareTarget, objectId: String, memberUid: String): Result<Unit> {
        if (isGuest) return Result.failure(IllegalStateException(msg(R.string.error_guest_share_unavailable)))
        return try {
            val uid = requireUserId()
            val docRef = db.collection(target.collection).document(objectId)
            val doc = docRef.get().await()
            val ownerUid = doc.getString("ownerUid").orEmpty()
            if (ownerUid != uid) {
                return Result.failure(IllegalStateException(msg(R.string.share_error_owner_only)))
            }
            val members = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
            if (memberUid == ownerUid || memberUid !in members) return Result.success(Unit)
            docRef.update(
                mapOf(
                    "memberUids" to members.filterNot { it == memberUid },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            runCatching { security.removeMemberKeys(target, objectId, memberUid) }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "${target.collection}/$objectId")
            Result.failure(e)
        }
    }

    /** Builds a live invite payload carrying the object key for link-based participation. */
    suspend fun createInvite(target: ShareTarget, objectId: String): Result<SharedImport.Invite> {
        if (isGuest) return Result.failure(IllegalStateException(msg(R.string.error_guest_share_unavailable)))
        return try {
            val uid = requireUserId()
            val key = security.cachedObjectKey(target, objectId)
                ?: runCatching { security.ensureObjectKey(target, objectId) }.getOrNull()
                ?: security.awaitObjectKey(target, objectId, 8_000L)
            runCatching { security.publishDeviceKey() }
            val doc = runCatching { db.collection(target.collection).document(objectId).get().await() }.getOrNull()
            val members = (doc?.get("memberUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
                .ifEmpty { listOf(uid) }
            runCatching { security.ensureKeyWraps(target, objectId, key, members) }
            Result.success(SharedImportCodec.invite(target, objectId, key))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "${target.collection}/$objectId")
            Result.failure(e)
        }
    }

    /**
     * Propagates available object keys to every published device of every member, so a
     * freshly installed or restored device can unlock shared/owned content as soon as any
     * other member device with the key is online.
     */
    suspend fun ensureMemberDeviceKeyWraps(uid: String) {
        if (isGuest) return
        for (target in ShareTarget.entries) {
            val docs = runCatching {
                db.collection(target.collection)
                    .whereArrayContains("memberUids", uid)
                    .get()
                    .await()
                    .documents
            }.getOrDefault(emptyList())
            for (doc in docs) {
                val members = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
                if (members.isEmpty()) continue
                val key = security.cachedObjectKey(target, doc.id)
                    ?: runCatching { security.ensureObjectKey(target, doc.id) }.getOrNull()
                    ?: continue
                runCatching { security.ensureKeyWraps(target, doc.id, key, members) }
            }
        }
    }

    /**
     * Joins a shared object from an invite link: adds the current account as participant,
     * validates the link key against the encrypted payload, stores it locally and wraps it
     * for this device so the object becomes readable and editable.
     */
    suspend fun joinShared(invite: SharedImport.Invite): Result<ShareTarget> {
        if (isGuest) return Result.failure(IllegalStateException(msg(R.string.msg_invite_sign_in_required)))
        val target = SharedImportCodec.targetOf(invite)
            ?: return Result.failure(IllegalArgumentException(msg(R.string.msg_invite_invalid)))
        val key = SharedImportCodec.decodeInviteKey(invite)
            ?: return Result.failure(IllegalArgumentException(msg(R.string.msg_invite_invalid)))
        return try {
            val uid = requireUserId()
            val docRef = db.collection(target.collection).document(invite.objectId)

            // A member can read the document; a non-member gets PERMISSION_DENIED.
            val knownDoc = runCatching { docRef.get().await() }.getOrNull()
            if (knownDoc != null && knownDoc.exists()) {
                val existingKey = security.cachedObjectKey(target, invite.objectId)
                    ?: runCatching { security.ensureObjectKey(target, invite.objectId) }.getOrNull()
                if (existingKey != null) {
                    return Result.success(target)
                }
                if (!canDecryptWithKey(knownDoc, key)) {
                    return Result.failure(IllegalArgumentException(msg(R.string.msg_invite_invalid)))
                }
                saveJoinedKey(target, invite.objectId, key, uid)
                return Result.success(target)
            }

            try {
                docRef.update(
                    mapOf(
                        "memberUids" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.NOT_FOUND ||
                    e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
                ) {
                    return Result.failure(IllegalArgumentException(msg(R.string.msg_invite_invalid)))
                }
                throw e
            }

            val joinedDoc = docRef.get().await()
            if (!canDecryptWithKey(joinedDoc, key)) {
                // Wrong or corrupted key: undo the join so the object is not affected.
                runCatching {
                    docRef.update(
                        mapOf(
                            "memberUids" to FieldValue.arrayRemove(uid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                return Result.failure(IllegalArgumentException(msg(R.string.msg_invite_invalid)))
            }
            saveJoinedKey(target, invite.objectId, key, uid)
            Result.success(target)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "${target.collection}/${invite.objectId}")
            Result.failure(e)
        }
    }

    private fun canDecryptWithKey(doc: DocumentSnapshot, key: ByteArray): Boolean {
        val payload = doc.getString("encPayload") ?: return false
        val iv = doc.getString("encIv") ?: return false
        return runCatching { security.decryptFields(key, payload, iv) }.isSuccess
    }

    private suspend fun saveJoinedKey(target: ShareTarget, objectId: String, key: ByteArray, uid: String) {
        security.saveObjectKey(target, objectId, key)
        runCatching { security.publishDeviceKey() }
        runCatching { security.ensureKeyWraps(target, objectId, key, listOf(uid)) }
    }

    // --- LISTS ---

    fun observeLists(userId: String): Flow<List<SimpleList>> =
        if (isGuest) GuestStore.lists else flow {
            val uid = requireUserId()
            emitAll(
                db.collection("lists")
                    .whereArrayContains("memberUids", uid)
                    .snapshots()
                    .map { snap ->
                        snap.documents.mapNotNull { doc ->
                            val list = doc.toObject(
                                SimpleList::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            ) ?: return@mapNotNull null
                            decryptListDoc(doc, list)
                        }.sortedWith(compareBy<SimpleList> { it.sortOrder }.thenBy { it.name.lowercase() })
                    }
                    .retryTransientPermissionDenied()
                    .catch { error ->
                        logError(error, OperationType.LIST, "lists", uid)
                        throw error
                    }
            )
        }.flowOn(Dispatchers.IO)

    private suspend fun decryptListDoc(doc: DocumentSnapshot, list: SimpleList): SimpleList {
        val payload = doc.getString("encPayload")
        val iv = doc.getString("encIv")
        if (payload == null || iv == null) return list
        val key = security.cachedObjectKey(ShareTarget.LIST, doc.id)
            ?: runCatching { security.awaitObjectKey(ShareTarget.LIST, doc.id, 8_000L) }.getOrNull()
            ?: return list.copy(name = "")
        val decrypted = runCatching { list.decryptContent(key, payload, iv) }.getOrNull()
        if (decrypted != null) {
            runCatching { security.backfillVaultWrapIfNeeded(ShareTarget.LIST, doc.id, key, doc) }
            return decrypted
        }
        return list.copy(name = "")
    }

    fun observeListItems(userId: String, listId: String): Flow<List<ListItem>> =
        if (isGuest) GuestStore.listItems.map { items ->
            items.filter { it.listId == listId }.sortedWith(listItemOrder)
        } else flow {
            val uid = requireUserId()
            val key = security.cachedObjectKey(ShareTarget.LIST, listId)
                ?: security.awaitObjectKey(ShareTarget.LIST, listId)
            emitAll(
                db.collection("lists").document(listId).collection("items")
                    .snapshots()
                    .map { snap ->
                        snap.documents.mapNotNull { doc ->
                            val item = doc.toObject(
                                ListItem::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            ) ?: return@mapNotNull null
                            val payload = doc.getString("encPayload")
                            val iv = doc.getString("encIv")
                            if (payload != null && iv != null) {
                                runCatching { item.decryptContent(key, payload, iv) }
                                    .getOrElse { item.copy(name = "") }
                            } else item
                        }.sortedWith(listItemOrder)
                    }
                    .retryTransientPermissionDenied()
                    .catch { error ->
                        logError(error, OperationType.LIST, "lists/$listId/items", uid)
                        throw error
                    }
            )
        }.flowOn(Dispatchers.IO)

    /** One-shot fetch used when sharing a list with other apps. */
    suspend fun fetchListItems(userId: String, listId: String): Result<List<ListItem>> {
        if (isGuest) {
            val items = GuestStore.listItems.value
                .filter { it.listId == listId }
                .sortedWith(listItemOrder)
            return Result.success(items)
        }
        return try {
            requireUserId()
            val key = security.cachedObjectKey(ShareTarget.LIST, listId)
                ?: security.awaitObjectKey(ShareTarget.LIST, listId)
            val snap = db.collection("lists").document(listId).collection("items").get().await()
            val items = snap.documents.mapNotNull { doc ->
                val item = doc.toObject(
                    ListItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: return@mapNotNull null
                val payload = doc.getString("encPayload")
                val iv = doc.getString("encIv")
                if (payload != null && iv != null) {
                    runCatching { item.decryptContent(key, payload, iv) }
                        .getOrElse { item.copy(name = "") }
                } else item
            }.sortedWith(listItemOrder)
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createList(userId: String, name: String, sortOrder: Int, colorKey: String = "", iconKey: String = ""): Result<Unit> {
        val clean = name.trim().take(40).ifBlank { msg(R.string.list_default_name) }
        if (isGuest) {
            GuestStore.createList(clean, sortOrder, colorKey, iconKey.trim().take(24))
            return Result.success(Unit)
        }
        val path = "lists"
        return try {
            val uid = requireUserId()
            val key = security.newObjectKey()
            val docRef = db.collection("lists").document()
            security.saveObjectKey(ShareTarget.LIST, docRef.id, key)
            val vaultKey = ensureVaultKey(uid)
            val doc = mutableMapOf<String, Any?>(
                "ownerUid" to uid,
                "memberUids" to listOf(uid),
                "sortOrder" to sortOrder.coerceIn(0, 1000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            doc.putAll(
                security.encryptedFields(
                    key,
                    mapOf("name" to clean, "colorKey" to colorKey, "iconKey" to iconKey.trim().take(24))
                )
            )
            if (vaultKey != null) doc.putAll(security.vaultWrappedFields(vaultKey, key))
            docRef.set(doc).await()
            runCatching { security.ensureKeyWraps(ShareTarget.LIST, docRef.id, key, listOf(uid)) }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /** Creates a list together with its items (shared-link import). Returns the new list id. */
    suspend fun importList(
        userId: String,
        name: String,
        sortOrder: Int,
        colorKey: String,
        items: List<SharedImportItem>,
        iconKey: String = ""
    ): Result<String> {
        val clean = name.trim().take(40).ifBlank { msg(R.string.list_default_name) }
        val cleanItems = items.mapNotNull { item ->
            val itemName = item.name.trim().take(80)
            if (itemName.isEmpty()) null else itemName to item.done
        }.take(300)
        if (isGuest) {
            return Result.success(GuestStore.importList(clean, sortOrder, colorKey, cleanItems, iconKey.trim().take(24)))
        }
        return try {
            val uid = requireUserId()
            val key = security.newObjectKey()
            val docRef = db.collection("lists").document()
            security.saveObjectKey(ShareTarget.LIST, docRef.id, key)
            val vaultKey = ensureVaultKey(uid)
            val doc = mutableMapOf<String, Any?>(
                "ownerUid" to uid,
                "memberUids" to listOf(uid),
                "sortOrder" to sortOrder.coerceIn(0, 1000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            doc.putAll(
                security.encryptedFields(
                    key,
                    mapOf("name" to clean, "colorKey" to colorKey, "iconKey" to iconKey.trim().take(24))
                )
            )
            if (vaultKey != null) doc.putAll(security.vaultWrappedFields(vaultKey, key))
            docRef.set(doc).await()
            runCatching { security.ensureKeyWraps(ShareTarget.LIST, docRef.id, key, listOf(uid)) }
            val col = db.collection("lists").document(docRef.id).collection("items")
            cleanItems.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEachIndexed { index, (itemName, checked) ->
                    batch.set(
                        col.document(),
                        itemDoc(
                            docRef.id,
                            key,
                            ListItem(name = itemName, checked = checked, sortIndex = index)
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "lists")
            Result.failure(e)
        }
    }

    private suspend fun ensureVaultKey(uid: String): ByteArray? {
        security.cachedVaultKey(uid)?.let { return it }
        runCatching { security.ensureRecoveryPhrase(uid) }
        return security.cachedVaultKey(uid)
    }

    /**
     * Older objects could be missing the owner's vault wrap (e.g. created while the local key
     * cache was unavailable). Add it so Drive recovery can restore them on a new device.
     */
    suspend fun backfillVaultWraps(uid: String) {
        if (isGuest) return
        val vaultKey = ensureVaultKey(uid) ?: return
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
                if (doc.getString("vaultWrappedPayload") != null) continue
                val key = security.cachedObjectKey(target, doc.id)
                    ?: runCatching { security.ensureObjectKey(target, doc.id) }.getOrNull()
                    ?: continue
                runCatching {
                    db.collection(target.collection).document(doc.id)
                        .update(security.vaultWrappedFields(vaultKey, key))
                        .await()
                }
            }
        }
    }

    suspend fun renameList(list: SimpleList, name: String, colorKey: String = list.colorKey, iconKey: String = list.iconKey): Result<Unit> {
        val clean = name.trim().take(40).ifBlank { msg(R.string.list_default_name) }
        if (isGuest) {
            GuestStore.renameList(list.id, clean, colorKey, iconKey.trim().take(24))
            return Result.success(Unit)
        }
        val path = "lists/${list.id}"
        return try {
            requireUserId()
            val key = security.awaitObjectKey(ShareTarget.LIST, list.id)
            db.collection("lists").document(list.id).update(
                security.encryptedFields(
                    key,
                    mapOf("name" to clean, "colorKey" to colorKey, "iconKey" to iconKey.trim().take(24))
                ) + mapOf("updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteList(list: SimpleList, moveTo: SimpleList?, deleteItems: Boolean): Result<Unit> {
        if (isGuest) {
            GuestStore.deleteList(list.id, moveTo?.id, deleteItems)
            return Result.success(Unit)
        }
        val uid = requireUserId()
        if (list.ownerUid != uid) return leaveShare(ShareTarget.LIST, list.id)
        val path = "lists/${list.id}"
        return try {
            if (moveTo != null) {
                val sourceKey = security.awaitObjectKey(ShareTarget.LIST, list.id, 5_000L)
                val targetKey = security.awaitObjectKey(ShareTarget.LIST, moveTo.id)
                val docs = db.collection("lists").document(list.id).collection("items").get().await().documents
                val batch = db.batch()
                val targetCol = db.collection("lists").document(moveTo.id).collection("items")
                docs.take(400).forEach { doc ->
                    val item = doc.toObject(ListItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: return@forEach
                    val payload = doc.getString("encPayload")
                    val iv = doc.getString("encIv")
                    val decrypted = if (payload != null && iv != null) {
                        runCatching { item.decryptContent(sourceKey, payload, iv) }.getOrNull()
                    } else item
                    if (decrypted != null) {
                        val newRef = targetCol.document(doc.id)
                        batch.set(newRef, itemDoc(moveTo.id, targetKey, decrypted, position = null))
                    }
                }
                batch.commit().await()
                // Also wrap target key for every member of the target list that has devices.
                runCatching { security.ensureKeyWraps(ShareTarget.LIST, moveTo.id, targetKey, moveTo.memberUids) }
            }
            deleteSubcollection(db.collection("lists").document(list.id).collection("items"))
            deleteSubcollection(db.collection("lists").document(list.id).collection("keys"))
            db.collection("lists").document(list.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun itemDoc(
        listId: String,
        key: ByteArray,
        item: ListItem,
        position: Int? = item.position
    ): Map<String, Any?> {
        val fields = mutableMapOf<String, Any?>(
            "name" to TextUtils.capitalizeName(item.name).take(80),
            "checked" to if (item.checked) 1 else 0,
            "sortIndex" to item.sortIndex
        )
        if (position != null) fields["position"] = position
        return mapOf(
            "listId" to listId,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ) + security.encryptedFields(key, fields)
    }

    suspend fun addListItem(list: SimpleList, name: String, sortIndex: Int): Result<Unit> {
        val clean = TextUtils.capitalizeName(name).take(80)
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException(msg(R.string.error_item_name_required)))
        if (isGuest) {
            GuestStore.addListItem(list.id, clean, sortIndex)
            return Result.success(Unit)
        }
        val path = "lists/${list.id}/items"
        return try {
            requireUserId()
            val key = security.awaitObjectKey(ShareTarget.LIST, list.id)
            db.collection("lists").document(list.id).collection("items").add(
                itemDoc(list.id, key, ListItem(name = clean, sortIndex = sortIndex))
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateListItem(list: SimpleList, item: ListItem): Result<Unit> {
        val clean = TextUtils.capitalizeName(item.name).take(80)
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException(msg(R.string.error_item_name_required)))
        if (isGuest) {
            GuestStore.updateListItem(item.copy(name = clean))
            return Result.success(Unit)
        }
        val path = "lists/${list.id}/items/${item.id}"
        return try {
            requireUserId()
            val key = security.awakeKeyForList(list.id)
            val updated = item.copy(name = clean)
            db.collection("lists").document(list.id).collection("items").document(item.id)
                .update(itemUpdate(updated, key)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun ObjectSecurity.awakeKeyForList(listId: String): ByteArray =
        cachedObjectKey(ShareTarget.LIST, listId) ?: awaitObjectKey(ShareTarget.LIST, listId)

    private fun itemUpdate(item: ListItem, key: ByteArray): Map<String, Any?> {
        val fields = mutableMapOf<String, Any?>(
            "name" to item.name,
            "checked" to if (item.checked) 1 else 0,
            "sortIndex" to item.sortIndex
        )
        if (item.position != null) fields["position"] = item.position
        return security.encryptedFields(key, fields) + mapOf("updatedAt" to FieldValue.serverTimestamp())
    }

    suspend fun toggleListItem(list: SimpleList, item: ListItem, checked: Boolean): Result<Unit> {
        if (isGuest) {
            GuestStore.toggleListItem(item.id, checked)
            return Result.success(Unit)
        }
        return updateListItem(list, item.copy(checked = checked))
    }

    suspend fun deleteListItem(list: SimpleList, item: ListItem): Result<Unit> {
        if (isGuest) {
            GuestStore.deleteListItem(item.id)
            return Result.success(Unit)
        }
        return try {
            requireUserId()
            db.collection("lists").document(list.id).collection("items").document(item.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "lists/${list.id}/items/${item.id}")
            Result.failure(e)
        }
    }

    suspend fun restoreListItem(list: SimpleList, item: ListItem): Result<Unit> {
        if (isGuest) {
            GuestStore.restoreListItem(item)
            return Result.success(Unit)
        }
        return try {
            requireUserId()
            val key = security.awakeKeyForList(list.id)
            db.collection("lists").document(list.id).collection("items").document(item.id)
                .set(itemDoc(list.id, key, item)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "lists/${list.id}/items/${item.id}")
            Result.failure(e)
        }
    }

    suspend fun deleteListItems(list: SimpleList, items: List<ListItem>): Result<Unit> {
        if (items.isEmpty()) return Result.success(Unit)
        if (isGuest) {
            GuestStore.deleteListItems(items.map { it.id }.toSet())
            return Result.success(Unit)
        }
        return try {
            requireUserId()
            val col = db.collection("lists").document(list.id).collection("items")
            deleteRefs(items.map { col.document(it.id) })
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "lists/${list.id}/items")
            Result.failure(e)
        }
    }

    suspend fun moveListItems(source: SimpleList, items: List<ListItem>, target: SimpleList): Result<Unit> {
        if (items.isEmpty()) return Result.success(Unit)
        if (isGuest) {
            GuestStore.moveListItems(items.map { it.id }.toSet(), target.id)
            return Result.success(Unit)
        }
        val path = "lists/${target.id}/items"
        return try {
            requireUserId()
            val sourceKey = security.awakeKeyForList(source.id)
            val targetKey = security.awakeKeyForList(target.id)
            val col = db.collection("lists").document(target.id).collection("items")
            val batch = db.batch()
            items.take(400).forEach { item ->
                val fresh = runCatching {
                    db.collection("lists").document(source.id).collection("items")
                        .document(item.id).get().await()
                }.getOrNull()
                val payload = fresh?.getString("encPayload")
                val iv = fresh?.getString("encIv")
                val decrypted = if (fresh != null && payload != null && iv != null) {
                    runCatching { item.decryptContent(sourceKey, payload, iv) }.getOrNull() ?: item
                } else item
                batch.set(
                    col.document(item.id),
                    mapOf(
                        "listId" to target.id,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ) + security.encryptedFields(
                        targetKey,
                        mapOf(
                            "name" to decrypted.name,
                            "checked" to if (decrypted.checked) 1 else 0,
                            "sortIndex" to decrypted.sortIndex
                        )
                    )
                )
                // Remove the source document in the same atomic batch.
                batch.delete(
                    db.collection("lists").document(source.id).collection("items").document(item.id)
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun reorderListItems(list: SimpleList, ordered: List<ListItem>): Result<Unit> {
        if (ordered.isEmpty()) return Result.success(Unit)
        if (isGuest) {
            GuestStore.reorderListItems(ordered)
            return Result.success(Unit)
        }
        return try {
            requireUserId()
            val key = security.awakeKeyForList(list.id)
            val col = db.collection("lists").document(list.id).collection("items")
            val batch = db.batch()
            ordered.take(400).forEachIndexed { index, item ->
                batch.update(col.document(item.id), itemUpdate(item.copy(position = index), key))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "lists/${list.id}/items")
            Result.failure(e)
        }
    }

    // --- TO-DO LISTS ---

    fun observeTodoLists(userId: String): Flow<List<TodoList>> =
        if (isGuest) GuestStore.todoLists else flow {
            val uid = requireUserId()
            emitAll(
                db.collection("todoLists")
                    .whereArrayContains("memberUids", uid)
                    .snapshots()
                    .map { snap ->
                        snap.documents.mapNotNull { doc ->
                            val list = doc.toObject(
                                TodoList::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            ) ?: return@mapNotNull null
                            decryptTodoListDoc(doc, list)
                        }.sortedWith(compareBy<TodoList> { it.sortOrder }.thenBy { it.name.lowercase() })
                    }
                    .retryTransientPermissionDenied()
                    .catch { error ->
                        logError(error, OperationType.LIST, "todoLists", uid)
                        throw error
                    }
            )
        }.flowOn(Dispatchers.IO)

    private suspend fun decryptTodoListDoc(doc: DocumentSnapshot, list: TodoList): TodoList {
        val payload = doc.getString("encPayload")
        val iv = doc.getString("encIv")
        if (payload == null || iv == null) return list
        val key = security.cachedObjectKey(ShareTarget.TODO, doc.id)
            ?: runCatching { security.awaitObjectKey(ShareTarget.TODO, doc.id, 8_000L) }.getOrNull()
            ?: return list.copy(name = "")
        val decrypted = runCatching { list.decryptContent(key, payload, iv) }.getOrNull()
        if (decrypted != null) {
            runCatching { security.backfillVaultWrapIfNeeded(ShareTarget.TODO, doc.id, key, doc) }
            return decrypted
        }
        return list.copy(name = "")
    }

    fun observeTasks(userId: String, listId: String): Flow<List<TodoTask>> =
        if (isGuest) GuestStore.tasks.map { tasks ->
            tasks.filter { it.listId == listId }.sortedWith(todoTaskOrder)
        } else flow {
            val uid = requireUserId()
            val key = security.cachedObjectKey(ShareTarget.TODO, listId)
                ?: security.awaitObjectKey(ShareTarget.TODO, listId)
            emitAll(
                db.collection("todoLists").document(listId).collection("tasks")
                    .snapshots()
                    .map { snap ->
                        snap.documents.mapNotNull { doc ->
                            val task = doc.toObject(
                                TodoTask::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            ) ?: return@mapNotNull null
                            val payload = doc.getString("encPayload")
                            val iv = doc.getString("encIv")
                            if (payload != null && iv != null) {
                                runCatching { task.decryptContent(key, payload, iv) }
                                    .getOrElse { task.copy(title = "") }
                            } else task
                        }.sortedWith(todoTaskOrder)
                    }
                    .retryTransientPermissionDenied()
                    .catch { error ->
                        logError(error, OperationType.LIST, "todoLists/$listId/tasks", uid)
                        throw error
                    }
            )
        }.flowOn(Dispatchers.IO)

    /** One-shot fetch used when sharing a to-do list with other apps. */
    suspend fun fetchTasks(userId: String, listId: String): Result<List<TodoTask>> {
        if (isGuest) {
            val tasks = GuestStore.tasks.value
                .filter { it.listId == listId }
                .sortedWith(todoTaskOrder)
            return Result.success(tasks)
        }
        return try {
            requireUserId()
            val key = security.cachedObjectKey(ShareTarget.TODO, listId)
                ?: security.awaitObjectKey(ShareTarget.TODO, listId)
            val snap = db.collection("todoLists").document(listId).collection("tasks").get().await()
            val tasks = snap.documents.mapNotNull { doc ->
                val task = doc.toObject(
                    TodoTask::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: return@mapNotNull null
                val payload = doc.getString("encPayload")
                val iv = doc.getString("encIv")
                if (payload != null && iv != null) {
                    runCatching { task.decryptContent(key, payload, iv) }
                        .getOrElse { task.copy(title = "") }
                } else task
            }.sortedWith(todoTaskOrder)
            Result.success(tasks)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createTodoList(userId: String, name: String, sortOrder: Int, colorKey: String = "", iconKey: String = ""): Result<Unit> {
        val clean = name.trim().take(40).ifBlank { msg(R.string.todo_default_list) }
        if (isGuest) {
            GuestStore.createTodoList(clean, sortOrder, colorKey, iconKey.trim().take(24))
            return Result.success(Unit)
        }
        return try {
            val uid = requireUserId()
            val key = security.newObjectKey()
            val docRef = db.collection("todoLists").document()
            security.saveObjectKey(ShareTarget.TODO, docRef.id, key)
            val vaultKey = ensureVaultKey(uid)
            val doc = mutableMapOf<String, Any?>(
                "ownerUid" to uid,
                "memberUids" to listOf(uid),
                "sortOrder" to sortOrder.coerceIn(0, 1000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            doc.putAll(
                security.encryptedFields(
                    key,
                    mapOf("name" to clean, "colorKey" to colorKey, "iconKey" to iconKey.trim().take(24))
                )
            )
            if (vaultKey != null) doc.putAll(security.vaultWrappedFields(vaultKey, key))
            docRef.set(doc).await()
            runCatching { security.ensureKeyWraps(ShareTarget.TODO, docRef.id, key, listOf(uid)) }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "todoLists")
            Result.failure(e)
        }
    }

    /** Creates a to-do list together with its tasks (shared-link import). Returns the new list id. */
    suspend fun importTodoList(
        userId: String,
        name: String,
        sortOrder: Int,
        colorKey: String,
        tasks: List<SharedImportItem>,
        iconKey: String = ""
    ): Result<String> {
        val clean = name.trim().take(40).ifBlank { msg(R.string.todo_default_list) }
        val cleanTasks = tasks.mapNotNull { task ->
            val taskTitle = task.name.trim().take(120)
            if (taskTitle.isEmpty()) null else taskTitle to task.done
        }.take(300)
        if (isGuest) {
            return Result.success(GuestStore.importTodoList(clean, sortOrder, colorKey, cleanTasks, iconKey.trim().take(24)))
        }
        return try {
            val uid = requireUserId()
            val key = security.newObjectKey()
            val docRef = db.collection("todoLists").document()
            security.saveObjectKey(ShareTarget.TODO, docRef.id, key)
            val vaultKey = ensureVaultKey(uid)
            val doc = mutableMapOf<String, Any?>(
                "ownerUid" to uid,
                "memberUids" to listOf(uid),
                "sortOrder" to sortOrder.coerceIn(0, 1000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            doc.putAll(
                security.encryptedFields(
                    key,
                    mapOf("name" to clean, "colorKey" to colorKey, "iconKey" to iconKey.trim().take(24))
                )
            )
            if (vaultKey != null) doc.putAll(security.vaultWrappedFields(vaultKey, key))
            docRef.set(doc).await()
            runCatching { security.ensureKeyWraps(ShareTarget.TODO, docRef.id, key, listOf(uid)) }
            val col = db.collection("todoLists").document(docRef.id).collection("tasks")
            cleanTasks.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEachIndexed { index, (taskTitle, completed) ->
                    batch.set(
                        col.document(),
                        taskDoc(
                            docRef.id,
                            key,
                            TodoTask(title = taskTitle, completed = completed, sortIndex = index)
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "todoLists")
            Result.failure(e)
        }
    }

    suspend fun renameTodoList(list: TodoList, name: String, colorKey: String = list.colorKey, iconKey: String = list.iconKey): Result<Unit> {
        val clean = name.trim().take(40).ifBlank { msg(R.string.todo_default_list) }
        if (isGuest) {
            GuestStore.renameTodoList(list.id, clean, colorKey, iconKey.trim().take(24))
            return Result.success(Unit)
        }
        return try {
            requireUserId()
            val key = security.cachedObjectKey(ShareTarget.TODO, list.id)
                ?: security.awaitObjectKey(ShareTarget.TODO, list.id)
            db.collection("todoLists").document(list.id).update(
                security.encryptedFields(
                    key,
                    mapOf("name" to clean, "colorKey" to colorKey, "iconKey" to iconKey.trim().take(24))
                ) + mapOf("updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "todoLists/${list.id}")
            Result.failure(e)
        }
    }

    suspend fun deleteTodoList(list: TodoList, moveTo: TodoList?, deleteTasks: Boolean): Result<Unit> {
        if (isGuest) {
            GuestStore.deleteTodoList(list.id, moveTo?.id, deleteTasks)
            return Result.success(Unit)
        }
        val uid = requireUserId()
        if (list.ownerUid != uid) return leaveShare(ShareTarget.TODO, list.id)
        return try {
            if (moveTo != null) {
                val sourceKey = security.awaitObjectKey(ShareTarget.TODO, list.id, 5_000L)
                val targetKey = security.awaitObjectKey(ShareTarget.TODO, moveTo.id)
                val docs = db.collection("todoLists").document(list.id).collection("tasks").get().await().documents
                val batch = db.batch()
                val targetCol = db.collection("todoLists").document(moveTo.id).collection("tasks")
                docs.take(400).forEach { doc ->
                    val task = doc.toObject(TodoTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: return@forEach
                    val payload = doc.getString("encPayload")
                    val iv = doc.getString("encIv")
                    val decrypted = if (payload != null && iv != null) {
                        runCatching { task.decryptContent(sourceKey, payload, iv) }.getOrNull()
                    } else task
                    if (decrypted != null) {
                        batch.set(
                            targetCol.document(doc.id),
                            taskDoc(moveTo.id, targetKey, decrypted, position = null)
                        )
                    }
                }
                batch.commit().await()
                runCatching { security.ensureKeyWraps(ShareTarget.TODO, moveTo.id, targetKey, moveTo.memberUids) }
            }
            deleteSubcollection(db.collection("todoLists").document(list.id).collection("tasks"))
            deleteSubcollection(db.collection("todoLists").document(list.id).collection("keys"))
            db.collection("todoLists").document(list.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "todoLists/${list.id}")
            Result.failure(e)
        }
    }

    private fun taskFields(task: TodoTask): MutableMap<String, Any?> {
        val fields = mutableMapOf<String, Any?>(
            "title" to task.title.trim().take(120),
            "notes" to task.notes.take(2000),
            "priority" to (task.priority.takeIf { it in setOf("NONE", "LOW", "MEDIUM", "HIGH") } ?: "NONE"),
            "recurrence" to (task.recurrence.takeIf { it in setOf("NONE", "DAILY", "WEEKLY", "MONTHLY") } ?: "NONE"),
            "steps" to task.steps.filter { it.text.isNotBlank() }.take(50).map {
                mapOf("id" to it.id, "text" to it.text.trim().take(200), "done" to it.done)
            },
            "completed" to if (task.completed) 1 else 0,
            "sortIndex" to task.sortIndex
        )
        if (task.dueAtMillis != null) fields["dueAtMillis"] = task.dueAtMillis
        if (task.snoozedUntilMillis != null) fields["snoozedUntilMillis"] = task.snoozedUntilMillis
        if (task.position != null) fields["position"] = task.position
        return fields
    }

    private fun taskDoc(
        listId: String,
        key: ByteArray,
        task: TodoTask,
        position: Int? = task.position
    ): Map<String, Any?> =
        mapOf(
            "listId" to listId,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ) + security.encryptedFields(key, taskFields(task).also {
            if (position != null) it["position"] = position else it.remove("position")
        })

    suspend fun addTask(list: TodoList, draft: TodoTask): Result<Unit> {
        val clean = draft.title.trim().take(120)
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException(msg(R.string.error_task_title_required)))
        if (isGuest) {
            GuestStore.addTask(list.id, draft.copy(title = clean))
            return Result.success(Unit)
        }
        return try {
            requireUserId()
            val key = security.cachedObjectKey(ShareTarget.TODO, list.id)
                ?: security.awaitObjectKey(ShareTarget.TODO, list.id)
            db.collection("todoLists").document(list.id).collection("tasks").add(
                taskDoc(list.id, key, draft.copy(title = clean))
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "todoLists/${list.id}/tasks")
            Result.failure(e)
        }
    }

    suspend fun updateTask(list: TodoList, task: TodoTask): Result<Unit> {
        val clean = task.title.trim().take(120)
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException(msg(R.string.error_task_title_required)))
        if (isGuest) {
            GuestStore.updateTask(task.copy(title = clean))
            return Result.success(Unit)
        }
        return try {
            requireUserId()
            val key = security.cachedObjectKey(ShareTarget.TODO, list.id)
                ?: security.awaitObjectKey(ShareTarget.TODO, list.id)
            db.collection("todoLists").document(list.id).collection("tasks").document(task.id)
                .update(
                    security.encryptedFields(key, taskFields(task.copy(title = clean))) +
                        mapOf("updatedAt" to FieldValue.serverTimestamp())
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "todoLists/${list.id}/tasks/${task.id}")
            Result.failure(e)
        }
    }

    suspend fun toggleTask(list: TodoList, task: TodoTask, completed: Boolean): Result<Unit> {
        if (isGuest) {
            GuestStore.toggleTask(task.id, completed)
            return Result.success(Unit)
        }
        return updateTask(list, task.copy(completed = completed))
    }

    suspend fun deleteTask(list: TodoList, task: TodoTask): Result<Unit> {
        if (isGuest) {
            GuestStore.deleteTask(task.id)
            return Result.success(Unit)
        }
        return try {
            requireUserId()
            db.collection("todoLists").document(list.id).collection("tasks").document(task.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "todoLists/${list.id}/tasks/${task.id}")
            Result.failure(e)
        }
    }

    suspend fun restoreTask(list: TodoList, task: TodoTask): Result<Unit> {
        if (isGuest) {
            GuestStore.restoreTask(task)
            return Result.success(Unit)
        }
        return try {
            requireUserId()
            val key = security.cachedObjectKey(ShareTarget.TODO, list.id)
                ?: security.awaitObjectKey(ShareTarget.TODO, list.id)
            db.collection("todoLists").document(list.id).collection("tasks").document(task.id)
                .set(taskDoc(list.id, key, task)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "todoLists/${list.id}/tasks/${task.id}")
            Result.failure(e)
        }
    }

    suspend fun deleteTasks(list: TodoList, tasks: List<TodoTask>): Result<Unit> {
        if (tasks.isEmpty()) return Result.success(Unit)
        if (isGuest) {
            GuestStore.deleteTasks(tasks.map { it.id }.toSet())
            return Result.success(Unit)
        }
        return try {
            requireUserId()
            val col = db.collection("todoLists").document(list.id).collection("tasks")
            deleteRefs(tasks.map { col.document(it.id) })
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "todoLists/${list.id}/tasks")
            Result.failure(e)
        }
    }

    suspend fun moveTasks(source: TodoList, tasks: List<TodoTask>, target: TodoList): Result<Unit> {
        if (tasks.isEmpty()) return Result.success(Unit)
        if (isGuest) {
            GuestStore.moveTasks(tasks.map { it.id }.toSet(), target.id)
            return Result.success(Unit)
        }
        return try {
            requireUserId()
            val sourceKey = security.cachedObjectKey(ShareTarget.TODO, source.id)
                ?: security.awaitObjectKey(ShareTarget.TODO, source.id)
            val targetKey = security.cachedObjectKey(ShareTarget.TODO, target.id)
                ?: security.awaitObjectKey(ShareTarget.TODO, target.id)
            val sourceCol = db.collection("todoLists").document(source.id).collection("tasks")
            val targetCol = db.collection("todoLists").document(target.id).collection("tasks")
            val batch = db.batch()
            tasks.take(400).forEach { task ->
                val fresh = runCatching { sourceCol.document(task.id).get().await() }.getOrNull()
                val payload = fresh?.getString("encPayload")
                val iv = fresh?.getString("encIv")
                val decrypted = if (fresh != null && payload != null && iv != null) {
                    runCatching { task.decryptContent(sourceKey, payload, iv) }.getOrNull() ?: task
                } else task
                batch.set(targetCol.document(task.id), taskDoc(target.id, targetKey, decrypted.copy(completed = decrypted.completed), position = null))
                batch.delete(sourceCol.document(task.id))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "todoLists/${target.id}/tasks")
            Result.failure(e)
        }
    }

    suspend fun reorderTasks(list: TodoList, ordered: List<TodoTask>): Result<Unit> {
        if (ordered.isEmpty()) return Result.success(Unit)
        if (isGuest) {
            GuestStore.reorderTasks(ordered)
            return Result.success(Unit)
        }
        return try {
            requireUserId()
            val key = security.cachedObjectKey(ShareTarget.TODO, list.id)
                ?: security.awaitObjectKey(ShareTarget.TODO, list.id)
            val col = db.collection("todoLists").document(list.id).collection("tasks")
            val batch = db.batch()
            ordered.take(400).forEachIndexed { index, task ->
                batch.update(
                    col.document(task.id),
                    security.encryptedFields(key, taskFields(task.copy(position = index))) +
                        mapOf("updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "todoLists/${list.id}/tasks")
            Result.failure(e)
        }
    }

    // --- NOTES ---

    fun observeNotes(userId: String): Flow<List<Note>> =
        if (isGuest) GuestStore.notes else flow {
            val uid = requireUserId()
            emitAll(
                db.collection("notes")
                    .whereArrayContains("memberUids", uid)
                    .snapshots()
                    .map { snap ->
                        snap.documents.mapNotNull { doc ->
                            val note = doc.toObject(
                                Note::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            ) ?: return@mapNotNull null
                            decryptNoteDoc(doc, note)
                        }.sortedByDescending { it.updatedAt?.seconds ?: 0L }
                    }
                    .retryTransientPermissionDenied()
                    .catch { error ->
                        logError(error, OperationType.LIST, "notes", uid)
                        throw error
                    }
            )
        }.flowOn(Dispatchers.IO)

    private suspend fun decryptNoteDoc(doc: DocumentSnapshot, note: Note): Note {
        val payload = doc.getString("encPayload")
        val iv = doc.getString("encIv")
        if (payload == null || iv == null) return note
        val key = security.cachedObjectKey(ShareTarget.NOTE, doc.id)
            ?: runCatching { security.awaitObjectKey(ShareTarget.NOTE, doc.id, 8_000L) }.getOrNull()
            ?: return note.copy(title = "", body = "")
        val decrypted = runCatching { note.decryptContent(key, payload, iv) }.getOrNull()
        if (decrypted != null) {
            runCatching { security.backfillVaultWrapIfNeeded(ShareTarget.NOTE, doc.id, key, doc) }
            return decrypted
        }
        return note.copy(title = "", body = "")
    }

    suspend fun createNote(
        userId: String,
        title: String,
        body: String,
        colorKey: String = "",
        attachmentCount: Int = 0
    ): Result<String> {
        val cleanTitle = title.trim().take(120)
        val cleanBody = body.take(20_000)
        if (cleanTitle.isEmpty() && cleanBody.isBlank() && attachmentCount == 0) {
            return Result.failure(IllegalArgumentException(msg(R.string.error_note_empty)))
        }
        if (isGuest) {
            return Result.success(GuestStore.createNote(cleanTitle, cleanBody, colorKey))
        }
        return try {
            val uid = requireUserId()
            val key = security.newObjectKey()
            val docRef = db.collection("notes").document()
            security.saveObjectKey(ShareTarget.NOTE, docRef.id, key)
            val vaultKey = ensureVaultKey(uid)
            val doc = mutableMapOf<String, Any?>(
                "ownerUid" to uid,
                "memberUids" to listOf(uid),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            doc.putAll(
                security.encryptedFields(
                    key,
                    noteEncryptedFields(cleanTitle, cleanBody, colorKey, emptyList())
                )
            )
            if (vaultKey != null) doc.putAll(security.vaultWrappedFields(vaultKey, key))
            docRef.set(doc).await()
            runCatching { security.ensureKeyWraps(ShareTarget.NOTE, docRef.id, key, listOf(uid)) }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notes")
            Result.failure(e)
        }
    }

    // --- NOTE ATTACHMENTS ---

    private suspend fun decryptAttachmentDoc(noteId: String, doc: DocumentSnapshot): NoteAttachment? {
        val payload = doc.getString("encPayload") ?: return null
        val iv = doc.getString("encIv") ?: return null
        val key = security.cachedObjectKey(ShareTarget.NOTE, noteId)
            ?: runCatching { security.awaitObjectKey(ShareTarget.NOTE, noteId, 8_000L) }.getOrNull()
            ?: return null
        return runCatching {
            val fields = security.decryptFields(key, payload, iv)
            val name = fields.contentString("name").orEmpty().ifBlank { "file" }.take(120)
            val mime = fields.contentString("mime").orEmpty().ifBlank { "application/octet-stream" }.take(100)
            val storedSize = fields.contentLong("sizeBytes", -1L).takeIf { it >= 0L }
            val inlineData = fields.contentString("data")
            val dataBase64: String
            val sizeBytes: Long
            if (inlineData != null) {
                dataBase64 = inlineData
                sizeBytes = storedSize ?: runCatching {
                    android.util.Base64.decode(inlineData, android.util.Base64.DEFAULT).size.toLong()
                }.getOrDefault(0L)
            } else {
                val chunkCount = fields.contentLong("chunkCount", 0L).toInt()
                if (chunkCount <= 0 || chunkCount > NOTE_ATTACHMENT_MAX_CHUNKS) {
                    return@runCatching null
                }
                val chunksRef = doc.reference.collection("chunks")
                // Chunks are independent Firestore documents: fetch them concurrently.
                val chunkDocs = coroutineScope {
                    (0 until chunkCount).map { index ->
                        async {
                            runCatching { chunksRef.document(index.toString()).get().await() }.getOrNull()
                        }
                    }.awaitAll()
                }
                val builder = StringBuilder()
                var decodedBytes = 0L
                for (chunkDoc in chunkDocs) {
                    val cp = chunkDoc?.getString("encPayload") ?: return@runCatching null
                    val civ = chunkDoc.getString("encIv") ?: return@runCatching null
                    val part = security.decryptFields(key, cp, civ).contentString("data")
                        ?: return@runCatching null
                    builder.append(part)
                    decodedBytes += (part.length / 4L) * 3L
                }
                dataBase64 = builder.toString()
                sizeBytes = storedSize ?: decodedBytes
            }
            NoteAttachment(
                id = doc.id,
                noteId = noteId,
                name = name,
                mime = mime,
                sizeBytes = sizeBytes,
                dataBase64 = dataBase64
            )
        }.getOrNull()
    }

    suspend fun loadNoteAttachment(noteId: String, attachmentId: String): Result<NoteAttachment> {
        if (isGuest) {
            val found = GuestStore.noteAttachments.value.firstOrNull {
                it.id == attachmentId && it.noteId == noteId
            }
            return if (found != null) Result.success(found)
            else Result.failure(IllegalStateException(msg(R.string.error_attachment_read)))
        }
        return try {
            requireUserId()
            val doc = db.collection("notes").document(noteId).collection("attachments")
                .document(attachmentId).get().await()
            val attachment = decryptAttachmentDoc(noteId, doc)
            if (attachment != null) Result.success(attachment)
            else Result.failure(IllegalStateException(msg(R.string.error_attachment_read)))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "notes/$noteId/attachments/$attachmentId")
            Result.failure(e)
        }
    }

    suspend fun addNoteAttachment(note: Note, draft: AttachmentDraft): Result<NoteAttachmentMeta> {
        if (draft.bytes.isEmpty() || draft.bytes.size > MAX_NOTE_ATTACHMENT_BYTES) {
            return Result.failure(IllegalArgumentException(msg(R.string.error_attachment_too_large)))
        }
        if (note.attachments.size >= MAX_NOTE_ATTACHMENTS) {
            return Result.failure(IllegalStateException(msg(R.string.error_attachment_limit)))
        }
        val cleanName = draft.name.trim().take(120).ifBlank { "file" }
        val cleanMime = draft.mime.trim().take(100).ifBlank { "application/octet-stream" }
        val dataBase64 = android.util.Base64.encodeToString(draft.bytes, android.util.Base64.NO_WRAP)
        if (isGuest) {
            // Guest attachments are persisted in SharedPreferences JSON: keep large Base64 writes off the main thread.
            val meta = withContext(Dispatchers.IO) {
                GuestStore.addNoteAttachment(
                    note.id,
                    cleanName,
                    cleanMime,
                    dataBase64,
                    draft.bytes.size.toLong(),
                    draft.thumbnailBase64
                )
            }
            return Result.success(meta)
        }
        return try {
            requireUserId()
            val key = security.cachedObjectKey(ShareTarget.NOTE, note.id)
                ?: security.awaitObjectKey(ShareTarget.NOTE, note.id)
            val docRef = db.collection("notes").document(note.id).collection("attachments").document()
            val raw = draft.bytes
            val chunkCount = (raw.size + NOTE_ATTACHMENT_CHUNK_BYTES - 1) / NOTE_ATTACHMENT_CHUNK_BYTES
            if (chunkCount > NOTE_ATTACHMENT_MAX_CHUNKS) {
                return Result.failure(IllegalArgumentException(msg(R.string.error_attachment_too_large)))
            }
            // Small files stay inline in the attachment document; larger ones are split
            // into encrypted chunk documents (each safely below the Firestore 1 MiB limit).
            val inline = chunkCount <= 1
            val meta = NoteAttachmentMeta(
                id = docRef.id,
                name = cleanName,
                mime = cleanMime,
                sizeBytes = raw.size.toLong(),
                thumbBase64 = draft.thumbnailBase64,
                chunkCount = if (inline) 0 else chunkCount
            )
            val fields = mutableMapOf<String, Any?>(
                "name" to cleanName,
                "mime" to cleanMime,
                "sizeBytes" to raw.size.toLong(),
                "chunkCount" to chunkCount
            )
            if (inline) fields["data"] = dataBase64
            val doc = mutableMapOf<String, Any?>(
                "noteId" to note.id,
                "ownerUid" to note.ownerUid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            doc.putAll(security.encryptedFields(key, fields))
            docRef.set(doc).await()
            if (!inline) {
                try {
                    val chunksRef = docRef.collection("chunks")
                    for (index in 0 until chunkCount) {
                        val start = index * NOTE_ATTACHMENT_CHUNK_BYTES
                        val end = minOf(start + NOTE_ATTACHMENT_CHUNK_BYTES, raw.size)
                        val chunkBase64 = android.util.Base64.encodeToString(
                            raw.copyOfRange(start, end),
                            android.util.Base64.NO_WRAP
                        )
                        val chunkDoc = mutableMapOf<String, Any?>(
                            "attachmentId" to docRef.id,
                            "chunkIndex" to index,
                            "ownerUid" to note.ownerUid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        chunkDoc.putAll(security.encryptedFields(key, mapOf("data" to chunkBase64)))
                        chunksRef.document(index.toString()).set(chunkDoc).await()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Do not leave a half-written attachment behind if a chunk fails.
                    runCatching { deleteSubcollection(docRef.collection("chunks")) }
                    runCatching { docRef.delete().await() }
                    throw e
                }
            }
            val updatedMeta = note.attachments.filterNot { it.id == meta.id } + meta
            db.collection("notes").document(note.id).update(
                security.encryptedFields(
                    key,
                    noteEncryptedFields(note.title, note.body, note.colorKey, updatedMeta)
                ) + mapOf("updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(meta)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notes/${note.id}/attachments")
            Result.failure(e)
        }
    }

    suspend fun deleteNoteAttachment(note: Note, attachmentId: String): Result<Unit> {
        if (isGuest) {
            GuestStore.deleteNoteAttachment(attachmentId)
            return Result.success(Unit)
        }
        return try {
            requireUserId()
            val key = security.cachedObjectKey(ShareTarget.NOTE, note.id)
                ?: security.awaitObjectKey(ShareTarget.NOTE, note.id)
            val attachmentRef = db.collection("notes").document(note.id)
                .collection("attachments").document(attachmentId)
            // Delete chunk documents first: deleting the parent does not delete subcollections.
            // The note still exists here, so members are allowed to list and delete its chunks
            // (this also cleans up chunked attachments created before chunkCount metadata existed).
            deleteSubcollection(attachmentRef.collection("chunks"))
            attachmentRef.delete().await()
            val updatedMeta = note.attachments.filterNot { it.id == attachmentId }
            db.collection("notes").document(note.id).update(
                security.encryptedFields(
                    key,
                    noteEncryptedFields(note.title, note.body, note.colorKey, updatedMeta)
                ) + mapOf("updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "notes/${note.id}/attachments/$attachmentId")
            Result.failure(e)
        }
    }

    suspend fun deleteAllNoteAttachments(note: Note) {
        if (isGuest) {
            GuestStore.deleteNoteAttachmentsForNote(note.id)
            return
        }
        runCatching {
            requireUserId()
            val attachmentsRef = db.collection("notes").document(note.id).collection("attachments")
            if (note.attachments.isNotEmpty()) {
                // Delete known attachments and their chunks by id (works even after the note doc
                // was removed for undo, because each document records its ownerUid).
                for (meta in note.attachments) {
                    val attachmentRef = attachmentsRef.document(meta.id)
                    if (meta.chunkCount > 0) {
                        for (index in 0 until meta.chunkCount) {
                            runCatching {
                                attachmentRef.collection("chunks").document(index.toString()).delete().await()
                            }
                        }
                    }
                    runCatching { attachmentRef.delete().await() }
                }
            } else {
                // Legacy fallback while the note document still exists.
                val docs = runCatching { attachmentsRef.get().await().documents }.getOrDefault(emptyList())
                for (doc in docs) {
                    runCatching { deleteSubcollection(doc.reference.collection("chunks")) }
                }
                if (docs.isNotEmpty()) deleteRefs(docs.map { it.reference })
            }
        }
    }

    suspend fun updateNote(
        note: Note,
        title: String,
        body: String,
        colorKey: String = note.colorKey,
        pendingAttachments: Int = 0
    ): Result<Unit> {
        val cleanTitle = title.trim().take(120)
        val cleanBody = body.take(20_000)
        if (cleanTitle.isEmpty() && cleanBody.isBlank() && note.attachments.isEmpty() && pendingAttachments == 0) {
            return Result.failure(IllegalArgumentException(msg(R.string.error_note_empty)))
        }
        if (isGuest) {
            GuestStore.updateNote(note.id, cleanTitle, cleanBody, colorKey)
            return Result.success(Unit)
        }
        return try {
            requireUserId()
            val key = security.cachedObjectKey(ShareTarget.NOTE, note.id)
                ?: security.awaitObjectKey(ShareTarget.NOTE, note.id)
            db.collection("notes").document(note.id).update(
                security.encryptedFields(
                    key,
                    noteEncryptedFields(cleanTitle, cleanBody, colorKey, note.attachments)
                ) +
                    mapOf("updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notes/${note.id}")
            Result.failure(e)
        }
    }

    suspend fun deleteNote(note: Note): Result<Unit> {
        if (isGuest) {
            GuestStore.deleteNote(note.id)
            return Result.success(Unit)
        }
        return try {
            requireUserId()
            deleteSubcollection(db.collection("notes").document(note.id).collection("keys"))
            db.collection("notes").document(note.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "notes/${note.id}")
            Result.failure(e)
        }
    }

    suspend fun restoreNote(note: Note): Result<Unit> {
        if (isGuest) {
            GuestStore.restoreNote(note)
            return Result.success(Unit)
        }
        return try {
            val uid = requireUserId()
            val key = security.cachedObjectKey(ShareTarget.NOTE, note.id)
                ?: security.awaitObjectKey(ShareTarget.NOTE, note.id)
            val vaultKey = ensureVaultKey(uid)
            val doc = mutableMapOf<String, Any?>(
                "ownerUid" to note.ownerUid,
                "memberUids" to note.memberUids,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            doc.putAll(
                security.encryptedFields(
                    key,
                    noteEncryptedFields(note.title, note.body, note.colorKey, note.attachments)
                )
            )
            if (vaultKey != null && note.ownerUid == uid) {
                doc.putAll(security.vaultWrappedFields(vaultKey, key))
            }
            db.collection("notes").document(note.id).set(doc).await()
            runCatching { security.ensureKeyWraps(ShareTarget.NOTE, note.id, key, note.memberUids) }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notes/${note.id}")
            Result.failure(e)
        }
    }

    // --- HELPERS ---

    private suspend fun deleteSubcollection(collection: com.google.firebase.firestore.CollectionReference) {
        val docs = collection.get().await().documents
        if (docs.isEmpty()) return
        docs.chunked(400).forEach { chunk ->
            deleteRefs(chunk.map { it.reference })
        }
    }

    private suspend fun deleteRefs(refs: List<DocumentReference>) {
        if (refs.isEmpty()) return
        refs.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { batch.delete(it) }
            batch.commit().await()
        }
    }

    private fun logError(error: Throwable, type: OperationType, path: String, uid: String) {
        runCatching { handleFirestoreError(error, type, path) }
    }
}
