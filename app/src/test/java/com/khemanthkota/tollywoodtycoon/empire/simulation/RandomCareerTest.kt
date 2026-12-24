package com.khemanthkota.tollywoodtycoon.empire

import java.util.concurrent.Callable
import java.util.concurrent.Executors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random
private class Stop(m:String):RuntimeException(m)
/** Styles: 0 mixed, 1 careless and cheap, 2 expanding with several films at once, 3 follows the forecast shown on screen. */
private class RandomCareer(val seed:Int,val diff:EconomicDifficulty,val style:Int,val years:Int){
 val r=Random(seed*31+style); fun fresh(x:Int)=newMarketStudio(x,diff).let{it.copy(career=it.career.copy(genreHits=Genre.entries.associateWith{g->it.career.genreHits[g]?:0}))}; var s=fresh(seed); var journal=CashJournal(); val log=ArrayDeque<String>()
 var n=0; var films=0; var rejected=0; var loansTaken=0; var bankrupt=0; var lastProgress=0; var softStart=-1; var softMax=0; val notes=HashMap<String,Int>()
 fun note(k:String){notes.merge(k,1,Int::plus)}
 fun say(t:String){log.addLast("d${s.gameDay} $t");if(log.size>14)log.removeFirst()}
 fun set(x:Save,why:String,known:List<Pair<String,Long>>?=null){ if(known!=null&&x.career.cash.toLong()-s.career.cash!=known.sumOf{it.second})throw Stop("cash mismatch in $why: ${x.career.cash-s.career.cash} vs ${known}")
  val first=if(s.requiresOwnedCrew)EconomicDifficulty.STANDARD.newStudioCash else 0; journal=journal.record(x.gameDay,s.career.cash,x.career.cash,known?:emptyList(),why); s=x; say(why) }
 fun spend():Long{val z=s.productionReserves();return z.cash.toLong()-z.payroll-s.activeCommitment()}
 fun ev(q:ProductionEvent,ok:List<EventChoice>)=if(style==3)ok.maxBy{it.quality*4-it.cost} else ok.random(r)
 fun p(x:Int)=r.nextInt(100)<x
 fun roundTrip(){val t0=System.nanoTime();val raw=CareerSaveCodec.encode(s,journal);val ms=(System.nanoTime()-t0)/1000000;maxKb=maxOf(maxKb,raw.length/1024);if(s.gameDay>8000)encMs+=ms;encN++;val b=CareerSaveCodec.decode(raw);deep(s,b.save,"save",0)?.let{throw Stop("save changes on reload: $it")}
  if(b.journal!=journal)throw Stop("journal changes on reload")}
 val prem=listOf("A family fights over a village house","Aliens attack a wedding","A detective hides a secret","ఒక ఊరి కథ","A singer travels by train to a festival","War in an ancient kingdom with dragons and an army","Two friends open a cafe",".")
 fun draft():Boolean{
  val g=s.generationalRoster(); val cast=g.performers.filter{s.talentRoster.isAvailable(it,s.career.completed)&&s.slots.bookedProduction(it)==null}
  fun <T> pick(l:List<T>,fee:(T)->Int):T?=if(l.isEmpty())null else if(style==1||p(40))l.sortedBy(fee).take(4).random(r) else l.random(r)
  val a=pick(cast.filter{it.role==LeadRole.ACTOR}){it.fee}; val b=pick(cast.filter{it.role==LeadRole.ACTRESS}){it.fee}
  val d=pick(g.directors.filter{it.requiredFilms<=s.career.completed&&s.slots.bookedProduction(it)==null}){it.fee}
  if(a==null||b==null||d==null){note("no lead/director available");return false}
  var script:StoryScript?=null
  if(p(35)){val o=s.storyLibrary.owned.filter{s.activeAdaptation(it)==null}; script=o.randomOrNull(r)?:run{val c=StoryMarketplace.slate(s.gameDay).filter{it !in s.storyLibrary.owned}.minByOrNull{it.fee};c?.let{k->s.acquireStory(k,spend())?.let{set(it,"buy story ${k.name}");k}}}}
  val genre=script?.genre?:Genre.entries.random(r); val premise=if(script==null)prem.random(r) else null
  val sec=StoryGenre.entries.shuffled(r).take(r.nextInt(3)); val hybrid=try{genrePlan(StoryGenre.valueOf(genre.name),sec.filter{it.name!=genre.name},s.career.completed,ProductionScale.entries.random(r))}catch(e:IllegalArgumentException){genrePlan(StoryGenre.valueOf(genre.name),emptyList(),s.career.completed,ProductionScale.entries.first())}
  val brief=premise?.let{OriginalStoryPlanner.generate(it,genre,if(p(50))null else StoryProductionScope.entries.random(r),hybrid.originalStoryFeatures())}
  val ctl=DirectorCreativeControl.entries.random(r); val used=mutableSetOf(a,b)
  val sup=SupportingRole.entries.filter{p(30)&&supportingCharacter(it,genre,script,brief)!=null}.mapNotNull{role->cast.filter{it !in used&&g.canCastSupporting(role,it)}.let{pick(it){t->t.fee}}?.let{used.add(it);s.quoteSupportingCast(role,it)}}
  val lq=s.leadRemuneration(a);val aq=s.leadRemuneration(b)
  var plan=FilmPlan("Film ${++n}",genre,a,d,0,hybrid,ctl,sup,p(20),leadPremiumLakh=lq.total-a.fee,otherLead=b,otherLeadPremiumLakh=aq.total-b.fee,itemizedBudget=true,indexTerms=true,studioSaving=s.studioSaving,studioRebate=s.studioRebate,pricing=Prices.basis(s.gameDay)).scoped(script,brief)
  plan=plan.copy(budget=plan.minimumCost)
  val prod=Production(plan,false,s.career.seed,script=script,originalPremise=premise,originalBrief=brief); val z=s.productionReserves()
  val fund=productionFundsAvailable(z.cash,plan.chargeableBase,z.payroll,contingency=Response.entries.minOf{it.cost}); if(fund<0){rejected++;return false}
  val m=s.resourceMarket(prod); val crew=CraftSourcingPlan(emptyMap()).autoPlan(CraftStage.PRE_PRODUCTION,fund,Int.MAX_VALUE,m)
  if(FilmCraft.entries.any{it !in crew.assignments}){rejected++;return false}
  plan=plan.copy(budget=(plan.chargeableBase+crew.cost+Response.entries.minOf{it.cost}).toInt().coerceAtLeast(plan.minimumCost))
  val end=s.gameDay+(script?.detail?.days?.sum()?:brief?.days?.sum()?:ProductionEventSchedule.baseDuration)+ctl.preproductionDaysAdjustment
  val g2=s.greenlight(plan,script,premise,end,crew,brief); if(g2==null){note("greenlight refused although screen allows it");rejected++;return false}
  if(s.slots.movies.isNotEmpty())note(if(s.slots.movies.any{it.production.seed==g2.pending!!.seed})"second film has SAME luck seed" else "second film has own seed")
  if(softStart>=0||p(20)){if(s.cannotStartAnyFilm())note("panel shown although a film was possible")}
  set(g2,"greenlight ${plan.title} $genre script=$script"); lastProgress=s.gameDay; return true }
 fun plan1():(()->Boolean)?{ var value=0.0
  val g=s.generationalRoster(); val cast=g.performers.filter{s.talentRoster.isAvailable(it,s.career.completed)&&s.slots.bookedProduction(it)==null}
  fun <T> pick(l:List<T>,fee:(T)->Int):T?=if(l.isEmpty())null else if(style==1||p(40))l.sortedBy(fee).take(4).random(r) else l.random(r)
  val a=pick(cast.filter{it.role==LeadRole.ACTOR}){it.fee}; val b=pick(cast.filter{it.role==LeadRole.ACTRESS}){it.fee}
  val d=pick(g.directors.filter{it.requiredFilms<=s.career.completed&&s.slots.bookedProduction(it)==null}){it.fee}
  if(a==null||b==null||d==null){note("no lead/director available");return null}
  var script:StoryScript?=null
  if(p(35)&&style!=3){val o=s.storyLibrary.owned.filter{s.activeAdaptation(it)==null}; script=o.randomOrNull(r)?:run{val c=StoryMarketplace.slate(s.gameDay).filter{it !in s.storyLibrary.owned}.minByOrNull{it.fee};c?.let{k->s.acquireStory(k,spend())?.let{set(it,"buy story ${k.name}");k}}}}
  val genre=script?.genre?:Genre.entries.random(r); val premise=if(script==null)prem.random(r) else null
  val sec=StoryGenre.entries.shuffled(r).take(r.nextInt(3)); val hybrid=try{genrePlan(StoryGenre.valueOf(genre.name),sec.filter{it.name!=genre.name},s.career.completed,ProductionScale.entries.random(r))}catch(e:IllegalArgumentException){genrePlan(StoryGenre.valueOf(genre.name),emptyList(),s.career.completed,ProductionScale.entries.first())}
  val brief=premise?.let{OriginalStoryPlanner.generate(it,genre,if(p(50))null else StoryProductionScope.entries.random(r),hybrid.originalStoryFeatures())}
  val ctl=DirectorCreativeControl.entries.random(r); val used=mutableSetOf(a,b)
  val sup=SupportingRole.entries.filter{p(30)&&supportingCharacter(it,genre,script,brief)!=null}.mapNotNull{role->cast.filter{it !in used&&g.canCastSupporting(role,it)}.let{pick(it){t->t.fee}}?.let{used.add(it);s.quoteSupportingCast(role,it)}}
  val lq=s.leadRemuneration(a);val aq=s.leadRemuneration(b)
  var plan=FilmPlan("Film ${++n}",genre,a,d,0,hybrid,ctl,sup,p(20),leadPremiumLakh=lq.total-a.fee,otherLead=b,otherLeadPremiumLakh=aq.total-b.fee,itemizedBudget=true,indexTerms=true,studioSaving=s.studioSaving,studioRebate=s.studioRebate,pricing=Prices.basis(s.gameDay)).scoped(script,brief)
  plan=plan.copy(budget=plan.minimumCost)
  val prod=Production(plan,false,s.career.seed,script=script,originalPremise=premise,originalBrief=brief); val z=s.productionReserves()
  val fund=productionFundsAvailable(z.cash,plan.chargeableBase,z.payroll,contingency=Response.entries.minOf{it.cost}); if(fund<0){rejected++;return null}
  val m=s.resourceMarket(prod); val crew=CraftSourcingPlan(emptyMap()).autoPlan(CraftStage.PRE_PRODUCTION,fund,Int.MAX_VALUE,m)
  if(FilmCraft.entries.any{it !in crew.assignments}){rejected++;return null}
  plan=plan.copy(budget=(plan.chargeableBase+crew.cost+Response.entries.minOf{it.cost}).toInt().coerceAtLeast(plan.minimumCost))
  val end=s.gameDay+(script?.detail?.days?.sum()?:brief?.days?.sum()?:ProductionEventSchedule.baseDuration)+ctl.preproductionDaysAdjustment
  val total=plan.chargeableBase.toLong()+crew.cost
  val fc=s.previewTheatricalRevenue(prod.copy(plan=plan,craftFees=crew.fees),crew.assignments,end)
  best=Forecast(fc,total); val sc=script
  return plan2@{   val g2=s.greenlight(plan,script,premise,end,crew,brief); if(g2==null){note("greenlight refused although screen allows it");rejected++;return@plan2 false}
  if(s.slots.movies.isNotEmpty())note(if(s.slots.movies.any{it.production.seed==g2.pending!!.seed})"second film has SAME luck seed" else "second film has own seed")
  if(softStart>=0||p(20)){if(s.cannotStartAnyFilm())note("panel shown although a film was possible")}
  set(g2,"greenlight ${plan.title} $genre script=$script"); lastProgress=s.gameDay; true } }
 var best:Forecast?=null
 fun smart():Boolean{var top:Pair<Double,()->Boolean>?=null;repeat(30){best=null;val c=plan1();val f=best;if(c!=null&&f!=null){val v=f.margin();if(top==null||v>top!!.first)top=v to c}};val t=top?:return false;if(t.first<=0&&s.gameDay-lastProgress<30)return false;return t.second()}
 fun park(){val c=s.pending!!;set(s.copy(slots=ProductionSlots(s.slots.movies+ProductionSlot("p$n-${s.gameDay}",c,s.stage,s.response,s.crafts,s.releaseDay,s.stageReadyDay,s.ottDeal,s.ottOffers)),pending=null,stage=0,response=null,crafts=emptyMap(),releaseDay=null,ottDeal=null,ottOffers=emptyList()),"park")}
 fun resume(){val x=s.slots.movies.random(r);val rest=s.slots.movies-x;val c=s.pending;val pk=if(c==null)rest else rest+ProductionSlot("q$n-${s.gameDay}",c,s.stage,s.response,s.crafts,s.releaseDay,s.stageReadyDay,s.ottDeal,s.ottOffers)
  set(s.copy(slots=ProductionSlots(pk),pending=x.production,stage=x.stage,response=x.response,crafts=x.crafts,releaseDay=x.releaseDay,stageReadyDay=x.stageReadyDay,ottDeal=x.ottDeal,ottOffers=x.ottOffers),"resume ${x.production.plan.title}");lastProgress=s.gameDay}
 fun bridge(extra:Long):Boolean{val l=s.bridgeLoan("b${s.gameDay}-$loansTaken",extra)?:return false;loansTaken++;set(s.copy(career=s.career.copy(cash=l.cash),loans=l.loans),"bridge loan");return true}
 fun raise():Boolean{ // recovery options: craft assets, theaters
  for(role in FilmCraft.entries)for(k in CraftAssetKind.entries)s.sellCraftAsset(role,k)?.let{set(it,"sell craft");return true}
  s.theaters.firstOrNull()?.let{t->set(s.copy(theaters=s.theaters-t,career=s.career.copy(cash=s.career.cash+s.marketCost(StudioEvents.resale(t),s.gameDay))),"sell theater");return true}
  return false}
 fun restart(why:String){bankrupt++;note("closed studio: $why");val g=s.gameDay;s=fresh(r.nextInt());journal=CashJournal();offset+=g;lastProgress=0;softStart=-1}
 var offset=0;var maxKb=0;var encMs=0L;var encN=0
 fun work(){ var guard=0
  while(true){ if(++guard>60)throw Stop("no progress in one day")
   val f=s.pending?:return
   val due=f.eventLedger.pendingId?.let(EmpireEventCatalog::find)?:ProductionEventSchedule.due(s.stage,f,s.gameDay,s.stageReadyDay,s.releaseDay)
   if(due!=null){ if(f.eventLedger.pendingId==null)s=s.copy(pending=f.copy(eventLedger=f.eventLedger.queue(due)))
    val q=due.quotedFor(f.plan); val z=s.productionReserves(); val sp=z.cash.toLong()-z.payroll-s.activeCommitment(); val dc=(s.career.cash.toLong()-s.activeCommitment()-z.parkedFilms).coerceIn(0,Int.MAX_VALUE.toLong()).toInt()
    val av=maxOf(sp,minOf(q.choices.minOf{it.cost},dc).toLong()).coerceIn(0,Int.MAX_VALUE.toLong()).toInt(); val ok=q.choices.filter{it.cost<=av}
    if(ok.isEmpty()){ if(bridge(q.choices.minOf{it.cost}.toLong())||raise())continue; restart("incident could not be paid");return}
    val before=s.career.cash;val c=ev(q,ok);s=s.resolveProductionEvent(q,c,av);say("event ${q.id}/${c.id}");if(s.career.cash!=before)throw Stop("event moved cash");continue}
   if(s.stage==3&&s.releaseDay==null){val e=maxOf(s.gameDay,s.stageReadyDay);set(OttValuation.reprice(s.copy(releaseDay=e+r.nextInt(if(p(20))120 else 20))),"book release");if(p(60)){val o=OttValuation.openOffers(s);s=s.copy(ottOffers=o);o.filter{it.isOpenOn(s.gameDay)}.randomOrNull(r)?.let{s=s.copy(ottDeal=it.offer)}};continue}
   if(s.blockedCrewRoles().isNotEmpty()&&s.gameDay>=s.stageReadyDay){note("crew role blocked");val z=s.productionReserves();val m=s.resourceMarket(f);val lim=productionFundsAvailable(z.cash,f.plan.chargeableBase,z.payroll,f.eventLedger.totalCost,f.crisisReserve(s.response));var pl=f.sourcingPlan(s.crafts)
     for(role in s.blockedCrewRoles())pl=listOf(CraftInvestment.FREELANCE,CraftInvestment.OUTSOURCED,CraftInvestment.BASE_CREW).firstNotNullOfOrNull{pl.assign(CraftStage.entries[s.stage],listOf(role),it,lim,m)}?:pl
     if(pl.assignments==s.crafts){ if(bridge(50)||raise())continue; note("blocked crew cannot be replaced");return}
     s=OttValuation.reprice(s.copy(pending=f.copy(craftFees=pl.fees,craftSuppliers=pl.suppliers),crafts=pl.assignments));say("replace crew");continue}
   if(!s.productionStageReady(f))return
   if(s.stage<3){val rs=if(s.stage==1&&f.event&&s.response==null)Response.entries.random(r) else s.response;set(s.completeProductionStage(f,rs)?:throw Stop("ready stage would not advance"),"stage ${s.stage+1}");lastProgress=s.gameDay;continue}
   if(s.releaseDay!!>s.gameDay)return
   if(s.productionFundingGap()>0){note("premiere short of cash");if(bridge(0)||raise())continue;restart("premiere could not be funded");return}
   val st=if(p(40))Rollout(Price.entries.random(r),Price.entries.random(r),if(p(50))3 else 7,Reach.entries.random(r)) else null
   val x=s.premiereAt(f,s.response,if(f.plan.pricing>0)st else null)?:throw Stop("premiere refused"); if(x.film.cost!=x.film.performance!!.costItems.values.sum())throw Stop("film cost items do not add up")
   set(x.save,"premiere ${x.film.title} q${x.film.quality} profit ${x.film.profit}",x.cashMovements);films++;lastProgress=s.gameDay } }
 fun idle(){ val free=s.pending==null&&s.slots.movies.isEmpty(); val sc=spend()
  if(style!=1&&style!=3&&p(6))FilmCraft.entries.random(r).let{c->CraftAssetKind.entries.random(r).let{k->if(s.canInvestInCraft(c,k))s.investInCraft(c,k)?.let{set(it,"invest $c $k")};if(p(30))s.rentCraftAsset(c,k)?.let{set(it,"rent out $c")};if(p(10))s.sellCraftAsset(c,k)?.let{set(it,"sell $c")};if(p(20))s=s.copy(craftAssets=s.craftAssets.withAutoRental(c,k,true))}}
  if(EmpireCampusBuilding.entries.any{s.care.condition(it)<80})s.repair(EmpireCampusBuilding.entries)?.let{set(it,"repair")};if(style==1&&p(1))set(s.copy(care=s.care.copy(plan=CarePlan.entries.random(r))),"care plan")
  if(p(5))s.collectRent()?.let{set(it,"collect rent")}
  if(s.gameDay>900&&p(if(style==1)1 else 4)){s.buildResearchCenter()?.let{set(it,"research center")};LabProject.entries.random(r).let{k->s.startResearch(k)?.let{set(it,"research $k")};s.installAdvanced(k)?.let{set(it,"install $k")}}}
  if(style==2&&p(2))s.hireManager(Department.entries.random(r))?.let{set(it,"hire manager")}
  if(p(1))s.managers.randomOrNull(r)?.let{m->(if(p(50))s.trainManager(m.id) else s.dismissManager(m.id))?.let{set(it,"manager change")}}
  if(free&&style==2&&p(1))TheaterAcquisition.entries.random(r).let{t->val city=TheaterCity.entries.random(r);s.openTheater("T${s.gameDay}",city,t,sc)?.let{set(it,"theater $t $city")}}
  if(p(2))s.talentRoster.prospect(s.rosterSeed,s.gameDay,s.career.completed)?.let{t->if(sc>=TalentRoster.SCOUT_COST)s.talentRoster.discover(t,s.rosterSeed,s.gameDay,sc,s.career.completed)?.let{set(s.copy(career=s.career.copy(cash=s.career.cash-TalentRoster.SCOUT_COST),talentRoster=it),"scout")}}
  if(p(1))s.generationalRoster().performers.randomOrNull(r)?.let{t->s.signMultiFilmAgreement(t,"c${s.gameDay}")?.let{set(it,"sign contract ${t.name}")}}
  if(p(1))s.storyLibrary.owned.randomOrNull(r)?.let{k->s.sellStory(k)?.let{set(it,"sell story")}}
  if(p(5)&&s.history.isNotEmpty()){val i=s.history.lastIndex;if(p(50))s.changePrice(i,Price.entries.random(r))?.let{set(it,"price")};s.manageDistribution(i,DistributionAction.entries.random(r),sc)?.let{set(it,"distribution")}}
  if(p(10))s.history.withIndex().filter{!it.value.ottSold}.randomOrNull(r)?.let{(i,f)->if(PostReleaseStreaming.openRound(f,s.gameDay)!=null)PostReleaseStreaming.offers(f,f.actualReleaseDay,s.gameDay,false,s.relationships,s.career.credibility).randomOrNull(r)?.let{o->s.acceptPostReleaseOtt(i,f,o)?.let{set(it,"sell OTT")}}}
  if(free&&s.career.completed>=3&&s.career.credibility>=40&&p(1)){val a=listOf(50,100,250).random(r);if(a<=s.career.cash.toLong()*s.career.credibility/100-s.loans.sumOf{it.outstanding.toLong()}){val l=FinanceLedger(s.career.cash,s.loans,s.overdue).borrow("l${s.gameDay}",a,12,s.career.credibility,diff);loansTaken++;set(s.copy(career=s.career.copy(cash=l.cash),loans=l.loans),"loan $a")}} }
 fun run():String{ try{ while(s.gameDay+offset<years*365){ work()
   if(s.pending==null&&s.slots.movies.isNotEmpty()&&p(30))resume()
   if(s.pending!=null&&style==2&&s.slots.movies.size<3&&p(2))park() else if(s.pending!=null&&s.slots.movies.isNotEmpty()&&p(5))resume()
   if(s.pending!=null&&s.stage==0&&p(1)&&p(20))set(s.copy(pending=null,stage=0,response=null,crafts=emptyMap(),releaseDay=null,ottDeal=null,ottOffers=emptyList()),"cancel")
   if(s.pending==null&&p(25)){val ok=if(style==3)smart() else draft(); if(ok)softStart=-1 else if(s.slots.movies.isEmpty()&&s.streamingPayments.isEmpty()&&s.history.none{it.exhibition?.complete==false}){ if(softStart<0)softStart=s.gameDay; val w=s.gameDay-softStart;softMax=maxOf(softMax,w)
       if(w>400){val dis=StudioEvents.distressed(s.career.cash,s.accounts.arrears+s.overdue.toLong())||s.career.cash<0; if(raise()){softStart=-1}else{note(if(dis||s.cannotStartAnyFilm())"broke, recovery panel shown" else "BROKE WITH NO RECOVERY PANEL cash=${s.career.cash/50*50}");restart("cannot afford any film")}}}}
   idle(); work(); if(s.hasBlockingProductionEvent())continue
   if(s.pending!=null&&s.gameDay-lastProgress>500)throw Stop("film stuck for 500 days at stage ${s.stage}")
   val before=s;val d=s.settleStudioDay(s.gameDay+1)?:throw Stop("clock refused to advance");set(d.save,"day",d.cashMovements);log.removeLast();if(s.gameDay%23==0)roundTrip() }
   val h=s.history.filter{it.exhibition?.complete!=false};return "OK seed=$seed $diff style=$style films=$films bankrupt=$bankrupt loans=$loansTaken saveKB=$maxKb cash=${s.career.cash} profitable=${h.count{it.profit>0}}/${h.size}"
  }catch(e:Throwable){ val at=e.stackTrace.filter{it.className.contains("empire")&&!it.className.contains("RandomCareer")}.take(5).joinToString(" < "){"${it.fileName}:${it.lineNumber}"};return "BUG ${e.javaClass.simpleName}: ${e.message} | $at | seed=$seed $diff style=$style day=${s.gameDay} | ${log.joinToString("; ")}"} }}

