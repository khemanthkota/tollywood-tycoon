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
            val plan = FilmPlan("Convoy", Genre.ACTION, Talent.NEWCOMER, Director.DEBUT, 250,
                supportingCast = supportingCast, chemistryTest = true, leadPremiumLakh = 7,
                otherLead = Talent.SRAVYA_GUMMADI, otherLeadPremiumLakh = 4)
            val active = Production(plan, false, 42)
            val parked = ProductionSlot("parked", active.copy(plan = plan.copy(title = "Second film")))
            val released = EmpireEngine.finish(Career(), active).second
            assertTrue(store.write(Save(history = listOf(released), pending = active, slots = ProductionSlots(listOf(parked)))))
            val restored = store.load()
            assertEquals(plan, restored.pending?.plan)
            assertEquals(supportingCast, restored.slots.movies.single().production.plan.supportingCast)
            assertEquals(supportingCast, restored.history.single().supportingCast)
            assertEquals(FilmCredits(Talent.NEWCOMER, Talent.SRAVYA_GUMMADI, Director.DEBUT,
                actorFeeLakh = Talent.NEWCOMER.fee + 7,
                actressFeeLakh = Talent.SRAVYA_GUMMADI.fee + 4), restored.history.single().credits)

            val legacy = JSONObject(requireNotNull(prefs.getString("career", null)))
            legacy.getJSONObject("pending").apply {
                remove("supportingCast")
                remove("chemistryTest")
                remove("leadPremiumLakh")
                remove("otherLead")
                remove("otherLeadPremiumLakh")
            }
            legacy.getJSONArray("history").getJSONObject(0).remove("credits")
            assertTrue(prefs.edit().putString("career", legacy.toString()).commit())
            val restoredLegacy = store.load()
            assertEquals(emptyList<SupportingCastMember>(), restoredLegacy.pending?.plan?.supportingCast)
            assertEquals(null, restoredLegacy.pending?.plan?.otherLead)
            assertEquals(null, restoredLegacy.history.single().credits)
        } finally {
            val editor = prefs.edit()
            if (original == null) editor.remove("career") else editor.putString("career", original)
            editor.commit()
        }
    }
}
