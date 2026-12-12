package com.khemanthkota.tollywoodtycoon.empire
import kotlin.math.*
internal object Prices {
 const val rate=0.04
 fun basis(day:Int)=(IndexBook.index(day,rate)*1000000).roundToInt()
 fun cash(base:Int,basis:Int)=if(basis==0)base else (base*basis.toDouble()/1000000).roundToInt()
 fun at(amount:Int,day:Int)=cash(amount,basis(day))
 fun real(amount:Int,day:Int)=amount/IndexBook.index(day,rate)
}
internal fun FilmPlan.lock(v:Int)=Prices.cash(v,pricing)

internal fun newMarketStudio(seed:Int, difficulty:EconomicDifficulty=EconomicDifficulty.STANDARD) =
    newStudioSave(seed,difficulty).copy(marketEconomy=true)

internal fun Save.marketCost(amount:Int,day:Int) = if(marketEconomy) Prices.at(amount,day) else amount
