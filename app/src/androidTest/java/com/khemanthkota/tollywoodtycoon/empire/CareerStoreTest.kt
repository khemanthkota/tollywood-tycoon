package com.khemanthkota.tollywoodtycoon.empire

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CareerStoreTest {
    @Test fun economicDifficultySurvivesReloadAndLegacySavesUseStandardTerms() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("cinema_empire_v1", 0)
        val original = prefs.getString("career", null)
        try {
            val store = CareerStore(context)
            val career = Career.newStudio(42, EconomicDifficulty.EXPERT).copy(cash = 600)
            assertTrue(store.write(Save(career = career)))
            val restored = store.load().career
            assertEquals(EconomicDifficulty.EXPERT, restored.difficulty)
            assertEquals(600, restored.cash)

            val legacy = JSONObject(requireNotNull(prefs.getString("career", null)))
            legacy.remove("economicDifficulty")
            assertTrue(prefs.edit().putString("career", legacy.toString()).commit())
            val restoredLegacy = store.load().career
            assertEquals(EconomicDifficulty.STANDARD, restoredLegacy.difficulty)
            assertEquals(600, restoredLegacy.cash)
        } finally {
            val editor = prefs.edit()
            if (original == null) editor.remove("career") else editor.putString("career", original)
            editor.commit()
        }
    }

    @Test fun scoutingRosterAndScoutedFilmSurviveReload() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("cinema_empire_v1", 0)
        val original = prefs.getString("career", null)
        try {
            val roster = TalentRoster(setOf(Talent.ANIKA_VELURI), nextScoutingDay = 28)
            val film = Production(FilmPlan("Debut", Genre.DRAMA, Talent.ANIKA_VELURI, Director.DEBUT, 160), false, 42)
            val store = CareerStore(context)
            assertTrue(store.write(Save(career = Career(cash = 988), pending = film, talentRoster = roster)))
            val restored = store.load()
            assertEquals(roster, restored.talentRoster)
            assertEquals(Talent.ANIKA_VELURI, restored.pending?.plan?.cast)
            assertEquals(988, restored.career.cash)
        } finally {
            val editor = prefs.edit()
            if (original == null) editor.remove("career") else editor.putString("career", original)
            editor.commit()
        }
    }

    @Test fun franchiseLinksSurviveSaveAndLoad() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("cinema_empire_v1", 0)
        val original = prefs.getString("career", null)
        try {
            val studio = CareerStore(context)
            val released = FilmResult("Original", 80, 400, 100, 350, 200, 0, actualReleaseDay = 30)
            val franchise = requireNotNull(listOf(released).develop(0, FollowUpKind.SEQUEL))
            val sequel = released.copy(title = "Sequel", actualReleaseDay = 60, franchise = franchise)
            val remakeLink = requireNotNull(listOf(released, sequel).develop(1, FollowUpKind.REMAKE))
            val remake = Production(FilmPlan("Remake", Genre.DRAMA, Talent.NEWCOMER, Director.DEBUT,
                200, franchise = remakeLink), false, 42)
            assertTrue(studio.write(Save(history = listOf(released, sequel), pending = remake)))
            val restored = studio.load()
            assertNull(restored.history.first().franchise)
            assertEquals(franchise, restored.history.last().franchise)
            assertEquals(remakeLink, restored.pending?.plan?.franchise)
        } finally {
            val editor = prefs.edit()
            if (original == null) editor.remove("career") else editor.putString("career", original)
            editor.commit()
        }
    }

    @Test fun activeAndParkedDatesSurviveReload() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("cinema_empire_v1", 0)
        val original = prefs.getString("career", null)
        try {
            fun film(title: String) = Production(FilmPlan(title, Genre.ACTION, Talent.NEWCOMER, Director.DEBUT, 150), false, 42)
            val slots = ProductionSlots(listOf(
                ProductionSlot("B", film("B"), 3, releaseDay = 150),
                ProductionSlot("C", film("C"), 3, releaseDay = 300)
            ))
            assertTrue(CareerStore(context).write(Save(pending = film("A"), stage = 3, slots = slots, releaseDay = 14)))
            val restored = CareerStore(context).load()
            assertEquals("A", restored.pending?.plan?.title)
            assertEquals(14, restored.releaseDay)
            assertEquals(mapOf("B" to 150, "C" to 300), restored.slots.movies.associate { it.id to it.releaseDay })
        } finally {
            val editor = prefs.edit()
            if (original == null) editor.remove("career") else editor.putString("career", original)
            editor.commit()
        }
    }
    @Test fun ottContractsAndNegotiationsSurviveReloadIndependently() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("cinema_empire_v1", 0)
        val original = prefs.getString("career", null)
        try {
            fun film(title: String) = Production(FilmPlan(title, Genre.ACTION, Talent.NEWCOMER, Director.DEBUT, 150), false, 42)
            val signed = RightsOffer("PremierePlay",RightsCategory.OTT,220,directStreaming=true)
            val open = RightsNegotiation(RightsOffer("StreamVista",RightsCategory.OTT,140,theatricalWindowDays=56),1)
            val rejected = RightsNegotiation(RightsOffer("CinemaPlus",RightsCategory.OTT,100,50,300,28),2,DealStatus.WALKED_AWAY)
            val parked = ProductionSlot("B",film("B"),1,ottOffers=listOf(open,rejected))
            assertTrue(CareerStore(context).write(Save(pending=film("A"),ottDeal=signed,slots=ProductionSlots(listOf(parked)))))
            val restored = CareerStore(context).load()
            assertEquals(signed,restored.ottDeal)
            assertTrue(restored.ottOffers.isEmpty())
            assertNull(restored.slots.movies.single().ottDeal)
            assertEquals(listOf(open,rejected),restored.slots.movies.single().ottOffers)
        } finally {
            val editor = prefs.edit()
            if (original == null) editor.remove("career") else editor.putString("career", original)
            editor.commit()
        }
    }
}
