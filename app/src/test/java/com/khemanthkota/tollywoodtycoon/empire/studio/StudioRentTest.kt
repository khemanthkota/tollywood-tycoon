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
        val day = checkNotNull(studio.settleStudioDay(1))
        assertTrue(day.cashMovements.none { it.first.contains("rental", true) })
        studio = studio.accrueRent(30)
        val before = studio.career.cash
        val waiting = studio.rent.total
        val collected = checkNotNull(studio.collectRent())
        assertTrue(waiting > 0)
        assertEquals(before + waiting, collected.career.cash.toLong())
        assertEquals(0L, collected.rent.total)
        assertNull(collected.collectRent())
    }

    @Test fun rentGrowsWithTimeThenStopsAtItsLimit() {
        val studio = owner()
        val early = studio.accrueRent(10).rent.total
        val later = studio.accrueRent(60).rent.total
        val full = studio.accrueRent(RENT_DAYS_HELD)
        assertTrue(later > early * 4)
        assertEquals(full.rent, full.accrueRent(500).rent)
        for (building in EmpireCampusBuilding.entries) assertEquals(full.rentLimit(building), full.rent.buildings[building])
        assertTrue(CraftAssets().let { studio.copy(craftAssets = it).accrueRent(90).rent.buildings.isEmpty() })
    }

    @Test fun aYearOfRentIsWellBelowAQuarterOfThePrice() {
        val studio = owner(CraftCapability.WORLD_CLASS)
        val price = FilmCraft.entries.sumOf { studio.craftAssets.value(it) }
        val year = EmpireCampusBuilding.entries.sumOf { studio.dailyRent(it) } * 365 / 1000
        assertEquals(price * .15, year.toDouble(), price * .002)
    }

    @Test fun timeAwayCountsOnceAndAClockSetBackEarnsNothing() {
        val hour = 3_600_000L
        val start = owner().rentWhileAway(1_000 * hour)
        assertEquals(0L, start.rent.total)
        val back = start.rentWhileAway(1_010 * hour)
        assertEquals(owner().accrueRent(40).rent.buildings, back.rent.buildings)
        assertEquals(back, back.rentWhileAway(1_010 * hour))
        assertEquals(back.rent.buildings, back.rentWhileAway(5 * hour).rent.buildings)
        val year = start.rentWhileAway(9_999 * hour)
        assertEquals(owner().accrueRent(RENT_DAYS_HELD).rent.buildings, year.rent.buildings)
        // A studio that owns nothing is not touched by opening the game.
        val empty = newMarketStudio(1)
        assertEquals(empty, empty.rentWhileAway(500 * hour))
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
            it.copy(rent = it.rent.copy(bookings = 7, seenAt = 123456789L), lab = it.lab.copy(installed = setOf(LabProject.MOVING_SETS), current = LabProject.LED_STAGE, readyDay = 99)) }
        val reopened = CareerSaveCodec.decode(CareerSaveCodec.encode(studio, CashJournal())).save
        assertEquals(studio.rent, reopened.rent)
        assertEquals(studio.lab, reopened.lab)
        val old = org.json.JSONObject(CareerSaveCodec.encode(studio, CashJournal())).apply { remove("studioRent"); remove("researchLab") }
        val restored = CareerSaveCodec.decode(old.toString()).save
        assertEquals(StudioRent(), restored.rent)
        assertEquals(ResearchLab(), restored.lab)
    }
}
