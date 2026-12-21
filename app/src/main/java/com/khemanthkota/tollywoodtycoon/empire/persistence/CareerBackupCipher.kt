package com.khemanthkota.tollywoodtycoon.empire

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Portable v1 file: authenticated magic + salt + IV + ciphertext/tag.
 * PBKDF2-HMAC-SHA256, 600000 iterations, AES-256-GCM. No Android installation key.
 */
internal object CareerBackupCipher {
    private val magic = byteArrayOf(67, 69, 66, 65, 67, 75, 85, 80, 1) // CEBACKUP v1
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_BYTES = 16
    private const val ITERATIONS = 600_000
    const val MAX_PLAINTEXT = 32 * 1024 * 1024
    const val MAX_FILE = MAX_PLAINTEXT + 9 + SALT_BYTES + IV_BYTES + TAG_BYTES
    const val MIN_PASSWORD = 12
    const val MAX_PASSWORD = 256
    private val random = SecureRandom()

    /** Unsupported platform providers fail closed instead of downgrading encryption. */
    fun isAvailable(): Boolean = runCatching {
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        Cipher.getInstance("AES/GCM/NoPadding")
    }.isSuccess

    private fun derive(password: CharArray, salt: ByteArray): ByteArray {
        require(password.size in MIN_PASSWORD..MAX_PASSWORD) { "Backup passphrase must be 12–256 characters." }
        val spec = PBEKeySpec(password, salt, ITERATIONS, 256)
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded }
        finally { spec.clearPassword() }
    }

    fun encrypt(raw: ByteArray, password: CharArray): ByteArray {
        require(raw.isNotEmpty() && raw.size <= MAX_PLAINTEXT) { "Career exceeds the portable backup size limit." }
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val key = derive(password, salt)
        try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"))
            val iv = cipher.iv
            require(iv.size == IV_BYTES)
            cipher.updateAAD(magic)
            cipher.updateAAD(salt)
            return magic + salt + iv + cipher.doFinal(raw)
        } finally { key.fill(0) }
    }

    fun decrypt(envelope: ByteArray, password: CharArray): ByteArray {
        val saltStart = magic.size
        val ivStart = saltStart + SALT_BYTES
        val offset = ivStart + IV_BYTES
        require(envelope.size in (offset + TAG_BYTES + 1)..MAX_FILE &&
            envelope.copyOfRange(0, saltStart).contentEquals(magic)) { "Invalid or unsupported career backup." }
        val salt = envelope.copyOfRange(saltStart, ivStart)
        val key = derive(password, salt)
        try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"),
                GCMParameterSpec(TAG_BYTES * 8, envelope.copyOfRange(ivStart, offset)))
            cipher.updateAAD(magic)
            cipher.updateAAD(salt)
            return cipher.doFinal(envelope, offset, envelope.size - offset)
        } finally { key.fill(0) }
    }
}
