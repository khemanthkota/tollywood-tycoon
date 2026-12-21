package com.khemanthkota.tollywoodtycoon.content

import com.khemanthkota.tollywoodtycoon.empire.StudioRoomModels
import org.junit.Assert.*
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class StaticModelPreviewTest {
    @Test fun existingStaticModelHasBoundedGeometry() {
        val mesh=StaticModelPreview.read(StudioRoomModels.build("Recording"))
        assertTrue(mesh.triangles in 1..StaticModelPreview.MAX_TRIANGLES)
        assertTrue(mesh.coordinates.all { it.isFinite() && it in -0.50001f..0.50001f })
    }
    @Test fun rejectsInvalidHeaderTruncationAndNonfiniteVertex() {
        val glb=StudioRoomModels.build("Wardrobe")
        val badHeader=glb.copyOf().also{it[0]=0}
        assertTrue(runCatching{StaticModelPreview.read(badHeader)}.isFailure)
        assertTrue(runCatching{StaticModelPreview.read(glb.copyOf(glb.size-1))}.isFailure)
        val nonfinite=glb.copyOf()
        val b=ByteBuffer.wrap(nonfinite).order(ByteOrder.LITTLE_ENDIAN)
        b.putFloat(28+b.getInt(12),Float.NaN)
        assertTrue(runCatching{StaticModelPreview.read(nonfinite)}.isFailure)
        assertTrue(runCatching{StaticModelPreview.read(ByteArray(StaticModelPreview.MAX_BYTES+1))}.isFailure)
    }
    @Test fun rejectsDeepOrExternalJsonBeforeReadingGeometry() {
        fun model(json:String):ByteArray {
            val bytes=json.toByteArray()
            val padded=(bytes.size+3)/4*4
            return ByteBuffer.allocate(28+padded+4).order(ByteOrder.LITTLE_ENDIAN)
                .putInt(0x46546c67).putInt(2).putInt(28+padded+4).putInt(padded).putInt(0x4e4f534a)
                .put(bytes).apply{repeat(padded-bytes.size){put(32.toByte())}}.putInt(4).putInt(0x004e4942).putInt(0).array()
        }
        assertTrue(runCatching{StaticModelPreview.read(model("{\"asset\":{\"version\":\"2.0\"},\"other\":"+ "[".repeat(100)+"0"+"]".repeat(100)+"}"))}.isFailure)
        assertTrue(runCatching{StaticModelPreview.read(model("{\"asset\":{\"version\":\"2.0\"},\"buffers\":[{\"uri\":\"outside.bin\",\"byteLength\":4}]}"))}.isFailure)
    }
}
