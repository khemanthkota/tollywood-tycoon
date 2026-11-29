package com.khemanthkota.tollywoodtycoon.empire

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EnsembleCastingStoreTest {
    @Test fun supportingRolesAndAgreedFeesSurviveActiveParkedAndReleasedSaves() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("cinema_empire_v1", 0)
        val original = prefs.getString("career", null)
        val store = CareerStore(context)
        try {
            val role = SupportingRole.CO_LEAD
            val actor = Talent.VIHAN_RAYAPUDI
            val quote = SupportingCastMember(role, actor, role.feeFor(actor.fee) + 3)
            val supportingCast = listOf(quote)
            val plan = FilmPlan("Convoy", Genre.ACTION, Talent.NEWCOMER, Director.DEBUT, 200,
                supportingCast = supportingCast, chemistryTest = true, leadPremiumLakh = 7)
            val active = Production(plan, false, 42)
            val parked = ProductionSlot("parked", active.copy(plan = plan.copy(title = "Second film")))
            val released = EmpireEngine.finish(Career(), active).second
            assertTrue(store.write(Save(history = listOf(released), pending = active, slots = ProductionSlots(listOf(parked)))))
            val restored = store.load()
            assertEquals(plan, restored.pending?.plan)
            assertEquals(supportingCast, restored.slots.movies.single().production.plan.supportingCast)
            assertEquals(supportingCast, restored.history.single().supportingCast)

            val legacy = JSONObject(requireNotNull(prefs.getString("career", null)))
            legacy.getJSONObject("pending").apply {
                remove("supportingCast")
                remove("chemistryTest")
                remove("leadPremiumLakh")
            }
            assertTrue(prefs.edit().putString("career", legacy.toString()).commit())
            assertEquals(emptyList<SupportingCastMember>(), store.load().pending?.plan?.supportingCast)
        } finally {
            val editor = prefs.edit()
            if (original == null) editor.remove("career") else editor.putString("career", original)
            editor.commit()
        }
    }
}
