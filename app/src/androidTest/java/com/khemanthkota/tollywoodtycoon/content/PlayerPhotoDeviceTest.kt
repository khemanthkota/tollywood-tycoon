package com.khemanthkota.tollywoodtycoon.content

import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.khemanthkota.tollywoodtycoon.empire.EmpireCelebrityProfile
import com.khemanthkota.tollywoodtycoon.empire.Talent
import com.khemanthkota.tollywoodtycoon.empire.profile
import com.khemanthkota.tollywoodtycoon.empire.rememberCustomPortrait
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

/** Uses an isolated folder and generated pictures; never touches the player's own photos. */
@RunWith(AndroidJUnit4::class)
class PlayerPhotoDeviceTest {
    @get:Rule val compose = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var directory: File
    private lateinit var isolated: ContextWrapper
    private val actor = "talent:NEWCOMER"
    private val director = "director:DEBUT"

    @Before fun setUp() {
        directory = File(context.cacheDir, "player-photo-test-" + UUID.randomUUID()).apply { mkdirs() }
        isolated = object : ContextWrapper(context) { override fun getNoBackupFilesDir(): File = directory }
        context.getSharedPreferences("player_photos", 0).edit().clear().commit()
    }
    @After fun tearDown() {
        directory.deleteRecursively()
        context.getSharedPreferences("player_photos", 0).edit().clear().commit()
    }

    private fun picture(name: String, width: Int, height: Int, color: Int): File = File(directory, name).apply {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }
        outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
    }

    @Test fun preparedPhotoIsSmallUprightAndHasNoLocation() {
        val source = picture("large.jpg", 1600, 800, Color.RED)
        ExifInterface(source.path).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            setAttribute(ExifInterface.TAG_GPS_LATITUDE, "17/1,23/1,0/1")
            setAttribute(ExifInterface.TAG_GPS_LATITUDE_REF, "N")
            setAttribute(ExifInterface.TAG_GPS_LONGITUDE, "78/1,28/1,0/1")
            setAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF, "E")
            saveAttributes()
        }
        assertNotNull(ExifInterface(source.path).getAttribute(ExifInterface.TAG_GPS_LATITUDE))
        val bytes = PlayerPhotoStore.prepare(context.contentResolver, Uri.fromFile(source))
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        assertEquals(PlayerPhotoStore.MAX_SIDE, bitmap.height)
        assertEquals(PlayerPhotoStore.MAX_SIDE / 2, bitmap.width)
        assertNull(ExifInterface(bytes.inputStream()).getAttribute(ExifInterface.TAG_GPS_LATITUDE))
        val text = File(directory, "not-a-picture.jpg").apply { writeText("hello") }
        assertTrue(runCatching { PlayerPhotoStore.prepare(context.contentResolver, Uri.fromFile(text)) }.isFailure)
    }

    @Test fun photosAreEncryptedPerCharacterAndRemovable() {
        val store = PlayerPhotoStore(isolated)
        val image = PlayerPhotoStore.prepare(context.contentResolver, Uri.fromFile(picture("a.jpg", 300, 300, Color.BLUE)))
        store.save(actor, image)
        assertArrayEquals(image, PlayerPhotoStore(isolated).load(actor))
        assertEquals(setOf(actor), store.ids())
        val folder = File(directory, "cinema-player-photos-v1")
        val file = File(folder, "talent-NEWCOMER.enc")
        assertTrue(ContentPackCipher.isEncrypted(file.readBytes()))
        assertNull(BitmapFactory.decodeFile(file.path))
        file.copyTo(File(folder, "director-DEBUT.enc"))
        assertTrue("A photo must not open for another character", runCatching { store.load(director) }.isFailure)
        assertTrue(runCatching { store.save("talent:NOT_A_PERSON", image) }.isFailure)
        store.remove(actor)
        assertNull(store.load(actor))
        store.clear()
        assertEquals(emptySet<String>(), store.ids())
    }

    @Test fun playerSeesTheWarningFirstThenTheirPhoto() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        try {
            val photos = PlayerPhotos(isolated, scope)
            var shown = false
            compose.setContent {
                CompositionLocalProvider(LocalPlayerPhotos provides photos) {
                    Column {
                        shown = rememberCustomPortrait(Talent.NEWCOMER.profile()) != null
                        EmpireCelebrityProfile(Talent.NEWCOMER.profile(), trust = null, activeAgreement = null, onDismiss = {})
                    }
                }
            }
            compose.runOnIdle { assertFalse(shown) }
            compose.onNodeWithTag("player-photo-choose").performScrollTo().performClick()
            compose.onNodeWithText("Before you add a photo").assertIsDisplayed()
            compose.runOnIdle { assertFalse(photos.warningAccepted) }
            compose.onNodeWithText("Cancel").performClick()
            val source = picture("b.jpg", 400, 500, Color.GREEN)
            compose.runOnIdle { photos.choose(actor, Uri.fromFile(source)) }
            compose.waitUntil(10_000) { !photos.busy && shown }
            compose.onNodeWithText("Change my photo").assertExists()
            compose.onNodeWithTag("player-photo-reset").performScrollTo().performClick()
            compose.waitUntil(10_000) { !photos.busy && !shown }
            compose.onNodeWithText("Use my own photo").assertExists()
        } finally { scope.cancel() }
    }
}
