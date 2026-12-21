package com.khemanthkota.tollywoodtycoon.empire

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import org.junit.Assert.*
import org.junit.Test

@RunWith(AndroidJUnit4::class)
class CareerBackupInteropDeviceTest {
    @Test fun decryptsIndependentUtf8Pbkdf2AesGcmReference() {
        // Generated independently using Python hashlib.pbkdf2_hmac and AESGCM;
        // fixed salt/IV only for a reproducible test, never for live encryption.
        val hex = "43454241434b555001000102030405060708090a0b0c0d0e0f101112131415161718191a1bff57eee9e371e07970d1de36bc602bdc7815e3b9c2fd4d5809c634b49f47ef9922bdc43c336353440257155e"
        val envelope = hex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        val password = "cinéma-తెలుగు-2026".toCharArray()
        try {
            assertTrue(CareerBackupCipher.isAvailable())
            assertArrayEquals("portable-career-reference-v1".toByteArray(Charsets.UTF_8),
                CareerBackupCipher.decrypt(envelope, password))
        } finally { password.fill('\u0000') }
    }
}
