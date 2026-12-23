package com.khemanthkota.tollywoodtycoon.empire

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Choreographer
import android.os.Debug
import android.view.FrameMetrics
import android.view.Window
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.TextureView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.google.android.filament.IndirectLight
import com.google.android.filament.Renderer
import com.google.android.filament.Skybox
import com.google.android.filament.utils.Manipulator
import com.google.android.filament.utils.ModelViewer
import com.google.android.filament.utils.Utils
import java.nio.ByteBuffer
import kotlin.math.roundToInt

internal enum class StudioDistrict(val label: String) {
    BACKLOT("Backlot"), CREATIVE("Creative"), TECHNICAL("Technical"), FINISHING("Finishing")
}

internal enum class StudioScene(val title: String, val craft: FilmCraft?, val group: StudioDistrict = StudioDistrict.BACKLOT) {
    Backlot("Studio backlot", null),
    Soundstage("Soundstage", FilmCraft.CINEMATOGRAPHY),
    Editing("Editing studio", FilmCraft.EDITING),
    Recording("Recording studio", FilmCraft.MUSIC),
    Wardrobe("Costume workshop", FilmCraft.COSTUME),
    Effects("VFX studio", FilmCraft.VISUAL_EFFECTS),
    CameraDepot("Camera depot", FilmCraft.CAMERA_OPERATIONS),
    ProductionOffice("Production office", FilmCraft.PRODUCTION_MANAGEMENT),
    SetWorkshop("Set workshop", FilmCraft.SET_CONSTRUCTION),
    Distribution("Distribution office", FilmCraft.DISTRIBUTION),
    CreativeDistrict("Creative district", null, StudioDistrict.CREATIVE),
    ScriptStudio("Script studio", FilmCraft.WRITING, StudioDistrict.CREATIVE),
    DirectorSuite("Director suite", FilmCraft.DIRECTION, StudioDistrict.CREATIVE),
    CastingRoom("Casting studio", FilmCraft.CASTING, StudioDistrict.CREATIVE),
    Rehearsal("Rehearsal stage", FilmCraft.ACTING, StudioDistrict.CREATIVE),
    LightingStage("Lighting workshop", FilmCraft.LIGHTING, StudioDistrict.CREATIVE),
    MakeupSalon("Makeup salon", FilmCraft.MAKEUP, StudioDistrict.CREATIVE),
    TechnicalDistrict("Technical district", null, StudioDistrict.TECHNICAL),
    ArtStudio("Art design studio", FilmCraft.ART_DIRECTION, StudioDistrict.TECHNICAL),
    LocationOffice("Location office", FilmCraft.LOCATION, StudioDistrict.TECHNICAL),
    StuntGym("Stunt training gym", FilmCraft.STUNTS, StudioDistrict.TECHNICAL),
    DanceStudio("Choreography studio", FilmCraft.CHOREOGRAPHY, StudioDistrict.TECHNICAL),
    PropsStore("Props workshop", FilmCraft.PROPS, StudioDistrict.TECHNICAL),
    PracticalWorkshop("Practical effects lab", FilmCraft.PRACTICAL_EFFECTS, StudioDistrict.TECHNICAL),
    TransportGarage("Transport garage", FilmCraft.TRANSPORTATION, StudioDistrict.TECHNICAL),
    FinishingDistrict("Finishing district", null, StudioDistrict.FINISHING),
    ProductionSound("Production sound studio", FilmCraft.PRODUCTION_SOUND, StudioDistrict.FINISHING),
    SoundDesign("Sound design lab", FilmCraft.SOUND_DESIGN, StudioDistrict.FINISHING),
    DubbingBooth("Dubbing booth", FilmCraft.DUBBING, StudioDistrict.FINISHING),
    ColorSuite("Color grading suite", FilmCraft.COLOR_GRADING, StudioDistrict.FINISHING),
    PublicityOffice("Publicity office", FilmCraft.PUBLICITY, StudioDistrict.FINISHING),
    HairStudio("Hair styling studio", FilmCraft.HAIR_STYLING, StudioDistrict.FINISHING),
    VocalBooth("Vocal recording booth", FilmCraft.SINGING, StudioDistrict.FINISHING);

    val generatedRoom: Boolean get() = craft != null && this != Soundstage && this != Editing
    val creative: Boolean get() = group == StudioDistrict.CREATIVE
    val district: StudioScene get() = when (group) {
        StudioDistrict.BACKLOT -> Backlot
        StudioDistrict.CREATIVE -> CreativeDistrict
        StudioDistrict.TECHNICAL -> TechnicalDistrict
        StudioDistrict.FINISHING -> FinishingDistrict
    }
}

internal enum class StudioCameraPreset(val label: String) {
    OVERVIEW("Overview"), LOW("Low angle"), CLOSE("Close-up")
}

internal data class StudioCameraPose(val eye: CampusPoint, val target: CampusPoint)

