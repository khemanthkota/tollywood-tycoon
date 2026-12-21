package com.khemanthkota.tollywoodtycoon.content

import android.content.ContextWrapper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class ContentPackEncryptionDeviceTest {
    private val plain = """{"formatVersion":1,"id":"festival","name":"Festival","theme":{"label":"Festival","gradient":["#000000","#FFFFFF"]}}""".toByteArray()

    @Test fun migratesLegacyPackAndRejectsBadReplacementWithoutDataLoss() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val directory=File(context.cacheDir,"content-pack-encryption-test-"+UUID.randomUUID()).apply { mkdirs() }
        // Exercise real AndroidKeyStore, without touching the user's content or saves.
        val isolated=object:ContextWrapper(context) { override fun getNoBackupFilesDir(): File=directory }
        val file=File(directory,"cinema-content-pack-v1.json")
        try {
            file.writeBytes(plain)
            val store=ContentPackStore(isolated)
            val migrated=store.loadWithStatus()
            assertEquals("Festival",migrated.pack?.name)
            assertEquals(true,migrated.pack?.encryptedAtRest)
            assertTrue(ContentPackCipher.isEncrypted(file.readBytes()))
            assertEquals("Festival",ContentPackStore(isolated).load()?.name)
            val before=file.readBytes()
            assertTrue(runCatching { store.install("invalid".byteInputStream()) }.isFailure)
            assertArrayEquals(before,file.readBytes())
            store.install(plain.inputStream())
            assertFalse(before.contentEquals(file.readBytes()))
            assertEquals(true,store.load()?.encryptedAtRest)
            val tampered=file.readBytes().apply { this[lastIndex]=(this[lastIndex].toInt() xor 1).toByte() }
            file.writeBytes(tampered)
            assertNull(store.loadWithStatus().pack)
            assertNotNull(store.loadWithStatus().warning)
            assertArrayEquals(tampered,file.readBytes())
            store.clear()
            assertFalse(file.exists())
        } finally { directory.deleteRecursively() }
    }
}
