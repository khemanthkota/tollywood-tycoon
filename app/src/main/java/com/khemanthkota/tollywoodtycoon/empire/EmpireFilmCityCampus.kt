package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.*

internal enum class EmpireCampusBuilding(val label: String, val title: String, val x: Float, val y: Float, val crafts: Set<FilmCraft>) {
    SOUNDSTAGE("Soundstage", "Soundstage & set workshop", .25f, .20f, setOf(FilmCraft.ART_DIRECTION, FilmCraft.ACTING, FilmCraft.STUNTS, FilmCraft.CHOREOGRAPHY, FilmCraft.SET_CONSTRUCTION, FilmCraft.PROPS, FilmCraft.PRACTICAL_EFFECTS)),
    CAMERA("Camera", "Camera & lighting", .75f, .20f, setOf(FilmCraft.CINEMATOGRAPHY, FilmCraft.CAMERA_OPERATIONS, FilmCraft.LIGHTING)),
    SOUND("Sound", "Sound & music studio", .17f, .48f, setOf(FilmCraft.PRODUCTION_SOUND, FilmCraft.MUSIC, FilmCraft.SOUND_DESIGN, FilmCraft.DUBBING, FilmCraft.SINGING)),
    OFFICE("Office", "Director & production office", .50f, .48f, setOf(FilmCraft.WRITING, FilmCraft.DIRECTION, FilmCraft.CASTING, FilmCraft.PRODUCTION_MANAGEMENT, FilmCraft.LOCATION, FilmCraft.TRANSPORTATION)),
    COSTUME("Costume", "Costume & makeup", .83f, .48f, setOf(FilmCraft.COSTUME, FilmCraft.MAKEUP, FilmCraft.HAIR_STYLING)),
    EDITING("Editing", "Editing & VFX", .25f, .76f, setOf(FilmCraft.EDITING, FilmCraft.VISUAL_EFFECTS, FilmCraft.COLOR_GRADING)),
    RELEASE("Release", "Publicity & distribution", .75f, .76f, setOf(FilmCraft.PUBLICITY, FilmCraft.DISTRIBUTION));
}


internal val FilmCraft.campusLabel: String
    get() = CraftStaffRole.entries.firstOrNull { it.craft == this }?.label
        ?: name.lowercase().replace('_', ' ').replaceFirstChar { it.titlecase() }

/** World-space geometry (metre-like units) and an orbiting orthographic camera. No bitmap map. */
internal data class CampusPoint(val x: Float, val y: Float, val z: Float)
internal data class CampusFacility(val craft: FilmCraft, val district: EmpireCampusBuilding, val x: Float, val z: Float)
internal val campusFacilities: List<CampusFacility> = EmpireCampusBuilding.entries.flatMap { district ->
    val crafts = district.crafts.sortedBy { it.ordinal }
    val columns = minOf(3, crafts.size)
    val rows = (crafts.size + columns - 1) / columns
    crafts.mapIndexed { index, craft ->
        val count = minOf(columns, crafts.size - (index / columns) * columns)
        CampusFacility(craft, district,
            (district.x - .5f) * 16f + (index % columns - (count - 1) / 2f) * 1.38f,
            (district.y - .5f) * 18f + (index / columns - (rows - 1) / 2f) * 1.40f)
    }
}
internal class CampusCamera(val width: Float, val height: Float, val yaw: Float, val zoom: Float) {
    private val c = cos(yaw)
    private val s = sin(yaw)
    private val scale = minOf(width / 19f, height / 14f) * zoom
    fun project(p: CampusPoint): Offset {
        val rx = p.x * c - p.z * s
        val rz = p.x * s + p.z * c
        return Offset(width / 2 + rx * scale, height * .49f + (rz * .72f - p.y * .69f) * scale)
    }
    fun depth(p: CampusPoint): Float = (p.x * s + p.z * c) * .69f + p.y * .72f
}
private data class CampusFace(val vertices: List<CampusPoint>, val color: Color)
private fun DrawScope.face(camera: CampusCamera, vertices: List<CampusPoint>, color: Color) {
    val points = vertices.map(camera::project)
    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        points.drop(1).forEach { lineTo(it.x, it.y) }
        close()
    }
    drawPath(path, color)
}
private fun shade(color: Color, factor: Float) = Color(
    (color.red * factor).coerceIn(0f, 1f), (color.green * factor).coerceIn(0f, 1f), (color.blue * factor).coerceIn(0f, 1f), color.alpha)
