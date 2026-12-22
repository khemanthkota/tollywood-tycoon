package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.*
import kotlinx.coroutines.flow.collect
import com.khemanthkota.tollywoodtycoon.content.LocalModelPresentation
import com.khemanthkota.tollywoodtycoon.content.ModelSlot
import com.khemanthkota.tollywoodtycoon.content.StaticModelPreview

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
internal class CampusCamera(val width: Float, val height: Float, val yaw: Float, val zoom: Float,
    private val panX: Float = 0f, private val panY: Float = 0f, private val targetY: Float = 0f) {
    private val c = cos(yaw)
    private val s = sin(yaw)
    // Fit the rotated site at every angle; explicit zoom can intentionally crop it.
    private val spanX = 17.8f * abs(c) + 16.5f * abs(s)
    private val spanZ = 17.8f * abs(s) + 16.5f * abs(c)
    private val scale = minOf(width / (spanX + 1.4f), height / (spanZ * .72f + 3.1f)) * zoom
    fun project(p: CampusPoint): Offset {
        val rx = p.x * c - p.z * s
        val rz = p.x * s + p.z * c
        return Offset(width * (.5f+panX) + rx * scale, height * (.55f+panY) + (rz * .72f - (p.y-targetY) * .69f) * scale)
    }
    /** Inverse projection on the ground plane, using the same orbit, zoom and pan. */
    fun groundAt(touch: Offset): CampusPoint {
        val rx=(touch.x-width*(.5f+panX))/scale
        val rz=((touch.y-height*(.55f+panY))/scale-targetY*.69f)/.72f
        return CampusPoint(rx*c+rz*s,0f,-rx*s+rz*c)
    }
    fun depth(p: CampusPoint): Float = (p.x * s + p.z * c) * .69f + p.y * .72f
}
/** Normalized screen pan centers the selected real facility at the requested orbit and zoom. */
internal fun campusFocusPan(width: Float, height: Float, yaw: Float, zoom: Float, point: CampusPoint): Offset {
    if (width <= 0f || height <= 0f) return Offset.Zero
    val projected = CampusCamera(width, height, yaw, zoom).project(point)
    return Offset((.5f - projected.x / width).coerceIn(-1f, 1f),
        (.5f - projected.y / height).coerceIn(-1f, 1f))
}

private enum class CampusFacilityFilter(val label: String) {
    ALL("All"), OWNED("Owned"), ACTIVE("In use"), UNBUILT("Not built")
}

private enum class CampusQuality(val label: String, val steps: Int, val crewLimit: Int) {
    LOW("Economy", 20, 3),
    MEDIUM("Balanced", 48, 8),
    HIGH("High", 72, 29),
}

private fun campusQuality(stored: String?): CampusQuality =
    CampusQuality.entries.firstOrNull { it.name == stored } ?: CampusQuality.MEDIUM

@Composable
private fun rememberCampusGraphics() = LocalContext.current.getSharedPreferences("empire_graphics", 0)

