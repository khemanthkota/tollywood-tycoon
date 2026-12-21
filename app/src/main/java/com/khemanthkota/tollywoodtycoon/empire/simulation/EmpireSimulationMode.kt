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
import androidx.compose.ui.platform.LocalContext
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
    LaunchedEffect(value) {
        if(input.toIntOrNull()!=value && !(input.isEmpty() && value==0)) input=value.toString()
    }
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
    var streamingWindow by remember { mutableIntStateOf(28) }
    var direct by remember { mutableStateOf(false) }
    var seed by remember { mutableIntStateOf(1) }
    var runs by remember { mutableIntStateOf(1) }
    var advanced by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<EmpireSimulationReport?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf("") }
    var comparison by remember { mutableStateOf<EmpireSimulationComparison?>(null) }
    var baseline by remember { mutableStateOf<SavedSimulationScenario?>(null) }
    var deleting by remember { mutableStateOf<SavedSimulationScenario?>(null) }
    var campusOpen by remember { mutableStateOf(false) }
    var portfolioOpen by remember { mutableStateOf(false) }
    var activeProjectId by remember { mutableStateOf<String?>(null) }
    var portfolio by remember { mutableStateOf(SandboxProductionPortfolio()) }
    var portfolioLoaded by remember { mutableStateOf(false) }
    var stageQuality by remember { mutableIntStateOf(0) }
    var assetSnapshot by remember { mutableStateOf<CraftAssets?>(null) }
    var equipmentSnapshot by remember { mutableStateOf<Map<FilmCraft,SandboxEquipmentSample>>(emptyMap()) }
    val context=LocalContext.current
    val campusStore=remember(context){EmpireSandboxCampusStore(context)}
    val productionStore=remember(context){SandboxProductionPortfolioStore(context)}
    val store=remember(context){EmpireSimulationScenarioStore(context)}
    var saved by remember(store){mutableStateOf(emptyList<SavedSimulationScenario>())}
    LaunchedEffect(store) {
        try { saved=store.list() } catch(e:Exception) { error="Could not read saved scenarios: ${e.message}" }
    }
    LaunchedEffect(productionStore) {
        try { portfolio=productionStore.load();portfolioLoaded=true } catch(e:Exception) { error="Could not load studio productions: ${e.message}" }
    }
    fun snapshot()=EmpireSimulationSpec(title.trim(),actor,actress,director,story?.genre ?: genre,story,
        target,crew,day,screens,rivals,demand,festival,openingPrice,laterPrice,reach,window,response,extra,delay,rights,direct,seed,runs,assetSnapshot,equipmentSnapshot,stageQuality,streamingWindow)
    fun restore(spec:EmpireSimulationSpec) {
        title=spec.title;actor=spec.actor;actress=spec.actress;director=spec.director;story=spec.story;genre=spec.genre
        target=spec.targetBudget;crew=spec.crew;day=spec.releaseDay;screens=spec.availableScreens;rivals=spec.competitors
        demand=spec.demandPercent;festival=spec.holiday;openingPrice=spec.openingPrice;laterPrice=spec.laterPrice
        reach=spec.reach;window=spec.window;response=spec.incident;extra=spec.extraExpense;delay=spec.additionalDelay
        rights=spec.rightsFee;streamingWindow=spec.streamingWindowDays;direct=spec.directStreaming;seed=spec.seed;runs=spec.repetitions;assetSnapshot=spec.campusAssets;equipmentSnapshot=spec.equipmentSettings;stageQuality=spec.stageQuality
        report=null;comparison=null;baseline=null;error="";notice="Loaded ${spec.title}";advanced=true
    }
    fun savePortfolio(next:SandboxProductionPortfolio):Boolean=try {
        if(portfolioLoaded && productionStore.save(next)){portfolio=next;true}else false
    } catch(e:Exception){false}
    fun newProduction() {
        val next=portfolio.add(snapshot())
        if(savePortfolio(next)) {
            activeProjectId=next.projects.first().id;portfolioOpen=true;error=""
        } else error="Could not save new production session."
    }
    val scope=rememberCoroutineScope()
    if(campusOpen) { EmpireSimulationCampus(onBack={campusOpen=false},modifier=modifier,scenarioGenre=story?.genre ?: genre,portfolio=portfolio); return }
    if(portfolioOpen){
        val active=portfolio.projects.firstOrNull { it.id==activeProjectId }
        if(active!=null){
            SandboxProductionScreen(active.session,onChange={savePortfolio(portfolio.update(active.id,it))},onBack={activeProjectId=null},
                onSaveScenario={ spec ->
                    try { if(store.save(spec)){saved=store.list();true}else false }catch(e:Exception){false}
                },modifier=modifier,settledResult=portfolio.settled[active.id],sharedResources=portfolio.resourceLimits.enabled||portfolio.calendarEnabled,
                studioDay=portfolio.studioDay.takeIf { portfolio.calendarEnabled },projectedReleaseDay=portfolio.expectedReleaseDay(active),liveRelease=portfolio.liveReleases[active.id],onManageDistribution={action->
                    val next=portfolio.manageDistribution(active.id,action)
                    if(next==null)false else savePortfolio(next)
                })
        }else{
            SandboxProductionPortfolioScreen(portfolio,onUpdate={savePortfolio(it)},onOpen={activeProjectId=it},
                onBack={portfolioOpen=false;activeProjectId=null},modifier=modifier,onCampus={campusOpen=true})
        }
        return
    }
    Column(modifier.fillMaxSize().background(CinemaPalette.BackgroundBrush).verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement=Arrangement.spacedBy(10.dp)) {
        TextButton(onClick=onBack){Text("‹ Cinema Empire")}
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            Text("Simulation Mode",style=MaterialTheme.typography.headlineMedium,color=CinemaPalette.Gold,modifier=Modifier.weight(1f))
            Text("∞ CC",style=MaterialTheme.typography.headlineSmall,color=EmpireMint)
        }
        Text("All talent and stories unlocked. No career progress, funding or booking limits.",style=MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick={portfolioOpen=true;activeProjectId=null},enabled=!busy&&portfolioLoaded,
            modifier=Modifier.fillMaxWidth().testTag("simulation-resume-production")){
            Text("Studio productions (${portfolio.projects.size})")
        }
        OutlinedButton(onClick={campusOpen=true},enabled=!busy,modifier=Modifier.fillMaxWidth().testTag("simulation-open-campus")) {Text("3D studio builder")}
        OutlinedButton(onClick={
            try {
                val current=campusStore.load()
                val setup=campusStore.loadEquipmentSettings().filterKeys { it in current.sandboxReadyRoles() }
                assetSnapshot=current;equipmentSnapshot=setup;report=null;comparison=null;notice="Campus snapshot attached";error=""
            }
            catch(e:Exception){error="Could not load sandbox campus: ${e.message}"}
        },enabled=!busy,modifier=Modifier.fillMaxWidth().testTag("simulation-use-campus")) {Text("Use current campus assets")}
        assetSnapshot?.let { assets ->
            Text("Campus snapshot · ${assets.sandboxReadyRoles().size} in-house departments",color=EmpireMint)
            if(equipmentSnapshot.isNotEmpty()){
                val adjustment=sandboxEquipmentQualityAdjustment(equipmentSnapshot,assets,story?.genre ?: genre)
                Text("${equipmentSnapshot.size} equipment setups · Quality adjustment ${if(adjustment>0) "+" else ""}$adjustment",color=EmpireMint,modifier=Modifier.testTag("simulation-equipment-fit"))
                TextButton(onClick={equipmentSnapshot=emptyMap();report=null;comparison=null},enabled=!busy){Text("Ignore equipment settings")}
            }
            Text("Film costs exclude sandbox construction and upkeep. Unequipped departments use your selected external crew. Saved scenarios preserve this snapshot.",style=MaterialTheme.typography.bodySmall)
            TextButton(onClick={assetSnapshot=null;equipmentSnapshot=emptyMap();report=null;comparison=null;notice="Campus snapshot removed"},enabled=!busy){Text("Detach campus snapshot")}
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick={
                try {
                    if(store.save(snapshot())) { saved=store.list();notice="Scenario saved";error="" }
                    else error="Scenario could not be saved."
                } catch(e:Exception){error="Scenario could not be saved: ${e.message}"}
            },enabled=!busy && title.isNotBlank(),modifier=Modifier.weight(1f).testTag("simulation-save")) {Text("Save scenario")}
            OutlinedButton(onClick={picker="saved"},enabled=!busy&&saved.isNotEmpty(),
                modifier=Modifier.weight(1f).testTag("simulation-load")) {Text("Saved (${saved.size})")}
        }
        if(notice.isNotBlank()) Text(notice,color=EmpireMint,style=MaterialTheme.typography.labelMedium)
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
                Text("${story!!.genre.name.lowercase()} · ${CineCredits.lakh(story!!.fee)} rights",style=MaterialTheme.typography.bodySmall)
                TextButton(onClick={story=null}){Text("Use original story")}
            } else SimulationChoices("Original story genre",Genre.entries.toList(),genre,{it.name.lowercase().replaceFirstChar(Char::titlecase)}){genre=it}
            SimulationChoices("Crew",listOf(CraftInvestment.FREELANCE,CraftInvestment.OUTSOURCED),crew,{it.sourceLabel}){crew=it}
            SimulationNumber("Budget target (K CC) · comparison only",target,10_000_000,{target=it})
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
            SimulationNumber("Additional expense (K CC)",extra,10_000_000,{extra=it})
            SimulationNumber("Additional release delay (days)",delay,3650,{delay=it})
            SimulationNumber("Guaranteed streaming rights (K CC)",rights,10_000_000,{rights=it})
            Row(verticalAlignment=Alignment.CenterVertically){Checkbox(direct,{direct=it});Text("Direct to streaming (no theatres)")}
            if(rights>0&&!direct)SimulationChoices("Streaming payment after release",listOf(0,28,56,90),streamingWindow,{if(it==0)"Premiere" else "$it days"}){streamingWindow=it}
            SimulationNumber("Random seed",seed,999_999_999,{seed=it})
        }
        Button(onClick={newProduction()},enabled=!busy&&portfolioLoaded&&title.isNotBlank(),modifier=Modifier.fillMaxWidth().testTag("simulation-play-production")){
            Text("Play interactive production")
        }
        if(stageQuality!=0)Text("Saved production quality adjustment: ${if(stageQuality>0) "+" else ""}$stageQuality",style=MaterialTheme.typography.bodySmall)
        SimulationChoices("Number of runs",listOf(1,10,50),runs,{"$it"}){runs=it}
        OutlinedButton(onClick={picker="baseline"},enabled=!busy&&saved.isNotEmpty(),
            modifier=Modifier.fillMaxWidth().testTag("simulation-baseline")){
            Text(baseline?.let { "Compare against: ${it.spec.title}" } ?: "Choose saved comparison baseline")
        }
        baseline?.let { control ->
            Text("Matched date, demand, competitors, screens, prices, incident and release mode from ${control.spec.title}. Both trials use the selected seed and run count.",style=MaterialTheme.typography.bodySmall)
            TextButton(onClick={baseline=null;comparison=null},enabled=!busy){Text("Clear comparison")}
        }
        Button(onClick={
            val spec=snapshot()
            val control=baseline?.spec
            busy=true;error="";report=null;comparison=null
            scope.launch {
                try {
                    if(control==null) report=withContext(Dispatchers.Default){EmpireSimulationEngine.run(spec)}
                    else {
                        val pair=withContext(Dispatchers.Default){EmpireSimulationEngine.compare(control,spec)}
                        comparison=pair;report=pair.challenger
                    }
                }
                catch(e:kotlinx.coroutines.CancellationException){throw e}
                catch(e:Exception){error=e.message ?: "Simulation could not finish."}
                finally {busy=false}
            }
        },enabled=!busy&&title.isNotBlank(),modifier=Modifier.fillMaxWidth().testTag("simulation-run")){
            Text(if(busy) "Simulating…" else if(baseline!=null) "Run matched comparison" else "Run movie simulation")
        }
        if(error.isNotBlank()) Text(error,color=MaterialTheme.colorScheme.error)
        comparison?.let { pair ->
            EmpirePanel(Modifier.fillMaxWidth(),accent=CinemaPalette.Gold) {
                Text("Matched comparison",style=MaterialTheme.typography.titleLarge,modifier=Modifier.testTag("simulation-comparison-result"))
                Text("${pair.deltas.size} paired trials · Same seed and release conditions",style=MaterialTheme.typography.labelMedium)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(pair.baseline.spec.title,style=MaterialTheme.typography.titleMedium,maxLines=2)
                        Text("Baseline profit",style=MaterialTheme.typography.labelSmall)
                        Text("${CineCredits.lakh(pair.baseline.meanProfit)}",color=CinemaPalette.Gold,style=MaterialTheme.typography.headlineSmall)
                        Text("Avg quality ${pair.baseline.samples.map { it.quality }.average().toInt()}")
                    }
                    Column(Modifier.weight(1f)) {
                        Text(pair.challenger.spec.title,style=MaterialTheme.typography.titleMedium,maxLines=2)
                        Text("Challenger profit",style=MaterialTheme.typography.labelSmall)
                        Text("${CineCredits.lakh(pair.challenger.meanProfit)}",color=CinemaPalette.Gold,style=MaterialTheme.typography.headlineSmall)
                        Text("Avg quality ${pair.challenger.samples.map { it.quality }.average().toInt()}")
                    }
                }
                HorizontalDivider()
                EmpireMetric("Average profit difference","${CineCredits.lakh(pair.averageDelta)}",
                    if(pair.averageDelta>=0) EmpireMint else EmpireCoral,Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth().height(12.dp)) {
                    if(pair.wins>0)Box(Modifier.weight(pair.wins.toFloat()).fillMaxHeight().background(EmpireMint))
                    if(pair.ties>0)Box(Modifier.weight(pair.ties.toFloat()).fillMaxHeight().background(CinemaPalette.Gold))
                    if(pair.losses>0)Box(Modifier.weight(pair.losses.toFloat()).fillMaxHeight().background(EmpireCoral))
                }
                Text("Challenger: ${pair.wins} better · ${pair.ties} tied · ${pair.losses} worse")
                Text("Independent trials, not simultaneously competing films.",style=MaterialTheme.typography.labelSmall)
            }
        }
        report?.let { result ->
            val one=result.samples.first()
            EmpirePanel(Modifier.fillMaxWidth(),accent=EmpireMint) {
                Text(result.spec.title,style=MaterialTheme.typography.titleLarge)
                Text("${result.samples.size} run(s) · Seed ${result.spec.seed}",style=MaterialTheme.typography.labelMedium)
                if(result.spec.stageQuality!=0)Text("Production decisions · ${if(result.spec.stageQuality>0) "+" else ""}${result.spec.stageQuality} quality points",color=EmpireMint)
                if(result.spec.equipmentSettings.isNotEmpty()){
                    val adjustment=sandboxEquipmentQualityAdjustment(result.spec.equipmentSettings,result.spec.campusAssets,result.spec.genre)
                    Text("Equipment brief match · ${if(adjustment>0) "+" else ""}$adjustment quality points",color=EmpireMint)
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    EmpireMetric("Average profit","${CineCredits.lakh(result.meanProfit)}",if(result.meanProfit>=0) EmpireMint else EmpireCoral,Modifier.weight(1f))
                    EmpireMetric("Profitable","${result.profitable}/${result.samples.size}",EmpireMint,Modifier.weight(1f))
                }
                Text("Within target: ${result.withinTarget}/${result.samples.size} · Range ${CineCredits.lakh(result.samples.minOf { it.profit })} to ${CineCredits.lakh(result.samples.maxOf { it.profit })}")
                HorizontalDivider()
                Text("Run 1 · ${empireCalendarDate(one.releaseDay)}",style=MaterialTheme.typography.titleMedium)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    EmpireMetric("Quality","${one.quality}/100",CinemaPalette.Gold,Modifier.weight(1f))
                    EmpireMetric("Gross","${CineCredits.lakh(one.gross)}",CinemaPalette.Gold,Modifier.weight(1f))
                }
                Text("Studio share ${CineCredits.lakh(one.studioShare)} · Rights ${CineCredits.lakh(one.rights)}")
                Text("Movie costs ${CineCredits.lakh(one.cost)} · Profit ${CineCredits.lakh(one.profit)}")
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
    if(picker=="saved" || picker=="baseline") {
        val chooseBaseline=picker=="baseline"
        AlertDialog(onDismissRequest={picker=""},title={Text(if(chooseBaseline) "Choose baseline" else "Saved scenarios")},text={
            LazyColumn(Modifier.fillMaxWidth().height(320.dp)) {
                items(saved,key={it.id}) { item ->
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                        TextButton(onClick={
                            if(chooseBaseline){baseline=item;notice="Baseline selected"} else restore(item.spec)
                            picker=""
                        },modifier=Modifier.weight(1f).testTag(
                            if(chooseBaseline) "simulation-select-baseline-${item.id}" else "simulation-select-saved-${item.id}"
                        )) {
                            Column(Modifier.fillMaxWidth()) {
                                Text(item.spec.title,style=MaterialTheme.typography.titleMedium)
                                Text("${item.spec.actor.displayName} · ${item.spec.genre.name.lowercase()} · ${empireCalendarDate(item.spec.releaseDay)}",style=MaterialTheme.typography.labelSmall)
                            }
                        }
                        if(!chooseBaseline) TextButton(onClick={deleting=item;picker=""}){Text("Delete")}
                    }
                    HorizontalDivider()
                }
            }
        },confirmButton={TextButton(onClick={picker=""}){Text("Close")}})
    }
    deleting?.let { item ->
        AlertDialog(onDismissRequest={deleting=null},title={Text("Delete saved scenario?")},
            text={Text(item.spec.title)},
            confirmButton={TextButton(onClick={
                try {
                    if(store.delete(item.id)) {
                        saved=store.list()
                        if(baseline?.id==item.id)baseline=null
                        notice="Scenario deleted";error=""
                    } else error="Could not delete scenario."
                } catch(e:Exception) {error="Could not delete scenario: ${e.message}"}
                deleting=null
            }){Text("Delete")}},dismissButton={TextButton(onClick={deleting=null}){Text("Cancel")}})
    }
    when(picker) {
        "actor" -> SimulationPicker("All actors",actors,{"${it.displayName} · ${CineCredits.lakh(it.fee)}"},{actor=it},{picker=""})
        "actress" -> SimulationPicker("All actresses",actresses,{"${it.displayName} · ${CineCredits.lakh(it.fee)}"},{actress=it},{picker=""})
        "director" -> SimulationPicker("All directors",directors,{"${it.displayName} · ${CineCredits.lakh(it.fee)}"},{director=it},{picker=""})
        "story" -> SimulationPicker("All stories",stories,{"${it.title} · ${it.genre.name.lowercase()} · ${CineCredits.lakh(it.fee)}"},{story=it;genre=it.genre},{picker=""})
    }
}