private fun districtColor(d: EmpireCampusBuilding): Color = when(d) {
    EmpireCampusBuilding.SOUNDSTAGE -> Color(0xFFD79451)
    EmpireCampusBuilding.CAMERA -> Color(0xFF56A3C3)
    EmpireCampusBuilding.SOUND -> Color(0xFF9470C4)
    EmpireCampusBuilding.OFFICE -> Color(0xFFDAB570)
    EmpireCampusBuilding.COSTUME -> Color(0xFFD47FA5)
    EmpireCampusBuilding.EDITING -> Color(0xFF51B1A6)
    EmpireCampusBuilding.RELEASE -> Color(0xFFC78A73)
}
private fun facilityHeight(level: CraftCapability?) = if (level == null) .12f else .7f + level.ordinal * .25f
private fun boxFaces(x: Float, z: Float, w: Float, d: Float, y0: Float, y1: Float, color: Color): List<CampusFace> {
    val a = CampusPoint(x-w/2,y0,z-d/2); val b = CampusPoint(x+w/2,y0,z-d/2)
    val c = CampusPoint(x+w/2,y0,z+d/2); val e = CampusPoint(x-w/2,y0,z+d/2)
    fun roof(p: CampusPoint) = p.copy(y = y1)
    val A = roof(a); val B = roof(b); val C = roof(c); val E = roof(e)
    return listOf(CampusFace(listOf(a,b,B,A),shade(color,.63f)),
        CampusFace(listOf(b,c,C,B),shade(color,.78f)),
        CampusFace(listOf(c,e,E,C),shade(color,.92f)),
        CampusFace(listOf(e,a,A,E),shade(color,.71f)),
        CampusFace(listOf(A,B,C,E),shade(color,1.12f)))
}
private fun DrawScope.renderCampus(camera: CampusCamera, assets: CraftAssets, active: Set<FilmCraft>, motion: Float) {
    val land = Color(0xFF426F5A)
    fun ground(x:Float,z:Float,w:Float,d:Float,color:Color) = face(camera,
        listOf(CampusPoint(x-w/2,0f,z-d/2),CampusPoint(x+w/2,0f,z-d/2),
            CampusPoint(x+w/2,0f,z+d/2),CampusPoint(x-w/2,0f,z+d/2)),color)
    ground(0f,0f,17.8f,16.5f,land)
    ground(0f,0f,1.15f,16.5f,Color(0xFF4A5665))
    ground(0f,-2.5f,17.8f,.65f,Color(0xFF4A5665))
    ground(0f,2.5f,17.8f,.65f,Color(0xFF4A5665))
    val faces = mutableListOf<CampusFace>()
    // Landmark entrance, security posts and a central road; not purchasable craft assets.
    for (x in listOf(-.88f,.88f)) {
        faces += boxFaces(x,7.75f,.45f,.60f,0f,1.65f,Color(0xFFD6B274))
        faces += boxFaces(x,7.75f,.55f,.70f,1.65f,1.82f,Color(0xFFEDCB8C))
    }
    faces += boxFaces(0f,7.75f,2.20f,.48f,1.50f,1.88f,Color(0xFFB67B49))
    for (f in campusFacilities) {
        val level = assets.level(f.craft,CraftAssetKind.FACILITY)
        val color = districtColor(f.district)
        val h = facilityHeight(level)
        ground(f.x,f.z,1.27f,1.25f,Color(0xFFB4A88E))
        if (level == null) {
            faces += boxFaces(f.x,f.z,1.12f,1.08f,0f,.12f,shade(color,.68f))
            // Survey marker: this is a buildable plot, not an owned building.
            faces += boxFaces(f.x,f.z,.16f,.16f,.12f,.52f,color)
        } else {
            faces += boxFaces(f.x,f.z,1.12f,1.08f,0f,h,color)
            faces += boxFaces(f.x,f.z,1.20f,1.16f,h,h+.12f,shade(color,.72f))
            faces += boxFaces(f.x,f.z,.38f,.33f,h+.12f,h+.23f,Color(0xFFD9D9D0))
            // Entrance and side windows are geometry on the actual facility walls.
            faces += boxFaces(f.x,f.z+.55f,.35f,.025f,.04f,minOf(h*.75f,.55f),Color(0xFF3D4B5C))
            faces += boxFaces(f.x-.56f,f.z,.025f,.37f,h*.43f,h*.77f,Color(0xFFA8DEE4))
            if (level.ordinal >= 2) faces += boxFaces(f.x+.28f,f.z,.21f,.35f,h+.12f,h+.43f,Color(0xFF88C9D8))
        }
    }
    // Small trees, road lamps and moving crew silhouettes give readable spatial scale.
    for (z in listOf(-7f,-3.6f,0f,3.6f,7f)) for(x in listOf(-8f,8f)) {
        faces += boxFaces(x,z,.16f,.16f,0f,.48f,Color(0xFF74533B))
        faces += boxFaces(x,z,.56f,.56f,.48f,1.00f,Color(0xFF428D60))
    }
    for ((index, f) in campusFacilities.filter { it.craft in active }.withIndex()) {
        val t = (motion + index * .19f) % 1f
        val x = f.x - .46f + t * .92f
        val z = f.z + .72f
        faces += boxFaces(x,z,.15f,.15f,0f,.38f,Color(0xFFF5D26F))
        faces += boxFaces(x,z,.12f,.12f,.38f,.50f,Color(0xFFEAC1A2))
        if (f.craft.stage == CraftStage.SHOOTING) {
            faces += boxFaces(f.x+.48f,f.z+.70f,.10f,.10f,0f,.43f,Color(0xFF2B3642))
            faces += boxFaces(f.x+.48f,f.z+.70f,.27f,.19f,.43f,.61f,Color(0xFF28343E))
        }
    }
    faces.sortedBy { face -> face.vertices.map(camera::depth).average() }.forEach { face(camera,it.vertices,it.color) }
    for(f in campusFacilities.filter { it.craft in active }) {
        val p = camera.project(CampusPoint(f.x,facilityHeight(assets.level(f.craft,CraftAssetKind.FACILITY))+.24f,f.z))
        drawCircle(Color(0xFFF8D66C),radius=3.2.dp.toPx(),center=p)
    }
}

