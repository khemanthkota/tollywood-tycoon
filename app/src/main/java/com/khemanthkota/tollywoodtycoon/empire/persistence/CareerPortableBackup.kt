package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject
import java.io.InputStream
import java.io.ByteArrayOutputStream

internal data class CareerBackupPayload(val rawCareer: String, val tutorials: Boolean, val snapshot: CareerSnapshot)

internal object CareerPortableBackup {
    fun export(raw: String, tutorials: Boolean, password: CharArray): ByteArray {
        CareerSaveCodec.decode(raw) // refuse to export an unreadable career as a valid backup
        val bytes = JSONObject().put("version", 1).put("career", raw).put("tutorials", tutorials)
            .toString().toByteArray(Charsets.UTF_8)
        try { return CareerBackupCipher.encrypt(bytes, password) } finally { bytes.fill(0) }
    }

    fun restore(envelope: ByteArray, password: CharArray): CareerBackupPayload {
        val plain = CareerBackupCipher.decrypt(envelope, password)
        try {
            val json = JSONObject(plain.toString(Charsets.UTF_8))
            require(json.getInt("version") == 1) { "Unsupported career backup payload." }
            val raw = json.getString("career")
            return CareerBackupPayload(raw, json.optBoolean("tutorials"), CareerSaveCodec.decode(raw))
        } finally { plain.fill(0) }
    }

    fun readBounded(input: InputStream): ByteArray {
        val output = ByteArrayOutputStream()
        val chunk = ByteArray(8192)
        while (true) {
            val count = input.read(chunk)
            if (count < 0) break
            require(count > 0) { "Backup stream did not make progress." }
            require(count <= CareerBackupCipher.MAX_FILE - output.size()) { "Backup exceeds 32 MiB limit." }
            output.write(chunk, 0, count)
        }
        return output.toByteArray()
    }
}
