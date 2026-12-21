package com.khemanthkota.tollywoodtycoon.content

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.khemanthkota.tollywoodtycoon.empire.StudioRoomModels
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ModelPreviewStoreDeviceTest {
    @Test fun categoriesAreEncryptedIndependentAndTamperSafe() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val root=File(context.noBackupFilesDir,"model-test-"+java.util.UUID.randomUUID())
        val store=ModelPreviewStore(context,root)
        try {
            val glb=StudioRoomModels.build("Recording")
            val building=store.install(ModelSlot.BUILDING,glb.inputStream())
            store.install(ModelSlot.CAMERA,StudioRoomModels.build("Wardrobe").inputStream())
            assertTrue(ModelPresentation.load(store){false}.isEmpty())
            val active=ModelPresentation.load(store){it==ModelSlot.BUILDING}
            assertEquals(setOf(ModelSlot.BUILDING),active.keys)
            assertArrayEquals(building.coordinates,active[ModelSlot.BUILDING]!!.coordinates,0f)
            val file=File(root,"building.enc")
            val original=file.readBytes()
            assertTrue(ContentPackCipher.isEncrypted(original))
            assertArrayEquals(building.coordinates,store.load(ModelSlot.BUILDING)!!.coordinates,0f)
            assertTrue(runCatching{store.install(ModelSlot.BUILDING,byteArrayOf(1,2,3).inputStream())}.isFailure)
            assertArrayEquals(original,file.readBytes())
            val swapped=File(root,"film-set.enc")
            swapped.writeBytes(original)
            assertTrue(runCatching{store.load(ModelSlot.FILM_SET)}.isFailure)
            assertTrue(ModelPresentation.load(store){it==ModelSlot.FILM_SET}.isEmpty())
            assertTrue(runCatching{store.install(ModelSlot.FILM_SET,glb.inputStream())}.isFailure)
            assertArrayEquals(original,swapped.readBytes())
            store.remove(ModelSlot.BUILDING)
            assertNull(store.load(ModelSlot.BUILDING))
            assertFalse(ModelPresentation.load(store){true}.containsKey(ModelSlot.BUILDING))
            assertNotNull(store.load(ModelSlot.CAMERA))
        } finally { root.deleteRecursively() }
    }
}
