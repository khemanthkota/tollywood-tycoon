package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.PI

/** Local practice controls, not a change to production accounting or career progress. */
internal enum class SandboxEquipmentType(val title:String,val first:String,val second:String,val action:String) {
    CAMERA("Camera rig","Pan angle","Focal length","Record"),
    LIGHT("Studio lighting","Intensity","Warmth","Switch on"),
    AUDIO("Sound console","Input gain","Monitor level","Start monitoring"),
    EDIT("Edit workstation","Timeline position","Playback speed","Play"),
    GRADE("Grading display","Exposure","Saturation","Preview");
    fun firstLabel(v:Float):String=when(this){
        CAMERA -> "${(-90+180*v).roundToInt()}°"
        LIGHT,AUDIO,GRADE,EDIT -> "${(v*100).roundToInt()}%"
    }
    fun secondLabel(v:Float):String=when(this){
        CAMERA -> "${(24+61*v).roundToInt()} mm"
        LIGHT -> "${(6500-3800*v).roundToInt()} K"
        EDIT -> "${((.5f+1.5f*v)*10).roundToInt()/10f}×"
        AUDIO,GRADE -> "${(v*100).roundToInt()}%"
    }
}
internal fun FilmCraft.sandboxEquipmentType():SandboxEquipmentType?=when(this){
    FilmCraft.CINEMATOGRAPHY,FilmCraft.CAMERA_OPERATIONS -> SandboxEquipmentType.CAMERA
    FilmCraft.LIGHTING -> SandboxEquipmentType.LIGHT
    FilmCraft.PRODUCTION_SOUND,FilmCraft.MUSIC,FilmCraft.SOUND_DESIGN,FilmCraft.DUBBING,FilmCraft.SINGING -> SandboxEquipmentType.AUDIO
    FilmCraft.EDITING -> SandboxEquipmentType.EDIT
    FilmCraft.COLOR_GRADING -> SandboxEquipmentType.GRADE
    else -> null
}
internal data class SandboxEquipmentSample(val first:Float,val second:Float)
internal data class SandboxEquipmentState(
    val first:Float=.5f,val second:Float=.5f,val running:Boolean=false,val samples:Int=0,
    val lastSample:SandboxEquipmentSample?=null
){
    fun adjustFirst(value:Float)=if(value.isFinite())copy(first=value.coerceIn(0f,1f))else this
    fun adjustSecond(value:Float)=if(value.isFinite())copy(second=value.coerceIn(0f,1f))else this
    fun toggle()=copy(running=!running)
    fun capture()=if(running&&samples<Int.MAX_VALUE)copy(samples=samples+1,lastSample=SandboxEquipmentSample(first,second))else this
    fun signal(phase:Float):Float=if(!running)0f else
        (first*(.58f+.42f*sin(phase*2f*PI.toFloat()*3f).let { kotlin.math.abs(it) })).coerceIn(0f,1f)
}

@Composable
internal fun SandboxEquipmentWorkbench(craft:FilmCraft,level:CraftCapability,onClose:()->Unit,
    genre:Genre=Genre.DRAMA,saved:SandboxEquipmentSample?=null,
    onApply:((SandboxEquipmentSample)->Boolean)?=null) {
    val type=craft.sandboxEquipmentType() ?: return
    val brief=type.brief(genre)
    var state by remember(craft){mutableStateOf(saved?.let { SandboxEquipmentState(first=it.first,second=it.second) } ?: SandboxEquipmentState())}
    var notice by remember(craft){mutableStateOf("")}
    Dialog(onDismissRequest=onClose,properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                    Text(type.title,style=MaterialTheme.typography.headlineSmall,modifier=Modifier.weight(1f))
                    TextButton(onClick=onClose,modifier=Modifier.testTag("sandbox-equipment-close")){Text("Done")}
                }
                Text("${level.label} · ${if(state.running) "Running" else "Standby"}",color=EmpireMint,modifier=Modifier.testTag("sandbox-equipment-status"))
                EmpireSandboxEquipmentScene(craft,level,type,state,Modifier.fillMaxWidth().height(238.dp))
                Text("${genre.name.lowercase().replaceFirstChar { it.titlecase() }} director brief: ${type.firstLabel(brief.first)} · ${type.secondLabel(brief.second)}",style=MaterialTheme.typography.labelMedium)
                Text("${type.first} · ${type.firstLabel(state.first)}")
                Slider(value=state.first,onValueChange={state=state.adjustFirst(it)},modifier=Modifier.testTag("sandbox-equipment-first"))
                Text("${type.second} · ${type.secondLabel(state.second)}")
                Slider(value=state.second,onValueChange={state=state.adjustSecond(it)},modifier=Modifier.testTag("sandbox-equipment-second"))
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    Button(onClick={state=state.toggle()},modifier=Modifier.weight(1f).testTag("sandbox-equipment-power")){
                        Text(if(state.running)"Stop" else type.action)
                    }
                    OutlinedButton(onClick={state=state.capture()},enabled=state.running,modifier=Modifier.weight(1f).testTag("sandbox-equipment-capture")){
                        Text("Log settings")
                    }
                }
                Text("Samples logged: ${state.samples}",modifier=Modifier.testTag("sandbox-equipment-samples"))
                state.lastSample?.let { Text("Last: ${type.firstLabel(it.first)} · ${type.secondLabel(it.second)}",style=MaterialTheme.typography.labelMedium) }
                TextButton(onClick={state=SandboxEquipmentState()},modifier=Modifier.testTag("sandbox-equipment-reset")){Text("Reset controls")}
                if(onApply!=null) {
                    Button(onClick={
                        state.lastSample?.let { sample ->
                            notice=if(onApply(sample))"Applied to sandbox studio" else "Could not save equipment setup"
                        }
                    },enabled=state.lastSample!=null,modifier=Modifier.fillMaxWidth().testTag("sandbox-equipment-apply")){Text("Use logged settings in movie")}
                    if(notice.isNotBlank())Text(notice,modifier=Modifier.testTag("sandbox-equipment-applied"),color=EmpireMint)
                    Text("Log settings while equipment is running. A close match to the illustrative director brief adds one quality point for this equipment type; a distant match subtracts one. Attach the campus to use the saved setup.",style=MaterialTheme.typography.bodySmall)
                } else Text("Practice session only. Changes don't alter career saves.",style=MaterialTheme.typography.bodySmall)
            }
        }
    }
}
