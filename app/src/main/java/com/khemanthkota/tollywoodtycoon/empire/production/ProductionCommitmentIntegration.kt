package com.khemanthkota.tollywoodtycoon.empire

internal fun Production.commitment(id: String, crafts: Map<FilmCraft, CraftInvestment>, response: Response?) =
    ProductionCommitment(
        id, plan.chargeableBase,
        crewCost(crafts) + eventLedger.totalCost,
        crisisReserve(response)
    )

