package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class CareerPortableBackupTest {
    @Test fun backupIsPortableAuthenticatedAndPreservesLegacyJson() {
        val password = "long-recovery-password".toCharArray()
        val raw = """{"version":1,"cash":600,"completed":2,"credibility":50,"audience":20,"seed":42,"history":[]}"""
        val first = CareerPortableBackup.export(raw, true, password)
        val second = CareerPortableBackup.export(raw, true, password)
        assertFalse(first.contentEquals(second))
        assertFalse(first.toString(Charsets.UTF_8).contains("history"))
        val restored = CareerPortableBackup.restore(first, password)
        assertEquals(raw, restored.rawCareer)
        assertEquals(600, restored.snapshot.save.career.cash)
        assertTrue(restored.tutorials)
        assertTrue(runCatching { CareerPortableBackup.restore(first, "wrong-recovery-password".toCharArray()) }.isFailure)
        val damaged = first.copyOf().apply { this[lastIndex] = (this[lastIndex].toInt() xor 1).toByte() }
        assertTrue(runCatching { CareerPortableBackup.restore(damaged, password) }.isFailure)
        assertTrue(runCatching { CareerPortableBackup.restore(first.copyOf(10), password) }.isFailure)
        password.fill('\u0000')
    }
    @Test fun invalidLegacyAndShortPassphraseCannotBeExported() {
        assertTrue(runCatching { CareerPortableBackup.export("{}", false, "long-password".toCharArray()) }.isFailure)
        assertTrue(runCatching { CareerBackupCipher.encrypt(byteArrayOf(1), "short".toCharArray()) }.isFailure)
    }
}
