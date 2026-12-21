package com.khemanthkota.tollywoodtycoon.content

import org.junit.Assert.*
import org.junit.Test
import javax.crypto.KeyGenerator

class ContentPackCipherTest {
    private fun key() = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    private val plain = """{"formatVersion":1,"id":"festival","name":"Festival","theme":{"label":"Festival","gradient":["#000000","#FFFFFF"]}}""".toByteArray()

    @Test fun encryptsAndDecryptsWithFreshRandomIV() {
        val key=key()
        val first=ContentPackCipher.encrypt(plain,key)
        val second=ContentPackCipher.encrypt(plain,key)
        assertTrue(ContentPackCipher.isEncrypted(first))
        assertFalse(ContentPackCipher.isEncrypted(plain))
        assertFalse(first.contentEquals(second))
        assertArrayEquals(plain,ContentPackCipher.decrypt(first,key))
        assertArrayEquals(plain,ContentPackCipher.decrypt(second,key))
    }

    @Test fun rejectsWrongKeyTamperingAndTruncation() {
        val key=key()
        val encrypted=ContentPackCipher.encrypt(plain,key)
        assertTrue(runCatching{ContentPackCipher.decrypt(encrypted,this.key())}.isFailure)
        val tampered=encrypted.copyOf().apply { this[lastIndex]=(this[lastIndex].toInt() xor 1).toByte() }
        assertTrue(runCatching{ContentPackCipher.decrypt(tampered,key)}.isFailure)
        assertTrue(runCatching{ContentPackCipher.decrypt(encrypted.copyOf(15),key)}.isFailure)
        val invalidHeader=encrypted.copyOf().apply { this[0]=0 }
        assertFalse(ContentPackCipher.isEncrypted(invalidHeader))
        assertTrue(runCatching{ContentPackCipher.decrypt(invalidHeader,key)}.isFailure)
    }

    @Test fun rejectsOversizeEnvelopeAndPlaintext() {
        val key=key()
        assertTrue(runCatching{ContentPackCipher.encrypt(ByteArray(ContentPackFormat.MAX_BYTES+1),key)}.isFailure)
        val enormous=ByteArray(ContentPackCipher.MAX_ENVELOPE_BYTES+1)
        ContentPackCipher.encrypt(plain,key).copyInto(enormous)
        assertTrue(runCatching{ContentPackCipher.decrypt(enormous,key)}.isFailure)
    }
}
