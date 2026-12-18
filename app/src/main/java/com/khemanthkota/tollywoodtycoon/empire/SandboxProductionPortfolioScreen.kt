package com.khemanthkota.tollywoodtycoon.empire

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import kotlinx.coroutines.withContext

@Composable
internal fun SandboxProductionPortfolioScreen(portfolio:SandboxProductionPortfolio,
    onUpdate:(SandboxProductionPortfolio)->Boolean,onOpen:(String)->Unit,onBack:()->Unit,
    modifier:Modifier=Modifier) {
    BackHandler(onBack=onBack)
    var running by remember { mutableStateOf(false) }
    var speed by remember { mutableIntStateOf(1) }
    var deleting by remember { mutableStateOf<SandboxMovieProject?>(null) }
    var notice by remember { mutableStateOf("") }
    val completed=portfolio.projects.filter { it.session.done }
    var results by remember { mutableStateOf<Map<String,EmpireSimulationSample>>(emptyMap()) }
    var resultError by remember { mutableStateOf("") }
    fun persist(next:SandboxProductionPortfolio):Boolean {
        val ok=onUpdate(next)
        if(!ok){running=false;notice="Could not save studio progress. Try again."}else notice=""
        return ok
    }

    LaunchedEffect(running,portfolio,speed) {
        if(running && portfolio.readyCount>0){
            delay(850L/speed)
            val next=portfolio.tickReady()
            if(persist(next)&&next.readyCount==0)running=false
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
            TextButton(onClick=onBack,modifier=Modifier.testTag("sandbox-portfolio-back")){Text("‹ Setup")}
            Spacer(Modifier.weight(1f));Text("₹ ∞",color=EmpireMint,style=MaterialTheme.typography.titleLarge)
        }
        Text("Studio productions",style=MaterialTheme.typography.headlineSmall,color=CinemaPalette.Gold)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            EmpireMetric("In progress","${portfolio.projects.size-portfolio.finishedCount}",CinemaPalette.Gold,Modifier.weight(1f))
            EmpireMetric("Completed","${portfolio.finishedCount}",EmpireMint,Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            Button(onClick={running=!running},enabled=running||portfolio.readyCount>0,
                modifier=Modifier.weight(1f).testTag("sandbox-portfolio-play")) {Text(if(running)"Pause all" else "Run ready films")}
            OutlinedButton(onClick={speed=if(speed==1)5 else 1},modifier=Modifier.testTag("sandbox-portfolio-speed")){Text("${speed}×")}
            OutlinedButton(onClick={persist(portfolio.tickReady())},enabled=!running&&portfolio.readyCount>0,modifier=Modifier.testTag("sandbox-portfolio-step")){Text("Step all")}
        }
        Text("${portfolio.readyCount} ready · ${portfolio.waitingCount} waiting for decisions",modifier=Modifier.testTag("sandbox-portfolio-status"))
        LazyColumn(Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)){
            if(portfolio.finishedCount>0)item {
                EmpirePanel(Modifier.fillMaxWidth()) {
                    Text("Completed films",style=MaterialTheme.typography.titleMedium)
                    val currentResults=completed.mapNotNull { results[it.id] }
                    if(currentResults.size==completed.size){
                        val profit=currentResults.sumOf{it.profit}
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                            EmpireMetric("Studio profit","₹${profit}L",if(profit>=0)EmpireMint else EmpireCoral,Modifier.weight(1f))
                            EmpireMetric("Total cost","₹${currentResults.sumOf{it.cost.toLong()}}L",CinemaPalette.Gold,Modifier.weight(1f))
                        }
                    }else Text(if(resultError.isBlank())"Calculating completed movie results…" else resultError)
                }
            }
            if(portfolio.projects.isEmpty())item { Text("No movies yet. Return to Setup to plan a new film.") }
            items(portfolio.projects,key={it.id}){ project ->
                val session=project.session
                val movie=session.movieSpec()
                EmpirePanel(Modifier.fillMaxWidth()) {
                    Text(session.base.title,style=MaterialTheme.typography.titleLarge)
                    Text(if(session.done)"Released" else session.stage?.title.orEmpty(),color=EmpireMint)
                    val fraction=if(session.done)1f else (session.completed+session.fraction)/SandboxStage.entries.size
                    LinearProgressIndicator(progress={fraction},modifier=Modifier.fillMaxWidth())
                    Text("${(fraction*100).toInt()}% · ${empireCalendarDate(movie.releaseDay+movie.additionalDelay+(movie.incident?.delay ?: 0))}",
                        style=MaterialTheme.typography.labelMedium,modifier=Modifier.testTag("sandbox-project-progress-${project.id}"))
                    val clashes=portfolio.clashes(project.id)
                    if(clashes>0)Text("Release window overlaps $clashes other film(s)",color=CinemaPalette.Gold,style=MaterialTheme.typography.bodySmall)
                    results[project.id]?.let { Text("Profit ₹${it.profit}L · Quality ${it.quality}/100") }
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                        Button(onClick={running=false;onOpen(project.id)},modifier=Modifier.weight(1f).testTag("sandbox-project-open-${project.id}")){
                            Text(if(session.done)"Results" else if(session.selected==null)"Choose stage" else "Open production")
                        }
                        TextButton(onClick={running=false;deleting=project},modifier=Modifier.testTag("sandbox-project-remove-${project.id}")){Text("Remove")}
                    }
                }
            }
            item{
                Text("Ready films advance together on this dashboard. Open a film to make decisions, then return here. Results are independent trials; release overlaps are planning warnings, not shared-market competition.",style=MaterialTheme.typography.labelSmall)
            }
        }
        if(notice.isNotBlank())Text(notice,color=MaterialTheme.colorScheme.error)
        OutlinedButton(onClick={running=false;onBack()},modifier=Modifier.fillMaxWidth().testTag("sandbox-portfolio-new")){Text("Plan another movie")}
    }
    deleting?.let { project ->
        AlertDialog(onDismissRequest={deleting=null},title={Text("Remove ${project.session.base.title}?")},
            text={Text("This removes its production and results from this studio. Saved scenarios remain unchanged.")},
            confirmButton={TextButton(onClick={if(persist(portfolio.remove(project.id)))deleting=null}){Text("Remove")}},
            dismissButton={TextButton(onClick={deleting=null}){Text("Cancel")}})
    }
}
