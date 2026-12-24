package com.khemanthkota.tollywoodtycoon.empire

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.khemanthkota.tollywoodtycoon.R
import java.io.File
import java.io.OutputStream

/** Lets another app read one finished poster, and only when the player shares it. */
class PosterFileProvider : FileProvider(R.xml.poster_paths)

internal object PosterSharing {
    private const val FOLDER = "shared-posters"
    const val TYPE = "image/jpeg"
    const val WIDTH = 1080
    const val HEIGHT = 1620
    /** Newer phones can save to Pictures without any permission. Older ones ask the player where to save. */
    val savesDirectly: Boolean get() = Build.VERSION.SDK_INT >= 29

    fun write(bitmap: Bitmap, output: OutputStream) = check(bitmap.compress(Bitmap.CompressFormat.JPEG, 92, output)) { "Could not write poster" }

    fun write(context: Context, bitmap: Bitmap, target: Uri) =
        requireNotNull(context.contentResolver.openOutputStream(target, "w")).use { write(bitmap, it) }

    @androidx.annotation.RequiresApi(29)
    fun saveToPictures(context: Context, bitmap: Bitmap, title: String): Uri {
        val resolver = context.contentResolver
        val details = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, posterFileName(title))
            put(MediaStore.Images.Media.MIME_TYPE, TYPE)
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Cinema Tycoon")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = requireNotNull(resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, details)) { "Could not create picture" }
        try {
            write(context, bitmap, uri)
            resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
        } catch (e: Exception) { resolver.delete(uri, null, null); throw e }
        return uri
    }

    /** Keeps only the newest poster in private storage, for the app the player picks. */
    fun shareIntent(context: Context, bitmap: Bitmap, title: String): Intent {
        val folder = File(context.cacheDir, FOLDER)
        folder.deleteRecursively()
        check(folder.mkdirs()) { "Could not prepare poster" }
        val file = File(folder, posterFileName(title))
        file.outputStream().use { write(bitmap, it) }
        val uri = FileProvider.getUriForFile(context, context.packageName + ".posters", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = TYPE
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(null, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(send, "Share poster")
    }
}