private fun List<CampusFace>.depthOrder(camera: CampusCamera): List<CampusFace> =
    map { face ->
        var depth = 0f
        for (vertex in face.vertices) depth += camera.depth(vertex)
        (depth / face.vertices.size) to face
    }.sortedBy { it.first }.map { it.second }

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
private data class CampusFace(val vertices: List<CampusPoint>, val color: Color, val material: CampusMaterial? = null, val emissive:Boolean=false)
private fun DrawScope.face(camera: CampusCamera, vertices: List<CampusPoint>, color: Color,
    materials: CampusMaterials? = null, material: CampusMaterial? = null, lighting:CampusLighting?=null, emissive:Boolean=false) {
    val points = vertices.map(camera::project)
    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        points.drop(1).forEach { lineTo(it.x, it.y) }
        close()
    }
    drawPath(path, color)
    if (materials != null && material != null) drawIntoCanvas { materials.draw(it.nativeCanvas, points, material) }
    if(lighting!=null && color.alpha>=.95f) {
        if(emissive && lighting==CampusLighting.NIGHT) drawPath(path,Color(0xFFFFC979))
        else {
            val brightness=lighting.illumination(vertices)
            if(brightness<1f)drawPath(path,Color.Black.copy(alpha=1f-brightness))
            if(lighting.tint.alpha>0f)drawPath(path,lighting.tint)
        }
    }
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
internal fun CampusCamera.pickFacility(point: Offset, assets: CraftAssets, layout: List<CampusFacility> = campusFacilities,
    importedBuilding: StaticModelPreview.Mesh? = null): FilmCraft? {
    val surfaces = layout.flatMap { facility ->
        val level = assets.level(facility.craft,CraftAssetKind.FACILITY)
        val h = facilityHeight(level)
        val mesh = if(level == null) boxFaces(facility.x,facility.z,1.24f,1.20f,0f,h,Color.White)
            else facilityPresentationMesh(facility,level,importedBuilding)
        mesh.map { face -> Triple(facility,face.vertices,face.vertices.map(::depth).average()) }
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
private fun soundstageRoof(x: Float, z: Float, height: Float, color: Color): List<CampusFace> = buildList {
    val crossSection = (0..8).map { index ->
        val angle = PI.toFloat() * index / 8f
        CampusPoint(x - cos(angle) * .59f, height + sin(angle) * .27f, z + .58f)
    }
    add(CampusFace(crossSection, shade(color, .88f)))
    add(CampusFace(crossSection.asReversed().map { it.copy(z=z-.58f) }, shade(color, .82f)))
    for ((index, segment) in crossSection.zipWithNext().withIndex()) {
        val (left, right) = segment
        add(CampusFace(listOf(left, left.copy(z=z-.58f), right.copy(z=z-.58f), right),
            shade(color, if (index % 2 == 0) 1f else .93f), CampusMaterial.ROOF))
    }
}

/** Imported assets enter the same CPU scene as built-in artwork, never a native GLB loader. */
private fun importedFaces(mesh: StaticModelPreview.Mesh?, x: Float, z: Float, floor: Float,
    width: Float, height: Float, depth: Float, color: Color): List<CampusFace>? =
    fitImportedScene(mesh,x,z,floor,width,height,depth)?.map { vertices ->
        val a=vertices[0];val b=vertices[1];val c=vertices[2]
        val ux=b.x-a.x;val uy=b.y-a.y;val uz=b.z-a.z
        val vx=c.x-a.x;val vy=c.y-a.y;val vz=c.z-a.z
        val nx=uy*vz-uz*vy;val ny=uz*vx-ux*vz;val nz=ux*vy-uy*vx
        val n=sqrt(nx*nx+ny*ny+nz*nz).coerceAtLeast(1e-7f)
        CampusFace(vertices,shade(color,.55f+.45f*abs(ny)/n))
    }

private fun facilityPresentationMesh(f: CampusFacility, level: CraftCapability, imported: StaticModelPreview.Mesh?): List<CampusFace> =
    if(f.craft==FilmCraft.SET_CONSTRUCTION)
        importedFaces(imported,f.x,f.z,0f,1.10f,facilityHeight(level),1.08f,districtColor(f.district)) ?: facilityMesh(f,level)
    else facilityMesh(f,level)

/** District-specific architectural meshes, shared by campus, picking and inspection previews. */
private fun facilityMesh(f: CampusFacility, level: CraftCapability): List<CampusFace> = buildList {
    val x=f.x; val z=f.z; val h=facilityHeight(level)
    val base=districtColor(f.district); val glass=Color(0xFF77BBD3); val dark=Color(0xFF304252)
    fun part(dx:Float,dz:Float,w:Float,d:Float,y0:Float,y1:Float,col:Color,
        wall:CampusMaterial?=null,top:CampusMaterial?=null) {
        val pieces=boxFaces(x+dx,z+dz,w,d,y0,y1,col,wall,top)
        addAll(if(col==glass || col==Color(0xFFFFDF8A))pieces.map { it.copy(emissive=true) } else pieces)
    }
    fun glassFront(dx:Float,w:Float,y0:Float,y1:Float) {
        part(dx,.548f,w+.035f,.028f,y0-.02f,y1+.02f,dark)
        part(dx,.566f,w,.021f,y0,y1,glass)
        part(dx,.580f,.013f,.014f,y0,y1,dark)
        part(dx,.580f,w,.014f,(y0+y1)/2f-.008f,(y0+y1)/2f+.008f,dark)
    }
    fun door(w:Float=.28f) = part(0f,.559f,w,.032f,.04f,minOf(h*.75f,.55f),dark)
    fun ledge(y:Float) = part(0f,0f,1.18f,1.14f,y,y+.04f,shade(base,.70f))
    fun column(dx:Float) = part(dx,.56f,.09f,.10f,.03f,h,Color(0xFFE3CB9A))
    part(0f,0f,1.16f,1.13f,0f,.09f,Color(0xFF9F998B))
    part(0f,0f,1.10f,1.08f,.09f,h,base,CampusMaterial.WALL)
    when(f.district) {
        EmpireCampusBuilding.SOUNDSTAGE -> {
            addAll(soundstageRoof(x,z,h,shade(base,.76f)))
            part(0f,.558f,.74f,.026f,.10f,h*.77f,dark)
            for(i in 1..5) part(0f,.57f,.71f,.012f,.10f+i*(h*.60f/6),.115f+i*(h*.60f/6),Color(0xFF9AA4AA))
            column(-.47f);column(.47f)
            part(-.37f,-.555f,.22f,.035f,h*.42f,h*.72f,glass)
        }
        EmpireCampusBuilding.CAMERA -> {
            ledge(h);part(0f,0f,1.12f,1.10f,h+.04f,h+.12f,shade(base,.75f),top=CampusMaterial.ROOF)
            for(dx in listOf(-.33f,.33f)) {
                glassFront(dx,.24f,h*.4f,h*.82f)
                part(dx,-.13f,.29f,.43f,h+.12f,h+.18f,glass)
            }
            door();part(0f,.60f,.64f,.22f,h*.80f,h*.80f+.06f,Color(0xFFC6D5DA))
        }
        EmpireCampusBuilding.SOUND -> {
            ledge(h);part(0f,0f,1.12f,1.10f,h+.04f,h+.11f,shade(base,.67f),top=CampusMaterial.ROOF)
            part(0f,-.20f,.70f,.62f,h+.11f,h+.30f,shade(base,.90f))
            for(dx in listOf(-.38f,.38f)) part(dx,.556f,.19f,.035f,.18f,h*.84f,dark)
            door();part(0f,.575f,.48f,.12f,h*.75f,h*.75f+.08f,Color(0xFFC3B2D3))
            for(dx in listOf(-.27f,.27f)) part(dx,-.20f,.10f,.33f,h+.30f,h+.36f,Color(0xFFBDB9CC))
        }
        EmpireCampusBuilding.OFFICE -> {
            ledge(h);part(0f,-.06f,.78f,.76f,h+.04f,h+.20f,shade(base,1.08f),CampusMaterial.WALL,CampusMaterial.ROOF)
            for(dx in listOf(-.36f,0f,.36f)) {
                glassFront(dx,.22f,h*.55f,h*.85f)
                if(level.ordinal>=1) glassFront(dx,.22f,.15f,h*.40f)
            }
            door();column(-.26f);column(.26f)
            part(0f,.61f,.65f,.23f,h*.53f,h*.53f+.05f,Color(0xFFE5CE9B))
        }
        EmpireCampusBuilding.COSTUME -> {
            ledge(h);part(0f,0f,1.16f,1.14f,h+.04f,h+.10f,shade(base,.85f),top=CampusMaterial.ROOF)
            for(dx in listOf(-.34f,.34f)) glassFront(dx,.28f,.17f,h*.72f)
            door();for(i in 0..5) part(-.45f+i*.18f,.62f,.18f,.20f,h*.75f,h*.75f+.065f,
                if(i%2==0)Color(0xFFF5D6C5) else shade(base,.75f))
        }
        EmpireCampusBuilding.EDITING -> {
            ledge(h);part(0f,0f,1.14f,1.10f,h+.04f,h+.095f,shade(base,.65f),top=CampusMaterial.ROOF)
            glassFront(0f,.90f,h*.45f,h*.84f)
            for(dx in listOf(-.29f,0f,.29f)) part(dx,.57f,.028f,.018f,h*.45f,h*.84f,dark)
            door()
            for(dx in listOf(-.28f,.28f)) part(dx,-.19f,.23f,.31f,h+.10f,h+.26f,Color(0xFFBAC7C9))
        }
        EmpireCampusBuilding.RELEASE -> {
            ledge(h);part(0f,0f,1.13f,1.11f,h+.04f,h+.10f,shade(base,.78f),top=CampusMaterial.ROOF)
            part(0f,.57f,.94f,.05f,h*.68f,h*.94f,Color(0xFF683B49))
            part(0f,.65f,.94f,.25f,h*.62f,h*.69f,Color(0xFFD8A74F))
            for(dx in listOf(-.38f,.38f)) glassFront(dx,.17f,.13f,h*.57f)
            door(.35f)
            for(i in 0..5) part(-.42f+i*.168f,.78f,.055f,.03f,h*.63f,h*.68f,Color(0xFFFFDF8A))
        }
    }
    // Recessed side glazing, plinth, rain gutters and rooftop equipment details.
    if(f.district!=EmpireCampusBuilding.SOUNDSTAGE) {
        for(dz in listOf(-.28f,.18f)) {
            part(-.557f,dz,.025f,.24f,h*.44f,h*.78f,dark)
            part(-.574f,dz,.018f,.205f,h*.47f,h*.75f,glass)
            part(-.585f,dz,.012f,.012f,h*.47f,h*.75f,dark)
        }
        part(.55f,-.47f,.035f,.035f,.10f,h,Color(0xFFB0B4B3))
    }
    // Upgrades visibly add roof plant and ventilation capacity without changing the economics.
    if(level.ordinal>=2 && f.district!=EmpireCampusBuilding.SOUNDSTAGE) {
        part(.34f,.20f,.21f,.28f,h+.15f,h+.36f,Color(0xFFB3C5CA))
        for(i in 0..2) part(.34f,.35f,.17f,.018f,h+.18f+i*.05f,h+.20f+i*.05f,dark)
    }
    if(level.ordinal==4) part(-.33f,-.27f,.045f,.045f,h+.19f,h+.63f,Color(0xFFB7C9D1))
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
private fun limb(a:CampusPoint,b:CampusPoint,r:Float,color:Color): List<CampusFace> {
    // Five-sided tapered rod oriented along a real joint-to-joint vector.
    val dx=b.x-a.x;val dy=b.y-a.y;val dz=b.z-a.z
    val length=sqrt(dx*dx+dy*dy+dz*dz).coerceAtLeast(.0001f)
    val ux=dx/length;val uy=dy/length;val uz=dz/length
    val ax=if(abs(uy)<.9f) 0f else 1f;val ay=if(abs(uy)<.9f) 1f else 0f
    val cx=uy*0f-uz*ay;val cy=uz*ax-ux*0f;val cz=ux*ay-uy*ax
    val norm=sqrt(cx*cx+cy*cy+cz*cz).coerceAtLeast(.0001f)
    val vx=cx/norm;val vy=cy/norm;val vz=cz/norm
    val wx=uy*vz-uz*vy;val wy=uz*vx-ux*vz;val wz=ux*vy-uy*vx
    fun ring(p:CampusPoint,rad:Float)= (0 until 5).map { i ->
        val angle=i*2f*PI.toFloat()/5f
        CampusPoint(p.x+rad*(vx*cos(angle)+wx*sin(angle)),p.y+rad*(vy*cos(angle)+wy*sin(angle)),p.z+rad*(vz*cos(angle)+wz*sin(angle)))
    }
    val first=ring(a,r);val second=ring(b,r*.86f)
    return (0 until 5).map { i -> val j=(i+1)%5
        CampusFace(listOf(first[i],first[j],second[j],second[i]),shade(color,.72f+i*.075f))
    }+CampusFace(second,color)
}
/** Rounded torso and head meshes with an economical polygon count for phone rendering. */
private fun crewEllipsoid(center:CampusPoint,rx:Float,ry:Float,rz:Float,color:Color,sides:Int=8,
    hair:Color?=null):List<CampusFace> = buildList {
    val bands=if(sides>6)4 else 3
    fun ring(i:Int,j:Int):CampusPoint {
        val latitude=-PI.toFloat()/2f+i*PI.toFloat()/bands
        val theta=j*2f*PI.toFloat()/sides
        // A small radius at the poles avoids degenerate coincident vertices.
        val r=cos(latitude).coerceAtLeast(.015f)
        return CampusPoint(center.x+rx*r*cos(theta),center.y+ry*sin(latitude),center.z+rz*r*sin(theta))
    }
    for(i in 0 until bands)for(j in 0 until sides){
        val k=(j+1)%sides
        val col=if(hair!=null&&i==bands-1)hair else shade(color,.81f+.19f*(.5f+.5f*sin(j*2f*PI.toFloat()/sides)))
        add(CampusFace(listOf(ring(i,j),ring(i,k),ring(i+1,k),ring(i+1,j)),col))
    }
}

private fun crewMesh(x:Float,z:Float,phase:Float,craft:FilmCraft,
    action:CrewAction=CrewAction.WALK,yaw:Float=0f,variant:Int=0,detailed:Boolean=false):List<CampusFace> {
    val pose=crewPose(action,phase)
    val skin=listOf(Color(0xFFAB7048),Color(0xFFD5A078),Color(0xFF875638),Color(0xFFC18B61))[Math.floorMod(craft.ordinal+variant,4)]
    val hair=listOf(Color(0xFF292321),Color(0xFF47352C),Color(0xFF232733))[Math.floorMod(craft.ordinal+variant,3)]
    val shirt=when(craft.stage) {
        CraftStage.PRE_PRODUCTION -> Color(0xFFDBDEE4)
        CraftStage.SHOOTING -> if(variant%2==0)Color(0xFFF4C15D) else Color(0xFF9D677E)
        CraftStage.POST_PRODUCTION -> Color(0xFF62B8CE)
        CraftStage.RELEASE -> if(variant%2==0)Color(0xFFD88BA8) else Color(0xFF586B9E)
    }
    val trousers=Color(0xFF34445E)
    val shoes=Color(0xFF252B34)
    val mesh=buildList {
        for(leg in pose.legs) {
            addAll(limb(leg.upper,leg.joint,.034f,trousers))
            addAll(limb(leg.joint,leg.end,.027f,trousers))
            addAll(boxFaces(leg.end.x,leg.end.z+.021f,.059f,.089f,leg.end.y-.025f,leg.end.y+.010f,shoes))
        }
        for(arm in pose.arms) {
            addAll(limb(arm.upper,arm.joint,.029f,shirt))
            addAll(limb(arm.joint,arm.end,.022f,skin))
            if(detailed)addAll(crewEllipsoid(arm.end,.021f,.027f,.019f,skin,6))
        }
        val torso=CampusPoint(0f,(pose.hips.y+pose.chest.y)/2f+.011f,pose.chest.z*.5f)
        addAll(crewEllipsoid(torso,.090f,.090f,.054f,shirt,if(detailed)8 else 6))
        addAll(limb(pose.chest,pose.neck,.025f,skin))
        addAll(crewEllipsoid(pose.head,.047f,.062f,.047f,skin,if(detailed)8 else 6,hair))
        if(detailed){
            val hy=pose.head.y;val hz=pose.head.z
            // Face and wardrobe detail only in close-up scenes; distant workers remain lightweight.
            for(side in listOf(-1f,1f)){
                addAll(boxFaces(side*.018f,hz+.043f,.012f,.009f,hy+.005f,hy+.014f,Color(0xFF302722)))
                addAll(crewEllipsoid(CampusPoint(side*.047f,hy-.008f,hz),.010f,.016f,.013f,skin,6))
            }
            addAll(boxFaces(0f,hz+.049f,.011f,.013f,hy-.013f,hy+.004f,shade(skin,1.08f)))
            addAll(boxFaces(0f,hz+.042f,.023f,.007f,hy-.029f,hy-.024f,shade(skin,.64f)))
            addAll(boxFaces(0f,pose.chest.z+.048f,.017f,.010f,pose.chest.y-.065f,pose.chest.y-.014f,shade(shirt,.66f)))
        }
    }
    val co=cos(yaw);val si=sin(yaw)
    return mesh.map { face -> face.copy(vertices=face.vertices.map { p ->
        CampusPoint(x+p.x*co+p.z*si,p.y,z-p.x*si+p.z*co)
    }) }
}
private fun cameraRig(x:Float,z:Float): List<CampusFace> = buildList {
    val dark=Color(0xFF2C3644)
    for(i in 0..2) {
        val a=i*2f*PI.toFloat()/3f
        addAll(limb(CampusPoint(x+cos(a)*.15f,.015f,z+sin(a)*.15f),CampusPoint(x,.43f,z),.018f,dark))
    }
    addAll(boxFaces(x,z,.24f,.17f,.43f,.60f,dark))
    // Lens rings, glass, viewfinder, top handle and rear battery pack.
    addAll(limb(CampusPoint(x,.515f,z+.07f),CampusPoint(x,.515f,z+.21f),.065f,Color(0xFF161F2D)))
    addAll(limb(CampusPoint(x,.515f,z+.16f),CampusPoint(x,.515f,z+.185f),.079f,Color(0xFF536070)))
    addAll(limb(CampusPoint(x,.515f,z+.21f),CampusPoint(x,.515f,z+.225f),.058f,Color(0xFF5C90A2)))
    addAll(boxFaces(x-.14f,z,.07f,.16f,.47f,.59f,Color(0xFF749CA4)))
    addAll(boxFaces(x,z-.11f,.17f,.09f,.44f,.59f,Color(0xFF202A36)))
    addAll(boxFaces(x,z,.12f,.045f,.60f,.66f,dark))
    addAll(boxFaces(x,z-.04f,.18f,.14f,.65f,.68f,dark))
    addAll(boxFaces(x+.09f,z+.01f,.022f,.018f,.57f,.588f,Color(0xFFE96C52)))
    // Shoulder pad, mounting bracket, viewfinder frame and lens focus grip.
    addAll(boxFaces(x,z-.11f,.18f,.16f,.405f,.434f,Color(0xFF191F27)))
    addAll(boxFaces(x-.14f,z-.055f,.024f,.03f,.46f,.60f,Color(0xFF30363B)))
    for(i in 0..3) addAll(limb(CampusPoint(x,.515f,z+.104f+i*.013f),
        CampusPoint(x,.515f,z+.111f+i*.013f),.071f,Color(0xFF303B45)))
    addAll(limb(CampusPoint(x-.10f,.53f,z-.08f),CampusPoint(x-.19f,.63f,z-.17f),.015f,dark))
    addAll(boxFaces(x-.19f,z-.17f,.062f,.085f,.60f,.655f,Color(0xFF172331)))
}
private fun DrawScope.renderCampus(camera: CampusCamera, assets: CraftAssets, active: Set<FilmCraft>, motion: Float,
    materials: CampusMaterials?, ownedMeshes: Map<FilmCraft,List<CampusFace>>, layout: List<CampusFacility>, lighting:CampusLighting, shadows:List<List<CampusPoint>>, quality: CampusQuality) {
    val land = Color(0xFF426F5A)
    fun ground(x:Float,z:Float,w:Float,d:Float,color:Color,mat:CampusMaterial?=null) = face(camera,
        listOf(CampusPoint(x-w/2,0f,z-d/2),CampusPoint(x+w/2,0f,z-d/2),
            CampusPoint(x+w/2,0f,z+d/2),CampusPoint(x-w/2,0f,z+d/2)),color,materials,mat,lighting)
    // Surrounding countryside and public approach road, so the site is not a floating grass tile.
    ground(0f,0f,27f,25f,Color(0xFF385948),CampusMaterial.GRASS)
    ground(0f,0f,18.4f,17.1f,Color(0xFFB1A387))
    ground(0f,0f,17.8f,16.5f,land,CampusMaterial.GRASS)
    ground(0f,10.15f,2.1f,3.8f,Color(0xFF414B55),CampusMaterial.ASPHALT)
    // The office district occupies the middle; routing the road around it keeps all six plots usable.
    for(z in listOf(-5.38f,5.38f)){
        ground(0f,z,1.45f,5.75f,Color(0xFFC3B69C))
        ground(0f,z,1.15f,5.75f,Color(0xFF4A5665),CampusMaterial.ASPHALT)
    }
    for(z in listOf(-2.5f,2.5f)){
        ground(0f,z,17.8f,.90f,Color(0xFFC3B69C))
        ground(0f,z,17.8f,.65f,Color(0xFF4A5665),CampusMaterial.ASPHALT)
    }
    for (i in -10..10) if(abs(i*.72f)>2.75f) ground(0f,i*.72f,.028f,.30f,Color(0xFFDDC991))
    for (i in -11..11) for(z in listOf(-2.5f,2.5f))
        ground(i*.72f,z,.30f,.028f,Color(0xFFDDC991))
    if (quality != CampusQuality.LOW) {
        for (z in listOf(7.06f, 8.72f)) for (stripe in -3..3)
            ground(stripe * .22f, z, .12f, .26f, Color(0xFFECE2CB))
        for (x in listOf(-6.6f, 6.6f)) {
            for (side in listOf(-1f, 1f)) {
                ground(x + side * 1.05f, 6.9f, .19f, 1.85f, Color(0xFF927653))
                ground(x, 6.9f + side * .90f, 2.1f, .19f, Color(0xFF927653))
            }
        }
    }
    val faces = mutableListOf<CampusFace>()
    // Perimeter wall with a real entrance opening, corner posts and exterior planting.
    val fence=Color(0xFFC9AF80)
    for(x in listOf(-9f,9f)){
        faces+=boxFaces(x,0f,.12f,16.7f,0f,.34f,fence,CampusMaterial.WALL)
        for(z in listOf(-8f,-4f,0f,4f,8f)) faces+=boxFaces(x,z,.24f,.24f,0f,.56f,shade(fence,1.1f))
    }
    faces+=boxFaces(0f,-8.36f,18f,.12f,0f,.34f,fence,CampusMaterial.WALL)
    for(x in listOf(-5.04f,5.04f))faces+=boxFaces(x,8.36f,7.92f,.12f,0f,.34f,fence,CampusMaterial.WALL)
    for(x in listOf(-11f,11f))for(z in listOf(-8f,-3f,3f,8f))faces+=palmFaces(x,z)
    // Landmark entrance, security posts and a central road; not purchasable craft assets.
    for (x in listOf(-.88f,.88f)) {
        faces += boxFaces(x,7.75f,.45f,.60f,0f,1.65f,Color(0xFFD6B274),CampusMaterial.WALL)
        faces += boxFaces(x,7.75f,.55f,.70f,1.65f,1.82f,Color(0xFFEDCB8C))
    }
    // Segment-built sandstone entrance arch with bevelled alternating voussoirs.
    for(i in 0 until 12) {
        val a=i*PI.toFloat()/12f;val b=(i+1)*PI.toFloat()/12f
        fun archPoint(angle:Float,r:Float,z:Float)=CampusPoint(cos(angle)*r,1.43f+sin(angle)*r,z)
        val p=listOf(archPoint(a,.68f,7.47f),archPoint(b,.68f,7.47f),
            archPoint(b,.96f,7.47f),archPoint(a,.96f,7.47f))
        val q=p.map { it.copy(z=8.03f) }
        val col=if(i%2==0)Color(0xFFD4AD70)else Color(0xFFE3C18A)
        faces+=CampusFace(p,col,CampusMaterial.WALL)
        faces+=CampusFace(q.reversed(),shade(col,.88f),CampusMaterial.WALL)
        for(k in 0..3) {
            val next=(k+1)%4
            faces+=CampusFace(listOf(p[k],q[k],q[next],p[next]),shade(col,if(k==2)1.08f else .78f))
        }
    }
    faces += boxFaces(0f,7.42f,.50f,.11f,2.17f,2.36f,Color(0xFFA77542))
    faces += boxFaces(0f,7.35f,.38f,.035f,2.20f,2.32f,Color(0xFFFFD894))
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
    if (quality != CampusQuality.LOW) {
        for (x in listOf(-7.95f, 7.95f)) for (z in listOf(-6.7f, -4.1f, 4.1f, 6.7f)) {
            faces += boxFaces(x, z, .46f, .34f, 0f, .11f, Color(0xFFC3A87D))
            faces += boxFaces(x, z, .38f, .27f, .11f, .23f, Color(0xFF286044))
            for (dx in listOf(-.10f, .10f))
                faces += boxFaces(x + dx, z, .085f, .10f, .22f, .285f, Color(0xFFD581A9))
        }
    }
    // Draw all foundations before shadows so a neighboring ground tile cannot erase them.
    for(f in layout)ground(f.x,f.z,1.27f,1.25f,Color(0xFFB4A88E))
    for(polygon in shadows)face(camera,polygon,Color(0xFF020C18).copy(alpha=lighting.shadowStrength))
    for (f in layout) {
        val level = assets.level(f.craft,CraftAssetKind.FACILITY)
        val color = districtColor(f.district)
        if (level == null) {
            faces += boxFaces(f.x,f.z,1.12f,1.08f,0f,.12f,Color(0xFFB7A589))
            // Low colored corner posts outline each construction plot; no fictional owned building.
            for(dx in listOf(-.50f,.50f)) for(dz in listOf(-.47f,.47f))
                faces += boxFaces(f.x+dx,f.z+dz,.09f,.09f,.12f,.28f,color)
            faces += boxFaces(f.x,f.z,.16f,.16f,.12f,.40f,color)
        } else {
            faces += ownedMeshes[f.craft].orEmpty()
        }
    }
    // Small trees, road lamps and moving crew silhouettes give readable spatial scale.
    for (z in listOf(-7f,-3.6f,0f,3.6f,7f)) for(x in listOf(-8f,8f)) {
        faces += palmFaces(x,z)
    }
    for (z in listOf(-6f,-1f,1f,6f)) {
        faces += boxFaces(.75f,z,.065f,.065f,0f,.82f,Color(0xFFB7B9BA))
        faces += boxFaces(.67f,z,.22f,.12f,.79f,.85f,Color(0xFFF0DEAA)).map { it.copy(emissive=true) }
        if(lighting==CampusLighting.NIGHT) {
            // Soft pools on the roadway, projected in world coordinates.
            for(i in 4 downTo 1) {
                val radius=i*.19f
                val ring=(0 until 16).map { k ->
                    val a=k*2f*PI.toFloat()/16f
                    CampusPoint(.52f+cos(a)*radius,.001f,z+sin(a)*radius)
                }
                face(camera,ring,Color(1f,.76f,.32f,.045f))
            }
        }
    }
    // Studio transport follows the road while an in-house production runs.
    if (active.isNotEmpty()) {
        val z=3.1f+4.2f*motion
        faces += boxFaces(-.29f,z,.39f,.82f,.07f,.32f,Color(0xFFE6DDCF))
        faces += boxFaces(-.29f,z-.20f,.34f,.29f,.32f,.47f,Color(0xFFB9D7E0))
        for(dx in listOf(-.49f,-.09f)) for(dz in listOf(-.24f,.24f))
            faces += boxFaces(dx,z+dz,.08f,.17f,0f,.14f,Color(0xFF30333D))
    }
    for ((index, f) in layout.asSequence().filter { it.craft in active }.take(quality.crewLimit).withIndex()) {
        val t = (motion + index * .19f) % 1f
        val x = f.x + crewWalkOffset(t,.42f)
        val z = f.z + .72f
        faces += crewMesh(x,z,t,f.craft,CrewAction.WALK,crewWalkYaw(t),index)
        if(f.craft.stage==CraftStage.SHOOTING) faces += cameraRig(f.x+.48f,f.z+.70f)
    }
    faces.depthOrder(camera).forEach { face(camera,it.vertices,it.color,materials,it.material,lighting,it.emissive) }
    for(f in layout.filter { it.craft in active }) {
        val p = camera.project(CampusPoint(f.x,facilityHeight(assets.level(f.craft,CraftAssetKind.FACILITY))+.24f,f.z))
        drawCircle(Color(0xFFF8D66C),radius=3.2.dp.toPx(),center=p)
    }
}

@Composable
private fun rememberCampusMaterials(): CampusMaterials? {
    val context = LocalContext.current
    return remember(context) {
        BitmapFactory.decodeResource(context.resources,R.drawable.empire_campus_materials,
            BitmapFactory.Options().apply { inScaled=false })?.let(::CampusMaterials)
    }
}

/** A rotatable cutaway room with actual equipment ownership reflected in the mesh. */
private fun facilityInteriorMesh(craft: FilmCraft, equipment: CraftCapability?, planned: Boolean,
    operation: SandboxEquipmentState? = null, type: SandboxEquipmentType? = null): List<CampusFace> = buildList {
    val district=EmpireCampusBuilding.entries.first { craft in it.crafts }
    val paint=districtColor(district)
    val steel=Color(0xFF657582);val dark=Color(0xFF293848);val wood=Color(0xFFC9A578)
    val glass=Color(0xFF75BBD0);val white=Color(0xFFE8E8DF)
    fun part(x:Float,z:Float,w:Float,d:Float,y0:Float,y1:Float,color:Color,
        wall:CampusMaterial?=null,top:CampusMaterial?=null) {
        addAll(boxFaces(x,z,w,d,y0,y1,color,wall,top))
    }
    fun desk(x:Float,z:Float,computer:Boolean=true) {
        part(x,z,.64f,.38f,.355f,.374f,shade(wood,.62f))
        part(x,z,.62f,.36f,.374f,.42f,wood)
        part(x,z+.184f,.61f,.018f,.395f,.420f,shade(wood,1.12f))
        for(dx in listOf(-.25f,.25f))for(dz in listOf(-.13f,.13f))part(x+dx,z+dz,.055f,.055f,0f,.36f,steel)
        if(computer) {
            part(x,z-.10f,.12f,.12f,.42f,.435f,steel)
            part(x,z-.10f,.045f,.045f,.435f,.49f,dark)
            part(x,z-.10f,.30f,.035f,.44f,.65f,dark)
            part(x,z-.075f,.24f,.012f,.47f,.62f,glass)
            for(i in 0..2)part(x-.035f,z-.065f,.15f,.009f,.49f+i*.035f,.502f+i*.035f,shade(glass,.65f+i*.12f))
            part(x+.095f,z-.064f,.035f,.010f,.49f,.61f,Color(0xFFD3C685))
            part(x,z+.09f,.25f,.12f,.42f,.445f,steel)
        } else {
            part(x-.10f,z,.22f,.18f,.42f,.46f,white)
            part(x+.17f,z-.03f,.10f,.09f,.42f,.49f,dark)
        }
        part(x,z+.34f,.25f,.22f,.18f,.24f,paint)
        part(x,z+.44f,.25f,.03f,.24f,.50f,paint)
        part(x,z+.34f,.06f,.06f,0f,.18f,steel)
    }
    fun rack(x:Float,z:Float) {
        for(dx in listOf(-.22f,.22f))part(x+dx,z,.055f,.28f,0f,.86f,steel)
        for(y in listOf(.15f,.40f,.68f))part(x,z,.49f,.32f,y,y+.035f,steel)
    }
    fun stageLight(x:Float,z:Float) {
        for(i in 0..2) {
            val a=i*2f*PI.toFloat()/3f
            addAll(limb(CampusPoint(x+cos(a)*.14f,0f,z+sin(a)*.14f),CampusPoint(x,.60f,z),.017f,steel))
        }
        part(x,z,.20f,.15f,.57f,.74f,dark)
        val lamp=if(type==SandboxEquipmentType.LIGHT && operation!=null) {
            if(operation.running) Color(1f,.96f-operation.second*.28f,1f-operation.second*.62f).let { shade(it,.25f+.75f*operation.first) }
            else Color(0xFF414653)
        } else Color(0xFFFFE19A)
        part(x,z+.085f,.15f,.025f,.60f,.71f,lamp)
        if(type==SandboxEquipmentType.LIGHT && operation?.running==true) {
            add(CampusFace(listOf(CampusPoint(x-.08f,.61f,z+.10f),CampusPoint(x+.08f,.61f,z+.10f),
                CampusPoint(x+.39f,.04f,z+.51f),CampusPoint(x-.39f,.04f,z+.51f)),
                lamp.copy(alpha=.14f+.25f*operation.first)))
        }
    }
    fun microphone(x:Float,z:Float) {
        addAll(limb(CampusPoint(x,0f,z),CampusPoint(x,.66f,z),.022f,steel))
        addAll(limb(CampusPoint(x,.63f,z),CampusPoint(x,.76f,z+.10f),.042f,dark))
        part(x,z,.18f,.18f,0f,.04f,steel)
    }
    fun console(x:Float,z:Float) {
        desk(x,z,false)
        part(x,z-.02f,.54f,.29f,.43f,.49f,dark)
        for(i in 0..5)for(j in 0..1)part(x-.21f+i*.084f,z-.09f+j*.10f,.035f,.035f,.49f,.52f,
            if(i%2==0)glass else Color(0xFFE8C268))
    }
    fun wardrobe(x:Float,z:Float) {
        part(x-.28f,z,.05f,.08f,0f,.83f,steel);part(x+.28f,z,.05f,.08f,0f,.83f,steel)
        part(x,z,.60f,.035f,.81f,.85f,steel)
        val colors=listOf(Color(0xFFE29979),Color(0xFF74ACCA),Color(0xFFBD86AC),Color(0xFFDBCD78))
        for(i in 0..3)part(x-.21f+i*.14f,z,.11f,.13f,.20f,.76f,colors[i])
    }
    // Cutaway boundary and fixed utility strips; the low walls do not obscure the machinery during orbit.
    part(0f,0f,2.25f,1.75f,0f,.035f,Color(0xFFC6BAA6),top=CampusMaterial.WALL)
    if(operation!=null) {
        for(i in -4..4)part(i*.24f,0f,.012f,1.69f,.035f,.039f,Color(0xFF9C9585))
        for(i in -3..3)part(0f,i*.24f,2.18f,.012f,.035f,.039f,Color(0xFF9C9585))
        part(0f,-.83f,2.17f,.04f,.035f,.11f,steel)
    }
    part(0f,-.86f,2.25f,.045f,.035f,.28f,paint,wall=CampusMaterial.WALL)
    part(-1.10f,0f,.045f,1.70f,.035f,.28f,paint,wall=CampusMaterial.WALL)
    part(1.10f,0f,.045f,1.70f,.035f,.17f,paint,wall=CampusMaterial.WALL)
    part(0f,.86f,2.25f,.035f,.035f,.11f,paint)
    if(equipment==null && !planned) return@buildList
    when(craft) {
        FilmCraft.WRITING, FilmCraft.DIRECTION, FilmCraft.CASTING, FilmCraft.PRODUCTION_MANAGEMENT, FilmCraft.LOCATION -> {
            desk(-.54f,-.32f,craft!=FilmCraft.WRITING);desk(.55f,-.32f)
            if(craft==FilmCraft.CASTING) addAll(cameraRig(0f,.35f))
        }
        FilmCraft.TRANSPORTATION -> {
            part(.15f,-.09f,.63f,1.14f,.10f,.40f,white)
            part(.15f,-.39f,.52f,.43f,.40f,.61f,glass)
            for(dx in listOf(-.18f,.48f))for(dz in listOf(-.47f,.30f))part(dx,dz,.12f,.23f,0f,.22f,dark)
            rack(-.67f,-.35f)
        }
        FilmCraft.ACTING, FilmCraft.STUNTS, FilmCraft.CHOREOGRAPHY -> {
            part(0f,-.08f,1.38f,1.04f,.04f,.12f,wood)
            part(0f,-.64f,1.38f,.05f,.14f,.86f,glass)
            stageLight(-.80f,.48f);addAll(cameraRig(.80f,.47f))
        }
        FilmCraft.ART_DIRECTION, FilmCraft.SET_CONSTRUCTION, FilmCraft.PROPS, FilmCraft.PRACTICAL_EFFECTS -> {
            desk(-.62f,-.31f,false);rack(.74f,-.37f)
            part(0f,.32f,.55f,.33f,.04f,.34f,wood)
            part(0f,.32f,.37f,.20f,.34f,.64f,Color(0xFFB98365))
            stageLight(.77f,.48f)
        }
        FilmCraft.CINEMATOGRAPHY, FilmCraft.CAMERA_OPERATIONS, FilmCraft.LIGHTING -> {
            rack(-.73f,-.42f);rack(.73f,-.42f)
            for(dx in listOf(-.73f,.73f))for(y in listOf(.20f,.45f,.72f))part(dx,-.42f,.26f,.19f,y,y+.13f,dark)
            val rig=cameraRig(-.35f,.35f)
            if(type==SandboxEquipmentType.CAMERA && operation!=null) {
                val a=(operation.first-.5f)*PI.toFloat()
                val lens=.75f+operation.second*.65f
                addAll(rig.map { face -> face.copy(vertices=face.vertices.map { p ->
                    if(p.y<.43f) p else {
                        val x=p.x+.35f; val z=(p.z-.35f)*lens
                        CampusPoint(-.35f+x*cos(a)-z*sin(a),p.y,.35f+x*sin(a)+z*cos(a))
                    }
                }) })
            } else addAll(rig)
            stageLight(.46f,.35f)
        }
        FilmCraft.MUSIC, FilmCraft.SINGING, FilmCraft.DUBBING, FilmCraft.PRODUCTION_SOUND, FilmCraft.SOUND_DESIGN -> {
            console(-.65f,-.32f);microphone(.58f,.12f)
            part(.62f,-.53f,.30f,.20f,.08f,.64f,dark)
            part(.12f,-.63f,.04f,.34f,.04f,.84f,glass)
            if(craft==FilmCraft.MUSIC) {
                part(.52f,.53f,.64f,.30f,.37f,.44f,dark)
                for(i in 0..9)part(.23f+i*.061f,.54f,.052f,.20f,.44f,.46f,white)
            }
        }
        FilmCraft.COSTUME -> { wardrobe(-.55f,-.25f);wardrobe(.52f,-.25f);desk(0f,.36f,false) }
        FilmCraft.MAKEUP, FilmCraft.HAIR_STYLING -> {
            desk(-.56f,-.26f,false);desk(.56f,-.26f,false)
            for(dx in listOf(-.56f,.56f)) {
                part(dx,-.43f,.42f,.035f,.44f,.85f,glass)
                for(i in 0..3)part(dx-.17f+i*.10f,-.40f,.048f,.028f,.80f,.86f,white)
            }
        }
        FilmCraft.EDITING, FilmCraft.VISUAL_EFFECTS, FilmCraft.COLOR_GRADING -> {
            desk(-.55f,-.32f);desk(.55f,-.32f)
            part(0f,-.69f,.65f,.03f,.44f,.91f,dark)
            part(0f,-.66f,.58f,.02f,.48f,.86f,glass)
            if(craft==FilmCraft.VISUAL_EFFECTS) rack(.76f,.47f)
        }
        FilmCraft.PUBLICITY, FilmCraft.DISTRIBUTION -> {
            desk(-.63f,-.40f)
            part(.54f,-.61f,.78f,.045f,.32f,.89f,dark)
            part(.54f,-.58f,.68f,.016f,.38f,.83f,glass)
            for(x in listOf(.31f,.71f))for(z in listOf(.08f,.49f)) {
                part(x,z,.26f,.25f,.10f,.24f,paint);part(x,z+.11f,.26f,.045f,.24f,.55f,paint)
            }
        }
    }
    if((equipment?.ordinal ?: 0)>=2) {
        rack(0f,-.62f)
        for(y in listOf(.18f,.43f,.71f))part(0f,-.62f,.28f,.22f,y,y+.12f,Color(0xFFB7CCD3))
    }
}

/** Film-set props are illustrative production activity, not studio-owned inventory. */
private fun shootingSetMesh(genre: Genre, importedSet: StaticModelPreview.Mesh? = null): List<CampusFace> = buildList {
    val dark=Color(0xFF303B47); val wood=Color(0xFFC49E71); val wall=Color(0xFFC6B79F)
    fun prop(x:Float,z:Float,w:Float,d:Float,y0:Float,y1:Float,color:Color, material:CampusMaterial?=null) {
        addAll(boxFaces(x,z,w,d,y0,y1,color,material))
    }
    prop(0f,0f,2.90f,2.14f,0f,.035f,Color(0xFF7B827F))
    val customSet=importedFaces(importedSet,0f,-.48f,.035f,2.48f,1.15f,.95f,wall)
    if(customSet!=null) addAll(customSet) else when(genre) {
        Genre.ACTION -> {
            // Urban backlot facade and picture vehicle.
            prop(0f,-.90f,2.6f,.22f,.035f,1.05f,wall,CampusMaterial.WALL)
            for(x in listOf(-1f,-.33f,.33f,1f))prop(x,-.77f,.32f,.035f,.52f,.88f,Color(0xFF7EA4BA))
            prop(.10f,-.76f,.36f,.035f,.04f,.52f,dark)
            prop(.66f,.17f,.78f,.39f,.07f,.27f,Color(0xFFBD704D))
            prop(.66f,.12f,.39f,.34f,.27f,.43f,Color(0xFF68828E))
            for(x in listOf(.39f,.92f))for(z in listOf(-.02f,.36f))prop(x,z,.16f,.08f,0f,.17f,dark)
        }
        Genre.ROMANCE -> {
            prop(0f,0f,2.87f,2.11f,.035f,.05f,Color(0xFF6C9559))
            for(x in listOf(-1.16f,1.16f)) {
                addAll(palmFaces(x,-.65f))
                prop(x,-.06f,.38f,.57f,.05f,.18f,Color(0xFF589553))
                for(z in listOf(-.24f,.05f,.24f))prop(x,z,.12f,.12f,.18f,.25f,Color(0xFFCF7996))
            }
            prop(0f,-.58f,.84f,.28f,.16f,.24f,wood)
            prop(0f,-.70f,.84f,.045f,.24f,.48f,wood)
            for(x in listOf(-.32f,.32f))prop(x,-.59f,.055f,.055f,.05f,.16f,dark)
        }
        Genre.THRILLER -> {
            prop(0f,-.88f,2.65f,.20f,.04f,1.22f,Color(0xFF53606C))
            for(x in listOf(-1f,0f,1f)) {
                prop(x,-.76f,.40f,.035f,.05f,.86f,Color(0xFF26333E))
                prop(x,-.73f,.48f,.06f,.90f,.99f,Color(0xFFFFD49B))
            }
            prop(-1.2f,-.45f,.14f,.82f,.04f,.75f,Color(0xFF435362))
        }
        Genre.COMEDY -> {
            // Colorful sitcom interior: kitchen counter, cafe stools and wall shelving.
            prop(0f,-.90f,2.65f,.18f,.04f,1.04f,Color(0xFFB8CEC2),CampusMaterial.WALL)
            prop(-.77f,-.78f,.66f,.04f,.46f,.88f,Color(0xFF75B4C7))
            for(x in listOf(-1.06f,-.48f))prop(x,-.75f,.04f,.04f,.44f,.91f,Color(0xFFF4DCAB))
            prop(.58f,-.61f,1.10f,.36f,.04f,.48f,Color(0xFF638E9C))
            prop(.58f,-.61f,1.16f,.40f,.48f,.54f,Color(0xFFF4DFB2))
            for(x in listOf(.19f,.58f,.97f))prop(x,-.41f,.31f,.035f,.12f,.39f,Color(0xFFCEE0D0))
            for(x in listOf(-.89f,-.51f)) {
                prop(x,.02f,.055f,.055f,.04f,.28f,dark)
                prop(x,.02f,.23f,.23f,.28f,.34f,Color(0xFFE39A57))
            }
            prop(.79f,-.78f,.78f,.16f,.70f,.75f,wood)
            for(i in 0..3)prop(.49f+i*.19f,-.72f,.09f,.08f,.75f,.89f,if(i%2==0)Color(0xFFE5BE65) else Color(0xFFD98076))
        }
        else -> {
            // Interior dialogue set for drama.
            prop(0f,-.89f,2.65f,.18f,.04f,1.04f,wall,CampusMaterial.WALL)
            prop(-.62f,-.78f,.74f,.05f,.47f,.90f,Color(0xFF78AFC2))
            prop(.62f,-.78f,.38f,.05f,.04f,.80f,wood)
            prop(-.36f,-.25f,.88f,.38f,.10f,.26f,Color(0xFF9975A1))
            prop(-.36f,-.40f,.88f,.09f,.26f,.55f,Color(0xFF9975A1))
            prop(.39f,.25f,.55f,.36f,.27f,.33f,wood)
            for(x in listOf(.19f,.59f))for(z in listOf(.12f,.38f))prop(x,z,.05f,.05f,.04f,.27f,dark)
        }
    }
    for(x in listOf(-1.15f,1.15f)) {
        for(i in 0..2) {
            val a=i*2f*PI.toFloat()/3f
            addAll(limb(CampusPoint(x+cos(a)*.15f,.04f,.69f+sin(a)*.15f),CampusPoint(x,.76f,.69f),.018f,dark))
        }
        prop(x,.69f,.24f,.15f,.73f,.90f,dark)
        prop(x,.61f,.18f,.025f,.76f,.87f,Color(0xFFFFE2A6))
    }
    // Equipment carts, dolly rails, practical set dressing and additional rig lighting.
    for(z in listOf(.72f,.95f))prop(-.32f,z,1.42f,.035f,.04f,.065f,dark)
    for(x in listOf(-.94f,.25f))prop(x,.835f,.045f,.25f,.045f,.075f,dark)
    prop(1.10f,-.13f,.32f,.40f,.06f,.22f,dark)
    prop(1.10f,-.13f,.28f,.34f,.22f,.29f,Color(0xFFB7BABA))
    for(x in listOf(-1.23f,1.23f)) {
        prop(x,-.93f,.075f,.075f,.04f,1.28f,dark)
        prop(x,-.92f,.20f,.12f,1.12f,1.25f,Color(0xFFFFD28B))
    }
    prop(0f,-.94f,2.56f,.10f,1.27f,1.35f,dark)
    for(x in listOf(-.78f,0f,.78f))prop(x,-.85f,.16f,.14f,1.16f,1.29f,Color(0xFFE6B974))
}
private fun releaseSetMesh(): List<CampusFace> = buildList {
    val floor=Color(0xFF473B49);val gold=Color(0xFFFFCD77);val red=Color(0xFFB34355);val dark=Color(0xFF2F3541)
    fun prop(x:Float,z:Float,w:Float,d:Float,y0:Float,y1:Float,col:Color) {
        addAll(boxFaces(x,z,w,d,y0,y1,col))
    }
    prop(0f,0f,2.8f,2.1f,0f,.04f,floor)
    prop(0f,.20f,.78f,1.68f,.04f,.055f,red)
    prop(0f,-.82f,2.35f,.18f,.04f,1.13f,dark)
    prop(0f,-.71f,1.70f,.045f,.35f,.97f,Color(0xFFB1D5DA))
    prop(0f,-.66f,1.88f,.035f,.24f,.33f,gold)
    // Marquee, theatre pillars and gold carpet trim.
    prop(0f,-.71f,2.52f,.20f,1.13f,1.30f,gold)
    for(i in -6..6)prop(i*.18f,-.59f,.07f,.035f,1.17f,1.24f,Color(0xFFFFEAC1))
    for(x in listOf(-.41f,.41f))prop(x,.20f,.045f,1.68f,.055f,.070f,gold)
    for(x in listOf(-1.28f,1.28f)) {
        prop(x,-.88f,.20f,.20f,.04f,1.16f,gold)
        for(z in listOf(-.12f,.56f)) {
            prop(x,z,.27f,.26f,.06f,.25f,dark)
            prop(x,z,.18f,.17f,.25f,.50f,Color(0xFFE8C570))
        }
    }
    for(x in listOf(-1.05f,1.05f)) {
        prop(x,-.62f,.16f,.18f,.04f,1.20f,gold)
        for(z in listOf(-.28f,.30f,.82f))prop(x,z,.070f,.070f,.04f,.43f,gold)
        for(z in listOf(.01f,.56f))prop(x,z,.035f,.46f,.31f,.36f,red)
    }
}

/** Stage-specific scenery. Objects are illustrative, not new purchased assets. */
private fun productionOfficeMesh(editing:Boolean):List<CampusFace> = buildList {
    val floor=Color(0xFFB2A18A);val wall=Color(0xFF6F7984);val wood=Color(0xFFB48657)
    val steel=Color(0xFF303B48);val blue=Color(0xFF72C4D2);val light=Color(0xFFFDE1A0)
    fun part(x:Float,z:Float,w:Float,d:Float,y0:Float,y1:Float,c:Color,mat:CampusMaterial?=null) {
        addAll(boxFaces(x,z,w,d,y0,y1,c,mat))
    }
    part(0f,0f,2.95f,2.24f,0f,.055f,floor)
    // Inlaid timber or acoustic floor, cutaway walls with a rear window and skirting.
    for(i in -6..6)part(i*.22f,0f,.012f,2.18f,.055f,.059f,shade(floor,.74f))
    part(0f,-1.07f,2.95f,.10f,.055f,.90f,wall,CampusMaterial.WALL)
    part(-1.42f,0f,.09f,2.1f,.055f,.32f,wall)
    part(1.42f,0f,.09f,2.1f,.055f,.25f,wall)
    part(0f,-1.005f,2.8f,.035f,.055f,.12f,steel)
    if(editing) {
        for(i in -5..5)part(i*.24f,-1.005f,.20f,.04f,.22f,.86f,if(i%2==0) steel else shade(wall,.70f))
    } else {
        part(0f,-1.003f,1.6f,.034f,.32f,.78f,blue)
        for(x in listOf(-.8f,-.27f,.27f,.8f))part(x,-.98f,.032f,.02f,.31f,.8f,steel)
        part(0f,-.98f,1.65f,.02f,.30f,.34f,wood)
    }
    fun desk(x:Float,z:Float,wide:Float) {
        part(x,z,wide,.50f,.40f,.46f,wood)
        for(dx in listOf(-wide/2+.05f,wide/2-.05f)) for(dz in listOf(-.19f,.19f))
            part(x+dx,z+dz,.045f,.045f,.06f,.40f,steel)
    }
    fun monitor(x:Float,z:Float,w:Float) {
        part(x,z,.05f,.12f,.46f,.54f,steel)
        part(x,z-.02f,w,.055f,.53f,.82f,steel)
        part(x,z+.015f,w-.035f,.012f,.56f,.79f,blue)
        for(i in 0..3)part(x,z+.027f,w*.8f,.012f,.58f+i*.04f,.595f+i*.04f,
            if(i%2==0)Color(0xFF416F8A) else Color(0xFFB3DAAE))
    }
    fun chair(x:Float,z:Float) {
        part(x,z,.24f,.25f,.24f,.30f,steel)
        part(x,z+.11f,.24f,.05f,.30f,.54f,steel)
        part(x,z,.05f,.05f,.06f,.24f,steel)
        part(x,z,.28f,.08f,.06f,.10f,steel)
    }
    if(editing) {
        for(x in listOf(-.77f,.77f)) {
            desk(x,-.48f,1.14f)
            for(dx in listOf(-.24f,.24f))monitor(x+dx,-.63f,.44f)
            part(x,-.32f,.48f,.15f,.46f,.49f,steel)
            for(i in 0..5)part(x-.2f+i*.07f,-.31f,.04f,.08f,.49f,.51f,if(i%2==0)blue else light)
            chair(x,.04f)
        }
        // Equipment rack, storage drives and reference display.
        part(0f,-.78f,.35f,.35f,.06f,.75f,steel)
        for(i in 0..4)part(0f,-.59f,.29f,.02f,.12f+i*.12f,.17f+i*.12f,blue)
        part(0f,-.99f,.8f,.03f,.96f,1.33f,steel)
        part(0f,-.965f,.74f,.015f,.99f,1.30f,blue)
    } else {
        desk(-.70f,-.39f,1.15f)
        monitor(-.85f,-.55f,.46f)
        part(-.37f,-.30f,.26f,.20f,.46f,.48f,Color(0xFFF3E7D0))
        chair(-.70f,.03f)
        desk(.70f,-.39f,1.0f)
        for(i in 0..3)part(.44f+i*.15f,-.36f,.12f,.24f,.46f,.49f,Color(0xFFDFD9C9))
        chair(.70f,.03f)
        // Storyboard pinned to a freestanding frame.
        part(1.05f,-.83f,.50f,.04f,.45f,1.02f,Color(0xFFEEE0C5))
        for(i in 0..2)for(j in 0..1)part(.89f+i*.16f,-.80f,.12f,.014f,.51f+j*.22f,.69f+j*.22f,if(i%2==0)blue else wood)
        part(1.05f,-.83f,.05f,.07f,.06f,.45f,steel)
    }
    // Low storage cabinets and a practical desk lamp.
    for(x in listOf(-1.12f,1.12f)) {
        part(x,.74f,.44f,.45f,.06f,.38f,wood)
        for(i in 0..1)part(x,.98f,.35f,.015f,.09f+i*.14f,.19f+i*.14f,shade(wood,.75f))
        part(x,.72f,.05f,.05f,.38f,.61f,steel)
        part(x,.72f,.19f,.18f,.61f,.69f,light)
    }
}

/** Anchors stay attached to the stage scenery when the player orbits or zooms. */
internal data class LiveSceneStation(val craft:FilmCraft,val label:String,val point:CampusPoint,val purpose:String)
internal fun liveSceneStations(stage:Int):List<LiveSceneStation> = when(stage) {
    0 -> listOf(
        LiveSceneStation(FilmCraft.WRITING,"Script desk",CampusPoint(-.37f,.52f,-.30f),"Develop the script and prepare the scene breakdown."),
        LiveSceneStation(FilmCraft.DIRECTION,"Storyboard",CampusPoint(1.05f,.88f,-.83f),"Plan shots and coordinate the film's creative direction."),
        LiveSceneStation(FilmCraft.PRODUCTION_MANAGEMENT,"Production crew",CampusPoint(.70f,.48f,.29f),"Organize the shooting schedule and crew bookings.")
    )
    1 -> listOf(
        LiveSceneStation(FilmCraft.CINEMATOGRAPHY,"Camera rig",CampusPoint(-.62f,.64f,.71f),"Frame and photograph the scene."),
        LiveSceneStation(FilmCraft.LIGHTING,"Studio lights",CampusPoint(1.15f,.92f,.69f),"Set exposure, mood and continuity for each shot."),
        LiveSceneStation(FilmCraft.ACTING,"Performer area",CampusPoint(0f,.46f,-.16f),"Actors rehearse and perform their scenes.")
    )
    2 -> listOf(
        LiveSceneStation(FilmCraft.EDITING,"Edit workstation",CampusPoint(-.77f,.81f,-.55f),"Assemble takes into a continuous film."),
        LiveSceneStation(FilmCraft.COLOR_GRADING,"Grading monitors",CampusPoint(.77f,.81f,-.55f),"Match color and contrast across finished shots."),
        LiveSceneStation(FilmCraft.SOUND_DESIGN,"Equipment rack",CampusPoint(0f,.69f,-.69f),"Review effects and the final sound mix.")
    )
    else -> listOf(
        LiveSceneStation(FilmCraft.PUBLICITY,"Red carpet",CampusPoint(-.88f,.42f,.34f),"Prepare publicity and audience awareness."),
        LiveSceneStation(FilmCraft.DISTRIBUTION,"Premiere screen",CampusPoint(0f,.74f,-.64f),"Coordinate exhibition and distribution.")
    )
}

private fun liveContactShadow(x: Float, z: Float): CampusFace = CampusFace(
    (0 until 12).map { index ->
        val angle = index * 2f * PI.toFloat() / 12f
        CampusPoint(x + .15f * cos(angle), .063f, z + .10f * sin(angle))
    }, Color(0x38061120))

private fun liveCameraHead(mesh: List<CampusFace>, phase: Float): List<CampusFace> {
    val angle = productionPreviewCameraPan(phase)
    val co = cos(angle); val si = sin(angle)
    return mesh.map { face ->
        // Keep the tripod and marker in their fixed world position.
        if (face.vertices.any { it.y < .43f }) face else face.copy(vertices = face.vertices.map { point ->
            val x = point.x + .62f; val z = point.z - .71f
            point.copy(x = -.62f + x * co - z * si, z = .71f + x * si + z * co)
        })
    }
}

private fun liveScreenActivity(stage: Int, phase: Float): List<CampusFace> = when (stage) {
    // Moving edit playhead along the two monitor timelines. No flashing.
    2 -> {
        val x = -.77f - .24f - .14f + .28f * productionPreviewPlayhead(phase)
        boxFaces(x,-.593f,.018f,.009f,.575f,.785f,Color(0xFFFFD58D))
    }
    // A small highlighted current storyboard card on the planning board.
    0 -> {
        val index = (productionPreviewPlayhead(phase) * 3).toInt().coerceIn(0, 2)
        boxFaces(.89f+index*.16f,-.785f,.11f,.008f,.51f,.535f,Color(0xFFFFD58D))
    }
    else -> emptyList()
}

/** Live production scene: animation follows the real stage and pauses with the game clock. */
@Composable
internal fun EmpireLiveProductionScene(stage: Int, genre: Genre, fraction: Float, running: Boolean,
    reducedMotion: Boolean, modifier: Modifier=Modifier, interactive: Boolean=false,
    craftStatus: (FilmCraft)->String = { "" }, onInspectCraft: ((FilmCraft)->Unit)? = null) {
    val graphics = rememberCampusGraphics()
    val quality = remember(graphics) { campusQuality(graphics.getString("quality", null)) }
    val materials = if (quality != CampusQuality.LOW) rememberCampusMaterials() else null
    val stations=remember(stage){liveSceneStations(stage)}
    var selectedStation by remember(stage){mutableStateOf<LiveSceneStation?>(null)}
    val sceneModels=LocalModelPresentation.current
    val importedSet=sceneModels[ModelSlot.FILM_SET]
    val importedCamera=sceneModels[ModelSlot.CAMERA]
    val look = remember(stage, genre) { productionSceneLook(stage, genre) }
    val mesh=remember(stage,genre,importedSet) {
        when(stage) {
            0 -> productionOfficeMesh(false)
            1 -> shootingSetMesh(genre,importedSet)
            2 -> productionOfficeMesh(true)
            else -> releaseSetMesh()
        }
    }
    val cameraMesh = remember(stage, importedCamera) {
        if (stage == 1) importedFaces(importedCamera,-.62f,.71f,.035f,.48f,.66f,.45f,Color(0xFF303B47))
            ?: cameraRig(-.62f,.71f) else emptyList()
    }
    var yaw by remember(stage) { mutableFloatStateOf(.48f) }
    var zoom by remember(stage,interactive) { mutableFloatStateOf(if(interactive) 6.0f else 5.8f) }
    val retainedPhase = remember(stage) { mutableFloatStateOf(0f) }
    val resumeOffset = remember(stage,running,reducedMotion) { retainedPhase.floatValue }
    val animation = if(running && !reducedMotion) {
        rememberInfiniteTransition(label="Production activity").animateFloat(0f,1f,
            infiniteRepeatable(tween(2400,easing=LinearEasing)),label="Scene movement")
    } else null
    LaunchedEffect(animation,resumeOffset) {
        // Keep the last displayed cycle position while the clock is paused.
        if (animation != null) snapshotFlow { (resumeOffset + animation.value) % 1f }
            .collect { retainedPhase.floatValue = it }
    }
    val phase=remember(retainedPhase,quality,reducedMotion) { derivedStateOf {
        productionPreviewPhase(retainedPhase.floatValue, quality.steps, reducedMotion)
    } }
    BoxWithConstraints(modifier.fillMaxSize().background(Brush.verticalGradient(listOf(look.skyTop,look.skyBottom)))) {
        val drag=if(interactive) Modifier.pointerInput(stage) {
            detectTransformGestures { _,pan,pinch,rotation ->
                yaw += pan.x*.01f + rotation*PI.toFloat()/180f
                zoom=(zoom*pinch).coerceIn(3.4f,8f)
            }
        } else Modifier
        Canvas(Modifier.matchParentSize().then(drag).testTag("live-production-scene")) {
            val camera=CampusCamera(size.width,size.height,yaw,zoom,targetY=.48f,panY=if(interactive) -.04f else -.04f)
            val t=phase.value
            val detailed=quality!=CampusQuality.LOW
            fun worker(x:Float,z:Float,phase:Float,craft:FilmCraft,action:CrewAction,yaw:Float,variant:Int):List<CampusFace> =
                listOf(liveContactShadow(x,z)) + crewMesh(x,z,phase,craft,action,yaw,variant,detailed)
            val craft=when(stage){0->FilmCraft.PRODUCTION_MANAGEMENT;1->FilmCraft.ACTING;2->FilmCraft.EDITING;else->FilmCraft.PUBLICITY}
            val actors=when(stage) {
                0 -> worker(-.70f,.03f,t,craft,CrewAction.DESK,PI.toFloat(), 0)+
                    worker(.70f,.03f,t+.5f,craft,CrewAction.DESK,PI.toFloat(), 1)+
                    worker(crewWalkOffset(t,.25f),.72f,t,FilmCraft.WRITING,CrewAction.WALK,crewWalkYaw(t), 2)
                1 -> worker(-.30f+crewWalkOffset(t,.16f),.02f,t,craft,CrewAction.PERFORM,.3f, 0)+
                    worker(.48f+crewWalkOffset(t+.5f,.12f),-.23f,t+.5f,craft,CrewAction.PERFORM,-.3f, 1)+
                    worker(-.83f,.72f,t,FilmCraft.CINEMATOGRAPHY,CrewAction.CAMERA,PI.toFloat()/2f, 2)
                2 -> worker(-.77f,.04f,t,craft,CrewAction.DESK,PI.toFloat(), 0)+
                    worker(.77f,.04f,t+.5f,craft,CrewAction.DESK,PI.toFloat(), 1)+
                    worker(crewWalkOffset(t,.20f),.79f,t,FilmCraft.COLOR_GRADING,CrewAction.WALK,crewWalkYaw(t), 2)
                else -> worker(-.16f,.25f+crewWalkOffset(t,.35f),t,craft,CrewAction.WALK,
                    if(cos(t*2f*PI.toFloat())>=0f)0f else PI.toFloat(), 0)+
                    worker(.18f,.48f+crewWalkOffset(t+.5f,.23f),t+.5f,craft,CrewAction.WALK,
                    if(cos((t+.5f)*2f*PI.toFloat())>=0f)0f else PI.toFloat(), 1)+
                    worker(-.88f,.34f,t,craft,CrewAction.GREET,PI.toFloat()/2f, 2)+
                    worker(.88f,.10f,t+.5f,craft,CrewAction.GREET,-PI.toFloat()/2f, 3)
            }
            val rig = if(stage==1 && importedCamera==null && detailed) liveCameraHead(cameraMesh,t) else cameraMesh
            val display = if(detailed) liveScreenActivity(stage,t) else emptyList()
            (mesh+rig+actors+display).depthOrder(camera).forEach {
                // Gentle world-space lighting preserves the original face colors and imported meshes.
                val color=if(it.color.alpha>=.95f)shade(it.color,.80f+.20f*look.lighting.illumination(it.vertices)) else it.color
                face(camera,it.vertices,color,materials,it.material)
            }
        }
        Text(if(stage==1 && importedSet!=null) "Imported film set" else look.label, style=MaterialTheme.typography.labelSmall,color=Color(0xFFFFE3B2),
            maxLines=1, modifier=Modifier.align(Alignment.TopStart).padding(8.dp)
                .clip(RoundedCornerShape(8.dp)).background(Color(0xCC172335)).padding(horizontal=8.dp,vertical=4.dp)
                .testTag("live-scene-look"))
        if(interactive) {
            val camera=CampusCamera(maxWidth.value,maxHeight.value,yaw,zoom,targetY=.48f,panY=-.04f)
            stations.forEachIndexed { index,station ->
                val p=camera.project(station.point)
                // Clipped markers are still reachable through the station buttons under the scene.
                if(p.x>=16f && p.x<=maxWidth.value-16f && p.y>=16f && p.y<=maxHeight.value-151f) {
                    val chosen=selectedStation==station
                    Box(Modifier.offset(x=p.x.dp-16.dp,y=p.y.dp-16.dp).size(32.dp)
                        .clip(CircleShape).background(if(chosen) Color(0xFFFFD891) else Color(0xEE23364A))
                        .border(2.dp,Color(0xFFFFD891),CircleShape)
                        .clickable { selectedStation=station }
                        .semantics { contentDescription=station.label }.testTag("live-scene-station-${station.craft.name}"),
                        contentAlignment=Alignment.Center) {
                        Text("${index+1}",color=if(chosen) Color(0xFF172334) else Color(0xFFFFD891),fontWeight=FontWeight.Black)
                    }
                }
            }
            selectedStation?.let { station ->
                Surface(Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(8.dp),
                    color=Color(0xF21A2638),shape=RoundedCornerShape(12.dp)) {
                    Column(Modifier.padding(10.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                            Text(station.label,modifier=Modifier.weight(1f).testTag("live-scene-station-detail"),
                                color=Color(0xFFFFD891),style=MaterialTheme.typography.titleMedium)
                            TextButton(onClick={selectedStation=null},contentPadding=PaddingValues(4.dp)){Text("Close",color=Color.White)}
                        }
                        Text(station.purpose,color=Color.White,style=MaterialTheme.typography.bodySmall)
                        val status=craftStatus(station.craft)
                        if(status.isNotEmpty())Text(status,color=Color(0xFFB9D6D8),style=MaterialTheme.typography.labelSmall)
                        onInspectCraft?.let { inspect ->
                            TextButton(onClick={inspect(station.craft)},modifier=Modifier.testTag("live-scene-manage-station"),
                                contentPadding=PaddingValues(horizontal=4.dp,vertical=2.dp)){
                                Text("Manage department →",color=Color(0xFFFFD891))
                            }
                        }
                    }
                }
            }
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(8.dp)
                .clip(RoundedCornerShape(12.dp)).background(Color(0xE51B2838)).padding(4.dp)) {
                val progress = fraction.coerceIn(0f, 1f)
                Row(Modifier.fillMaxWidth().padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically,
                    horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    LinearProgressIndicator(progress={progress}, modifier=Modifier.weight(1f)
                        .testTag("live-scene-progress").semantics { contentDescription="Production stage progress" },
                        color=Color(0xFFFFD891),trackColor=Color(0xFF465971))
                    Text("${(progress*100).roundToInt()}%",color=Color(0xFFFFD891),
                        style=MaterialTheme.typography.labelSmall)
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                    stations.forEachIndexed { index,station ->
                        FilterChip(selected=selectedStation==station,onClick={selectedStation=station},
                            modifier=Modifier.testTag("live-scene-select-${station.craft.name}"),
                            label={Text("${index+1} ${station.label}")})
                    }
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically) {
                    TextButton(onClick={yaw-=PI.toFloat()/4f},contentPadding=PaddingValues(4.dp)){Text("↶",color=Color(0xFFFFD891),fontSize=22.sp)}
                    TextButton(onClick={yaw+=PI.toFloat()/4f},modifier=Modifier.testTag("live-scene-rotate"),contentPadding=PaddingValues(4.dp)){Text("↷",color=Color(0xFFFFD891),fontSize=22.sp)}
                    TextButton(onClick={zoom=(zoom-.5f).coerceAtLeast(3.4f)},contentPadding=PaddingValues(4.dp)){Text("−",color=Color(0xFFFFD891),fontSize=22.sp)}
                    TextButton(onClick={zoom=(zoom+.5f).coerceAtMost(8f)},contentPadding=PaddingValues(4.dp)){Text("+",color=Color(0xFFFFD891),fontSize=22.sp)}
                    TextButton(onClick={zoom=6f;yaw=.48f;selectedStation=null},contentPadding=PaddingValues(4.dp)){Text("Reset",color=Color(0xFFFFD891))}
                }
            }
        }
    }
}

/** Isolated model inspection; unowned facilities show the proposed Basic building, not ownership. */
@Composable
internal fun EmpireFacilityModelPreview(craft: FilmCraft, ownedLevel: CraftCapability?,
    equipmentLevel: CraftCapability? = null, active: Boolean = false) {
    val district=EmpireCampusBuilding.entries.first { craft in it.crafts }
    val materials=rememberCampusMaterials()
    val plannedLevel=ownedLevel ?: CraftCapability.BASIC
    val f=CampusFacility(craft,district,0f,0f)
    val importedBuilding=LocalModelPresentation.current[ModelSlot.BUILDING]
    val mesh=remember(craft,plannedLevel,importedBuilding) { facilityPresentationMesh(f,plannedLevel,importedBuilding) }
    val interiorMesh=remember(craft,equipmentLevel,ownedLevel) { facilityInteriorMesh(craft,equipmentLevel,ownedLevel==null) }
    var interior by remember(craft) { mutableStateOf(false) }
    var yaw by remember(craft) { mutableFloatStateOf(.60f) }
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(2.dp)) {
        Box(Modifier.fillMaxWidth().height(152.dp).clip(RoundedCornerShape(12.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF192B44),Color(0xFF3C5960))))) {
            Canvas(Modifier.matchParentSize().testTag("facility-model-preview").pointerInput(craft) {
                detectTransformGestures { _,pan,_,rotation -> yaw += pan.x*.012f + rotation*PI.toFloat()/180f }
            }) {
                val camera=CampusCamera(size.width,size.height,yaw,if(interior) 6.0f else 7.2f,
                    targetY=if(interior) .38f else facilityHeight(plannedLevel)*.43f)
                if(!interior) face(camera,listOf(CampusPoint(-.82f,0f,-.82f),CampusPoint(.82f,0f,-.82f),
                    CampusPoint(.82f,0f,.82f),CampusPoint(-.82f,0f,.82f)),Color(0xFF487557),materials,CampusMaterial.GRASS)
                val visibleMesh=if(interior) interiorMesh+(if(active && ownedLevel!=null) crewMesh(0f,.48f,.35f,craft,CrewAction.IDLE,detailed=true) else emptyList()) else mesh
                visibleMesh.sortedBy { it.vertices.map(camera::depth).average() }.forEach { face(camera,it.vertices,it.color,materials,it.material) }
            }
            Text(if(interior) {
                if(ownedLevel==null) "Planned room"
                else if(active) "Assigned to production"
                else if(equipmentLevel==null) "Equipment unowned"
                else "${equipmentLevel.label} equipment"
            } else if(ownedLevel==null) "Planned · Basic" else "${ownedLevel.label} · Owned",
                color=Color(0xFFFFDC91),style=MaterialTheme.typography.labelMedium,
                modifier=Modifier.align(Alignment.TopStart).padding(8.dp))
            TextButton(onClick={interior=!interior},modifier=Modifier.align(Alignment.BottomStart).testTag("facility-model-interior")) {
                Text(if(interior) "Exterior" else "Enter room",color=Color(0xFFFFDC91))
            }
            TextButton(onClick={yaw += PI.toFloat()/4f},modifier=Modifier.align(Alignment.BottomEnd).testTag("facility-model-rotate")) {
                Text("Rotate ↷",color=Color(0xFFFFDC91))
            }
        }
    }
}

