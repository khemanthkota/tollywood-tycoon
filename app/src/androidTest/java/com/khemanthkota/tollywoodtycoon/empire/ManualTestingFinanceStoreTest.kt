package com.khemanthkota.tollywoodtycoon.empire

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ManualTestingFinanceStoreTest {
    @Test fun daySettlementPostsOnlyOnceAcrossRetryAndConcurrentReload() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val slot = "finance-clock-replay"
        val prefs = empireCareerPreferences(context, slot)
        try {
            val first = CareerStore(context, slot)
            assertTrue(first.write(Save(career = Career(cash = 1000, seed = 42), gameDay = 30,
                streamingPayments = listOf(StreamingPayment("Film", "Network", 31, 80)))))
            val before = first.load()
            val concurrent = CareerStore(context, slot)
            val stale = concurrent.load()
            val day = checkNotNull(before.settleStudioDay(31))
            val duplicate = checkNotNull(stale.settleStudioDay(31))
            assertTrue(first.writeFinancialTransition(before, day.save, day.cashMovements))
            assertFalse(first.writeFinancialTransition(before, day.save, day.cashMovements))
            assertFalse(concurrent.writeFinancialTransition(stale, duplicate.save, duplicate.cashMovements))

            val reloaded = CareerStore(context, slot)
            val saved = reloaded.load()
            assertEquals(1080, saved.career.cash)
            assertTrue(saved.streamingPayments.isEmpty())
            assertNull(saved.settleStudioDay(31))
            assertEquals(listOf(CashMovement(31, "Streaming payments collected", 80)), reloaded.journal.movements)
        } finally {
            prefs.edit().remove("career").commit()
        }
    }

    @Test fun lockedCraftFeesAndSuppliersSurviveAndroidJsonRoundTrip() {
        val fees = mapOf(FilmCraft.DIRECTION to 17)
        val suppliers = mapOf(FilmCraft.DIRECTION to "Jubilee Technical Services")
        assertEquals(fees, CraftQuotePersistence.decode(CraftQuotePersistence.encode(fees)))
        assertEquals(suppliers, CraftQuotePersistence.decodeSuppliers(CraftQuotePersistence.encodeSuppliers(suppliers)))
        assertTrue(CraftQuotePersistence.decode(null).isEmpty())
        assertEquals(fees, CraftQuotePersistence.decode(
            JSONObject().put("DIRECTION", 17).put("WRITING", -1).put("UNKNOWN", 5)))
    }

    @Test fun olderPendingSaveKeepsIncludedCraftFreeAndDoesNotOfferTheSameBridgeTwice() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val slot = "finance-reload-regression"
        val prefs = empireCareerPreferences(context, slot)
        try {
            val plan = FilmPlan("Release", Genre.ROMANCE, Talent.NEWCOMER, Director.DEBUT, 250,
                otherLead = Talent.SRAVYA_GUMMADI)
            val movie = Production(plan, false, 42, craftFees = mapOf(FilmCraft.EDITING to 17))
            val store = CareerStore(context, slot)
            assertTrue(store.write(Save(
                career = Career(cash = plan.chargeableBase - 20, credibility = 50, seed = 42),
                pending = movie, stage = 3, gameDay = 31, releaseDay = 31,
                crafts = mapOf(FilmCraft.EDITING to CraftInvestment.IN_HOUSE),
            )))
            val older = JSONObject(prefs.getString("career", null)!!)
            listOf("cashJournal", "loans", "overdue", "businessArrears", "craftStaff", "stageReadyDay").forEach { older.remove(it) }
            older.getJSONObject("pending").remove("itemizedBudget")
            assertTrue(prefs.edit().putString("career", older.toString()).commit())

            val reloadedStore = CareerStore(context, slot)
            val reloaded = reloadedStore.load()
            assertEquals(20L, reloaded.productionFundingGap())
            assertFalse(requireNotNull(reloaded.pending).plan.itemizedBudget)
            assertEquals(plan.budget.toLong(), reloaded.activeCommitment())
            val loan = requireNotNull(reloaded.bridgeLoan("bridge"))
            assertTrue(reloadedStore.write(reloaded.copy(career = reloaded.career.copy(cash = loan.cash),
                loans = loan.loans), reason = "Production bridge loan"))

            val reopenedStore = CareerStore(context, slot)
            val funded = reopenedStore.load()
            assertEquals(0L, funded.productionFundingGap())
            assertEquals(20, funded.loans.single().outstanding)
            assertEquals(20L, reopenedStore.journal.movements.sumOf { it.amount })
            assertNull(funded.bridgeLoan("another loan"))
        } finally {
            prefs.edit().remove("career").commit()
        }
    }

    @Test fun journalAndReleaseMetricsRoundTripWithCareer() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("cinema_empire_v1", 0)
        val original = prefs.getString("career", null)
        try {
            val store = CareerStore(context)
            val base = Save(career = Career(cash = 950), gameDay = 8)
            assertTrue(store.write(base))
            val plan = FilmPlan("Release", Genre.DRAMA, Talent.NEWCOMER, Director.DEBUT, 200)
            val production = Production(plan, false, 17)
            val (career, film) = EmpireEngine.finish(base.career, production)
            assertTrue(store.write(base.copy(career = career, history = listOf(film)), reason = "Release"))
            val reopened = CareerStore(context)
            assertEquals(film, reopened.load().history.single())
            assertEquals(store.journal, reopened.journal)
            assertEquals(career.cash.toLong() - 1_000L, reopened.journal.movements.sumOf { it.amount })
        } finally {
            val editor = prefs.edit()
            if (original == null) editor.remove("career") else editor.putString("career", original)
            editor.commit()
        }
    }
}
