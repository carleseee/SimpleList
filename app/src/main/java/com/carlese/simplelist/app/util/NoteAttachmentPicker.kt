package com.carlese.simplelist.app.util

import android.content.ActivityNotFoundException
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.core.content.FileProvider
import androidx.core.graphics.scale
import com.carlese.simplelist.app.R
import com.carlese.simplelist.app.data.model.AttachmentDraft
import com.carlese.simplelist.app.data.model.MAX_NOTE_ATTACHMENT_BYTES
import com.carlese.simplelist.app.data.model.MAX_NOTE_ATTACHMENT_THUMB_BYTES
import com.carlese.simplelist.app.data.model.NoteAttachment
import java.io.ByteArrayOutputStream
import java.io.File

/** Reads picked images/documents from the system picker and prepares them for encrypted storage. */
object NoteAttachmentPicker {

    fun load(context: Context, uri: Uri): Result<AttachmentDraft> = runCatching {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri)?.takeIf { it.isNotBlank() } ?: "application/octet-stream"
        val rawName = queryDisplayName(resolver, uri)
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "file"
        if (mime.startsWith("image/", ignoreCase = true)) {
            val encoded = compressImage(resolver, uri)
                ?: throw IllegalArgumentException(context.getString(R.string.error_attachment_read))
            if (encoded.bytes.isEmpty() || encoded.bytes.size > MAX_NOTE_ATTACHMENT_BYTES) {
                throw IllegalArgumentException(context.getString(R.string.error_attachment_too_large))
            }
            val baseName = rawName.replace(Regex("\\.[A-Za-z0-9]{2,5}$"), "").ifBlank { "image" }
            AttachmentDraft(
                name = "$baseName.jpg".take(120),
                mime = "image/jpeg",
                bytes = encoded.bytes,
                thumbnailBase64 = encoded.thumbnail?.let {
                    Base64.encodeToString(it, Base64.NO_WRAP)
                }
            )
        } else {
            val bytes = resolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_NOTE_ATTACHMENT_BYTES) {
                        throw IllegalArgumentException(context.getString(R.string.error_attachment_too_large))
                    }
                    out.write(buffer, 0, read)
                }
                out.toByteArray()
            } ?: throw IllegalArgumentException(context.getString(R.string.error_attachment_read))
            if (bytes.isEmpty()) throw IllegalArgumentException(context.getString(R.string.error_attachment_read))
            AttachmentDraft(rawName.take(120), mime.take(100), bytes)
        }
    }

    private fun queryDisplayName(resolver: ContentResolver, uri: Uri): String? = runCatching {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index)?.takeIf { it.isNotBlank() } else null
            } else null
        }
    }.getOrNull()

    private class EncodedImage(val bytes: ByteArray, val thumbnail: ByteArray?)

    private fun compressImage(resolver: ContentResolver, uri: Uri): EncodedImage? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        val longest = maxOf(bounds.outWidth, bounds.outHeight)
        while (longest / sample > 2048) sample *= 2
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null

        val bytes = encodeJpeg(
            bitmap = decoded,
            maxBytes = MAX_NOTE_ATTACHMENT_BYTES,
            dimensions = intArrayOf(2048, 1600, 1280, 1024, 800, 640),
            qualities = intArrayOf(86, 76, 66, 56, 46)
        ) ?: return null
        // Sharp preview cached in the encrypted note metadata: cards never need an extra read.
        // Kept under 18 KB so up to 10 attachments stay well within the note document budget.
        val thumbnail = encodeJpeg(
            bitmap = decoded,
            maxBytes = MAX_NOTE_ATTACHMENT_THUMB_BYTES,
            dimensions = intArrayOf(512, 448, 384, 320, 256),
            qualities = intArrayOf(72, 62, 52, 42)
        )
        return EncodedImage(bytes, thumbnail)
    }

    private fun encodeJpeg(
        bitmap: Bitmap,
        maxBytes: Int,
        dimensions: IntArray,
        qualities: IntArray
    ): ByteArray? {
        for (maxDimension in dimensions) {
            val scaled = scaleDown(bitmap, maxDimension)
            for (quality in qualities) {
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                val bytes = out.toByteArray()
                if (bytes.isNotEmpty() && bytes.size <= maxBytes) return bytes
            }
        }
        return null
    }

    private fun scaleDown(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= maxDimension) return bitmap
        val ratio = maxDimension.toFloat() / longest
        return bitmap.scale(
            (bitmap.width * ratio).toInt().coerceAtLeast(1),
            (bitmap.height * ratio).toInt().coerceAtLeast(1)
        )
    }

    /** Decodes a small JPEG-friendly bitmap for in-app previews. */
    fun decodeBitmap(bytes: ByteArray, maxDimension: Int = 1024): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        val longest = maxOf(bounds.outWidth, bounds.outHeight)
        while (longest / sample > maxDimension) sample *= 2
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
    }.getOrNull()
}

/** Opens an attachment with the system viewer (or share sheet as fallback). */
object NoteAttachmentOpener {
    fun open(context: Context, attachment: NoteAttachment, bytes: ByteArray): Boolean =
        open(context, attachment.id, attachment.name, attachment.mime, bytes)

    fun open(context: Context, id: String, name: String, mime: String, bytes: ByteArray): Boolean {
        val dir = File(context.cacheDir, "note_attachments").apply { mkdirs() }
        val safeName = name.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "file" }
        val file = File(dir, "${id.take(12)}_$safeName")
        runCatching { file.writeBytes(bytes) }.getOrElse { return false }
        val uri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull() ?: return false
        val cleanMime = mime.ifBlank { "application/octet-stream" }
        val view = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, cleanMime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return try {
            context.startActivity(Intent.createChooser(view, name))
            true
        } catch (_: ActivityNotFoundException) {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = cleanMime
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            runCatching { context.startActivity(Intent.createChooser(send, name)) }.isSuccess
        }
    }
}
