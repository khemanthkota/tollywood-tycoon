package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class SandboxEquipmentStateTest {
    @Test fun controlBoundsAndLogRequirePower() {
        val initial=SandboxEquipmentState()
        assertEquals(initial,initial.capture())
        assertEquals(initial,initial.adjustFirst(Float.NaN))
        val adjusted=initial.adjustFirst(2f).adjustSecond(-1f)
        assertEquals(1f,adjusted.first,0f)
        assertEquals(0f,adjusted.second,0f)
        val logged=adjusted.toggle().capture()
        assertEquals(1,logged.samples)
        assertEquals(SandboxEquipmentSample(1f,0f),logged.lastSample)
        assertEquals(logged.lastSample,logged.adjustFirst(.25f).lastSample)
        assertEquals(0f,logged.toggle().signal(.25f),0f)
        assertTrue(logged.signal(.25f) in 0f..1f)
        assertEquals(1,logged.toggle().capture().samples)
    }
    @Test fun rolesMapToAppropriateEquipment() {
        assertEquals(SandboxEquipmentType.CAMERA,FilmCraft.CINEMATOGRAPHY.sandboxEquipmentType())
        assertEquals(SandboxEquipmentType.LIGHT,FilmCraft.LIGHTING.sandboxEquipmentType())
        assertEquals(SandboxEquipmentType.AUDIO,FilmCraft.DUBBING.sandboxEquipmentType())
        assertEquals(SandboxEquipmentType.EDIT,FilmCraft.EDITING.sandboxEquipmentType())
        assertEquals(SandboxEquipmentType.GRADE,FilmCraft.COLOR_GRADING.sandboxEquipmentType())
        assertNull(FilmCraft.WRITING.sandboxEquipmentType())
    }
}
