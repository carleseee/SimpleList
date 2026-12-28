package com.carlese.simplelist.app

import android.util.Base64
import com.carlese.simplelist.app.data.model.MAX_NOTE_ATTACHMENT_BYTES
import com.carlese.simplelist.app.data.model.NOTE_ATTACHMENT_CHUNK_BYTES
import com.carlese.simplelist.app.data.model.NOTE_ATTACHMENT_MAX_CHUNKS
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NoteAttachmentChunkingTest {

    @Test
    fun chunkConstantsFitLimits() {
        // Base64 of chunks can only be concatenated directly when full chunks are a multiple of 3 bytes.
        assertEquals(0, NOTE_ATTACHMENT_CHUNK_BYTES % 3)
        val maxChunks = (MAX_NOTE_ATTACHMENT_BYTES + NOTE_ATTACHMENT_CHUNK_BYTES - 1) / NOTE_ATTACHMENT_CHUNK_BYTES
        assertTrue(maxChunks <= NOTE_ATTACHMENT_MAX_CHUNKS)
    }

    @Test
    fun concatenatedChunkBase64DecodesToOriginalBytes() {
        val original = Random(42).nextBytes(1_000_000)
        val parts = original.toList().chunked(NOTE_ATTACHMENT_CHUNK_BYTES).map { it.toByteArray() }
        val joined = parts.joinToString("") {
            Base64.encodeToString(it, Base64.NO_WRAP)
        }
        assertArrayEquals(original, Base64.decode(joined, Base64.DEFAULT))
        assertEquals(3, parts.size)
    }
}
