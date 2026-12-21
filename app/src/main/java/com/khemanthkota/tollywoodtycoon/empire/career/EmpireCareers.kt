package com.khemanthkota.tollywoodtycoon.empire

import android.content.Context
import androidx.core.content.edit
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import com.khemanthkota.tollywoodtycoon.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.shape.RoundedCornerShape
import com.khemanthkota.tollywoodtycoon.ui.theme.CinemaPalette
import android.speech.tts.TextToSpeech
import java.util.Locale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import java.util.UUID
import kotlin.random.Random

internal fun empireCareerPreferences(context: Context, slot: String) =
    context.getSharedPreferences(if (slot == "legacy") "cinema_empire_v1" else "cinema_empire_career_$slot", Context.MODE_PRIVATE)

internal data class CareerSlot(val id: String, val name: String, val tutorials: Boolean, val difficulty: EconomicDifficulty = EconomicDifficulty.STANDARD, val available: Boolean = true, val protectedLocally: Boolean = false)

internal class EmpireCareerSlots(private val context: Context) {
    private val index = context.getSharedPreferences("cinema_empire_slots", Context.MODE_PRIVATE)

    fun list(): List<CareerSlot> = (listOf("legacy") + index.getStringSet("ids", emptySet()).orEmpty().sorted())
        .mapNotNull { id ->
            val prefs = empireCareerPreferences(context, id)
            if (!prefs.contains("career")) return@mapNotNull null
            try {
                val save = CareerStore(context, id).load()
                CareerSlot(id, save.studioIdentity.name, prefs.getBoolean("tutorials", false), save.career.difficulty,
                    protectedLocally = prefs.getString("career", null)?.let(CareerSaveProtection::isProtected) == true)
            } catch (_: Exception) {
                CareerSlot(id, "Unavailable career", false, available = false)
            }
        }

    fun create(identity: StudioIdentity, difficulty: EconomicDifficulty, tutorials: Boolean): CareerSlot? {
        val id = UUID.randomUUID().toString()
        val prefs = empireCareerPreferences(context, id)
        if (!CareerStore(context, id).write(newMarketStudio(Random.nextInt(), difficulty).copy(studioIdentity = identity), "New studio")) return null
        if (!prefs.edit().putBoolean("tutorials", tutorials).commit() ||
            !index.edit().putStringSet("ids", index.getStringSet("ids", emptySet()).orEmpty() + id).commit()) {
            prefs.edit().clear().commit()
            return null
        }
        return CareerSlot(id, identity.name, tutorials, difficulty)
    }

    fun exportBackup(id: String, password: CharArray): ByteArray {
        val prefs = empireCareerPreferences(context, id)
        val (raw, tutorials) = synchronized(prefs) {
            val stored = requireNotNull(prefs.getString("career", null)) { "Career no longer exists." }
            CareerSaveProtection.open(stored, id) to prefs.getBoolean("tutorials", false)
        }
        return CareerPortableBackup.export(raw, tutorials, password)
    }

    /** Only enable local protection after authenticating a fresh backup read back from storage. */
    fun protectWithBackup(id: String, envelope: ByteArray, password: CharArray): Boolean {
        val verified = CareerPortableBackup.restore(envelope, password)
        val prefs = empireCareerPreferences(context, id)
        return synchronized(prefs) {
            val current = prefs.getString("career", null) ?: return@synchronized false
            if (CareerSaveProtection.open(current, id) != verified.rawCareer ||
                prefs.getBoolean("tutorials", false) != verified.tutorials) return@synchronized false
            val store = CareerStore(context, id)
            store.load()
            store.enableProtection()
        }
    }