/** A dedicated practice room: control changes move actual mesh parts or update physical displays.
 * Only sandbox users with a built and equipped department can open it. */
@Composable
internal fun EmpireSandboxEquipmentScene(craft:FilmCraft,level:CraftCapability,type:SandboxEquipmentType,
    operation:SandboxEquipmentState,modifier:Modifier=Modifier) {
    val materials=rememberCampusMaterials()
    var yaw by remember(craft){mutableFloatStateOf(.45f)}
    var zoom by remember(craft){mutableFloatStateOf(6.6f)}
    val mesh=remember(craft,level,type,operation.first,operation.second,operation.running){
        facilityInteriorMesh(craft,level,false,operation,type)
    }
    val animation=if(operation.running) rememberInfiniteTransition(label="Equipment practice").animateFloat(
        0f,1f,infiniteRepeatable(tween(3200,easing=LinearEasing)),label="Equipment cycle") else null
    val phase=remember(animation){derivedStateOf { ((animation?.value ?: 0f)*48).toInt()/48f }}
    Box(modifier.clip(RoundedCornerShape(16.dp)).background(Brush.verticalGradient(
        listOf(Color(0xFF15283D),Color(0xFF365461))))) {
        Canvas(Modifier.matchParentSize().testTag("sandbox-equipment-scene").pointerInput(craft){
            detectTransformGestures { _,pan,pinch,rotation ->
                yaw+=pan.x*.012f+rotation*PI.toFloat()/180f
                zoom=(zoom*pinch).coerceIn(3.5f,9f)
            }
        }) {
            val camera=CampusCamera(size.width,size.height,yaw,zoom,targetY=.40f)
            val t=phase.value
            val extras=buildList {
                if(operation.running) {
                    val action=when(type) {
                        SandboxEquipmentType.CAMERA -> CrewAction.CAMERA
                        SandboxEquipmentType.AUDIO,SandboxEquipmentType.EDIT,SandboxEquipmentType.GRADE -> CrewAction.DESK
                        SandboxEquipmentType.LIGHT -> CrewAction.PERFORM
                    }
                    val atX=when(type) {
                        SandboxEquipmentType.CAMERA -> -.65f
                        SandboxEquipmentType.AUDIO -> -.65f
                        SandboxEquipmentType.EDIT,SandboxEquipmentType.GRADE -> -.55f
                        SandboxEquipmentType.LIGHT -> .16f
                    }
                    val atZ=if(action==CrewAction.DESK).05f else .37f
                    addAll(crewMesh(atX,atZ,t,craft,action,if(action==CrewAction.CAMERA) PI.toFloat()/2f else PI.toFloat(),detailed=true))
                }
                when(type) {
                    SandboxEquipmentType.CAMERA -> {
                        val a=(operation.first-.5f)*PI.toFloat()
                        val x=-.35f-.28f*sin(a);val z=.35f+.28f*cos(a)
                        val color=if(operation.running)Color(0xFFFF5252) else Color(0xFF5E7488)
                        addAll(boxFaces(x,z,.06f,.06f,.51f,.57f,color))
                    }
                    SandboxEquipmentType.LIGHT -> {
                        if(operation.running) {
                            val pool=Color(1f,.96f-operation.second*.28f,1f-operation.second*.62f,.15f+.28f*operation.first)
                            addAll(boxFaces(.46f,.69f,.70f,.29f,.036f,.041f,pool))
                        }
                    }
                    SandboxEquipmentType.AUDIO -> {
                        // The animated synthetic signal is attenuated by monitor level.
                        for(i in 0..6) {
                            val signal=(operation.signal(t+i*.07f)*operation.second).coerceIn(0f,1f)
                            addAll(boxFaces(-.87f+i*.065f,-.31f,.037f,.055f,.52f,.53f+signal*.22f,
                                if(signal>.85f)Color(0xFFFF7C67) else Color(0xFF79E6AD)))
                        }
                    }
                    SandboxEquipmentType.EDIT -> {
                        val position=if(operation.running)(operation.first+t*(.5f+1.5f*operation.second))%1f else operation.first
                        for(i in 0..5) addAll(boxFaces(-.24f+i*.096f,-.642f,.083f,.016f,.52f,.60f,
                            if(i%2==0)Color(0xFFD7AC68) else Color(0xFF488EAA)))
                        addAll(boxFaces(-.27f+position*.54f,-.624f,.016f,.023f,.49f,.84f,Color(0xFFFFE9AA)))
                    }
                    SandboxEquipmentType.GRADE -> {
                        for(i in 0..4) {
                            val hues=listOf(Color(0xFFE35573),Color(0xFFE6B55E),Color(0xFF6CCE9B),Color(0xFF6CA9D5),Color(0xFFAB78DD))
                            val h=hues[i];val sat=operation.second;val exposure=.35f+operation.first
                            val color=Color(((.50f+(h.red-.5f)*sat)*exposure).coerceIn(0f,1f),
                                ((.50f+(h.green-.5f)*sat)*exposure).coerceIn(0f,1f),
                                ((.50f+(h.blue-.5f)*sat)*exposure).coerceIn(0f,1f))
                            addAll(boxFaces(-.23f+i*.115f,-.641f,.104f,.018f,.52f,.82f,color))
                        }
                    }
                }
            }
            (mesh+extras).sortedBy { face -> face.vertices.map(camera::depth).average() }.forEach { face(camera,it.vertices,it.color,materials,it.material) }
        }
        TextButton(onClick={yaw+=PI.toFloat()/4f},modifier=Modifier.align(Alignment.BottomEnd).testTag("sandbox-equipment-orbit")){
            Text("Rotate ↷",color=Color(0xFFFFD891))
        }
    }
}

