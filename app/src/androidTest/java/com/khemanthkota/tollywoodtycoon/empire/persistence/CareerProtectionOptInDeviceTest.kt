package com.khemanthkota.tollywoodtycoon.empire

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CareerProtectionOptInDeviceTest {
    @Test fun protectionRequiresCurrentAuthenticatedBackupAndKeepsSaving() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val slots = EmpireCareerSlots(context)
        val password = "qa-recovery-passphrase".toCharArray()
        val original = requireNotNull(slots.create(StudioIdentity("Opt-in QA"), EconomicDifficulty.STANDARD, true))
        var restored: CareerSlot? = null
        try {
            val prefs = empireCareerPreferences(context, original.id)
            val store = CareerStore(context, original.id)
            val before = store.load()
            val staleBackup = slots.exportBackup(original.id, password)
            val after = before.copy(career = before.career.copy(cash = before.career.cash + 25), gameDay = 10)
            assertTrue(store.writeFinancialTransition(before, after, listOf("QA receipts" to 25L)))
            val current = requireNotNull(prefs.getString("career", null))
            assertFalse(CareerSaveProtection.isProtected(current))
            assertFalse(slots.protectWithBackup(original.id, staleBackup, password))
            assertEquals(current, prefs.getString("career", null))
            val backup = slots.exportBackup(original.id, password)
            assertTrue(runCatching { slots.protectWithBackup(original.id, backup, "incorrect-qa-password".toCharArray()) }.isFailure)
            val tampered = backup.copyOf().apply { this[lastIndex] = (this[lastIndex].toInt() xor 1).toByte() }
            assertTrue(runCatching { slots.protectWithBackup(original.id, tampered, password) }.isFailure)
            assertEquals(current, prefs.getString("career", null))
            assertFalse(slots.list().single { it.id == original.id }.protectedLocally)
            assertTrue(slots.protectWithBackup(original.id, backup, password))
            val protectedRaw = requireNotNull(prefs.getString("career", null))
            assertTrue(CareerSaveProtection.isProtected(protectedRaw))
            assertEquals(current, CareerSaveProtection.open(protectedRaw, original.id))
            assertTrue(slots.list().single { it.id == original.id }.protectedLocally)
            assertFalse(store.write(after)) // stale writer cannot undo encryption
            val reopened = CareerStore(context, original.id)
            assertEquals(after, reopened.load())
            val journal = reopened.journal
            val recovered = requireNotNull(slots.restoreBackup(backup, password))
            restored = recovered
            assertFalse(slots.list().single { it.id == recovered.id }.protectedLocally)
            val recoveryStore = CareerStore(context, recovered.id)
            assertEquals(after, recoveryStore.load())
            assertEquals(journal, recoveryStore.journal)
            val later = after.copy(career = after.career.copy(cash = after.career.cash + 25), gameDay = 11)
            assertTrue(reopened.writeFinancialTransition(after, later, listOf("QA receipts" to 25L)))
            assertTrue(CareerSaveProtection.isProtected(requireNotNull(prefs.getString("career", null))))
            assertEquals(later, CareerStore(context, original.id).load())
            assertEquals(after, CareerStore(context, recovered.id).load())
        } finally {
            restored?.let { slots.delete(it.id) }
            slots.delete(original.id)
            password.fill('\u0000')
        }
    }
}