/** Camera presets are independent of lighting, ownership and the game clock. */
internal fun studioCameraPose(scene: StudioScene, preset: StudioCameraPreset): StudioCameraPose {
    val outdoors = scene.craft == null
    val target = CampusPoint(0f, if(outdoors) 1f else 1.25f, 0f)
    val eye = when(preset) {
        StudioCameraPreset.OVERVIEW -> when {
            scene == StudioScene.CreativeDistrict -> CampusPoint(14f,16f,20f)
            outdoors -> CampusPoint(19f,19f,25f)
            else -> CampusPoint(5f,5.3f,9.5f)
        }
        StudioCameraPreset.LOW -> if(outdoors) CampusPoint(12f,5.5f,24f) else CampusPoint(3.5f,2.1f,9f)
        StudioCameraPreset.CLOSE -> if(outdoors) CampusPoint(8f,8f,12f) else CampusPoint(2.5f,2.9f,5.3f)
    }
    return StudioCameraPose(eye,target)
}

/** Frame-rate independent zoom easing; reduced motion immediately applies the requested zoom. */
internal fun studioZoomFrame(current: Float, target: Float, elapsed: Float, motion: Boolean): Float {
    if(!motion || kotlin.math.abs(target-current)<.02f) return target
    return current + (target-current)*(1f-kotlin.math.exp(-14f*elapsed.coerceIn(0f,.10f)))
}

/** Ease incremental orbit gestures in pixel space, snapping the final pixel without overshoot. */
internal fun studioOrbitFrame(current: Int, target: Int, elapsed: Float, motion: Boolean): Int {
    if (!motion || current == target) return target
    if (elapsed <= 0f) return current
    val delta = target - current
    val eased = (delta * (1f-kotlin.math.exp(-12f*elapsed.coerceIn(0f,.10f)))).roundToInt()
    return current + if(eased == 0) if(delta > 0) 1 else -1 else eased
}

/** Select a render-attempt cap without requesting a display refresh mode. */
internal enum class StudioFrameRate(val fps: Int) { BATTERY(30), SMOOTH(60) }

/** Still, settled scenes need fewer render attempts; input restores the selected cap. */
internal fun studioEffectiveFrameRate(requested: StudioFrameRate, ready: Boolean, active: Boolean,
    inputPending: Boolean): StudioFrameRate =
    if (ready && !active && !inputPending) StudioFrameRate.BATTERY else requested

/** Phase-based pacing tolerates vsync jitter without accumulating missed frames. */
internal class StudioFramePacer {
    private var lastRate: StudioFrameRate? = null
    private var deadline = 0L

    fun reset() { lastRate = null; deadline = 0L }

    fun shouldRender(now: Long, rate: StudioFrameRate): Boolean {
        val period = 1_000_000_000L / rate.fps
        if (lastRate != rate) {
            lastRate = rate
            deadline = now + period
            return true
        }
        if (now + 1_000_000L < deadline) return false
        deadline += period
        if (deadline <= now) deadline = now + period
        return true
    }
}