    fun restoreBackup(envelope: ByteArray, password: CharArray): CareerSlot? {
        // Authenticate and fully decode before creating or changing any slot.
        val restored = CareerPortableBackup.restore(envelope, password)
        return synchronized(index) {
            val id = UUID.randomUUID().toString()
            val prefs = empireCareerPreferences(context, id)
            if (prefs.contains("career")) return@synchronized null
            if (!prefs.edit().putString("career", restored.rawCareer)
                    .putBoolean("tutorials", restored.tutorials).commit()) {
                prefs.edit().clear().commit()
                return@synchronized null
            }
            if (!index.edit().putStringSet("ids", index.getStringSet("ids", emptySet()).orEmpty() + id).commit()) {
                prefs.edit().clear().commit()
                return@synchronized null
            }
            val saved = restored.snapshot.save
            CareerSlot(id, saved.studioIdentity.name, restored.tutorials, saved.career.difficulty)
        }
    }

    fun restart(id: String): Boolean {
        if (!empireCareerPreferences(context, id).contains("career")) return false
        val store = CareerStore(context, id)
        val old = store.load()
        return store.write(newMarketStudio(Random.nextInt(), old.career.difficulty).copy(studioIdentity = old.studioIdentity), "New studio")
    }

    fun delete(id: String): Boolean {
        if (!empireCareerPreferences(context, id).edit().clear().commit()) return false
        index.edit { putStringSet("ids", index.getStringSet("ids", emptySet()).orEmpty() - id) }
        return true
    }
}

private data class CareerConfirmation(val slot: CareerSlot, val restart: Boolean)

