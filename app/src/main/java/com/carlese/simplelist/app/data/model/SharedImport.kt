package com.carlese.simplelist.app.data.model

import android.content.Intent
import android.net.Uri
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets

data class SharedImportItem(
    val name: String,
    val done: Boolean = false
)

/**
 * Payload carried by a Simple List share link (`simplelist://import?d=...` or the
 * hosting landing page). Used to import a list, to-do list or note on another device.
 */
sealed interface SharedImport {
    val name: String

    data class ListImport(
        override val name: String,
        val colorKey: String,
        val items: List<SharedImportItem>,
        val iconKey: String = ""
    ) : SharedImport

    data class TodoImport(
        override val name: String,
        val colorKey: String,
        val tasks: List<SharedImportItem>,
        val iconKey: String = ""
    ) : SharedImport

    data class NoteImport(
        val title: String,
        val colorKey: String,
        val body: String
    ) : SharedImport {
        override val name: String get() = title
    }

    /**
     * Invite to join an existing encrypted object as a participant. The object key is
     * carried only in the URL fragment so the hosting site never receives it.
     */
    data class Invite(
        /** "list", "todo" or "note". */
        val kind: String,
        val objectId: String,
        val keyBase64: String
    ) : SharedImport {
        override val name: String get() = ""
    }
}

object SharedImportCodec {
    /** Landing page hosted on Firebase Hosting that redirects to the app scheme. */
    const val HOSTING_HOST = "simplelist-app-2026.firebaseapp.com"
    const val HOSTING_BASE_URL = "https://$HOSTING_HOST/import.html"
    const val APP_SCHEME = "simplelist"
    const val APP_HOST = "import"

    private const val PARAM = "d"
    private const val MAX_ITEMS = 500
    private const val MAX_ITEM_LEN = 200
    private const val MAX_TITLE_LEN = 120
    private const val MAX_NOTE_BODY = 15_000
    private const val MAX_COLOR_LEN = 20

    private const val BASE64_FLAGS = Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING

    fun encode(value: SharedImport): String {
        val json = JSONObject()
        when (value) {
            is SharedImport.ListImport -> {
                json.put("t", "list")
                json.put("n", value.name.take(MAX_TITLE_LEN))
                json.put("c", value.colorKey.take(MAX_COLOR_LEN))
                value.iconKey.take(24).takeIf { it.isNotBlank() }?.let { json.put("ic", it) }
                json.put("i", itemsJson(value.items))
            }
            is SharedImport.TodoImport -> {
                json.put("t", "todo")
                json.put("n", value.name.take(MAX_TITLE_LEN))
                json.put("c", value.colorKey.take(MAX_COLOR_LEN))
                value.iconKey.take(24).takeIf { it.isNotBlank() }?.let { json.put("ic", it) }
                json.put("i", itemsJson(value.tasks))
            }
            is SharedImport.NoteImport -> {
                json.put("t", "note")
                json.put("n", value.title.take(MAX_TITLE_LEN))
                json.put("c", value.colorKey.take(MAX_COLOR_LEN))
                json.put("b", value.body.take(MAX_NOTE_BODY))
            }
            is SharedImport.Invite -> {
                json.put("t", "invite")
                json.put("k", value.kind.take(8))
                json.put("id", value.objectId.take(128))
                json.put("key", value.keyBase64.take(128))
            }
        }
        val bytes = json.toString().toByteArray(StandardCharsets.UTF_8)
        return Base64.encodeToString(bytes, BASE64_FLAGS)
    }

    private fun itemsJson(items: List<SharedImportItem>): JSONArray {
        val array = JSONArray()
        items.take(MAX_ITEMS).forEach { item ->
            val clean = item.name.trim().take(MAX_ITEM_LEN)
            if (clean.isEmpty()) return@forEach
            array.put(JSONObject().apply {
                put("n", clean)
                if (item.done) put("d", true)
            })
        }
        return array
    }

