package com.khemanthkota.tollywoodtycoon.content

import android.content.Context
import android.util.AtomicFile
import java.io.File
import java.io.InputStream

internal enum class ModelSlot(val fileId: String, val label: String) {
    BUILDING("building","Building"), FILM_SET("film-set","Film set"), CAMERA("camera","Camera")
}

/** A separate encrypted atomic file per preview category; slot identity is authenticated. */
internal class ModelPreviewStore(context: Context, private val root: File = File(context.noBackupFilesDir,"cinema-model-previews-v1")) {
    private fun file(slot: ModelSlot) = AtomicFile(File(root, slot.fileId+".enc"))
    private fun prefix(slot: ModelSlot) = ("cinema-model-v1:"+slot.fileId+"\n").toByteArray(Charsets.UTF_8)

    fun load(slot: ModelSlot): StaticModelPreview.Mesh? = synchronized(lock) {
        val f = file(slot)
        val encrypted = try {
            f.openRead().use { ContentPackFormat.readBounded(it,StaticModelPreview.MAX_BYTES+256) }
        } catch (e: java.io.FileNotFoundException) {
            if (f.baseFile.exists()) throw e
            return@synchronized null
        }
        val plain = ContentPackCipher.decrypt(encrypted,ContentPackKey.get(create=false))
        try {
            val marker=prefix(slot)
            require(plain.size>marker.size && plain.copyOfRange(0,marker.size).contentEquals(marker)) { "Stored model category is invalid" }
            val raw=plain.copyOfRange(marker.size,plain.size)
            try { StaticModelPreview.read(raw) } finally { raw.fill(0) }
        } finally { plain.fill(0) }
    }

    fun install(slot: ModelSlot,input: InputStream): StaticModelPreview.Mesh = synchronized(lock) {
        val raw=ContentPackFormat.readBounded(input,StaticModelPreview.MAX_BYTES)
        try {
            val preview=StaticModelPreview.read(raw)
            // Do not overwrite damaged or wrong-key content without explicit removal.
            load(slot)
            val plain=prefix(slot)+raw
            val encrypted=try { ContentPackCipher.encrypt(plain,ContentPackKey.get(create=true)) }
                finally { plain.fill(0) }
            check(root.isDirectory || root.mkdirs()) { "Could not create model folder" }
            val f=file(slot)
            val output=f.startWrite()
            try { output.write(encrypted); f.finishWrite(output) }
            catch (e: Exception) { f.failWrite(output); throw e }
            preview
        } finally { raw.fill(0) }
    }

    fun remove(slot: ModelSlot) = synchronized(lock) {
        val f=file(slot)
        f.delete()
        check(!f.baseFile.exists()) { "Could not remove model" }
    }
    private companion object { val lock=Any() }
}
