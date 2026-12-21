package com.khemanthkota.tollywoodtycoon.empire

import javax.crypto.KeyGenerator
import org.junit.Assert.*
import org.junit.Test

class CareerSaveCipherTest {
    private fun newKey() = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    private val raw = """{"version":1,"cash":900,"history":[]}""".toByteArray()

    @Test fun roundTripUsesIndependentRandomizedEnvelopes() {
        val key = newKey()
        val first = CareerSaveCipher.encrypt(raw, key, "career-a")
        val second = CareerSaveCipher.encrypt(raw, key, "career-a")
        assertFalse(first.contentEquals(second))
        assertFalse(first.toString(Charsets.UTF_8).contains("history"))
        assertArrayEquals(raw, CareerSaveCipher.decrypt(first, key, "career-a"))
        assertArrayEquals(raw, CareerSaveCipher.decrypt(second, key, "career-a"))
    }

    @Test fun authenticationRejectsCorruptionWrongKeyAndSlot() {
        val key = newKey()
        val encrypted = CareerSaveCipher.encrypt(raw, key, "career-a")
        val corrupt = encrypted.copyOf().apply { this[lastIndex] = (this[lastIndex].toInt() xor 1).toByte() }
        for (attempt in listOf(
            { CareerSaveCipher.decrypt(corrupt, key, "career-a") },
            { CareerSaveCipher.decrypt(encrypted, newKey(), "career-a") },
            { CareerSaveCipher.decrypt(encrypted, key, "career-b") },
            { CareerSaveCipher.decrypt(encrypted.copyOf(8), key, "career-a") }
        )) {
            assertTrue(runCatching { attempt() }.isFailure)
        }
    }
}
