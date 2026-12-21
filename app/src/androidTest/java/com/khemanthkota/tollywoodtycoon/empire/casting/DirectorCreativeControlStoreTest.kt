package com.khemanthkota.tollywoodtycoon.empire

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DirectorCreativeControlStoreTest {
    @Test fun preferencesSurviveActiveAndParkedSaves() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("cinema_empire_v1", 0)
        val original = prefs.getString("career", null)
        val store = CareerStore(context)
        try {
            val plan = FilmPlan("Festival Road", Genre.DRAMA, Talent.NEWCOMER, Director.DEBUT, 200)
            val active = Production(plan.copy(creativeControl = DirectorCreativeControl.DIRECTOR), false, 42)
            val parked = Production(plan.copy(creativeControl = DirectorCreativeControl.PRODUCER), false, 43)
            assertTrue(store.write(Save(pending = active, slots = ProductionSlots(listOf(ProductionSlot("B", parked))))))
            val restored = store.load()
            assertEquals(active.plan, restored.pending?.plan)
            assertEquals(parked.plan, restored.slots.movies.single().production.plan)

            val legacy = JSONObject(requireNotNull(prefs.getString("career", null)))
            legacy.getJSONObject("pending").remove("creativeControl")
            legacy.getJSONArray("movieSlots").getJSONObject(0).getJSONObject("production").remove("creativeControl")
            assertTrue(prefs.edit().putString("career", legacy.toString()).commit())
            val restoredLegacy = store.load()
            assertEquals(DirectorCreativeControl.SHARED, restoredLegacy.pending?.plan?.creativeControl)
            assertEquals(DirectorCreativeControl.SHARED, restoredLegacy.slots.movies.single().production.plan.creativeControl)
        } finally {
            val editor = prefs.edit()
            if (original == null) editor.remove("career") else editor.putString("career", original)
            editor.commit()
        }
    }
}
