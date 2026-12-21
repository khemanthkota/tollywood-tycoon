package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TalentRemunerationTest {
    @Test fun ordinarySupportingWorkDoesNotCommandLeadFees() {
        val actor = Talent.PARTHIV_ALAPATI
        val lead = talentRemuneration(actor, TalentCareerStage.ESTABLISHED, 0, 0)
        assertEquals(89, lead.total)
        assertEquals(24, supportingRemuneration(SupportingRole.SUPPORTING, actor, lead, 0).feeLakh)
        assertEquals(29, supportingRemuneration(SupportingRole.ANTAGONIST, actor, lead, 0).feeLakh)
        assertTrue(supportingRemuneration(SupportingRole.CO_LEAD, actor, lead, 0).feeLakh > lead.total / 3)

        val premium = talentRemuneration(actor, TalentCareerStage.ESTABLISHED, 3, actor.fee * 2)
        val starAntagonist = supportingRemuneration(SupportingRole.ANTAGONIST, actor, premium, 3)
        assertTrue(starAntagonist.feeLakh > 30)
        assertTrue(starAntagonist.feeLakh < premium.total)
    }

    @Test fun activeVeteransReceiveComebackQuotesThatRespondToFormAndRivals() {
        val actor = Talent.STAR
        val veteran = talentRemuneration(actor, TalentCareerStage.SENIOR, 0, 0)
        val improved = talentRemuneration(actor, TalentCareerStage.SENIOR, 3, 0)
        val rival = talentRemuneration(actor, TalentCareerStage.SENIOR, 3, 390)
        assertTrue(veteran.comeback)
        assertTrue(veteran.careerFee < actor.fee)
        assertTrue(improved.total > veteran.total)
        assertTrue(rival.rivalPremium > 0)
        assertTrue(rival.total <= actor.fee * 2)
        assertFalse(talentRemuneration(actor, TalentCareerStage.RETIRED, 0, 0).comeback)
    }

    @Test fun comebackQuoteIsAnAcceptedSignedAmountInTheProductionInvoice() {
        val actor = Talent.STAR
        val quote = talentRemuneration(actor, TalentCareerStage.SENIOR, 0, 0)
        val plan = FilmPlan("Return", Genre.DRAMA, actor, Director.DEBUT, 500,
            leadPremiumLakh = quote.total - actor.fee, itemizedBudget = true)
        val production = Production(plan, false, 42)
        val (updated, film) = EmpireEngine.finish(Career(), production)
        assertEquals(quote.total, film.performance?.costItems?.get("Lead actor · ${actor.displayName}"))
        assertEquals(plan.minimumCost, film.cost)
        assertEquals(Career().cash + film.profit, updated.cash)
    }
}
