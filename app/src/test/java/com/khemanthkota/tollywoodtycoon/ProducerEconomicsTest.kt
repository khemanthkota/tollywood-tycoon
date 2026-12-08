package com.khemanthkota.tollywoodtycoon
import org.junit.Test
import org.junit.Assert.*

class ProducerEconomicsTest {
    private val elite = ProducerEconomics.Reputation(1.0,1.0,1.0,1.0)
    @Test fun gradeBoundaries() {
        listOf(0.0 to "F",20.0 to "D",40.0 to "C",60.0 to "B",75.0 to "B+",85.0 to "A",95.0 to "A+").forEach {
            assertEquals(it.second,ProducerEconomics.grade(it.first).label)
        }
    }
    @Test fun negotiatedFee() {
        assertEquals(85.0,ProducerEconomics.talentFee(100.0,95.0,1.0),1e-9)
        assertEquals(100.0,ProducerEconomics.talentFee(100.0,95.0,0.0),1e-9)
    }
    @Test fun financing() {
        assertEquals(.09,ProducerEconomics.annualRate(.12,elite),1e-9)
        assertEquals(0.0,ProducerEconomics.availableCredit(100.0,160.0,elite),1e-9)
    }
    @Test fun commercialBenefits() {
        assertEquals(125.0,ProducerEconomics.ottOffer(100.0,elite),1e-9)
        assertEquals(120.0,ProducerEconomics.distributionOffer(100.0,elite),1e-9)
        assertEquals(85.0,ProducerEconomics.supplierFee(100.0,elite),1e-9)
    }
}
