package com.carlese.simplelist.app.data.security

import com.carlese.simplelist.app.data.model.ListItem
import com.carlese.simplelist.app.data.model.Note
import com.carlese.simplelist.app.data.model.NoteAttachmentMeta
import com.carlese.simplelist.app.data.model.SimpleList
import com.carlese.simplelist.app.data.model.TodoList
import com.carlese.simplelist.app.data.model.TodoStep
import com.carlese.simplelist.app.data.model.TodoTask

fun SimpleList.decryptContent(key: ByteArray, payload: String, iv: String): SimpleList {
    val fields = ContentCrypto.decrypt(key, payload, iv)
    return copy(
        name = fields.contentString("name", name),
        colorKey = fields.contentString("colorKey", colorKey),
        iconKey = fields.contentString("iconKey", iconKey)
    )
}

fun TodoList.decryptContent(key: ByteArray, payload: String, iv: String): TodoList {
    val fields = ContentCrypto.decrypt(key, payload, iv)
    return copy(
        name = fields.contentString("name", name),
        colorKey = fields.contentString("colorKey", colorKey),
        iconKey = fields.contentString("iconKey", iconKey)
    )
}

fun ListItem.decryptContent(key: ByteArray, payload: String, iv: String): ListItem {
    val fields = ContentCrypto.decrypt(key, payload, iv)
    return copy(
        name = fields.contentString("name", name),
        checked = fields.contentLong("checked", if (checked) 1L else 0L) == 1L,
        sortIndex = fields.contentInt("sortIndex", sortIndex),
        position = (fields["position"] as? Number)?.toInt()
    )
}

fun TodoTask.decryptContent(key: ByteArray, payload: String, iv: String): TodoTask {
    val fields = ContentCrypto.decrypt(key, payload, iv)
    val steps = (fields["steps"] as? List<*>).orEmpty().mapNotNull { raw ->
        @Suppress("UNCHECKED_CAST")
        val map = raw as? Map<String, Any?> ?: return@mapNotNull null
        TodoStep(
            id = map.contentString("id").orEmpty(),
            text = map.contentString("text").orEmpty(),
            done = (map["done"] as? Boolean) ?: ((map["done"] as? Number)?.toInt() == 1)
        )
    }.filter { it.text.isNotBlank() }
    return copy(
        title = fields.contentString("title", title),
        notes = fields.contentString("notes", notes),
        dueAtMillis = (fields["dueAtMillis"] as? Number)?.toLong(),
        priority = fields.contentString("priority", priority).takeIf { it in PRIORITIES } ?: "NONE",
        recurrence = fields.contentString("recurrence", recurrence).takeIf { it in RECURRENCES } ?: "NONE",
        snoozedUntilMillis = (fields["snoozedUntilMillis"] as? Number)?.toLong(),
        steps = steps,
        completed = fields.contentLong("completed", if (completed) 1L else 0L) == 1L,
        sortIndex = fields.contentInt("sortIndex", sortIndex),
        position = (fields["position"] as? Number)?.toInt()
    )
}

fun Note.decryptContent(key: ByteArray, payload: String, iv: String): Note {
    val fields = ContentCrypto.decrypt(key, payload, iv)
    val attachments = (fields["attachments"] as? List<*>).orEmpty().mapNotNull { raw ->
        @Suppress("UNCHECKED_CAST")
        val map = raw as? Map<String, Any?> ?: return@mapNotNull null
        val id = map.contentString("id").orEmpty()
        if (id.isBlank()) return@mapNotNull null
        NoteAttachmentMeta(
            id = id,
            name = map.contentString("name").orEmpty(),
            mime = map.contentString("mime").orEmpty(),
            sizeBytes = (map["sizeBytes"] as? Number)?.toLong() ?: 0L,
            thumbBase64 = map.contentString("thumb")?.takeIf { it.isNotBlank() },
            chunkCount = (map["chunkCount"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
        )
    }
    return copy(
        title = fields.contentString("title", title),
        body = fields.contentString("body", body),
        colorKey = fields.contentString("colorKey", colorKey),
        attachments = attachments
    )
}

fun noteEncryptedFields(
    title: String,
    body: String,
    colorKey: String,
    attachments: List<NoteAttachmentMeta>
): Map<String, Any?> = mapOf(
    "title" to title,
    "body" to body,
    "colorKey" to colorKey,
    "attachments" to attachments.map { attachment ->
        buildMap<String, Any?> {
            put("id", attachment.id)
            put("name", attachment.name)
            put("mime", attachment.mime)
            put("sizeBytes", attachment.sizeBytes)
            if (attachment.chunkCount > 0) put("chunkCount", attachment.chunkCount)
            attachment.thumbBase64?.takeIf { it.isNotBlank() }?.let { put("thumb", it) }
        }
    }
)

val PRIORITIES = listOf("NONE", "LOW", "MEDIUM", "HIGH")
val RECURRENCES = listOf("NONE", "DAILY", "WEEKLY", "MONTHLY")
