package com.khemanthkota.tollywoodtycoon.empire

import com.khemanthkota.tollywoodtycoon.content.StaticModelPreview
import com.khemanthkota.tollywoodtycoon.content.ModelPresentation
import org.junit.Assert.*
import org.junit.Test

class ImportedSceneGeometryTest {
    @Test fun preservesShapeAndFitsGroundedEnvelope() {
        val mesh=StaticModelPreview.Mesh(floatArrayOf(-.5f,-.5f,-.5f, .5f,-.5f,-.5f, -.5f,.5f,.5f))
        val vertices=requireNotNull(fitImportedScene(mesh,3f,4f,.1f,1f,.8f,1f)).flatten()
        assertEquals(3,vertices.size)
        assertTrue(vertices.all{it.x in 2.5f..3.5f && it.z in 3.5f..4.5f && it.y>=.1f && it.y<=.90001f})
        assertEquals(.1f,vertices.minOf{it.y},.0001f)
        assertEquals(.8f,vertices.maxOf{it.x}-vertices.minOf{it.x},.0001f)
    }
    @Test fun rejectsOversizeMalformedAndEmptyMeshes() {
        fun fit(raw:FloatArray)=fitImportedScene(StaticModelPreview.Mesh(raw),0f,0f,0f,1f,1f,1f)
        assertNull(fit(FloatArray((ModelPresentation.MAX_LIVE_TRIANGLES+1)*9)))
        assertNull(fit(FloatArray(9)))
        assertNull(fit(FloatArray(9){Float.NaN}))
        assertNull(fit(FloatArray(10)))
    }
}
