package com.carlese.simplelist.app.data.model

import android.util.Base64

const val MAX_NOTE_ATTACHMENT_BYTES = 10 * 1024 * 1024
const val MAX_NOTE_ATTACHMENT_THUMB_BYTES = 18 * 1024
const val MAX_NOTE_ATTACHMENTS = 10
/**
 * Raw bytes per encrypted Firestore chunk. Kept a multiple of 3 so each chunk's
 * Base64 string can be concatenated directly into the Base64 of the whole file.
 * 450 KB raw -> ~819 KB encrypted payload field, safely below Firestore's 1 MiB doc limit.
 */
const val NOTE_ATTACHMENT_CHUNK_BYTES = 450 * 1024
const val NOTE_ATTACHMENT_INLINE_MAX_BYTES = NOTE_ATTACHMENT_CHUNK_BYTES
const val NOTE_ATTACHMENT_MAX_CHUNKS = 64

/** Lightweight attachment metadata stored encrypted inside the note document. */
data class NoteAttachmentMeta(
    val id: String = "",
    val name: String = "",
    val mime: String = "",
    val sizeBytes: Long = 0,
    /** Tiny Base64 JPEG preview for images, stored with the note to avoid extra reads. */
    val thumbBase64: String? = null,
    /** Number of chunk documents when the file is stored in chunks; 0 for inline attachments. */
    val chunkCount: Int = 0
) {
    val isImage: Boolean get() = mime.startsWith("image/", ignoreCase = true)

    fun thumbnailBytes(): ByteArray? = thumbBase64?.let {
        runCatching { Base64.decode(it, Base64.DEFAULT) }.getOrNull()
    }
}

/** A file or image attached to a note. Content is stored end-to-end encrypted on Firestore. */
data class NoteAttachment(
    val id: String = "",
    val noteId: String = "",
    val name: String = "",
    val mime: String = "",
    val sizeBytes: Long = 0,
    /** Base64 content, decrypted in memory only. */
    val dataBase64: String? = null
) {
    val isImage: Boolean get() = mime.startsWith("image/", ignoreCase = true)

    fun decodedBytes(): ByteArray? = dataBase64?.let {
        runCatching { Base64.decode(it, Base64.DEFAULT) }.getOrNull()
    }
}

/** Newly picked attachment not saved yet. */
class AttachmentDraft(
    val name: String,
    val mime: String,
    val bytes: ByteArray,
    /** Small Base64 JPEG thumbnail (images only) cached in the note metadata. */
    val thumbnailBase64: String? = null
)
