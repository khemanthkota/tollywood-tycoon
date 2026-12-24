package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

/** Owning, renting and theaters: what each gives back, and the limits that stop them replacing films. */
class StudioRewardsTest {
    private val plan = FilmPlan("A small film", Genre.DRAMA, Talent.NEWCOMER, Director.DEBUT, 350,
        otherLead = Talent.SRAVYA_GUMMADI, itemizedBudget = true)
    private val movie = Production(plan, false, 42)
    private val outside = listOf(CraftInvestment.FREELANCE, CraftInvestment.OUTSOURCED)
    private fun campus(level: CraftCapability) = sandboxFullCampus(level)

    @Test fun ownedGearLowersOutsideCrewFeesEvenWithoutStaff() {
        val none = newMarketStudio(42)
        fun fees(assets: CraftAssets) = (0..51).sumOf { week ->
            val market = none.copy(gameDay = week * 7, craftAssets = assets).resourceMarket(movie)
            FilmCraft.entries.sumOf { role -> outside.sumOf { market.quote(role, it)?.fee ?: 0 } }
        }
        val listed = fees(CraftAssets())
        val basic = fees(campus(CraftCapability.BASIC))
        val best = fees(campus(CraftCapability.WORLD_CLASS))
        assertEquals(0.65, basic.toDouble() / listed, 0.03)
        assertEquals(0.25, best.toDouble() / listed, 0.03)
    }

    @Test fun rentedGearGivesNoDiscountUntilItReturns() {
        val owner = newMarketStudio(42).copy(craftAssets = campus(CraftCapability.WORLD_CLASS))
        val role = FilmCraft.EDITING
        val rented = requireNotNull(owner.rentCraftAsset(role, CraftAssetKind.EQUIPMENT))
        assertEquals(0, rented.resourceMarket(movie).ownershipSaving(role))
        assertEquals(75, owner.resourceMarket(movie).ownershipSaving(role))
        assertTrue(rented.studioSaving < owner.studioSaving)
        val back = requireNotNull(rented.craftAssets.rental(role, CraftAssetKind.EQUIPMENT, 0)).untilDay
        assertEquals(owner.studioSaving, rented.copy(gameDay = back).studioSaving)
    }

    @Test fun workspacesLowerCoreCostsAndTheSavingIsLocked() {
        assertEquals(0, CraftAssets().operationsSaving)
        assertEquals(15, campus(CraftCapability.BASIC).operationsSaving)
        assertEquals(40, campus(CraftCapability.WORLD_CLASS).operationsSaving)
        val saving = plan.copy(studioSaving = 40)
        assertTrue(saving.coreOperationsCost < plan.coreOperationsCost)
        assertEquals(plan.minimumCost - plan.coreOperationsCost, saving.minimumCost - saving.coreOperationsCost)
        val save = newMarketStudio(42).copy(pending = movie.copy(plan = saving))
        assertEquals(40, CareerSaveCodec.decode(CareerSaveCodec.encode(save, CashJournal())).save.pending?.plan?.studioSaving)
        // A plan cannot claim a saving the studio does not have.
        assertNull(newMarketStudio(42).greenlight(saving, null, "Two friends help a new school.", 80))
    }

    @Test fun aYearOfRentingReturnsAboutAQuarterOfThePrice() {
        for (kind in CraftAssetKind.entries) for (role in FilmCraft.entries) {
            var studio = newMarketStudio(42)
            studio = studio.copy(career = studio.career.copy(cash = 5000))
            val before = studio.career.cash
            studio = requireNotNull(studio.investInCraft(role, kind))
            val price = before - studio.career.cash
            val offers = (0..51).mapNotNull { week ->
                studio.copy(gameDay = week * 7).let { now -> now.craftRentalOffer(role, kind)?.let { it.fee * 365.0 / (it.untilDay - now.gameDay) / now.marketCost(price, now.gameDay) } }
            }
            assertTrue("$role $kind ${offers.average()}", offers.average() in 0.12..0.34)
        }
    }

    @Test fun theatersKeepTheirCityAndRespectItsLimit() {
        val rich = newMarketStudio(42).let { it.copy(career = it.career.copy(cash = 50_000)) }
        var studio = rich
        repeat(TheaterCity.HYDERABAD.limit) { studio = requireNotNull(studio.openTheater("T$it", TheaterCity.HYDERABAD, TheaterAcquisition.LEASE, 50_000)) }
        assertNull(studio.openTheater("extra", TheaterCity.HYDERABAD, TheaterAcquisition.LEASE, 50_000))
        assertNotNull(studio.openTheater("other", TheaterCity.GUNTUR, TheaterAcquisition.BUILD, 50_000))
        assertNull(rich.openTheater("poor", TheaterCity.MUMBAI, TheaterAcquisition.PURCHASE, 1_559))
        assertEquals(rich.career.cash - rich.theaterPrice(TheaterCity.HYDERABAD, TheaterAcquisition.LEASE) * 4, studio.career.cash)
        val old = studio.copy(theaters = studio.theaters + StudioTheater("Old hall", TheaterAcquisition.PURCHASE, 0))
        assertEquals(old.theaters, CareerSaveCodec.decode(CareerSaveCodec.encode(old, CashJournal())).save.theaters)
    }

    @Test fun aTheaterOnlyStudioCannotGetRichQuickly() {
        fun afterFourYears(theaters: List<StudioTheater>): Int {
            var s = newMarketStudio(42).let { it.copy(career = it.career.copy(cash = 20_000), theaters = theaters) }
            repeat(4 * 365) { s = requireNotNull(s.settleStudioDay(s.gameDay + 1)).save }
            return s.career.cash
        }
        val idle = afterFourYears(emptyList())
        for (city in TheaterCity.entries) for (mode in TheaterAcquisition.entries) {
            val gain = afterFourYears(listOf(StudioTheater("T", mode, 0, city))) - idle
            assertTrue("$city $mode $gain", gain in 1 until Prices.at(city.upfront(mode), 4 * 365))
        }
    }
}
