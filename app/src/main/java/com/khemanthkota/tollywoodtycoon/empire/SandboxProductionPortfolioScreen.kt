package com.khemanthkota.tollywoodtycoon.empire

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.khemanthkota.tollywoodtycoon.ui.theme.CinemaPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun SandboxProductionPortfolioScreen(portfolio:SandboxProductionPortfolio,
    onUpdate:(SandboxProductionPortfolio)->Boolean,onOpen:(String)->Unit,onBack:()->Unit,
    modifier:Modifier=Modifier,onCampus:(()->Unit)?=null) {
    var settling by remember { mutableStateOf(false) }
    val scope=rememberCoroutineScope()
    BackHandler { if(!settling)onBack() }
    var running by remember { mutableStateOf(false) }
    var speed by remember { mutableIntStateOf(1) }
    var editingLimits by remember { mutableStateOf(false) }
    val schedule=remember(portfolio){portfolio.resourceSchedule}
    var deleting by remember { mutableStateOf<SandboxMovieProject?>(null) }
    var notice by remember { mutableStateOf("") }
    val completed=portfolio.unsettled
    var results by remember { mutableStateOf<Map<String,EmpireSimulationSample>>(emptyMap()) }
    var resultError by remember { mutableStateOf("") }
    fun persist(next:SandboxProductionPortfolio):Boolean {
        val ok=onUpdate(next)
        if(!ok){running=false;notice="Could not save studio progress. Try again."}else notice=""
        return ok
    }

    fun advanceStudio(auto:Boolean=false) {
        try {
            if (auto && portfolio.calendarEnabled && schedule.advancing.isEmpty() && portfolio.nextCalendarEvent != null) {
                settling = true
                scope.launch {
                    try {
                        val next = withContext(Dispatchers.Default) { portfolio.jumpToNextEvent() }
                        if (persist(next) && !next.clockHasWork) running = false
                    } catch (e: Exception) {
                        running = false
                        notice = e.message ?: "Unable to advance the calendar."
                    } finally {
                        settling = false
                    }
                }
            } else {
                val next = portfolio.tickReady()
                if (persist(next) && !next.clockHasWork) running = false
            }
        }catch(e:Exception){running=false;notice=e.message ?: "Unable to advance studio day."}
    }

    LaunchedEffect(running,portfolio,speed) {
        if(running && portfolio.clockHasWork){
            delay(850L/speed)
            advanceStudio(auto=true)
        }else if(running)running=false
    }
    LaunchedEffect(completed) {
        try {
            val found=withContext(Dispatchers.Default){
                completed.associate { project->project.id to EmpireSimulationEngine.run(project.session.movieSpec()).samples.single() }
            }
            results=found;resultError=""
        }catch(e:kotlinx.coroutines.CancellationException){throw e}
        catch(e:Exception){results=emptyMap();resultError=e.message ?: "Could not calculate studio results."}
    }
    Column(modifier.fillMaxSize().background(CinemaPalette.BackgroundBrush).padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            TextButton(onClick=onBack,enabled=!settling,modifier=Modifier.testTag("sandbox-portfolio-back")){Text("‹ Setup")}
            Spacer(Modifier.weight(1f));TextButton(enabled=!running&&!settling,onClick={editingLimits=true},modifier=Modifier.testTag("sandbox-resource-limits")){Text("Resources")}
            Text("∞ CC",color=EmpireMint,style=MaterialTheme.typography.titleLarge)
        }
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
            Text("Studio productions",style=MaterialTheme.typography.headlineSmall,color=CinemaPalette.Gold,modifier=Modifier.weight(1f))
            if(portfolio.calendarEnabled)Text(empireCalendarDate(portfolio.studioDay),color=EmpireMint,modifier=Modifier.testTag("sandbox-studio-date"))
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            EmpireMetric("In progress","${portfolio.projects.size-portfolio.finishedCount}",CinemaPalette.Gold,Modifier.weight(1f))
            EmpireMetric("Completed","${portfolio.finishedCount}",EmpireMint,Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            Button(onClick={running=!running},enabled=!settling&&(running||portfolio.clockHasWork),
                modifier=Modifier.weight(1f).testTag("sandbox-portfolio-play")) {Text(if(running)"Pause all" else if(portfolio.calendarEnabled)"Run studio" else "Run ready films")}
            OutlinedButton(onClick={speed=if(speed==1)5 else 1},modifier=Modifier.testTag("sandbox-portfolio-speed")){Text("${speed}×")}
            OutlinedButton(onClick={advanceStudio()},enabled=!settling&&!running&&(portfolio.readyCount>0||portfolio.calendarEnabled),modifier=Modifier.testTag("sandbox-portfolio-step")){Text(if(portfolio.calendarEnabled)"Step day" else "Step all")}
        }
        Text("${schedule.advancing.size} ready · ${portfolio.waitingCount} decisions"+if(schedule.blocked.isNotEmpty())" · ${schedule.blocked.size} queued" else "",modifier=Modifier.testTag("sandbox-portfolio-status"))
        if(portfolio.calendarEnabled&&schedule.advancing.isEmpty()&&portfolio.nextCalendarEvent!=null){
            OutlinedButton(enabled=!running&&!settling,onClick={advanceStudio(auto=true)},modifier=Modifier.fillMaxWidth().testTag("sandbox-calendar-jump")){
                Text(if (settling) "Advancing calendar…" else "Jump to ${empireCalendarDate(requireNotNull(portfolio.nextCalendarEvent))}")
            }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)){
            if(portfolio.calendarEnabled&&portfolio.aiCompetition)item{
                EmpirePanel(Modifier.fillMaxWidth()){
                    Text("Rival studio releases",style=MaterialTheme.typography.titleMedium)
                    portfolio.activeStudios.forEach { studio ->
                        HorizontalDivider()
                        Text(studio.profile.name, style = MaterialTheme.typography.titleSmall)
                        Text("Cash ${CineCredits.lakh(studio.cash / LAKH)} · ${studio.completed} completed")
                        Text("Lifetime gross ${CineCredits.lakh(studio.gross / LAKH)} · Studio receipts ${CineCredits.lakh(studio.earnings / LAKH)}",
                            style = MaterialTheme.typography.labelSmall)
                        val film = studio.film
                        if (film == null) Text("Waiting for financing") else {
                            val phase = if (film.daysToOpen > 0)
                                "In production · Opens ${empireCalendarDate(portfolio.studioDay + film.daysToOpen)}"
                                else "In cinemas · Day ${film.track.age + 1} · ${CineCredits.lakh(film.track.paid / LAKH)} gross"
                            Text("${film.genre.name.lowercase().replaceFirstChar { it.uppercase() }} · ${CineCredits.lakh(film.budget)} · $phase")
                            Text("${film.actor.displayName} and ${film.actress.displayName} · Dir. ${film.director.displayName}",
                                style = MaterialTheme.typography.bodySmall)
                            Text("${film.track.plan.reach} · ${film.track.plan.price(film.track.age)} tickets · ${film.screenCap}% screen cap",
                                style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            if(portfolio.finishedCount>0)item {
                EmpirePanel(Modifier.fillMaxWidth()) {
                    Text("Released films",style=MaterialTheme.typography.titleMedium)
                    val currentResults=portfolio.settled.values
                    val profit=currentResults.sumOf{it.profit}
                    if(currentResults.isNotEmpty()) Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        EmpireMetric("Settled profit","${CineCredits.lakh(profit)}",if(profit>=0)EmpireMint else EmpireCoral,Modifier.weight(1f))
                        EmpireMetric("Total cost","${CineCredits.lakh(currentResults.sumOf{it.cost.toLong()})}",CinemaPalette.Gold,Modifier.weight(1f))
                    }
                    if(portfolio.livePending>0)Text("${portfolio.livePending} release(s) collecting revenue or awaiting payment",color=EmpireMint,modifier=Modifier.testTag("sandbox-live-pending"))
                    if(completed.isNotEmpty()){
                        Text("Settle completed films together to share theatre capacity. Finish intended competitors first; settled results will not change.",style=MaterialTheme.typography.bodySmall)
                        Button(enabled=!running&&!settling,onClick={
                            settling=true
                            scope.launch {
                                try {
                                    val samples=withContext(Dispatchers.Default){EmpireSimulationEngine.runSlate(completed.map { it.session.movieSpec() })}
                                    persist(portfolio.settle(completed.map{it.id}.zip(samples).toMap()))
                                }catch(e:kotlinx.coroutines.CancellationException){throw e}
                                catch(e:Exception){notice=e.message ?: "Could not settle releases."}
                                finally{settling=false}
                            }
                        },modifier=Modifier.fillMaxWidth().testTag("sandbox-portfolio-settle")){
                            Text(if(settling)"Settling…" else "Settle shared releases (${completed.size})")
                        }
                        if(resultError.isNotBlank())Text(resultError)
                    }
                }
            }
            if(portfolio.projects.isEmpty())item { Text("No movies yet. Return to Setup to plan a new film.") }
            items(portfolio.projects,key={it.id}){ project ->
                val session=project.session
                EmpirePanel(Modifier.fillMaxWidth()) {
                    Text(session.base.title,style=MaterialTheme.typography.titleLarge)
                    val live=portfolio.liveReleases[project.id]
                    Text(if(live!=null&&!live.complete)if(live.theatricalComplete)"Awaiting streaming payment" else "In theatres · Day ${live.days.size}/${ExhibitionRun.DURATION}" else if(session.done)"Released" else session.stage?.title.orEmpty(),color=EmpireMint)
                    val fraction=if(session.done)1f else (session.completed+session.fraction)/SandboxStage.entries.size
                    LinearProgressIndicator(progress={fraction},modifier=Modifier.fillMaxWidth())
                    Text("${(fraction*100).toInt()}% · ${empireCalendarDate(portfolio.expectedReleaseDay(project))}",
                        style=MaterialTheme.typography.labelMedium,modifier=Modifier.testTag("sandbox-project-progress-${project.id}"))
                    if(portfolio.calendarEnabled&&!session.done){
                        val hold=portfolio.calendarHold(project)
                        if(hold!=null)Text(if(session.stage==SandboxStage.RELEASE)"Premiere scheduled · ${empireCalendarDate(portfolio.expectedReleaseDay(project))}" else "Starts ${empireCalendarDate(project.startDay)}",
                            color=CinemaPalette.Gold,style=MaterialTheme.typography.bodySmall)
                        if(session.completed==0&&session.progress==0){
                            val planned=portfolio.plannedStart(session.base)
                            if(project.startDay>portfolio.studioDay||planned>portfolio.studioDay)
                                TextButton(enabled=!running&&!settling,onClick={
                                    persist(portfolio.setStart(project.id,if(project.startDay>portfolio.studioDay)portfolio.studioDay else planned))
                                },modifier=Modifier.testTag("sandbox-project-schedule-${project.id}")){
                                    Text(if(project.startDay>portfolio.studioDay)"Start today" else "Schedule to target")
                                }
                        }
                    }
                    val clashes=portfolio.clashes(project.id)
                    schedule.blocked[project.id]?.let { reasons->Text("Waiting: ${reasons.take(3).joinToString()}"+if(reasons.size>3)" +${reasons.size-3} more" else "",color=EmpireCoral,style=MaterialTheme.typography.bodySmall) }
                    val reserved=schedule.campusBookings.filter { it.projectId==project.id }.map{it.craft}.distinct()
                    if(reserved.isNotEmpty())Text("${reserved.size} campus ${if(reserved.size==1)"department" else "departments"} reserved",color=EmpireMint,style=MaterialTheme.typography.labelMedium)
                    if(session.resourceWaitDays>0)Text("+${session.resourceWaitDays} days resource delay",color=CinemaPalette.Gold,style=MaterialTheme.typography.labelMedium)
                    if(clashes>0)Text("Release window overlaps $clashes other film(s)",color=CinemaPalette.Gold,style=MaterialTheme.typography.bodySmall)
                    if(live!=null){
                        Text("Gross ${CineCredits.lakh(live.grossLakh)} · ${live.totalTickets} tickets",modifier=Modifier.testTag("sandbox-live-film-${project.id}"))
                        live.days.lastOrNull()?.let{Text("Latest day · ${it.occupancy}% occupancy · ${it.screens} screens",style=MaterialTheme.typography.labelSmall)}
                        if(!live.theatricalComplete)Text("Next: ${live.effectivePrice()?.name} · ${live.screenRequest}% screen cap"+if(live.promotedOn(portfolio.studioDay))" · Promoted" else "",style=MaterialTheme.typography.labelSmall)
                        if(!live.rightsPaid&&live.rights>0)Text("${CineCredits.lakh(live.rights)} streaming due ${empireCalendarDate(live.rightsDueDay)}",color=CinemaPalette.Gold,style=MaterialTheme.typography.bodySmall)
                        Text("${if(live.complete)"Final profit" else "Cash result"} ${CineCredits.lakh(live.profit)}",color=if(live.profit>=0)EmpireMint else EmpireCoral)
                    }else (portfolio.settled[project.id] ?: results[project.id])?.let {
                        Text("${if(project.id in portfolio.settled)"Settled profit" else "Independent projection"} ${CineCredits.lakh(it.profit)} · Quality ${it.quality}/100")
                    }
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                        Button(enabled=!settling,onClick={running=false;onOpen(project.id)},modifier=Modifier.weight(1f).testTag("sandbox-project-open-${project.id}")){
                            Text(if(live!=null&&!live.theatricalComplete)"Manage release" else if(session.done)"Results" else if(session.selected==null)"Choose stage" else "Open production")
                        }
                        TextButton(enabled=!settling,onClick={running=false;deleting=project},modifier=Modifier.testTag("sandbox-project-remove-${project.id}")){Text("Remove")}
                    }
                }
            }
            item{
                Text("${if(portfolio.resourceLimits.enabled)"Shared limits enabled. Queued films wait for resources." else "Resources unlimited."} Open a film to make decisions. Settle completed films together for shared theatre capacity.",style=MaterialTheme.typography.labelSmall)
            }
        }
        if(notice.isNotBlank())Text(notice,color=MaterialTheme.colorScheme.error)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            if(onCampus!=null)OutlinedButton(enabled=!settling,onClick={running=false;onCampus()},modifier=Modifier.weight(1f).testTag("sandbox-portfolio-campus")){Text("3D campus")}
            OutlinedButton(enabled=!settling,onClick={running=false;onBack()},modifier=Modifier.weight(1f).testTag("sandbox-portfolio-new")){Text("Plan another movie")}
        }
    }
    if(editingLimits) SandboxResourceLimitsDialog(portfolio.resourceLimits,portfolio.calendarEnabled,portfolio.aiCompetition,onDismiss={editingLimits=false},onApply={limits,calendar,ai->
        if(!calendar&&portfolio.livePending>0){notice="Complete active releases before disabling the studio calendar.";editingLimits=false}
        else {
            val configured = portfolio.copy(resourceLimits=limits, calendarEnabled=calendar, aiCompetition=ai)
            val next = if (ai) configured.copy(studios = configured.activeStudios) else configured
            if (persist(next)) editingLimits = false
        }
    })
    deleting?.let { project ->
        AlertDialog(onDismissRequest={deleting=null},title={Text("Remove ${project.session.base.title}?")},
            text={Text("This removes its production and results from this studio. Saved scenarios remain unchanged.")},
            confirmButton={TextButton(onClick={if(persist(portfolio.remove(project.id)))deleting=null}){Text("Remove")}},
            dismissButton={TextButton(onClick={deleting=null}){Text("Cancel")}})
    }
}

