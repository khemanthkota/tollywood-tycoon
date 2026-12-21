package com.khemanthkota.tollywoodtycoon.content

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin

/** Independent local preview and opt-in visual scene replacements. */
@Composable
internal fun ModelLibraryPanel() {
    val context=LocalContext.current
    val store=remember(context) { ModelPreviewStore(context) }
    val scope=rememberCoroutineScope()
    var slotName by rememberSaveable { mutableStateOf(ModelSlot.BUILDING.name) }
    val slot=ModelSlot.valueOf(slotName)
    var pending by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var mesh by remember { mutableStateOf<StaticModelPreview.Mesh?>(null) }
    var damaged by remember { mutableStateOf(false) }
    var liveEnabled by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var reload by remember { mutableIntStateOf(0) }
    var confirm by remember { mutableStateOf(false) }

    LaunchedEffect(slot,reload) {
        loading=true
        mesh=null
        damaged=false
        liveEnabled=false
        try {
            val loaded=withContext(Dispatchers.IO) { store.load(slot) to ModelPresentation.isEnabled(context,slot) }
            mesh=loaded.first
            liveEnabled=loaded.second
        }
        catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { damaged=true; message="Stored model is unreadable. Remove this category before re-importing." }
        finally { loading=false }
    }
    val pick=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val target=pending?.let { ModelSlot.valueOf(it) }
        pending=null
        if (uri != null && target != null) {
            busy=true
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        requireNotNull(context.contentResolver.openInputStream(uri)) { "Could not open model" }.use { store.install(target,it) }
                        // A replacement must be reviewed and enabled explicitly.
                        ModelPresentation.setEnabled(context,target,false)
                    }
                    message="Imported and encrypted"
                    reload++
                } catch (e: kotlinx.coroutines.CancellationException) { throw e }
                catch (e: Exception) { message=(e.message ?: "Invalid model").take(160) }
                finally { busy=false }
            }
        }
    }
    val enabled=!busy&&!loading&&pending==null
    Text("3D model library",style=MaterialTheme.typography.titleMedium,color=Color(0xFFFFCF68))
    Text("Import a static, untextured GLB (up to 2 MiB, 8,000 triangles).",style=MaterialTheme.typography.bodySmall,color=Color.White)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
        ModelSlot.entries.forEach { item ->
            FilterChip(selected=slot==item,enabled=enabled,onClick={ slotName=item.name; message="" },
                label={ Text(item.label) })
        }
    }
    if (loading || busy) Text("Checking model…",color=Color.White)
    mesh?.let { current ->
        ModelWireframe(current)
        val eligible=ModelPresentation.eligible(current)
        Text("Scene: ${ModelPresentation.target(slot)}",color=Color.White,style=MaterialTheme.typography.bodySmall)
        if(!eligible) Text("Preview only. Live scenes require at most ${ModelPresentation.MAX_LIVE_TRIANGLES} triangles.",
            color=Color.White,style=MaterialTheme.typography.bodySmall)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
            Text("Use in gameplay",color=Color.White)
            Switch(checked=liveEnabled&&eligible,enabled=enabled&&eligible,modifier=Modifier.testTag("model-use-in-gameplay"),
                onCheckedChange={ selected ->
                    val target=slot
                    busy=true
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO){ModelPresentation.setEnabled(context,target,selected)}
                            liveEnabled=selected
                            message=if(selected) "Enabled for next Cinema Empire session" else "Built-in scene restored"
                        } catch(e:kotlinx.coroutines.CancellationException){throw e}
                        catch(_:Exception){message="Could not change scene preference"}
                        finally{busy=false}
                    }
                })
        }
    }
    if (!loading && mesh==null && !damaged) Text("No ${slot.label.lowercase()} model imported.",color=Color.White)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly) {
        TextButton(enabled=enabled&&!damaged,onClick={ pending=slot.name; pick.launch(arrayOf("*/*")) }) {
            Text(if(mesh==null) "Import GLB" else "Replace GLB",color=Color(0xFFFFCF68))
        }
        if(mesh!=null||damaged) TextButton(enabled=enabled,onClick={ confirm=true }) { Text("Remove",color=Color(0xFFFFCF68)) }
    }
    if(message.isNotEmpty()) Text(message,style=MaterialTheme.typography.bodySmall,color=Color.White)
    if(confirm) AlertDialog(onDismissRequest={confirm=false},title={Text("Remove ${slot.label.lowercase()} preview?")},
        text={Text("Other models, themes, artwork and game saves remain unchanged.")},
        confirmButton={TextButton(onClick={
            confirm=false
            busy=true
            scope.launch {
                try { withContext(Dispatchers.IO){store.remove(slot); ModelPresentation.setEnabled(context,slot,false)}; message="Model removed"; reload++ }
                catch(e:kotlinx.coroutines.CancellationException){throw e}
                catch(_:Exception){message="Could not remove model"}
                finally{busy=false}
            }
        }){Text("Remove")}},dismissButton={TextButton(onClick={confirm=false}){Text("Cancel")}})
}

@Composable
private fun ModelWireframe(mesh:StaticModelPreview.Mesh) {
    var yaw by remember(mesh) { mutableFloatStateOf(35f) }
    var pitch by remember(mesh) { mutableFloatStateOf(25f) }
    Canvas(Modifier.fillMaxWidth().height(200.dp).background(Color(0xFF111927))) {
        val y=yaw.toDouble()*Math.PI/180
        val p=pitch.toDouble()*Math.PI/180
        val cy=cos(y).toFloat(); val sy=sin(y).toFloat()
        val cp=cos(p).toFloat(); val sp=sin(p).toFloat()
        val factor=size.minDimension*.7f
        val a=mesh.coordinates
        fun point(i:Int):Offset {
            val x=a[i]*cy+a[i+2]*sy
            val z=-a[i]*sy+a[i+2]*cy
            val h=a[i+1]*cp-z*sp
            return Offset(center.x+x*factor,center.y-h*factor)
        }
        for(i in a.indices step 9) {
            val v0=point(i); val v1=point(i+3); val v2=point(i+6)
            val color=Color(0xFF75D7DE).copy(alpha=.55f)
            drawLine(color,v0,v1,1f);drawLine(color,v1,v2,1f);drawLine(color,v2,v0,1f)
        }
    }
    Text("${mesh.triangles} triangles · encrypted local preview",color=Color.White,style=MaterialTheme.typography.bodySmall)
    Text("Rotate",color=Color.White); Slider(value=yaw,onValueChange={yaw=it},valueRange=0f..360f)
    Text("Tilt",color=Color.White); Slider(value=pitch,onValueChange={pitch=it},valueRange=-80f..80f)
}