private fun DrawScope.drawFacilityLabels(camera: CampusCamera, assets: CraftAssets, layout: List<CampusFacility>) {
    val textPaint=Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color=android.graphics.Color.WHITE
        textSize=11.dp.toPx()
        typeface=android.graphics.Typeface.DEFAULT_BOLD
    }
    val bg=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=0xE6223040.toInt() }
    val used=mutableListOf<android.graphics.RectF>()
    val pad=4.dp.toPx()
    drawIntoCanvas { canvas ->
        for(f in layout.sortedByDescending { assets.level(it.craft,CraftAssetKind.FACILITY)!=null }) {
            val p=camera.project(CampusPoint(f.x,facilityHeight(assets.level(f.craft,CraftAssetKind.FACILITY))+.35f,f.z))
            val name=f.craft.campusLabel
            val w=textPaint.measureText(name)+2*pad
            val r=android.graphics.RectF(p.x-w/2,p.y-textPaint.textSize-2*pad,p.x+w/2,p.y)
            if(r.left<0 || r.right>size.width || r.top<0 || r.bottom>size.height || used.any { android.graphics.RectF.intersects(it,r) }) continue
            used.add(r)
            canvas.nativeCanvas.drawRoundRect(r,5.dp.toPx(),5.dp.toPx(),bg)
            canvas.nativeCanvas.drawText(name,r.left+pad,r.bottom-pad,textPaint)
        }
    }
}

