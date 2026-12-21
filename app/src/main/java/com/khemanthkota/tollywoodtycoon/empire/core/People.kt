package com.khemanthkota.tollywoodtycoon.empire

internal val people=Talent::class.java.getResourceAsStream("/cinema/people.tsv")!!.bufferedReader().use{it.readLines()}.associate{ val row=it.split("\t");row.first() to row }
internal fun rank(id:String,g:Genre,policy:Int):Double{
 val v=people.getValue(id)
 val cost=v[1].toInt()/100000.0
 val fit=v[7+g.ordinal].toInt()
 val skill=v[3].toInt()
 return when(policy){
 0-> -cost +fit/1000.0
 1->fit+skill-cost
 2->(skill+fit)/(1+cost)
 else->v[2].toInt()+fit/10.0
 }
}
internal fun buyer(id:String)=people[id]?.get(2)?.toInt()?:0
