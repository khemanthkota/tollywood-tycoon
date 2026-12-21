package com.khemanthkota.tollywoodtycoon.empire
import kotlin.math.*
class Sales{
 val cash=LongArray(28);val sold=IntArray(28);val cap=IntArray(28);val screens=IntArray(28)
 val adv=IntArray(28);val hire=LongArray(28);val shows=IntArray(28)
 var dates=0;var fees=0L
 val total get()=cash.sum()
 val paid get()=sold.sum()
}
internal object Markets{
 val size=intArrayOf(30,120,350,3000,500)
 val seats=intArrayOf(150,180,200,190,170)
 val cost=intArrayOf(120,150,190,240,1008)
}