@Composable
fun EmpireCareers(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val storage = remember(context) { EmpireCareerSlots(context) }
    var active by rememberSaveable { mutableStateOf<String?>(null) }
    var setup by rememberSaveable { mutableStateOf(false) }
    var slots by remember { mutableStateOf(storage.list()) }
    var creating by rememberSaveable { mutableStateOf(false) }
    var simulation by rememberSaveable { mutableStateOf(false) }
    var confirmation by remember { mutableStateOf<CareerConfirmation?>(null) }
    var error by remember { mutableStateOf("") }
    var backupNotice by remember { mutableStateOf("") }
    var backupOpen by remember { mutableStateOf(false) }
    var backupSlot by remember { mutableStateOf<CareerSlot?>(null) }
    var protectAfterBackup by remember { mutableStateOf(false) }
    fun open(slot: CareerSlot, fresh: Boolean = false) {
        setup = fresh && slot.tutorials
        active = slot.id
    }
    // Process recreation may restore an active slot whose device key is no longer present.
    LaunchedEffect(active, slots) {
        if (active != null && slots.none { it.id == active && it.available }) {
            active = null
            error = "Career unavailable. Restore an encrypted backup to recover your progress."
        }
    }
    active?.takeIf { id -> slots.any { it.id == id && it.available } }?.let { id ->
        key(id) {
            EmpireCareerGame(onBack = { active = null; slots = storage.list() }, modifier, id, setup, onGames = onBack)
        }
        return
    }
    if(simulation) {
        EmpireSimulationMode(onBack={simulation=false},modifier=modifier)
        return
    }
    BackHandler(onBack = onBack)
    Box(modifier.fillMaxSize().background(
        CinemaPalette.BackgroundBrush,
    )) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            TextButton(onClick = onBack) { Text("‹  Games", color = CinemaPalette.Gold) }
            Text("CINEMA EMPIRE", color=CinemaPalette.Gold, fontWeight=FontWeight.Black,
                style=MaterialTheme.typography.headlineMedium)
            val heroShape=RoundedCornerShape(18.dp)
            Box(Modifier.fillMaxWidth().aspectRatio(1.18f).clip(heroShape).border(2.dp,CinemaPalette.Gold,heroShape)) {
                Image(painterResource(R.drawable.film_city_campus),
                    contentDescription="Concept artwork of a developed film city",
                    contentScale=ContentScale.Crop,modifier=Modifier.matchParentSize())
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                    listOf(Color.Transparent,Color.Transparent,Color(0xE5191528)))))
                Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                    Text("Build your film city",color=Color.White,fontWeight=FontWeight.Bold,
                        style=MaterialTheme.typography.headlineSmall)
                    Text("Your future studio",color=CinemaPalette.Gold,style=MaterialTheme.typography.labelMedium)
                }
            }
            Button(onClick = { creating = true }, modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBE550E), contentColor = Color.White),
                shape = RoundedCornerShape(14.dp)) {
                Text("Start new career", style = MaterialTheme.typography.titleMedium)
            }
            OutlinedButton(onClick={simulation=true},modifier=Modifier.fillMaxWidth().testTag("open-simulation-mode"),
                shape=RoundedCornerShape(14.dp)) {
                Text("Simulation Mode · Unlimited funds",style=MaterialTheme.typography.titleMedium)
            }
            OutlinedButton(onClick = { backupSlot = null; protectAfterBackup = false; backupOpen = true }, modifier = Modifier.fillMaxWidth()) { Text("Restore encrypted backup") }
            if (slots.isEmpty()) Text("Your saved studios will appear here.", color = CinemaPalette.Muted)
            slots.forEach { slot ->
                EmpirePanel(modifier = Modifier.fillMaxWidth(), accent = EmpireMint) {
                    Text(slot.name, color = Color.White, style = MaterialTheme.typography.titleLarge)
                    if (slot.available) {
                        Text("${slot.difficulty.playerLabel} difficulty", color = CinemaPalette.Muted)
                        EmpireActionButton("Continue career", { open(slot) }, Modifier.fillMaxWidth())
                        if (slot.protectedLocally) {
                            Text("Local save encrypted", color = EmpireMint)
                        } else {
                            TextButton(onClick = { backupSlot = slot; protectAfterBackup = true; backupOpen = true }) {
                                Text("Protect local career")
                            }
                        }
                        TextButton(onClick = { backupSlot = slot; protectAfterBackup = false; backupOpen = true }) { Text("Export encrypted backup") }
                        TextButton(onClick = { confirmation = CareerConfirmation(slot, true) }) { Text("Restart career") }
                    } else Text("This career cannot be opened. Restore an encrypted backup to recover your progress.", color = CinemaPalette.Muted)
                    TextButton(onClick = { confirmation = CareerConfirmation(slot, false) }) { Text("Delete career") }
                }
            }
            if (backupNotice.isNotEmpty()) Text(backupNotice, color = EmpireMint)
            if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
        }
    }
    if (backupOpen) {
        CareerBackupDialog(storage, backupSlot, protectAfterBackup = protectAfterBackup,
            onDismiss = { backupOpen = false; backupSlot = null; protectAfterBackup = false; slots = storage.list() },
            onSuccess = { message -> slots = storage.list(); backupNotice = message; error = ""; backupOpen = false; backupSlot = null; protectAfterBackup = false })
    }
    if (creating) {
        var name by rememberSaveable { mutableStateOf("") }
        var difficulty by rememberSaveable { mutableStateOf(EconomicDifficulty.STANDARD.name) }
        var tutorials by rememberSaveable { mutableStateOf(true) }
        val identity = StudioIdentity.fromEditor(name, "", StudioPalette.GOLD, StudioEmblem.REEL)
        val voiceText = "Name your studio. Easy gives you more money to get started. Normal gives you a balanced start. Expert gives you less money and tougher deals. The tutorial shows you how to start a movie."
        AlertDialog(onDismissRequest = { creating = false },
            containerColor = CinemaPalette.Panel,
            title = { Text("New Career", color = CinemaPalette.Gold) },
            text = {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(name, { name = it.take(StudioIdentity.MAX_NAME_LENGTH) },
                        modifier = Modifier.fillMaxWidth(), label = { Text("Studio name") },
                        placeholder = { Text("Example: Golden Star Studio") }, singleLine = true)
                    Text("Choose your difficulty", style = MaterialTheme.typography.titleSmall)
                    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        EconomicDifficulty.entries.forEach { option ->
                            CareerDifficultyCard(option, difficulty == option.name) { difficulty = option.name }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = tutorials, onCheckedChange = { tutorials = it })
                        Column {
                            Text("Show me how to start")
                            Text("Open the setup guide for your first movie.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    CareerReadAloud(voiceText)
                }
            },
            confirmButton = {
                Button(enabled = identity != null, onClick = {
                    val slot = identity?.let { storage.create(it, EconomicDifficulty.fromSave(difficulty), tutorials) }
                    if (slot == null) error = "Could not save the new career."
                    else { slots = storage.list(); open(slot, fresh = true) }
                    creating = false
                }) { Text("Create Studio") }
            },
            dismissButton = { TextButton(onClick = { creating = false }) { Text("Cancel") } })
    }
    confirmation?.let { action ->
        val verb = if (action.restart) "Restart" else "Delete"
        AlertDialog(onDismissRequest = { confirmation = null }, title = { Text("$verb ${action.slot.name}?") },
            text = { Text("This removes the films, equipment, and progress in this career.") },
            confirmButton = {
                Button(onClick = {
                    val success = if (action.restart) storage.restart(action.slot.id) else storage.delete(action.slot.id)
                    if (!success) error = "Could not change this career."
                    slots = storage.list()
                    confirmation = null
                    if (success && action.restart) open(action.slot, fresh = true)
                }) { Text(verb) }
            },
            dismissButton = { TextButton(onClick = { confirmation = null }) { Text("Cancel") } })
    }
}

