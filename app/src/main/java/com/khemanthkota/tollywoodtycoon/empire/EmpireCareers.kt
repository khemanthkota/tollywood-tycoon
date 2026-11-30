package com.khemanthkota.tollywoodtycoon.empire

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.util.UUID
import kotlin.random.Random

internal fun empireCareerPreferences(context: Context, slot: String) =
    context.getSharedPreferences(if (slot == "legacy") "cinema_empire_v1" else "cinema_empire_career_$slot", Context.MODE_PRIVATE)

internal data class CareerSlot(val id: String, val name: String, val tutorials: Boolean)

internal class EmpireCareerSlots(private val context: Context) {
    private val index = context.getSharedPreferences("cinema_empire_slots", Context.MODE_PRIVATE)

    fun list(): List<CareerSlot> = (listOf("legacy") + index.getStringSet("ids", emptySet()).orEmpty().sorted())
        .mapNotNull { id ->
            val prefs = empireCareerPreferences(context, id)
            if (!prefs.contains("career")) return@mapNotNull null
            val save = CareerStore(context, id).load()
            CareerSlot(id, save.studioIdentity.name, prefs.getBoolean("tutorials", false))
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
        val old = store.load()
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
    active?.let { id ->
        key(id) {
            EmpireCareerGame(onBack = { active = null; slots = storage.list() }, modifier, id, setup, onGames = onBack)
        }
        return
    }
    BackHandler(onBack = onBack)
    Box(modifier.fillMaxSize().background(
        Brush.verticalGradient(listOf(Color(0xFF101526), Color(0xFF271A34))),
    )) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            TextButton(onClick = onBack) { Text("‹  Games", color = Color(0xFFFFD080)) }
            Text("Cinema Empire", color = Color(0xFFFFD080), style = MaterialTheme.typography.headlineLarge)
            Text("Choose a studio or build one of your own.", color = Color(0xFFF0EAF3))
            EmpireActionButton("New career", { creating = true }, Modifier.fillMaxWidth())
            if (slots.isEmpty()) Text("Your saved studios will appear here.", color = Color(0xFFD3CDE2))
            slots.forEach { slot ->
                EmpirePanel(modifier = Modifier.fillMaxWidth(), accent = EmpireMint) {
                    Text(slot.name, color = Color.White, style = MaterialTheme.typography.titleLarge)
                    EmpireActionButton("Continue career", { open(slot) }, Modifier.fillMaxWidth())
                    TextButton(onClick = { confirmation = CareerConfirmation(slot, true) }) { Text("Restart career") }
                    TextButton(onClick = { confirmation = CareerConfirmation(slot, false) }) { Text("Delete career") }
                }
            }
            if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
        }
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