private fun deep(a:Any?,b:Any?,at:String,d:Int):String?{ if(a==b)return null
 if(a==null||b==null||a.javaClass!=b.javaClass&&!(a is Collection<*>&&b is Collection<*>)&&!(a is Map<*,*>&&b is Map<*,*>)||d>12)return "$at: ${a.toString().take(200)} -> ${b.toString().take(200)}"
 if(a is List<*>&&b is List<*>){if(a.size!=b.size)return "$at size ${a.size} -> ${b.size}";a.indices.forEach{i->deep(a[i],b[i],"$at[]",d+1)?.let{return it}};return null}
 if(a is Map<*,*>&&b is Map<*,*>){for(k in a.keys+b.keys)deep(a[k],b[k],"$at{$k}",d+1)?.let{return it};return null}
 if(a is LongArray&&b is LongArray)return if(a.contentEquals(b))null else "$at: ${a.toList()} -> ${b.toList()}"
 if(a is IntArray&&b is IntArray)return if(a.contentEquals(b))null else "$at ints differ"
 if(a is Number||a is String||a is Enum<*>||a is Boolean||a is Set<*>)return "$at: $a -> $b"
 for(f in a.javaClass.declaredFields){if(java.lang.reflect.Modifier.isStatic(f.modifiers))continue;if(f.name=="capability")continue;f.isAccessible=true;deep(f.get(a),f.get(b),at+"."+f.name,d+1)?.let{return it}}
 return null }

