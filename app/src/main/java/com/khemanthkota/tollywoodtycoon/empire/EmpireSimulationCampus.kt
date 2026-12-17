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
internal fun EmpireSimulationCampus(onBack:()->Unit,modifier:Modifier=Modifier) {
    BackHandler(onBack=onBack)
    val context=LocalContext.current
    val store=remember(context){EmpireSandboxCampusStore(context)}
    val loaded=remember(store){runCatching { store.load() }}
    var assets by remember(store){mutableStateOf(loaded.getOrDefault(CraftAssets()))}
    var error by remember(store){mutableStateOf(loaded.exceptionOrNull()?.message ?: "")}
    var role by remember { mutableStateOf<FilmCraft?>(null) }
    var district by remember { mutableStateOf<EmpireCampusBuilding?>(null) }
    var preset by remember { mutableStateOf(false) }
    var clear by remember { mutableStateOf(false) }
    var animate by remember { mutableStateOf(false) }
    fun update(next:CraftAssets) {
        if(loaded.isFailure){error="Existing sandbox could not be loaded. No changes saved.";return}
        try {
            if(store.save(next)){assets=next;error=""}else error="Unable to save campus."
        }catch(e:Exception){error=e.message ?: "Unable to save campus."}
    }
    Column(modifier.fillMaxSize().background(CinemaPalette.BackgroundBrush).verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            TextButton(onClick=onBack,modifier=Modifier.testTag("sandbox-back")){Text("‹ Simulation")}
            Spacer(Modifier.weight(1f))
            Text("₹ ∞",color=EmpireMint,style=MaterialTheme.typography.titleLarge)
        }
        EmpireFilmCityCampus("Sandbox studio","Choose a district",assets=assets,
            onBuilding={district=it},onCraft={role=it},
            animateActivity=animate,activeCrafts=if(animate) assets.sandboxReadyRoles() else emptySet())
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            EmpireMetric("Facilities","${FilmCraft.entries.count { assets.level(it,CraftAssetKind.FACILITY)!=null }}/${FilmCraft.entries.size}",
                CinemaPalette.Gold,Modifier.weight(1f))
            EmpireMetric("Equipped departments","${assets.sandboxReadyRoles().size}",EmpireMint,Modifier.weight(1f))
        }
        Text("Tap any plot to build, upgrade, downgrade or remove its facility and equipment. Changes save automatically.",
            style=MaterialTheme.typography.bodySmall)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick={preset=true},modifier=Modifier.weight(1f).testTag("sandbox-build-all")){Text("Build all")}
            OutlinedButton(onClick={clear=true},modifier=Modifier.weight(1f).testTag("sandbox-clear")){Text("Clear")}
        }
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            Switch(checked=animate,onCheckedChange={animate=it})
            Text("Preview studio activity",Modifier.padding(start=8.dp))
        }
        Text("Use this campus in movie simulations to test the savings and quality effects of in-house facilities. Career funds and saves are unaffected.",
            style=MaterialTheme.typography.bodySmall)
        if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
    }
    district?.let { item ->
        AlertDialog(onDismissRequest={district=null},title={Text(item.title)},text={
            Column(Modifier.heightIn(max=300.dp).verticalScroll(rememberScrollState())) {
                item.crafts.sortedBy { it.ordinal }.forEach { craft ->
                    TextButton(onClick={district=null;role=craft},modifier=Modifier.fillMaxWidth()){Text(craft.campusLabel)}
                }
            }
        },confirmButton={TextButton(onClick={district=null}){Text("Close")}})
    }
    role?.let { craft ->
        val facility=assets.level(craft,CraftAssetKind.FACILITY)
        val equipment=assets.level(craft,CraftAssetKind.EQUIPMENT)
        AlertDialog(onDismissRequest={role=null},title={Text(craft.campusLabel)},text={
            Column(Modifier.heightIn(max=420.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                EmpireFacilityModelPreview(craft,facility,equipment,active=animate&&craft in assets.sandboxReadyRoles())
                SandboxTierPicker(craft,CraftAssetKind.FACILITY,assets){update(assets.sandboxSetTier(craft,CraftAssetKind.FACILITY,it))}
                HorizontalDivider()
                SandboxTierPicker(craft,CraftAssetKind.EQUIPMENT,assets){update(assets.sandboxSetTier(craft,CraftAssetKind.EQUIPMENT,it))}
                Text("No payment required in sandbox mode.",color=EmpireMint,style=MaterialTheme.typography.labelSmall)
                if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
            }
        },confirmButton={TextButton(onClick={role=null},modifier=Modifier.testTag("sandbox-close-facility")){Text("Done")}})
    }
    if(preset) AlertDialog(onDismissRequest={preset=false},title={Text("Build and equip all 29 departments")},
        text={Column {
            Text("Replace the current sandbox campus with a complete studio at the selected tier.")
            CraftCapability.entries.forEach { tier ->
                TextButton(onClick={update(sandboxFullCampus(tier));preset=false},modifier=Modifier.fillMaxWidth().testTag("sandbox-preset-${tier.name}")){Text(tier.label)}
            }
        }},confirmButton={TextButton(onClick={preset=false}){Text("Cancel")}})
    if(clear)AlertDialog(onDismissRequest={clear=false},title={Text("Clear sandbox campus?")},
        text={Text("Remove every sandbox building and equipment item. Saved movie scenario snapshots and careers will remain unchanged.")},
        confirmButton={TextButton(onClick={update(CraftAssets());clear=false}){Text("Clear campus")}},
        dismissButton={TextButton(onClick={clear=false}){Text("Cancel")}})
}
