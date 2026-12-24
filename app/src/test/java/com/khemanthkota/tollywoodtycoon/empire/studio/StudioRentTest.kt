package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class StudioRentTest {
    private fun owner(level: CraftCapability = CraftCapability.BASIC, cash: Int = 50_000) =
        newMarketStudio(42).let { it.copy(career = it.career.copy(cash = cash), craftAssets = boughtCampus(level)) }
    private fun boughtCampus(level: CraftCapability): CraftAssets {
        var assets = CraftAssets()
        for (craft in FilmCraft.entries) for (kind in CraftAssetKind.entries) for (step in 0..level.ordinal) {
            assets = assets.upgrade(craft, kind, CraftCapability.entries[step])
        }
        return assets
    }
    private fun complete() = owner(CraftCapability.WORLD_CLASS).copy(
        lab = ResearchLab(true, LabProject.entries.toSet(), LabProject.entries.toSet()))

    @Test fun everyCraftBelongsToExactlyOneBuilding() {
        assertEquals(FilmCraft.entries.toSet(), EmpireCampusBuilding.entries.flatMap { it.crafts }.toSet())
        assertEquals(FilmCraft.entries.size, EmpireCampusBuilding.entries.sumOf { it.crafts.size })
    }

    @Test fun rentWaitsForTheTapAndIsPaidOnce() {
        var studio = owner()
        studio = studio.accrueRent(30)
        val before = studio.career.cash
        val waiting = studio.rent.total
        val collected = checkNotNull(studio.collectRent())
        assertTrue(waiting > 0)
        assertEquals(before + waiting, collected.career.cash.toLong())
        assertEquals(0L, collected.rent.total)
        assertNull(collected.collectRent())
    }

    @Test fun bonusRentFollowsTheGameClockAndNeverStops() {
        val studio = owner()
        val month = studio.accrueRent(30).rent
        for (building in EmpireCampusBuilding.entries) {
            assertEquals(month.buildings.getValue(building) * 100, studio.accrueRent(3000).rent.buildings.getValue(building))
        }
        var played = studio
        repeat(30) { played = checkNotNull(played.settleStudioDay(played.gameDay + 1)).save }
        assertEquals(month.total.toDouble(), played.rent.total.toDouble(), 5.0)
        assertTrue(newMarketStudio(42).accrueRent(3000).rent.buildings.isEmpty())
    }

    @Test fun automaticRentingPaysCashOnTopOfTheBonusAndLeavesGearForFilms() {
        var studio = owner()
        var fees = 0L
        repeat(60) {
            val day = checkNotNull(studio.settleStudioDay(studio.gameDay + 1))
            fees += day.cashMovements.filter { it.first == "Automatic asset rentals" }.sumOf { it.second }
            studio = day.save
        }
        assertTrue(fees > 0)
        assertTrue(studio.rent.total > 0)
        assertTrue(studio.craftAssets.rentals.isNotEmpty())
        assertEquals(owner().studioSaving, studio.studioSaving)
        assertNull(studio.rentalBlockedUntil())
        // Turned off for every item, nothing is rented and only the bonus is left.
        var assets = owner().craftAssets
        for (craft in FilmCraft.entries) for (kind in CraftAssetKind.entries) assets = assets.withAutoRental(craft, kind, false)
        var off = owner().copy(craftAssets = assets)
        repeat(60) { off = checkNotNull(off.settleStudioDay(off.gameDay + 1)).save }
        assertTrue(off.craftAssets.rentals.isEmpty())
        assertEquals(studio.rent, off.rent)
        // Automatic bookings keep their kind after a reload.
        assertEquals(studio.craftAssets, CareerSaveCodec.decode(CareerSaveCodec.encode(studio, CashJournal())).save.craftAssets)
    }

    @Test fun aYearOfRentIsWellBelowAQuarterOfThePrice() {
        val studio = owner(CraftCapability.WORLD_CLASS)
        val price = FilmCraft.entries.sumOf { studio.craftAssets.value(it) }
        val year = EmpireCampusBuilding.entries.sumOf { studio.dailyRent(it) } * 365 / 1000
        assertEquals(price * RENT_PERCENT / 100.0, year.toDouble(), price * .002)
    }

    @Test fun researchUnlocksThenInstallsInOrder() {
        var studio = owner()
        assertNull(studio.startResearch(LabProject.MOVING_SETS))
        studio = checkNotNull(studio.buildResearchCenter())
        assertNull(studio.buildResearchCenter())
        assertNull(studio.startResearch(LabProject.LED_STAGE))
        studio = checkNotNull(studio.startResearch(LabProject.MOVING_SETS))
        assertNull(studio.startResearch(LabProject.SMART_LIGHTS))
        assertNull(studio.installAdvanced(LabProject.MOVING_SETS))
        repeat(LabProject.MOVING_SETS.days) { studio = checkNotNull(studio.settleStudioDay(studio.gameDay + 1)).save }
        assertEquals(setOf(LabProject.MOVING_SETS), studio.lab.unlocked)
        assertEquals(0, studio.studioRebate)
        studio = checkNotNull(studio.installAdvanced(LabProject.MOVING_SETS))
        assertNull(studio.installAdvanced(LabProject.MOVING_SETS))
        assertEquals(ADVANCED_SAVING, studio.studioRebate)
        // The next step needs better rooms than a basic studio has.
        assertNotNull(studio.researchBlock(LabProject.LED_STAGE))
        // Selling a room rests the equipment that needs it.
        assertEquals(0, checkNotNull(studio.sellCraftAsset(FilmCraft.PROPS, CraftAssetKind.FACILITY)).studioRebate)
    }

    @Test fun aCompleteStudioMakesTheSameFilmAboutSeventyPercentCheaper() {
        assertEquals(MAX_STUDIO_REBATE, complete().studioRebate)
        fun cost(save: Save): Int = Genre.entries.sumOf { genre ->
            val plan = FilmPlan("A film", genre, Talent.NEWCOMER, Director.DEBUT, 5000, otherLead = Talent.SRAVYA_GUMMADI,
                itemizedBudget = true, indexTerms = true, pricing = Prices.basis(save.gameDay),
                studioSaving = save.studioSaving, studioRebate = save.studioRebate)
            val premise = "A family fights over a village house"
            val brief = OriginalStoryPlanner.generate(premise, genre, StoryProductionScope.LEAN)
            val scoped = plan.scoped(null, brief)
            val movie = Production(scoped, false, 42, originalPremise = premise, originalBrief = brief)
            val crew = CraftSourcingPlan(emptyMap()).autoPlan(CraftStage.PRE_PRODUCTION, 100_000, 100_000, save.resourceMarket(movie))
            scoped.minimumCost + crew.cost
        }
        val nothing = cost(newMarketStudio(42).let { it.copy(career = it.career.copy(cash = 50_000)) })
        val all = cost(complete())
        assertEquals(.30, all.toDouble() / nothing, .05)
    }

    @Test fun rentAndResearchSurviveASave() {
        val studio = complete().accrueRent(12).let {
            it.copy(lab = it.lab.copy(installed = setOf(LabProject.MOVING_SETS), current = LabProject.LED_STAGE, readyDay = 99)) }
        val reopened = CareerSaveCodec.decode(CareerSaveCodec.encode(studio, CashJournal())).save
        assertEquals(studio.rent, reopened.rent)
        assertEquals(studio.lab, reopened.lab)
        val testBuild = org.json.JSONObject(CareerSaveCodec.encode(studio, CashJournal())).apply { getJSONObject("studioRent").put("bookings", 7) }
        assertEquals(studio.rent.total + 7, CareerSaveCodec.decode(testBuild.toString()).save.rent.total)
        val old = org.json.JSONObject(CareerSaveCodec.encode(studio, CashJournal())).apply { remove("studioRent"); remove("researchLab") }
        val restored = CareerSaveCodec.decode(old.toString()).save
        assertEquals(StudioRent(), restored.rent)
        assertEquals(ResearchLab(), restored.lab)
    }
}
