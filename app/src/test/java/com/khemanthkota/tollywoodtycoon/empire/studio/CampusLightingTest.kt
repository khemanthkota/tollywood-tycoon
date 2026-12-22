package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class CampusLightingTest {
    @Test fun shadowFootprintExtendsOppositeSunAndGoldenHourIsLonger() {
        val day=CampusLighting.DAY.castShadow(0f,0f,1.2f,1.2f,1.5f)
        val golden=CampusLighting.GOLDEN.castShadow(0f,0f,1.2f,1.2f,1.5f)
        assertTrue(day.size>=4)
        assertTrue(day.all { it.y==0f })
        assertEquals(-.6f,day.minOf { it.x },.001f)
        assertEquals(.6f+.55f*1.5f,day.maxOf { it.x },.001f)
        assertTrue(golden.maxOf { it.x }>day.maxOf { it.x })
        assertTrue(golden.minOf { it.z }<-.6f)
        val moved=CampusLighting.DAY.castShadow(3f,-4f,1.2f,1.2f,1.5f)
        assertEquals(day.size,moved.size)
        assertTrue(day.zip(moved).all { (a,b)->abs(b.x-a.x-3f)<.001f && abs(b.z-a.z+4f)<.001f })
    }
    @Test fun surfaceLightingDistinguishesSunlitAndShadedWalls() {
        val roof=listOf(CampusPoint(-1f,1f,-1f),CampusPoint(1f,1f,-1f),CampusPoint(1f,1f,1f))
        val toward=listOf(CampusPoint(-1f,0f,-1f),CampusPoint(1f,0f,-1f),CampusPoint(1f,1f,-1f))
        val away=listOf(CampusPoint(1f,0f,1f),CampusPoint(-1f,0f,1f),CampusPoint(-1f,1f,1f))
        assertTrue(CampusLighting.DAY.illumination(toward)>CampusLighting.DAY.illumination(away))
        assertTrue(CampusLighting.DAY.illumination(roof)>CampusLighting.NIGHT.illumination(roof))
        assertTrue(CampusLighting.entries.all { it.illumination(roof) in 0f..1f })
        assertEquals(CampusLighting.DAY,CampusLighting.NIGHT.next())
    }
    @Test fun productionStageLooksAndMotionRemainDistinctAndBounded() {
        assertEquals(5, Genre.entries.map { productionSceneLook(1,it).label }.toSet().size)
        assertEquals(4, (0..3).map { productionSceneLook(it,Genre.DRAMA).label }.toSet().size)
        assertEquals(CampusLighting.NIGHT, productionSceneLook(1,Genre.THRILLER).lighting)
        for (steps in listOf(20,48,72)) {
            assertEquals(0f,productionPreviewPhase(.75f,steps,true),0f)
            assertEquals(0f,productionPreviewPhase(-1f,steps,false),0f)
            assertEquals(1f,productionPreviewPhase(2f,steps,false),0f)
            for (i in 0..100) {
                val phase = productionPreviewPhase(i/100f,steps,false)
                assertTrue(phase in 0f..1f)
                assertTrue(abs(productionPreviewCameraPan(phase))<=.121f)
                assertTrue(productionPreviewPlayhead(phase) in 0f..1f)
            }
        }
        assertEquals(productionPreviewCameraPan(0f),productionPreviewCameraPan(1f),.0001f)
        assertEquals(productionPreviewPlayhead(0f),productionPreviewPlayhead(1f),.0001f)
        assertEquals(1f,productionPreviewPlayhead(.5f),.0001f)
    }
}