@Composable
internal fun EmpireFilmCityCampus(title: String, subtitle: String, modifier: Modifier = Modifier,
    onBuilding: (EmpireCampusBuilding) -> Unit = {}, assets: CraftAssets = CraftAssets(),
    activeCrafts: Set<FilmCraft> = emptySet(), animateActivity: Boolean = false,
    onCraft: (FilmCraft) -> Unit = {}) {
    val shape = RoundedCornerShape(16.dp)
    val gold = Color(0xFFFFCF68)
    var yaw by remember { mutableFloatStateOf(0f) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var facilities by remember { mutableStateOf(false) }
    var findFacility by remember { mutableStateOf(false) }
    val motion = if (animateActivity && activeCrafts.isNotEmpty()) {
        val transition = rememberInfiniteTransition(label = "Campus crew")
        val position by transition.animateFloat(0f,1f,infiniteRepeatable(tween(3200,easing=LinearEasing)),label="Crew walking")
        position
    } else .35f
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = gold, fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f), maxLines = 1)
            Text(if (facilities) "Tap a plot" else subtitle, color = Color.White, style = MaterialTheme.typography.labelSmall)
        }
        BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1.50f).clip(shape).border(2.dp, gold, shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF152C48),Color(0xFF30495B))))) {
            val camera = CampusCamera(maxWidth.value,maxHeight.value,yaw,zoom)
            Canvas(Modifier.matchParentSize()
                .testTag("campus-3d-map")
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, pinch, rotation ->
                        yaw = (yaw + pan.x * .007f + rotation * (PI.toFloat()/180f)) % (2f*PI.toFloat())
                        zoom = (zoom * pinch).coerceIn(.7f,2.5f)
                    }
                }
                .pointerInput(facilities, yaw, zoom, assets) {
                    detectTapGestures { touch ->
                        if (facilities) {
                            val pixels = CampusCamera(size.width.toFloat(),size.height.toFloat(),yaw,zoom)
                            val nearest = campusFacilities.minByOrNull { f ->
                                val h = facilityHeight(assets.level(f.craft,CraftAssetKind.FACILITY))
                                (pixels.project(CampusPoint(f.x,h,f.z)) - touch).getDistance()
                            }
                            if(nearest != null) {
                                val h = facilityHeight(assets.level(nearest.craft,CraftAssetKind.FACILITY))
                                if ((pixels.project(CampusPoint(nearest.x,h,nearest.z)) - touch).getDistance() < 26.dp.toPx() * zoom) onCraft(nearest.craft)
                            }
                        }
                    }
                }) {
                renderCampus(CampusCamera(size.width,size.height,yaw,zoom),assets,activeCrafts,motion)
            }
            if (!facilities) {
                val chipWidth = minOf(98.dp, maxWidth * .27f)
                val chipHeight = 36.dp
                EmpireCampusBuilding.entries.forEach { building ->
                    val p = camera.project(CampusPoint((building.x-.5f)*16f,.60f,(building.y-.5f)*18f))
                    if(p.x >= 0f && p.x <= maxWidth.value && p.y >= 0f && p.y <= maxHeight.value) {
                        Box(Modifier.offset(x = (p.x.dp - chipWidth/2).coerceIn(0.dp,(maxWidth-chipWidth).coerceAtLeast(0.dp)),
                            y = (p.y.dp - chipHeight/2).coerceIn(0.dp,(maxHeight-chipHeight).coerceAtLeast(0.dp)))
                            .size(chipWidth,chipHeight).clip(RoundedCornerShape(8.dp))
                            .background(Color(0xEF252C3F)).border(1.dp,gold,RoundedCornerShape(8.dp))
                            .clickable { onBuilding(building) }.testTag("campus-${building.name.lowercase()}"),
                            contentAlignment = Alignment.Center) {
                            Text(building.label,color=gold,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.labelMedium,
                                textAlign=TextAlign.Center,maxLines=1)
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            TextButton(onClick={yaw -= PI.toFloat()/4f},modifier=Modifier.weight(.75f).testTag("campus-rotate-left"),contentPadding=PaddingValues(4.dp)){Text("↶")}
            TextButton(onClick={yaw += PI.toFloat()/4f},modifier=Modifier.weight(.75f).testTag("campus-rotate-right"),contentPadding=PaddingValues(4.dp)){Text("↷")}
            TextButton(onClick={zoom=(zoom-.25f).coerceAtLeast(.7f)},modifier=Modifier.weight(.75f).testTag("campus-zoom-out"),contentPadding=PaddingValues(2.dp)){Text("−")}
            TextButton(onClick={zoom=(zoom+.25f).coerceAtMost(2.5f)},modifier=Modifier.weight(.75f).testTag("campus-zoom-in"),contentPadding=PaddingValues(2.dp)){Text("+")}
            TextButton(onClick={yaw=0f;zoom=1f},modifier=Modifier.weight(1f).testTag("campus-reset"),contentPadding=PaddingValues(4.dp)){Text("Reset")}
            TextButton(onClick={facilities=!facilities},modifier=Modifier.weight(1.65f).testTag("campus-toggle-facilities"),contentPadding=PaddingValues(4.dp)){
                Text(if(facilities) "Districts" else "Facilities")
            }
        }
        if(facilities) {
            TextButton(onClick={findFacility=true},modifier=Modifier.testTag("campus-find-facility")) {
                Text("Find facility · ${campusFacilities.count { assets.level(it.craft,CraftAssetKind.FACILITY)!=null }}/${campusFacilities.size} built")
            }
        }
    }
    if(findFacility) AlertDialog(onDismissRequest={findFacility=false},title={Text("Choose a facility")},text={
        Column(Modifier.heightIn(max=360.dp).verticalScroll(rememberScrollState())) {
            for(f in campusFacilities) TextButton(onClick={findFacility=false;onCraft(f.craft)},
                modifier=Modifier.fillMaxWidth().testTag("campus-facility-${f.craft.name}")){
                Text("${f.craft.campusLabel} · ${assets.level(f.craft,CraftAssetKind.FACILITY)?.label ?: "Build"}")
            }
        }
    }, confirmButton={TextButton(onClick={findFacility=false}){Text("Close")}})
}
