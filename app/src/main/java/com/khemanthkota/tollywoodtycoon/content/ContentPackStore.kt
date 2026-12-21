package com.khemanthkota.tollywoodtycoon.content

import android.content.Context
import android.graphics.BitmapFactory
import android.util.AtomicFile
import android.util.Base64
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.khemanthkota.tollywoodtycoon.empire.Director
import com.khemanthkota.tollywoodtycoon.empire.Talent
import java.io.File
import java.io.InputStream

internal class ContentPackStore(context: Context) {
    private val file = AtomicFile(File(context.noBackupFilesDir, "cinema-content-pack-v1.json"))
    private val rosterIds = (Talent.entries.map { "talent:" + it.name } +
        Director.entries.map { "director:" + it.name }).toSet()

    fun load(): ContentPack? = synchronized(lock) {
        runCatching { file.openRead().use { parse(ContentPackFormat.readBounded(it)) } }.getOrNull()
    }

    /** Validate every byte before replacing the current pack. */
    fun install(input: InputStream): ContentPack = synchronized(lock) {
        val raw = ContentPackFormat.readBounded(input)
        val parsed = parse(raw)
        val output = file.startWrite()
        try {
            output.write(raw)
            file.finishWrite(output)
        } catch (e: Exception) {
            file.failWrite(output)
            throw e
        }
        parsed
    }

    fun clear() = synchronized(lock) {
        file.delete()
        check(!file.baseFile.exists()) { "Could not remove content pack" }
    }

    private fun parse(raw: ByteArray) = ContentPackFormat.parse(raw, rosterIds) { encoded, limit ->
        require(encoded.matches(Regex("[A-Za-z0-9+/]+={0,2}"))) { "Invalid image encoding" }
        val image = Base64.decode(encoded, Base64.NO_WRAP)
        require(image.size <= ContentPackFormat.MAX_IMAGE_BYTES) { "Image too large" }
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(image, 0, image.size, options)
        require(options.outMimeType in setOf("image/png", "image/jpeg", "image/webp") &&
            options.outWidth in 1..limit && options.outHeight in 1..limit) { "Unsupported image or dimensions" }
        // A sampled decode verifies the payload, avoiding a full-size allocation during validation.
        val check = BitmapFactory.Options().apply { inSampleSize = 8 }
        val bitmap = BitmapFactory.decodeByteArray(image, 0, image.size, check)
            ?: throw IllegalArgumentException("Unreadable image")
        bitmap.recycle()
        image
    }

    private companion object { val lock = Any() }
}

internal val LocalContentPack = compositionLocalOf<ContentPack?> { null }
internal fun String.packColor() = Color(android.graphics.Color.parseColor(this))

@Composable
internal fun rememberPackImage(bytes: ByteArray?, maxDimension: Int = 512): ImageBitmap? = remember(bytes, maxDimension) {
    bytes?.let {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(it, 0, it.size, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxDimension) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeByteArray(it, 0, it.size, options)?.asImageBitmap()
    }
}
