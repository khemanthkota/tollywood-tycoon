package com.khemanthkota.tollywoodtycoon

object ProducerEconomics {
    data class Reputation(val artistic: Double, val commercial: Double, val financial: Double, val relationships: Double) {
        init { require(listOf(artistic, commercial, financial, relationships).all { it in 0.0..1.0 }) }
    }
    data class Grade(val label: String, val discount: Double)
    fun grade(score: Double): Grade {
        require(score in 0.0..100.0)
        return when {
            score >= 95 -> Grade("A+", .15)
            score >= 85 -> Grade("A", .10)
            score >= 75 -> Grade("B+", .05)
            score >= 60 -> Grade("B", .02)
            score >= 40 -> Grade("C", 0.0)
            score >= 20 -> Grade("D", 0.0)
            else -> Grade("F", 0.0)
        }
    }
    fun talentFee(base: Double, score: Double, negotiation: Double, awardPremium: Double = 0.0): Double {
        require(base >= 0 && negotiation in 0.0..1.0 && awardPremium >= 0)
        val g = grade(score)
        return base * (1 + awardPremium) * (1 + (if (g.label == "D") .10 else 0.0) - g.discount * negotiation)
    }
    fun supplierFee(base: Double, r: Reputation): Double { require(base >= 0); return base * (1 - .15*r.relationships) }
    fun annualRate(base: Double, r: Reputation): Double { require(base >= 0); return base * (1 - .25*r.financial) }
    fun availableCredit(base: Double, debt: Double, r: Reputation): Double {
        require(base >= 0 && debt >= 0)
        return (base * (.5 + r.financial) - debt).coerceAtLeast(0.0)
    }
    fun ottOffer(base: Double, r: Reputation): Double { require(base >= 0); return base * (1 + .10*r.artistic + .15*r.commercial) }
    fun distributionOffer(base: Double, r: Reputation): Double { require(base >= 0); return base * (1 + .05*r.artistic + .15*r.commercial) }
    fun anticipation(r: Reputation) = 1 + .10*r.artistic + .20*r.commercial
}
