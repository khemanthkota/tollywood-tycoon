package com.khemanthkota.tollywoodtycoon.content

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Screen-facing access to the player's own pictures. File and image work stays off the main thread. */
internal class PlayerPhotos(context: Context, private val scope: CoroutineScope) {
    private val app = context.applicationContext
    private val store = PlayerPhotoStore(context)
    private val prefs = app.getSharedPreferences("player_photos", Context.MODE_PRIVATE)
    private val versions = mutableStateMapOf<String, Int>()
    private val cache = LruCache<String, ImageBitmap>(24) // about 1 MB each; keyed by version so a replaced photo cannot reappear
    private var nextVersion = 0

    var message by mutableStateOf("")
        private set
    var busy by mutableStateOf(false)
        private set
    var warningAccepted by mutableStateOf(prefs.getBoolean("warningAccepted", false))
        private set
    val count: Int get() = versions.size

    init {
        scope.launch {
            val saved = withContext(Dispatchers.IO) { runCatching { store.ids() }.getOrDefault(emptySet()) }
            saved.forEach { if (it !in versions) versions[it] = ++nextVersion }
        }
    }

    fun has(id: String) = id in versions
    fun version(id: String): Int? = versions[id]
    fun acceptWarning() { prefs.edit().putBoolean("warningAccepted", true).apply(); warningAccepted = true }

    fun choose(id: String, uri: Uri) = work("Photo saved on this phone only.", "That picture could not be used. Try a different one.") {
        withContext(Dispatchers.IO) { store.save(id, PlayerPhotoStore.prepare(app.contentResolver, uri)) }
        versions[id] = ++nextVersion
    }
    fun remove(id: String) = work("Original picture restored.", "The photo could not be removed.") {
        withContext(Dispatchers.IO) { store.remove(id) }
        versions.remove(id)
    }
    fun removeAll() = work("All your photos were removed.", "Your photos could not be removed.") {
        withContext(Dispatchers.IO) { store.clear() }
        versions.clear(); cache.evictAll()
    }
    fun clearMessage() { message = "" }

    private fun work(done: String, failed: String, block: suspend () -> Unit) {
        if (busy) return
        busy = true; message = ""
        scope.launch {
            message = try { block(); done }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { failed }
                finally { busy = false }
        }
    }

    fun cached(id: String, version: Int): ImageBitmap? = cache.get("$id#$version")
    suspend fun load(id: String, version: Int): ImageBitmap? = withContext(Dispatchers.IO) {
        runCatching { store.load(id)?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }.getOrNull()
    }?.also { cache.put("$id#$version", it) }
}

internal val LocalPlayerPhotos = compositionLocalOf<PlayerPhotos?> { null }

@Composable
internal fun rememberPlayerPhoto(id: String): ImageBitmap? {
    val photos = LocalPlayerPhotos.current ?: return null
    val version = photos.version(id)
    var image by remember(photos, id, version) { mutableStateOf(if (version == null) null else photos.cached(id, version)) }
    LaunchedEffect(photos, id, version) { if (version != null && image == null) image = photos.load(id, version) }
    return image
}
