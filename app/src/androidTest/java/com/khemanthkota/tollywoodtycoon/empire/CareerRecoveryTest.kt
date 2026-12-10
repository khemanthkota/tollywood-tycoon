package com.khemanthkota.tollywoodtycoon.empire

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CareerRecoveryTest {
    private fun withStore(block: (CareerStore, android.content.SharedPreferences) -> Unit) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val slot = java.util.UUID.randomUUID().toString()
        val prefs = empireCareerPreferences(context, slot)
        try {
            block(CareerStore(context, slot), prefs)
        } finally {
            prefs.edit().clear().commit()
        }
    }

    @Test fun corruptPrimaryRestoresPreviousSnapshot() = withStore { store, prefs ->
        val initial = newStudioSave(42)
        assertTrue(store.write(initial))
        val original = prefs.getString("career", null)
        assertTrue(store.write(initial.copy(career = initial.career.copy(cash = initial.career.cash + 10))))
        assertEquals(original, prefs.getString("career_backup", null))
        assertTrue(prefs.edit().putString("career", "{broken").commit())
        assertEquals(initial.career.cash, store.load().career.cash)
        assertEquals(original, prefs.getString("career", null))
        assertEquals("{broken", prefs.getString("career_damaged", null))
        assertTrue(store.notice.isNotEmpty())
    }

    @Test fun newerVersionIsNotOverwritten() = withStore { store, prefs ->
        val initial = newStudioSave(42)
        assertTrue(store.write(initial))
        assertTrue(store.write(initial))
        val newer = JSONObject(prefs.getString("career", null)!!).put("version", 999).toString()
        assertTrue(prefs.edit().putString("career", newer).commit())
        try {
            store.load()
            fail("Newer save must not be downgraded")
        } catch (expected: Exception) {
            assertEquals(newer, prefs.getString("career", null))
        }
    }

    @Test fun legacyOptionalFieldsUseDefaults() = withStore { store, prefs ->
        val initial = newStudioSave(42)
        assertTrue(store.write(initial))
        val legacy = JSONObject(prefs.getString("career", null)!!)
        listOf("gameDay", "stageReadyDay", "cashJournal", "genreHits", "economicDifficulty").forEach { legacy.remove(it) }
        assertTrue(prefs.edit().putString("career", legacy.toString()).commit())
        assertEquals(initial.career.cash, store.load().career.cash)
    }

    @Test fun corruptPrimaryDoesNotReplaceGoodBackupOnWrite() = withStore { store, prefs ->
        val initial = newStudioSave(42)
        assertTrue(store.write(initial))
        assertTrue(store.write(initial))
        val backup = prefs.getString("career_backup", null)
        assertNotNull(backup)
        assertTrue(prefs.edit().putString("career", "{broken").commit())
        assertTrue(store.write(initial))
        assertEquals(backup, prefs.getString("career_backup", null))
    }
}
