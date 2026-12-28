package com.carlese.simplelist.app

import com.carlese.simplelist.app.data.backup.RecoveryBackupPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RecoveryBackupPayloadTest {
    @Test
    fun encodeDecodeRoundTrip() {
        val raw = RecoveryBackupPayload.encode("uid-123", "ABCD-EFGH-2345-6789", updatedAt = 42L)
        val decoded = RecoveryBackupPayload.decode(raw)
        assertEquals("uid-123", decoded?.uid)
        assertEquals("ABCD-EFGH-2345-6789", decoded?.recoveryPhrase)
    }

    @Test
    fun invalidPayloadsReturnNull() {
        assertNull(RecoveryBackupPayload.decode(null))
        assertNull(RecoveryBackupPayload.decode(""))
        assertNull(RecoveryBackupPayload.decode("not-json"))
        assertNull(RecoveryBackupPayload.decode("{\"version\":1}"))
        assertNull(RecoveryBackupPayload.decode("{\"uid\":\"u\"}"))
    }
}
