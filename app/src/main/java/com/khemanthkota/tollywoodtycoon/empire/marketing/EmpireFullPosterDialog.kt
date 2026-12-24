package com.khemanthkota.tollywoodtycoon.empire

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import android.graphics.Bitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The whole poster with its styles, plus Save and Share. [onStyle] is null when the film cannot be changed from here. */
@Composable
internal fun EmpireFullPosterDialog(film: FilmResult, onStyle: ((PosterStyle?) -> Unit)?, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val layer = rememberGraphicsLayer()
    var trying by remember { mutableStateOf<PosterStyle?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var waiting by remember { mutableStateOf<Bitmap?>(null) }
    val style = trying ?: film.posterStyle ?: film.lookGenre.suitableStyle()
    // A painted poster takes a moment. Saving waits for it, so the picture is never half finished.
    var ready by remember(style) { mutableStateOf(false) }

    fun work(failed: String, block: suspend (Bitmap) -> String) {
        if (busy) return
        busy = true; message = ""
        scope.launch {
            message = try { block(layer.toImageBitmap().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)) }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { failed }
                finally { busy = false }
        }
    }
    val place = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(PosterSharing.TYPE)) { uri ->
        val bitmap = waiting
        waiting = null
        if (uri != null && bitmap != null) scope.launch {
            message = runCatching { withContext(Dispatchers.IO) { PosterSharing.write(context, bitmap, uri) } }
                .fold({ "Poster saved." }, { "The poster could not be saved." })
        }
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.widthIn(max = 520.dp).fillMaxWidth(.96f).fillMaxHeight(.94f), shape = MaterialTheme.shapes.extraLarge) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Movie poster", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = onDismiss) { Text("Close") }
                }
                // Above the poster, so the styles stay in reach on a small screen.
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (onStyle != null) FilterChip(selected = film.posterStyle == null, onClick = { onStyle(null) },
                        label = { Text("Automatic") }, modifier = Modifier.testTag("poster-style-AUTO"))
                    PosterStyle.entries.filter { it != PosterStyle.HEROINE || film.posterLeads.size > 1 }.forEach { option ->
                        FilterChip(selected = if (onStyle == null) style == option else film.posterStyle == option, onClick = { if (onStyle == null) trying = option else onStyle(option) },
                            label = { Text(option.label) }, modifier = Modifier.testTag("poster-style-${option.name}"))
                    }
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    EmpirePosterArt(film, style, Modifier.widthIn(max = 420.dp).fillMaxWidth().aspectRatio(2f / 3f).drawWithContent {
                        drawContent()
                        // Recorded again at a fixed size, so a small phone still saves a sharp poster.
                        val enlarge = PosterSharing.WIDTH / size.width
                        layer.record(IntSize(PosterSharing.WIDTH, PosterSharing.HEIGHT)) {
                            scale(enlarge, enlarge, Offset.Zero) { this@drawWithContent.drawContent() }
                        }
                    }, onReady = { ready = it })
                    Text("If the poster shows your own photos, the app you share with receives them as part of the picture. Share it only if the people in it agree.",
                        style = MaterialTheme.typography.bodySmall)
                }
                if (message.isNotEmpty()) Text(message, modifier = Modifier.testTag("poster-message"), style = MaterialTheme.typography.bodyMedium)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(enabled = ready && !busy, modifier = Modifier.weight(1f).testTag("poster-save"), onClick = {
                        work("The poster could not be saved.") { bitmap ->
                            if (PosterSharing.savesDirectly) {
                                withContext(Dispatchers.IO) { PosterSharing.saveToPictures(context, bitmap, film.title) }
                                "Saved in Pictures, Cinema Tycoon."
                            } else { waiting = bitmap; place.launch(posterFileName(film.title)); "" }
                        }
                    }) { Text("Save") }
                    Button(enabled = ready && !busy, modifier = Modifier.weight(1f).testTag("poster-share"), onClick = {
                        work("The poster could not be shared.") { bitmap ->
                            val intent = withContext(Dispatchers.IO) { PosterSharing.shareIntent(context, bitmap, film.title) }
                            context.startActivity(intent)
                            ""
                        }
                    }) { Text("Share") }
                }
            }
        }
    }
}