private class Forecast(val r:MovieRevenueForecast,val cost:Long){fun margin()=(r.low+r.high)/2.0-cost}

/**
 * Plays whole careers with the same choices the screens allow. Checks that cash always matches the recorded movements,
 * the clock never sticks, no film gets stuck, and a reloaded save is identical.
 * Longer audit: RANDOM_CAREER_YEARS=25 RANDOM_CAREER_SEEDS=10 ./gradlew :app:testDebugUnitTest --tests '*RandomCareerTest' --rerun
 */
class RandomCareerTest {
    @Test fun careersNeverLoseMoneyStickOrChangeOnReload() {
        val years = System.getenv("RANDOM_CAREER_YEARS")?.toIntOrNull() ?: 6
        val seeds = System.getenv("RANDOM_CAREER_SEEDS")?.toIntOrNull() ?: 2
        val pool = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors())
        try {
            val results = (0 until seeds).flatMap { seed -> EconomicDifficulty.entries.flatMap { level -> (0..3).map { style ->
                pool.submit(Callable { RandomCareer(5000 + seed, level, style, years).run() })
            } } }.map { it.get() }
            results.forEach(::println)
            assertEquals(emptyList<String>(), results.filterNot { it.startsWith("OK") })
        } finally { pool.shutdownNow() }
    }

    @Test fun lateCareerCrewFeesSurviveReopeningTheGame() {
        val fees = mapOf(FilmCraft.CINEMATOGRAPHY to 54, FilmCraft.VISUAL_EFFECTS to 169, FilmCraft.WRITING to 0)
        assertEquals(fees, CraftQuotePersistence.decode(CraftQuotePersistence.encode(fees)))
    }

    @Test fun filmsMadeSideBySideDoNotShareTheirLuck() {
        fun start(studio: Save, title: String, cast: List<Talent>, director: Director): Save {
            val plan = FilmPlan(title, Genre.DRAMA, cast[0], director, 240, otherLead = cast[1], itemizedBudget = true)
            val funds = studio.productionReserves().let { it.cash.toLong() - it.payroll - plan.chargeableBase }
            val crew = CraftSourcingPlan(emptyMap()).autoPlan(CraftStage.PRE_PRODUCTION, funds, 5000, studio.resourceMarket(Production(plan, false, 1)))
            return checkNotNull(studio.greenlight(plan, null, "Two friends open a cafe.", 60, crew))
        }
        val studio = newStudioSave(7).let { it.copy(career = it.career.copy(cash = 20_000)) }
        val roster = studio.generationalRoster()
        val open = roster.performers.filter { studio.talentRoster.isAvailable(it, 0) }
        val actors = open.filter { it.role == LeadRole.ACTOR }.sortedBy { it.fee }; val actresses = open.filter { it.role == LeadRole.ACTRESS }.sortedBy { it.fee }
        val directors = roster.directors.filter { it.requiredFilms == 0 }
        val first = start(studio, "First", listOf(actors[0], actresses[0]), directors[0])
        val movie = checkNotNull(first.pending)
        val parked = first.copy(pending = null, stage = 0, crafts = emptyMap(), slots = ProductionSlots(listOf(ProductionSlot("a", movie, crafts = first.crafts))))
        val second = checkNotNull(start(parked, "Second", listOf(actors[1], actresses[1]), directors[1]).pending)
        assertNotEquals(movie.seed, second.seed)
        assertEquals("A single film keeps the outcome it always had", movie.seed, start(studio, "Again", listOf(actors[0], actresses[0]), directors[0]).pending?.seed)
    }

    @Test fun anIdleStudioWithoutMoneyOrDebtIsOfferedAWayOut() {
        val studio = newMarketStudio(11)
        assertFalse(studio.cannotStartAnyFilm())
        val broke = studio.copy(career = studio.career.copy(cash = 3))
        assertFalse(StudioEvents.distressed(broke.career.cash, broke.accounts.arrears))
        assertTrue(broke.cannotStartAnyFilm())
        assertFalse("Money on its way", broke.copy(streamingPayments = listOf(StreamingPayment("Film", "Buyer", 90, 40))).cannotStartAnyFilm())
    }
}