@Composable
internal fun EmpireStudioPrototype(
    assets: CraftAssets,
    activeCrafts: Set<FilmCraft>,
    reduceMotion: Boolean,
    onClose: () -> Unit,
    onManage: (FilmCraft) -> Unit,
    onProduction: (() -> Unit)? = null,
    initialScene: StudioScene = StudioScene.Backlot,
    selectedLighting: CampusLighting? = null,
    onLightingChange: (CampusLighting) -> Unit = {}
) {
    var scene by remember(initialScene) { mutableStateOf(initialScene) }
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("empire_graphics", Context.MODE_PRIVATE) }
    var shadows by remember(prefs) { mutableStateOf(prefs.getBoolean("prototype_shadows", true)) }
    // Baked surface detail stays opt-in until its rendered appearance is verified.
    var surfaceDetail by remember(prefs) { mutableStateOf(prefs.getBoolean("prototype_surface_detail", false)) }
    var frameRate by remember(prefs) {
        val default = if(prefs.getString("quality",null)=="LOW") 30 else 60
        mutableStateOf(if(prefs.getInt("prototype_fps",default)==30) StudioFrameRate.BATTERY else StudioFrameRate.SMOOTH)
    }
    val generatedScene = scene.generatedRoom || (scene.craft==null && scene!=StudioScene.Backlot)
    var localLighting by remember { mutableStateOf(CampusLighting.DAY) }
    val lighting = selectedLighting ?: localLighting
    var showPerformance by remember { mutableStateOf(false) }
    var reset by remember { mutableIntStateOf(0) }
    var appliedRate by remember(scene, reset) { mutableStateOf<StudioFrameRate?>(null) }
    var appliedLighting by remember(scene, reset) { mutableStateOf<CampusLighting?>(null) }
    var cameraStep by remember(scene, reset) { mutableIntStateOf(0) }
    var cameraPreset by remember(scene) { mutableStateOf(StudioCameraPreset.OVERVIEW) }
    var showCameraViews by remember { mutableStateOf(false) }
    var orbitSteps by remember(scene, reset) { mutableIntStateOf(0) }
    var failed by remember(scene, reset) { mutableStateOf(false) }
    var ready by remember(scene, reset) { mutableStateOf(false) }
    var hasActivity by remember(scene, reset) { mutableStateOf(false) }
    var hasDetail by remember(scene, reset) { mutableStateOf(false) }
    var selection by remember(scene, reset) { mutableStateOf<String?>(null) }
    var showFacilities by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false)) {
        val view = LocalView.current
        val dialogWindow = (view.parent as? DialogWindowProvider)?.window
        LaunchedEffect(view) {
            (view.parent as? DialogWindowProvider)?.window?.let { window ->
                WindowCompat.getInsetsController(window, view).apply {
                    systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    hide(WindowInsetsCompat.Type.systemBars())
                }
            }
        }
        MaterialTheme(colorScheme = darkColorScheme(
            primary = Color(0xFFFFD386), onPrimary = Color(0xFF332101),
            surface = Color(0xFF141D2B), onSurface = Color(0xFFF8F0E4),
            secondaryContainer = Color(0xFF32435D), onSecondaryContainer = Color.White)) {
            BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
                // Keep the top bar, camera tools and scrollable management panel in separate regions.
                val panelLimit = maxHeight * .43f
                if (!failed) key(scene, reset) {
                    AndroidView(
                        factory = { StudioPrototypeSurface(it, scene, cameraPreset, surfaceDetail) },
                        modifier = Modifier.fillMaxSize().testTag("studio3d-renderer"),
                        update = { surface ->
                            surface.frameRate = frameRate
                            surface.onFrameRateApplied = { appliedRate = it }
                            surface.shadows = shadows
                            surface.lighting = lighting
                            surface.onLightingApplied = { appliedLighting = it }
                            surface.motion = !reduceMotion
                            surface.zoomTo(cameraStep)
                            surface.orbitTo(orbitSteps)
                            surface.onReady = { active, detailed -> hasActivity = active; hasDetail = detailed; ready = true }
                            surface.onFailure = { failed = true }
                            surface.onBuilding = { scene = it; cameraStep = 0 }
                            surface.onDetail = { selection = it }
                        })
                }
                // Cover partial native frames during model/preset changes, then reveal the finished view.
                key(scene, reset) {
                    val veil by animateFloatAsState(
                        targetValue = if (ready && !failed) 0f else 1f,
                        animationSpec = tween(if(reduceMotion) 0 else 220),
                        label = "Film City reveal")
                    if (veil > 0f) Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface.copy(alpha=veil)))
                }
                if (!ready || failed) {
                    Text(if (failed) "This device couldn't open the 3D scene. Close to return to the campus."
                        else "Loading ${scene.title.lowercase()}…",
                        Modifier.align(Alignment.Center).padding(28.dp),
                        color = MaterialTheme.colorScheme.onSurface)
                }
                if (ready && !failed) {
                    // These markers stay independent of the overlay visibility.
                    Spacer(Modifier.align(Alignment.TopStart).testTag("studio3d-ready").size(1.dp))
                    if (hasActivity) Spacer(Modifier.align(Alignment.TopStart).testTag("studio3d-animation-ready").size(1.dp))
                    if (hasDetail) Spacer(Modifier.align(Alignment.TopStart).testTag("studio3d-detail-ready").size(1.dp))
                    appliedRate?.let { applied ->
                        Spacer(Modifier.align(Alignment.TopStart).testTag("studio3d-frame-rate-${applied.fps}").size(1.dp))
                    }
                    appliedLighting?.let { applied ->
                        Spacer(Modifier.align(Alignment.TopStart).testTag("studio3d-lighting-applied-${applied.name}").size(1.dp))
                    }
                }
                Column(Modifier.fillMaxSize().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(Modifier.widthIn(max = 580.dp).fillMaxWidth(),
                        shape = MaterialTheme.shapes.large, color = Color(0xF5141D2B),
                        contentColor = MaterialTheme.colorScheme.onSurface) {
                        Row(Modifier.padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(scene.title, Modifier.weight(1f).padding(vertical = 8.dp),
                                style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            TextButton(onClick = {
                                showControls = !showControls
                                if (!showControls) {
                                    showCameraViews = false
                                    showFacilities = false
                                    showPerformance = false
                                }
                            }, modifier = Modifier.testTag("studio3d-controls-toggle")
                                .semantics { contentDescription = if (showControls) "Hide studio controls" else "Show studio controls" }) {
                                Text(if (showControls) "Hide" else "Show")
                            }
                            TextButton(onClick = onClose, modifier = Modifier.testTag("studio3d-close")) { Text("Close") }
                        }
                    }
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        if (failed) {
                            Button(onClick = {
                                if(generatedScene && surfaceDetail) {
                                    surfaceDetail = false
                                    prefs.edit().putBoolean("prototype_surface_detail",false).apply()
                                }
                                reset++; cameraStep = 0
                            }, modifier = Modifier.align(Alignment.Center)) {
                                Text(if(generatedScene && surfaceDetail) "Retry with plain surfaces" else "Retry 3D scene")
                            }
                        }
                        if (showControls && ready && !failed) {
                            if (showPerformance) StudioPerformanceOverlay(dialogWindow, Modifier.align(Alignment.TopStart))
                            Surface(Modifier.align(Alignment.CenterEnd).padding(vertical = 4.dp).heightIn(max = 250.dp).testTag("studio3d-camera-panel"),
                                shape = MaterialTheme.shapes.large, color = Color(0xF5141D2B),
                                contentColor = MaterialTheme.colorScheme.onSurface) {
                                val cameraScroll = key(scene, reset) { rememberScrollState() }
                                Column(Modifier.verticalScroll(cameraScroll), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box {
                                        TextButton(onClick = { showCameraViews = true },
                                            modifier = Modifier.testTag("studio3d-camera-views")) { Text(cameraPreset.label) }
                                        DropdownMenu(expanded = showCameraViews, onDismissRequest = { showCameraViews = false }) {
                                            StudioCameraPreset.entries.forEach { preset ->
                                                DropdownMenuItem(text = { Text(preset.label) }, onClick = {
                                                    showCameraViews = false
                                                    if(cameraPreset != preset) {
                                                        cameraPreset = preset
                                                        reset++
                                                    }
                                                }, modifier = Modifier.testTag("studio3d-view-${preset.name}"))
                                            }
                                        }
                                    }
                                    Row {
                                        TextButton(onClick = { orbitSteps-- },
                                            modifier = Modifier.width(53.dp).testTag("studio3d-orbit-left").semantics { contentDescription = "Rotate left" },
                                            contentPadding = PaddingValues(0.dp)) { Text("↶") }
                                        TextButton(onClick = { orbitSteps++ },
                                            modifier = Modifier.width(53.dp).testTag("studio3d-orbit-right").semantics { contentDescription = "Rotate right" },
                                            contentPadding = PaddingValues(0.dp)) { Text("↷") }
                                    }
                                    TextButton(onClick = { cameraStep = (cameraStep + 1).coerceAtMost(4) }) { Text("Zoom +") }
                                    TextButton(onClick = { cameraStep = (cameraStep - 1).coerceAtLeast(-4) }) { Text("Zoom −") }
                                    TextButton(onClick = { cameraPreset = StudioCameraPreset.OVERVIEW; reset++ }, modifier = Modifier.testTag("studio3d-camera-reset")) { Text("Reset") }
                                }
                            }
                        }
                    }
                    if (showControls) Surface(Modifier.widthIn(max = 580.dp).fillMaxWidth().heightIn(max = panelLimit).testTag("studio3d-bottom-panel"),
                        shape = MaterialTheme.shapes.large, color = Color(0xF5141D2B),
                        contentColor = MaterialTheme.colorScheme.onSurface) {
                        val panelScroll = key(scene) { rememberScrollState() }
                        Column(Modifier.verticalScroll(panelScroll).padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            val craft = scene.craft
                            if (craft == null) {
                                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StudioScene.entries.filter { it.craft == null }.forEach { district ->
                                        FilterChip(selected = scene == district, onClick = { scene = district; cameraStep = 0 },
                                            label = { Text(district.group.label, maxLines = 1) },
                                            modifier = Modifier.widthIn(min = 86.dp).testTag("studio3d-district-${district.name}"))
                                    }
                                }
                                val rooms = StudioScene.entries.filter { it.craft != null && it.district == scene }
                                Text("Tap a building or swipe · ${rooms.size} rooms", style = MaterialTheme.typography.labelSmall)
                                val roomScroll = key(scene) { rememberScrollState() }
                                Row(Modifier.fillMaxWidth().horizontalScroll(roomScroll), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    rooms.forEach { building ->
                                        FilledTonalButton(onClick = { scene = building; cameraStep = 0 },
                                            modifier = Modifier.width(124.dp).testTag("studio3d-${building.name}"),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                districtRoofColor(building)?.let { roof ->
                                                    Box(Modifier.width(30.dp).height(5.dp)
                                                        .background(Color(roof or 0xFF000000.toInt())))
                                                }
                                                Text(building.title)
                                                val owned = building.craft?.let { assets.level(it, CraftAssetKind.FACILITY) } != null
                                                Text(when {
                                                    building.craft in activeCrafts && owned -> "In use · Owned"
                                                    building.craft in activeCrafts -> "In use · Not owned"
                                                    owned -> "Owned"
                                                    else -> "Preview"
                                                }, style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            } else {
                                val level = assets.level(craft, CraftAssetKind.FACILITY)
                                Text(when {
                                    level == null && craft in activeCrafts -> "In use · Preview only, not owned"
                                    level == null -> "Preview · You don't own this facility yet."
                                    craft in activeCrafts -> "In use · ${level.label} facility"
                                    else -> "Owned · ${level.label} facility"
                                }, modifier = Modifier.testTag("studio3d-ownership"))
                                selection?.let { Text(it, modifier = Modifier.testTag("studio3d-detail")) }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilledTonalButton(onClick = { scene = scene.district; cameraStep = 0 },
                                        modifier = Modifier.weight(1f)) { Text(if (scene.district == StudioScene.Backlot) "Backlot" else scene.district.title) }
                                    Button(onClick = { onManage(craft) },
                                        modifier = Modifier.weight(1.35f).testTag("studio3d-manage"),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)) {
                                        Text(if (level == null) "View facility options" else "Manage facility")
                                    }
                                }
                                if (craft in activeCrafts && onProduction != null) {
                                    TextButton(onClick = onProduction) { Text("Open current production") }
                                }
                            }
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                CampusLighting.entries.forEach { mode ->
                                    FilterChip(selected = lighting == mode, onClick = {
                                        localLighting = mode
                                        onLightingChange(mode)
                                    }, label = { Text(mode.label, maxLines = 1) },
                                        modifier = Modifier.testTag("studio3d-lighting-${mode.name}"))
                                }
                            }
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { showFacilities = true }) { Text("All craft facilities") }
                                FilterChip(selected = shadows, onClick = {
                                    shadows = !shadows
                                    prefs.edit().putBoolean("prototype_shadows", shadows).apply()
                                }, label = { Text(if (shadows) "Shadows on" else "Shadows off") })
                                if(generatedScene) FilterChip(selected=surfaceDetail,onClick={
                                    surfaceDetail=!surfaceDetail
                                    prefs.edit().putBoolean("prototype_surface_detail",surfaceDetail).apply()
                                    reset++
                                },label={ Text(if(surfaceDetail) "Surface detail on" else "Surface detail off") },
                                    modifier=Modifier.testTag("studio3d-detail-toggle"))
                                FilterChip(selected = frameRate == StudioFrameRate.SMOOTH, onClick = {
                                    frameRate = if(frameRate == StudioFrameRate.SMOOTH) StudioFrameRate.BATTERY else StudioFrameRate.SMOOTH
                                    prefs.edit().putInt("prototype_fps",frameRate.fps).apply()
                                }, label = { Text("Up to ${frameRate.fps} fps") },
                                    modifier = Modifier.testTag("studio3d-frame-rate-toggle"))
                                TextButton(onClick = { showPerformance = !showPerformance },
                                    modifier = Modifier.testTag("studio3d-performance-toggle")) {
                                    Text(if (showPerformance) "Hide stats" else "Stats")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showFacilities) {
        var query by remember { mutableStateOf("") }
        var previewsOnly by remember { mutableStateOf(false) }
        val facilities = studioFacilitySearch(query, previewsOnly)
        AlertDialog(
            onDismissRequest = { showFacilities = false },
            title = { Text("Studio facilities") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = query, onValueChange = { query = it },
                        label = { Text("Find a craft or room") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("studio3d-facility-search"))
                    FilterChip(selected = previewsOnly, onClick = { previewsOnly = !previewsOnly },
                        label = { Text("3D previews only") }, modifier = Modifier.testTag("studio3d-facility-filter"))
                    Text("${facilities.size} facilities", style = MaterialTheme.typography.labelMedium)
                    if (facilities.isEmpty()) Text("No matching facilities.")
                    else androidx.compose.foundation.lazy.LazyColumn(
                        modifier = Modifier.heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(facilities.size, key = { facilities[it].name }) { index ->
                            val craft = facilities[index]
                            val room = StudioScene.entries.firstOrNull { it.craft == craft }
                            val level = assets.level(craft, CraftAssetKind.FACILITY)
                            TextButton(onClick = {
                                showFacilities = false
                                if (room != null) { scene = room; cameraStep = 0 } else onManage(craft)
                            }, modifier = Modifier.fillMaxWidth().testTag("studio3d-facility-${craft.name}")) {
                                Column(Modifier.fillMaxWidth()) {
                                    Text(craft.campusLabel)
                                    Text(if (room != null) "Enter ${room.title}" else "Manage craft",
                                        style = MaterialTheme.typography.labelMedium)
                                    Text(when {
                                        level == null && craft in activeCrafts -> "In production · Not owned"
                                        level == null -> "Not owned"
                                        craft in activeCrafts -> "In production · ${level.label}"
                                        else -> "Owned · ${level.label}"
                                    }, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showFacilities = false }) { Text("Close") } }
        )
    }
}

private class StudioPrototypeSurface(context: Context, private val scene: StudioScene, private val preset: StudioCameraPreset, private val requestDetail:Boolean) : TextureView(context),
    Choreographer.FrameCallback {
    var onReady: (Boolean,Boolean) -> Unit = { _, _ -> }
    private var loadedSurfaceDetail = false
    var onFailure: () -> Unit = {}
    var onBuilding: (StudioScene) -> Unit = {}
    var onDetail: (String) -> Unit = {}
    var frameRate = StudioFrameRate.SMOOTH
    var onFrameRateApplied: (StudioFrameRate) -> Unit = {}
    private val pacer = StudioFramePacer()
    private var renderedRate: StudioFrameRate? = null
    private var sampledRate: StudioFrameRate? = null
    private var renderedShadows: Boolean? = null
    private var renderedMotion: Boolean? = null
    var motion = true
    var shadows = true
    var lighting = CampusLighting.DAY
    var onLightingApplied: (CampusLighting) -> Unit = {}
    private var renderedLighting: CampusLighting? = null
    private var sky: Skybox? = null
    private var fill: IndirectLight? = null
    private val handler = Handler(Looper.getMainLooper())
    private var viewer: ModelViewer? = null
    private var manipulator: Manipulator? = null
    private var zoom = 0
    private var lastAppliedZoom = 0f
    private var orbitSteps = 0
    private var appliedOrbitPixels = 0
    private var lastCameraFrame = 0L
    private var touchActive = false
    private var multiTouch = false
    private var started = 0L
    private var sampleStart = 0L
    private var samples = 0
    private var cpuNanos = 0L
    private var ready = false
    private var sceneHasActivity = false
    private val pickDetector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(event: MotionEvent) = true
        override fun onSingleTapUp(event: MotionEvent): Boolean {
            val current = viewer ?: return false
            if (!ready || multiTouch) return false
            current.view.pick(event.x.toInt(), height - 1 - event.y.toInt(), handler) { hit ->
                if (viewer !== current) return@pick
                val name = current.asset?.getName(hit.renderable).orEmpty()
                when (scene) {
                    StudioScene.Backlot, StudioScene.CreativeDistrict, StudioScene.TechnicalDistrict, StudioScene.FinishingDistrict -> campusBuildingForNode(name)?.let(onBuilding)
                    StudioScene.Soundstage -> when {
                        name.startsWith("Camera") || name.startsWith("Tripod") || name.startsWith("Matte") ->
                            onDetail("Camera station · records the scene.")
                        name.startsWith("Softbox") || name.startsWith("Overhead") ->
                            onDetail("Lighting rig · controls how the set looks.")
                        else -> Unit
                    }
                    StudioScene.Editing -> when {
                        name.startsWith("Monitor") || name.startsWith("Screen") || name.startsWith("Edit timeline") ||
                            name.startsWith("Grading monitor") || name.startsWith("Control") || name.startsWith("Console") ->
                            onDetail("Edit desk · cuts the scenes together and adjusts color.")
                        name.startsWith("Media rack") || name.startsWith("Rack indicator") ->
                            onDetail("Media storage · keeps footage and backups.")
                        else -> Unit
                    }
                    else -> studioRoomDetail(scene, name)?.let(onDetail)
                }
            }
            return true
        }
    })

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        try {
            Utils.init()
            val backlot = scene.craft == null
            val pose = studioCameraPose(scene,preset)
            val orbit = Manipulator.Builder().targetPosition(pose.target.x,pose.target.y,pose.target.z)
                .orbitHomePosition(pose.eye.x,pose.eye.y,pose.eye.z)
                .orbitSpeed(.007f, .007f).build(Manipulator.Mode.ORBIT)
            manipulator = orbit
            val current = ModelViewer(this, manipulator = orbit)
            viewer = current
            // ModelViewer owns its core objects; release our extra lighting before detach.
            extraLightingCleanup = {
                current.scene.skybox = null
                current.scene.indirectLight = null
                sky?.let(current.engine::destroySkybox)
                fill?.let(current.engine::destroyIndirectLight)
                sky = null
                fill = null
                renderedLighting = null
            }
            current.renderer.clearOptions = Renderer.ClearOptions().apply { clear = true }
            val bytes = if (scene.generatedRoom || (backlot && scene != StudioScene.Backlot)) {
                val model=StudioRuntimeModels.load(context,scene,requestDetail)
                loadedSurfaceDetail=model.detailed
                model.bytes
            } else context.assets.open("models/studio/${scene.name.lowercase()}.glb").use { it.readBytes() }
            current.loadModelGlb(ByteBuffer.allocateDirect(bytes.size).put(bytes).apply { rewind() })
            checkNotNull(current.asset)
            setOnTouchListener { _, event ->
                when(event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        touchActive = true
                        multiTouch = false
                        // Direct gestures supersede any queued button motion.
                        lastAppliedZoom = zoom.toFloat()
                        appliedOrbitPixels = orbitSteps * 48
                    }
                    MotionEvent.ACTION_POINTER_DOWN -> multiTouch = true
                }
                pickDetector.onTouchEvent(event)
                current.onTouchEvent(event)
                if(event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) touchActive = false
                true
            }
            Choreographer.getInstance().postFrameCallback(this)
        } catch (error: Exception) {
            reportError(error)
        } catch (error: LinkageError) {
            reportError(error)
        }
    }

    private fun applyLighting(current: ModelViewer, mode: CampusLighting) {
        val profile = studioLightProfile(mode, scene.craft == null)
        val nextSky = Skybox.Builder().color(profile.sky[0], profile.sky[1], profile.sky[2], 1f)
            .build(current.engine)
        val nextFill = try {
            IndirectLight.Builder().irradiance(1, profile.ambientColor.toFloatArray())
                .intensity(profile.ambientLux).build(current.engine)
        } catch (error: Throwable) {
            current.engine.destroySkybox(nextSky)
            throw error
        }
        current.scene.skybox = nextSky
        current.scene.indirectLight = nextFill
        sky?.let(current.engine::destroySkybox)
        fill?.let(current.engine::destroyIndirectLight)
        sky = nextSky
        fill = nextFill
        current.engine.lightManager.apply {
            val instance = getInstance(current.light)
            setDirection(instance, profile.direction.x, profile.direction.y, profile.direction.z)
            setColor(instance, profile.keyColor[0], profile.keyColor[1], profile.keyColor[2])
            setIntensity(instance, profile.keyLux)
        }
    }

    private var extraLightingCleanup: (() -> Unit)? = null
    override fun onDetachedFromWindow() {
        Choreographer.getInstance().removeFrameCallback(this)
        setOnTouchListener(null)
        extraLightingCleanup?.invoke()
        extraLightingCleanup = null
        viewer = null
        manipulator = null
        super.onDetachedFromWindow()
    }

    private fun reportError(error: Throwable) {
        Log.e("EmpireStudio3D", "Could not open ${scene.name}", error)
        handler.post { if (isAttachedToWindow) onFailure() }
    }

    fun zoomTo(step: Int) { zoom = step }
    fun orbitTo(step: Int) { orbitSteps = step }


    override fun doFrame(frameTimeNanos: Long) {
        val current = viewer ?: return
        if (!isAttachedToWindow) return
        if (isShown && windowVisibility == VISIBLE && isAvailable) {
            val requestedRate = frameRate
            val inputPending = touchActive || lastAppliedZoom != zoom.toFloat() ||
                appliedOrbitPixels != orbitSteps * 48 || renderedLighting != lighting ||
                renderedShadows != shadows || renderedMotion != motion
            val rate = studioEffectiveFrameRate(requestedRate,ready,motion && sceneHasActivity,inputPending)
            if (!pacer.shouldRender(frameTimeNanos, rate)) {
                Choreographer.getInstance().postFrameCallback(this)
                return
            }
            val cpuStart = System.nanoTime()
            if (started == 0L) started = frameTimeNanos
            try {
            val elapsed = if(lastCameraFrame == 0L) 1f/60f else (frameTimeNanos-lastCameraFrame)/1_000_000_000f
            lastCameraFrame = frameTimeNanos
            if (!touchActive) {
                val next = studioZoomFrame(lastAppliedZoom,zoom.toFloat(),elapsed,motion)
                if(next != lastAppliedZoom) {
                    manipulator?.scroll(width/2,height/2,(lastAppliedZoom-next)*12f)
                    lastAppliedZoom = next
                }
                val nextOrbit = studioOrbitFrame(appliedOrbitPixels,orbitSteps*48,elapsed,motion)
                if(nextOrbit != appliedOrbitPixels) {
                    val delta = nextOrbit-appliedOrbitPixels
                    manipulator?.let { orbit ->
                        orbit.grabBegin(width/2,height/2,false)
                        orbit.grabUpdate(width/2+delta,height/2)
                        orbit.grabEnd()
                    }
                    appliedOrbitPixels = nextOrbit
                }
            }
            val mode = lighting
            val lightingChanged = renderedLighting != mode
            if (lightingChanged) applyLighting(current, mode)
            if (renderedShadows != shadows) {
                current.view.setShadowingEnabled(shadows)
                renderedShadows = shadows
            }
            if (motion || renderedMotion != false) current.animator?.let { animator ->
                val seconds = if (motion) (frameTimeNanos - started) / 1_000_000_000f else 0f
                // Bundled crew and generated ambient clips target disjoint nodes.
                repeat(animator.animationCount) { clip ->
                    val duration = animator.getAnimationDuration(clip)
                    animator.applyAnimation(clip, if (duration > 0) seconds % duration else 0f)
                }
            }
            if (current.progress >= 1f) renderedMotion = motion
            current.render(frameTimeNanos)
            if (sampledRate != rate) {
                sampledRate = rate
                sampleStart = 0L
                samples = 0
                cpuNanos = 0L
            }
            if (renderedRate != requestedRate) {
                renderedRate = requestedRate
                onFrameRateApplied(requestedRate)
            }
            if (lightingChanged) {
                renderedLighting = mode
                onLightingApplied(mode)
            }
            } catch (error: Exception) {
                reportError(error)
                return
            } catch (error: LinkageError) {
                reportError(error)
                return
            }
            if (ready) {
                if (sampleStart == 0L) sampleStart = frameTimeNanos
                samples++
                cpuNanos += System.nanoTime() - cpuStart
                val elapsed = frameTimeNanos - sampleStart
                if (elapsed >= 3_000_000_000L) {
                    Log.i("EmpireStudio3D", "${scene.name} shadows=$shadows targetFps=${rate.fps} renderAttemptHz=${(samples - 1) * 1e9 / elapsed} meanRenderCpuMs=${cpuNanos / (samples * 1e6)}")
                    sampleStart = 0
                    samples = 0
                    cpuNanos = 0
                }
            } else if (current.progress >= 1f) {
                ready = true
                sceneHasActivity = (current.animator?.animationCount ?: 0) > 0
                onReady(sceneHasActivity,loadedSurfaceDetail)
            }
        } else {
            pacer.reset()
            lastCameraFrame = 0L
            sampleStart = 0L
            samples = 0
            cpuNanos = 0L
        }
        Choreographer.getInstance().postFrameCallback(this)
    }
}

