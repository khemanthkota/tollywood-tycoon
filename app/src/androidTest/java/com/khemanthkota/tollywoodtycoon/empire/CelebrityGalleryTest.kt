package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CelebrityGalleryTest {
    @get:Rule val compose = createComposeRule()

    @Test fun albumUsesDistinctPhotosAndSwipeReturnsToTheProfile() {
        val profile = Talent.NEWCOMER.profile()
        val photos = profile.albumPhotos()
        assertEquals(CelebrityAlbum.entries.filter { it != CelebrityAlbum.DRAMA }, photos.map { it.album })
        assertEquals(6, photos.map { it.image }.distinct().size)
        assertEquals(1, Director.DEBUT.profile().albumPhotos().size)
        assertEquals(0, Talent.NAVEEN_CHERUVU.profile().albumPhotos().size)
        compose.setContent {
            MaterialTheme { EmpireCelebrityProfile(profile, trust = 50, activeAgreement = null, onDismiss = {}) }
        }

        compose.onNodeWithText("Photos").performClick()
        compose.onNodeWithContentDescription("Open Action album").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Action photo of ${profile.name}").assertIsDisplayed()
        compose.onNodeWithTag("celebrity-photo-pager").performTouchInput { swipeLeft() }
        compose.onNodeWithContentDescription("Romance photo of ${profile.name}").assertIsDisplayed()
        compose.onNodeWithText("Back to profile").performClick()
        compose.onNodeWithText("Skills").performClick()
        compose.onNodeWithText("Skill ratings").performScrollTo().assertIsDisplayed()
    }
    @Test fun premierePosterUsesOnlyAStillMatchedToItsLeadAndGenre() {
        val lead = Talent.NEWCOMER
        assertEquals(CelebrityAlbum.ACTION, lead.matchingPremierePhoto(Genre.ACTION)?.album)
        assertEquals(CelebrityAlbum.HISTORICAL, lead.matchingPremierePhoto(Genre.ACTION, historical = true)?.album)
        assertNull(lead.matchingPremierePhoto(Genre.THRILLER))
        assertNull(Talent.STAR.matchingPremierePhoto(Genre.ACTION))
        assertEquals(CelebrityAlbum.SCI_FI, Talent.SRAVYA_GUMMADI.matchingPremierePhoto(Genre.ACTION, sciFi = true)?.album)
        assertEquals(CelebrityAlbum.DRAMA, Talent.VIHAN_RAYAPUDI.matchingPremierePhoto(Genre.DRAMA)?.album)

        val film = FilmResult("Action premiere", 77, 300, 100, 235, 200, 0, genre = Genre.ACTION)
        compose.setContent { MaterialTheme { EmpirePremierePoster(film, lead) } }
        compose.onNodeWithText("Action premiere").assertIsDisplayed()
        compose.onNodeWithContentDescription("${lead.displayName} in action publicity art").assertIsDisplayed()
    }

    @Test fun searchableCastingRosterOpensPhotoProfilesWithoutSelectingTheActor() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("cinema_empire_v1", 0)
        val original = prefs.getString("career", null)
        val store = CareerStore(context)
        try {
            assertTrue(store.write(Save(career = Career(seed = 42))))
            compose.setContent { MaterialTheme { EmpireScreen(onBack = {}) } }
            compose.onNodeWithText("Start / resume production").performScrollTo().performClick()
            compose.onNodeWithText("Find lead actress").performScrollTo().performClick()
            compose.onNodeWithText("Search by name").performTextReplacement(Talent.ESTABLISHED.displayName)
            compose.onNodeWithContentDescription("Open profile for ${Talent.ESTABLISHED.displayName}").performClick()
            compose.onNodeWithText("Photos").performClick()
        compose.onNodeWithContentDescription("Open Headshots album").performScrollTo().performClick()
            compose.onNodeWithContentDescription("Headshots photo of ${Talent.ESTABLISHED.displayName}").assertIsDisplayed()
            assertNull(store.load().pending)
        } finally {
            val editor = prefs.edit()
            if (original == null) editor.remove("career") else editor.putString("career", original)
            editor.commit()
        }
    }

}
