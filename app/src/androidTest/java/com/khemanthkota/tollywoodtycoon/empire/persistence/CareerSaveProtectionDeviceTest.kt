package com.khemanthkota.tollywoodtycoon.empire

import android.util.Base64
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class CareerSaveProtectionDeviceTest {
    @Test fun legacyMigrationPreservesJsonCashJournalAndStaleWriterProtection() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val slot = "crypto-qa-" + UUID.randomUUID()
        val prefs = empireCareerPreferences(context, slot)
        try {
            val store = CareerStore(context, slot)
            assertTrue(store.write(Save(career = Career(cash = 900, seed = 42), gameDay = 10)))
            val before = store.load()
            val journal = store.journal
            val raw = requireNotNull(prefs.getString("career", null))
            val stale = CareerStore(context, slot)
            stale.load()
            assertFalse(CareerSaveProtection.isProtected(raw))
            assertTrue(store.enableProtection())
            val encrypted = requireNotNull(prefs.getString("career", null))
            assertTrue(CareerSaveProtection.isProtected(encrypted))
            assertEquals(raw, CareerSaveProtection.open(encrypted, slot))
            assertEquals(before, CareerStore(context, slot).load())
            assertFalse(stale.write(before.copy(gameDay = 11)))
            val reloaded = CareerStore(context, slot)
            assertEquals(before, reloaded.load())
            assertEquals(journal, reloaded.journal)
            val after = before.copy(career = before.career.copy(cash = 930), gameDay = 11)
            assertTrue(reloaded.writeFinancialTransition(before, after, listOf("Streaming QA" to 30L)))
            assertTrue(CareerSaveProtection.isProtected(requireNotNull(prefs.getString("career", null))))
            assertEquals(after, CareerStore(context, slot).load())
        } finally { prefs.edit().clear().commit() }
    }

    @Test fun corruptOrWrongSlotEnvelopeCannotBeOverwrittenByGameStore() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val slot = "crypto-corrupt-" + UUID.randomUUID()
        val other = "crypto-other-" + UUID.randomUUID()
        val prefs = empireCareerPreferences(context, slot)
        val otherPrefs = empireCareerPreferences(context, other)
        try {
            val store = CareerStore(context, slot)
            val state = Save(career = Career(cash = 800, seed = 21))
            assertTrue(store.write(state))
            store.load()
            assertTrue(store.enableProtection())
            val good = requireNotNull(prefs.getString("career", null))
            val prefix = good.substringBefore(':') + ":"
            val bytes = Base64.decode(good.substringAfter(':'), Base64.NO_WRAP)
            bytes[bytes.lastIndex] = (bytes.last().toInt() xor 1).toByte()
            val corrupt = prefix + Base64.encodeToString(bytes, Base64.NO_WRAP)
            assertTrue(prefs.edit().putString("career", corrupt).commit())
            val damaged = CareerStore(context, slot)
            assertTrue(runCatching { damaged.load() }.isFailure)
            assertFalse(damaged.write(state))
            assertFalse(damaged.enableProtection())
            assertEquals(corrupt, prefs.getString("career", null))
            assertTrue(otherPrefs.edit().putString("career", good).commit())
            val swapped = CareerStore(context, other)
            assertTrue(runCatching { swapped.load() }.isFailure)
            assertFalse(swapped.write(state))
            assertEquals(good, otherPrefs.getString("career", null))
        } finally {
            prefs.edit().clear().commit()
            otherPrefs.edit().clear().commit()
        }
    }
}
