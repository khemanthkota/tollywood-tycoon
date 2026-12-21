package com.khemanthkota.tollywoodtycoon.empire

import java.io.InputStream
import java.io.OutputStream

/** A document is accepted only after closing the writer and reopening the same destination. */
internal object CareerBackupTransfer {
    fun writeAndVerify(backup: ByteArray, openOutput: () -> OutputStream,
                       openInput: () -> InputStream, afterVerified: (ByteArray) -> Unit = {}) {
        require(backup.isNotEmpty() && backup.size <= CareerBackupCipher.MAX_FILE)
        openOutput().use { stream ->
            stream.write(backup)
            stream.flush()
        }
        val written = openInput().use { CareerPortableBackup.readBounded(it) }
        try {
            check(written.contentEquals(backup)) { "Backup readback differs." }
            afterVerified(written)
        } finally { written.fill(0) }
    }
}