@Composable
private fun SandboxResourceLimitsDialog(initial:SandboxResourceLimits,initialCalendar:Boolean,initialAi:Boolean,onDismiss:()->Unit,onApply:(SandboxResourceLimits,Boolean,Boolean)->Unit){
    var limits by remember { mutableStateOf(initial) }
    var calendar by remember { mutableStateOf(initialCalendar) }
    var ai by remember{mutableStateOf(initialAi)}
    AlertDialog(onDismissRequest=onDismiss,title={Text("Shared resources")},text={
        Column(Modifier.heightIn(max=380.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Text("Optional limits per production stage. Money remains unlimited.",style=MaterialTheme.typography.bodySmall)
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Text("Cast & director conflicts",modifier=Modifier.weight(1f))
                Switch(checked=limits.talent,onCheckedChange={limits=limits.copy(talent=it)},modifier=Modifier.testTag("sandbox-limit-talent"))
            }
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Text("Reserve owned campus assets",modifier=Modifier.weight(1f))
                Switch(checked=limits.campusBookings,onCheckedChange={limits=limits.copy(campusBookings=it)},modifier=Modifier.testTag("sandbox-limit-campus"))
            }
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Text("Studio calendar",modifier=Modifier.weight(1f))
                Switch(checked=calendar,onCheckedChange={calendar=it},modifier=Modifier.testTag("sandbox-calendar-enabled"))
            }
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Text("AI studio competition",modifier=Modifier.weight(1f))
                Switch(checked=ai,onCheckedChange={ai=it},enabled=calendar,modifier=Modifier.testTag("sandbox-ai-enabled"))
            }
            if (ai && calendar) Text("Rivals finance films and share cinema screens. Switching off pauses their studios.", style = MaterialTheme.typography.bodySmall)
            ResourceCapacityRow("Crew teams",limits.crew,"crew"){limits=limits.copy(crew=it)}
            ResourceCapacityRow("Equipment kits",limits.equipment,"equipment"){limits=limits.copy(equipment=it)}
            ResourceCapacityRow("Studio spaces",limits.studio,"studio"){limits=limits.copy(studio=it)}
            Text("Each queued tick adds a release-delay day. Calendar mode schedules starts and premieres. Turn switches off and set capacities to Unlimited for unrestricted play.",style=MaterialTheme.typography.bodySmall)
        }
    },confirmButton={TextButton(onClick={onApply(limits,calendar,ai&&calendar)},modifier=Modifier.testTag("sandbox-limit-apply")){Text("Apply")}},
        dismissButton={TextButton(onClick=onDismiss){Text("Cancel")}})
}

@Composable
private fun ResourceCapacityRow(label:String,value:Int,tag:String,onChange:(Int)->Unit){
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
        Text(label,modifier=Modifier.weight(1f))
        OutlinedButton(onClick={onChange((value+1)%5)},modifier=Modifier.testTag("sandbox-limit-"+tag)){
            Text(if(value==0)"Unlimited" else value.toString())
        }
    }
}
