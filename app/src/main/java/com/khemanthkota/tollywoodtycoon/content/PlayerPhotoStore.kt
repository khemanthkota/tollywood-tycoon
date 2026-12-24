package com.khemanthkota.tollywoodtycoon.content

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.AtomicFile
import com.khemanthkota.tollywoodtycoon.empire.PhotoLook
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * Pictures a player chose for Cinema Empire characters. One encrypted file per album look in private storage that Android
 * never backs up. A key is a character id for the everyday photo, or the id, a # and the look for the other looks. Nothing here is uploaded, shared over LAN or written to a career save.
 */
internal class PlayerPhotoStore(context: Context) {
    private val root = File(context.noBackupFilesDir, "cinema-player-photos-v1")

    private fun fileName(key: String) = key.replace(':', '-').replace('#', '.') + SUFFIX
    private fun file(key: String): AtomicFile {
        require(key in keys) { "Unknown profile" }
        return AtomicFile(File(root, fileName(key)))
    }
    // The character is part of the encrypted content, so a file moved to another name is rejected.
    private fun prefix(id: String) = "cinema-player-photo-v1:$id\n".toByteArray(Charsets.UTF_8)

    fun ids(): Set<String> = synchronized(lock) {
        val names = root.list().orEmpty().toSet()
        if (names.isEmpty()) emptySet() else keys.filterTo(mutableSetOf()) { fileName(it) in names }
    }

    fun load(id: String): ByteArray? = synchronized(lock) {
        val stored = file(id)
        if (!stored.baseFile.exists()) return@synchronized null
        val encrypted = stored.openRead().use { ContentPackFormat.readBounded(it, MAX_BYTES + 1024) }
        val plain = ContentPackCipher.decrypt(encrypted, ContentPackKey.get(create = false))
        try {
            val marker = prefix(id)
            require(plain.size > marker.size && plain.copyOfRange(0, marker.size).contentEquals(marker)) { "Photo is invalid" }
            plain.copyOfRange(marker.size, plain.size)
        } finally { plain.fill(0) }
    }

    fun save(id: String, image: ByteArray) = synchronized(lock) {
        require(image.isNotEmpty() && image.size <= MAX_BYTES) { "Photo is too large" }
        val target = file(id)
        val plain = prefix(id) + image
        val encrypted = try { ContentPackCipher.encrypt(plain, ContentPackKey.get(create = true)) } finally { plain.fill(0) }
        check(root.isDirectory || root.mkdirs()) { "Could not create photo folder" }
        val output = target.startWrite()
        try { output.write(encrypted); target.finishWrite(output) }
        catch (e: Exception) { target.failWrite(output); throw e }
    }

    fun remove(id: String) = synchronized(lock) {
        val target = file(id)
        target.delete()
        check(!target.baseFile.exists()) { "Could not remove photo" }
    }

    fun clear() = synchronized(lock) { check(root.deleteRecursively()) { "Could not remove photos" } }

    companion object {
        /** Large enough to stay sharp across half a poster. */
        const val MAX_SIDE = 720
        private const val MAX_BYTES = 700 * 1024
        fun key(id: String, look: PhotoLook): String = if (look == PhotoLook.EVERYDAY) id else "$id#${look.name}"
        private val keys: Set<String> by lazy {
            ContentPackTargets.rosterIds.flatMapTo(mutableSetOf()) { id -> PhotoLook.entries.map { key(id, it) } }
        }
        private const val SUFFIX = ".enc"
        private val lock = Any()

        /** A small upright copy. Re-encoding drops the original's metadata, including any location. */
        fun prepare(resolver: ContentResolver, uri: Uri): ByteArray {
            val decoded = if (Build.VERSION.SDK_INT >= 28) decodeModern(resolver, uri) else decodeLegacy(resolver, uri)
            val scale = minOf(1f, MAX_SIDE.toFloat() / maxOf(decoded.width, decoded.height))
            val width = (decoded.width * scale).toInt().coerceAtLeast(1)
            val height = (decoded.height * scale).toInt().coerceAtLeast(1)
            val flat = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            Canvas(flat).apply {
                drawColor(Color.DKGRAY) // JPEG has no transparency
                drawBitmap(Bitmap.createScaledBitmap(decoded, width, height, true), 0f, 0f, null)
            }
            return ByteArrayOutputStream().use { output ->
                check(flat.compress(Bitmap.CompressFormat.JPEG, 85, output)) { "Could not prepare photo" }
                output.toByteArray()
            }
        }

        private fun sampleFor(width: Int, height: Int): Int {
            var sample = 1
            while (maxOf(width, height) / (sample * 2) >= MAX_SIDE) sample *= 2
            return sample
        }

        @androidx.annotation.RequiresApi(28)
        private fun decodeModern(resolver: ContentResolver, uri: Uri): Bitmap =
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.setTargetSampleSize(sampleFor(info.size.width, info.size.height))
            }

        private fun decodeLegacy(resolver: ContentResolver, uri: Uri): Bitmap {
            fun open() = requireNotNull(resolver.openInputStream(uri)) { "Photo is unavailable" }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            open().use { BitmapFactory.decodeStream(it, null, bounds) }
            require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Unsupported picture" }
            val options = BitmapFactory.Options().apply { inSampleSize = sampleFor(bounds.outWidth, bounds.outHeight) }
            val bitmap = requireNotNull(open().use { BitmapFactory.decodeStream(it, null, options) }) { "Unsupported picture" }
            val degrees = runCatching {
                when (open().use { ExifInterface(it) }.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            }.getOrDefault(0f)
            if (degrees == 0f) return bitmap
            return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(degrees) }, true)
        }
    }
}
