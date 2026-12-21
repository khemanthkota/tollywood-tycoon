package com.khemanthkota.tollywoodtycoon.empire

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/** Installation-bound protection; user migration requires a verified portable backup. */
internal object CareerSaveProtection {
    private const val ALIAS = "cinema_career_save_aes_gcm_v1"
    private const val PREFIX = "CECAREER1:"

    fun isProtected(raw: String): Boolean = raw.startsWith(PREFIX)

    @Synchronized
    private fun key(create: Boolean): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        require(create) { "Career encryption key unavailable; preserve the saved data for recovery." }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setKeySize(256)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build())
            generateKey()
        }
    }

    fun protect(raw: String, slot: String, createKey: Boolean): String {
        require(!isProtected(raw))
        val bytes = raw.toByteArray(Charsets.UTF_8)
        try {
            return PREFIX + Base64.encodeToString(CareerSaveCipher.encrypt(bytes, key(createKey), slot), Base64.NO_WRAP)
        } finally { bytes.fill(0) }
    }

    fun open(raw: String, slot: String): String {
        if (!isProtected(raw)) return raw
        val envelope = Base64.decode(raw.substring(PREFIX.length), Base64.NO_WRAP)
        val bytes = CareerSaveCipher.decrypt(envelope, key(false), slot)
        try { return bytes.toString(Charsets.UTF_8) } finally { bytes.fill(0) }
    }
}
