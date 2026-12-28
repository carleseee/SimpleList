package com.carlese.simplelist.app

import com.carlese.simplelist.app.data.security.ContentCrypto
import com.carlese.simplelist.app.data.security.contentInt
import com.carlese.simplelist.app.data.security.contentLong
import com.carlese.simplelist.app.data.security.contentString
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ContentCryptoTest {
    @Test
    fun encryptDecryptRoundTripKeepsFields() {
        val key = ContentCrypto.newObjectKey()
        assertEquals(32, key.size)
        val encrypted = ContentCrypto.encrypt(
            key,
            mapOf(
                "name" to "Latte",
                "checked" to 1,
                "position" to 3,
                "steps" to listOf(mapOf("text" to "Primo", "done" to true))
            )
        )
        val fields = ContentCrypto.decrypt(key, encrypted.payload, encrypted.iv)
        assertEquals("Latte", fields.contentString("name"))
        assertEquals(1L, fields.contentLong("checked", 0L))
        assertEquals(3, fields.contentInt("position", -1))
        val steps = fields["steps"] as List<*>
        val first = steps.first() as Map<*, *>
        assertEquals("Primo", first["text"])
        assertEquals(true, first["done"])
    }

    @Test
    fun wrongKeyCannotDecrypt() {
        val encrypted = ContentCrypto.encrypt(ContentCrypto.newObjectKey(), mapOf("name" to "Pane"))
        val otherKey = ContentCrypto.newObjectKey()
        assertThrows(Exception::class.java) {
            ContentCrypto.decrypt(otherKey, encrypted.payload, encrypted.iv)
        }
    }

    @Test
    fun randomKeysDiffer() {
        val a = ContentCrypto.newObjectKey()
        val b = ContentCrypto.newObjectKey()
        assertArrayEquals(a, a)
        assertEquals(false, a.contentEquals(b))
    }
}
