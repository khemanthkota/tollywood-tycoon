package com.khemanthkota.tollywoodtycoon.empire
import kotlin.math.*
object Prices {
 const val rate=0.04
 fun basis(day:Int)=(IndexBook.index(day,rate)*1000000).roundToInt()
 fun cash(base:Int,basis:Int)=if(basis==0)base else (base*basis.toDouble()/1000000).roundToInt()
 fun at(amount:Int,day:Int)=cash(amount,basis(day))
 fun real(amount:Int,day:Int)=amount/IndexBook.index(day,rate)
}
