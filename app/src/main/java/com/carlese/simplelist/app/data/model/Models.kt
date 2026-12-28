package com.carlese.simplelist.app.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val photoUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserDirectoryEntry(
    @DocumentId val id: String = "",
    val uid: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SimpleList(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val name: String = "",
    val sortOrder: Int = 0,
    val colorKey: String = "",
    val iconKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isShared: Boolean get() = memberUids.size > 1
}

@Keep
@IgnoreExtraProperties
data class ListItem(
    @DocumentId val id: String = "",
    val listId: String = "",
    val name: String = "",
    val checked: Boolean = false,
    /** Order inside a batch, so items added together keep their sequence. */
    val sortIndex: Int = 0,
    /** Manual drag-and-drop position inside the list; null means not reordered. */
    val position: Int? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TodoList(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val name: String = "",
    val sortOrder: Int = 0,
    val colorKey: String = "",
    val iconKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isShared: Boolean get() = memberUids.size > 1
}

@Keep
@IgnoreExtraProperties
data class TodoStep(
    val id: String = "",
    val text: String = "",
    val done: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class TodoTask(
    @DocumentId val id: String = "",
    val listId: String = "",
    val title: String = "",
    val notes: String = "",
    val dueAtMillis: Long? = null,
    val priority: String = "NONE",
    /** NONE, DAILY, WEEKLY or MONTHLY. */
    val recurrence: String = "NONE",
    /** Temporary reminder override after snoozing; null when not snoozed. */
    val snoozedUntilMillis: Long? = null,
    val steps: List<TodoStep> = emptyList(),
    val completed: Boolean = false,
    val sortIndex: Int = 0,
    val position: Int? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun hasOverdue(nowMillis: Long): Boolean =
        !completed && dueAtMillis != null && dueAtMillis < nowMillis
}

@Keep
@IgnoreExtraProperties
data class Note(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val body: String = "",
    val colorKey: String = "",
    /** Encrypted attachment metadata (content lives in notes/{id}/attachments). */
    val attachments: List<NoteAttachmentMeta> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isShared: Boolean get() = memberUids.size > 1
}

data class SharedMember(
    val uid: String,
    val displayName: String,
    val photoUrl: String? = null,
    val isOwner: Boolean = false
)

enum class ShareTarget(val collection: String, val childCollections: List<String>) {
    LIST("lists", listOf("items", "keys")),
    TODO("todoLists", listOf("tasks", "keys")),
    NOTE("notes", listOf("keys"))
}