internal fun studioSceneForCraft(craft: FilmCraft): StudioScene? =
    StudioScene.entries.firstOrNull { it.craft == craft }

/** The map enters only an owned, implemented facility, never a plot being placed. */
internal fun campusInteriorDestination(craft: FilmCraft, assets: CraftAssets, placementSelection: FilmCraft? = null): StudioScene? =
    if (placementSelection != null || assets.level(craft, CraftAssetKind.FACILITY) == null) null
    else studioSceneForCraft(craft)

internal fun studioFacilitySearch(query: String, previewsOnly: Boolean): List<FilmCraft> {
    val term = query.trim()
    return FilmCraft.entries.filter { craft ->
        val room = StudioScene.entries.firstOrNull { it.craft == craft }
        (!previewsOnly || room != null) &&
            (craft.campusLabel.contains(term, ignoreCase = true) ||
                craft.name.replace('_', ' ').contains(term, ignoreCase = true) ||
                room?.title?.contains(term, ignoreCase = true) == true)
    }
}

internal fun campusBuildingForNode(name: String): StudioScene? = when {
    name.startsWith("ProductionSound ") -> StudioScene.ProductionSound
    name.startsWith("SoundDesign ") -> StudioScene.SoundDesign
    name.startsWith("DubbingBooth ") -> StudioScene.DubbingBooth
    name.startsWith("ColorSuite ") -> StudioScene.ColorSuite
    name.startsWith("PublicityOffice ") -> StudioScene.PublicityOffice
    name.startsWith("HairStudio ") -> StudioScene.HairStudio
    name.startsWith("VocalBooth ") -> StudioScene.VocalBooth
    name.startsWith("ArtStudio ") -> StudioScene.ArtStudio
    name.startsWith("LocationOffice ") -> StudioScene.LocationOffice
    name.startsWith("StuntGym ") -> StudioScene.StuntGym
    name.startsWith("DanceStudio ") -> StudioScene.DanceStudio
    name.startsWith("PropsStore ") -> StudioScene.PropsStore
    name.startsWith("PracticalWorkshop ") -> StudioScene.PracticalWorkshop
    name.startsWith("TransportGarage ") -> StudioScene.TransportGarage
    name.startsWith("ScriptStudio ") -> StudioScene.ScriptStudio
    name.startsWith("DirectorSuite ") -> StudioScene.DirectorSuite
    name.startsWith("CastingRoom ") -> StudioScene.CastingRoom
    name.startsWith("Rehearsal ") -> StudioScene.Rehearsal
    name.startsWith("LightingStage ") -> StudioScene.LightingStage
    name.startsWith("MakeupSalon ") -> StudioScene.MakeupSalon
    name.startsWith("CameraDepot ") -> StudioScene.CameraDepot
    name.startsWith("ProductionOffice ") -> StudioScene.ProductionOffice
    name.startsWith("SetWorkshop ") -> StudioScene.SetWorkshop
    name.startsWith("Distribution ") -> StudioScene.Distribution
    name.startsWith("Recording ") -> StudioScene.Recording
    name.startsWith("Wardrobe ") -> StudioScene.Wardrobe
    name.startsWith("Effects ") -> StudioScene.Effects
    listOf("High bay", "Standing seam", "Siding rib", "Loading door", "Door slat", "Soundstage marquee")
        .any { name.startsWith(it) } -> StudioScene.Soundstage
    listOf("Edit house", "Window mullion", "Edit roof").any { name.startsWith(it) } -> StudioScene.Editing
    else -> null
}

