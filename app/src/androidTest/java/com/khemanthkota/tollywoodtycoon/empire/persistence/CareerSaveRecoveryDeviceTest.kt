package com.khemanthkota.tollywoodtycoon.empire

import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

/** SharedPreferences keeps a new value in memory even when writing it to disk fails, for example on a full phone. */
@RunWith(AndroidJUnit4::class)
class CareerSaveRecoveryDeviceTest {
    private class FailingPreferences(private val real: SharedPreferences) : SharedPreferences by real {
        var failNext = false
        override fun edit(): SharedPreferences.Editor = FailingEditor(real.edit())
        private inner class FailingEditor(private val editor: SharedPreferences.Editor) : SharedPreferences.Editor by editor {
            override fun putString(key: String?, value: String?) = apply { editor.putString(key, value) }
            override fun remove(key: String?) = apply { editor.remove(key) }
            override fun commit(): Boolean {
                val written = editor.commit()
                if (!failNext) return written
                failNext = false
                return false
            }
        }
    }

    @Test fun oneFailedSaveDoesNotBlockLaterSaves() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val slot = "save-recovery-" + UUID.randomUUID()
        val real = empireCareerPreferences(context, slot)
        val failing = FailingPreferences(real)
        val isolated = object : ContextWrapper(context) {
            override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences = failing
        }
        try {
            val store = CareerStore(isolated, slot)
            val new = Save(career = Career(cash = 900, seed = 42), gameDay = 10)
            failing.failNext = true
            assertFalse(store.write(new))
            assertFalse("A failed first save must leave no career behind", real.contains("career"))
            assertTrue(store.write(new))
            val first = store.load() // loading fills in empty defaults, such as zero genre hits
            val saved = requireNotNull(real.getString("career", null))
            val journal = store.journal
            failing.failNext = true
            assertFalse(store.write(first.copy(gameDay = 11)))
            assertEquals("The last good career must survive", saved, real.getString("career", null))
            assertEquals(journal, store.journal)
            val later = first.copy(career = first.career.copy(cash = 950), gameDay = 12)
            assertTrue("Saving must work again after one failure", store.write(later))
            assertEquals(later, CareerStore(context, slot).load())
        } finally { real.edit().clear().commit() }
    }
}
