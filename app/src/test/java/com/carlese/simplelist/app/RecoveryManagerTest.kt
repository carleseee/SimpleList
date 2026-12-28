package com.carlese.simplelist.app

import com.carlese.simplelist.app.data.security.ContentCrypto
import com.carlese.simplelist.app.data.security.RecoveryManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RecoveryManagerTest {
    @Test
    fun generatedPhraseHasExpectedFormat() {
        val phrase = RecoveryManager.generatePhrase()
        assertEquals("XXXX-XXXX-XXXX-XXXX".length, phrase.length)
        assertEquals(4, phrase.split("-").size)
        assertTrue(phrase.split("-").all { it.length == 4 })
    }

    @Test
    fun normalizePhraseIsCaseAndSeparatorInsensitive() {
        assertEquals("ABCD2345EFGH6789", RecoveryManager.normalizePhrase("abcd-2345 efgh 6789"))
    }

    @Test
    fun wrapAndUnwrapRoundTrip() {
        val key = ContentCrypto.newObjectKey()
        val phrase = RecoveryManager.generatePhrase()
        val wrapped = RecoveryManager.wrap(key, phrase)
        val restored = RecoveryManager.unwrap(phrase.lowercase(), wrapped.salt, wrapped.iv, wrapped.wrappedKey)
        assertTrue(key.contentEquals(restored))
    }

    @Test
    fun wrongPhraseFailsToUnwrap() {
        val wrapped = RecoveryManager.wrap(ContentCrypto.newObjectKey(), RecoveryManager.generatePhrase())
        assertThrows(Exception::class.java) {
            RecoveryManager.unwrap(
                RecoveryManager.generatePhrase(),
                wrapped.salt,
                wrapped.iv,
                wrapped.wrappedKey
            )
        }
    }
}
