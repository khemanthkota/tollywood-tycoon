package com.khemanthkota.tollywoodtycoon.empire

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.khemanthkota.tollywoodtycoon.ui.theme.CinemaPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
private fun <T> SimulationPicker(title:String, values:List<T>, label:(T)->String, onSelect:(T)->Unit, onClose:()->Unit) {
    var search by remember { mutableStateOf("") }
    val matching=remember(values,search) { values.filter { label(it).contains(search.trim(),true) } }
    AlertDialog(onDismissRequest=onClose,title={Text(title)},text={
        Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(search,{search=it},label={Text("Search all")},singleLine=true,modifier=Modifier.fillMaxWidth())
            Text("${matching.size} available",style=MaterialTheme.typography.labelSmall)
            LazyColumn(Modifier.fillMaxWidth().height(300.dp)) {
                items(matching) { value ->
                    TextButton(onClick={onSelect(value);onClose()},modifier=Modifier.fillMaxWidth()) {
                        Text(label(value),modifier=Modifier.fillMaxWidth())
                    }
                    HorizontalDivider()
                }
            }
        }
    },confirmButton={TextButton(onClick=onClose){Text("Close")}})
}

@Composable
private fun <T> SimulationChoices(title:String, options:List<T>, selected:T, label:(T)->String, change:(T)->Unit) {
    Text(title,style=MaterialTheme.typography.labelMedium)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        options.forEach { option -> FilterChip(selected=selected==option,onClick={change(option)},label={Text(label(option))}) }
    }
}

