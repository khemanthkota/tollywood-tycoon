package com.khemanthkota.tollywoodtycoon.empire

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import org.junit.Assert.*
import org.junit.Test

class CareerBackupTransferTest {
    @Test fun verificationRequiresCompleteClosedFile() {
        val file = File.createTempFile("career-backup-qa", ".cebackup")
        val data = byteArrayOf(1, 2, 3, 4, 5)
        var verified = false
        try {
            CareerBackupTransfer.writeAndVerify(data, { file.outputStream() }, { file.inputStream() }) { bytes ->
                assertArrayEquals(data, bytes)
                verified = true
            }
            assertTrue(verified)
            assertArrayEquals(data, file.readBytes())
        } finally { file.delete() }
    }

    @Test fun incorrectOrUnreadableDestinationCannotTriggerMigration() {
        val data = byteArrayOf(1, 2, 3, 4)
        var called = false
        val inputs: List<() -> InputStream> = listOf(
            { ByteArrayInputStream(byteArrayOf(1, 2, 3)) },
            { ByteArrayInputStream(byteArrayOf(1, 2, 3, 5)) },
            { ByteArrayInputStream(byteArrayOf(1, 2, 3, 4, 5)) },
            { throw IOException("Cannot reopen") }
        )
        for (input in inputs) {
            assertTrue(runCatching {
                CareerBackupTransfer.writeAndVerify(data, { ByteArrayOutputStream() }, input) { called = true }
            }.isFailure)
            assertFalse(called)
        }
        val failedClose = object : ByteArrayOutputStream() {
            override fun close() { throw IOException("Close failed") }
        }
        assertTrue(runCatching {
            CareerBackupTransfer.writeAndVerify(data, { failedClose }, { ByteArrayInputStream(data) }) { called = true }
        }.isFailure)
        assertFalse(called)
    }
}
