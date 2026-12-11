package com.khemanthkota.tollywoodtycoon.empire

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.util.UUID
import kotlin.random.Random

internal fun empireCareerPreferences(context: Context, slot: String) =
    context.getSharedPreferences(if (slot == "legacy") "cinema_empire_v1" else "cinema_empire_career_$slot", Context.MODE_PRIVATE)

internal data class CareerSlot(val id: String, val name: String, val tutorials: Boolean, val readable: Boolean = true)

internal const val UNREADABLE_CAREER_NAME = "Unreadable career"

internal fun readCareerSlot(id: String, tutorials: () -> Boolean, loadName: () -> String): CareerSlot {
    val tutorialsOn = try { tutorials() } catch (_: Exception) { false }
    return try { CareerSlot(id, loadName(), tutorialsOn) }
    catch (_: Exception) { CareerSlot(id, UNREADABLE_CAREER_NAME, tutorialsOn, readable = false) }
}

internal class EmpireCareerSlots(private val context: Context) {
    private val index = context.getSharedPreferences("cinema_empire_slots", Context.MODE_PRIVATE)

    fun list(): List<CareerSlot> = (listOf("legacy") + index.getStringSet("ids", emptySet()).orEmpty().sorted())
        .mapNotNull { id ->
            val prefs = empireCareerPreferences(context, id)
            if (!prefs.contains("career")) return@mapNotNull null
            readCareerSlot(id, { prefs.getBoolean("tutorials", false) }) { CareerStore(context, id).load().studioIdentity.name }
        }

    fun create(identity: StudioIdentity, difficulty: EconomicDifficulty, tutorials: Boolean): CareerSlot? {
        val id = UUID.randomUUID().toString()
        val prefs = empireCareerPreferences(context, id)
        if (!CareerStore(context, id).write(newStudioSave(Random.nextInt(), difficulty).copy(studioIdentity = identity), "New studio")) return null
        if (!prefs.edit().putBoolean("tutorials", tutorials).commit() ||
            !index.edit().putStringSet("ids", index.getStringSet("ids", emptySet()).orEmpty() + id).commit()) {
            prefs.edit().clear().commit()
            return null
        }
        return CareerSlot(id, identity.name, tutorials)
    }

    fun restart(id: String): Boolean {
        if (!empireCareerPreferences(context, id).contains("career")) return false
        val store = CareerStore(context, id)
        val old = try { store.load() } catch (_: Exception) { return false }
        return store.write(newStudioSave(Random.nextInt(), old.career.difficulty).copy(studioIdentity = old.studioIdentity), "New studio")
    }

    fun delete(id: String): Boolean {
        if (!empireCareerPreferences(context, id).edit().clear().commit()) return false
        index.edit().putStringSet("ids", index.getStringSet("ids", emptySet()).orEmpty() - id).apply()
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
    var confirmation by remember { mutableStateOf<CareerConfirmation?>(null) }
    var error by remember { mutableStateOf("") }
    fun open(slot: CareerSlot, fresh: Boolean = false) {
        setup = fresh && slot.tutorials
        active = slot.id
    }
    val activeReadable = active?.let { id -> slots.any { it.id == id && it.readable } } ?: false
    LaunchedEffect(active, activeReadable) {
        if (active != null && !activeReadable) {
            active = null
            setup = false
            error = "The saved career could not be reopened. Its data has been left untouched."
        }
    }
    active?.takeIf { activeReadable }?.let { id ->
        key(id) {
            EmpireCareerGame(onBack = { active = null; slots = storage.list() }, modifier, id, setup)
        }
        return
    }
    BackHandler(onBack = onBack)
    Column(modifier.verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Cinema Empire careers", style = MaterialTheme.typography.headlineMedium)
        Button(onClick = { creating = true }) { Text("New career") }
        if (slots.isEmpty()) Text("Create a studio to begin.")
        slots.forEach { slot ->
            EmpirePanel {
                Text(slot.name, style = MaterialTheme.typography.titleMedium)
                if (slot.readable) {
                    Button(onClick = { open(slot) }) { Text("Continue career") }
                    TextButton(onClick = { confirmation = CareerConfirmation(slot, true) }) { Text("Restart career") }
                } else {
                    Text("This career's save could not be read. Its data has been left untouched.", color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = { confirmation = CareerConfirmation(slot, false) }) { Text("Delete career") }
            }
        }
        if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
        TextButton(onClick = onBack) { Text("Games") }
    }
    if (creating) {
        var name by rememberSaveable { mutableStateOf("") }
        var difficulty by rememberSaveable { mutableStateOf(EconomicDifficulty.STANDARD.name) }
        var tutorials by rememberSaveable { mutableStateOf(true) }
        val identity = StudioIdentity.fromEditor(name, "", StudioPalette.GOLD, StudioEmblem.REEL)
        AlertDialog(onDismissRequest = { creating = false }, title = { Text("New career") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(name, { name = it.take(StudioIdentity.MAX_NAME_LENGTH) }, label = { Text("Studio name") }, singleLine = true)
                    EconomicDifficulty.entries.forEach { option ->
                        FilterChip(difficulty == option.name, { difficulty = option.name },
                            { Text("${option.label} · ₹${option.newStudioCash}L") })
                    }
                    FilterChip(tutorials, { tutorials = !tutorials }, { Text(if (tutorials) "Setup tutorial on" else "Setup tutorial off") })
                }
            },
            confirmButton = {
                Button(enabled = identity != null, onClick = {
                    val slot = identity?.let { storage.create(it, EconomicDifficulty.fromSave(difficulty), tutorials) }
                    if (slot == null) error = "Could not save the new career."
                    else { slots = storage.list(); open(slot, fresh = true) }
                    creating = false
                }) { Text("Create studio") }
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
