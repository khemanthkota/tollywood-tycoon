package com.khemanthkota.tollywoodtycoon.empire

import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Separate authenticated envelope. The slot identity prevents moving a save to another career. */
internal object CareerSaveCipher {
    private val magic = byteArrayOf(67, 69, 67, 65, 82, 69, 69, 82, 1) // CECAREER v1
    private const val IV_BYTES = 12
    private const val TAG_BYTES = 16

    fun encrypt(raw: ByteArray, key: SecretKey, slot: String): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        require(iv.size == IV_BYTES) { "Unexpected career encryption IV" }
        cipher.updateAAD(magic)
        cipher.updateAAD(slot.toByteArray(Charsets.UTF_8))
        return magic + iv + cipher.doFinal(raw)
    }

    fun decrypt(envelope: ByteArray, key: SecretKey, slot: String): ByteArray {
        require(envelope.size >= magic.size + IV_BYTES + TAG_BYTES &&
            envelope.copyOfRange(0, magic.size).contentEquals(magic)) { "Invalid encrypted career format" }
        val offset = magic.size + IV_BYTES
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BYTES * 8, envelope.copyOfRange(magic.size, offset)))
        cipher.updateAAD(magic)
        cipher.updateAAD(slot.toByteArray(Charsets.UTF_8))
        return cipher.doFinal(envelope, offset, envelope.size - offset)
    }
}
