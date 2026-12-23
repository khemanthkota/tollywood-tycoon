package com.khemanthkota.tollywoodtycoon.empire

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import com.khemanthkota.tollywoodtycoon.content.LocalContentPack
import com.khemanthkota.tollywoodtycoon.content.LocalPlayerPhotos
import com.khemanthkota.tollywoodtycoon.content.rememberPackImage
import com.khemanthkota.tollywoodtycoon.content.rememberPlayerPhoto

internal fun CelebrityProfile.presentationId(): String =
    talent?.let { "talent:" + it.name } ?: director?.let { "director:" + it.name } ?: ""

/** The player's own photo first, then an imported content pack. Null means use the built-in picture. */
@Composable
internal fun rememberCustomPortrait(profile: CelebrityProfile): ImageBitmap? {
    val id = profile.presentationId()
    val pack = rememberPackImage(LocalContentPack.current?.profiles?.get(id)?.portrait)
    return rememberPlayerPhoto(id) ?: pack
}

@Composable
internal fun EmpirePlayerPhotoControls(profile: CelebrityProfile) {
    val photos = LocalPlayerPhotos.current ?: return
    val id = profile.presentationId()
    if (id.isEmpty()) return
    var showWarning by remember(id) { mutableStateOf(false) }
    var confirmRemoveAll by remember(id) { mutableStateOf(false) }
    LaunchedEffect(id) { photos.clearMessage() }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photos.choose(id, uri)
    }
    fun openPicker() = picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))

    Column {
        OutlinedButton(
            enabled = !photos.busy,
            onClick = { if (photos.warningAccepted) openPicker() else showWarning = true },
            modifier = Modifier.testTag("player-photo-choose")
        ) { Text(if (photos.has(id)) "Change my photo" else "Use my own photo") }
        Text("Stays on this phone. Use only pictures you have permission to use.", style = MaterialTheme.typography.bodySmall)
        if (photos.has(id)) TextButton(enabled = !photos.busy, onClick = { photos.remove(id) },
            modifier = Modifier.testTag("player-photo-reset")) { Text("Use the original picture") }
        if (photos.count > 1) TextButton(enabled = !photos.busy, onClick = { confirmRemoveAll = true }) {
            Text("Remove all my photos (${photos.count})")
        }
        if (photos.busy) Text("Saving…", style = MaterialTheme.typography.bodySmall)
        if (photos.message.isNotEmpty()) Text(photos.message, style = MaterialTheme.typography.bodySmall)
    }
    if (showWarning) AlertDialog(
        onDismissRequest = { showWarning = false },
        title = { Text("Before you add a photo") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Use only pictures you took or have permission to use. Do not use a picture to embarrass or mislead anyone.\n\n" +
                    "The game saves a small encrypted copy on this phone only. It is not uploaded, sent to other players or included in career backups.\n\n" +
                    "Uninstalling the game deletes these copies. Your original pictures are not changed.")
            }
        },
        confirmButton = { TextButton(modifier = Modifier.testTag("player-photo-accept"),
            onClick = { showWarning = false; photos.acceptWarning(); openPicker() }) { Text("I understand, choose photo") } },
        dismissButton = { TextButton(onClick = { showWarning = false }) { Text("Cancel") } }
    )
    if (confirmRemoveAll) AlertDialog(
        onDismissRequest = { confirmRemoveAll = false },
        title = { Text("Remove all your photos?") },
        text = { Text("Every character returns to the original picture. Your careers and the pictures in your gallery are not changed.") },
        confirmButton = { TextButton(onClick = { confirmRemoveAll = false; photos.removeAll() }) { Text("Remove all") } },
        dismissButton = { TextButton(onClick = { confirmRemoveAll = false }) { Text("Cancel") } }
    )
}