    fun decode(raw: String?): SharedImport? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val bytes = Base64.decode(raw, BASE64_FLAGS)
            val json = JSONObject(String(bytes, StandardCharsets.UTF_8))
            val name = json.optString("n").trim().take(MAX_TITLE_LEN)
            val color = json.optString("c").trim().take(MAX_COLOR_LEN)
            val iconKey = json.optString("ic").trim().take(24)
            when (json.optString("t")) {
                "list" -> {
                    val items = parseItems(json)
                    if (name.isEmpty() && items.isEmpty()) null
                    else SharedImport.ListImport(name, color, items, iconKey)
                }
                "todo" -> {
                    val items = parseItems(json)
                    if (name.isEmpty() && items.isEmpty()) null
                    else SharedImport.TodoImport(name, color, items, iconKey)
                }
                "note" -> {
                    val body = json.optString("b").take(MAX_NOTE_BODY)
                    if (name.isEmpty() && body.isBlank()) null
                    else SharedImport.NoteImport(name, color, body)
                }
                "invite" -> {
                    val kind = json.optString("k").trim()
                    val objectId = json.optString("id").trim()
                    val key = json.optString("key").trim()
                    if (kind !in setOf("list", "todo", "note") || objectId.isEmpty() || key.isEmpty()) null
                    else SharedImport.Invite(kind, objectId, key)
                }
                else -> null
            }
        }.getOrNull()
    }

    private fun parseItems(json: JSONObject): List<SharedImportItem> {
        val array = json.optJSONArray("i") ?: return emptyList()
        val out = ArrayList<SharedImportItem>()
        val count = minOf(array.length(), MAX_ITEMS)
        for (index in 0 until count) {
            val obj = array.optJSONObject(index) ?: continue
            val itemName = obj.optString("n").trim().take(MAX_ITEM_LEN)
            if (itemName.isEmpty()) continue
            out += SharedImportItem(itemName, obj.optBoolean("d", false))
        }
        return out
    }

    /** Link shared through WhatsApp/email: opens the landing page, which redirects to the app. */
    fun shareUrl(value: SharedImport): String = "$HOSTING_BASE_URL#$PARAM=${encode(value)}"

    /** Builds an invite payload for an existing object. */
    fun invite(target: ShareTarget, objectId: String, key: ByteArray): SharedImport.Invite {
        val kind = when (target) {
            ShareTarget.LIST -> "list"
            ShareTarget.TODO -> "todo"
            ShareTarget.NOTE -> "note"
        }
        val encodedKey = Base64.encodeToString(key, BASE64_FLAGS)
        return SharedImport.Invite(kind = kind, objectId = objectId, keyBase64 = encodedKey)
    }

    fun targetOf(invite: SharedImport.Invite): ShareTarget? = when (invite.kind) {
        "list" -> ShareTarget.LIST
        "todo" -> ShareTarget.TODO
        "note" -> ShareTarget.NOTE
        else -> null
    }

    fun decodeInviteKey(invite: SharedImport.Invite): ByteArray? = runCatching {
        Base64.decode(invite.keyBase64, BASE64_FLAGS)
    }.getOrNull()?.takeIf { it.size == 32 }

    /** Direct app link understood by MainActivity. */
    fun appLink(value: SharedImport): String = "$APP_SCHEME://$APP_HOST?$PARAM=${encode(value)}"

    fun extractFromIntent(intent: Intent?): SharedImport? {
        val data: Uri = intent?.data ?: return null
        val scheme = data.scheme?.lowercase()
        return when {
            scheme == APP_SCHEME -> {
                if (!data.host.equals(APP_HOST, ignoreCase = true)) null
                else decode(data.getQueryParameter(PARAM))
            }
            scheme == "https" -> {
                // Verified Android App Link straight from WhatsApp to the landing URL.
                if (!data.host.equals(HOSTING_HOST, ignoreCase = true)) null
                else if (!data.path.orEmpty().startsWith("/import")) null
                else {
                    val fragmentMatch = Regex("(?:^#|&)$PARAM=([A-Za-z0-9_-]+)")
                        .find(data.fragment.orEmpty())
                    decode(fragmentMatch?.groupValues?.getOrNull(1) ?: data.getQueryParameter(PARAM))
                }
            }
            else -> null
        }
    }
}
