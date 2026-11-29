package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CelebrityGalleryTest {
    @get:Rule val compose = createComposeRule()

    @Test fun albumUsesDistinctPhotosAndSwipeReturnsToTheProfile() {
        val profile = Talent.NEWCOMER.profile()
        val photos = profile.albumPhotos()
        assertEquals(CelebrityAlbum.entries.toList(), photos.map { it.album })
        assertEquals(5, photos.map { it.image }.distinct().size)
        assertEquals(1, Director.DEBUT.profile().albumPhotos().size)
        assertEquals(0, Talent.NAVEEN_CHERUVU.profile().albumPhotos().size)
        compose.setContent {
            MaterialTheme { EmpireCelebrityProfile(profile, trust = 50, activeAgreement = null, onDismiss = {}) }
        }

        compose.onNodeWithContentDescription("Open Action album").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Action photo of ${profile.name}").assertIsDisplayed()
        compose.onNodeWithTag("celebrity-photo-pager").performTouchInput { swipeLeft() }
        compose.onNodeWithContentDescription("Romance photo of ${profile.name}").assertIsDisplayed()
        compose.onNodeWithText("Back to profile").performClick()
        compose.onNodeWithText("Skill ratings").performScrollTo().assertIsDisplayed()
    }
}
