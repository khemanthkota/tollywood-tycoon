package com.khemanthkota.tollywoodtycoon.empire

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ManualTestingFinanceStoreTest {
    @Test fun lockedCraftFeesAndSuppliersSurviveAndroidJsonRoundTrip() {
        val fees = mapOf(FilmCraft.DIRECTION to 17)
        val suppliers = mapOf(FilmCraft.DIRECTION to "Jubilee Technical Services")
        assertEquals(fees, CraftQuotePersistence.decode(CraftQuotePersistence.encode(fees)))
        assertEquals(suppliers, CraftQuotePersistence.decodeSuppliers(CraftQuotePersistence.encodeSuppliers(suppliers)))
        assertTrue(CraftQuotePersistence.decode(null).isEmpty())
        assertEquals(fees, CraftQuotePersistence.decode(
            JSONObject().put("DIRECTION", 17).put("WRITING", -1).put("UNKNOWN", 5)))
    }

    @Test fun journalAndReleaseMetricsRoundTripWithCareer() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("cinema_empire_v1", 0)
        val original = prefs.getString("career", null)
        try {
            val store = CareerStore(context)
            val base = Save(career = Career(cash = 950), gameDay = 8)
            assertTrue(store.write(base))
            val plan = FilmPlan("Release", Genre.DRAMA, Talent.NEWCOMER, Director.DEBUT, 200)
            val production = Production(plan, false, 17)
            val (career, film) = EmpireEngine.finish(base.career, production)
            assertTrue(store.write(base.copy(career = career, history = listOf(film)), reason = "Release"))
            val reopened = CareerStore(context)
            assertEquals(film, reopened.load().history.single())
            assertEquals(store.journal, reopened.journal)
            assertEquals(career.cash.toLong() - 1_000L, reopened.journal.movements.sumOf { it.amount })
        } finally {
            val editor = prefs.edit()
            if (original == null) editor.remove("career") else editor.putString("career", original)
            editor.commit()
        }
    }
}
