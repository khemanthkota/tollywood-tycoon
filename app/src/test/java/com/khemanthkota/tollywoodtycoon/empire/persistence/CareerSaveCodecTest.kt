package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject
import org.json.JSONArray

import org.junit.Assert.*
import org.junit.Test

class CareerSaveCodecTest {
    @Test fun versionOneLegacySaveKeepsDefaultsAndBalances() {
        val raw = """{"version":1,"cash":600,"completed":2,"credibility":50,"audience":20,"seed":42,"history":[]}"""
        val decoded = CareerSaveCodec.decode(raw)
        assertEquals(600, decoded.save.career.cash)
        assertEquals(2, decoded.save.career.completed)
        assertEquals(EconomicDifficulty.STANDARD, decoded.save.career.difficulty)
        assertEquals(60, decoded.save.gameDay)
        assertEquals(42, decoded.save.rosterSeed)
        assertFalse(decoded.save.requiresOwnedCrew)
        assertFalse(decoded.save.marketEconomy)
        assertTrue(decoded.save.craftAssets.levels.isEmpty())
        assertEquals(CashJournal(), decoded.journal)
    }

    @Test fun activeAndParkedProductionsAndCashJournalRoundTrip() {
        fun production(title: String) = Production(FilmPlan(title, Genre.ACTION, Talent.NEWCOMER,
            Director.DEBUT, 200), false, 17, craftFees = mapOf(FilmCraft.EDITING to 12),
            craftSuppliers = mapOf(FilmCraft.EDITING to "Saved editors"))
        val offer = RightsOffer("StreamVista", RightsCategory.OTT, 80, theatricalWindowDays = 56)
        val negotiation = RightsNegotiation(offer, 1, expiresDay = 140)
        val state = Save(career = Career(cash = 900, seed = 42), pending = production("Active"),
            stage = 3, gameDay = 100, releaseDay = 110, stageReadyDay = 100, ottDeal = offer,
            slots = ProductionSlots(listOf(ProductionSlot("B", production("Parked"), stage = 2,
                releaseDay = 160, ottOffers = listOf(negotiation))), "B"),
            streamingPayments = listOf(StreamingPayment("Earlier film", "StreamVista", 120, 30)),
            studioIdentity = StudioIdentity("Blue Studio"), rosterSeed = 99)
        val journal = CashJournal().record(100, 1000, 900, listOf("Equipment" to -100L), "Purchase")
        val encoded = CareerSaveCodec.encode(state, journal)
        assertEquals(1, JSONObject(encoded).getInt("version"))
        val restored = CareerSaveCodec.decode(encoded)
        assertEquals(state.pending, restored.save.pending)
        assertEquals(state.slots, restored.save.slots)
        assertEquals(state.career.cash, restored.save.career.cash)
        assertEquals(state.ottDeal, restored.save.ottDeal)
        assertEquals(state.streamingPayments, restored.save.streamingPayments)
        assertEquals(state.studioIdentity, restored.save.studioIdentity)
        assertEquals(state.rosterSeed, restored.save.rosterSeed)
        assertEquals(state.releaseDay, restored.save.releaseDay)
        assertEquals(journal, restored.journal)
    }

    @Test(expected = IllegalArgumentException::class)
    fun unsupportedVersionIsNotSilentlyOverwritten() {
        CareerSaveCodec.decode("""{"version":2}""")
    }
}
