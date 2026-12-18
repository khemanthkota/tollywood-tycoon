package com.khemanthkota.tollywoodtycoon.empire

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.khemanthkota.tollywoodtycoon.ui.theme.CinemaPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private fun signed(v:Int):String=if(v>0)"+$v" else v.toString()

@Composable
internal fun SandboxProductionScreen(session:SandboxProductionSession,onChange:(SandboxProductionSession)->Boolean,
    onBack:()->Unit,onSaveScenario:(EmpireSimulationSpec)->Boolean,modifier:Modifier=Modifier,settledResult:EmpireSimulationSample?=null,sharedResources:Boolean=false,studioDay:Int?=null,projectedReleaseDay:Int?=null,liveRelease:SandboxLiveRelease?=null,onManageDistribution:((SandboxDistributionAction)->Boolean)?=null) {
    BackHandler(onBack=onBack)
    var running by remember { mutableStateOf(false) }
    var speed by remember { mutableIntStateOf(1) }
    var notice by remember { mutableStateOf("") }
    var report by remember { mutableStateOf<EmpireSimulationReport?>(null) }
    val stage=session.stage
    val impact=session.totalImpact
    val adjusted=session.movieSpec()
    fun commit(next:SandboxProductionSession) {
        if(!onChange(next)){running=false;notice="Unable to save progress. Try again."}
        else notice=""
    }
    LaunchedEffect(running,session,speed) {
        if(!sharedResources && running && session.currentImpact!=null) {
            delay(850L/speed)
            val next=session.tick()
            if(next.completed!=session.completed)running=false
            commit(next)
        }
    }
    LaunchedEffect(session.done,session,settledResult,liveRelease) {
        if(session.done) {
            try { report=if(liveRelease!=null) EmpireSimulationReport(adjusted,listOf(liveRelease.sample())) else if(settledResult!=null) EmpireSimulationReport(adjusted,listOf(settledResult)) else withContext(Dispatchers.Default){EmpireSimulationEngine.run(adjusted)} }
            catch(e:kotlinx.coroutines.CancellationException){throw e}
            catch(e:Exception){notice=e.message ?: "Unable to calculate release report."}
        }
    }
    Column(modifier.fillMaxSize().background(CinemaPalette.BackgroundBrush)
        .verticalScroll(rememberScrollState()).padding(12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            TextButton(onClick=onBack,modifier=Modifier.testTag("sandbox-production-back")){Text("‹ Simulation")}
            Spacer(Modifier.weight(1f))
            if(studioDay!=null)Text(empireCalendarDate(studioDay),color=EmpireMint,style=MaterialTheme.typography.labelMedium,modifier=Modifier.padding(end=8.dp))
            Text("∞ CC",color=EmpireMint,style=MaterialTheme.typography.titleLarge)
        }
        Text(session.base.title,style=MaterialTheme.typography.headlineSmall,color=CinemaPalette.Gold)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
            SandboxStage.entries.forEachIndexed { index,s ->
                Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth().height(6.dp).background(if(index<session.completed)EmpireMint else if(index==session.completed)CinemaPalette.Gold else MaterialTheme.colorScheme.surfaceVariant))
                    Text(listOf("Plan","Shoot","Edit","Release")[index],style=MaterialTheme.typography.labelMedium)
                }
            }
        }
        if(stage!=null){
            Text(stage.title,style=MaterialTheme.typography.titleLarge,modifier=Modifier.testTag("sandbox-production-stage"))
            EmpireLiveProductionScene(stage.ordinal,session.base.genre,session.fraction,running,false,
                Modifier.fillMaxWidth().height(274.dp),interactive=true,
                craftStatus={ craft ->
                    if(craft in session.base.campusAssets?.sandboxReadyRoles().orEmpty())"Equipped in-house department" else "External / contracted crew"
                })
            LinearProgressIndicator(progress={session.fraction},modifier=Modifier.fillMaxWidth())
            Text(if(session.selected==null)"Choose a production approach" else "${(session.fraction*100).toInt()}% · ${if(running)"Running" else if(sharedResources)"Studio clock" else "Paused"}",modifier=Modifier.testTag("sandbox-production-progress"))
            if(session.selected==null){
                SandboxStageOption.entries.forEach { option ->
                    val change=stage.impact(option)
                    OutlinedButton(onClick={commit(session.choose(option))},modifier=Modifier.fillMaxWidth().testTag("sandbox-production-option-${option.name}")) {
                        Column(Modifier.fillMaxWidth()) {
                            Text(if(stage==SandboxStage.RELEASE && option==SandboxStageOption.POLISH)"Expanded campaign" else option.title,style=MaterialTheme.typography.titleMedium)
                            Text("${CineCredits.lakh(change.extraCost)} extra · ${signed(change.dateShift)} release days · "+if(stage==SandboxStage.RELEASE)"${signed(change.demand)} demand points" else "${signed(change.quality)} quality",style=MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            } else {
                Text("Selected: ${session.selected?.title}",color=EmpireMint)
                if(sharedResources){
                    Button(onClick=onBack,modifier=Modifier.fillMaxWidth().testTag("sandbox-production-shared-clock")){Text("Run on studio dashboard")}
                }else Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    Button(onClick={running=!running},modifier=Modifier.weight(1f).testTag("sandbox-production-play")) { Text(if(running)"Pause" else "Start stage") }
                    OutlinedButton(onClick={speed=if(speed==1)5 else 1},modifier=Modifier.testTag("sandbox-production-speed")) {Text("${speed}×")}
                    OutlinedButton(onClick={running=false;commit(session.tick())},enabled=!running,modifier=Modifier.testTag("sandbox-production-step")){Text("Step")}
                }
            }
        }else{
            Text("Production complete",style=MaterialTheme.typography.headlineSmall,modifier=Modifier.testTag("sandbox-production-complete"))
            report?.samples?.singleOrNull()?.let { movie ->
                EmpirePanel(Modifier.fillMaxWidth()) {
                    Text(if(liveRelease!=null)if(liveRelease.complete)"Final box office" else "Box office to date" else if(settledResult!=null)"Settled shared release" else "Independent release projection",style=MaterialTheme.typography.titleLarge)
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        EmpireMetric("Quality","${movie.quality}/100",CinemaPalette.Gold,Modifier.weight(1f))
                        EmpireMetric(if(liveRelease!=null&&!liveRelease.complete)"Cash result" else "Profit","${CineCredits.lakh(movie.profit)}",if(movie.profit>=0)EmpireMint else EmpireCoral,Modifier.weight(1f))
                    }
                    Text("Gross ${CineCredits.lakh(movie.gross)} · Studio share ${CineCredits.lakh(movie.studioShare)}")
                    Text("Total cost ${CineCredits.lakh(movie.cost)} · Streaming rights ${CineCredits.lakh(movie.rights)}")
                    Text("Release ${empireCalendarDate(movie.releaseDay)}")
                    if(liveRelease!=null){
                        if(studioDay!=null&&!liveRelease.theatricalComplete&&onManageDistribution!=null)
                            SandboxDistributionControls(liveRelease,studioDay,adjusted){ action->
                                notice=if(onManageDistribution(action))"Distribution saved for next collection day" else "Unable to change distribution."
                            }
                        SandboxLiveReleaseDetails(liveRelease)
                    }
                    Button(onClick={notice=if(onSaveScenario(adjusted))"Final scenario saved" else "Could not save scenario"},modifier=Modifier.fillMaxWidth().testTag("sandbox-production-save-result")){Text("Save final scenario")}
                }
            } ?: Text(if(notice.isBlank())"Calculating release results…" else notice)
        }
        EmpirePanel(Modifier.fillMaxWidth()) {
            Text("Production decisions",style=MaterialTheme.typography.titleMedium)
            Text("Planned release: ${empireCalendarDate(projectedReleaseDay ?: adjusted.releaseDay)}")
            if(session.resourceWaitDays>0)Text("Resource delays: +${session.resourceWaitDays} days",color=CinemaPalette.Gold)
            Text("Additional spend ${CineCredits.lakh(adjusted.extraExpense-session.base.extraExpense)} · Quality ${signed(adjusted.stageQuality-session.base.stageQuality)}")
            Text("Demand adjustment ${signed(adjusted.demandPercent-session.base.demandPercent)} points")
            session.decisions.forEachIndexed { i,option -> Text("${SandboxStage.entries[i].title} · ${option.title}",style=MaterialTheme.typography.bodySmall) }
        }
        if(notice.isNotBlank())Text(notice,color=EmpireMint)
        Text("Independent sandbox movie. Progress saves automatically; resume paused. Stage time is accelerated and does not change career saves.",style=MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun SandboxLiveReleaseDetails(release:SandboxLiveRelease){
    if(!release.direct){
        var showAll by remember { mutableStateOf(false) }
        Text("Theatrical run · ${release.days.size}/${ExhibitionRun.DURATION} days")
        LinearProgressIndicator(progress={release.days.size.toFloat()/ExhibitionRun.DURATION},modifier=Modifier.fillMaxWidth())
        Text("${release.totalTickets} tickets sold")
        if(release.days.isEmpty())Text("Opening day collections arrive after the next studio day.")
        val rows=if(showAll)release.days else release.days.takeLast(7)
        rows.asReversed().forEach { row->
            HorizontalDivider()
            Text(empireCalendarDate(row.day),color=CinemaPalette.Gold,style=MaterialTheme.typography.labelMedium)
            Text("${CineCredits.lakh(kotlin.math.round(row.gross / 10000.0) / 10.0)} · ${row.tickets} tickets" +
                if (row.tickets > 0) " · Average ticket ${CineCredits.ticket(row.gross.toDouble() / row.tickets)}" else "")
            Text("${row.occupancy}% occupancy · ${row.screens} screens · ${row.shows} shows",style=MaterialTheme.typography.labelSmall)
            row.ticketPrice?.let{Text("${it.name} price · ${row.screenRequest}% screen cap"+if(row.promoted)" · Promoted" else "",style=MaterialTheme.typography.labelSmall)}
        }
        if(release.days.size>7)TextButton(onClick={showAll=!showAll}){Text(if(showAll)"Show recent days" else "Show all daily collections")}
    }else Text("Direct streaming · no theatrical run")
    if(release.rights>0)Text(if(release.rightsPaid)"${release.ottBuyer ?: "Streaming"} payment received: ${CineCredits.lakh(release.rights)}" else "${release.ottBuyer ?: "Streaming"} payment due: ${CineCredits.lakh(release.rights)} · ${empireCalendarDate(release.rightsDueDay)}",
        color=if(release.rightsPaid)EmpireMint else CinemaPalette.Gold)
}

@Composable
private fun SandboxDistributionControls(release:SandboxLiveRelease,day:Int,spec:EmpireSimulationSpec,onAction:(SandboxDistributionAction)->Unit){
    HorizontalDivider()
    Text("Manage distribution",style=MaterialTheme.typography.titleMedium,color=CinemaPalette.Gold)
    Text("Next collection · ${empireCalendarDate(day)}",style=MaterialTheme.typography.labelMedium)
    Text("Distributor · ${release.distributor.label}",style=MaterialTheme.typography.titleSmall)
    if(release.days.isEmpty()){
        SandboxDistributor.entries.forEach{deal->
            FilterChip(selected=release.distributor==deal,onClick={onAction(SandboxDistributionAction.SetDistributor(deal))},
                modifier=Modifier.fillMaxWidth().testTag("sandbox-dist-contract-${deal.name}"),label={
                    Text("${deal.label} · ${deal.share ?: release.picture.share}% share · ${deal.screenCap}% reach")
                })
        }
    }else Text("Contract locked · ${release.distributionPicture().share}% studio share",style=MaterialTheme.typography.labelSmall)
    Text("Ticket price · ${release.effectivePrice()?.name.orEmpty()}",style=MaterialTheme.typography.titleSmall)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp)){
        FilterChip(selected=release.priceOverride==null,onClick={onAction(SandboxDistributionAction.SetPrice(null))},
            modifier=Modifier.testTag("sandbox-dist-price-plan"),label={Text("Use plan")})
        Price.entries.forEach{price->
            FilterChip(selected=release.priceOverride==price,onClick={onAction(SandboxDistributionAction.SetPrice(price))},
                modifier=Modifier.testTag("sandbox-dist-price-${price.name}"),label={Text(price.name)})
        }
    }
    Text("Screen request cap · ${release.screenRequest}%",style=MaterialTheme.typography.titleSmall)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp)){
        listOf(0,25,50,75,100).forEach{percent->
            FilterChip(selected=release.screenRequest==percent,onClick={onAction(SandboxDistributionAction.SetScreens(percent))},
                modifier=Modifier.testTag("sandbox-dist-screens-$percent"),label={Text("$percent%")})
        }
    }
    Text("Effective cap ${release.effectiveScreenCap}% · actual screens depend on demand and market availability.",style=MaterialTheme.typography.labelSmall)
    if(release.promotedOn(day))Text("Campaign active · through ${empireCalendarDate(release.promotionUntil-1)}",color=EmpireMint)
    Button(enabled=release.canPromote(day),onClick={onAction(SandboxDistributionAction.Promote)},
        modifier=Modifier.fillMaxWidth().testTag("sandbox-dist-promote")){
        Text("Promote · ${CineCredits.lakh(LiveDistribution.PROMOTION_COST)} / ${LiveDistribution.PROMOTION_DAYS} days")
    }
    if(release.promotionSpend>0)Text("Campaign spending: ${CineCredits.lakh(release.promotionSpend)} (included in cost)",style=MaterialTheme.typography.labelSmall)
    if(release.rights==0&&!release.direct){
        HorizontalDivider()
        Text("Streaming offers",style=MaterialTheme.typography.titleMedium,color=CinemaPalette.Gold)
        val deals=release.ottOffers(spec,day)
        if(deals.isEmpty())Text(if(day-release.releaseDay<7)"Offers open after 7 collection days." else "No offers available yet.",style=MaterialTheme.typography.bodySmall)
        for(deal in deals){
            Text("${deal.offer.buyer} · ${CineCredits.lakh(deal.offer.guaranteedLakh)}",style=MaterialTheme.typography.titleSmall)
            Text("Payment: ${empireCalendarDate(maxOf(day,release.releaseDay+deal.offer.theatricalWindowDays))}",style=MaterialTheme.typography.labelSmall)
            if(deal.status==DealStatus.WALKED_AWAY)Text("Offer withdrawn",color=EmpireCoral)
            else Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                OutlinedButton(enabled=deal.status==DealStatus.OPEN,onClick={onAction(SandboxDistributionAction.CounterOtt(deal.offer.buyer))},
                    modifier=Modifier.weight(1f).testTag("sandbox-ott-counter-${deal.offer.buyer}")){Text("Counter +20%")}
                Button(enabled=deal.status==DealStatus.OPEN,onClick={onAction(SandboxDistributionAction.AcceptOtt(deal.offer.buyer))},
                    modifier=Modifier.weight(1f).testTag("sandbox-ott-accept-${deal.offer.buyer}")){Text("Accept")}
            }
        }
    }
}
