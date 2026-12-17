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
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import com.khemanthkota.tollywoodtycoon.R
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
internal const val CAMPUS_DEFAULT_YAW = .34f
internal class CampusCamera(val width: Float, val height: Float, val yaw: Float, val zoom: Float) {
    private val c = cos(yaw)
    private val s = sin(yaw)
    // Fit the rotated site at every angle; explicit zoom can intentionally crop it.
    private val spanX = 17.8f * abs(c) + 16.5f * abs(s)
    private val spanZ = 17.8f * abs(s) + 16.5f * abs(c)
    private val scale = minOf(width / (spanX + 1.4f), height / (spanZ * .72f + 3.1f)) * zoom
    fun project(p: CampusPoint): Offset {
        val rx = p.x * c - p.z * s
        val rz = p.x * s + p.z * c
        return Offset(width / 2 + rx * scale, height * .55f + (rz * .72f - p.y * .69f) * scale)
    }
    fun depth(p: CampusPoint): Float = (p.x * s + p.z * c) * .69f + p.y * .72f
}
private enum class CampusMaterial { GRASS, ASPHALT, WALL, ROOF }
private class CampusMaterials(atlas: Bitmap) {
    private val w = atlas.width / 2
    private val h = atlas.height / 2
    private val shaders = CampusMaterial.entries.associateWith { material ->
        val tile = Bitmap.createBitmap(atlas, (material.ordinal % 2) * w, (material.ordinal / 2) * h, w, h)
        BitmapShader(tile, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    }
    private val matrix = Matrix()
    private val source = floatArrayOf(0f,0f,w.toFloat(),0f,w.toFloat(),h.toFloat(),0f,h.toFloat())
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    fun draw(canvas: android.graphics.Canvas, points: List<Offset>, material: CampusMaterial) {
        if (points.size != 4) return
        val dest = FloatArray(8) { i -> if(i % 2 == 0) points[i / 2].x else points[i / 2].y }
        matrix.reset()
        if (!matrix.setPolyToPoly(source,0,dest,0,4)) return
        val shader = shaders.getValue(material)
        shader.setLocalMatrix(matrix)
        paint.shader = shader
        paint.alpha = when(material) {
            CampusMaterial.GRASS, CampusMaterial.ASPHALT -> 200
            CampusMaterial.WALL -> 95
            CampusMaterial.ROOF -> 135
        }
        val path = android.graphics.Path().apply {
            moveTo(points[0].x,points[0].y)
            points.drop(1).forEach { lineTo(it.x,it.y) }
            close()
        }
        canvas.drawPath(path,paint)
    }
}
private data class CampusFace(val vertices: List<CampusPoint>, val color: Color, val material: CampusMaterial? = null)
private fun DrawScope.face(camera: CampusCamera, vertices: List<CampusPoint>, color: Color,
    materials: CampusMaterials? = null, material: CampusMaterial? = null) {
    val points = vertices.map(camera::project)
    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        points.drop(1).forEach { lineTo(it.x, it.y) }
        close()
    }
    drawPath(path, color)
    if (materials != null && material != null) drawIntoCanvas { materials.draw(it.nativeCanvas, points, material) }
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

private fun insidePolygon(point: Offset, polygon: List<Offset>): Boolean {
    var inside = false
    for (i in polygon.indices) {
        val a = polygon[i]
        val b = polygon[(i+1)%polygon.size]
        if ((a.y > point.y) != (b.y > point.y) &&
            point.x < (b.x-a.x)*(point.y-a.y)/(b.y-a.y)+a.x) inside = !inside
    }
    return inside
}
/** Pick the nearest visible mesh surface, instead of a large invisible tap radius. */
internal fun CampusCamera.pickFacility(point: Offset, assets: CraftAssets): FilmCraft? {
    val surfaces = campusFacilities.flatMap { facility ->
        val level = assets.level(facility.craft,CraftAssetKind.FACILITY)
        val h = facilityHeight(level)
        val mesh = boxFaces(facility.x,facility.z,1.24f,1.20f,0f,h,Color.White)
        val roof = if(level != null && facility.district in setOf(EmpireCampusBuilding.SOUNDSTAGE, EmpireCampusBuilding.CAMERA))
            gabledRoof(facility.x,facility.z,h,Color.White) else emptyList()
        (mesh+roof).map { face -> Triple(facility,face.vertices,face.vertices.map(::depth).average()) }
    }
    return surfaces.sortedByDescending { it.third }.firstOrNull { (_,vertices,_) ->
        insidePolygon(point,vertices.map(::project))
    }?.first?.craft
}
private fun boxFaces(x: Float, z: Float, w: Float, d: Float, y0: Float, y1: Float, color: Color,
    wall: CampusMaterial? = null, top: CampusMaterial? = null): List<CampusFace> {
    val a = CampusPoint(x-w/2,y0,z-d/2); val b = CampusPoint(x+w/2,y0,z-d/2)
    val c = CampusPoint(x+w/2,y0,z+d/2); val e = CampusPoint(x-w/2,y0,z+d/2)
    fun roof(p: CampusPoint) = p.copy(y = y1)
    val A = roof(a); val B = roof(b); val C = roof(c); val E = roof(e)
    return listOf(CampusFace(listOf(a,b,B,A),shade(color,.63f),wall),
        CampusFace(listOf(b,c,C,B),shade(color,.78f),wall),
        CampusFace(listOf(c,e,E,C),shade(color,.92f),wall),
        CampusFace(listOf(e,a,A,E),shade(color,.71f),wall),
        CampusFace(listOf(A,B,C,E),shade(color,1.12f),top))
}
private fun gabledRoof(x: Float,z: Float,h: Float,color: Color): List<CampusFace> {
    val a=CampusPoint(x-.60f,h,z-.58f); val b=CampusPoint(x+.60f,h,z-.58f)
    val c=CampusPoint(x+.60f,h,z+.58f); val d=CampusPoint(x-.60f,h,z+.58f)
    val e=CampusPoint(x,h+.32f,z-.58f); val f=CampusPoint(x,h+.32f,z+.58f)
    return listOf(CampusFace(listOf(a,b,e),shade(color,.62f)),CampusFace(listOf(c,d,f),shade(color,.85f)),
        CampusFace(listOf(a,e,f,d),shade(color,.88f),CampusMaterial.ROOF),
        CampusFace(listOf(e,b,c,f),shade(color,1.10f),CampusMaterial.ROOF))
}
private fun palmFaces(x:Float,z:Float): List<CampusFace> {
    val trunk=boxFaces(x,z,.09f,.09f,0f,.82f,Color(0xFF8D6743))
    val crown= (0 until 8).map { i ->
        val a=i*PI.toFloat()/4f
        val tip=CampusPoint(x+cos(a)*.57f,.67f,z+sin(a)*.57f)
        val left=CampusPoint(x+cos(a-.32f)*.33f,.92f,z+sin(a-.32f)*.33f)
        val right=CampusPoint(x+cos(a+.32f)*.33f,.92f,z+sin(a+.32f)*.33f)
        CampusFace(listOf(CampusPoint(x,.85f,z),left,tip,right),if(i%2==0)Color(0xFF4B8F39) else Color(0xFF307349))
    }
    return trunk+crown
}
private fun DrawScope.renderCampus(camera: CampusCamera, assets: CraftAssets, active: Set<FilmCraft>, motion: Float,
    materials: CampusMaterials?) {
    val land = Color(0xFF426F5A)
    fun ground(x:Float,z:Float,w:Float,d:Float,color:Color,mat:CampusMaterial?=null) = face(camera,
        listOf(CampusPoint(x-w/2,0f,z-d/2),CampusPoint(x+w/2,0f,z-d/2),
            CampusPoint(x+w/2,0f,z+d/2),CampusPoint(x-w/2,0f,z+d/2)),color,materials,mat)
    ground(0f,0f,17.8f,16.5f,land,CampusMaterial.GRASS)
    ground(0f,0f,1.15f,16.5f,Color(0xFF4A5665),CampusMaterial.ASPHALT)
    ground(0f,-2.5f,17.8f,.65f,Color(0xFF4A5665),CampusMaterial.ASPHALT)
    ground(0f,2.5f,17.8f,.65f,Color(0xFF4A5665),CampusMaterial.ASPHALT)
    for (i in -10..10) ground(0f,i*.72f,.028f,.30f,Color(0xFFDDC991))
    for (i in -11..11) for(z in listOf(-2.5f,2.5f))
        ground(i*.72f,z,.30f,.028f,Color(0xFFDDC991))
    val faces = mutableListOf<CampusFace>()
    // Landmark entrance, security posts and a central road; not purchasable craft assets.
    for (x in listOf(-.88f,.88f)) {
        faces += boxFaces(x,7.75f,.45f,.60f,0f,1.65f,Color(0xFFD6B274),CampusMaterial.WALL)
        faces += boxFaces(x,7.75f,.55f,.70f,1.65f,1.82f,Color(0xFFEDCB8C))
    }
    faces += boxFaces(0f,7.75f,2.20f,.48f,1.50f,1.88f,Color(0xFFB67B49))
    // Shared entry plaza and reception kiosks are campus scenery, not additional owned assets.
    for(x in listOf(-2.1f,2.1f)) {
        ground(x,6.95f,1.6f,1.35f,Color(0xFFC7B89D))
        faces += boxFaces(x,6.95f,1.02f,.84f,0f,.72f,Color(0xFFE0C99D),CampusMaterial.WALL)
        faces += gabledRoof(x,6.95f,.72f,Color(0xFF9F5543))
        faces += boxFaces(x,7.38f,.42f,.03f,.24f,.55f,Color(0xFF719FBB))
        faces += palmFaces(x+(if(x<0) -.92f else .92f),7.12f)
    }
    // Fountain courtyard and planting beds at the edge of the public entrance.
    ground(-6.6f,6.9f,2.1f,1.8f,Color(0xFFD9C7A5))
    faces += boxFaces(-6.6f,6.9f,1.30f,1.12f,0f,.18f,Color(0xFFCFBA98))
    faces += boxFaces(-6.6f,6.9f,1.05f,.87f,.18f,.21f,Color(0xFF51B9C4))
    faces += boxFaces(-6.6f,6.9f,.18f,.18f,.21f,.70f,Color(0xFFDCECF1))
    ground(6.6f,6.9f,2.1f,1.8f,Color(0xFFD9C7A5))
    for(dx in listOf(-.56f,0f,.56f)) {
        faces += boxFaces(6.6f+dx,6.9f,.43f,1.05f,0f,.14f,Color(0xFF987A4A))
        faces += boxFaces(6.6f+dx,6.9f,.36f,.96f,.14f,.35f,Color(0xFF447E45))
    }
    for (f in campusFacilities) {
        val level = assets.level(f.craft,CraftAssetKind.FACILITY)
        val color = districtColor(f.district)
        val h = facilityHeight(level)
        ground(f.x,f.z,1.27f,1.25f,Color(0xFFB4A88E))
        // Cast shadows stay attached to world geometry as the camera rotates.
        if(level != null) ground(f.x+.16f,f.z+.12f,1.28f+level.ordinal*.04f,1.20f,Color(0xFF283F37))
        if (level == null) {
            faces += boxFaces(f.x,f.z,1.12f,1.08f,0f,.12f,Color(0xFFB7A589))
            // Low colored corner posts outline each construction plot; no fictional owned building.
            for(dx in listOf(-.50f,.50f)) for(dz in listOf(-.47f,.47f))
                faces += boxFaces(f.x+dx,f.z+dz,.09f,.09f,.12f,.28f,color)
            faces += boxFaces(f.x,f.z,.16f,.16f,.12f,.40f,color)
        } else {
            faces += boxFaces(f.x,f.z,1.12f,1.08f,0f,h,color,CampusMaterial.WALL)
            val stageRoof = f.district == EmpireCampusBuilding.SOUNDSTAGE || f.district == EmpireCampusBuilding.CAMERA
            if (stageRoof) faces += gabledRoof(f.x,f.z,h,shade(color,.80f))
            else {
                faces += boxFaces(f.x,f.z,1.20f,1.16f,h,h+.12f,shade(color,.72f),top=CampusMaterial.ROOF)
                faces += boxFaces(f.x,f.z,.38f,.33f,h+.12f,h+.23f,Color(0xFFD9D9D0))
            }
            // Entrance and side windows are geometry on the actual facility walls.
            faces += boxFaces(f.x,f.z+.55f,.35f,.025f,.04f,minOf(h*.75f,.55f),Color(0xFF3D4B5C))
            faces += boxFaces(f.x-.56f,f.z,.025f,.37f,h*.43f,h*.77f,Color(0xFFA8DEE4))
            if (stageRoof) {
                // Wide studio roller door and trim.
                faces += boxFaces(f.x,f.z+.565f,.72f,.022f,.04f,minOf(h*.83f,.64f),Color(0xFF394C59))
                for(i in 1..3) faces += boxFaces(f.x,f.z+.58f,.70f,.018f,i*.13f,i*.13f+.02f,Color(0xFF9AA4AA))
            } else {
                for (dx in listOf(-.37f,.37f)) faces += boxFaces(f.x+dx,f.z+.56f,.18f,.02f,h*.45f,h*.76f,Color(0xFF8CC5D9))
            }
            if (level.ordinal >= 2 && !stageRoof) faces += boxFaces(f.x+.28f,f.z,.21f,.35f,h+.12f,h+.43f,Color(0xFF88C9D8))
        }
    }
    // Small trees, road lamps and moving crew silhouettes give readable spatial scale.
    for (z in listOf(-7f,-3.6f,0f,3.6f,7f)) for(x in listOf(-8f,8f)) {
        faces += palmFaces(x,z)
    }
    for (z in listOf(-6f,-1f,1f,6f)) {
        faces += boxFaces(.75f,z,.065f,.065f,0f,.82f,Color(0xFFB7B9BA))
        faces += boxFaces(.67f,z,.22f,.12f,.79f,.85f,Color(0xFFF0DEAA))
    }
    // Studio transport follows the road while an in-house production runs.
    if (active.isNotEmpty()) {
        val z=-6.5f+13f*motion
        faces += boxFaces(-.29f,z,.39f,.82f,.07f,.32f,Color(0xFFE6DDCF))
        faces += boxFaces(-.29f,z-.20f,.34f,.29f,.32f,.47f,Color(0xFFB9D7E0))
        for(dx in listOf(-.49f,-.09f)) for(dz in listOf(-.24f,.24f))
            faces += boxFaces(dx,z+dz,.08f,.17f,0f,.14f,Color(0xFF30333D))
    }
    for ((index, f) in campusFacilities.filter { it.craft in active }.withIndex()) {
        val t = (motion + index * .19f) % 1f
        val x = f.x - .46f + t * .92f
        val z = f.z + .72f
        val stride=sin(t*PI.toFloat()*8f)*.06f
        faces += boxFaces(x-.042f,z+stride,.065f,.08f,0f,.17f,Color(0xFF39435C))
        faces += boxFaces(x+.042f,z-stride,.065f,.08f,0f,.17f,Color(0xFF39435C))
        faces += boxFaces(x,z,.18f,.12f,.17f,.38f,Color(0xFFF5D26F))
        faces += boxFaces(x,z,.12f,.12f,.38f,.49f,Color(0xFFEAC1A2))
        if (f.craft.stage == CraftStage.SHOOTING) {
            faces += boxFaces(f.x+.48f,f.z+.70f,.10f,.10f,0f,.43f,Color(0xFF2B3642))
            faces += boxFaces(f.x+.48f,f.z+.70f,.27f,.19f,.43f,.61f,Color(0xFF28343E))
        }
    }
    faces.sortedBy { face -> face.vertices.map(camera::depth).average() }.forEach { face(camera,it.vertices,it.color,materials,it.material) }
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
    val context = LocalContext.current
    val materials = remember(context) {
        BitmapFactory.decodeResource(context.resources,R.drawable.empire_campus_materials,
            BitmapFactory.Options().apply { inScaled=false })?.let(::CampusMaterials)
    }
    var yaw by remember { mutableFloatStateOf(CAMPUS_DEFAULT_YAW) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var facilities by remember { mutableStateOf(true) }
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
            TextButton(onClick={findFacility=true},modifier=Modifier.testTag("campus-find-facility"),contentPadding=PaddingValues(horizontal=6.dp,vertical=2.dp)) {
                Text("${campusFacilities.count { assets.level(it.craft,CraftAssetKind.FACILITY)!=null }}/${campusFacilities.size} built ▾",
                    color=gold,style=MaterialTheme.typography.labelMedium)
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1.32f).clip(shape).border(2.dp, gold, shape)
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
                            pixels.pickFacility(touch,assets)?.let(onCraft)
                        }
                    }
                }) {
                renderCampus(CampusCamera(size.width,size.height,yaw,zoom),assets,activeCrafts,motion,materials)
            }
            if (!facilities) {
                val chipWidth = minOf(76.dp, maxWidth * .23f)
                val chipHeight = 28.dp
                EmpireCampusBuilding.entries.forEach { building ->
                    val p = camera.project(CampusPoint((building.x-.5f)*16f,.60f,(building.y-.5f)*18f))
                    if(p.x >= 0f && p.x <= maxWidth.value && p.y >= 0f && p.y <= maxHeight.value) {
                        Box(Modifier.offset(x = (p.x.dp - chipWidth/2).coerceIn(0.dp,(maxWidth-chipWidth).coerceAtLeast(0.dp)),
                            y = (p.y.dp - chipHeight/2).coerceIn(0.dp,(maxHeight-chipHeight).coerceAtLeast(0.dp)))
                            .size(chipWidth,chipHeight).clip(RoundedCornerShape(8.dp))
                            .background(Color(0xEF252C3F)).border(1.dp,gold,RoundedCornerShape(8.dp))
                            .clickable { onBuilding(building) }.testTag("campus-${building.name.lowercase()}"),
                            contentAlignment = Alignment.Center) {
                            Text(building.label,color=gold,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.labelSmall,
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
            TextButton(onClick={yaw=CAMPUS_DEFAULT_YAW;zoom=1f},modifier=Modifier.weight(1f).testTag("campus-reset"),contentPadding=PaddingValues(4.dp)){Text("Reset")}
            TextButton(onClick={facilities=!facilities},modifier=Modifier.weight(1.65f).testTag("campus-toggle-facilities"),contentPadding=PaddingValues(4.dp)){
                Text(if(facilities) "Districts" else "Facilities")
            }
        }
        Text(if(facilities) "Tap a plot or building" else subtitle, color=MaterialTheme.colorScheme.onSurfaceVariant,
            style=MaterialTheme.typography.labelSmall)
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
