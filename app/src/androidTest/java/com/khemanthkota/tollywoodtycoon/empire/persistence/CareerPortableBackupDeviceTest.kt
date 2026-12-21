package com.khemanthkota.tollywoodtycoon.empire

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CareerPortableBackupDeviceTest {
    @Test fun restoreCreatesIndependentSlotAndKeepsOriginalJournal() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val slots = EmpireCareerSlots(context)
        val password = "isolated-test-passphrase".toCharArray()
        val original = requireNotNull(slots.create(StudioIdentity("Backup QA"), EconomicDifficulty.EXPERT, true))
        var restored: CareerSlot? = null
        try {
            val store = CareerStore(context, original.id)
            val before = store.load()
            val adjusted = before.copy(career = before.career.copy(cash = before.career.cash + 50), gameDay = 12)
            assertTrue(store.writeFinancialTransition(before, adjusted, listOf("Test receipts" to 50L)))
            assertTrue(store.enableProtection())
            val backup = slots.exportBackup(original.id, password)
            val originalPrefs = empireCareerPreferences(context, original.id)
            val originalRaw = originalPrefs.getString("career", null)
            assertTrue(runCatching { slots.restoreBackup(backup, "wrong-test-passphrase".toCharArray()) }.isFailure)
            assertEquals(originalRaw, originalPrefs.getString("career", null))
            val recovered = requireNotNull(slots.restoreBackup(backup, password))
            restored = recovered
            assertNotEquals(original.id, recovered.id)
            assertTrue(recovered.tutorials)
            val reloaded = CareerStore(context, recovered.id)
            assertEquals(adjusted, reloaded.load())
            assertEquals(store.journal, reloaded.journal)
            assertEquals(originalRaw, originalPrefs.getString("career", null))
            // An unreadable protected career cannot block access to the restored one.
            assertTrue(originalPrefs.edit().putString("career", "damaged envelope").commit())
            assertFalse(slots.list().single { it.id == original.id }.available)
            assertTrue(slots.list().single { it.id == recovered.id }.available)
            assertEquals("damaged envelope", originalPrefs.getString("career", null))
        } finally {
            restored?.let { slots.delete(it.id) }
            slots.delete(original.id)
            password.fill('\u0000')
        }
    }
}