@Composable
private fun CareerDifficultyCard(option: EconomicDifficulty, selected: Boolean, onChoose: () -> Unit) {
    val (label, explanation) = when (option) {
        EconomicDifficulty.ACCESSIBLE -> "Easy" to "More money to get started and a bigger share of ticket sales."
        EconomicDifficulty.STANDARD -> "Normal" to "A balanced start for your first studio."
        EconomicDifficulty.EXPERT -> "Expert" to "Less cash and a smaller share of ticket sales."
    }
    val cash = option.newStudioCash
    Surface(
        modifier = Modifier.fillMaxWidth().selectable(selected, role = Role.RadioButton, onClick = onChoose),
        color = if (selected) when (option) {
            EconomicDifficulty.ACCESSIBLE -> Color(0xFF205B37)
            EconomicDifficulty.STANDARD -> Color(0xFF674313)
            EconomicDifficulty.EXPERT -> Color(0xFF702D35)
        } else CinemaPalette.Background,
        shape = RoundedCornerShape(13.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, if (selected) CinemaPalette.Gold else CinemaPalette.Line),
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected, onClick = null, modifier = Modifier.padding(end = 10.dp))
            Column {
                Text("$label · ${CineCredits.lakh(cash)}", color = CinemaPalette.Gold, style = MaterialTheme.typography.titleSmall)
                Text(explanation, color = CinemaPalette.Text, style = MaterialTheme.typography.bodySmall)
                Text(option.informationSummary, color = CinemaPalette.Muted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun CareerReadAloud(words: String) {
    val context = LocalContext.current
    var requested by remember { mutableStateOf(false) }
    var narrator by remember { mutableStateOf<TextToSpeech?>(null) }
    var ready by remember { mutableStateOf(false) }
    if (requested) {
        DisposableEffect(context) {
            val voice = TextToSpeech(context.applicationContext) { ready = it == TextToSpeech.SUCCESS }
            narrator = voice
            onDispose { voice.stop(); voice.shutdown(); narrator = null; ready = false }
        }
    }
    LaunchedEffect(ready, narrator) {
        if (ready) narrator?.let {
            if (it.setLanguage(Locale.ENGLISH) >= 0) it.speak(words, TextToSpeech.QUEUE_FLUSH, null, "new-career")
        }
    }
    TextButton(onClick = { requested = !requested }) {
        Text(if (requested) "Stop reading" else "Read aloud")
    }
}
