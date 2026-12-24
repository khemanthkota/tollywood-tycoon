package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class StudioOwnershipTest {
    private val plan = FilmPlan("A small film", Genre.DRAMA, Talent.NEWCOMER, Director.DEBUT,
        350, otherLead = Talent.SRAVYA_GUMMADI)
    private val premise = "Two friends help a new school."
    private val movie = Production(plan, false, 42)

    private fun Save.yearlyMaintenance() = (1..365).sumOf { monthlyOperatingCosts(it).maintenance }

    @Test fun entryPricesMatchTheCraftAndKeepRecruitmentSeparate() {
        val writing = FilmCraft.WRITING
        val equipment = CraftAssetKind.EQUIPMENT
        val facility = CraftAssetKind.FACILITY
        val basic = CraftCapability.BASIC
        assertEquals(8, equipment.investment(writing, basic))
        assertEquals(14, facility.investment(writing, basic))
        assertEquals(42, equipment.investment(FilmCraft.CINEMATOGRAPHY, basic))
        assertTrue(facility.investment(FilmCraft.SET_CONSTRUCTION, basic) > facility.investment(writing, basic))
        assertEquals(20, CraftStaffRole.WRITING.hiringCost)
        assertEquals(4, CraftStaffRole.WRITING.salary)
        for (role in FilmCraft.entries) {
            for (kind in CraftAssetKind.entries) {
                assertTrue(kind.description(role).isNotBlank())
                assertTrue(CraftCapability.entries.zipWithNext().all { (lower, higher) ->
                    kind.investment(role, higher) > kind.investment(role, lower)
                })
            }
        }
    }

    @Test fun firstEquipmentPurchaseReservesMaintenanceAndUtilityBills() {
        val studio = newStudioSave(42)
        val role = FilmCraft.WRITING
        val kind = CraftAssetKind.EQUIPMENT
        val exact = studio.copy(career = studio.career.copy(cash = studio.firstFilmReserve + 8 + 1))
        val short = exact.copy(career = exact.career.copy(cash = exact.career.cash - 1))

        assertFalse(short.canInvestInCraft(role, kind))
        assertNull(short.investInCraft(role, kind))
        assertTrue(exact.canInvestInCraft(role, kind))
        val equipped = requireNotNull(exact.investInCraft(role, kind))
        assertEquals(1L, equipped.nextStudioOperatingCosts().total)
        assertEquals(0L, equipped.craftSpendingCash())
        assertEquals(exact.firstFilmReserve, equipped.productionReserves().cash - equipped.productionReserves().payroll)
    }

    @Test fun legacyAssetsKeepTheirPaidValueAndNewUpgradesRecordActualCosts() {
        val role = FilmCraft.WRITING
        val equipment = CraftAssetKind.EQUIPMENT
        val facility = CraftAssetKind.FACILITY
        val oldJson = """{"WRITING":{"EQUIPMENT":"BASIC","FACILITY":"STANDARD"}}"""
        val original = CraftAssets.decode(JSONObject(oldJson))
        val studio = newStudioSave(42).copy(craftAssets = original)
        assertEquals(21, original.resale(role, equipment))
        assertEquals(105, original.resale(role, facility))
        assertEquals(126L, original.liquidationValue)
        val quote = requireNotNull(studio.craftRentalOffer(role, equipment))
        assertTrue(quote.fee in 1..2)
        assertEquals(quote, studio.craftRentalOffer(role, equipment))
        val rented = requireNotNull(studio.rentCraftAsset(role, equipment))
        assertEquals(studio.career.cash + quote.fee, rented.career.cash)
        assertEquals(studio.career.rivals.first { it.name == quote.renter }.cash - quote.fee,
            rented.career.rivals.first { it.name == quote.renter }.cash)
        assertNull(rented.craftRentalOffer(role, equipment))

        val upgraded = requireNotNull(studio.investInCraft(role, equipment))
        assertEquals(studio.career.cash - 16, upgraded.career.cash)
        val reopened = CraftAssets.decode(JSONObject(upgraded.craftAssets.encode().toString()))
        assertEquals(29, reopened.resale(role, equipment))
        assertEquals(105, reopened.resale(role, facility))
        val sold = requireNotNull(upgraded.copy(craftAssets = reopened).sellCraftAsset(role, equipment))
        assertEquals(upgraded.career.cash + 29, sold.career.cash)
        val boughtAgain = requireNotNull(sold.investInCraft(role, equipment))
        assertEquals(4, boughtAgain.craftAssets.resale(role, equipment))
    }

    @Test fun firstFilmCashStaysAvailableAfterShopping() {
        var studio = newStudioSave(42)
        val roles = CraftStaffRole.entries
        for (role in roles) {
            for (kind in CraftAssetKind.entries) {
                studio = studio.investInCraft(role.craft, kind) ?: studio
            }
        }
        assertTrue(studio.craftAssets.levels.isNotEmpty())
        assertTrue(studio.craftAssets.levels.size < roles.size)
        val reserves = studio.productionReserves()
        val filmCash = reserves.cash - reserves.payroll
        assertTrue(filmCash >= studio.firstFilmReserve)
        val crew = CraftSourcingPlan(emptyMap()).autoPlan(
            CraftStage.PRE_PRODUCTION, (filmCash - plan.budget).toLong(), plan.budget, studio.resourceMarket(movie))
        assertNotNull(studio.greenlight(plan, null, premise, 80, crew))

        val low = newStudioSave(42).copy(career = Career(cash = 710))
        val role = CraftStaffRole.POSTPRODUCTION
        val contract = requireNotNull(low.craftStaff.contract(role, 0, 710))
        assertNull(low.applyStaffChange(contract))
        assertNull(low.investInCraft(role.craft, CraftAssetKind.EQUIPMENT))
        val established = low.copy(career = low.career.copy(completed = 1))
        assertNotNull(established.investInCraft(role.craft, CraftAssetKind.EQUIPMENT))
    }

    @Test fun prepaidContractCoversOnlyWorkThatFitsItsTerm() {
        val studio = newStudioSave(42)
        val role = CraftStaffRole.POSTPRODUCTION
        assertNull(studio.craftStaff.contract(role, 0, 1))
        val agreement = requireNotNull(studio.craftStaff.contract(role, 0, 100))
        val signed = requireNotNull(studio.applyStaffChange(agreement))
        assertEquals(studio.career.cash - agreement.cost, signed.career.cash)
        assertEquals(0, signed.craftStaff.salaries)
        assertEquals(0, signed.resourceMarket(movie).quote(role.craft, CraftInvestment.IN_HOUSE)?.fee)
        assertNull(signed.copy(gameDay = 119).resourceMarket(movie).quote(role.craft, CraftInvestment.IN_HOUSE))
        assertNull(signed.craftStaff.contract(role, 119, 100))
        assertNotNull(signed.craftStaff.contract(role, 120, 100))
    }

    @Test fun rentalTransfersCashOnceAndReservesTheCraftUntilItsReturn() {
        val role = FilmCraft.EDITING
        val equipment = CraftAssetKind.EQUIPMENT
        val purchased = requireNotNull(newStudioSave(42).investInCraft(role, equipment))
        val studio = purchased.copy(craftStaff = CraftStaff(mapOf(CraftStaffRole.POSTPRODUCTION to CraftSpecialist())))
        val offer = requireNotNull(studio.craftRentalOffer(role, equipment))
        val rented = requireNotNull(studio.rentCraftAsset(role, equipment))
        assertEquals(studio.career.cash + offer.fee, rented.career.cash)
        assertEquals(studio.career.rivals.sumOf { it.cash } - offer.fee, rented.career.rivals.sumOf { it.cash })
        assertEquals(studio.craftAssets.upkeep, rented.craftAssets.upkeep)
        assertNull(rented.rentCraftAsset(role, equipment))
        assertNull(rented.sellCraftAsset(role, equipment))
        assertNull(rented.resourceMarket(movie).quote(role, CraftInvestment.IN_HOUSE))
        assertEquals(0, rented.copy(gameDay = offer.untilDay).resourceMarket(movie).quote(role, CraftInvestment.IN_HOUSE)?.fee)
    }

    @Test fun resaleCreditsCashAndRemovesOnlyTheSoldAssetsUpkeep() {
        val save = newStudioSave(42)
        val role = FilmCraft.EDITING
        val equipment = CraftAssetKind.EQUIPMENT
        val withEquipment = requireNotNull(save.investInCraft(role, equipment))
        val studio = requireNotNull(withEquipment.investInCraft(role, CraftAssetKind.FACILITY))
        assertNull(studio.copy(pending = movie).sellCraftAsset(role, equipment))
        val sold = requireNotNull(studio.sellCraftAsset(role, equipment))
        assertEquals(studio.career.cash + studio.craftAssets.resale(role, equipment), sold.career.cash)
        assertNull(sold.craftAssets.level(role, equipment))
        assertEquals(CraftCapability.BASIC, sold.craftAssets.level(role, CraftAssetKind.FACILITY))
        assertEquals(1L, sold.yearlyMaintenance())
        assertNull(sold.sellCraftAsset(role, equipment))
    }

    @Test fun openingStudioHasNoCrewAndNeedsACompleteFundedPlan() {
        val save = newStudioSave(42)
        assertEquals(1500, save.career.cash)
        assertTrue(save.owned.isEmpty())
        assertTrue(save.craftStaff.specialists.isEmpty())
        assertTrue(save.craftAssets.levels.isEmpty())
        val market = save.resourceMarket(movie)
        assertNull(market.quote(FilmCraft.EDITING, CraftInvestment.IN_HOUSE))
        assertNull(save.greenlight(plan, null, premise, 80))
        val unplanned = CraftSourcingPlan(emptyMap())
        val funded = unplanned.autoPlan(CraftStage.PRE_PRODUCTION, 1000, plan.budget, market)
        assertTrue(funded.completeWithin(1000))
        assertEquals(CraftInvestment.EXEMPT, funded.assignments[FilmCraft.SINGING])
        assertTrue(funded.cost > 0)
        val approved = requireNotNull(save.greenlight(plan, null, premise, 80, funded))
        assertEquals(funded.assignments, approved.crafts)
        assertEquals(funded.fees, approved.pending?.craftFees)
        assertNull(save.copy(career = save.career.copy(cash = plan.budget)).greenlight(plan, null, premise, 80, funded))
    }

    @Test fun boughtToolsIncreaseUpkeepAndDoNotCreateStaff() {
        val save = newStudioSave(42)
        val bought = requireNotNull(save.investInCraft(FilmCraft.EDITING, CraftAssetKind.EQUIPMENT))
        val upgraded = requireNotNull(bought.investInCraft(FilmCraft.EDITING, CraftAssetKind.EQUIPMENT))
        assertEquals(CraftCapability.STANDARD, upgraded.craftAssets.level(FilmCraft.EDITING, CraftAssetKind.EQUIPMENT))
        assertNull(upgraded.craftAssets.level(FilmCraft.EDITING, CraftAssetKind.FACILITY))
        assertEquals(0, bought.craftAssets.upkeep)
        assertEquals(1, upgraded.craftAssets.upkeep)
        assertEquals(1L, upgraded.yearlyMaintenance())
        assertNull(upgraded.resourceMarket(movie).quote(FilmCraft.EDITING, CraftInvestment.IN_HOUSE))
    }

    @Test fun inHouseCrewCanBeReusedButNotDoubleBooked() {
        val unstaffed = newStudioSave(42)
        val save = unstaffed.copy(craftStaff = CraftStaff(mapOf(CraftStaffRole.POSTPRODUCTION to CraftSpecialist())))
        val available = save.resourceMarket(movie)
        assertEquals(0, available.quote(FilmCraft.EDITING, CraftInvestment.IN_HOUSE)?.fee)
        val parked = ProductionSlot("parked", movie, stage = 1, stageReadyDay = 30,
            crafts = mapOf(FilmCraft.EDITING to CraftInvestment.IN_HOUSE))
        val busy = save.copy(slots = ProductionSlots(listOf(parked)))
        assertNull(busy.resourceMarket(movie).quote(FilmCraft.EDITING, CraftInvestment.IN_HOUSE))
        assertEquals(0, busy.copy(slots = ProductionSlots()).resourceMarket(movie).quote(FilmCraft.EDITING, CraftInvestment.IN_HOUSE)?.fee)
        val mixed = CraftSourcingPlan(emptyMap()).autoPlan(CraftStage.PRE_PRODUCTION, 1000, plan.budget, available)
        assertEquals(CraftInvestment.IN_HOUSE, mixed.assignments[FilmCraft.EDITING])
        assertEquals(0, mixed.fees[FilmCraft.EDITING])
        assertTrue(mixed.assignments.values.any { it == CraftInvestment.OUTSOURCED || it == CraftInvestment.FREELANCE })
    }
}
