package com.khemanthkota.tollywoodtycoon.content

import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Color
import android.util.Base64
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.khemanthkota.tollywoodtycoon.empire.*
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ContentIndependenceDeviceTest {
    @Test fun independentContentChangesNeverRewriteCareerOrOtherCategories() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.cacheDir, "content-independence-" + UUID.randomUUID()).apply { mkdirs() }
        val isolated = object : ContextWrapper(context) { override fun getNoBackupFilesDir(): File = directory }
        val store = ContentPackStore(isolated)
        val models = ModelPreviewStore(context, File(directory, "models"))
        val slots = EmpireCareerSlots(context)
        val slot = requireNotNull(slots.create(StudioIdentity("Content QA"), EconomicDifficulty.STANDARD, false))
        val prefs = empireCareerPreferences(context, slot.id)
        val careerStore = CareerStore(context, slot.id)
        val before = careerStore.load()
        val after = before.copy(career = before.career.copy(cash = before.career.cash + 25))
        try {
            assertTrue(careerStore.writeFinancialTransition(before, after, listOf("QA receipts" to 25L)))
            val saveBytes = prefs.getString("career", null)
            val journal = careerStore.journal
            val fee = Talent.NEWCOMER.fee
            val skill = Talent.NEWCOMER.skill
            val image = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
            val bytes = ByteArrayOutputStream()
            try {
                image.eraseColor(Color.BLUE)
                assertTrue(image.compress(Bitmap.CompressFormat.PNG, 100, bytes))
            } finally { image.recycle() }
            val portrait = Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP)
            fun install(json: String) = store.install(json.byteInputStream())
            fun assertCareerUnchanged() {
                assertEquals(saveBytes, prefs.getString("career", null))
                val reloaded = CareerStore(context, slot.id)
                assertEquals(after, reloaded.load())
                assertEquals(journal, reloaded.journal)
                assertEquals(fee, Talent.NEWCOMER.fee)
                assertEquals(skill, Talent.NEWCOMER.skill)
            }
            install("""{"formatVersion":1,"id":"winter","name":"Winter","theme":{"label":"Winter","gradient":["#143A59","#D5E5F0"]}}""")
            assertCareerUnchanged()
            install("""{"formatVersion":1,"id":"people","name":"People","profiles":[{"id":"talent:NEWCOMER","portrait":"$portrait"},{"id":"talent:ESTABLISHED","biography":"Actor profile QA"},{"id":"director:DEBUT","biography":"Director profile QA"}]}""")
            assertEquals(3, store.load()?.profiles?.size)
            assertEquals("Winter", store.load()?.theme?.label)
            assertCareerUnchanged()
            install("""{"formatVersion":1,"id":"art","name":"Art","artwork":[{"id":"building:SOUNDSTAGE","image":"$portrait"},{"id":"asset:digital4k","image":"$portrait"},{"id":"stage:shooting","image":"$portrait"}]}""")
            assertEquals(3, store.load()?.artwork?.size)
            assertEquals(3, store.load()?.profiles?.size)
            assertCareerUnchanged()
            models.install(ModelSlot.BUILDING, StudioRoomModels.build("Recording").inputStream())
            models.install(ModelSlot.FILM_SET, StudioRoomModels.build("Wardrobe").inputStream())
            models.install(ModelSlot.CAMERA, StudioRoomModels.build("Recording").inputStream())
            val buildingFile = File(directory, "models/building.enc")
            val buildingBytes = buildingFile.readBytes()
            assertTrue(ContentPackCipher.isEncrypted(buildingBytes))
            assertTrue(store.load()?.encryptedAtRest == true)
            assertCareerUnchanged()
            val stored = File(directory, "cinema-content-pack-v1.json")
            val originalContent = stored.readBytes()
            assertTrue(runCatching {
                install("""{"formatVersion":1,"id":"invalid","name":"Invalid","profiles":[{"id":"talent:NEWCOMER","fee":1,"biography":"Invalid"}]}""")
            }.isFailure)
            assertArrayEquals(originalContent, stored.readBytes())
            val noTheme = store.remove(ContentSection.THEME)
            assertNull(noTheme?.theme)
            assertEquals(3, noTheme?.profiles?.size)
            assertEquals(3, noTheme?.artwork?.size)
            assertArrayEquals(buildingBytes, buildingFile.readBytes())
            val noProfiles = store.remove(ContentSection.PROFILES)
            assertTrue(noProfiles?.profiles?.isEmpty() == true)
            assertEquals(3, noProfiles?.artwork?.size)
            models.remove(ModelSlot.FILM_SET)
            assertNotNull(models.load(ModelSlot.BUILDING))
            assertNotNull(models.load(ModelSlot.CAMERA))
            assertEquals(3, store.load()?.artwork?.size)
            store.clear()
            assertNotNull(models.load(ModelSlot.BUILDING))
            assertNotNull(models.load(ModelSlot.CAMERA))
            assertCareerUnchanged()
        } finally {
            slots.delete(slot.id)
            directory.deleteRecursively()
        }
    }
}
