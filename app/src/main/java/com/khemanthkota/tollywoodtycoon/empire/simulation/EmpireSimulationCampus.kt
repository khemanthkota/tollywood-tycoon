package com.khemanthkota.tollywoodtycoon.empire

import android.content.Context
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.khemanthkota.tollywoodtycoon.ui.theme.CinemaPalette
import org.json.JSONObject

internal class EmpireSandboxCampusStore(context:Context) {
    private val prefs=context.getSharedPreferences("cinema_empire_sandbox_campus_v1",Context.MODE_PRIVATE)
    fun load():CraftAssets {
        val raw=prefs.getString("campus",null) ?: return CraftAssets()
        val root=JSONObject(raw)
        require(root.getInt("version")==1) { "Unsupported sandbox campus version." }
        return CraftAssets.decode(root.getJSONObject("assets"))
    }
    fun loadLayout():SandboxCampusLayout = prefs.getString("layout",null)?.let {
        SandboxCampusLayout.decode(JSONObject(it))
    } ?: SandboxCampusLayout()
    fun loadEquipmentSettings():Map<FilmCraft,SandboxEquipmentSample> =
        decodeSandboxEquipmentSettings(prefs.getString("equipmentSettings",null)?.let(::JSONObject))
    fun saveEquipmentSettings(settings:Map<FilmCraft,SandboxEquipmentSample>):Boolean =
        prefs.edit().putString("equipmentSettings",encodeSandboxEquipmentSettings(settings).toString()).commit()
    fun saveLayout(layout:SandboxCampusLayout):Boolean = prefs.edit().putString("layout",layout.encode().toString()).commit()
    fun save(assets:CraftAssets):Boolean = prefs.edit().putString("campus",
        JSONObject().put("version",1).put("assets",assets.encode()).toString()).commit()
}

@Composable
private fun SandboxTierPicker(role:FilmCraft,kind:CraftAssetKind,assets:CraftAssets,onSet:(CraftCapability?)->Unit) {
    val current=assets.level(role,kind)
    Text(kind.label+" · "+(current?.label ?: "Not built"),style=MaterialTheme.typography.titleSmall)
    Text(kind.description(role),style=MaterialTheme.typography.bodySmall)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
        FilterChip(selected=current==null,onClick={onSet(null)},modifier=Modifier.testTag("sandbox-tier-${kind.name}-NONE"),label={Text("None")})
        CraftCapability.entries.forEach { tier ->
            FilterChip(selected=current==tier,onClick={onSet(tier)},modifier=Modifier.testTag("sandbox-tier-${kind.name}-${tier.name}"),label={Text(tier.label)})
        }
    }
}