@Composable
internal fun EmpireFilmCityCampus(title: String, subtitle: String, modifier: Modifier = Modifier,
    onBuilding: (EmpireCampusBuilding) -> Unit = {}, assets: CraftAssets = CraftAssets(),
    activeCrafts: Set<FilmCraft> = emptySet(), animateActivity: Boolean = false,
    layout: List<CampusFacility> = campusFacilities,
    placementSelection: FilmCraft? = null, onGroundTap: ((CampusPoint) -> Unit)? = null,
    placementFeedback: String = "",
    onCraft: (FilmCraft) -> Unit = {},
    onEnterInterior: ((FilmCraft) -> Unit)? = null,
    selectedLighting: CampusLighting? = null, onLightingChange: (CampusLighting) -> Unit = {}) {
    val shape = RoundedCornerShape(16.dp)
    val gold = Color(0xFFFFCF68)
    val graphics = rememberCampusGraphics()
    var quality by remember(graphics) { mutableStateOf(campusQuality(graphics.getString("quality", null))) }
    var showQuality by remember { mutableStateOf(false) }
    val materials = if (quality != CampusQuality.LOW) rememberCampusMaterials() else null
    val importedBuilding=LocalModelPresentation.current[ModelSlot.BUILDING]
    val ownedMeshes = remember(assets.levels,layout,importedBuilding) { layout.mapNotNull { f ->
        assets.level(f.craft,CraftAssetKind.FACILITY)?.let { f.craft to facilityPresentationMesh(f,it,importedBuilding) }
    }.toMap() }
    var yaw by remember { mutableFloatStateOf(CAMPUS_DEFAULT_YAW) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var animateCamera by remember { mutableStateOf(false) }
    val cameraYaw by animateFloatAsState(yaw, if (animateCamera) tween(220) else snap(), label="Campus orbit")
    val cameraZoom by animateFloatAsState(zoom, if (animateCamera) tween(180) else snap(), label="Campus zoom")
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var panMode by remember { mutableStateOf(false) }
    var facilities by remember { mutableStateOf(true) }
    var findFacility by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    var facilityQuery by remember { mutableStateOf("") }
    var facilityFilter by remember { mutableStateOf(CampusFacilityFilter.ALL) }
    var focusedCraft by remember { mutableStateOf<FilmCraft?>(null) }
    var localLighting by remember { mutableStateOf(CampusLighting.DAY) }
    val lighting = selectedLighting ?: localLighting
    val shadows=remember(ownedMeshes,layout,lighting,quality) {
        if (quality == CampusQuality.LOW) emptyList() else layout.mapNotNull { f ->
            ownedMeshes[f.craft]?.let { mesh -> lighting.castShadow(f.x,f.z,1.24f,1.20f,mesh.maxOf { part -> part.vertices.maxOf { it.y } }) }
        }
    }
    val currentOnCraft by rememberUpdatedState(onCraft)
    val currentEnterInterior by rememberUpdatedState(onEnterInterior)
    val currentGroundTap by rememberUpdatedState(onGroundTap)
    LaunchedEffect(placementSelection) {
        if (placementSelection != null) { facilities = true; focusedCraft = null }
    }
    val motion = if (animateActivity && activeCrafts.isNotEmpty()) {
        val transition = rememberInfiniteTransition(label = "Campus crew")
        transition.animateFloat(0f,1f,infiniteRepeatable(tween(3200,easing=LinearEasing)),label="Crew walking")
    } else null
    // Read animation in the drawing phase, not the whole screen composition. Limit scene redraws to ~15 fps.
    val crewFrame = remember(motion,quality) { derivedStateOf { ((motion?.value ?: .35f)*quality.steps).toInt().toFloat()/quality.steps } }
    val header: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = gold, fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f), maxLines = 1)
            TextButton(onClick={facilityQuery="";facilityFilter=CampusFacilityFilter.ALL;findFacility=true},modifier=Modifier.testTag("campus-find-facility"),contentPadding=PaddingValues(horizontal=6.dp,vertical=2.dp)) {
                Text("${campusFacilities.count { assets.level(it.craft,CraftAssetKind.FACILITY)!=null }}/${campusFacilities.size} built ▾",
                    color=gold,style=MaterialTheme.typography.labelMedium)
            }
            TextButton(onClick={showQuality=true},modifier=Modifier.testTag("campus-graphics")
                .semantics { contentDescription="Graphics quality" },contentPadding=PaddingValues(4.dp)) {
                Text("⚙", color=gold,fontSize=21.sp)
            }
            TextButton(onClick={expanded=!expanded},modifier=Modifier.testTag(if(expanded) "campus-close-fullscreen" else "campus-open-fullscreen").semantics { contentDescription=if(expanded) "Close full screen" else "Full screen" },contentPadding=PaddingValues(4.dp)) { Text(if(expanded) "Close" else "⛶",color=gold,fontSize=if(expanded) 13.sp else 23.sp) }
        }
    }
    val mapContent: @Composable (Modifier) -> Unit = { mapModifier ->
        val viewZoom=cameraZoom*(if(expanded) 1.30f else 1f)
        BoxWithConstraints(mapModifier.clip(shape).border(2.dp, gold, shape)
            .background(Brush.verticalGradient(listOf(lighting.skyTop,lighting.skyBottom)))) {
            val camera = CampusCamera(maxWidth.value,maxHeight.value,cameraYaw,viewZoom,panX,panY)
            LaunchedEffect(focusedCraft, maxWidth, maxHeight, expanded, layout) {
                val facility = layout.firstOrNull { it.craft == focusedCraft } ?: return@LaunchedEffect
                val centered = campusFocusPan(maxWidth.value, maxHeight.value, yaw, zoom * (if (expanded) 1.30f else 1f),
                    CampusPoint(facility.x, facilityHeight(assets.level(facility.craft, CraftAssetKind.FACILITY)) * .6f, facility.z))
                panX = centered.x
                panY = centered.y
            }
            Canvas(Modifier.matchParentSize()
                .testTag("campus-3d-map")
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, pinch, rotation ->
                        animateCamera=false
                        focusedCraft=null
                        if(panMode) {
                            panX = (panX+pan.x/size.width.coerceAtLeast(1)).coerceIn(-1f,1f)
                            panY = (panY+pan.y/size.height.coerceAtLeast(1)).coerceIn(-1f,1f)
                        } else yaw = (yaw + pan.x * .007f + rotation * (PI.toFloat()/180f)) % (2f*PI.toFloat())
                        zoom = (zoom * pinch).coerceIn(.7f,3.5f)
                    }
                }
                .pointerInput(facilities, cameraYaw, viewZoom, panX, panY, assets, layout, placementSelection, importedBuilding) {
                    detectTapGestures { touch ->
                        if (facilities) {
                            val pixels = CampusCamera(size.width.toFloat(),size.height.toFloat(),cameraYaw,viewZoom,panX,panY)
                            val hit=pixels.pickFacility(touch,assets,layout,importedBuilding)
                            if(hit!=null){
                                if(placementSelection==null) { expanded=false; focusedCraft=null }
                                val enter = currentEnterInterior
                                if (enter != null && campusInteriorDestination(hit, assets, placementSelection) != null) enter(hit)
                                else currentOnCraft(hit)
                            } else if(placementSelection!=null) currentGroundTap?.invoke(pixels.groundAt(touch))
                        }
                    }
                }) {
                val pixels=CampusCamera(size.width,size.height,cameraYaw,viewZoom,panX,panY)
                renderCampus(pixels,assets,activeCrafts,crewFrame.value,materials,ownedMeshes,layout,lighting,shadows,quality)
                if(facilities && viewZoom>=1.5f) drawFacilityLabels(pixels,assets,layout)
                layout.firstOrNull { it.craft == (placementSelection ?: focusedCraft) }?.let { f ->
                    val p=pixels.project(CampusPoint(f.x,facilityHeight(assets.level(f.craft,CraftAssetKind.FACILITY))+.55f,f.z))
                    drawCircle(Color(0xFFF9E582),radius=8.dp.toPx(),center=p,style=androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
                    drawCircle(Color(0xFFF9E582),radius=3.dp.toPx(),center=p)
                }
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
                            .clickable { expanded=false; onBuilding(building) }.testTag("campus-${building.name.lowercase()}"),
                            contentAlignment = Alignment.Center) {
                            Text(building.label,color=gold,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.labelSmall,
                                textAlign=TextAlign.Center,maxLines=1)
                        }
                    }
                }
            }
        }
    }
    val controls: @Composable () -> Unit = {
        val built = layout.count { assets.level(it.craft,CraftAssetKind.FACILITY)!=null }
        LinearProgressIndicator(progress={if(layout.isEmpty()) 0f else built.toFloat()/layout.size},
            modifier=Modifier.fillMaxWidth().testTag("campus-construction-progress")
                .semantics { contentDescription="$built of ${layout.size} facilities built" },
            color=gold,trackColor=Color(0xFF33465A))
        focusedCraft?.let { craft ->
            Row(Modifier.fillMaxWidth().testTag("campus-focused-${craft.name}"), verticalAlignment = Alignment.CenterVertically) {
                Text("Focused: ${craft.campusLabel}", modifier = Modifier.weight(1f), color = gold,
                    style = MaterialTheme.typography.labelMedium)
                if (onEnterInterior != null && campusInteriorDestination(craft, assets, placementSelection) != null) {
                    TextButton(onClick = { focusedCraft = null; expanded = false; onEnterInterior(craft) },
                        modifier = Modifier.testTag("campus-enter-focused")) { Text("Enter 3D") }
                }
                TextButton(onClick = { focusedCraft = null; expanded = false; currentOnCraft(craft) },
                    modifier = Modifier.testTag("campus-manage-focused")) { Text("Manage") }
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(3.dp),verticalAlignment=Alignment.CenterVertically) {
            TextButton(onClick={focusedCraft=null;animateCamera=true;yaw -= PI.toFloat()/4f},modifier=Modifier.weight(.75f).clip(RoundedCornerShape(8.dp)).background(Color(0xFF29374B)).testTag("campus-rotate-left"),contentPadding=PaddingValues(4.dp)){Text("↶",fontSize=22.sp)}
            TextButton(onClick={focusedCraft=null;animateCamera=true;yaw += PI.toFloat()/4f},modifier=Modifier.weight(.75f).clip(RoundedCornerShape(8.dp)).background(Color(0xFF29374B)).testTag("campus-rotate-right"),contentPadding=PaddingValues(4.dp)){Text("↷",fontSize=22.sp)}
            TextButton(onClick={focusedCraft=null;animateCamera=true;zoom=(zoom-.25f).coerceAtLeast(.7f)},modifier=Modifier.weight(.75f).clip(RoundedCornerShape(8.dp)).background(Color(0xFF29374B)).testTag("campus-zoom-out"),contentPadding=PaddingValues(2.dp)){Text("−",fontSize=22.sp)}
            TextButton(onClick={focusedCraft=null;animateCamera=true;zoom=(zoom+.25f).coerceAtMost(3.5f)},modifier=Modifier.weight(.75f).clip(RoundedCornerShape(8.dp)).background(Color(0xFF29374B)).testTag("campus-zoom-in"),contentPadding=PaddingValues(2.dp)){Text("+",fontSize=22.sp)}
            TextButton(onClick={focusedCraft=null;animateCamera=true;yaw=CAMPUS_DEFAULT_YAW;zoom=1f;panX=0f;panY=0f;panMode=false},modifier=Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(Color(0xFF29374B)).testTag("campus-reset"),contentPadding=PaddingValues(4.dp)){Text("Reset")}
            TextButton(onClick={focusedCraft=null;facilities=!facilities},enabled=placementSelection==null,modifier=Modifier.weight(1.65f).clip(RoundedCornerShape(8.dp)).background(Color(0xFF29374B)).testTag("campus-toggle-facilities"),contentPadding=PaddingValues(4.dp)){
                Text(if(facilities) "Districts" else "Facilities")
            }
        }
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
            Text(if(placementSelection!=null) "Move ${placementSelection.campusLabel}" else if(facilities) (if (onEnterInterior != null) "Tap owned rooms to enter" else "Tap a plot or building") else subtitle,color=MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),style=MaterialTheme.typography.labelSmall)
            TextButton(onClick={panMode=!panMode},modifier=Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFF29374B)).testTag("campus-pan-mode"),
                contentPadding=PaddingValues(horizontal=4.dp,vertical=0.dp)) { Text(if(panMode) "Drag: Pan" else "Drag: Orbit") }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            CampusLighting.entries.forEach { mode ->
                FilterChip(selected=lighting==mode,onClick={localLighting=mode;onLightingChange(mode)},
                    label={Text(mode.label,maxLines=1)},modifier=Modifier.weight(1f).testTag("campus-lighting-${mode.name}"))
            }
        }
        if(expanded && placementFeedback.isNotBlank()) Text(placementFeedback,color=gold,style=MaterialTheme.typography.labelSmall)
    }
    if (!expanded) {
        Column(modifier.fillMaxWidth(), verticalArrangement=Arrangement.spacedBy(5.dp)) {
            header()
            mapContent(Modifier.fillMaxWidth().aspectRatio(1.32f))
            controls()
        }
    } else {
        Spacer(modifier.fillMaxWidth().aspectRatio(1.32f))
        Dialog(onDismissRequest={expanded=false},properties=DialogProperties(usePlatformDefaultWidth=false)) {
            Surface(Modifier.fillMaxSize(),color=Color(0xFF142334)) {
                Column(Modifier.fillMaxSize().padding(10.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                    header()
                    mapContent(Modifier.weight(1f).fillMaxWidth())
                    controls()
                }
            }
        }
    }
    if(showQuality) AlertDialog(
        onDismissRequest={showQuality=false}, title={Text("Graphics quality")},
        text={Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
            CampusQuality.entries.forEach { option ->
                FilterChip(selected=quality==option,onClick={
                    quality=option
                    graphics.edit().putString("quality",option.name).apply()
                    showQuality=false
                },label={Text(option.label)},modifier=Modifier.testTag("campus-quality-${option.name}"))
            }
        }},
        confirmButton={TextButton(onClick={showQuality=false}){Text("Close")}},
    )
    if(findFacility) AlertDialog(onDismissRequest={findFacility=false},title={Text("Choose a facility")},text={
        Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
          OutlinedTextField(facilityQuery,{facilityQuery=it.take(80)},label={Text("Find a craft or district")},singleLine=true,modifier=Modifier.fillMaxWidth())
          Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              CampusFacilityFilter.entries.forEach { filter ->
                  FilterChip(selected = facilityFilter == filter, onClick = { facilityFilter = filter },
                      label = { Text(filter.label) }, modifier = Modifier.testTag("campus-filter-${filter.name}"))
              }
          }
          val matching = layout.filter { f ->
              val owned = assets.level(f.craft, CraftAssetKind.FACILITY) != null
              val statusMatches = when (facilityFilter) {
                  CampusFacilityFilter.ALL -> true
                  CampusFacilityFilter.OWNED -> owned
                  CampusFacilityFilter.ACTIVE -> f.craft in activeCrafts
                  CampusFacilityFilter.UNBUILT -> !owned
              }
              statusMatches && (f.craft.campusLabel.contains(facilityQuery,true) || f.district.label.contains(facilityQuery,true))
          }
          Text("${matching.size} facilities", style = MaterialTheme.typography.labelMedium)
          Column(Modifier.heightIn(max=320.dp).verticalScroll(rememberScrollState())) {
              if (matching.isEmpty()) Text("No matching facilities.")
              matching.forEach { f ->
                  val level = assets.level(f.craft, CraftAssetKind.FACILITY)
                  Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                      TextButton(onClick={findFacility=false;expanded=false;focusedCraft=null;onCraft(f.craft)},
                          modifier=Modifier.weight(1f).testTag("campus-facility-${f.craft.name}")){
                          Column(Modifier.fillMaxWidth()) {
                              Text(f.craft.campusLabel)
                              Text(when {
                                  f.craft in activeCrafts -> "In use · ${level?.label ?: "Assigned"}"
                                  level != null -> "Owned · ${level.label}"
                                  else -> "Not built"
                              }, style = MaterialTheme.typography.labelSmall)
                          }
                      }
                      if (placementSelection == null) TextButton(onClick = {
                          findFacility = false
                          facilities = true
                          animateCamera = false
                          zoom = 1.85f
                          focusedCraft = f.craft
                      }, modifier = Modifier.testTag("campus-focus-${f.craft.name}")) { Text("Focus") }
                  }
              }
          }
          }
    }, confirmButton={TextButton(onClick={findFacility=false}){Text("Close")}})
}
