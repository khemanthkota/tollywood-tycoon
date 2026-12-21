package com.khemanthkota.tollywoodtycoon.content

import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Versioned authenticated storage envelope. Key ownership is separate from the format. */
internal object ContentPackCipher {
    private val magic = byteArrayOf(67, 84, 80, 65, 67, 75, 2, 0) // CTPACK, version 2
    private const val IV_BYTES = 12
    private const val TAG_BYTES = 16
    const val MAX_ENVELOPE_BYTES = ContentPackFormat.MAX_BYTES + 8 + IV_BYTES + TAG_BYTES

    fun isEncrypted(raw: ByteArray): Boolean =
        raw.size >= magic.size && raw.copyOfRange(0, magic.size).contentEquals(magic)

    fun encrypt(raw: ByteArray, key: SecretKey): ByteArray {
        require(raw.size <= ContentPackFormat.MAX_BYTES) { "Content pack exceeds 5 MiB" }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        // The provider generates a fresh randomized IV for every encryption.
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        require(iv.size == IV_BYTES) { "Unexpected encryption IV" }
        cipher.updateAAD(magic)
        return magic + iv + cipher.doFinal(raw)
    }

    fun decrypt(raw: ByteArray, key: SecretKey): ByteArray {
        require(isEncrypted(raw) && raw.size in (magic.size + IV_BYTES + TAG_BYTES)..MAX_ENVELOPE_BYTES) {
            "Invalid encrypted content pack"
        }
        val offset = magic.size + IV_BYTES
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BYTES * 8, raw.copyOfRange(magic.size, offset)))
        cipher.updateAAD(magic)
        return cipher.doFinal(raw, offset, raw.size - offset).also {
            require(it.size <= ContentPackFormat.MAX_BYTES) { "Content pack exceeds 5 MiB" }
        }
    }
}
