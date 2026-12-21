package com.khemanthkota.tollywoodtycoon.empire

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProductionGreenlightStoreTest {
    @Test fun bookedLeadBlocksGreenlightAndAvailableLeadsSurviveReload() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("cinema_empire_v1", 0)
        val original = prefs.getString("career", null)
        try {
            val store = CareerStore(context)
            val parkedPlan = FilmPlan("On set", Genre.DRAMA, Talent.NEWCOMER, Director.DEBUT, 200)
            val parked = ProductionSlot("parked", Production(parkedPlan, false, 42), stage = 1, stageReadyDay = 30)
            val current = Save(career = Career(seed = 42), slots = ProductionSlots(listOf(parked)))
            assertTrue(store.write(current))
            val plan = FilmPlan("Second film", Genre.DRAMA, Talent.VIHAN_RAYAPUDI, Director.SUMAN_PATURI,
                250, otherLead = Talent.KAVYA_PEDDANA)
            val premise = "A stage manager protects the crew."
            assertNull(current.greenlight(plan.copy(cast = Talent.NEWCOMER), null, premise, 80))
            assertNull(current.greenlight(plan, null, null, 80))
            assertNull(current.greenlight(plan, StoryScript.RIVER_HOUSE, null, 80))

            val updated = requireNotNull(store.load().greenlight(plan, null, premise, 80))
            assertTrue(store.write(updated))
            val reloaded = CareerStore(context).load()
            assertEquals(plan, reloaded.pending?.plan)
            assertEquals(premise, reloaded.pending?.originalPremise)
            assertEquals(parked, reloaded.slots.movies.single())
        } finally {
            val editor = prefs.edit()
            if (original == null) editor.remove("career") else editor.putString("career", original)
            editor.commit()
        }
    }
}
