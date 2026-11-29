package com.khemanthkota.tollywoodtycoon.empire

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ManualTestingFinanceStoreTest {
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