@Composable
internal fun EmpireSimulationCampus(onBack:()->Unit,modifier:Modifier=Modifier,scenarioGenre:Genre=Genre.DRAMA,portfolio:SandboxProductionPortfolio=SandboxProductionPortfolio()) {
    BackHandler(onBack=onBack)
    val context=LocalContext.current
    val store=remember(context){EmpireSandboxCampusStore(context)}
    val loaded=remember(store){runCatching { store.load() }}
    var assets by remember(store){mutableStateOf(loaded.getOrDefault(CraftAssets()))}
    var error by remember(store){mutableStateOf(loaded.exceptionOrNull()?.message ?: "")}
    val loadedLayout=remember(store){runCatching { store.loadLayout() }}
    var layout by remember(store){mutableStateOf(loadedLayout.getOrDefault(SandboxCampusLayout()))}
    var moving by remember { mutableStateOf<FilmCraft?>(null) }
    var resetLayout by remember { mutableStateOf(false) }
    var layoutNotice by remember { mutableStateOf(loadedLayout.exceptionOrNull()?.message ?: "") }
    var role by remember { mutableStateOf<FilmCraft?>(null) }
    var operating by remember { mutableStateOf<FilmCraft?>(null) }
    val equipmentLoaded=remember(store){runCatching { store.loadEquipmentSettings() }}
    var equipmentSettings by remember(store){mutableStateOf(equipmentLoaded.getOrDefault(emptyMap()))}
    var district by remember { mutableStateOf<EmpireCampusBuilding?>(null) }
    var preset by remember { mutableStateOf(false) }
    var clear by remember { mutableStateOf(false) }
    var animate by remember { mutableStateOf(false) }
    val reservations=remember(portfolio){portfolio.resourceSchedule.campusBookings}
    val reservedCrafts=reservations.map { it.craft }.toSet()
    val titles=portfolio.projects.associate { it.id to it.session.base.title }
    val bookingView=portfolio.resourceLimits.campusBookings
    val visibleActive=if(bookingView) reservedCrafts.intersect(assets.sandboxReadyRoles()) else if(animate)assets.sandboxReadyRoles() else emptySet()
    fun update(next:CraftAssets) {
        if(loaded.isFailure){error="Existing sandbox could not be loaded. No changes saved.";return}
        try {
            if(store.save(next)){assets=next;error=""}else error="Unable to save campus."
        }catch(e:Exception){error=e.message ?: "Unable to save campus."}
    }
    fun applyLayout(next:SandboxCampusLayout) {
        if(loadedLayout.isFailure){layoutNotice="Existing layout could not be loaded. No changes saved.";return}
        try {
            if(store.saveLayout(next)){layout=next;moving=null;layoutNotice="Layout saved"}
            else layoutNotice="Unable to save layout."
        } catch(e:Exception){layoutNotice=e.message ?: "Unable to save layout."}
    }
    fun choosePlot(craft:FilmCraft) {
        val selected=moving
        if(selected==null) role=craft
        else if(selected==craft){moving=null;layoutNotice="Move cancelled"}
        else applyLayout(layout.swap(selected,craft))
    }
    Column(modifier.fillMaxSize().background(CinemaPalette.BackgroundBrush).verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            TextButton(onClick=onBack,modifier=Modifier.testTag("sandbox-back")){Text("‹ Simulation")}
            Spacer(Modifier.weight(1f))
            Text("∞ CC",color=EmpireMint,style=MaterialTheme.typography.titleLarge)
        }
        if(moving!=null) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Text("Moving ${moving?.campusLabel}",color=EmpireMint,modifier=Modifier.weight(1f))
                TextButton(onClick={moving=null;layoutNotice="Move cancelled"},modifier=Modifier.testTag("sandbox-cancel-move")){Text("Cancel")}
            }
            Text("Tap open ground or another plot to swap.",style=MaterialTheme.typography.bodySmall)
        }
        EmpireFilmCityCampus("Sandbox studio","Choose a district",assets=assets,
            onBuilding={district=it},onCraft={choosePlot(it)},layout=layout.facilities(),
            placementSelection=moving,placementFeedback=layoutNotice,onGroundTap={ point ->
                moving?.let { craft ->
                    val next=layout.move(craft,point.x,point.z)
                    if(next==null) layoutNotice="Choose clear ground away from roads and buildings."
                    else applyLayout(next)
                }
            },
            animateActivity=animate,activeCrafts=visibleActive)
        if(layoutNotice.isNotBlank()) Text(layoutNotice,color=EmpireMint,style=MaterialTheme.typography.labelSmall)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            EmpireMetric("Facilities","${FilmCraft.entries.count { assets.level(it,CraftAssetKind.FACILITY)!=null }}/${FilmCraft.entries.size}",
                CinemaPalette.Gold,Modifier.weight(1f))
            EmpireMetric("Equipped departments","${assets.sandboxReadyRoles().size}",EmpireMint,Modifier.weight(1f))
        }
        if(bookingView){
            Text("${reservedCrafts.size} ${if(reservedCrafts.size==1)"department" else "departments"} reserved for ${if(portfolio.calendarEnabled)empireCalendarDate(portfolio.studioDay) else "next studio tick"}",color=EmpireMint,modifier=Modifier.testTag("sandbox-campus-bookings"))
            if(reservedCrafts.any { it !in assets.sandboxReadyRoles() })Text("Some reservations use older movie snapshots; those assets are not built in the current layout.",style=MaterialTheme.typography.bodySmall,color=CinemaPalette.Gold)
        }
        Text("Tap any plot to build, equip or move it. Changes save automatically.",
            style=MaterialTheme.typography.bodySmall)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick={preset=true},modifier=Modifier.weight(1f).testTag("sandbox-build-all")){Text("Build all")}
            OutlinedButton(onClick={clear=true},modifier=Modifier.weight(1f).testTag("sandbox-clear")){Text("Clear")}
        }
        TextButton(onClick={resetLayout=true},enabled=moving==null,modifier=Modifier.testTag("sandbox-reset-layout")){Text("Reset layout")}
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            Switch(checked=animate,onCheckedChange={animate=it})
            Text(if(bookingView)"Animate reserved teams" else "Preview studio activity",Modifier.padding(start=8.dp))
        }
        Text("Movies use the campus snapshot selected during planning. Changes only affect future snapshots; career saves are unaffected.",
            style=MaterialTheme.typography.bodySmall)
        if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
    }
    district?.let { item ->
        AlertDialog(onDismissRequest={district=null},title={Text(item.title)},text={
            Column(Modifier.heightIn(max=300.dp).verticalScroll(rememberScrollState())) {
                item.crafts.sortedBy { it.ordinal }.forEach { craft ->
                    TextButton(onClick={district=null;choosePlot(craft)},modifier=Modifier.fillMaxWidth()){Text(craft.campusLabel+if(craft in reservedCrafts)" · Reserved" else "")}
                }
            }
        },confirmButton={TextButton(onClick={district=null}){Text("Close")}})
    }
    role?.let { craft ->
        val facility=assets.level(craft,CraftAssetKind.FACILITY)
        val equipment=assets.level(craft,CraftAssetKind.EQUIPMENT)
        AlertDialog(onDismissRequest={role=null},title={Text(craft.campusLabel)},text={
            Column(Modifier.heightIn(max=420.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                OutlinedButton(onClick={role=null;moving=craft;layoutNotice=""},modifier=Modifier.fillMaxWidth().testTag("sandbox-move-facility")){Text("Move / swap plot")}
                if(craft.sandboxEquipmentType()!=null) {
                    Button(onClick={role=null;operating=craft},enabled=facility!=null&&equipment!=null,
                        modifier=Modifier.fillMaxWidth().testTag("sandbox-open-equipment")){Text("Operate equipment")}
                }
                if(bookingView){
                    val owner=reservations.firstOrNull { it.craft==craft }?.projectId
                    Text(if(owner!=null)"Reserved: ${titles[owner] ?: owner}" else if(craft in assets.sandboxReadyRoles())"Available for next tick" else "Not equipped for in-house production",color=EmpireMint,modifier=Modifier.testTag("sandbox-campus-booking-detail"))
                }
                EmpireFacilityModelPreview(craft,facility,equipment,active=craft in visibleActive)
                SandboxTierPicker(craft,CraftAssetKind.FACILITY,assets){update(assets.sandboxSetTier(craft,CraftAssetKind.FACILITY,it))}
                HorizontalDivider()
                SandboxTierPicker(craft,CraftAssetKind.EQUIPMENT,assets){update(assets.sandboxSetTier(craft,CraftAssetKind.EQUIPMENT,it))}
                Text("No payment required in sandbox mode.",color=EmpireMint,style=MaterialTheme.typography.labelSmall)
                if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
            }
        },confirmButton={TextButton(onClick={role=null},modifier=Modifier.testTag("sandbox-close-facility")){Text("Done")}})
    }
    operating?.let { craft ->
        val level=assets.level(craft,CraftAssetKind.EQUIPMENT)
        if(level!=null && assets.level(craft,CraftAssetKind.FACILITY)!=null)
            SandboxEquipmentWorkbench(craft,level,onClose={operating=null},genre=scenarioGenre,saved=equipmentSettings[craft],
                onApply={ sample ->
                    if(equipmentLoaded.isFailure) false else runCatching {
                        val next=equipmentSettings+(craft to sample)
                        if(store.saveEquipmentSettings(next)){equipmentSettings=next;true}else false
                    }.getOrDefault(false)
                })
    }
    if(preset) AlertDialog(onDismissRequest={preset=false},title={Text("Build and equip all 29 departments")},
        text={Column {
            Text("Replace the current sandbox campus with a complete studio at the selected tier.")
            CraftCapability.entries.forEach { tier ->
                TextButton(onClick={update(sandboxFullCampus(tier));preset=false},modifier=Modifier.fillMaxWidth().testTag("sandbox-preset-${tier.name}")){Text(tier.label)}
            }
        }},confirmButton={TextButton(onClick={preset=false}){Text("Cancel")}})
    if(resetLayout) AlertDialog(onDismissRequest={resetLayout=false},title={Text("Reset original layout?")},
        text={Text("Buildings and equipment stay owned. Only plot locations return to their defaults.")},
        confirmButton={TextButton(onClick={applyLayout(SandboxCampusLayout());resetLayout=false},modifier=Modifier.testTag("sandbox-confirm-reset-layout")){Text("Reset")}},
        dismissButton={TextButton(onClick={resetLayout=false}){Text("Cancel")}})
    if(clear)AlertDialog(onDismissRequest={clear=false},title={Text("Clear sandbox campus?")},
        text={Text("Remove every sandbox building and equipment item. Saved movie scenario snapshots and careers will remain unchanged.")},
        confirmButton={TextButton(onClick={update(CraftAssets());clear=false}){Text("Clear campus")}},
        dismissButton={TextButton(onClick={clear=false}){Text("Cancel")}})
}
