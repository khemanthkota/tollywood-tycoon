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

    data class LoadResult(val pack: ContentPack?, val warning: String? = null)

    fun load(): ContentPack? = loadWithStatus().pack

    fun loadWithStatus(): LoadResult = synchronized(lock) {
        val raw = try {
            file.openRead().use { ContentPackFormat.readBounded(it, ContentPackCipher.MAX_ENVELOPE_BYTES) }
        } catch (_: java.io.FileNotFoundException) {
            return@synchronized LoadResult(null, if (file.baseFile.exists()) "Stored content could not be read. Re-import your original pack." else null)
        } catch (_: Exception) {
            return@synchronized LoadResult(null, "Stored content could not be read. Re-import your original pack.")
        }
        try {
            if (ContentPackCipher.isEncrypted(raw)) {
                val plain = ContentPackCipher.decrypt(raw, ContentPackKey.get(create = false))
                try { LoadResult(parse(plain).copy(encryptedAtRest = true)) }
                finally { plain.fill(0) }
            } else {
                // Existing V1 plaintext packs are validated, then migrated atomically.
                val parsed = parse(raw)
                val migrated = runCatching { writeEncrypted(raw) }.isSuccess
                LoadResult(parsed.copy(encryptedAtRest = migrated),
                    if (migrated) null else "Could not encrypt the previous pack; re-import it to retry.")
            }
        } catch (_: Exception) {
            LoadResult(null, "Stored content is invalid or its device key is unavailable. Re-import your original pack.")
        } finally {
            raw.fill(0)
        }
    }

    /** Validate and encrypt before replacing the current pack. No plaintext persistence on install. */
    fun install(input: InputStream): ContentPack = synchronized(lock) {
        val raw = ContentPackFormat.readBounded(input)
        try {
            val parsed = parse(raw)
            writeEncrypted(raw)
            parsed.copy(encryptedAtRest = true)
        } finally { raw.fill(0) }
    }

    private fun writeEncrypted(raw: ByteArray) {
        val encrypted = ContentPackCipher.encrypt(raw, ContentPackKey.get(create = true))
        val output = file.startWrite()
        try {
            output.write(encrypted)
            file.finishWrite(output)
        } catch (e: Exception) {
            file.failWrite(output)
            throw e
        }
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
