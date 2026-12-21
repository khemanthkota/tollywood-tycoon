package com.khemanthkota.tollywoodtycoon.empire

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CareerStoreTest {
    @Test fun prepaidCrewAndRentalPersistInAnIsolatedCareer() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val slots = EmpireCareerSlots(context)
        val slot = requireNotNull(slots.create(StudioIdentity("Crew test"), EconomicDifficulty.STANDARD, false))
        try {
            val store = CareerStore(context, slot.id)
            val starting = store.load()
            val role = CraftStaffRole.POSTPRODUCTION
            val equipped = requireNotNull(starting.investInCraft(role.craft, CraftAssetKind.EQUIPMENT))
            val offer = requireNotNull(equipped.craftStaff.contract(role, equipped.gameDay, equipped.career.cash.toLong()))
            val booked = requireNotNull(equipped.applyStaffChange(offer))
            val rented = requireNotNull(booked.rentCraftAsset(role.craft, CraftAssetKind.EQUIPMENT))
            assertTrue(store.write(rented))

            val restored = CareerStore(context, slot.id).load()
            assertEquals(rented.career.cash, restored.career.cash)
            assertEquals(rented.craftStaff, restored.craftStaff)
            assertEquals(rented.craftAssets, restored.craftAssets)
            assertEquals(0, restored.craftStaff.salaries)
            assertNull(restored.rentCraftAsset(role.craft, CraftAssetKind.EQUIPMENT))
        } finally {
            slots.delete(slot.id)
        }
    }

    @Test fun rotatingRightsAndRivalFilmCreditsSurviveReload() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val slots = EmpireCareerSlots(context)
        val slot = requireNotNull(slots.create(StudioIdentity("Film credits test"), EconomicDifficulty.EXPERT, false))
        try {
            val store = CareerStore(context, slot.id)
            val starting = store.load()
            val story = StoryMarketplace.slate(starting.gameDay).first()
            val updated = requireNotNull(starting.acquireStory(story, starting.career.cash.toLong()))
            val releaseDay = StoryMarketplace.nextRotation(starting.gameDay)
            val (rivals, credits) = StudioEvents.settleRivalMonth(updated.career.rivals, releaseDay, updated.career.seed)
            val olderFilm = FilmResult("Historical fee", 82, 320, 0, 145, 90, 0,
                credits = FilmCredits(Talent.NEWCOMER, null, Director.DEBUT, actorFeeLakh = 27))
            assertTrue(store.write(updated.copy(gameDay = releaseDay, rivalFilmCredits = credits, history = listOf(olderFilm),
                career = updated.career.copy(rivals = rivals, seed = updated.rosterSeed xor 313))))

            val restored = CareerStore(context, slot.id).load()
            assertEquals(updated.career.cash, restored.career.cash)
            assertEquals(EconomicDifficulty.EXPERT, restored.career.difficulty)
            assertEquals(updated.storyLibrary, restored.storyLibrary)
            assertEquals(credits, restored.rivalFilmCredits)
            assertEquals(olderFilm.credits, restored.history.single().credits)
            assertEquals(updated.rosterSeed, restored.rosterSeed)
            assertNotEquals(restored.career.seed, restored.rosterSeed)
            assertFalse(StoryMarketplace.isOffered(story, restored.gameDay))
        } finally {
            slots.delete(slot.id)
        }
    }

    @Test fun namedCareersRestartAndDeleteIndependently() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val storage = EmpireCareerSlots(context)
        val legacy = empireCareerPreferences(context, "legacy").all
        val first = requireNotNull(storage.create(StudioIdentity("North"), EconomicDifficulty.EXPERT, true))
        try {
            val second = requireNotNull(storage.create(StudioIdentity("South"), EconomicDifficulty.STANDARD, false))
            try {
                val store = CareerStore(context, first.id)
                val start = store.load()
                val bought = requireNotNull(start.investInCraft(FilmCraft.EDITING, CraftAssetKind.EQUIPMENT))
                assertTrue(store.write(bought))
                assertTrue(storage.restart(first.id))
                val restarted = CareerStore(context, first.id).load()
                assertEquals("North", restarted.studioIdentity.name)
                assertEquals(1300, restarted.career.cash)
                assertTrue(restarted.craftAssets.levels.isEmpty())
                assertTrue(restarted.craftStaff.specialists.isEmpty())
                assertTrue(storage.list().first { it.id == first.id }.tutorials)
                assertTrue(storage.delete(first.id))
                assertFalse(storage.list().any { it.id == first.id })
                assertEquals("South", CareerStore(context, second.id).load().studioIdentity.name)
                assertEquals(legacy, empireCareerPreferences(context, "legacy").all)
            } finally {
                storage.delete(second.id)
            }
        } finally {
            storage.delete(first.id)
        }
    }

    @Test fun purchasedCraftAndNewCareerPolicySurviveReload() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("cinema_empire_v1", 0)
        val original = prefs.getString("career", null)
        try {
            assertTrue(prefs.edit().remove("career").commit())
            val store = CareerStore(context)
            val opening = store.load()
            assertTrue(opening.requiresOwnedCrew)
            assertEquals(1500, opening.career.cash)
            assertTrue(opening.craftAssets.levels.isEmpty())
            val bought = requireNotNull(opening.investInCraft(FilmCraft.EDITING, CraftAssetKind.FACILITY))
            assertTrue(store.write(bought))
            val restored = CareerStore(context).load()
            assertTrue(restored.requiresOwnedCrew)
            assertEquals(bought.craftAssets, restored.craftAssets)
            assertEquals(bought.career.cash, restored.career.cash)

            val oldCareer = JSONObject(requireNotNull(prefs.getString("career", null))).apply {
                remove("requiresOwnedCrew")
                remove("craftAssets")
            }
            assertTrue(prefs.edit().putString("career", oldCareer.toString()).commit())
            val legacy = CareerStore(context).load()
            assertFalse(legacy.requiresOwnedCrew)
            assertTrue(legacy.craftAssets.levels.isEmpty())
            assertEquals(bought.career.cash, legacy.career.cash)
        } finally {
            val editor = prefs.edit()
            if (original == null) editor.remove("career") else editor.putString("career", original)
            editor.commit()
        }
    }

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
            val open = RightsNegotiation(RightsOffer("StreamVista",RightsCategory.OTT,140,theatricalWindowDays=56),1, expiresDay = 14)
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

    @Test fun storyRightsAndDirectorAgreementSurviveProductionReload() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("cinema_empire_v1", 0)
        val original = prefs.getString("career", null)
        try {
            val script = StoryScript.LAST_CONVOY
            val initial = Save(career = Career(cash = 600))
            val acquired = requireNotNull(initial.acquireStory(script, 600L))
            val choice = DirectorCreativeControl.entries.first { it != DirectorCreativeControl.SHARED }
            val plan = FilmPlan(script.title, script.genre, Talent.NEWCOMER, Director.DEBUT, 300, creativeControl = choice)
            val production = EmpireEngine.start(acquired.career, plan, script = script)
            val store = CareerStore(context)
            assertTrue(store.write(acquired.copy(pending = production)))
            val restored = store.load()
            assertEquals(setOf(script), restored.storyLibrary.owned)
            assertEquals(script, restored.pending?.script)
            assertEquals(choice, restored.pending?.plan?.creativeControl)
            assertEquals(acquired.career.cash, restored.career.cash)
            assertEquals(StoryLibrary(), StoryLibraryPersistence.decode(null))
            assertNull(StoryScript.fromSave(""))
        } finally {
            val editor = prefs.edit()
            if (original == null) editor.remove("career") else editor.putString("career", original)
            editor.commit()
        }
    }
}
