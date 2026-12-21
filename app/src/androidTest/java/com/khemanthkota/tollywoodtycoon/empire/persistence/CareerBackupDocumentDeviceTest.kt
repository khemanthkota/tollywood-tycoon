package com.khemanthkota.tollywoodtycoon.empire

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CareerBackupDocumentDeviceTest {
    @Test fun contentResolverWriteReadbackGatesProtectionAndRecovery() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val resolver = context.contentResolver
        val slots = EmpireCareerSlots(context)
        val original = requireNotNull(slots.create(StudioIdentity("Document QA"), EconomicDifficulty.STANDARD, false))
        val password = "document-recovery-qa".toCharArray()
        val file = File.createTempFile("career-document-qa", ".cebackup", context.cacheDir)
        val uri = Uri.fromFile(file)
        var restored: CareerSlot? = null
        try {
            val before = CareerStore(context, original.id).load()
            val backup = slots.exportBackup(original.id, password)
            val prefs = empireCareerPreferences(context, original.id)
            val raw = requireNotNull(prefs.getString("career", null))
            // A provider exposing different bytes must not authorize local protection.
            assertTrue(runCatching {
                CareerBackupTransfer.writeAndVerify(backup,
                    { requireNotNull(resolver.openOutputStream(uri, "w")) },
                    { backup.copyOf(backup.size - 1).inputStream() }
                ) { bytes -> check(slots.protectWithBackup(original.id, bytes, password)) }
            }.isFailure)
            assertEquals(raw, prefs.getString("career", null))
            CareerBackupTransfer.writeAndVerify(backup,
                { requireNotNull(resolver.openOutputStream(uri, "w")) },
                { requireNotNull(resolver.openInputStream(uri)) }
            ) { bytes -> assertTrue(slots.protectWithBackup(original.id, bytes, password)) }
            assertTrue(CareerSaveProtection.isProtected(requireNotNull(prefs.getString("career", null))))
            val envelope = requireNotNull(resolver.openInputStream(uri)).use { CareerPortableBackup.readBounded(it) }
            try {
                val recovered = requireNotNull(slots.restoreBackup(envelope, password))
                restored = recovered
                assertEquals(before, CareerStore(context, recovered.id).load())
            } finally { envelope.fill(0); backup.fill(0) }
        } finally {
            restored?.let { slots.delete(it.id) }
            slots.delete(original.id)
            file.delete()
            password.fill('\u0000')
        }
    }
}