@Composable
private fun StudioPerformanceOverlay(window: Window?, modifier: Modifier = Modifier) {
    var sample by remember(window) { mutableStateOf("Sampling window frames…") }
    DisposableEffect(window) {
        val handler = Handler(Looper.getMainLooper())
        var frames = 0L
        var reports = 0L
        var durationNanos = 0L
        var start = android.os.SystemClock.elapsedRealtimeNanos()
        val listener = Window.OnFrameMetricsAvailableListener { _, metrics, droppedReports ->
            if (metrics.getMetric(FrameMetrics.FIRST_DRAW_FRAME) == 0L) {
                val duration = metrics.getMetric(FrameMetrics.TOTAL_DURATION)
                if (duration > 0) {
                    frames += 1L + droppedReports
                    reports++
                    durationNanos += duration
                }
            }
        }
        window?.addOnFrameMetricsAvailableListener(listener, handler)
        val refresh = object : Runnable {
            override fun run() {
                val now = android.os.SystemClock.elapsedRealtimeNanos()
                val memory = Debug.MemoryInfo().also(Debug::getMemoryInfo).totalPss / 1024.0
                sample = if (reports > 0 && now > start) {
                    val rate = frames * 1e9 / (now - start)
                    val meanMs = durationNanos / (reports * 1e6)
                    "%.1f window frames/s · %.1f ms mean\n%.0f MiB PSS · Presented FPS unavailable"
                        .format(rate, meanMs, memory)
                } else {
                    "%.0f MiB PSS · Waiting for window frames".format(memory)
                }
                start = now
                frames = 0
                reports = 0
                durationNanos = 0
                handler.postDelayed(this, 1500)
            }
        }
        handler.postDelayed(refresh, 1500)
        onDispose {
            handler.removeCallbacks(refresh)
            window?.removeOnFrameMetricsAvailableListener(listener)
        }
    }
    Surface(modifier.testTag("studio3d-performance"), shape = MaterialTheme.shapes.medium,
        color = Color(0xF5141D2B), contentColor = MaterialTheme.colorScheme.onSurface) {
        Text(sample, Modifier.padding(8.dp), style = MaterialTheme.typography.labelSmall)
    }
}
