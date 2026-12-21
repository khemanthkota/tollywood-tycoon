package com.khemanthkota.tollywoodtycoon.empire

internal fun FilmPlan.lock(v:Int)=Prices.cash(v,pricing)

internal fun newMarketStudio(seed:Int, difficulty:EconomicDifficulty=EconomicDifficulty.STANDARD) =
    newStudioSave(seed,difficulty).copy(marketEconomy=true)

internal fun Save.marketCost(amount:Int,day:Int) = if(marketEconomy) Prices.at(amount,day) else amount
