package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class StudioCareTest {
    private fun owner(plan: CarePlan = CarePlan.FULL): Save {
        var assets = CraftAssets()
        for (craft in FilmCraft.entries) for (kind in CraftAssetKind.entries) assets = assets.upgrade(craft, kind, CraftCapability.BASIC)
        return newMarketStudio(42).let { it.copy(career = it.career.copy(cash = 50_000), craftAssets = assets, care = StudioCare(plan)) }
    }
    private fun Save.worn(days: Int): Save { var next = this; repeat(days) { next = next.wearBuildings() }; return next }
    private fun Save.at(condition: Int) = copy(care = care.copy(wear = EmpireCampusBuilding.entries.associateWith { (100 - condition) * 1000 }))

    @Test fun buildingPricesSwingSlowlyAndAverageOut() {
        for (seed in 1..40) {
            val studio = newMarketStudio(seed)
            assertEquals(100, studio.buildingMarket(0))
            val days = (0..30 * 365).map(studio::buildingMarket)
            assertTrue(days.min() == SLOWEST_BUILDING_MARKET && days.max() == 115)
            assertEquals(100.0, days.average(), 3.0)
            assertTrue(days.zipWithNext().all { (a, b) -> kotlin.math.abs(a - b) <= 1 })
        }
        // Careers under the older rules keep fixed prices.
        assertEquals(setOf(100), (0..4000).map(newStudioSave(1)::buildingMarket).toSet())
    }

    @Test fun aTheaterCostsFourYearsOfEarningsEvenInASlowYear() {
        for (seed in 1..5) for (day in 0..(12 * 365) step 30) {
            val studio = newMarketStudio(seed).copy(gameDay = day)
            for (city in TheaterCity.entries) for (mode in TheaterAcquisition.entries) {
                assertTrue(studio.theaterPrice(city, mode) >= studio.marketCost(city.yearlyPotential(mode) * 4, day))
            }
        }
    }

    @Test fun rentalDemandFollowsRivalsAndSeasonsAroundNormal() {
        val studio = owner()
        fun rivals(genre: Genre) = studio.copy(career = studio.career.copy(rivals = studio.career.rivals.map { it.copy(preferredGenre = genre) }))
        assertTrue(rivals(Genre.ACTION).rentalDemand(FilmCraft.STUNTS) > rivals(Genre.DRAMA).rentalDemand(FilmCraft.STUNTS) + 30)
        assertTrue(rivals(Genre.ROMANCE).rentalDemand(FilmCraft.MUSIC) > rivals(Genre.ACTION).rentalDemand(FilmCraft.MUSIC) + 30)
        // Over all genres and seasons demand stays close to normal, so rents are not raised overall.
        val all = Genre.entries.flatMap { genre -> (0 until 156).flatMap { week -> FilmCraft.entries.map { rivals(genre).copy(gameDay = week * 7).rentalDemand(it) } } }
        assertEquals(100.0, all.average(), 3.0)
        assertTrue(all.min() >= 60 && all.max() <= 140)
        val quiet = (0 until 52).map { rivals(Genre.DRAMA).copy(gameDay = it * 7).rentalDemand(FilmCraft.DISTRIBUTION) }
        assertTrue(quiet.max() - quiet.min() > 20)
    }

    @Test fun poorCareWearsBuildingsOutFaster() {
        val year = CarePlan.entries.associateWith { owner(it).worn(365).care.condition(EmpireCampusBuilding.CAMERA) }
        assertEquals(98, year[CarePlan.FULL]); assertEquals(91, year[CarePlan.HALF]); assertEquals(81, year[CarePlan.NONE])
        val unpaid = owner().let { it.copy(accounts = it.accounts.copy(arrears = 50)) }.worn(365)
        assertEquals(year[CarePlan.NONE], unpaid.care.condition(EmpireCampusBuilding.CAMERA))
        assertTrue(newMarketStudio(1).worn(365).care.wear.isEmpty())
    }

    @Test fun maintenanceRisesWithInflationAndGoodCareIsCheapestInTheEnd() {
        val studio = owner()
        assertTrue(studio.copy(gameDay = 3650).yearlyUpkeep() > studio.yearlyUpkeep() * 14 / 10)
        fun bill(plan: CarePlan) = owner(plan).let { save -> save.yearlyUpkeep() * 3 + EmpireCampusBuilding.entries.sumOf { save.worn(3 * 365).repairCost(it) } }
        assertTrue(bill(CarePlan.FULL) < bill(CarePlan.HALF))
        assertTrue(bill(CarePlan.HALF) < bill(CarePlan.NONE))
    }

    @Test fun wornBuildingsHelpLessThenCloseAndRepairsBringThemBack() {
        val good = owner()
        val building = EmpireCampusBuilding.CAMERA
        assertEquals(good.studioSaving, good.at(80).studioSaving)
        val poor = good.at(50)
        assertTrue(poor.studioSaving < good.studioSaving)
        assertTrue(poor.dailyRent(building) < good.dailyRent(building))
        assertTrue(poor.workingAssets.crewSaving(FilmCraft.LIGHTING) < good.workingAssets.crewSaving(FilmCraft.LIGHTING))
        assertTrue(poor.craftResaleValue(FilmCraft.LIGHTING, CraftAssetKind.FACILITY) < good.craftResaleValue(FilmCraft.LIGHTING, CraftAssetKind.FACILITY))
        val closed = good.at(20)
        assertEquals(0, closed.studioSaving)
        assertEquals(0L, closed.dailyRent(building))
        assertNull(closed.craftRentalOffer(FilmCraft.LIGHTING, CraftAssetKind.FACILITY))
        val cost = EmpireCampusBuilding.entries.sumOf { closed.repairCost(it) }
        val repaired = checkNotNull(closed.repair(EmpireCampusBuilding.entries))
        assertEquals(closed.career.cash - cost, repaired.career.cash)
        assertEquals(good.studioSaving, repaired.studioSaving)
        assertNull(repaired.repair(EmpireCampusBuilding.entries))
        assertNull(closed.copy(career = closed.career.copy(cash = 0)).repair(EmpireCampusBuilding.entries))
    }

    @Test fun newGearMakesAnOldBuildingYoungerButNotNew() {
        val old = owner().at(60)
        val after = checkNotNull(old.investInCraft(FilmCraft.LIGHTING, CraftAssetKind.FACILITY)).care.condition(EmpireCampusBuilding.CAMERA)
        assertTrue(after in 61..90)
    }

    @Test fun careSurvivesASaveAndOlderSavesStartAsNew() {
        val studio = owner(CarePlan.HALF).worn(400)
        val text = CareerSaveCodec.encode(studio, CashJournal())
        assertEquals(studio.care, CareerSaveCodec.decode(text).save.care)
        assertEquals(StudioCare(), CareerSaveCodec.decode(org.json.JSONObject(text).apply { remove("studioCare") }.toString()).save.care)
    }
}
