package com.khemanthkota.tollywoodtycoon.empire

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.util.Locale

internal data class CraftLesson(val icon: String, val scene: String, val without: String)

internal val CraftStaffRole.lesson: CraftLesson get() = when (this) {
    CraftStaffRole.WRITING -> CraftLesson("✏️", "Two friends find a lost dog. Decide what they say and do.", "The actors may tell different stories.")
    CraftStaffRole.CAMERA -> CraftLesson("🎥", "Show how small a puppy looks next to a tall gate.", "Viewers may miss how big the gate is.")
    CraftStaffRole.POSTPRODUCTION -> CraftLesson("✂️", "Put the lost-dog scenes in order.", "Viewers may see the dog get home before anyone finds it.")
    CraftStaffRole.MARKETING -> CraftLesson("📣", "Let families know when your movie comes out.", "Families who would enjoy it may never hear about it.")
    CraftStaffRole.DIRECTION -> CraftLesson("🎬", "Help the team show that the friends are scared but brave.", "The actors and camera team may show different moods.")
    CraftStaffRole.ACTING -> CraftLesson("🎭", "Show how happy a child feels when the dog comes home.", "Viewers may have trouble believing the happy ending.")
    CraftStaffRole.CAMERA_OPERATIONS -> CraftLesson("🎥", "Follow the puppy as it races across the yard.", "Shaky pictures might hide where it goes.")
    CraftStaffRole.LIGHTING -> CraftLesson("💡", "Help viewers see a face in a dark room.", "The face may be too dark to see.")
    CraftStaffRole.ART_DIRECTION -> CraftLesson("🎨", "Make a room look like it belongs to a young explorer.", "The room might tell viewers nothing about its owner.")
    CraftStaffRole.SET_CONSTRUCTION -> CraftLesson("🛠️", "Build a little shop for the actors to walk into.", "There may be nowhere to film the shop scene.")
    CraftStaffRole.MAKEUP -> CraftLesson("🖌️", "Make one actor look tired after a pretend long trip.", "Viewers might think the trip was easy.")
    CraftStaffRole.COSTUMES -> CraftLesson("👕", "Dress a character for a winter hike.", "Summer clothes can make the snowy scene hard to believe.")
    CraftStaffRole.HAIR_STYLING -> CraftLesson("🪮", "Match a character's hair in two shots of one scene.", "The hair might change suddenly between shots.")
    CraftStaffRole.STUNTS -> CraftLesson("🛡️", "Make a pretend fall look real while keeping the actor safe.", "The crew should skip the fall if it cannot be filmed safely.")
    CraftStaffRole.CHOREOGRAPHY -> CraftLesson("💃", "Help four friends dance the same steps.", "The dancers may bump into each other or miss the beat.")
    CraftStaffRole.MUSIC -> CraftLesson("🎵", "Use music to make the dog's return feel joyful.", "Viewers still see the reunion, but may feel less of its excitement.")
    CraftStaffRole.SINGING -> CraftLesson("🎤", "Record a clear singing voice for the end song.", "The song may have no words for viewers to sing along with.")
    CraftStaffRole.SOUND_RECORDING -> CraftLesson("🎙️", "Record a quiet line while a bus drives by.", "Viewers might hear the bus and miss the words.")
    CraftStaffRole.DUBBING -> CraftLesson("🗣️", "Record a line again in a quiet room.", "A line that was hard to hear may stay that way.")
    CraftStaffRole.VISUAL_EFFECTS -> CraftLesson("✨", "Add a pretend dragon to a picture of the sky.", "The sky shot won't show a dragon.")
    CraftStaffRole.PRACTICAL_EFFECTS -> CraftLesson("🌧️", "Make fake rain that the actors can walk through.", "The street may look dry in a scene set during a storm.")
    CraftStaffRole.COLOR_GRADING -> CraftLesson("🎨", "Match the colors in shots filmed on two different days.", "A green coat might look like a different color in the next shot.")
    CraftStaffRole.PRODUCTION_MANAGEMENT -> CraftLesson("📋", "Make sure the actors and tools arrive on the same day.", "The crew might lose a day waiting for people or tools.")
    CraftStaffRole.TRANSPORTATION -> CraftLesson("🚐", "Get the crew and their gear to a park.", "People or tools may arrive late and filming may have to wait.")
}

@Composable
internal fun EmpireCraftLessons(onClose: () -> Unit) {
    val roles = CraftStaffRole.entries
    var step by remember { mutableIntStateOf(0) }
    val role = roles[step]
    val lesson = role.lesson
    var usesCraft by remember(step) { mutableStateOf<Boolean?>(null) }
    var voiceOn by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf(false) }
    var narrator by remember { mutableStateOf<TextToSpeech?>(null) }
    val context = LocalContext.current
    if (voiceOn) {
        DisposableEffect(context) {
            val voice = TextToSpeech(context.applicationContext) { ready = it == TextToSpeech.SUCCESS }
            narrator = voice
            onDispose {
                voice.stop()
                voice.shutdown()
                narrator = null
                ready = false
            }
        }
    }
    val outcome = when (usesCraft) {
        true -> "With this craft: ${role.purpose}"
        false -> "Without this craft: ${lesson.without}"
        null -> ""
    }
    LaunchedEffect(voiceOn, ready, step, outcome) {
        if (voiceOn && ready) narrator?.let { voice ->
            if (voice.setLanguage(Locale.ENGLISH) >= 0) {
                val words = outcome.ifEmpty { "${role.label}. ${role.purpose} ${lesson.scene}" }
                voice.speak(words, TextToSpeech.QUEUE_FLUSH, null, "craft-$step")
            }
        }
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Meet the movie crew · ${step + 1}/${roles.size}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LinearProgressIndicator(progress = { (step + 1f) / roles.size })
                TextButton(onClick = { voiceOn = !voiceOn }) { Text(if (voiceOn) "Voice on" else "Read aloud") }
                if (voiceOn && !ready) Text("If your device has no voice, you can read the lesson here.")
                EmpirePanel(accent = EmpireMint) {
                    Text(lesson.icon, style = MaterialTheme.typography.headlineLarge)
                    Text(role.label, style = MaterialTheme.typography.titleMedium)
                    Text(role.purpose)
                    Text(lesson.scene)
                }
                OutlinedButton(onClick = { usesCraft = true }) { Text("Try with this craft") }
                OutlinedButton(onClick = { usesCraft = false }) { Text("Try without this craft") }
                if (outcome.isNotEmpty()) Text(outcome)
            }
        },
        confirmButton = {
            TextButton(enabled = usesCraft != null, onClick = { if (step == roles.lastIndex) onClose() else step++ }) {
                Text(if (step == roles.lastIndex) "Finish" else "Next craft")
            }
        },
        dismissButton = {
            TextButton(onClick = { if (step == 0) onClose() else step-- }) { Text(if (step == 0) "Close" else "Back") }
        },
    )
}