@Composable
private fun SimulationNumber(label:String,value:Int,max:Int,onChange:(Int)->Unit,modifier:Modifier=Modifier) {
    var input by remember { mutableStateOf(value.toString()) }
    OutlinedTextField(input,{ raw ->
        val cleaned=raw.filter(Char::isDigit).take(9)
        if(cleaned.isEmpty()){input="";onChange(0)}
        else cleaned.toIntOrNull()?.takeIf { it<=max }?.let { input=cleaned;onChange(it) }
    },modifier=modifier.fillMaxWidth(),label={Text(label)},supportingText={Text("0–$max")},
        singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
}

@Composable
internal fun EmpireSimulationMode(onBack:()->Unit,modifier:Modifier=Modifier) {
    BackHandler(onBack=onBack)
    val actors=remember { Talent.entries.filter { it.role==LeadRole.ACTOR }.sortedBy { it.displayName } }
    val actresses=remember { Talent.entries.filter { it.role==LeadRole.ACTRESS }.sortedBy { it.displayName } }
    val directors=remember { Director.entries.sortedBy { it.displayName } }
    val stories=remember { StoryScript.entries.sortedBy { it.title } }
    var title by remember { mutableStateOf("My simulation") }
    var actor by remember { mutableStateOf(actors.first()) }
    var actress by remember { mutableStateOf(actresses.first()) }
    var director by remember { mutableStateOf(directors.first()) }
    var story by remember { mutableStateOf<StoryScript?>(null) }
    var genre by remember { mutableStateOf(Genre.DRAMA) }
    var picker by remember { mutableStateOf("") }
    var crew by remember { mutableStateOf(CraftInvestment.OUTSOURCED) }
    var target by remember { mutableIntStateOf(500) }
    var day by remember { mutableIntStateOf(180) }
    var screens by remember { mutableIntStateOf(100) }
    var rivals by remember { mutableIntStateOf(0) }
    var demand by remember { mutableIntStateOf(100) }
    var festival by remember { mutableStateOf(false) }
    var openingPrice by remember { mutableStateOf(Price.Standard) }
    var laterPrice by remember { mutableStateOf(Price.Standard) }
    var reach by remember { mutableStateOf(Reach.Maximum) }
    var window by remember { mutableIntStateOf(3) }
    var response by remember { mutableStateOf<Response?>(null) }
    var extra by remember { mutableIntStateOf(0) }
    var delay by remember { mutableIntStateOf(0) }
    var rights by remember { mutableIntStateOf(0) }
    var direct by remember { mutableStateOf(false) }
    var seed by remember { mutableIntStateOf(1) }
    var runs by remember { mutableIntStateOf(1) }
    var advanced by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<EmpireSimulationReport?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val scope=rememberCoroutineScope()
    Column(modifier.fillMaxSize().background(CinemaPalette.BackgroundBrush).verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement=Arrangement.spacedBy(10.dp)) {
        TextButton(onClick=onBack){Text("‹ Cinema Empire")}
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            Text("Simulation Mode",style=MaterialTheme.typography.headlineMedium,color=CinemaPalette.Gold,modifier=Modifier.weight(1f))
            Text("₹ ∞",style=MaterialTheme.typography.headlineSmall,color=EmpireMint)
        }
        Text("All talent and stories unlocked. No career progress, funding or booking limits.",style=MaterialTheme.typography.bodySmall)
        OutlinedTextField(title,{title=it.take(80)},label={Text("Movie title")},singleLine=true,modifier=Modifier.fillMaxWidth())
        EmpirePanel(Modifier.fillMaxWidth()) {
            Text("Cast & story",style=MaterialTheme.typography.titleMedium)
            OutlinedButton(onClick={picker="actor"},modifier=Modifier.fillMaxWidth().testTag("simulation-actor")){
                Text("Actor · ${actor.displayName}")
            }
            OutlinedButton(onClick={picker="actress"},modifier=Modifier.fillMaxWidth().testTag("simulation-actress")){
                Text("Actress · ${actress.displayName}")
            }
            OutlinedButton(onClick={picker="director"},modifier=Modifier.fillMaxWidth().testTag("simulation-director")){
                Text("Director · ${director.displayName}")
            }
            OutlinedButton(onClick={picker="story"},modifier=Modifier.fillMaxWidth().testTag("simulation-story")){
                Text(story?.title ?: "Choose any story · ${stories.size}")
            }
            if(story!=null) {
                Text("${story!!.genre.name.lowercase()} · ₹${story!!.fee}L rights",style=MaterialTheme.typography.bodySmall)
                TextButton(onClick={story=null}){Text("Use original story")}
            } else SimulationChoices("Original story genre",Genre.entries.toList(),genre,{it.name.lowercase().replaceFirstChar(Char::titlecase)}){genre=it}
            SimulationChoices("Crew",listOf(CraftInvestment.FREELANCE,CraftInvestment.OUTSOURCED),crew,{it.sourceLabel}){crew=it}
            SimulationNumber("Budget target (₹L) · comparison only",target,10_000_000,{target=it})
        }
        TextButton(onClick={advanced=!advanced},modifier=Modifier.fillMaxWidth().testTag("simulation-conditions")){
            Text(if(advanced) "Hide scenario conditions" else "Additional conditions ▾")
        }
        if(advanced) EmpirePanel(Modifier.fillMaxWidth()) {
            SimulationNumber("Release game day",day,36500,{day=it})
            Text(empireCalendarDate(day),style=MaterialTheme.typography.labelMedium)
            SimulationNumber("Available screen allocation (%)",screens,100,{screens=it})
            SimulationNumber("Rival releases",rivals,8,{rivals=it})
            SimulationNumber("Audience demand (%)",demand,200,{demand=it})
            Row(verticalAlignment=Alignment.CenterVertically){Checkbox(festival,{festival=it});Text("Festival release")}
            SimulationChoices("Opening ticket price",Price.entries.toList(),openingPrice,{it.name}){openingPrice=it}
            SimulationChoices("Later ticket price",Price.entries.toList(),laterPrice,{it.name}){laterPrice=it}
            SimulationChoices("Premium opening window",listOf(3,7),window,{"$it days"}){window=it}
            SimulationChoices("Release reach",Reach.entries.toList(),reach,{it.name}){reach=it}
            SimulationChoices<Response?>("Forced production incident",listOf<Response?>(null)+Response.entries,response,{it?.name?.lowercase() ?: "None"}){response=it}
            SimulationNumber("Additional expense (₹L)",extra,10_000_000,{extra=it})
            SimulationNumber("Additional release delay (days)",delay,3650,{delay=it})
            SimulationNumber("Guaranteed streaming rights (₹L)",rights,10_000_000,{rights=it})
            Row(verticalAlignment=Alignment.CenterVertically){Checkbox(direct,{direct=it});Text("Direct to streaming (no theatres)")}
            SimulationNumber("Random seed",seed,999_999_999,{seed=it})
        }
        SimulationChoices("Number of runs",listOf(1,10,50),runs,{"$it"}){runs=it}
        Button(onClick={
            val snapshot=EmpireSimulationSpec(title.trim(),actor,actress,director,story?.genre ?: genre,story,
                target,crew,day,screens,rivals,demand,festival,openingPrice,laterPrice,reach,window,response,extra,delay,rights,direct,seed,runs)
            busy=true;error="";report=null
            scope.launch {
                try { report=withContext(Dispatchers.Default){EmpireSimulationEngine.run(snapshot)} }
                catch(e:kotlinx.coroutines.CancellationException){throw e}
                catch(e:Exception){error=e.message ?: "Simulation could not finish."}
                finally {busy=false}
            }
        },enabled=!busy&&title.isNotBlank(),modifier=Modifier.fillMaxWidth().testTag("simulation-run")){
            Text(if(busy) "Simulating…" else "Run movie simulation")
        }
        if(error.isNotBlank()) Text(error,color=MaterialTheme.colorScheme.error)
        report?.let { result ->
            val one=result.samples.first()
            EmpirePanel(Modifier.fillMaxWidth(),accent=EmpireMint) {
                Text(result.spec.title,style=MaterialTheme.typography.titleLarge)
                Text("${result.samples.size} run(s) · Seed ${result.spec.seed}",style=MaterialTheme.typography.labelMedium)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    EmpireMetric("Average profit","₹${result.meanProfit}L",if(result.meanProfit>=0) EmpireMint else EmpireCoral,Modifier.weight(1f))
                    EmpireMetric("Profitable","${result.profitable}/${result.samples.size}",EmpireMint,Modifier.weight(1f))
                }
                Text("Within target: ${result.withinTarget}/${result.samples.size} · Range ₹${result.samples.minOf { it.profit }}L to ₹${result.samples.maxOf { it.profit }}L")
                HorizontalDivider()
                Text("Run 1 · ${empireCalendarDate(one.releaseDay)}",style=MaterialTheme.typography.titleMedium)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    EmpireMetric("Quality","${one.quality}/100",CinemaPalette.Gold,Modifier.weight(1f))
                    EmpireMetric("Gross","₹${one.gross}L",CinemaPalette.Gold,Modifier.weight(1f))
                }
                Text("Studio share ₹${one.studioShare}L · Rights ₹${one.rights}L")
                Text("Movie costs ₹${one.cost}L · Profit ₹${one.profit}L")
                if(one.dailyGross.isNotEmpty()) {
                    Text("28-day theatrical collections · ${one.tickets} admissions",style=MaterialTheme.typography.labelMedium)
                    val maxGross=one.dailyGross.maxOrNull()?.coerceAtLeast(1) ?: 1
                    Row(Modifier.fillMaxWidth().height(90.dp),verticalAlignment=Alignment.Bottom,horizontalArrangement=Arrangement.spacedBy(2.dp)) {
                        one.dailyGross.forEach { gross -> Box(Modifier.weight(1f).height((gross*90f/maxGross).coerceAtLeast(1f).dp).background(EmpireMint)) }
                    }
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("Opening day");Text("Day 28")}
                }
                Text("Experimental movie outcome only; indicative crew quotes, not a career save or guarantee.",style=MaterialTheme.typography.labelSmall)
            }
        }
    }
    when(picker) {
        "actor" -> SimulationPicker("All actors",actors,{"${it.displayName} · ₹${it.fee}L"},{actor=it},{picker=""})
        "actress" -> SimulationPicker("All actresses",actresses,{"${it.displayName} · ₹${it.fee}L"},{actress=it},{picker=""})
        "director" -> SimulationPicker("All directors",directors,{"${it.displayName} · ₹${it.fee}L"},{director=it},{picker=""})
        "story" -> SimulationPicker("All stories",stories,{"${it.title} · ${it.genre.name.lowercase()} · ₹${it.fee}L"},{story=it;genre=it.genre},{picker=""})
    }
}
