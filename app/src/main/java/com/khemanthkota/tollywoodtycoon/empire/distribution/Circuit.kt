package com.khemanthkota.tollywoodtycoon.empire

import kotlin.math.*
import org.json.*
enum class Price(val factor:Double){Affordable(.8),Standard(1.0),Premium(1.2),Blockbuster(1.55)}
enum class Reach(val fraction:Double){Limited(.15),Wide(.55),Maximum(1.0)}
data class Rollout(val opening:Price,val later:Price,val window:Int,val reach:Reach){
 init{require(window==3 || window==7)}
 fun price(age:Int)=if(age<window)opening else later
}
internal object IndexBook{
 fun index(day:Int,rate:Double=.04)=(1+rate).pow(day/365)
 fun money(real:Double,day:Int,rate:Double=.04)=(real*index(day,rate)*100).roundToLong()/100.0
 fun ticket(real:Int,day:Int,rate:Double=Prices.rate) = if (rate == Prices.rate) Prices.at(real,day) else (real*index(day,rate)).roundToInt()
}
data class Picture(val fame:Int,val director:Int,val q:Int,val ads:Int,val runtime:Int,val share:Int=45,val review:Int=q,val overseas:Boolean=false){
 val recognition=(.75*fame+.25*director).coerceIn(0.0,100.0)
 val aware=(.15+.006*recognition+.01*ads).coerceIn(.02,1.0)
 fun suggest()=Rollout(when{recognition>=80->Price.Premium;recognition<30->Price.Affordable;else->Price.Standard},
 if(recognition<30)Price.Affordable else Price.Standard,if(recognition>=70)3 else 7,Reach.entries.first{it.fraction>=aware} )
}
data class Room(val intent:Double=0.0,val total:Int=0,val booked:Int=0,val sales:Int=0,val cap:Int=0)
data class Track(val plan:Rollout,val runtime:Int,val age:Int=0,val rooms:List<Room> = List(12){Room()},val paid:Long=0,val net:Long=0,val review:Int=-1,val batch:Boolean=false,val pid:String=""){
 fun encode()=JSONObject().put("pid",pid).put("o",plan.opening.name).put("l",plan.later.name).put("w",plan.window).put("r",plan.reach.name).put("min",runtime).put("age",age).put("paid",paid).put("net",net).put("review",review).put("batch",batch)
 .put("rooms",JSONArray().apply{rooms.forEach{put(JSONArray(listOf(it.intent,it.total,it.booked,it.sales,it.cap)))}})
 companion object{
 fun decode(j:JSONObject):Track{
 val rooms=j.getJSONArray("rooms")
 return Track(Rollout(Price.valueOf(j.getString("o")),Price.valueOf(j.getString("l")),j.getInt("w"),Reach.valueOf(j.getString("r"))),j.getInt("min"),j.getInt("age"),List(12){
 val v=rooms.getJSONArray(it);Room(v.getDouble(0),v.getInt(1),v.getInt(2),v.getInt(3),v.getInt(4))},j.getLong("paid"),j.getLong("net"),j.optInt("review",-1),j.optBoolean("batch"),j.optString("pid",""))
 }
 }
}
data class Order(val movie:Picture,val track:Track,val pressure:Double=1.0,val promo:Boolean=false,val screenLimit:Int=100,val priceOverride:Price?=null)
internal class DayBook(val before:Track){
 val rooms=before.rooms.toMutableList()
 var sold=0;var screens=0;var shows=0;var capacity=0;var advanced=0
 var gross=0L;var fee=0L;var levy=0L;var theater=0L;var producer=0L;var distributor=0L;var home=0L
 fun next()=before.copy(age=before.age+1,rooms=rooms,paid=before.paid+gross,net=before.net+producer)
}
internal object Circuit{
 val cities=listOf(0,1,2,4)
 fun play(day:Int,free:Int,holiday:Boolean,orders:Map<Int,Order>,held:List<Track> = emptyList(),tax:Int=10,rate:Double=0.0):Map<Int,DayBook>{
 val books=orders.mapValues{DayBook(it.value.track)}
 val dow=(day+3)%7
 for((j,z) in cities.withIndex()){
 val seats=Markets.seats[z];val region=Markets.size[z];val base=Markets.cost[z]
 val affinity=when(z){2->.85;4->.55;else->1.0}
 val available=region*free.coerceIn(0,100)/100
 fun pool(n:Int,i:Int)=when(i){1->n/5;2->n/20;else->n-n/5-n/20}
 for(i in 0..2){
 val h=j*3+i;val pool=pool(region,i)
 val supply=(pool(available,i)-held.sumOf{it.rooms[h].booked}).coerceAtLeast(0)
 val requests=mutableMapOf<Int,Int>()
 val intents=mutableMapOf<Int,Double>()
 val turns=mutableMapOf<Int,Int>()
 val prices=mutableMapOf<Int,Int>()
 val wants=mutableMapOf<Int,Int>()
 for((id,o)in orders){
 val m=o.movie
 if(z==4&&!m.overseas)continue
 val a=o.track.age;val last=o.track.rooms[h]
 val special=(holiday || dow>=4) && z!=1
 val minutes=listOf(780,720,840,840)[j]+(if(special)120 else 0)
 val limit=min(minutes/(m.runtime+25),listOf(5,4,6,6)[j])
 val show=when{a==0->min(4,limit);last.cap<=0->min(3,limit);last.sales>=last.cap*.85->limit;last.sales<last.cap*.25->min(2,limit);else->min(limit,4)}
 val interest=if(a==0)pool*seats*4*m.aware*affinity*affinity else last.intent
 val priceClass=o.priceOverride ?: o.track.plan.price(a)
 val extra=when(i){1->base/4;2->base/2;else->0}
 val regular=base+extra
 val change=when{z==4&&dow==1->-base/2;dow<4&&!holiday&&a>0->-base/6;else->0}
 val real=((regular+change)*priceClass.factor).roundToInt().coerceIn(1,if(z==4)2520 else (base*1.6).toInt())
 val nominal=IndexBook.ticket(real,day,rate)
 val sensitivity=3.2-2*m.recognition/100*(1-a/7.0).coerceAtLeast(0.0)
 val demand=interest*2/(1+(nominal/(regular*IndexBook.index(day,rate))).pow(sensitivity))*o.pressure*(if(o.promo)1.25 else 1.0)
 val wanted=demand.roundToInt().coerceAtLeast(0)
 val ceiling=if(a==0)ceil(pool*o.track.plan.reach.fraction).toInt() else pool
 val request=if(show==0)0 else ceil(wanted/(seats*show*.65)).toInt()
 val viable=(wanted.toLong()*nominal*m.share/(100+tax)/IndexBook.ticket(1000,day,rate)).toInt()
 requests[id]=minOf(viable,request,ceiling,ceil(pool*o.screenLimit/100.0).toInt())
 turns[id]=show;intents[id]=interest;prices[id]=nominal;wants[id]=wanted
 }
 val assignments=LiveDistribution.allocate(requests,supply)
 check(assignments.values.sum()<=supply)
 for((id,n)in assignments){
 val o=orders.getValue(id);val m=o.movie;val t=o.track;val b=books.getValue(id)
 val show=n*turns.getValue(id);val cap=seats*show
 val sold=min(wants.getValue(id),cap)
 val adv=if(t.age==0)(sold*m.recognition/100).toInt() else 0
 check(adv in 0..sold && sold<=cap && n<=requests.getValue(id))
 val g=sold.toLong()*prices.getValue(id)
 val levy=g*tax/(100+tax);val after=g-levy
 val cut=after*m.share/100
 val fee=n.toLong()*IndexBook.ticket(1000,day,rate)
 check(fee<=cut)
 val distribution=after/10
 val venue=after-cut-distribution
 check(venue>=0)
 b.gross+=g;b.sold+=sold;b.capacity+=cap;b.screens+=n;b.shows+=show;b.advanced+=adv
 b.levy+=levy;b.producer+=cut-fee;b.theater+=venue;b.fee+=fee;b.distributor+=distribution
 if(z==0&&i==0&&n>0 && assignments.entries.firstOrNull{it.value>0}?.key==id && held.none{it.rooms[h].booked>0})b.home=venue/n
 val attended=t.rooms[h].total+sold
 val sentiment=(m.q*3+m.review)/4.0
 val remaining=exp(-attended/(pool*seats*4*14.0))
 val intent=(intents.getValue(id)*(.45+.005*sentiment)+sold*(sentiment-75)/100).coerceAtLeast(0.0)*remaining
 b.rooms[h]=Room(intent,attended,n,sold,cap)
 }
 }
 }
 books.values.forEach{check(it.gross==it.producer+it.theater+it.distributor+it.fee+it.levy)}
 return books
 }
}
internal fun Price.nextPrice() = Price.entries[(ordinal+1)%Price.entries.size]
