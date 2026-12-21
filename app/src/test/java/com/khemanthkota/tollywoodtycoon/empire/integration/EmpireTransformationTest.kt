package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class EmpireTransformationTest {
    @Test fun relatedCraftsExplainTheirDifferentJobs() {
        val explanations = FilmCraft.entries.map { it.jobExplanation() }
        assertEquals(29, explanations.distinct().size)
        assertTrue(explanations.none { it.isBlank() })
        assertNotEquals(FilmCraft.CINEMATOGRAPHY.jobExplanation(), FilmCraft.CAMERA_OPERATIONS.jobExplanation())
        assertNotEquals(FilmCraft.MUSIC.jobExplanation(), FilmCraft.SINGING.jobExplanation())
    }

    @Test fun guidancePointsToTheMissingCrewBeforeProduction() {
        val guide = DraftGuidance.from(true, true, true, true, true, 8, 29, false)
        assertEquals(5, guide.completed)
        assertEquals(DraftStep.CREW, guide.next)
        assertTrue(guide.message.contains("8 of 29"))
        assertEquals(DraftStep.START, DraftGuidance.from(true, true, true, true, true, 0, 29, true).next)
    }

    @Test fun revenuePreviewUsesTheaterShareAndLeavesTheCareerUnchanged() {
        val state = Save()
        val film = Production(FilmPlan("Preview", Genre.DRAMA, Talent.NEWCOMER, Director.DEBUT, 300), false, 9)
        val preview = state.previewTheatricalRevenue(film, emptyMap(), 90)
        assertTrue(preview.low >= 0 && preview.high > preview.low)
        assertEquals(preview, state.previewTheatricalRevenue(film.copy(seed = 777), emptyMap(), 90))
        assertEquals(preview.low - 477L, preview.profitRange(477).first)
        assertEquals(0, state.career.completed)
        assertTrue(state.history.isEmpty())
    }

    @Test fun recordedBoxOfficeContainsOnlyCollectedDaysAndSurvivesReload() {
        val film = FilmResult("Daily", 65, 400, 0, 200, 220, 0, actualReleaseDay = 30)
        val opening = ExhibitionRun.open(film)
        val next = opening.exhibition!!.collect(opening, 31)
        assertEquals(2, next.exhibition!!.recordedDailyGross.size)
        assertEquals(next.gross, next.exhibition!!.recordedDailyGross.sum())
        assertEquals(next, next.exhibition!!.collect(next, 31))
        assertEquals(next.exhibition, ExhibitionRun.decode(next.exhibition!!.encode()))
    }

    @Test fun rentalTermsTransferOnePaymentAndRejectAnOverlappingBooking() {
        val camera = StudioAsset("test-camera", "digital4k", "player", 60)
        val assets = AssetEconomy(listOf(camera), mapOf("player" to 42, "Rival" to 200))
        val short = assets.rentalQuote(camera, 9, 10)!!
        val standard = assets.rentalQuote(camera, 9, 30)!!
        assertEquals(2, short.fee)
        assertEquals(6, standard.fee)
        val booked = assets.rent(camera.id, standard.renter, 9, standard.days, standard.fee)
        assertEquals(48, booked.balances["player"])
        assertEquals(194, booked.balances["Rival"])
        assertNull(booked.rentalQuote(booked.assets.single(), 20, 10))
        assertThrows(IllegalArgumentException::class.java) { booked.rent(camera.id, standard.renter, 20, 10, 2) }
        assertNotNull(booked.releaseBookings(39).rentalQuote(booked.releaseBookings(39).assets.single(), 39, 10))
    }

    @Test fun automaticRentalProtectsProductionAndSettlesOnlyOnce() {
        val camera = StudioAsset("camera", "digital4k", "player", 60)
        val economy = AssetEconomy(listOf(camera), mapOf("player" to 42, "Rival" to 200))
        val offers = listOf(
            AutomaticRentalOffer("camera", "Rival", 30, 12),
            AutomaticRentalOffer("camera", "Rival", 10, 6),
            AutomaticRentalOffer("camera", "Rival", 5, 3)
        )
        val reservations = mapOf("camera" to 19)
        val booked = economy.autoRentIdle("player", 9, offers, reservations)
        assertEquals(19, booked.assets.single().bookedUntil)
        assertEquals(48, booked.balances["player"])
        assertEquals(194, booked.balances["Rival"])
        assertEquals(booked, booked.autoRentIdle("player", 9, offers, reservations))
        assertEquals(economy, economy.autoRentIdle("player", 9, offers, emptyMap()))
        assertEquals(economy, economy.autoRentIdle("player", 9, offers, reservations, setOf("camera")))
        assertEquals(economy, economy.copy(balances = mapOf("player" to 42, "Rival" to 0))
            .autoRentIdle("player", 9, offers, reservations).copy(balances = economy.balances))
    }

    @Test fun automaticRentalOptOutAndProductionStartProtection() {
        val camera = StudioAsset("camera", "digital4k", "player", 60, autoRental = false)
        val economy = AssetEconomy(listOf(camera), mapOf("player" to 42, "Rival" to 200))
        assertEquals(economy, economy.autoRentIdle("player", 9,
            listOf(AutomaticRentalOffer("camera", "Rival", 10, 6)), mapOf("camera" to 19)))
        val booked = camera.copy(renter = "Rival", bookedUntil = 19)
        assertEquals(19, Save(owned = listOf(booked), gameDay = 9).rentalBlockedUntil())
        assertNull(Save(owned = listOf(booked), gameDay = 19).rentalBlockedUntil())
    }

    @Test fun loanRecoveryPreservesCashPrincipalAndArrears() {
        val original = FinanceLedger(25, listOf(StudioLoan("bank", 120, 120, 1000, 12)), 4)
        val revised = requireNotNull(original.restructure("bank", 12))
        assertEquals(original.cash, revised.cash)
        assertEquals(original.overdue, revised.overdue)
        assertEquals(120, revised.loans.single().outstanding)
        assertEquals(24, revised.loans.single().monthsRemaining)
        assertEquals(1200, revised.loans.single().annualRateBps)
        assertTrue(revised.nextPaymentDue() < original.nextPaymentDue())
        assertNull(original.restructure("missing", 12))
        assertNull(original.restructure("bank", 3))
        assertNull(original.copy(loans = listOf(original.loans.single().copy(monthsRemaining = 59))).restructure("bank", 6))
        var settled = revised.copy(cash = 1000)
        repeat(24) { settled = settled.month() }
        assertTrue(settled.loans.isEmpty())
        assertEquals(0, settled.overdue)
        assertTrue(settled.cash < 876)
    }

    @Test fun recoveryAuctionSettlesDebtAndProtectsCommittedAssets() {
        val asset = StudioAsset("camera", "digital4k", "player", 100, debt = 30)
        val economy = AssetEconomy(listOf(asset), mapOf("player" to 10, "Rival" to 500))
        val bidders = mapOf("Rival" to AssetEligibility(0, emptySet()))
        val industry = IndustryTechnology(2026, setOf("digital4k"))
        val result = requireNotNull(economy.recoveryAuction("camera", "player", 10, bidders, industry, emptySet(), 42))
        val sold = result.assets.single()
        assertEquals("Rival", sold.owner)
        assertEquals(0, sold.debt)
        assertTrue(sold.value in 55..85)
        assertEquals(10 + sold.value - 30, result.balances.getValue("player"))
        assertEquals(500 - sold.value, result.balances.getValue("Rival"))
        assertNull(economy.recoveryAuction("camera", "player", 10, bidders, industry, setOf("camera"), 42))
        assertNull(economy.copy(assets = listOf(asset.copy(renter = "Rival", bookedUntil = 20)))
            .recoveryAuction("camera", "player", 10, bidders, industry, emptySet(), 42))
        assertNull(economy.copy(balances = mapOf("player" to 10, "Rival" to 100))
            .recoveryAuction("camera", "player", 10, bidders, industry, emptySet(), 42))
        assertNull(result.recoveryAuction("camera", "player", 10, bidders, industry, emptySet(), 42))
    }
}
