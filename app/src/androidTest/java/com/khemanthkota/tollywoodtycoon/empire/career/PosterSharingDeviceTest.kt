package com.khemanthkota.tollywoodtycoon.empire

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

class PosterSharingDeviceTest {
    @get:Rule val compose = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val title = "Poster check " + System.nanoTime()
    private val film = FilmResult(title, 70, 300, 100, 250, 200, 0, actualReleaseDay = 400, genre = Genre.ACTION,
        storyGenre = StoryGenre.ADVENTURE, credits = FilmCredits(Talent.NEWCOMER, Talent.SRAVYA_GUMMADI, Director.DEBUT))

    @Test fun everyStyleDrawsAndTheSavedPictureMatches() {
        assumeTrue(PosterSharing.savesDirectly)
        val shown = mutableStateOf(film)
        compose.setContent { MaterialTheme { EmpireFullPosterDialog(shown.value, onStyle = { shown.value = shown.value.copy(posterStyle = it) }, onDismiss = {}) } }
        compose.onNodeWithTag("poster-art-HERO").assertExists()
        for (style in PosterStyle.entries) {
            compose.onNodeWithTag("poster-style-${style.name}").performScrollTo().performClick()
            compose.onNodeWithTag("poster-art-${style.name}").performScrollTo().assertIsDisplayed()
            compose.runOnIdle { assertEquals(style, shown.value.posterStyle) }
            // Save stays off until the painting is finished.
            compose.waitUntil(15_000) { compose.onAllNodes(hasTestTag("poster-save") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
            compose.waitForIdle()
            saveGameplayScreenshot("full-poster-${style.name.lowercase()}")
        }
        compose.onNodeWithTag("poster-save").performClick()
        compose.waitUntil(15_000) { compose.onAllNodesWithTag("poster-message").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Saved in Pictures, Cinema Tycoon.").assertExists()
        val pictures = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val id = context.contentResolver.query(pictures, arrayOf(MediaStore.Images.Media._ID), "${MediaStore.Images.Media.DISPLAY_NAME}=?",
            arrayOf(posterFileName(title)), null)!!.use { assertTrue(it.moveToFirst()); it.getLong(0) }
        val uri = Uri.withAppendedPath(pictures, id.toString())
        try {
            val saved = context.contentResolver.openInputStream(uri)!!.use(BitmapFactory::decodeStream)
            assertEquals(1080, saved.width)
            assertEquals(1620, saved.height)
            // A real picture, not a blank one.
            val colors = (0 until 20).flatMap { x -> (0 until 20).map { y -> saved.getPixel(x * saved.width / 20, y * saved.height / 20) } }.toSet()
            assertTrue("${colors.size} colors", colors.size > 100)
        } finally { context.contentResolver.delete(uri, null, null) }
    }

    @Test fun sharingGrantsOneReadablePicture() {
        val bitmap = Bitmap.createBitmap(200, 300, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.RED) }
        PosterSharing.shareIntent(context, bitmap, "Old film")
        val chooser = PosterSharing.shareIntent(context, bitmap, title)
        @Suppress("DEPRECATION") val send = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
        @Suppress("DEPRECATION") val uri = send.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)!!
        assertEquals("content", uri.scheme)
        assertEquals("image/jpeg", send.type)
        assertTrue(send.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        assertEquals(200, context.contentResolver.openInputStream(uri)!!.use(BitmapFactory::decodeStream).width)
        assertEquals(1, java.io.File(context.cacheDir, "shared-posters").list()!!.size)
    }
}
